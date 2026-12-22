import { useEffect, useState } from 'react'
import { TimeRing } from '../art'
import { countdown, endTime } from '../format'
import type { Language, Text } from '../text'
import { Button, Title } from '../ui'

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

  const secondsLeft = (endsAt - now) / 1_000

  return (
    <div className="space-y-5 text-center">
      <div>
        <Title>{t.connectedTitle}</Title>
        <p className="mt-1 text-muted">{t.connectedText}</p>
      </div>
      <div className="relative mx-auto grid size-60 place-items-center text-success">
        <TimeRing seconds={secondsLeft} width={7} className="absolute inset-0" />
        <div>
          <p className="text-sm font-semibold text-muted">{t.timeLeft}</p>
          <p role="timer" className="text-[2.6rem] leading-tight font-extrabold tracking-tight tabular-nums">
            {countdown(secondsLeft)}
          </p>
        </div>
      </div>
      <dl className="space-y-2 rounded-2xl bg-selected px-4 py-3 text-left">
        {packageLabel && (
          <div className="flex justify-between gap-4">
            <dt className="text-muted">{t.package}</dt>
            <dd className="font-bold">{packageLabel}</dd>
          </div>
        )}
        <div className="flex justify-between gap-4">
          <dt className="shrink-0 text-muted">{t.endsAt}</dt>
          <dd className="text-right font-bold">{endTime(new Date(endsAt), new Date(now), language)}</dd>
        </div>
      </dl>
      <Button secondary onClick={onAddTime}>
        {t.addTime}
      </Button>
    </div>
  )
}
