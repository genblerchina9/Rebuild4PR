<template>
  <div class="contract-expiry-page">
    <!-- 预警统计卡片 -->
    <el-row :gutter="16" class="alert-cards">
      <el-col :span="6">
        <div class="alert-card">
          <div class="alert-icon danger">
            <Icon name="AlertCircle" :size="22" />
          </div>
          <div class="alert-content">
            <div class="alert-label">{{ t('report.contractExpiry.within30Days') }}</div>
            <div class="alert-value danger">{{ alertSummary.within30 }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="alert-card">
          <div class="alert-icon warning">
            <Icon name="AlertTriangle" :size="22" />
          </div>
          <div class="alert-content">
            <div class="alert-label">{{ t('report.contractExpiry.within90Days') }}</div>
            <div class="alert-value warning">{{ alertSummary.within90 }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="alert-card">
          <div class="alert-icon caution">
            <Icon name="Clock" :size="22" />
          </div>
          <div class="alert-content">
            <div class="alert-label">{{ t('report.contractExpiry.within180Days') }}</div>
            <div class="alert-value caution">{{ alertSummary.within180 }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="alert-card">
          <div class="alert-icon info">
            <Icon name="Info" :size="22" />
          </div>
          <div class="alert-content">
            <div class="alert-label">{{ t('report.contractExpiry.within1Year') }}</div>
            <div class="alert-value info">{{ alertSummary.within365 }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      show-biz-type
      @search="handleSearch"
      @export="handleExport"
    >
      <template #extra>
        <el-form-item :label="t('report.contractExpiry.expiryRange')">
          <el-select v-model="expiryDays" :placeholder="t('common.selectPlaceholder')" clearable style="width: 160px" :teleported="false">
            <el-option v-for="item in expiryRangeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </template>
    </ReportFilter>

    <!-- 工具栏 -->
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #tools>
        <el-button circle :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleFullscreen">
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>

    <!-- 数据表格 -->
    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="tableData"
        :export-config="exportConfig"
        :print-config="{}"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="contractNo" :title="t('report.contractExpiry.contractNo')" min-width="150" align="center">
          <template #default="{ row }">
            <span class="contract-no">{{ row.contractNo }}</span>
          </template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.contractExpiry.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.contractExpiry.brandName')" min-width="100" />
        <vxe-column field="assetName" :title="t('report.contractExpiry.shopName')" min-width="100" />
        <vxe-column field="floorName" :title="t('report.contractExpiry.floorName')" width="90" align="center" />
        <vxe-column field="businessTypeName" :title="t('report.contractExpiry.businessType')" width="90" align="center">
          <template #default="{ row }">
            <span>{{ row.businessTypeName || '-' }}</span>
          </template>
        </vxe-column>
        <vxe-column field="leaseArea" :title="t('report.contractExpiry.leaseArea')" width="100" align="right">
          <template #default="{ row }">
            <span>{{ row.leaseArea != null ? row.leaseArea.toFixed(2) : '-' }}</span>
          </template>
        </vxe-column>
        <vxe-column field="monthlyRent" :title="t('report.contractExpiry.monthlyRent')" width="110" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.monthlyRent) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="contractStart" :title="t('report.contractExpiry.contractStart')" width="110" align="center" />
        <vxe-column field="contractEnd" :title="t('report.contractExpiry.contractEnd')" width="110" align="center" />
        <vxe-column field="remainingDays" :title="t('report.contractExpiry.remainingDays')" width="110" align="center">
          <template #default="{ row }">
            <span class="remaining-days-cell" :class="getRemainingDaysClass(row.remainingDays)">
              {{ row.remainingDays != null ? row.remainingDays + t('report.contractExpiry.dayUnit') : '-' }}
            </span>
          </template>
        </vxe-column>
        <vxe-column field="contractStatus" :title="t('report.contractExpiry.contractStatus')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getContractStatusType(row.contractStatus)" size="small">
              {{ getContractStatusLabel(row.contractStatus) }}
            </el-tag>
          </template>
        </vxe-column>
      </vxe-table>
    </div>

    <!-- 分页 -->
    <vxe-pager
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getContractExpiry } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()

// ---------- State ----------
const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const tableData = ref([])
const total = ref(0)
const expiryDays = ref(null)

// 预警统计
const alertSummary = ref({
  within30: 0,
  within90: 0,
  within180: 0,
  within365: 0
})

// 查询参数
const queryParams = reactive({
  page: 1,
  size: 20
})

// ---------- Options (computed for i18n reactivity) ----------
const expiryRangeOptions = computed(() => [
  { label: t('report.contractExpiry.days30'), value: 30 },
  { label: t('report.contractExpiry.days90'), value: 90 },
  { label: t('report.contractExpiry.days180'), value: 180 },
  { label: t('report.contractExpiry.days365'), value: 365 }
])

// 导出配置
const exportConfig = {
  types: ['csv', 'html'],
  modes: ['current', 'all']
}

// ---------- Helpers ----------
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const getRemainingDaysClass = (days) => {
  if (days == null) return ''
  if (days < 30) return 'remaining-danger'
  if (days < 90) return 'remaining-warning'
  if (days < 180) return 'remaining-caution'
  return 'remaining-info'
}

const getContractStatusType = (status) => {
  const map = {
    ACTIVE: 'success',
    PENDING: 'warning',
    EXPIRED: 'danger',
    TERMINATED: 'info'
  }
  return map[status] || 'info'
}

const getContractStatusLabel = (status) => {
  const keyMap = {
    ACTIVE: 'common.active',
    PENDING: 'common.pending',
    EXPIRED: 'common.expired',
    TERMINATED: 'common.terminated'
  }
  return keyMap[status] ? t(keyMap[status]) : status || '-'
}

// ---------- Data Loading ----------
const loadData = async (params = {}) => {
  loading.value = true
  try {
    const requestParams = {
      withinDays: expiryDays.value || undefined,
      buildingId: params.buildingId || undefined,
      businessType: params.businessType || undefined
    }

    const res = await getContractExpiry(requestParams)
    if (res.code === 200) {
      const d = res.data || {}
      tableData.value = d.list || []
      total.value = tableData.value.length

      // Update alert summary from buckets
      const b = d.buckets && d.buckets[0] ? d.buckets[0] : {}
      alertSummary.value = {
        within30: Number(b.within30) || 0,
        within90: Number(b.within90) || 0,
        within180: Number(b.within180) || 0,
        within365: Number(b.within365) || 0
      }
    }
  } catch (error) {
    console.error('Load contract expiry data failed:', error)
  } finally {
    loading.value = false
  }
}

// ---------- Actions ----------
const handleSearch = (params) => {
  queryParams.page = 1
  loadData(params)
}

const handleExport = () => {
  if (!tableData.value || tableData.value.length === 0) {
    ElMessage.warning(t('common.noData') || '暂无数据可导出')
    return
  }

  const columns = [
    { key: 'contractNo', title: t('report.contractExpiry.contractNo') },
    { key: 'merchantName', title: t('report.contractExpiry.merchantName') },
    { key: 'brandName', title: t('report.contractExpiry.brandName') },
    { key: 'assetName', title: t('report.contractExpiry.shopName') },
    { key: 'businessTypeName', title: t('report.contractExpiry.businessType') },
    { key: 'contractStart', title: t('report.contractExpiry.contractStart') },
    { key: 'contractEnd', title: t('report.contractExpiry.contractEnd') },
    { key: 'remainingDays', title: t('report.contractExpiry.remainingDays') }
  ]

  const exportData = tableData.value.map(row => ({
    ...row,
    remainingDays: row.remainingDays != null ? row.remainingDays + t('report.contractExpiry.dayUnit') : '-'
  }))

  exportToExcel(exportData, columns, t('report.contractExpiry.title'))
}

const handlePageChange = () => {
  const params = filterRef.value ? filterRef.value.getParams() : {}
  loadData(params)
}

const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500
}

// ---------- Lifecycle ----------
onMounted(() => {
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
  loadData()
})
</script>

<style lang="scss" scoped>
.contract-expiry-page {
  padding: 16px;
  background: var(--bg-section);

  // ========== 预警统计卡片 ==========
  .alert-cards {
    margin-bottom: 16px;

    .alert-card {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 18px 16px;
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;
      transition: box-shadow 0.2s;

      &:hover {
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
      }

      .alert-icon {
        width: 48px;
        height: 48px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        &.danger {
          background: var(--bg-danger-light);
          color: var(--danger);
        }
        &.warning {
          background: var(--bg-warning-light);
          color: var(--warning);
        }
        &.caution {
          background: var(--bg-warning-light);
          color: var(--warning);
        }
        &.info {
          background: var(--bg-info-light);
          color: var(--primary);
        }
      }

      .alert-content {
        flex: 1;
        min-width: 0;

        .alert-label {
          font-size: 13px;
          color: var(--text-secondary);
          margin-bottom: 6px;
        }

        .alert-value {
          font-size: 32px;
          font-weight: 700;
          line-height: 1;

          &.danger {
            color: var(--danger);
          }
          &.warning {
            color: var(--warning);
          }
          &.caution {
            color: var(--warning);
          }
          &.info {
            color: var(--primary);
          }
        }
      }
    }
  }

  // ========== 表格容器 ==========
  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .contract-no {
      font-family: monospace;
      font-size: 12px;
    }

    .amount {
      font-weight: 500;
    }

    .remaining-days-cell {
      display: inline-block;
      padding: 2px 10px;
      border-radius: 4px;
      font-weight: 600;
      font-size: 13px;

      &.remaining-danger {
        background: var(--bg-danger-light);
        color: var(--danger);
      }
      &.remaining-warning {
        background: var(--bg-warning-light);
        color: var(--warning);
      }
      &.remaining-caution {
        background: var(--bg-warning-light);
        color: var(--warning);
      }
      &.remaining-info {
        background: var(--bg-info-light);
        color: var(--primary);
      }
    }
  }
}
</style>
