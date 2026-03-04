<template>
  <el-dialog
    :title="t('systemMgmt.user.importTitle')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="import-content">
      <div class="import-tips">
        <el-alert
          :title="t('systemMgmt.user.importDesc')"
          type="info"
          :closable="false"
          show-icon
        >
          <template #default>
            <ul class="tips-list">
              <li>{{ t('systemMgmt.user.importFileTip') }}</li>
              <li>{{ t('systemMgmt.user.importSizeTip') }}</li>
            </ul>
          </template>
        </el-alert>
      </div>

      <div class="template-section">
        <el-button
          type="primary"
          link
          @click="downloadTemplate"
          :loading="templateLoading"
        >
          <el-icon><Download /></el-icon>
          {{ t('systemMgmt.user.downloadTemplate') }}
        </el-button>
      </div>

      <div class="upload-section">
        <el-upload
          ref="uploadRef"
          class="upload-demo"
          drag
          :action="uploadUrl"
          :headers="uploadHeaders"
          :data="uploadData"
          :before-upload="beforeUpload"
          :on-success="handleUploadSuccess"
          :on-error="handleUploadError"
          :on-progress="handleUploadProgress"
          :file-list="fileList"
          :limit="1"
          :auto-upload="false"
          accept=".xlsx,.xls"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">
            {{ t('systemMgmt.user.importFileTip') }}
          </div>
        </el-upload>
      </div>

      <div v-if="uploading" class="upload-progress">
        <el-progress
          :percentage="uploadPercent"
          :status="uploadStatus"
        />
      </div>

      <div v-if="previewData.length > 0" class="preview-section">
        <h4>{{ t('systemMgmt.user.dataPreview') }}</h4>
        <el-table
          :data="previewData.slice(0, 5)"
          border
          size="small"
          max-height="300px"
        >
          <el-table-column prop="username" :label="t('systemMgmt.user.fieldUsername')" width="100" />
          <el-table-column prop="realname" :label="t('systemMgmt.user.fieldRealname')" width="100" />
          <el-table-column prop="email" :label="t('systemMgmt.user.fieldEmail')" width="150" />
          <el-table-column prop="phone" :label="t('systemMgmt.user.fieldPhone')" width="120" />
          <el-table-column prop="deptName" :label="t('systemMgmt.user.fieldDept')" width="100" />
          <el-table-column prop="status" :label="t('systemMgmt.user.fieldStatus')" width="80">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                {{ row.status === 1 ? t('systemMgmt.common.statusNormal') : t('systemMgmt.common.statusStopped') }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-if="importResult" class="result-section">
        <h4>{{ t('systemMgmt.user.importResult') }}</h4>
        <el-result
          :icon="importResult.success ? 'success' : 'error'"
          :title="importResult.title"
          :sub-title="importResult.message"
        >
          <template #extra>
            <div class="result-stats">
              <el-descriptions :column="3" border size="small">
                <el-descriptions-item :label="t('systemMgmt.user.totalCount')">
                  {{ importResult.total }}
                </el-descriptions-item>
                <el-descriptions-item :label="t('systemMgmt.user.successCount')">
                  <el-text type="success">{{ importResult.success }}</el-text>
                </el-descriptions-item>
                <el-descriptions-item :label="t('systemMgmt.user.failCount')">
                  <el-text type="danger">{{ importResult.failed }}</el-text>
                </el-descriptions-item>
              </el-descriptions>
            </div>
          </template>
        </el-result>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button
          type="primary"
          @click="handleImport"
          :loading="importing"
          :disabled="fileList.length === 0"
        >
          {{ t('systemMgmt.user.startImport') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { Download, UploadFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/system/user'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const userStore = useUserStore()

const uploadRef = ref()
const fileList = ref([])
const templateLoading = ref(false)
const uploading = ref(false)
const importing = ref(false)
const uploadPercent = ref(0)
const uploadStatus = ref('')
const uploadMessage = ref('')
const previewData = ref([])
const importResult = ref(null)

const uploadUrl = computed(() => '/api/user/import')
const uploadHeaders = computed(() => ({
  'Authorization': `Bearer ${userStore.token}`
}))
const uploadData = ref({})

const beforeUpload = (file) => {
  const isExcel = file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' ||
                  file.type === 'application/vnd.ms-excel'

  if (!isExcel) {
    ElMessage.error(t('systemMgmt.user.importFileTip'))
    return false
  }

  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error(t('systemMgmt.user.importSizeTip'))
    return false
  }

  return true
}

const handleUploadProgress = (event) => {
  uploadPercent.value = Math.round(event.percent)
}

const handleUploadSuccess = (response) => {
  uploading.value = false
  uploadPercent.value = 100
  uploadStatus.value = 'success'

  if (response.code === 200) {
    previewData.value = response.data.preview || []
  } else {
    uploadStatus.value = 'exception'
    ElMessage.error(response.message || t('common.operationFailed'))
  }
}

const handleUploadError = (error) => {
  uploading.value = false
  uploadStatus.value = 'exception'
  ElMessage.error(t('common.operationFailed'))
  console.error('Upload error:', error)
}

const downloadTemplate = async () => {
  templateLoading.value = true
  try {
    const response = await userApi.downloadTemplate()

    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `user_import_template_${new Date().getTime()}.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success(t('common.operationSuccess'))
  } catch (error) {
    console.error('Download template failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    templateLoading.value = false
  }
}

const handleImport = () => {
  if (fileList.value.length === 0) {
    return
  }

  uploading.value = true
  uploadPercent.value = 0
  uploadStatus.value = ''
  importResult.value = null

  uploadRef.value.submit()
}

watch(
  () => uploadPercent.value,
  (newVal) => {
    if (newVal === 100 && uploadStatus.value === 'success' && previewData.value.length > 0) {
      setTimeout(() => {
        confirmImport()
      }, 1000)
    }
  }
)

const confirmImport = async () => {
  importing.value = true
  try {
    const response = await userApi.confirmImport({
      data: previewData.value
    })

    if (response.code === 200) {
      importResult.value = {
        success: true,
        title: t('common.operationSuccess'),
        message: '',
        ...response.data
      }

      setTimeout(() => {
        emit('success')
        handleClose()
      }, 2000)
    } else {
      importResult.value = {
        success: false,
        title: t('common.operationFailed'),
        message: response.message || '',
        total: response.data?.total || 0,
        success: response.data?.success || 0,
        failed: response.data?.failed || 0,
        errors: response.data?.errors || []
      }
    }
  } catch (error) {
    console.error('Import failed:', error)
    importResult.value = {
      success: false,
      title: t('common.operationFailed'),
      message: '',
      total: 0,
      success: 0,
      failed: 0,
      errors: []
    }
  } finally {
    importing.value = false
  }
}

const handleClose = () => {
  fileList.value = []
  previewData.value = []
  importResult.value = null
  uploadPercent.value = 0
  uploadStatus.value = ''
  uploadMessage.value = ''
  uploading.value = false
  importing.value = false

  if (uploadRef.value) {
    uploadRef.value.clearFiles()
  }

  emit('update:modelValue', false)
}
</script>

<style lang="scss" scoped>
.import-content {
  .import-tips {
    margin-bottom: 20px;

    .tips-list {
      margin: 0;
      padding-left: 20px;

      li {
        margin-bottom: 4px;
        line-height: 1.5;
      }
    }
  }

  .template-section {
    margin-bottom: 20px;
    padding: 16px;
    background: var(--bg-section);
    border-radius: 6px;
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .upload-section {
    margin-bottom: 20px;

    :deep(.el-upload-dragger) {
      width: 100%;
    }
  }

  .upload-progress {
    margin-bottom: 20px;
    padding: 16px;
    background: var(--bg-section);
    border-radius: 6px;
    text-align: center;
  }

  .preview-section {
    margin-bottom: 20px;

    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      font-weight: 500;
      color: var(--text-primary);
    }
  }

  .result-section {
    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      font-weight: 500;
      color: var(--text-primary);
    }

    .result-stats {
      margin-bottom: 16px;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

:deep(.el-upload) {
  width: 100%;
}

:deep(.el-upload-dragger) {
  width: 100%;
  height: 160px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  border: 2px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  transition: border-color 0.3s;

  &:hover {
    border-color: var(--primary);
  }
}

:deep(.el-icon--upload) {
  font-size: 48px;
  color: var(--text-placeholder);
  margin-bottom: 16px;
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
