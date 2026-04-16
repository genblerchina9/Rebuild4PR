<template>
  <el-dialog
    :title="formMode === 'add' ? t('systemMgmt.user.addUser') : t('systemMgmt.user.editUser')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
      class="user-form"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.user.username')" prop="username">
            <el-input
              v-model="formData.username"
              :placeholder="t('systemMgmt.user.usernamePlaceholderInput')"
              :disabled="formMode === 'edit'"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.user.realname')" prop="realname">
            <el-input v-model="formData.realname" :placeholder="t('systemMgmt.user.realnamePlaceholderInput')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.user.userCode')" prop="userCode">
            <el-input
              v-model="formData.userCode"
              :placeholder="formMode === 'add' ? '留空自动生成' : ''"
              :disabled="formMode === 'edit'"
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

      <el-row :gutter="20" v-if="formMode === 'add'">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.user.password')" prop="password">
            <el-input
              v-model="formData.password"
              type="password"
              :placeholder="t('systemMgmt.user.passwordPlaceholder')"
              show-password
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.user.confirmPassword')" prop="confirmPassword">
            <el-input
              v-model="formData.confirmPassword"
              type="password"
              :placeholder="t('systemMgmt.user.confirmPasswordPlaceholder')"
              show-password
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('common.email')" prop="email">
            <el-input v-model="formData.email" :placeholder="t('systemMgmt.user.emailPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.phone')" prop="phone">
            <el-input v-model="formData.phone" :placeholder="t('systemMgmt.user.phonePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.user.dept')" prop="deptId">
            <el-tree-select
              v-model="formData.deptId"
              :data="deptOptions"
              :placeholder="t('systemMgmt.user.deptPlaceholder')"
              clearable
              check-strictly
              :render-after-expand="false"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.user.gender')" prop="gender">
            <el-radio-group v-model="formData.gender">
              <el-radio :value="1">{{ t('systemMgmt.user.male') }}</el-radio>
              <el-radio :value="2">{{ t('systemMgmt.user.female') }}</el-radio>
              <el-radio :value="0">{{ t('common.unknown') }}</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('common.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('systemMgmt.user.remarkPlaceholder')"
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
import { userApi } from '@/api/system/user'
import { deptApi } from '@/api/system/dept'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  user: {
    type: Object,
    default: null
  },
  mode: {
    type: String,
    default: 'add'
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const formMode = computed(() => props.mode)
const formRef = ref()
const submitLoading = ref(false)
const deptOptions = ref([])

const formData = reactive({
  id: null,
  username: '',
  userCode: '',
  password: '',
  confirmPassword: '',
  realname: '',
  email: '',
  phone: '',
  deptId: null,
  gender: 0,
  status: 1,
  remark: ''
})

const formRules = computed(() => ({
  username: [
    { required: true, message: t('systemMgmt.user.usernameRequired'), trigger: 'blur' },
    { min: 2, max: 20, message: t('systemMgmt.user.usernameLength'), trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: t('systemMgmt.user.usernamePattern'), trigger: 'blur' }
  ],
  password: [
    {
      validator: (rule, value, callback) => {
        if (props.mode === 'add') {
          if (!value) {
            callback(new Error(t('systemMgmt.user.passwordRequired')))
          } else if (value.length < 8 || value.length > 32) {
            callback(new Error(t('systemMgmt.user.passwordLength')))
          } else {
            callback()
          }
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    {
      validator: (rule, value, callback) => {
        if (props.mode === 'add') {
          if (!value) {
            callback(new Error(t('systemMgmt.user.confirmPasswordRequired')))
          } else if (value !== formData.password) {
            callback(new Error(t('systemMgmt.user.passwordMismatch')))
          } else {
            callback()
          }
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  realname: [
    { required: true, message: t('systemMgmt.user.realnameRequired'), trigger: 'blur' },
    { min: 2, max: 20, message: t('systemMgmt.user.realnameLength'), trigger: 'blur' }
  ],
  email: [
    { required: true, message: t('systemMgmt.user.emailPlaceholder'), trigger: 'blur' },
    { type: 'email', message: t('systemMgmt.dept.emailPattern'), trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: t('systemMgmt.dept.phonePattern'), trigger: 'blur' }
  ],
  deptId: [
    { required: true, message: t('systemMgmt.user.deptRequired'), trigger: 'change' }
  ]
}))

const fetchDepts = async () => {
  try {
    const response = await deptApi.getDeptTree()
    if (response.code === 200) {
      deptOptions.value = response.data || []
    }
  } catch (error) {
    console.error('Failed to fetch dept list:', error)
  }
}

const resetForm = () => {
  Object.assign(formData, {
    id: null,
    username: '',
    userCode: '',
    password: '',
    confirmPassword: '',
    realname: '',
    email: '',
    phone: '',
    deptId: null,
    gender: 0,
    status: 1,
    remark: ''
  })
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

watch(
  () => props.user,
  (user) => {
    if (user) {
      Object.assign(formData, user)
    } else {
      resetForm()
    }
  },
  { immediate: true, deep: true }
)

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      fetchDepts()
      if (props.mode === 'add') {
        resetForm()
      }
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

    const data = { ...formData }
    if (props.mode === 'edit') {
      delete data.password
      delete data.confirmPassword
    }

    const response = props.mode === 'add'
      ? await userApi.createUser(data)
      : await userApi.updateUser(data)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? t('systemMgmt.user.addSuccess') : t('systemMgmt.user.editSuccess'))
      emit('success')
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Failed to submit user form:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.user-form {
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
