<template>
  <div class="settlement-container">
    <el-descriptions :column="2" border size="small">
      <el-descriptions-item :label="t('merchant.termination.totalOutstanding')">
        <span class="amount outstanding">{{ formatMoney(data.totalOutstanding) }}</span>
      </el-descriptions-item>
      <el-descriptions-item :label="t('merchant.termination.totalRefundable')">
        <span class="amount refundable">{{ formatMoney(data.totalRefundable) }}</span>
      </el-descriptions-item>
      <el-descriptions-item :label="t('merchant.termination.penaltyAmount')">
        <span class="amount penalty">{{ formatMoney(data.penaltyAmount) }}</span>
      </el-descriptions-item>
      <el-descriptions-item :label="t('merchant.termination.depositAmount')">
        <span class="amount">{{ formatMoney(data.depositAmount) }}</span>
      </el-descriptions-item>
      <el-descriptions-item :label="t('merchant.termination.netSettlement')" :span="2">
        <span :class="['amount', 'net', netClass]">
          {{ formatMoney(data.netSettlement) }}
          <el-tag :type="netTagType" size="small" style="margin-left: 8px">
            {{ netLabel }}
          </el-tag>
        </span>
      </el-descriptions-item>
    </el-descriptions>

    <!-- 未付账单明细 -->
    <div v-if="data.unpaidPlans && data.unpaidPlans.length" class="detail-section">
      <h4>{{ t('merchant.termination.unpaidPlans') }}</h4>
      <el-table :data="data.unpaidPlans" size="small" border max-height="200">
        <el-table-column prop="billNo" label="账单编号" min-width="120" />
        <el-table-column prop="periodStart" label="起始日" min-width="100" />
        <el-table-column prop="periodEnd" label="截止日" min-width="100" />
        <el-table-column prop="planAmount" label="应收金额" min-width="100" align="right">
          <template #default="{ row }">{{ formatMoney(row.planAmount) }}</template>
        </el-table-column>
        <el-table-column prop="paidAmount" label="已收金额" min-width="100" align="right">
          <template #default="{ row }">{{ formatMoney(row.paidAmount) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="planStatusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 可退费用明细 -->
    <div v-if="data.refundableFees && data.refundableFees.length" class="detail-section">
      <h4>{{ t('merchant.termination.refundableFees') }}</h4>
      <el-table :data="data.refundableFees" size="small" border max-height="200">
        <el-table-column prop="feeItemName" label="费用名称" min-width="120" />
        <el-table-column prop="yearMonth" label="年月" width="80" />
        <el-table-column prop="actualAmount" label="可退金额" min-width="100" align="right">
          <template #default="{ row }">{{ formatMoney(row.actualAmount) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  data: { type: Object, default: () => ({}) }
})

const formatMoney = (val) => {
  if (val == null) return '¥0.00'
  return '¥' + Number(val).toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

const netClass = computed(() => {
  const net = Number(props.data.netSettlement || 0)
  return net > 0 ? 'positive' : net < 0 ? 'negative' : ''
})

const netTagType = computed(() => {
  const net = Number(props.data.netSettlement || 0)
  return net > 0 ? 'danger' : net < 0 ? 'success' : 'info'
})

const netLabel = computed(() => {
  const net = Number(props.data.netSettlement || 0)
  return net > 0 ? '商户欠款' : net < 0 ? '商场退款' : '无结算'
})

const planStatusType = (status) => {
  const map = { PENDING: 'info', CONFIRMED: '', PARTIAL: 'warning', OVERDUE: 'danger' }
  return map[status] || 'info'
}
</script>

<style scoped>
.settlement-container {
  padding: 8px 0;
}
.amount {
  font-weight: 600;
  font-size: 14px;
}
.amount.outstanding { color: var(--el-color-danger); }
.amount.refundable { color: var(--el-color-success); }
.amount.penalty { color: var(--el-color-warning); }
.amount.net.positive { color: var(--el-color-danger); }
.amount.net.negative { color: var(--el-color-success); }
.detail-section {
  margin-top: 16px;
}
.detail-section h4 {
  margin: 0 0 8px;
  font-size: 13px;
  color: var(--el-text-color-regular);
}
</style>
