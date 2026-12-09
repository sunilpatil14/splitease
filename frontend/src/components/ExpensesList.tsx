import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Trash2, Receipt, ChevronLeft, ChevronRight } from 'lucide-react'
import { expensesApi } from '../api/expenses'
import { getErrorMessage } from '../api/errors'
import { Modal } from './Modal'
import { ExpenseForm } from './ExpenseForm'
import type { Expense, Group } from '../types'

export function ExpensesList({ group }: { group: Group }) {
  const queryClient = useQueryClient()
  const [page, setPage] = useState(0)
  const [error, setError] = useState<string | null>(null)
  const [editingExpense, setEditingExpense] = useState<Expense | null>(null)

  const { data, isLoading } = useQuery({
    queryKey: ['expenses', group.id, page],
    queryFn: () => expensesApi.list(group.id, page),
  })

  const deleteMutation = useMutation({
    mutationFn: (expenseId: number) => expensesApi.delete(group.id, expenseId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['expenses', group.id] })
      queryClient.invalidateQueries({ queryKey: ['balances', group.id] })
      queryClient.invalidateQueries({ queryKey: ['settlements', group.id] })
      setError(null)
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h3 className="mb-4 font-semibold text-slate-800">Expenses</h3>

      {error && (
        <p className="mb-3 rounded-lg border border-rose-100 bg-rose-50 px-3 py-2 text-sm text-rose-600">{error}</p>
      )}

      {isLoading && (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-16 animate-pulse rounded-lg bg-slate-100" />
          ))}
        </div>
      )}

      {data?.content.length === 0 && !isLoading && (
        <div className="flex flex-col items-center gap-2 py-8 text-center text-slate-400">
          <Receipt size={28} strokeWidth={1.5} />
          <p className="text-sm">No expenses yet — add your first one.</p>
        </div>
      )}

      <ul className="space-y-3">
        {data?.content.map((expense) => (
          <li
            key={expense.id}
            className="rounded-lg border border-slate-100 p-3 transition-colors hover:border-slate-200 hover:bg-slate-50"
          >
            <div className="flex items-start justify-between gap-2">
              <div className="min-w-0">
                <p className="truncate font-medium text-slate-800">{expense.description}</p>
                <p className="mt-0.5 text-xs text-slate-400">
                  {expense.category} • paid by {expense.paidByName} • {expense.splitType.toLowerCase()} •{' '}
                  {new Date(expense.expenseDate).toLocaleDateString()}
                </p>
              </div>
              <div className="flex shrink-0 items-center gap-1">
                <span className="mr-1 font-semibold text-slate-800">₹{expense.amount.toFixed(2)}</span>
                <button
                  onClick={() => setEditingExpense(expense)}
                  className="rounded-md p-1.5 text-slate-400 hover:bg-indigo-50 hover:text-indigo-600"
                  title="Edit"
                >
                  <Pencil size={15} />
                </button>
                <button
                  onClick={() => deleteMutation.mutate(expense.id)}
                  disabled={deleteMutation.isPending}
                  className="rounded-md p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600 disabled:opacity-40"
                  title="Delete"
                >
                  <Trash2 size={15} />
                </button>
              </div>
            </div>
            <div className="mt-2 flex flex-wrap gap-1.5">
              {expense.splits.map((s) => (
                <span key={s.userId} className="rounded-full bg-slate-100 px-2 py-0.5 text-xs text-slate-500">
                  {s.fullName}: ₹{s.shareAmount.toFixed(2)}
                </span>
              ))}
            </div>
          </li>
        ))}
      </ul>

      {data && data.totalPages > 1 && (
        <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-sm">
          <button
            disabled={data.first}
            onClick={() => setPage((p) => p - 1)}
            className="flex items-center gap-1 rounded-md px-2 py-1 text-slate-500 hover:bg-slate-100 disabled:opacity-30"
          >
            <ChevronLeft size={16} /> Previous
          </button>
          <span className="text-slate-400">
            Page {data.number + 1} of {data.totalPages}
          </span>
          <button
            disabled={data.last}
            onClick={() => setPage((p) => p + 1)}
            className="flex items-center gap-1 rounded-md px-2 py-1 text-slate-500 hover:bg-slate-100 disabled:opacity-30"
          >
            Next <ChevronRight size={16} />
          </button>
        </div>
      )}

      {editingExpense && (
        <Modal title="Edit expense" onClose={() => setEditingExpense(null)}>
          <ExpenseForm
            group={group}
            existingExpense={editingExpense}
            onSuccess={() => setEditingExpense(null)}
          />
        </Modal>
      )}
    </div>
  )
}
