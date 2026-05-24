import request from '@/utils/request'

export interface FundingExpense {
  id: number
  projectId: number
  projectName: string
  category: string
  amount: number
  description: string
  invoiceUrl: string
  applicantId: number
  applicantName: string
  applyTime: string
  status: number
  reviewerId: number
  reviewerName: string
  reviewTime: string
  reviewComment: string
}

export interface FundingStatistics {
  totalFunding: number
  usedFunding: number
  remainingFunding: number
  expenseCount: number
}

export function getExpenseList(params?: {
  projectId?: number
  status?: number
}) {
  return request.get<FundingExpense[]>('/funding/expense/list', { params })
}

export function getFundingStatistics(projectId: number) {
  return request.get<FundingStatistics>(`/funding/statistics/${projectId}`)
}

export function createExpense(data: Partial<FundingExpense>) {
  return request.post('/funding/expense', data)
}

export function auditExpense(id: number, status: number, comment?: string) {
  return request.put(`/funding/expense/audit/${id}`, null, { params: { status, comment } })
}

export function cancelExpense(id: number) {
  return request.delete(`/funding/expense/${id}`)
}

export function getFundingReport(projectId: number) {
  return request.get(`/funding/report/${projectId}`)
}
