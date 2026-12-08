import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { expensesApi } from '../api/expenses'
import { getErrorMessage } from '../api/errors'
import type { CreateExpenseRequest, Group, SplitType } from '../types'

export function AddExpenseForm({ group }: { group: Group }) {
  const queryClient = useQueryClient()
  const [description, setDescription] = useState('')
  const [amount, setAmount] = useState('')
  const [category, setCategory] = useState('')
  const [splitType, setSplitType] = useState<SplitType>('EQUAL')
  // userId -> raw string the person typed, for PERCENTAGE / EXACT / SHARES
  const [splitValues, setSplitValues] = useState<Record<number, string>>({})
  const [error, setError] = useState<string | null>(null)

  const mutation = useMutation({
    mutationFn: (request: CreateExpenseRequest) => expensesApi.create(group.id, request),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['expenses', group.id] })
      queryClient.invalidateQueries({ queryKey: ['balances', group.id] })
      queryClient.invalidateQueries({ queryKey: ['settlements', group.id] })
      setDescription('')
      setAmount('')
      setCategory('')
      setSplitValues({})
      setError(null)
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
    <form onSubmit={handleSubmit} className="space-y-3 rounded-lg border bg-white p-4">
      <h3 className="font-medium">Add an expense</h3>

      {error && <p className="rounded bg-red-50 p-2 text-sm text-red-600">{error}</p>}

      <div className="flex gap-2">
        <input
          placeholder="Description"
          required
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          className="flex-1 rounded border px-3 py-2"
        />
        <input
          placeholder="Amount"
          type="number"
          step="0.01"
          min="0.01"
          required
          value={amount}
          onChange={(e) => setAmount(e.target.value)}
          className="w-32 rounded border px-3 py-2"
        />
      </div>

      <div className="flex gap-2">
        <input
          placeholder="Category (optional)"
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          className="flex-1 rounded border px-3 py-2"
        />
        <select
          value={splitType}
          onChange={(e) => setSplitType(e.target.value as SplitType)}
          className="rounded border px-3 py-2"
        >
          <option value="EQUAL">Split equally</option>
          <option value="EXACT">Exact amounts</option>
          <option value="PERCENTAGE">Percentage</option>
          <option value="SHARES">Shares</option>
        </select>
      </div>

      {needsSplitInputs && (
        <div className="rounded border bg-gray-50 p-3">
          <p className="mb-2 text-xs text-gray-500">
            {splitType === 'EXACT' && 'Enter each member\'s exact amount - must add up to the total.'}
            {splitType === 'PERCENTAGE' && 'Enter each member\'s percentage - must add up to 100.'}
            {splitType === 'SHARES' && 'Enter each member\'s relative shares (e.g. 2 and 1 for a 2:1 split).'}
          </p>
          {group.members.map((m) => (
            <div key={m.userId} className="mb-2 flex items-center gap-2 last:mb-0">
              <label className="w-32 truncate text-sm">{m.fullName}</label>
              <input
                type="number"
                step="0.01"
                value={splitValues[m.userId] ?? ''}
                onChange={(e) => setSplitValues((prev) => ({ ...prev, [m.userId]: e.target.value }))}
                className="w-28 rounded border px-2 py-1 text-sm"
              />
            </div>
          ))}
        </div>
      )}

      <button
        type="submit"
        disabled={mutation.isPending}
        className="rounded bg-indigo-600 px-4 py-2 text-white hover:bg-indigo-700 disabled:opacity-50"
      >
        Add expense
      </button>
    </form>
  )
}
