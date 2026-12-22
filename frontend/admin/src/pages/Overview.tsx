import { useQuery } from '@tanstack/react-query'
import { lazy, Suspense } from 'react'
import { getDashboard } from '../api'
import { CountUp } from '../CountUp'
import { money } from '../format'
import { Icon } from '../Icon'
import type { IconName } from '../Icon'
import { Card, PageTitle, Problem } from '../ui'
import { Waves } from '../Waves'

// The chart library is large, so it is downloaded only when this page needs it.
const RevenueChart = lazy(() => import('./RevenueChart'))

function Stat({ label, icon, value }: { label: string; icon: IconName; value: number | undefined }) {
  return (
    <Card className="flex flex-col justify-between gap-3 p-4 sm:p-5">
      <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-selected text-link">
        <Icon name={icon} />
      </span>
      <div>
        <p className="text-3xl font-extrabold tracking-tight">
          <CountUp value={value} />
        </p>
        <p className="text-sm text-muted">{label}</p>
      </div>
    </Card>
  )
}

export function Overview() {
  const { data, error } = useQuery({ queryKey: ['dashboard'], queryFn: getDashboard, refetchInterval: 30_000 })
  const totals = data?.totals

  return (
    <>
      <PageTitle>Overview</PageTitle>
      <Problem error={error} />
      <div className="grid grid-cols-3 gap-3 sm:gap-4 lg:grid-cols-[2fr_1fr_1fr_1fr]">
        <section className="relative overflow-hidden rounded-2xl bg-hero p-6 text-on-hero shadow-soft col-span-3 lg:col-span-1">
          <Waves className="-right-10 -bottom-12 w-56 opacity-45" />
          <p className="font-semibold">Revenue today</p>
          <p className="mt-1 text-4xl font-extrabold tracking-tight">
            <CountUp value={totals?.revenueToday} format={money} />
          </p>
          <p className="mt-6 text-sm font-semibold">Revenue this month</p>
          <p className="text-xl font-extrabold">
            <CountUp value={totals?.revenueThisMonth} format={money} />
          </p>
        </section>
        <Stat label="Active sessions" icon="sessions" value={totals?.activeSessions} />
        <Stat label="Devices online" icon="gateway" value={totals?.devicesOnline} />
        <Stat label="Total devices" icon="devices" value={totals?.totalDevices} />
      </div>
      <Card className="mt-4 p-5">
        <h2 className="mb-4 text-lg font-bold">Revenue, last 30 days (TZS)</h2>
        <Suspense fallback={<div className="h-72" />}>{data && <RevenueChart days={data.last30Days} />}</Suspense>
      </Card>
    </>
  )
}
