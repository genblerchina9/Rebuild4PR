<template>
  <div class="period-config">
    <!-- 操作提示 -->
    <div class="info-tip">
      <Icon name="Info" :size="16" />
      <div>
        <strong>{{ t('merchant.contract.period.tipTitle') }}</strong>
        {{ t('merchant.contract.period.tipContent') }}
      </div>
    </div>

    <!-- 分段工具栏 -->
    <div class="period-toolbar">
      <div class="toolbar-left">
        <span class="toolbar-title">{{ t('merchant.contract.period.configTitle') }}</span>
        <span class="toolbar-hint" v-if="contractStartDate && contractEndDate">
          {{ t('merchant.contract.period.contractPeriod') }} {{ formatDate(contractStartDate) }} - {{ formatDate(contractEndDate) }}，
          {{ t('merchant.contract.period.totalYears', { years: calculateYears }) }}
        </span>
      </div>
      <div class="toolbar-right">
        <el-button-group>
          <el-button
            :disabled="!isEditing || !canSplit"
            @click="handleSplitByNaturalYear"
          >
            <Icon name="Calendar" :size="14" />
            {{ t('merchant.contract.period.splitNaturalYear') }}
          </el-button>
          <el-button
            :disabled="!isEditing || !canSplit"
            @click="handleSplitByContractYear"
          >
            <Icon name="CalendarDays" :size="14" />
            {{ t('merchant.contract.period.splitContractYear') }}
          </el-button>
        </el-button-group>
        <el-button
          :disabled="!isEditing || periods.length < 2"
          @click="handleSyncFirstPeriod"
        >
          <Icon name="CopyCheck" :size="14" />
          {{ t('merchant.contract.period.syncFirstPeriod') }}
        </el-button>
        <el-button
          type="primary"
          plain
          :disabled="!isEditing"
          @click="handleAddPeriod"
        >
          <Icon name="Plus" :size="14" />
          {{ t('merchant.contract.period.addPeriod') }}
        </el-button>
      </div>
    </div>

    <!-- 分段列表 -->
    <div class="period-list" v-loading="loading">
      <template v-if="periods.length > 0">
        <PeriodCard
          v-for="(period, index) in periods"
          :key="period.id || `new-${index}`"
          :period="period"
          :index="index + 1"
          :is-last="index === periods.length - 1"
          :is-editing="isEditing"
          :lease-area="leaseArea"
          :contract-start-date="contractStartDate"
          :contract-end-date="contractEndDate"
          :sign-company-options="signCompanyOptions"
          :org-id="formData.orgId"
          @update="handleUpdatePeriod(index, $event)"
          @delete="handleDeletePeriod(index)"
          @copy="handleCopyPeriod(index)"
        />
      </template>
      <el-empty
        v-else
        :description="t('merchant.contract.period.noPeriods')"
        :image-size="100"
      >
        <template #description>
          <p>{{ t('merchant.contract.period.noPeriodsHint') }}</p>
        </template>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { contractPeriodApi } from '@/api/merchant/contractPeriod'
import PeriodCard from './PeriodCard.vue'

const { t } = useI18n()

const props = defineProps({
  contractId: { type: [String, Number], default: null },
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false },
  signCompanyOptions: { type: Array, default: () => [] }
})

const emit = defineEmits(['update:periods'])

// 状态
const loading = ref(false)
const periods = ref([])

// 计算属性
const contractStartDate = computed(() => props.formData.contractStart)
const contractEndDate = computed(() => props.formData.contractEnd)
const leaseArea = computed(() => props.formData.leaseArea || 0)

// 根据资产类型确定默认租金计算维度
const defaultRentCalcDimension = computed(() => {
  const type = props.formData.assetType || 'SHOP'
  const map = {
    SHOP: 'SQM_MONTHLY',
    OFFICE_SPACE: 'SQM_MONTHLY',
    WAREHOUSE: 'SQM_MONTHLY',
    ADVERTISING: 'MONTHLY',
    PARKING: 'MONTHLY',
    SHARED_SPACE: 'DAILY'
  }
  return map[type] || 'SQM_MONTHLY'
})

