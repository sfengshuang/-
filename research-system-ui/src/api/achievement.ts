import request from '@/utils/request'

export interface Achievement {
  id: number
  title: string
  type: string
  authors: string
  publishInfo: string
  publishDate: string
  abstractText: string
  keywords: string
  attachmentUrl: string
  teamId: number
  teamName: string
  projectId: number
  projectName: string
  status: number
  createTime: string
}

export function getAchievementList(params?: {
  type?: string
  year?: number
  keyword?: string
}) {
  return request.get<Achievement[]>('/achievement/list', { params })
}

export function getAchievementById(id: number) {
  return request.get<Achievement>(`/achievement/${id}`)
}

export function createAchievement(data: Partial<Achievement>) {
  return request.post('/achievement', data)
}

export function updateAchievement(data: Partial<Achievement>) {
  return request.put('/achievement', data)
}

export function deleteAchievement(id: number) {
  return request.delete(`/achievement/${id}`)
}

export function shareAchievement(id: number) {
  return request.post(`/achievement/share/${id}`)
}

export function getPublicAchievement(shareCode: string) {
  return request.get(`/achievement/public/${shareCode}`)
}

export function getTeamPublicAchievements(teamId: number) {
  return request.get(`/achievement/team/${teamId}/public`)
}
