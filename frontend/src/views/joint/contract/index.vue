<template>
  <div class="page-container">
    <!-- 列表模式 -->
    <div v-if="!showForm">
      <!-- 搜索表单 -->
      <el-card shadow="never">
        <SearchForm
          :merchant-options="merchantOptions"
          @search="handleSearch"
          @reset="handleReset"
        />
      </el-card>

      <!-- 数据表格 -->
      <DataTable
        :table-data="tableData"
        :loading="loading"
        :total="total"
        @add="handleAdd"
        @view="handleView"
        @edit="handleEdit"
        @delete="handleDelete"
        @submit="handleSubmitApproval"
        @withdraw="handleWithdraw"
        @renew="handleRenew"
        @change="handleChange"
        @terminate="handleTerminate"
        @page-change="handlePageChange"
      />
    </div>

    <!-- 表单模式 -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="form-header">
            <div class="header-left">
              <el-button @click="handleBack">
                <ArrowLeft :size="14" />
                {{ t('joint.contract.backToList') }}
              </el-button>
              <span class="contract-no" v-if="formData.contractNo">{{ formData.contractNo }}</span>
              <el-tag v-if="formData.status" :type="getStatusType(formData.status).type" size="small">
                {{ getStatusType(formData.status).label }}
              </el-tag>
              <el-tag v-if="formData.contractType && formData.contractType !== 'NEW'" type="warning" size="small">
                {{ getContractTypeLabel(formData.contractType) }}
              </el-tag>
            </div>
            <div class="header-actions">
              <template v-if="!isEditing">
                <el-button type="primary" @click="isEditing = true" v-if="formData.status === 'DRAFT'" v-hasPermi="['joint:contract:edit']">
                  <Pencil :size="14" />
                  {{ t('joint.contract.edit') }}
                </el-button>
                <el-button type="success" @click="handleSubmitApproval(formData)" v-if="formData.status === 'DRAFT'" v-hasPermi="['joint:contract:submit']">
                  <Send :size="14" />
                  {{ t('joint.contract.submitApproval') }}
                </el-button>
                <el-button type="success" @click="showApprovalDialog = true" v-if="approvalTaskId && formData.status === 'PENDING'">
                  <CheckCircle :size="14" />
                  {{ t('joint.contract.approve') }}
                </el-button>
              </template>
              <template v-else>
                <el-button @click="handleCancelEdit">{{ t('joint.contract.cancel') }}</el-button>
                <el-button type="primary" @click="handleSave" :loading="saving">
                  <Save :size="14" />
                  {{ t('joint.contract.save') }}
                </el-button>
              </template>
            </div>
          </div>
        </template>

        <el-form :model="formData" label-width="100px">
        <el-tabs v-model="activeTab">
          <el-tab-pane :label="t('joint.contract.tabBasic')" name="basic">
            <BasicInfoTab
              ref="basicInfoRef"
              :form-data="formData"
              :is-editing="isEditing"
              :merchant-options="merchantOptions"
              :brand-options="brandOptions"
              :asset-options="assetOptions"
              :sign-company-options="signCompanyOptions"
              :loading-merchants="loadingMerchants"
              :loading-brands="loadingBrands"
              :loading-assets="loadingAssets"
              :loading-sign-companies="loadingSignCompanies"
            />
          </el-tab-pane>
          <el-tab-pane :label="t('joint.contract.tabSettlement')" name="settlement">
            <SettlementTab
              ref="settlementRef"
              :contract-id="formData.id"
              :form-data="formData"
              :is-editing="isEditing"
            />
          </el-tab-pane>
          <el-tab-pane :label="t('joint.contract.tabFee')" name="fee">
            <FeeTab
              ref="feeRef"
              :contract-id="formData.id"
              :form-data="formData"
              :is-editing="isEditing"
              :sign-company-options="signCompanyOptions"
              :org-id="formData.orgId"
            />
          </el-tab-pane>
          <el-tab-pane :label="t('joint.contract.tabTerms')" name="terms">
            <ContractTermsTab
              :form-data="formData"
              :is-editing="isEditing"
            />
          </el-tab-pane>
          <el-tab-pane :label="t('joint.contract.tabProduct')" name="product">
            <ProductBindingTab
              ref="productBindingRef"
              :contract-id="formData.id"
              :form-data="formData"
              :is-editing="isEditing"
            />
          </el-tab-pane>
        </el-tabs>
        </el-form>
      </el-card>

      <!-- 审批对话框 -->
      <ApprovalForm
        v-model="showApprovalDialog"
        :task-id="approvalTaskId"
        task-name="联营合同审批"
        @success="handleApprovalSuccess"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getContractPage,
  getContractDetail,
  createContract,
  updateContract,
  deleteContract,
  submitForApproval,
  withdrawContract,
  renewContract,
  changeContract,
  terminateContract
} from '@/api/joint/contract'
import { getMerchantList } from '@/api/merchant/info'
import { getBrandsByScene } from '@/api/merchant/brand'
import { getShopList } from '@/api/asset/shop'
import { getAvailableSignCompanies } from '@/api/system/signCompany'
import { getMyTodoByBusiness } from '@/api/workflow/task'
import ApprovalForm from '@/components/workflow/ApprovalForm.vue'
import SearchForm from './components/SearchForm.vue'
import DataTable from './components/DataTable.vue'
import BasicInfoTab from './components/BasicInfoTab.vue'
import SettlementTab from './components/SettlementTab.vue'
import FeeTab from './components/FeeTab.vue'
import ContractTermsTab from './components/ContractTermsTab.vue'
import ProductBindingTab from './components/ProductBindingTab.vue'

