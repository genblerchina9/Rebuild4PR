<template>
  <el-dialog
    :title="dialogTitle"
    v-model="visible"
    width="500px"
    append-to-body
    @close="handleClose"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="审批意见" prop="comment">
        <el-input
          v-model="form.comment"
          type="textarea"
          :rows="4"
          placeholder="请输入审批意见"
        />
      </el-form-item>
      <el-form-item label="附件" v-if="showAttachment">
        <el-upload
          :action="uploadUrl"
          :on-success="handleUploadSuccess"
          :on-remove="handleUploadRemove"
          :file-list="fileList"
        >
          <el-button type="primary" size="small">点击上传</el-button>
        </el-upload>
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取 消</el-button>
        <el-button
          type="danger"
          @click="handleReject"
          :loading="loading"
          v-if="showReject"
        >
          驳 回
        </el-button>
        <el-button
          type="primary"
          @click="handleApprove"
          :loading="loading"
        >
          通 过
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { completeTask } from '@/api/workflow/task'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  taskId: {
    type: [Number, String],
    default: null
  },
  taskName: {
    type: String,
    default: '审批'
  },
  showReject: {
    type: Boolean,
    default: true
  },
  showAttachment: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const dialogTitle = computed(() => `${props.taskName}`)

const formRef = ref(null)
const loading = ref(false)
const fileList = ref([])
const uploadUrl = '/api/file/upload'

const form = ref({
  comment: ''
})

const rules = {
  comment: [
    { required: false, message: '请输入审批意见', trigger: 'blur' }
  ]
}

watch(() => props.modelValue, (val) => {
  if (val) {
    form.value = { comment: '' }
    fileList.value = []
  }
})

const handleApprove = async () => {
  try {
    loading.value = true
    await completeTask(props.taskId, {
      action: 'APPROVE',
      comment: form.value.comment || '同意'
    })
    ElMessage.success('审批通过')
    emit('success')
    handleClose()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    loading.value = false
  }
}

const handleReject = async () => {
  if (!form.value.comment) {
    ElMessage.warning('驳回时请填写审批意见')
    return
  }
  try {
    loading.value = true
    await completeTask(props.taskId, {
      action: 'REJECT',
      comment: form.value.comment
    })
    ElMessage.success('已驳回')
    emit('success')
    handleClose()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    loading.value = false
  }
}

const handleClose = () => {
  visible.value = false
  form.value = { comment: '' }
}

const handleUploadSuccess = (response, file) => {
  fileList.value.push(file)
}

const handleUploadRemove = (file) => {
  const index = fileList.value.indexOf(file)
  if (index > -1) {
    fileList.value.splice(index, 1)
  }
}
</script>

<style scoped>
.dialog-footer {
  text-align: right;
}
</style>
