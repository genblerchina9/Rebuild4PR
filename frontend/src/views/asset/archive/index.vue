<template>
  <div class="archive-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>资产档案</span>
        </div>
      </template>
      <el-empty description="资产档案功能开发中..." />
    </el-card>
  </div>
</template>

<script setup>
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
