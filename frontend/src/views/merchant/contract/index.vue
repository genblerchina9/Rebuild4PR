<template>
  <div class="page-container">
    <!-- 列表模式 -->
    <div v-if="!showForm">
      <SearchForm :merchant-options="merchantOptions" @search="handleSearch" @reset="handleReset" />
      <DataTable
        :table-data="tableData"
        :loading="loading"
        :total="total"
        @add="handleAdd"
        @view="handleView"
        @edit="handleEdit"
        @delete="handleDelete"
        @page-change="handlePageChange"
        @create-from-intention="handleCreateFromIntention"
        @renew="handleRenew"
        @amend="handleAmend"
        @terminate="handleInitTermination"
        @history="handleHistory"
      />
      <IntentionSelectDialog ref="intentionDialogRef" @success="handleIntentionSuccess" />
    </div>

    <!-- 表单模式 -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <div class="header-left">
              <el-button :icon="ArrowLeft" @click="handleBackToList">{{ t('merchant.contract.backToList') }}</el-button>
              <span class="contract-no" v-if="formData.contractNo">{{ formData.contractNo }}</span>
              <el-tag v-if="formData.contractStatus" :type="getStatusType(formData.contractStatus)" size="small">
                {{ getStatusLabel(formData.contractStatus) }}
              </el-tag>
            </div>
            <div class="header-actions">
              <!-- 查看模式 -->
              <template v-if="!isEditing">
                <el-button
                  @click="handlePrintContract"
                >
                  <Printer :size="14" style="margin-right: 4px" />
                  打印合同
                </el-button>
                <el-button
                  type="primary"
                  @click="isEditing = true"
                  v-if="formData.contractStatus === 'DRAFT'"
                  v-hasPermi="['merchant:contract:edit']"
                >{{ t('common.edit') }}</el-button>
                <el-button
                  type="success"
                  :loading="submittingApproval"
                  @click="handleSubmitApproval"
                  v-if="formData.contractStatus === 'DRAFT'"
                  v-hasPermi="['merchant:contract:submit']"
                >{{ t('merchant.contract.submitApproval') }}</el-button>
                <el-button
                  type="warning"
                  @click="handleWithdrawApproval"
                  v-if="formData.contractStatus === 'PENDING' && formData.approvalInstanceId && !approvalTaskId && isProcessInitiator"
                  v-hasPermi="['merchant:contract:submit']"
                >{{ t('merchant.contract.withdrawApproval') }}</el-button>
                <el-button
                  type="success"
                  @click="showApprovalDialog = true"
                  v-if="approvalTaskId && formData.contractStatus === 'PENDING'"
                >{{ t('merchant.contract.approve') }}</el-button>
                <el-button
                  type="warning"
                  @click="handleRenew(formData)"
                  v-if="['ACTIVE', 'EXPIRED'].includes(formData.contractStatus)"
                  v-hasPermi="['merchant:contract:renew']"
                >{{ t('merchant.contract.renew') }}</el-button>
                <el-button
                  @click="handleAmend(formData)"
                  v-if="formData.contractStatus === 'ACTIVE'"
                  v-hasPermi="['merchant:contract:change']"
                >{{ t('merchant.contract.amend') }}</el-button>
                <el-button
                  type="danger"
                  @click="handleInitTermination"
                  v-if="formData.contractStatus === 'ACTIVE'"
                  v-hasPermi="['merchant:contract:terminate']"
                >{{ t('merchant.termination.initTermination') }}</el-button>
              </template>
              <!-- 编辑模式 -->
              <template v-else>
                <el-button @click="handleCancel">{{ t('merchant.contract.revoke') }}</el-button>
                <el-button type="primary" :loading="saving" @click="handleSave">{{ t('common.save') }}</el-button>
              </template>
            </div>
          </div>
        </template>

        <!-- 续签对比横幅 -->
        <RenewalCompare
          v-if="formData.contractType === 'RENEWAL' && formData.parentContractId"
          :compare-data="renewalCompareData"
          :loading="renewalCompareLoading"
          @load="handleLoadCompare"
        />

        <el-form
          ref="formRef"
          :model="formData"
          :rules="formRules"
          label-width="100px"
        >
          <el-tabs v-model="activeTab">
            <el-tab-pane :label="t('merchant.contract.tabBasic')" name="basic">
              <BasicInfo
                :form-data="formData"
                :is-editing="isEditing"
                :is-amendment="isAmendment"
                :original-contract-end="originalContractEnd"

                :merchant-options="merchantOptions"
                :brand-options="brandOptions"
                :asset-options="assetOptions"
                :dept-options="deptOptions"
                :sign-person-options="signPersonOptions"
                :sign-company-options="signCompanyOptions"
                :loading-merchants="loadingMerchants"
                :loading-brands="loadingBrands"
                :loading-assets="loadingAssets"
                :loading-depts="loadingDepts"
                :loading-sign-persons="loadingSignPersons"
                :loading-sign-companies="loadingSignCompanies"
                @dept-change="handleDeptChange"
                @sign-person-change="handleSignPersonChange"
                @asset-type-change="handleAssetTypeChange"
              />
            </el-tab-pane>
            <el-tab-pane :label="t('merchant.contract.tabRent')" name="rent">
              <PeriodConfig
                ref="periodConfigRef"
                :contract-id="formData.id"
                :form-data="formData"
                :is-editing="isEditing"
                :sign-company-options="signCompanyOptions"
              />
            </el-tab-pane>
            <el-tab-pane :label="t('merchant.contract.monthlyFee.tabTitle')" name="monthlyFee">
              <MonthlyFeeTable
                ref="monthlyFeeRef"
                :contract-id="formData.id"
                :form-data="formData"
                :periods="periodConfigRef?.periods || []"
                :is-editing="isEditing"
                :before-generate="handleBeforeGenerate"
              />
            </el-tab-pane>
            <el-tab-pane :label="t('merchant.paymentPlan.title')" name="paymentPlan">
              <PaymentPlanTable
                ref="paymentPlanRef"
                :contract-id="formData.id"
              />
            </el-tab-pane>
            <el-tab-pane :label="t('merchant.contract.tabTerms')" name="terms">
              <ContractTerms :form-data="formData" :is-editing="isEditing" />
            </el-tab-pane>
            <el-tab-pane
              v-if="['ACTIVE', 'PENDING_EFFECTIVE'].includes(formData.contractStatus)"
              :label="t('merchant.contract.amendment')"
              name="amendment"
              lazy
            >
              <AmendmentPanel
                :contract-id="formData.id"
                :contract-status="formData.contractStatus"
                :contract-data="formData"
                @refresh="handleRefreshDetail"
              />
            </el-tab-pane>
            <el-tab-pane
              v-if="['ACTIVE', 'PENDING_EFFECTIVE', 'ARCHIVED', 'EXPIRED'].includes(formData.contractStatus)"
              :label="t('merchant.contract.history')"
              name="history"
              lazy
            >
              <HistoryPanel
                :contract-id="formData.id"
                @view-contract="handleViewChainContract"
              />
            </el-tab-pane>
            <el-tab-pane
              v-if="formData.approvalInstanceId"
              :label="t('merchant.contract.tabApprovalHistory')"
              name="approvalHistory"
              lazy
            >
              <ApprovalHistory :records="approvalRecords" :process-instance-id="formData.approvalInstanceId" />
            </el-tab-pane>
            <el-tab-pane
              v-if="['ACTIVE', 'TERMINATING', 'TERMINATED'].includes(formData.contractStatus)"
              :label="t('merchant.termination.tabTitle')"
              name="termination"
              lazy
            >
              <TerminationPanel
                ref="terminationPanelRef"
                :contract-id="formData.id"
                @refresh="handleRefreshDetail"
              />
            </el-tab-pane>
          </el-tabs>
        </el-form>
      </el-card>

      <!-- 审批对话框 -->
      <ApprovalForm
        v-model="showApprovalDialog"
        :task-id="approvalTaskId"
        task-name="合同审批"
        @success="handleApprovalSuccess"
      />

      <!-- 退场对话框 -->
      <TerminationDialog ref="terminationDialogRef" @success="handleTerminationCreated" />

      <!-- 合同打印预览 -->
      <PrintPreviewDialog
        v-model:visible="printPreviewVisible"
        title="招商租赁合同"
      >
        <HiprintRenderer
          v-if="printPreviewVisible && contractPrint.hasCustomTemplate.value"
          :template-json="contractPrint.customTemplate.value"
          :print-data="contractPrintData"
        />
        <ContractPrintTemplate
          v-else-if="printPreviewVisible"
          :contract-data="formData"
          :payment-plans="printPaymentPlans"
        />
      </PrintPreviewDialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
