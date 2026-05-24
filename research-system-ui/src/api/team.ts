import request from '@/utils/request'

export interface Team {
  id: number
  name: string
  researchDirection: string
  description: string
  leaderId: number
  leaderName: string
  memberCount: number
  createTime: string
}

export function getTeamList() {
  return request.get<Team[]>('/team/list')
}

export function createTeam(data: Partial<Team>) {
  return request.post('/team', data)
}

export function updateTeam(data: Partial<Team>) {
  return request.put('/team', data)
}

export function deleteTeam(id: number) {
  return request.delete(`/team/${id}`)
}
