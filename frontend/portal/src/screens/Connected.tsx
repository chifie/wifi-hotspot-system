import { useEffect, useState } from 'react'
import { countdown, endTime } from '../format'
import type { Language, Text } from '../text'
import { Button, Card, StatusIcon, Title } from '../ui'

interface Props {
  t: Text
  language: Language
  /** By this phone's own clock, so a phone with the wrong time still counts correctly. */
  endsAt: number
  packageLabel?: string
  onAddTime: () => void
  onTimeUp: () => void
}

export function Connected({ t, language, endsAt, packageLabel, onAddTime, onTimeUp }: Props) {
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    const timer = setInterval(() => {
      setNow(Date.now())
      if (Date.now() >= endsAt) {
        clearInterval(timer)
        onTimeUp()
      }
    }, 1_000)
    return () => clearInterval(timer)
  }, [endsAt, onTimeUp])

  return (
    <div className="space-y-5">
      <Card>
        <div className="space-y-4 py-2 text-center">
          <StatusIcon kind="success" />
          <Title>{t.connectedTitle}</Title>
          <p className="text-muted">{t.connectedText}</p>
          <div>
            <p className="text-sm text-muted">{t.timeLeft}</p>
            <p role="timer" className="text-5xl font-bold text-success tabular-nums">
              {countdown((endsAt - now) / 1_000)}
            </p>
          </div>
          <dl className="space-y-2 border-t border-line pt-4 text-left">
            {packageLabel && (
              <div className="flex justify-between gap-4">
                <dt className="text-muted">{t.package}</dt>
                <dd className="font-semibold">{packageLabel}</dd>
              </div>
            )}
            <div className="flex justify-between gap-4">
              <dt className="text-muted">{t.endsAt}</dt>
              <dd className="text-right font-semibold">{endTime(new Date(endsAt), new Date(now), language)}</dd>
            </div>
          </dl>
        </div>
      </Card>
      <Button secondary onClick={onAddTime}>
        {t.addTime}
      </Button>
    </div>
  )
}
