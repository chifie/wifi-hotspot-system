import { useState } from 'react'
import { ApiError, buy } from '../api'
import type { WifiPackage } from '../api'
import { cleanPhone, price } from '../format'
import { packageName } from '../text'
import type { Language, Text } from '../text'
import { Button, Field, LinkButton, Problem, Title } from '../ui'

interface Props {
  t: Text
  language: Language
  mac: string
  item: WifiPackage
  onStarted: (purchaseId: number) => void
  onBack: () => void
}

const problems: Record<number, keyof Text> = {
  403: 'blocked',
  404: 'packageGone',
  429: 'tooMany',
  502: 'paymentNotStarted',
}

export function Pay({ t, language, mac, item, onStarted, onBack }: Props) {
  const [phone, setPhone] = useState('')
  const [invalid, setInvalid] = useState(false)
  const [problem, setProblem] = useState<keyof Text | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit() {
    const cleaned = cleanPhone(phone)
    setInvalid(!cleaned)
    setProblem(null)
    if (!cleaned) return

    setBusy(true)
    try {
      onStarted((await buy(mac, item.id, cleaned)).id)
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
      <Title>{t.payTitle}</Title>
      <div className="rounded-2xl bg-selected px-4 py-3">
        <div className="flex items-center justify-between gap-3">
          <p>
            <span className="block text-lg font-bold">{packageName(item, language)}</span>
            <span className="text-muted">{price(item.priceTzs)}</span>
          </p>
          <LinkButton onClick={onBack} disabled={busy}>
            {t.change}
          </LinkButton>
        </div>
      </div>
      <Field
        label={t.phone}
        hint={t.networks}
        error={invalid ? t.phoneInvalid : null}
        type="tel"
        autoComplete="tel"
        placeholder="07XX XXX XXX"
        value={phone}
        onChange={(event) => {
          setPhone(event.target.value)
          setInvalid(false)
        }}
      />
      <Problem>{problem && t[problem]}</Problem>
      <Button type="submit" busy={busy}>
        {t.pay} {price(item.priceTzs)}
      </Button>
    </form>
  )
}
