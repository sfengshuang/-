import request from '@/utils/request'

export interface Document {
  id: number
  title: string
  content: string
  type: string
  projectId: number
  projectName?: string
  authorId: number
  authorName?: string
  version: string
  fileUrl: string
  fileSize: number
  status: number
  accessLevel: string
  allowCollaboration: boolean
  createTime: string
  updateTime: string
}

export interface DocumentVersion {
  id: number
  version: string
  content: string
  editorName: string
  editorUsername: string
  editTime: string
  comment: string
}

export interface DocumentComment {
  id: number
  content: string
  lineNumber?: number
  selectedText?: string
  userName: string
  userUsername: string
  status: number
  createTime: string
  replies: DocumentComment[]
}

export interface DocumentPermission {
  id: number
  userId: number
  username: string
  realName: string
  permissionType: string
}

export function getDocumentList(params?: {
  projectId?: number
  type?: string
}) {
  return request.get<Document[]>('/document/list', { params })
}

export function getDocumentById(id: number) {
  return request.get<Document>(`/document/${id}`)
}

export function createDocument(data: Partial<Document>) {
  return request.post('/document', data)
}

export function updateDocument(data: Partial<Document>) {
  return request.put('/document', data)
}

export function deleteDocument(id: number) {
  return request.delete(`/document/${id}`)
}

// 版本管理
export function getVersionHistory(documentId: number) {
  return request.get<DocumentVersion[]>(`/document/version/list/${documentId}`)
}

export function getVersionContent(versionId: number) {
  return request.get<DocumentVersion>(`/document/version/${versionId}`)
}

export function rollbackToVersion(versionId: number) {
  return request.put(`/document/version/rollback/${versionId}`)
}

// 最近活动
export function getRecentActivities(documentId: number) {
  return request.get<any[]>(`/document/activity/recent/${documentId}`)
}

// 评论管理
export function getComments(documentId: number) {
  return request.get<DocumentComment[]>(`/document/comment/list/${documentId}`)
}

export function addComment(data: {
  documentId: number
  content: string
  lineNumber?: number
  selectedText?: string
  parentId?: number
}) {
  return request.post('/document/comment', data)
}

export function resolveComment(commentId: number) {
  return request.put(`/document/comment/resolve/${commentId}`)
}

// 权限管理
export function getPermissions(documentId: number) {
  return request.get<DocumentPermission[]>(`/document/permission/list/${documentId}`)
}

export function setPermission(data: {
  documentId: number
  userId: number
  permissionType: string
}) {
  return request.post('/document/permission', data)
}

export function checkPermission(documentId: number, userId?: number) {
  return request.get<{ canView: boolean, canEdit: boolean }>('/document/permission/check', {
    params: { documentId, userId }
  })
}

// 文件上传
export function uploadFile(file: File, documentId?: number) {
  const formData = new FormData()
  formData.append('file', file)
  if (documentId) {
    formData.append('documentId', documentId.toString())
  }
  
  return request.post('/document/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

// 文档分享
export interface ShareResult {
  shareCode: string
  shareUrl: string
  documentId: number
  documentTitle: string
  expireTime: string
}

export function shareDocument(documentId: number) {
  return request.post<ShareResult>('/document/share', null, {
    params: { documentId }
  })
}

export function getSharedDocument(shareCode: string) {
  return request.get<Document>(`/document/shared/${shareCode}`)
}
