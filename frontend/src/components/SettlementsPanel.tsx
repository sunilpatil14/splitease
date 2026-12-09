import { useQuery } from '@tanstack/react-query'
import { PartyPopper, ArrowRight } from 'lucide-react'
import { balancesApi } from '../api/balances'

export function SettlementsPanel({ groupId }: { groupId: number }) {
  const { data, isLoading } = useQuery({
    queryKey: ['settlements', groupId],
    queryFn: () => balancesApi.getSettlements(groupId),
  })

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h3 className="font-semibold text-slate-800">Settle up</h3>
      <p className="mb-4 text-xs text-slate-400">The fewest payments needed to clear every balance.</p>

      {isLoading && (
        <div className="space-y-2">
          {[1].map((i) => (
            <div key={i} className="h-10 animate-pulse rounded-lg bg-slate-100" />
          ))}
        </div>
      )}

      {data?.transactions.length === 0 && !isLoading && (
        <div className="flex flex-col items-center gap-2 py-6 text-center text-slate-400">
          <PartyPopper size={24} strokeWidth={1.5} className="text-indigo-300" />
          <p className="text-sm">Everyone's settled up.</p>
        </div>
      )}

      <ul className="space-y-2">
        {data?.transactions.map((t, i) => (
          <li
            key={i}
            className="flex items-center justify-between rounded-lg bg-indigo-50 px-3 py-2.5 text-sm"
          >
            <span className="flex items-center gap-1.5 text-slate-700">
              <strong className="font-medium">{t.fromUserName}</strong>
              <ArrowRight size={14} className="text-indigo-400" />
              <strong className="font-medium">{t.toUserName}</strong>
            </span>
            <span className="font-semibold text-indigo-700">₹{t.amount.toFixed(2)}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}
