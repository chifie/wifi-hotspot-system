import { useQuery } from '@tanstack/react-query'
import { getGateway } from '../api'
import { ago, dateTime } from '../format'
import { Badge, Card, PageTitle, Table } from '../ui'

/** The agent calls every 5 to 10 seconds, so a minute of silence means trouble. */
const SILENT_AFTER = 60_000

export function Gateway() {
  const { data, error, dataUpdatedAt } = useQuery({
    queryKey: ['gateway'],
    queryFn: getGateway,
    refetchInterval: 10_000,
  })
  const connected = Boolean(
    data?.lastCheckIn && dataUpdatedAt - new Date(data.lastCheckIn).getTime() < SILENT_AFTER,
  )

  return (
    <>
      <PageTitle>Gateway</PageTitle>
      {data && !connected && (
        <div role="alert" className="mb-4 rounded-xl border-2 border-error bg-surface p-4">
          <p className="font-bold text-error-text">Router disconnected</p>
          <p>New customers cannot get online until the router contacts the backend again.</p>
        </div>
      )}
      <div className="mb-4 grid gap-3 sm:grid-cols-2 lg:max-w-2xl">
        <Card className="p-4">
          <p className="text-sm text-muted">Last check-in</p>
          <p className="mt-1 text-2xl font-bold">
            {data ? (data.lastCheckIn ? ago(data.lastCheckIn, dataUpdatedAt) : 'Never') : '–'}
          </p>
        </Card>
        <Card className="p-4">
          <p className="text-sm text-muted">Commands waiting</p>
          <p className="mt-1 text-2xl font-bold">{data?.queuedCommands ?? '–'}</p>
        </Card>
      </div>
      <h2 className="mb-3 font-bold">Latest commands</h2>
      <Table
        label="Latest commands"
        rows={data?.latestCommands}
        error={error}
        empty="No commands yet."
        columns={[
          { title: 'Type', cell: (row) => (row.type === 'AUTH' ? 'AUTH (let in)' : 'DEAUTH (cut off)') },
          { title: 'MAC', cell: (row) => <code>{row.mac}</code> },
          { title: 'Minutes', right: true, cell: (row) => row.minutes ?? '–' },
          { title: 'Status', cell: (row) => <Badge value={row.status} /> },
          { title: 'Created', cell: (row) => dateTime(row.createdAt) },
          { title: 'Finished', cell: (row) => dateTime(row.executedAt) },
        ]}
      />
    </>
  )
}
