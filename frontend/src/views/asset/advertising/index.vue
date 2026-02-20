<template>
  <div class="advertising-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ t('asset.advertisingList.title') }}</span>
        </div>
      </template>
      <el-empty :description="t('asset.advertisingList.developing')" />
    </el-card>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineOptions({
  name: 'AssetAdvertising'
})
</script>

<style scoped>
.advertising-container {
  padding: 20px;
}
.card-header {
  font-size: 18px;
  font-weight: bold;
}
</style>
