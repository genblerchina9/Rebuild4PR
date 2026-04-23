<template>
  <el-table :data="rankingData" size="small" stripe class="kpi-ranking-table">
    <el-table-column :label="t('report.kpi.rank')" align="center" width="70">
      <template #default="{ $index }">
        <span class="rank-badge" :class="getRankClass($index)">
          {{ $index + 1 }}
        </span>
      </template>
    </el-table-column>
    <el-table-column prop="userName" :label="t('report.kpi.userName')" min-width="120" show-overflow-tooltip />
    <el-table-column prop="coreIndicatorValue" :label="t('report.kpi.coreIndicator')" align="right" min-width="120">
      <template #default="{ row }">
        {{ row.coreIndicatorValue != null ? formatValue(row.coreIndicatorValue) : '--' }}
      </template>
    </el-table-column>
    <el-table-column :label="t('report.kpi.overallAchievement')" align="center" min-width="110">
      <template #default="{ row }">
        <span :style="{ color: getRateColor(row.overallRate), fontWeight: 600 }">
          {{ row.overallRate != null ? row.overallRate.toFixed(1) + '%' : '--' }}
        </span>
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  rankingData: { type: Array, default: () => [] }
})

function getRankClass(index) {
  if (index === 0) return 'rank--gold'
  if (index === 1) return 'rank--silver'
  if (index === 2) return 'rank--bronze'
  return ''
}

function getRateColor(rate) {
  if (rate == null) return 'var(--text-placeholder)'
  if (rate >= 100) return 'var(--success)'
  if (rate >= 80) return 'var(--warning)'
  return 'var(--danger)'
}

function formatValue(val) {
  if (val == null) return '--'
  const num = Number(val)
  if (Number.isInteger(num)) return num.toLocaleString()
  return num.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
</script>

<style lang="scss" scoped>
.kpi-ranking-table {
  margin-bottom: 16px;
}

.rank-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  font-size: 13px;
  font-weight: 700;
  font-family: var(--font-family-number);
  background: var(--bg-page);
  color: var(--text-secondary);

  &.rank--gold {
    background: linear-gradient(135deg, #FFD700, #FFA500);
    color: #fff;
  }

  &.rank--silver {
    background: linear-gradient(135deg, #C0C0C0, #A8A8A8);
    color: #fff;
  }

  &.rank--bronze {
    background: linear-gradient(135deg, #CD7F32, #B87333);
    color: #fff;
  }
}
</style>
