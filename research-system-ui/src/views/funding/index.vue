<template>
  <div class="funding-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>经费管理</span>
          <el-button type="primary" @click="handleApply">申请报销</el-button>
        </div>
      </template>
      
      <el-table :data="expenseList" style="width: 100%" v-loading="loading">
        <el-table-column prop="projectName" label="项目名称" />
        <el-table-column prop="category" label="费用类别" />
        <el-table-column prop="amount" label="金额">
          <template #default="scope">
            <span>¥{{ (scope.row.amount || 0).toLocaleString() }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="applicantName" label="申请人" />
        <el-table-column prop="applyTime" label="申请时间" />
        <el-table-column prop="status" label="状态">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)">{{ getStatusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220">
          <template #default="scope">
            <el-button 
              v-if="canAuditExpense && scope.row.status === 0"
              type="success" 
              link 
              @click="handleAudit(scope.row, 1)"
            >
              通过
            </el-button>
            <el-button 
              v-if="canAuditExpense && scope.row.status === 0"
              type="warning" 
              link 
              @click="handleAudit(scope.row, 2)"
            >
              驳回
            </el-button>
            <el-button type="primary" link @click="handleDetail(scope.row)">详情</el-button>
            <el-button v-if="scope.row.status === 0" type="danger" link @click="handleCancel(scope.row)">撤销</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 申请报销对话框 -->
    <el-dialog
      v-model="dialogVisible"
      title="申请报销"
      width="600px"
      @close="resetForm"
    >
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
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
        <el-form-item label="费用类别" prop="category">
          <el-select v-model="form.category" placeholder="请选择费用类别" style="width: 100%">
            <el-option label="差旅费" value="差旅费" />
            <el-option label="材料费" value="材料费" />
            <el-option label="设备费" value="设备费" />
            <el-option label="劳务费" value="劳务费" />
            <el-option label="会议费" value="会议费" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额" prop="amount">
          <el-input-number
            v-model="form.amount"
            :min="0"
            :precision="2"
            :step="100"
            style="width: 100%"
            placeholder="请输入报销金额"
          />
        </el-form-item>
        <el-form-item label="费用说明" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="请详细说明费用用途"
          />
        </el-form-item>
        <el-form-item label="发票上传">
          <el-upload
            class="invoice-uploader"
            action="/api/funding/expense/upload-invoice"
            :headers="uploadHeaders"
            :on-success="handleUploadSuccess"
            :on-error="handleUploadError"
            :before-upload="beforeUpload"
            :limit="1"
            accept="image/*,.pdf"
          >
            <el-button type="primary" :loading="uploading">
              <el-icon><Upload /></el-icon>
              {{ uploading ? '上传中...' : '上传发票' }}
            </el-button>
            <template #tip>
              <div class="el-upload__tip">支持 JPG/PNG/PDF 格式，大小不超过10MB</div>
            </template>
          </el-upload>
          <div v-if="form.invoiceUrl" class="invoice-preview">
            <el-link :href="form.invoiceUrl" target="_blank" type="primary">
              <el-icon><View /></el-icon> 查看已上传的发票
            </el-link>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitLoading">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 报销详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="报销详情"
      width="700px"
    >
      <el-descriptions :column="2" border v-loading="detailLoading">
        <el-descriptions-item label="项目名称">{{ currentExpense?.projectName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="费用类别">{{ currentExpense?.category || '-' }}</el-descriptions-item>
        <el-descriptions-item label="报销金额">
          <span style="color: #f56c6c; font-weight: bold; font-size: 18px">
            ¥{{ (currentExpense?.amount || 0).toLocaleString() }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="申请状态">
          <el-tag :type="getStatusType(currentExpense?.status)">
            {{ getStatusText(currentExpense?.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="申请人">{{ currentExpense?.applicantName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ currentExpense?.applyTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间" v-if="currentExpense?.reviewTime">{{ currentExpense?.reviewTime }}</el-descriptions-item>
        <el-descriptions-item label="发票URL" v-if="currentExpense?.invoiceUrl" :span="2">
          <el-link :href="currentExpense.invoiceUrl" target="_blank" type="primary">
            {{ currentExpense.invoiceUrl }}
          </el-link>
        </el-descriptions-item>
        <el-descriptions-item label="费用说明" :span="2">
          {{ currentExpense?.description || '暂无说明' }}
        </el-descriptions-item>
        <el-descriptions-item label="审核意见" :span="2" v-if="currentExpense?.reviewComment">
          <el-tag :type="currentExpense.status === 3 ? 'danger' : 'success'">
            {{ currentExpense.reviewComment }}
          </el-tag>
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
import { ElMessage, ElMessageBox, type FormInstance, type UploadProps } from 'element-plus'
import { Upload, View } from '@element-plus/icons-vue'
import { getExpenseList, createExpense, cancelExpense, type FundingExpense } from '@/api/funding'
import { getProjectList } from '@/api/project'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// 权限控制：仅admin和leader可以审核经费
const canAuditExpense = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

const expenseList = ref<FundingExpense[]>([])
const projectList = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const detailDialogVisible = ref(false)
const detailLoading = ref(false)
const currentExpense = ref<FundingExpense | null>(null)
const submitLoading = ref(false)
const uploading = ref(false)
const formRef = ref<FormInstance>()

// 上传请求头（带token）
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

const form = ref<Partial<FundingExpense>>({
  projectId: undefined,
  category: '',
  amount: 0,
  description: '',
  invoiceUrl: ''
})

const rules = {
  projectId: [{ required: true, message: '请选择所属项目', trigger: 'change' }],
  category: [{ required: true, message: '请选择费用类别', trigger: 'change' }],
  amount: [{ required: true, message: '请输入报销金额', trigger: 'blur' }],
  description: [{ required: true, message: '请输入费用说明', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getExpenseList()
    expenseList.value = (res as any) || []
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

onMounted(() => {
  loadData()
  loadProjects()
})

const getStatusType = (status: number | undefined) => {
  if (status === undefined) return ''
  const map: Record<number, string> = {
    0: 'warning',    // 待审核 - 橙色
    1: 'info',       // 主持人已通过 - 蓝色
    2: 'success',    // 管理员已复核通过 - 绿色
    3: 'danger'      // 已拒绝 - 红色
  }
  return map[status] || ''
}

const getStatusText = (status: number | undefined) => {
  if (status === undefined) return '未知'
  const map: Record<number, string> = {
    0: '待审核',
    1: '主持人已通过',
    2: '管理员已复核',
    3: '已拒绝'
  }
  return map[status] || '未知'
}

const handleApply = () => {
  dialogVisible.value = true
}

const handleDetail = (row: FundingExpense) => {
  currentExpense.value = row
  detailDialogVisible.value = true
}

const handleCancel = async (row: FundingExpense) => {
  try {
    await ElMessageBox.confirm('确定要撤销此报销申请吗？', '确认撤销', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await cancelExpense(row.id)
    ElMessage.success('申请已撤销')
    loadData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '撤销失败')
    }
  }
}

// 上传前验证
const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  const isImage = file.type.startsWith('image/')
  const isPDF = file.type === 'application/pdf'
  if (!isImage && !isPDF) {
    ElMessage.error('只能上传图片或PDF文件！')
    return false
  }
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('文件大小不能超过10MB！')
    return false
  }
  uploading.value = true
  return true
}

// 上传成功
const handleUploadSuccess = (response: any) => {
  uploading.value = false
  if (response.code === 0 || response.code === 200) {
    form.value.invoiceUrl = response.data?.invoiceUrl
    ElMessage.success('发票上传成功')
    console.log('发票URL已设置:', form.value.invoiceUrl)
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

// 上传失败
const handleUploadError = () => {
  uploading.value = false
  ElMessage.error('发票上传失败，请重试')
}

const handleAudit = (row: FundingExpense, status: number) => {
  const action = status === 1 ? '通过' : '驳回'
  ElMessageBox.prompt('请输入审核意见（可选）', `${action}报销申请`, {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPlaceholder: '请输入审核意见',
    inputPattern: /^.{0,200}$/,
    inputErrorMessage: '意见不能超过200字'
  }).then(async ({ value }) => {
    try {
      await request.put(`/funding/expense/audit/${row.id}?status=${status}&comment=${value || ''}`)
      ElMessage.success(`${action}成功`)
      loadData()
    } catch (error) {
      ElMessage.error(`${action}失败`)
    }
  }).catch(() => {})
}

const resetForm = () => {
  form.value = {
    projectId: undefined,
    category: '',
    amount: 0,
    description: '',
    invoiceUrl: ''
  }
  formRef.value?.clearValidate()
}

const submitForm = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid: boolean) => {
    if (valid) {
      submitLoading.value = true
      try {
        await createExpense(form.value)
        ElMessage.success('申请提交成功')
        dialogVisible.value = false
        loadData()
      } catch (error) {
        ElMessage.error('申请提交失败')
      } finally {
        submitLoading.value = false
      }
    }
  })
}
</script>

<style scoped lang="scss">
.funding-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}

.invoice-uploader {
  :deep(.el-upload) {
    border: 1px dashed #d9d9d9;
    border-radius: 6px;
    cursor: pointer;
    position: relative;
    overflow: hidden;
    transition: all 0.3s;
    
    &:hover {
      border-color: #409eff;
    }
  }
}

.invoice-preview {
  margin-top: 10px;
  padding: 8px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.el-upload__tip {
  font-size: 12px;
  color: #606266;
  margin-top: 8px;
}
</style>