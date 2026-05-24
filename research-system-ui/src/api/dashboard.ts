import request from '@/utils/request'

export interface DashboardStatistics {
  projectCount: number
  teamMemberCount: number
  documentCount: number
  achievementCount: number
  totalFunding: number
  usedFunding: number
  remainingFunding: number
  pendingProjectCount: number
  pendingExpenseCount: number
}

export function getDashboardStatistics() {
  return request.get<DashboardStatistics>('/dashboard/statistics')
}

// 项目进度报表（甘特图数据）
export interface GanttTask {
  id: number
  name: string
  startDate: string
  endDate: string
  status: number
  progress: number
  assignee?: number
}

export interface GanttProject {
  id: number
  name: string
  startDate: string
  endDate: string
  status: number
  tasks: GanttTask[]
  overallProgress: number
}

export interface GanttData {
  projects: GanttProject[]
  total: number
}

export function getProjectProgress(params?: { projectId?: number; teamId?: number }) {
  return request.get<GanttData>('/dashboard/project-progress', { params })
}

// 经费支出报表（饼图/柱状图数据）
export interface PieDataItem {
  category: string
  amount: number
}

export interface BarDataItem {
  month: string
  amount: number
}

export interface FundingExpenseData {
  pieData: PieDataItem[]
  barData: BarDataItem[]
  totalExpense: number
  expenseCount: number
}

export function getFundingExpense(params?: { projectId?: number; startDate?: string; endDate?: string }) {
  return request.get<FundingExpenseData>('/dashboard/funding-expense', { params })
}

// 成果产出报表（折线图数据）
export interface LineDataItem {
  month: string
  count: number
}

export interface TypeDataItem {
  type: string
  count: number
}

export interface AchievementOutputData {
  lineData: LineDataItem[]
  typeData: TypeDataItem[]
  totalAchievements: number
}

export function getAchievementOutput(params?: { teamId?: number; projectId?: number; years?: number }) {
  return request.get<AchievementOutputData>('/dashboard/achievement-output', { params })
}

// 大模型智能分析
export interface AIAnalysis {
  trendAnalysis: string
  anomalyDetection: string
  decisionSuggestions: string
}

export function getAIAnalysis(params: { type: 'project' | 'funding' | 'achievement'; data: any }) {
  return request.post<AIAnalysis>('/dashboard/ai-analysis', params)
}
