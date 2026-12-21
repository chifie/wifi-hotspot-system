import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { getDevices, setBlocked } from '../api'
import type { Device } from '../api'
import { bytes, dateTime } from '../format'
import { Badge, Button, Confirm, PageTitle, Pager, Problem, Table } from '../ui'

export function Devices() {
  const [page, setPage] = useState(0)
  const [blocking, setBlocking] = useState<Device | null>(null)
  const client = useQueryClient()
  const { data, error } = useQuery({
    queryKey: ['devices', page],
    queryFn: () => getDevices(page),
    placeholderData: keepPreviousData,
    refetchInterval: 30_000,
  })
  const change = useMutation({
    mutationFn: ({ id, blocked }: { id: number; blocked: boolean }) => setBlocked(id, blocked),
    onSuccess: async () => {
      await client.invalidateQueries()
      setBlocking(null)
    },
  })

  return (
    <>
      <PageTitle>Devices</PageTitle>
      {!blocking && <Problem error={change.error} />}
      <Table
        label="Devices"
        rows={data?.items}
        error={error}
        empty="No device has joined yet."
        columns={[
          { title: 'MAC', cell: (row) => <code>{row.mac}</code> },
          { title: 'Phone', cell: (row) => row.phone ?? '–' },
          { title: 'First seen', cell: (row) => dateTime(row.firstSeen) },
          { title: 'Last seen', cell: (row) => dateTime(row.lastSeen) },
          { title: 'Total data', right: true, cell: (row) => bytes(row.totalBytes) },
          { title: 'State', cell: (row) => <Badge value={row.blocked ? 'BLOCKED' : 'ALLOWED'} /> },
          {
            title: 'Action',
            cell: (row) =>
              row.blocked ? (
                <Button
                  kind="secondary"
                  small
                  aria-label={`Unblock ${row.mac}`}
                  disabled={change.isPending}
                  onClick={() => change.mutate({ id: row.id, blocked: false })}
                >
                  Unblock
                </Button>
              ) : (
                <Button
                  kind="danger"
                  small
                  aria-label={`Block ${row.mac}`}
                  onClick={() => {
                    change.reset()
                    setBlocking(row)
                  }}
                >
                  Block
                </Button>
              ),
          },
        ]}
      />
      <Pager page={page} size={data?.size} total={data?.total} onChange={setPage} />

      {blocking && (
        <Confirm
          title="Block this device?"
          text={`${blocking.mac} will lose internet access and cannot buy a package. Time it has already paid for keeps running.`}
          action="Block device"
          busy={change.isPending}
          error={change.error}
          onConfirm={() => change.mutate({ id: blocking.id, blocked: true })}
          onClose={() => setBlocking(null)}
        />
      )}
    </>
  )
}
