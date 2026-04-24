<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.policySelectTitle')"
    width="600px"
    append-to-body
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item :label="t('merchant.dialogs.selectPolicy')" prop="policyId">
        <el-select
          v-model="formData.policyId"
          :placeholder="t('merchant.dialogs.policySelectPlaceholder')"
          filterable
          :teleported="false"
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
            <span style="float: right; color: var(--text-secondary); font-size: 12px">
              {{ policy.standardRent ? `${policy.standardRent}${t('merchant.policy.unitYuanPerSqmMonth')}` : '' }}
            </span>
          </el-option>
        </el-select>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { getPolicyList } from '@/api/merchant/policy'
import { setAssetPolicy } from '@/api/merchant/workbench'
import { ElMessage } from 'element-plus'

const { t } = useI18n()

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
  policyId: [{ required: true, message: () => t('merchant.dialogs.policyRequired'), trigger: 'change' }]
}

const loadPolicies = async () => {
  loadingPolicies.value = true
  try {
    const res = await getPolicyList({ status: 1 })
    policyOptions.value = (res.data || []).filter(p => p.policyLevel === 0)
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
    ElMessage.success(t('merchant.dialogs.policySetSuccess'))
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('merchant.dialogs.policySetFailed'))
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
