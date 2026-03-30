<template>
  <div class="app-container">
    <!-- 搜索表单 -->
    <el-card shadow="never">
      <el-form :model="queryParams" :inline="true">
        <el-form-item :label="t('joint.settlement.settlementMonth')">
          <el-date-picker
            v-model="queryParams.settlementMonth"
            type="month"
            :placeholder="t('joint.settlement.selectMonth')"
            format="YYYY-MM"
            value-format="YYYY-MM"
            style="width: 150px"
            :teleported="false"
            @change="handleQuery"
          />
        </el-form-item>
        <el-form-item :label="t('joint.settlement.merchantName')">
          <el-input v-model="queryParams.merchantName" :placeholder="t('joint.settlement.merchantName')" clearable style="width: 200px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('joint.settlement.status')">
          <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 150px" :teleported="false" @change="handleQuery">
            <el-option :label="t('joint.settlement.statusDraft')" value="DRAFT" />
            <el-option :label="t('joint.settlement.statusConfirmed')" value="CONFIRMED" />
            <el-option :label="t('joint.settlement.statusSettled')" value="SETTLED" />
            <el-option :label="t('joint.settlement.statusPaid')" value="PAID" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Icon name="Search" :size="14" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="resetQuery">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.reset') }}
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain @click="handleGenerate" v-hasPermi="['joint:settlement:generate']">
          <Icon name="Plus" :size="14" />
          {{ t('joint.settlement.generateMonthly') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain @click="handleSalesInput" v-hasPermi="['joint:sales:input']">
          <Icon name="FileEdit" :size="14" />
          {{ t('joint.settlement.inputSales') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-card shadow="never">
      <el-table v-loading="loading" :data="tableData" border stripe>
        <el-table-column :label="t('joint.settlement.settlementNo')" prop="settlementNo" width="160" />
        <el-table-column :label="t('joint.settlement.merchantName')" prop="merchantName" min-width="150" />
        <el-table-column :label="t('joint.settlement.shopNames')" prop="shopNames" min-width="120">
          <template #default="{ row }">
            {{ row.shopNames || '-' }}
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.settlementMonth')" prop="settlementMonth" width="100" />
        <el-table-column :label="t('joint.settlement.totalSales')" prop="totalSales" width="120" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.totalSales) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.appliedRate')" prop="appliedRate" width="100" align="right">
          <template #default="{ row }">
            {{ row.appliedRate ? `${row.appliedRate}%` : '-' }}
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.guaranteeAmount')" prop="guaranteeAmount" width="120" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.guaranteeAmount) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.guaranteeMet')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.guaranteeMet ? 'success' : 'danger'" size="small">
              {{ row.guaranteeMet ? t('joint.settlement.guaranteeMetYes') : t('joint.settlement.guaranteeMetNo') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.totalCommission')" prop="totalCommission" width="120" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.totalCommission) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.payableAmount')" prop="payableAmount" width="120" align="right">
          <template #default="{ row }">
            <span class="amount-highlight">{{ formatMoney(row.payableAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.status')" prop="status" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status).type" size="small">
              {{ getStatusType(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleDetail(row)">{{ t('joint.settlement.detail') }}</el-button>
            <el-button v-if="row.status === 'DRAFT'" link type="primary" size="small" @click="handleConfirm(row)" v-hasPermi="['joint:settlement:confirm']">{{ t('joint.settlement.confirm') }}</el-button>
            <el-button v-if="row.status === 'CONFIRMED'" link type="primary" size="small" @click="handleSettle(row)" v-hasPermi="['joint:settlement:settle']">{{ t('joint.settlement.settle') }}</el-button>
            <el-button v-if="row.status === 'SETTLED'" link type="success" size="small" @click="handlePay(row)" v-hasPermi="['joint:settlement:pay']">{{ t('joint.settlement.pay') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </el-card>

    <!-- 生成结算单对话框 -->
    <el-dialog v-model="generateDialogVisible" :title="t('joint.settlement.generateMonthly')" width="400px">
      <el-form :model="generateForm" label-width="100px">
        <el-form-item :label="t('joint.settlement.settlementMonth')" required>
          <el-date-picker
            v-model="generateForm.yearMonth"
            type="month"
            :placeholder="t('joint.settlement.selectMonth')"
            format="YYYY-MM"
            value-format="YYYY-MM"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateDialogVisible = false">{{ t('joint.contract.cancel') }}</el-button>
        <el-button type="primary" @click="submitGenerate" :loading="generating">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>

    <!-- 支付对话框 -->
    <el-dialog v-model="payDialogVisible" :title="t('joint.settlement.confirmPay')" width="500px">
      <el-form :model="payForm" label-width="100px">
        <el-form-item :label="t('joint.settlement.payableAmount')">
          <span class="amount-highlight-lg">{{ formatMoney(payForm.payableAmount) }}</span>
        </el-form-item>
        <el-form-item :label="t('joint.settlement.paymentVoucher')" required>
          <el-input v-model="payForm.paymentVoucher" type="textarea" :rows="3" :placeholder="t('joint.settlement.paymentVoucherPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payDialogVisible = false">{{ t('joint.contract.cancel') }}</el-button>
        <el-button type="primary" @click="submitPay" :loading="paying">{{ t('joint.settlement.confirmPay') }}</el-button>
      </template>
    </el-dialog>

    <!-- 结算单详情对话框 -->
    <SettlementDetailDialog ref="detailDialogRef" @refresh="getList" />

    <!-- 销售数据录入对话框 -->
    <SalesInputDialog ref="salesInputDialogRef" @success="getList" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getSettlementPage,
  generateMonthlySettlement,
  confirmSettlement,
  executeSettlement,
  markAsPaid
} from '@/api/joint/settlement'
import SettlementDetailDialog from './components/SettlementDetailDialog.vue'
import SalesInputDialog from './components/SalesInputDialog.vue'

const { t } = useI18n()

const loading = ref(false)
const total = ref(0)
const tableData = ref([])
const generateDialogVisible = ref(false)
const generating = ref(false)
const payDialogVisible = ref(false)
const paying = ref(false)

const detailDialogRef = ref(null)
const salesInputDialogRef = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  settlementMonth: '',
  merchantName: '',
  status: ''
})

const generateForm = reactive({
  yearMonth: ''
})
const payForm = reactive({
  id: null,
  payableAmount: 0,
  paymentVoucher: ''
})

const getList = async () => {
  loading.value = true
  try {
    const res = await getSettlementPage(queryParams)
    tableData.value = res.data?.list || res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error('获取结算单列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

const resetQuery = () => {
  queryParams.settlementMonth = ''
  queryParams.merchantName = ''
  queryParams.status = ''
  handleQuery()
}

const handleGenerate = () => {
  generateForm.yearMonth = ''
  generateDialogVisible.value = true
}

const submitGenerate = async () => {
  if (!generateForm.yearMonth) {
    ElMessage.warning(t('joint.settlement.monthRequired'))
    return
  }
  generating.value = true
  try {
    await generateMonthlySettlement(generateForm.yearMonth)
    ElMessage.success(t('joint.settlement.generateSuccess') || 'Success')
    generateDialogVisible.value = false
    getList()
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.generateFailed'))
  } finally {
    generating.value = false
  }
}

const handleDetail = (row) => {
  detailDialogRef.value?.open(row.id)
}

const handleConfirm = async (row) => {
  try {
    await ElMessageBox.confirm(t('joint.settlement.confirmHint'), t('joint.settlement.confirmTitle'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('joint.contract.cancel'),
      type: 'warning'
    })
    await confirmSettlement(row.id)
    ElMessage.success(t('joint.settlement.confirmSuccess'))
    getList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || t('joint.settlement.confirmFailed'))
    }
  }
}

const handleSettle = async (row) => {
  try {
    await ElMessageBox.confirm(t('joint.settlement.settleHint'), t('joint.settlement.settleTitle'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('joint.contract.cancel'),
      type: 'warning'
    })
    await executeSettlement(row.id, { adjustmentAmount: 0, remark: '' })
    ElMessage.success(t('joint.settlement.settleSuccess'))
    getList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || t('joint.settlement.settleFailed'))
    }
  }
}

const handlePay = (row) => {
  payForm.id = row.id
  payForm.payableAmount = row.payableAmount
  payForm.paymentVoucher = ''
  payDialogVisible.value = true
}

const submitPay = async () => {
  if (!payForm.paymentVoucher) {
    ElMessage.warning(t('joint.settlement.paymentVoucherRequired'))
    return
  }
  paying.value = true
  try {
    await markAsPaid(payForm.id, {
      paymentVoucher: payForm.paymentVoucher
    })
    ElMessage.success(t('joint.settlement.confirmPaySuccess'))
    payDialogVisible.value = false
    getList()
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.payFailed'))
  } finally {
    paying.value = false
  }
}

const handleSalesInput = () => {
  salesInputDialogRef.value?.open()
}

const formatMoney = (value) => {
  if (value === null || value === undefined) return '-'
  return '\u00A5' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
}

const getStatusType = (status) => {
  const map = {
    DRAFT: { type: 'info', label: t('joint.settlement.statusDraft') },
    CONFIRMED: { type: 'warning', label: t('joint.settlement.statusConfirmed') },
    SETTLED: { type: 'success', label: t('joint.settlement.statusSettled') },
    PAID: { type: 'success', label: t('joint.settlement.statusPaid') }
  }
  return map[status] || { type: 'info', label: status || '-' }
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
  margin-top: 8px;
}
.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
.amount-highlight {
  color: var(--el-color-primary);
  font-weight: bold;
}
.amount-highlight-lg {
  font-size: 20px;
  color: var(--el-color-primary);
  font-weight: bold;
}
</style>
