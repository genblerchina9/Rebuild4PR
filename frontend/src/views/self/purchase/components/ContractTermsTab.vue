<template>
  <div class="contract-terms">
    <div class="section-title">特殊条款</div>
    <el-form-item label="特殊条款">
      <el-input
        v-model="formData.specialTerms"
        :disabled="!isEditing"
        type="textarea"
        :rows="6"
        placeholder="请输入特殊条款内容"
      />
    </el-form-item>

    <div class="section-title">合同附件</div>
    <el-form-item label="附件">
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
          <el-button type="primary" plain size="small">上传附件</el-button>
          <template #tip>
            <div class="el-upload__tip">单个文件不超过20MB，最多10个</div>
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
        <span v-else class="no-attachment">暂无附件</span>
      </template>
    </el-form-item>

    <div class="section-title">备注</div>
    <el-form-item label="备注">
      <el-input
        v-model="formData.remark"
        :disabled="!isEditing"
        type="textarea"
        :rows="4"
        placeholder="请输入备注"
      />
    </el-form-item>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false }
})

const userStore = useUserStore()

const uploadHeaders = computed(() => ({
  Authorization: userStore.token ? `Bearer ${userStore.token}` : ''
}))

const parsedAttachments = computed(() => {
  if (!props.formData.attachmentUrl) return []
  try {
    return JSON.parse(props.formData.attachmentUrl)
  } catch {
    return []
  }
})

const uploadFileList = ref([])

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
  props.formData.attachmentUrl = JSON.stringify(attachments)
}

function handleUploadSuccess(response, file) {
  if (response.code === 200 || response.code === 0) {
    file.url = response.data?.url || response.data
    ElMessage.success('上传成功: ' + file.name)
    syncAttachmentsToForm()
  } else {
    ElMessage.error(response.msg || '上传失败: ' + file.name)
    const idx = uploadFileList.value.findIndex(f => f.uid === file.uid)
    if (idx > -1) uploadFileList.value.splice(idx, 1)
  }
}

function handleUploadRemove() { syncAttachmentsToForm() }
function handleUploadError(err, file) { ElMessage.error('上传失败: ' + file.name) }

function beforeUpload(file) {
  const maxSize = 20 * 1024 * 1024
  if (file.size > maxSize) {
    ElMessage.error('文件大小不能超过20MB')
    return false
  }
  return true
}

function handleExceed() { ElMessage.warning('最多上传10个文件') }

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
    .file-size { color: var(--text-secondary); font-size: 12px; }
  }
}
.no-attachment { color: var(--text-secondary); font-size: 13px; }
</style>
