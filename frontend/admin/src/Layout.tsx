import { useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router'
import { Icon } from './Icon'
import { riseIn, useMotion } from './motion'
import { setToken } from './session'
import { ThemeButton } from './ThemeButton'

const links = [
  ['/', 'Overview', 'overview'],
  ['/sessions', 'Sessions', 'sessions'],
  ['/devices', 'Devices', 'devices'],
  ['/payments', 'Payments', 'payments'],
  ['/packages', 'Packages', 'packages'],
  ['/gateway', 'Gateway', 'gateway'],
] as const

const item = 'flex min-h-12 w-full items-center gap-3 rounded-xl px-3.5 text-left font-semibold transition-colors'
const quiet = 'text-muted hover:bg-selected hover:text-ink'

/** Each page rises into place when it opens. */
function PageArea() {
  const ref = useMotion<HTMLDivElement>(riseIn)
  return (
    <div ref={ref} className="mx-auto max-w-7xl">
      <Outlet />
    </div>
  )
}

export function Layout() {
  const [open, setOpen] = useState(false)
  const { pathname } = useLocation()

  return (
    <div className="min-h-dvh md:flex">
      <header className="border-b border-line bg-surface md:sticky md:top-0 md:flex md:h-dvh md:w-64 md:shrink-0 md:flex-col md:border-r md:border-b-0">
        <div className="flex items-center gap-2.5 px-4 py-4">
          <img src={`${import.meta.env.BASE_URL}favicon.svg`} alt="" className="size-10" />
          <span className="flex-1 text-xl font-extrabold tracking-tight">Hotspot</span>
          <ThemeButton />
          <button
            type="button"
            aria-label="Menu"
            aria-expanded={open}
            aria-controls="menu"
            onClick={() => setOpen(!open)}
            className="grid size-11 place-items-center rounded-full border border-line md:hidden"
          >
            <Icon name="menu" />
          </button>
        </div>
        <div id="menu" className={`px-3 pb-4 md:flex md:flex-1 md:flex-col ${open ? '' : 'max-md:hidden'}`}>
          <nav aria-label="Main" className="space-y-1">
            {links.map(([to, label, icon]) => (
              <NavLink
                key={to}
                to={to}
                end={to === '/'}
                onClick={() => setOpen(false)}
                className={({ isActive }) => `${item} ${isActive ? 'bg-primary text-on-primary' : quiet}`}
              >
                <Icon name={icon} />
                {label}
              </NavLink>
            ))}
          </nav>
          <div className="mt-3 border-t border-line pt-3 md:mt-auto">
            <button type="button" className={`${item} ${quiet}`} onClick={() => setToken(null)}>
              <Icon name="logout" />
              Log out
            </button>
          </div>
        </div>
      </header>
      <main className="min-w-0 flex-1 p-4 md:p-8">
        <PageArea key={pathname} />
      </main>
    </div>
  )
}
