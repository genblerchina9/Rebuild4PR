<template>
  <div class="page-container">
    <!-- 列表模式 -->
    <div v-if="!showForm">
      <el-card shadow="never">
        <SearchForm
          :supplier-options="supplierOptions"
          @search="handleSearch"
          @reset="handleReset"
        />
      </el-card>

      <DataTable
        :table-data="tableData"
        :loading="loading"
        :total="total"
        @add="handleAdd"
        @view="handleView"
        @edit="handleEdit"
        @delete="handleDelete"
        @submit="handleSubmitApproval"
        @cancel="handleCancel"
        @withdraw="handleWithdraw"
        @page-change="handlePageChange"
        @renew="handleRenew"
        @amend="handleAmend"
        @terminate="handleTerminate"
        @history="handleHistory"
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
                返回列表
              </el-button>
              <span class="contract-no" v-if="formData.contractNo">{{ formData.contractNo }}</span>
              <el-tag v-if="formData.status" :type="getStatusType(formData.status).type" size="small">
                {{ getStatusType(formData.status).label }}
              </el-tag>
            </div>
            <div class="header-actions">
              <template v-if="!isEditing">
                <el-button type="primary" @click="isEditing = true" v-if="formData.status === 'DRAFT'" v-hasPermi="['self:purchase:contract:edit']">
                  <Pencil :size="14" />
                  编辑
                </el-button>
                <el-button type="success" @click="handleSubmitApproval(formData)" v-if="formData.status === 'DRAFT'" v-hasPermi="['self:purchase:contract:submit']">
                  <Send :size="14" />
                  提交审批
                </el-button>
                <el-button type="success" @click="showApprovalDialog = true" v-if="approvalTaskId && formData.status === 'PENDING'">
                  <CheckCircle :size="14" />
                  审批
                </el-button>
                <el-button @click="handleWithdraw(formData)" v-if="formData.status === 'PENDING' && formData.workflowInstanceId && !approvalTaskId && isProcessInitiator" v-hasPermi="['self:purchase:contract:submit']">
                  <Undo2 :size="14" />
                  撤回审批
                </el-button>
              </template>
              <template v-else>
                <el-button @click="handleCancelEdit">取消</el-button>
                <el-button type="primary" @click="handleSave" :loading="saving">
                  <Save :size="14" />
                  保存
                </el-button>
              </template>
            </div>
          </div>
        </template>

        <el-form :model="formData" label-width="100px">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="基本信息" name="basic">
            <BasicInfoTab
              ref="basicInfoRef"
              :form-data="formData"
              :is-editing="isEditing"
              :supplier-options="supplierOptions"
              :loading-suppliers="loadingSuppliers"
              :asset-options="assetOptions"
            />
          </el-tab-pane>
          <el-tab-pane label="采购明细" name="items">
            <ContractItemsTab
              ref="itemsRef"
              :form-data="formData"
              :is-editing="isEditing"
            />
          </el-tab-pane>
          <el-tab-pane label="收费项目" name="fee">
            <FeeTab
              ref="feeRef"
              :form-data="formData"
              :is-editing="isEditing"
              :sign-company-options="signCompanyOptions"
              :org-id="formData.orgId"
            />
          </el-tab-pane>
          <el-tab-pane label="合同条款" name="terms">
            <ContractTermsTab
              :form-data="formData"
              :is-editing="isEditing"
            />
          </el-tab-pane>
        </el-tabs>
        </el-form>
      </el-card>

      <ApprovalForm
        v-model="showApprovalDialog"
        :task-id="approvalTaskId"
        task-name="采购合同审批"
        @success="handleApprovalSuccess"
      />

      <TerminateDialog ref="terminateDialogRef" @success="handleTerminateSuccess" />
      <ContractChainPanel ref="chainPanelRef" />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onActivated, onDeactivated } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getPurchaseContractPage,
  getPurchaseContractDetail,
  createPurchaseContract,
  updatePurchaseContract,
  deletePurchaseContract,
  submitPurchaseContract,
  cancelPurchaseContract,
  withdrawPurchaseContract,
  renewPurchaseContract,
  amendPurchaseContract
} from '@/api/self/index'
import { getMerchantList } from '@/api/merchant/info'
import { getShopList } from '@/api/asset/shop'
import { getAvailableSignCompanies } from '@/api/system/signCompany'
import { getMyTodoByBusiness } from '@/api/workflow/task'
import { getInstanceById } from '@/api/workflow/instance'
import { useUserStore } from '@/stores/user'
import ApprovalForm from '@/components/workflow/ApprovalForm.vue'
import TerminateDialog from './components/TerminateDialog.vue'
import ContractChainPanel from './components/ContractChainPanel.vue'
import SearchForm from './components/SearchForm.vue'
import DataTable from './components/DataTable.vue'
import BasicInfoTab from './components/BasicInfoTab.vue'
import ContractItemsTab from './components/ContractItemsTab.vue'
import FeeTab from './components/FeeTab.vue'
import ContractTermsTab from './components/ContractTermsTab.vue'

