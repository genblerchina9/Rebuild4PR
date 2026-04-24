<template>
  <div class="invoice-request-page page-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="page-title-wrapper">
        <div class="page-title-icon">
          <Icon name="FileText" :size="18" />
        </div>
        <h3 class="page-title">{{ t('merchant.invoice.requestTitle') }}</h3>
      </div>
    </div>

    <!-- 统计卡片区 -->
    <el-row :gutter="16" class="summary-cards">
      <el-col :xs="12" :sm="6">
        <div class="summary-card" @click="handleStatClick('PENDING')">
          <div class="summary-icon pending">
            <Icon name="Clock" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.statusPending') }}</div>
            <div class="summary-value font-din-stat">{{ statistics.pendingCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="summary-card" @click="handleStatClick('PROCESSING')">
          <div class="summary-icon processing">
            <Icon name="Loader" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.statusProcessing') }}</div>
            <div class="summary-value font-din-stat">{{ statistics.processingCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="summary-card" @click="handleStatClick('DONE')">
          <div class="summary-icon done">
            <Icon name="CheckCircle" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.statusDone') }}</div>
            <div class="summary-value font-din-stat">{{ statistics.doneCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="summary-card">
          <div class="summary-icon amount">
            <Icon name="Receipt" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.monthlyTotal') }}</div>
            <div class="summary-value font-din-stat">{{ formatMoney(statistics.monthlyAmount) }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 我的申请列表 -->
    <el-card class="my-requests-card" shadow="never">
      <template #header>
        <div class="card-header">
          <div class="card-title-wrapper">
            <Icon name="List" :size="16" class="card-icon" />
            <span>{{ t('merchant.invoice.myRequests') }}</span>
          </div>
        </div>
      </template>

      <!-- 状态筛选 -->
      <div class="filter-section">
        <el-form :inline="true" size="default">
          <el-form-item :label="t('common.status')">
            <el-select v-model="statusFilter" @change="loadMyRequests" class="status-select">
              <el-option value="ALL" :label="t('common.all')" />
              <el-option value="PENDING" :label="t('merchant.invoice.statusPending')" />
              <el-option value="PROCESSING" :label="t('merchant.invoice.statusProcessing')" />
              <el-option value="DONE" :label="t('merchant.invoice.statusDone')" />
              <el-option value="FAILED" :label="t('merchant.invoice.statusFailed')" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('merchant.invoice.requestTime')">
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              :range-separator="t('common.to')"
              :start-placeholder="t('common.startDate')"
              :end-placeholder="t('common.endDate')"
              value-format="YYYY-MM-DD"
              :shortcuts="dateShortcuts"
              @change="loadMyRequests"
              class="date-range-picker"
            />
          </el-form-item>
        </el-form>
      </div>

      <!-- 工具栏 -->
      <vxe-toolbar ref="toolbarRef" export custom>
        <template #buttons>
          <el-button type="primary" @click="handleCreate">
            <Icon name="Plus" :size="14" />
            {{ t('merchant.invoice.createRequest') }}
          </el-button>
          <el-button @click="loadMyRequests">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.refresh') }}
          </el-button>
        </template>
      </vxe-toolbar>

      <!-- 申请列表表格 -->
      <vxe-table
        ref="tableRef"
        :data="requestList"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
        :auto-resize="true"
        :export-config="{ types: ['csv', 'html'], modes: ['current', 'all'] }"
        v-loading="loading"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="requestNo" :title="t('merchant.invoice.requestNo')" min-width="150" align="center" />
        <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="120" />
        <vxe-column field="createBy" :title="t('merchant.invoice.applicant')" width="100" align="center" />
        <vxe-column field="totalAmount" :title="t('merchant.invoice.totalAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount-cell">{{ formatMoney(row.totalAmount) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="invoiceType" :title="t('merchant.invoice.invoiceType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.invoiceRecord?.invoiceType === '2'" size="small" type="danger">{{ t('merchant.invoice.invoiceTypeSpecial') }}</el-tag>
            <el-tag v-else-if="row.invoiceRecord?.invoiceType === '1'" size="small" type="info">{{ t('merchant.invoice.invoiceTypeOrdinary') }}</el-tag>
            <span v-else class="text-muted">{{ t('merchant.invoice.invoiceTypePending') }}</span>
          </template>
        </vxe-column>
        <vxe-column field="status" :title="t('merchant.invoice.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="createTime" :title="t('merchant.invoice.requestTime')" width="160" align="center" />
        <vxe-column :title="t('common.operation')" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleViewDetail(row)">
              {{ t('merchant.invoice.viewDetail') }}
            </el-button>
          </template>
        </vxe-column>
      </vxe-table>

      <!-- 分页 -->
      <vxe-pager
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
        @page-change="loadMyRequests"
      />
    </el-card>

    <!-- 创建开票申请弹窗 -->
    <CreateRequestDialog
      v-model:visible="showCreateDialog"
      @success="handleRequestSuccess"
    />

    <!-- 申请详情弹窗 -->
    <RequestDetailDialog
      v-model:visible="showDetailDialog"
      :request-id="currentRequestId"
    />
  </div>
</template>

<script setup>
defineOptions({
  name: 'InvoiceRequestPage'
})

import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { invoiceApi } from '@/api/invoice'
import CreateRequestDialog from './components/CreateRequestDialog.vue'
import RequestDetailDialog from './components/RequestDetailDialog.vue'

const { t } = useI18n()

// 统计数据
const statistics = reactive({
  pendingCount: 0,
  processingCount: 0,
  doneCount: 0,
  monthlyAmount: 0
})

// 状态筛选
const statusFilter = ref('ALL')

// 日期筛选（默认当天）
const today = new Date()
const todayStr = today.toISOString().split('T')[0]
const dateRange = ref([todayStr, todayStr])

// 日期快捷选项
const dateShortcuts = [
  {
    text: '今天',
    value: () => {
      const today = new Date()
      const str = today.toISOString().split('T')[0]
      return [str, str]
    }
  },
  {
    text: '昨天',
    value: () => {
      const yesterday = new Date()
      yesterday.setDate(yesterday.getDate() - 1)
      const str = yesterday.toISOString().split('T')[0]
      return [str, str]
    }
  },
  {
    text: '近7天',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 6)
      return [start.toISOString().split('T')[0], end.toISOString().split('T')[0]]
    }
  },
  {
    text: '本月',
    value: () => {
      const start = new Date()
      start.setDate(1)
      const end = new Date()
      return [start.toISOString().split('T')[0], end.toISOString().split('T')[0]]
    }
  },
  {
    text: '全部',
    value: () => {
      return null
    }
  }
]

// 申请列表
const loading = ref(false)
const requestList = ref([])
const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 弹窗状态
const showCreateDialog = ref(false)
const showDetailDialog = ref(false)
const currentRequestId = ref(null)

// 表格高度
const tableHeight = ref(400)
const tableRef = ref()
const toolbarRef = ref()

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 获取状态标签类型
const getStatusType = (status) => {
  const types = {
    PENDING: undefined,
    PROCESSING: 'warning',
    DONE: 'success',
    FAILED: 'danger'
  }
  return types[status] ?? 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const keyMap = {
    PENDING: 'merchant.invoice.statusPending',
    PROCESSING: 'merchant.invoice.statusProcessing',
    DONE: 'merchant.invoice.statusDone',
    FAILED: 'merchant.invoice.statusFailed'
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// 统计卡片点击
const handleStatClick = (status) => {
  statusFilter.value = status
  loadMyRequests()
}

// 创建申请
const handleCreate = () => {
  showCreateDialog.value = true
}

// 申请成功回调
const handleRequestSuccess = () => {
  loadMyRequests()
  loadStatistics()
}

// 加载统计数据
const loadStatistics = async () => {
  try {
    const res = await invoiceApi.getRequestStatistics()
    if (res.code === 200 && res.data) {
      statistics.pendingCount = res.data.pendingCount || 0
      statistics.processingCount = res.data.processingCount || 0
      statistics.doneCount = res.data.doneCount || 0
      statistics.monthlyAmount = res.data.monthlyAmount || 0
    }
  } catch (error) {
    console.error('Load statistics failed:', error)
  }
}

// 加载我的申请列表
const loadMyRequests = async () => {
  loading.value = true
  try {
    const params = {
      status: statusFilter.value,
      page: pagination.page,
      size: pagination.size
    }

    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }

    const res = await invoiceApi.getMyRequests(params)
    if (res.code === 200) {
      requestList.value = res.data?.records || []
      pagination.total = Number(res.data?.total) || 0
    }
  } catch (error) {
    console.error('Load requests failed:', error)
  } finally {
    loading.value = false
  }
}

// 查看详情
const handleViewDetail = (row) => {
  currentRequestId.value = row.id
  showDetailDialog.value = true
}

// 计算表格高度
const calculateTableHeight = () => {
  const headerHeight = 60
  const summaryCardsHeight = 100
  const cardPadding = 48
  const toolbarHeight = 48
  const paginationHeight = 48
  const minHeight = 350

  const availableHeight = window.innerHeight - headerHeight - summaryCardsHeight - cardPadding - toolbarHeight - paginationHeight
  tableHeight.value = Math.max(availableHeight, minHeight)
}

onMounted(() => {
  calculateTableHeight()
  window.addEventListener('resize', calculateTableHeight)
  loadMyRequests()
  loadStatistics()
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
})
</script>

<style lang="scss" scoped>
.invoice-request-page {
  .page-header {
    margin-bottom: var(--space-md, 16px);

    .page-title-wrapper {
      display: flex;
      align-items: center;
      gap: var(--space-sm, 8px);
    }

    .page-title-icon {
      width: 32px;
      height: 32px;
      background: linear-gradient(135deg, var(--primary) 0%, var(--primary-light) 100%);
      border-radius: var(--radius-base, 6px);
      display: flex;
      align-items: center;
      justify-content: center;
      color: white;
    }

    .page-title {
      font-size: var(--font-size-page-title, 18px);
      font-weight: var(--font-weight-semibold, 600);
      color: var(--text-primary);
      margin: 0;
    }
  }

  .summary-cards {
    margin-bottom: var(--space-md, 16px);
  }

  .summary-card {
    background: var(--bg-card);
    border-radius: var(--radius-lg, 8px);
    padding: var(--space-md, 16px);
    display: flex;
    align-items: center;
    gap: var(--space-md, 12px);
    box-shadow: var(--shadow-sm);
    cursor: pointer;
    transition: all var(--transition-base, 0.2s);

    &:hover {
      box-shadow: var(--shadow-base);
      transform: translateY(-2px);
    }

    .summary-icon {
      width: 44px;
      height: 44px;
      border-radius: var(--radius-base, 6px);
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;

      &.pending {
        background: var(--warning-alpha, rgba(212, 132, 10, 0.1));
        color: var(--warning);
      }

      &.processing {
        background: var(--info-alpha, rgba(100, 116, 139, 0.1));
        color: var(--info);
      }

      &.done {
        background: var(--success-alpha, rgba(45, 138, 86, 0.1));
        color: var(--success);
      }

      &.amount {
        background: var(--primary-alpha, rgba(26, 54, 93, 0.1));
        color: var(--primary);
      }
    }

    .summary-content {
      flex: 1;
      min-width: 0;
    }

    .summary-label {
      font-size: var(--font-size-secondary, 13px);
      color: var(--text-secondary);
      margin-bottom: 2px;
    }

    .summary-value {
      font-family: var(--font-family-number);
      font-size: var(--font-size-stat, 28px);
      font-weight: var(--font-weight-bold, 700);
      color: var(--text-primary);
      letter-spacing: -0.02em;
      line-height: 1.2;
    }
  }

  .my-requests-card {
    .card-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }

    .card-title-wrapper {
      display: flex;
      align-items: center;
      gap: var(--space-sm, 8px);
      font-weight: var(--font-weight-semibold, 600);
      color: var(--text-primary);
      font-size: var(--font-size-card-title, 15px);
    }

    .card-icon {
      color: var(--primary);
    }
  }

  .filter-section {
    margin-bottom: var(--space-md, 16px);
    padding: var(--space-sm, 12px) var(--space-md, 16px);
    background: var(--bg-section);
    border-radius: var(--radius-base, 6px);

    .status-select {
      width: 120px;
    }

    .date-range-picker {
      width: 260px;
    }
  }

  .amount-cell {
    font-family: var(--font-family-number);
    font-weight: var(--font-weight-medium, 500);
    color: var(--text-primary);
  }

  .text-muted {
    color: var(--text-placeholder);
  }

  .font-din-stat {
    font-family: var(--font-family-number);
    font-weight: var(--font-weight-bold, 700);
    letter-spacing: -0.02em;
  }
}
</style>
