import { HeroWaves } from './art'
import type { Language, Text } from './text'
import { useTheme } from './theme'

interface Props {
  t: Text
  language: Language
  onLanguage: (language: Language) => void
}

export function Header({ t, language, onLanguage }: Props) {
  const { theme, toggle } = useTheme()
  return (
    <header className="relative overflow-hidden bg-hero pb-24 text-on-hero">
      <HeroWaves />
      <div className="relative mx-auto max-w-md px-4">
        <div className="flex items-center justify-between py-3">
          <span className="text-lg font-extrabold tracking-tight">Wi-Fi Hotspot</span>
          <span className="flex items-center gap-2">
            <button
              type="button"
              onClick={toggle}
              aria-label={theme === 'dark' ? t.lightMode : t.darkMode}
              title={theme === 'dark' ? t.lightMode : t.darkMode}
              className="grid size-12 place-items-center rounded-full bg-surface text-ink shadow-soft transition active:scale-90"
            >
              <svg
                viewBox="0 0 24 24"
                aria-hidden="true"
                className="size-6"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                {theme === 'dark' ? (
                  <path d="M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8ZM12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
                ) : (
                  <path d="M20.5 14.2A8.5 8.5 0 0 1 9.8 3.5a8.5 8.5 0 1 0 10.7 10.7Z" />
                )}
              </svg>
            </button>
            <span className="flex rounded-full bg-surface p-1 shadow-soft">
              {(['sw', 'en'] as const).map((code) => (
                <button
                  key={code}
                  type="button"
                  aria-pressed={language === code}
                  aria-label={code === 'sw' ? 'Kiswahili' : 'English'}
                  onClick={() => onLanguage(code)}
                  className={`h-10 min-w-11 rounded-full text-sm font-bold transition-colors ${language === code ? 'bg-primary text-on-primary' : 'text-muted'}`}
                >
                  {code.toUpperCase()}
                </button>
              ))}
            </span>
          </span>
        </div>
        <p className="max-w-60 pt-4 text-2xl leading-tight font-extrabold">{t.tagline}</p>
      </div>
    </header>
  )
}
