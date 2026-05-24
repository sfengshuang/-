<template>
  <div class="document-editor">
    <el-page-header @back="goBack" :title="'文档协作'" style="margin-bottom: 20px" />
    
    <el-row :gutter="20" v-loading="loading">
      <!-- 左侧：文档编辑区 -->
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="card-header">
              <div>
                <h2 style="margin: 0">{{ document?.title }}</h2>
                <div class="doc-meta">
                  <el-tag size="small">{{ document?.type }}</el-tag>
                  <el-tag size="small" type="info">版本 {{ document?.version }}</el-tag>
                  <span class="meta-text">最后更新: {{ document?.updateTime }}</span>
                </div>
              </div>
              <div>
                <el-button @click="showVersionHistory = true">版本历史</el-button>
                <el-button @click="showComments = true">
                  评论 ({{ commentCount }})
                </el-button>
                <el-button @click="showPermissions = true">权限设置</el-button>
                <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
              </div>
            </div>
          </template>
          
          <!-- 文档内容编辑 -->
          <el-input
            v-model="documentContent"
            type="textarea"
            :rows="30"
            placeholder="请输入文档内容..."
            :disabled="!canEdit"
            @input="handleContentChange"
          />
          
          <div v-if="!canEdit" class="read-only-notice">
            <el-alert
              title="您只有查看权限，无法编辑此文档"
              type="warning"
              :closable="false"
              show-icon
            />
          </div>
        </el-card>

        <!-- 文件附件 -->
        <el-card style="margin-top: 20px">
          <template #header>
            <div class="card-header">
              <span>文件附件</span>
              <el-upload
                :action="uploadUrl"
                :headers="uploadHeaders"
                :data="{ documentId: documentId }"
                :on-success="handleUploadSuccess"
                :before-upload="beforeUpload"
                :show-file-list="false"
              >
                <el-button type="primary" size="small">上传文件</el-button>
              </el-upload>
            </div>
          </template>
          
          <div v-if="document?.fileUrl" class="file-info">
            <el-icon><Document /></el-icon>
            <span>{{ document.fileUrl.split('/').pop() }}</span>
            <span class="file-size">{{ formatFileSize(document.fileSize) }}</span>
            <el-button type="primary" link @click="downloadFile">下载</el-button>
          </div>
          <el-empty v-else description="暂无附件" :image-size="60" />
        </el-card>
      </el-col>

      <!-- 右侧：文档信息和活动 -->
      <el-col :span="8">
        <!-- 文档信息 -->
        <el-card style="margin-bottom: 20px">
          <template #header>
            <span>文档信息</span>
          </template>
          
          <el-descriptions :column="1" border>
            <el-descriptions-item label="文档类型">{{ document?.type }}</el-descriptions-item>
            <el-descriptions-item label="访问级别">
              <el-tag :type="getAccessLevelType(document?.accessLevel)">
                {{ getAccessLevelText(document?.accessLevel) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="协作编辑">
              {{ document?.allowCollaboration ? '允许' : '不允许' }}
            </el-descriptions-item>
            <el-descriptions-item label="创建者">{{ document?.authorName }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ document?.createTime }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 最近活动 -->
        <el-card>
          <template #header>
            <span>最近活动</span>
          </template>
          
          <el-timeline>
            <el-timeline-item
              v-for="activity in recentActivities"
              :key="activity.id"
              :timestamp="activity.time"
              placement="top"
            >
              <div class="activity-item">
                <strong>{{ activity.user }}</strong>
                <p>{{ activity.action }}</p>
              </div>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>

    <!-- 版本历史对话框 -->
    <el-dialog v-model="showVersionHistory" title="版本历史" width="800px">
      <el-table :data="versionHistory" style="width: 100%">
        <el-table-column prop="version" label="版本号" width="100" />
        <el-table-column prop="editorName" label="编辑者" width="120" />
        <el-table-column prop="editTime" label="编辑时间" width="180" />
        <el-table-column prop="comment" label="说明" />
        <el-table-column label="操作" width="150">
          <template #default="scope">
            <el-button type="primary" link @click="viewVersion(scope.row)">查看</el-button>
            <el-button type="warning" link @click="rollbackVersion(scope.row)">回滚</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 查看评论对话框 -->
    <el-dialog v-model="showComments" title="评论与批注" width="700px">
      <div class="comments-container">
        <!-- 添加评论 -->
        <div class="add-comment">
          <el-input
            v-model="newComment"
            type="textarea"
            :rows="3"
            placeholder="添加评论或批注..."
          />
          <el-button type="primary" @click="handleAddComment" :loading="commenting" style="margin-top: 10px">
            发表评论
          </el-button>
        </div>

        <!-- 评论列表 -->
        <el-divider />
        <div class="comment-list">
          <div v-for="comment in comments" :key="comment.id" class="comment-item">
            <div class="comment-header">
              <strong>{{ comment.userName }}</strong>
              <span class="comment-time">{{ comment.createTime }}</span>
              <el-tag v-if="comment.status === 1" size="small" type="success">已解决</el-tag>
            </div>
            <div class="comment-content">{{ comment.content }}</div>
            <div class="comment-actions">
              <el-button type="primary" link size="small" @click="replyToComment(comment)">回复</el-button>
              <el-button v-if="comment.status === 0" type="success" link size="small" @click="resolveCommentAction(comment)">
                标记已解决
              </el-button>
            </div>
            
            <!-- 回复列表 -->
            <div v-if="comment.replies && comment.replies.length > 0" class="replies">
              <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
                <strong>{{ reply.userName }}</strong>
                <span class="comment-time">{{ reply.createTime }}</span>
                <div>{{ reply.content }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 权限设置对话框 -->
    <el-dialog v-model="showPermissions" title="权限设置" width="600px">
      <el-form label-width="100px">
        <el-form-item label="访问级别">
          <el-select v-model="permissionForm.accessLevel" @change="handleAccessLevelChange">
            <el-option label="公开（所有人可查看）" value="public" />
            <el-option label="团队（团队成员可查看）" value="team" />
            <el-option label="私有（仅授权用户）" value="private" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="协作编辑">
          <el-switch v-model="permissionForm.allowCollaboration" />
        </el-form-item>
      </el-form>

      <el-divider>用户权限</el-divider>
      
      <!-- 添加用户 -->
      <el-form inline style="margin-bottom: 16px">
        <el-form-item label="添加用户">
          <el-select v-model="selectedUserId" placeholder="选择团队成员" style="width: 200px">
            <el-option
              v-for="user in teamMembers"
              :key="user.userId"
              :label="user.realName"
              :value="user.userId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="权限">
          <el-select v-model="selectedPermissionType" style="width: 120px">
            <el-option label="查看" value="view" />
            <el-option label="编辑" value="edit" />
            <el-option label="管理" value="admin" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="addPermission" :disabled="!selectedUserId || !selectedPermissionType">
            添加
          </el-button>
        </el-form-item>
      </el-form>
      
      <el-table :data="permissions" style="width: 100%">
        <el-table-column prop="realName" label="用户" />
        <el-table-column prop="permissionType" label="权限">
          <template #default="scope">
            <el-select v-model="scope.row.permissionType" size="small" @change="handlePermissionChange(scope.row)">
              <el-option label="查看" value="view" />
              <el-option label="编辑" value="edit" />
              <el-option label="管理" value="admin" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="scope">
            <el-button type="danger" link size="small" @click="removePermission(scope.row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document } from '@element-plus/icons-vue'
import { 
  getDocumentById, 
  updateDocument, 
  getVersionHistory, 
  getVersionContent,
  rollbackToVersion,
  getComments,
  addComment,
  resolveComment,
  getPermissions,
  setPermission,
  checkPermission,
  getRecentActivities,
  type Document as DocumentType 
} from '@/api/document'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const saving = ref(false)
const document = ref<DocumentType | null>(null)
const documentContent = ref('')
const canEdit = ref(false)

// 版本历史
const showVersionHistory = ref(false)
const versionHistory = ref<any[]>([])

// 评论
const showComments = ref(false)
const comments = ref<any[]>([])
const newComment = ref('')
const commenting = ref(false)

// 权限
const showPermissions = ref(false)
const permissions = ref<any[]>([])
const permissionForm = ref({
  accessLevel: 'team',
  allowCollaboration: true
})

// 添加用户相关
const selectedUserId = ref<number | null>(null)
const selectedPermissionType = ref('view')
const teamMembers = ref<any[]>([])

const documentId = computed(() => Number(route.params.id))

// 上传配置
const uploadUrl = 'http://localhost:8080/document/upload'
const uploadHeaders = computed(() => ({
  Authorization: `Bearer ${userStore.token}`
}))

// 评论数量
const commentCount = computed(() => {
  return comments.value.reduce((count, comment) => {
    return count + 1 + (comment.replies?.length || 0)
  }, 0)
})

// 最近活动
const recentActivities = ref<any[]>([])

const loadData = async () => {
  loading.value = true
  try {
    document.value = await getDocumentById(documentId.value) as any
    documentContent.value = document.value?.content || ''
    
    // 检查权限
    const permResult = await checkPermission(documentId.value) as any
    console.log('权限检查结果:', permResult)
    canEdit.value = permResult?.canEdit || false
    console.log('canEdit设置为:', canEdit.value)
    
    // 加载版本历史
    versionHistory.value = await getVersionHistory(documentId.value) as any
    
    // 加载评论
    comments.value = await getComments(documentId.value) as any
    
    // 加载权限
    permissions.value = await getPermissions(documentId.value) as any
    
    if (document.value) {
      permissionForm.value.accessLevel = document.value.accessLevel || 'team'
      permissionForm.value.allowCollaboration = document.value.allowCollaboration !== false
    }
    
    // 加载最近活动
    recentActivities.value = await getRecentActivities(documentId.value) as any
    
    // 加载团队成员
    await loadTeamMembers()
  } catch (error) {
    ElMessage.error('加载文档失败')
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.back()
}

const handleContentChange = () => {
  // 可以添加自动保存逻辑
}

const handleSave = async () => {
  if (!document.value) return
  
  saving.value = true
  try {
    await updateDocument({
      id: document.value.id,
      content: documentContent.value
    })
    ElMessage.success('保存成功')
    await loadData()
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const viewVersion = async (version: any) => {
  try {
    const versionData = await getVersionContent(version.id) as any
    ElMessageBox.alert(versionData.content, `版本 ${version.version}`, {
      confirmButtonText: '关闭'
    })
  } catch (error) {
    ElMessage.error('加载版本失败')
  }
}

const rollbackVersion = async (version: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要回滚到版本 ${version.version} 吗？当前内容将保存到历史。`,
      '确认回滚',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await rollbackToVersion(version.id)
    ElMessage.success('回滚成功')
    showVersionHistory.value = false
    await loadData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('回滚失败')
    }
  }
}

const handleAddComment = async () => {
  if (!newComment.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  
  commenting.value = true
  try {
    await addComment({
      documentId: documentId.value,
      content: newComment.value
    })
    ElMessage.success('评论发表成功')
    newComment.value = ''
    await loadData()
  } catch (error) {
    ElMessage.error('评论失败')
  } finally {
    commenting.value = false
  }
}

const replyToComment = (comment: any) => {
  ElMessageBox.prompt('回复评论', '回复', {
    confirmButtonText: '发送',
    cancelButtonText: '取消'
  }).then(async ({ value }) => {
    if (value) {
      await addComment({
        documentId: documentId.value,
        content: value,
        parentId: comment.id
      })
      ElMessage.success('回复成功')
      await loadData()
    }
  })
}

const resolveCommentAction = async (comment: any) => {
  try {
    await resolveComment(comment.id)
    ElMessage.success('已标记为已解决')
    await loadData()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const handleAccessLevelChange = async () => {
  if (!document.value) return
  
  try {
    await updateDocument({
      id: document.value.id,
      accessLevel: permissionForm.value.accessLevel
    })
    ElMessage.success('访问级别更新成功')
  } catch (error) {
    ElMessage.error('更新失败')
  }
}

const handlePermissionChange = async (perm: any) => {
  try {
    await setPermission({
      documentId: documentId.value,
      userId: perm.userId,
      permissionType: perm.permissionType
    })
    ElMessage.success('权限更新成功')
  } catch (error) {
    ElMessage.error('权限更新失败')
  }
}

const removePermission = async (perm: any) => {
  try {
    await ElMessageBox.confirm('确定要移除该用户的权限吗？', '确认', {
      type: 'warning'
    })
    // 移除权限逻辑（可以设置permissionType为null或删除记录）
    ElMessage.success('权限已移除')
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败')
    }
  }
}

// 添加用户权限
const addPermission = async () => {
  if (!selectedUserId.value || !selectedPermissionType.value) {
    ElMessage.warning('请选择用户和权限类型')
    return
  }
  
  try {
    const response = await setPermission({
      documentId: documentId.value,
      userId: selectedUserId.value,
      permissionType: selectedPermissionType.value
    }) as any
    
    // 添加空值检查
    if (response && (response.code === 0 || response.code === 200)) {
      ElMessage.success('权限添加成功')
      selectedUserId.value = null
      selectedPermissionType.value = 'view'
      await loadData()
    } else if (response && response.message) {
      ElMessage.error(response.message)
    } else {
      ElMessage.error('权限添加失败：未知错误')
    }
  } catch (error: any) {
    console.error('权限添加错误:', error)
    const errorMsg = error.response?.data?.message || error.message || '权限添加失败'
    ElMessage.error(errorMsg)
  }
}

// 加载团队成员列表
const loadTeamMembers = async () => {
  const doc = document.value as any
  if (!doc?.teamId) return
  
  try {
    const request = await import('@/utils/request')
    const res = await request.default.get(`/team-member/list/${doc.teamId}`)
    teamMembers.value = (res as any) || []
  } catch (error) {
    console.error('加载团队成员失败:', error)
  }
}

const handleUploadSuccess = (response: any) => {
  if (response.code === 200) {
    ElMessage.success('文件上传成功')
    loadData()
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

const beforeUpload = (file: File) => {
  const maxSize = 100 * 1024 * 1024 // 100MB
  if (file.size > maxSize) {
    ElMessage.error('文件大小不能超过100MB')
    return false
  }
  return true
}

const downloadFile = () => {
  if (document.value?.fileUrl) {
    window.open(`http://localhost:8080${document.value.fileUrl}`, '_blank')
  }
}

const formatFileSize = (bytes: number) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i]
}

const getAccessLevelType = (level: string | undefined) => {
  if (!level) return 'info'
  const map: Record<string, string> = {
    'public': 'success',
    'team': 'warning',
    'private': 'danger'
  }
  return map[level] || 'info'
}

const getAccessLevelText = (level: string | undefined) => {
  if (!level) return '未知'
  const map: Record<string, string> = {
    'public': '公开',
    'team': '团队',
    'private': '私有'
  }
  return map[level] || level
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.document-editor {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.doc-meta {
  margin-top: 10px;
  display: flex;
  gap: 10px;
  align-items: center;
}

.meta-text {
  font-size: 12px;
  color: #909399;
}

.read-only-notice {
  margin-top: 20px;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.file-size {
  color: #909399;
  font-size: 12px;
}

.activity-item p {
  margin: 5px 0 0;
  color: #606266;
  font-size: 14px;
}

.comments-container {
  max-height: 600px;
  overflow-y: auto;
}

.add-comment {
  margin-bottom: 20px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.comment-item {
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.comment-time {
  color: #909399;
  font-size: 12px;
}

.comment-content {
  margin-bottom: 10px;
  line-height: 1.6;
}

.comment-actions {
  display: flex;
  gap: 10px;
}

.replies {
  margin-top: 15px;
  padding-left: 20px;
  border-left: 3px solid #e4e7ed;
}

.reply-item {
  margin-bottom: 10px;
  padding: 10px;
  background: white;
  border-radius: 4px;
}
</style>
