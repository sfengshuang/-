<template>
  <div class="file-management">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>文件管理</span>
          <el-radio-group v-model="fileType" @change="loadFiles">
            <el-radio-button label="all">全部文件</el-radio-button>
            <el-radio-button label="task">任务文件</el-radio-button>
            <el-radio-button label="invoice">发票文件</el-radio-button>
            <el-radio-button label="document">文档文件</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-table :data="fileList" v-loading="loading" stripe>
        <el-table-column prop="fileName" label="文件名" min-width="200">
          <template #default="scope">
            <el-icon v-if="getFileIcon(scope.row.fileName)" style="margin-right: 5px">
              <component :is="getFileIcon(scope.row.fileName)" />
            </el-icon>
            {{ scope.row.fileName }}
          </template>
        </el-table-column>
        <el-table-column prop="fileType" label="文件类型" width="120">
          <template #default="scope">
            <el-tag :type="getFileTypeTag(scope.row.fileType)">
              {{ getFileTypeText(scope.row.fileType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fileSize" label="文件大小" width="120">
          <template #default="scope">
            {{ formatFileSize(scope.row.fileSize) }}
          </template>
        </el-table-column>
        <el-table-column prop="relatedInfo" label="关联信息" min-width="200">
          <template #default="scope">
            <div v-if="scope.row.fileType === 'task'">
              <div>任务：{{ scope.row.taskTitle }}</div>
              <div>项目：{{ scope.row.projectName }}</div>
            </div>
            <div v-else-if="scope.row.fileType === 'invoice'">
              <div>报销：{{ scope.row.expenseCategory }}</div>
              <div>金额：¥{{ scope.row.expenseAmount?.toLocaleString() }}</div>
              <div>申请人：{{ scope.row.applicantName }}</div>
            </div>
            <div v-else-if="scope.row.fileType === 'document'">
              <div>文档：{{ scope.row.documentTitle }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="uploaderName" label="上传者" width="120" />
        <el-table-column prop="uploadTime" label="上传时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button 
              type="primary" 
              link 
              @click="handlePreview(scope.row)"
              v-if="canPreview(scope.row)"
            >
              预览
            </el-button>
            <el-button 
              type="success" 
              link 
              @click="handleDownload(scope.row)"
            >
              下载
            </el-button>
            <el-button 
              type="danger" 
              link 
              @click="handleDelete(scope.row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="loadFiles"
        @current-change="loadFiles"
        style="margin-top: 20px; justify-content: flex-end"
      />
    </el-card>

    <!-- 文件预览对话框 -->
    <el-dialog v-model="previewDialogVisible" :title="currentFile?.fileName || '文件预览'" width="80%">
      <div v-if="isImageFile(currentFile?.fileName)" class="image-preview">
        <el-image 
          :src="getFileUrl(currentFile?.filePath)" 
          fit="contain"
          style="width: 100%; max-height: 70vh"
        />
      </div>
      <div v-else-if="isPdfFile(currentFile?.fileName)" class="pdf-preview">
        <iframe 
          :src="getFileUrl(currentFile?.filePath)" 
          style="width: 100%; height: 70vh; border: none"
        />
      </div>
      <div v-else class="file-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="文件名">{{ currentFile?.fileName }}</el-descriptions-item>
          <el-descriptions-item label="文件大小">{{ formatFileSize(currentFile?.fileSize) }}</el-descriptions-item>
          <el-descriptions-item label="文件类型">{{ getFileTypeText(currentFile?.fileType) }}</el-descriptions-item>
          <el-descriptions-item label="上传者">{{ currentFile?.uploaderName }}</el-descriptions-item>
          <el-descriptions-item label="上传时间" :span="2">{{ currentFile?.uploadTime }}</el-descriptions-item>
          <el-descriptions-item label="关联信息" :span="2">
            <div v-if="currentFile?.fileType === 'task'">
              任务：{{ currentFile.taskTitle }} | 项目：{{ currentFile.projectName }}
            </div>
            <div v-else-if="currentFile?.fileType === 'invoice'">
              报销类别：{{ currentFile.expenseCategory }} | 金额：¥{{ currentFile.expenseAmount?.toLocaleString() }} | 申请人：{{ currentFile.applicantName }}
            </div>
            <div v-else-if="currentFile?.fileType === 'document'">
              文档：{{ currentFile.documentTitle }}
            </div>
          </el-descriptions-item>
        </el-descriptions>
        <el-alert 
          title="该文件类型不支持在线预览，请下载后查看" 
          type="info" 
          :closable="false"
          style="margin-top: 20px"
        />
      </div>
      <template #footer>
        <el-button @click="previewDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="handleDownload(currentFile)">下载</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  Document, 
  Picture, 
  Tickets, 
  Folder,
  Download,
  Delete
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const loading = ref(false)
const fileType = ref('all')
const fileList = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)

const previewDialogVisible = ref(false)
const currentFile = ref<any>(null)

// 加载文件列表
const loadFiles = async () => {
  loading.value = true
  try {
    const params: any = {
      page: currentPage.value,
      size: pageSize.value
    }
    
    if (fileType.value !== 'all') {
      params.type = fileType.value
    }

    const res = await request.get('/file/list', { params })
    fileList.value = (res as any).records || []
    total.value = (res as any).total || 0
  } catch (error) {
    ElMessage.error('加载文件列表失败')
  } finally {
    loading.value = false
  }
}

// 文件预览
const handlePreview = (file: any) => {
  currentFile.value = file
  previewDialogVisible.value = true
}

// 文件下载
const handleDownload = (file: any) => {
  const url = getFileUrl(file.filePath)
  const link = document.createElement('a')
  link.href = url
  link.download = file.fileName
  link.click()
  ElMessage.success('开始下载')
}

// 文件删除
const handleDelete = async (file: any) => {
  try {
    await ElMessageBox.confirm('确定要删除该文件吗？', '确认删除', {
      type: 'warning'
    })
    
    await request.delete(`/file/${file.id}`)
    ElMessage.success('删除成功')
    loadFiles()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 获取文件URL
const getFileUrl = (filePath: string) => {
  if (!filePath) return ''
  if (filePath.startsWith('http')) return filePath
  return `http://localhost:8080${filePath}`
}

// 判断是否可以预览
const canPreview = (file: any) => {
  return isImageFile(file.fileName) || isPdfFile(file.fileName)
}

// 判断是否是图片文件
const isImageFile = (fileName: string) => {
  if (!fileName) return false
  const ext = fileName.toLowerCase().split('.').pop()
  return ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext || '')
}

// 判断是否是PDF文件
const isPdfFile = (fileName: string) => {
  if (!fileName) return false
  return fileName.toLowerCase().endsWith('.pdf')
}

// 获取文件图标
const getFileIcon = (fileName: string) => {
  if (!fileName) return Folder
  const ext = fileName.toLowerCase().split('.').pop()
  
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext || '')) {
    return Picture
  }
  if (ext === 'pdf') {
    return Document
  }
  if (['xls', 'xlsx'].includes(ext || '')) {
    return Tickets
  }
  return Folder
}

// 获取文件类型标签
const getFileTypeTag = (type: string) => {
  const map: Record<string, string> = {
    task: 'primary',
    invoice: 'success',
    document: 'warning'
  }
  return map[type] || 'info'
}

// 获取文件类型文本
const getFileTypeText = (type: string) => {
  const map: Record<string, string> = {
    task: '任务文件',
    invoice: '发票',
    document: '文档'
  }
  return map[type] || type
}

// 格式化文件大小
const formatFileSize = (bytes: number) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i]
}

onMounted(() => {
  loadFiles()
})
</script>

<style scoped>
.file-management {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.image-preview {
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f5f7fa;
  padding: 20px;
}

.pdf-preview {
  background: #f5f7fa;
}

.file-info {
  padding: 20px;
}
</style>
