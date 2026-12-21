import { useState } from 'react'
import { ApiError, restore } from '../api'
import { cleanPhone } from '../format'
import type { Text } from '../text'
import { Button, Field, LinkButton, Problem, Title } from '../ui'

interface Props {
  t: Text
  mac: string
  onRestored: () => void
  onBack: () => void
}

const problems: Record<number, keyof Text> = {
  400: 'notFound',
  403: 'blocked',
  404: 'notFound',
  409: 'alreadyActive',
  429: 'tooMany',
}

/** For phones that changed their MAC address and are asked to pay again. */
export function Restore({ t, mac, onRestored, onBack }: Props) {
  const [phone, setPhone] = useState('')
  const [transaction, setTransaction] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [problem, setProblem] = useState<keyof Text | null>(null)
  const [busy, setBusy] = useState(false)
  const cleaned = cleanPhone(phone)

  async function submit() {
    setSubmitted(true)
    setProblem(null)
    if (!cleaned || !transaction.trim()) return

    setBusy(true)
    try {
      await restore(mac, cleaned, transaction.trim())
      onRestored()
    } catch (error) {
      setProblem(problems[(error as ApiError).status] ?? 'network')
      setBusy(false)
    }
  }

  return (
    <form
      noValidate
      className="space-y-5"
      onSubmit={(event) => {
        event.preventDefault()
        void submit()
      }}
    >
      <div className="space-y-1">
        <Title>{t.alreadyPaid}</Title>
        <p className="text-muted">{t.restoreText}</p>
      </div>
      <Field
        label={t.phone}
        error={submitted && !cleaned ? t.phoneInvalid : null}
        type="tel"
        autoComplete="tel"
        placeholder="07XX XXX XXX"
        value={phone}
        onChange={(event) => setPhone(event.target.value)}
      />
      <Field
        label={t.transaction}
        hint={t.transactionHint}
        error={submitted && !transaction.trim() ? t.required : null}
        autoComplete="off"
        autoCapitalize="characters"
        spellCheck={false}
        maxLength={100}
        value={transaction}
        onChange={(event) => setTransaction(event.target.value)}
      />
      <Problem>{problem && t[problem]}</Problem>
      <Button type="submit" busy={busy}>
        {t.restoreButton}
      </Button>
      <div className="text-center">
        <LinkButton onClick={onBack} disabled={busy}>
          {t.back}
        </LinkButton>
      </div>
    </form>
  )
}
