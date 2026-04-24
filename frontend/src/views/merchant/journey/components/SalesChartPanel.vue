<template>
  <div class="sales-chart-panel">
    <!-- 汇总数据 -->
    <div class="summary-row">
      <div class="summary-item">
        <span class="summary-label">{{ t('merchant.journey.totalSales') }}</span>
        <span class="summary-value">¥{{ formatMoney(salesSummary.totalSales) }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">{{ t('merchant.journey.avgMonthlySales') }}</span>
        <span class="summary-value">¥{{ formatMoney(salesSummary.avgMonthlySales) }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">{{ t('merchant.journey.paymentCount') }}</span>
        <span class="summary-value">{{ salesSummary.paymentRecordCount || 0 }}</span>
      </div>
    </div>

    <!-- 月度趋势 -->
    <div v-if="salesSummary.monthlyTrend && salesSummary.monthlyTrend.length > 0" class="chart-area">
      <div class="bar-chart">
        <div
          v-for="(item, index) in salesSummary.monthlyTrend"
          :key="index"
          class="bar-item"
        >
          <div class="bar-track">
            <div
              class="bar-fill"
              :style="{ height: getBarHeight(item.amount) + '%' }"
            />
          </div>
          <span class="bar-label">{{ (item.month || '').substring(5) }}</span>
        </div>
      </div>
    </div>
    <el-empty v-else :description="t('merchant.journey.noStages')" :image-size="60" />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
const props = defineProps({
  salesSummary: {
    type: Object,
    required: true
  }
})

const maxAmount = computed(() => {
  const trend = props.salesSummary.monthlyTrend || []
  if (trend.length === 0) return 1
  return Math.max(...trend.map(item => Number(item.amount || 0)), 1)
})

const getBarHeight = (amount) => {
  if (!amount) return 0
  return Math.round((Number(amount) / maxAmount.value) * 100)
}

const formatMoney = (val) => {
  if (!val) return '0.00'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
</script>

<style lang="scss" scoped>
.sales-chart-panel {
  .summary-row {
    display: flex;
    gap: 24px;
    margin-bottom: 20px;
  }

  .summary-item {
    display: flex;
    flex-direction: column;
    gap: 4px;

    .summary-label {
      font-size: 12px;
      color: var(--text-secondary);
    }

    .summary-value {
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }

  .chart-area {
    overflow-x: auto;
  }

  .bar-chart {
    display: flex;
    align-items: flex-end;
    gap: 8px;
    height: 160px;
    padding: 0 8px;
  }

  .bar-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    flex: 1;
    min-width: 36px;

    .bar-track {
      width: 100%;
      max-width: 32px;
      height: 120px;
      background: var(--bg-muted);
      border-radius: 4px 4px 0 0;
      position: relative;
      overflow: hidden;

      .bar-fill {
        position: absolute;
        bottom: 0;
        left: 0;
        right: 0;
        background: var(--el-color-primary);
        border-radius: 4px 4px 0 0;
        transition: height 0.3s ease;
        min-height: 2px;
      }
    }

    .bar-label {
      font-size: 11px;
      color: var(--text-secondary);
      margin-top: 4px;
      white-space: nowrap;
    }
  }
}
</style>
