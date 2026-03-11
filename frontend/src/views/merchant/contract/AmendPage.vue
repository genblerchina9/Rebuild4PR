<template>
  <div class="amend-page">
    <!-- 顶部导航 -->
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" @click.stop.prevent="goBack">{{ t('merchant.contract.backToList') }}</el-button>
        <span class="contract-no">{{ pageData.contractNo }}</span>
        <el-tag :type="getStatusType(pageData.status || 'DRAFT')" size="small">
          {{ getStatusLabel(pageData.status || 'DRAFT') }}
        </el-tag>
        <el-tag v-if="pageData.amendmentNo" type="info" size="small">
          {{ pageData.amendmentNo }}
        </el-tag>
      </div>
      <div class="header-actions">
        <!-- 编辑模式 -->
        <template v-if="isEditing && (pageData.status === 'DRAFT' || !pageData.status)">
          <el-button @click="handleCancelEdit">{{ t('merchant.contract.revoke') }}</el-button>
          <el-button type="primary" :loading="saving" @click="handleSave">{{ t('common.save') }}</el-button>
          <el-button type="success" :loading="submitting" @click="handleSubmit">{{ t('merchant.contract.submitAmendment') }}</el-button>
        </template>
        <!-- 查看模式（草稿状态可编辑） -->
        <template v-else-if="pageData.status === 'DRAFT' || !pageData.status">
          <el-button @click="goBack">{{ t('common.back') }}</el-button>
          <el-button type="primary" @click="isEditing = true">{{ t('common.edit') }}</el-button>
          <el-button type="success" :loading="submitting" @click="handleSubmit">{{ t('merchant.contract.submitAmendment') }}</el-button>
        </template>
        <!-- 非草稿状态只显示返回 -->
        <template v-else>
          <el-button @click="goBack">{{ t('common.back') }}</el-button>
        </template>
      </div>
    </div>

    <!-- 页面主体 -->
    <div class="page-body">
      <div class="right-panel">
        <el-card shadow="never" class="form-card">
          <!-- 变更基础信息 -->
          <div class="form-section">
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item :label="t('merchant.contract.amendmentType')">
                  <el-select
                    v-model="formData.amendmentType"
                    :disabled="!isEditing"
                    :placeholder="t('common.selectPlaceholder')"
                    style="width: 100%"
                  >
                    <el-option :label="t('merchant.contract.amendmentTypeRent')" value="RENT" />
                    <el-option :label="t('merchant.contract.amendmentTypeRate')" value="RATE" />
                    <el-option :label="t('merchant.contract.amendmentTypeTerm')" value="TERM" />
                    <el-option :label="t('merchant.contract.amendmentTypeFee')" value="FEE" />
                    <el-option :label="t('merchant.contract.amendmentTypeComprehensive')" value="COMPREHENSIVE" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item :label="t('merchant.contract.effectiveDate')">
                  <el-date-picker
                    v-model="formData.effectiveDate"
                    type="date"
                    value-format="YYYY-MM-DD"
                    :disabled="!isEditing"
                    :placeholder="t('common.selectPlaceholder')"
                    :disabled-date="disabledDate"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item :label="t('merchant.contract.amendmentReason')">
              <el-input
                v-model="formData.reason"
                type="textarea"
                :rows="2"
                :disabled="!isEditing"
                :placeholder="t('merchant.contract.amendmentReasonPlaceholder')"
              />
            </el-form-item>
          </div>

          <el-divider content-position="left">{{ t('merchant.contract.amendmentContent') }}</el-divider>

          <!-- Tab切换 -->
          <el-tabs v-model="activeTab">
            <!-- 基本信息Tab -->
            <el-tab-pane :label="t('merchant.contract.tabBasic')" name="basic">
              <BasicInfo
                :form-data="formData"
                :is-editing="isEditing"
                :is-amendment="true"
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
              />
            </el-tab-pane>

            <!-- 租金条款Tab -->
            <el-tab-pane :label="t('merchant.contract.tabRent')" name="rent">
              <PeriodConfig
                ref="periodConfigRef"
                :contract-id="pageData.contractId"
                :form-data="formData"
                :is-editing="isEditing"
                @update:periods="handlePeriodsUpdate"
              />
            </el-tab-pane>

            <!-- 月度租金分解Tab -->
            <el-tab-pane :label="t('merchant.contract.monthlyFee.tabTitle')" name="monthlyFee">
              <MonthlyFeeTable
                ref="monthlyFeeRef"
                :contract-id="pageData.contractId"
                :form-data="formData"
                :periods="localPeriods"
                :is-editing="isEditing"
                :is-amendment="true"
              />
            </el-tab-pane>

            <!-- 收付计划Tab -->
            <el-tab-pane :label="t('merchant.paymentPlan.title')" name="paymentPlan">
              <PaymentPlanTable
                ref="paymentPlanRef"
                :contract-id="pageData.contractId"
              />
            </el-tab-pane>

            <!-- 合同条款Tab -->
            <el-tab-pane :label="t('merchant.contract.tabTerms')" name="terms">
              <ContractTerms :form-data="formData" :is-editing="isEditing" />
            </el-tab-pane>
          </el-tabs>

          <!-- 变更摘要 -->
          <div v-if="changeSummary" class="change-summary">
            <div class="section-title">{{ t('merchant.contract.changeSummary') }}</div>
            <div class="summary-content">{{ changeSummary }}</div>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import {
  getAmendmentPage,
  getAmendmentPageDetail,
  saveAmendment,
  submitAmendment,
  createAmendment,
  withdrawAmendment
} from '@/api/merchant/contractAmendment'
import { getContractDetail } from '@/api/merchant/contract'
import { getMerchantList } from '@/api/merchant/info'
import { getBrandList } from '@/api/merchant/brand'
import { getShopList } from '@/api/asset/shop'
import { getDeptList } from '@/api/dept'
import { getAvailableSignCompanies } from '@/api/system/signCompany'
import { getUserList } from '@/api/user'
import { contractPeriodApi } from '@/api/merchant/contractPeriod'
import BasicInfo from './components/BasicInfo.vue'
import PeriodConfig from './components/period/PeriodConfig.vue'
import MonthlyFeeTable from './components/MonthlyFeeTable.vue'
import PaymentPlanTable from './components/PaymentPlanTable.vue'
import ContractTerms from './components/ContractTerms.vue'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()

