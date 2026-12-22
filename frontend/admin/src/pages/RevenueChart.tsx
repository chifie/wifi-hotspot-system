import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import type { Dashboard } from '../api'
import { compact, money, shortDay } from '../format'
import { wantsCalm } from '../motion'

const axis = { fill: 'var(--text-muted)', fontSize: 12 }

export default function RevenueChart({ days }: { days: Dashboard['last30Days'] }) {
  return (
    <>
      <div className="h-72">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={days} margin={{ top: 8, right: 0, bottom: 0, left: 0 }} barCategoryGap={2}>
            <CartesianGrid vertical={false} stroke="var(--border)" />
            <XAxis
              dataKey="day"
              tickFormatter={shortDay}
              tick={axis}
              tickLine={false}
              axisLine={{ stroke: 'var(--border)' }}
              minTickGap={24}
            />
            <YAxis
              tickFormatter={compact}
              tick={axis}
              tickLine={false}
              axisLine={false}
              allowDecimals={false}
              width={44}
            />
            <Tooltip
              isAnimationActive={false}
              cursor={{ fill: 'var(--surface-selected)' }}
              content={({ active, payload }) => {
                const day = payload?.[0]?.payload as Dashboard['last30Days'][number] | undefined
                return active && day ? (
                  <div className="rounded-lg border border-line bg-surface px-3 py-2 text-sm">
                    <p className="text-muted">{shortDay(day.day)}</p>
                    <p className="font-bold">{money(day.revenueTzs)}</p>
                  </div>
                ) : null
              }}
            />
            <Bar
              dataKey="revenueTzs"
              fill="var(--primary)"
              radius={[4, 4, 0, 0]}
              maxBarSize={24}
              isAnimationActive={!wantsCalm()}
              animationDuration={700}
            />
          </BarChart>
        </ResponsiveContainer>
      </div>
      <details className="mt-4 text-sm">
        <summary className="cursor-pointer font-semibold text-link">Show as a table</summary>
        <table className="mt-2 w-full max-w-xs">
          <thead>
            <tr className="text-left text-muted">
              <th scope="col">Day</th>
              <th scope="col" className="text-right">
                Revenue
              </th>
            </tr>
          </thead>
          <tbody>
            {[...days].reverse().map((day) => (
              <tr key={day.day}>
                <td className="py-0.5">{shortDay(day.day)}</td>
                <td className="text-right tabular-nums">{money(day.revenueTzs)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </details>
    </>
  )
}
