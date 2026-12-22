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

/** Wi-Fi waves leaving again and again, while we wait. */
export function sendWaves(element: Element) {
  gsap
    .timeline({ repeat: -1, repeatDelay: 0.3 })
    .fromTo(
      element.querySelectorAll('[data-wave]'),
      { opacity: 0.15 },
      { opacity: 1, duration: 0.35, stagger: 0.25, ease: 'power1.out' },
    )
    .to(element.querySelectorAll('[data-wave]'), { opacity: 0.15, duration: 0.5 }, '+=0.25')
}

/** The time ring fills up from empty. fraction is how full it ends. */
export function fillRing(element: Element, fraction: number) {
  gsap.from(element.querySelectorAll('[data-ring]'), {
    strokeDashoffset: fraction,
    duration: 1.1,
    delay: 0.2,
    ease: 'power3.out',
    clearProps: 'strokeDashoffset',
  })
}
