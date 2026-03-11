<template>
  <el-dialog
    :title="t('systemMgmt.user.exportTitle')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="500px"
    :close-on-click-modal="false"
  >
    <div class="export-content">
      <div class="export-tips">
        <el-alert
          :title="t('systemMgmt.user.exportDesc')"
          type="info"
          :closable="false"
          show-icon
        />
      </div>

      <div class="export-options">
        <h4>{{ t('systemMgmt.user.exportOptions') }}</h4>
        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
          <el-form-item :label="t('systemMgmt.user.exportRange')" prop="range">
            <el-radio-group v-model="formData.range">
              <el-radio value="current">{{ t('systemMgmt.user.currentQueryResult') }}</el-radio>
              <el-radio value="all">{{ t('systemMgmt.user.allUserData') }}</el-radio>
            </el-radio-group>
            <div class="form-tip" v-if="formData.range === 'current'">
              {{ t('systemMgmt.user.currentQueryResult') }}: {{ currentCount }}
            </div>
            <div class="form-tip" v-else>
              {{ t('systemMgmt.user.allUserData') }}: {{ totalCount }}
            </div>
          </el-form-item>

          <el-form-item :label="t('systemMgmt.user.exportFields')" prop="fields">
            <el-checkbox-group v-model="formData.fields">
              <el-row :gutter="20">
                <el-col :span="12" v-for="field in fieldOptions" :key="field.value">
                  <el-checkbox :label="field.value">{{ field.label }}</el-checkbox>
                </el-col>
              </el-row>
            </el-checkbox-group>
            <div class="form-tip">
              <el-button type="primary" link size="small" @click="selectAllFields">
                {{ t('systemMgmt.user.selectAll') }}
              </el-button>
              <el-button type="primary" link size="small" @click="clearAllFields">
                {{ t('systemMgmt.user.clearAll') }}
              </el-button>
              <el-button type="primary" link size="small" @click="selectDefaultFields">
                {{ t('systemMgmt.user.defaultFields') }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item :label="t('systemMgmt.user.fileName')" prop="filename">
            <el-input
              v-model="formData.filename"
              :placeholder="t('common.inputPlaceholder')"
              maxlength="50"
              show-word-limit
            >
              <template #suffix>
                <el-text type="info" size="small">.xlsx</el-text>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item :label="t('systemMgmt.user.includePassword')" prop="includePassword">
            <el-switch
              v-model="formData.includePassword"
              :active-text="t('systemMgmt.user.include')"
              :inactive-text="t('systemMgmt.user.exclude')"
            />
            <div class="form-tip warning">
              <el-icon><Warning /></el-icon>
              {{ t('systemMgmt.user.securityWarning') }}
            </div>
          </el-form-item>
        </el-form>
      </div>

      <div v-if="exporting" class="export-progress">
        <h4>{{ t('systemMgmt.user.exportProgress') }}</h4>
        <el-progress
          :percentage="exportPercent"
          :status="exportStatus"
        />
      </div>

      <div v-if="exportResult" class="export-result">
        <el-result
          icon="success"
          :title="t('systemMgmt.user.exportSuccess')"
          :sub-title="exportResult.message"
        >
          <template #extra>
            <div class="result-info">
              <el-descriptions :column="2" border size="small">
                <el-descriptions-item :label="t('systemMgmt.user.fileName')">
                  {{ exportResult.filename }}
                </el-descriptions-item>
              </el-descriptions>

              <div class="download-section">
                <el-button
                  type="primary"
                  @click="downloadFile"
                  :loading="downloadLoading"
                >
                  <el-icon><Download /></el-icon>
                  {{ t('systemMgmt.user.downloadFile') }}
                </el-button>
                <el-button @click="handleClose">{{ t('common.close') }}</el-button>
              </div>
            </div>
          </template>
        </el-result>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer" v-if="!exportResult">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button
          type="primary"
          @click="handleExport"
          :loading="exporting"
        >
          {{ t('common.export') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { Download, Warning } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/system/user'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  searchParams: {
    type: Object,
    default: () => ({})
  },
  currentCount: {
    type: Number,
    default: 0
  },
  totalCount: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['update:modelValue'])

const userStore = useUserStore()

const formData = reactive({
  range: 'current',
  fields: [],
  filename: '',
  includePassword: false
})

const formRules = computed(() => ({
  fields: [
    { required: true, message: t('systemMgmt.user.exportFields'), trigger: 'change' }
  ],
  filename: [
    { required: true, message: t('systemMgmt.user.fileName'), trigger: 'blur' }
  ]
}))

const fieldOptions = computed(() => [
  { label: t('systemMgmt.user.fieldUsername'), value: 'username' },
  { label: t('systemMgmt.user.fieldRealname'), value: 'realname' },
  { label: t('systemMgmt.user.fieldEmail'), value: 'email' },
  { label: t('systemMgmt.user.fieldPhone'), value: 'phone' },
  { label: t('systemMgmt.user.fieldDept'), value: 'deptName' },
  { label: t('systemMgmt.user.fieldRole'), value: 'roleNames' },
  { label: t('systemMgmt.user.fieldStatus'), value: 'status' },
  { label: t('systemMgmt.user.fieldCreateTime'), value: 'createTime' },
  { label: t('systemMgmt.user.fieldLastLogin'), value: 'lastLoginTime' },
  { label: t('systemMgmt.user.fieldRemark'), value: 'remark' }
])

const formRef = ref()
const exporting = ref(false)
const downloadLoading = ref(false)
const exportPercent = ref(0)
const exportStatus = ref('')
const exportMessage = ref('')
const exportResult = ref(null)

const selectAllFields = () => {
  formData.fields = fieldOptions.value.map(field => field.value)
}

const clearAllFields = () => {
  formData.fields = []
}

const selectDefaultFields = () => {
  formData.fields = ['username', 'realname', 'email', 'phone', 'deptName', 'status', 'createTime']
}

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      formData.range = 'current'
      formData.includePassword = false
      selectDefaultFields()

      const now = new Date()
      const dateStr = now.toISOString().slice(0, 10).replace(/-/g, '')
      const timeStr = now.toTimeString().slice(0, 5).replace(/:/g, '')
      formData.filename = `user_data_${dateStr}_${timeStr}`

      exportResult.value = null
      exportPercent.value = 0
      exportStatus.value = ''
      exportMessage.value = ''
    }
  }
)

