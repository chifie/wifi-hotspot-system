import { useEffect, useId, useRef } from 'react'
import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode } from 'react'

export function Card({ children }: { children: ReactNode }) {
  return <section className="rounded-2xl border border-line bg-surface p-5">{children}</section>
}

/** Takes the focus when a screen opens, so screen readers announce the change. */
export function Title({ children }: { children: ReactNode }) {
  const heading = useRef<HTMLHeadingElement>(null)
  useEffect(() => heading.current?.focus(), [])
  return (
    <h1 ref={heading} tabIndex={-1} className="text-2xl font-bold outline-none">
      {children}
    </h1>
  )
}

export function Spinner({ className = 'size-5' }: { className?: string }) {
  return (
    <span
      aria-hidden="true"
      className={`inline-block animate-spin rounded-full border-3 border-current border-t-transparent ${className}`}
    />
  )
}

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  busy?: boolean
  secondary?: boolean
}

export function Button({ busy, secondary, children, disabled, type = 'button', ...rest }: ButtonProps) {
  const colours = secondary ? 'border border-line bg-surface text-ink' : 'bg-primary text-on-primary'
  return (
    <button
      {...rest}
      type={type}
      disabled={disabled || busy}
      aria-busy={busy}
      className={`flex min-h-13 w-full items-center justify-center gap-2 rounded-xl px-4 text-lg font-semibold active:opacity-80 disabled:opacity-60 ${colours}`}
    >
      {busy && <Spinner />}
      {children}
    </button>
  )
}

export function LinkButton(props: ButtonHTMLAttributes<HTMLButtonElement>) {
  return (
    <button type="button" {...props} className="min-h-12 px-2 font-semibold text-link underline underline-offset-4" />
  )
}

interface FieldProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string
  hint?: string
  error?: string | null
}

export function Field({ label, hint, error, ...rest }: FieldProps) {
  const id = useId()
  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block font-semibold">
        {label}
      </label>
      <input
        {...rest}
        id={id}
        aria-invalid={Boolean(error)}
        aria-describedby={`${id}-hint ${id}-error`}
        className={`min-h-13 w-full rounded-xl border bg-surface px-4 text-lg placeholder:text-muted ${error ? 'border-error' : 'border-line'}`}
      />
      <p id={`${id}-hint`} className="mt-1.5 text-sm text-muted">
        {hint}
      </p>
      <p id={`${id}-error`} role="alert" className="text-sm font-medium text-error-text">
        {error}
      </p>
    </div>
  )
}

export function Problem({ children }: { children: ReactNode }) {
  return (
    <p role="alert" className="font-medium text-error-text empty:hidden">
      {children}
    </p>
  )
}

export function StatusIcon({ kind }: { kind: 'success' | 'error' }) {
  return (
    <svg
      viewBox="0 0 48 48"
      aria-hidden="true"
      className={`mx-auto size-16 ${kind === 'success' ? 'text-success' : 'text-error'}`}
      fill="none"
      stroke="currentColor"
      strokeWidth="3.5"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <circle cx="24" cy="24" r="21" />
      <path d={kind === 'success' ? 'M15 25l6.5 6.5L34 18' : 'M24 14v13M24 34v.1'} />
    </svg>
  )
}