import { getContractPage, getContractDetail, createContract, updateContract, deleteContract, submitForApproval, renewContract, getRenewalCompare } from '@/api/merchant/contract'
import { contractPeriodApi } from '@/api/merchant/contractPeriod'
import { getMerchantList } from '@/api/merchant/info'
import { getShopList } from '@/api/asset/shop'
import { getAssetsByType } from '@/api/merchant/contract'
import { getDeptTree } from '@/api/dept'
import { getAvailableSignCompanies } from '@/api/system/signCompany'
import { getApprovalRecords, getInstanceById } from '@/api/workflow/instance'
import { submitWithWorkflow } from '@/utils/workflowIntegration'
import { withdrawProcess } from '@/api/workflow/instance'
import { getMyTodoByBusiness } from '@/api/workflow/task'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/system/user'
import SearchForm from './components/SearchForm.vue'
import DataTable from './components/DataTable.vue'
import IntentionSelectDialog from './components/IntentionSelectDialog.vue'
import RenewalCompare from './components/RenewalCompare.vue'
import AmendmentPanel from './components/AmendmentPanel.vue'
import HistoryPanel from './components/HistoryPanel.vue'
import TerminationPanel from './components/TerminationPanel.vue'
import TerminationDialog from './components/dialogs/TerminationDialog.vue'
import BasicInfo from './components/BasicInfo.vue'
import ContractTerms from './components/ContractTerms.vue'
import { PeriodConfig } from './components/period'
import MonthlyFeeTable from './components/MonthlyFeeTable.vue'
import PaymentPlanTable from './components/PaymentPlanTable.vue'
import ApprovalHistory from '@/components/workflow/ApprovalHistory.vue'
import ApprovalForm from '@/components/workflow/ApprovalForm.vue'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import ContractPrintTemplate from '@/components/PrintPreview/templates/ContractPrintTemplate.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// ==================== 列表状态 ====================
const showForm = ref(false)
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const queryParams = reactive({
  page: 1,
  size: 20,
  keyword: '',
  contractStatus: '',
  contractType: '',
  merchantId: null,
  assetType: ''
})

