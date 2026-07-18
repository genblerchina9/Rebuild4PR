<template>
  <el-dialog
    :title="title"
    :model-value="visible"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="import-content">
      <div class="import-tips">
        <el-alert
          title="导入说明"
          type="info"
          :closable="false"
          show-icon
        >
          <template #default>
            <ul class="tips-list">
              <li>仅支持 .xlsx 格式文件，文件大小不超过 10MB</li>
              <li>请先下载模板，按模板格式填写数据后上传</li>
              <li>带 <span style="color: #f56c6c;">*</span> 的字段为必填项</li>
            </ul>
          </template>
        </el-alert>
      </div>

      <!-- 额外必填字段（由父组件通过 slot 传入） -->
      <div v-if="$slots['extra-fields']" class="extra-fields-section">
        <slot name="extra-fields"></slot>
      </div>

      <div class="template-section">
        <el-button
          type="primary"
          link
          @click="downloadTemplate"
          :loading="templateLoading"
        >
          <Download :size="14" /> 下载导入模板
        </el-button>
      </div>

      <div class="upload-section">
        <el-upload
          ref="uploadRef"
          drag
          :action="uploadUrl"
          :headers="uploadHeaders"
          :data="extraData"
          :before-upload="beforeUpload"
          :on-success="handleUploadSuccess"
          :on-error="handleUploadError"
          :file-list="fileList"
          :limit="1"
          :auto-upload="false"
          accept=".xlsx"
        >
          <Upload :size="32" style="color: var(--text-placeholder); margin-bottom: 8px;" />
          <div class="el-upload__text">
            将文件拖到此处，或 <em>点击选择文件</em>
          </div>
        </el-upload>
      </div>

      <div v-if="importResult" class="result-section">
        <el-result
          :icon="importResult.success ? 'success' : 'error'"
          :title="importResult.success ? '导入完成' : '导入失败'"
          :sub-title="importResult.message"
        >
          <template #extra>
            <div class="result-stats">
              <el-descriptions :column="3" border size="small">
                <el-descriptions-item label="总数">
                  {{ importResult.total || 0 }}
                </el-descriptions-item>
                <el-descriptions-item label="成功">
                  <el-text type="success">{{ importResult.successCount || 0 }}</el-text>
                </el-descriptions-item>
                <el-descriptions-item label="失败">
                  <el-text type="danger">{{ importResult.failCount || 0 }}</el-text>
                </el-descriptions-item>
              </el-descriptions>
            </div>
            <div v-if="importResult.errors && importResult.errors.length" class="error-list">
              <el-collapse>
                <el-collapse-item title="错误明细">
                  <el-table :data="importResult.errors" border size="small" max-height="200">
                    <el-table-column prop="row" label="行号" width="60" align="center" />
                    <el-table-column prop="message" label="错误信息" min-width="200" show-overflow-tooltip />
                  </el-table>
                </el-collapse-item>
              </el-collapse>
            </div>
          </template>
        </el-result>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button
          type="primary"
          @click="handleImport"
          :loading="importing"
          :disabled="fileList.length === 0"
        >
          开始导入
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, Upload } from 'lucide-vue-next'
import { getToken } from '@/utils/auth'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  title: {
    type: String,
    default: '批量导入'
  },
  uploadUrl: {
    type: String,
    required: true
  },
  templateUrl: {
    type: String,
    required: true
  },
  extraData: {
    type: Object,
    default: () => ({})
  },
  /** 上传前的校验回调，返回 extraData 对象；抛出 Error 阻止上传 */
  beforeImport: {
    type: Function,
    default: null
  }
})

const emit = defineEmits(['update:visible', 'success'])

const uploadRef = ref()
const fileList = ref([])
const importing = ref(false)
const templateLoading = ref(false)
const importResult = ref(null)
const resolvedExtraData = ref({})

const uploadHeaders = computed(() => ({
  'Authorization': 'Bearer ' + getToken()
}))

const beforeUpload = (file) => {
  const isExcel = file.name.endsWith('.xlsx')
  if (!isExcel) {
    ElMessage.error('仅支持 .xlsx 格式文件')
    return false
  }
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('文件大小不能超过 10MB')
    return false
  }
  return true
}

const handleUploadSuccess = (response) => {
  importing.value = false
  if (response.code === 200) {
    importResult.value = {
      success: true,
      message: response.message || '导入成功',
      total: response.data?.total || 0,
      successCount: response.data?.successCount || 0,
      failCount: response.data?.failCount || 0,
      errors: response.data?.errors || []
    }
    emit('success')
  } else {
    importResult.value = {
      success: false,
      message: response.message || '导入失败',
      total: response.data?.total || 0,
      successCount: response.data?.successCount || 0,
      failCount: response.data?.failCount || 0,
      errors: response.data?.errors || []
    }
  }
}

const handleUploadError = () => {
  importing.value = false
  importResult.value = {
    success: false,
    message: '上传失败，请检查网络或文件格式',
    total: 0,
    successCount: 0,
    failCount: 0,
    errors: []
  }
}

const downloadTemplate = async () => {
  templateLoading.value = true
  try {
    const resp = await fetch(props.templateUrl, {
      headers: { 'Authorization': 'Bearer ' + getToken() }
    })
    if (!resp.ok) throw new Error('下载失败')
    const blob = await resp.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'import_template.xlsx'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('模板下载成功')
  } catch (e) {
    console.error('Download template failed:', e)
    ElMessage.error('模板下载失败')
  } finally {
    templateLoading.value = false
  }
}

const handleImport = () => {
  if (fileList.value.length === 0) return

  try {
    if (props.beforeImport) {
      resolvedExtraData.value = props.beforeImport()
    } else {
      resolvedExtraData.value = props.extraData
    }
  } catch (e) {
    ElMessage.warning(e.message || '请完善必填信息')
    return
  }

  importing.value = true
  importResult.value = null

  const uploadComponent = uploadRef.value
  if (uploadComponent && uploadComponent.$props) {
    uploadComponent.$props.data = resolvedExtraData.value
  }

  uploadRef.value.submit()
}

const handleClose = () => {
  fileList.value = []
  importResult.value = null
  importing.value = false
  if (uploadRef.value) {
    uploadRef.value.clearFiles()
  }
  emit('update:visible', false)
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

  .extra-fields-section {
    margin-bottom: 16px;
    padding: 16px;
    background: var(--bg-section);
    border-radius: 6px;
  }

  .template-section {
    margin-bottom: 20px;
    padding: 12px 16px;
    background: var(--bg-section);
    border-radius: 6px;
  }

  .upload-section {
    margin-bottom: 20px;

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
  }

  .result-section {
    .result-stats {
      margin-bottom: 16px;
    }

    .error-list {
      margin-top: 12px;
      text-align: left;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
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
