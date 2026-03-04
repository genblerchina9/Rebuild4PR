<template>
  <div class="app-container">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--warning">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.sales.statPending') }}</div>
              <div class="stat-card__value">{{ statistics.PENDING || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <Clock style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--success">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.sales.statApproved') }}</div>
              <div class="stat-card__value">{{ statistics.APPROVED || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <CheckCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--danger">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.sales.statRejected') }}</div>
              <div class="stat-card__value">{{ statistics.REJECTED || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <XCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--info">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.sales.statUnreported') }}</div>
              <div class="stat-card__value">{{ statistics.unreported || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <AlertCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('operation.sales.periodType')" prop="periodType">
        <el-radio-group v-model="queryParams.periodType" @change="handleQuery">
          <el-radio-button value="MONTHLY">{{ t('operation.sales.periodTypeMonthly') }}</el-radio-button>
          <el-radio-button value="DAILY">{{ t('operation.sales.periodTypeDaily') }}</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item :label="queryParams.periodType === 'DAILY' ? t('operation.sales.reportDate') : t('operation.sales.reportMonth')" prop="reportMonth">
        <el-date-picker
          v-model="queryParams.reportMonth"
          :type="queryParams.periodType === 'DAILY' ? 'date' : 'month'"
          :placeholder="queryParams.periodType === 'DAILY' ? t('common.selectDate') || '请选择日期' : t('operation.sales.reportMonthPlaceholder')"
          :value-format="queryParams.periodType === 'DAILY' ? 'YYYY-MM-DD' : 'YYYY-MM'"
          style="width: 160px"
          @change="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('operation.sales.auditStatus')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 130px">
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('operation.sales.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('operation.sales.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <Search class="el-icon--left" />{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <RefreshCw class="el-icon--left" />{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          @click="handleAdd"
          v-hasPermi="['operation:sales:add']"
        ><Plus class="el-icon--left" />{{ t('operation.sales.addReport') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          @click="openImportDialog"
          v-hasPermi="['operation:sales:import']"
        ><Upload class="el-icon--left" />{{ t('operation.sales.importSales') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          :disabled="selectedIds.length === 0"
          @click="handleBatchApprove"
          v-hasPermi="['operation:sales:audit']"
        ><CheckCircle class="el-icon--left" />{{ t('operation.sales.batchApprove') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('operation.renovation.hideSearch') : t('operation.renovation.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table
      v-loading="loading"
      :data="reportList"
      border
      stripe
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="50" align="center" :selectable="row => row.status === 'PENDING'" />
      <el-table-column :label="t('operation.sales.merchantName')" align="center" prop="merchantName" min-width="120">
        <template #default="scope">
          <span>{{ scope.row.merchantName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.sales.shopName')" align="center" prop="shopName" min-width="120">
        <template #default="scope">
          <span>{{ scope.row.shopName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.sales.periodType')" align="center" prop="periodType" width="90">
        <template #default="scope">
          <el-tag v-if="scope.row.periodType" size="small">{{ getPeriodTypeLabel(scope.row.periodType) }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="queryParams.periodType === 'DAILY' ? t('operation.sales.reportDate') : t('operation.sales.reportMonthCol')" align="center" prop="reportMonth" width="120" sortable>
        <template #default="scope">
          <span>{{ scope.row.reportDate || scope.row.reportMonth || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.sales.salesAmount')" align="right" prop="salesAmount" width="140" sortable>
        <template #default="scope">
          <span>{{ formatAmount(scope.row.salesAmount) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.sales.reportedBy')" align="center" prop="reportedBy" width="100" />
      <el-table-column :label="t('operation.sales.reportTime')" align="center" prop="reportTime" width="170">
        <template #default="scope">
          <span>{{ formatDateTime(scope.row.reportTime) || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.status')" align="center" prop="status" width="100" sortable>
        <template #default="scope">
          <el-tag
            v-if="scope.row.status"
            :type="getStatusTagType(scope.row.status)"
            size="small"
          >
            {{ getStatusLabel(scope.row.status) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.sales.reviewer')" align="center" prop="reviewer" width="100">
        <template #default="scope">
          <span>{{ scope.row.reviewer || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.sales.attachments')" align="center" width="90">
        <template #default="scope">
          <el-button
            v-if="getAttachmentCount(scope.row.attachments) > 0"
            link
            type="primary"
            size="small"
            @click="viewAttachments(scope.row)"
          >
            <Paperclip :size="14" style="margin-right: 4px;" />
            {{ getAttachmentCount(scope.row.attachments) }}
          </el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="140" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <!-- 待审核状态：上报人可编辑/撤回，审核人可通过/驳回 -->
            <template v-if="scope.row.status === 'PENDING'">
              <el-button link type="primary" size="small" @click="handleEdit(scope.row)" v-hasPermi="['operation:sales:edit']">{{ t('common.edit') }}</el-button>
              <el-button link type="success" size="small" @click="handleApprove(scope.row)" v-hasPermi="['operation:sales:audit']">{{ t('operation.sales.approve') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleSalesCommand(cmd, scope.row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-if="hasBtnPermission('operation:sales:audit')" command="reject">
                      <Icon name="XCircle" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                      {{ t('operation.sales.reject') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="hasBtnPermission('operation:sales:edit')" command="withdraw">
                      <Icon name="Undo2" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                      {{ t('operation.sales.withdraw') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
            <!-- 已通过/已驳回：仅查看 -->
            <template v-else>
              <el-button link type="primary" size="small" @click="handleViewDetail(scope.row)">{{ t('common.detail') }}</el-button>
            </template>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 新建/编辑上报对话框 -->
    <el-dialog :title="formDialogTitle" v-model="formDialogOpen" width="560px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item :label="t('operation.sales.contract')" prop="contractId">
          <el-select
            v-model="form.contractId"
            :placeholder="t('operation.sales.contractPlaceholder')"
            style="width: 100%"
            :teleported="false"
            filterable
            remote
            :remote-method="searchContracts"
            :loading="contractLoading"
            clearable
            @change="handleContractChange"
          >
            <el-option
              v-for="item in contractOptions"
              :key="item.id"
              :label="`${item.contractNo} - ${item.merchantName} (${item.brandName || '-'})`"
              :value="item.id"
            >
              <div style="display: flex; justify-content: space-between;">
                <span>{{ item.contractNo }}</span>
                <span style="color: var(--text-secondary); font-size: 12px;">{{ item.merchantName }} / {{ item.brandName || '-' }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.sales.merchant')">
          <el-input :value="selectedContract?.merchantName || '-'" disabled />
        </el-form-item>
        <el-form-item :label="t('operation.sales.brand')">
          <el-input :value="selectedContract?.brandName || '-'" disabled />
        </el-form-item>
        <el-form-item :label="t('operation.sales.shop')">
          <el-input :value="selectedContract?.assetName || '-'" disabled />
        </el-form-item>
        <el-form-item :label="t('operation.sales.periodType')" prop="periodType">
          <el-radio-group v-model="form.periodType">
            <el-radio-button value="MONTHLY">{{ t('operation.sales.periodTypeMonthly') }}</el-radio-button>
            <el-radio-button value="DAILY">{{ t('operation.sales.periodTypeDaily') }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="form.periodType === 'DAILY' ? t('operation.sales.reportDate') : t('operation.sales.reportMonth')" prop="reportDate">
          <el-date-picker
            v-model="form.reportDate"
            :type="form.periodType === 'DAILY' ? 'date' : 'month'"
            :placeholder="form.periodType === 'DAILY' ? (t('common.selectDate') || '请选择日期') : t('operation.sales.reportMonthPlaceholder')"
            :value-format="form.periodType === 'DAILY' ? 'YYYY-MM-DD' : 'YYYY-MM'"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
        <el-form-item :label="t('operation.sales.salesAmountLabel')" prop="salesAmount">
          <el-input-number
            v-model="form.salesAmount"
            :precision="2"
            :min="0"
            :placeholder="t('operation.sales.salesAmountPlaceholder')"
            style="width: 100%"
            controls-position="right"
          />
        </el-form-item>
        <el-form-item :label="t('operation.sales.attachments')">
          <el-upload
            :action="uploadUrl"
            :headers="{ Authorization: 'Bearer ' + authToken }"
            :file-list="form.attachments"
            list-type="picture-card"
            :limit="5"
            :on-success="handleFileUploadSuccess"
            :on-remove="handleFileRemove"
            :on-preview="handlePreviewFile"
          >
            <Plus :size="16" />
          </el-upload>
        </el-form-item>
        <el-form-item :label="t('operation.sales.remarkLabel')">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            :placeholder="t('operation.sales.remarkPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="formDialogOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 驳回对话框 -->
    <el-dialog :title="t('operation.sales.rejectTitle')" v-model="rejectOpen" width="460px" append-to-body destroy-on-close>
      <el-form ref="rejectFormRef" :model="rejectForm" :rules="rejectRules" label-width="90px">
        <el-form-item :label="t('operation.sales.rejectReasonLabel')" prop="rejectReason">
          <el-input
            v-model="rejectForm.rejectReason"
            type="textarea"
            :rows="4"
            :placeholder="t('operation.sales.rejectReasonPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="danger" @click="submitReject">{{ t('operation.sales.reject') }}</el-button>
          <el-button @click="rejectOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 详情对话框 -->
    <el-dialog :title="t('operation.sales.detailTitle')" v-model="detailOpen" width="600px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('operation.sales.merchantName')">{{ detailData.merchantName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.shopName')">{{ detailData.shopName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.contractNo')">{{ detailData.contractNo || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.periodType')">{{ getPeriodTypeLabel(detailData.periodType) || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="detailData?.periodType === 'DAILY' ? t('operation.sales.reportDate') : t('operation.sales.reportMonthCol')">{{ detailData.reportDate || detailData.reportMonth || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.salesAmount')">{{ formatAmount(detailData.salesAmount) }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.status')">
          <el-tag v-if="detailData.status" :type="getStatusTagType(detailData.status)" size="small">
            {{ getStatusLabel(detailData.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.reportedBy')">{{ detailData.reportedBy || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.reportTime')">{{ formatDateTime(detailData.reportTime) || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.reviewer')">{{ detailData.reviewer || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('operation.sales.reviewTime')">{{ formatDateTime(detailData.reviewTime) || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="detailData.rejectReason" :label="t('operation.sales.rejectReason')" :span="2">
          <span style="color: #f56c6c;">{{ detailData.rejectReason }}</span>
        </el-descriptions-item>
        <el-descriptions-item v-if="detailData.remark" :label="t('operation.sales.remarkLabel')" :span="2">{{ detailData.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 导入弹窗 -->
    <ImportSalesDialog v-model:visible="importDialogVisible" @success="getList" />
  </div>
</template>

<script setup name="OperationSales">
import { ref, reactive, toRefs, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ImportSalesDialog from './components/ImportSalesDialog.vue'
import {
  getSalesReportPage,
  getSalesReportById,
  submitSalesReport,
  updateSalesReport,
  withdrawSalesReport,
  approveSalesReport,
  rejectSalesReport,
  batchApproveSalesReport,
  getSalesReportStatistics
} from '@/api/operation/salesReport'
import { getActiveContractList } from '@/api/merchant/contract'
import { getToken } from '@/utils/auth'
import { usePermissionStore } from '@/stores/permission'

const permissionStore = usePermissionStore()
const { hasBtnPermission } = permissionStore

const uploadUrl = '/api/file/upload'
const authToken = computed(() => getToken() || '')

const { t } = useI18n()

// Refs
const formRef = ref(null)
const queryFormRef = ref(null)
const rejectFormRef = ref(null)

// Data
const reportList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const selectedIds = ref([])

// Form dialog
const formDialogOpen = ref(false)
const formDialogTitle = ref('')

// Reject dialog
const rejectOpen = ref(false)
const rejectingId = ref(null)
const rejectForm = ref({ rejectReason: '' })

// Detail dialog
const detailOpen = ref(false)
const detailData = ref({})

// Import dialog
const importDialogVisible = ref(false)

// Statistics
const statistics = ref({
  PENDING: 0,
  APPROVED: 0,
  REJECTED: 0,
  unreported: 0
})

// Dropdown options
const contractOptions = ref([])
const contractLoading = ref(false)
const selectedContract = ref(null)

// Status options
const statusOptions = computed(() => [
  { label: t('operation.sales.statusPending'), value: 'PENDING', type: 'warning' },
  { label: t('operation.sales.statusApproved'), value: 'APPROVED', type: 'success' },
  { label: t('operation.sales.statusRejected'), value: 'REJECTED', type: 'danger' }
])

// Form
const initFormData = () => ({
  id: null,
  merchantId: null,
  shopId: null,
  contractId: null,
  periodType: 'MONTHLY',
  reportDate: null,
  salesAmount: null,
  remark: null,
  attachments: []
})

// Period type options
const periodTypeOptions = computed(() => [
  { label: t('operation.sales.periodTypeMonthly'), value: 'MONTHLY' },
  { label: t('operation.sales.periodTypeDaily'), value: 'DAILY' }
])

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    status: null,
    reportMonth: null,
    periodType: 'MONTHLY'
  }
})

const formRules = computed(() => ({
  contractId: [
    { required: true, message: t('operation.sales.contractRequired'), trigger: 'change' }
  ],
  reportDate: [
    { required: true, message: t('operation.sales.reportMonthRequired'), trigger: 'change' }
  ],
  salesAmount: [
    { required: true, message: t('operation.sales.salesAmountRequired'), trigger: 'blur' }
  ]
}))

const rejectRules = computed(() => ({
  rejectReason: [
    { required: true, message: t('operation.sales.rejectReasonRequired'), trigger: 'blur' }
  ]
}))

const { queryParams, form } = toRefs(data)

// --- Helper functions ---

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

function formatAmount(amount) {
  if (amount == null) return '-'
  return Number(amount).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function getStatusLabel(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.label : status || '-'
}

function getStatusTagType(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.type : 'info'
}

// --- Load options ---

function searchContracts(keyword) {
  contractLoading.value = true
  getActiveContractList(keyword).then(res => {
    contractOptions.value = res.data || []
  }).catch(() => {
    contractOptions.value = []
  }).finally(() => {
    contractLoading.value = false
  })
}

function handleContractChange(contractId) {
  if (!contractId) {
    selectedContract.value = null
    form.value.merchantId = null
    form.value.shopId = null
    return
  }
  const contract = contractOptions.value.find(c => c.id === contractId)
  if (contract) {
    selectedContract.value = contract
    form.value.merchantId = contract.merchantId
    form.value.shopId = contract.assetId
  }
}

function loadStatistics() {
  getSalesReportStatistics({ reportMonth: queryParams.value.reportMonth }).then(res => {
    statistics.value = res.data || {}
  }).catch(() => {})
}

// File upload handlers
function handleFileUploadSuccess(response, file) {
  if (response.code === 200) {
    form.value.attachments.push({
      name: file.name,
      url: response.data.url
    })
  }
}

function handleFileRemove(file) {
  const index = form.value.attachments.findIndex(item => item.url === file.response?.data?.url || item.url === file.url)
  if (index > -1) {
    form.value.attachments.splice(index, 1)
  }
}

function handlePreviewFile(file) {
  if (file.url) {
    window.open(file.url, '_blank')
  }
}

// Open import dialog
function openImportDialog() {
  importDialogVisible.value = true
}

// Get period type label
function getPeriodTypeLabel(periodType) {
  if (periodType === 'DAILY') return t('operation.sales.periodTypeDaily')
  return t('operation.sales.periodTypeMonthly')
}

// Get attachment count
function getAttachmentCount(attachments) {
  if (!attachments) return 0
  try {
    return JSON.parse(attachments).length
  } catch {
    return 0
  }
}

// View attachments
function viewAttachments(row) {
  let attachments = []
  try {
    attachments = JSON.parse(row.attachments || '[]')
  } catch {
    attachments = []
  }
  if (attachments.length > 0) {
    attachments.forEach((file, index) => {
      setTimeout(() => window.open(file.url, '_blank'), index * 200)
    })
  } else {
    ElMessage.info(t('operation.sales.attachments') || '暂无附件')
  }
}

// --- CRUD operations ---

function getList() {
  loading.value = true
  getSalesReportPage(queryParams.value).then(response => {
    reportList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
  loadStatistics()
}

function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.status = null
  queryParams.value.reportMonth = null
  queryParams.value.periodType = 'MONTHLY'
  queryParams.value.page = 1
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
  loadStatistics()
}

function handleSelectionChange(selection) {
  selectedIds.value = selection.map(item => item.id)
}

function handleAdd() {
  form.value = initFormData()
  selectedContract.value = null
  contractOptions.value = []
  searchContracts('')
  formDialogOpen.value = true
  formDialogTitle.value = t('operation.sales.addTitle')
}

function handleEdit(row) {
  const _id = row?.id
  if (!_id) return
  getSalesReportById(_id).then(response => {
    const resData = response.data || {}
    form.value = {
      id: resData.id,
      merchantId: resData.merchantId,
      shopId: resData.shopId,
      contractId: resData.contractId,
      periodType: resData.periodType || 'MONTHLY',
      reportDate: resData.reportDate || resData.reportMonth,
      salesAmount: resData.salesAmount,
      remark: resData.remark,
      attachments: []
    }
    // 设置选中合同信息用于显示
    selectedContract.value = {
      merchantName: resData.merchantName,
      brandName: resData.brandName,
      assetName: resData.shopName
    }
    // 将当前合同加入选项
    if (resData.contractId) {
      contractOptions.value = [{
        id: resData.contractId,
        contractNo: resData.contractNo,
        merchantName: resData.merchantName,
        brandName: resData.brandName,
        assetName: resData.shopName,
        merchantId: resData.merchantId,
        assetId: resData.shopId
      }]
    }
    // Parse attachments if exist
    if (resData.attachments) {
      try {
        form.value.attachments = JSON.parse(resData.attachments)
      } catch {
        form.value.attachments = []
      }
    }
    formDialogOpen.value = true
    formDialogTitle.value = t('operation.sales.editTitle')
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      // 准备提交数据
      const submitData = {
        ...form.value,
        // 根据 periodType 设置 reportMonth，并清理 reportDate
        reportMonth: form.value.periodType === 'DAILY' && form.value.reportDate
          ? form.value.reportDate.substring(0, 7)  // 从 YYYY-MM-DD 提取 YYYY-MM
          : form.value.reportDate,  // 按月时直接使用 YYYY-MM
        // 按月上报时 reportDate 置空（DB列是DATE类型，YYYY-MM格式不合法）
        reportDate: form.value.periodType === 'DAILY' ? form.value.reportDate : null,
        // 将 attachments 数组转为 JSON 字符串
        attachments: form.value.attachments && form.value.attachments.length > 0
          ? JSON.stringify(form.value.attachments)
          : null
      }

      if (form.value.id != null) {
        updateSalesReport(submitData).then(() => {
          ElMessage.success(t('operation.sales.updateSuccess'))
          formDialogOpen.value = false
          getList()
          loadStatistics()
        })
      } else {
        submitSalesReport(submitData).then(() => {
          ElMessage.success(t('operation.sales.submitSuccess'))
          formDialogOpen.value = false
          getList()
          loadStatistics()
        })
      }
    }
  })
}

function handleViewDetail(row) {
  const _id = row?.id
  if (!_id) return
  getSalesReportById(_id).then(response => {
    detailData.value = response.data || {}
    detailOpen.value = true
  })
}

// --- Audit operations ---

function handleApprove(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.sales.approveConfirm'), t('operation.sales.approveConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'info'
  }).then(() => {
    return approveSalesReport(_id)
  }).then(() => {
    ElMessage.success(t('operation.sales.approveSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function handleSalesCommand(cmd, row) {
  switch (cmd) {
    case 'reject':
      handleReject(row)
      break
    case 'withdraw':
      handleWithdraw(row)
      break
  }
}

function handleReject(row) {
  rejectingId.value = row?.id
  rejectForm.value = { rejectReason: '' }
  rejectOpen.value = true
}

function submitReject() {
  rejectFormRef.value.validate(valid => {
    if (valid) {
      rejectSalesReport(rejectingId.value, rejectForm.value).then(() => {
        ElMessage.success(t('operation.sales.rejectSuccess'))
        rejectOpen.value = false
        getList()
        loadStatistics()
      })
    }
  })
}

function handleWithdraw(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.sales.withdrawConfirm'), t('operation.sales.withdrawConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return withdrawSalesReport(_id)
  }).then(() => {
    ElMessage.success(t('operation.sales.withdrawSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function handleBatchApprove() {
  if (selectedIds.value.length === 0) {
    ElMessage.warning(t('operation.sales.selectRecords'))
    return
  }
  ElMessageBox.confirm(
    t('operation.sales.batchApproveConfirm', { count: selectedIds.value.length }),
    t('operation.sales.batchApproveConfirmTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'info'
    }
  ).then(() => {
    return batchApproveSalesReport({ ids: selectedIds.value })
  }).then(() => {
    ElMessage.success(t('operation.sales.batchApproveSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

// --- Init ---

onMounted(() => {
  getList()
  loadStatistics()
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
.dialog-footer {
  text-align: right;
}

/* 统计卡片样式 */
.stat-cards {
  margin-bottom: 20px;
}
.stat-card {
  border-radius: 8px;
}
.stat-card__content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-card__info {
  display: flex;
  flex-direction: column;
}
.stat-card__label {
  font-size: 14px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
.stat-card__value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1;
}
.stat-card__icon {
  color: var(--text-placeholder);
}
.stat-card--warning .stat-card__value { color: #e6a23c; }
.stat-card--warning .stat-card__icon { color: #e6a23c; }
.stat-card--success .stat-card__value { color: #67c23a; }
.stat-card--success .stat-card__icon { color: #67c23a; }
.stat-card--danger .stat-card__value { color: #f56c6c; }
.stat-card--danger .stat-card__icon { color: #f56c6c; }
.stat-card--info .stat-card__value { color: var(--text-secondary); }
.stat-card--info .stat-card__icon { color: var(--text-secondary); }

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
</style>
