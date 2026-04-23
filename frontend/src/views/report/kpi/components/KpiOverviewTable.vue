<template>
  <el-table :data="overviewData" size="small" stripe class="kpi-overview-table">
    <el-table-column prop="roleName" :label="t('report.kpi.roleTabs.overview')" min-width="120" show-overflow-tooltip />
    <el-table-column prop="teamSize" :label="t('report.kpi.overviewCard.teamSize')" align="center" width="100">
      <template #default="{ row }">
        {{ row.teamSize ?? '--' }}
      </template>
    </el-table-column>
    <el-table-column prop="teamPassed" :label="t('report.kpi.overviewCard.passed')" align="center" width="100">
      <template #default="{ row }">
        {{ row.teamPassed ?? '--' }}
      </template>
    </el-table-column>
    <el-table-column :label="t('report.kpi.overallAchievement')" align="center" min-width="110">
      <template #default="{ row }">
        <span :style="{ color: getRateColor(row.overallRate), fontWeight: 600 }">
          {{ row.overallRate != null ? row.overallRate.toFixed(1) + '%' : '--' }}
        </span>
      </template>
    </el-table-column>
    <el-table-column prop="bestPerformer" :label="t('report.kpi.overviewCard.bestPerformer')" min-width="120" show-overflow-tooltip>
      <template #default="{ row }">
        {{ row.bestPerformer || '--' }}
      </template>
    </el-table-column>
    <el-table-column :label="t('report.kpi.overviewCard.bestRate')" align="center" width="110">
      <template #default="{ row }">
        <span :style="{ color: getRateColor(row.bestRate), fontWeight: 600 }">
          {{ row.bestRate != null ? row.bestRate.toFixed(1) + '%' : '--' }}
        </span>
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  overviewData: { type: Array, default: () => [] }
})

function getRateColor(rate) {
  if (rate == null) return 'var(--text-placeholder)'
  if (rate >= 100) return 'var(--success)'
  if (rate >= 80) return 'var(--warning)'
  return 'var(--danger)'
}
</script>

<style lang="scss" scoped>
.kpi-overview-table {
  margin-bottom: 16px;
}
</style>
