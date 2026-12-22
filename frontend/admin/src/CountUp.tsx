import { useRef } from 'react'
import { countTo, useMotion } from './motion'

const plain = (value: number) => value.toLocaleString('en-US')

/** Counts from the last value to the new one, so a change is easy to notice. */
export function CountUp({ value, format = plain }: { value: number | undefined; format?: (value: number) => string }) {
  const shown = useRef(0)
  const ref = useMotion<HTMLSpanElement>((element) => {
    if (value === undefined) return
    countTo(element, shown.current, value, format)
    shown.current = value
  }, value)
  return (
    <span ref={ref} className="tabular-nums">
      {value === undefined ? '–' : format(value)}
    </span>
  )
}
