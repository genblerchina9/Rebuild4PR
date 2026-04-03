<template>
  <el-dialog
    :title="formMode === 'add' ? t('systemMgmt.role.addRole') : t('systemMgmt.role.editRole')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      class="role-form"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.role.roleName')" prop="roleName">
            <el-input
              v-model="formData.roleName"
              :placeholder="t('systemMgmt.role.roleNamePlaceholder')"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.role.roleKey')" prop="roleKey">
            <el-input
              v-model="formData.roleKey"
              :placeholder="t('systemMgmt.role.roleKeyPlaceholder')"
              :disabled="formMode === 'edit'"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.role.roleSort')" prop="roleSort">
            <el-input-number
              v-model="formData.roleSort"
              :min="0"
              :max="999"
              :placeholder="t('systemMgmt.role.roleSortRequired')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio :value="1">{{ t('systemMgmt.common.statusNormal') }}</el-radio>
              <el-radio :value="0">{{ t('systemMgmt.common.statusDisabled') }}</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('common.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('systemMgmt.role.remarkPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ t('common.confirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { roleApi } from '@/api/system/role'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  role: {
    type: Object,
    default: null
  },
  mode: {
    type: String,
    default: 'add'
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const submitLoading = ref(false)

const formData = reactive({
  id: null,
  roleName: '',
  roleKey: '',
  roleSort: 1,
  status: 1,
  remark: ''
})

const formRules = computed(() => ({
  roleName: [
    { required: true, message: t('systemMgmt.role.roleNameRequired'), trigger: 'blur' },
    { min: 2, max: 50, message: t('systemMgmt.role.roleNameLength'), trigger: 'blur' }
  ],
  roleKey: [
    { required: true, message: t('systemMgmt.role.roleKeyRequired'), trigger: 'blur' },
    { min: 2, max: 50, message: t('systemMgmt.role.roleKeyLength'), trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: t('systemMgmt.role.roleKeyPattern'), trigger: 'blur' },
    {
      validator: async (rule, value, callback) => {
        if (value && props.mode === 'add') {
          try {
            const response = await roleApi.checkRoleNameUnique(value, props.role?.id)
            if (response.code === 200 && !response.data) {
              callback(new Error(t('systemMgmt.role.roleKeyExists')))
            } else {
              callback()
            }
          } catch (error) {
            callback(new Error(t('systemMgmt.role.roleKeyCheckFailed')))
          }
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  roleSort: [
    { required: true, message: t('systemMgmt.role.roleSortRequired'), trigger: 'blur' },
    { type: 'number', min: 0, max: 999, message: t('systemMgmt.role.roleSortRange'), trigger: 'blur' }
  ]
}))

const formMode = computed(() => props.mode)

const resetForm = () => {
  Object.assign(formData, {
    id: null,
    roleName: '',
    roleKey: '',
    roleSort: 1,
    status: 1,
    remark: ''
  })
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

watch(
  () => props.role,
  (role) => {
    if (role) {
      Object.assign(formData, role)
    } else {
      resetForm()
    }
  },
  { immediate: true, deep: true }
)

watch(
  () => props.modelValue,
  (visible) => {
    if (visible && props.mode === 'add') {
      resetForm()
    }
  }
)

const handleClose = () => {
  emit('update:modelValue', false)
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitLoading.value = true

    const response = props.mode === 'add'
      ? await roleApi.createRole(formData)
      : await roleApi.updateRole(formData)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? t('systemMgmt.role.roleCreateSuccess') : t('systemMgmt.role.roleUpdateSuccess'))
      emit('success')
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Failed to submit role form:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.role-form {
  .el-form-item {
    margin-bottom: 22px;
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
