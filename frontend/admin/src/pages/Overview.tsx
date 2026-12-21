import { useQuery } from '@tanstack/react-query'
import { lazy, Suspense } from 'react'
import { getDashboard } from '../api'
import { money } from '../format'
import { Card, PageTitle, Problem } from '../ui'

// The chart library is large, so it is downloaded only when this page needs it.
const RevenueChart = lazy(() => import('./RevenueChart'))

function Stat({ label, value }: { label: string; value: string | number | undefined }) {
  return (
    <Card className="p-4">
      <p className="text-sm text-muted">{label}</p>
      <p className="mt-1 text-2xl font-bold">{value ?? '–'}</p>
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
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-5">
        <Stat label="Active sessions" value={totals?.activeSessions} />
        <Stat label="Devices online" value={totals?.devicesOnline} />
        <Stat label="Total devices" value={totals?.totalDevices} />
        <Stat label="Revenue today" value={totals && money(totals.revenueToday)} />
        <Stat label="Revenue this month" value={totals && money(totals.revenueThisMonth)} />
      </div>
      <Card className="mt-4 p-4">
        <h2 className="mb-3 font-bold">Revenue, last 30 days (TZS)</h2>
        <Suspense fallback={<div className="h-64" />}>{data && <RevenueChart days={data.last30Days} />}</Suspense>
      </Card>
    </>
  )
}
