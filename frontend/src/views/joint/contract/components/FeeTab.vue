<template>
  <div class="fee-tab">
    <el-card shadow="never">
      <!-- 保证金 -->
      <div class="section-title">{{ t('joint.contract.sectionDeposit') }}</div>
      <el-table :data="depositData" border style="width: 100%" size="small">
        <el-table-column :label="t('joint.contract.depositType')" prop="depositType" min-width="130" />
        <el-table-column :label="t('joint.contract.feeName')" prop="feeName" min-width="130" />
        <el-table-column :label="t('joint.contract.amount')" min-width="150" align="right">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.amount" :min="0" :precision="2" :controls="false" size="small" style="width: 130px" />
            <span v-else>{{ formatMoney(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收费主体" min-width="150">
          <template #default="{ row }">
            <el-select
              v-if="isEditing"
              v-model="row.signCompanyId"
              size="small"
              filterable
              placeholder="请选择"
              style="width: 100%"
              popper-class="table-inner-popper"
              @change="(val) => onSignCompanyChange(val, row)"
            >
              <el-option
                v-for="company in props.signCompanyOptions"
                :key="company.id"
                :label="company.companyName || company.orgName"
                :value="company.id"
              />
            </el-select>
            <span v-else>{{ row.signCompanyName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.contract.receivedStatus')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.received ? 'success' : 'warning'" size="small">
              {{ row.received ? t('joint.contract.received') : t('joint.contract.notReceived') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="isEditing" :label="t('common.operation')" width="60" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="depositData.splice($index, 1)">
              <X :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="isEditing" style="padding: 8px 0;">
        <el-select v-model="pendingDepositTypes" multiple filterable size="small" style="width: 260px; margin-right: 8px" :placeholder="t('joint.contract.depositType')" popper-class="table-inner-popper">
          <el-option label="经营保证金" value="经营保证金" />
          <el-option label="装修保证金" value="装修保证金" />
          <el-option label="质量保证金" value="质量保证金" />
        </el-select>
        <el-button type="primary" link size="small" :disabled="!pendingDepositTypes.length" @click="handleAddDeposits">
          <Plus :size="14" />
          {{ t('joint.contract.addDeposit') }}
        </el-button>
      </div>

      <!-- 费用项目 - 内联表格编辑 -->
      <div class="section-title mt-16">
        {{ t('joint.contract.sectionFeeItem') }}
      </div>
      <el-table :data="feeData" border style="width: 100%" size="small">
        <el-table-column :label="t('joint.contract.feeName')" min-width="140">
          <template #default="{ row }">
            <el-select v-if="isEditing" v-model="row.feeName" :placeholder="t('joint.contract.feeItemPlaceholder')" size="small" filterable allow-create popper-class="table-inner-popper" style="width: 100%">
              <el-option :label="t('joint.contract.promotionFee')" value="推广费" />
              <el-option :label="t('joint.contract.posFee')" value="POS使用费" />
              <el-option :label="t('joint.contract.operationManagementFee')" value="运营管理费" />
              <el-option :label="t('joint.contract.propertyManagementFee')" value="物业管理费" />
              <el-option :label="t('joint.contract.adFee')" value="广告位使用费" />
              <el-option :label="t('joint.contract.other')" value="其他" />
            </el-select>
            <span v-else>{{ row.feeName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收费主体" min-width="150">
          <template #default="{ row }">
            <el-select
              v-if="isEditing"
              v-model="row.signCompanyId"
              size="small"
              filterable
              placeholder="请选择"
              style="width: 100%"
              popper-class="table-inner-popper"
              @change="(val) => onSignCompanyChange(val, row)"
            >
              <el-option
                v-for="company in props.signCompanyOptions"
                :key="company.id"
                :label="company.companyName || company.orgName"
                :value="company.id"
              />
            </el-select>
            <span v-else>{{ row.signCompanyName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.contract.chargeMethod')" min-width="150" align="center">
          <template #default="{ row }">
            <el-select v-if="isEditing" v-model="row.chargeMethod" size="small" popper-class="table-inner-popper" style="width: 100%">
              <el-option :label="t('joint.contract.sqmMonthly')" value="SQM_MONTHLY" />
              <el-option :label="t('joint.contract.monthlyFixed')" value="FIXED_MONTHLY" />
              <el-option :label="t('joint.contract.dailyFixed')" value="FIXED_DAILY" />
              <el-option :label="t('joint.contract.oneTimeFixed')" value="FIXED_ONE_TIME" />
              <el-option :label="t('joint.contract.salesRatioAmount')" value="SALES_RATIO" />
            </el-select>
            <span v-else>{{ getChargeMethodLabel(row.chargeMethod) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="getAmountLabel()" min-width="140" align="right">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.amount" :min="0" :precision="2" :controls="false" size="small" style="width: 100%" />
            <span v-else>{{ row.chargeMethod === 'SALES_RATIO' ? `${row.amount}%` : formatMoney(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.contract.startMonth')" width="140" align="center">
          <template #default="{ row }">
            <el-date-picker v-if="isEditing" v-model="row.startMonth" type="month" size="small" format="YYYY-MM" value-format="YYYY-MM" style="width: 100%" popper-class="table-inner-popper" />
            <span v-else>{{ row.startMonth || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.contract.endMonth')" width="140" align="center">
          <template #default="{ row }">
            <el-date-picker v-if="isEditing" v-model="row.endMonth" type="month" size="small" format="YYYY-MM" value-format="YYYY-MM" :placeholder="t('joint.contract.endMonthPlaceholder')" style="width: 100%" popper-class="table-inner-popper" />
            <span v-else>{{ row.endMonth || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.remark')" min-width="120">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.remark" size="small" :placeholder="t('common.remarkPlaceholder')" />
            <span v-else>{{ row.remark || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isEditing" :label="t('common.operation')" width="60" align="center" fixed="right">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="handleDeleteFee($index)">
              <X :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="isEditing" style="margin-top: 8px">
        <el-select v-model="pendingFeeNames" multiple filterable size="small" style="width: 320px; margin-right: 8px" :placeholder="t('joint.contract.feeItemPlaceholder')" popper-class="table-inner-popper">
          <el-option :label="t('joint.contract.promotionFee')" value="推广费" />
          <el-option :label="t('joint.contract.posFee')" value="POS使用费" />
          <el-option :label="t('joint.contract.operationManagementFee')" value="运营管理费" />
          <el-option :label="t('joint.contract.propertyManagementFee')" value="物业管理费" />
          <el-option :label="t('joint.contract.adFee')" value="广告位使用费" />
          <el-option :label="t('joint.contract.other')" value="其他" />
        </el-select>
        <el-button type="primary" link size="small" :disabled="!pendingFeeNames.length" @click="handleAddFees">
          <Plus :size="14" />
          {{ t('joint.contract.addFeeItem') }}
        </el-button>
      </div>

      <!-- 支付方式手续费 -->
      <div class="section-title mt-16">
        {{ t('joint.contract.sectionPaymentFee') }}
      </div>
      <el-table :data="paymentFeeData" border style="width: 100%" size="small">
        <el-table-column :label="t('joint.contract.selectPaymentMethod')" min-width="150">
          <template #default="{ row }">
            <el-select v-model="row.paymentMethod" :placeholder="t('joint.contract.selectPaymentMethod')" :disabled="!isEditing" size="small" popper-class="table-inner-popper" style="width: 100%">
              <el-option v-for="item in payInstrumentOptions" :key="item.instrumentCode" :label="item.instrumentName" :value="item.instrumentCode" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="收费主体" min-width="150">
          <template #default="{ row }">
            <el-select
              v-if="isEditing"
              v-model="row.signCompanyId"
              size="small"
              filterable
              placeholder="请选择"
              style="width: 100%"
              popper-class="table-inner-popper"
              @change="(val) => onSignCompanyChange(val, row)"
            >
              <el-option
                v-for="company in props.signCompanyOptions"
                :key="company.id"
                :label="company.companyName || company.orgName"
                :value="company.id"
              />
            </el-select>
            <span v-else>{{ row.signCompanyName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.contract.feeRateLabel') + ' (%)'" min-width="140" align="center">
          <template #default="{ row }">
            <el-input-number v-model="row.feeRate" :min="0" :max="100" :precision="2" :controls="false" :disabled="!isEditing" size="small" style="width: 100%" />
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.contract.bearerLabel')" min-width="140" align="center">
          <template #default="{ row }">
            <el-select v-model="row.feeBearer" :placeholder="t('joint.contract.bearerLabel')" :disabled="!isEditing" size="small" popper-class="table-inner-popper" style="width: 100%">
              <el-option :label="t('joint.contract.feeBearerMerchant')" value="MERCHANT" />
              <el-option :label="t('joint.contract.feeBearerMall')" value="MALL" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.contract.bearerRatioLabel') + ' (%)'" min-width="140" align="center">
          <template #default="{ row }">
            <el-input-number v-model="row.bearerRatio" :min="0" :max="100" :precision="2" :controls="false" :disabled="!isEditing" size="small" style="width: 100%" />
          </template>
        </el-table-column>
        <el-table-column v-if="isEditing" :label="t('common.operation')" width="60" fixed="right" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="handleDeletePaymentFee($index)">
              <X :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="isEditing" style="margin-top: 8px">
        <el-select v-model="pendingPaymentMethods" multiple filterable size="small" style="width: 320px; margin-right: 8px" :placeholder="t('joint.contract.selectPaymentMethod')" popper-class="table-inner-popper">
          <el-option v-for="item in payInstrumentOptions" :key="item.instrumentCode" :label="item.instrumentName" :value="item.instrumentCode" />
        </el-select>
        <el-button type="primary" link size="small" :disabled="!pendingPaymentMethods.length" @click="handleAddPaymentFees">
          <Plus :size="14" />
          {{ t('joint.contract.addPaymentMethod') }}
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getPaymentFees, savePaymentFees } from '@/api/joint/contract'
import { payInstrumentApi } from '@/api/system/payInstrument'
import { getActiveFeeItems, getDefaultCompanyMap } from '@/api/system/feeItem'

const { t } = useI18n()

const props = defineProps({
  contractId: {
    type: [String, Number],
    default: null
  },
  formData: {
    type: Object,
    default: () => ({})
  },
  isEditing: {
    type: Boolean,
    default: false
  },
  signCompanyOptions: {
    type: Array,
    default: () => []
  },
  orgId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['update:modelValue'])

const paymentFeeData = ref([])
const feeData = ref([])
const depositData = ref([])
const payInstrumentOptions = ref([])

// 多选暂存
const pendingDepositTypes = ref([])
const pendingFeeNames = ref([])
const pendingPaymentMethods = ref([])

const loadPayInstruments = async () => {
  try {
    const res = await payInstrumentApi.getList()
    if (res && res.data) {
      const list = Array.isArray(res.data) ? res.data : (res.data.records || [])
      payInstrumentOptions.value = list.filter(item => item.status === 1)
    }
  } catch (e) {
    console.error('加载支付工具失败:', e)
  }
}

loadPayInstruments()

const loadData = async () => {
  if (!props.contractId) return
  try {
    const res = await getPaymentFees(props.contractId)
    if (res.data && res.data.length > 0) {
      paymentFeeData.value = res.data
    } else {
      paymentFeeData.value = []
    }
  } catch (error) {
    console.error('加载支付手续费失败:', error)
  }
}

/**
 * 从父组件加载保证金和费用项目数据（来自getContractDetail返回的数据）
 */
const loadFromParent = (data) => {
  if (data.deposits && Array.isArray(data.deposits)) {
    depositData.value = data.deposits
  }
  if (data.feeItems && Array.isArray(data.feeItems)) {
    feeData.value = data.feeItems
  }
}

const saveData = async () => {
  if (!props.contractId) return
  await savePaymentFees(props.contractId, paymentFeeData.value)
}

watch(() => props.contractId, (id) => {
  if (id) loadData()
}, { immediate: true })

// Watch formData for deposit/feeItems from parent (loaded via getContractDetail)
watch(() => props.formData, (data) => {
  if (data) {
    if (data.deposits && Array.isArray(data.deposits) && data.deposits.length > 0) {
      depositData.value = data.deposits
    }
    if (data.feeItems && Array.isArray(data.feeItems) && data.feeItems.length > 0) {
      feeData.value = data.feeItems
    }
  }
}, { immediate: true, deep: false })

watch(() => paymentFeeData.value, () => {
  emit('update:modelValue', {
    paymentFees: paymentFeeData.value
  })
}, { deep: true })

// 收费方式映射
const getChargeMethodLabel = (method) => {
  const map = {
    SQM_MONTHLY: t('joint.contract.sqmMonthly'),
    FIXED_MONTHLY: t('joint.contract.monthlyFixed'),
    FIXED_DAILY: t('joint.contract.dailyFixed'),
    FIXED_ONE_TIME: t('joint.contract.oneTimeFixed'),
    SALES_RATIO: t('joint.contract.salesRatioAmount')
  }
  return map[method] || method || '-'
}

// 金额列标题
const getAmountLabel = () => {
  return t('joint.contract.amount') + '（' + t('joint.contract.unitYuan') + '/%' + '）'
}

// 保证金 - 批量添加
const handleAddDeposits = () => {
  pendingDepositTypes.value.forEach(type => {
    const defaultSignCompanyId = props.signCompanyOptions.length > 0 ? props.signCompanyOptions[0].id : null
    depositData.value.push({
      depositType: type,
      feeName: type,
      amount: 0,
      received: false,
      signCompanyId: defaultSignCompanyId,
      signCompanyName: getSignCompanyName(defaultSignCompanyId)
    })
  })
  pendingDepositTypes.value = []
}

// 费用项目 - 批量添加
const handleAddFees = () => {
  pendingFeeNames.value.forEach(name => {
    const defaultSignCompanyId = getDefaultSignCompanyId(name)
    const defaultSignCompanyName = getSignCompanyName(defaultSignCompanyId)
    feeData.value.push({
      id: null,
      feeName: name,
      signCompanyId: defaultSignCompanyId,
      signCompanyName: defaultSignCompanyName,
      chargeMethod: 'FIXED_MONTHLY',
      amount: 0,
      startMonth: '',
      endMonth: '',
      remark: ''
    })
  })
  pendingFeeNames.value = []
}

const feeItemLookup = ref([])   // base_fee_item 列表（用于 feeName → feeItemId 匹配）
const defaultCompanyMap = ref({}) // { feeItemId: signCompanyId }

// 加载费用项和收费主体映射
const loadFeeItemCompanyMap = async () => {
  try {
    const [feeRes, companyRes] = await Promise.all([
      getActiveFeeItems(),
      props.orgId ? getDefaultCompanyMap(props.orgId) : Promise.resolve({ data: {} })
    ])
    feeItemLookup.value = (feeRes.data || []).filter(item => item.itemCategory !== 'RENTAL')
    defaultCompanyMap.value = companyRes.data || {}
  } catch (e) {
    console.error('加载费用项收费主体映射失败:', e)
  }
}

// 通过费用名查找 feeItemId，再匹配默认收费主体
const getDefaultSignCompanyId = (feeName) => {
  if (!feeName) {
    if (props.signCompanyOptions.length > 0) return props.signCompanyOptions[0].id
    return null
  }
  const matched = feeItemLookup.value.find(item => item.itemName === feeName)
  if (matched && defaultCompanyMap.value[matched.id]) {
    return defaultCompanyMap.value[matched.id]
  }
  if (props.signCompanyOptions.length > 0) return props.signCompanyOptions[0].id
  return null
}

onMounted(() => { loadFeeItemCompanyMap() })
watch(() => props.orgId, () => { loadFeeItemCompanyMap() })

const getSignCompanyName = (signCompanyId) => {
  if (!signCompanyId) return ''
  const company = props.signCompanyOptions.find(c => String(c.id) === String(signCompanyId))
  return company ? (company.companyName || company.orgName) : ''
}

const onSignCompanyChange = (signCompanyId, row) => {
  row.signCompanyId = signCompanyId
  row.signCompanyName = getSignCompanyName(signCompanyId)
}

const handleDeleteFee = (index) => {
  feeData.value.splice(index, 1)
}

// 手续费 - 批量添加
const handleAddPaymentFees = () => {
  pendingPaymentMethods.value.forEach(method => {
    const defaultSignCompanyId = props.signCompanyOptions.length > 0 ? props.signCompanyOptions[0].id : null
    paymentFeeData.value.push({
      paymentMethod: method,
      feeName: method,
      signCompanyId: defaultSignCompanyId,
      signCompanyName: getSignCompanyName(defaultSignCompanyId),
      feeRate: 0,
      feeBearer: 'MERCHANT',
      bearerRatio: 100
    })
  })
  pendingPaymentMethods.value = []
}

const handleDeletePaymentFee = (index) => {
  paymentFeeData.value.splice(index, 1)
}

const handleSavePaymentFees = async () => {
  try {
    await saveData()
    ElMessage.success(t('joint.contract.saveSuccess'))
  } catch (error) {
    // Error already handled
  }
}

const formatMoney = (value) => {
  if (value === null || value === undefined) return '-'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

defineExpose({ loadData, saveData, depositData, feeData, paymentFeeData })
</script>

<style lang="scss" scoped>
.fee-tab {
  :deep(.el-card__body) {
    padding: 16px 20px;
  }
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

.hint-text {
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: normal;
}

.mt-16 {
  margin-top: 16px;
}
</style>

<style lang="scss">
.table-inner-popper {
  z-index: 9999 !important;
}
</style>
