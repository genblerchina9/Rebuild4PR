<template>
  <el-dialog
    title="批量导出用户"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="500px"
    :close-on-click-modal="false"
  >
    <div class="export-content">
      <!-- 导出说明 -->
      <div class="export-tips">
        <el-alert
          title="导出说明"
          type="info"
          :closable="false"
          show-icon
        >
          <template #default>
            <ul class="tips-list">
              <li>支持导出当前查询结果或全部用户数据</li>
              <li>导出文件为Excel格式，包含用户基本信息</li>
              <li>大量数据导出可能需要较长时间，请耐心等待</li>
              <li>密码等敏感信息不会导出</li>
            </ul>
          </template>
        </el-alert>
      </div>

      <!-- 导出选项 -->
      <div class="export-options">
        <h4>导出选项</h4>
        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
          <el-form-item label="导出范围" prop="range">
            <el-radio-group v-model="formData.range">
              <el-radio label="current">当前查询结果</el-radio>
              <el-radio label="all">全部用户数据</el-radio>
            </el-radio-group>
            <div class="form-tip" v-if="formData.range === 'current'">
              当前查询结果：{{ currentCount }} 条记录
            </div>
            <div class="form-tip" v-else>
              全部用户数据：{{ totalCount }} 条记录
            </div>
          </el-form-item>

          <el-form-item label="导出字段" prop="fields">
            <el-checkbox-group v-model="formData.fields">
              <el-row :gutter="20">
                <el-col :span="12" v-for="field in fieldOptions" :key="field.value">
                  <el-checkbox :label="field.value">{{ field.label }}</el-checkbox>
                </el-col>
              </el-row>
            </el-checkbox-group>
            <div class="form-tip">
              <el-button type="primary" link size="small" @click="selectAllFields">
                全选
              </el-button>
              <el-button type="primary" link size="small" @click="clearAllFields">
                清空
              </el-button>
              <el-button type="primary" link size="small" @click="selectDefaultFields">
                默认字段
              </el-button>
            </div>
          </el-form-item>

          <el-form-item label="文件名" prop="filename">
            <el-input
              v-model="formData.filename"
              placeholder="请输入导出文件名"
              maxlength="50"
              show-word-limit
            >
              <template #suffix>
                <el-text type="info" size="small">.xlsx</el-text>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="包含密码" prop="includePassword">
            <el-switch
              v-model="formData.includePassword"
              active-text="包含"
              inactive-text="不包含"
            />
            <div class="form-tip warning">
              <el-icon><Warning /></el-icon>
              出于安全考虑，不建议导出密码信息
            </div>
          </el-form-item>
        </el-form>
      </div>

      <!-- 导出进度 -->
      <div v-if="exporting" class="export-progress">
        <h4>导出进度</h4>
        <el-progress
          :percentage="exportPercent"
          :status="exportStatus"
        />
        <el-text type="info" size="small">{{ exportMessage }}</el-text>
      </div>

      <!-- 导出结果 -->
      <div v-if="exportResult" class="export-result">
        <el-result
          icon="success"
          title="导出成功"
          :sub-title="exportResult.message"
        >
          <template #extra>
            <div class="result-info">
              <el-descriptions :column="2" border size="small">
                <el-descriptions-item label="文件名">
                  {{ exportResult.filename }}
                </el-descriptions-item>
                <el-descriptions-item label="记录数">
                  {{ exportResult.count }}
                </el-descriptions-item>
                <el-descriptions-item label="文件大小">
                  {{ formatFileSize(exportResult.size) }}
                </el-descriptions-item>
                <el-descriptions-item label="导出时间">
                  {{ exportResult.exportTime }}
                </el-descriptions-item>
              </el-descriptions>

              <div class="download-section">
                <el-button
                  type="primary"
                  @click="downloadFile"
                  :loading="downloadLoading"
                >
                  <el-icon><Download /></el-icon>
                  下载文件
                </el-button>
                <el-button @click="handleClose">关闭</el-button>
              </div>
            </div>
          </template>
        </el-result>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer" v-if="!exportResult">
        <el-button @click="handleClose">取消</el-button>
        <el-button
          type="primary"
          @click="handleExport"
          :loading="exporting"
        >
          开始导出
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, Warning } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/system/user'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  // 当前查询条件
  searchParams: {
    type: Object,
    default: () => ({})
  },
  // 当前查询结果数量
  currentCount: {
    type: Number,
    default: 0
  },
  // 总用户数量
  totalCount: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['update:modelValue'])

const userStore = useUserStore()

// 表单数据
const formData = reactive({
  range: 'current',
  fields: [],
  filename: '',
  includePassword: false
})

// 表单验证规则
const formRules = {
  fields: [
    { required: true, message: '请至少选择一个导出字段', trigger: 'change' }
  ],
  filename: [
    { required: true, message: '请输入文件名', trigger: 'blur' },
    { min: 1, max: 50, message: '文件名长度在 1 到 50 个字符', trigger: 'blur' }
  ]
}

