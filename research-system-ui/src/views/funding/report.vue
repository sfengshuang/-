<template>
  <div class="funding-report-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>经费使用报表</span>
          <el-select v-model="selectedProjectId" placeholder="选择项目" style="width: 200px" @change="loadReport">
            <el-option
              v-for="project in projectList"
              :key="project.id"
              :label="project.name"
              :value="project.id"
            />
          </el-select>
        </div>
      </template>

      <div v-loading="loading">
        <!-- 经费概览 -->
        <el-row :gutter="20" v-if="report.overview">
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-value">¥{{ (report.overview.totalFunding || 0).toLocaleString() }}</div>
              <div class="stat-label">经费总额</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-value used">¥{{ (report.overview.usedFunding || 0).toLocaleString() }}</div>
              <div class="stat-label">已使用</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-value remaining">¥{{ (report.overview.remainingFunding || 0).toLocaleString() }}</div>
              <div class="stat-label">剩余金额</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-value">{{ report.overview.usageRate || 0 }}%</div>
              <div class="stat-label">使用率</div>
              <el-progress 
                :percentage="report.overview.usageRate || 0" 
                :color="getProgressColor(report.overview.usageRate)"
              />
            </el-card>
          </el-col>
        </el-row>

        <!-- 支出类别占比 -->
        <el-card v-if="report.categoryStats && report.categoryStats.length > 0" style="margin-top: 20px">
          <template #header>
            <span>支出类别占比</span>
          </template>
          <el-table :data="report.categoryStats" border>
            <el-table-column prop="category" label="费用类别" width="150" />
            <el-table-column prop="amount" label="支出金额" width="150">
              <template #default="{ row }">
                ¥{{ (row.amount || 0).toLocaleString() }}
              </template>
            </el-table-column>
            <el-table-column prop="percentage" label="占比" width="150">
              <template #default="{ row }">
                {{ (row.percentage || 0).toFixed(2) }}%
              </template>
            </el-table-column>
            <el-table-column label="占比图表">
              <template #default="{ row }">
                <el-progress 
                  :percentage="row.percentage || 0" 
                  :stroke-width="20"
                  :show-text="false"
                  :color="getCategoryColor(row.category)"
                />
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <!-- 预算执行情况 -->
        <el-card v-if="report.budgetExecution && report.budgetExecution.length > 0" style="margin-top: 20px">
          <template #header>
            <span>预算执行情况</span>
          </template>
          <el-table :data="report.budgetExecution" border>
            <el-table-column prop="category" label="费用类别" width="150" />
            <el-table-column prop="budgetAmount" label="预算金额" width="150">
              <template #default="{ row }">
                ¥{{ (row.budgetAmount || 0).toLocaleString() }}
              </template>
            </el-table-column>
            <el-table-column prop="actualAmount" label="实际支出" width="150">
              <template #default="{ row }">
                ¥{{ (row.actualAmount || 0).toLocaleString() }}
              </template>
            </el-table-column>
            <el-table-column prop="executionRate" label="执行率" width="120">
              <template #default="{ row }">
                {{ (row.executionRate || 0).toFixed(2) }}%
              </template>
            </el-table-column>
            <el-table-column prop="remaining" label="剩余预算" width="150">
              <template #default="{ row }">
                ¥{{ (row.remaining || 0).toLocaleString() }}
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <!-- 审批状态统计 -->
        <el-card v-if="report.statusStats" style="margin-top: 20px">
          <template #header>
            <span>审批状态统计</span>
          </template>
          <el-row :gutter="20">
            <el-col :span="6">
              <el-statistic title="待审核" :value="report.statusStats.pending || 0" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="主持人已通过" :value="report.statusStats.leaderApproved || 0" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="管理员已复核" :value="report.statusStats.adminApproved || 0" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="已拒绝" :value="report.statusStats.rejected || 0" />
            </el-col>
          </el-row>
        </el-card>

        <!-- 最近报销记录 -->
        <el-card v-if="report.recentExpenses && report.recentExpenses.length > 0" style="margin-top: 20px">
          <template #header>
            <span>最近报销记录</span>
          </template>
          <el-table :data="report.recentExpenses" border>
            <el-table-column prop="category" label="费用类别" width="120" />
            <el-table-column prop="amount" label="金额" width="150">
              <template #default="{ row }">
                ¥{{ (row.amount || 0).toLocaleString() }}
              </template>
            </el-table-column>
            <el-table-column prop="applicantName" label="申请人" width="120" />
            <el-table-column prop="applyTime" label="申请时间" width="180" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)">
                  {{ getStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getFundingReport } from '@/api/funding'
import request from '@/utils/request'

const loading = ref(false)
const selectedProjectId = ref<number>()
const projectList = ref<any[]>([])
const report = ref<any>({})

const loadReport = async () => {
  if (!selectedProjectId.value) return
  
  loading.value = true
  try {
    const res = await getFundingReport(selectedProjectId.value)
    report.value = res
  } catch (error) {
    ElMessage.error('加载报表失败')
  } finally {
    loading.value = false
  }
}

const loadProjects = async () => {
  try {
    const res: any = await request.get('/project/list', { params: { status: 1 } })
    projectList.value = res || []
    if (projectList.value.length > 0) {
      selectedProjectId.value = projectList.value[0].id
      loadReport()
    }
  } catch (error) {
    ElMessage.error('加载项目列表失败')
  }
}

const getProgressColor = (percentage: number) => {
  if (percentage < 50) return '#67c23a'
  if (percentage < 80) return '#e6a23c'
  return '#f56c6c'
}

const getCategoryColor = (category: string) => {
  const colors: Record<string, string> = {
    '差旅费': '#409eff',
    '材料费': '#67c23a',
    '设备费': '#e6a23c',
    '劳务费': '#f56c6c',
    '会议费': '#909399',
    '其他': '#c0c4cc'
  }
  return colors[category] || '#409eff'
}

const getStatusType = (status: number) => {
  const map: Record<number, string> = {
    0: 'warning',
    1: 'primary',
    2: 'success',
    3: 'danger'
  }
  return map[status] || ''
}

const getStatusText = (status: number) => {
  const map: Record<number, string> = {
    0: '待审核',
    1: '主持人通过',
    2: '已通过',
    3: '已拒绝'
  }
  return map[status] || '未知'
}

onMounted(() => {
  loadProjects()
})
</script>

<style scoped lang="scss">
.funding-report-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .stat-card {
    text-align: center;
    padding: 20px;

    .stat-value {
      font-size: 28px;
      font-weight: bold;
      color: #409eff;
      margin-bottom: 10px;

      &.used {
        color: #e6a23c;
      }

      &.remaining {
        color: #67c23a;
      }
    }

    .stat-label {
      font-size: 14px;
      color: #909399;
    }
  }
}
</style>