// ==================== 表单状态 ====================
const formRef = ref()
const periodConfigRef = ref()
const monthlyFeeRef = ref()
const intentionDialogRef = ref()
const terminationDialogRef = ref()
const terminationPanelRef = ref()
const activeTab = ref('basic')
const isEditing = ref(false)
const saving = ref(false)
const submittingApproval = ref(false)
const isAmendment = computed(() => formData.value.contractType === 'AMENDMENT')
const originalContractEnd = computed(() => formData.value.originalContractEnd || null)
const selectedId = ref(null)
const approvalRecords = ref([])
const approvalTaskId = ref(null)
const isProcessInitiator = ref(false)
const showApprovalDialog = ref(false)
const renewalCompareData = ref(null)
const renewalCompareLoading = ref(false)

const merchantOptions = ref([])
const brandOptions = ref([])
const assetOptions = ref([])
const deptOptions = ref([])
const signPersonOptions = ref([])
const signCompanyOptions = ref([])
const loadingMerchants = ref(false)
const loadingBrands = ref(false)
const loadingAssets = ref(false)
const loadingDepts = ref(false)
const loadingSignPersons = ref(false)
const loadingSignCompanies = ref(false)

const defaultFormData = () => ({
  id: null,
  contractNo: '',
  manualContractNo: '',
  orgId: null,
  deptId: null,
  deptName: '',
  signPerson: '',
  signPersonId: null,
  merchantId: null,
  brandId: null,
  brandIds: [],
  mainBrandId: null,
  signDate: null,
  signCompany: '',
  signCompanyIds: [],
  assetId: null,
  assetIds: [],
  assetType: 'SHOP',
  assetName: '',
  leaseArea: null,
  contractStart: null,
  contractEnd: null,
  renovationStart: null,
  renovationEnd: null,
  openingDate: null,
  paymentCollectionType: 'UNIFIED',
  salesCollectionMethod: null,
  businessType: null,
  splitType: 'NATURAL_YEAR',
  rentCalculation: 'FIXED',
  standardRent: null,
  commissionRate: null,
  guaranteedAmount: null,
  managementFee: null,
  promotionFund: null,
  rentFreePeriod: 0,
  operationFreePeriod: 0,
  annualIncreaseRate: null,
  increaseCycle: null,
  depositAmount: null,
  depositMonths: null,
  paymentMethod: 'MONTHLY',
  contractStatus: 'DRAFT',
  approvalStatus: null,
  approvalInstanceId: null,
  specialTerms: '',
  attachments: '[]',
  remark: '',
  intentionId: null,
  policyId: null
})