const canSplit = computed(() => {
  return contractStartDate.value && contractEndDate.value
})

const calculateYears = computed(() => {
  if (!contractStartDate.value || !contractEndDate.value) return 0
  const start = new Date(contractStartDate.value)
  const end = new Date(contractEndDate.value)
  const months = (end.getFullYear() - start.getFullYear()) * 12 + (end.getMonth() - start.getMonth())
  return Math.ceil(months / 12)
})

// 格式化日期
const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  return `${d.getFullYear()}.${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`
}

// 按自然年拆分
const handleSplitByNaturalYear = async () => {
  if (!contractStartDate.value || !contractEndDate.value) {
    ElMessage.warning(t('merchant.contract.period.selectContractDateFirst'))
    return
  }

  // 自动记录分解方式
  props.formData.splitType = 'NATURAL_YEAR'

  if (!props.contractId) {
    // 前端模拟拆分
    generateNaturalYearPeriods()
    return
  }

  try {
    loading.value = true
    const response = await contractPeriodApi.splitByNaturalYear(
      props.contractId,
      contractStartDate.value,
      contractEndDate.value
    )
    if (response.code === 200) {
      periods.value = response.data || []
      ElMessage.success(t('merchant.contract.period.splitSuccess'))
    }
  } catch (error) {
    console.error('Split by natural year failed:', error)
    // 降级到前端模拟
    generateNaturalYearPeriods()
  } finally {
    loading.value = false
  }
}

// 按合同年拆分
const handleSplitByContractYear = async () => {
  if (!contractStartDate.value || !contractEndDate.value) {
    ElMessage.warning(t('merchant.contract.period.selectContractDateFirst'))
    return
  }

  // 自动记录分解方式
  props.formData.splitType = 'CONTRACT_YEAR'

  if (!props.contractId) {
    generateContractYearPeriods()
    return
  }

  try {
    loading.value = true
    const response = await contractPeriodApi.splitByContractYear(
      props.contractId,
      contractStartDate.value,
      contractEndDate.value
    )
    if (response.code === 200) {
      periods.value = response.data || []
      ElMessage.success(t('merchant.contract.period.splitSuccess'))
    }
  } catch (error) {
    console.error('Split by contract year failed:', error)
    generateContractYearPeriods()
  } finally {
    loading.value = false
  }
}

// 前端模拟按自然年拆分
const generateNaturalYearPeriods = () => {
  if (!contractStartDate.value || !contractEndDate.value) return

  const start = new Date(contractStartDate.value)
  const end = new Date(contractEndDate.value)
  const result = []

  let currentStart = new Date(start)
  let index = 1

  while (currentStart < end) {
    let currentEnd = new Date(currentStart.getFullYear(), 11, 31) // 当年12月31日
    if (currentEnd > end) {
      currentEnd = new Date(end)
    }

    const months = calculateMonths(currentStart, currentEnd)
    const isFirst = index === 1

    result.push(createDefaultPeriod({
      periodName: `${t('merchant.contract.period.yearTitle', { num: index })}${isFirst ? `（${t('merchant.contract.period.firstNonFull')}）` : ''}`,
      startDate: formatDateForInput(currentStart),
      endDate: formatDateForInput(currentEnd),
      months,
      sortOrder: index
    }))

    currentStart = new Date(currentStart.getFullYear() + 1, 0, 1) // 下一年1月1日
    index++
  }

  periods.value = result
  ElMessage.success(t('merchant.contract.period.splitSuccess'))
}

