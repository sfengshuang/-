<template>
  <div class="my-workspace">
    <el-row :gutter="20">
      <!-- 左侧：我的项目 -->
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>我的项目</span>
            </div>
          </template>

          <el-table :data="myProjects" v-loading="loading" style="width: 100%">
            <el-table-column prop="name" label="项目名称" />
            <el-table-column prop="role" label="我的角色" width="120">
              <template #default="scope">
                <el-tag :type="getRoleType(scope.row.role)" size="small">
                  {{ getRoleText(scope.row.role) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="progress" label="项目进度" width="150">
              <template #default="scope">
                <el-progress :percentage="scope.row.progress || 0" />
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="scope">
                <el-tag :type="getStatusType(scope.row.status)">
                  {{ getStatusText(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200">
              <template #default="scope">
                <el-button type="primary" link @click="viewProject(scope.row)">查看详情</el-button>
                <el-button type="success" link @click="updateProgress(scope.row)">更新进度</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <!-- 我的任务 -->
        <el-card style="margin-top: 20px">
          <template #header>
            <div class="card-header">
              <span>我的任务</span>
              <el-radio-group v-model="taskFilter" size="small" @change="loadTasks">
                <el-radio-button label="all">全部</el-radio-button>
                <el-radio-button label="pending">进行中</el-radio-button>
                <el-radio-button label="completed">已完成</el-radio-button>
              </el-radio-group>
            </div>
          </template>

          <el-table :data="myTasks" v-loading="taskLoading" style="width: 100%">
            <el-table-column prop="title" label="任务标题" />
            <el-table-column prop="projectName" label="所属项目" width="150" />
            <el-table-column label="优先级" width="100">
              <template #default="scope">
                <el-tag :type="getPriorityType(scope.row.priority)" size="small">
                  {{ getPriorityText(scope.row.priority) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="进度" width="150">
              <template #default="scope">
                <el-progress 
                  :percentage="scope.row.progress || 0" 
                  :color="getProgressColor(scope.row.progress)"
                />
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="scope">
                <el-tag :type="getTaskStatusType(scope.row.status)">
                  {{ getTaskStatusText(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="dueDate" label="截止时间" width="120" />
            <el-table-column label="操作" width="150">
              <template #default="scope">
                <el-button type="primary" link @click="updateTaskProgress(scope.row)">更新进度</el-button>
                <el-button type="success" link @click="uploadTaskFile(scope.row)">上传文件</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 右侧：统计信息 -->
      <el-col :span="8">
        <!-- 任务统计 -->
        <el-card>
          <template #header>
            <span>任务统计</span>
          </template>

          <el-row :gutter="10" style="margin-bottom: 15px">
            <el-col :span="12">
              <el-card shadow="hover" class="stat-card">
                <div class="stat-value">{{ taskStats.total }}</div>
                <div class="stat-label">总任务</div>
              </el-card>
            </el-col>
            <el-col :span="12">
              <el-card shadow="hover" class="stat-card stat-completed">
                <div class="stat-value">{{ taskStats.completed }}</div>
                <div class="stat-label">已完成</div>
              </el-card>
            </el-col>
          </el-row>

          <el-row :gutter="10">
            <el-col :span="12">
              <el-card shadow="hover" class="stat-card stat-in-progress">
                <div class="stat-value">{{ taskStats.inProgress }}</div>
                <div class="stat-label">进行中</div>
              </el-card>
            </el-col>
            <el-col :span="12">
              <el-card shadow="hover" class="stat-card stat-not-started">
                <div class="stat-value">{{ taskStats.notStarted }}</div>
                <div class="stat-label">未开始</div>
              </el-card>
            </el-col>
          </el-row>
        </el-card>

        <!-- 经费使用 -->
        <el-card style="margin-top: 20px">
          <template #header>
            <div class="card-header">
              <span>我的经费申请</span>
              <el-button type="primary" size="small" @click="handleExpenseApply">申请报销</el-button>
            </div>
          </template>

          <el-descriptions :column="1" border>
            <el-descriptions-item label="申请次数">{{ expenseStats.applyCount }}</el-descriptions-item>
            <el-descriptions-item label="已通过">{{ expenseStats.approvedCount }}</el-descriptions-item>
            <el-descriptions-item label="总金额">
              <span style="color: #f56c6c; font-weight: bold">
                ¥{{ (expenseStats.totalAmount || 0).toLocaleString() }}
              </span>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 最近活动 -->
        <el-card style="margin-top: 20px">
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
              <el-card>
                <p>{{ activity.description }}</p>
              </el-card>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>

    <!-- 更新任务进度对话框 -->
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
        <el-button type="primary" @click="submitProgress">提交</el-button>
      </template>
    </el-dialog>

    <!-- 上传文件对话框 -->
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
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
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
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { updateTaskStatus } from '@/api/project'
import { useUserStore } from '@/stores/user'
import request from '@/utils/request'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const taskLoading = ref(false)
const myProjects = ref<any[]>([])
const myTasks = ref<any[]>([])
const taskFilter = ref('all')

const taskStats = ref({
  total: 0,
  completed: 0,
  inProgress: 0,
  notStarted: 0
})

const expenseStats = ref({
  applyCount: 0,
  approvedCount: 0,
  totalAmount: 0
})

const recentActivities = ref<any[]>([])

// 进度更新
const progressDialogVisible = ref(false)
const progressForm = ref({
  taskId: undefined as number | undefined,
  progress: 0,
  updateNote: ''
})

// 文件上传
const fileDialogVisible = ref(false)
const currentTask = ref<any>(null)

// 加载我的项目
const loadMyProjects = async () => {
  loading.value = true
  try {
    const res = await request.get('/project/my-projects')
    myProjects.value = (res as any) || []
  } catch (error) {
    ElMessage.error('加载项目失败')
  } finally {
    loading.value = false
  }
}

// 加载我的任务
const loadTasks = async () => {
  taskLoading.value = true
  try {
    const params: any = {}
    if (taskFilter.value === 'pending') {
      params.status = 1
    } else if (taskFilter.value === 'completed') {
      params.status = 2
    }
    
    const res = await request.get('/workspace/my-tasks', { params })
    myTasks.value = (res as any) || []
    
    // 更新统计
    taskStats.value = {
      total: myTasks.value.length,
      completed: myTasks.value.filter((t: any) => t.status === 2).length,
      inProgress: myTasks.value.filter((t: any) => t.status === 1).length,
      notStarted: myTasks.value.filter((t: any) => t.status === 0).length
    }
  } catch (error) {
    ElMessage.error('加载任务失败')
  } finally {
    taskLoading.value = false
  }
}

// 加载经费统计
const loadExpenseStats = async () => {
  try {
    const res = await request.get('/workspace/my-expense-stats')
    expenseStats.value = (res as any) || expenseStats.value
  } catch (error) {
    console.error('加载经费统计失败', error)
  }
}

// 加载最近活动
const loadRecentActivities = async () => {
  try {
    const res = await request.get('/workspace/my-activities')
    recentActivities.value = (res as any) || []
  } catch (error) {
    console.error('加载活动失败', error)
  }
}

// 查看项目详情
const viewProject = (project: any) => {
  router.push(`/project/${project.id}`)
}

// 更新项目进度
const updateProgress = (project: any) => {
  router.push(`/project/${project.id}`)
}

// 更新任务进度
const updateTaskProgress = (task: any) => {
  progressForm.value = {
    taskId: task.id,
    progress: task.progress || 0,
    updateNote: ''
  }
  progressDialogVisible.value = true
}

const submitProgress = async () => {
  try {
    const newStatus = progressForm.value.progress === 100 ? 2 : (progressForm.value.progress > 0 ? 1 : 0)
    await updateTaskStatus(
      progressForm.value.taskId!,
      newStatus,
      progressForm.value.progress
    )
    ElMessage.success('进度更新成功')
    progressDialogVisible.value = false
    await loadTasks()
  } catch (error: any) {
    ElMessage.error(error.message || '进度更新失败')
  }
}

// 上传任务文件
const uploadTaskFile = (task: any) => {
  currentTask.value = task
  fileDialogVisible.value = true
}

const handleFileUploadSuccess = () => {
  ElMessage.success('文件上传成功')
}

const handleFileUploadError = () => {
  ElMessage.error('文件上传失败')
}

// 申请报销
const handleExpenseApply = () => {
  router.push('/funding')
}

// 辅助函数
const getRoleType = (role: string) => {
  const map: Record<string, string> = { leader: 'danger', core: 'warning', member: '' }
  return map[role] || 'info'
}

const getRoleText = (role: string) => {
  const map: Record<string, string> = { leader: '负责人', core: '核心成员', member: '成员' }
  return map[role] || '成员'
}

const getStatusType = (status: number) => {
  const map: Record<number, string> = { 0: 'info', 1: '', 2: 'success', 3: 'danger' }
  return map[status] || 'info'
}

const getStatusText = (status: number) => {
  const map: Record<number, string> = { 0: '待审核', 1: '进行中', 2: '已完成', 3: '已终止' }
  return map[status] || '未知'
}

const getPriorityType = (priority: number) => {
  const map: Record<number, string> = { 1: 'info', 2: '', 3: 'danger' }
  return map[priority] || 'info'
}

const getPriorityText = (priority: number) => {
  const map: Record<number, string> = { 1: '低', 2: '中', 3: '高' }
  return map[priority] || '未知'
}

const getTaskStatusType = (status: number) => {
  const map: Record<number, string> = { 0: 'info', 1: '', 2: 'success' }
  return map[status] || 'info'
}

const getTaskStatusText = (status: number) => {
  const map: Record<number, string> = { 0: '未开始', 1: '进行中', 2: '已完成' }
  return map[status] || '未知'
}

const getProgressColor = (progress: number) => {
  if (progress < 30) return '#f56c6c'
  if (progress < 70) return '#e6a23c'
  return '#67c23a'
}

onMounted(() => {
  loadMyProjects()
  loadTasks()
  loadExpenseStats()
  loadRecentActivities()
})
</script>

<style scoped>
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
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
}

.stat-label {
  font-size: 12px;
  color: #606266;
  margin-top: 5px;
}

.stat-completed .stat-value {
  color: #67c23a;
}

.stat-in-progress .stat-value {
  color: #e6a23c;
}

.stat-not-started .stat-value {
  color: #909399;
}
</style>
