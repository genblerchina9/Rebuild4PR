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
          :is-editing="isEditing"
          :lease-area="leaseArea"
          :contract-start-date="contractStartDate"
          :contract-end-date="contractEndDate"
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
  isEditing: { type: Boolean, default: false }
})

const emit = defineEmits(['update:periods'])

// 状态
const loading = ref(false)
const periods = ref([])

// 计算属性
const contractStartDate = computed(() => props.formData.contractStart)
const contractEndDate = computed(() => props.formData.contractEnd)
const leaseArea = computed(() => props.formData.leaseArea || 0)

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
  if (!props.contractId) {
    // 前端模拟拆分
    generateNaturalYearPeriods()
    return
  }

  try {
    loading.value = true
    const response = await contractPeriodApi.splitByNaturalYear(props.contractId, {
      standardRent: props.formData.standardRent,
      managementFee: props.formData.managementFee,
      promotionFund: props.formData.promotionFund
    })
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
  if (!props.contractId) {
    generateContractYearPeriods()
    return
  }

  try {
    loading.value = true
    const response = await contractPeriodApi.splitByContractYear(props.contractId, {
      standardRent: props.formData.standardRent,
      managementFee: props.formData.managementFee,
      promotionFund: props.formData.promotionFund
    })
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
    // 租金设置
    rentCalcType: 'FIXED', // FIXED, COMMISSION, GUARANTEED_HIGHER
    rentCalcDimension: 'SQM_MONTHLY', // SQM_MONTHLY, SQM_DAILY, YEARLY
    standardRent: props.formData.standardRent || 0,
    monthlyRent: 0,
    hasIncrease: 0,
    increaseRate: null,
    // 其他费用
    fees: [
      { feeItemId: null, feeItemName: t('merchant.contract.period.managementFee'), calcType: 'SQM_MONTHLY', amount: props.formData.managementFee || 0, hasIncrease: 1 },
      { feeItemId: null, feeItemName: t('merchant.contract.period.promotionFund'), calcType: 'FIXED_MONTHLY', amount: props.formData.promotionFund || 0, hasIncrease: 0 }
    ],
    // 免租期
    freeRents: [],
    // 付款方式
    paymentCycle: 'MONTHLY',
    billTiming: 'CURRENT',
    billMonthType: 'FIRST',
    billDay: 10,
    paymentDays: 10,
    lateFeeEnabled: 1,
    lateFeeRate: 0.05,
    lateFeeCap: null,
    graceDays: 3,
    sortOrder: overrides.sortOrder || 1,
    ...overrides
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
    default:
      period.monthlyRent = 0
  }
}

// 加载分段数据
const loadPeriods = async () => {
  if (!props.contractId) return

  loading.value = true
  try {
    const response = await contractPeriodApi.getPeriodsByContractId(props.contractId)
    if (response.code === 200) {
      periods.value = response.data || []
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
  validate: () => {
    if (periods.value.length === 0) {
      ElMessage.warning(t('merchant.contract.period.validateNoPeriods'))
      return false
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
    background: #eff6ff;
    border: 1px solid #bfdbfe;
    border-radius: 8px;
    margin-bottom: 16px;
    color: #1e40af;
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
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    margin-bottom: 16px;

    .toolbar-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .toolbar-title {
        font-size: 15px;
        font-weight: 600;
        color: #1e293b;
      }

      .toolbar-hint {
        font-size: 13px;
        color: #64748b;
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
