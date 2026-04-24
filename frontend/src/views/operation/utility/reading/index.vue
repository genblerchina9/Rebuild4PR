<template>
  <div class="page-container">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards" v-if="statistics">
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card stat-card--warning">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.utility.reading.statPending') }}</div>
              <div class="stat-card__value">{{ statistics.pendingCount || 0 }}</div>
            </div>
            <div class="stat-card__icon"><Clock style="width: 28px; height: 28px;" /></div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card stat-card--primary">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.utility.reading.statConfirmed') }}</div>
              <div class="stat-card__value">{{ statistics.confirmedCount || 0 }}</div>
            </div>
            <div class="stat-card__icon"><CheckCircle style="width: 28px; height: 28px;" /></div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card stat-card--success">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.utility.reading.statFeeGenerated') }}</div>
              <div class="stat-card__value">{{ statistics.feeGeneratedCount || 0 }}</div>
            </div>
            <div class="stat-card__icon"><FileText style="width: 28px; height: 28px;" /></div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card stat-card--danger">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.utility.reading.statAbnormal') }}</div>
              <div class="stat-card__value">{{ statistics.abnormalCount || 0 }}</div>
            </div>
            <div class="stat-card__icon"><AlertTriangle style="width: 28px; height: 28px;" /></div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.utility.reading.statTotalUsage') }}</div>
              <div class="stat-card__value">{{ formatNum(statistics.totalUsage) }}</div>
            </div>
            <div class="stat-card__icon"><Gauge style="width: 28px; height: 28px;" /></div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.utility.reading.statTotalFee') }}</div>
              <div class="stat-card__value">{{ formatNum(statistics.totalFeeAmount) }}</div>
            </div>
            <div class="stat-card__icon"><Banknote style="width: 28px; height: 28px;" /></div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('operation.utility.reading.readingMonth')" prop="readingMonth">
        <el-date-picker v-model="queryParams.readingMonth" type="month" value-format="YYYY-MM" :placeholder="t('operation.utility.reading.readingMonthPlaceholder')" style="width: 150px" />
      </el-form-item>
      <el-form-item :label="t('operation.utility.reading.meterType')" prop="meterType">
        <el-select v-model="queryParams.meterType" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('operation.utility.meter.typeWater')" value="WATER" />
          <el-option :label="t('operation.utility.meter.typeElectric')" value="ELECTRIC" />
          <el-option :label="t('operation.utility.meter.typeGas')" value="GAS" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('operation.utility.reading.status')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('operation.utility.reading.statusPending')" value="PENDING" />
          <el-option :label="t('operation.utility.reading.statusConfirmed')" value="CONFIRMED" />
          <el-option :label="t('operation.utility.reading.statusFeeGenerated')" value="FEE_GENERATED" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('operation.utility.reading.meterUsage')" prop="meterUsage">
        <el-select v-model="queryParams.meterUsage" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('operation.utility.meter.usagePrivate')" value="PRIVATE" />
          <el-option :label="t('operation.utility.meter.usagePublic')" value="PUBLIC" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('operation.utility.reading.keyword')" prop="keyword">
        <el-input v-model="queryParams.keyword" :placeholder="t('operation.utility.reading.keywordPlaceholder')" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery"><Search class="el-icon--left" />{{ t('common.search') }}</el-button>
        <el-button @click="resetQuery"><RefreshCw class="el-icon--left" />{{ t('common.reset') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain v-hasPermi="['utility:reading:add']" @click="handleAdd">
          <Plus class="el-icon--left" />{{ t('operation.utility.reading.addReading') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain v-hasPermi="['utility:reading:confirm']" :disabled="!selectedRows.length" @click="handleBatchConfirm">
          <CheckCheck class="el-icon--left" />{{ t('operation.utility.reading.batchConfirm') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain v-hasPermi="['utility:reading:generate']" :disabled="!selectedRows.length" @click="handleBatchGenerateFee">
          <FileText class="el-icon--left" />{{ t('operation.utility.reading.batchGenerateFee') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button plain @click="showSearch = !showSearch">
          <Search class="el-icon--left" />{{ showSearch ? t('common.hideSearch') : t('common.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="readingList" border stripe @selection-change="onSelectionChange">
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column :label="t('operation.utility.reading.readingMonth')" prop="readingMonth" width="100" align="center" />
      <el-table-column :label="t('operation.utility.reading.meterCode')" prop="meterCode" min-width="130" />
      <el-table-column :label="t('operation.utility.reading.meterType')" prop="meterType" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="meterTypeTag(row.meterType)" size="small">{{ meterTypeLabel(row.meterType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.reading.shopName')" prop="shopName" min-width="110" show-overflow-tooltip />
      <el-table-column :label="t('operation.utility.reading.merchantName')" prop="merchantName" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('operation.utility.reading.previousReading')" prop="previousReading" width="90" align="right" />
      <el-table-column :label="t('operation.utility.reading.currentReading')" prop="currentReading" width="90" align="right" />
      <el-table-column :label="t('operation.utility.reading.usageAmount')" prop="usageAmount" width="80" align="right">
        <template #default="{ row }">
          <span :class="{ 'text-danger': row.isAbnormal === 1 }">{{ row.usageAmount }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.reading.multiplier')" prop="multiplier" width="60" align="center" />
      <el-table-column :label="t('operation.utility.reading.unitPrice')" prop="unitPrice" width="70" align="right" />
      <el-table-column :label="t('operation.utility.reading.feeAmount')" prop="feeAmount" width="100" align="right">
        <template #default="{ row }">
          <span class="font-bold">{{ row.feeAmount }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.reading.isAbnormal')" prop="isAbnormal" width="70" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.isAbnormal === 1" type="danger" size="small">{{ t('operation.utility.reading.abnormalYes') }}</el-tag>
          <el-tag v-else type="success" size="small">{{ t('operation.utility.reading.abnormalNo') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.reading.status')" prop="status" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="readingStatusTag(row.status)" size="small">{{ readingStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="220" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" v-if="row.status === 'PENDING'" v-hasPermi="['utility:reading:confirm']" @click="handleConfirm(row)">
            {{ t('operation.utility.reading.confirm') }}
          </el-button>
          <el-button link type="success" v-if="row.status === 'CONFIRMED'" v-hasPermi="['utility:reading:generate']" @click="handleGenerateFee(row)">
            {{ t('operation.utility.reading.generateFee') }}
          </el-button>
          <el-button link type="warning" v-if="row.meterUsage === 'PUBLIC' && row.status === 'CONFIRMED'" v-hasPermi="['utility:reading:generate']" @click="handleCalculateShare(row)">
            {{ t('operation.utility.reading.calculateShare') }}
          </el-button>
          <el-button link type="info" v-if="row.isAbnormal === 1" @click="handleFillAbnormalReason(row)">
            {{ t('operation.utility.reading.fillAbnormalReason') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="queryParams.pageNum"
      v-model:page-size="queryParams.pageSize"
      :page-sizes="[20, 50, 100]"
      :total="total"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="handleQuery"
      @current-change="handleQuery"
      class="mt12"
    />

    <!-- 录入抄表对话框 -->
    <el-dialog v-model="submitVisible" :title="t('operation.utility.reading.submitTitle')" width="550px" destroy-on-close>
      <el-form ref="submitFormRef" :model="submitData" :rules="submitRules" label-width="100px">
        <el-form-item :label="t('operation.utility.reading.meter')" prop="meterId">
          <el-select v-model="submitData.meterId" :placeholder="t('operation.utility.reading.meterPlaceholder')" :teleported="false" style="width: 100%" filterable @change="onMeterSelect">
            <el-option v-for="m in activeMeterList" :key="m.id" :label="m.meterCode + ' - ' + m.meterName" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.utility.reading.readingMonth')" prop="readingMonth">
          <el-date-picker v-model="submitData.readingMonth" type="month" value-format="YYYY-MM" :placeholder="t('operation.utility.reading.readingMonthPlaceholder')" :teleported="false" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('operation.utility.reading.currentReadingLabel')" prop="currentReading">
          <el-input-number v-model="submitData.currentReading" :min="0" :precision="2" controls-position="right" style="width: 100%" :placeholder="t('operation.utility.reading.currentReadingPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.utility.reading.readingTime')">
          <el-date-picker v-model="submitData.readingTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" :placeholder="t('operation.utility.reading.readingTimePlaceholder')" :teleported="false" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('operation.utility.reading.reader')">
          <el-input v-model="submitData.reader" :placeholder="t('operation.utility.reading.readerPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmitReading">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>

    <!-- 异常原因对话框 -->
    <el-dialog v-model="abnormalVisible" :title="t('operation.utility.reading.abnormalReasonTitle')" width="450px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item :label="t('operation.utility.reading.abnormalReason')">
          <el-input v-model="abnormalReason" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="abnormalVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmitAbnormalReason">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getReadingPage, submitReading, confirmReading, batchConfirmReading,
  generateFee, batchGenerateFee, calculateShare, updateAbnormalReason,
  getReadingStatistics
} from '@/api/operation/utilityMeter'
import { getMeterPage } from '@/api/operation/utilityMeter'

const { t } = useI18n()

// 查询参数
const queryParams = reactive({
  pageNum: 1, pageSize: 20,
  meterType: '', readingMonth: '', status: '', meterUsage: '', keyword: '',
})
const showSearch = ref(true)
const loading = ref(false)
const readingList = ref([])
const total = ref(0)
const statistics = ref(null)
const selectedRows = ref([])
const submitLoading = ref(false)

// 录入表单
const submitVisible = ref(false)
const submitFormRef = ref(null)
const submitData = reactive({ meterId: null, readingMonth: '', currentReading: null, readingTime: '', reader: '' })
const submitRules = {
  meterId: [{ required: true, message: () => t('operation.utility.reading.meterRequired'), trigger: 'change' }],
  readingMonth: [{ required: true, message: () => t('operation.utility.reading.readingMonthRequired'), trigger: 'change' }],
  currentReading: [{ required: true, message: () => t('operation.utility.reading.currentReadingRequired'), trigger: 'blur' }],
}

// 异常原因
const abnormalVisible = ref(false)
const abnormalReadingId = ref(null)
const abnormalReason = ref('')

// 活跃仪表列表(供录入选择)
const activeMeterList = ref([])

// 辅助
function meterTypeLabel(type) {
  const map = { WATER: t('operation.utility.meter.typeWater'), ELECTRIC: t('operation.utility.meter.typeElectric'), GAS: t('operation.utility.meter.typeGas') }
  return map[type] || type
}
function meterTypeTag(type) {
  return { WATER: 'primary', ELECTRIC: 'warning', GAS: 'danger' }[type] || 'info'
}
function readingStatusLabel(status) {
  const map = { PENDING: t('operation.utility.reading.statusPending'), CONFIRMED: t('operation.utility.reading.statusConfirmed'), FEE_GENERATED: t('operation.utility.reading.statusFeeGenerated') }
  return map[status] || status
}
function readingStatusTag(status) {
  return { PENDING: 'warning', CONFIRMED: 'primary', FEE_GENERATED: 'success' }[status] || 'info'
}
function formatNum(val) {
  if (val == null) return '0'
  return Number(val).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function onSelectionChange(rows) { selectedRows.value = rows }

// 数据加载
async function loadData() {
  loading.value = true
  try {
    const res = await getReadingPage(queryParams)
    readingList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}
async function loadStatistics() {
  try {
    const res = await getReadingStatistics({ readingMonth: queryParams.readingMonth, meterType: queryParams.meterType })
    statistics.value = res.data || {}
  } catch (e) {
    console.warn('加载统计失败', e)
  }
}
async function loadActiveMeters() {
  try {
    const res = await getMeterPage({ pageNum: 1, pageSize: 9999, status: 'ACTIVE' })
    activeMeterList.value = res.data?.records || []
  } catch (e) {
    console.warn('加载仪表列表失败', e)
  }
}
function handleQuery() {
  queryParams.pageNum = 1
  loadData()
  loadStatistics()
}
function resetQuery() {
  queryParams.meterType = ''; queryParams.readingMonth = ''; queryParams.status = ''; queryParams.meterUsage = ''; queryParams.keyword = ''
  handleQuery()
}

// 录入
function handleAdd() {
  Object.assign(submitData, { meterId: null, readingMonth: '', currentReading: null, readingTime: '', reader: '' })
  submitVisible.value = true
}
function onMeterSelect() { /* 可扩展：自动带出上次读数 */ }
async function handleSubmitReading() {
  await submitFormRef.value?.validate()
  submitLoading.value = true
  try {
    await submitReading(submitData)
    ElMessage.success(t('operation.utility.reading.submitSuccess'))
    submitVisible.value = false
    loadData()
    loadStatistics()
  } finally {
    submitLoading.value = false
  }
}

// 确认
async function handleConfirm(row) {
  await ElMessageBox.confirm(t('operation.utility.reading.confirmConfirmMsg'), t('operation.utility.reading.confirmTitle'), { type: 'warning' })
  await confirmReading(row.id)
  ElMessage.success(t('operation.utility.reading.confirmSuccess'))
  loadData()
  loadStatistics()
}
async function handleBatchConfirm() {
  const pendingRows = selectedRows.value.filter(r => r.status === 'PENDING')
  if (!pendingRows.length) {
    ElMessage.warning(t('operation.utility.reading.onlyPendingCanConfirm'))
    return
  }
  await ElMessageBox.confirm(t('operation.utility.reading.confirmConfirmMsg'), t('operation.utility.reading.confirmTitle'), { type: 'warning' })
  await batchConfirmReading(pendingRows.map(r => r.id))
  ElMessage.success(t('operation.utility.reading.batchConfirmSuccess'))
  loadData()
  loadStatistics()
}

// 生成费用
async function handleGenerateFee(row) {
  await ElMessageBox.confirm(t('operation.utility.reading.generateFeeConfirmMsg'), t('operation.utility.reading.generateFeeTitle'), { type: 'warning' })
  await generateFee(row.id)
  ElMessage.success(t('operation.utility.reading.generateFeeSuccess'))
  loadData()
  loadStatistics()
}
async function handleBatchGenerateFee() {
  const confirmedRows = selectedRows.value.filter(r => r.status === 'CONFIRMED')
  if (!confirmedRows.length) {
    ElMessage.warning(t('operation.utility.reading.onlyConfirmedCanGenerate'))
    return
  }
  await ElMessageBox.confirm(t('operation.utility.reading.generateFeeConfirmMsg'), t('operation.utility.reading.generateFeeTitle'), { type: 'warning' })
  await batchGenerateFee(confirmedRows.map(r => r.id))
  ElMessage.success(t('operation.utility.reading.batchGenerateFeeSuccess'))
  loadData()
  loadStatistics()
}

// 计算公摊
async function handleCalculateShare(row) {
  await ElMessageBox.confirm(t('operation.utility.reading.calculateShareConfirmMsg'), t('operation.utility.reading.calculateShareTitle'), { type: 'warning' })
  const res = await calculateShare(row.id)
  const count = res.data || 0
  ElMessage.success(t('operation.utility.reading.calculateShareSuccess').replace('{count}', count))
  loadData()
  loadStatistics()
}

// 异常原因
function handleFillAbnormalReason(row) {
  abnormalReadingId.value = row.id
  abnormalReason.value = row.abnormalReason || ''
  abnormalVisible.value = true
}
async function handleSubmitAbnormalReason() {
  submitLoading.value = true
  try {
    await updateAbnormalReason(abnormalReadingId.value, { abnormalReason: abnormalReason.value })
    ElMessage.success(t('operation.utility.reading.abnormalReasonSuccess'))
    abnormalVisible.value = false
    loadData()
  } finally {
    submitLoading.value = false
  }
}

onMounted(() => {
  loadData()
  loadStatistics()
  loadActiveMeters()
})
</script>

<style lang="scss" scoped>
.stat-cards { margin-bottom: 16px; }
.stat-card {
  .stat-card__content { display: flex; justify-content: space-between; align-items: center; }
  .stat-card__label { font-size: 13px; color: var(--el-text-color-secondary); margin-bottom: 4px; }
  .stat-card__value { font-size: 24px; font-weight: 600; color: var(--el-text-color-primary); }
  .stat-card__icon { color: var(--el-text-color-placeholder); }
}
.stat-card--warning .stat-card__value { color: var(--el-color-warning); }
.stat-card--primary .stat-card__value { color: var(--el-color-primary); }
.stat-card--success .stat-card__value { color: var(--el-color-success); }
.stat-card--danger .stat-card__value { color: var(--el-color-danger); }
.text-danger { color: var(--el-color-danger); font-weight: 600; }
.font-bold { font-weight: 600; }
.mt12 { margin-top: 12px; }
</style>
