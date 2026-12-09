import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { expensesApi } from '../api/expenses'
import { getErrorMessage } from '../api/errors'
import type { CreateExpenseRequest, Expense, Group, SplitType } from '../types'

interface ExpenseFormProps {
  group: Group
  /** Pass an existing expense to edit it in place; omit to create a new one. */
  existingExpense?: Expense
  onSuccess?: () => void
}

export function ExpenseForm({ group, existingExpense, onSuccess }: ExpenseFormProps) {
  const isEditing = !!existingExpense
  const queryClient = useQueryClient()

  const [description, setDescription] = useState(existingExpense?.description ?? '')
  const [amount, setAmount] = useState(existingExpense ? String(existingExpense.amount) : '')
  const [category, setCategory] = useState(existingExpense?.category ?? '')
  const [splitType, setSplitType] = useState<SplitType>(existingExpense?.splitType ?? 'EQUAL')
  const [splitValues, setSplitValues] = useState<Record<number, string>>(() => {
    if (!existingExpense) return {}
    const initial: Record<number, string> = {}
    existingExpense.splits.forEach((s) => {
      initial[s.userId] = String(s.shareAmount)
    })
    return initial
  })
  const [error, setError] = useState<string | null>(null)

  function invalidateRelated() {
    queryClient.invalidateQueries({ queryKey: ['expenses', group.id] })
    queryClient.invalidateQueries({ queryKey: ['balances', group.id] })
    queryClient.invalidateQueries({ queryKey: ['settlements', group.id] })
  }

  const mutation = useMutation({
    mutationFn: (request: CreateExpenseRequest) =>
      isEditing
        ? expensesApi.update(group.id, existingExpense!.id, request)
        : expensesApi.create(group.id, request),
    onSuccess: () => {
      invalidateRelated()
      setError(null)
      if (!isEditing) {
        setDescription('')
        setAmount('')
        setCategory('')
        setSplitValues({})
      }
      onSuccess?.()
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault()

    const request: CreateExpenseRequest = {
      description,
      amount: Number(amount),
      category: category || undefined,
      splitType,
      splits:
        splitType === 'EQUAL'
          ? undefined
          : group.members.map((m) => ({
              userId: m.userId,
              value: Number(splitValues[m.userId] || 0),
            })),
    }

    mutation.mutate(request)
  }

  const needsSplitInputs = splitType !== 'EQUAL'

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {error && (
        <p className="rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-600 border border-rose-100">{error}</p>
      )}

      <div className="flex gap-3">
        <div className="flex-1">
          <label className="mb-1 block text-xs font-medium text-slate-500">Description</label>
          <input
            placeholder="Dinner, cab, groceries…"
            required
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
          />
        </div>
        <div className="w-28">
          <label className="mb-1 block text-xs font-medium text-slate-500">Amount</label>
          <input
            placeholder="0.00"
            type="number"
            step="0.01"
            min="0.01"
            required
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
          />
        </div>
      </div>

      <div className="flex gap-3">
        <div className="flex-1">
          <label className="mb-1 block text-xs font-medium text-slate-500">Category</label>
          <input
            placeholder="FOOD, TRANSPORT…"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
          />
        </div>
        <div className="w-40">
          <label className="mb-1 block text-xs font-medium text-slate-500">Split</label>
          <select
            value={splitType}
            onChange={(e) => setSplitType(e.target.value as SplitType)}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
          >
            <option value="EQUAL">Equally</option>
            <option value="EXACT">Exact amounts</option>
            <option value="PERCENTAGE">Percentage</option>
            <option value="SHARES">Shares</option>
          </select>
        </div>
      </div>

      {needsSplitInputs && (
        <div className="rounded-lg border border-slate-200 bg-slate-50 p-3">
          <p className="mb-2 text-xs text-slate-500">
            {splitType === 'EXACT' && 'Must add up to the total amount.'}
            {splitType === 'PERCENTAGE' && 'Must add up to 100.'}
            {splitType === 'SHARES' && 'Relative shares, e.g. 2 and 1 for a 2:1 split.'}
          </p>
          <div className="space-y-2">
            {group.members.map((m) => (
              <div key={m.userId} className="flex items-center gap-2">
                <label className="w-28 truncate text-sm text-slate-600">{m.fullName}</label>
                <input
                  type="number"
                  step="0.01"
                  value={splitValues[m.userId] ?? ''}
                  onChange={(e) => setSplitValues((prev) => ({ ...prev, [m.userId]: e.target.value }))}
                  className="w-28 rounded-lg border border-slate-200 px-2 py-1.5 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
                />
              </div>
            ))}
          </div>
        </div>
      )}

      <button
        type="submit"
        disabled={mutation.isPending}
        className="flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 py-2.5 text-sm font-medium text-white transition-colors hover:bg-indigo-700 disabled:opacity-50"
      >
        {!isEditing && <Plus size={16} />}
        {mutation.isPending ? 'Saving…' : isEditing ? 'Save changes' : 'Add expense'}
      </button>
    </form>
  )
}
