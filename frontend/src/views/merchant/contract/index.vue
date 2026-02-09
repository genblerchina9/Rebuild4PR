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
              <el-button :icon="ArrowLeft" @click="handleBackToList">返回列表</el-button>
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
                >修改</el-button>
                <el-button
                  type="success"
                  @click="handleStatusChange('ACTIVE')"
                  v-if="formData.contractStatus === 'DRAFT' || formData.contractStatus === 'PENDING'"
                  v-hasPermi="['merchant:contract:status']"
                >生效</el-button>
                <el-button
                  type="danger"
                  @click="handleStatusChange('TERMINATED')"
                  v-if="formData.contractStatus === 'ACTIVE'"
                  v-hasPermi="['merchant:contract:status']"
                >终止</el-button>
              </template>
              <!-- 编辑模式 -->
              <template v-else>
                <el-button @click="handleCancel">撤销</el-button>
                <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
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
            <el-tab-pane label="基本信息" name="basic">
              <BasicInfo
                :form-data="formData"
                :is-editing="isEditing"
                :merchant-options="merchantOptions"
                :brand-options="brandOptions"
                :asset-options="assetOptions"
                :loading-merchants="loadingMerchants"
                :loading-brands="loadingBrands"
                :loading-assets="loadingAssets"
              />
            </el-tab-pane>
            <el-tab-pane label="租金条款" name="rent">
              <RentTerms :form-data="formData" :is-editing="isEditing" />
            </el-tab-pane>
            <el-tab-pane label="合同约定" name="terms">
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
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getContractPage, getContractDetail, createContract, updateContract, deleteContract, updateContractStatus } from '@/api/merchant/contract'
import { getMerchantList } from '@/api/merchant/info'
import { getShopList } from '@/api/asset/shop'
import SearchForm from './components/SearchForm.vue'
import DataTable from './components/DataTable.vue'
import BasicInfo from './components/BasicInfo.vue'
import RentTerms from './components/RentTerms.vue'
import ContractTerms from './components/ContractTerms.vue'

const route = useRoute()
const router = useRouter()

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
const activeTab = ref('basic')
const isEditing = ref(false)
const saving = ref(false)
const selectedId = ref(null)

const merchantOptions = ref([])
const brandOptions = ref([])
const assetOptions = ref([])
const loadingMerchants = ref(false)
const loadingBrands = ref(false)
const loadingAssets = ref(false)

const defaultFormData = () => ({
  id: null,
  contractNo: '',
  manualContractNo: '',
  orgId: null,
  deptId: null,
  deptName: '',
  signPerson: '',
  merchantId: null,
  brandId: null,
  signCompany: '',
  assetId: null,
  assetName: '',
  leaseArea: null,
  contractStart: null,
  contractEnd: null,
  renovationStart: null,
  renovationEnd: null,
  openingDate: null,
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
  remark: '',
  intentionId: null,
  policyId: null
})

const formData = ref(defaultFormData())

const formRules = reactive({
  merchantId: [{ required: true, message: '请选择商户', trigger: 'change' }],
  assetId: [{ required: true, message: '请选择铺位', trigger: 'change' }],
  contractStart: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  contractEnd: [{ required: true, message: '请选择结束日期', trigger: 'change' }]
})

// ==================== 状态映射 ====================
const getStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', ACTIVE: 'success', EXPIRED: '', TERMINATED: 'danger' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = { DRAFT: '草稿', PENDING: '待审核', ACTIVE: '生效中', EXPIRED: '已到期', TERMINATED: '已终止' }
  return map[status] || '未知'
}

// ==================== 列表操作 ====================
const loadData = async () => {
  loading.value = true
  try {
    const res = await getContractPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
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

const handleAdd = () => {
  formData.value = defaultFormData()
  selectedId.value = null
  isEditing.value = true
  activeTab.value = 'basic'
  showForm.value = true
  loadDropdowns()
  loadBrands()
  loadAssets()
}

const handleView = async (row) => {
  try {
    const res = await getContractDetail(row.id)
    formData.value = { ...defaultFormData(), ...res.data }
    selectedId.value = row.id
    isEditing.value = false
    activeTab.value = 'basic'
    showForm.value = true
    loadDropdowns()
    loadBrands()
    loadAssets()
  } catch (e) {
    ElMessage.error('加载合同详情失败')
  }
}

const handleEdit = async (row) => {
  await handleView(row)
  isEditing.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该合同吗？', '确认删除', { type: 'warning' })
    await deleteContract(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const handleSave = async () => {
  try {
    await formRef.value?.validate()
    saving.value = true

    if (selectedId.value) {
      await updateContract(formData.value)
      ElMessage.success('更新成功')
    } else {
      await createContract(formData.value)
      ElMessage.success('创建成功')
    }
    isEditing.value = false
    // 重新加载详情以获取最新数据
    if (selectedId.value) {
      const res = await getContractDetail(selectedId.value)
      formData.value = { ...defaultFormData(), ...res.data }
    } else {
      handleBackToList()
      loadData()
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error('保存失败')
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
  const labels = { ACTIVE: '生效', TERMINATED: '终止' }
  try {
    await ElMessageBox.confirm(`确定要将合同设为"${labels[status]}"状态吗？`, '确认操作', { type: 'warning' })
    await updateContractStatus(selectedId.value, status)
    ElMessage.success('状态更新成功')
    const res = await getContractDetail(selectedId.value)
    formData.value = { ...defaultFormData(), ...res.data }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('状态更新失败')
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