// 前端模拟按合同年拆分
const generateContractYearPeriods = () => {
  if (!contractStartDate.value || !contractEndDate.value) return

  const start = new Date(contractStartDate.value)
  const end = new Date(contractEndDate.value)
  const result = []

  let currentStart = new Date(start)
  let index = 1

  while (currentStart < end) {
    // 合同年：从当前开始日期算起一年
    let currentEnd = new Date(currentStart)
    currentEnd.setFullYear(currentEnd.getFullYear() + 1)
    currentEnd.setDate(currentEnd.getDate() - 1) // 减一天

    if (currentEnd > end) {
      currentEnd = new Date(end)
    }

    const months = calculateMonths(currentStart, currentEnd)

    result.push(createDefaultPeriod({
      periodName: `${t('merchant.contract.period.yearTitle', { num: index })}`,
      startDate: formatDateForInput(currentStart),
      endDate: formatDateForInput(currentEnd),
      months,
      sortOrder: index
    }))

    currentStart = new Date(currentStart)
    currentStart.setFullYear(currentStart.getFullYear() + 1)
    index++
  }

  periods.value = result
  ElMessage.success(t('merchant.contract.period.splitSuccess'))
}

// 计算月数
const calculateMonths = (start, end) => {
  const months = (end.getFullYear() - start.getFullYear()) * 12 + (end.getMonth() - start.getMonth()) + 1
  // 检查是否是完整月
  const startDay = start.getDate()
  const endDay = end.getDate()
  const lastDayOfMonth = new Date(end.getFullYear(), end.getMonth() + 1, 0).getDate()

  if (startDay === 1 && endDay === lastDayOfMonth) {
    return months
  }
  // 非整月，保留一位小数
  const days = Math.ceil((end - start) / (1000 * 60 * 60 * 24)) + 1
  return (days / 30).toFixed(1)
}

// 格式化日期为 input 格式
const formatDateForInput = (date) => {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

// 创建默认分段
const createDefaultPeriod = (overrides = {}) => {
  return {
    id: null,
    periodName: overrides.periodName || t('merchant.contract.period.newPeriod'),
    startDate: overrides.startDate || '',
    endDate: overrides.endDate || '',
    months: overrides.months || 0,
    // 租金设置 - 从合同级字段读取默认值
    rentCalcType: props.formData.rentCalculation || 'FIXED', // FIXED, COMMISSION, FIXED_OR_COMMISSION, FIXED_PLUS_COMMISSION
    rentCalcDimension: defaultRentCalcDimension.value, // 根据资产类型自动设置
    standardRent: props.formData.standardRent || 0,
    monthlyRent: 0,
    commissionRate: props.formData.commissionRate || null,
    // 递增设置 - P3修复：使用正确的字段名
    increaseType: 'NONE', // NONE, PERCENT, FIXED
    increaseMethod: 'PERCENT', // PERCENT, FIXED
    increaseValue: null,
    // 其他费用（23002=物业管理费, 23003=推广费，系统预置ID）
    fees: [
      { feeItemId: '23002', feeItemName: t('merchant.contract.period.managementFee'), calcType: 'SQM_MONTHLY', amount: props.formData.managementFee || 0, hasIncrease: 1 },
      { feeItemId: '23003', feeItemName: t('merchant.contract.period.promotionFund'), calcType: 'FIXED_MONTHLY', amount: props.formData.promotionFund || 0, hasIncrease: 0 }
    ],
    // 免租期
    freeRents: [],
    // 付款方式 - 从合同级字段读取默认值
    paymentCycle: props.formData.paymentMethod || 'MONTHLY',
    billTiming: 'CURRENT',
    billDay: 25,
    dueDateType: 'DAYS_AFTER',
    paymentDays: 15,
    dueDate: 25,
    // 滞纳金
    lateFeeEnabled: 0,
    lateFeeType: 'PERCENT_DAILY',
    lateFeeValue: null,
    lateFeeCap: null,
    graceDays: 0,
    sortOrder: overrides.sortOrder || 1,
    ...overrides
  }
}

// 重置最后一个分段的递增设置（最后分段不应有递增，因为递增作用于下一分段）
const resetLastPeriodIncrease = () => {
  if (periods.value.length > 0) {
    const lastPeriod = periods.value[periods.value.length - 1]
    if (lastPeriod.increaseType && lastPeriod.increaseType !== 'NONE') {
      lastPeriod.increaseType = 'NONE'
      lastPeriod.increaseValue = null
      lastPeriod.increaseMethod = null
    }
  }
}

// 手动添加分段
const handleAddPeriod = () => {
  const lastPeriod = periods.value[periods.value.length - 1]
  let startDate = contractStartDate.value || ''
  let sortOrder = 1

  if (lastPeriod) {
    // 新分段的开始日期为上一分段的结束日期+1天
    const lastEnd = new Date(lastPeriod.endDate)
    lastEnd.setDate(lastEnd.getDate() + 1)
    startDate = formatDateForInput(lastEnd)
    sortOrder = lastPeriod.sortOrder + 1
  }

  periods.value.push(createDefaultPeriod({
    startDate,
    sortOrder
  }))
}

// 更新分段
const handleUpdatePeriod = (index, updatedPeriod) => {
  periods.value[index] = { ...periods.value[index], ...updatedPeriod }
  // 重新计算月租金
  if (updatedPeriod.standardRent !== undefined || updatedPeriod.rentCalcDimension !== undefined) {
    recalculateMonthlyRent(periods.value[index])
  }
}

// 删除分段
const handleDeletePeriod = async (index) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.contract.period.deleteConfirm'),
      t('common.deleteTitle'),
      { type: 'warning' }
    )
    periods.value.splice(index, 1)
    // 重新排序
    periods.value.forEach((p, i) => {
      p.sortOrder = i + 1
    })
    // 新的最后一个分段：重置递增设置
    resetLastPeriodIncrease()
  } catch (e) {
    // 取消删除
  }
}

