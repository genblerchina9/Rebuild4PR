<template>
  <div class="log-management">
    <div class="page-header">
      <h2>{{ t('systemMgmt.logs.title') }}</h2>
      <p>{{ t('systemMgmt.logs.subtitle') }}</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <div class="search-box">
          <el-select
            v-model="searchParams.status"
            :placeholder="t('systemMgmt.logs.operStatus')"
            clearable
            style="width: 110px;"
          >
            <el-option :label="t('common.all')" value="" />
            <el-option :label="t('systemMgmt.logs.success')" :value="0" />
            <el-option :label="t('systemMgmt.logs.fail')" :value="1" />
          </el-select>
          <el-select
            v-model="searchParams.operationType"
            :placeholder="t('systemMgmt.logs.operType')"
            clearable
            style="width: 110px;"
          >
            <el-option :label="t('common.all')" value="" />
            <el-option :label="t('systemMgmt.logs.typeLogin')" value="LOGIN" />
            <el-option :label="t('systemMgmt.logs.typeLogout')" value="LOGOUT" />
            <el-option :label="t('systemMgmt.logs.typeAdd')" value="ADD" />
            <el-option :label="t('systemMgmt.logs.typeUpdate')" value="UPDATE" />
            <el-option :label="t('systemMgmt.logs.typeDelete')" value="DELETE" />
            <el-option :label="t('systemMgmt.logs.typeExport')" value="EXPORT" />
            <el-option :label="t('systemMgmt.logs.typeImport')" value="IMPORT" />
          </el-select>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            :range-separator="t('systemMgmt.logs.to')"
            :start-placeholder="t('common.startDate')"
            :end-placeholder="t('common.endDate')"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 280px;"
          />
          <el-input
            v-model="searchParams.keyword"
            :placeholder="t('systemMgmt.logs.searchPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
            style="width: 200px;"
          />
        </div>
        <div class="action-box">
          <el-button type="danger" plain @click="handleClean" v-if="hasPermission('system:log:remove')">
            <el-icon><Delete /></el-icon>
            {{ t('systemMgmt.logs.cleanLogs') }}
          </el-button>
          <el-button type="success" plain @click="handleExport" v-if="hasPermission('system:log:export')">
            <el-icon><Download /></el-icon>
            {{ t('systemMgmt.logs.exportLogs') }}
          </el-button>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">
            {{ t('common.reset') }}
          </el-button>
        </div>
      </div>

      <el-table
        :data="logList"
        v-loading="loading"
        stripe
        border
        height="calc(100vh - 280px)"
      >
        <el-table-column prop="id" :label="t('systemMgmt.logs.id')" width="80" />
        <el-table-column prop="username" :label="t('systemMgmt.logs.operator')" width="100" show-overflow-tooltip />
        <el-table-column prop="operationType" :label="t('systemMgmt.logs.operType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getOperationTypeTag(row.operationType)" size="small">
              {{ getOperationTypeText(row.operationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" :label="t('systemMgmt.logs.operDesc')" min-width="150" show-overflow-tooltip />
        <el-table-column prop="operationIp" :label="t('systemMgmt.logs.ipAddress')" width="130" />
        <el-table-column prop="operationLocation" label="归属地" width="120" show-overflow-tooltip />
        <el-table-column prop="browser" label="浏览器" width="110" show-overflow-tooltip />
        <el-table-column prop="os" label="操作系统" width="120" show-overflow-tooltip />
        <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'" size="small">
              {{ row.status === 0 ? t('systemMgmt.logs.success') : t('systemMgmt.logs.fail') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="responseTime" :label="t('systemMgmt.logs.responseTime')" width="100" align="center">
          <template #default="{ row }">
            {{ row.responseTime || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="requestTime" :label="t('systemMgmt.logs.operTime')" width="180">
          <template #default="{ row }">
            {{ formatTime(row.requestTime) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('common.actions')" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleViewDetail(row)">
              {{ t('common.detail') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="pagination.pageNum"
        v-model:page-size="pagination.pageSize"
        :page-sizes="[20, 50, 100, 200]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
      />
    </div>

    <!-- 日志详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="t('systemMgmt.logs.logDetail')"
      width="800px"
      class="log-detail-dialog"
      :close-on-click-modal="false"
    >
      <div class="detail-content" v-if="currentLog">
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.id') }}</span>
          <span class="detail-value">{{ currentLog.id }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.operator') }}</span>
          <span class="detail-value">{{ currentLog.username }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.operType') }}</span>
          <span class="detail-value">
            <el-tag :type="getOperationTypeTag(currentLog.operationType)" size="small">
              {{ getOperationTypeText(currentLog.operationType) }}
            </el-tag>
          </span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('common.status') }}</span>
          <span class="detail-value">
            <el-tag :type="currentLog.status === 0 ? 'success' : 'danger'" size="small">
              {{ currentLog.status === 0 ? t('systemMgmt.logs.success') : t('systemMgmt.logs.fail') }}
            </el-tag>
          </span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.ipAddress') }}</span>
          <span class="detail-value">{{ currentLog.operationIp }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">归属地</span>
          <span class="detail-value">{{ currentLog.operationLocation || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">浏览器</span>
          <span class="detail-value">{{ currentLog.browser || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">操作系统</span>
          <span class="detail-value">{{ currentLog.os || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.responseTime') }}</span>
          <span class="detail-value">{{ currentLog.responseTime || '-' }} ms</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.module') }}</span>
          <span class="detail-value">{{ currentLog.moduleName || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.function') }}</span>
          <span class="detail-value">{{ currentLog.functionName || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.requestMethod') }}</span>
          <span class="detail-value method-value">{{ currentLog.method || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.operTime') }}</span>
          <span class="detail-value">{{ formatTime(currentLog.requestTime) }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.logs.operDesc') }}</span>
          <span class="detail-value">{{ currentLog.description }}</span>
        </div>
        <div class="detail-row block-row" v-if="currentLog.params">
          <span class="detail-label">{{ t('systemMgmt.logs.requestParams') }}</span>
          <div class="detail-value code-block">
            <pre>{{ formatJson(currentLog.params) }}</pre>
          </div>
        </div>
        <div class="detail-row block-row" v-if="currentLog.result">
          <span class="detail-label">{{ t('systemMgmt.logs.responseResult') }}</span>
          <div class="detail-value code-block">
            <pre>{{ formatJson(currentLog.result) }}</pre>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Download, Search } from 'lucide-vue-next'
import { useUserStore } from '@/stores/user'
import { getLogPage, cleanLogs, exportLogs } from '@/api/system/operationLog'

const { t } = useI18n()
const userStore = useUserStore()

// 权限检查函数
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

const loading = ref(false)
const logList = ref([])
const dateRange = ref([])
const detailDialogVisible = ref(false)
const currentLog = ref(null)

const searchParams = reactive({
  status: null,
  operationType: null,
  keyword: '',
  beginTime: '',
  endTime: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 20,
  total: 0
})

const getOperationTypeTag = (type) => {
  const map = {
    'ADD': 'success',
    'UPDATE': 'warning',
    'DELETE': 'danger',
    'EXPORT': 'info',
    'IMPORT': 'info',
    'LOGIN': 'success',
    'LOGOUT': 'info'
  }
  return map[type] || 'info'
}

const getOperationTypeText = (type) => {
  const map = {
    'ADD': t('systemMgmt.logs.typeAdd'),
    'UPDATE': t('systemMgmt.logs.typeUpdate'),
    'DELETE': t('systemMgmt.logs.typeDelete'),
    'EXPORT': t('systemMgmt.logs.typeExport'),
    'IMPORT': t('systemMgmt.logs.typeImport'),
    'LOGIN': t('systemMgmt.logs.typeLogin'),
    'LOGOUT': t('systemMgmt.logs.typeLogout')
  }
  return map[type] || type
}

const formatTime = (time) => {
  if (!time) return '-'
  const d = new Date(time)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

const formatJson = (data) => {
  if (!data) return ''
  try {
    return JSON.stringify(JSON.parse(data), null, 2)
  } catch {
    return data
  }
}

const loadLogList = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      ...searchParams
    }
    if (dateRange.value && dateRange.value.length === 2) {
      params.beginTime = dateRange.value[0]
      params.endTime = dateRange.value[1]
    }
    const res = await getLogPage(params)
    if (res.code === 200) {
      logList.value = res.data.rows || []
      pagination.total = Number(res.data.total) || 0
    } else {
      ElMessage.error(res.message || t('systemMgmt.logs.fetchFailed'))
    }
  } catch (error) {
    console.error('加载操作日志失败:', error)
    ElMessage.error(t('systemMgmt.logs.fetchFailed'))
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.pageNum = 1
  loadLogList()
}

const handleReset = () => {
  searchParams.status = null
  searchParams.operationType = null
  searchParams.keyword = ''
  dateRange.value = []
  handleSearch()
}

const handleViewDetail = (row) => {
  currentLog.value = row
  detailDialogVisible.value = true
}

const handleClean = async () => {
  try {
    await ElMessageBox.confirm(
      t('systemMgmt.logs.cleanConfirm'),
      t('common.warning'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    )
    const res = await cleanLogs()
    if (res.code === 200) {
      ElMessage.success(t('systemMgmt.logs.cleanSuccess'))
      loadLogList()
    } else {
      ElMessage.error(res.message || t('systemMgmt.logs.cleanFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('清空操作日志失败:', error)
    }
  }
}

const handleExport = async () => {
  try {
    const params = { ...searchParams }
    if (dateRange.value && dateRange.value.length === 2) {
      params.beginTime = dateRange.value[0]
      params.endTime = dateRange.value[1]
    }
    await exportLogs(params)
    ElMessage.success(t('systemMgmt.logs.exportSuccess'))
  } catch (error) {
    console.error('导出操作日志失败:', error)
    ElMessage.error(t('systemMgmt.logs.exportFailed'))
  }
}

onMounted(() => {
  loadLogList()
})

// 监听分页变化
watch(() => [pagination.pageNum, pagination.pageSize], () => {
  loadLogList()
})
</script>

<!-- 页面主体样式 - 使用 scoped -->
<style lang="scss" scoped>
.log-management {
  padding: 20px;
  background: var(--bg-page, #f5f7fa);
  min-height: calc(100vh - 140px);

  .page-header {
    margin-bottom: 20px;

    h2 {
      font-size: 24px;
      font-weight: 600;
      color: var(--text-primary, #303133);
      margin: 0 0 8px 0;
    }

    p {
      font-size: 14px;
      color: var(--text-secondary, #909399);
      margin: 0;
    }
  }

  .content-card {
    background: var(--bg-card, #fff);
    border-radius: 8px;
    padding: 20px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);

    .toolbar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 16px;
      margin-bottom: 20px;
      flex-wrap: wrap;

      .search-box {
        display: flex;
        gap: 16px;
        flex: 1;
        align-items: center;
        flex-wrap: wrap;
      }

      .action-box {
        display: flex;
        gap: 12px;
        align-items: center;
        flex-wrap: wrap;

        .el-button {
          height: 32px;
          padding: 0 16px;
          font-size: 14px;
        }
      }
    }

    .el-pagination {
      margin-top: 20px;
      justify-content: flex-end;
    }
  }
}

.detail-content {
  .detail-row {
    display: flex;
    padding: 12px 0;
    border-bottom: 1px solid var(--border-lighter, #f0f0f0);

    &:last-child {
      border-bottom: none;
    }

    .detail-label {
      min-width: 100px;
      color: var(--text-secondary, #909399);
      font-size: 14px;
      flex-shrink: 0;
    }

    .detail-value {
      flex: 1;
      color: var(--text-primary, #303133);
      font-size: 13px;
      word-break: break-all;

      &.method-value {
        font-family: 'Consolas', 'Monaco', monospace;
        font-size: 12px;
        color: var(--text-regular, #606266);
      }

      &.code-block {
        background: var(--bg-section, #f5f7fa);
        border-radius: 4px;
        padding: 12px;
        margin-top: 4px;

        pre {
          margin: 0;
          font-family: 'Consolas', 'Monaco', monospace;
          font-size: 13px;
          line-height: 1.6;
          color: var(--text-primary, #303133);
          white-space: pre-wrap;
          word-break: break-all;
          max-height: 300px;
          overflow-y: auto;

          &::-webkit-scrollbar {
            width: 8px;
            height: 8px;
          }

          &::-webkit-scrollbar-track {
            background: var(--bg-page, #f5f7fa);
          }

          &::-webkit-scrollbar-thumb {
            background: var(--border-base, #dcdfe6);
            border-radius: 4px;

            &:hover {
              background: var(--border-light, #e4e7ed);
            }
          }
        }
      }
    }

    &.block-row {
      flex-direction: column;
      gap: 8px;

      .detail-label {
        min-width: auto;
      }

      .detail-value {
        width: 100%;
      }
    }
  }
}

// 深色模式适配
html.dark {
  .detail-content {
    .detail-row {
      border-bottom-color: var(--border-light, #1E3048);

      .detail-label {
        color: var(--text-secondary, #94A3B8);
      }

      .detail-value {
        color: var(--text-primary, #E2E8F0);

        &.method-value {
          color: var(--text-regular, #CBD5E1);
        }

        &.code-block {
          background: var(--bg-section, #152238);

          pre {
            color: var(--text-primary, #E2E8F0);

            &::-webkit-scrollbar-track {
              background: var(--bg-page, #0B1929);
            }

            &::-webkit-scrollbar-thumb {
              background: var(--border-base, #1E3048);

              &:hover {
                background: var(--border-light, #2A4060);
              }
            }
          }
        }
      }
    }
  }
}
</style>

<!-- Dialog 样式 - 必须使用全局样式（不带 scoped） -->
<style lang="scss">
.log-detail-dialog {
  // 浅色模式（默认）
  .el-dialog {
    max-height: 80vh !important;
    margin-top: 10vh !important;
    display: flex;
    flex-direction: column;
  }

  .el-dialog__body {
    max-height: calc(80vh - 120px) !important;
    overflow-y: auto !important;
    flex: 1;
  }
}

// 深色模式覆盖
html.dark {
  .log-detail-dialog {
    .el-dialog {
      background: var(--bg-card, #111D2E) !important;

      .el-dialog__header {
        background: var(--bg-card, #111D2E);
        border-bottom-color: var(--border-base, #1E3048);

        .el-dialog__title {
          color: var(--text-primary, #E2E8F0);
        }

        .el-dialog__headerbtn {
          .el-dialog__close {
            color: var(--text-secondary, #94A3B8);

            &:hover {
              color: var(--text-primary, #E2E8F0);
            }
          }
        }
      }

      .el-dialog__body {
        background: var(--bg-card, #111D2E);
      }
    }
  }
}
</style>
