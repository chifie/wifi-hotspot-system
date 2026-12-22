import { useGSAP } from '@gsap/react'
import gsap from 'gsap'
import { useRef } from 'react'

gsap.registerPlugin(useGSAP)

/** People can ask their device for less movement. Then nothing is animated. */
export function wantsCalm(): boolean {
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

/** Runs a GSAP animation on one element, and cleans it up when the element goes away. */
export function useMotion<T extends Element>(play: (element: T) => void, key?: unknown) {
  const ref = useRef<T>(null)
  useGSAP(
    () => {
      if (ref.current && !wantsCalm()) play(ref.current)
    },
    { scope: ref, dependencies: [key], revertOnUpdate: true },
  )
  return ref
}

/** The parts of a screen rise into place one after another. */
export function riseIn(element: Element) {
  gsap.from(element.children, {
    y: 18,
    opacity: 0,
    duration: 0.45,
    stagger: 0.06,
    ease: 'power2.out',
    clearProps: 'transform,opacity',
  })
}

/** Draws lines as if by a pen. The paths need pathLength={1}. */
export function drawLines(element: Element, delay = 0) {
  gsap.fromTo(
    element.querySelectorAll('[data-draw]'),
    { strokeDasharray: 1, strokeDashoffset: 1 },
    { strokeDashoffset: 0, duration: 0.6, stagger: 0.18, delay, ease: 'power2.inOut' },
  )
}

/** A number that counts up to its new value. */
export function countTo(element: Element, from: number, to: number, format: (value: number) => string) {
  const current = { value: from }
  gsap.to(current, {
    value: to,
    duration: 0.9,
    ease: 'power2.out',
    onUpdate: () => {
      element.textContent = format(Math.round(current.value))
    },
  })
}
