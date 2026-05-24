<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-icon" style="background: linear-gradient(135deg, #409EFF, #66b1ff);">
            <el-icon size="28" color="#fff"><FolderOpened /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.projectCount || 0 }}</div>
            <div class="stat-label">进行中项目</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-icon" style="background: linear-gradient(135deg, #67C23A, #85ce61);">
            <el-icon size="28" color="#fff"><UserFilled /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.teamMemberCount || 0 }}</div>
            <div class="stat-label">团队成员</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-icon" style="background: linear-gradient(135deg, #E6A23C, #ebb563);">
            <el-icon size="28" color="#fff"><Trophy /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.achievementCount || 0 }}</div>
            <div class="stat-label">科研成果</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-icon" style="background: linear-gradient(135deg, #F56C6C, #f78989);">
            <el-icon size="28" color="#fff"><Money /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">¥{{ formatNumber(stats.usedFunding || 0) }}</div>
            <div class="stat-label">已使用经费</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 筛选条件 -->
    <el-card class="filter-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span><el-icon><Filter /></el-icon> 筛选条件</span>
          <el-button type="primary" @click="loadAllData" :loading="loading">刷新数据</el-button>
        </div>
      </template>
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="团队">
          <el-select v-model="filterForm.teamId" placeholder="请选择团队" clearable @change="handleFilterChange">
            <el-option label="全部团队" :value="undefined" />
            <el-option v-for="team in teams" :key="team.id" :label="team.name" :value="team.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="filterForm.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            @change="handleFilterChange"
          />
        </el-form-item>
        <el-form-item label="统计年份">
          <el-select v-model="filterForm.years" placeholder="请选择" @change="handleFilterChange">
            <el-option label="近1年" :value="1" />
            <el-option label="近2年" :value="2" />
            <el-option label="近3年" :value="3" />
            <el-option label="近5年" :value="5" />
          </el-select>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 项目进度甘特图 -->
    <el-card class="chart-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span><el-icon><Histogram /></el-icon> 项目进度报表</span>
          <el-tag type="info">甘特图视图</el-tag>
        </div>
      </template>
      <div v-if="ganttData.length > 0" class="gantt-container">
        <div v-for="project in ganttData" :key="project.id" class="gantt-project">
          <div class="project-header">
            <span class="project-name">{{ project.name }}</span>
            <el-progress :percentage="project.overallProgress || 0" :color="getProgressColor(project.status)" />
          </div>
          <div class="project-tasks">
            <div v-for="task in project.tasks" :key="task.id" class="task-item">
              <span class="task-name">{{ task.name }}</span>
              <span class="task-dates">{{ task.startDate }} ~ {{ task.endDate }}</span>
              <el-tag :type="getTaskStatusType(task.status)" size="small">{{ getTaskStatusText(task.status) }}</el-tag>
              <el-progress :percentage="task.progress || 0" :show-text="false" style="width: 100px;" />
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无项目进度数据" />
    </el-card>

    <!-- 经费与成果图表 -->
    <el-row :gutter="20">
      <!-- 经费支出饼图 -->
      <el-col :span="12">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span><el-icon><PieChart /></el-icon> 经费支出分类</span>
              <el-tag type="success">饼图视图</el-tag>
            </div>
          </template>
          <div v-if="pieData.length > 0" class="chart-wrapper">
            <v-chart :option="pieChartOption" autoresize style="height: 300px;" />
          </div>
          <el-empty v-else description="暂无经费支出数据" />
        </el-card>
      </el-col>

      <!-- 经费支出柱状图 -->
      <el-col :span="12">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span><el-icon><BarChart /></el-icon> 经费支出月度统计</span>
              <el-tag type="warning">柱状图视图</el-tag>
            </div>
          </template>
          <div v-if="barData.length > 0" class="chart-wrapper">
            <v-chart :option="barChartOption" autoresize style="height: 300px;" />
          </div>
          <el-empty v-else description="暂无月度统计数据" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 成果产出折线图 -->
    <el-card class="chart-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span><el-icon><TrendCharts /></el-icon> 成果产出趋势</span>
          <el-tag type="danger">折线图视图</el-tag>
        </div>
      </template>
      <div v-if="lineData.length > 0" class="chart-wrapper">
        <v-chart :option="lineChartOption" autoresize style="height: 300px;" />
      </div>
      <el-empty v-else description="暂无成果产出数据" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import VChart from 'vue-echarts'
import {
  getDashboardStatistics,
  getProjectProgress,
  getFundingExpense,
  getAchievementOutput,
  type GanttData,
  type FundingExpenseData,
  type AchievementOutputData
} from '@/api/dashboard'
import { getTeamList, type Team } from '@/api/team'

// 注册VChart组件
defineOptions({
  components: { VChart }
})

// 统计数据
const stats = ref<any>({})
const loading = ref(false)

// 筛选条件
const filterForm = reactive({
  teamId: undefined as number | undefined,
  dateRange: [] as string[],
  years: 3
})

// 团队列表
const teams = ref<Team[]>([])

// 甘特图数据
const ganttData = ref<GanttData['projects']>([])

// 饼图数据
const pieData = ref<FundingExpenseData['pieData']>([])
const barData = ref<FundingExpenseData['barData']>([])

// 折线图数据
const lineData = ref<AchievementOutputData['lineData']>([])

// 格式化数字
const formatNumber = (num: number) => {
  if (num >= 10000) {
    return (num / 10000).toFixed(2) + '万'
  }
  return num.toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

// 获取进度颜色
const getProgressColor = (status: number) => {
  const colors: Record<number, string> = {
    0: '#909399', // 待审核
    1: '#67C23A', // 进行中
    2: '#409EFF', // 已完成
    3: '#E6A23C'  // 已结题
  }
  return colors[status] || '#909399'
}

// 获取任务状态类型
const getTaskStatusType = (status: number) => {
  const types: Record<number, string> = {
    0: 'info',
    1: 'primary',
    2: 'success',
    3: 'warning'
  }
  return types[status] || 'info'
}

// 获取任务状态文本
const getTaskStatusText = (status: number) => {
  const texts: Record<number, string> = {
    0: '未开始',
    1: '进行中',
    2: '已完成',
    3: '延期'
  }
  return texts[status] || '未知'
}

// 饼图配置
const pieChartOption = computed(() => ({
  tooltip: {
    trigger: 'item',
    formatter: '{b}: ¥{c} ({d}%)'
  },
  legend: {
    orient: 'vertical',
    left: 'left'
  },
  series: [
    {
      name: '经费支出',
      type: 'pie',
      radius: ['40%', '70%'],
      avoidLabelOverlap: false,
      itemStyle: {
        borderRadius: 10,
        borderColor: '#fff',
        borderWidth: 2
      },
      label: {
        show: true,
        formatter: '{b}: {d}%'
      },
      emphasis: {
        label: {
          show: true,
          fontSize: 14,
          fontWeight: 'bold'
        }
      },
      data: pieData.value.map((item, index) => ({
        value: item.amount,
        name: item.category,
        itemStyle: {
          color: ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#B37FEB'][index % 6]
        }
      }))
    }
  ]
}))

// 柱状图配置
const barChartOption = computed(() => ({
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'shadow' }
  },
  grid: {
    left: '3%',
    right: '4%',
    bottom: '3%',
    containLabel: true
  },
  xAxis: {
    type: 'category',
    data: barData.value.map(item => item.month),
    axisLabel: { rotate: 45 }
  },
  yAxis: {
    type: 'value',
    name: '金额(元)'
  },
  series: [
    {
      name: '经费支出',
      type: 'bar',
      data: barData.value.map((item, index) => ({
        value: item.amount,
        itemStyle: {
          color: ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#B37FEB'][index % 6]
        }
      })),
      barWidth: '60%',
      itemStyle: {
        borderRadius: [4, 4, 0, 0]
      }
    }
  ]
}))

