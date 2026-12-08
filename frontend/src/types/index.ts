export interface User {
  id: number
  fullName: string
  email: string
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  user: User
}

export interface GroupMember {
  userId: number
  fullName: string
  email: string
  role: 'ADMIN' | 'MEMBER'
}

export interface Group {
  id: number
  name: string
  description: string | null
  createdByUserId: number
  createdAt: string
  members: GroupMember[]
}

export type SplitType = 'EQUAL' | 'PERCENTAGE' | 'EXACT' | 'SHARES'

export interface SplitInput {
  userId: number
  value: number
}

export interface CreateExpenseRequest {
  description: string
  amount: number
  category?: string
  splitType: SplitType
  expenseDate?: string
  splits?: SplitInput[]
}

export interface ExpenseSplit {
  userId: number
  fullName: string
  shareAmount: number
}

export interface Expense {
  id: number
  groupId: number
  paidByUserId: number
  paidByName: string
  description: string
  amount: number
  category: string
  splitType: SplitType
  expenseDate: string
  createdAt: string
  splits: ExpenseSplit[]
}

export interface PagedResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}

export interface MemberBalance {
  userId: number
  fullName: string
  totalPaid: number
  totalOwed: number
  netBalance: number
}

export interface GroupBalancesResponse {
  groupId: number
  balances: MemberBalance[]
}

export interface SettlementTransaction {
  fromUserId: number
  fromUserName: string
  toUserId: number
  toUserName: string
  amount: number
}

export interface GroupSettlementResponse {
  groupId: number
  transactions: SettlementTransaction[]
}

export interface ApiErrorBody {
  error: string
  status: number
  timestamp: string
  fieldErrors?: Record<string, string>
}
