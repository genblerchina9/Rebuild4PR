<template>
  <div class="invoice-request-page app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.invoice.requestTitle') }}</h3>
    </div>

    <!-- 创建开票申请区域 -->
    <el-card class="request-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ t('merchant.invoice.createRequest') }}</span>
        </div>
      </template>

      <el-form :model="requestForm" :rules="requestRules" ref="requestFormRef" label-width="100px">
        <!-- 账单选择 -->
        <el-form-item :label="t('merchant.invoice.selectBills')" prop="billIds" required>
          <div class="bill-selection-area">
            <el-button @click="showBillSelector = true" :disabled="loadingBills">
              <Icon name="Search" :size="14" />
              {{ t('merchant.invoice.selectBills') }}
            </el-button>
            <span class="selected-count" v-if="requestForm.billIds.length > 0">
              {{ t('merchant.invoice.selected') }}: {{ requestForm.billIds.length }}
            </span>
          </div>
        </el-form-item>

        <!-- 已选账单列表 -->
        <el-table v-if="selectedBills.length > 0" :data="selectedBills" border max-height="200" style="width: 100%">
          <el-table-column prop="billNo" :label="t('merchant.billing.billNo')" min-width="140" />
          <el-table-column prop="contractNo" :label="t('merchant.billing.contractNo')" min-width="120" />
          <el-table-column prop="merchantName" :label="t('merchant.billing.merchantName')" min-width="120">
            <template #default="{ row }">
              {{ row.merchantName || '-' }}
            </template>
          </el-table-column>
          <el-table-column prop="brandName" :label="t('merchant.billing.brandName')" min-width="100">
            <template #default="{ row }">
              {{ row.brandName || '-' }}
            </template>
          </el-table-column>
          <el-table-column prop="assetName" :label="t('merchant.billing.assetName')" min-width="100">
            <template #default="{ row }">
              {{ row.assetName || '-' }}
            </template>
          </el-table-column>
          <el-table-column prop="periodNum" :label="t('merchant.billing.periodNum')" width="70" align="center" />
          <el-table-column :label="t('merchant.billing.planAmount')" width="120" align="right">
            <template #default="{ row }">
              {{ formatMoney(row.status === 'PAID' || row.status === 'PARTIAL' ? row.paidAmount : row.planAmount) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('common.operation')" width="80" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="danger" size="small" @click="removeBill(row.id)">
                <Icon name="X" :size="14" />
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 开票金额汇总 -->
        <div class="total-summary" v-if="requestForm.billIds.length > 0">
          <span>{{ t('merchant.invoice.totalAmount') }}:</span>
          <span class="total-amount">{{ formatMoney(totalAmount) }}</span>
        </div>

        <!-- 开票信息选择 -->
        <el-divider />

        <el-form-item :label="t('merchant.invoice.selectInvoiceInfo')" prop="invoiceInfoId">
          <div class="invoice-info-selection">
            <el-select
              v-model="requestForm.invoiceInfoId"
              :placeholder="t('merchant.invoice.selectInvoiceInfoPlaceholder')"
              @change="handleInvoiceInfoChange"
              style="width: 400px"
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
                  <el-tag v-if="info.isDefault === 1" type="success" size="small" style="margin-left: 8px;">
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
              @click="handleManageInvoiceInfo"
              style="margin-left: 8px;"
            >
              {{ t('merchant.invoice.manageInvoiceInfo') }}
            </el-button>
          </div>
        </el-form-item>

        <!-- 选中的开票信息详情 -->
        <div class="invoice-info-detail" v-if="selectedInvoiceInfo">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item :label="t('merchant.invoice.titleType')">
              <el-tag :type="selectedInvoiceInfo.titleType === 1 ? 'primary' : 'success'" size="small">
                {{ selectedInvoiceInfo.titleType === 1 ? t('merchant.invoice.titleTypeCompany') : t('merchant.invoice.titleTypePersonal') }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.isDefault')">
              <el-tag type="success" size="small" v-if="selectedInvoiceInfo.isDefault === 1">{{ t('common.yes') }}</el-tag>
              <el-tag type="info" size="small" v-else>{{ t('common.no') }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.titleName')" :span="2">
              {{ selectedInvoiceInfo.titleName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.taxNo')" :span="2" v-if="selectedInvoiceInfo.titleType === 1">
              {{ selectedInvoiceInfo.taxNo || '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.phone')">
              {{ selectedInvoiceInfo.phone || '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.email')">
              {{ selectedInvoiceInfo.email || '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.bankName')" :span="2" v-if="selectedInvoiceInfo.titleType === 1">
              {{ selectedInvoiceInfo.bankName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.bankAccount')" :span="2" v-if="selectedInvoiceInfo.titleType === 1">
              {{ selectedInvoiceInfo.bankAccount || '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.address')" :span="2" v-if="selectedInvoiceInfo.titleType === 1">
              {{ selectedInvoiceInfo.address || '-' }}
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 交付方式 -->
        <el-form-item :label="t('merchant.invoice.deliverType')" prop="deliverType" required>
          <el-radio-group v-model="requestForm.deliverType">
            <el-radio value="1">{{ t('merchant.invoice.deliverTypeWechat') }}</el-radio>
            <el-radio value="2">{{ t('merchant.invoice.deliverTypeEmail') }}</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 邮箱（选择邮箱交付时显示） -->
        <el-form-item
          v-if="requestForm.deliverType === '2'"
          :label="t('merchant.invoice.buyerEmail')"
          prop="buyerEmail"
          required
        >
          <el-input
            v-model="requestForm.buyerEmail"
            :placeholder="t('merchant.invoice.buyerEmailPlaceholder')"
            style="width: 300px"
          />
        </el-form-item>

        <!-- 备注 -->
        <el-form-item :label="t('merchant.invoice.remark')">
          <el-input
            v-model="requestForm.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('merchant.invoice.remarkPlaceholder')"
            style="width: 400px"
          />
        </el-form-item>

        <!-- 提交按钮 -->
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            <Icon name="Send" :size="14" />
            {{ t('common.confirm') }}
          </el-button>
          <el-button @click="handleReset">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 我的申请列表 -->
    <el-card class="my-requests-card" :class="{ 'is-fullscreen': isFullscreen }" shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ t('merchant.invoice.myRequests') }}</span>
        </div>
      </template>

      <!-- 状态筛选 -->
      <div class="filter-section">
        <el-form :inline="true" size="default">
          <el-form-item :label="t('common.status')">
            <el-select v-model="statusFilter" @change="loadMyRequests" style="width: 120px">
              <el-option value="ALL" :label="t('common.all')" />
              <el-option value="PENDING" :label="t('merchant.invoice.statusPending')" />
              <el-option value="PROCESSING" :label="t('merchant.invoice.statusProcessing')" />
              <el-option value="DONE" :label="t('merchant.invoice.statusDone')" />
              <el-option value="FAILED" :label="t('merchant.invoice.statusFailed')" />
            </el-select>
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
        :export-config="{ types: ['xlsx', 'csv', 'html'], modes: ['current', 'all'] }"
        v-loading="loading"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="requestNo" :title="t('merchant.invoice.requestNo')" min-width="150" align="center" />
        <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="120" />
        <vxe-column field="createBy" :title="t('merchant.invoice.applicant')" width="100" align="center" />
        <vxe-column field="totalAmount" :title="t('merchant.invoice.totalAmount')" width="120" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.totalAmount) }}
          </template>
        </vxe-column>
        <vxe-column field="invoiceType" :title="t('merchant.invoice.invoiceType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.invoiceType === '1'" size="small">{{ t('merchant.invoice.invoiceTypeSpecial') }}</el-tag>
            <el-tag v-else-if="row.invoiceType === '2'" size="small" type="info">{{ t('merchant.invoice.invoiceTypeOrdinary') }}</el-tag>
            <span v-else>-</span>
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

// 表单数据（简化为本地 reactive，通过 watch 同步到 store）
const requestFormRef = ref()
const requestForm = reactive({
  billIds: [],
  invoiceInfoId: null,
  deliverType: '1',
  buyerEmail: '',
  remark: ''
})

// 初始化：从 store 恢复状态
onMounted(() => {
  requestForm.billIds = [...store.billIds]
  requestForm.invoiceInfoId = store.invoiceInfoId
  requestForm.deliverType = store.deliverType
  requestForm.buyerEmail = store.buyerEmail
  requestForm.remark = store.remark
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

// 监听 store 的 billIds 和 invoiceInfoId 变化，同步到 requestForm
watch(
  () => [store.billIds, store.invoiceInfoId],
  ([newBillIds, newInvoiceInfoId]) => {
    requestForm.billIds = [...newBillIds]
    requestForm.invoiceInfoId = newInvoiceInfoId
  }
)

const requestRules = {
  billIds: [{ required: true, message: t('merchant.invoice.selectAtLeastOne'), trigger: 'change' }],
  invoiceInfoId: [{ required: true, message: t('merchant.invoice.selectInvoiceInfoRequired'), trigger: 'change' }],
  deliverType: [{ required: true, message: t('common.pleaseSelect'), trigger: 'change' }],
  buyerEmail: [
    { required: true, message: t('merchant.invoice.emailRequired'), trigger: 'blur' },
    { type: 'email', message: t('merchant.invoice.invalidEmail'), trigger: 'blur' }
  ]
}

// 商户开票信息列表（本地状态，不持久化）
const invoiceInfoList = ref([])
const loadingBills = ref(false)

// 使用 store 状态（响应式）
const selectedBills = computed(() => store.selectedBills)
const selectedInvoiceInfo = computed(() => store.selectedInvoiceInfo)
const currentMerchantId = computed(() => store.currentMerchantId)
const totalAmount = computed(() => store.totalAmount)

// 状态筛选
const statusFilter = ref('ALL')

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
  // 同步到 requestForm
  requestForm.billIds = bills.map(b => b.id)

  // 加载商户开票信息列表（通过合同ID获取）
  if (bills.length > 0) {
    const firstBill = bills[0]
    store.setCurrentMerchantId(firstBill.contractId)
    await loadInvoiceInfoList(firstBill.contractId)
  }
}

// 加载商户开票信息列表（通过合同ID）
const loadInvoiceInfoList = async (contractId) => {
  if (!contractId) return
  try {
    loadingBills.value = true
    const res = await invoiceApi.getInvoiceInfoListByContract(contractId)
    if (res.code === 200 && res.data) {
      invoiceInfoList.value = res.data
      // 只在 store 中没有选中开票信息时才自动选择
      if (!store.invoiceInfoId) {
        const defaultInfo = res.data.find(info => info.isDefault === 1)
        if (defaultInfo) {
          store.setInvoiceInfo(defaultInfo)
        } else if (res.data.length > 0) {
          store.setInvoiceInfo(res.data[0])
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
  // 同步到 requestForm
  requestForm.invoiceInfoId = infoId
}

// 管理开票信息对话框
const showInvoiceInfoDialog = ref(false)

// 管理开票信息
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
  try {
    await requestFormRef.value.validate()

    submitting.value = true
    const data = {
      billIds: store.billIds,
      invoiceInfoId: store.invoiceInfoId,
      deliverType: store.deliverType,
      remark: store.remark
    }

    if (store.deliverType === '2') {
      data.buyerEmail = store.buyerEmail
    }

    const res = await invoiceApi.createRequest(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.requestSuccess'))
      store.reset()
      invoiceInfoList.value = []
      loadMyRequests()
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
  requestFormRef.value?.resetFields()
  requestForm.billIds = []
  requestForm.invoiceInfoId = null
  requestForm.deliverType = '1'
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
  const requestCardHeight = 450
  const cardPadding = 48
  const toolbarHeight = 48
  const paginationHeight = 48
  const minHeight = 300

  const availableHeight = window.innerHeight - headerHeight - requestCardHeight - cardPadding - toolbarHeight - paginationHeight
  tableHeight.value = Math.max(availableHeight, minHeight)
}

// 全屏切换
const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  calculateTableHeight()
}

// 窗口大小变化时重新计算
const handleResize = () => {
  calculateTableHeight()
}

onMounted(() => {
  calculateTableHeight()
  window.addEventListener('resize', handleResize)
  loadMyRequests()
  // 绑定工具栏到表格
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
  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--el-text-color-primary);
      margin: 0;
    }
  }

  .request-card,
  .my-requests-card {
    margin-bottom: 16px;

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
      font-weight: 600;
      color: var(--el-text-color-primary);
    }
  }

  .bill-selection-area {
    display: flex;
    align-items: center;
    gap: 12px;

    .selected-count {
      font-size: 12px;
      color: var(--text-secondary);
    }
  }

  .total-summary {
    margin-top: 16px;
    padding: 12px 16px;
    background: var(--bg-info-light);
    border-radius: 4px;
    text-align: right;

    .total-amount {
      font-size: 18px;
      font-weight: 600;
      color: var(--primary);
      margin-left: 8px;
    }
  }

  .invoice-info-selection {
    display: flex;
    align-items: center;
  }

  .invoice-option {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;

    .title-name {
      font-weight: 500;
    }

    .tax-no {
      color: var(--text-secondary);
      font-size: 12px;
      margin-left: 12px;
    }
  }

  .invoice-info-detail {
    margin-bottom: 16px;
    padding: 12px;
    background: var(--bg-info-light, #f5f7fa);
    border-radius: 4px;
  }

  .filter-section {
    margin-bottom: 16px;
  }
}
</style>
