import { apiClient } from './client'
import type { GroupBalancesResponse, GroupSettlementResponse } from '../types'

export const balancesApi = {
  getBalances: (groupId: number) =>
    apiClient.get<GroupBalancesResponse>(`/api/groups/${groupId}/balances`).then((r) => r.data),

  getSettlements: (groupId: number) =>
    apiClient.get<GroupSettlementResponse>(`/api/groups/${groupId}/settlements`).then((r) => r.data),
}
