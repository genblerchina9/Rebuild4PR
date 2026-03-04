<template>
  <el-card shadow="never" class="field-group-card" v-if="group">
    <template #header>
      <span class="group-title">{{ t(group.title) }}</span>
    </template>
    <el-row :gutter="20">
      <el-col
        v-for="field in group.fields"
        :key="field.prop"
        :span="field.span || 12"
      >
        <el-form-item :label="t(field.label)" :prop="getFieldProp(field)" :rules="getFieldRules(field)">
          <!-- 输入框 -->
          <el-input
            v-if="field.type === 'input'"
            v-model="formModel[getFieldKey(field)]"
            :placeholder="field.placeholder ? t(field.placeholder) : t('common.inputPrefix') + t(field.label)"
            :disabled="disabled"
            clearable
          />

          <!-- 数字输入 -->
          <div v-else-if="field.type === 'number'" class="number-field">
            <el-input-number
              v-model="formModel[getFieldKey(field)]"
              :min="field.min"
              :max="field.max"
              :precision="field.precision"
              :placeholder="field.placeholder"
              :disabled="disabled"
              controls-position="right"
              style="width: 100%"
            />
            <span v-if="field.unit" class="field-unit">{{ t(field.unit) }}</span>
          </div>

          <!-- 下拉选择 -->
          <el-select
            v-else-if="field.type === 'select'"
            v-model="formModel[getFieldKey(field)]"
            :placeholder="field.placeholder ? t(field.placeholder) : t('common.selectPrefix') + t(field.label)"
            :disabled="disabled"
            clearable
            :teleported="false"
            style="width: 100%"
          >
            <el-option
              v-for="opt in field.options"
              :key="opt.value"
              :label="t(opt.label)"
              :value="opt.value"
            />
          </el-select>

          <!-- 日期 -->
          <el-date-picker
            v-else-if="field.type === 'date'"
            v-model="formModel[getFieldKey(field)]"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="field.placeholder ? t(field.placeholder) : t('common.selectPrefix') + t(field.label)"
            :disabled="disabled"
            :teleported="false"
            style="width: 100%"
          />

          <!-- 文本域 -->
          <el-input
            v-else-if="field.type === 'textarea'"
            v-model="formModel[getFieldKey(field)]"
            type="textarea"
            :rows="field.rows || 2"
            :placeholder="field.placeholder ? t(field.placeholder) : t('common.inputPrefix') + t(field.label)"
            :disabled="disabled"
          />

          <!-- 开关 -->
          <el-switch
            v-else-if="field.type === 'switch'"
            v-model="formModel[getFieldKey(field)]"
            :active-value="1"
            :inactive-value="0"
            :disabled="disabled"
          />
        </el-form-item>
      </el-col>
    </el-row>
  </el-card>
</template>

<script setup>
import { defineProps } from 'vue'
import { useI18n } from 'vue-i18n'

const props = defineProps({
  group: {
    type: Object,
    required: true
  },
  formModel: {
    type: Object,
    required: true
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const { t } = useI18n()

function getFieldKey(field) {
  return field.prop
}

function getFieldProp(field) {
  return field.prop
}

function getFieldRules(field) {
  if (!field.required) return undefined
  return [{ required: true, message: t(field.label) + t('common.cannotBeEmpty'), trigger: field.type === 'select' ? 'change' : 'blur' }]
}
</script>

<style scoped>
.field-group-card {
  margin-bottom: 16px;
}
.field-group-card :deep(.el-card__header) {
  padding: 10px 16px;
  background: var(--bg-section);
  border-bottom: 1px solid var(--border-light);
}
.group-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}
.number-field {
  display: flex;
  align-items: center;
  gap: 8px;
}
.field-unit {
  color: var(--text-secondary);
  font-size: 13px;
  white-space: nowrap;
}
</style>
