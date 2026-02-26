<template>
  <div class="monthly-fee-table">
    <!-- 操作提示 -->
    <div class="info-tip">
      <Icon name="Info" :size="16" />
      <div>
        <strong>{{ t('merchant.contract.monthlyFee.tipTitle') }}</strong>
        {{ t('merchant.contract.monthlyFee.tipContent') }}
      </div>
    </div>

    <!-- 汇总卡片 -->
    <el-row :gutter="16" class="summary-cards" v-if="hasData">
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon total">
            <Icon name="Receipt" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.contract.monthlyFee.totalOriginal') }}</div>
            <div class="summary-value">{{ formatMoney(summary.totalOriginalAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon free">
            <Icon name="Tag" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.contract.monthlyFee.freeLegend') }}</div>
            <div class="summary-value text-success">-{{ formatMoney(summary.totalFreeAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon actual">
            <Icon name="Wallet" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.contract.monthlyFee.actualAmount') }}</div>
            <div class="summary-value text-primary">{{ formatMoney(summary.totalActualAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon increase">
            <Icon name="TrendingUp" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.contract.monthlyFee.increaseLegend') }}</div>
            <div class="summary-value text-warning">+{{ formatMoney(summary.totalIncreaseAmount) }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <span class="toolbar-title">{{ t('merchant.contract.monthlyFee.title') }}</span>
        <span class="toolbar-hint" v-if="summary.totalMonths">
          {{ t('merchant.contract.monthlyFee.summaryHint', { months: summary.totalMonths, amount: formatMoney(summary.totalActualAmount) }) }}
        </span>
      </div>
      <div class="toolbar-right">
        <el-button
          type="primary"
          :loading="generating"
          :disabled="!isEditing || !canGenerate"
          @click="handleGenerate"
        >
          <Icon name="RefreshCw" :size="14" />
          {{ hasData ? t('merchant.contract.monthlyFee.regenerate') : t('merchant.contract.monthlyFee.generate') }}
        </el-button>
        <el-button
          v-if="hasData && isEditing"
          @click="handleAddFee"
        >
          <Icon name="Plus" :size="14" />
          {{ t('merchant.contract.monthlyFee.addFee') }}
        </el-button>
        <el-button
          v-if="hasData && isEditing"
          @click="handleBatchAddFee"
        >
          <Icon name="ListPlus" :size="14" />
          {{ t('merchant.contract.monthlyFee.batchAddFee') }}
        </el-button>
        <el-button
          v-if="hasData && isEditing"
          @click="handleImport"
        >
          <Icon name="Upload" :size="14" />
          {{ t('merchant.contract.monthlyFee.importFee') }}
        </el-button>
        <el-button
          :disabled="!hasData"
          @click="handleExport"
        >
          <Icon name="Download" :size="14" />
          {{ t('merchant.contract.monthlyFee.exportExcel') }}
        </el-button>
      </div>
    </div>

    <!-- 表格 -->
    <div class="table-container" v-loading="loading">
      <template v-if="hasData">
        <el-table
          ref="tableRef"
          :data="tableData"
          border
          stripe
          show-summary
          :summary-method="getSummaries"
          size="small"
          max-height="500"
          :row-class-name="getRowClassName"
        >
          <el-table-column prop="yearMonth" :label="t('merchant.contract.monthlyFee.yearMonth')" width="100" fixed="left" align="center" header-align="center" />
          <el-table-column prop="periodNum" :label="t('merchant.contract.monthlyFee.periodNum')" width="70" align="center" header-align="center" />
          <el-table-column prop="dateRange" :label="t('merchant.contract.monthlyFee.dateRange')" width="130" align="center" header-align="center">
            <template #default="{ row }">
              {{ formatDateRange(row.monthStartDate, row.monthEndDate) }}
            </template>
          </el-table-column>
          <el-table-column prop="billDate" :label="t('merchant.contract.monthlyFee.billDate')" width="110" align="center" header-align="center" />

          <!-- 来源列 -->
          <el-table-column :label="t('merchant.contract.monthlyFee.feeSource')" width="100" align="center" header-align="center">
            <template #default="{ row }">
              <el-tag :type="row.feeSource === 'MANUAL' ? 'warning' : 'info'" size="small">
                {{ row.feeSource === 'MANUAL'
                  ? t('merchant.contract.monthlyFee.feeSourceManual')
                  : t('merchant.contract.monthlyFee.feeSourceContract') }}
              </el-tag>
            </template>
          </el-table-column>

          <!-- 费用列 - 动态生成 -->
          <el-table-column
            v-for="feeItem in feeItemColumns"
            :key="feeItem.key"
            :label="feeItem.label"
            :prop="feeItem.key"
            min-width="120"
            align="right"
            header-align="center"
          >
            <template #default="{ row }">
              <div class="fee-cell" :class="{ 'free-row': row.fees[feeItem.key]?.isFree, 'increase-row': row.fees[feeItem.key]?.isIncreaseApplied }">
                <span :class="{ 'free-fee': row.fees[feeItem.key]?.isFree }">
                  {{ formatMoney(row.fees[feeItem.key]?.amount) }}
                </span>
                <el-tag
                  v-if="row.fees[feeItem.key]?.isFree"
                  type="success"
                  size="small"
                  effect="light"
                >
                  {{ t('merchant.contract.monthlyFee.freeTag') }}
                </el-tag>
                <el-tag
                  v-if="row.fees[feeItem.key]?.isIncreaseApplied"
                  type="warning"
                  size="small"
                  effect="light"
                >
                  +{{ row.fees[feeItem.key]?.increaseRate || 0 }}{{ row.fees[feeItem.key]?.increaseType === 'FIXED' ? '元' : '%' }}
                </el-tag>
              </div>
            </template>
          </el-table-column>

          <el-table-column prop="totalAmount" :label="t('merchant.contract.monthlyFee.totalAmount')" width="120" align="right" header-align="center" fixed="right">
            <template #default="{ row }">
              <span class="total-amount" :class="{ 'free-row': row.isAllFree }">{{ formatMoney(row.totalAmount) }}</span>
            </template>
          </el-table-column>

          <el-table-column :label="t('merchant.contract.monthlyFee.remark')" width="150" show-overflow-tooltip header-align="center">
            <template #default="{ row }">
              <div class="remark-cell">
                <template v-if="row.isNonFullMonth">
                  <el-tag type="info" size="small">{{ t('merchant.contract.monthlyFee.nonFullMonth') }}</el-tag>
                </template>
                <template v-if="row.hasFreePeriod">
                  <el-tag type="success" size="small">{{ t('merchant.contract.monthlyFee.hasFreePeriod') }}</el-tag>
                </template>
                <span v-if="row.remark" class="remark-text">{{ row.remark }}</span>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <el-empty
        v-else
        :description="t('merchant.contract.monthlyFee.noData')"
        :image-size="100"
      >
        <template #description>
          <p>{{ t('merchant.contract.monthlyFee.noDataHint') }}</p>
        </template>
      </el-empty>
    </div>

    <!-- 图例说明 -->
    <div class="legend" v-if="hasData">
      <span class="legend-item">
        <el-tag type="success" size="small">{{ t('merchant.contract.monthlyFee.freeTag') }}</el-tag>
        {{ t('merchant.contract.monthlyFee.freeLegend') }}
      </span>
      <span class="legend-item">
        <el-tag type="warning" size="small">+5%</el-tag>
        {{ t('merchant.contract.monthlyFee.increaseLegend') }}
      </span>
      <span class="legend-item">
        <el-tag type="info" size="small">{{ t('merchant.contract.monthlyFee.nonFullMonth') }}</el-tag>
        {{ t('merchant.contract.monthlyFee.nonFullMonthLegend') }}
      </span>
      <span class="legend-item">
        <el-tag type="warning" size="small">{{ t('merchant.contract.monthlyFee.feeSourceManual') }}</el-tag>
        {{ t('merchant.contract.monthlyFee.feeSourceManual') }}
      </span>
    </div>

    <!-- 费用录入弹窗 -->
    <FeeEntryDialog
      v-model:visible="showFeeEntryDialog"
      :contract-id="contractId"
      :form-data="formData"
      @success="handleFeeEntrySuccess"
    />

    <!-- 批量录入弹窗 -->
    <BatchFeeDialog
      v-model:visible="showBatchFeeDialog"
      :contract-id="contractId"
      @success="handleBatchFeeSuccess"
    />

    <!-- 导入弹窗 -->
    <ImportFeeDialog
      v-model:visible="showImportDialog"
      :contract-id="contractId"
      @success="handleImportSuccess"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { contractMonthlyFeeApi } from '@/api/merchant/contractMonthlyFee'
import FeeEntryDialog from './dialogs/FeeEntryDialog.vue'
import BatchFeeDialog from './dialogs/BatchFeeDialog.vue'
import ImportFeeDialog from './dialogs/ImportFeeDialog.vue'

const { t } = useI18n()

const props = defineProps({
  contractId: { type: [String, Number], default: null },
  formData: { type: Object, required: true },
  periods: { type: Array, default: () => [] },
  isEditing: { type: Boolean, default: false }
})

// Emit
const emit = defineEmits(['refresh'])

// 状态
const loading = ref(false)
const generating = ref(false)
const tableRef = ref()
const tableData = ref([])
const summary = ref({
  totalMonths: 0,
  totalOriginalAmount: 0,
  totalFreeAmount: 0,
  totalActualAmount: 0,
  totalIncreaseAmount: 0
})

// 弹窗状态
const showFeeEntryDialog = ref(false)
const showBatchFeeDialog = ref(false)
const showImportDialog = ref(false)

// 计算属性
const hasData = computed(() => tableData.value.length > 0)

const canGenerate = computed(() => {
  // 需要有合同期限
  return props.formData.contractStart && props.formData.contractEnd
})

// 费用项列（动态生成）
const feeItemColumns = computed(() => {
  const columns = []
  const feeKeys = new Set()

  // 从表格数据中提取所有费用项
  tableData.value.forEach(row => {
    if (row.fees) {
      Object.keys(row.fees).forEach(key => feeKeys.add(key))
    }
  })

  feeKeys.forEach(key => {
    columns.push({
      key,
      label: getFeeItemLabel(key)
    })
  })

  // 如果没有数据，显示默认列
  if (columns.length === 0) {
    columns.push(
      { key: 'rent', label: t('merchant.contract.monthlyFee.rent') },
      { key: 'managementFee', label: t('merchant.contract.monthlyFee.managementFee') },
      { key: 'promotionFund', label: t('merchant.contract.monthlyFee.promotionFund') }
    )
  }

  // 【P3修复】租金列放在第一位（费用名称包含"租"的列排在前面）
  columns.sort((a, b) => {
    const aIsRent = a.label.includes('租') || a.key === 'rent'
    const bIsRent = b.label.includes('租') || b.key === 'rent'
    if (aIsRent && !bIsRent) return -1
    if (!aIsRent && bIsRent) return 1
    return 0
  })

  return columns
})

// 获取费用项标签
const getFeeItemLabel = (key) => {
  const labelMap = {
    rent: t('merchant.contract.monthlyFee.rent'),
    managementFee: t('merchant.contract.monthlyFee.managementFee'),
    promotionFund: t('merchant.contract.monthlyFee.promotionFund'),
    deposit: t('merchant.contract.monthlyFee.deposit')
  }
  return labelMap[key] || key
}

// 格式化金额
const formatMoney = (value) => {
  if (value === null || value === undefined) return '-'
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 格式化日期范围 (如 02/15-02/28)
const formatDateRange = (startDate, endDate) => {
  if (!startDate || !endDate) return '-'
  const formatShort = (dateStr) => {
    const d = new Date(dateStr)
    return `${String(d.getMonth() + 1).padStart(2, '0')}/${String(d.getDate()).padStart(2, '0')}`
  }
  return `${formatShort(startDate)} - ${formatShort(endDate)}`
}

// 格式化数字
const formatNumber = (value) => {
  if (value === null || value === undefined) return '-'
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 0,
    maximumFractionDigits: 2
  })
}

// 行样式
const getRowClassName = ({ row }) => {
  const classes = []
  if (row.feeSource === 'MANUAL') {
    classes.push('manual-fee-row')
  }
  if (row.isAllFree) {
    classes.push('all-free-row')
  }
  return classes.join(' ')
}

// 生成月度费用分解
const handleGenerate = async () => {
  if (!props.contractId) {
    // 前端模拟生成
    generateMockData()
    return
  }

  // 确认提示
  try {
    await ElMessageBox.confirm(
      hasData.value
        ? t('merchant.contract.monthlyFee.regenerateConfirm')
        : t('merchant.contract.monthlyFee.generateConfirm'),
      t('common.tip'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  generating.value = true
  try {
    const api = hasData.value
      ? contractMonthlyFeeApi.regenerateMonthlyFees
      : contractMonthlyFeeApi.generateMonthlyFees

    const response = await api(props.contractId)
    if (response.code === 200) {
      // 生成成功后重新加载数据
      await loadData()
      ElMessage.success(t('merchant.contract.monthlyFee.generateSuccess'))
      emit('refresh')
    } else {
      ElMessage.error(response.message || t('merchant.contract.monthlyFee.generateFailed'))
    }
  } catch (error) {
    console.error('Generate monthly fees failed:', error)
    // 降级到模拟数据
    generateMockData()
  } finally {
    generating.value = false
  }
}

// 查找当前月份属于哪个分段
const findPeriodForDate = (date, periods) => {
  const dateStr = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
  for (const period of periods) {
    if (period.startDate && period.endDate && dateStr >= period.startDate && dateStr <= period.endDate) {
      return period
    }
  }
  return null
}

// 前端模拟生成数据（考虑递增设置）
const generateMockData = () => {
  if (!props.formData.contractStart || !props.formData.contractEnd) {
    ElMessage.warning(t('merchant.contract.monthlyFee.noContractPeriod'))
    return
  }

  const startDate = new Date(props.formData.contractStart)
  const endDate = new Date(props.formData.contractEnd)
  const leaseArea = props.formData.leaseArea || 100
  const standardRent = props.formData.standardRent || 100
  const managementFee = props.formData.managementFee || 5
  const promotionFund = props.formData.promotionFund || 500

  // 计算各分段的累计递增倍数（递增只影响后续分段）
  const periodIncreaseMap = new Map()
  let cumulativeRate = 1
  const sortedPeriods = [...props.periods].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
  for (const period of sortedPeriods) {
    // 先记录本分段使用的倍数（进入时的累计值）
    periodIncreaseMap.set(period, cumulativeRate)
    // 然后才累乘本分段的递增配置（影响下一分段）
    if (period.increaseType === 'PERCENT' && period.increaseValue > 0) {
      cumulativeRate *= (1 + period.increaseValue / 100)
    }
  }

  const splitType = props.formData.splitType || 'NATURAL_YEAR'

  const data = []
  let currentDate = new Date(startDate)
  let periodNum = 1
  let totalOriginal = 0
  let totalFree = 0
  let totalActual = 0
  let totalIncrease = 0

  // 辅助：计算两个日期之间的天数（含首尾）
  const daysBetween = (d1, d2) => Math.round((d2 - d1) / (1000 * 60 * 60 * 24)) + 1

  // 辅助：生成单月行数据
  const buildMonthRow = (monthStart, monthEnd, daysInMonth, actualDays, isNonFullMonth) => {
    const year = monthStart.getFullYear()
    const month = monthStart.getMonth() + 1

    // 查找当前月份所属分段及其递增倍数
    const matchedPeriod = findPeriodForDate(monthStart, sortedPeriods)
    const increaseRate = matchedPeriod ? (periodIncreaseMap.get(matchedPeriod) || 1) : 1
    const hasIncrease = increaseRate > 1

    // 计算基础费用
    const dayRatio = actualDays / daysInMonth
    const baseRent = standardRent * leaseArea * dayRatio
    const baseMgmt = managementFee * leaseArea * dayRatio
    const basePromo = promotionFund * dayRatio

    // 应用递增
    const rentAmount = hasIncrease ? baseRent * increaseRate : baseRent
    const managementAmount = hasIncrease ? baseMgmt * increaseRate : baseMgmt
    const promotionAmount = basePromo
    const rowTotal = rentAmount + managementAmount + promotionAmount

    // 计算出单日
    const billDate = new Date(year, month - 1, 10)

    data.push({
      yearMonth: `${year}-${String(month).padStart(2, '0')}`,
      periodNum: periodNum++,
      billDate: formatDateForDisplay(billDate),
      feeSource: 'CONTRACT',
      monthStartDate: formatDateForDisplay(monthStart),
      monthEndDate: formatDateForDisplay(monthEnd),
      fees: {
        rent: {
          amount: rentAmount,
          originalAmount: baseRent,
          isFree: false,
          isIncreaseApplied: hasIncrease,
          increaseRate: hasIncrease ? matchedPeriod?.increaseValue : 0,
          increaseType: hasIncrease ? matchedPeriod?.increaseType : null
        },
        managementFee: {
          amount: managementAmount,
          originalAmount: baseMgmt,
          isFree: false,
          isIncreaseApplied: hasIncrease,
          increaseRate: hasIncrease ? matchedPeriod?.increaseValue : 0,
          increaseType: hasIncrease ? matchedPeriod?.increaseType : null
        },
        promotionFund: {
          amount: promotionAmount,
          originalAmount: basePromo,
          isFree: false,
          isIncreaseApplied: false,
          increaseRate: 0,
          increaseType: null
        }
      },
      totalAmount: rowTotal,
      isNonFullMonth,
      hasFreePeriod: false,
      isAllFree: false,
      remark: hasIncrease
        ? (matchedPeriod?.increaseType === 'FIXED'
          ? `递增${matchedPeriod?.increaseValue}元`
          : `递增${matchedPeriod?.increaseValue}%`)
        : ''
    })

    totalOriginal += baseRent + baseMgmt + basePromo
    totalActual += rowTotal
    if (hasIncrease) {
      totalIncrease += (rentAmount - baseRent) + (managementAmount - baseMgmt)
    }
  }

  if (splitType === 'CONTRACT_YEAR') {
    // ========== 合同年模式 ==========
    const anchorDay = startDate.getDate()

    while (currentDate <= endDate) {
      const monthStart = new Date(currentDate)

      // 计算下一个锚点日
      const nextMonth = new Date(currentDate)
      nextMonth.setMonth(nextMonth.getMonth() + 1)
      // 钳位：如果锚点日超过下月天数，取下月最后一天
      const nextMonthLastDay = new Date(nextMonth.getFullYear(), nextMonth.getMonth() + 1, 0).getDate()
      nextMonth.setDate(Math.min(anchorDay, nextMonthLastDay))
      // 合同月结束日 = 下一个锚点日 - 1
      const monthEnd = new Date(nextMonth)
      monthEnd.setDate(monthEnd.getDate() - 1)

      // 截断：不超出合同结束日
      const actualEnd = monthEnd > endDate ? new Date(endDate) : monthEnd

      // 合同年模式：每月算整月，不折算
      const daysInMonth = daysBetween(monthStart, actualEnd)
      const actualDays = daysInMonth

      buildMonthRow(monthStart, actualEnd, daysInMonth, actualDays, false)

      // 跳到下一个合同月
      currentDate = new Date(actualEnd)
      currentDate.setDate(currentDate.getDate() + 1)
    }
  } else {
    // ========== 自然年模式（原逻辑） ==========
    while (currentDate <= endDate) {
      const year = currentDate.getFullYear()
      const month = currentDate.getMonth() + 1
      const lastDayOfMonth = new Date(year, month, 0).getDate()

      // 计算本月实际天数
      let actualDays = lastDayOfMonth
      let isNonFullMonth = false

      // 首月
      if (currentDate.getMonth() === startDate.getMonth() && currentDate.getFullYear() === startDate.getFullYear()) {
        actualDays = lastDayOfMonth - startDate.getDate() + 1
        isNonFullMonth = actualDays < lastDayOfMonth
      }
      // 末月
      if (currentDate.getMonth() === endDate.getMonth() && currentDate.getFullYear() === endDate.getFullYear()) {
        if (endDate.getDate() < lastDayOfMonth) {
          actualDays = isNonFullMonth ? endDate.getDate() - startDate.getDate() + 1 : endDate.getDate()
          isNonFullMonth = true
        }
      }

      // 计算月度起止日期
      const monthStartDate = new Date(currentDate)
      const monthEndDateObj = new Date(year, month, 0)
      const actualEndDate = monthEndDateObj > endDate ? endDate : monthEndDateObj

      buildMonthRow(monthStartDate, actualEndDate, lastDayOfMonth, actualDays, isNonFullMonth)

      // 移动到下个月
      currentDate = new Date(year, month, 1)
    }
  }

  tableData.value = data
  summary.value = {
    totalMonths: data.length,
    totalOriginalAmount: totalOriginal,
    totalFreeAmount: totalFree,
    totalActualAmount: totalActual,
    totalIncreaseAmount: totalIncrease
  }

  ElMessage.success(t('merchant.contract.monthlyFee.generateSuccess'))
}

// 格式化日期显示
const formatDateForDisplay = (date) => {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

// 费用录入
const handleAddFee = () => {
  showFeeEntryDialog.value = true
}

// 批量录入
const handleBatchAddFee = () => {
  showBatchFeeDialog.value = true
}

// 导入
const handleImport = () => {
  showImportDialog.value = true
}

// 费用录入成功
const handleFeeEntrySuccess = () => {
  loadData()
  emit('refresh')
}

// 批量录入成功
const handleBatchFeeSuccess = () => {
  loadData()
  emit('refresh')
}

// 导入成功
const handleImportSuccess = () => {
  loadData()
  emit('refresh')
}

// 导出Excel
const handleExport = async () => {
  if (!props.contractId) {
    ElMessage.warning(t('merchant.contract.monthlyFee.exportNeedSave'))
    return
  }

  try {
    const response = await contractMonthlyFeeApi.exportMonthlyFees(props.contractId)

    // 创建下载链接
    const blob = new Blob([response], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `月度费用分解_${props.formData.contractNo || props.contractId}.xlsx`
    link.click()
    window.URL.revokeObjectURL(url)

    ElMessage.success(t('merchant.contract.monthlyFee.exportSuccess'))
  } catch (error) {
    console.error('Export failed:', error)
    ElMessage.error(t('merchant.contract.monthlyFee.exportFailed'))
  }
}

// 合计行
const getSummaries = ({ columns, data }) => {
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = t('merchant.contract.monthlyFee.total')
      return
    }

    if (column.property === 'totalAmount') {
      sums[index] = formatMoney(summary.value.totalActualAmount)
      return
    }

    // 【P3修复】费用列垂直合计 - 检查是否为费用列（通过列属性判断）
    if (column.property) {
      const feeKey = column.property
      // 检查该列是否是费用列（数据中存在对应的fees字段）
      const isFeeColumn = data.some(row => row.fees && row.fees[feeKey] !== undefined)
      if (isFeeColumn) {
        const total = data.reduce((sum, row) => {
          return sum + (row.fees?.[feeKey]?.amount || 0)
        }, 0)
        sums[index] = formatMoney(total)
        return
      }
    }

    sums[index] = ''
  })
  return sums
}

// 加载数据
const loadData = async () => {
  if (!props.contractId) return

  loading.value = true
  try {
    const response = await contractMonthlyFeeApi.getMonthlyFeesByContractId(props.contractId)
    if (response.code === 200) {
      // 后端返回的是扁平数组，需要转换为按月份分组的结构
      const flatData = response.data || []
      tableData.value = transformToGroupedData(flatData)
      // 计算汇总
      calculateSummary()
    }
  } catch (error) {
    console.error('Load monthly fees failed:', error)
  } finally {
    loading.value = false
  }
}

// 将扁平数据转换为按月份分组的数据
const transformToGroupedData = (flatData) => {
  if (!flatData || flatData.length === 0) return []

  // 按年月分组
  const groupedMap = new Map()

  flatData.forEach(item => {
    const yearMonth = item.yearMonth
    if (!groupedMap.has(yearMonth)) {
      groupedMap.set(yearMonth, {
        yearMonth,
        periodNum: item.periodNum || 1,
        billDate: item.billDate,
        feeSource: item.feeSource || 'CONTRACT',
        fees: {},
        totalAmount: 0,
        isNonFullMonth: item.actualDays && item.daysInMonth && item.actualDays < item.daysInMonth,
        hasFreePeriod: false,
        isAllFree: true,
        remark: item.remark || ''
      })
    }

    const row = groupedMap.get(yearMonth)

    // 传递月度起止日期（取第一条记录的值）
    if (item.monthStartDate && !row.monthStartDate) {
      row.monthStartDate = item.monthStartDate
    }
    if (item.monthEndDate && !row.monthEndDate) {
      row.monthEndDate = item.monthEndDate
    }

    // 添加费用项
    const feeKey = getFeeKey(item.feeItemName)
    row.fees[feeKey] = {
      amount: item.actualAmount || 0,
      originalAmount: item.originalAmount || 0,
      isFree: item.isFree === 1,
      isIncreaseApplied: item.isIncreaseApplied === 1,
      increaseRate: item.increaseRate,
      increaseType: item.increaseType
    }

    // 累加总金额
    row.totalAmount += item.actualAmount || 0

    // 更新免租状态
    if (item.isFree !== 1) {
      row.isAllFree = false
    }
    if (item.isFree === 1) {
      row.hasFreePeriod = true
    }
  })

  // 转换为数组并按年月排序
  return Array.from(groupedMap.values()).sort((a, b) => a.yearMonth.localeCompare(b.yearMonth))
}

// 获取费用项的 key
const getFeeKey = (feeItemName) => {
  const keyMap = {
    '租金': 'rent',
    '物业管理费': 'managementFee',
    '管理费': 'managementFee',
    '推广费': 'promotionFund',
    '宣传推广费': 'promotionFund',
    '押金': 'deposit'
  }
  return keyMap[feeItemName] || feeItemName
}

// 计算汇总数据
const calculateSummary = () => {
  let totalOriginal = 0
  let totalFree = 0
  let totalActual = 0
  let totalIncrease = 0

  tableData.value.forEach(row => {
    Object.values(row.fees || {}).forEach(fee => {
      totalOriginal += fee.originalAmount || fee.amount || 0
      totalActual += fee.amount || 0
      if (fee.isFree) {
        totalFree += fee.originalAmount || 0
      }
      if (fee.isIncreaseApplied && fee.increaseRate) {
        totalIncrease += (fee.amount || 0) * (fee.increaseRate / 100)
      }
    })
  })

  summary.value = {
    totalMonths: tableData.value.length,
    totalOriginalAmount: totalOriginal,
    totalFreeAmount: totalFree,
    totalActualAmount: totalActual,
    totalIncreaseAmount: totalIncrease
  }
}

// 暴露方法
defineExpose({
  loadData,
  handleGenerate
})

onMounted(() => {
  if (props.contractId) {
    loadData()
  }
})

// 监听分段变化：从后端重新加载数据（而非直接清空）
watch(
  () => props.periods,
  () => {
    if (props.contractId && hasData.value) {
      // 合同已保存：重新加载后端数据（分段变化后月度费用可能已更新）
      loadData()
    }
    // 未保存的合同（无 contractId）不清空前端模拟数据，避免用户体验问题
  },
  { deep: true }
)
</script>

<style lang="scss" scoped>
.monthly-fee-table {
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

  // 汇总卡片
  .summary-cards {
    margin-bottom: 16px;

    .summary-card {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 16px;
      background: #fff;
      border: 1px solid #e2e8f0;
      border-radius: 8px;
      transition: box-shadow 0.2s;

      &:hover {
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      }

      .summary-icon {
        width: 44px;
        height: 44px;
        border-radius: 8px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        &.total {
          background: #eff6ff;
          color: #2563eb;
        }

        &.free {
          background: #f0fdf4;
          color: #16a34a;
        }

        &.actual {
          background: #fef3c7;
          color: #d97706;
        }

        &.increase {
          background: #fef2f2;
          color: #dc2626;
        }
      }

      .summary-content {
        flex: 1;
        min-width: 0;

        .summary-label {
          font-size: 12px;
          color: #64748b;
          margin-bottom: 4px;
        }

        .summary-value {
          font-size: 18px;
          font-weight: 600;
          color: #1e293b;

          &.text-success {
            color: #16a34a;
          }

          &.text-primary {
            color: #2563eb;
          }

          &.text-warning {
            color: #d97706;
          }
        }
      }
    }
  }

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    margin-bottom: 16px;
    flex-wrap: wrap;
    gap: 12px;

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
      gap: 8px;
      flex-wrap: wrap;
    }
  }

  .table-container {
    min-height: 200px;

    // 免租行样式
    :deep(.free-row) {
      .free-fee {
        color: #16a34a;
        text-decoration: line-through;
      }
    }

    // 递增行样式
    :deep(.increase-row) {
      background-color: #f0fdf4 !important;
    }

    // 手动录入行样式
    :deep(.manual-fee-row) {
      background-color: #fffbeb !important;
    }

    // 全免行样式
    :deep(.all-free-row) {
      background-color: #f0fdf4 !important;
      color: #16a34a;
    }

    .fee-cell {
      display: flex;
      align-items: center;
      justify-content: flex-end;
      gap: 4px;
      flex-wrap: wrap;
    }

    .total-amount {
      font-weight: 600;
      color: #1e293b;

      &.free-row {
        color: #16a34a;
        text-decoration: line-through;
      }
    }

    .remark-cell {
      display: flex;
      gap: 4px;
      flex-wrap: wrap;
      align-items: center;

      .remark-text {
        font-size: 12px;
        color: #64748b;
        margin-left: 4px;
      }
    }
  }

  .legend {
    display: flex;
    gap: 16px;
    padding: 12px 16px;
    background: #f8fafc;
    border-radius: 8px;
    margin-top: 16px;
    font-size: 12px;
    color: #64748b;
    flex-wrap: wrap;

    .legend-item {
      display: flex;
      align-items: center;
      gap: 6px;
    }
  }
}
</style>