// 状态
const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)
const isEditing = ref(false)
const activeTab = ref('basic')
const periodConfigRef = ref(null)
const monthlyFeeRef = ref(null)
const paymentPlanRef = ref(null)

// 本地分段数据（从 PeriodConfig 组件同步）
const localPeriods = ref([])

// 处理分段数据更新
const handlePeriodsUpdate = (periods) => {
  console.log('[AmendPage] handlePeriodsUpdate 接收到分段数据, 长度:', periods?.length, periods)
  localPeriods.value = periods
}

// 标记分段数据是否需要延迟加载
const pendingPeriodLoad = ref(false)

// 监听 tab 切换，延迟加载分段数据
watch(activeTab, (newTab) => {
  if (newTab === 'rent' && pendingPeriodLoad.value && periodConfigRef.value) {
    pendingPeriodLoad.value = false
    if (formData.periods && formData.periods.length > 0) {
      periodConfigRef.value.setPeriods(formData.periods)
    } else {
      periodConfigRef.value.loadPeriods()
    }
  }
})

// 页面数据
const pageData = ref({
  contractId: null,
  contractNo: '',
  status: 'DRAFT',
  amendmentId: null,
  amendmentNo: ''
})

// 原合同结束日期（用于变更时限制只能延长）
const originalContractEnd = ref(null)

// 表单数据
const formData = reactive({
  amendmentType: 'COMPREHENSIVE',
  reason: '',
  effectiveDate: null,
  // 基本信息
  id: null,
  contractNo: '',
  manualContractNo: '',
  merchantId: null,
  merchantName: '',
  brandIds: [],
  brandId: null,
  mainBrandId: null,
  assetIds: [],
  assetId: null,
  assetName: '',
  leaseArea: null,
  contractStart: null,
  contractEnd: null,
  renovationStart: null,
  renovationEnd: null,
  openingDate: null,
  signPersonId: null,
  signPerson: '',
  signCompany: '',
  signCompanyIds: [],
  deptId: null,
  deptName: '',
  businessType: null,
  // 租金相关
  paymentCollectionType: 'UNIFIED',
  salesCollectionMethod: null,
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
  // 合同条款
  specialTerms: '',
  attachments: '[]',
  remark: '',
  // 分段
  periods: []
})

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

