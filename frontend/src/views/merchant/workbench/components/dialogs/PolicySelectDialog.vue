<template>
  <el-dialog
    v-model="visible"
    title="设置招商政策"
    width="600px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item label="选择政策" prop="policyId">
        <el-select
          v-model="formData.policyId"
          placeholder="请选择招商政策"
          filterable
          style="width: 100%"
          :loading="loadingPolicies"
        >
          <el-option
            v-for="policy in policyOptions"
            :key="policy.id"
            :label="policy.policyName"
            :value="policy.id"
          >
            <span>{{ policy.policyName }}</span>
            <span style="float: right; color: #909399; font-size: 12px">
              {{ policy.standardRent ? `${policy.standardRent}元/㎡/月` : '' }}
            </span>
          </el-option>
        </el-select>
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
import { getActivePolicies } from '@/api/merchant/policy'
import { setAssetPolicy } from '@/api/merchant/workbench'
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: Boolean,
  assetId: [Number, String]
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)
const loadingPolicies = ref(false)
const policyOptions = ref([])

const formData = ref({
  policyId: null
})

const rules = {
  policyId: [{ required: true, message: '请选择招商政策', trigger: 'change' }]
}

const loadPolicies = async () => {
  loadingPolicies.value = true
  try {
    const res = await getActivePolicies()
    policyOptions.value = res.data || []
  } catch (e) {
    console.error('加载政策列表失败:', e)
  } finally {
    loadingPolicies.value = false
  }
}

const handleClose = () => {
  visible.value = false
  formData.value.policyId = null
  formRef.value?.clearValidate()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true
    await setAssetPolicy(props.assetId, formData.value.policyId)
    ElMessage.success('关联政策成功')
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error('设置政策失败')
    }
  } finally {
    submitting.value = false
  }
}

watch(visible, (val) => {
  if (val) {
    formData.value.policyId = null
    loadPolicies()
  }
})
</script>
