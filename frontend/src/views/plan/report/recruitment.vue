<template>
  <div class="page-container">
    <el-page-header @back="goBack" :content="$t('plan.report.recruitment')" style="margin-bottom: 16px" />

    <!-- KPI卡片行 -->
    <el-row :gutter="16" style="margin-bottom: 16px">
      <el-col :span="6" v-for="card in kpiCards" :key="card.code">
        <el-card shadow="hover" :body-style="{ padding: '20px' }">
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div>
              <div style="color: var(--text-secondary); font-size: 13px; margin-bottom: 8px">{{ card.indicatorName }}</div>
              <div style="font-size: 24px; font-weight: 600; color: var(--text-primary)">{{ card.actualValue != null ? card.actualValue : '-' }}</div>
              <div style="font-size: 12px; color: var(--text-secondary); margin-top: 4px">
                {{ $t('plan.kpi.targetValue') }}: {{ card.targetValue != null ? card.targetValue : '-' }} {{ card.unit }}
              </div>
            </div>
            <div :style="{ width: '60px', height: '60px', borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', background: getStatusBg(card.achievementRate) }">
              <span :style="{ color: getStatusColor(card.achievementRate), fontWeight: 'bold', fontSize: '14px' }">{{ card.achievementRate != null ? card.achievementRate + '%' : '-' }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 目标vs实际对比表 -->
    <el-card shadow="never" style="margin-bottom: 16px">
      <template #header>
        <span>{{ $t('plan.report.targetVsActual') }}</span>
        <el-button type="primary" size="small" style="float: right" @click="refreshKpi" :loading="refreshing">{{ $t('plan.kpi.refresh') }}</el-button>
      </template>
      <el-table :data="comparisonData" border stripe>
        <el-table-column :label="$t('plan.kpi.indicatorName')" prop="indicatorName" min-width="150" />
        <el-table-column :label="$t('plan.report.annualTarget')" prop="annualTarget" min-width="120" align="right">
          <template #default="{ row }">{{ formatValue(row.annualTarget) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.report.q1')" prop="q1Target" min-width="100" align="right">
          <template #default="{ row }">{{ formatValue(row.q1Target) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.report.q2')" prop="q2Target" min-width="100" align="right">
          <template #default="{ row }">{{ formatValue(row.q2Target) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.report.q3')" prop="q3Target" min-width="100" align="right">
          <template #default="{ row }">{{ formatValue(row.q3Target) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.report.q4')" prop="q4Target" min-width="100" align="right">
          <template #default="{ row }">{{ formatValue(row.q4Target) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.kpi.actualValue')" prop="actualValue" min-width="120" align="right">
          <template #default="{ row }">{{ formatValue(row.actualValue) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.kpi.achievementRate')" prop="achievementRate" min-width="120" align="center">
          <template #default="{ row }">
            <span :style="{ color: getStatusColor(row.achievementRate), fontWeight: 'bold' }">{{ row.achievementRate != null ? row.achievementRate + '%' : '-' }}</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getKpiDashboard, getKpiComparison } from '@/api/plan/kpiSnapshot'
import { captureKpiSnapshot } from '@/api/plan/kpiSnapshot'
import { getActivePlanAnnual } from '@/api/plan/annual'

const { t } = useI18n()
const router = useRouter()
const DEPARTMENT = 'INVESTMENT'
const kpiCards = ref([])
const comparisonData = ref([])
const refreshing = ref(false)
const activePlanId = ref(null)

const goBack = () => router.push('/plan')

const getStatusColor = (rate) => {
  if (rate == null) return 'var(--text-secondary)'
  const r = Number(rate)
  if (r >= 100) return '#67c23a'
  if (r >= 80) return '#e6a23c'
  return '#f56c6c'
}

const getStatusBg = (rate) => {
  if (rate == null) return 'var(--bg-card)'
  const r = Number(rate)
  if (r >= 100) return '#f0f9eb'
  if (r >= 80) return '#fdf6ec'
  return '#fef0f0'
}

const formatValue = (val) => {
  if (val == null) return '-'
  return Number(val).toLocaleString()
}

const loadData = async () => {
  try {
    const planRes = await getActivePlanAnnual()
    if (planRes.code === 200 && planRes.data) {
      activePlanId.value = planRes.data.id
      const [dashRes, compRes] = await Promise.all([
        getKpiDashboard(activePlanId.value),
        getKpiComparison({ annualPlanId: activePlanId.value, department: DEPARTMENT })
      ])
      if (dashRes.code === 200) {
        const deptData = dashRes.data?.departments?.[DEPARTMENT] || []
        kpiCards.value = deptData
      }
      if (compRes.code === 200) {
        comparisonData.value = compRes.data || []
      }
    }
  } catch (e) { console.error(e) }
}

const refreshKpi = async () => {
  if (!activePlanId.value) { ElMessage.warning(t('plan.dashboard.noActivePlan')); return }
  refreshing.value = true
  try {
    const res = await captureKpiSnapshot(activePlanId.value)
    if (res.code === 200) { ElMessage.success(t('common.refreshSuccess')); loadData() }
    else { ElMessage.error(res.message || t('common.refreshFailed')) }
  } catch (e) { ElMessage.error(t('common.refreshFailed')) }
  refreshing.value = false
}

onMounted(loadData)
</script>