// 下拉选项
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

// 变更摘要
const changeSummary = ref('')

// 状态映射
const getStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const labels = {
    DRAFT: t('merchant.contract.amendmentStatusDraft'),
    PENDING: t('merchant.contract.amendmentStatusPending'),
    APPROVED: t('merchant.contract.amendmentStatusApproved'),
    REJECTED: t('merchant.contract.amendmentStatusRejected')
  }
  return labels[status] || status
}

// 加载原合同数据
const loadOriginalContract = async () => {
  try {
    const contractId = route.params.contractId
    const res = await getContractDetail(contractId)
    if (res.code === 200 && res.data) {
      // 使用populateMultiSelectArrays转换数据（与新签合同一致）
      const contract = populateMultiSelectArrays({ ...res.data })

      // 填充基本信息
      formData.id = contract.id
      formData.contractNo = contract.contractNo || ''
      formData.manualContractNo = contract.manualContractNo || ''
      formData.merchantId = contract.merchantId
      formData.merchantName = contract.merchantName || ''
      formData.brandId = contract.brandId
      formData.brandIds = contract.brandIds || []
      formData.mainBrandId = contract.mainBrandId
      formData.assetId = contract.assetId
      formData.assetIds = contract.assetIds || []
      formData.assetName = contract.assetName || ''
      formData.leaseArea = contract.leaseArea
      formData.contractStart = contract.contractStart
      formData.contractEnd = contract.contractEnd
      // 保存原合同结束日期（变更时只能延长）
      originalContractEnd.value = contract.contractEnd
      formData.renovationStart = contract.renovationStart
      formData.renovationEnd = contract.renovationEnd
      formData.openingDate = contract.openingDate
      formData.signPersonId = contract.signPersonId
      formData.signPerson = contract.signPerson || ''
      formData.signCompany = contract.signCompany || ''
      formData.signCompanyIds = contract.signCompanyIds || []
      formData.deptId = contract.deptId
      formData.deptName = contract.deptName || ''
      formData.businessType = contract.businessType
      formData.paymentCollectionType = contract.paymentCollectionType || 'UNIFIED'
      formData.salesCollectionMethod = contract.salesCollectionMethod
      formData.rentCalculation = contract.rentCalculation || 'FIXED'
      formData.standardRent = contract.standardRent
      formData.commissionRate = contract.commissionRate
      formData.guaranteedAmount = contract.guaranteedAmount
      formData.managementFee = contract.managementFee
      formData.promotionFund = contract.promotionFund
      formData.rentFreePeriod = contract.rentFreePeriod || 0
      formData.operationFreePeriod = contract.operationFreePeriod || 0
      formData.annualIncreaseRate = contract.annualIncreaseRate
      formData.increaseCycle = contract.increaseCycle
      formData.depositAmount = contract.depositAmount
      formData.depositMonths = contract.depositMonths
      formData.paymentMethod = contract.paymentMethod || 'MONTHLY'
      formData.specialTerms = contract.specialTerms || ''
      formData.remark = contract.remark || ''

      // 分段信息从API获取
      formData.periods = contract.periods || []
    }

    // 单独获取分段信息
    const periodsRes = await contractPeriodApi.getPeriodsByContractId(contractId)
    if (periodsRes.code === 200 && periodsRes.data) {
      formData.periods = periodsRes.data || []
    }
  } catch (error) {
    console.error('加载原合同失败:', error)
    ElMessage.error(t('merchant.contract.loadDetailFailed'))
  }
}

