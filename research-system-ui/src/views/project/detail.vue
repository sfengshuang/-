<template>
  <div class="project-detail">
    <el-page-header @back="goBack" :title="'项目详情'" style="margin-bottom: 20px" />
    
    <el-row :gutter="20" v-loading="loading">
      <!-- 左侧：项目信息和任务 -->
      <el-col :span="16">
        <!-- 项目基本信息 -->
        <el-card style="margin-bottom: 20px">
          <template #header>
            <div class="card-header">
              <span>项目信息</span>
              <el-tag :type="getStageType(detail?.project?.stage || '')">{{ detail?.project?.stage }}</el-tag>
            </div>
          </template>
          
          <el-descriptions :column="2" border>
            <el-descriptions-item label="项目名称">{{ detail?.project?.name }}</el-descriptions-item>
            <el-descriptions-item label="项目来源">{{ detail?.project?.source }}</el-descriptions-item>
            <el-descriptions-item label="项目状态">
              <el-tag :type="getStatusType(detail?.project?.status ?? 0)">
                {{ getStatusText(detail?.project?.status ?? 0) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="项目进度">
              <div style="display: flex; align-items: center; gap: 10px">
                <el-progress :percentage="detail?.project?.progress || 0" style="width: 200px" />
                <el-button 
                  v-if="canUpdateProgress"
                  type="primary" 
                  size="small" 
                  @click="handleUpdateProjectProgress"
                >
                  更新进度
                </el-button>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="经费总额">
              <span style="color: #f56c6c; font-weight: bold">
                ¥{{ (detail?.project?.totalFunding || 0).toLocaleString() }}
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="开始日期">{{ detail?.project?.startDate }}</el-descriptions-item>
            <el-descriptions-item label="结束日期">{{ detail?.project?.endDate }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ detail?.project?.createTime }}</el-descriptions-item>
            <el-descriptions-item label="项目简介" :span="2">
              {{ detail?.project?.description || '暂无简介' }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 任务统计 -->
        <el-card style="margin-bottom: 20px">
          <template #header>
            <div class="card-header">
              <span>任务管理</span>
              <el-button type="primary" @click="handleAddTask" v-if="canAssignTask">分配任务</el-button>
            </div>
          </template>
          
          <!-- 任务统计卡片 -->
          <el-row :gutter="10" style="margin-bottom: 20px">
            <el-col :span="6">
              <el-card shadow="hover" class="stat-card">
                <div class="stat-value">{{ detail?.taskStats?.total || 0 }}</div>
                <div class="stat-label">总任务</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="hover" class="stat-card stat-not-started">
                <div class="stat-value">{{ detail?.taskStats?.notStarted || 0 }}</div>
                <div class="stat-label">未开始</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="hover" class="stat-card stat-in-progress">
                <div class="stat-value">{{ detail?.taskStats?.inProgress || 0 }}</div>
                <div class="stat-label">进行中</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="hover" class="stat-card stat-completed">
                <div class="stat-value">{{ detail?.taskStats?.completed || 0 }}</div>
                <div class="stat-label">已完成</div>
              </el-card>
            </el-col>
          </el-row>
          
          <!-- 任务列表 -->
          <el-table :data="detail?.tasks || []" style="width: 100%">
            <el-table-column prop="title" label="任务标题" />
            <el-table-column prop="assigneeName" label="负责人" width="120" />
            <el-table-column label="优先级" width="100">
              <template #default="scope">
                <el-tag :type="getPriorityType(scope.row.priority)">
                  {{ getPriorityText(scope.row.priority) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="进度" width="150">
              <template #default="scope">
                <el-progress 
                  :percentage="scope.row.progress || 0" 
                  :color="getProgressColor(scope.row.progress)"
                  style="width: 100px"
                />
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="scope">
                <el-select 
                  v-model="scope.row.status" 
                  @change="handleStatusChange(scope.row)"
                  size="small"
                >
                  <el-option label="未开始" :value="0" />
                  <el-option label="进行中" :value="1" />
                  <el-option label="已完成" :value="2" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column prop="dueDate" label="截止时间" width="120" />
            <el-table-column label="操作" width="200">
              <template #default="scope">
                <!-- 更新进度：所有人都可以更新自己负责任务的进度 -->
                <el-button 
                  type="primary" 
                  link 
                  @click="handleUpdateProgress(scope.row)"
                  v-if="isTaskAssignee(scope.row) || canManageTask"
                >
                  更新进度
                </el-button>
                
                <!-- 上传文件：所有人都可以上传自己负责任务的文件 -->
                <el-button 
                  type="success" 
                  link 
                  @click="handleUploadFile(scope.row)"
                  v-if="isTaskAssignee(scope.row) || canManageTask"
                >
                  上传文件
                </el-button>
                
                <!-- 删除：仅admin和leader可以删除 -->
                <el-button 
                  type="danger" 
                  link 
                  @click="handleDeleteTask(scope.row)"
                  v-if="canDeleteTask"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 右侧：团队成员和经费 -->
      <el-col :span="8">
        <!-- 团队成员 -->
        <el-card style="margin-bottom: 20px">
          <template #header>
            <div class="card-header">
              <span>团队成员</span>
              <el-button type="primary" size="small" @click="handleAddMember" v-if="canManageMember">添加成员</el-button>
            </div>
          </template>
          
          <el-table :data="detail?.members || []" style="width: 100%">
            <el-table-column prop="realName" label="姓名" />
            <el-table-column prop="department" label="部门" width="100" />
            <el-table-column label="角色" width="100">
              <template #default="scope">
                <el-tag :type="getRoleType(scope.row.role)" size="small">
                  {{ getRoleText(scope.row.role) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" v-if="canManageMember">
              <template #default="scope">
                <el-button type="danger" link size="small" @click="handleRemoveMember(scope.row)">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <!-- 经费统计 -->
        <el-card style="margin-bottom: 20px">
          <template #header>
            <span>经费使用</span>
          </template>
          
          <el-descriptions :column="1" border>
            <el-descriptions-item label="经费总额">
              <span style="color: #409eff; font-weight: bold">
                ¥{{ (detail?.fundingStats?.totalFunding || 0).toLocaleString() }}
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="已使用">
              <span style="color: #f56c6c">
                ¥{{ (detail?.fundingStats?.used || 0).toLocaleString() }}
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="剩余">
              <span style="color: #67c23a; font-weight: bold">
                ¥{{ (detail?.fundingStats?.remaining || 0).toLocaleString() }}
              </span>
            </el-descriptions-item>
          </el-descriptions>
          
          <!-- 经费使用进度条 -->
          <div style="margin-top: 15px">
            <div style="margin-bottom: 5px; font-size: 12px; color: #606266">
              使用率: {{ fundingUsagePercent }}%
            </div>
            <el-progress 
              :percentage="fundingUsagePercent" 
              :color="fundingUsageColor"
            />
          </div>
        </el-card>

        <!-- 经费分项预算 -->
        <el-card v-if="detail?.fundingStats?.budgets?.length">
          <template #header>
            <span>分项预算</span>
          </template>
          
          <el-table :data="detail?.fundingStats?.budgets || []" style="width: 100%">
            <el-table-column prop="category" label="类别" />
            <el-table-column prop="amount" label="金额">
              <template #default="scope">
                ¥{{ scope.row.amount.toLocaleString() }}
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 分配任务对话框 -->
    <el-dialog v-model="taskDialogVisible" title="分配任务" width="600px">
      <el-form :model="taskForm" :rules="taskRules" ref="taskFormRef" label-width="100px">
        <el-form-item label="任务标题" prop="title">
          <el-input v-model="taskForm.title" placeholder="请输入任务标题" />
        </el-form-item>
        <el-form-item label="任务描述" prop="description">
          <el-input 
            v-model="taskForm.description" 
            type="textarea" 
            :rows="3"
            placeholder="请输入任务描述" 
          />
        </el-form-item>
        <el-form-item label="负责人" prop="assigneeId">
          <el-select v-model="taskForm.assigneeId" placeholder="请选择负责人">
            <el-option 
              v-for="member in detail?.members" 
              :key="member.userId"
              :label="member.realName"
              :value="member.userId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级" prop="priority">
          <el-select v-model="taskForm.priority" placeholder="请选择优先级">
            <el-option label="低" :value="1" />
            <el-option label="中" :value="2" />
            <el-option label="高" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期" prop="startDate">
          <el-date-picker v-model="taskForm.startDate" type="date" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="截止时间" prop="dueDate">
          <el-date-picker v-model="taskForm.dueDate" type="date" placeholder="选择日期" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="taskDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitTask" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <!-- 更新进度对话框 -->
    <el-dialog v-model="progressDialogVisible" title="更新任务进度" width="500px">
      <el-form :model="progressForm" label-width="100px">
        <el-form-item label="当前进度">
          <el-slider 
            v-model="progressForm.progress" 
            :marks="{ 0: '0%', 25: '25%', 50: '50%', 75: '75%', 100: '100%' }"
            show-input
          />
        </el-form-item>
        <el-form-item label="进度说明">
          <el-input 
            v-model="progressForm.updateNote" 
            type="textarea" 
            :rows="3"
            placeholder="请说明当前进度情况"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="progressDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitProgress">提交</el-button>
      </template>
    </el-dialog>

    <!-- 项目进度更新对话框 -->
    <el-dialog v-model="projectProgressDialogVisible" title="更新项目进度" width="500px">
      <el-form :model="projectProgressForm" label-width="100px">
        <el-form-item label="当前进度">
          <el-slider 
            v-model="projectProgressForm.progress" 
            :marks="{ 0: '0%', 25: '25%', 50: '50%', 75: '75%', 100: '100%' }"
            :min="0"
            :max="100"
            show-input
          />
        </el-form-item>
        <el-form-item label="更新方式">
          <el-radio-group v-model="projectProgressForm.updateType">
            <el-radio label="manual">手动设置</el-radio>
            <el-radio label="auto">根据任务自动计算</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="projectProgressDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitProjectProgress" :loading="submitLoading">提交</el-button>
      </template>
    </el-dialog>

    <!-- 文件上传对话框 -->
    <el-dialog v-model="fileDialogVisible" :title="'上传任务文件 - ' + (currentTask?.title || '')" width="600px">
      <el-upload
        drag
        action="/api/file/upload"
        :headers="{ Authorization: 'Bearer ' + userStore.token }"
        :on-success="handleFileUploadSuccess"
        :on-error="handleFileUploadError"
        :limit="5"
        multiple
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          拖拽文件到此处或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持多种文件格式，单个文件不超过50MB
          </div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="fileDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 添加成员对话框 -->
    <el-dialog v-model="memberDialogVisible" title="添加项目成员" width="500px">
      <el-form :model="memberForm" label-width="100px">
        <el-form-item label="选择成员">
          <el-select v-model="memberForm.userId" placeholder="请选择成员" style="width: 100%">
            <el-option
              v-for="user in userList"
              :key="user.id"
              :label="user.realName + ' (' + user.username + ')'"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="memberForm.role" style="width: 100%">
            <el-option label="核心成员" value="core" />
            <el-option label="普通成员" value="member" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="memberDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitMember">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { 
  getProjectDetail, 
  createTask, 
  updateTaskStatus, 
  deleteTask,
  updateProjectProgress,
  autoCalculateProgress,
  type ProjectDetail,
  type ProjectTask 
} from '@/api/project'
import { useUserStore } from '@/stores/user'
import request from '@/utils/request'

const userStore = useUserStore()

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const detail = ref<ProjectDetail | null>(null)
const taskDialogVisible = ref(false)
const submitLoading = ref(false)
const taskFormRef = ref<FormInstance>()

const taskForm = ref<Partial<ProjectTask>>({
  title: '',
  description: '',
  assigneeId: undefined,
  priority: 2,
  startDate: '',
  dueDate: ''
})

const taskRules = {
  title: [{ required: true, message: '请输入任务标题', trigger: 'blur' }],
  assigneeId: [{ required: true, message: '请选择负责人', trigger: 'change' }],
  priority: [{ required: true, message: '请选择优先级', trigger: 'change' }],
  dueDate: [{ required: true, message: '请选择截止时间', trigger: 'change' }]
}

// 进度更新相关变量
const progressDialogVisible = ref(false)
const progressForm = ref({
  taskId: undefined as number | undefined,
  progress: 0,
  updateNote: ''
})

// 项目进度更新相关变量
const projectProgressDialogVisible = ref(false)
const projectProgressForm = ref({
  progress: 0,
  updateType: 'manual' // manual-手动, auto-自动
})

// 权限控制：可以更新项目进度
const canUpdateProgress = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

// 文件上传相关变量  
const fileDialogVisible = ref(false)
const currentTask = ref<any>(null)
const uploadFileList = ref<any[]>([])

// 成员管理相关变量
const memberDialogVisible = ref(false)
const memberForm = ref({
  userId: undefined as number | undefined,
  role: 'member'
})
const userList = ref<any[]>([])

const projectId = computed(() => Number(route.params.id))

// 是否可以管理成员（主持人或管理员）
const canManageMember = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

// 任务管理权限
const canManageTask = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader' || role === 'core'
})

const canDeleteTask = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

const canAssignTask = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

// 判断当前用户是否是任务负责人
const isTaskAssignee = (task: any) => {
  const currentUserId = userStore.userInfo?.id
  // 类型转换比较，确保两者都是数字类型
  return Number(task.assigneeId) === Number(currentUserId)
}

// 计算经费使用率
const fundingUsagePercent = computed(() => {
  if (!detail.value?.fundingStats) return 0
  const { totalFunding, used } = detail.value.fundingStats
  if (totalFunding === 0) return 0
  return Math.round((used / totalFunding) * 100)
})

// 经费使用颜色
const fundingUsageColor = computed(() => {
  const percent = fundingUsagePercent.value
  if (percent < 50) return '#67c23a'
  if (percent < 80) return '#e6a23c'
  return '#f56c6c'
})

const loadData = async () => {
  loading.value = true
  try {
    detail.value = await getProjectDetail(projectId.value) as any
  } catch (error) {
    ElMessage.error('加载项目详情失败')
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.back()
}

const handleAddTask = () => {
  taskForm.value = {
    title: '',
    description: '',
    assigneeId: undefined,
    priority: 2,
    startDate: '',
    dueDate: ''
  }
  taskDialogVisible.value = true
}

const handleSubmitTask = async () => {
  if (!taskFormRef.value) return
  
  await taskFormRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        await createTask({
          ...taskForm.value,
          projectId: projectId.value
        })
        ElMessage.success('任务分配成功')
        taskDialogVisible.value = false
        await loadData()
      } catch (error) {
        ElMessage.error('任务分配失败')
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleStatusChange = async (task: ProjectTask) => {
  try {
    await updateTaskStatus(task.id, task.status)
    ElMessage.success('状态更新成功')
    await loadData()
  } catch (error) {
    ElMessage.error('状态更新失败')
    await loadData()
  }
}

const handleDeleteTask = async (task: ProjectTask) => {
  try {
    await ElMessageBox.confirm('确定要删除该任务吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await deleteTask(task.id)
    ElMessage.success('任务删除成功')
    await loadData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('任务删除失败')
    }
  }
}

const getStageType = (stage: string) => {
  const map: Record<string, string> = {
    '立项': 'info',
    '实施中': 'warning',
    '结题': 'success'
  }
  return map[stage] || 'info'
}

const getStatusType = (status: number) => {
  const map: Record<number, string> = {
    0: 'info',
    1: 'success',
    2: '',
    3: 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status: number) => {
  const map: Record<number, string> = {
    0: '待审核',
    1: '进行中',
    2: '已完成',
    3: '已终止'
  }
  return map[status] || '未知'
}

const getPriorityType = (priority: number) => {
  const map: Record<number, string> = {
    1: 'info',
    2: '',
    3: 'danger'
  }
  return map[priority] || 'info'
}

const getPriorityText = (priority: number) => {
  const map: Record<number, string> = {
    1: '低',
    2: '中',
    3: '高'
  }
  return map[priority] || '未知'
}

const getRoleType = (role: string) => {
  const map: Record<string, string> = {
    'leader': 'danger',
    'core': 'warning',
    'member': ''
  }
  return map[role] || 'info'
}

const getProgressColor = (progress: number) => {
  if (progress < 30) return '#f56c6c'
  if (progress < 70) return '#e6a23c'
  return '#67c23a'
}

// 更新进度
const handleUpdateProgress = (row: any) => {
  progressForm.value = {
    taskId: row.id,
    progress: row.progress || 0,
    updateNote: ''
  }
  progressDialogVisible.value = true
}

const handleSubmitProgress = async () => {
  try {
    const newStatus = progressForm.value.progress === 100 ? 2 : (progressForm.value.progress > 0 ? 1 : 0)
    await updateTaskStatus(
      progressForm.value.taskId!, 
      newStatus, 
      progressForm.value.progress
    )
    ElMessage.success('进度更新成功')
    progressDialogVisible.value = false
    await loadData()
  } catch (error: any) {
    ElMessage.error(error.message || '进度更新失败')
  }
}

// 打开项目进度更新对话框
const handleUpdateProjectProgress = () => {
  projectProgressForm.value = {
    progress: detail.value?.project?.progress || 0,
    updateType: 'manual'
  }
  projectProgressDialogVisible.value = true
}

// 提交项目进度更新
const handleSubmitProjectProgress = async () => {
  submitLoading.value = true
  try {
    const projectId = Number(route.params.id)
    
    if (projectProgressForm.value.updateType === 'auto') {
      // 自动计算：根据任务完成情况
      await autoCalculateProgress(projectId)
      ElMessage.success('项目进度已自动计算')
    } else {
      // 手动设置
      await updateProjectProgress(projectId, projectProgressForm.value.progress)
      ElMessage.success('项目进度更新成功')
    }
    
    projectProgressDialogVisible.value = false
    await loadData()
  } catch (error: any) {
    ElMessage.error(error.message || '项目进度更新失败')
  } finally {
    submitLoading.value = false
  }
}

// 上传文件
const handleUploadFile = (row: any) => {
  currentTask.value = row
  uploadFileList.value = []
  fileDialogVisible.value = true
}

const handleFileUploadSuccess = () => {
  ElMessage.success('文件上传成功')
}

const handleFileUploadError = () => {
  ElMessage.error('文件上传失败')
}

// 成员管理
const handleAddMember = async () => {
  // 加载用户列表
  try {
    const res = await request.get('/system/user/list')
    userList.value = (res as any) || []
    memberForm.value = {
      userId: undefined,
      role: 'member'
    }
    memberDialogVisible.value = true
  } catch (error) {
    ElMessage.error('加载用户列表失败')
  }
}

const handleSubmitMember = async () => {
  if (!memberForm.value.userId) {
    ElMessage.warning('请选择成员')
    return
  }
  
  try {
    await request.post(`/project/${projectId.value}/member`, memberForm.value)
    ElMessage.success('添加成员成功')
    memberDialogVisible.value = false
    await loadData()
  } catch (error: any) {
    ElMessage.error(error.message || '添加成员失败')
  }
}

const handleRemoveMember = async (member: any) => {
  try {
    await ElMessageBox.confirm('确定要移除该成员吗？', '确认', {
      type: 'warning'
    })
    await request.delete(`/project/${projectId.value}/member/${member.id}`)
    ElMessage.success('移除成员成功')
    await loadData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '移除成员失败')
    }
  }
}

const getRoleText = (role: string) => {
  const map: Record<string, string> = {
    'leader': '负责人',
    'core': '核心成员',
    'member': '成员'
  }
  return map[role] || role
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.project-detail {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-card {
  text-align: center;
  padding: 10px;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #409eff;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: #606266;
}

.stat-not-started .stat-value {
  color: #909399;
}

.stat-in-progress .stat-value {
  color: #e6a23c;
}

.stat-completed .stat-value {
  color: #67c23a;
}
</style>