// 复制分段
const handleCopyPeriod = (index) => {
  const source = periods.value[index]
  const copy = {
    ...source,
    id: null,
    periodName: `${source.periodName} ${t('merchant.contract.period.copy')}`,
    sortOrder: periods.value.length + 1
  }
  periods.value.push(copy)
  ElMessage.success(t('merchant.contract.period.copySuccess'))
}

// 同步首段设置到其他分段
const handleSyncFirstPeriod = async () => {
  if (periods.value.length < 2) return

  try {
    await ElMessageBox.confirm(
      t('merchant.contract.period.syncFirstPeriodConfirm'),
      t('common.warning'),
      { type: 'warning' }
    )

    const source = periods.value[0]
    // 需要保留的字段（每个分段独有的）
    const preserveKeys = ['id', 'periodName', 'startDate', 'endDate', 'months', 'sortOrder']

    for (let i = 1; i < periods.value.length; i++) {
      const target = periods.value[i]
      // 保存需要保留的值
      const preserved = {}
      preserveKeys.forEach(key => { preserved[key] = target[key] })

      // 复制租金设置
      target.rentCalcType = source.rentCalcType
      target.rentCalcDimension = source.rentCalcDimension
      target.standardRent = source.standardRent
      target.monthlyRent = source.monthlyRent
      // 复制扣点设置
      target.commissionCalcType = source.commissionCalcType
      target.commissionRate = source.commissionRate
      target.commissionTiers = source.commissionTiers ? JSON.parse(JSON.stringify(source.commissionTiers)) : source.commissionTiers
      // 复制递增设置（最后一段重置为 NONE）
      if (i < periods.value.length - 1) {
        target.increaseType = source.increaseType
        target.increaseMethod = source.increaseMethod
        target.increaseValue = source.increaseValue
      } else {
        target.increaseType = 'NONE'
        target.increaseMethod = null
        target.increaseValue = null
      }
      // 复制费用项（深拷贝）
      target.fees = source.fees ? JSON.parse(JSON.stringify(source.fees)) : []
      // 不复制 freeRents（免租期与分段日期相关）
      // 复制付款设置
      target.paymentCycle = source.paymentCycle
      target.billTiming = source.billTiming
      target.billDay = source.billDay
      target.dueDateType = source.dueDateType
      target.paymentDays = source.paymentDays
      target.dueDate = source.dueDate
      // 复制滞纳金
      target.lateFeeEnabled = source.lateFeeEnabled
      target.lateFeeType = source.lateFeeType
      target.lateFeeValue = source.lateFeeValue
      target.lateFeeCap = source.lateFeeCap
      target.graceDays = source.graceDays

      // 恢复保留字段
      preserveKeys.forEach(key => { target[key] = preserved[key] })
    }

    ElMessage.success(t('merchant.contract.period.syncSuccess'))
  } catch (e) {
    // 用户取消
  }
}