const formData = ref(defaultFormData())

// 多选数据转换：后端字符串 → 前端数组
const populateMultiSelectArrays = (data) => {
  // brandIdStr → brandIds
  if (data.brandIdStr) {
    data.brandIds = data.brandIdStr.split(',').filter(Boolean)
  } else if (data.brandId) {
    data.brandIds = [String(data.brandId)]
  }
  // mainBrandId
  if (!data.mainBrandId && data.brandIds?.length > 0) {
    data.mainBrandId = data.brandIds[0]
  }
  // assetIdStr → assetIds
  if (data.assetIdStr) {
    data.assetIds = data.assetIdStr.split(',').filter(Boolean)
  } else if (data.assetId) {
    data.assetIds = [String(data.assetId)]
  }
  // signCompanyIdStr → signCompanyIds
  if (data.signCompanyIdStr) {
    data.signCompanyIds = data.signCompanyIdStr.split(',').filter(Boolean)
  }
  return data
}

const formRules = reactive({
  merchantId: [{ required: true, message: () => t('merchant.contract.merchantRequired'), trigger: 'change' }],
  assetIds: [{
    required: true,
    validator: (rule, value, callback) => {
      if (!value || value.length === 0) {
        callback(new Error(t('merchant.contract.shopRequired')))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }],
  contractStart: [{ required: true, message: () => t('merchant.contract.startDateRequired'), trigger: 'change' }],
  contractEnd: [{ required: true, message: () => t('merchant.contract.endDateRequired'), trigger: 'change' }],
  deptId: [{ required: true, message: () => t('merchant.contract.deptRequired'), trigger: 'change' }],
  signPersonId: [{ required: true, message: () => t('merchant.contract.signPersonRequired'), trigger: 'change' }],
  businessType: [{ required: true, message: () => t('merchant.contract.businessTypeRequired'), trigger: 'change' }],
  categoryId: [{ required: true, message: () => t('merchant.contract.categoryRequired'), trigger: 'change' }],
  salesDeptId: [{ required: true, message: () => t('merchant.contract.salesDeptRequired'), trigger: 'change' }],
  brandIds: [{
    required: true,
    validator: (rule, value, callback) => {
      if (!value || value.length === 0) {
        callback(new Error(t('merchant.contract.brandRequired')))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }],
  signCompanyIds: [{
    required: true,
    validator: (rule, value, callback) => {
      if (!value || value.length === 0) {
        callback(new Error(t('merchant.contract.signCompanyRequired')))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }],
  openingDate: [{ required: true, message: () => t('merchant.contract.openingDateRequired'), trigger: 'change' }]
})

// ==================== 状态映射 ====================
const getStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', ACTIVE: 'success', PENDING_EFFECTIVE: 'warning', TERMINATING: 'warning', EXPIRED: 'info', TERMINATED: 'danger', ARCHIVED: 'info' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.contract.statusDraft'),
    PENDING: t('merchant.contract.statusPending'),
    ACTIVE: t('merchant.contract.statusActive'),
    PENDING_EFFECTIVE: t('merchant.contract.statusPendingEffective'),
    EXPIRED: t('merchant.contract.statusExpired'),
    TERMINATING: t('merchant.termination.statusTerminating'),
    TERMINATED: t('merchant.contract.statusTerminated'),
    ARCHIVED: t('merchant.contract.statusArchived')
  }
  return map[status] || t('common.unknown')
}

// ==================== 列表操作 ====================
const loadData = async () => {
  loading.value = true
  try {
    const res = await getContractPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (e) {
    console.error('加载合同列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = (params) => {
  queryParams.keyword = params.keyword
  queryParams.contractStatus = params.contractStatus
  queryParams.contractType = params.contractType || ''
  queryParams.merchantId = params.merchantId || null
  queryParams.assetType = params.assetType || ''
  queryParams.page = 1
  loadData()
}

const handleReset = () => {
  queryParams.keyword = ''
  queryParams.contractStatus = ''
  queryParams.contractType = ''
  queryParams.merchantId = null
  queryParams.assetType = ''
  queryParams.page = 1
  loadData()
}

const handlePageChange = ({ page, size }) => {
  queryParams.page = page
  queryParams.size = size
  loadData()
}

// ==================== 从意向创建 ====================
const handleCreateFromIntention = () => {
  intentionDialogRef.value?.open()
}

const handleIntentionSuccess = async ({ id }) => {
  if (id) {
    await handleView({ id })
    isEditing.value = true
  }
  loadData()
}

// ==================== 表单操作 ====================
const loadDropdowns = async () => {
  loadingMerchants.value = true
  try {
    const res = await getMerchantList()
    merchantOptions.value = res.data || []
  } catch (e) {
    console.error('加载商户列表失败:', e)
  } finally {
    loadingMerchants.value = false
  }
}

const loadBrands = async () => {
  loadingBrands.value = true
  try {
    const { default: request } = await import('@/utils/request')
    const res = await request({ url: '/merchant/brand/list', method: 'get' })
    brandOptions.value = res.data || []
  } catch (e) {
    console.error('加载品牌列表失败:', e)
    brandOptions.value = []
  } finally {
    loadingBrands.value = false
  }
}

const loadAssets = async (assetType) => {
  loadingAssets.value = true
  try {
    const type = assetType || formData.assetType || 'SHOP'
    const res = await getAssetsByType(type)
    assetOptions.value = res.data || []
  } catch (e) {
    console.error('加载资产列表失败:', e)
  } finally {
    loadingAssets.value = false
  }
}

const handleAssetTypeChange = (assetType) => {
  loadAssets(assetType)
}

const handleDeptChange = (deptId, dept) => {
  // 从部门向上查找 orgId
  if (dept && dept.orgId) {
    formData.value.orgId = dept.orgId
  } else if (deptId) {
    const orgId = findOrgIdFromDept(deptOptions.value, deptId)
    if (orgId) formData.value.orgId = orgId
  }
}

// 从部门树中递归查找部门节点并返回其 orgId，当前节点没有则向上找父节点
const findOrgIdFromDept = (tree, targetId, parentOrgId = null) => {
  if (!tree || !tree.length) return parentOrgId
  for (const node of tree) {
    const currentOrgId = node.orgId || parentOrgId
    if (String(node.id) === String(targetId)) return currentOrgId
    if (node.children && node.children.length) {
      const found = findOrgIdFromDept(node.children, targetId, currentOrgId)
      if (found) return found
    }
  }
  return null
}

const handleSignPersonChange = (userId, user) => {
  // 招商人员变更 - 由 BasicInfo 内部已处理 formData.signPerson
}

const loadDepts = async () => {
  loadingDepts.value = true
  try {
    const orgLevel = Number(userStore.orgLevel)
    const orgId = orgLevel === 2 ? userStore.orgId : undefined
    const res = await getDeptTree(orgId)
    deptOptions.value = res.data || []
  } catch (e) {
    console.error('加载部门列表失败:', e)
  } finally {
    loadingDepts.value = false
  }
}

const loadSignPersons = async () => {
  loadingSignPersons.value = true
  try {
    const res = await userApi.getUserList({ status: 1 })
    // getUserList returns paginated data: {records: [], total: X}
    signPersonOptions.value = res.data?.records || res.data || []
  } catch (e) {
    console.error('加载用户列表失败:', e)
    signPersonOptions.value = []
  } finally {
    loadingSignPersons.value = false
  }
}

const loadSignCompanies = async () => {
  loadingSignCompanies.value = true
  try {
    const res = await getAvailableSignCompanies()
    signCompanyOptions.value = res.data || []
  } catch (e) {
    console.error('加载收费主体列表失败:', e)
  } finally {
    loadingSignCompanies.value = false
  }
}


const handleAdd = () => {
  formData.value = defaultFormData()
  selectedId.value = null
  isEditing.value = true
  activeTab.value = 'basic'
  showForm.value = true
  loadDropdowns()
  loadBrands()
  loadAssets()
  loadDepts()
  loadSignPersons()
  loadSignCompanies()
}

const handleView = async (row) => {
  try {
    const res = await getContractDetail(row.id)
    formData.value = populateMultiSelectArrays({ ...defaultFormData(), ...res.data })
    selectedId.value = row.id
    isEditing.value = false
    activeTab.value = 'basic'
    showForm.value = true
    loadDropdowns()
    loadBrands()
    loadAssets(formData.value.assetType)
    loadDepts()
    loadSignPersons()
    loadSignCompanies()
    // 加载审批记录（如果存在审批流程）
    if (formData.value.approvalInstanceId) {
      loadApprovalRecords()
    }
    // 续签对比数据重置（按需加载）
    renewalCompareData.value = null
    // 重置流程发起人标记
    isProcessInitiator.value = false
    // 自动查询当前用户是否有该合同的待办审批任务 & 是否为流程发起人
    if (formData.value.contractStatus === 'PENDING' && formData.value.approvalInstanceId) {
      try {
        let todoBizType = 'CONTRACT'
        if (formData.value.contractType === 'RENEWAL') {
          todoBizType = 'CONTRACT_RENEWAL'
        } else if (formData.value.contractType === 'AMENDMENT') {
          todoBizType = 'CONTRACT_AMENDMENT'
        }
        const taskRes = await getMyTodoByBusiness({ businessType: todoBizType, businessId: row.id })
        if (taskRes.data) {
          approvalTaskId.value = taskRes.data
        }
      } catch (e) {
        // ignore - 无权限或无待办
      }
      // 查询流程实例，判断当前用户是否为发起人（用 initiatorName 与当前用户名比较）
      try {
        const instanceRes = await getInstanceById(formData.value.approvalInstanceId)
        if (instanceRes.data && instanceRes.data.initiatorName) {
          isProcessInitiator.value = instanceRes.data.initiatorName === userStore.username
        }
      } catch (e) {
        // ignore - 无权限查询流程实例
      }
    }
  } catch (e) {
    ElMessage.error(t('merchant.contract.loadDetailFailed'))
  }
}

const handleEdit = async (row) => {
  await handleView(row)
  isEditing.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(t('merchant.contract.deleteConfirm'), t('common.deleteTitle'), { type: 'warning' })
    await deleteContract(row.id)
    ElMessage.success(t('common.deleteSuccess'))
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(t('common.deleteFailed'))
  }
}

const loadRenewalCompare = async (contractId) => {
  renewalCompareLoading.value = true
  try {
    const res = await getRenewalCompare(contractId)
    renewalCompareData.value = res.data || null
  } catch (e) {
    renewalCompareData.value = null
  } finally {
    renewalCompareLoading.value = false
  }
}

const handleLoadCompare = () => {
  if (formData.value.id) {
    loadRenewalCompare(formData.value.id)
  }
}

// ==================== 续签/变更/历史 ====================
const handleRenew = async (row) => {
  try {
    await ElMessageBox.confirm(t('merchant.contract.renewConfirm'), t('merchant.contract.confirmAction'), { type: 'warning' })
    const res = await renewContract(row.id)
    ElMessage.success(t('merchant.contract.renewSuccess'))
    // 打开新建的续签合同草稿
    if (res.data?.id) {
      await handleView({ id: res.data.id })
      isEditing.value = true
    }
    loadData()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || t('merchant.contract.renewFailed'))
    }
  }
}

const handleAmend = async (row) => {
  // 跳转到独立的合同变更页面
  router.push(`/contract/amend/${row.id}`)
}

const handleHistory = async (row) => {
  await handleView(row)
  activeTab.value = 'history'
}

// 生成月度费用前自动保存分段配置（确保编辑生效）
const handleBeforeGenerate = async () => {
  const periodsToSave = periodConfigRef.value?.getPeriodsForSave?.() || []
  if (formData.value.id && periodsToSave.length > 0) {
    await contractPeriodApi.batchSavePeriods(formData.value.id, periodsToSave)
  }
}

const handleSave = async () => {
  try {
    await formRef.value?.validate()
    // 验证租金条款
    const periodValid = periodConfigRef.value?.validate?.()
    if (periodValid === false) {
      return
    }
    saving.value = true

    // 数组 → 逗号分隔字符串（后端存储字段名）
    const saveData = { ...formData.value }
    saveData.brandIdStr = (saveData.brandIds || []).join(',') || null
    saveData.assetIdStr = (saveData.assetIds || []).join(',') || null
    saveData.signCompanyIdStr = (saveData.signCompanyIds || []).join(',') || null
    // 同步单值字段（用于 JOIN 查询兼容）
    saveData.brandId = saveData.mainBrandId || saveData.brandIds?.[0] || null
    saveData.assetId = saveData.assetIds?.[0] || null
    // 删除前端数组字段（Entity 无对应 @TableField）
    delete saveData.brandIds
    delete saveData.assetIds
    delete saveData.signCompanyIds

    let contractId = selectedId.value

    if (selectedId.value) {
      await updateContract(saveData)
    } else {
      const res = await createContract(saveData)
      contractId = res.data?.id || res.data
      selectedId.value = contractId
    }

    // 保存分段数据
    const periodsToSave = periodConfigRef.value?.getPeriodsForSave?.() || []
    if (contractId && periodsToSave.length > 0) {
      await contractPeriodApi.batchSavePeriods(contractId, periodsToSave)
    }

    ElMessage.success(selectedId.value ? t('merchant.contract.updateSuccess') : t('merchant.contract.createSuccess'))
    isEditing.value = false

    // 重新加载详情以获取最新数据
    if (contractId) {
      const res = await getContractDetail(contractId)
      formData.value = populateMultiSelectArrays({ ...defaultFormData(), ...res.data })
      // 重新加载分段数据（独立 try/catch，不阻塞后续加载）
      try {
        if (periodConfigRef.value?.loadPeriods) {
          await periodConfigRef.value.loadPeriods()
        }
      } catch (e) { console.warn('重新加载分段数据失败:', e) }
      // 重新加载月度费用分解数据
      try {
        if (monthlyFeeRef.value?.loadData) {
          await monthlyFeeRef.value.loadData()
        }
      } catch (e) { console.warn('重新加载月度费用失败:', e) }
      // 续签对比数据重置（编辑后数据可能已变，清空旧的对比结果）
      renewalCompareData.value = null
    } else {
      handleBackToList()
      loadData()
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('common.saveFailed'))
    }
  } finally {
    saving.value = false
  }
}

const handleCancel = () => {
  if (selectedId.value) {
    // 重新加载原始数据
    handleView({ id: selectedId.value })
  } else {
    handleBackToList()
  }
}

// ==================== 审批操作 ====================
const handleSubmitApproval = async () => {
  try {
    await ElMessageBox.confirm(t('merchant.contract.submitApprovalConfirm'), t('merchant.contract.confirmAction'), { type: 'warning' })
    submittingApproval.value = true

    // 根据合同类型动态确定业务类型，支持子类型独立审批流程
    let businessType = 'CONTRACT'
    if (formData.value.contractType === 'RENEWAL') {
      businessType = 'CONTRACT_RENEWAL'
    } else if (formData.value.contractType === 'AMENDMENT') {
      businessType = 'CONTRACT_AMENDMENT'
    }

    const result = await submitWithWorkflow({
      businessType,
      businessId: selectedId.value,
      businessTitle: '合同审批-' + formData.value.contractNo,
      businessUrl: '/contract/rent?id=' + selectedId.value,
      directAction: () => submitForApproval(selectedId.value)
    })

    if (result.needApproval) {
      ElMessage.success(t('merchant.contract.submitApprovalSuccess'))
    } else {
      ElMessage.success(t('merchant.contract.submitDirectSuccess'))
    }

    // 重新加载详情
    const res = await getContractDetail(selectedId.value)
    formData.value = populateMultiSelectArrays({ ...defaultFormData(), ...res.data })
    // 提交审批后，当前用户即为流程发起人
    if (formData.value.approvalInstanceId) {
      isProcessInitiator.value = true
    }
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || t('merchant.contract.statusUpdateFailed'))
    }
  } finally {
    submittingApproval.value = false
  }
}

