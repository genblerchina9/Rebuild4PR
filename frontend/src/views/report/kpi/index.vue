<template>
  <div class="kpi-assessment-page">
    <!-- 角色标签页 -->
    <el-tabs v-model="activeRole" class="role-tabs" @tab-change="handleRoleChange">
      <el-tab-pane v-if="isAdmin" :label="t('report.kpi.roleTabs.overview')" name="overview" />
      <el-tab-pane v-if="isAdmin" :label="t('report.kpi.roleTabs.recruitment')" name="recruitment_manager" />
      <el-tab-pane v-if="isAdmin" :label="t('report.kpi.roleTabs.operation')" name="operation_manager" />
      <el-tab-pane v-if="isAdmin" :label="t('report.kpi.roleTabs.finance')" name="finance_manager" />
      <el-tab-pane v-if="isAdmin" :label="t('report.kpi.roleTabs.property')" name="property_supervisor" />
      <!-- Non-admin: only their own tab -->
      <el-tab-pane v-if="!isAdmin && userRole" :label="userRoleLabel" :name="userRole" />
    </el-tabs>

    <!-- 筛选条件 -->
    <div class="filter-section">
      <div class="filter-controls">
        <!-- 周期类型 -->
        <el-radio-group v-model="periodType" size="default" @change="handlePeriodTypeChange">
          <el-radio-button value="MONTH">{{ t('report.kpi.monthly') }}</el-radio-button>
          <el-radio-button value="QUARTER">{{ t('report.kpi.quarterly') }}</el-radio-button>
        </el-radio-group>

        <!-- 年份 -->
        <el-date-picker
          v-model="selectedYear"
          type="year"
          :placeholder="t('report.kpi.year')"
          value-format="YYYY"
          style="width: 130px"
          @change="handleDateChange"
        />

        <!-- 月份 / 季度 -->
        <el-select
          v-if="periodType === 'MONTH'"
          v-model="selectedMonth"
          :placeholder="t('report.kpi.month')"
          style="width: 100px"
          @change="handleDateChange"
        >
          <el-option v-for="m in 12" :key="m" :label="m" :value="m" />
        </el-select>
        <el-select
          v-else
          v-model="selectedQuarter"
          :placeholder="t('report.kpi.quarter')"
          style="width: 100px"
          @change="handleDateChange"
        >
          <el-option label="Q1" :value="1" />
          <el-option label="Q2" :value="4" />
          <el-option label="Q3" :value="7" />
          <el-option label="Q4" :value="10" />
        </el-select>

        <!-- 人员筛选（仅非总览模式） -->
        <el-select
          v-if="activeRole !== 'overview'"
          v-model="selectedUserId"
          :placeholder="t('report.kpi.selectUser')"
          clearable
          style="width: 160px"
        >
          <el-option :label="t('report.kpi.allUsers')" value="" />
          <el-option
            v-for="u in teamUsers"
            :key="u.userId"
            :label="u.userName"
            :value="u.userId"
          />
        </el-select>

        <!-- 导出按钮 -->
        <el-button type="primary" plain @click="handleExport">
          <Icon name="Download" :size="14" />
          {{ t('report.kpi.export') }}
        </el-button>
      </div>
    </div>

    <!-- 内容区域 -->
    <div v-loading="loading">
      <!-- 总览模式 -->
      <template v-if="activeRole === 'overview'">
        <KpiOverviewGrid :overview-data="overviewData.roleSummaries || []" />
        <KpiOverviewTable :overview-data="overviewData.roleSummaries || []" />
      </template>

      <!-- 个人KPI模式 -->
      <template v-else>
        <KpiCardGrid :indicators="personalData" />
        <div class="detail-ranking-row">
          <div class="detail-col">
            <div class="section-card">
              <div class="section-title">{{ t('report.kpi.personalTitle') }}</div>
              <KpiDetailTable :indicators="personalData" />
            </div>
          </div>
          <div class="ranking-col">
            <div class="section-card">
              <div class="section-title">{{ t('report.kpi.rankingTitle') }}</div>
              <KpiRankingTable :ranking-data="rankingList" />
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getKpiPersonal, getKpiRanking, getKpiOverview } from '@/api/report'
import KpiCardGrid from './components/KpiCardGrid.vue'
import KpiDetailTable from './components/KpiDetailTable.vue'
import KpiRankingTable from './components/KpiRankingTable.vue'
import KpiOverviewGrid from './components/KpiOverviewGrid.vue'
import KpiOverviewTable from './components/KpiOverviewTable.vue'
import Icon from '@/components/Icon/index.vue'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

