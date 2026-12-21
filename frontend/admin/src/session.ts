import { useSyncExternalStore } from 'react'

// The login token lives in memory only: other scripts cannot read it from
// storage, and reloading the page means logging in again.
let token: string | null = null
const listeners = new Set<() => void>()

export const getToken = () => token

export function setToken(value: string | null) {
  token = value
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

export const useToken = () => useSyncExternalStore(subscribe, getToken)
