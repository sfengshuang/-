<template>
  <div class="project-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>项目管理</span>
          <el-button v-if="canCreateProject" type="primary" @click="handleCreate">创建项目</el-button>
        </div>
      </template>
      
      <el-table :data="projectList" style="width: 100%" v-loading="loading">
        <el-table-column prop="name" label="项目名称" />
        <el-table-column prop="source" label="项目来源" />
        <el-table-column prop="totalFunding" label="经费总额">
          <template #default="scope">
            ¥{{ (scope.row.totalFunding || 0).toLocaleString() }}
          </template>
        </el-table-column>
        <el-table-column prop="stage" label="当前阶段">
          <template #default="scope">
            <el-tag :type="getStageType(scope.row.stage)">{{ scope.row.stage || '立项' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="progress" label="进度">
          <template #default="scope">
            <el-progress :percentage="scope.row.progress || 0" />
          </template>
        </el-table-column>
        <el-table-column prop="endDate" label="截止时间" />
        <el-table-column label="操作" width="280">
          <template #default="scope">
            <el-button 
              v-if="canApproveProject && scope.row.status === 0"
              type="success" 
              link 
              @click="handleApprove(scope.row, true)"
            >
              通过
            </el-button>
            <el-button 
              v-if="canApproveProject && scope.row.status === 0"
              type="warning" 
              link 
              @click="handleApprove(scope.row, false)"
            >
              驳回
            </el-button>
            <el-button v-if="canEditProject" type="primary" link @click="handleEdit(scope.row)">编辑</el-button>
            <el-button type="primary" link @click="handleDetail(scope.row)">详情</el-button>
            <el-button v-if="canDeleteProject" type="danger" link @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 创建/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑项目' : '创建项目'"
      width="700px"
    >
      <el-form :model="projectForm" :rules="projectRules" ref="projectFormRef" label-width="100px">
        <el-form-item label="项目名称" prop="name">
          <el-input v-model="projectForm.name" placeholder="请输入项目名称" />
        </el-form-item>
        <el-form-item label="项目来源" prop="source">
          <el-input v-model="projectForm.source" placeholder="请输入项目来源" />
        </el-form-item>
        <el-form-item label="经费总额" prop="totalFunding">
          <el-input-number v-model="projectForm.totalFunding" :precision="2" :step="1000" :min="0" />
        </el-form-item>
        <el-form-item label="项目阶段" prop="stage">
          <el-select v-model="projectForm.stage" placeholder="请选择项目阶段">
            <el-option label="立项" value="立项" />
            <el-option label="实施中" value="实施中" />
            <el-option label="结题" value="结题" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期" prop="startDate">
          <el-date-picker v-model="projectForm.startDate" type="date" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="结束日期" prop="endDate">
          <el-date-picker v-model="projectForm.endDate" type="date" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="项目简介" prop="description">
          <el-input
            v-model="projectForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入项目简介"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 项目详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="项目详情"
      width="800px"
    >
      <el-descriptions :column="2" border v-loading="detailLoading">
        <el-descriptions-item label="项目名称">{{ currentProject?.name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="项目来源">{{ currentProject?.source || '-' }}</el-descriptions-item>
        <el-descriptions-item label="项目状态">
          <el-tag :type="getStatusType(currentProject?.status)">
            {{ getStatusText(currentProject?.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="当前阶段">
          <el-tag :type="getStageType(currentProject?.stage)">
            {{ currentProject?.stage || '-' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="经费总额">
          <span style="color: #f56c6c; font-weight: bold">
            ¥{{ (currentProject?.totalFunding || 0).toLocaleString() }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="项目进度">
          <el-progress :percentage="currentProject?.progress || 0" style="width: 200px" />
        </el-descriptions-item>
        <el-descriptions-item label="开始日期">{{ currentProject?.startDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="结束日期">{{ currentProject?.endDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="负责人ID">{{ currentProject?.leaderId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="团队ID">{{ currentProject?.teamId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间" :span="2">{{ currentProject?.createTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="项目简介" :span="2">
          {{ currentProject?.description || '暂无简介' }}
        </el-descriptions-item>
      </el-descriptions>

      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { getProjectList, createProject, updateProject, deleteProject, type Project } from '@/api/project'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

// 权限控制
const canCreateProject = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

const canEditProject = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

const canDeleteProject = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

const canApproveProject = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin'
})

const projectList = ref<Project[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const detailDialogVisible = ref(false)
const detailLoading = ref(false)
const currentProject = ref<Project | null>(null)
const isEdit = ref(false)
const submitting = ref(false)
const projectFormRef = ref<FormInstance>()

const projectForm = ref<Partial<Project>>({
  name: '',
  source: '',
  totalFunding: 0,
  stage: '立项',
  startDate: '',
  endDate: '',
  description: '',
  progress: 0
})

const projectRules = {
  name: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  source: [{ required: true, message: '请输入项目来源', trigger: 'blur' }],
  stage: [{ required: true, message: '请选择项目阶段', trigger: 'change' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getProjectList()
    projectList.value = (res as any) || []
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})

const getStageType = (stage: string | undefined) => {
  if (!stage) return ''
  const map: Record<string, string> = {
    '立项': '',
    '实施中': 'primary',
    '结题': 'success'
  }
  return map[stage] || ''
}

const getStatusType = (status: number | undefined) => {
  if (status === undefined) return ''
  const map: Record<number, string> = {
    0: 'warning',
    1: 'success',
    2: 'info',
    3: 'danger'
  }
  return map[status] || ''
}

const getStatusText = (status: number | undefined) => {
  if (status === undefined) return '未知'
  const map: Record<number, string> = {
    0: '待审核',
    1: '进行中',
    2: '已完成',
    3: '已终止'
  }
  return map[status] || '未知'
}

const handleApprove = (row: Project, approved: boolean) => {
  const action = approved ? '通过' : '驳回'
  ElMessageBox.confirm(
    `确定要${action}项目"${row.name}"吗？`,
    '审核确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: approved ? 'success' : 'warning',
    }
  ).then(async () => {
    try {
      await request.put(`/project/approve/${row.id}?approved=${approved}`)
      ElMessage.success(`${action}成功`)
      loadData()
    } catch (error) {
      ElMessage.error(`${action}失败`)
    }
  }).catch(() => {})
}

const handleCreate = () => {
  isEdit.value = false
  projectForm.value = {
    name: '',
    source: '',
    totalFunding: 0,
    stage: '立项',
    startDate: '',
    endDate: '',
    description: '',
    progress: 0
  }
  dialogVisible.value = true
}

const handleEdit = (row: Project) => {
  isEdit.value = true
  projectForm.value = { ...row }
  dialogVisible.value = true
}

const handleDetail = (row: Project) => {
  // 跳转到项目详情页
  router.push(`/project/${row.id}`)
}

const submitForm = async () => {
  if (!projectFormRef.value) return
  
  await projectFormRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (isEdit.value) {
          await updateProject(projectForm.value)
          ElMessage.success('更新成功')
        } else {
          await createProject(projectForm.value)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        loadData()
      } catch (error) {
        ElMessage.error(isEdit.value ? '更新失败' : '创建失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleDelete = (row: Project) => {
  ElMessageBox.confirm(
    `确定要删除项目"${row.name}"吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    try {
      await deleteProject(row.id)
      ElMessage.success('删除成功')
      loadData()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.project-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}
</style>