// 折线图配置
const lineChartOption = computed(() => ({
  tooltip: {
    trigger: 'axis'
  },
  grid: {
    left: '3%',
    right: '4%',
    bottom: '3%',
    containLabel: true
  },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: lineData.value.map(item => item.month),
    axisLabel: { rotate: 45 }
  },
  yAxis: {
    type: 'value',
    name: '成果数量'
  },
  series: [
    {
      name: '成果产出',
      type: 'line',
      smooth: true,
      data: lineData.value.map((item, index) => ({
        value: item.count,
        itemStyle: {
          color: '#F56C6C'
        }
      })),
      areaStyle: {
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(245, 108, 108, 0.5)' },
            { offset: 1, color: 'rgba(245, 108, 108, 0.1)' }
          ]
        }
      },
      lineStyle: {
        color: '#F56C6C',
        width: 3
      },
      itemStyle: {
        color: '#F56C6C'
      }
    }
  ]
}))

// 加载统计数据
const loadStats = async () => {
  try {
    const res = await getDashboardStatistics()
    stats.value = (res as any) || {}
  } catch (error) {
    console.error('加载统计数据失败', error)
  }
}

// 加载团队列表
const loadTeams = async () => {
  try {
    const res = await getTeamList()
    const data = (res as any)
    teams.value = Array.isArray(data) ? data : (data?.records || [])
  } catch (error) {
    console.error('加载团队列表失败', error)
  }
}

