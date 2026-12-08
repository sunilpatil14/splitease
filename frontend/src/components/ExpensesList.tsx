import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { expensesApi } from '../api/expenses'
import { getErrorMessage } from '../api/errors'

export function ExpensesList({ groupId }: { groupId: number }) {
  const queryClient = useQueryClient()
  const [page, setPage] = useState(0)
  const [error, setError] = useState<string | null>(null)

  const { data, isLoading } = useQuery({
    queryKey: ['expenses', groupId, page],
    queryFn: () => expensesApi.list(groupId, page),
  })

  const deleteMutation = useMutation({
    mutationFn: (expenseId: number) => expensesApi.delete(groupId, expenseId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['expenses', groupId] })
      queryClient.invalidateQueries({ queryKey: ['balances', groupId] })
      queryClient.invalidateQueries({ queryKey: ['settlements', groupId] })
      setError(null)
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  return (
    <div className="rounded-lg border bg-white p-4">
      <h3 className="mb-3 font-medium">Expenses</h3>

      {error && <p className="mb-3 rounded bg-red-50 p-2 text-sm text-red-600">{error}</p>}
      {isLoading && <p className="text-sm text-gray-500">Loading…</p>}
      {data?.content.length === 0 && <p className="text-sm text-gray-400">No expenses yet.</p>}

      <ul className="space-y-3">
        {data?.content.map((expense) => (
          <li key={expense.id} className="rounded border p-3">
            <div className="flex items-center justify-between">
              <div>
                <p className="font-medium">{expense.description}</p>
                <p className="text-xs text-gray-500">
                  {expense.category} • paid by {expense.paidByName} • {expense.splitType} •{' '}
                  {new Date(expense.expenseDate).toLocaleDateString()}
                </p>
              </div>
              <div className="flex items-center gap-3">
                <span className="font-medium">₹{expense.amount.toFixed(2)}</span>
                <button
                  onClick={() => deleteMutation.mutate(expense.id)}
                  disabled={deleteMutation.isPending}
                  className="text-xs text-red-600 hover:underline disabled:opacity-50"
                >
                  Delete
                </button>
              </div>
            </div>
            <div className="mt-2 flex flex-wrap gap-2">
              {expense.splits.map((s) => (
                <span key={s.userId} className="rounded bg-gray-100 px-2 py-1 text-xs text-gray-600">
                  {s.fullName}: ₹{s.shareAmount.toFixed(2)}
                </span>
              ))}
            </div>
          </li>
        ))}
      </ul>

      {data && data.totalPages > 1 && (
        <div className="mt-4 flex items-center justify-between text-sm">
          <button
            disabled={data.first}
            onClick={() => setPage((p) => p - 1)}
            className="rounded border px-3 py-1 disabled:opacity-40"
          >
            Previous
          </button>
          <span className="text-gray-500">
            Page {data.number + 1} of {data.totalPages}
          </span>
          <button
            disabled={data.last}
            onClick={() => setPage((p) => p + 1)}
            className="rounded border px-3 py-1 disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  )
}
