<template>
  <div class="page-container">
    <!-- 三部门概览卡片 -->
    <el-row :gutter="16" style="margin-bottom: 16px">
      <el-col :span="8" v-for="dept in departments" :key="dept.code">
        <el-card shadow="hover" :body-style="{ padding: '20px', height: '220px', overflow: 'hidden' }">
          <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 16px">
            <div>
              <div style="font-size: 16px; font-weight: 600; color: var(--text-primary)">{{ dept.name }}</div>
              <div style="font-size: 12px; color: var(--text-secondary); margin-top: 4px">{{ dept.code }}</div>
            </div>
            <div :style="{ width: '48px', height: '48px', borderRadius: '8px', display: 'flex', alignItems: 'center', justifyContent: 'center', background: getDeptBg(dept.code) }">
              <component :is="dept.icon" :size="24" :style="{ color: getDeptColor(dept.code) }" />
            </div>
          </div>
          <div v-if="deptData[dept.code]?.length">
            <div v-for="kpi in deptData[dept.code].slice(0, 4)" :key="kpi.targetId" style="display: flex; justify-content: space-between; align-items: center; padding: 6px 0; border-bottom: 1px solid var(--el-border-color-lighter)">
              <span style="font-size: 13px; color: var(--text-secondary)">{{ kpi.indicatorName }}</span>
              <span :style="{ fontWeight: 'bold', fontSize: '13px', color: getRateColor(kpi.achievementRate) }">{{ kpi.achievementRate != null ? kpi.achievementRate + '%' : '-' }}</span>
            </div>
          </div>
          <div v-else style="text-align: center; padding: 30px 20px; color: var(--text-secondary); font-size: 13px">{{ $t('plan.dashboard.noData') }}</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 告警区域 -->
    <el-card shadow="never" style="margin-bottom: 16px">
      <template #header>
        <span>{{ $t('plan.dashboard.alerts') }}</span>
      </template>
      <el-table :data="alerts" border stripe v-loading="alertsLoading" max-height="300">
        <el-table-column :label="$t('plan.dashboard.alertType')" prop="alertType" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="row.alertType === 'OVERDUE' ? 'danger' : row.alertType === 'KPI_LOW' ? 'warning' : 'info'" size="small">
              {{ row.alertType === 'OVERDUE' ? $t('plan.dashboard.alertOverdue') : row.alertType === 'KPI_LOW' ? $t('plan.dashboard.alertKpiLow') : row.alertType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="$t('plan.dashboard.alertContent')" prop="message" min-width="300" show-overflow-tooltip />
        <el-table-column :label="$t('plan.dashboard.department')" prop="department" width="80" align="center">
          <template #default="{ row }">{{ t('plan.department.' + row.department) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.dashboard.alertDate')" prop="alertDate" width="120" />
      </el-table>
      <el-empty v-if="!alerts.length && !alertsLoading" :description="$t('plan.dashboard.noAlerts')" :image-size="60" />
    </el-card>

    <!-- 汇总趋势 -->
    <el-card shadow="never">
      <template #header>
        <span>{{ $t('plan.dashboard.trend') }}</span>
        <el-button type="primary" size="small" style="float: right" @click="loadData" :loading="overviewLoading">{{ $t('plan.dashboard.refreshBtn') }}</el-button>
      </template>
      <el-row :gutter="16">
        <el-col :span="12">
          <div style="text-align: center; font-size: 14px; font-weight: 500; margin-bottom: 12px; color: var(--text-primary)">{{ $t('plan.dashboard.taskStatusDistribution') }}</div>
          <div style="display: flex; justify-content: center; gap: 24px; flex-wrap: wrap">
            <div v-for="(item, key) in filteredTaskStats" :key="key" style="text-align: center; min-width: 80px">
              <div style="font-size: 28px; font-weight: 600" :style="{ color: statColor(key) }">{{ item }}</div>
              <div style="font-size: 12px; color: var(--text-secondary); margin-top: 4px">{{ statLabel(key) }}</div>
            </div>
            <div v-if="!Object.keys(taskStats).length" style="color: var(--text-secondary); font-size: 13px; padding: 20px">{{ $t('plan.dashboard.noData') }}</div>
          </div>
        </el-col>
        <el-col :span="12">
          <div style="text-align: center; font-size: 14px; font-weight: 500; margin-bottom: 12px; color: var(--text-primary)">{{ $t('plan.dashboard.planOverview') }}</div>
          <div v-if="planOverview">
            <div style="display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid var(--el-border-color-lighter)">
              <span style="color: var(--text-secondary)">{{ $t('plan.dashboard.planNameLabel') }}</span>
              <span style="font-weight: 500; color: var(--text-primary)">{{ planOverview.planName || '-' }}</span>
            </div>
            <div style="display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid var(--el-border-color-lighter)">
              <span style="color: var(--text-secondary)">{{ $t('plan.dashboard.totalIncomeLabel') }}</span>
              <span style="font-weight: 500; color: var(--text-primary)">{{ formatValue(planOverview.totalIncomeTarget) }}</span>
            </div>
            <div style="display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid var(--el-border-color-lighter)">
              <span style="color: var(--text-secondary)">{{ $t('plan.dashboard.noiTargetLabel') }}</span>
              <span style="font-weight: 500; color: var(--text-primary)">{{ formatValue(planOverview.noiTarget) }}</span>
            </div>
            <div style="display: flex; justify-content: space-between; padding: 8px 0">
              <span style="color: var(--text-secondary)">{{ $t('plan.dashboard.leaseRateLabel') }}</span>
              <span style="font-weight: 500; color: var(--text-primary)">{{ planOverview.overallLeaseRateTarget != null ? planOverview.overallLeaseRateTarget + '%' : '-' }}</span>
            </div>
          </div>
          <div v-else style="text-align: center; padding: 20px; color: var(--text-secondary); font-size: 13px">{{ $t('plan.dashboard.noActivePlan') }}</div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { Target, TrendingUp, DollarSign, Users, ClipboardList, CheckCircle, AlertTriangle, Clock } from 'lucide-vue-next'
import { getDashboardOverview, getDashboardAlerts } from '@/api/plan/dashboard'
import { getDeptCategories } from '@/api/plan/indicator'

const { t } = useI18n()
const deptData = ref({})
const alerts = ref([])
const alertsLoading = ref(false)
const overviewLoading = ref(false)
const planOverview = ref(null)
const taskStats = ref({})

const filteredTaskStats = computed(() => {
  const filtered = {}
  for (const key in taskStats.value) {
    if (key !== 'total') filtered[key] = taskStats.value[key]
  }
  return filtered
})
const deptCategories = ref([])

const iconMap = { INVESTMENT: Users, OPERATION: TrendingUp, FINANCE: DollarSign }

const departments = computed(() =>
  deptCategories.value.map(cat => ({
    code: cat.code,
    name: cat.description,
    icon: iconMap[cat.code] || ClipboardList
  }))
)

const getDeptColor = (code) => {
  const colors = { INVESTMENT: '#409eff', OPERATION: '#67c23a', FINANCE: '#e6a23c' }
  return colors[code] || '#909399'
}

const getDeptBg = (code) => {
  const bgs = { INVESTMENT: '#ecf5ff', OPERATION: '#f0f9eb', FINANCE: '#fdf6ec' }
  return bgs[code] || '#f4f4f5'
}

const getRateColor = (rate) => {
  if (rate == null) return 'var(--text-secondary)'
  const r = Number(rate)
  if (r >= 100) return '#67c23a'
  if (r >= 80) return '#e6a23c'
  return '#f56c6c'
}

const formatValue = (val) => (val == null ? '-' : Number(val).toLocaleString())

const statColor = (key) => {
  switch (key) {
    case 'PENDING': return '#909399'
    case 'IN_PROGRESS': return '#409eff'
    case 'COMPLETED': return '#67c23a'
    case 'OVERDUE': return '#f56c6c'
    case 'CANCELLED': return '#909399'
    default: return 'var(--text-primary)'
  }
}

const statLabel = (key) => {
  return t('plan.task.status.' + key)
}

const loadData = async () => {
  overviewLoading.value = true
  try {
    const [overviewRes, alertsRes] = await Promise.all([
      getDashboardOverview(),
      getDashboardAlerts()
    ])
    if (overviewRes.code === 200) {
      const data = overviewRes.data
      planOverview.value = data?.planOverview || null
      deptData.value = data?.departments || {}
      taskStats.value = data?.taskStatistics || {}
    }
    if (alertsRes.code === 200) {
      alerts.value = alertsRes.data || []
    }
  } catch (e) { console.error(e) }
  overviewLoading.value = false
  alertsLoading.value = false
}

onMounted(async () => {
  try {
    const res = await getDeptCategories()
    if (res.code === 200) deptCategories.value = res.data || []
  } catch (e) { console.error(e) }
  loadData()
})
</script>
