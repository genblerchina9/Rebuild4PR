<template>
  <el-dialog
    v-model="visible"
    :title="mode === 'add' ? t('systemMgmt.notificationTemplate.addTemplate') : t('systemMgmt.notificationTemplate.editTemplate')"
    width="700px"
    :close-on-click-modal="false"
    append-to-body
    class="template-form-dialog"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      :disabled="loading"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.notificationTemplate.templateKey')" prop="templateKey">
            <el-input
              v-model="formData.templateKey"
              :placeholder="t('systemMgmt.notificationTemplate.templateKeyPlaceholder')"
              :disabled="mode === 'edit' && formData.isSystem"
              maxlength="100"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.notificationTemplate.templateName')" prop="templateName">
            <el-input
              v-model="formData.templateName"
              :placeholder="t('systemMgmt.notificationTemplate.templateNamePlaceholder')"
              maxlength="100"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.notificationTemplate.type')" prop="type">
            <el-select v-model="formData.type" style="width: 100%" :teleported="false">
              <el-option :label="t('systemMgmt.notificationTemplate.typeBusiness')" value="BUSINESS" />
              <el-option :label="t('systemMgmt.notificationTemplate.typeApproval')" value="APPROVAL" />
              <el-option :label="t('systemMgmt.notificationTemplate.typeSystem')" value="SYSTEM" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.notificationTemplate.bizType')" prop="bizType">
            <el-select v-model="formData.bizType" style="width: 100%" :teleported="false">
              <el-option :label="t('systemMgmt.notificationTemplate.bizTypeContract')" value="CONTRACT" />
              <el-option :label="t('systemMgmt.notificationTemplate.bizTypeBilling')" value="BILLING" />
              <el-option :label="t('systemMgmt.notificationTemplate.bizTypeRenovation')" value="RENOVATION" />
              <el-option :label="t('systemMgmt.notificationTemplate.bizTypeIntention')" value="INTENTION" />
              <el-option :label="t('systemMgmt.notificationTemplate.bizTypeWorkOrder')" value="WORK_ORDER" />
              <el-option :label="t('systemMgmt.notificationTemplate.bizTypeTask')" value="TASK" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('systemMgmt.notificationTemplate.titlePattern')" prop="titlePattern">
        <el-input
          v-model="formData.titlePattern"
          :placeholder="t('systemMgmt.notificationTemplate.titlePatternPlaceholder')"
          maxlength="200"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.notificationTemplate.contentPattern')" prop="contentPattern">
        <el-input
          v-model="formData.contentPattern"
          type="textarea"
          :rows="3"
          :placeholder="t('systemMgmt.notificationTemplate.contentPatternPlaceholder')"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.notificationTemplate.linkPattern')" prop="linkPattern">
        <el-input
          v-model="formData.linkPattern"
          :placeholder="t('systemMgmt.notificationTemplate.linkPatternPlaceholder')"
          maxlength="200"
        />
      </el-form-item>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.notificationTemplate.recipientRoles')" prop="recipientRoles">
            <el-input
              v-model="formData.recipientRoles"
              :placeholder="t('systemMgmt.notificationTemplate.recipientRolesPlaceholder')"
              maxlength="500"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.notificationTemplate.channels')" prop="channels">
            <el-select v-model="formData.channels" style="width: 100%" :teleported="false">
              <el-option :label="t('systemMgmt.notificationTemplate.channelInApp')" value="IN_APP" />
              <el-option :label="t('systemMgmt.notificationTemplate.channelInAppMini')" value="IN_APP,MINI_APP" />
              <el-option :label="t('systemMgmt.notificationTemplate.channelMiniApp')" value="MINI_APP" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('systemMgmt.notificationTemplate.priority')" prop="priority">
            <el-select v-model="formData.priority" style="width: 100%" :teleported="false">
              <el-option :label="t('systemMgmt.notificationTemplate.priorityHigh')" value="HIGH" />
              <el-option :label="t('systemMgmt.notificationTemplate.priorityNormal')" value="NORMAL" />
              <el-option :label="t('systemMgmt.notificationTemplate.priorityLow')" value="LOW" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('systemMgmt.notificationTemplate.notifyCreator')" prop="notifyCreator">
            <el-switch v-model="formData.notifyCreator" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('common.status')" prop="status">
            <el-switch v-model="formData.status" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('systemMgmt.notificationTemplate.description')" prop="description">
        <el-input
          v-model="formData.description"
          type="textarea"
          :rows="2"
          :placeholder="t('systemMgmt.notificationTemplate.descriptionPlaceholder')"
          maxlength="500"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.notificationTemplate.sortOrder')" prop="sortOrder">
        <el-input-number v-model="formData.sortOrder" :min="0" :max="999" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleCancel">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { notificationTemplateApi } from '@/api/system/notificationTemplate'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  template: {
    type: Object,
    default: () => ({})
  },
  mode: {
    type: String,
    default: 'add',
    validator: (val) => ['add', 'edit'].includes(val)
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const { t } = useI18n()

// 响应式数据
const formRef = ref(null)
const loading = ref(false)
const formData = ref(getDefaultFormData())

// 计算属性
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

// 表单校验规则
const formRules = {
  templateKey: [
    { required: true, message: t('systemMgmt.notificationTemplate.templateKeyRequired'), trigger: 'blur' },
    { max: 100, message: t('systemMgmt.notificationTemplate.templateKeyMaxLength'), trigger: 'blur' }
  ],
  templateName: [
    { required: true, message: t('systemMgmt.notificationTemplate.templateNameRequired'), trigger: 'blur' },
    { max: 100, message: t('systemMgmt.notificationTemplate.templateNameMaxLength'), trigger: 'blur' }
  ],
  type: [
    { required: true, message: t('systemMgmt.notificationTemplate.typeRequired'), trigger: 'change' }
  ],
  titlePattern: [
    { required: true, message: t('systemMgmt.notificationTemplate.titlePatternRequired'), trigger: 'blur' },
    { max: 200, message: t('systemMgmt.notificationTemplate.titlePatternMaxLength'), trigger: 'blur' }
  ],
  contentPattern: [
    { required: true, message: t('systemMgmt.notificationTemplate.contentPatternRequired'), trigger: 'blur' },
    { max: 500, message: t('systemMgmt.notificationTemplate.contentPatternMaxLength'), trigger: 'blur' }
  ],
  priority: [
    { required: true, message: t('systemMgmt.notificationTemplate.priorityRequired'), trigger: 'change' }
  ],
  bizType: [
    { required: true, message: t('systemMgmt.notificationTemplate.bizTypeRequired'), trigger: 'change' }
  ]
}

// 监听模板变化
watch(() => props.template, (val) => {
  if (val && Object.keys(val).length > 0) {
    formData.value = { ...val }
  } else {
    formData.value = getDefaultFormData()
  }
}, { immediate: true })

// 默认表单数据
function getDefaultFormData() {
  return {
    id: null,
    templateKey: '',
    templateName: '',
    type: 'BUSINESS',
    titlePattern: '',
    contentPattern: '',
    linkPattern: '',
    recipientRoles: '',
    notifyCreator: false,
    priority: 'NORMAL',
    bizType: 'CONTRACT',
    channels: 'IN_APP',
    description: '',
    status: 1,
    sortOrder: 0
  }
}

// 取消
const handleCancel = () => {
  visible.value = false
}

// 提交
const handleSubmit = async () => {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    let response
    if (props.mode === 'add') {
      response = await notificationTemplateApi.create(formData.value)
    } else {
      response = await notificationTemplateApi.update(formData.value.id, formData.value)
    }

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? t('common.addSuccess') : t('common.editSuccess'))
      emit('success')
      visible.value = false
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Submit notification template failed:', error)
    ElMessage.error(error.message || t('common.operationFailed'))
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss">
.template-form-dialog {
  .el-dialog__body {
    max-height: 60vh;
    overflow-y: auto;
  }
}
</style>
