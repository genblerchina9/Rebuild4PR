<template>
  <div class="settlement-page page-container">
    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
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
        <el-form-item :label="t('joint.settlement.contractNo')">
          <el-input v-model="queryParams.contractNo" :placeholder="t('joint.settlement.contractNo')" clearable style="width: 180px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('joint.settlement.merchantName')">
          <el-input v-model="queryParams.merchantName" :placeholder="t('joint.settlement.merchantName')" clearable style="width: 200px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('joint.settlement.status')">
          <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable :teleported="false" style="width: 150px" @change="handleQuery">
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
    </div>

    <!-- 工具栏 -->
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #buttons>
        <el-button type="primary" @click="handleGenerate" v-hasPermi="['joint:settlement:generate']">
          <Icon name="Plus" :size="14" />
          {{ t('joint.settlement.generateMonthly') }}
        </el-button>
      </template>
    </vxe-toolbar>

    <!-- 数据表格 -->
    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="tableData"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="settlementNo" :title="t('joint.settlement.settlementNo')" min-width="160" align="center" />
        <vxe-column field="contractNo" :title="t('joint.settlement.contractNo')" min-width="160" align="center" />
        <vxe-column field="merchantName" :title="t('joint.settlement.merchantName')" min-width="150" />
        <vxe-column field="shopNames" :title="t('joint.settlement.shopNames')" min-width="120">
          <template #default="{ row }">
            {{ row.shopNames || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="salesDeptName" :title="t('joint.contract.salesDept')" min-width="120">
          <template #default="{ row }">
            {{ row.salesDeptName || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="settlementMonth" :title="t('joint.settlement.settlementMonth')" width="100" align="center" />
        <vxe-column field="totalSales" :title="t('joint.settlement.totalSales')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.totalSales) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="appliedRate" :title="t('joint.settlement.appliedRate')" width="100" align="right">
          <template #default="{ row }">
            {{ row.appliedRate ? `${row.appliedRate}%` : '-' }}
          </template>
        </vxe-column>
        <vxe-column field="guaranteeAmount" :title="t('joint.settlement.guaranteeAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.guaranteeAmount) }}</span>
          </template>
        </vxe-column>
        <vxe-column :title="t('joint.settlement.guaranteeMet')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.guaranteeMet ? 'success' : 'danger'" size="small">
              {{ row.guaranteeMet ? t('joint.settlement.guaranteeMetYes') : t('joint.settlement.guaranteeMetNo') }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="totalCommission" :title="t('joint.settlement.totalCommission')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.totalCommission) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="payableAmount" :title="t('joint.settlement.payableAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount text-primary">{{ formatMoney(row.payableAmount) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="status" :title="t('joint.settlement.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status).type" size="small">
              {{ getStatusType(row.status).label }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column :title="t('common.operation')" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleDetail(row)">{{ t('joint.settlement.detail') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleMoreCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-if="row.status === 'DRAFT' && checkPermi(['joint:settlement:confirm'])" command="confirm">
                      <Icon name="CheckCircle" :size="14" style="margin-right: 6px;" />
                      {{ t('joint.settlement.confirm') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.status === 'CONFIRMED' && checkPermi(['joint:settlement:settle'])" command="settle">
                      <Icon name="Calculator" :size="14" style="margin-right: 6px;" />
                      {{ t('joint.settlement.settle') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.status === 'SETTLED' && checkPermi(['joint:settlement:pay'])" command="pay">
                      <Icon name="DollarSign" :size="14" style="margin-right: 6px;" />
                      {{ t('joint.settlement.pay') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </vxe-column>
      </vxe-table>
    </div>

    <!-- 分页器 -->
    <vxe-pager
      v-model:current-page="queryParams.pageNum"
      v-model:page-size="queryParams.pageSize"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="getList"
    />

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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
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
import { checkPermi } from '@/directives/hasPermi'
import SettlementDetailDialog from './components/SettlementDetailDialog.vue'

const { t } = useI18n()

const loading = ref(false)
const total = ref(0)
const tableData = ref([])
const generateDialogVisible = ref(false)
const generating = ref(false)
const payDialogVisible = ref(false)
const paying = ref(false)

const detailDialogRef = ref(null)
const tableRef = ref()
const toolbarRef = ref()
const tableHeight = ref(500)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  settlementMonth: '',
  contractNo: '',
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
  queryParams.contractNo = ''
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

const handleMoreCommand = (command, row) => {
  switch (command) {
    case 'confirm': handleConfirm(row); break
    case 'settle': handleSettle(row); break
    case 'pay': handlePay(row); break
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
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
  getList()
})
</script>

<style lang="scss" scoped>
.settlement-page {
  .filter-section {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;
  }

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;

    .amount {
      font-weight: 500;
    }
  }

  .text-primary {
    color: var(--primary);
    font-weight: 600;
  }

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }

  .op-more {
    padding: 2px 4px !important;
  }
}

.amount-highlight-lg {
  font-size: 20px;
  color: var(--el-color-primary);
  font-weight: bold;
}
</style>
