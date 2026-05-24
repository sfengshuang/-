<template>
  <div class="public-achievement-page">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>科研成果展示</span>
          <el-tag v-if="achievement" :type="getTypeColor(achievement.type)">
            {{ getTypeText(achievement.type) }}
          </el-tag>
        </div>
      </template>

      <div v-if="achievement" class="achievement-detail">
        <h1 class="achievement-title">{{ achievement.title }}</h1>
        
        <el-descriptions :column="2" border>
          <el-descriptions-item label="成果类型">
            <el-tag :type="getTypeColor(achievement.type)">
              {{ getTypeText(achievement.type) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="作者">{{ achievement.authors }}</el-descriptions-item>
          <el-descriptions-item label="发表信息" :span="2">{{ achievement.publishInfo }}</el-descriptions-item>
          <el-descriptions-item label="发表时间">{{ achievement.publishDate }}</el-descriptions-item>
          <el-descriptions-item label="浏览量">{{ achievement.viewCount || 0 }}</el-descriptions-item>
          <el-descriptions-item label="关键词" :span="2">
            <el-tag v-for="keyword in achievement.keywords?.split(',')" :key="keyword" size="small" style="margin-right: 8px">
              {{ keyword.trim() }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="achievement.abstractText" class="abstract-section">
          <h3>摘要</h3>
          <p>{{ achievement.abstractText }}</p>
        </div>

        <div v-if="achievement.attachmentUrl" class="attachment-section">
          <h3>附件</h3>
          <el-link :href="achievement.attachmentUrl" target="_blank" type="primary">
            <el-icon><Download /></el-icon> 下载附件
          </el-link>
        </div>
      </div>

      <el-empty v-else description="成果不存在或已取消分享" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getPublicAchievement, type Achievement } from '@/api/achievement'

const route = useRoute()
const loading = ref(false)
const achievement = ref<Achievement | null>(null)

const loadAchievement = async () => {
  const shareCode = route.params.shareCode as string
  if (!shareCode) return

  loading.value = true
  try {
    const res = await getPublicAchievement(shareCode)
    achievement.value = res
  } catch (error) {
    ElMessage.error('加载成果失败')
  } finally {
    loading.value = false
  }
}

const getTypeText = (type: string) => {
  const map: Record<string, string> = {
    'paper': '论文',
    'patent': '专利',
    'software': '软著',
    'award': '获奖'
  }
  return map[type] || type
}

const getTypeColor = (type: string) => {
  const map: Record<string, string> = {
    'paper': 'primary',
    'patent': 'success',
    'software': 'warning',
    'award': 'danger'
  }
  return map[type] || ''
}

onMounted(() => {
  loadAchievement()
})
</script>

<style scoped lang="scss">
.public-achievement-page {
  max-width: 1200px;
  margin: 40px auto;
  padding: 0 20px;

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .achievement-detail {
    .achievement-title {
      font-size: 28px;
      font-weight: bold;
      color: #303133;
      margin-bottom: 24px;
      text-align: center;
    }

    .abstract-section {
      margin-top: 32px;
      padding: 20px;
      background-color: #f5f7fa;
      border-radius: 8px;

      h3 {
        font-size: 18px;
        color: #303133;
        margin-bottom: 12px;
      }

      p {
        font-size: 14px;
        line-height: 1.8;
        color: #606266;
        text-indent: 2em;
      }
    }

    .attachment-section {
      margin-top: 24px;

      h3 {
        font-size: 18px;
        color: #303133;
        margin-bottom: 12px;
      }
    }
  }
}
</style>
