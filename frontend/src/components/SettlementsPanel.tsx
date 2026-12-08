import { useQuery } from '@tanstack/react-query'
import { balancesApi } from '../api/balances'

export function SettlementsPanel({ groupId }: { groupId: number }) {
  const { data, isLoading } = useQuery({
    queryKey: ['settlements', groupId],
    queryFn: () => balancesApi.getSettlements(groupId),
  })

  return (
    <div className="rounded-lg border bg-white p-4">
      <h3 className="mb-1 font-medium">Settle up</h3>
      <p className="mb-3 text-xs text-gray-400">The fewest payments needed to clear every balance.</p>
      {isLoading && <p className="text-sm text-gray-500">Loading…</p>}

      {data?.transactions.length === 0 && !isLoading && (
        <p className="text-sm text-gray-400">Everyone's settled up 🎉</p>
      )}

      <ul className="space-y-2">
        {data?.transactions.map((t, i) => (
          <li key={i} className="flex items-center justify-between rounded bg-indigo-50 px-3 py-2 text-sm">
            <span>
              <strong>{t.fromUserName}</strong> pays <strong>{t.toUserName}</strong>
            </span>
            <span className="font-medium text-indigo-700">₹{t.amount.toFixed(2)}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}