// 计算月租金
const recalculateMonthlyRent = (period) => {
  const area = leaseArea.value
  const rent = period.standardRent || 0

  switch (period.rentCalcDimension) {
    case 'SQM_MONTHLY':
      period.monthlyRent = rent * area
      break
    case 'SQM_DAILY':
      period.monthlyRent = rent * area * 30
      break
    case 'YEARLY':
      period.monthlyRent = rent * area / 12
      break
    case 'MONTHLY':
      period.monthlyRent = rent
      break
    case 'DAILY':
      period.monthlyRent = rent * 30
      break
    default:
      period.monthlyRent = 0
  }
}

// 后端字段名 → 前端字段名 映射
const backendToFrontend = (period) => {
  // 转换费用项字段
  const transformFeeItems = (items) => {
    if (!items || !Array.isArray(items)) return []
    return items.map(item => ({
      ...item,
      amount: item.calcValue ?? item.amount ?? 0,
      hasIncrease: item.isIncreaseEnabled ?? item.hasIncrease ?? 0
    }))
  }

  // 转换免租期字段（freeFeeItems 是 JSON 字符串如 "[1,2]"）
  const transformFreePeriods = (periods) => {
    if (!periods || !Array.isArray(periods)) return []
    return periods.map(fp => {
      let freeFeeItems = []
      try {
        freeFeeItems = JSON.parse(fp.freeFeeItems || '[]')
      } catch (e) {
        freeFeeItems = []
      }
      return {
        ...fp,
        waiveRent: freeFeeItems.includes(1),
        waiveManagement: freeFeeItems.includes(2),
        waivePromotion: freeFeeItems.includes(3)
      }
    })
  }

  return {
    ...period,
    // 租金设置
    standardRent: period.rentStandard ?? period.standardRent ?? 0,
    rentCalcDimension: period.rentUnit ?? period.rentCalcDimension ?? 'SQM_MONTHLY',
    // 其他费用
    fees: transformFeeItems(period.feeItems ?? period.fees),
    // 免租期
    freeRents: transformFreePeriods(period.freePeriods ?? period.freeRents),
    // 付款方式
    billTiming: (period.billGenerateType === 'PREPAID' ? 'ADVANCE' : period.billGenerateType) ?? period.billTiming ?? 'CURRENT',
    billDay: period.billGenerateDay ?? period.billDay ?? 25,
    dueDateType: period.dueDateType ?? 'DAYS_AFTER',
    paymentDays: period.paymentDueDays ?? period.paymentDays ?? 15,
    dueDate: period.dueDate ?? 25,
    // 滞纳金
    lateFeeEnabled: period.lateFeeEnabled ?? 0,
    lateFeeType: period.lateFeeType ?? 'PERCENT_DAILY',
    lateFeeValue: period.lateFeeValue ?? null,
    // 递增设置 - P3修复：正确转换递增字段
    increaseType: period.increaseType ?? 'NONE',
    increaseMethod: period.increaseMethod ?? 'PERCENT',
    increaseValue: period.increaseValue ?? null
  }
}

