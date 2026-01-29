<template>
  <div class="advertising-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>广告位管理</span>
        </div>
      </template>
      <el-empty description="广告位管理功能开发中..." />
    </el-card>
  </div>
</template>

<script setup>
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
