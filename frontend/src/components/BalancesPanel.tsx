import { useQuery } from '@tanstack/react-query'
import { TrendingUp, TrendingDown, Scale } from 'lucide-react'
import { balancesApi } from '../api/balances'

export function BalancesPanel({ groupId }: { groupId: number }) {
  const { data, isLoading } = useQuery({
    queryKey: ['balances', groupId],
    queryFn: () => balancesApi.getBalances(groupId),
  })

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h3 className="mb-4 font-semibold text-slate-800">Balances</h3>

      {isLoading && (
        <div className="space-y-2">
          {[1, 2].map((i) => (
            <div key={i} className="h-9 animate-pulse rounded-lg bg-slate-100" />
          ))}
        </div>
      )}

      {data?.balances.length === 0 && !isLoading && (
        <div className="flex flex-col items-center gap-2 py-6 text-center text-slate-400">
          <Scale size={24} strokeWidth={1.5} />
          <p className="text-sm">No expenses yet.</p>
        </div>
      )}

      <ul className="space-y-1.5">
        {data?.balances.map((b) => {
          const isOwed = b.netBalance >= 0
          return (
            <li
              key={b.userId}
              className="flex items-center justify-between rounded-lg px-2 py-2 text-sm hover:bg-slate-50"
            >
              <span className="text-slate-700">{b.fullName}</span>
              <span
                className={`flex items-center gap-1 font-medium ${
                  isOwed ? 'text-emerald-600' : 'text-rose-600'
                }`}
              >
                {isOwed ? <TrendingUp size={14} /> : <TrendingDown size={14} />}
                {isOwed ? `is owed ₹${b.netBalance.toFixed(2)}` : `owes ₹${Math.abs(b.netBalance).toFixed(2)}`}
              </span>
            </li>
          )
        })}
      </ul>
    </div>
  )
}
