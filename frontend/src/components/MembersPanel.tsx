import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { UserPlus, X, ShieldCheck } from 'lucide-react'
import { groupsApi } from '../api/groups'
import { getErrorMessage } from '../api/errors'
import type { Group } from '../types'
import { useAuth } from '../context/AuthContext'

export function MembersPanel({ group }: { group: Group }) {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const [email, setEmail] = useState('')
  const [error, setError] = useState<string | null>(null)

  const currentUserRole = group.members.find((m) => m.userId === user?.id)?.role
  const isAdmin = currentUserRole === 'ADMIN'

  const addMutation = useMutation({
    mutationFn: () => groupsApi.addMember(group.id, email),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['group', group.id] })
      setEmail('')
      setError(null)
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  const removeMutation = useMutation({
    mutationFn: (userId: number) => groupsApi.removeMember(group.id, userId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['group', group.id] })
      setError(null)
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h3 className="mb-4 font-semibold text-slate-800">Members</h3>

      {error && (
        <p className="mb-3 rounded-lg border border-rose-100 bg-rose-50 px-3 py-2 text-sm text-rose-600">{error}</p>
      )}

      <ul className="mb-4 space-y-1">
        {group.members.map((m) => (
          <li key={m.userId} className="flex items-center justify-between rounded-lg px-2 py-1.5 text-sm hover:bg-slate-50">
            <span className="flex items-center gap-1.5 text-slate-700">
              {m.fullName}
              {m.role === 'ADMIN' && (
                <ShieldCheck size={13} className="text-indigo-400" />
              )}
            </span>
            {isAdmin && m.userId !== group.createdByUserId && (
              <button
                onClick={() => removeMutation.mutate(m.userId)}
                disabled={removeMutation.isPending}
                className="rounded-md p-1 text-slate-300 hover:bg-rose-50 hover:text-rose-500 disabled:opacity-40"
                title="Remove member"
              >
                <X size={14} />
              </button>
            )}
          </li>
        ))}
      </ul>

      <form
        onSubmit={(e) => {
          e.preventDefault()
          addMutation.mutate()
        }}
        className="flex gap-2"
      >
        <input
          type="email"
          placeholder="Add member by email"
          required
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          className="flex-1 rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
        />
        <button
          type="submit"
          disabled={addMutation.isPending}
          className="flex items-center gap-1 rounded-lg bg-indigo-600 px-3 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
        >
          <UserPlus size={15} />
        </button>
      </form>
    </div>
  )
}