// ---------- State ----------
const loading = ref(false)
const activeRole = ref('overview')
const periodType = ref('MONTH')
const selectedYear = ref(new Date().getFullYear().toString())
const selectedMonth = ref(new Date().getMonth() + 1)
const selectedQuarter = ref(Math.floor(new Date().getMonth() / 3) * 3 + 1)
const selectedUserId = ref('')

const personalData = ref([])
const rankingList = ref([])
const overviewData = ref({})
const teamUsers = ref([])

// ---------- Computed ----------
const isAdmin = computed(() => userStore.roles.includes('admin'))

const roleLabelMap = {
  recruitment_manager: 'report.kpi.roleTabs.recruitment',
  operation_manager: 'report.kpi.roleTabs.operation',
  finance_manager: 'report.kpi.roleTabs.finance',
  property_supervisor: 'report.kpi.roleTabs.property'
}

const userRole = computed(() => {
  const roleKeys = ['recruitment_manager', 'operation_manager', 'finance_manager', 'property_supervisor']
  return roleKeys.find(r => userStore.roles.includes(r)) || null
})

const userRoleLabel = computed(() => {
  if (!userRole.value) return ''
  const key = roleLabelMap[userRole.value]
  return key ? t(key) : ''
})

const year = computed(() => {
  if (!selectedYear.value) return new Date().getFullYear()
  return typeof selectedYear.value === 'string'
    ? parseInt(selectedYear.value, 10)
    : selectedYear.value.getFullYear()
})

const month = computed(() => {
  return periodType.value === 'MONTH' ? selectedMonth.value : selectedQuarter.value
})

// ---------- Data Loading ----------
async function loadData() {
  if (activeRole.value === 'overview') {
    await loadOverviewData()
  } else {
    await Promise.all([loadRankingData(), loadPersonalData()])
  }
}

async function loadPersonalData() {
  try {
    const params = {
      roleKey: activeRole.value,
      periodType: periodType.value,
      year: year.value,
      month: month.value
    }
    if (selectedUserId.value) {
      params.userId = selectedUserId.value
    }
    const res = await getKpiPersonal(params)
    if (res.code === 200 || res.code === 0) {
      personalData.value = res.data?.indicators || []
    }
  } catch (e) {
    console.error('Failed to load personal KPI data', e)
  }
}

async function loadRankingData() {
  try {
    const params = {
      roleKey: activeRole.value,
      periodType: periodType.value,
      year: year.value,
      month: month.value
    }
    const res = await getKpiRanking(params)
    if (res.code === 200 || res.code === 0) {
      rankingList.value = res.data || []
      // Extract unique users for the user dropdown
      const seen = new Set()
      teamUsers.value = (res.data || []).filter(item => {
        if (!item.userId || seen.has(item.userId)) return false
        seen.add(item.userId)
        return true
      }).map(item => ({
        userId: item.userId,
        userName: item.userName
      }))
    }
  } catch (e) {
    console.error('Failed to load ranking data', e)
  }
}

async function loadOverviewData() {
  try {
    const params = {
      periodType: periodType.value,
      year: year.value,
      month: month.value
    }
    const res = await getKpiOverview(params)
    if (res.code === 200 || res.code === 0) {
      overviewData.value = res.data || {}
    }
  } catch (e) {
    console.error('Failed to load overview data', e)
  }
}

// ---------- Handlers ----------
function handleRoleChange() {
  selectedUserId.value = ''
  loadData()
}

function handlePeriodTypeChange() {
  selectedUserId.value = ''
  loadData()
}

function handleDateChange() {
  selectedUserId.value = ''
  loadData()
}

function handleExport() {
  ElMessage.info(t('report.kpi.export') + ' - ' + 'coming soon')
}

// ---------- Init ----------
onMounted(() => {
  if (isAdmin.value) {
    activeRole.value = 'overview'
  } else if (userRole.value) {
    activeRole.value = userRole.value
  }
  loadData()
})
</script>

<style lang="scss" scoped>
.kpi-assessment-page {
  padding: 16px;
}

.role-tabs {
  margin-bottom: 4px;

  :deep(.el-tabs__header) {
    margin-bottom: 0;
  }
}

.filter-section {
  background: var(--bg-card);
  border-radius: var(--radius-lg, 8px);
  border: 1px solid var(--border-light);
  padding: 12px 16px;
  margin-bottom: 16px;
}

.filter-controls {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.detail-ranking-row {
  display: flex;
  gap: 16px;

  .detail-col {
    flex: 6;
    min-width: 0;
  }

  .ranking-col {
    flex: 4;
    min-width: 0;
  }
}

.section-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg, 8px);
  padding: 16px;
  border: 1px solid var(--border-light);
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12px;
}
</style>