// 加载甘特图数据
const loadGanttData = async () => {
  try {
    const res = await getProjectProgress({ teamId: filterForm.teamId })
    ganttData.value = (res as any)?.projects || []
  } catch (error) {
    console.error('加载甘特图数据失败', error)
  }
}

// 加载经费数据
const loadFundingData = async () => {
  try {
    const params: any = {}
    if (filterForm.dateRange && filterForm.dateRange.length === 2) {
      params.startDate = filterForm.dateRange[0]
      params.endDate = filterForm.dateRange[1]
    }
    const res = await getFundingExpense(params)
    const data = res as any
    pieData.value = data?.pieData || []
    barData.value = data?.barData || []
  } catch (error) {
    console.error('加载经费数据失败', error)
  }
}

// 加载成果数据
const loadAchievementData = async () => {
  try {
    const res = await getAchievementOutput({
      teamId: filterForm.teamId,
      years: filterForm.years
    })
    const data = res as any
    lineData.value = data?.lineData || []
  } catch (error) {
    console.error('加载成果数据失败', error)
  }
}

// 处理筛选变化
const handleFilterChange = () => {
  loadAllData()
}

// 加载所有数据
const loadAllData = async () => {
  loading.value = true
  try {
    await Promise.all([
      loadStats(),
      loadGanttData(),
      loadFundingData(),
      loadAchievementData()
    ])
    ElMessage.success('数据加载完成')
  } catch (error) {
    console.error('加载数据失败', error)
    ElMessage.error('数据加载失败')
  } finally {
    loading.value = false
  }
}

// 组件挂载时加载数据
onMounted(() => {
  loadTeams()
  loadAllData()
})
</script>

<style scoped>
.dashboard {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100%;
}

.stat-row {
  margin-bottom: 20px;
}

.stat-card {
  cursor: pointer;
  transition: transform 0.3s;
}

.stat-card:hover {
  transform: translateY(-5px);
}

.stat-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  padding: 20px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.filter-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart-card {
  margin-bottom: 20px;
}

.chart-wrapper {
  padding: 10px;
}

.gantt-container {
  max-height: 400px;
  overflow-y: auto;
}

.gantt-project {
  margin-bottom: 20px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

.project-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.project-name {
  font-weight: bold;
  font-size: 16px;
  color: #303133;
}

.project-tasks {
  padding-left: 20px;
}

.task-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px dashed #e4e7ed;
}

.task-item:last-child {
  border-bottom: none;
}

.task-name {
  flex: 1;
  color: #606266;
}

.task-dates {
  color: #909399;
  font-size: 12px;
}
</style>