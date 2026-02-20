<template>
  <div class="archive-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ t('asset.archive.title') }}</span>
        </div>
      </template>
      <el-empty :description="t('asset.archive.developing')" />
    </el-card>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineOptions({
  name: 'AssetArchive'
})
</script>

<style scoped>
.archive-container {
  padding: 20px;
}
.card-header {
  font-size: 18px;
  font-weight: bold;
}
</style>
