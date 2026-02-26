<template>
  <div class="app-container">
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
      />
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
                  type="primary"
                  @click="isEditing = true"
                  v-if="formData.contractStatus === 'DRAFT'"
                  v-hasPermi="['merchant:contract:edit']"
                >{{ t('common.edit') }}</el-button>
                <el-button
                  type="success"
                  @click="handleStatusChange('ACTIVE')"
                  v-if="formData.contractStatus === 'DRAFT' || formData.contractStatus === 'PENDING'"
                  v-hasPermi="['merchant:contract:status']"
                >{{ t('merchant.contract.activate') }}</el-button>
                <el-button
                  type="danger"
                  @click="handleStatusChange('TERMINATED')"
                  v-if="formData.contractStatus === 'ACTIVE'"
                  v-hasPermi="['merchant:contract:status']"
                >{{ t('merchant.contract.terminate') }}</el-button>
              </template>
              <!-- 编辑模式 -->
              <template v-else>
                <el-button @click="handleCancel">{{ t('merchant.contract.revoke') }}</el-button>
                <el-button type="primary" :loading="saving" @click="handleSave">{{ t('common.save') }}</el-button>
              </template>
            </div>
          </div>
        </template>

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
              />
            </el-tab-pane>
            <el-tab-pane :label="t('merchant.contract.tabRent')" name="rent">
              <PeriodConfig
                ref="periodConfigRef"
                :contract-id="formData.id"
                :form-data="formData"
                :is-editing="isEditing"
              />
            </el-tab-pane>
            <el-tab-pane :label="t('merchant.contract.monthlyFee.tabTitle')" name="monthlyFee">
              <MonthlyFeeTable
                ref="monthlyFeeRef"
                :contract-id="formData.id"
                :form-data="formData"
                :periods="periodConfigRef?.periods || []"
                :is-editing="isEditing"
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
          </el-tabs>
        </el-form>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
import { getContractPage, getContractDetail, createContract, updateContract, deleteContract, updateContractStatus } from '@/api/merchant/contract'
import { contractPeriodApi } from '@/api/merchant/contractPeriod'
import { getMerchantList } from '@/api/merchant/info'
import { getShopList } from '@/api/asset/shop'
import { getDeptList } from '@/api/dept'
import { getAvailableSignCompanies } from '@/api/system/signCompany'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/system/user'
import SearchForm from './components/SearchForm.vue'
import DataTable from './components/DataTable.vue'
import BasicInfo from './components/BasicInfo.vue'
import ContractTerms from './components/ContractTerms.vue'
import { PeriodConfig } from './components/period'
import MonthlyFeeTable from './components/MonthlyFeeTable.vue'
import PaymentPlanTable from './components/PaymentPlanTable.vue'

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
  merchantId: null
})

// ==================== 表单状态 ====================
const formRef = ref()
const periodConfigRef = ref()
const monthlyFeeRef = ref()
const activeTab = ref('basic')
const isEditing = ref(false)
const saving = ref(false)
const selectedId = ref(null)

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
  signCompany: '',
  signCompanyIds: [],
  assetId: null,
  assetIds: [],
  assetName: '',
  leaseArea: null,
  contractStart: null,
  contractEnd: null,
  renovationStart: null,
  renovationEnd: null,
  openingDate: null,
  paymentCollectionType: 'UNIFIED',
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
  contractEnd: [{ required: true, message: () => t('merchant.contract.endDateRequired'), trigger: 'change' }]
})

// ==================== 状态映射 ====================
const getStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', ACTIVE: 'success', EXPIRED: '', TERMINATED: 'danger' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.contract.statusDraft'),
    PENDING: t('merchant.contract.statusPending'),
    ACTIVE: t('merchant.contract.statusActive'),
    EXPIRED: t('merchant.contract.statusExpired'),
    TERMINATED: t('merchant.contract.statusTerminated')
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
  queryParams.merchantId = params.merchantId || null
  queryParams.page = 1
  loadData()
}

const handleReset = () => {
  queryParams.keyword = ''
  queryParams.contractStatus = ''
  queryParams.merchantId = null
  queryParams.page = 1
  loadData()
}

const handlePageChange = ({ page, size }) => {
  queryParams.page = page
  queryParams.size = size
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

const loadAssets = async () => {
  loadingAssets.value = true
  try {
    const res = await getShopList()
    assetOptions.value = res.data || []
  } catch (e) {
    console.error('加载铺位列表失败:', e)
  } finally {
    loadingAssets.value = false
  }
}

const loadDepts = async () => {
  loadingDepts.value = true
  try {
    const res = await getDeptList()
    const allDepts = res.data || []
    const orgLevel = Number(userStore.orgLevel)
    if (orgLevel === 2) {
      // 门店用户：只显示本门店的部门
      deptOptions.value = allDepts.filter(d => String(d.orgId) === String(userStore.orgId))
    } else {
      // 总部用户：显示所有部门
      deptOptions.value = allDepts
    }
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
    console.error('加载签约公司列表失败:', e)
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
    loadAssets()
    loadDepts()
    loadSignPersons()
    loadSignCompanies()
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

const handleSave = async () => {
  try {
    await formRef.value?.validate()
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
      // 重新加载分段数据
      if (periodConfigRef.value?.loadPeriods) {
        await periodConfigRef.value.loadPeriods()
      }
      // 重新加载月度费用分解数据
      if (monthlyFeeRef.value?.loadData) {
        await monthlyFeeRef.value.loadData()
      }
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

const handleStatusChange = async (status) => {
  const labels = { ACTIVE: t('merchant.contract.activate'), TERMINATED: t('merchant.contract.terminate') }
  try {
    await ElMessageBox.confirm(t('merchant.contract.statusChangeConfirm', { status: labels[status] }), t('merchant.contract.confirmAction'), { type: 'warning' })
    await updateContractStatus(selectedId.value, status)
    ElMessage.success(t('merchant.contract.statusUpdateSuccess'))
    const res = await getContractDetail(selectedId.value)
    formData.value = populateMultiSelectArrays({ ...defaultFormData(), ...res.data })
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(t('merchant.contract.statusUpdateFailed'))
  }
}

const handleBackToList = () => {
  showForm.value = false
  isEditing.value = false
  selectedId.value = null
}

// ==================== 路由参数处理 ====================
onMounted(() => {
  loadDropdowns()
  // 支持从工作台跳转时直接打开合同详情
  const contractId = route.query.id
  if (contractId) {
    handleView({ id: contractId })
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
        color: #303133;
      }
    }

    .header-actions {
      display: flex;
      gap: 8px;
    }
  }
}
</style>