// 字段选项
const fieldOptions = [
  { label: '用户名', value: 'username' },
  { label: '姓名', value: 'realname' },
  { label: '邮箱', value: 'email' },
  { label: '手机号', value: 'phone' },
  { label: '部门', value: 'deptName' },
  { label: '角色', value: 'roleNames' },
  { label: '状态', value: 'status' },
  { label: '创建时间', value: 'createTime' },
  { label: '最后登录', value: 'lastLoginTime' },
  { label: '备注', value: 'remark' }
]

// 导出相关状态
const formRef = ref()
const exporting = ref(false)
const downloadLoading = ref(false)
const exportPercent = ref(0)
const exportStatus = ref('')
const exportMessage = ref('')
const exportResult = ref(null)

// 全选字段
const selectAllFields = () => {
  formData.fields = fieldOptions.map(field => field.value)
}

// 清空字段
const clearAllFields = () => {
  formData.fields = []
}

// 选择默认字段
const selectDefaultFields = () => {
  formData.fields = ['username', 'realname', 'email', 'phone', 'deptName', 'status', 'createTime']
}

// 监听对话框显示状态
watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      // 重置表单
      formData.range = 'current'
      formData.includePassword = false
      selectDefaultFields()

      // 生成默认文件名
      const now = new Date()
      const dateStr = now.toISOString().slice(0, 10).replace(/-/g, '')
      const timeStr = now.toTimeString().slice(0, 5).replace(/:/g, '')
      formData.filename = `用户数据_${dateStr}_${timeStr}`

      // 重置导出状态
      exportResult.value = null
      exportPercent.value = 0
      exportStatus.value = ''
      exportMessage.value = ''
    }
  }
)

// 开始导出
const handleExport = async () => {
  try {
    await formRef.value.validate()

    exporting.value = true
    exportPercent.value = 0
    exportStatus.value = ''
    exportMessage.value = '准备导出数据...'

    // 构建导出参数
    const exportParams = {
      range: formData.range,
      fields: formData.fields,
      filename: formData.filename,
      includePassword: formData.includePassword,
      // 如果是当前查询结果，包含查询条件
      ...(formData.range === 'current' && { searchParams: props.searchParams })
    }

    // 模拟进度
    const progressInterval = setInterval(() => {
      if (exportPercent.value < 90) {
        exportPercent.value += Math.random() * 10
        exportMessage.value = `正在导出数据... ${Math.round(exportPercent.value)}%`
      }
    }, 500)

    try {
      const response = await userApi.exportUsers(exportParams)

      clearInterval(progressInterval)
      exportPercent.value = 100
      exportStatus.value = 'success'
      exportMessage.value = '导出完成'

      if (response.code === 200) {
        exportResult.value = {
          filename: formData.filename + '.xlsx',
          count: response.data.count || 0,
          size: response.data.size || 0,
          exportTime: new Date().toLocaleString(),
          message: '用户数据导出成功',
          downloadUrl: response.data.downloadUrl
        }

        // 自动下载
        setTimeout(() => {
          downloadFile()
        }, 1000)
      } else {
        exportStatus.value = 'exception'
        ElMessage.error(response.message || '导出失败')
      }
    } catch (error) {
      clearInterval(progressInterval)
      exportStatus.value = 'exception'
      exportMessage.value = '导出失败'
      console.error('Export failed:', error)
      ElMessage.error('导出失败，请重试')
    }
  } catch (error) {
    console.error('Form validation failed:', error)
  } finally {
    exporting.value = false
  }
}

// 下载文件
const downloadFile = async () => {
  if (!exportResult.value?.downloadUrl) return

  downloadLoading.value = true
  try {
    const response = await userApi.downloadExportedFile(exportResult.value.downloadUrl)

    // 创建下载链接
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

    ElMessage.success('文件下载成功')
  } catch (error) {
    console.error('Download failed:', error)
    ElMessage.error('文件下载失败')
  } finally {
    downloadLoading.value = false
  }
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

// 关闭对话框
const handleClose = () => {
  // 重置表单
  formRef.value?.clearValidate()
  Object.assign(formData, {
    range: 'current',
    fields: [],
    filename: '',
    includePassword: false
  })

  // 重置导出状态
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

    .tips-list {
      margin: 0;
      padding-left: 20px;

      li {
        margin-bottom: 4px;
        line-height: 1.5;
      }
    }
  }

  .export-options {
    margin-bottom: 20px;

    h4 {
      margin: 0 0 16px 0;
      font-size: 14px;
      font-weight: 500;
      color: #303133;
    }

    .form-tip {
      font-size: 12px;
      color: #909399;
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
    background: #f8f9fa;
    border-radius: 6px;
    text-align: center;

    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      font-weight: 500;
      color: #303133;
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

// 表单样式优化
:deep(.el-form-item) {
  margin-bottom: 20px;

  .el-form-item__label {
    font-weight: 500;
  }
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