<template>
  <div class="contract-agreement">
    <!-- 合同特别约定 -->
    <div class="info-block">
      <h3 class="block-title">合同特别约定</h3>
      <el-form-item>
        <el-input
          :model-value="agreementData.specialAgreement"
          type="textarea"
          :rows="8"
          placeholder="请输入合同特别约定"
          :disabled="!isEditing"
          style="width: 70%"
          @update:model-value="updateField('specialAgreement', $event)"
        />
      </el-form-item>
    </div>

    <!-- 费用分摊比例 -->
    <div class="info-block">
      <h3 class="block-title">费用分摊比例</h3>
      <div class="form-grid-3col">
        <el-form-item label="国内信用卡手续费比例(%)">
          <el-input
            :model-value="agreementData.creditCardRateIn"
            placeholder="国内信用卡手续费比例"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('creditCardRateIn', $event)"
          />
        </el-form-item>
        <el-form-item label="国外信用卡手续费比例(%)">
          <el-input
            :model-value="agreementData.creditCardRateOut"
            placeholder="国外信用卡手续费比例"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('creditCardRateOut', $event)"
          />
        </el-form-item>
        <el-form-item label="会员卡消费比例(%)">
          <el-input
            :model-value="agreementData.vipCardRate"
            placeholder="会员卡消费比例"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('vipCardRate', $event)"
          />
        </el-form-item>
        <el-form-item label="包装袋费用比例(%)">
          <el-input
            :model-value="agreementData.packFeeRate"
            placeholder="包装袋费用比例"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('packFeeRate', $event)"
          />
        </el-form-item>
        <el-form-item label="培训费">
          <el-input
            :model-value="agreementData.trainingFee"
            placeholder="培训费"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('trainingFee', $event)"
          />
        </el-form-item>
        <el-form-item label="质保金返还期限(月)">
          <el-input
            :model-value="agreementData.quaFeeReturnLimit"
            placeholder="质保金返还期限"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('quaFeeReturnLimit', $event)"
          />
        </el-form-item>
        <el-form-item label="其他分摊项(%)">
          <el-input
            :model-value="agreementData.otherRate"
            placeholder="其他分摊项"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('otherRate', $event)"
          />
        </el-form-item>
        <el-form-item label="目标销售1">
          <el-input
            :model-value="agreementData.totalGp1"
            placeholder="目标销售1"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('totalGp1', $event)"
          />
        </el-form-item>
        <el-form-item label="目标销售2">
          <el-input
            :model-value="agreementData.totalGp2"
            placeholder="目标销售2"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('totalGp2', $event)"
          />
        </el-form-item>
        <el-form-item label="目标销售3">
          <el-input
            :model-value="agreementData.totalGp3"
            placeholder="目标销售3"
            type="number"
            clearable
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="updateField('totalGp3', $event)"
          />
        </el-form-item>
      </div>
    </div>
  </div>
</template>

<script setup>
const props = defineProps({
  agreementData: {
    type: Object,
    required: true
  },
  isEditing: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits(["update-field"]);

// 处理表单字段更新
const updateField = (field, value) => {
  emit("update-field", field, value);
};
</script>

<style lang="scss" scoped>

.contract-agreement {
  padding: 8px;
}

.info-block {
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  padding: 8px;
  margin-bottom: 8px;

  .block-title {
    margin: 0 0 6px 0;
    font-size: 13px;
    font-weight: 600;
    color: #333;
    border-bottom: 1px solid #f0f0f0;
    padding-bottom: 4px;
  }
}

.form-grid-3col {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;

  .el-form-item {
    margin-bottom: 6px;

    :deep(.el-form-item__label) {
      font-size: 14px;
      color: #666;
      font-weight: 500;
      width: 180px;
    }
  }
}

// 统一组件尺寸 - 符合项目规范：32px高度，14px字体
:deep(.el-input) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-textarea) {
  .el-textarea__inner {
    font-size: 14px !important;
    line-height: 1.5;
  }
}

:deep(.el-button) {
  font-size: 14px !important;
  padding: 4px 8px !important;
  height: 32px !important;
}
</style>
