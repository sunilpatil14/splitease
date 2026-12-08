import { apiClient } from './client'
import type { Group } from '../types'

export const groupsApi = {
  list: () => apiClient.get<Group[]>('/api/groups').then((r) => r.data),

  get: (groupId: number) => apiClient.get<Group>(`/api/groups/${groupId}`).then((r) => r.data),

  create: (name: string, description?: string) =>
    apiClient.post<Group>('/api/groups', { name, description }).then((r) => r.data),

  addMember: (groupId: number, email: string) =>
    apiClient.post<Group>(`/api/groups/${groupId}/members`, { email }).then((r) => r.data),

  removeMember: (groupId: number, userId: number) =>
    apiClient.delete<Group>(`/api/groups/${groupId}/members/${userId}`).then((r) => r.data),
}
