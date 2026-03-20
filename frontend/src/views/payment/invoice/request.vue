<template>
  <div class="invoice-request-page app-container">
    <!-- 页面标题（带图标） -->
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

    <!-- 创建开票申请区域 -->
    <el-card class="request-card" shadow="never">
      <template #header>
        <div class="card-header">
          <div class="card-title-wrapper">
            <Icon name="PlusCircle" :size="16" class="card-icon" />
            <span>{{ t('merchant.invoice.createRequest') }}</span>
          </div>
        </div>
      </template>

      <!-- 账单选择区域（独立区块，与下方表格对齐） -->
      <div class="bill-selection-section">
        <div class="section-label">
          <span class="label-text">{{ t('merchant.invoice.selectBills') }}</span>
          <span class="required-mark">*</span>
        </div>
        <div class="bill-selection-wrapper">
          <!-- 未选择时显示虚线框 -->
          <div
            v-if="selectedBills.length === 0"
            class="bill-selection-empty"
            @click="showBillSelector = true"
          >
            <div class="empty-icon">
              <Icon name="FilePlus" :size="24" />
            </div>
            <div class="empty-text">{{ t('merchant.invoice.selectBillsPlaceholder') || '点击选择需要开票的账单' }}</div>
            <el-button type="primary" size="small">
              <Icon name="Search" :size="14" />
              {{ t('merchant.invoice.selectBills') }}
            </el-button>
          </div>

          <!-- 已选择时显示账单信息 -->
          <div v-else class="bill-selection-filled">
            <div class="selection-header">
              <div class="selection-info">
                <el-tag type="success" size="small">
                  <Icon name="Check" :size="12" />
                  {{ t('merchant.invoice.selected') }}: {{ requestForm.billIds.length }} {{ t('merchant.invoice.billsUnit') || '笔' }}
                </el-tag>
              </div>
              <el-button type="primary" size="small" @click="showBillSelector = true">
                <Icon name="Plus" :size="14" />
                {{ t('merchant.invoice.addMore') || '添加更多' }}
              </el-button>
            </div>

            <!-- 已选账单表格 -->
            <div class="selected-bills-table">
              <vxe-table
                :data="selectedBills"
                border
                stripe
                show-overflow="tooltip"
                max-height="240"
                size="small"
              >
                <vxe-column field="billNo" :title="t('merchant.billing.billNo')" min-width="140" />
                <vxe-column field="contractNo" :title="t('merchant.billing.contractNo')" min-width="120" />
                <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="100">
                  <template #default="{ row }">
                    {{ row.merchantName || '-' }}
                  </template>
                </vxe-column>
                <vxe-column field="brandName" :title="t('merchant.billing.brandName')" min-width="80">
                  <template #default="{ row }">
                    {{ row.brandName || '-' }}
                  </template>
                </vxe-column>
                <vxe-column field="periodNum" :title="t('merchant.billing.periodNum')" width="60" align="center" />
                <vxe-column field="status" :title="t('merchant.billing.billStatus')" width="90" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.status === 'PAID'" size="small" type="success">{{ t('merchant.billing.statusPaid') }}</el-tag>
                    <el-tag v-else-if="row.status === 'PARTIAL'" size="small" type="warning">{{ t('merchant.billing.statusPartial') }}</el-tag>
                    <el-tag v-else-if="row.status === 'MERCHANT_CONFIRMED'" size="small" type="primary">{{ t('merchant.billing.statusMerchantConfirmed') }}</el-tag>
                    <el-tag v-else-if="row.status === 'CONFIRMED'" size="small">{{ t('merchant.billing.statusConfirmed') }}</el-tag>
                    <el-tag v-else size="small" type="info">{{ row.status }}</el-tag>
                  </template>
                </vxe-column>
                <vxe-column field="invoiceStatus" :title="t('merchant.invoice.invoiceStatus')" width="90" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="!row.invoiceStatus || row.invoiceStatus === 'NONE'" size="small" type="success">{{ t('merchant.invoice.invoiceStatusNone') }}</el-tag>
                    <el-tag v-else-if="row.invoiceStatus === 'APPLIED'" size="small" type="warning">{{ t('merchant.invoice.invoiceStatusApplied') }}</el-tag>
                    <el-tag v-else-if="row.invoiceStatus === 'INVOICING'" size="small" type="primary">{{ t('merchant.invoice.invoiceStatusInvoicing') }}</el-tag>
                    <el-tag v-else-if="row.invoiceStatus === 'INVOICED'" size="small">{{ t('merchant.invoice.invoiceStatusInvoiced') }}</el-tag>
                    <el-tag v-else-if="row.invoiceStatus === 'FAILED'" size="small" type="danger">{{ t('merchant.invoice.invoiceStatusFailed') }}</el-tag>
                    <el-tag v-else-if="row.invoiceStatus === 'RED_FLUSHED'" size="small" type="info">{{ t('merchant.invoice.invoiceStatusRedFlushed') }}</el-tag>
                    <el-tag v-else size="small" type="info">{{ row.invoiceStatus }}</el-tag>
                  </template>
                </vxe-column>
                <vxe-column :title="t('merchant.billing.planAmount')" width="100" align="right">
                  <template #default="{ row }">
                    <span class="amount-cell">{{ formatMoney(row.planAmount) }}</span>
                  </template>
                </vxe-column>
                <vxe-column :title="t('merchant.billing.paidAmount')" width="100" align="right">
                  <template #default="{ row }">
                    <span class="amount-cell text-success">{{ formatMoney(row.paidAmount) }}</span>
                  </template>
                </vxe-column>
                <vxe-column :title="t('common.operation')" width="60" align="center">
                  <template #default="{ row }">
                    <el-button link type="danger" size="small" @click="removeBill(row.id)">
                      <Icon name="X" :size="14" />
                    </el-button>
                  </template>
                </vxe-column>
              </vxe-table>
            </div>

            <!-- 金额汇总（渐变背景+大号DIN字体） -->
            <div class="total-summary">
              <span class="summary-label">{{ t('merchant.invoice.totalAmount') }}</span>
              <span class="summary-currency">¥</span>
              <span class="summary-amount">{{ formatMoney(totalAmount) }}</span>
            </div>
          </div>
        </div>
      </div>

      <el-divider />

      <!-- 表单区域（两列布局） -->
      <div class="form-section-grid">
        <!-- 左列：开票信息选择 -->
        <div class="form-column">
          <div class="form-label-wrapper">
            <span class="form-label">{{ t('merchant.invoice.selectInvoiceInfo') }}</span>
            <span class="required-mark">*</span>
          </div>
          <el-select
            v-model="requestForm.invoiceInfoId"
            :placeholder="t('merchant.invoice.selectInvoiceInfoPlaceholder')"
            @change="handleInvoiceInfoChange"
            class="form-select-full"
            :disabled="!selectedBills.length"
          >
            <el-option
              v-for="info in invoiceInfoList"
              :key="info.id"
              :value="info.id"
              :label="info.titleName"
            >
              <div class="invoice-option">
                <span class="title-name">{{ info.titleName }}</span>
                <el-tag v-if="info.isDefault === 1" type="success" size="small">
                  {{ t('common.default') }}
                </el-tag>
                <span class="tax-no">{{ info.taxNo }}</span>
              </div>
            </el-option>
          </el-select>
          <el-button
            v-if="selectedBills.length > 0 && currentMerchantId"
            link
            type="primary"
            class="manage-btn"
            @click="handleManageInvoiceInfo"
          >
            {{ t('merchant.invoice.manageInvoiceInfo') }}
          </el-button>
        </div>

        <!-- 右列：收件邮箱 -->
        <div class="form-column">
          <div class="form-label-wrapper">
            <span class="form-label">{{ t('merchant.invoice.buyerEmail') }}</span>
            <span class="required-mark">*</span>
          </div>
          <el-input
            v-model="requestForm.buyerEmail"
            :placeholder="t('merchant.invoice.buyerEmailPlaceholder')"
            class="form-input-full"
          />
        </div>
      </div>

      <!-- 开票信息详情卡片（灰色背景） -->
      <div class="invoice-info-card" v-if="selectedInvoiceInfo">
        <div class="info-card-grid">
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.titleType') }}</span>
            <span class="info-value">
              <el-tag :type="selectedInvoiceInfo.titleType === 1 ? 'primary' : 'success'" size="small">
                {{ selectedInvoiceInfo.titleType === 1 ? t('merchant.invoice.titleTypeCompany') : t('merchant.invoice.titleTypePersonal') }}
              </el-tag>
            </span>
          </div>
          <div class="info-card-item">
            <span class="info-label">发票类型</span>
            <span class="info-value">
              <el-tag type="danger" size="small">专票</el-tag>
            </span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.titleName') }}</span>
            <span class="info-value">{{ selectedInvoiceInfo.titleName || '-' }}</span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.taxNo') }}</span>
            <span class="info-value font-mono">{{ selectedInvoiceInfo.taxNo || '-' }}</span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.bankName') }}</span>
            <span class="info-value">{{ selectedInvoiceInfo.bankName || '-' }}</span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.bankAccount') }}</span>
            <span class="info-value font-mono">{{ selectedInvoiceInfo.bankAccount || '-' }}</span>
          </div>
          <div class="info-card-item full-width">
            <span class="info-label">{{ t('merchant.invoice.address') }}</span>
            <span class="info-value">{{ selectedInvoiceInfo.address || '-' }}</span>
          </div>
        </div>
      </div>

      <el-divider />

      <!-- 备注 -->
      <div class="remark-section">
        <div class="form-label-wrapper">
          <span class="form-label">{{ t('merchant.invoice.remark') }}</span>
        </div>
        <el-input
          v-model="requestForm.remark"
          type="textarea"
          :rows="2"
          :placeholder="t('merchant.invoice.remarkPlaceholder')"
          class="remark-input"
        />
      </div>

      <!-- 提交按钮 -->
      <div class="form-actions-row">
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          <Icon name="Send" :size="14" />
          {{ t('common.confirm') }}
        </el-button>
        <el-button @click="handleReset">
          <Icon name="RotateCcw" :size="14" />
          {{ t('common.reset') }}
        </el-button>
      </div>
    </el-card>

    <!-- 我的申请列表 -->
    <el-card class="my-requests-card" :class="{ 'is-fullscreen': isFullscreen }" shadow="never">
      <template #header>
        <div class="card-header">
          <div class="card-title-wrapper">
            <Icon name="List" :size="16" class="card-icon" />
            <span>{{ t('merchant.invoice.myRequests') }}</span>
          </div>
          <el-button v-if="isFullscreen" link @click="toggleFullscreen">
            <Icon name="Minimize" :size="14" />
          </el-button>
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
          <el-button @click="loadMyRequests">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.refresh') }}
          </el-button>
        </template>
        <template #tools>
          <el-button circle :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleFullscreen">
            <Icon v-if="isFullscreen" name="Minimize" :size="14" />
            <Icon v-else name="Maximize" :size="14" />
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
            <!-- 从关联的发票记录中获取发票类型：后端定义 2=专票, 1=普票 -->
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

    <!-- 账单选择弹窗 -->
    <BillSelectorDialog
      v-model:visible="showBillSelector"
      :selected-ids="requestForm.billIds"
      @confirm="handleBillsSelected"
    />

    <!-- 开票信息管理弹窗 -->
    <el-dialog
      v-model="showInvoiceInfoDialog"
      :title="t('merchant.invoice.manageInvoiceInfo')"
      width="700px"
      :close-on-click-modal="false"
    >
      <el-table :data="invoiceInfoList" border style="width: 100%">
        <el-table-column :label="t('merchant.invoice.titleName')" prop="titleName" min-width="150" />
        <el-table-column :label="t('merchant.invoice.titleType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.titleType === 1 ? 'primary' : 'success'" size="small">
              {{ row.titleType === 1 ? t('merchant.invoice.titleTypeCompany') : t('merchant.invoice.titleTypePersonal') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.invoice.taxNo')" prop="taxNo" min-width="150" />
        <el-table-column :label="t('common.operation')" width="120" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.isDefault !== 1"
              link
              type="primary"
              size="small"
              @click="handleSetDefaultInvoiceInfo(row)"
            >
              {{ t('common.setAsDefault') }}
            </el-button>
            <el-tag v-else type="success" size="small">{{ t('common.default') }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showInvoiceInfoDialog = false">{{ t('common.close') }}</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 申请详情弹窗 -->
    <RequestDetailDialog
      v-model:visible="showDetailDialog"
      :request-id="currentRequestId"
    />
  </div>
</template>

<script setup>
// 定义组件名，用于 keep-alive 缓存匹配
defineOptions({
  name: 'InvoiceRequestPage'
})

import { ref, reactive, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { invoiceApi } from '@/api/invoice'
import { useInvoiceRequestStore } from '@/stores/invoice-request'
import BillSelectorDialog from './components/BillSelectorDialog.vue'
import RequestDetailDialog from './components/RequestDetailDialog.vue'

const { t } = useI18n()

// 使用 store
const store = useInvoiceRequestStore()

// 统计数据
const statistics = reactive({
  pendingCount: 0,
  processingCount: 0,
  doneCount: 0,
  monthlyAmount: 0
})

// 表单数据
const requestForm = reactive({
  billIds: [],
  invoiceInfoId: null,
  deliverType: '2',
  buyerEmail: '',
  remark: ''
})

// 初始化：清除旧的持久化数据，确保页面刷新后数据清空
onMounted(() => {
  // 清除可能存在的旧 sessionStorage 数据
  sessionStorage.removeItem('invoice-request-state')
  // 重置 store 状态
  store.reset()
})

// 监听 requestForm 变化，同步到 store
watch(
  () => ({
    deliverType: requestForm.deliverType,
    buyerEmail: requestForm.buyerEmail,
    remark: requestForm.remark
  }),
  (newVals) => {
    store.setDeliverType(newVals.deliverType)
    if (requestForm.buyerEmail !== newVals.buyerEmail) {
      store.setBuyerEmail(newVals.buyerEmail)
    }
    store.setRemark(newVals.remark)
  },
  { deep: true }
)

// 监听 store 的 billIds 和 invoiceInfoId 变化
watch(
  () => [store.billIds, store.invoiceInfoId],
  ([newBillIds, newInvoiceInfoId]) => {
    requestForm.billIds = [...newBillIds]
    requestForm.invoiceInfoId = newInvoiceInfoId
  }
)

// 商户开票信息列表
const invoiceInfoList = ref([])
const loadingBills = ref(false)

// 使用 store 状态
const selectedBills = computed(() => store.selectedBills)
const selectedInvoiceInfo = computed(() => store.selectedInvoiceInfo)
const currentMerchantId = computed(() => store.currentMerchantId)
const totalAmount = computed(() => store.totalAmount)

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

// 提交状态
const submitting = ref(false)

// 弹窗状态
const showBillSelector = ref(false)
const showDetailDialog = ref(false)
const currentRequestId = ref(null)

// 表格高度
const tableHeight = ref(400)
const isFullscreen = ref(false)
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

// 移除账单
const removeBill = (billId) => {
  store.removeBill(billId)
  if (!store.hasSelectedBills) {
    invoiceInfoList.value = []
  }
}

// 账单选择确认
const handleBillsSelected = async (bills) => {
  store.setSelectedBills(bills)
  requestForm.billIds = bills.map(b => b.id)

  if (bills.length > 0) {
    const firstBill = bills[0]
    store.setCurrentMerchantId(firstBill.contractId)
    await loadInvoiceInfoList(firstBill.contractId)
  }
}

// 加载商户开票信息列表
const loadInvoiceInfoList = async (contractId) => {
  if (!contractId) return
  try {
    loadingBills.value = true
    const res = await invoiceApi.getInvoiceInfoListByContract(contractId)
    if (res.code === 200 && res.data) {
      invoiceInfoList.value = res.data
      if (!store.invoiceInfoId) {
        // 优先选择默认开票信息
        const defaultInfo = res.data.find(info => info.isDefault === 1) || res.data[0]
        if (defaultInfo) {
          store.setInvoiceInfo(defaultInfo)
          requestForm.invoiceInfoId = defaultInfo.id
          // 自动填充邮箱
          if (defaultInfo.email) {
            requestForm.buyerEmail = defaultInfo.email
          }
        }
      }
    } else {
      invoiceInfoList.value = []
    }
  } catch (error) {
    console.error('Load invoice info list failed:', error)
    invoiceInfoList.value = []
  } finally {
    loadingBills.value = false
  }
}

// 开票信息选择变更
const handleInvoiceInfoChange = (infoId) => {
  const info = invoiceInfoList.value.find(i => i.id === infoId)
  store.setInvoiceInfo(info)
  requestForm.invoiceInfoId = infoId
  // 自动填充邮箱
  if (info && info.email) {
    requestForm.buyerEmail = info.email
  }
}

// 管理开票信息对话框
const showInvoiceInfoDialog = ref(false)

const handleManageInvoiceInfo = () => {
  showInvoiceInfoDialog.value = true
}

// 设置默认开票信息
const handleSetDefaultInvoiceInfo = async (row) => {
  try {
    const res = await invoiceApi.setDefaultInvoiceInfo({
      merchantId: store.currentMerchantId,
      infoId: row.id
    })
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.setDefaultSuccess'))
      await loadInvoiceInfoList(store.currentMerchantId)
      if (store.invoiceInfoId === row.id) {
        store.setInvoiceInfo({ ...row, isDefault: 1 })
      }
    } else {
      ElMessage.error(res.message || t('merchant.invoice.setDefaultFailed'))
    }
  } catch (error) {
    console.error('Set default invoice info failed:', error)
    ElMessage.error(t('merchant.invoice.setDefaultFailed'))
  }
}

// 提交申请
const handleSubmit = async () => {
  // 手动验证
  if (!store.billIds || store.billIds.length === 0) {
    ElMessage.warning(t('merchant.invoice.selectAtLeastOne'))
    return
  }
  if (!store.invoiceInfoId) {
    ElMessage.warning(t('merchant.invoice.selectInvoiceInfoRequired'))
    return
  }
  if (!requestForm.buyerEmail) {
    ElMessage.warning(t('merchant.invoice.emailRequired'))
    return
  }
  // 验证邮箱格式
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(requestForm.buyerEmail)) {
    ElMessage.warning(t('merchant.invoice.invalidEmail'))
    return
  }

  try {
    submitting.value = true
    const data = {
      billIds: store.billIds,
      invoiceInfoId: store.invoiceInfoId,
      deliverType: store.deliverType,
      remark: store.remark
    }

    if (store.deliverType === '2') {
      data.buyerEmail = requestForm.buyerEmail
    }

    const res = await invoiceApi.createRequest(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.requestSuccess'))
      store.reset()
      invoiceInfoList.value = []
      loadMyRequests()
      loadStatistics()
    } else {
      ElMessage.error(res.message || t('merchant.invoice.requestFailed'))
    }
  } catch (error) {
    console.error('Submit request failed:', error)
  } finally {
    submitting.value = false
  }
}

// 重置表单
const handleReset = () => {
  requestForm.billIds = []
  requestForm.invoiceInfoId = null
  requestForm.deliverType = '2'
  requestForm.buyerEmail = ''
  requestForm.remark = ''
  store.reset()
  invoiceInfoList.value = []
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

    // 添加日期筛选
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
  const requestCardHeight = selectedBills.value.length > 0 ? 420 : 200
  const cardPadding = 48
  const toolbarHeight = 48
  const paginationHeight = 48
  const minHeight = 300

  const availableHeight = window.innerHeight - headerHeight - summaryCardsHeight - requestCardHeight - cardPadding - toolbarHeight - paginationHeight
  tableHeight.value = Math.max(availableHeight, minHeight)
}

// 全屏切换
const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  calculateTableHeight()
}

// 窗口大小变化
const handleResize = () => {
  calculateTableHeight()
}

onMounted(() => {
  calculateTableHeight()
  window.addEventListener('resize', handleResize)
  loadMyRequests()
  loadStatistics()
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
})
</script>

<style lang="scss" scoped>
.invoice-request-page {
  // ============================================
  // 页面标题
  // ============================================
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

  // ============================================
  // 统计卡片
  // ============================================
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

  // ============================================
  // 卡片通用样式
  // ============================================
  .request-card,
  .my-requests-card {
    margin-bottom: var(--space-md, 16px);

    &.is-fullscreen {
      position: fixed !important;
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      z-index: 2000;
      margin: 0;
      border-radius: 0;
      overflow: auto;

      :deep(.el-card__body) {
        height: calc(100vh - 60px);
        overflow: auto;
      }
    }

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

  // ============================================
  // 账单选择区域（独立区块）
  // ============================================
  .bill-selection-section {
    margin-bottom: var(--space-md, 16px);

    .section-label {
      display: flex;
      align-items: center;
      gap: var(--space-xs, 4px);
      margin-bottom: var(--space-sm, 12px);
      font-size: var(--font-size-base, 14px);
      font-weight: var(--font-weight-medium, 500);
      color: var(--text-primary);

      .required-mark {
        color: var(--danger, #f56c6c);
      }
    }
  }

  .bill-selection-wrapper {
    width: 100%;
  }

  .bill-selection-empty {
    border: 2px dashed var(--border-base);
    border-radius: var(--radius-lg, 8px);
    padding: var(--space-xl, 32px) var(--space-lg, 24px);
    text-align: center;
    background: var(--bg-page);
    cursor: pointer;
    transition: all var(--transition-base, 0.2s);

    &:hover {
      border-color: var(--primary);
      background: var(--primary-lightest, rgba(26, 54, 93, 0.04));

      .empty-icon {
        background: var(--primary-alpha);
        color: var(--primary);
      }
    }

    .empty-icon {
      width: 56px;
      height: 56px;
      background: var(--bg-section);
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      margin: 0 auto var(--space-md, 12px);
      color: var(--text-secondary);
      transition: all var(--transition-base, 0.2s);
    }

    .empty-text {
      font-size: var(--font-size-base, 14px);
      color: var(--text-secondary);
      margin-bottom: var(--space-md, 12px);
    }
  }

  .bill-selection-filled {
    border: 1px solid var(--border-base);
    border-radius: var(--radius-lg, 8px);
    overflow: hidden;

    .selection-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: var(--space-sm, 12px) var(--space-md, 16px);
      background: var(--bg-section);
      border-bottom: 1px solid var(--border-light);
    }

    .selection-info {
      display: flex;
      align-items: center;
      gap: var(--space-sm, 8px);
    }
  }

  .selected-bills-table {
    :deep(.vxe-table) {
      .amount-cell {
        font-family: var(--font-family-number);
        font-weight: var(--font-weight-medium, 500);
        color: var(--text-primary);

        &.text-success {
          color: var(--success);
        }
      }
    }
  }

  // ============================================
  // 金额汇总（渐变背景）
  // ============================================
  .total-summary {
    display: flex;
    align-items: baseline;
    justify-content: flex-end;
    gap: var(--space-sm, 8px);
    padding: var(--space-md, 16px);
    background: linear-gradient(135deg, var(--primary-alpha, rgba(26, 54, 93, 0.08)) 0%, var(--accent-alpha, rgba(196, 154, 108, 0.08)) 100%);
    border-top: 1px solid var(--border-light);

    .summary-label {
      font-size: var(--font-size-secondary, 13px);
      color: var(--text-secondary);
    }

    .summary-currency {
      font-size: var(--font-size-base, 14px);
      font-weight: var(--font-weight-medium, 500);
      color: var(--primary);
    }

    .summary-amount {
      font-family: var(--font-family-number);
      font-size: 24px;
      font-weight: var(--font-weight-bold, 700);
      color: var(--primary);
      letter-spacing: -0.02em;
    }
  }

  // ============================================
  // 表单区域（两列布局）
  // ============================================
  .form-section-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: var(--space-lg, 24px);
    margin-bottom: var(--space-md, 16px);

    @media (max-width: 900px) {
      grid-template-columns: 1fr;
    }
  }

  .form-column {
    display: flex;
    flex-direction: column;
    gap: var(--space-sm, 8px);
  }

  .form-label-wrapper {
    display: flex;
    align-items: center;
    gap: var(--space-xs, 4px);
  }

  .form-label {
    font-size: var(--font-size-base, 14px);
    font-weight: var(--font-weight-medium, 500);
    color: var(--text-primary);
  }

  .form-select-full,
  .form-input-full {
    width: 100%;
  }

  .manage-btn {
    align-self: flex-start;
    margin-top: var(--space-xs, 4px);
  }

  // ============================================
  // 开票信息详情卡片（灰色背景，匹配原型）
  // ============================================
  .invoice-info-card {
    background: var(--bg-page, #f7f8fa);
    border-radius: var(--radius-base, 6px);
    padding: var(--space-md, 16px);
    margin-top: var(--space-md, 16px);

    .info-card-grid {
      display: grid;
      grid-template-columns: repeat(2, 1fr);
      gap: var(--space-sm, 12px);
    }

    .info-card-item {
      display: flex;
      align-items: baseline;
      gap: var(--space-sm, 8px);

      &.full-width {
        grid-column: 1 / -1;
      }

      .info-label {
        flex-shrink: 0;
        min-width: 70px;
        font-size: var(--font-size-secondary, 13px);
        color: var(--text-secondary);
      }

      .info-value {
        font-size: var(--font-size-base, 14px);
        color: var(--text-primary);
        word-break: break-all;

        &.font-mono {
          font-family: var(--font-family-number);
        }
      }
    }
  }

  // ============================================
  // 备注区域
  // ============================================
  .remark-section {
    margin-bottom: var(--space-lg, 24px);
  }

  .remark-input {
    width: 100%;
    max-width: 100%;
  }

  // ============================================
  // 提交按钮行
  // ============================================
  .form-actions-row {
    display: flex;
    gap: var(--space-md, 12px);
    padding-top: var(--space-lg, 20px);
    border-top: 1px solid var(--border-light);
  }

  // ============================================
  // 开票信息选择下拉选项
  // ============================================
  .invoice-option {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;
    gap: var(--space-sm, 8px);

    .title-name {
      font-weight: var(--font-weight-medium, 500);
      color: var(--text-primary);
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .tax-no {
      color: var(--text-secondary);
      font-size: var(--font-size-small, 12px);
      font-family: var(--font-family-number);
    }
  }

  // ============================================
  // 筛选区域
  // ============================================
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

  // ============================================
  // 表格金额样式
  // ============================================
  .amount-cell {
    font-family: var(--font-family-number);
    font-weight: var(--font-weight-medium, 500);
    color: var(--text-primary);
  }

  // ============================================
  // 辅助类
  // ============================================
  .text-muted {
    color: var(--text-placeholder);
  }

  // DIN 字体统计类
  .font-din-stat {
    font-family: var(--font-family-number);
    font-weight: var(--font-weight-bold, 700);
    letter-spacing: -0.02em;
  }
}
</style>
