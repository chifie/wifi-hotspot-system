import { getToken, setToken } from './session'

export interface Page<T> {
  items: T[]
  page: number
  size: number
  total: number
}

export interface Dashboard {
  totals: {
    activeSessions: number
    devicesOnline: number
    totalDevices: number
    revenueToday: number
    revenueThisMonth: number
  }
  last30Days: { day: string; revenueTzs: number }[]
}

export type SessionStatus = 'ACTIVE' | 'EXPIRED' | 'REVOKED'
export type PaymentStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'EXPIRED'

export interface Session {
  id: number
  mac: string
  phone: string | null
  packageName: string | null
  status: SessionStatus
  startsAt: string
  expiresAt: string
  bytesIn: number
  bytesOut: number
}

export interface Device {
  id: number
  mac: string
  phone: string | null
  blocked: boolean
  firstSeen: string
  lastSeen: string
  totalBytes: number
}

export interface Payment {
  id: number
  phone: string
  mac: string
  packageName: string
  amountTzs: number
  provider: string
  providerRef: string | null
  transactionId: string | null
  status: PaymentStatus
  createdAt: string
  confirmedAt: string | null
}

export interface PackageInput {
  name: string
  durationMinutes: number
  priceTzs: number
  active: boolean
}

export interface WifiPackage extends PackageInput {
  id: number
}

export interface Gateway {
  lastCheckIn: string | null
  queuedCommands: number
  latestCommands: {
    id: number
    type: 'AUTH' | 'DEAUTH'
    mac: string
    minutes: number | null
    status: 'QUEUED' | 'DONE' | 'FAILED'
    createdAt: string
    executedAt: string | null
  }[]
}

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const token = getToken()
  const headers: Record<string, string> = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`

  let response: Response
  try {
    response = await fetch(`/api/admin${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: AbortSignal.timeout(20_000),
    })
  } catch {
    throw new ApiError(0, 'Could not reach the server. Try again.')
  }

  const text = await response.text()
  let data: unknown
  try {
    data = text ? JSON.parse(text) : undefined
  } catch {
    data = undefined
  }
  if (!response.ok) {
    // The token lasts 30 minutes. Clearing it brings back the login page.
    if (response.status === 401 && token) setToken(null)
    const detail = (data as { detail?: string } | undefined)?.detail
    throw new ApiError(response.status, detail ?? `The server answered with an error (${response.status}).`)
  }
  return data as T
}

/** Leaves out empty filters. */
function query(params: Record<string, string | number>): string {
  const filled = Object.entries(params).filter(([, value]) => value !== '')
  return `?${new URLSearchParams(filled.map(([key, value]) => [key, String(value)]))}`
}

export const login = (username: string, password: string) =>
  request<{ token: string }>('POST', '/auth/login', { username, password })

export const getDashboard = () => request<Dashboard>('GET', '/dashboard')

export const getSessions = (filters: { status: string; from: string; to: string; page: number }) =>
  request<Page<Session>>('GET', `/sessions${query(filters)}`)

export const revokeSession = (id: number) => request<void>('POST', `/sessions/${id}/revoke`)

export const grantTime = (mac: string, minutes: number) =>
  request<{ sessionId: number }>('POST', '/sessions/grant', { mac, minutes })

export const getDevices = (page: number) => request<Page<Device>>('GET', `/devices${query({ page })}`)

export const setBlocked = (id: number, blocked: boolean) => request<void>('PATCH', `/devices/${id}`, { blocked })

export const getPayments = (filters: { status: string; page: number }) =>
  request<Page<Payment>>('GET', `/payments${query(filters)}`)

export const getPackages = () => request<WifiPackage[]>('GET', '/packages')

export const updatePackage = (id: number, input: PackageInput) =>
  request<WifiPackage>('PUT', `/packages/${id}`, input)

export const getGateway = () => request<Gateway>('GET', '/gateway')
