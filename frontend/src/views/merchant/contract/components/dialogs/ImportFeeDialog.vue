<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.contract.monthlyFee.importFee')"
    width="700px"
    :close-on-click-modal="false"
  >
    <!-- 步骤指示器 -->
    <el-steps :active="currentStep" finish-status="success" align-center>
      <el-step :title="t('merchant.contract.monthlyFee.importStep1')" />
      <el-step :title="t('merchant.contract.monthlyFee.importStep2')" />
      <el-step :title="t('merchant.contract.monthlyFee.importStep3')" />
      <el-step :title="t('merchant.contract.monthlyFee.importStep4')" />
    </el-steps>

    <!-- 步骤1: 下载模板 -->
    <div v-show="currentStep === 0" class="step-content">
      <div class="download-section">
        <Icon name="FileSpreadsheet" :size="48" class="file-icon" />
        <p>{{ t('merchant.contract.monthlyFee.downloadTemplate') }}</p>
        <el-button type="primary" @click="handleDownloadTemplate">
          <Icon name="Download" :size="14" />
          {{ t('merchant.contract.monthlyFee.downloadTemplate') }}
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
        <Icon name="Upload" :size="48" class="upload-icon" />
        <div class="el-upload__text">
          {{ t('merchant.contract.monthlyFee.selectFile') }}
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
        <span>{{ t('merchant.contract.monthlyFee.validating') }}</span>
      </div>
      <div v-else-if="validateResult" class="result-section">
        <div class="result-summary">
          <el-statistic :title="t('merchant.contract.monthlyFee.importResult')" :value="validateResult.totalRows">
            <template #suffix>行</template>
          </el-statistic>
          <el-statistic :title="t('merchant.contract.monthlyFee.validRows')" :value="validateResult.validRows">
            <template #suffix>行</template>
          </el-statistic>
          <el-statistic :title="t('merchant.contract.monthlyFee.invalidRows')" :value="validateResult.invalidRows" :value-style="{ color: validateResult.invalidRows > 0 ? '#f56c6c' : '#67c23a' }">
            <template #suffix>行</template>
          </el-statistic>
        </div>

        <!-- 错误列表 -->
        <div v-if="validateResult.errors && validateResult.errors.length > 0" class="error-list">
          <div class="error-header">
            <span>{{ t('merchant.contract.monthlyFee.viewErrors') }}</span>
          </div>
          <el-table :data="validateResult.errors" border size="small" max-height="200">
            <el-table-column prop="rowNum" label="行号" width="80" />
            <el-table-column prop="contractNo" :label="t('merchant.contract.contractNo')" width="140" />
            <el-table-column prop="error" label="错误信息" />
          </el-table>
        </div>

        <!-- 预览数据 -->
        <div v-if="validateResult.preview && validateResult.preview.length > 0" class="preview-section">
          <div class="preview-header">数据预览（前10条）</div>
          <el-table :data="validateResult.preview" border size="small" max-height="200">
            <el-table-column prop="rowNum" label="行号" width="60" />
            <el-table-column prop="contractNo" :label="t('merchant.contract.contractNo')" width="120" />
            <el-table-column prop="merchantName" :label="t('merchant.contract.merchantName')" width="100" />
            <el-table-column prop="feeItemName" :label="t('merchant.contract.monthlyFee.feeItem')" width="80" />
            <el-table-column prop="yearMonth" :label="t('merchant.contract.monthlyFee.yearMonth')" width="90" />
            <el-table-column prop="amount" :label="t('merchant.contract.monthlyFee.inputAmount')" align="right" />
          </el-table>
        </div>

        <!-- 选项 -->
        <div class="import-options">
          <el-checkbox v-model="generateBillOnImport">
            {{ t('merchant.contract.monthlyFee.generateBillOnImport') }}
          </el-checkbox>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button v-if="currentStep > 0" @click="currentStep--">{{ t('common.prev') }}</el-button>
        <el-button v-if="currentStep === 0" type="primary" @click="currentStep++">{{ t('common.next') }}</el-button>
        <el-button v-if="currentStep === 1" type="primary" :disabled="!selectedFile" @click="handleValidate">
          {{ t('common.next') }}
        </el-button>
        <el-button v-if="currentStep === 2 && validateResult && validateResult.validRows > 0" type="primary" :loading="submitting" @click="handleConfirmImport">
          {{ t('merchant.contract.monthlyFee.confirmImport') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { downloadTemplate, validateImport, confirmImport } from '@/api/merchant/contractMonthlyFee'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  contractId: { type: [String, Number], default: null }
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
const generateBillOnImport = ref(false)
const submitting = ref(false)

// 下载模板
const handleDownloadTemplate = async () => {
  try {
    const response = await downloadTemplate()
    const blob = new Blob([response], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '费用导入模板.xlsx'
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
    ElMessage.warning(t('merchant.contract.monthlyFee.selectFile'))
    return
  }

  validating.value = true
  currentStep.value = 2

  try {
    const response = await validateImport(selectedFile.value)
    if (response.code === 200) {
      validateResult.value = response.data
      importId.value = response.data.importId
    } else {
      ElMessage.error(response.message || t('merchant.contract.monthlyFee.importFailed'))
    }
  } catch (error) {
    console.error('Validate import failed:', error)
    ElMessage.error(t('merchant.contract.monthlyFee.importFailed'))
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
    const response = await confirmImport(importId.value, generateBillOnImport.value)
    if (response.code === 200) {
      ElMessage.success(t('merchant.contract.monthlyFee.importSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('merchant.contract.monthlyFee.importFailed'))
    }
  } catch (error) {
    console.error('Confirm import failed:', error)
    ElMessage.error(t('merchant.contract.monthlyFee.importFailed'))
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
  generateBillOnImport.value = false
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

  .import-options {
    margin-top: 16px;
    padding: 12px 16px;
    background: var(--bg-section);
    border-radius: 8px;
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
