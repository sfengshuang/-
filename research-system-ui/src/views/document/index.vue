<template>
  <div class="document-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>文档协作</span>
          <el-button type="primary" @click="handleCreate" v-if="canCreateDocument">新建文档</el-button>
        </div>
      </template>

      <!-- 搜索和筛选 -->
      <div class="filter-bar">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索文档标题..."
          style="width: 250px;"
          clearable
          @clear="handleSearch"
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-select v-model="filterType" placeholder="文档类型" clearable style="width: 150px;" @change="handleFilterChange">
          <el-option label="全部类型" :value="undefined" />
          <el-option label="项目报告" value="项目报告" />
          <el-option label="研究论文" value="研究论文" />
          <el-option label="会议记录" value="会议记录" />
          <el-option label="技术方案" value="技术方案" />
          <el-option label="其他" value="其他" />
        </el-select>

        <el-select v-model="filterProject" placeholder="所属项目" clearable style="width: 200px;" @change="handleFilterChange">
          <el-option label="全部项目" :value="undefined" />
          <el-option
            v-for="project in projectList"
            :key="project.id"
            :label="project.name"
            :value="project.id"
          />
        </el-select>

        <el-button @click="handleReset">重置</el-button>
      </div>

      <el-table :data="filteredDocumentList" style="width: 100%; margin-top: 16px;" v-loading="loading">
        <el-table-column prop="title" label="文档标题" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="scope">
            <el-tag size="small">{{ scope.row.type || '其他' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="teamName" label="所属团队" width="150">
          <template #default="scope">
            {{ scope.row.teamName || scope.row.projectName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="authorName" label="创建者" />
        <el-table-column prop="updateTime" label="更新时间" />
        <el-table-column prop="version" label="版本" width="80" />
        <el-table-column label="操作" width="300">
          <template #default="scope">
            <el-button type="primary" link @click="handleEdit(scope.row)" v-if="canEditDocument(scope.row)">编辑</el-button>
            <el-button type="success" link @click="handleHistory(scope.row)">历史版本</el-button>
            <el-button type="warning" link @click="handleRecentActivity(scope.row)">最近活动</el-button>
            <el-button type="primary" link @click="handleShare(scope.row)">分享</el-button>
            <el-button type="danger" link @click="handleDelete(scope.row)" v-if="canDeleteDocument">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 创建/编辑文档对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'create' ? '新建文档' : '编辑文档'"
      width="600px"
      @close="resetForm"
    >
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="文档标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入文档标题" />
        </el-form-item>
        <el-form-item label="文档类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择文档类型" style="width: 100%">
            <el-option label="项目报告" value="项目报告" />
            <el-option label="研究论文" value="研究论文" />
            <el-option label="会议记录" value="会议记录" />
            <el-option label="技术方案" value="技术方案" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目" prop="projectId">
          <el-select v-model="form.projectId" placeholder="请选择所属项目" style="width: 100%">
            <el-option
              v-for="project in projectList"
              :key="project.id"
              :label="project.name"
              :value="project.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="团队" prop="teamId">
          <el-select v-model="form.teamId" placeholder="请选择所属团队" style="width: 100%" clearable>
            <el-option
              v-for="team in teamList"
              :key="team.id"
              :label="team.name"
              :value="team.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="文档内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder="请输入文档内容"
          />
        </el-form-item>
        <el-form-item label="文件URL">
          <el-input v-model="form.fileUrl" placeholder="可选：输入文件URL" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分享对话框 -->
    <el-dialog v-model="shareDialogVisible" title="分享文档" width="500px">
      <div class="share-content">
        <p class="share-title">{{ shareTitle }}</p>
        <el-alert type="info" :closable="false" show-icon>
          分享链接有效期为7天，获得链接的人可以查看此文档
        </el-alert>
        <div class="share-link-box">
          <el-input v-model="shareLink" readonly />
          <el-button type="primary" @click="copyShareLink" style="margin-left: 10px;">复制链接</el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 历史版本对话框 -->
    <el-dialog v-model="historyDialogVisible" title="历史版本" width="800px">
      <el-timeline>
        <el-timeline-item
          v-for="version in versionList"
          :key="version.id"
          :timestamp="version.editTime"
          placement="top"
        >
          <el-card>
            <div class="version-header">
              <el-tag type="primary">{{ version.version }}</el-tag>
              <span class="version-editor">{{ version.editorName }}</span>
            </div>
            <p class="version-comment">{{ version.comment || '无修改说明' }}</p>
            <div class="version-actions">
              <el-button size="small" @click="viewVersionContent(version)">查看内容</el-button>
              <el-button size="small" type="warning" @click="rollbackVersion(version)">回滚到此版本</el-button>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
    </el-dialog>

    <!-- 版本内容对话框 -->
    <el-dialog v-model="versionContentVisible" :title="`版本内容 - ${currentVersion?.version}`" width="900px">
      <div class="version-content">
        <pre>{{ currentVersion?.content }}</pre>
      </div>
    </el-dialog>

    <!-- 最近活动对话框 -->
    <el-dialog v-model="activityDialogVisible" title="最近活动" width="700px">
      <el-timeline>
        <el-timeline-item
          v-for="activity in recentActivities"
          :key="activity.id"
          :timestamp="activity.time"
          placement="top"
        >
          <el-card>
            <div class="activity-item">
              <el-tag :type="getActivityType(activity.type)">{{ getActivityLabel(activity.type) }}</el-tag>
              <span class="activity-user">{{ activity.userName }}</span>
              <span class="activity-desc">{{ activity.description }}</span>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
/**
 * 文档协作管理页面
 * 
 * 功能说明：
 * 1. 文档列表展示（支持搜索、筛选、分页）
 * 2. 文档创建、编辑、删除
 * 3. 文档分享（生成7天有效期的分享链接）
 * 4. 历史版本查看和回滚
 * 5. 最近活动查看
 * 6. 权限控制（根据用户角色显示不同操作按钮）
 * 
 * @author Research System Team
 * @version 1.0
 */

// ========== 导入依赖 ==========
import { ref, computed, onMounted } from 'vue'  // Vue 3 组合式 API
import { useRouter } from 'vue-router'          // 路由
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'  // Element Plus 组件
import { 
  getDocumentList,       // 获取文档列表
  deleteDocument,        // 删除文档
  createDocument,        // 创建文档
  updateDocument,        // 更新文档
  shareDocument,         // 分享文档
  getVersionHistory,     // 获取版本历史
  getVersionContent,     // 获取版本内容
  rollbackToVersion,     // 回滚版本
  type Document,         // 文档类型定义
  type DocumentVersion   // 文档版本类型定义
} from '@/api/document'
import { getProjectList } from '@/api/project'  // 获取项目列表
import request from '@/utils/request'           // HTTP 请求工具
import { Search } from '@element-plus/icons-vue' // 搜索图标
import { useUserStore } from '@/stores/user'    // 用户状态管理

/**
 * 用户状态管理
 * 用于获取当前登录用户信息和角色权限
 */
const userStore = useUserStore()

/**
 * 路由实例
 * 用于页面跳转
 */
const router = useRouter()

// ========== 数据状态 ==========

/**
 * 文档列表（经过搜索和筛选后的）
 * 用于表格展示
 */
const documentList = ref<Document[]>([])

/**
 * 所有文档列表（原始数据）
 * 用于前端搜索和筛选
 */
const allDocumentList = ref<Document[]>([])

/**
 * 项目列表
 * 用于创建/编辑文档时选择所属项目
 */
const projectList = ref<any[]>([])

/**
 * 加载状态
 * 用于显示加载动画
 */
const loading = ref(false)

/**
 * 创建/编辑对话框显示状态
 */
const dialogVisible = ref(false)

/**
 * 对话框类型：'create' - 创建文档，'edit' - 编辑文档
 */
const dialogType = ref<'create' | 'edit'>('create')

/**
 * 提交加载状态
 * 用于防止重复提交
 */
const submitLoading = ref(false)

/**
 * 表单引用
 * 用于表单验证
 */
const formRef = ref<FormInstance>()

// ========== 权限控制相关 ==========

/**
 * 文档权限缓存
 * 用于存储成员用户对各个文档的编辑权限
 * 键：文档ID，值：是否有编辑权限
 */
const documentPermissions = ref<Record<number, boolean>>({})

/**
 * 检查用户对指定文档的编辑权限
 * 通过调用后端API实时查询document_permission表
 * 
 * @param docId 文档ID
 * @returns 是否有编辑权限
 */
const checkDocumentPermission = async (docId: number): Promise<boolean> => {
  try {
    // 调用后端权限检查接口
    const response = await request.get('/document/permission/check', {
      params: { documentId: docId }
    }) as any
    // 返回canEdit字段
    return response?.canEdit === true
  } catch (error) {
    // 权限检查失败，默认返回无权限
    console.error('检查文档权限失败:', error)
    return false
  }
}

/**
 * 批量加载文档权限
 * 仅对member角色用户生效，检查其对每个文档的编辑权限
 * 用于在文档列表中正确显示/隐藏编辑按钮
 */
const loadDocumentPermissions = async () => {
  const role = userStore.userInfo?.role
  // 只有member角色需要检查文档权限（admin/leader/core有全部权限）
  if (role === 'member') {
    const userId = userStore.userInfo?.id
    // 遍历所有文档，检查权限
    for (const doc of allDocumentList.value) {
      // 只有非作者才需要检查权限（作者自动有编辑权限）
      if (doc.authorId !== userId) {
        const hasPermission = await checkDocumentPermission(doc.id)
        // 缓存权限结果
        documentPermissions.value[doc.id] = hasPermission
      }
    }
  }
}

// ========== 搜索和筛选 ==========

/**
 * 搜索关键词
 * 用于按文档标题搜索
 */
const searchKeyword = ref('')

/**
 * 文档类型筛选
 * 可选值：项目报告、研究论文、会议记录、技术方案、其他
 */
const filterType = ref<string | undefined>()

/**
 * 项目筛选
 * 用于按项目筛选文档
 */
const filterProject = ref<number | undefined>()

// ========== 分享对话框相关 ==========

/**
 * 分享对话框显示状态
 */
const shareDialogVisible = ref(false)

/**
 * 分享链接
 * 格式：http://localhost:5173/document/shared/{shareCode}
 */
const shareLink = ref('')

/**
 * 分享文档标题
 * 用于在分享对话框中显示
 */
const shareTitle = ref('')

// ========== 历史版本相关 ==========

/**
 * 历史版本对话框显示状态
 */
const historyDialogVisible = ref(false)

/**
 * 版本历史列表
 * 包含版本号、编辑者、编辑时间、修改说明等
 */
const versionList = ref<DocumentVersion[]>([])

/**
 * 版本内容对话框显示状态
 */
const versionContentVisible = ref(false)

/**
 * 当前选中的版本
 * 用于查看版本内容
 */
const currentVersion = ref<DocumentVersion | null>(null)

/**
 * 当前文档ID
 * 用于查询版本历史
 */
const currentDocumentId = ref<number>()

// ========== 最近活动相关 ==========

/**
 * 最近活动对话框显示状态
 */
const activityDialogVisible = ref(false)

/**
 * 最近活动列表
 * 包含活动类型、操作人、活动描述、时间等
 */
const recentActivities = ref<any[]>([])

// ========== 团队列表 ==========

/**
 * 团队列表
 * 用于创建/编辑文档时选择所属团队
 */
const teamList = ref<any[]>([])

// ========== 文档协作权限控制 ==========

/**
 * 判断当前用户是否有权限创建文档
 * 权限要求：admin、leader 或 core 角色
 * 
 * @returns 是否有创建权限
 */
const canCreateDocument = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader' || role === 'core'
})

/**
 * 判断当前用户是否有权限编辑指定文档
 * 
 * 权限判断逻辑（满足任一即可）：
 * 1. 用户角色为 admin、leader 或 core
 * 2. 用户是文档作者
 * 3. 用户是 member 角色，且在 document_permission 表中有 edit 或 admin 权限
 * 
 * @param doc 文档对象
 * @returns 是否有编辑权限
 */
const canEditDocument = (doc: Document) => {
  const role = userStore.userInfo?.role  // 用户角色
  const userId = userStore.userInfo?.id  // 用户ID
  const isCreator = doc.authorId === userId  // 是否是文档作者
  
  // 条件1：admin/leader/core 可以编辑所有文档
  if (role === 'admin' || role === 'leader' || role === 'core') {
    return true
  }
  
  // 条件2：文档作者可以编辑自己的文档
  if (isCreator) {
    return true
  }
  
  // 条件3：成员用户检查缓存的权限
  // 在页面加载时已通过 loadDocumentPermissions() 预加载
  if (role === 'member' && documentPermissions.value[doc.id]) {
    return true
  }
  
  // 默认无权限
  return false
}

/**
 * 判断当前用户是否有权限删除文档
 * 权限要求：admin 或 leader 角色
 * 
 * @returns 是否有删除权限
 */
const canDeleteDocument = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

const form = ref<Partial<Document>>({
  title: '',
  type: '',
  projectId: undefined,
  teamId: undefined,
  content: '',
  fileUrl: '',
  version: '1.0'
})

const rules = {
  title: [{ required: true, message: '请输入文档标题', trigger: 'blur' }],
  type: [{ required: true, message: '请选择文档类型', trigger: 'change' }],
  projectId: [{ required: true, message: '请选择所属项目', trigger: 'change' }],
  content: [{ required: true, message: '请输入文档内容', trigger: 'blur' }]
}

// 计算属性：筛选后的文档列表
const filteredDocumentList = computed(() => {
  let result = allDocumentList.value

  // 搜索过滤
  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    result = result.filter(doc => doc.title.toLowerCase().includes(keyword))
  }

  // 类型过滤
  if (filterType.value) {
    result = result.filter(doc => doc.type === filterType.value)
  }

  // 项目过滤
  if (filterProject.value) {
    result = result.filter(doc => doc.projectId === filterProject.value)
  }

  return result
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDocumentList()
    allDocumentList.value = (res as any) || []
    
    // 加载完文档后，检查成员用户的编辑权限
    await loadDocumentPermissions()
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const loadProjects = async () => {
  try {
    const res = await getProjectList()
    projectList.value = (res as any) || []
  } catch (error) {
    console.error('加载项目列表失败', error)
  }
}

const loadTeams = async () => {
  try {
    const res = await request.get('/team/list')
    teamList.value = (res as any) || []
  } catch (error) {
    console.error('加载团队列表失败', error)
  }
}

onMounted(() => {
  loadData()
  loadProjects()
  loadTeams()
})

const handleCreate = () => {
  dialogType.value = 'create'
  dialogVisible.value = true
}

const handleEdit = (row: Document) => {
  // 跳转到文档编辑器页面
  router.push(`/document/${row.id}`)
}

const handleHistory = async (row: Document) => {
  try {
    currentDocumentId.value = row.id
    const res = await getVersionHistory(row.id)
    versionList.value = (res as any) || []
    historyDialogVisible.value = true
  } catch (error) {
    ElMessage.error('加载版本历史失败')
  }
}

const viewVersionContent = async (version: DocumentVersion) => {
  try {
    const res = await getVersionContent(version.id)
    currentVersion.value = res as any
    versionContentVisible.value = true
  } catch (error) {
    ElMessage.error('加载版本内容失败')
  }
}

const rollbackVersion = async (version: DocumentVersion) => {
  try {
    await ElMessageBox.confirm(
      `确定要回滚到版本 ${version.version} 吗？此操作将覆盖当前内容。`,
      '确认回滚',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await rollbackToVersion(version.id)
    ElMessage.success('回滚成功')
    historyDialogVisible.value = false
    loadData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '回滚失败')
    }
  }
}

const handleRecentActivity = (row: Document) => {
  // 基于版本历史生成最近活动
  getVersionHistory(row.id).then((res: any) => {
    const versions = res || []
    recentActivities.value = versions.map((v: any, index: number) => ({
      id: v.id,
      type: index === 0 ? 'edit' : 'history',
      userName: v.editorName,
      description: `编辑了文档（${v.comment || '无说明'}）`,
      time: v.editTime
    }))
    activityDialogVisible.value = true
  }).catch(() => {
    ElMessage.error('加载活动记录失败')
  })
}

const getActivityType = (type: string) => {
  const map: Record<string, string> = {
    'create': 'success',
    'edit': 'primary',
    'history': 'info',
    'share': 'warning'
  }
  return map[type] || 'info'
}

const getActivityLabel = (type: string) => {
  const map: Record<string, string> = {
    'create': '创建',
    'edit': '编辑',
    'history': '历史',
    'share': '分享'
  }
  return map[type] || '其他'
}

const handleShare = async (row: Document) => {
  try {
    const res = await shareDocument(row.id) as any
    shareTitle.value = res.documentTitle
    shareLink.value = `${window.location.origin}${res.shareUrl}`
    shareDialogVisible.value = true
  } catch (error) {
    ElMessage.error('生成分享链接失败')
  }
}

const copyShareLink = () => {
  navigator.clipboard.writeText(shareLink.value)
  ElMessage.success('分享链接已复制到剪贴板')
}

const handleSearch = () => {
  // 搜索由计算属性自动处理
}

const handleFilterChange = () => {
  // 筛选由计算属性自动处理
}

const handleReset = () => {
  searchKeyword.value = ''
  filterType.value = undefined
  filterProject.value = undefined
}

const handleDelete = (row: Document) => {
  ElMessageBox.confirm(
    `确定要删除文档"${row.title}"吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    try {
      await deleteDocument(row.id)
      ElMessage.success('删除成功')
      loadData()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

const resetForm = () => {
  form.value = {
    title: '',
    type: '',
    projectId: undefined,
    content: '',
    fileUrl: '',
    version: '1.0'
  }
  formRef.value?.clearValidate()
}

const submitForm = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid: boolean) => {
    if (valid) {
      submitLoading.value = true
      try {
        if (dialogType.value === 'create') {
          await createDocument(form.value)
          ElMessage.success('创建成功')
        } else {
          await updateDocument(form.value)
          ElMessage.success('更新成功')
        }
        dialogVisible.value = false
        loadData()
      } catch (error) {
        ElMessage.error(dialogType.value === 'create' ? '创建失败' : '更新失败')
      } finally {
        submitLoading.value = false
      }
    }
  })
}
</script>

<style scoped lang="scss">
.document-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .filter-bar {
    display: flex;
    gap: 16px;
    align-items: center;
    flex-wrap: wrap;
  }

  .share-content {
    .share-title {
      font-size: 16px;
      font-weight: bold;
      margin-bottom: 16px;
    }

    .share-link-box {
      display: flex;
      margin-top: 16px;
    }
  }

  .version-header {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 8px;

    .version-editor {
      color: #606266;
      font-size: 14px;
    }
  }

  .version-comment {
    color: #909399;
    font-size: 13px;
    margin: 8px 0;
  }

  .version-actions {
    margin-top: 12px;
    display: flex;
    gap: 8px;
  }

  .version-content {
    pre {
      background-color: #f5f7fa;
      padding: 16px;
      border-radius: 4px;
      overflow-x: auto;
      line-height: 1.6;
      font-size: 14px;
      white-space: pre-wrap;
      word-wrap: break-word;
    }
  }

  .activity-item {
    display: flex;
    align-items: center;
    gap: 12px;

    .activity-user {
      font-weight: 500;
      color: #303133;
    }

    .activity-desc {
      color: #606266;
    }
  }
}
</style>