<template>
  <el-card shadow="never" class="field-group-card" v-if="group">
    <template #header>
      <span class="group-title">{{ group.title }}</span>
    </template>
    <el-row :gutter="20">
      <el-col
        v-for="field in group.fields"
        :key="field.prop"
        :span="field.span || 12"
      >
        <el-form-item :label="field.label" :prop="getFieldProp(field)" :rules="getFieldRules(field)">
          <!-- 输入框 -->
          <el-input
            v-if="field.type === 'input'"
            v-model="formModel[getFieldKey(field)]"
            :placeholder="field.placeholder || `请输入${field.label}`"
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
            <span v-if="field.unit" class="field-unit">{{ field.unit }}</span>
          </div>

          <!-- 下拉选择 -->
          <el-select
            v-else-if="field.type === 'select'"
            v-model="formModel[getFieldKey(field)]"
            :placeholder="field.placeholder || `请选择${field.label}`"
            :disabled="disabled"
            clearable
            :teleported="false"
            style="width: 100%"
          >
            <el-option
              v-for="opt in field.options"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>

          <!-- 日期 -->
          <el-date-picker
            v-else-if="field.type === 'date'"
            v-model="formModel[getFieldKey(field)]"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="field.placeholder || `请选择${field.label}`"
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
            :placeholder="field.placeholder || `请输入${field.label}`"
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

const props = defineProps({
  /** 字段组定义对象 */
  group: {
    type: Object,
    required: true
  },
  /** 表单数据模型（双向绑定） */
  formModel: {
    type: Object,
    required: true
  },
  /** 是否禁用（详情模式） */
  disabled: {
    type: Boolean,
    default: false
  }
})

/**
 * 获取字段在表单模型中的 key
 * extAttr 类型的字段存储在 extAttributes 嵌套对象中
 */
function getFieldKey(field) {
  return field.prop
}

/**
 * 获取 el-form-item 的 prop 路径
 * 始终返回 field.prop，与 getFieldKey 保持一致（表单模型为 flat 结构）
 */
function getFieldProp(field) {
  return field.prop
}

/**
 * 生成字段校验规则
 */
function getFieldRules(field) {
  if (!field.required) return undefined
  return [{ required: true, message: `${field.label}不能为空`, trigger: field.type === 'select' ? 'change' : 'blur' }]
}
</script>

<style scoped>
.field-group-card {
  margin-bottom: 16px;
}
.field-group-card :deep(.el-card__header) {
  padding: 10px 16px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
}
.group-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.number-field {
  display: flex;
  align-items: center;
  gap: 8px;
}
.field-unit {
  color: #909399;
  font-size: 13px;
  white-space: nowrap;
}
</style>
