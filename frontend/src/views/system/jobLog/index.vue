<template>
  <div class="job-log-management">
    <div class="page-header">
      <h2>{{ t('systemMgmt.jobLog.title') }}</h2>
      <p>{{ t('systemMgmt.jobLog.subtitle') }}</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <div class="search-box">
          <el-select
            v-model="searchParams.taskName"
            :placeholder="t('systemMgmt.jobLog.allTasks')"
            clearable
            style="width: 180px;"
          >
            <el-option
              v-for="name in taskNames"
              :key="name"
              :label="name"
              :value="name"
            />
          </el-select>
          <el-select
            v-model="searchParams.status"
            :placeholder="t('systemMgmt.jobLog.status')"
            clearable
            style="width: 120px;"
          >
            <el-option :label="t('systemMgmt.jobLog.success')" :value="0" />
            <el-option :label="t('systemMgmt.jobLog.fail')" :value="1" />
          </el-select>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            :range-separator="t('common.to')"
            :start-placeholder="t('common.startDate')"
            :end-placeholder="t('common.endDate')"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 280px;"
          />
        </div>
        <div class="action-box">
          <el-button type="danger" plain @click="handleClean" v-if="hasPermission('system:job:remove')">
            <el-icon><Delete /></el-icon>
            {{ t('systemMgmt.jobLog.cleanLogs') }}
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
        <el-table-column prop="id" :label="'ID'" width="70" />
        <el-table-column prop="taskName" :label="t('systemMgmt.jobLog.taskName')" min-width="160" show-overflow-tooltip />
        <el-table-column prop="cronExpr" :label="t('systemMgmt.jobLog.cronExpr')" width="130" />
        <el-table-column prop="status" :label="t('systemMgmt.jobLog.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'" size="small">
              {{ row.status === 0 ? t('systemMgmt.jobLog.success') : t('systemMgmt.jobLog.fail') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" :label="t('systemMgmt.jobLog.startTime')" width="160" />
        <el-table-column prop="durationMs" :label="t('systemMgmt.jobLog.duration')" width="100" align="center">
          <template #default="{ row }">
            {{ row.durationMs != null ? row.durationMs : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="resultMsg" :label="t('systemMgmt.jobLog.resultMsg')" min-width="150" show-overflow-tooltip />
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
        :page-sizes="[10, 20, 50, 100]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
      />
    </div>

    <!-- 日志详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="t('systemMgmt.jobLog.logDetail')"
      width="700px"
      class="job-log-detail-dialog"
      :close-on-click-modal="false"
    >
      <div class="detail-content" v-if="currentLog">
        <div class="detail-row">
          <span class="detail-label">ID</span>
          <span class="detail-value">{{ currentLog.id }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.jobLog.taskName') }}</span>
          <span class="detail-value">{{ currentLog.taskName }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.jobLog.taskGroup') }}</span>
          <span class="detail-value">{{ currentLog.taskGroup || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.jobLog.cronExpr') }}</span>
          <span class="detail-value">{{ currentLog.cronExpr || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.jobLog.status') }}</span>
          <span class="detail-value">
            <el-tag :type="currentLog.status === 0 ? 'success' : 'danger'" size="small">
              {{ currentLog.status === 0 ? t('systemMgmt.jobLog.success') : t('systemMgmt.jobLog.fail') }}
            </el-tag>
          </span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.jobLog.startTime') }}</span>
          <span class="detail-value">{{ currentLog.startTime }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.jobLog.endTime') }}</span>
          <span class="detail-value">{{ currentLog.endTime || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('systemMgmt.jobLog.duration') }}</span>
          <span class="detail-value">{{ currentLog.durationMs != null ? currentLog.durationMs + ' ms' : '-' }}</span>
        </div>
        <div class="detail-row" v-if="currentLog.resultMsg">
          <span class="detail-label">{{ t('systemMgmt.jobLog.resultMsg') }}</span>
          <span class="detail-value">{{ currentLog.resultMsg }}</span>
        </div>
        <div class="detail-row block-row" v-if="currentLog.errorMsg">
          <span class="detail-label">{{ t('systemMgmt.jobLog.errorMsg') }}</span>
          <div class="detail-value code-block">
            <pre>{{ currentLog.errorMsg }}</pre>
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
import { Delete, Search } from 'lucide-vue-next'
import { useUserStore } from '@/stores/user'
import { getJobLogPage, getTaskNames, cleanJobLogs } from '@/api/system/jobLog'

const { t } = useI18n()
const userStore = useUserStore()

const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

const loading = ref(false)
const logList = ref([])
const taskNames = ref([])
const dateRange = ref([])
const detailDialogVisible = ref(false)
const currentLog = ref(null)

const searchParams = reactive({
  taskName: null,
  status: null
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

const loadTaskNames = async () => {
  try {
    const res = await getTaskNames()
    if (res.code === 200) {
      taskNames.value = res.data || []
    }
  } catch (e) {
    console.error('加载任务名称失败:', e)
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
    const res = await getJobLogPage(params)
    if (res.code === 200) {
      logList.value = res.data.rows || []
      pagination.total = Number(res.data.total) || 0
    } else {
      ElMessage.error(res.message || t('systemMgmt.jobLog.fetchFailed'))
    }
  } catch (error) {
    console.error('加载任务日志失败:', error)
    ElMessage.error(t('systemMgmt.jobLog.fetchFailed'))
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.pageNum = 1
  loadLogList()
}

const handleReset = () => {
  searchParams.taskName = null
  searchParams.status = null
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
      t('systemMgmt.jobLog.cleanConfirm'),
      t('common.warning'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    )
    const res = await cleanJobLogs()
    if (res.code === 200) {
      ElMessage.success(t('systemMgmt.jobLog.cleanSuccess'))
      loadLogList()
    } else {
      ElMessage.error(res.message || t('systemMgmt.jobLog.cleanFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('清理任务日志失败:', error)
    }
  }
}

onMounted(() => {
  loadTaskNames()
  loadLogList()
})

watch(() => [pagination.pageNum, pagination.pageSize], () => {
  loadLogList()
})
</script>

<style lang="scss" scoped>
.job-log-management {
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
          color: #e74c3c;
          white-space: pre-wrap;
          word-break: break-all;
          max-height: 300px;
          overflow-y: auto;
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
</style>

<style lang="scss">
.job-log-detail-dialog {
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

html.dark {
  .job-log-detail-dialog {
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
