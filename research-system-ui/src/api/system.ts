import request from '@/utils/request'

export interface SystemUser {
  id: number
  username: string
  realName: string
  avatar: string
  role: string
  email: string
  phone: string
  studentId: string
  department: string
  status: number
}

export function getUserList(params?: { current?: number; size?: number; username?: string; role?: string }) {
  return request.get('/system/user/page', { params })
}

export function createUser(data: Partial<SystemUser>) {
  return request.post('/system/user', data)
}

export function updateUser(data: Partial<SystemUser>) {
  return request.put('/system/user', data)
}

export function resetPassword(id: number) {
  return request.put(`/system/user/resetPassword/${id}`)
}

export function updateUserStatus(id: number, status: number) {
  return request.put(`/system/user/status/${id}`, null, { params: { status } })
}

export function deleteUser(id: number) {
  return request.delete(`/system/user/${id}`)
}

// 项目审核
export interface PendingProject {
  id: number
  name: string
  applicant: string
  applyTime: string
  type: string
  status: number
  stage: string
}

export function getPendingProjects() {
  return request.get<PendingProject[]>('/system/project/pending')
}

export function approveProject(id: number, approved: boolean, comment?: string) {
  return request.put(`/system/project/approve/${id}`, null, { params: { approved, comment } })
}

export function completeProject(id: number, approved: boolean, comment?: string) {
  return request.put(`/system/project/complete/${id}`, null, { params: { approved, comment } })
}
