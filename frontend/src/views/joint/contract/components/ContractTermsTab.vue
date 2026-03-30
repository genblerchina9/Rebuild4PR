<template>
  <div class="contract-terms">
    <div class="section-title">{{ t('joint.contract.specialTerms') }}</div>
    <el-form-item :label="t('joint.contract.specialTerms')">
      <el-input
        v-model="formData.specialTerms"
        :disabled="!isEditing"
        type="textarea"
        :rows="6"
        :placeholder="t('joint.contract.specialTermsPlaceholder')"
      />
    </el-form-item>

    <div class="section-title">{{ t('joint.contract.attachments') }}</div>
    <el-form-item :label="t('joint.contract.attachment')">
      <template v-if="isEditing">
        <el-upload
          v-model:file-list="uploadFileList"
          action="/api/file/upload"
          :headers="uploadHeaders"
          :on-success="handleUploadSuccess"
          :on-remove="handleUploadRemove"
          :on-error="handleUploadError"
          :before-upload="beforeUpload"
          multiple
          :limit="10"
          :on-exceed="handleExceed"
        >
          <el-button type="primary" plain size="small">{{ t('joint.contract.uploadAttachment') }}</el-button>
          <template #tip>
            <div class="el-upload__tip">{{ t('joint.contract.uploadTip') }}</div>
          </template>
        </el-upload>
      </template>
      <template v-else>
        <div v-if="parsedAttachments.length > 0" class="attachment-list">
          <div v-for="(file, index) in parsedAttachments" :key="index" class="attachment-item">
            <el-link type="primary" :href="file.url" target="_blank" :underline="false">
              {{ file.name }}
            </el-link>
            <span class="file-size" v-if="file.size">（{{ formatFileSize(file.size) }}）</span>
          </div>
        </div>
        <span v-else class="no-attachment">{{ t('joint.contract.noAttachment') }}</span>
      </template>
    </el-form-item>

    <div class="section-title">{{ t('common.remark') }}</div>
    <el-form-item :label="t('common.remark')">
      <el-input
        v-model="formData.remark"
        :disabled="!isEditing"
        type="textarea"
        :rows="4"
        :placeholder="t('common.remarkPlaceholder')"
      />
    </el-form-item>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()

const props = defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false }
})

const userStore = useUserStore()

const uploadHeaders = computed(() => ({
  Authorization: userStore.token ? `Bearer ${userStore.token}` : ''
}))

// Parse attachments JSON
const parsedAttachments = computed(() => {
  if (!props.formData.attachments) return []
  try {
    return JSON.parse(props.formData.attachments)
  } catch {
    return []
  }
})

// Upload file list (used in editing mode)
const uploadFileList = ref([])

// Sync existing attachments to upload component when entering edit mode
watch(() => props.isEditing, (editing) => {
  if (editing) {
    uploadFileList.value = parsedAttachments.value.map(f => ({
      name: f.name,
      url: f.url,
      size: f.size
    }))
  }
}, { immediate: true })

function syncAttachmentsToForm() {
  const attachments = uploadFileList.value.map(f => ({
    name: f.name,
    url: f.url || f.response?.data?.url,
    size: f.size
  }))
  props.formData.attachments = JSON.stringify(attachments)
}

function handleUploadSuccess(response, file) {
  if (response.code === 200 || response.code === 0) {
    file.url = response.data?.url || response.data
    ElMessage.success(t('joint.contract.uploadSuccess', { name: file.name }))
    syncAttachmentsToForm()
  } else {
    ElMessage.error(response.msg || t('joint.contract.uploadFailed', { name: file.name }))
    // Remove failed file
    const idx = uploadFileList.value.findIndex(f => f.uid === file.uid)
    if (idx > -1) uploadFileList.value.splice(idx, 1)
  }
}

function handleUploadRemove() {
  syncAttachmentsToForm()
}

function handleUploadError(err, file) {
  ElMessage.error(t('joint.contract.uploadFailed', { name: file.name }))
}

function beforeUpload(file) {
  const maxSize = 20 * 1024 * 1024 // 20MB
  if (file.size > maxSize) {
    ElMessage.error(t('joint.contract.fileSizeLimit'))
    return false
  }
  return true
}

function handleExceed() {
  ElMessage.warning(t('joint.contract.fileCountLimit'))
}

function formatFileSize(bytes) {
  if (!bytes) return ''
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}
</script>

<style scoped lang="scss">
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}
.attachment-list {
  .attachment-item {
    margin-bottom: 4px;
    .file-size {
      color: var(--text-secondary);
      font-size: 12px;
    }
  }
}
.no-attachment {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
