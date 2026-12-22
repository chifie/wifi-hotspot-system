import { useEffect, useId, useRef } from 'react'
import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode } from 'react'

/** Takes the focus when a screen opens, so screen readers announce the change. */
export function Title({ children }: { children: ReactNode }) {
  const heading = useRef<HTMLHeadingElement>(null)
  useEffect(() => heading.current?.focus({ preventScroll: true }), [])
  return (
    <h1 ref={heading} tabIndex={-1} className="text-2xl font-extrabold tracking-tight text-balance outline-none">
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
  const colours = secondary ? 'border-2 border-line bg-surface text-ink' : 'bg-primary text-on-primary shadow-soft'
  return (
    <button
      {...rest}
      type={type}
      disabled={disabled || busy}
      aria-busy={busy}
      className={`flex min-h-14 w-full items-center justify-center gap-2 rounded-2xl px-4 text-lg font-bold transition active:scale-[0.98] disabled:opacity-60 ${colours}`}
    >
      {busy && <Spinner />}
      {children}
    </button>
  )
}

export function LinkButton(props: ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button type="button" {...props} className="min-h-12 px-2 font-bold text-link underline underline-offset-4" />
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
      <label htmlFor={id} className="mb-1.5 block font-bold">
        {label}
      </label>
      <input
        {...rest}
        id={id}
        aria-invalid={Boolean(error)}
        aria-describedby={`${id}-hint ${id}-error`}
        className={`min-h-14 w-full rounded-2xl border-2 bg-surface px-4 text-lg placeholder:text-muted ${error ? 'border-error' : 'border-line'}`}
      />
      <p id={`${id}-hint`} className="mt-1.5 text-sm text-muted">
        {hint}
      </p>
      <p id={`${id}-error`} role="alert" className="text-sm font-semibold text-error-text">
        {error}
      </p>
    </div>
  )
}

export function Problem({ children }: { children: ReactNode }) {
  return (
    <p role="alert" className="font-semibold text-error-text empty:hidden">
      {children}
    </p>
  )
}
