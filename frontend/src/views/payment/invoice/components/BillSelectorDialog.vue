<template>
  <el-dialog
    :model-value="visible"
    :title="title"
    width="940px"
    :close-on-click-modal="false"
    @update:model-value="$emit('update:visible', $event)"
  >
    <!-- 搜索筛选 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="small">
        <el-form-item :label="t('merchant.billing.contractNo')">
          <el-input
            v-model="queryParams.contractNo"
            :placeholder="t('common.searchPlaceholder')"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="12" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">
            <Icon name="RefreshCcw" :size="12" />
            {{ t('common.reset') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 账单表格 -->
    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="tableData"
        border
        stripe
        show-overflow="tooltip"
        :height="400"
        :checkbox-config="{ checkField: 'checked' }"
        @checkbox-change="handleSelectionChange"
      >
        <vxe-column type="checkbox" width="50" align="center" />
        <vxe-column field="billNo" :title="t('merchant.billing.billNo')" width="140" align="center" />
        <vxe-column field="contractNo" :title="t('merchant.billing.contractNo')" width="120" />
        <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="100" />
        <vxe-column field="status" :title="t('merchant.billing.billStatus')" width="110" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.status === 'PAID'" size="small" type="success">{{ t('merchant.billing.statusPaid') }}</el-tag>
            <el-tag v-else-if="row.status === 'PARTIAL'" size="small" type="warning">{{ t('merchant.billing.statusPartial') }}</el-tag>
            <el-tag v-else-if="row.status === 'MERCHANT_CONFIRMED'" size="small" type="primary">{{ t('merchant.billing.statusMerchantConfirmed') }}</el-tag>
            <el-tag v-else-if="row.status === 'CONFIRMED'" size="small">{{ t('merchant.billing.statusConfirmed') }}</el-tag>
            <el-tag v-else size="small" type="info">{{ row.status }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column :title="t('merchant.invoice.billableAmount')" width="110" align="right">
          <template #default="{ row }">
            <span class="text-primary">
              {{ formatMoney(billableAmount(row)) }}
            </span>
          </template>
        </vxe-column>
        <vxe-column field="dueDate" :title="t('merchant.billing.dueDate')" width="100" align="center" />
        <vxe-column field="invoiceStatus" :title="t('merchant.invoice.invoiceStatus')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="!row.invoiceStatus || row.invoiceStatus === 'NONE'" size="small" type="success">{{ t('merchant.invoice.invoiceStatusNone') }}</el-tag>
            <el-tag v-else-if="row.invoiceStatus === 'APPLIED'" size="small" type="warning">{{ t('merchant.invoice.invoiceStatusApplied') }}</el-tag>
            <el-tag v-else-if="row.invoiceStatus === 'INVOICING'" size="small" type="primary">{{ t('merchant.invoice.invoiceStatusInvoicing') }}</el-tag>
            <el-tag v-else-if="row.invoiceStatus === 'INVOICED'" size="small">{{ t('merchant.invoice.invoiceStatusInvoiced') }}</el-tag>
            <el-tag v-else-if="row.invoiceStatus === 'FAILED'" size="small" type="danger">{{ t('merchant.invoice.invoiceStatusFailed') }}</el-tag>
            <el-tag v-else-if="row.invoiceStatus === 'RED_FLUSHED'" size="small" type="info">{{ t('merchant.invoice.invoiceStatusRedFlushed') }}</el-tag>
            <el-tag v-else size="small">{{ row.invoiceStatus }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column :title="t('common.operation')" width="70" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleViewFees(row)">
              {{ t('common.detail') }}
            </el-button>
          </template>
        </vxe-column>
      </vxe-table>

      <!-- 分页 -->
      <vxe-pager
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Total']"
        @page-change="loadData"
      />
    </div>

    <!-- 底部按钮 -->
    <template #footer>
      <div class="dialog-footer">
        <span class="selection-info" v-if="selectedList.length > 0">
          {{ t('merchant.invoice.selected') }}: {{ selectedList.length }} |
          {{ t('merchant.invoice.totalAmount') }}: {{ formatMoney(selectedTotalAmount) }}
        </span>
        <el-button @click="$emit('update:visible', false)">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :disabled="selectedList.length === 0" @click="handleConfirm">
          {{ t('common.confirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>

  <!-- 账单费用明细子弹窗 -->
  <el-dialog
    v-model="showFeeDetail"
    :title="t('merchant.invoice.billFeeDetail')"
    width="640px"
    append-to-body
  >
    <div v-loading="loadingFees">
      <div class="fee-bill-info" v-if="currentBill">
        <span>{{ t('merchant.billing.billNo') }}：<b>{{ currentBill.billNo }}</b></span>
        <span style="margin-left: 24px">{{ t('merchant.billing.contractNo') }}：{{ currentBill.contractNo }}</span>
        <span style="margin-left: 24px">{{ t('merchant.invoice.billableAmount') }}：
          <b class="text-primary">{{ formatMoney(billableAmount(currentBill)) }}</b>
        </span>
      </div>
      <el-table :data="feeItems" border size="small" max-height="360" style="margin-top: 12px">
        <el-table-column prop="feeItemName" :label="t('merchant.billing.feeName')" min-width="130" />
        <el-table-column prop="yearMonth" :label="t('merchant.billing.yearMonth')" width="90" align="center" />
        <el-table-column prop="actualAmount" :label="t('merchant.billing.amount')" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.actualAmount) }}</template>
        </el-table-column>
        <el-table-column :label="t('merchant.invoice.invoiceGoodsName')" min-width="130">
          <template #default="{ row }">
            {{ row.invoiceGoodsName || t('merchant.invoice.defaultGoodsName') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.invoice.taxRate')" width="80" align="center">
          <template #default="{ row }">
            {{ row.taxRate ? (Number(row.taxRate) * 100).toFixed(0) + '%' : '9%' }}
          </template>
        </el-table-column>
      </el-table>
      <div class="fee-empty" v-if="!loadingFees && feeItems.length === 0">
        {{ t('merchant.invoice.noFeeItems') }}
      </div>
    </div>
    <template #footer>
      <el-button @click="showFeeDetail = false">{{ t('common.close') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { getFeesByBillId } from '@/api/merchant/contractMonthlyFee'

const { t } = useI18n()

const props = defineProps({
  visible: Boolean,
  selectedIds: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['update:visible', 'confirm'])

const title = computed(() => t('merchant.invoice.billSelection'))

const loading = ref(false)
const tableRef = ref()
const tableData = ref([])
const selectedList = ref([])

const queryParams = reactive({
  contractNo: ''
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 费用明细弹窗
const showFeeDetail = ref(false)
const loadingFees = ref(false)
const currentBill = ref(null)
const feeItems = ref([])

// 可开票金额：已付款/部分付款取实付，否则取计划金额
const billableAmount = (row) => {
  return (row.status === 'PAID' || row.status === 'PARTIAL')
    ? (row.paidAmount || 0)
    : (row.planAmount || 0)
}

// 计算选中总金额
const selectedTotalAmount = computed(() =>
  selectedList.value.reduce((sum, item) => sum + Number(billableAmount(item)), 0)
)

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size,
      contractNo: queryParams.contractNo || undefined,
      // 使用后端 billable 参数过滤可开票账单
      billable: true
    }

    const res = await paymentPlanApi.getPlanPage(params)
    if (res.code === 200) {
      let records = res.data?.records || []

      // 标记已选项
      records.forEach(record => {
        record.checked = props.selectedIds.includes(record.id)
      })

      tableData.value = records
      // 使用后端返回的 total（已通过 billable 过滤）
      pagination.total = Number(res.data?.total) || 0
      updateSelectedList()
    }
  } catch (error) {
    console.error('Load bills failed:', error)
  } finally {
    loading.value = false
  }
}

// 更新选中列表
const updateSelectedList = () => {
  selectedList.value = tableData.value.filter(item => item.checked)
}

const handleSelectionChange = () => {
  updateSelectedList()
}

const handleSearch = () => {
  pagination.page = 1
  loadData()
}

const handleReset = () => {
  queryParams.contractNo = ''
  pagination.page = 1
  loadData()
}

const handleConfirm = () => {
  emit('confirm', selectedList.value)
  emit('update:visible', false)
}

// 查看账单费用明细
const handleViewFees = async (row) => {
  currentBill.value = row
  feeItems.value = []
  showFeeDetail.value = true
  loadingFees.value = true
  try {
    const res = await getFeesByBillId(row.id)
    if (res.code === 200) {
      feeItems.value = res.data || []
    }
  } catch (error) {
    console.error('Load fee items failed:', error)
  } finally {
    loadingFees.value = false
  }
}

watch(() => props.visible, (val) => {
  if (val) {
    loadData()
  }
})
</script>

<style lang="scss" scoped>
.filter-section {
  margin-bottom: 16px;
}

.table-container {
  .text-success { color: var(--success); }
  .text-primary { color: var(--primary); font-weight: 600; }
}

.dialog-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .selection-info {
    font-size: 13px;
    color: var(--text-secondary);
  }
}

.fee-bill-info {
  font-size: 13px;
  color: var(--text-secondary);
  padding: 8px 0;

  b { color: var(--text-primary); }
}

.fee-empty {
  text-align: center;
  padding: 24px 0;
  color: var(--text-placeholder);
  font-size: 13px;
}
</style>
