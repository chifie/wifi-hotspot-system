import { drawLines, useMotion } from './motion'

/** The hotspot's own mark: Wi-Fi waves, drawn when the page opens. */
export function Waves({ className }: { className: string }) {
  const ref = useMotion<SVGSVGElement>((element) => drawLines(element, 0.15))
  return (
    <svg
      ref={ref}
      viewBox="0 0 200 180"
      aria-hidden="true"
      className={`pointer-events-none absolute text-hero-line ${className}`}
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
