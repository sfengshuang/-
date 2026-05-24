<template>
  <div class="system-page">
    <el-tabs v-model="activeTab" type="border-card">
      <el-tab-pane label="用户管理" name="user">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>用户列表</span>
              <el-button type="primary" @click="handleAddUser">添加用户</el-button>
            </div>
          </template>
          
          <el-table :data="userList" style="width: 100%" v-loading="loading">
            <el-table-column prop="username" label="用户名" />
            <el-table-column prop="realName" label="姓名" />
            <el-table-column prop="studentId" label="学号/工号" />
            <el-table-column prop="role" label="角色">
              <template #default="scope">
                <el-tag :type="getRoleType(scope.row.role)">{{ scope.row.role }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="department" label="院系" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">{{ scope.row.status === 1 ? '正常' : '禁用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280">
              <template #default="scope">
                <el-button type="primary" link @click="handleEditUser(scope.row)">编辑</el-button>
                <el-button :type="scope.row.status === 1 ? 'warning' : 'success'" link @click="handleToggleStatus(scope.row)">
                  {{ scope.row.status === 1 ? '禁用' : '启用' }}
                </el-button>
                <el-button type="primary" link @click="handleResetPassword(scope.row)">重置密码</el-button>
                <el-button type="danger" link @click="handleDeleteUser(scope.row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>
      
      <el-tab-pane label="项目审核" name="project">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>待审核项目</span>
              <el-button type="primary" @click="loadPendingProjects">刷新</el-button>
            </div>
          </template>
          
          <el-table :data="pendingProjects" style="width: 100%" v-loading="projectLoading">
            <el-table-column prop="name" label="项目名称" />
            <el-table-column prop="leader" label="负责人" />
            <el-table-column prop="stage" label="当前阶段" />
            <el-table-column prop="createTime" label="申请时间" />
            <el-table-column label="操作" width="200">
              <template #default="scope">
                <el-button type="success" link @click="handleApprove(scope.row)">通过</el-button>
                <el-button type="danger" link @click="handleReject(scope.row)">拒绝</el-button>
              </template>
            </el-table-column>
          </el-table>
          
          <el-empty v-if="pendingProjects.length === 0 && !projectLoading" description="暂无待审核项目" />
        </el-card>
      </el-tab-pane>
      
      <el-tab-pane label="系统日志" name="log">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>操作日志</span>
            </div>
          </template>
          
          <el-empty description="暂无日志数据" />
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 用户编辑/添加对话框 -->
    <el-dialog
      v-model="userDialogVisible"
      :title="userDialogType === 'add' ? '添加用户' : '编辑用户'"
      width="600px"
      @close="resetUserForm"
    >
      <el-form :model="userForm" :rules="userRules" ref="userFormRef" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="userForm.username" :disabled="userDialogType === 'edit'" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="userForm.realName" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="学号/工号" prop="studentId">
          <el-input v-model="userForm.studentId" placeholder="请输入学号/工号" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="userForm.role" placeholder="请选择角色" style="width: 100%">
            <el-option label="管理员" value="admin" />
            <el-option label="项目负责人" value="leader" />
            <el-option label="核心成员" value="core" />
            <el-option label="普通成员" value="member" />
          </el-select>
        </el-form-item>
        <el-form-item label="院系" prop="department">
          <el-input v-model="userForm.department" placeholder="请输入院系" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="userForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="userForm.phone" placeholder="请输入电话" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitUserForm" :loading="userSubmitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 审核意见对话框 -->
    <el-dialog
      v-model="auditDialogVisible"
      :title="auditAction === 'approve' ? '通过审核' : '拒绝审核'"
      width="500px"
    >
      <el-form :model="auditForm" label-width="100px">
        <el-form-item label="审核意见">
          <el-input
            v-model="auditForm.comment"
            type="textarea"
            :rows="4"
            placeholder="请输入审核意见（可选）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditDialogVisible = false">取消</el-button>
        <el-button :type="auditAction === 'approve' ? 'success' : 'danger'" @click="submitAudit" :loading="auditSubmitting">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { 
  getUserList, 
  createUser, 
  updateUser, 
  deleteUser, 
  resetPassword, 
  updateUserStatus,
  getPendingProjects,
  approveProject,
  type SystemUser,
  type PendingProject
} from '@/api/system'

const activeTab = ref('user')
const userList = ref<SystemUser[]>([])
const loading = ref(false)

// 项目审核
const pendingProjects = ref<PendingProject[]>([])
const projectLoading = ref(false)

// 用户对话框
const userDialogVisible = ref(false)
const userDialogType = ref<'add' | 'edit'>('add')
const userFormRef = ref<FormInstance>()
const userSubmitting = ref(false)
const userForm = ref<Partial<SystemUser>>({
  username: '',
  realName: '',
  studentId: '',
  role: 'member',
  department: '',
  email: '',
  phone: '',
  status: 1
})

const userRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

// 审核对话框
const auditDialogVisible = ref(false)
const auditAction = ref<'approve' | 'reject'>('approve')
const auditSubmitting = ref(false)
const currentProject = ref<PendingProject | null>(null)
const auditForm = ref({
  comment: ''
})

const loadUsers = async () => {
  loading.value = true
  try {
    const res: any = await getUserList({ current: 1, size: 100 })
    userList.value = res?.records || res || []
  } catch (error: any) {
    ElMessage.error(error.message || '加载用户数据失败')
  } finally {
    loading.value = false
  }
}

const loadPendingProjects = async () => {
  projectLoading.value = true
  try {
    const res: any = await getPendingProjects()
    pendingProjects.value = res || []
  } catch (error: any) {
    ElMessage.error(error.message || '加载待审核项目失败')
  } finally {
    projectLoading.value = false
  }
}

onMounted(() => {
  loadUsers()
  loadPendingProjects()
})

const getRoleType = (role: string) => {
  const map: Record<string, string> = {
    'admin': 'danger',
    'leader': 'primary',
    'core': 'success',
    'member': ''
  }
  return map[role] || ''
}

// 用户管理
const handleAddUser = () => {
  userDialogType.value = 'add'
  userForm.value = {
    username: '',
    realName: '',
    studentId: '',
    role: 'member',
    department: '',
    email: '',
    phone: '',
    status: 1
  }
  userDialogVisible.value = true
}

const handleEditUser = (row: SystemUser) => {
  userDialogType.value = 'edit'
  userForm.value = { ...row }
  userDialogVisible.value = true
}

const resetUserForm = () => {
  userFormRef.value?.resetFields()
}

const submitUserForm = async () => {
  if (!userFormRef.value) return
  
  await userFormRef.value.validate(async (valid) => {
    if (valid) {
      userSubmitting.value = true
      try {
        if (userDialogType.value === 'add') {
          await createUser(userForm.value)
          ElMessage.success('添加成功，默认密码为: 123456')
        } else {
          await updateUser(userForm.value)
          ElMessage.success('更新成功')
        }
        userDialogVisible.value = false
        loadUsers()
      } catch (error: any) {
        ElMessage.error(error.message || '操作失败')
      } finally {
        userSubmitting.value = false
      }
    }
  })
}

const handleToggleStatus = (row: SystemUser) => {
  const action = row.status === 1 ? '禁用' : '启用'
  ElMessageBox.confirm(
    `确定要${action}用户“${row.realName}”吗？`,
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    try {
      await updateUserStatus(row.id, row.status === 1 ? 0 : 1)
      ElMessage.success(`${action}成功`)
      loadUsers()
    } catch (error) {
      ElMessage.error(`${action}失败`)
    }
  }).catch(() => {})
}

