import { drawLines, fillRing, sendWaves, useMotion } from './motion'

/** The big Wi-Fi waves behind the header. */
export function HeroWaves() {
  const ref = useMotion<SVGSVGElement>((element) => drawLines(element, 0.1))
  return (
    <svg
      ref={ref}
      viewBox="0 0 200 200"
      aria-hidden="true"
      className="pointer-events-none absolute -top-2 -right-24 size-60 text-hero-line opacity-45"
      fill="none"
      stroke="currentColor"
      strokeWidth="13"
      strokeLinecap="round"
    >
      <path data-draw pathLength={1} d="M76 136a34 34 0 0 1 48 0" />
      <path data-draw pathLength={1} d="M50 110a71 71 0 0 1 100 0" />
      <path data-draw pathLength={1} d="M24 84a108 108 0 0 1 152 0" />
      <circle cx="100" cy="162" r="9" fill="currentColor" stroke="none" />
    </svg>
  )
}

/** A phone receiving the payment request. */
export function PhoneWaves() {
  const ref = useMotion<SVGSVGElement>(sendWaves)
  return (
    <svg
      ref={ref}
      viewBox="0 0 120 120"
      aria-hidden="true"
      className="mx-auto size-36 text-primary"
      fill="none"
      stroke="currentColor"
      strokeWidth="5"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <rect x="41" y="46" width="38" height="66" rx="8" className="fill-selected" />
      <path d="M56 102h8" />
      <circle cx="54" cy="72" r="2.5" fill="currentColor" stroke="none" />
      <circle cx="60" cy="72" r="2.5" fill="currentColor" stroke="none" />
      <circle cx="66" cy="72" r="2.5" fill="currentColor" stroke="none" />
      <path data-wave d="M48 34a17 17 0 0 1 24 0" />
      <path data-wave d="M38 23a31 31 0 0 1 44 0" />
      <path data-wave d="M28 12a45 45 0 0 1 64 0" />
    </svg>
  )
}

export function StatusIcon({ kind }: { kind: 'success' | 'error' }) {
  const ref = useMotion<SVGSVGElement>((element) => drawLines(element))
  return (
    <svg
      ref={ref}
      viewBox="0 0 48 48"
      aria-hidden="true"
      className={`mx-auto size-20 ${kind === 'success' ? 'text-success' : 'text-error'}`}
      fill="none"
      stroke="currentColor"
      strokeWidth="3.5"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <circle data-draw pathLength={1} cx="24" cy="24" r="21" />
      <path data-draw pathLength={1} d={kind === 'success' ? 'M15 25l6.5 6.5L34 18' : 'M24 14v13'} />
      {kind === 'error' && <path d="M24 34v.1" />}
    </svg>
  )
}

const DAY = 86_400

/** A 24-hour dial: a quarter of the ring is 6 hours, a full ring is a day or more. */
export function TimeRing({ seconds, width, className }: { seconds: number; width: number; className: string }) {
  const fraction = Math.min(1, Math.max(0, seconds / DAY))
  const ref = useMotion<SVGSVGElement>((element) => fillRing(element, fraction))
  const radius = 50 - width / 2
  return (
    <svg ref={ref} viewBox="0 0 100 100" aria-hidden="true" className={`-rotate-90 ${className}`} fill="none">
      <circle cx="50" cy="50" r={radius} strokeWidth={width} className="stroke-line" />
      <circle
        data-ring
        cx="50"
        cy="50"
        r={radius}
        pathLength={1}
        strokeWidth={width}
        strokeLinecap={fraction > 0.01 ? 'round' : 'butt'}
        stroke="currentColor"
        strokeDasharray={`${fraction} 2`}
      />
    </svg>
  )
}
