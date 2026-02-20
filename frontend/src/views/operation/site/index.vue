<template>
  <div class="site-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ t('operation.site.title') }}</span>
        </div>
      </template>
      <el-empty :description="t('operation.site.underDevelopment')" />
    </el-card>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<style scoped>
.site-container {
  padding: 20px;
}
.card-header {
  font-size: 16px;
  font-weight: bold;
}
</style>
