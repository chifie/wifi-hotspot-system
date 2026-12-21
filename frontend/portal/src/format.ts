import type { Language } from './text'

export const price = (tzs: number) => `TZS ${tzs.toLocaleString('en-US')}`

/** Returns the number without spaces, or null when it is not a Tanzanian mobile number. */
export function cleanPhone(input: string): string | null {
  const phone = input.replace(/[\s-]/g, '')
  return /^(\+?255|0)[67]\d{8}$/.test(phone) ? phone : null
}

/** 21582 becomes 05:59:42. */
export function countdown(totalSeconds: number): string {
  const seconds = Math.max(0, Math.floor(totalSeconds))
  return [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60]
    .map((part) => String(part).padStart(2, '0'))
    .join(':')
}

/** Swahili clock hours start at sunrise, so 18:30 is "saa 12:30 jioni". */
export function clockTime(date: Date, language: Language): string {
  const hour = date.getHours()
  const minutes = String(date.getMinutes()).padStart(2, '0')
  if (language === 'en') return `${String(hour).padStart(2, '0')}:${minutes}`

  const period =
    hour < 4 || hour >= 19 ? 'usiku'
    : hour < 6 ? 'alfajiri'
    : hour < 12 ? 'asubuhi'
    : hour < 16 ? 'mchana'
    : 'jioni'
  return `saa ${(hour + 6) % 12 || 12}:${minutes} ${period}`
}

export function endTime(end: Date, now: Date, language: Language): string {
  const midnight = (date: Date) => new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime()
  const days = Math.round((midnight(end) - midnight(now)) / 86_400_000)
  const names = language === 'sw' ? ['leo', 'kesho'] : ['today', 'tomorrow']
  return `${names[days] ?? `${end.getDate()}/${end.getMonth() + 1}`}, ${clockTime(end, language)}`
}