const CACHE_KEY = 'purchaseContractState'

const route = useRoute()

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
const isProcessInitiator = ref(false)

const userStore = useUserStore()

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20
})

const getList = async () => {
  loading.value = true
  try {
    const res = await getPurchaseContractPage(queryParams)
    const data = res.data
    tableData.value = data?.records || data?.list || []
    total.value = data?.total || 0
  } catch (e) {
    console.error('获取采购合同列表失败:', e)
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
  queryParams.supplierId = null
  queryParams.purchaseMode = ''
  queryParams.status = ''
  queryParams.pageNum = 1
  getList()
}

const handlePageChange = ({ page, size }) => {
  queryParams.pageNum = page
  queryParams.pageSize = size
  getList()
}

// ==================== 下拉选项 ====================
const supplierOptions = ref([])
const signCompanyOptions = ref([])
const loadingSuppliers = ref(false)
const assetOptions = ref([])

const loadDropdowns = async () => {
  loadingSuppliers.value = true
  try {
    const [merchantsRes, assetsRes, signCompanyRes] = await Promise.all([
      getMerchantList({ status: 'NORMAL' }).catch(() => ({ data: [] })),
      getShopList({ status: 'AVAILABLE' }).catch(() => ({ data: [] })),
      getAvailableSignCompanies().catch(() => ({ data: [] }))
    ])
    supplierOptions.value = merchantsRes.data || []
    assetOptions.value = assetsRes.data || []
    signCompanyOptions.value = signCompanyRes.data || []
  } catch (error) {
    console.error('加载供应商列表失败:', error)
  } finally {
    loadingSuppliers.value = false
  }
}

// ==================== 表单数据 ====================
const parseJsonArray = (val) => {
  if (Array.isArray(val)) return val
  if (typeof val === 'string' && val.startsWith('[')) {
    try { return JSON.parse(val) } catch { return val ? [val] : [] }
  }
  return val ? [val] : []
}

const defaultFormData = () => ({
  id: null,
  orgId: null,
  contractNo: '',
  manualNo: '',
  supplierId: null,
  supplierName: '',
  businessType: '',
  categoryId: null,
  categoryName: '',
  brandIds: [],
  mainBrandId: null,
  mainBrand: '',
  purchaseMode: '',
  startDate: '',
  endDate: '',
  paymentTerms: '',
  taxRate: null,
  totalAmount: null,
  signDate: '',
  specialTerms: '',
  signDepartment: '',
  signUserId: null,
  signUserName: '',
  signCompanyIds: [],
  signCompany: '',
  deptIds: [],
  saleDeptId: null,
  saleDeptName: '',
  shopIds: [],
  shopNames: [],
  totalArea: null,
  attachmentUrl: '',
  remark: '',
  status: 'DRAFT',
  items: [],
  fees: []
})

const formData = ref(defaultFormData())
const originalFormData = ref(null)

const basicInfoRef = ref(null)
const itemsRef = ref(null)
const feeRef = ref(null)

// ==================== 状态缓存（解决切换页面丢失） ====================
const saveStateToCache = () => {
  try {
    sessionStorage.setItem(CACHE_KEY, JSON.stringify({
      showForm: showForm.value,
      isEditing: isEditing.value,
      activeTab: activeTab.value,
      formDataId: formData.value.id,
      approvalTaskId: approvalTaskId.value
    }))
  } catch (e) { /* ignore */ }
}

const restoreStateFromCache = async () => {
  try {
    const cached = sessionStorage.getItem(CACHE_KEY)
    if (!cached) return false
    const state = JSON.parse(cached)
    if (!state.showForm || !state.formDataId) return false

    await loadDropdowns()
    const res = await getPurchaseContractDetail(state.formDataId)
    const data = res.data || {}
    data.signCompanyIds = parseJsonArray(data.signCompanyIds)
    data.deptIds = parseJsonArray(data.deptIds)
    data.brandIds = parseJsonArray(data.brandIds)
    data.shopIds = parseJsonArray(data.shopIds)
    data.shopNames = data.shopNames ? (typeof data.shopNames === 'string' ? JSON.parse(data.shopNames) : data.shopNames) : []
    formData.value = { ...defaultFormData(), ...data }
    originalFormData.value = JSON.parse(JSON.stringify(formData.value))
    showForm.value = true
    isEditing.value = state.isEditing || false
    activeTab.value = state.activeTab || 'basic'
    approvalTaskId.value = state.approvalTaskId || null

    // 查询审批待办
    if (data.status === 'PENDING' && data.workflowInstanceId) {
      try {
        const taskRes = await getMyTodoByBusiness({ businessType: 'SELF_PURCHASE_CONTRACT', businessId: state.formDataId })
        if (taskRes.data) approvalTaskId.value = taskRes.data
      } catch (e) { /* ignore */ }
    }
    return true
  } catch (e) {
    console.error('恢复采购合同状态失败:', e)
    return false
  }
}

const clearStateCache = () => {
  sessionStorage.removeItem(CACHE_KEY)
}

// ==================== 表单操作 ====================
const handleAdd = async () => {
  formData.value = defaultFormData()
  isEditing.value = true
  activeTab.value = 'basic'
  showForm.value = true
  clearStateCache()
  await loadDropdowns()
}

const handleView = async (row) => {
  try {
    const res = await getPurchaseContractDetail(row.id)
    const data = res.data || {}
    data.signCompanyIds = parseJsonArray(data.signCompanyIds)
    data.deptIds = parseJsonArray(data.deptIds)
    data.brandIds = parseJsonArray(data.brandIds)
    data.shopIds = parseJsonArray(data.shopIds)
    data.shopNames = data.shopNames ? (typeof data.shopNames === 'string' ? JSON.parse(data.shopNames) : data.shopNames) : []
    formData.value = { ...defaultFormData(), ...data }
    originalFormData.value = JSON.parse(JSON.stringify(formData.value))
    isEditing.value = false
    activeTab.value = 'basic'
    showForm.value = true
    approvalTaskId.value = null
    isProcessInitiator.value = false
    await loadDropdowns()

    if (data.status === 'PENDING' && data.workflowInstanceId) {
      try {
        const taskRes = await getMyTodoByBusiness({ businessType: 'PURCHASE_CONTRACT', businessId: row.id })
        if (taskRes.data) approvalTaskId.value = taskRes.data
      } catch (e) { /* ignore */ }
      try {
        const instanceRes = await getInstanceById(data.workflowInstanceId)
        if (instanceRes.data && instanceRes.data.initiatorName === userStore.username) {
          isProcessInitiator.value = true
        }
      } catch (e) { /* ignore */ }
    }
    saveStateToCache()
  } catch (error) {
    ElMessage.error('加载采购合同详情失败')
  }
}

const handleEdit = async (row) => {
  await handleView(row)
  isEditing.value = true
  saveStateToCache()
}

const handleBack = () => {
  showForm.value = false
  formData.value = defaultFormData()
  originalFormData.value = null
  approvalTaskId.value = null
  clearStateCache()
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
    if (basicInfoRef.value) {
      await basicInfoRef.value.validate()
    }

    const submitData = { ...formData.value }
    // 序列化数组字段为JSON字符串（后端DTO为String类型）
    const arrayFields = ['brandIds', 'shopIds', 'shopNames', 'signCompanyIds', 'deptIds']
    for (const key of arrayFields) {
      if (Array.isArray(submitData[key])) {
        submitData[key] = submitData[key].length > 0 ? JSON.stringify(submitData[key]) : null
      }
    }

    if (itemsRef.value) {
      submitData.items = itemsRef.value.itemsData
      submitData.totalAmount = itemsRef.value.totalAmount
    }

    if (feeRef.value) {
      submitData.fees = [
        ...feeRef.value.depositData,
        ...feeRef.value.feeData,
        ...feeRef.value.paymentFeeData
      ]
    }

    let contractId = submitData.id
    if (contractId) {
      await updatePurchaseContract(submitData)
    } else {
      const res = await createPurchaseContract(submitData)
      contractId = res.data
      submitData.id = contractId
    }

    ElMessage.success('保存成功')

    const res = await getPurchaseContractDetail(contractId)
    const detailData = res.data || {}
    detailData.signCompanyIds = parseJsonArray(detailData.signCompanyIds)
    detailData.deptIds = parseJsonArray(detailData.deptIds)
    detailData.brandIds = parseJsonArray(detailData.brandIds)
    detailData.shopIds = parseJsonArray(detailData.shopIds)
    detailData.shopNames = detailData.shopNames ? (typeof detailData.shopNames === 'string' ? JSON.parse(detailData.shopNames) : detailData.shopNames) : []
    formData.value = { ...defaultFormData(), ...detailData }
    originalFormData.value = JSON.parse(JSON.stringify(formData.value))
    isEditing.value = false
    saveStateToCache()
  } catch (e) {
    console.error('保存采购合同失败:', e)
  } finally {
    saving.value = false
  }
}

