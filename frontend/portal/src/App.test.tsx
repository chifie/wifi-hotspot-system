import { cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import App from './App'

// jsdom has no matchMedia. Asking for calm also keeps animations out of the tests.
vi.hoisted(() => {
  window.matchMedia = (query: string) =>
    ({ matches: query.includes('reduced-motion'), addEventListener() {}, removeEventListener() {} }) as never
})

const packages = [
  { id: 1, name: 'Masaa 6', durationMinutes: 360, priceTzs: 500 },
  { id: 2, name: 'Masaa 24', durationMinutes: 1440, priceTzs: 1000 },
]

/** What the pretend backend answers; tests change it as the story goes on. */
let answers: Record<string, unknown>
let sent: { url: string; body: unknown }[]

beforeEach(() => {
  localStorage.clear()
  sent = []
  answers = { status: { active: false, remainingSeconds: 0 }, packages }
  window.history.replaceState(null, '', '/?mac=02:00:00:00:00:01')
  vi.stubGlobal('fetch', async (url: string, options: RequestInit) => {
    sent.push({ url, body: options.body && JSON.parse(String(options.body)) })
    const key = Object.keys(answers).find((name) => url.includes(`/portal/${name}`))
    const answer = key ? answers[key] : 404
    return typeof answer === 'number' ? new Response('{}', { status: answer }) : Response.json(answer)
  })
})

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

async function buySecondPackage() {
  const user = userEvent.setup()
  render(<App />)
  await user.click(await screen.findByRole('radio', { name: /Masaa 24/ }))
  await user.click(screen.getByRole('button', { name: 'Endelea' }))
  await user.type(screen.getByLabelText('Namba ya simu'), '0712 345 678')
  await user.click(screen.getByRole('button', { name: 'Lipa TZS 1,000' }))
}

test('buying a package ends on the connected screen', async () => {
  answers.purchases = { id: 7, status: 'SUCCESS' }
  const flow = buySecondPackage()
  await screen.findByRole('radio', { name: /Masaa 24/ })
  answers.status = { active: true, remainingSeconds: 86_400 }
  await flow

  expect(await screen.findByText('Umeunganishwa')).toBeTruthy()
  expect(screen.getByText('Masaa 24')).toBeTruthy()
  expect(sent.find((call) => call.body)?.body).toEqual({
    mac: '02:00:00:00:00:01',
    packageId: 2,
    phone: '0712345678',
  })
})

test('a pending payment is remembered when the page is opened again', async () => {
  answers.purchases = { id: 7, status: 'PENDING' }
  await buySecondPackage()
  await screen.findByText('Thibitisha malipo kwenye simu yako')

  cleanup()
  render(<App />)
  expect(await screen.findByText('Thibitisha malipo kwenye simu yako')).toBeTruthy()
})

test('a failed payment can be tried again', async () => {
  answers.purchases = { id: 7, status: 'FAILED' }
  await buySecondPackage()
  await userEvent.click(await screen.findByRole('button', { name: 'Jaribu tena' }))
  expect(await screen.findByRole('heading', { name: 'Chagua kifurushi' })).toBeTruthy()
})

test('the demo can approve a payment', async () => {
  answers.purchases = { id: 7, status: 'PENDING' }
  await buySecondPackage()
  await userEvent.click(await screen.findByRole('button', { name: 'Weka PIN na ulipe' }))
  expect(sent.at(-1)?.url).toBe('/api/dev/payments/7/confirm?success=true')
})

test('the theme switch changes the colours and is remembered', async () => {
  render(<App />)
  await userEvent.click(await screen.findByRole('button', { name: 'Washa dark mode' }))
  expect(document.documentElement.dataset.theme).toBe('dark')
  expect(localStorage.getItem('theme')).toBe('dark')
  await userEvent.click(screen.getByRole('button', { name: 'Washa light mode' }))
  expect(document.documentElement.dataset.theme).toBe('light')
})

test('a wrong phone number is not sent', async () => {
  render(<App />)
  await userEvent.click(await screen.findByRole('button', { name: 'Endelea' }))
  await userEvent.type(screen.getByLabelText('Namba ya simu'), '123')
  await userEvent.click(screen.getByRole('button', { name: /^Lipa/ }))
  expect(screen.getByText('Namba ya simu si sahihi')).toBeTruthy()
  expect(sent.some((call) => call.body)).toBe(false)
})

test('restore explains when nothing was found', async () => {
  answers.restore = 404
  render(<App />)
  await userEvent.click(await screen.findByRole('button', { name: 'Nimeshalipa' }))
  await userEvent.type(screen.getByLabelText('Namba ya simu'), '0712345678')
  await userEvent.type(screen.getByLabelText('Namba ya muamala'), 'ABC123')
  await userEvent.click(screen.getByRole('button', { name: 'Rudisha huduma' }))
  expect(await screen.findByText('Hatukupata malipo yanayotumika')).toBeTruthy()
})

test('English, missing MAC and offline backend', async () => {
  answers.status = 500
  render(<App />)
  await screen.findByText('Huduma haipatikani')
  await userEvent.click(screen.getByRole('button', { name: 'English' }))
  expect(screen.getByText('Service unavailable')).toBeTruthy()
  cleanup()

  window.history.replaceState(null, '', '/')
  render(<App />)
  expect(screen.getByText('Hatukuitambua simu yako')).toBeTruthy()
})