// 加载下拉选项
const loadOptions = async () => {
  // 商户
  try {
    const merchantRes = await getMerchantList({ pageNum: 1, pageSize: 9999 })
    merchantOptions.value = merchantRes.data?.list || []
  } catch (e) { console.error('加载商户失败', e) }

  // 品牌 - 使用res.data（不是res.data.list）
  try {
    const brandRes = await getBrandList({ pageNum: 1, pageSize: 9999 })
    brandOptions.value = brandRes.data || []
  } catch (e) { console.error('加载品牌失败', e) }

  // 铺位 - 使用res.data
  try {
    const assetRes = await getShopList()
    assetOptions.value = assetRes.data || []
  } catch (e) { console.error('加载铺位失败', e) }

  // 部门
  try {
    const deptRes = await getDeptList()
    deptOptions.value = deptRes.data || []
  } catch (e) { console.error('加载部门失败', e) }

  // 签约公司
  try {
    const signCompanyRes = await getAvailableSignCompanies()
    signCompanyOptions.value = signCompanyRes.data || []
  } catch (e) { console.error('加载签约公司失败', e) }

  // 签约人（用户列表）- 使用 records 而不是 list
  try {
    const userRes = await getUserList({ pageNum: 1, pageSize: 9999 })
    signPersonOptions.value = userRes.data?.records || userRes.data?.list || userRes.data || []
  } catch (e) { console.error('加载签约人失败', e) }
}

// 初始化
const init = async () => {
  const contractId = route.params.contractId
  pageData.value.contractId = contractId

  // 加载下拉选项
  await loadOptions()

  // 加载原合同数据
  await loadOriginalContract()

  // 默认可以编辑（新建变更）
  isEditing.value = true

  // 检查是否有进行中的变更
  try {
    const res = await getAmendmentPage(contractId)
    if (res.code === 200 && res.data) {
      // 保持默认的 DRAFT 状态，只有当 API 明确返回状态时才覆盖
      const apiData = { ...res.data }
      if (!apiData.status) {
        apiData.status = 'DRAFT'
      }
      pageData.value = { ...pageData.value, ...apiData }
      // 如果有待审批的变更，加载变更详情
      if (res.data.amendmentId) {
        const detailRes = await getAmendmentPageDetail(res.data.amendmentId)
        if (detailRes.code === 200 && detailRes.data) {
          // 填充变更数据
          Object.assign(formData, detailRes.data.afterData)
          // 如果不是DRAFT状态，不可编辑
          if (res.data.status !== 'DRAFT') {
            isEditing.value = false
          }
        }
      }
    }
  } catch (error) {
    console.error('检查变更状态失败:', error)
  }

  // 等待DOM更新后，处理分段数据（仅在 rent tab 激活时）
  await nextTick()
  setTimeout(async () => {
    console.log('[AmendPage] 准备处理分段数据, formData.periods:', formData.periods?.length, formData.periods)
    // 只有当 rent tab 激活时 periodConfigRef 才会存在
    if (periodConfigRef.value) {
      // 如果有变更后的分段数据，直接使用，不重新从后端加载
      if (formData.periods && formData.periods.length > 0) {
        console.log('[AmendPage] 调用 setPeriods, 数据长度:', formData.periods.length)
        periodConfigRef.value.setPeriods(formData.periods)
      } else {
        // 否则从后端加载主合同分段
        console.log('[AmendPage] 调用 loadPeriods')
        periodConfigRef.value.loadPeriods()
      }
    } else if (activeTab.value !== 'rent') {
      // rent tab 未激活时标记需要延迟加载，等用户切换到该 tab 时再处理
      console.log('[AmendPage] rent tab 未激活，标记延迟加载分段数据')
      pendingPeriodLoad.value = true
    }
    // 手动触发MonthlyFeeTable加载数据
    if (monthlyFeeRef.value) {
      monthlyFeeRef.value.loadData()
    }
  }, 100)
}

// 返回列表
const goBack = () => {
  router.replace('/contract/rent')
}

// 取消编辑
const handleCancelEdit = () => {
  isEditing.value = false
  // 重置表单数据
  init()
}

