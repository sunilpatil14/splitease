import { useParams, Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ArrowLeft, Loader2 } from 'lucide-react'
import { groupsApi } from '../api/groups'
import { MembersPanel } from '../components/MembersPanel'
import { ExpenseForm } from '../components/ExpenseForm'
import { ExpensesList } from '../components/ExpensesList'
import { BalancesPanel } from '../components/BalancesPanel'
import { SettlementsPanel } from '../components/SettlementsPanel'

export function GroupDetailPage() {
  const { groupId } = useParams<{ groupId: string }>()
  const id = Number(groupId)

  const { data: group, isLoading } = useQuery({
    queryKey: ['group', id],
    queryFn: () => groupsApi.get(id),
    enabled: !Number.isNaN(id),
  })

  if (isLoading) {
    return (
      <div className="flex items-center gap-2 text-slate-400">
        <Loader2 size={16} className="animate-spin" /> Loading group…
      </div>
    )
  }
  if (!group) return <p className="text-rose-600">Group not found.</p>

  return (
    <div>
      <Link
        to="/groups"
        className="mb-4 inline-flex items-center gap-1 text-sm font-medium text-indigo-600 hover:text-indigo-700"
      >
        <ArrowLeft size={15} /> Back to groups
      </Link>
      <h1 className="mb-1 text-2xl font-semibold text-slate-800">{group.name}</h1>
      {group.description && <p className="mb-6 text-slate-500">{group.description}</p>}

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <div className="space-y-6">
          <MembersPanel group={group} />
          <BalancesPanel groupId={group.id} />
          <SettlementsPanel groupId={group.id} />
        </div>
        <div className="space-y-6">
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h3 className="mb-4 font-semibold text-slate-800">Add an expense</h3>
            <ExpenseForm group={group} />
          </div>
          <ExpensesList group={group} />
        </div>
      </div>
    </div>
  )
}