const route = useRoute()
const { t } = useI18n()

// ==================== 列表相关 ====================
const loading = ref(false)
const total = ref(0)
const tableData = ref([])
const showForm = ref(false)
const isEditing = ref(false)
const saving = ref(false)
const activeTab = ref('basic')
const approvalTaskId = ref(null)
const showApprovalDialog = ref(false)

// 审批成功回调
const handleApprovalSuccess = () => {
  showApprovalDialog.value = false
  approvalTaskId.value = null
  // 刷新详情
  if (formData.value.id) {
    handleView({ id: formData.value.id })
  }
  getList()
}

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20
})

const getList = async () => {
  loading.value = true
  try {
    const res = await getContractPage(queryParams)
    tableData.value = res.data?.list || res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error('获取合同列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = (params) => {
  Object.assign(queryParams, params)
  queryParams.pageNum = 1
  getList()
}

const handleReset = () => {
  queryParams.keyword = ''
  queryParams.contractStatus = ''
  queryParams.contractType = ''
  queryParams.merchantId = null
  queryParams.pageNum = 1
  getList()
}

const handlePageChange = ({ page, size }) => {
  queryParams.pageNum = page
  queryParams.pageSize = size
  getList()
}

// ==================== 下拉选项 ====================
const merchantOptions = ref([])
const brandOptions = ref([])
const assetOptions = ref([])
const signCompanyOptions = ref([])
const loadingMerchants = ref(false)
const loadingBrands = ref(false)
const loadingAssets = ref(false)
const loadingSignCompanies = ref(false)

const loadDropdowns = async () => {
  loadingMerchants.value = true
  loadingBrands.value = true
  loadingAssets.value = true
  loadingSignCompanies.value = true
  try {
    const [merchantsRes, brandsRes, assetsRes, companiesRes] = await Promise.all([
      getMerchantList({ status: 'NORMAL' }).catch(() => ({ data: [] })),
      getBrandsByScene('CONTRACT').catch(() => ({ data: [] })),
      getShopList({ status: 'AVAILABLE' }).catch(() => ({ data: [] })),
      getAvailableSignCompanies().catch(() => ({ data: [] }))
    ])
    merchantOptions.value = merchantsRes.data || []
    brandOptions.value = brandsRes.data || []
    assetOptions.value = assetsRes.data || []
    signCompanyOptions.value = companiesRes.data || []
  } catch (error) {
    console.error('加载下拉选项失败:', error)
  } finally {
    loadingMerchants.value = false
    loadingBrands.value = false
    loadingAssets.value = false
    loadingSignCompanies.value = false
  }
}

// ==================== 表单数据 ====================
const defaultFormData = () => ({
  id: null,
  contractNo: '',
  manualNo: '',
  merchantId: null,
  merchantName: '',
  businessType: '',
  mainBrand: '',
  mainBrandId: null,
  allBrands: [],
  brandIds: [],
  shopIds: [],
  shopNames: [],
  totalArea: 0,
  startDate: '',
  endDate: '',
  decorationStartDate: '',
  decorationEndDate: '',
  openingDate: '',
  signDepartment: '',
  signUserName: '',
  signUserId: null,
  signDate: '',
  signCompany: '',
  signCompanyIds: [],
  orgId: null,
  settlementMode: 'COMMISSION',
  settlementDay: 31,
  advanceSettlementDays: [],
  defaultCommissionRate: 15,
  feeBearer: 'MERCHANT',
  specialTerms: '',
  attachments: '',
  status: 'DRAFT',
  contractType: 'NEW',
  sourceContractId: null,
  remark: ''
})

const formData = ref(defaultFormData())
const originalFormData = ref(null)

const formTitle = computed(() => {
  if (!formData.value.id) return t('joint.contract.addTitle')
  if (formData.value.contractType === 'RENEW') return t('joint.contract.renewTitle')
  if (formData.value.contractType === 'CHANGE') return t('joint.contract.changeTitle')
  if (isEditing.value) return t('joint.contract.editTitle')
  return t('joint.contract.detailTitle')
})

// ==================== 表单操作 ====================
const settlementRef = ref(null)
const feeRef = ref(null)
const basicInfoRef = ref(null)
const productBindingRef = ref(null)

const handleAdd = async () => {
  formData.value = defaultFormData()
  isEditing.value = true
  activeTab.value = 'basic'
  showForm.value = true
  await loadDropdowns()
}

const handleView = async (row) => {
  try {
    const res = await getContractDetail(row.id)
    const data = res.data || {}
    // Ensure array fields are always arrays (backend may return string or null)
    // brand_ids / shop_ids / sign_company_ids stored as JSON array string like [1,2]
    const parseJsonArray = (val) => {
      if (Array.isArray(val)) return val
      if (typeof val === 'string' && val.startsWith('[')) {
        try { return JSON.parse(val) } catch { return val ? [val] : [] }
      }
      return val ? [val] : []
    }
    const ensureArray = (val) => Array.isArray(val) ? val : (val ? [val] : [])
    data.brandIds = parseJsonArray(data.brandIds)
    data.shopIds = parseJsonArray(data.shopIds)
    data.shopNames = ensureArray(data.shopNames)
    data.signCompanyIds = parseJsonArray(data.signCompanyIds)
    // Map advanceSettlementDayList → advanceSettlementDays array for multi-select
    if (Array.isArray(data.advanceSettlementDayList)) {
      data.advanceSettlementDays = data.advanceSettlementDayList
    } else {
      data.advanceSettlementDays = []
    }
    formData.value = { ...defaultFormData(), ...data }
    originalFormData.value = JSON.parse(JSON.stringify(formData.value))
    isEditing.value = false
    activeTab.value = 'basic'
    showForm.value = true
    await loadDropdowns()

    // 查询当前用户是否有该合同的待办审批任务
    if (data.status === 'PENDING' && data.workflowInstanceId) {
      try {
        let todoBizType = 'JOINT_CONTRACT_NEW'
        if (data.contractType === 'RENEW') {
          todoBizType = 'JOINT_CONTRACT_RENEW'
        } else if (data.contractType === 'CHANGE') {
          todoBizType = 'JOINT_CONTRACT_CHANGE'
        }
        const taskRes = await getMyTodoByBusiness({ businessType: todoBizType, businessId: row.id })
        if (taskRes.data) {
          approvalTaskId.value = taskRes.data
        }
      } catch (e) {
        // ignore - 无权限或无待办
      }
    }
  } catch (error) {
    ElMessage.error(t('joint.contract.loadDetailFailed'))
  }
}

const handleEdit = async (row) => {
  await handleView(row)
  isEditing.value = true
}

const handleBack = () => {
  showForm.value = false
  formData.value = defaultFormData()
  originalFormData.value = null
  getList()
}

const handleCancelEdit = () => {
  if (originalFormData.value) {
    formData.value = JSON.parse(JSON.stringify(originalFormData.value))
  }
  isEditing.value = false
}

const handleSave = async () => {
  saving.value = true
  try {
    // Validate basic info tab
    if (basicInfoRef.value) {
      await basicInfoRef.value.validate()
    }

    // Collect tab data into formData before saving
    const submitData = { ...formData.value }

    // Convert advanceSettlementDays array → comma string for backend
    if (Array.isArray(submitData.advanceSettlementDays)) {
      submitData.advanceSettlementDays = submitData.advanceSettlementDays.join(',')
    }

    // Collect settlement tab data (periods + rates)
    if (settlementRef.value) {
      if (settlementRef.value.periodData) {
        submitData.guaranteePeriods = settlementRef.value.periodData
      }
      if (settlementRef.value.rateData) {
        submitData.commissionRates = settlementRef.value.rateData
      }
    }

    // Collect fee tab data (deposits + fee items + payment fees)
    if (feeRef.value) {
      if (feeRef.value.depositData) {
        submitData.deposits = feeRef.value.depositData
      }
      if (feeRef.value.feeData) {
        submitData.feeItems = feeRef.value.feeData
      }
      if (feeRef.value.paymentFeeData) {
        submitData.paymentFees = feeRef.value.paymentFeeData
      }
    }

    let contractId = submitData.id
    if (contractId) {
      await updateContract(submitData)
    } else {
      const res = await createContract(submitData)
      contractId = res.data
      submitData.id = contractId
    }

    ElMessage.success(t('joint.contract.saveSuccess'))

    // Reload detail to get server-generated data
    const res = await getContractDetail(contractId)
    const detailData = res.data || {}
    const parseJsonArray = (val) => {
      if (Array.isArray(val)) return val
      if (typeof val === 'string' && val.startsWith('[')) {
        try { return JSON.parse(val) } catch { return val ? [val] : [] }
      }
      return val ? [val] : []
    }
    const ensureArray = (val) => Array.isArray(val) ? val : (val ? [val] : [])
    detailData.brandIds = parseJsonArray(detailData.brandIds)
    detailData.shopIds = parseJsonArray(detailData.shopIds)
    detailData.shopNames = ensureArray(detailData.shopNames)
    detailData.signCompanyIds = parseJsonArray(detailData.signCompanyIds)
    // Map advanceSettlementDayList → advanceSettlementDays array for multi-select
    if (Array.isArray(detailData.advanceSettlementDayList)) {
      detailData.advanceSettlementDays = detailData.advanceSettlementDayList
    } else {
      detailData.advanceSettlementDays = []
    }
    formData.value = { ...defaultFormData(), ...detailData }
    originalFormData.value = JSON.parse(JSON.stringify(formData.value))
    isEditing.value = false
  } finally {
    saving.value = false
  }
}

// ==================== 合同操作 ====================
const handleSubmitApproval = async (row) => {
  const id = row?.id || formData.value.id
  if (!id) return
  try {
    await ElMessageBox.confirm(t('joint.contract.submitConfirm'), t('joint.contract.submitApproval'), { type: 'warning' })
    await submitForApproval(id)
    ElMessage.success(t('joint.contract.submitSuccess'))
    if (showForm.value) {
      formData.value.status = 'PENDING'
      originalFormData.value = JSON.parse(JSON.stringify(formData.value))
      isEditing.value = false
    }
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || t('common.operationFailed'))
  }
}

const handleWithdraw = async (row) => {
  try {
    await ElMessageBox.confirm(t('joint.contract.withdrawConfirm'), t('joint.contract.withdrawApproval'), { type: 'warning' })
    await withdrawContract(row.id)
    ElMessage.success(t('joint.contract.withdrawSuccess'))
    if (showForm.value) {
      formData.value.status = 'DRAFT'
      originalFormData.value = JSON.parse(JSON.stringify(formData.value))
      isEditing.value = true
    }
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || t('common.operationFailed'))
  }
}

