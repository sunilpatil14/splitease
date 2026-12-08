import { useParams, Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { groupsApi } from '../api/groups'
import { MembersPanel } from '../components/MembersPanel'
import { AddExpenseForm } from '../components/AddExpenseForm'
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

  if (isLoading) return <p className="text-gray-500">Loading group…</p>
  if (!group) return <p className="text-red-600">Group not found.</p>

  return (
    <div>
      <Link to="/groups" className="mb-4 inline-block text-sm text-indigo-600 hover:underline">
        ← Back to groups
      </Link>
      <h1 className="mb-1 text-2xl font-semibold">{group.name}</h1>
      {group.description && <p className="mb-6 text-gray-500">{group.description}</p>}

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <div className="space-y-6">
          <MembersPanel group={group} />
          <BalancesPanel groupId={group.id} />
          <SettlementsPanel groupId={group.id} />
        </div>
        <div className="space-y-6">
          <AddExpenseForm group={group} />
          <ExpensesList groupId={group.id} />
        </div>
      </div>
    </div>
  )
}