// 前端字段名 → 后端字段名 映射
const frontendToBackend = (period) => {
  console.log('frontendToBackend 输入:', JSON.stringify({
    increaseType: period.increaseType,
    increaseMethod: period.increaseMethod,
    increaseValue: period.increaseValue
  }))
  // 转换费用项字段
  const transformFeeItems = (items) => {
    if (!items || !Array.isArray(items)) return []
    return items.map(item => ({
      ...item,
      calcValue: item.amount,
      isIncreaseEnabled: item.hasIncrease ? 1 : 0
    }))
  }

  // 转换免租期字段（waiveRent/waiveManagement/waivePromotion → freeFeeItems JSON）
  const transformFreePeriods = (periods) => {
    if (!periods || !Array.isArray(periods)) return []
    return periods.map(fp => {
      const freeFeeItems = []
      if (fp.waiveRent) freeFeeItems.push(1)
      if (fp.waiveManagement) freeFeeItems.push(2)
      if (fp.waivePromotion) freeFeeItems.push(3)
      return {
        ...fp,
        freeFeeItems: JSON.stringify(freeFeeItems)
      }
    })
  }

  const result = {
    ...period,
    // 租金设置
    rentStandard: period.standardRent ?? 0,
    rentUnit: period.rentCalcDimension ?? 'SQM_MONTHLY',
    // 其他费用
    feeItems: transformFeeItems(period.fees),
    // 免租期
    freePeriods: transformFreePeriods(period.freeRents),
    // 付款方式
    billGenerateType: period.billTiming ?? 'CURRENT',
    billGenerateDay: period.billDay ?? 25,
    dueDateType: period.dueDateType ?? 'DAYS_AFTER',
    paymentDueDays: period.paymentDays ?? 15,
    dueDate: period.dueDate ?? 25,
    // 滞纳金
    lateFeeEnabled: period.lateFeeEnabled ? 1 : 0,
    lateFeeType: period.lateFeeType ?? 'PERCENT_DAILY',
    lateFeeValue: period.lateFeeValue ?? null,
    lateFeeCap: period.lateFeeCap ?? null,
    graceDays: period.graceDays ?? 0,
    // 递增设置 - increaseMethod 始终与 increaseType 保持一致
    increaseType: period.increaseType ?? 'NONE',
    increaseMethod: period.increaseType ?? 'NONE',  // 使用 increaseType 确保一致性
    increaseValue: period.increaseValue ?? null
  }
  console.log('frontendToBackend 输出:', JSON.stringify({
    increaseType: result.increaseType,
    increaseMethod: result.increaseMethod,
    increaseValue: result.increaseValue
  }))
  return result
}

// 加载分段数据
const loadPeriods = async () => {
  if (!props.contractId) return

  loading.value = true
  try {
    const response = await contractPeriodApi.getPeriodsByContractId(props.contractId)
    if (response.code === 200) {
      // 转换后端字段名为前端字段名
      periods.value = (response.data || []).map(backendToFrontend)
    }
  } catch (error) {
    console.error('Load periods failed:', error)
  } finally {
    loading.value = false
  }
}

