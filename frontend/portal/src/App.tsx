import { useCallback, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { getPackages, getStatus } from './api'
import type { WifiPackage } from './api'
import { forgetPurchase, macFromUrl, rememberedPurchase, rememberPurchase } from './device'
import { Header } from './Header'
import { riseIn, useMotion } from './motion'
import { Connected } from './screens/Connected'
import { DemoPayment } from './screens/DemoPayment'
import { Message } from './screens/Message'
import { Packages } from './screens/Packages'
import { Pay } from './screens/Pay'
import { Restore } from './screens/Restore'
import { Waiting } from './screens/Waiting'
import { packageName, texts } from './text'
import type { Language } from './text'
import { Button, LinkButton, Spinner } from './ui'

/** The white sheet every screen sits on. A new screen brings a new sheet, with its own entrance. */
function Panel({ children }: { children: ReactNode }) {
  const ref = useMotion<HTMLDivElement>((element) => {
    if (element.firstElementChild) riseIn(element.firstElementChild)
  })
  return (
    <div ref={ref} className="rounded-3xl border border-line bg-surface p-5 shadow-soft">
      {children}
    </div>
  )
}

/** Exactly one screen is open at a time, and each carries only the data it needs. */
type Screen =
  | { name: 'loading' }
  | { name: 'offline' }
  | { name: 'packages'; timeIsUp?: boolean }
  | { name: 'pay'; item: WifiPackage }
  | { name: 'waiting'; purchaseId: number }
  | { name: 'connected'; endsAt: number }
  | { name: 'restore' }
  | { name: 'failed' }

export default function App() {
  const [mac] = useState(() => macFromUrl(window.location.search))
  const [language, setLanguage] = useState<Language>('sw')
  const [packages, setPackages] = useState<WifiPackage[]>([])
  const [bought, setBought] = useState<WifiPackage>()
  const [screen, setScreen] = useState<Screen>({ name: 'loading' })
  const t = texts[language]

  useEffect(() => {
    document.documentElement.lang = language
  }, [language])

  /** Decides the right screen from what the backend knows about this device. */
  const refresh = useCallback(
    async (timeIsUp = false) => {
      if (!mac) return
      try {
        const [status, list] = await Promise.all([getStatus(mac), getPackages()])
        setPackages(list)
        const purchaseId = rememberedPurchase()
        if (purchaseId) setScreen({ name: 'waiting', purchaseId })
        else if (status.active) setScreen({ name: 'connected', endsAt: Date.now() + status.remainingSeconds * 1_000 })
        else setScreen({ name: 'packages', timeIsUp })
      } catch {
        setScreen({ name: 'offline' })
      }
    },
    [mac],
  )

  useEffect(() => {
    // The first screen depends on the backend, so it can only be chosen after mounting.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void refresh()
  }, [refresh])

  const paid = useCallback(() => {
    forgetPurchase()
    void refresh()
  }, [refresh])

  const failed = useCallback(() => {
    forgetPurchase()
    setScreen({ name: 'failed' })
  }, [])

  const timeUp = useCallback(() => void refresh(true), [refresh])

  const retry = () => {
    setScreen({ name: 'loading' })
    void refresh()
  }

  function content() {
    if (!mac) return <Message title={t.noDeviceTitle} text={t.noDeviceText} />
    switch (screen.name) {
      case 'loading':
        return (
          <p role="status" className="flex justify-center gap-3 py-16 text-muted">
            <Spinner /> {t.loading}
          </p>
        )
      case 'offline':
        return (
          <Message title={t.offlineTitle} text={t.offlineText}>
            <Button onClick={retry}>{t.tryAgain}</Button>
          </Message>
        )
      case 'packages':
        return (
          <Packages
            t={t}
            language={language}
            packages={packages}
            notice={screen.timeIsUp ? t.timeIsUp : undefined}
            onChoose={(item) => setScreen({ name: 'pay', item })}
            onAlreadyPaid={() => setScreen({ name: 'restore' })}
          />
        )
      case 'pay':
        return (
          <Pay
            t={t}
            language={language}
            mac={mac}
            item={screen.item}
            onBack={() => setScreen({ name: 'packages' })}
            onStarted={(purchaseId) => {
              rememberPurchase(purchaseId)
              setBought(screen.item)
              setScreen({ name: 'waiting', purchaseId })
            }}
          />
        )
      case 'waiting':
        return (
          <>
            <Waiting t={t} purchaseId={screen.purchaseId} onPaid={paid} onFailed={failed} onCancel={paid} />
            {import.meta.env.DEV && <DemoPayment t={t} purchaseId={screen.purchaseId} />}
          </>
        )
      case 'connected':
        return (
          <Connected
            t={t}
            language={language}
            endsAt={screen.endsAt}
            packageLabel={bought && packageName(bought, language)}
            onAddTime={() => setScreen({ name: 'packages' })}
            onTimeUp={timeUp}
          />
        )
      case 'restore':
        return <Restore t={t} mac={mac} onRestored={retry} onBack={() => setScreen({ name: 'packages' })} />
      case 'failed':
        return (
          <Message title={t.failedTitle} text={t.failedText}>
            <Button onClick={retry}>{t.tryAgain}</Button>
            <div className="text-center">
              <LinkButton onClick={() => setScreen({ name: 'restore' })}>{t.alreadyPaid}</LinkButton>
            </div>
          </Message>
        )
    }
  }

  return (
    <div className="min-h-dvh pb-8">
      <Header t={t} language={language} onLanguage={setLanguage} />
      <main className="relative mx-auto -mt-16 max-w-md px-4">
        <Panel key={screen.name}>{content()}</Panel>
      </main>
    </div>
  )
}
