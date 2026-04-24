<template>
  <el-table :data="indicators" size="small" stripe class="kpi-detail-table">
    <el-table-column prop="indicatorName" :label="t('report.kpi.coreIndicator')" min-width="140" show-overflow-tooltip />
    <el-table-column prop="targetValue" :label="t('report.kpi.targetValue')" align="right" min-width="100">
      <template #default="{ row }">
        {{ row.targetValue != null ? formatValue(row.targetValue) : '--' }}
      </template>
    </el-table-column>
    <el-table-column prop="actualValue" :label="t('report.kpi.actualValue')" align="right" min-width="100">
      <template #default="{ row }">
        {{ row.actualValue != null ? formatValue(row.actualValue) : '--' }}
      </template>
    </el-table-column>
    <el-table-column prop="unit" :label="t('report.kpi.unit')" align="center" width="80">
      <template #default="{ row }">
        {{ row.unit || '--' }}
      </template>
    </el-table-column>
    <el-table-column :label="t('report.kpi.achievementRate')" align="center" min-width="110">
      <template #default="{ row }">
        <span :style="{ color: getRateColor(row.achievementRate), fontWeight: 600 }">
          {{ row.achievementRate != null ? row.achievementRate.toFixed(1) + '%' : '--' }}
        </span>
      </template>
    </el-table-column>
    <el-table-column :label="t('report.kpi.status')" align="center" width="90">
      <template #default="{ row }">
        <el-tag :type="getStatusType(row.achievementRate)" size="small" effect="light">
          {{ getStatusLabel(row.achievementRate) }}
        </el-tag>
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  indicators: { type: Array, default: () => [] }
})

function getRateColor(rate) {
  if (rate == null) return 'var(--text-placeholder)'
  if (rate >= 100) return 'var(--success)'
  if (rate >= 80) return 'var(--warning)'
  return 'var(--danger)'
}

function getStatusType(rate) {
  if (rate == null) return 'info'
  if (rate >= 100) return 'success'
  if (rate >= 80) return 'warning'
  return 'danger'
}

function getStatusLabel(rate) {
  if (rate == null) return '--'
  if (rate >= 100) return t('report.kpi.statusGreen')
  if (rate >= 80) return t('report.kpi.statusWarning')
  return t('report.kpi.statusRed')
}

function formatValue(val) {
  if (val == null) return '--'
  const num = Number(val)
  if (Number.isInteger(num)) return num.toLocaleString()
  return num.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
</script>

<style lang="scss" scoped>
.kpi-detail-table {
  margin-bottom: 16px;
}
</style>
