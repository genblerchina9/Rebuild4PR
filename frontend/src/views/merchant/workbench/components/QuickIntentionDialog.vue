<template>
  <el-dialog
    v-model="visible"
    title="快速创建意向"
    width="600px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item label="商户" prop="merchantId">
        <el-select
          v-model="formData.merchantId"
          placeholder="请选择商户"
          filterable
          style="width: 100%"
        >
          <el-option
            v-for="merchant in merchantOptions"
            :key="merchant.id"
            :label="merchant.name"
            :value="merchant.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="拟议租金" prop="proposedRent">
        <el-input-number
          v-model="formData.proposedRent"
          :min="0"
          :precision="2"
          controls-position="right"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="意向日期">
        <el-date-picker
          v-model="formData.intentionDate"
          type="date"
          placeholder="选择日期"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="备注">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          placeholder="请输入备注"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        确定
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { quickCreateIntention } from '@/api/merchant/workbench'
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: Boolean,
  assetId: Number
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)

const formData = ref({
  merchantId: null,
  proposedRent: null,
  intentionDate: new Date(),
  remark: ''
})

const rules = {
  merchantId: [{ required: true, message: '请选择商户', trigger: 'change' }],
  proposedRent: [{ required: true, message: '请输入拟议租金', trigger: 'blur' }]
}

// 商户选项（模拟数据）
const merchantOptions = ref([
  { id: 1, name: '测试商户A' },
  { id: 2, name: '测试商户B' }
])

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitting.value = true

    const data = {
      assetId: props.assetId,
      ...formData.value
    }

    await quickCreateIntention(data)

    ElMessage.success('创建意向成功')
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error('创建意向失败')
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    merchantId: null,
    proposedRent: null,
    intentionDate: new Date(),
    remark: ''
  }
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
  }
})
</script>
