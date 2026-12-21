const MAC = /^([0-9a-f]{2}[:-]){5}[0-9a-f]{2}$/i

/** The router adds ?mac=... when it sends a device to this page. */
export function macFromUrl(search: string): string | null {
  const mac = new URLSearchParams(search).get('mac')
  return mac && MAC.test(mac) ? mac : null
}

// Phones often close this page while the customer types their PIN. Remembering
// the purchase lets the page continue waiting when it is opened again.
const KEY = 'pending-purchase'

export function rememberPurchase(id: number) {
  try {
    localStorage.setItem(KEY, String(id))
  } catch {
    // Some captive-portal browsers have no storage. The page still works.
  }
}

export function forgetPurchase() {
  try {
    localStorage.removeItem(KEY)
  } catch {
    // Nothing was stored.
  }
}

export function rememberedPurchase(): number | null {
  try {
    return Number(localStorage.getItem(KEY)) || null
  } catch {
    return null
  }
}
