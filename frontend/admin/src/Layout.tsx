import { useState } from 'react'
import { NavLink, Outlet } from 'react-router'
import { setToken } from './session'
import { useTheme } from './theme'

const links = [
  ['/', 'Overview'],
  ['/sessions', 'Sessions'],
  ['/devices', 'Devices'],
  ['/payments', 'Payments'],
  ['/packages', 'Packages'],
  ['/gateway', 'Gateway'],
] as const

const item = 'flex min-h-11 w-full items-center rounded-lg px-3 text-left font-semibold hover:bg-selected'

export function Layout() {
  const [open, setOpen] = useState(false)
  const { theme, toggle } = useTheme()

  return (
    <div className="min-h-dvh md:flex">
      <header className="border-b border-line bg-surface md:sticky md:top-0 md:flex md:h-dvh md:w-56 md:shrink-0 md:flex-col md:border-r md:border-b-0">
        <div className="flex items-center justify-between px-4 py-3">
          <span className="flex items-center gap-2 text-lg font-bold">
            <img src={`${import.meta.env.BASE_URL}favicon.svg`} alt="" className="size-8" />
            Hotspot
          </span>
          <button
            type="button"
            aria-expanded={open}
            aria-controls="menu"
            onClick={() => setOpen(!open)}
            className="min-h-11 rounded-lg border border-line px-3 font-semibold md:hidden"
          >
            Menu
          </button>
        </div>
        <div id="menu" className={`px-3 pb-3 md:flex md:flex-1 md:flex-col ${open ? '' : 'max-md:hidden'}`}>
          <nav aria-label="Main" className="space-y-1">
            {links.map(([to, label]) => (
              <NavLink
                key={to}
                to={to}
                end={to === '/'}
                onClick={() => setOpen(false)}
                className={({ isActive }) => `${item} ${isActive ? 'bg-selected text-ink' : 'text-muted'}`}
              >
                {label}
              </NavLink>
            ))}
          </nav>
          <div className="mt-3 space-y-1 border-t border-line pt-3 md:mt-auto">
            <button type="button" className={`${item} text-muted`} onClick={toggle}>
              <span aria-hidden="true" className="mr-2">
                {theme === 'dark' ? '☀' : '☾'}
              </span>
              {theme === 'dark' ? 'Light mode' : 'Dark mode'}
            </button>
            <button type="button" className={`${item} text-muted`} onClick={() => setToken(null)}>
              Log out
            </button>
          </div>
        </div>
      </header>
      <main className="min-w-0 flex-1 p-4 md:p-8">
        <Outlet />
      </main>
    </div>
  )
}