const handleResetPassword = (row: SystemUser) => {
  ElMessageBox.confirm(
    `确定要重置用户“${row.realName}”的密码吗？`,
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info',
    }
  ).then(async () => {
    try {
      await resetPassword(row.id)
      ElMessage.success('密码已重置为: 123456')
    } catch (error) {
      ElMessage.error('重置失败')
    }
  }).catch(() => {})
}

const handleDeleteUser = (row: SystemUser) => {
  ElMessageBox.confirm(
    `确定要删除用户“${row.realName}”吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    try {
      await deleteUser(row.id)
      ElMessage.success('删除成功')
      loadUsers()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

// 项目审核
const handleApprove = (row: PendingProject) => {
  currentProject.value = row
  auditAction.value = 'approve'
  auditForm.value.comment = ''
  auditDialogVisible.value = true
}

const handleReject = (row: PendingProject) => {
  currentProject.value = row
  auditAction.value = 'reject'
  auditForm.value.comment = ''
  auditDialogVisible.value = true
}

const submitAudit = async () => {
  if (!currentProject.value) return
  
  auditSubmitting.value = true
  try {
    await approveProject(
      currentProject.value.id,
      auditAction.value === 'approve',
      auditForm.value.comment
    )
    ElMessage.success(auditAction.value === 'approve' ? '审核通过' : '审核驳回')
    auditDialogVisible.value = false
    loadPendingProjects()
  } catch (error: any) {
    ElMessage.error(error.message || '审核失败')
  } finally {
    auditSubmitting.value = false
  }
}
</script>

<style scoped lang="scss">
.system-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}
</style>