// 保存
const handleSave = async () => {
  if (!formData.effectiveDate) {
    ElMessage.warning(t('merchant.contract.effectiveDateRequired'))
    return
  }

  saving.value = true
  try {
    let amendmentId = pageData.value.amendmentId || null

    // 如果没有 amendmentId，先创建一个
    if (!amendmentId) {
      const createRes = await createAmendment(pageData.value.contractId)
      if (createRes.code !== 200) {
        ElMessage.error(createRes.msg || '创建变更申请失败')
        return
      }
      amendmentId = createRes.data?.id || createRes.data
      if (!amendmentId) {
        ElMessage.error('创建变更申请失败，无法获取变更ID')
        return
      }
    }

    // 获取分段数据（参考新签合同逻辑）
    const periodsToSave = periodConfigRef.value?.getPeriodsForSave?.() || []
    if (periodsToSave.length > 0) {
      formData.periods = periodsToSave
    }

    // 保存变更数据
    const data = {
      amendmentId: String(amendmentId),
      contractId: String(pageData.value.contractId),
      amendmentType: formData.amendmentType,
      effectiveDate: formData.effectiveDate,
      reason: formData.reason,
      afterData: { ...formData }
    }
    const res = await saveAmendment(data)

    if (res.code === 200) {
      // 注意：分段数据已包含在 afterData 中，变更审批通过后才应用到主合同
      // 不要在此处更新主合同的分段数据
      ElMessage.success(t('common.saveSuccess'))
      // 更新页面数据
      pageData.value.amendmentId = amendmentId
      if (res.data?.amendmentNo) {
        pageData.value.amendmentNo = res.data.amendmentNo
      }
      // 退出编辑模式（参考新签合同逻辑）
      isEditing.value = false
    } else {
      ElMessage.error(res.msg || t('common.saveFailed'))
    }
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    saving.value = false
  }
}

// 提交审批
const handleSubmit = async () => {
  if (!formData.effectiveDate) {
    ElMessage.warning(t('merchant.contract.effectiveDateRequired'))
    return
  }

  try {
    await ElMessageBox.confirm(
      t('merchant.contract.submitAmendmentConfirm'),
      t('merchant.contract.confirmAction'),
      { type: 'warning' }
    )

    submitting.value = true

    // 直接使用字符串类型的 ID，避免 JavaScript 精度丢失
    let amendmentId = pageData.value.amendmentId || null

    // 如果没有 amendmentId，先创建一个
    if (!amendmentId) {
      const createRes = await createAmendment(pageData.value.contractId)
      if (createRes.code !== 200) {
        ElMessage.error(createRes.msg || '创建变更申请失败')
        return
      }
      amendmentId = createRes.data?.id || createRes.data
      if (!amendmentId) {
        ElMessage.error('创建变更申请失败，无法获取变更ID')
        return
      }
    }

    // 先保存数据 - 使用字符串
    const saveData = {
      amendmentId: String(amendmentId),
      contractId: String(pageData.value.contractId),
      amendmentType: formData.amendmentType,
      effectiveDate: formData.effectiveDate,
      reason: formData.reason,
      afterData: { ...formData }
    }
    const saveRes = await saveAmendment(saveData)
    if (saveRes.code !== 200) {
      ElMessage.error(saveRes.msg || '保存变更数据失败')
      return
    }

    // 然后提交审批
    const res = await submitAmendment(amendmentId)

    if (res.code === 200) {
      ElMessage.success(t('merchant.contract.submitAmendmentSuccess'))
      init()
    } else {
      ElMessage.error(res.msg || t('common.submitFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('提交失败:', error)
      ElMessage.error(t('common.submitFailed'))
    }
  } finally {
    submitting.value = false
  }
}

// 禁用日期（不能早于今天，不能晚于合同结束）
const disabledDate = (time) => {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  if (time.getTime() < today.getTime()) {
    return true
  }
  if (formData.contractEnd) {
    const endDate = new Date(formData.contractEnd)
    if (time.getTime() > endDate.getTime()) {
      return true
    }
  }
  return false
}

onMounted(() => {
  init()
})
</script>

<style scoped lang="scss">
.amend-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-page);

  .page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 20px;
    background: var(--bg-card);
    border-bottom: 1px solid var(--border-light);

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

  .page-body {
    flex: 1;
    display: flex;
    padding: 16px;
    overflow: hidden;

    .right-panel {
      flex: 1;
      overflow-y: auto;

      .form-card {
        .form-section {
          margin-bottom: 16px;
        }

        .change-summary {
          margin-top: 20px;
          padding: 16px;
          background: var(--bg-info-light);
          border-radius: 4px;

          .section-title {
            font-size: 14px;
            font-weight: 600;
            margin-bottom: 8px;
          }

          .summary-content {
            font-size: 13px;
            color: var(--text-regular);
            line-height: 1.6;
          }
        }
      }
    }
  }
}
</style>
