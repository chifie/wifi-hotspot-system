import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { getPayments } from '../api'
import { dateTime, money } from '../format'
import { Badge, PageTitle, Pager, Select, Table } from '../ui'

export function Payments() {
  const [filters, setFilters] = useState({ status: '', page: 0 })
  const { data, error } = useQuery({
    queryKey: ['payments', filters],
    queryFn: () => getPayments(filters),
    placeholderData: keepPreviousData,
    refetchInterval: 30_000,
  })

  return (
    <>
      <PageTitle>Payments</PageTitle>
      <div className="mb-4 sm:max-w-52">
        <Select
          label="Status"
          value={filters.status}
          onChange={(event) => setFilters({ status: event.target.value, page: 0 })}
        >
          <option value="">All</option>
          <option value="PENDING">Pending</option>
          <option value="SUCCESS">Success</option>
          <option value="FAILED">Failed</option>
          <option value="EXPIRED">Expired</option>
        </Select>
      </div>
      <Table
        label="Payments"
        rows={data?.items}
        error={error}
        empty="No payments match this filter."
        columns={[
          { title: 'Phone', cell: (row) => row.phone },
          { title: 'Package', cell: (row) => row.packageName },
          { title: 'Amount', right: true, cell: (row) => money(row.amountTzs) },
          { title: 'Status', cell: (row) => <Badge value={row.status} /> },
          { title: 'Created', cell: (row) => dateTime(row.createdAt) },
          { title: 'Confirmed', cell: (row) => dateTime(row.confirmedAt) },
          { title: 'Provider', cell: (row) => row.provider },
          { title: 'Transaction ID', cell: (row) => row.transactionId ?? '–' },
          { title: 'Reference', cell: (row) => row.providerRef ?? '–' },
        ]}
      />
      <Pager page={filters.page} size={data?.size} total={data?.total} onChange={(page) => setFilters({ ...filters, page })} />
    </>
  )
}
