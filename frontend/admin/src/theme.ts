import { useState, useSyncExternalStore } from 'react'

type Theme = 'light' | 'dark'

const KEY = 'theme'
const systemDark = window.matchMedia('(prefers-color-scheme: dark)')

function saved(): Theme | null {
  const value = localStorage.getItem(KEY)
  return value === 'light' || value === 'dark' ? value : null
}

function apply(theme: Theme | null) {
  if (theme) document.documentElement.dataset.theme = theme
}

apply(saved())

function subscribe(listener: () => void) {
  systemDark.addEventListener('change', listener)
  return () => systemDark.removeEventListener('change', listener)
}

/** Follows the computer's setting until the admin uses the switch. */
export function useTheme() {
  const system: Theme = useSyncExternalStore(subscribe, () => systemDark.matches) ? 'dark' : 'light'
  const [chosen, setChosen] = useState(saved)
  const theme = chosen ?? system

  function toggle() {
    const next: Theme = theme === 'dark' ? 'light' : 'dark'
    localStorage.setItem(KEY, next)
    apply(next)
    setChosen(next)
  }

  return { theme, toggle }
}
