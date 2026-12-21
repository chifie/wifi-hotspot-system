// Every call to the backend is in this file.

export interface WifiPackage {
  id: number
  name: string
  durationMinutes: number
  priceTzs: number
}

export interface Purchase {
  id: number
  status: 'PENDING' | 'SUCCESS' | 'FAILED' | 'EXPIRED'
  packageName: string
  amountTzs: number
}

export interface DeviceStatus {
  active: boolean
  remainingSeconds: number
}

/** status is the HTTP code, or 0 when the backend could not be reached. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number) {
    super(`Request failed (${status})`)
    this.status = status
  }
}

async function request<T>(path: string, body?: unknown): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api/portal${path}`, {
      method: body ? 'POST' : 'GET',
      headers: body ? { 'Content-Type': 'application/json' } : undefined,
      body: body ? JSON.stringify(body) : undefined,
      cache: 'no-store',
      signal: AbortSignal.timeout(20_000),
    })
  } catch {
    throw new ApiError(0)
  }
  if (!response.ok) throw new ApiError(response.status)
  try {
    return (await response.json()) as T
  } catch {
    throw new ApiError(0)
  }
}

export const getPackages = () => request<WifiPackage[]>('/packages')

export const getStatus = (mac: string) =>
  request<DeviceStatus>(`/status?mac=${encodeURIComponent(mac)}`)

export const buy = (mac: string, packageId: number, phone: string) =>
  request<Purchase>('/purchases', { mac, packageId, phone })

export const getPurchase = (id: number) => request<Purchase>(`/purchases/${id}`)

export const restore = (mac: string, phone: string, transactionId: string) =>
  request<DeviceStatus>('/restore', { mac, phone, transactionId })
