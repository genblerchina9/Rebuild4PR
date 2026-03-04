<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('operation.sales.importSales')"
    width="700px"
    :close-on-click-modal="false"
  >
    <!-- 步骤指示器 -->
    <el-steps :active="currentStep" finish-status="success" align-center>
      <el-step :title="t('operation.sales.importStep1')" />
      <el-step :title="t('operation.sales.importStep2')" />
      <el-step :title="t('operation.sales.importStep3')" />
      <el-step :title="t('operation.sales.importStep4')" />
    </el-steps>

    <!-- 步骤1: 下载模板 -->
    <div v-show="currentStep === 0" class="step-content">
      <div class="download-section">
        <FileSpreadsheet :size="48" class="file-icon" />
        <p>{{ t('operation.sales.downloadTemplate') }}</p>
        <el-button type="primary" @click="handleDownloadTemplate">
          <Download :size="14" />
          {{ t('operation.sales.downloadTemplate') }}
        </el-button>
      </div>
    </div>

    <!-- 步骤2: 上传文件 -->
    <div v-show="currentStep === 1" class="step-content">
      <el-upload
        ref="uploadRef"
        class="upload-section"
        drag
        action="#"
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
      >
        <Upload :size="48" class="upload-icon" />
        <div class="el-upload__text">
          {{ t('operation.sales.selectFile') }}
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 .xlsx, .xls 格式，单文件不超过 10MB
          </div>
        </template>
      </el-upload>
    </div>

    <!-- 步骤3: 校验结果 -->
    <div v-show="currentStep === 2" class="step-content">
      <div v-if="validating" class="validating-section">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>{{ t('operation.sales.validating') }}</span>
      </div>
      <div v-else-if="validateResult" class="result-section">
        <div class="result-summary">
          <el-statistic :title="t('operation.sales.importResult')" :value="validateResult.totalRows">
            <template #suffix>行</template>
          </el-statistic>
          <el-statistic :title="t('operation.sales.validRows')" :value="validateResult.validRows">
            <template #suffix>行</template>
          </el-statistic>
          <el-statistic :title="t('operation.sales.invalidRows')" :value="validateResult.invalidRows" :value-style="{ color: validateResult.invalidRows > 0 ? '#f56c6c' : '#67c23a' }">
            <template #suffix>行</template>
          </el-statistic>
        </div>

        <!-- 错误列表 -->
        <div v-if="validateResult.errors && validateResult.errors.length > 0" class="error-list">
          <div class="error-header">
            <span>{{ t('operation.sales.viewErrors') }}</span>
          </div>
          <el-table :data="validateResult.errors" border size="small" max-height="200">
            <el-table-column prop="row" label="行号" width="80" />
            <el-table-column prop="merchantName" :label="t('operation.sales.merchantName')" width="120" />
            <el-table-column prop="error" label="错误信息" />
          </el-table>
        </div>

        <!-- 预览数据 -->
        <div v-if="validateResult.preview && validateResult.preview.length > 0" class="preview-section">
          <div class="preview-header">数据预览（前10条）</div>
          <el-table :data="validateResult.preview" border size="small" max-height="200">
            <el-table-column prop="row" label="行号" width="60" />
            <el-table-column prop="merchantName" :label="t('operation.sales.merchantName')" width="120" />
            <el-table-column prop="shopName" :label="t('operation.sales.shopName')" width="120" />
            <el-table-column prop="reportDate" :label="t('operation.sales.reportDate')" width="110" />
            <el-table-column prop="salesAmount" :label="t('operation.sales.salesAmount')" align="right" width="100" />
          </el-table>
        </div>
      </div>
    </div>

    <!-- 步骤4: 完成 -->
    <div v-show="currentStep === 3" class="step-content">
      <div class="success-section">
        <el-icon :size="64" color="#67c23a"><CircleCheck /></el-icon>
        <p class="success-text">{{ t('operation.sales.importSuccess') }}</p>
        <div class="success-info">
          <span>成功导入 {{ validateResult?.validRows || 0 }} 条数据</span>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button v-if="currentStep > 0 && currentStep < 3" @click="currentStep--">{{ t('common.prev') }}</el-button>
        <el-button v-if="currentStep === 0" type="primary" @click="currentStep++">{{ t('common.next') }}</el-button>
        <el-button v-if="currentStep === 1" type="primary" :disabled="!selectedFile" @click="handleValidate">
          {{ t('common.next') }}
        </el-button>
        <el-button v-if="currentStep === 2 && validateResult && validateResult.validRows > 0" type="primary" :loading="submitting" @click="handleConfirmImport">
          {{ t('operation.sales.confirmImport') }}
        </el-button>
        <el-button v-if="currentStep === 3" type="primary" @click="handleClose">{{ t('common.confirm') }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { Loading, CircleCheck } from '@element-plus/icons-vue'
import { FileSpreadsheet, Download, Upload } from 'lucide-vue-next'
import { downloadSalesTemplate, validateSalesImport, confirmSalesImport } from '@/api/operation/salesReport'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false }
})

