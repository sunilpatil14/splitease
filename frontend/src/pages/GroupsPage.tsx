import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { groupsApi } from '../api/groups'
import { getErrorMessage } from '../api/errors'

export function GroupsPage() {
  const queryClient = useQueryClient()
  const { data: groups, isLoading } = useQuery({ queryKey: ['groups'], queryFn: groupsApi.list })

  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState<string | null>(null)

  const createMutation = useMutation({
    mutationFn: () => groupsApi.create(name, description || undefined),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['groups'] })
      setName('')
      setDescription('')
      setError(null)
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  return (
    <div>
      <h1 className="mb-6 text-2xl font-semibold">Your groups</h1>

      <form
        onSubmit={(e) => {
          e.preventDefault()
          createMutation.mutate()
        }}
        className="mb-8 flex gap-2 rounded-lg border bg-white p-4"
      >
        <input
          placeholder="Group name (e.g. Goa Trip)"
          required
          value={name}
          onChange={(e) => setName(e.target.value)}
          className="flex-1 rounded border px-3 py-2"
        />
        <input
          placeholder="Description (optional)"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          className="flex-1 rounded border px-3 py-2"
        />
        <button
          type="submit"
          disabled={createMutation.isPending}
          className="rounded bg-indigo-600 px-4 py-2 text-white hover:bg-indigo-700 disabled:opacity-50"
        >
          Create
        </button>
      </form>
      {error && <p className="mb-4 text-sm text-red-600">{error}</p>}

      {isLoading && <p className="text-gray-500">Loading groups…</p>}

      {!isLoading && groups?.length === 0 && (
        <p className="text-gray-500">No groups yet — create one above to get started.</p>
      )}

      <div className="space-y-3">
        {groups?.map((group) => (
          <Link
            key={group.id}
            to={`/groups/${group.id}`}
            className="block rounded-lg border bg-white p-4 hover:border-indigo-400"
          >
            <div className="flex items-center justify-between">
              <div>
                <h2 className="font-medium">{group.name}</h2>
                {group.description && <p className="text-sm text-gray-500">{group.description}</p>}
              </div>
              <span className="text-sm text-gray-400">{group.members.length} members</span>
            </div>
          </Link>
        ))}
      </div>
    </div>
  )
}