// ==================== 合同操作 ====================
const handleSubmitApproval = async (row) => {
  const id = row?.id || formData.value.id
  if (!id) return
  try {
    await ElMessageBox.confirm('确定提交审批？提交后将无法修改。', '提交审批', { type: 'warning' })
    await submitPurchaseContract(id)
    ElMessage.success('提交成功')
    if (showForm.value) {
      formData.value.status = 'PENDING'
      originalFormData.value = JSON.parse(JSON.stringify(formData.value))
      isEditing.value = false
      saveStateToCache()
    }
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '操作失败')
  }
}

const handleCancel = async (row) => {
  try {
    await ElMessageBox.confirm('确定取消该合同？', '取消合同', { type: 'warning' })
    await cancelPurchaseContract(row.id)
    ElMessage.success('取消成功')
    if (showForm.value) {
      formData.value.status = 'CANCELLED'
      originalFormData.value = JSON.parse(JSON.stringify(formData.value))
      saveStateToCache()
    }
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '操作失败')
  }
}

const handleWithdraw = async (row) => {
  try {
    await ElMessageBox.confirm('确定撤回审批？撤回后可重新编辑提交。', '撤回审批', { type: 'warning' })
    await withdrawPurchaseContract(row.id)
    ElMessage.success('撤回成功')
    if (showForm.value) {
      formData.value.status = 'DRAFT'
      originalFormData.value = JSON.parse(JSON.stringify(formData.value))
      saveStateToCache()
    }
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '操作失败')
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除合同 ${row.contractNo} 吗？`, '确认删除', { type: 'warning' })
    await deletePurchaseContract(row.id)
    ElMessage.success('删除成功')
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const handleApprovalSuccess = () => {
  showApprovalDialog.value = false
  approvalTaskId.value = null
  if (formData.value.id) {
    handleView({ id: formData.value.id })
  }
  getList()
}

// ==================== 生命周期操作 ====================
const terminateDialogRef = ref()
const chainPanelRef = ref()

const handleRenew = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要续签合同 ${row.contractNo} 吗？将创建续签草稿。`, '续签确认', { type: 'warning' })
    const res = await renewPurchaseContract(row.id)
    if (res.code === 200) {
      ElMessage.success('续签合同草稿已创建')
      getList()
    } else {
      ElMessage.error(res.msg || res.message || '续签失败')
    }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '续签失败')
  }
}

