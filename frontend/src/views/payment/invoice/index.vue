<template>
  <div class="invoice-page page-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.invoice.management') }}</h3>
    </div>

    <!-- 汇总卡片 -->
    <el-row :gutter="16" class="summary-cards">
      <el-col :span="4">
        <div class="summary-card">
          <div class="summary-icon pending">
            <Icon name="Clock" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.statusPending') }}</div>
            <div class="summary-value">{{ summary.pendingCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="summary-card">
          <div class="summary-icon processing">
            <Icon name="Loader" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.statusProcessing') }}</div>
            <div class="summary-value">{{ summary.processingCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="summary-card">
          <div class="summary-icon done">
            <Icon name="CheckCircle" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.statusDone') }}</div>
            <div class="summary-value">{{ summary.doneCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="summary-card">
          <div class="summary-icon amount">
            <Icon name="Receipt" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.monthlyTotal') }}</div>
            <div class="summary-value">{{ formatMoney(summary.monthlyAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="summary-card">
          <div class="summary-icon red-invoice">
            <Icon name="XCircle" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">红票数量</div>
            <div class="summary-value">{{ summary.redInvoiceCount || 0 }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="summary-card">
          <div class="summary-icon special">
            <Icon name="FileEdit" :size="18" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.invoice.specialCount') }}</div>
            <div class="summary-value">{{ summary.specialCount }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" size="default">
        <el-form-item label="开票日期">
          <el-date-picker
            v-model="queryParams.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 260px"
            :shortcuts="dateShortcuts"
            @change="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.status')">
          <el-select v-model="queryParams.status" clearable style="width: 120px" @change="handleSearch">
            <el-option :label="t('merchant.invoice.statusPending')" value="PENDING" />
            <el-option :label="t('merchant.invoice.statusProcessing')" value="PROCESSING" />
            <el-option :label="t('merchant.invoice.statusDone')" value="DONE" />
            <el-option label="已红冲" value="RED_FLUSHED" />
            <el-option label="红字发票" value="RED_INVOICE" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.billing.merchantName')">
          <el-input
            v-model="queryParams.merchantName"
            :placeholder="t('merchant.billing.searchPlaceholder')"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.invoiceNo')">
          <el-input
            v-model="queryParams.invoiceNo"
            :placeholder="t('common.searchPlaceholder')"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.invoiceType')">
          <el-select v-model="queryParams.invoiceType" clearable style="width: 100px" @change="handleSearch">
            <el-option :label="t('merchant.invoice.invoiceTypeSpecial')" value="2" />
            <el-option :label="t('merchant.invoice.invoiceTypeOrdinary')" value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="14" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.reset') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 发票列表 -->
    <el-card shadow="never">
      <vxe-toolbar ref="toolbarRef" export custom>
        <template #buttons>
          <el-button @click="loadList">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.refresh') }}
          </el-button>
        </template>
      </vxe-toolbar>

      <vxe-table
        ref="tableRef"
        :data="list"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
        :auto-resize="true"
        :scroll-x="{enabled: true}"
        :export-config="{ types: ['csv', 'html'], modes: ['current', 'all'] }"
        v-loading="loading"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="50" align="center" />
        <vxe-column field="requestNo" :title="t('merchant.invoice.requestNo')" min-width="150" align="center" show-overflow />
        <vxe-column field="invoiceNo" :title="t('merchant.invoice.invoiceNo')" min-width="170" align="center" show-overflow>
          <template #default="{ row }">
            {{ row.invoiceNo || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="120" show-overflow />
        <vxe-column field="totalAmount" :title="t('merchant.invoice.totalAmount')" width="100" align="right">
          <template #default="{ row }">
            <span :class="row.status === 'RED_INVOICE' ? 'red-amount' : 'amount'">
              {{ row.status === 'RED_INVOICE' ? '-' : '' }}{{ formatMoney(row.totalAmount || row.invoiceAmount) }}
            </span>
          </template>
        </vxe-column>
        <vxe-column field="invoiceType" :title="t('merchant.invoice.invoiceType')" width="70" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.invoiceType === '2'" size="small" type="danger">专票</el-tag>
            <el-tag v-else-if="row.invoiceType === '1'" size="small" type="info">普票</el-tag>
            <span v-else>-</span>
          </template>
        </vxe-column>
        <vxe-column field="buyerName" :title="t('merchant.invoice.buyerName')" min-width="140" show-overflow />
        <vxe-column field="status" :title="t('merchant.invoice.status')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="createTime" :title="t('merchant.invoice.requestTime')" width="150" align="center" show-overflow />
        <vxe-column :title="t('common.operation')" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleViewDetail(row)">
                {{ t('common.detail') }}
              </el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="issue" v-if="row.status === 'PENDING'">
                      <Icon name="Send" :size="14" style="margin-right:6px;" />
                      {{ t('merchant.invoice.issueInvoice') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="refresh" v-if="!row.invoiceNo || row.status === 'PROCESSING' || row.status === 'RED_INVOICE' || row.status === 'RED_FLUSHED' || row.status === 'PENDING' || row.status === 'FAILED'">
                      <Icon name="RefreshCcw" :size="14" style="margin-right:6px;" />
                      刷新状态
                    </el-dropdown-item>
                    <el-dropdown-item command="ofd" v-if="row.ofdUrl && (row.status === 'DONE' || row.status === 'ISSUED' || row.status === 'ACTIVE')">
                      <Icon name="FileText" :size="14" style="margin-right:6px;" />
                      下载 OFD
                    </el-dropdown-item>
                    <el-dropdown-item command="xml" v-if="row.xmlUrl && (row.status === 'DONE' || row.status === 'ISSUED' || row.status === 'ACTIVE')">
                      <Icon name="FileCode" :size="14" style="margin-right:6px;" />
                      下载 XML
                    </el-dropdown-item>
                    <el-dropdown-item command="deliver" v-if="row.status === 'DONE' || row.status === 'ISSUED' || row.status === 'ACTIVE'">
                      <Icon name="Mail" :size="14" style="margin-right:6px;" />
                      补推邮件
                    </el-dropdown-item>
                    <el-dropdown-item command="redFlush" v-if="row.status === 'DONE' || row.status === 'ISSUED' || row.status === 'ACTIVE'" divided>
                      <Icon name="XCircle" :size="14" style="margin-right:6px;" />
                      {{ t('merchant.invoice.redFlush') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </vxe-column>
      </vxe-table>

      <vxe-pager
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
        @page-change="loadList"
      />
    </el-card>

    <!-- 发票详情弹窗 -->
    <RecordDetailDialog
      v-model:visible="showDetailDialog"
      :record-id="currentRecordId"
      :request-id="currentRequestId"
    />

    <!-- 开票弹窗 -->
    <el-dialog
      v-model="showIssueDialog"
      :title="t('merchant.invoice.issueInvoice')"
      width="600px"
      :close-on-click-modal="false"
    >
      <div v-loading="loadingIssueDetail">
        <el-descriptions :column="2" border size="small" v-if="currentRequest">
          <el-descriptions-item :label="t('merchant.invoice.requestNo')" :span="2">
            <span class="mono">{{ currentRequest.requestNo }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.totalAmount')">
            <span class="amount">{{ formatMoney(currentRequest.totalAmount) }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.merchantName')">
            {{ currentRequest.merchantName || '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="section" v-if="currentInvoiceInfo">
          <div class="section-title">{{ t('merchant.invoice.merchantInvoiceInfo') }}</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item :label="t('merchant.invoice.titleType')">
              <el-tag :type="currentInvoiceInfo.titleType === 1 ? 'primary' : 'success'" size="small">
                {{ currentInvoiceInfo.titleType === 1 ? t('merchant.invoice.titleTypeCompany') : t('merchant.invoice.titleTypePersonal') }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.isDefault')">
              <el-tag type="success" size="small" v-if="currentInvoiceInfo.isDefault === 1">{{ t('common.yes') }}</el-tag>
              <el-tag type="info" size="small" v-else>{{ t('common.no') }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.titleName')" :span="2">
              {{ currentInvoiceInfo.titleName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.taxNo')" :span="2" v-if="currentInvoiceInfo.titleType === 1">
              {{ currentInvoiceInfo.taxNo || '-' }}
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <el-form :model="issueForm" :rules="issueRules" ref="issueFormRef" label-width="100px" style="margin-top: 16px;">
          <el-form-item :label="t('merchant.invoice.invoiceType')" prop="invoiceType" required>
            <el-radio-group v-model="issueForm.invoiceType">
              <el-radio value="2">{{ t('merchant.invoice.invoiceTypeSpecial') }}</el-radio>
              <el-radio value="1">{{ t('merchant.invoice.invoiceTypeOrdinary') }}</el-radio>
            </el-radio-group>
          </el-form-item>
          <!-- 备注信息已从发票申请中读取，此处不再手动输入 -->
        </el-form>
      </div>

      <template #footer>
        <el-button @click="showIssueDialog = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="issuing" @click="handleConfirmIssue">
          {{ t('merchant.invoice.confirmIssue') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 红冲弹窗 -->
    <el-dialog
      v-model="showRedFlushDialog"
      :title="t('merchant.invoice.redFlush')"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="redFlushForm" :rules="redFlushRules" ref="redFlushFormRef" label-width="100px">
        <el-form-item :label="t('merchant.invoice.invoiceNo')">
          <span>{{ currentRecord?.invoiceNo }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.redFlushReason')" prop="reason" required>
          <el-input
            v-model="redFlushForm.reason"
            type="textarea"
            :rows="3"
            :placeholder="t('merchant.invoice.redFlushReasonPlaceholder')"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showRedFlushDialog = false">{{ t('common.cancel') }}</el-button>
        <el-button type="danger" :loading="redFlushing" @click="handleConfirmRedFlush">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 补推邮件弹窗 -->
    <el-dialog
      v-model="showDeliverDialog"
      title="补推邮件"
      width="450px"
      :close-on-click-modal="false"
    >
      <el-form :model="deliverForm" :rules="deliverRules" ref="deliverFormRef" label-width="80px">
        <el-form-item label="发票号码">
          <span>{{ currentRecord?.invoiceNo }}</span>
        </el-form-item>
        <el-form-item label="收件邮箱" prop="email" required>
          <el-input
            v-model="deliverForm.email"
            :placeholder="currentRecord?.buyerEmail || '请输入接收邮箱'"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showDeliverDialog = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="delivering" @click="handleConfirmDeliver">
          发送邮件
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { invoiceApi } from '@/api/invoice'
import RecordDetailDialog from './components/RecordDetailDialog.vue'

const { t } = useI18n()

// 汇总数据
const summary = reactive({
  pendingCount: 0,
  processingCount: 0,
  doneCount: 0,
  monthlyAmount: 0,
  specialCount: 0,
  ordinaryCount: 0
})

// 筛选参数 - 默认显示当天数据
const today = new Date()
const todayStr = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
const queryParams = reactive({
  status: '',
  merchantName: '',
  invoiceNo: '',
  invoiceType: '',
  dateRange: [todayStr, todayStr]  // 默认今天
})

// 日期快捷选项
const dateShortcuts = [
  {
    text: '今天',
    value: () => {
      const d = new Date()
      const str = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
      return [str, str]
    }
  },
  {
    text: '昨天',
    value: () => {
      const d = new Date()
      d.setDate(d.getDate() - 1)
      const str = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
      return [str, str]
    }
  },
  {
    text: '近7天',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 6)
      const endStr = `${end.getFullYear()}-${String(end.getMonth() + 1).padStart(2, '0')}-${String(end.getDate()).padStart(2, '0')}`
      const startStr = `${start.getFullYear()}-${String(start.getMonth() + 1).padStart(2, '0')}-${String(start.getDate()).padStart(2, '0')}`
      return [startStr, endStr]
    }
  },
  {
    text: '近30天',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 29)
      const endStr = `${end.getFullYear()}-${String(end.getMonth() + 1).padStart(2, '0')}-${String(end.getDate()).padStart(2, '0')}`
      const startStr = `${start.getFullYear()}-${String(start.getMonth() + 1).padStart(2, '0')}-${String(start.getDate()).padStart(2, '0')}`
      return [startStr, endStr]
    }
  },
  {
    text: '本月',
    value: () => {
      const d = new Date()
      const startStr = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-01`
      const endStr = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
      return [startStr, endStr]
    }
  }
]

// 列表数据
const loading = ref(false)
const list = ref([])
const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 表格高度
const tableHeight = ref(400)
const tableRef = ref()
const toolbarRef = ref()

// 弹窗状态
const showDetailDialog = ref(false)
const showIssueDialog = ref(false)
const showRedFlushDialog = ref(false)
const showDeliverDialog = ref(false)
const currentRecordId = ref(null)
const currentRequestId = ref(null)
const currentRequest = ref(null)
const currentRecord = ref(null)
const currentInvoiceInfo = ref(null)
const loadingIssueDetail = ref(false)
const issuing = ref(false)
const redFlushing = ref(false)
const delivering = ref(false)

const issueFormRef = ref()
const redFlushFormRef = ref()
const deliverFormRef = ref()

const issueForm = reactive({
  invoiceType: '2'
})

const issueRules = {
  invoiceType: [{ required: true, message: t('common.pleaseSelect'), trigger: 'change' }]
}

const redFlushForm = reactive({
  reason: ''
})

const redFlushRules = {
  reason: [{ required: true, message: t('common.pleaseInput'), trigger: 'blur' }]
}

const deliverForm = reactive({
  email: ''
})

const deliverRules = {
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ]
}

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
    PENDING: 'warning',
    PROCESSING: 'info',
    DONE: 'success',
    ISSUED: 'success',
    ACTIVE: 'success',
    RED_FLUSHED: 'danger',
    RED_INVOICE: 'danger',  // 红字发票
    FAILED: 'danger',
    // 兼容平台原始状态码
    '01': 'success',  // 百望青云：开票完成
    '02': 'danger',   // 百望青云：已红冲
    '03': 'info',     // 百望青云：已作废
    '0': 'info',      // 诺诺：开票中
    '1': 'success',   // 诺诺：开票完成
    '2': 'danger'     // 诺诺：已红冲
  }
  return types[status] ?? 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const labelMap = {
    PENDING: '待开票',
    PROCESSING: '开票中',
    DONE: '已完成',
    ISSUED: '已完成',
    ACTIVE: '已完成',
    RED_FLUSHED: '已红冲',
    RED_INVOICE: '红字发票',
    FAILED: '开票失败',
    // 兼容平台原始状态码
    '01': '已完成',   // 百望青云：开票完成
    '02': '已红冲',   // 百望青云：已红冲
    '03': '已作废',   // 百望青云：已作废
    '0': '开票中',    // 诺诺：开票中
    '1': '已完成',    // 诺诺：开票完成
    '2': '已红冲'     // 诺诺：已红冲
  }
  return labelMap[status] || status
}

// 加载列表
const loadList = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size,
      status: queryParams.status,
      merchantName: queryParams.merchantName,
      invoiceNo: queryParams.invoiceNo,
      invoiceType: queryParams.invoiceType,
      // 日期参数
      startDate: queryParams.dateRange?.[0] || '',
      endDate: queryParams.dateRange?.[1] || ''
    }
    const res = await invoiceApi.getInvoiceList(params)
    if (res.code === 200) {
      list.value = res.data?.records || []
      pagination.total = Number(res.data?.total) || 0
      // 调试：打印第一条数据
      if (list.value.length > 0) {
        console.log('列表第一条数据:', list.value[0])
      }
    }
  } catch (error) {
    console.error('Load list failed:', error)
  } finally {
    loading.value = false
  }
}

// 加载汇总
const loadSummary = async () => {
  try {
    const res = await invoiceApi.getAllSummary()
    if (res.code === 200 && res.data) {
      Object.assign(summary, res.data)
    }
  } catch (error) {
    console.error('Load summary failed:', error)
  }
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  loadList()
}

// 重置
const handleReset = () => {
  queryParams.status = ''
  queryParams.merchantName = ''
  queryParams.invoiceNo = ''
  queryParams.invoiceType = ''
  handleSearch()
}

// 下拉菜单命令处理
const handleCommand = (command, row) => {
  switch (command) {
    case 'detail':
      handleViewDetail(row)
      break
    case 'issue':
      handleIssue(row)
      break
    case 'refresh':
      handleRefreshStatus(row)
      break
    case 'pdf':
      handleDownloadPdf(row)
      break
    case 'ofd':
      handleDownloadOfd(row)
      break
    case 'xml':
      handleDownloadXml(row)
      break
    case 'deliver':
      handleDeliver(row)
      break
    case 'redFlush':
      handleRedFlush(row)
      break
  }
}

// 查看详情
const handleViewDetail = (row) => {
  currentRequestId.value = row.requestId || null
  currentRecordId.value = row.recordId || null
  showDetailDialog.value = true
}

// 开票
const handleIssue = async (row) => {
  currentRequest.value = row
  currentInvoiceInfo.value = null
  // 优先使用申请时确定的发票类型
  issueForm.invoiceType = row.invoiceType || '2'
  loadingIssueDetail.value = true
  showIssueDialog.value = true

  try {
    const res = await invoiceApi.getRequestDetail(row.id)
    if (res.code === 200 && res.data) {
      currentRequest.value = res.data.request
      currentInvoiceInfo.value = res.data.invoiceInfo
      if (res.data.request?.invoiceType) {
        issueForm.invoiceType = res.data.request.invoiceType
      }
    }
  } catch (error) {
    console.error('Load invoice info failed:', error)
  } finally {
    loadingIssueDetail.value = false
  }
}

// 刷新状态
const handleRefreshStatus = async (row) => {
  try {
    const res = await invoiceApi.refreshInvoiceStatus(row.recordId || row.id)
    if (res.code === 200) {
      ElMessage.success(t('common.refreshSuccess') || '刷新成功')
      loadList()
      loadSummary()
    } else {
      ElMessage.error(res.message || '刷新失败')
    }
  } catch (error) {
    console.error('Refresh status failed:', error)
  }
}

// 下载PDF
const handleDownloadPdf = (row) => {
  if (row.pdfUrl) {
    window.open(row.pdfUrl, '_blank')
  }
}

// 下载OFD
const handleDownloadOfd = (row) => {
  if (row.ofdUrl) {
    window.open(row.ofdUrl, '_blank')
  }
}

// 下载XML
const handleDownloadXml = (row) => {
  if (row.xmlUrl) {
    window.open(row.xmlUrl, '_blank')
  }
}

// 红冲
const handleRedFlush = async (row) => {
  // 只有已开票记录才能红冲
  if (!row.recordId) {
    ElMessage.warning('只能红冲已开票的发票')
    return
  }
  currentRecord.value = row
  redFlushForm.reason = ''
  showRedFlushDialog.value = true
}

// 补推邮件
const handleDeliver = (row) => {
  if (!row.recordId) {
    ElMessage.warning('只能对已开票的发票进行补推')
    return
  }
  currentRecord.value = row
  deliverForm.email = row.buyerEmail || ''
  showDeliverDialog.value = true
}

// 确认开票
const handleConfirmIssue = async () => {
  try {
    await issueFormRef.value.validate()

    await ElMessageBox.confirm(
      t('merchant.invoice.confirmIssueTip'),
      t('common.confirm'),
      { type: 'warning' }
    )

    issuing.value = true
    const data = {
      requestId: currentRequest.value.id,
      invoiceType: issueForm.invoiceType
      // 备注从发票申请中自动读取，无需手动传入
    }

    const res = await invoiceApi.issueInvoice(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.issueSuccess'))
      showIssueDialog.value = false
      loadList()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.invoice.issueFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Issue invoice failed:', error)
    }
  } finally {
    issuing.value = false
  }
}

// 确认红冲
const handleConfirmRedFlush = async () => {
  try {
    await redFlushFormRef.value.validate()

    const recordId = currentRecord.value.recordId || currentRecord.value.id
    console.log('红冲 recordId:', recordId, 'full record:', currentRecord.value)

    redFlushing.value = true
    const data = {
      recordId: recordId,
      reason: redFlushForm.reason
    }

    const res = await invoiceApi.redFlushInvoice(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.redFlushSuccess'))
      showRedFlushDialog.value = false
      loadList()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.invoice.redFlushFailed'))
    }
  } catch (error) {
    console.error('Red flush failed:', error)
  } finally {
    redFlushing.value = false
  }
}

// 确认补推邮件
const handleConfirmDeliver = async () => {
  try {
    await deliverFormRef.value.validate()

    const recordId = currentRecord.value.recordId || currentRecord.value.id

    delivering.value = true
    const data = {
      recordId: recordId,
      deliverType: '2',  // 邮箱
      buyerEmail: deliverForm.email
    }

    const res = await invoiceApi.deliverInvoice(data)
    if (res.code === 200) {
      ElMessage.success('邮件发送成功')
      showDeliverDialog.value = false
    } else {
      ElMessage.error(res.message || '邮件发送失败')
    }
  } catch (error) {
    console.error('Deliver email failed:', error)
  } finally {
    delivering.value = false
  }
}

// 计算表格高度
const calculateTableHeight = () => {
  const headerHeight = 60
  const summaryHeight = 80
  const filterHeight = 56
  const cardPadding = 48
  const toolbarHeight = 48
  const paginationHeight = 48
  const minHeight = 350

  const availableHeight = window.innerHeight - headerHeight - summaryHeight - filterHeight - cardPadding - toolbarHeight - paginationHeight
  tableHeight.value = Math.max(availableHeight, minHeight)
}

// 生命周期
onMounted(() => {
  calculateTableHeight()
  window.addEventListener('resize', calculateTableHeight)
  loadList()
  loadSummary()
  // 绑定工具栏到表格
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
})

onUnmounted(() => {
  window.removeEventListener('resize', calculateTableHeight)
})
</script>

<style lang="scss" scoped>
.invoice-page {
  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--el-text-color-primary);
      margin: 0;
    }
  }

  .summary-cards {
    margin-bottom: 16px;

    .summary-card {
      display: flex;
      align-items: center;
      padding: 12px 16px;
      background: var(--el-bg-color);
      border-radius: 8px;
      border: 1px solid var(--el-border-color-light);
      transition: all 0.3s;

      &:hover {
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
      }

      .summary-icon {
        width: 40px;
        height: 40px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        margin-right: 12px;

        &.pending { background: rgba(230, 162, 60, 0.15); color: #e6a23c; }
        &.processing { background: rgba(144, 147, 153, 0.15); color: #909399; }
        &.done { background: rgba(103, 194, 58, 0.15); color: #67c23a; }
        &.amount { background: rgba(64, 158, 255, 0.15); color: #409eff; }
        &.red-invoice { background: rgba(245, 108, 108, 0.15); color: #f56c6c; }
        &.special { background: rgba(245, 108, 108, 0.15); color: #f56c6c; }
      }

      .summary-content {
        flex: 1;

        .summary-label {
          font-size: 12px;
          color: var(--el-text-color-secondary);
          margin-bottom: 4px;
        }

        .summary-value {
          font-size: 20px;
          font-weight: 600;
          color: var(--el-text-color-primary);
        }
      }
    }
  }

  .filter-section {
    margin-bottom: 16px;
  }

  .amount {
    font-weight: 600;
    color: var(--el-color-primary);
  }

  .red-amount {
    font-weight: 600;
    color: #f56c6c;
  }

  .red-invoice {
    background: rgba(245, 108, 108, 0.15);
    color: #f56c6c;
  }

  .section {
    margin-top: 16px;

    .section-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--el-text-color-primary);
      margin-bottom: 12px;
      padding-left: 8px;
      border-left: 3px solid var(--el-color-primary);
    }
  }

  .mono {
    font-family: 'Consolas', 'Monaco', monospace;
  }
}
</style>
