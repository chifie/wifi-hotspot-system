import { useState } from 'react'
import type { Text } from '../text'
import { Button, Problem } from '../ui'

/**
 * Plays the customer's phone during development: approve or refuse the payment.
 * App never shows this in the built version, and the backend only answers
 * while PAYMENT_PROVIDER=mock.
 */
export function DemoPayment({ t, purchaseId }: { t: Text; purchaseId: number }) {
  const [state, setState] = useState<'ready' | 'sent' | 'problem'>('ready')

  async function answer(success: boolean) {
    setState('sent')
    try {
      const response = await fetch(`/api/dev/payments/${purchaseId}/confirm?success=${success}`, { method: 'POST' })
      if (!response.ok) setState('problem')
    } catch {
      setState('problem')
    }
  }

  return (
    <section className="mt-5 space-y-3 rounded-2xl border-2 border-dashed border-line p-5">
      <h2 className="font-bold">{t.demoTitle}</h2>
      <p className="text-sm text-muted">{t.demoText}</p>
      <Button busy={state === 'sent'} onClick={() => void answer(true)}>
        {t.demoApprove}
      </Button>
      <Button secondary disabled={state === 'sent'} onClick={() => void answer(false)}>
        {t.demoRefuse}
      </Button>
      <Problem>{state === 'problem' && t.network}</Problem>
    </section>
  )
}