const handleWithdrawApproval = async () => {
  try {
    const { value: reason } = await ElMessageBox.prompt(
      t('merchant.contract.withdrawApprovalConfirm'),
      t('merchant.contract.confirmAction'),
      { type: 'warning', inputPlaceholder: t('common.remark') }
    )
    await withdrawProcess(formData.value.approvalInstanceId, reason || '')
    ElMessage.success(t('merchant.contract.withdrawSuccess'))
    isProcessInitiator.value = false
    approvalTaskId.value = null
    approvalRecords.value = []

    // 重新加载详情
    const res = await getContractDetail(selectedId.value)
    formData.value = populateMultiSelectArrays({ ...defaultFormData(), ...res.data })
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || t('merchant.contract.withdrawFailed'))
    }
  }
}

const handleApprovalSuccess = async () => {
  approvalTaskId.value = null
  // 重新加载详情
  const res = await getContractDetail(selectedId.value)
  formData.value = populateMultiSelectArrays({ ...defaultFormData(), ...res.data })
  loadApprovalRecords()
}

const loadApprovalRecords = async () => {
  if (!selectedId.value) return
  try {
    // 按当前流程实例ID查询审批记录，避免混入旧的已取消流程记录
    if (!formData.value.approvalInstanceId) {
      approvalRecords.value = []
      return
    }
    const res = await getApprovalRecords(formData.value.approvalInstanceId)
    approvalRecords.value = res.data || []
  } catch (e) {
    console.error('加载审批记录失败:', e)
    approvalRecords.value = []
  }
}

