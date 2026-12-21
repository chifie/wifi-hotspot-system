import { useEffect, useState } from 'react'
import { ApiError, getPurchase } from '../api'
import type { Text } from '../text'
import { Button, Card, Spinner, Title } from '../ui'

const POLL_EVERY = 3_000
const ALLOW_CANCEL_AFTER = 120_000

interface Props {
  t: Text
  purchaseId: number
  onPaid: () => void
  onFailed: () => void
  onCancel: () => void
}

/** Asks the backend every 3 seconds whether the customer has approved the payment. */
export function Waiting({ t, purchaseId, onPaid, onFailed, onCancel }: Props) {
  const [offline, setOffline] = useState(false)
  const [canCancel, setCanCancel] = useState(false)

  useEffect(() => {
    let stopped = false
    let timer: ReturnType<typeof setTimeout>

    async function check() {
      try {
        const { status } = await getPurchase(purchaseId)
        if (stopped) return
        setOffline(false)
        if (status === 'SUCCESS') return onPaid()
        if (status !== 'PENDING') return onFailed()
      } catch (error) {
        if (stopped) return
        if ((error as ApiError).status === 404) return onFailed()
        setOffline(true) // the payment may still succeed, so keep asking
      }
      timer = setTimeout(check, POLL_EVERY)
    }

    void check()
    const cancelTimer = setTimeout(() => setCanCancel(true), ALLOW_CANCEL_AFTER)
    return () => {
      stopped = true
      clearTimeout(timer)
      clearTimeout(cancelTimer)
    }
  }, [purchaseId, onPaid, onFailed])

  return (
    <Card>
      <div className="space-y-5 py-4 text-center">
        <Spinner className="size-14 text-primary" />
        <Title>{t.waitingTitle}</Title>
        <p className="text-muted">{t.waitingText}</p>
        <p role="status" className="text-sm text-muted">
          {offline && t.waitingOffline}
        </p>
        {canCancel && (
          <Button secondary onClick={onCancel}>
            {t.cancel}
          </Button>
        )}
      </div>
    </Card>
  )
}
