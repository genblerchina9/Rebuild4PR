<template>
  <el-row :gutter="16" class="kpi-card-grid">
    <el-col v-for="indicator in indicators" :key="indicator.indicatorKey" :xs="12" :sm="8" :md="6">
      <KpiCard :indicator="indicator" />
    </el-col>
  </el-row>
</template>

<script setup>
import KpiCard from './KpiCard.vue'

defineProps({
  indicators: { type: Array, default: () => [] }
})
</script>

<style lang="scss" scoped>
.kpi-card-grid {
  margin-bottom: 16px;
}
</style>
