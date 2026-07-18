<template>
  <div class="fee-tab">
    <el-card shadow="never">
      <!-- 保证金 -->
      <div class="section-title">保证金</div>
      <el-table :data="depositData" border style="width: 100%" size="small">
        <el-table-column label="保证金类型" min-width="130">
          <template #default="{ row }">
            <span>{{ row.feeName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="金额" min-width="150" align="right">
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
                v-for="company in signCompanyOptions"
                :key="company.id"
                :label="company.companyName || company.orgName"
                :value="company.id"
              />
            </el-select>
            <span v-else>{{ row.signCompanyName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收款状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.received ? 'success' : 'warning'" size="small">
              {{ row.received ? '已收' : '未收' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="isEditing" label="操作" width="60" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="depositData.splice($index, 1)">
              <X :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="isEditing" style="padding: 8px 0;">
        <el-select v-model="pendingDepositNames" multiple filterable size="small" style="width: 260px; margin-right: 8px" placeholder="选择保证金类型" popper-class="table-inner-popper">
          <el-option v-for="item in depositOptions" :key="item.id" :label="item.itemName" :value="item.itemName" />
        </el-select>
        <el-button type="primary" link size="small" :disabled="!pendingDepositNames.length" @click="handleAddDeposits">
          <Plus :size="14" />
          添加保证金
        </el-button>
      </div>

      <!-- 费用项目 -->
      <div class="section-title mt-16">费用项</div>
      <el-table :data="feeData" border style="width: 100%" size="small">
        <el-table-column label="费用名称" min-width="140">
          <template #default="{ row }">
            <el-select v-if="isEditing" v-model="row.feeName" placeholder="选择费用项" size="small" filterable allow-create popper-class="table-inner-popper" style="width: 100%">
              <el-option v-for="item in feeItemOptions" :key="item.id" :label="item.itemName" :value="item.itemName" />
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
                v-for="company in signCompanyOptions"
                :key="company.id"
                :label="company.companyName || company.orgName"
                :value="company.id"
              />
            </el-select>
            <span v-else>{{ row.signCompanyName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收费方式" min-width="140" align="center">
          <template #default="{ row }">
            <el-select v-if="isEditing" v-model="row.chargeMethod" size="small" popper-class="table-inner-popper" style="width: 100%">
              <el-option label="元/㎡/月" value="SQM_MONTHLY" />
              <el-option label="月固定" value="FIXED_MONTHLY" />
              <el-option label="日固定" value="FIXED_DAILY" />
              <el-option label="一次性" value="FIXED_ONE_TIME" />
              <el-option label="销售比例" value="SALES_RATIO" />
            </el-select>
            <span v-else>{{ getChargeMethodLabel(row.chargeMethod) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="金额(元/%)" min-width="130" align="right">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.amount" :min="0" :precision="2" :controls="false" size="small" style="width: 100%" />
            <span v-else>{{ row.chargeMethod === 'SALES_RATIO' ? `${row.amount}%` : formatMoney(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="起始月份" width="130" align="center">
          <template #default="{ row }">
            <el-date-picker v-if="isEditing" v-model="row.startMonth" type="month" size="small" format="YYYY-MM" value-format="YYYY-MM" style="width: 100%" popper-class="table-inner-popper" />
            <span v-else>{{ row.startMonth || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="结束月份" width="130" align="center">
          <template #default="{ row }">
            <el-date-picker v-if="isEditing" v-model="row.endMonth" type="month" size="small" format="YYYY-MM" value-format="YYYY-MM" style="width: 100%" popper-class="table-inner-popper" />
            <span v-else>{{ row.endMonth || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="120">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.remark" size="small" placeholder="备注" />
            <span v-else>{{ row.remark || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isEditing" label="操作" width="60" align="center" fixed="right">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="feeData.splice($index, 1)">
              <X :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="isEditing" style="margin-top: 8px">
        <el-select v-model="pendingFeeNames" multiple filterable size="small" style="width: 320px; margin-right: 8px" placeholder="选择费用项" popper-class="table-inner-popper">
          <el-option v-for="item in feeItemOptions" :key="item.id" :label="item.itemName" :value="item.itemName" />
        </el-select>
        <el-button type="primary" link size="small" :disabled="!pendingFeeNames.length" @click="handleAddFees">
          <Plus :size="14" />
          添加费用项
        </el-button>
      </div>

      <!-- 支付手续费 -->
      <div class="section-title mt-16">支付手续费</div>
      <el-table :data="paymentFeeData" border style="width: 100%" size="small">
        <el-table-column label="支付方式" min-width="150">
          <template #default="{ row }">
            <el-select v-model="row.paymentMethod" placeholder="请选择" :disabled="!isEditing" size="small" popper-class="table-inner-popper" style="width: 100%">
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
                v-for="company in signCompanyOptions"
                :key="company.id"
                :label="company.companyName || company.orgName"
                :value="company.id"
              />
            </el-select>
            <span v-else>{{ row.signCompanyName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="手续费率(%)" min-width="140" align="center">
          <template #default="{ row }">
            <el-input-number v-model="row.feeRate" :min="0" :max="100" :precision="2" :controls="false" :disabled="!isEditing" size="small" style="width: 100%" />
          </template>
        </el-table-column>
        <el-table-column label="承担方" min-width="140" align="center">
          <template #default="{ row }">
            <el-select v-model="row.feeBearer" placeholder="请选择" :disabled="!isEditing" size="small" popper-class="table-inner-popper" style="width: 100%">
              <el-option label="供应商" value="MERCHANT" />
              <el-option label="商场" value="MALL" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="承担比例(%)" min-width="140" align="center">
          <template #default="{ row }">
            <el-input-number v-model="row.bearerRatio" :min="0" :max="100" :precision="2" :controls="false" :disabled="!isEditing" size="small" style="width: 100%" />
          </template>
        </el-table-column>
        <el-table-column v-if="isEditing" label="操作" width="60" fixed="right" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="paymentFeeData.splice($index, 1)">
              <X :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="isEditing" style="margin-top: 8px">
        <el-select v-model="pendingPaymentMethods" multiple filterable size="small" style="width: 320px; margin-right: 8px" placeholder="选择支付方式" popper-class="table-inner-popper">
          <el-option v-for="item in payInstrumentOptions" :key="item.instrumentCode" :label="item.instrumentName" :value="item.instrumentCode" />
        </el-select>
        <el-button type="primary" link size="small" :disabled="!pendingPaymentMethods.length" @click="handleAddPaymentFees">
          <Plus :size="14" />
          添加支付方式
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { payInstrumentApi } from '@/api/system/payInstrument'
import { getActiveFeeItems, getDefaultCompanyMap } from '@/api/system/feeItem'

const props = defineProps({
  formData: { type: Object, default: () => ({}) },
  isEditing: { type: Boolean, default: false },
  signCompanyOptions: { type: Array, default: () => [] },
  orgId: { type: [String, Number], default: null }
})

const depositData = ref([])
const feeData = ref([])
const paymentFeeData = ref([])
const payInstrumentOptions = ref([])
const feeItemOptions = ref([])
const depositOptions = ref([])

const pendingDepositNames = ref([])
const pendingFeeNames = ref([])
const pendingPaymentMethods = ref([])

const feeItemLookup = ref([])
const defaultCompanyMap = ref({})

// 加载支付工具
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

// 加载费用项和收费主体映射
const loadFeeItems = async () => {
  try {
    const effectiveOrgId = props.orgId || useUserStore()?.orgId || null
    const [feeRes, companyRes] = await Promise.all([
      getActiveFeeItems(),
      effectiveOrgId ? getDefaultCompanyMap(effectiveOrgId) : Promise.resolve({ data: {} })
    ])
    const items = (feeRes.code === 200 ? feeRes.data : feeRes) || []
    depositOptions.value = items.filter(item => item.itemCategory === 'DEPOSIT')
    feeItemOptions.value = items.filter(item => item.itemCategory !== 'DEPOSIT' && item.itemCategory !== 'RENTAL')
    feeItemLookup.value = items
    defaultCompanyMap.value = companyRes.data || {}
  } catch (e) {
    console.error('加载费用项失败:', e)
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

Promise.all([loadPayInstruments(), loadFeeItems()])
watch(() => props.orgId, () => { loadFeeItems() })

// 从父组件加载数据（仅在初始加载或详情数据有内容时覆盖内部状态）
watch(() => props.formData, (data) => {
  if (!data) return
  const fees = data.fees || []
  if (fees.length > 0) {
    depositData.value = fees.filter(f => f.feeCategory === 'DEPOSIT')
    feeData.value = fees.filter(f => f.feeCategory === 'FEE')
    paymentFeeData.value = fees.filter(f => f.feeCategory === 'PAYMENT_FEE')
  }
}, { immediate: true, deep: false })

// 收费主体名
const getSignCompanyName = (signCompanyId) => {
  if (!signCompanyId) return ''
  const company = props.signCompanyOptions.find(c => String(c.id) === String(signCompanyId))
  return company ? (company.companyName || company.orgName) : ''
}

const onSignCompanyChange = (signCompanyId, row) => {
  row.signCompanyId = signCompanyId
  row.signCompanyName = getSignCompanyName(signCompanyId)
}

// 保证金
const handleAddDeposits = () => {
  pendingDepositNames.value.forEach(name => {
    const defaultSignCompanyId = getDefaultSignCompanyId(name)
    depositData.value.push({
      id: null,
      feeCategory: 'DEPOSIT',
      feeName: name,
      amount: 0,
      received: 0,
      signCompanyId: defaultSignCompanyId,
      signCompanyName: getSignCompanyName(defaultSignCompanyId)
    })
  })
  pendingDepositNames.value = []
}

// 费用项
const handleAddFees = () => {
  pendingFeeNames.value.forEach(name => {
    const defaultSignCompanyId = getDefaultSignCompanyId(name)
    feeData.value.push({
      id: null,
      feeCategory: 'FEE',
      feeName: name,
      signCompanyId: defaultSignCompanyId,
      signCompanyName: getSignCompanyName(defaultSignCompanyId),
      chargeMethod: 'FIXED_MONTHLY',
      amount: 0,
      startMonth: props.formData.startDate ? props.formData.startDate.substring(0, 7) : '',
      endMonth: props.formData.endDate ? props.formData.endDate.substring(0, 7) : '',
      remark: ''
    })
  })
  pendingFeeNames.value = []
}

// 手续费
const handleAddPaymentFees = () => {
  pendingPaymentMethods.value.forEach(method => {
    const defaultSignCompanyId = props.signCompanyOptions.length > 0 ? props.signCompanyOptions[0].id : null
    paymentFeeData.value.push({
      id: null,
      feeCategory: 'PAYMENT_FEE',
      feeName: method,
      paymentMethod: method,
      signCompanyId: defaultSignCompanyId,
      signCompanyName: getSignCompanyName(defaultSignCompanyId),
      feeRate: 0,
      feeBearer: 'MERCHANT',
      bearerRatio: 100
    })
  })
  pendingPaymentMethods.value = []
}

const getChargeMethodLabel = (method) => {
  const map = { SQM_MONTHLY: '元/㎡/月', FIXED_MONTHLY: '月固定', FIXED_DAILY: '日固定', FIXED_ONE_TIME: '一次性', SALES_RATIO: '销售比例' }
  return map[method] || method || '-'
}

const formatMoney = (value) => {
  if (value === null || value === undefined) return '-'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

defineExpose({ depositData, feeData, paymentFeeData })
</script>

<style lang="scss" scoped>
.fee-tab {
  :deep(.el-card__body) { padding: 16px 20px; }
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}
.mt-16 { margin-top: 16px; }
</style>

<style lang="scss">
.table-inner-popper { z-index: 9999 !important; }
</style>
