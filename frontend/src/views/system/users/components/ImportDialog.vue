<template>
  <el-dialog
    title="批量导入用户"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="import-content">
      <!-- 导入说明 -->
      <div class="import-tips">
        <el-alert
          title="导入说明"
          type="info"
          :closable="false"
          show-icon
        >
          <template #default>
            <ul class="tips-list">
              <li>仅支持.xlsx、.xls格式的Excel文件</li>
              <li>文件大小不超过10MB</li>
              <li>请按照模板格式填写数据，确保必填字段不为空</li>
              <li>用户名、手机号、邮箱必须唯一</li>
              <li>密码默认为"123456"，用户首次登录后需要修改</li>
            </ul>
          </template>
        </el-alert>
      </div>

      <!-- 模板下载 -->
      <div class="template-section">
        <el-button
          type="primary"
          link
          @click="downloadTemplate"
          :loading="templateLoading"
        >
          <el-icon><Download /></el-icon>
          下载导入模板
        </el-button>
        <el-text type="info" size="small">请先下载模板，按格式填写后上传</el-text>
      </div>

      <!-- 文件上传 -->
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
            将文件拖到此处，或<em>点击上传</em>
          </div>
          <template #tip>
            <div class="el-upload__tip">
              只能上传xlsx/xls文件，且不超过10MB
            </div>
          </template>
        </el-upload>
      </div>

      <!-- 上传进度 -->
      <div v-if="uploading" class="upload-progress">
        <el-progress
          :percentage="uploadPercent"
          :status="uploadStatus"
        />
        <el-text type="info" size="small">{{ uploadMessage }}</el-text>
      </div>

      <!-- 导入预览 -->
      <div v-if="previewData.length > 0" class="preview-section">
        <h4>数据预览</h4>
        <el-table
          :data="previewData.slice(0, 5)"
          border
          size="small"
          max-height="300px"
        >
          <el-table-column prop="username" label="用户名" width="100" />
          <el-table-column prop="realname" label="姓名" width="100" />
          <el-table-column prop="email" label="邮箱" width="150" />
          <el-table-column prop="phone" label="手机号" width="120" />
          <el-table-column prop="deptName" label="部门" width="100" />
          <el-table-column prop="status" label="状态" width="80">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                {{ row.status === 1 ? '正常' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <el-text v-if="previewData.length > 5" type="info" size="small">
          仅显示前5条数据，共{{ previewData.length }}条
        </el-text>
      </div>

      <!-- 导入结果 -->
      <div v-if="importResult" class="result-section">
        <h4>导入结果</h4>
        <el-result
          :icon="importResult.success ? 'success' : 'error'"
          :title="importResult.title"
          :sub-title="importResult.message"
        >
          <template #extra>
            <div class="result-stats">
              <el-descriptions :column="3" border size="small">
                <el-descriptions-item label="总数量">
                  {{ importResult.total }}
                </el-descriptions-item>
                <el-descriptions-item label="成功">
                  <el-text type="success">{{ importResult.success }}</el-text>
                </el-descriptions-item>
                <el-descriptions-item label="失败">
                  <el-text type="danger">{{ importResult.failed }}</el-text>
                </el-descriptions-item>
              </el-descriptions>
            </div>
            <div v-if="importResult.errors && importResult.errors.length > 0" class="error-list">
              <el-scrollbar max-height="200px">
                <div
                  v-for="(error, index) in importResult.errors"
                  :key="index"
                  class="error-item"
                >
                  <el-text type="danger" size="small">
                    第{{ error.row }}行：{{ error.message }}
                  </el-text>
                </div>
              </el-scrollbar>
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
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, UploadFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/system/user'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const userStore = useUserStore()

// 文件上传相关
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

// 上传配置
const uploadUrl = computed(() => '/api/user/import')
const uploadHeaders = computed(() => ({
  'Authorization': `Bearer ${userStore.token}`
}))
const uploadData = ref({})

// 文件上传前校验
const beforeUpload = (file) => {
  const isExcel = file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' ||
                  file.type === 'application/vnd.ms-excel'

  if (!isExcel) {
    ElMessage.error('只能上传Excel文件!')
    return false
  }

  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('文件大小不能超过10MB!')
    return false
  }

  return true
}

// 上传进度
const handleUploadProgress = (event) => {
  uploadPercent.value = Math.round(event.percent)
  uploadMessage.value = `正在上传文件... ${uploadPercent.value}%`
}

// 上传成功
const handleUploadSuccess = (response) => {
  uploading.value = false
  uploadPercent.value = 100
  uploadStatus.value = 'success'
  uploadMessage.value = '文件上传完成'

  if (response.code === 200) {
    previewData.value = response.data.preview || []
    ElMessage.success('文件解析成功，请预览数据')
  } else {
    uploadStatus.value = 'exception'
    ElMessage.error(response.message || '文件解析失败')
  }
}

// 上传失败
const handleUploadError = (error) => {
  uploading.value = false
  uploadStatus.value = 'exception'
  uploadMessage.value = '上传失败'
  ElMessage.error('文件上传失败，请重试')
  console.error('Upload error:', error)
}

// 下载模板
const downloadTemplate = async () => {
  templateLoading.value = true
  try {
    const response = await userApi.downloadTemplate()

    // 创建下载链接
    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `用户导入模板_${new Date().getTime()}.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('模板下载成功')
  } catch (error) {
    console.error('Download template failed:', error)
    ElMessage.error('模板下载失败')
  } finally {
    templateLoading.value = false
  }
}

// 开始导入
const handleImport = () => {
  if (fileList.value.length === 0) {
    ElMessage.warning('请先选择要导入的文件')
    return
  }

  uploading.value = true
  uploadPercent.value = 0
  uploadStatus.value = ''
  uploadMessage.value = '准备上传...'
  importResult.value = null

  // 开始上传
  uploadRef.value.submit()
}

// 监听导入结果
watch(
  () => uploadPercent.value,
  (newVal) => {
    if (newVal === 100 && uploadStatus.value === 'success' && previewData.value.length > 0) {
      // 显示预览后，让用户确认导入
      setTimeout(() => {
        confirmImport()
      }, 1000)
    }
  }
)

// 确认导入
const confirmImport = async () => {
  importing.value = true
  try {
    const response = await userApi.confirmImport({
      data: previewData.value
    })

    if (response.code === 200) {
      importResult.value = {
        success: true,
        title: '导入成功',
        message: '用户数据已成功导入',
        ...response.data
      }

      // 延迟关闭对话框并刷新列表
      setTimeout(() => {
        emit('success')
        handleClose()
      }, 2000)
    } else {
      importResult.value = {
        success: false,
        title: '导入失败',
        message: response.message || '导入过程中发生错误',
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
      title: '导入失败',
      message: '导入过程中发生网络错误',
      total: 0,
      success: 0,
      failed: 0,
      errors: []
    }
  } finally {
    importing.value = false
  }
}

// 关闭对话框
const handleClose = () => {
  // 重置状态
  fileList.value = []
  previewData.value = []
  importResult.value = null
  uploadPercent.value = 0
  uploadStatus.value = ''
  uploadMessage.value = ''
  uploading.value = false
  importing.value = false

  // 清理上传组件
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
    background: #f8f9fa;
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
    background: #f8f9fa;
    border-radius: 6px;
    text-align: center;
  }

  .preview-section {
    margin-bottom: 20px;

    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      font-weight: 500;
      color: #303133;
    }
  }

  .result-section {
    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      font-weight: 500;
      color: #303133;
    }

    .result-stats {
      margin-bottom: 16px;
    }

    .error-list {
      margin-top: 16px;
      padding: 12px;
      background: #fef0f0;
      border-radius: 6px;

      .error-item {
        margin-bottom: 4px;
        line-height: 1.5;

        &:last-child {
          margin-bottom: 0;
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

// 上传组件样式优化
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
    border-color: #409eff;
  }
}

:deep(.el-icon--upload) {
  font-size: 48px;
  color: #c0c4cc;
  margin-bottom: 16px;
}

// 结果页面样式优化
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