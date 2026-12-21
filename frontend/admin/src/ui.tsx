import { useEffect, useId, useRef } from 'react'
import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode, SelectHTMLAttributes } from 'react'

export function PageTitle({ children, action }: { children: ReactNode; action?: ReactNode }) {
  return (
    <div className="mb-5 flex min-h-11 flex-wrap items-center justify-between gap-3">
      <h1 className="text-2xl font-bold">{children}</h1>
      {action}
    </div>
  )
}

export function Card({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <div className={`rounded-xl border border-line bg-surface ${className}`}>{children}</div>
}

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  kind?: 'primary' | 'secondary' | 'danger'
  small?: boolean
}

export function Button({ kind = 'primary', small, type = 'button', ...rest }: ButtonProps) {
  const colours = {
    primary: 'border-primary bg-primary text-on-primary',
    secondary: 'border-line bg-surface text-ink hover:bg-selected',
    danger: 'border-error bg-surface text-error-text hover:bg-selected',
  }[kind]
  return (
    <button
      {...rest}
      type={type}
      className={`rounded-lg border font-semibold whitespace-nowrap disabled:opacity-60 ${small ? 'min-h-8 px-3 text-sm' : 'min-h-11 px-4'} ${colours}`}
    />
  )
}

const control = 'min-h-11 w-full rounded-lg border border-line bg-surface px-3'

export function Input({ label, hint, ...rest }: InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string }) {
  const id = useId()
  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-semibold">
        {label}
      </label>
      <input {...rest} id={id} aria-describedby={hint ? `${id}-hint` : undefined} className={control} />
      {hint && (
        <p id={`${id}-hint`} className="mt-1 text-sm text-muted">
          {hint}
        </p>
      )}
    </div>
  )
}

export function Select({ label, children, ...rest }: SelectHTMLAttributes<HTMLSelectElement> & { label: string }) {
  const id = useId()
  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-semibold">
        {label}
      </label>
      <select {...rest} id={id} className={control}>
        {children}
      </select>
    </div>
  )
}

export function Problem({ error }: { error: Error | null }) {
  return error ? (
    <p role="alert" className="font-medium text-error-text">
      {error.message}
    </p>
  ) : null
}

const badgeColours: Record<string, string> = {
  ACTIVE: 'text-success-text',
  SUCCESS: 'text-success-text',
  DONE: 'text-success-text',
  FAILED: 'text-error-text',
  REVOKED: 'text-error-text',
  BLOCKED: 'text-error-text',
  PENDING: 'text-link',
  QUEUED: 'text-link',
}

/** Always shows the word, so the colour is never the only signal. */
export function Badge({ value }: { value: string }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border border-line px-2.5 py-0.5 text-sm font-semibold ${badgeColours[value] ?? 'text-muted'}`}
    >
      <span aria-hidden="true" className="size-2 rounded-full bg-current" />
      {value.charAt(0) + value.slice(1).toLowerCase()}
    </span>
  )
}

export interface Column<T> {
  title: string
  cell: (row: T) => ReactNode
  /** Numbers line up better on the right. */
  right?: boolean
}

interface TableProps<T> {
  label: string
  columns: Column<T>[]
  rows: T[] | undefined
  error: Error | null
  empty: string
}

export function Table<T extends { id: number }>({ label, columns, rows, error, empty }: TableProps<T>) {
  return (
    <Card>
      <div className="overflow-x-auto rounded-xl" tabIndex={0} role="region" aria-label={label}>
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b border-line text-muted">
              {columns.map((column) => (
                <th
                  key={column.title}
                  scope="col"
                  className={`px-4 py-3 font-semibold whitespace-nowrap ${column.right ? 'text-right' : ''}`}
                >
                  {column.title}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows?.map((row) => (
              <tr key={row.id} className="border-b border-line last:border-0 hover:bg-selected">
                {columns.map((column) => (
                  <td
                    key={column.title}
                    className={`px-4 py-2.5 whitespace-nowrap ${column.right ? 'text-right tabular-nums' : ''}`}
                  >
                    {column.cell(row)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {!rows?.length && (
        <div role="status" className="px-4 py-10 text-center text-muted">
          {error ? <Problem error={error} /> : rows ? empty : 'Loading…'}
        </div>
      )}
    </Card>
  )
}

interface PagerProps {
  page: number
  size: number | undefined
  total: number | undefined
  onChange: (page: number) => void
}

export function Pager({ page, size = 20, total = 0, onChange }: PagerProps) {
  const pages = Math.max(1, Math.ceil(total / size))
  return (
    <nav aria-label="Pages" className="mt-4 flex items-center justify-between gap-3 text-sm">
      <span className="text-muted">{total.toLocaleString('en-US')} in total</span>
      <span className="flex items-center gap-3">
        <Button kind="secondary" small disabled={page === 0} onClick={() => onChange(page - 1)}>
          Previous
        </Button>
        <span>
          Page {page + 1} of {pages}
        </span>
        <Button kind="secondary" small disabled={page + 1 >= pages} onClick={() => onChange(page + 1)}>
          Next
        </Button>
      </span>
    </nav>
  )
}

/** The browser's own dialog: it traps the focus and closes with Escape. */
export function Dialog({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  const dialog = useRef<HTMLDialogElement>(null)
  const id = useId()
  useEffect(() => dialog.current?.showModal(), [])
  return (
    <dialog
      ref={dialog}
      aria-labelledby={id}
      onClose={onClose}
      className="m-auto w-[min(28rem,calc(100vw-2rem))] rounded-xl border border-line bg-surface p-6 text-ink backdrop:bg-black/50"
    >
      <h2 id={id} className="mb-4 text-xl font-bold">
        {title}
      </h2>
      {children}
    </dialog>
  )
}

interface ConfirmProps {
  title: string
  text: string
  action: string
  busy: boolean
  error: Error | null
  onConfirm: () => void
  onClose: () => void
}

export function Confirm({ title, text, action, busy, error, onConfirm, onClose }: ConfirmProps) {
  return (
    <Dialog title={title} onClose={onClose}>
      <p className="mb-4">{text}</p>
      <Problem error={error} />
      <div className="mt-5 flex justify-end gap-3">
        <Button kind="secondary" onClick={onClose}>
          Keep it
        </Button>
        <Button kind="danger" disabled={busy} onClick={onConfirm}>
          {action}
        </Button>
      </div>
    </Dialog>
  )
}
