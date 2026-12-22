import { useState, useSyncExternalStore } from 'react'

type Theme = 'light' | 'dark'

const KEY = 'theme'
const systemDark = window.matchMedia('(prefers-color-scheme: dark)')

// Some captive-portal browsers have no storage, so every access may fail.
function saved(): Theme | null {
  try {
    const value = localStorage.getItem(KEY)
    return value === 'light' || value === 'dark' ? value : null
  } catch {
    return null
  }
}

function apply(theme: Theme | null) {
  if (theme) document.documentElement.dataset.theme = theme
}

apply(saved())

function subscribe(listener: () => void) {
  systemDark.addEventListener('change', listener)
  return () => systemDark.removeEventListener('change', listener)
}

/** Follows the device's setting until someone uses the switch. */
export function useTheme() {
  const system: Theme = useSyncExternalStore(subscribe, () => systemDark.matches) ? 'dark' : 'light'
  const [chosen, setChosen] = useState(saved)
  const theme = chosen ?? system

  function toggle() {
    const next: Theme = theme === 'dark' ? 'light' : 'dark'
    try {
      localStorage.setItem(KEY, next)
    } catch {
      // The choice still works until the page is closed.
    }
    apply(next)
    setChosen(next)
  }

  return { theme, toggle }
}
