import { useState } from 'react'
import type { WifiPackage } from '../api'
import { TimeRing } from '../art'
import { price } from '../format'
import { packageName } from '../text'
import type { Language, Text } from '../text'
import { Button, LinkButton, Problem, Title } from '../ui'

interface Props {
  t: Text
  language: Language
  packages: WifiPackage[]
  notice?: string
  onChoose: (item: WifiPackage) => void
  onAlreadyPaid: () => void
}

export function Packages({ t, language, packages, notice, onChoose, onAlreadyPaid }: Props) {
  const [chosenId, setChosenId] = useState(packages[0]?.id)
  const chosen = packages.find((item) => item.id === chosenId)

  return (
    <form
      className="space-y-5"
      onSubmit={(event) => {
        event.preventDefault()
        if (chosen) onChoose(chosen)
      }}
    >
      <div className="space-y-1">
        <Title>{t.choosePackage}</Title>
        <p className="text-muted">{t.chooseHint}</p>
      </div>
      <Problem>{notice}</Problem>
      {packages.length === 0 && <p>{t.noPackages}</p>}

      <fieldset className="space-y-3">
        <legend className="sr-only">{t.choosePackage}</legend>
        {packages.map((item) => (
          <label
            key={item.id}
            className="flex min-h-24 cursor-pointer items-center gap-3 rounded-3xl border-2 border-line bg-surface px-3.5 transition active:scale-[0.99] has-checked:border-primary has-checked:bg-selected has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-link"
          >
            <span className="relative grid size-12 shrink-0 place-items-center text-primary">
              <TimeRing seconds={item.durationMinutes * 60} width={13} className="absolute inset-0" />
              <input
                type="radio"
                name="package"
                checked={item.id === chosenId}
                onChange={() => setChosenId(item.id)}
                className="size-5 accent-link outline-none"
              />
            </span>
            <span className="flex-1 whitespace-nowrap">
              <span className="block text-lg font-bold">{packageName(item, language)}</span>
              <span className="block text-sm text-muted">
                {price(Math.round(item.priceTzs / (item.durationMinutes / 60)))}/{t.perHour}
              </span>
            </span>
            <span className="text-lg font-extrabold whitespace-nowrap">{price(item.priceTzs)}</span>
          </label>
        ))}
      </fieldset>

      <Button type="submit" disabled={!chosen}>
        {t.next}
      </Button>
      <div className="text-center">
        <LinkButton onClick={onAlreadyPaid}>{t.alreadyPaid}</LinkButton>
      </div>
    </form>
  )
}
