<template>
  <div class="team-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>团队管理</span>
          <el-button type="primary" @click="handleCreate">创建团队</el-button>
        </div>
      </template>
      
      <el-table :data="teamList" style="width: 100%" v-loading="loading">
        <el-table-column prop="name" label="团队名称" />
        <el-table-column prop="researchDirection" label="研究方向" />
        <el-table-column prop="memberCount" label="成员数量" width="100" />
        <el-table-column prop="leader" label="负责人" />
        <el-table-column prop="createTime" label="创建时间" />
        <el-table-column label="操作" width="200">
          <template #default="scope">
            <el-button type="primary" link @click="handleEdit(scope.row)">编辑</el-button>
            <el-button type="primary" link @click="handleMembers(scope.row)">成员管理</el-button>
            <el-button type="danger" link @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 创建/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑团队' : '创建团队'"
      width="600px"
    >
      <el-form :model="teamForm" :rules="teamRules" ref="teamFormRef" label-width="100px">
        <el-form-item label="团队名称" prop="name">
          <el-input v-model="teamForm.name" placeholder="请输入团队名称" />
        </el-form-item>
        <el-form-item label="研究方向" prop="researchDirection">
          <el-input v-model="teamForm.researchDirection" placeholder="请输入研究方向" />
        </el-form-item>
        <el-form-item label="团队简介" prop="description">
          <el-input
            v-model="teamForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入团队简介"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 成员管理对话框 -->
    <el-dialog
      v-model="memberDialogVisible"
      :title="`成员管理 - ${currentTeam?.name || ''}`"
      width="800px"
    >
      <div style="margin-bottom: 16px">
        <el-button type="primary" @click="handleAddMember">添加成员</el-button>
      </div>
      
      <el-table :data="memberList" style="width: 100%" v-loading="memberLoading">
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="studentId" label="学号/工号" width="120" />
        <el-table-column prop="department" label="院系" width="150" />
        <el-table-column prop="role" label="角色" width="120">
          <template #default="scope">
            <el-tag :type="getRoleTagType(scope.row.role)">
              {{ getRoleLabel(scope.row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="joinType" label="加入方式" width="100">
          <template #default="scope">
            {{ scope.row.joinType === 'invite' ? '邀请' : '申请' }}
          </template>
        </el-table-column>
        <el-table-column prop="joinTime" label="加入时间" />
        <el-table-column label="操作" width="200">
          <template #default="scope">
            <el-button 
              v-if="canManageMember"
              type="primary" 
              link 
              @click="handleEditRole(scope.row)"
            >
              编辑角色
            </el-button>
            <el-button 
              v-if="canManageMember && scope.row.role !== 'leader'"
              type="danger" 
              link 
              @click="handleRemoveMember(scope.row)"
            >
              移除
            </el-button>
            <el-tag v-if="!canManageMember" size="small" type="info">无权限</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 添加成员对话框 -->
    <el-dialog
      v-model="addMemberDialogVisible"
      title="添加成员"
      width="600px"
    >
      <el-tabs v-model="addMethod">
        <el-tab-pane label="通过学号/工号邀请" name="studentId">
          <el-form :model="inviteForm" label-width="100px" style="margin-top: 16px">
            <el-form-item label="学号/工号">
              <el-input v-model="inviteForm.studentId" placeholder="请输入学号或工号" />
            </el-form-item>
            <el-form-item label="角色">
              <el-select v-model="inviteForm.role" placeholder="请选择角色" style="width: 100%">
                <el-option label="普通成员" value="member" />
                <el-option label="核心成员" value="core" />
              </el-select>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="从用户列表选择" name="userList">
          <el-form :model="memberForm" label-width="100px" style="margin-top: 16px">
            <el-form-item label="用户">
              <el-select v-model="memberForm.userId" placeholder="请选择用户" style="width: 100%" filterable>
                <el-option
                  v-for="user in userList"
                  :key="user.id"
                  :label="`${user.realName} (${user.username}) - ${user.studentId || '无学号'}`"
                  :value="user.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="角色">
              <el-select v-model="memberForm.role" placeholder="请选择角色" style="width: 100%">
                <el-option label="普通成员" value="member" />
                <el-option label="核心成员" value="core" />
              </el-select>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <el-button @click="addMemberDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAddMember">确定</el-button>
      </template>
    </el-dialog>

    <!-- 编辑角色对话框 -->
    <el-dialog
      v-model="editRoleDialogVisible"
      title="编辑成员角色"
      width="500px"
    >
      <el-form label-width="100px">
        <el-form-item label="成员姓名">
          <el-input :value="currentMember?.realName" disabled />
        </el-form-item>
        <el-form-item label="当前角色">
          <el-tag :type="getRoleTagType(currentMember?.role)">
            {{ getRoleLabel(currentMember?.role) }}
          </el-tag>
        </el-form-item>
        <el-form-item label="新角色">
          <el-select v-model="newRole" placeholder="请选择新角色" style="width: 100%">
            <el-option label="普通成员" value="member" />
            <el-option label="核心成员" value="core" />
            <el-option label="负责人" value="leader" />
          </el-select>
        </el-form-item>
        <el-alert
          v-if="newRole === 'leader'"
          title="注意：将成员设为负责人会转移团队管理权限"
          type="warning"
          :closable="false"
          style="margin-bottom: 16px"
        />
      </el-form>
      <template #footer>
        <el-button @click="editRoleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEditRole">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { getTeamList, createTeam, updateTeam, deleteTeam, type Team as TeamType } from '@/api/team'
import request from '@/utils/request'

const teamList = ref<TeamType[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const teamFormRef = ref<FormInstance>()

// 成员管理相关
const memberDialogVisible = ref(false)
const memberLoading = ref(false)
const addMemberDialogVisible = ref(false)
const editRoleDialogVisible = ref(false)
const currentTeam = ref<TeamType | null>(null)
const currentMember = ref<any>(null)
const memberList = ref<any[]>([])
const userList = ref<any[]>([])
const addMethod = ref('studentId')
const newRole = ref('')
const memberForm = ref({
  userId: undefined as number | undefined,
  role: 'member'
})
const inviteForm = ref({
  studentId: '',
  role: 'member'
})

// 权限控制
const canManageMember = computed(() => {
  // 检查当前用户是否有管理成员权限
  // 简化实现：如果是团队负责人或管理员则可以管理
  return true // TODO: 实现权限检查
})

const teamForm = ref<Partial<TeamType>>({
  name: '',
  researchDirection: '',
  description: ''
})

const teamRules = {
  name: [{ required: true, message: '请输入团队名称', trigger: 'blur' }],
  researchDirection: [{ required: true, message: '请输入研究方向', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getTeamList()
    teamList.value = (res as any) || []
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const loadUsers = async () => {
  try {
    const res = await request.get('/team-member/users')
    userList.value = (res as any) || []
  } catch (error) {
    console.error('加载用户列表失败', error)
  }
}

const loadMembers = async (teamId: number) => {
  memberLoading.value = true
  try {
    const res = await request.get(`/team-member/list/${teamId}`)
    memberList.value = (res as any) || []
  } catch (error) {
    ElMessage.error('加载成员列表失败')
  } finally {
    memberLoading.value = false
  }
}

onMounted(() => {
  loadData()
})

const handleCreate = () => {
  isEdit.value = false
  teamForm.value = {
    name: '',
    researchDirection: '',
    description: ''
  }
  dialogVisible.value = true
}

const handleEdit = (row: TeamType) => {
  isEdit.value = true
  teamForm.value = { ...row }
  dialogVisible.value = true
}

const handleMembers = (row: TeamType) => {
  currentTeam.value = row
  memberDialogVisible.value = true
  loadMembers(row.id)
  loadUsers()
}

const handleAddMember = () => {
  memberForm.value = {
    userId: undefined,
    role: 'member'
  }
  addMemberDialogVisible.value = true
}

const submitAddMember = async () => {
  if (addMethod.value === 'studentId') {
    // 通过学号/工号邀请
    if (!inviteForm.value.studentId) {
      ElMessage.warning('请输入学号/工号')
      return
    }
    
    try {
      await request.post('/team-member/invite', {
        teamId: currentTeam.value?.id,
        studentId: inviteForm.value.studentId,
        role: inviteForm.value.role
      })
      ElMessage.success('邀请成功')
      addMemberDialogVisible.value = false
      loadMembers(currentTeam.value!.id)
    } catch (error: any) {
      ElMessage.error(error.response?.data?.message || '邀请失败')
    }
  } else {
    // 从用户列表选择
    if (!memberForm.value.userId) {
      ElMessage.warning('请选择用户')
      return
    }
    
    try {
      await request.post('/team-member', {
        teamId: currentTeam.value?.id,
        userId: memberForm.value.userId,
        role: memberForm.value.role
      })
      ElMessage.success('添加成功')
      addMemberDialogVisible.value = false
      loadMembers(currentTeam.value!.id)
    } catch (error: any) {
      ElMessage.error(error.response?.data?.message || '添加失败')
    }
  }
}

const handleEditRole = (member: any) => {
  currentMember.value = member
  newRole.value = member.role
  editRoleDialogVisible.value = true
}

const submitEditRole = async () => {
  if (!newRole.value) {
    ElMessage.warning('请选择新角色')
    return
  }
  
  try {
    await request.put(`/team-member/role/${currentMember.value.id}`, {
      role: newRole.value
    })
    ElMessage.success('角色更新成功')
    editRoleDialogVisible.value = false
    loadMembers(currentTeam.value!.id)
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '更新失败')
  }
}

const getRoleLabel = (role: string) => {
  const roleMap: Record<string, string> = {
    leader: '负责人',
    core: '核心成员',
    member: '普通成员'
  }
  return roleMap[role] || '未知'
}

const getRoleTagType = (role: string) => {
  const typeMap: Record<string, string> = {
    leader: 'danger',
    core: 'warning',
    member: 'primary'
  }
  return typeMap[role] || 'info'
}

const handleRemoveMember = (member: any) => {
  ElMessageBox.confirm(
    `确定要移除成员"${member.realName}"吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    try {
      await request.delete(`/team-member/${member.id}`)
      ElMessage.success('移除成功')
      loadMembers(currentTeam.value!.id)
    } catch (error) {
      ElMessage.error('移除失败')
    }
  }).catch(() => {})
}

const submitForm = async () => {
  if (!teamFormRef.value) return
  
  await teamFormRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (isEdit.value) {
          await updateTeam(teamForm.value)
          ElMessage.success('更新成功')
        } else {
          await createTeam(teamForm.value)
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

const handleDelete = (row: TeamType) => {
  ElMessageBox.confirm(
    `确定要删除团队"${row.name}"吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(async () => {
    try {
      await deleteTeam(row.id)
      ElMessage.success('删除成功')
      loadData()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.team-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}
</style>
