import request from '@/utils/request'

export interface Project {
  id: number
  name: string
  source: string
  description: string
  teamId: number
  leaderId: number
  totalFunding: number
  fundingCategories: string
  stage: string
  progress: number
  startDate: string
  endDate: string
  status: number
  createTime: string
}

export interface ProjectTask {
  id: number
  projectId: number
  title: string
  description: string
  assigneeId: number
  assigneeName: string
  assigneeUsername: string
  priority: number
  status: number
  startDate: string
  dueDate: string
  completedDate: string
  createTime: string
}

export interface TaskStatistics {
  total: number
  notStarted: number
  inProgress: number
  completed: number
  overdue: number
}

export interface ProjectMember {
  id: number
  userId: number
  username: string
  realName: string
  department: string
  role: string
  joinTime: string
}

export interface FundingBudget {
  id: number
  projectId: number
  category: string
  amount: number
  description: string
}

export interface FundingExpense {
  id: number
  category: string
  amount: number
  description: string
  status: number
  applyTime: string
  applicantName: string
}

export interface FundingStatistics {
  totalFunding: number
  budgetTotal: number
  used: number
  remaining: number
  budgets: FundingBudget[]
  expenses: FundingExpense[]
}

export interface ProjectDetail {
  project: Project
  taskStats: {
    total: number
    notStarted: number
    inProgress: number
    completed: number
    completionRate: number
  }
  tasks: ProjectTask[]
  members: ProjectMember[]
  fundingStats: FundingStatistics
}

export function getProjectDetail(id: number) {
  return request.get<ProjectDetail>(`/project/${id}`)
}

export function getTaskList(projectId: number) {
  return request.get<{ tasks: ProjectTask[], statistics: TaskStatistics }>(`/project/task/list/${projectId}`)
}

export function createTask(data: Partial<ProjectTask>) {
  return request.post('/project/task', data)
}

export function updateTaskStatus(id: number, status: number, progress?: number) {
  return request.put(`/project/task/status/${id}`, null, { params: { status, progress } })
}

export function deleteTask(id: number) {
  return request.delete(`/project/task/${id}`)
}

export function updateProjectProgress(id: number, progress: number) {
  return request.put(`/project/progress/${id}`, null, { params: { progress } })
}

export function autoCalculateProgress(id: number) {
  return request.put<number>(`/project/auto-progress/${id}`)
}

export function updateProjectStage(id: number, stage: string) {
  return request.put(`/project/stage/${id}`, null, { params: { stage } })
}

// 保留旧API以兼容
export function getProjectList() {
  return request.get<Project[]>('/project/list')
}

export function getProjectById(id: number) {
  return request.get<Project>(`/project/${id}`)
}

export function getProjectPage(params: {
  current?: number
  size?: number
  name?: string
  stage?: string
}) {
  return request.get<any>('/project/page', { params })
}

export function createProject(data: Partial<Project>) {
  return request.post('/project', data)
}

export function updateProject(data: Partial<Project>) {
  return request.put('/project', data)
}

export function auditProject(id: number, status: number) {
  return request.put(`/project/audit/${id}`, null, { params: { status } })
}

export function deleteProject(id: number) {
  return request.delete(`/project/${id}`)
}
