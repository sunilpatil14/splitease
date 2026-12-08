import { apiClient } from './client'
import type { CreateExpenseRequest, Expense, PagedResponse } from '../types'

export const expensesApi = {
  list: (groupId: number, page = 0, size = 20) =>
    apiClient
      .get<PagedResponse<Expense>>(`/api/groups/${groupId}/expenses`, { params: { page, size } })
      .then((r) => r.data),

  create: (groupId: number, request: CreateExpenseRequest) =>
    apiClient.post<Expense>(`/api/groups/${groupId}/expenses`, request).then((r) => r.data),

  update: (groupId: number, expenseId: number, request: CreateExpenseRequest) =>
    apiClient.put<Expense>(`/api/groups/${groupId}/expenses/${expenseId}`, request).then((r) => r.data),

  delete: (groupId: number, expenseId: number) =>
    apiClient.delete(`/api/groups/${groupId}/expenses/${expenseId}`),
}
