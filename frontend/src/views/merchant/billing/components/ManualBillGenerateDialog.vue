<template>
  <el-dialog
    :model-value="visible"
    :title="t('merchant.billing.manualGenerateTitle')"
    width="850px"
    @close="handleClose"
    destroy-on-close
  >
    <!-- 合同选择 -->
    <div class="contract-select-section">
      <el-form-item :label="t('merchant.billing.selectContract')">
        <el-select
          v-model="selectedContractId"
          filterable
          remote
          :remote-method="searchContracts"
          :placeholder="t('merchant.billing.searchContractPlaceholder')"
          :loading="contractLoading"
          :teleported="false"
          style="width: 100%"
          @change="handleContractChange"
        >
          <el-option
            v-for="item in contractList"
            :key="item.id"
            :label="`${item.contractNo} | ${item.merchantName} | ${item.assetName || '-'}`"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
    </div>

    <!-- 收付计划表格 -->
    <div v-if="selectedContractId" class="plan-table-section">
      <div class="section-title">{{ t('merchant.billing.planListTitle') }}</div>

      <el-table
        ref="tableRef"
        v-loading="planLoading"
        :data="planList"
        border
        stripe
        @selection-change="handleSelectionChange"
        style="width: 100%"
        max-height="400"
      >
        <el-table-column
          type="selection"
          width="45"
          :selectable="isSelectable"
        />
        <el-table-column
          prop="periodNum"
          :label="t('merchant.billing.periodNum')"
          width="60"
          align="center"
        />
        <el-table-column :label="t('merchant.billing.periodRange')" min-width="160">
          <template #default="{ row }">
            {{ row.periodStart }} ~ {{ row.periodEnd }}
          </template>
        </el-table-column>
        <el-table-column
          prop="billDate"
          :label="t('merchant.paymentPlan.billDate')"
          width="105"
          align="center"
        />
        <el-table-column
          prop="dueDate"
          :label="t('merchant.billing.dueDate')"
          width="105"
          align="center"
        />
        <el-table-column
          prop="planAmount"
          :label="t('merchant.billing.planAmount')"
          width="110"
          align="right"
        >
          <template #default="{ row }">
            {{ formatMoney(row.planAmount) }}
          </template>
        </el-table-column>
        <el-table-column
          prop="paidAmount"
          :label="t('merchant.billing.paidAmount')"
          width="100"
          align="right"
        >
          <template #default="{ row }">
            {{ formatMoney(row.paidAmount || 0) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.billing.status')" width="110" align="center">
          <template #default="{ row }">
            <template v-if="!row.billNo">
              <el-tag type="info" size="small">{{ t('merchant.billing.pendingGenerate') }}</el-tag>
            </template>
            <template v-else-if="row.status === 'CONFIRMED'">
              <el-tag type="primary" size="small">{{ t('merchant.billing.billConfirmed') }}</el-tag>
            </template>
            <template v-else-if="row.status === 'PAID'">
              <el-tag type="success" size="small">{{ t('merchant.billing.billPaid') }}</el-tag>
            </template>
            <template v-else>
              <el-tag type="warning" size="small">{{ t('merchant.billing.canRegenerate') }}</el-tag>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <!-- 无数据提示 -->
      <div v-if="!planLoading && planList.length === 0" class="empty-tip">
        {{ t('merchant.billing.noPlanData') }}
      </div>

      <!-- 底部汇总 -->
      <div v-if="selectedRows.length > 0" class="summary-bar">
        <span>{{ t('merchant.billing.selectedCount', { count: selectedRows.length }) }}</span>
        <span class="summary-amount">
          {{ t('merchant.billing.selectedTotal') }}:
          <b>{{ formatMoney(selectedTotal) }}</b>
        </span>
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button
        type="primary"
        :loading="submitting"
        :disabled="selectedRows.length === 0"
        @click="handleSubmit"
      >
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getActiveContractList } from '@/api/merchant/contract'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'

const props = defineProps({
  visible: { type: Boolean, default: false }
})

const emit = defineEmits(['update:visible', 'success'])

const { t } = useI18n()

// 合同搜索
const contractLoading = ref(false)
const contractList = ref([])
const selectedContractId = ref(null)

// 计划列表
const planLoading = ref(false)
const planList = ref([])
const selectedRows = ref([])
const tableRef = ref()

// 提交
const submitting = ref(false)

// 选中总金额
const selectedTotal = computed(() => {
  return selectedRows.value.reduce((sum, row) => {
    return sum + (Number(row.planAmount) || 0)
  }, 0)
})

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 搜索合同
const searchContracts = async (keyword) => {
  if (!keyword || keyword.length < 1) {
    contractList.value = []
    return
  }
  contractLoading.value = true
  try {
    const res = await getActiveContractList(keyword)
    if (res.code === 200) {
      contractList.value = res.data || []
    }
  } catch (e) {
    console.error('Search contracts failed:', e)
  } finally {
    contractLoading.value = false
  }
}

// 选择合同后加载计划
const handleContractChange = async (contractId) => {
  selectedRows.value = []
  planList.value = []
  if (!contractId) return

  planLoading.value = true
  try {
    const res = await paymentPlanApi.getByContractId(contractId)
    if (res.code === 200) {
      planList.value = res.data || []
    }
  } catch (e) {
    console.error('Load plans failed:', e)
  } finally {
    planLoading.value = false
  }
}

// 行是否可选
const isSelectable = (row) => {
  return row.status !== 'CONFIRMED' && row.status !== 'PAID'
}

// 选中变化
const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

// 提交
const handleSubmit = async () => {
  if (selectedRows.value.length === 0) return

  try {
    await ElMessageBox.confirm(
      t('merchant.billing.manualGenerateConfirm', { count: selectedRows.value.length }),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  submitting.value = true
  try {
    const planIds = selectedRows.value.map(r => r.id)
    const res = await paymentPlanApi.batchGenerateBill(planIds)
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.manualGenerateSuccess', { count: selectedRows.value.length }))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(res.message || t('merchant.billing.manualGenerateFailed'))
    }
  } catch (e) {
    console.error('Batch generate bill failed:', e)
    ElMessage.error(t('merchant.billing.manualGenerateFailed'))
  } finally {
    submitting.value = false
  }
}

// 关闭
const handleClose = () => {
  selectedContractId.value = null
  contractList.value = []
  planList.value = []
  selectedRows.value = []
  emit('update:visible', false)
}
</script>

<style lang="scss" scoped>
.contract-select-section {
  margin-bottom: 16px;
}

.plan-table-section {
  .section-title {
    font-size: 14px;
    font-weight: 600;
    margin-bottom: 10px;
    color: var(--text-primary);
  }

  .empty-tip {
    text-align: center;
    padding: 24px;
    color: var(--text-secondary);
    font-size: 13px;
  }

  .summary-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    margin-top: 12px;
    background: var(--bg-info-light, #f0f9ff);
    border-radius: 6px;
    font-size: 13px;
    color: var(--text-primary);

    .summary-amount {
      b {
        font-size: 16px;
        color: var(--primary);
        margin-left: 4px;
      }
    }
  }
}
</style>