// 暴露方法供父组件调用
defineExpose({
  periods,
  loadPeriods,
  // 直接设置分段数据（支持前端和后端格式）
  setPeriods: (data) => {
    console.log('[PeriodConfig] setPeriods 接收数据, 长度:', data?.length, data)
    if (!data || data.length === 0) {
      periods.value = []
      return
    }
    // 检测数据格式：如果包含 rentStandard 或 periodIndex 字段， 则是后端格式, 需要转换
    const firstItem = data[0] || {}
    const isBackendFormat = 'rentStandard' in firstItem || 'periodIndex' in firstItem
    console.log('[PeriodConfig] 数据格式检测, isBackendFormat:', isBackendFormat, 'firstItem:', firstItem)
    if (isBackendFormat) {
      periods.value = data.map(backendToFrontend)
      console.log('[PeriodConfig] 转换后前端格式数据:', periods.value)
    } else {
      periods.value = [...data]
      console.log('[PeriodConfig] 直接使用前端格式数据')
    }
    // 手动触发更新事件, 确保 watch 能检测到变化
    emit('update:periods', periods.value)
  },
  // 获取用于保存的分段数据（转换为后端字段名）
  getPeriodsForSave: () => {
    return periods.value.map(frontendToBackend)
  },
  validate: () => {
    if (periods.value.length === 0) {
      ElMessage.warning(t('merchant.contract.period.validateNoPeriods'))
      return false
    }
    // 校验分段日期与合同期限完全匹配
    const cs = contractStartDate.value
    const ce = contractEndDate.value
    if (cs && ce) {
      const sorted = [...periods.value].sort((a, b) => (a.startDate || '').localeCompare(b.startDate || ''))
      const firstStart = sorted[0].startDate
      const lastEnd = sorted[sorted.length - 1].endDate
      if (firstStart !== cs) {
        ElMessage.warning('首段开始日期必须等于合同开始日期（' + cs + '）')
        return false
      }
      if (lastEnd !== ce) {
        ElMessage.warning('末段结束日期必须等于合同结束日期（' + ce + '）')
        return false
      }
      // 检查分段间是否有空隙或重叠
      for (let i = 1; i < sorted.length; i++) {
        const prevEnd = new Date(sorted[i - 1].endDate)
        const curStart = new Date(sorted[i].startDate)
        const expectedStart = new Date(prevEnd)
        expectedStart.setDate(expectedStart.getDate() + 1)
        if (curStart.getTime() !== expectedStart.getTime()) {
          ElMessage.warning(`第${i}段与第${i + 1}段之间存在空隙或重叠，请调整分段日期`)
          return false
        }
      }
    }
    for (let i = 0; i < periods.value.length; i++) {
      const p = periods.value[i]
      if (!p.periodName) {
        ElMessage.warning(t('merchant.contract.period.validatePeriodFailed', { index: i + 1 }) + ': ' + t('merchant.contract.period.validatePeriodName'))
        return false
      }
      if (!p.startDate || !p.endDate) {
        ElMessage.warning(t('merchant.contract.period.validatePeriodFailed', { index: i + 1 }) + ': ' + t('merchant.contract.period.validatePeriodDates'))
        return false
      }
      if (!p.rentCalcType) {
        ElMessage.warning(t('merchant.contract.period.validatePeriodFailed', { index: i + 1 }) + ': ' + t('merchant.contract.period.validateRentCalcType'))
        return false
      }
      if (!p.standardRent || p.standardRent <= 0) {
        ElMessage.warning(t('merchant.contract.period.validatePeriodFailed', { index: i + 1 }) + ': ' + t('merchant.contract.period.validateStandardRent'))
        return false
      }
      if (!p.paymentCycle) {
        ElMessage.warning(t('merchant.contract.period.validatePeriodFailed', { index: i + 1 }) + ': ' + t('merchant.contract.period.validatePaymentCycle'))
        return false
      }
      if (!p.billTiming) {
        ElMessage.warning(t('merchant.contract.period.validatePeriodFailed', { index: i + 1 }) + ': ' + t('merchant.contract.period.validateBillTiming'))
        return false
      }
    }
    return true
  }
})

// 监听合同日期变化
watch(
  () => [props.formData.contractStart, props.formData.contractEnd],
  () => {
    // 如果已有分段，不自动重新拆分
  }
)

// 监听分段数据变化，通知父组件
watch(
  periods,
  (newVal) => {
    emit('update:periods', newVal)
  },
  { deep: true }
)

onMounted(() => {
  if (props.contractId) {
    loadPeriods()
  }
})
</script>

<style lang="scss" scoped>
.period-config {
  .info-tip {
    display: flex;
    align-items: flex-start;
    gap: 12px;
    padding: 12px 16px;
    background: var(--bg-info-light);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;
    color: var(--primary-light);
    font-size: 13px;
    line-height: 1.6;

    strong {
      margin-right: 4px;
    }
  }

  .period-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: var(--bg-section);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .toolbar-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .toolbar-title {
        font-size: 15px;
        font-weight: 600;
        color: var(--text-primary);
      }

      .toolbar-hint {
        font-size: 13px;
        color: var(--text-secondary);
      }
    }

    .toolbar-right {
      display: flex;
      align-items: center;
      gap: 12px;
    }
  }

  .period-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
    min-height: 200px;
  }
}
</style>
