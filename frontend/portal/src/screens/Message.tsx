import type { ReactNode } from 'react'
import { StatusIcon } from '../art'
import { Title } from '../ui'

/** A full-screen problem, with buttons underneath. */
export function Message({ title, text, children }: { title: string; text: string; children?: ReactNode }) {
  return (
    <div className="space-y-5 pt-2 text-center">
      <StatusIcon kind="error" />
      <Title>{title}</Title>
      <p className="text-muted">{text}</p>
      {children}
    </div>
  )
}
