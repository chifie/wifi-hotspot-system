import { cleanup, render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import App from './App'
import { setToken } from './session'

// jsdom has no matchMedia, and the theme needs it as soon as the app is loaded.
vi.hoisted(() => {
  window.matchMedia = (query: string) =>
    ({ matches: query.includes('reduced-motion'), addEventListener() {}, removeEventListener() {} }) as never
})

const session = {
  id: 5,
  mac: '02:00:00:00:00:01',
  phone: '255700000001',
  packageName: 'Masaa 6',
  status: 'ACTIVE',
  startsAt: '2026-12-21T06:00:00Z',
  expiresAt: '2026-12-21T12:00:00Z',
  bytesIn: 1_500_000,
  bytesOut: 0,
}

let calls: { method: string; url: string; token: string | null }[]
let expired: boolean

beforeEach(() => {
  calls = []
  expired = false
  // jsdom cannot open dialogs by itself.
  HTMLDialogElement.prototype.showModal = function () {
    this.open = true
  }
  vi.stubGlobal('fetch', async (url: string, options: RequestInit) => {
    const token = new Headers(options.headers).get('Authorization')
    calls.push({ method: options.method!, url, token })
    if (url.endsWith('/auth/login')) {
      return String(options.body).includes('right')
        ? Response.json({ token: 'abc' })
        : Response.json({ detail: 'Wrong username or password' }, { status: 401 })
    }
    if (expired) return new Response(null, { status: 401 })
    if (url.includes('/sessions?')) return Response.json({ items: [session], page: 0, size: 20, total: 1 })
    if (url.endsWith('/gateway')) return Response.json({ lastCheckIn: null, queuedCommands: 3, latestCommands: [] })
    if (options.method === 'POST') return new Response(null, { status: 200 })
    return new Response(null, { status: 500 })
  })
  window.history.replaceState(null, '', '/')
})

afterEach(() => {
  cleanup()
  setToken(null)
  vi.unstubAllGlobals()
})

async function logIn(password: string) {
  render(<App />)
  await userEvent.type(screen.getByLabelText('Username'), 'admin')
  await userEvent.type(screen.getByLabelText('Password'), password)
  await userEvent.click(screen.getByRole('button', { name: 'Log in' }))
}

test('a wrong password shows the reason', async () => {
  await logIn('nope')
  expect(await screen.findByText('Wrong username or password')).toBeTruthy()
})

test('the eye shows and hides the password', async () => {
  render(<App />)
  const field = screen.getByLabelText('Password')
  expect(field.getAttribute('type')).toBe('password')
  await userEvent.click(screen.getByRole('button', { name: 'Show password' }))
  expect(field.getAttribute('type')).toBe('text')
  await userEvent.click(screen.getByRole('button', { name: 'Hide password' }))
  expect(field.getAttribute('type')).toBe('password')
})

test('login opens the page, and a session is revoked only after confirming', async () => {
  await logIn('right')
  await userEvent.click(await screen.findByRole('link', { name: 'Sessions' }))
  expect(await screen.findByText('1.5 MB')).toBeTruthy()
  expect(calls.at(-1)?.token).toBe('Bearer abc')

  await userEvent.click(screen.getByRole('button', { name: `Revoke ${session.mac}` }))
  expect(calls.some((call) => call.url.endsWith('/revoke'))).toBe(false)
  await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Revoke session' }))
  expect(calls.some((call) => call.method === 'POST' && call.url.endsWith('/sessions/5/revoke'))).toBe(true)
})

test('an expired token returns to the login page', async () => {
  await logIn('right')
  await userEvent.click(await screen.findByRole('link', { name: 'Sessions' }))
  await screen.findByText('1.5 MB')
  expired = true
  await userEvent.selectOptions(screen.getByLabelText('Status'), 'EXPIRED')
  expect(await screen.findByLabelText('Password')).toBeTruthy()
})

test('a silent router is reported', async () => {
  await logIn('right')
  await userEvent.click(await screen.findByRole('link', { name: 'Gateway' }))
  expect(await screen.findByText('Router disconnected')).toBeTruthy()
})