const handleRenew = async (row) => {
  try {
    await ElMessageBox.confirm(t('joint.contract.renewConfirm', { no: row.contractNo }), t('joint.contract.renew'), { type: 'info' })
    const res = await renewContract(row.id, {})
    const newId = res.data
    ElMessage.success(t('joint.contract.renewSuccess'))
    await handleView({ id: newId })
    isEditing.value = true
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || t('common.operationFailed'))
  }
}

const handleChange = async (row) => {
  try {
    await ElMessageBox.confirm(t('joint.contract.changeConfirm', { no: row.contractNo }), t('joint.contract.change'), { type: 'info' })
    const res = await changeContract(row.id, {})
    const newId = res.data
    ElMessage.success(t('joint.contract.changeSuccess'))
    await handleView({ id: newId })
    isEditing.value = true
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || t('common.operationFailed'))
  }
}

const handleTerminate = async (row) => {
  try {
    const { value: reason } = await ElMessageBox.prompt(t('joint.contract.terminateReason'), t('joint.contract.terminateTitle'), {
      confirmButtonText: t('joint.contract.terminateConfirm'),
      cancelButtonText: t('joint.contract.cancel'),
      inputType: 'textarea',
      inputPlaceholder: t('joint.contract.terminateReasonPlaceholder'),
      inputValidator: (val) => val ? true : t('joint.contract.terminateReasonRequired')
    })
    await terminateContract(row.id, reason)
    ElMessage.success(t('joint.contract.terminateSuccess'))
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || t('common.operationFailed'))
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(t('joint.contract.deleteConfirm', { no: row.contractNo }), t('common.confirmDelete'), { type: 'warning' })
    await deleteContract(row.id)
    ElMessage.success(t('joint.contract.deleteSuccess'))
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(t('common.deleteFailed'))
  }
}