const emit = defineEmits(['update:visible', 'success'])

// 弹窗控制
const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

// 状态
const currentStep = ref(0)
const uploadRef = ref()
const selectedFile = ref(null)
const validating = ref(false)
const validateResult = ref(null)
const importId = ref(null)
const submitting = ref(false)

// 下载模板
const handleDownloadTemplate = async () => {
  try {
    const response = await downloadSalesTemplate()
    const blob = new Blob([response], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '销售导入模板.xlsx'
    link.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success(t('common.downloadSuccess') || '下载成功')
  } catch (error) {
    console.error('Download template failed:', error)
    ElMessage.error(t('common.downloadFailed') || '下载失败')
  }
}

// 文件变更
const handleFileChange = (file) => {
  selectedFile.value = file.raw
}

// 文件移除
const handleFileRemove = () => {
  selectedFile.value = null
}

// 校验
const handleValidate = async () => {
  if (!selectedFile.value) {
    ElMessage.warning(t('operation.sales.selectFile'))
    return
  }

  validating.value = true
  currentStep.value = 2

  try {
    const response = await validateSalesImport(selectedFile.value)
    if (response.code === 200) {
      validateResult.value = response.data
      importId.value = response.data.importId
    } else {
      ElMessage.error(response.message || t('operation.sales.importFailed'))
      currentStep.value = 1
    }
  } catch (error) {
    console.error('Validate import failed:', error)
    ElMessage.error(t('operation.sales.importFailed'))
    currentStep.value = 1
  } finally {
    validating.value = false
  }
}

// 确认导入
const handleConfirmImport = async () => {
  if (!importId.value) {
    ElMessage.warning('请先校验数据')
    return
  }

  submitting.value = true
  try {
    const response = await confirmSalesImport(importId.value)
    if (response.code === 200) {
      currentStep.value = 3
      emit('success')
    } else {
      ElMessage.error(response.message || t('operation.sales.importFailed'))
    }
  } catch (error) {
    console.error('Confirm import failed:', error)
    ElMessage.error(t('operation.sales.importFailed'))
  } finally {
    submitting.value = false
  }
}

// 关闭
const handleClose = () => {
  currentStep.value = 0
  selectedFile.value = null
  validateResult.value = null
  importId.value = null
  uploadRef.value?.clearFiles()
  dialogVisible.value = false
}

// 监听弹窗打开
watch(() => props.visible, (val) => {
  if (val) {
    currentStep.value = 0
    selectedFile.value = null
    validateResult.value = null
  }
})
</script>

<style lang="scss" scoped>
.step-content {
  padding: 24px 0;
  min-height: 200px;
}

.download-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;

  .file-icon {
    color: #16a34a;
  }

  p {
    font-size: 14px;
    color: var(--text-secondary);
  }
}

.upload-section {
  width: 100%;

  :deep(.el-upload-dragger) {
    width: 100%;
  }

  .upload-icon {
    color: var(--text-placeholder);
    margin-bottom: 8px;
  }
}

.validating-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 40px 0;
  color: var(--primary);
  font-size: 14px;
}

.result-section {
  .result-summary {
    display: flex;
    justify-content: center;
    gap: 48px;
    margin-bottom: 20px;
  }

  .error-list {
    margin-bottom: 20px;

    .error-header {
      padding: 8px 12px;
      background: var(--bg-danger-light);
      color: #dc2626;
      font-size: 13px;
      font-weight: 500;
      border-radius: 4px 4px 0 0;
    }
  }

  .preview-section {
    .preview-header {
      padding: 8px 12px;
      background: var(--bg-section);
      color: var(--text-secondary);
      font-size: 13px;
      margin-bottom: 8px;
    }
  }
}

.success-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 40px 0;

  .success-text {
    font-size: 18px;
    font-weight: 500;
    color: #67c23a;
  }

  .success-info {
    font-size: 14px;
    color: var(--text-secondary);
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
