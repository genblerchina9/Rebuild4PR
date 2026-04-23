<template>
  <div class="kpi-card" :class="statusClass">
    <div class="kpi-card__header">
      <span class="kpi-card__name">{{ indicator.indicatorName }}</span>
    </div>
    <div class="kpi-card__value">
      {{ formatValue(indicator.actualValue) }}
    </div>
    <div class="kpi-card__target">
      {{ t('report.kpi.targetValue') }}: {{ indicator.targetValue != null ? formatValue(indicator.targetValue) : '--' }}
    </div>
    <div class="kpi-card__progress">
      <div class="kpi-card__progress-bar">
        <div class="kpi-card__progress-fill" :style="{ width: progressWidth + '%', backgroundColor: progressColor }" />
      </div>
    </div>
    <div class="kpi-card__rate" :style="{ color: progressColor }">
      {{ indicator.achievementRate != null ? indicator.achievementRate.toFixed(1) + '%' : '--' }}
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  indicator: { type: Object, required: true }
})

const statusClass = computed(() => {
  if (!props.indicator.achievementRate) return ''
  const rate = props.indicator.achievementRate
  if (rate >= 100) return 'status--green'
  if (rate >= 80) return 'status--yellow'
  return 'status--red'
})

const progressWidth = computed(() => {
  if (!props.indicator.achievementRate) return 0
  return Math.min(props.indicator.achievementRate, 150)
})

const progressColor = computed(() => {
  if (!props.indicator.achievementRate) return 'var(--text-placeholder)'
  const rate = props.indicator.achievementRate
  if (rate >= 100) return 'var(--success)'
  if (rate >= 80) return 'var(--warning)'
  return 'var(--danger)'
})

function formatValue(val) {
  if (val == null) return '--'
  const num = Number(val)
  if (Number.isInteger(num)) return num.toLocaleString()
  return num.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
</script>

<style lang="scss" scoped>
.kpi-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg, 8px);
  padding: 16px;
  border: 1px solid var(--border-light);
  transition: box-shadow 0.2s;

  &:hover {
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  }
}

.kpi-card__header {
  margin-bottom: 8px;
}

.kpi-card__name {
  font-size: 13px;
  color: var(--text-secondary);
}

.kpi-card__value {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 4px;
  font-family: var(--font-family-number);
}

.kpi-card__target {
  font-size: 12px;
  color: var(--text-placeholder);
  margin-bottom: 8px;
}

.kpi-card__progress-bar {
  height: 6px;
  background: var(--bg-page);
  border-radius: 3px;
  overflow: hidden;
}

.kpi-card__progress-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s ease;
}

.kpi-card__rate {
  font-size: 12px;
  margin-top: 4px;
  font-weight: 600;
  font-family: var(--font-family-number);
}

.status--green {
  border-left: 3px solid var(--success);
}

.status--yellow {
  border-left: 3px solid var(--warning);
}

.status--red {
  border-left: 3px solid var(--danger);
}
</style>
