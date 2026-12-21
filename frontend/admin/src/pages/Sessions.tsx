import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { getSessions, grantTime, revokeSession } from '../api'
import type { Session } from '../api'
import { bytes, dateTime } from '../format'
import { Badge, Button, Confirm, Dialog, Input, PageTitle, Pager, Problem, Select, Table } from '../ui'

function GrantDialog({ onClose }: { onClose: () => void }) {
  const [mac, setMac] = useState('')
  const [minutes, setMinutes] = useState('60')
  const client = useQueryClient()
  const grant = useMutation({
    mutationFn: () => grantTime(mac.trim(), Number(minutes)),
    onSuccess: async () => {
      await client.invalidateQueries()
      onClose()
    },
  })

  return (
    <Dialog title="Grant free time" onClose={onClose}>
      <form
        className="space-y-4"
        onSubmit={(event) => {
          event.preventDefault()
          grant.mutate()
        }}
      >
        <Input
          label="MAC address"
          placeholder="A4:C3:F0:12:9B:7E"
          required
          pattern="\s*([0-9A-Fa-f]{2}[:\-]){5}[0-9A-Fa-f]{2}\s*"
          title="Six pairs, like A4:C3:F0:12:9B:7E"
          value={mac}
          onChange={(event) => setMac(event.target.value)}
        />
        <Input
          label="Minutes"
          type="number"
          required
          min={1}
          max={43200}
          hint="If the device already has time, this is added to it."
          value={minutes}
          onChange={(event) => setMinutes(event.target.value)}
        />
        <Problem error={grant.error} />
        <div className="flex justify-end gap-3">
          <Button kind="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" disabled={grant.isPending}>
            Grant time
          </Button>
        </div>
      </form>
    </Dialog>
  )
}

export function Sessions() {
  const [filters, setFilters] = useState({ status: '', from: '', to: '', page: 0 })
  const [granting, setGranting] = useState(false)
  const [revoking, setRevoking] = useState<Session | null>(null)
  const client = useQueryClient()
  const { data, error } = useQuery({
    queryKey: ['sessions', filters],
    queryFn: () => getSessions(filters),
    placeholderData: keepPreviousData,
    refetchInterval: 30_000,
  })
  const revoke = useMutation({
    mutationFn: revokeSession,
    onSuccess: async () => {
      await client.invalidateQueries()
      setRevoking(null)
    },
  })
  const change = (part: Partial<typeof filters>) => setFilters({ ...filters, page: 0, ...part })

  return (
    <>
      <PageTitle action={<Button onClick={() => setGranting(true)}>Grant free time</Button>}>Sessions</PageTitle>
      <div className="mb-4 grid gap-3 sm:max-w-2xl sm:grid-cols-3">
        <Select label="Status" value={filters.status} onChange={(event) => change({ status: event.target.value })}>
          <option value="">All</option>
          <option value="ACTIVE">Active</option>
          <option value="EXPIRED">Expired</option>
          <option value="REVOKED">Revoked</option>
        </Select>
        <Input
          label="From"
          type="date"
          max={filters.to || undefined}
          value={filters.from}
          onChange={(event) => change({ from: event.target.value })}
        />
        <Input
          label="To"
          type="date"
          min={filters.from || undefined}
          value={filters.to}
          onChange={(event) => change({ to: event.target.value })}
        />
      </div>
      <Table
        label="Sessions"
        rows={data?.items}
        error={error}
        empty="No sessions match these filters."
        columns={[
          { title: 'MAC', cell: (row) => <code>{row.mac}</code> },
          { title: 'Phone', cell: (row) => row.phone ?? '–' },
          { title: 'Package', cell: (row) => row.packageName ?? 'Free time' },
          { title: 'Status', cell: (row) => <Badge value={row.status} /> },
          { title: 'Start', cell: (row) => dateTime(row.startsAt) },
          { title: 'Expires', cell: (row) => dateTime(row.expiresAt) },
          { title: 'Data used', right: true, cell: (row) => bytes(row.bytesIn + row.bytesOut) },
          {
            title: 'Action',
            cell: (row) =>
              row.status === 'ACTIVE' && (
                <Button
                  kind="danger"
                  small
                  aria-label={`Revoke ${row.mac}`}
                  onClick={() => {
                    revoke.reset()
                    setRevoking(row)
                  }}
                >
                  Revoke
                </Button>
              ),
          },
        ]}
      />
      <Pager page={filters.page} size={data?.size} total={data?.total} onChange={(page) => setFilters({ ...filters, page })} />

      {granting && <GrantDialog onClose={() => setGranting(false)} />}
      {revoking && (
        <Confirm
          title="Revoke this session?"
          text={`${revoking.mac} will lose internet access now. The remaining time is not given back.`}
          action="Revoke session"
          busy={revoke.isPending}
          error={revoke.error}
          onConfirm={() => revoke.mutate(revoking.id)}
          onClose={() => setRevoking(null)}
        />
      )}
    </>
  )
}
