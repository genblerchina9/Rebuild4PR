<template>
  <div class="contract-terms">
    <div class="section-title">特殊条款</div>
    <el-form-item label="特殊条款">
      <el-input
        v-model="formData.specialTerms"
        :disabled="!isEditing"
        type="textarea"
        :rows="6"
        placeholder="请输入特殊条款"
      />
    </el-form-item>

    <div class="section-title">备注</div>
    <el-form-item label="备注">
      <el-input
        v-model="formData.remark"
        :disabled="!isEditing"
        type="textarea"
        :rows="4"
        placeholder="请输入备注"
      />
    </el-form-item>
  </div>
</template>

<script setup>
defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false }
})
</script>

<style scoped lang="scss">
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
</style>