// ==================== 退场操作 ====================
const handleInitTermination = () => {
  terminationDialogRef.value?.open(formData.value)
}

const handleTerminationCreated = (data) => {
  activeTab.value = 'termination'
  terminationPanelRef.value?.refresh()
}

const handleViewChainContract = (node) => {
  if (node?.id) {
    handleView({ id: node.id })
  }
}

const handleRefreshDetail = async () => {
  if (selectedId.value) {
    const res = await getContractDetail(selectedId.value)
    formData.value = populateMultiSelectArrays({ ...defaultFormData(), ...res.data })
  }
}

const handleBackToList = () => {
  showForm.value = false
  isEditing.value = false
  selectedId.value = null
}

// ==================== 打印合同 ====================
const printPreviewVisible = ref(false)
const printPaymentPlans = ref([])
const contractPrint = usePrintTemplate('CONTRACT')
const contractPrintData = ref({})

const handlePrintContract = async () => {
  // 加载费用计划数据
  if (formData.value.id) {
    try {
      const res = await paymentPlanApi.getByContractId(formData.value.id)
      if (res.code === 200) {
        printPaymentPlans.value = res.data || []
      }
    } catch (e) {
      console.error('加载费用计划失败:', e)
      printPaymentPlans.value = []
    }
  }
  // 尝试加载自定义模板
  await contractPrint.loadCustomTemplate()
  if (contractPrint.hasCustomTemplate.value) {
    contractPrintData.value = contractPrint.mapData(formData.value, printPaymentPlans.value)
  }
  printPreviewVisible.value = true
}

// ==================== 路由参数处理 ====================
onMounted(async () => {
  loadDropdowns()
  // 支持从工作台跳转时直接打开合同详情
  const contractId = route.query.id
  const taskId = route.query.taskId
  const tab = route.query.tab
  if (taskId) {
    approvalTaskId.value = taskId
  }
  if (contractId) {
    await handleView({ id: contractId })
    // 支持通过 tab 参数切换到指定标签页
    if (tab) {
      activeTab.value = tab
    }
  } else {
    loadData()
  }
})
</script>

<style scoped lang="scss">
.form-page {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .contract-no {
        font-size: 16px;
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