const handleExport = async () => {
  try {
    await formRef.value.validate()

    exporting.value = true
    exportPercent.value = 0
    exportStatus.value = ''

    const exportParams = {
      range: formData.range,
      fields: formData.fields,
      filename: formData.filename,
      includePassword: formData.includePassword,
      ...(formData.range === 'current' && { searchParams: props.searchParams })
    }

    const progressInterval = setInterval(() => {
      if (exportPercent.value < 90) {
        exportPercent.value += Math.random() * 10
      }
    }, 500)

    try {
      const response = await userApi.exportUsers(exportParams)

      clearInterval(progressInterval)
      exportPercent.value = 100
      exportStatus.value = 'success'

      if (response.code === 200) {
        exportResult.value = {
          filename: formData.filename + '.xlsx',
          count: response.data.count || 0,
          size: response.data.size || 0,
          exportTime: new Date().toLocaleString(),
          message: t('systemMgmt.user.exportSuccess'),
          downloadUrl: response.data.downloadUrl
        }

        setTimeout(() => {
          downloadFile()
        }, 1000)
      } else {
        exportStatus.value = 'exception'
        ElMessage.error(response.message || t('systemMgmt.user.exportFailed'))
      }
    } catch (error) {
      clearInterval(progressInterval)
      exportStatus.value = 'exception'
      console.error('Export failed:', error)
      ElMessage.error(t('systemMgmt.user.exportFailed'))
    }
  } catch (error) {
    console.error('Form validation failed:', error)
  } finally {
    exporting.value = false
  }
}

const downloadFile = async () => {
  if (!exportResult.value?.downloadUrl) return

  downloadLoading.value = true
  try {
    const response = await userApi.downloadExportedFile(exportResult.value.downloadUrl)

    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = exportResult.value.filename
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success(t('common.operationSuccess'))
  } catch (error) {
    console.error('Download failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    downloadLoading.value = false
  }
}

const formatFileSize = (bytes) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const handleClose = () => {
  formRef.value?.clearValidate()
  Object.assign(formData, {
    range: 'current',
    fields: [],
    filename: '',
    includePassword: false
  })

  exportResult.value = null
  exportPercent.value = 0
  exportStatus.value = ''
  exportMessage.value = ''
  exporting.value = false
  downloadLoading.value = false

  emit('update:model-value', false)
}
</script>

<style lang="scss" scoped>
.export-content {
  .export-tips {
    margin-bottom: 20px;
  }

  .export-options {
    margin-bottom: 20px;

    h4 {
      margin: 0 0 16px 0;
      font-size: 14px;
      font-weight: 500;
      color: var(--text-primary);
    }

    .form-tip {
      font-size: 12px;
      color: var(--text-secondary);
      margin-top: 6px;
      line-height: 1.4;

      &.warning {
        display: flex;
        align-items: center;
        gap: 4px;
        color: #e6a23c;
      }
    }

    :deep(.el-checkbox-group) {
      .el-checkbox {
        margin-right: 0;
        margin-bottom: 8px;
        width: 100%;
      }
    }
  }

  .export-progress {
    margin-bottom: 20px;
    padding: 16px;
    background: var(--bg-section);
    border-radius: 6px;
    text-align: center;

    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      font-weight: 500;
      color: var(--text-primary);
    }
  }

  .export-result {
    .result-info {
      .download-section {
        margin-top: 16px;
        text-align: center;

        .el-button {
          margin: 0 8px;
        }
      }
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

:deep(.el-form-item) {
  margin-bottom: 20px;

  .el-form-item__label {
    font-weight: 500;
  }
}

:deep(.el-result) {
  padding: 0;

  .el-result__icon {
    font-size: 48px;
  }

  .el-result__title {
    margin-top: 16px;
    font-size: 16px;
  }

  .el-result__subtitle {
    margin-top: 8px;
    font-size: 14px;
  }
}
</style>
