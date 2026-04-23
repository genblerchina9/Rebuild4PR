<template>
  <el-row :gutter="16" class="kpi-overview-grid">
    <el-col v-for="item in overviewData" :key="item.roleName" :xs="24" :sm="12">
      <div class="overview-card">
        <div class="overview-card__header">
          <span class="overview-card__role">{{ item.roleName }}</span>
        </div>
        <div class="overview-card__stats">
          <div class="stat-item">
            <span class="stat-item__label">{{ t('report.kpi.overallAchievement') }}</span>
            <span class="stat-item__value" :style="{ color: getRateColor(item.overallRate) }">
              {{ item.overallRate != null ? item.overallRate.toFixed(1) + '%' : '--' }}
            </span>
          </div>
          <div class="stat-row">
            <div class="stat-item">
              <span class="stat-item__label">{{ t('report.kpi.overviewCard.teamSize') }}</span>
              <span class="stat-item__value small">{{ item.teamSize ?? '--' }}</span>
            </div>
            <div class="stat-item">
              <span class="stat-item__label">{{ t('report.kpi.overviewCard.passed') }}</span>
              <span class="stat-item__value small">{{ item.teamPassed ?? '--' }}</span>
            </div>
          </div>
          <div class="stat-item best">
            <span class="stat-item__label">{{ t('report.kpi.overviewCard.bestPerformer') }}</span>
            <span class="stat-item__value small highlight">{{ item.bestPerformer || '--' }}</span>
          </div>
        </div>
      </div>
    </el-col>
  </el-row>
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
.kpi-overview-grid {
  margin-bottom: 16px;
}

.overview-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg, 8px);
  padding: 16px;
  border: 1px solid var(--border-light);
  height: 100%;
  transition: box-shadow 0.2s;

  &:hover {
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  }
}

.overview-card__header {
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

.overview-card__role {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.overview-card__stats {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.stat-row {
  display: flex;
  gap: 24px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  gap: 2px;

  &__label {
    font-size: 12px;
    color: var(--text-secondary);
  }

  &__value {
    font-size: 24px;
    font-weight: 700;
    color: var(--text-primary);
    font-family: var(--font-family-number);

    &.small {
      font-size: 16px;
    }

    &.highlight {
      color: var(--accent-dark);
    }
  }
}
</style>
