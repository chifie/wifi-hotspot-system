import type { ReactNode } from 'react'
import { Card, StatusIcon, Title } from '../ui'

/** A full-screen problem, with buttons underneath. */
export function Message({ title, text, children }: { title: string; text: string; children?: ReactNode }) {
  return (
    <div className="space-y-5">
      <Card>
        <div className="space-y-4 py-4 text-center">
          <StatusIcon kind="error" />
          <Title>{title}</Title>
          <p className="text-muted">{text}</p>
        </div>
      </Card>
      {children}
    </div>
  )
}
