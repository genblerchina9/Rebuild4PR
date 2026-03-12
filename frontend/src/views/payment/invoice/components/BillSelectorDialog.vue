<template>
  <el-dialog
    :model-value="visible"
    :title="title"
    width="900px"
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
        <vxe-column field="periodNum" :title="t('merchant.billing.periodNum')" width="60" align="center" />
        <vxe-column field="planAmount" :title="t('merchant.billing.planAmount')" width="100" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.planAmount) }}
          </template>
        </vxe-column>
        <vxe-column field="paidAmount" :title="t('merchant.billing.paidAmount')" width="100" align="right">
          <template #default="{ row }">
            <span class="text-success">{{ formatMoney(row.paidAmount || 0) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="dueDate" :title="t('merchant.billing.dueDate')" width="100" align="center" />
        <vxe-column field="invoiceStatus" :title="t('merchant.invoice.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.invoiceStatus === 'NONE'" size="small" type="success">{{ t('common.available') }}</el-tag>
            <el-tag v-else-if="row.invoiceStatus === 'APPLIED'" size="small" type="warning">{{ t('merchant.invoice.statusPending') }}</el-tag>
            <el-tag v-else size="small">{{ row.invoiceStatus }}</el-tag>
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
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'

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
  page: 1,
  size: 10,
  contractNo: '',
  status: 'PAID' // 只显示已付款账单
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 计算选中总金额
const selectedTotalAmount = computed(() => {
  return selectedList.value.reduce((sum, item) => sum + (item.paidAmount || 0), 0)
})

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
      status: queryParams.status,
      contractNo: queryParams.contractNo || undefined
    }

    const res = await paymentPlanApi.getPlanPage(params)
    if (res.code === 200) {
      let records = res.data?.records || []

      // 过滤: 只显示未开票或已申请的账单
      records = records.filter(bill =>
        bill.billNo && // 必须是正式账单
        (bill.invoiceStatus === 'NONE' || bill.invoiceStatus === 'APPLIED') // 未开票或已申请
      )

      // 标记已选项
      records.forEach(record => {
        record.checked = props.selectedIds.includes(record.id)
      })

      tableData.value = records
      pagination.total = Number(res.data?.total) || 0

      // 更新选中列表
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

// 选择变化
const handleSelectionChange = () => {
  updateSelectedList()
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  loadData()
}

// 重置
const handleReset = () => {
  queryParams.contractNo = ''
  pagination.page = 1
  loadData()
}

// 确认
const handleConfirm = () => {
  emit('confirm', selectedList.value)
  emit('update:visible', false)
}

// 监听弹窗打开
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
  .text-success {
    color: var(--success);
  }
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
</style>
