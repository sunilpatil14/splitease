import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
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
    <div className="rounded-lg border bg-white p-4">
      <h3 className="mb-3 font-medium">Members</h3>

      {error && <p className="mb-3 rounded bg-red-50 p-2 text-sm text-red-600">{error}</p>}

      <ul className="mb-4 space-y-2">
        {group.members.map((m) => (
          <li key={m.userId} className="flex items-center justify-between text-sm">
            <span>
              {m.fullName} <span className="text-gray-400">({m.role})</span>
            </span>
            {isAdmin && m.userId !== group.createdByUserId && (
              <button
                onClick={() => removeMutation.mutate(m.userId)}
                disabled={removeMutation.isPending}
                className="text-xs text-red-600 hover:underline disabled:opacity-50"
              >
                Remove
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
          className="flex-1 rounded border px-3 py-2 text-sm"
        />
        <button
          type="submit"
          disabled={addMutation.isPending}
          className="rounded bg-indigo-600 px-3 py-2 text-sm text-white hover:bg-indigo-700 disabled:opacity-50"
        >
          Add
        </button>
      </form>
    </div>
  )
}
