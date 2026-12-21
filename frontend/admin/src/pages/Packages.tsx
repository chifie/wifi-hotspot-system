import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { getPackages, updatePackage } from '../api'
import type { WifiPackage } from '../api'
import { money } from '../format'
import { Badge, Button, Dialog, Input, PageTitle, Problem, Table } from '../ui'

function EditDialog({ item, onClose }: { item: WifiPackage; onClose: () => void }) {
  const [name, setName] = useState(item.name)
  const [minutes, setMinutes] = useState(String(item.durationMinutes))
  const [price, setPrice] = useState(String(item.priceTzs))
  const [active, setActive] = useState(item.active)
  const client = useQueryClient()
  const save = useMutation({
    mutationFn: () =>
      updatePackage(item.id, { name, durationMinutes: Number(minutes), priceTzs: Number(price), active }),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['packages'] })
      onClose()
    },
  })

  return (
    <Dialog title={`Edit ${item.name}`} onClose={onClose}>
      <form
        className="space-y-4"
        onSubmit={(event) => {
          event.preventDefault()
          save.mutate()
        }}
      >
        <Input label="Name" required maxLength={50} value={name} onChange={(event) => setName(event.target.value)} />
        <Input
          label="Duration (minutes)"
          type="number"
          required
          min={1}
          max={43200}
          value={minutes}
          onChange={(event) => setMinutes(event.target.value)}
        />
        <Input
          label="Price (TZS)"
          type="number"
          required
          min={0}
          max={1000000}
          hint="Payments already made keep their old price."
          value={price}
          onChange={(event) => setPrice(event.target.value)}
        />
        <label className="flex min-h-11 items-center gap-3 font-semibold">
          <input
            type="checkbox"
            className="size-5 accent-link"
            checked={active}
            onChange={(event) => setActive(event.target.checked)}
          />
          Customers can buy this package
        </label>
        <Problem error={save.error} />
        <div className="flex justify-end gap-3">
          <Button kind="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" disabled={save.isPending}>
            Save
          </Button>
        </div>
      </form>
    </Dialog>
  )
}

export function Packages() {
  const [editing, setEditing] = useState<WifiPackage | null>(null)
  const { data, error } = useQuery({ queryKey: ['packages'], queryFn: getPackages })

  return (
    <>
      <PageTitle>Packages</PageTitle>
      <Table
        label="Packages"
        rows={data}
        error={error}
        empty="There are no packages."
        columns={[
          { title: 'Name', cell: (row) => row.name },
          { title: 'Duration', right: true, cell: (row) => `${row.durationMinutes.toLocaleString('en-US')} min` },
          { title: 'Price', right: true, cell: (row) => money(row.priceTzs) },
          { title: 'State', cell: (row) => <Badge value={row.active ? 'ACTIVE' : 'OFF'} /> },
          {
            title: 'Action',
            cell: (row) => (
              <Button kind="secondary" small aria-label={`Edit ${row.name}`} onClick={() => setEditing(row)}>
                Edit
              </Button>
            ),
          },
        ]}
      />
      {editing && <EditDialog item={editing} onClose={() => setEditing(null)} />}
    </>
  )
}
