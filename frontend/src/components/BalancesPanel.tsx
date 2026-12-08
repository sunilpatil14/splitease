import { useQuery } from '@tanstack/react-query'
import { balancesApi } from '../api/balances'

export function BalancesPanel({ groupId }: { groupId: number }) {
  const { data, isLoading } = useQuery({
    queryKey: ['balances', groupId],
    queryFn: () => balancesApi.getBalances(groupId),
  })

  return (
    <div className="rounded-lg border bg-white p-4">
      <h3 className="mb-3 font-medium">Balances</h3>
      {isLoading && <p className="text-sm text-gray-500">Loading…</p>}
      <ul className="space-y-2">
        {data?.balances.map((b) => (
          <li key={b.userId} className="flex items-center justify-between text-sm">
            <span>{b.fullName}</span>
            <span className={b.netBalance >= 0 ? 'text-green-600' : 'text-red-600'}>
              {b.netBalance >= 0 ? `is owed ₹${b.netBalance.toFixed(2)}` : `owes ₹${Math.abs(b.netBalance).toFixed(2)}`}
            </span>
          </li>
        ))}
      </ul>
      {data?.balances.length === 0 && <p className="text-sm text-gray-400">No expenses yet.</p>}
    </div>
  )
}