// ==================== 辅助函数 ====================
const getStatusType = (status) => {
  const map = {
    'DRAFT': { type: 'info', label: t('joint.contract.statusDraft') },
    'PENDING': { type: 'warning', label: t('joint.contract.statusPending') },
    'EFFECTIVE': { type: 'success', label: t('joint.contract.statusEffective') },
    'EXPIRED': { type: 'danger', label: t('joint.contract.statusExpired') },
    'TERMINATED': { type: 'danger', label: t('joint.contract.statusTerminated') }
  }
  return map[status] || { type: 'info', label: status || '-' }
}

const getContractTypeLabel = (type) => {
  const map = {
    'NEW': t('joint.contract.typeNew'),
    'RENEW': t('joint.contract.typeRenew'),
    'CHANGE': t('joint.contract.typeChange')
  }
  return map[type] || type || ''
}

onMounted(async () => {
  await getList()
  // If navigated with ?id=xxx, auto-open detail view
  const id = route.query.id
  const taskId = route.query.taskId
  if (taskId) {
    approvalTaskId.value = taskId
  }
  if (id) {
    handleView({ id })
  }
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 0;
}

.form-page {
  .form-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .contract-no {
        font-size: 15px;
        font-weight: 600;
        color: var(--text-primary);
      }
    }

    .header-actions {
      display: flex;
      gap: 8px;
    }
  }
}
</style>