const handleAmend = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要变更合同 ${row.contractNo} 吗？将创建变更草稿。`, '变更确认', { type: 'warning' })
    const res = await amendPurchaseContract(row.id)
    if (res.code === 200) {
      ElMessage.success('变更合同草稿已创建')
      getList()
    } else {
      ElMessage.error(res.msg || res.message || '变更失败')
    }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '变更失败')
  }
}

const handleTerminate = (row) => {
  terminateDialogRef.value?.open(row)
}

const handleTerminateSuccess = () => {
  if (showForm.value && formData.value.id) {
    formData.value.status = 'TERMINATED'
    originalFormData.value = JSON.parse(JSON.stringify(formData.value))
    saveStateToCache()
  }
  getList()
}

const handleHistory = (row) => {
  chainPanelRef.value?.open(row.id)
}

// ==================== 辅助函数 ====================
const getStatusType = (status) => {
  const map = {
    DRAFT: { type: 'info', label: '草稿' },
    PENDING: { type: 'warning', label: '审批中' },
    ACTIVE: { type: 'success', label: '已生效' },
    REJECTED: { type: 'danger', label: '已驳回' },
    TERMINATED: { type: 'danger', label: '已终止' },
    EXPIRED: { type: 'danger', label: '已到期' },
    CANCELLED: { type: 'info', label: '已取消' }
  }
  return map[status] || { type: 'info', label: status || '-' }
}

// ==================== keep-alive 生命周期 ====================
onActivated(() => {
  // 如果列表数据为空，刷新
  if (tableData.value.length === 0 && !showForm.value) {
    getList()
  }
})

onDeactivated(() => {
  // 离开页面时保存状态
  if (showForm.value && formData.value.id) {
    saveStateToCache()
  }
})

// ==================== 初始化 ====================
onMounted(async () => {
  const id = route.query.id
  const taskId = route.query.taskId

  if (id) {
    // URL带id参数，直接加载详情（通知跳转场景）
    await getList()
    if (taskId) approvalTaskId.value = taskId
    await handleView({ id })
  } else {
    // 正常进入页面，先尝试恢复缓存，否则加载列表
    await getList()
    const restored = await restoreStateFromCache()
    if (!restored && tableData.value.length === 0) {
      await getList()
    }
  }
})
</script>

<style lang="scss" scoped>
.page-container { padding: 0; }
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
