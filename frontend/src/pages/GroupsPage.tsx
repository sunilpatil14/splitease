import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Users, FolderOpen } from 'lucide-react'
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
      <h1 className="mb-6 text-2xl font-semibold text-slate-800">Your groups</h1>

      <form
        onSubmit={(e) => {
          e.preventDefault()
          createMutation.mutate()
        }}
        className="mb-8 flex gap-2 rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
      >
        <input
          placeholder="Group name (e.g. Goa Trip)"
          required
          value={name}
          onChange={(e) => setName(e.target.value)}
          className="flex-1 rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
        />
        <input
          placeholder="Description (optional)"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          className="flex-1 rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-400 focus:outline-none focus:ring-2 focus:ring-indigo-100"
        />
        <button
          type="submit"
          disabled={createMutation.isPending}
          className="flex items-center gap-1 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
        >
          <Plus size={15} /> Create
        </button>
      </form>
      {error && <p className="mb-4 text-sm text-rose-600">{error}</p>}

      {isLoading && (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-16 animate-pulse rounded-xl bg-slate-100" />
          ))}
        </div>
      )}

      {!isLoading && groups?.length === 0 && (
        <div className="flex flex-col items-center gap-2 rounded-xl border border-dashed border-slate-200 py-12 text-center text-slate-400">
          <FolderOpen size={28} strokeWidth={1.5} />
          <p className="text-sm">No groups yet — create one above to get started.</p>
        </div>
      )}

      <div className="space-y-3">
        {groups?.map((group) => (
          <Link
            key={group.id}
            to={`/groups/${group.id}`}
            className="block rounded-xl border border-slate-200 bg-white p-4 shadow-sm transition-colors hover:border-indigo-300 hover:shadow-md"
          >
            <div className="flex items-center justify-between">
              <div>
                <h2 className="font-medium text-slate-800">{group.name}</h2>
                {group.description && <p className="text-sm text-slate-400">{group.description}</p>}
              </div>
              <span className="flex items-center gap-1 text-sm text-slate-400">
                <Users size={14} /> {group.members.length}
              </span>
            </div>
          </Link>
        ))}
      </div>
    </div>
  )
}
