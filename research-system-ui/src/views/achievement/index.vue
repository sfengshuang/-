<template>
  <div class="achievement-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>科研成果库</span>
          <el-button type="primary" @click="handleAdd">录入成果</el-button>
        </div>
      </template>
      
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="类型">
          <el-select v-model="searchForm.type" placeholder="请选择" clearable>
            <el-option label="论文" value="paper" />
            <el-option label="专利" value="patent" />
            <el-option label="软著" value="software" />
            <el-option label="获奖" value="award" />
          </el-select>
        </el-form-item>
        <el-form-item label="年份">
          <el-date-picker
            v-model="searchForm.year"
            type="year"
            placeholder="选择年份"
            value-format="YYYY"
            clearable
          />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="searchForm.keyword" placeholder="输入关键词" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      
      <el-table :data="achievementList" style="width: 100%" v-loading="loading">
        <el-table-column prop="title" label="成果名称" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="scope">
            <el-tag size="small">{{ getTypeText(scope.row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="authors" label="作者" />
        <el-table-column prop="publishInfo" label="发表信息" />
        <el-table-column prop="publishDate" label="发表时间" />
        <el-table-column label="操作" width="250">
          <template #default="scope">
            <el-button type="primary" link @click="handleDetail(scope.row)">详情</el-button>
            <el-button type="primary" link @click="handleEdit(scope.row)" v-if="canEdit">编辑</el-button>
            <el-button type="success" link @click="handleShare(scope.row)">分享</el-button>
            <el-button type="danger" link @click="handleDelete(scope.row)" v-if="canDelete">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 录入/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑成果' : '录入成果'"
      width="700px"
    >
      <el-form :model="achievementForm" :rules="achievementRules" ref="achievementFormRef" label-width="100px">
        <el-form-item label="成果名称" prop="title">
          <el-input v-model="achievementForm.title" placeholder="请输入成果名称" />
        </el-form-item>
        <el-form-item label="成果类型" prop="type">
          <el-select v-model="achievementForm.type" placeholder="请选择成果类型">
            <el-option label="论文" value="paper" />
            <el-option label="专利" value="patent" />
            <el-option label="软著" value="software" />
            <el-option label="获奖" value="award" />
          </el-select>
        </el-form-item>
        <el-form-item label="作者" prop="authors">
          <el-input v-model="achievementForm.authors" placeholder="请输入作者，多个作者用逗号分隔" />
        </el-form-item>
        <el-form-item label="发表信息" prop="publishInfo">
          <el-input v-model="achievementForm.publishInfo" placeholder="期刊名称/专利号等" />
        </el-form-item>
        <el-form-item label="发表时间" prop="publishDate">
          <el-date-picker v-model="achievementForm.publishDate" type="date" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="关键词" prop="keywords">
          <el-input v-model="achievementForm.keywords" placeholder="请输入关键词" />
        </el-form-item>
        <el-form-item label="摘要" prop="abstractText">
          <el-input
            v-model="achievementForm.abstractText"
            type="textarea"
            :rows="4"
            placeholder="请输入摘要"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分享对话框 -->
    <el-dialog v-model="shareDialogVisible" title="分享成果" width="500px">
      <div class="share-content">
        <p class="share-title">{{ shareTitle }}</p>
        <div class="share-link-box">
          <el-input v-model="shareLink" readonly>
            <template #append>
              <el-button @click="copyShareLink">复制链接</el-button>
            </template>
          </el-input>
        </div>
        <p class="share-tip">提示：分享后任何人都可以通过链接访问此成果</p>
      </div>
      <template #footer>
        <el-button @click="shareDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { getAchievementList, createAchievement, updateAchievement, type Achievement } from '@/api/achievement'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const searchForm = reactive({
  type: '',
  keyword: '',
  year: ''
})

const achievementList = ref<Achievement[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const achievementFormRef = ref<FormInstance>()

const achievementForm = ref<Partial<Achievement>>({
  title: '',
  type: 'paper',
  authors: '',
  publishInfo: '',
  publishDate: '',
  abstractText: '',
  keywords: ''
})

const achievementRules = {
  title: [{ required: true, message: '请输入成果名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择成果类型', trigger: 'change' }],
  authors: [{ required: true, message: '请输入作者', trigger: 'blur' }]
}

const currentAchievementId = ref<number>()
const shareDialogVisible = ref(false)
const shareLink = ref('')
const shareTitle = ref('')

// 成果库权限控制
const canEdit = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader' || role === 'core'
})

const canDelete = computed(() => {
  const role = userStore.userInfo?.role
  return role === 'admin' || role === 'leader'
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAchievementList({
      type: searchForm.type || undefined,
      keyword: searchForm.keyword || undefined,
      year: searchForm.year ? parseInt(searchForm.year) : undefined
    })
    achievementList.value = (res as any) || []
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})

const getTypeText = (type: string) => {
  const map: Record<string, string> = {
    '论文': '论文',
    '专利': '专利',
    '软著': '软著',
    '获奖': '获奖',
    'paper': '论文',
    'patent': '专利',
    'software': '软著',
    'award': '获奖'
  }
  return map[type] || type
}

const handleAdd = () => {
  isEdit.value = false
  currentAchievementId.value = undefined
  achievementForm.value = {
    title: '',
    type: 'paper',
    authors: '',
    publishInfo: '',
    publishDate: '',
    abstractText: '',
    keywords: ''
  }
  dialogVisible.value = true
}

const handleEdit = (row: Achievement) => {
  isEdit.value = true
  achievementForm.value = { ...row }
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!achievementFormRef.value) return
  
  await achievementFormRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (isEdit.value) {
          await updateAchievement(achievementForm.value)
          ElMessage.success('更新成功')
        } else {
          await createAchievement(achievementForm.value)
          ElMessage.success('录入成功')
        }
        dialogVisible.value = false
        loadData()
      } catch (error) {
        ElMessage.error(isEdit.value ? '更新失败' : '录入失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleSearch = () => {
  loadData()
}

const handleReset = () => {
  searchForm.type = ''
  searchForm.keyword = ''
  loadData()
}

const handleDetail = (row: Achievement) => {
  currentAchievementId.value = row.id
  achievementForm.value = { ...row }
  isEdit.value = false
  dialogVisible.value = true
}

const handleDelete = async (row: Achievement) => {
  try {
    await ElMessageBox.confirm('确定要删除此成果吗？', '确认删除', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    const { deleteAchievement } = await import('@/api/achievement')
    await deleteAchievement(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

const handleShare = async (row: Achievement) => {
  try {
    const { shareAchievement } = await import('@/api/achievement')
    const res: any = await shareAchievement(row.id)
    shareTitle.value = row.title
    shareLink.value = `${window.location.origin}/achievement/public/${res.shareCode}`
    shareDialogVisible.value = true
  } catch (error: any) {
    ElMessage.error(error.message || '分享失败')
  }
}

const copyShareLink = () => {
  navigator.clipboard.writeText(shareLink.value)
  ElMessage.success('链接已复制到剪贴板')
}
</script>

<style scoped lang="scss">
.achievement-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  
  .search-form {
    margin-bottom: 20px;
  }
}

.share-content {
  .share-title {
    font-size: 16px;
    font-weight: bold;
    margin-bottom: 16px;
    color: #303133;
  }

  .share-link-box {
    margin-bottom: 16px;
  }

  .share-tip {
    font-size: 12px;
    color: #909399;
    margin-top: 12px;
  }
}
</style>