<template>
  <div class="page-container">
    <!-- 搜索区域 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item :label="t('workflow.initiated.processStatus')" prop="status">
        <el-select
          v-model="queryParams.status"
          :placeholder="t('workflow.initiated.processStatusPlaceholder')"
          clearable
          style="width: 150px"
        >
          <el-option :label="t('workflow.initiated.statusAll')" value="" />
          <el-option :label="t('workflow.initiated.statusRunning')" value="RUNNING" />
          <el-option :label="t('workflow.initiated.statusCompleted')" value="COMPLETED" />
          <el-option :label="t('workflow.initiated.statusRejected')" value="REJECTED" />
          <el-option :label="t('workflow.initiated.statusCancelled')" value="CANCELLED" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('workflow.initiated.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('workflow.initiated.keywordPlaceholder')"
          clearable
          style="width: 240px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <el-icon><Search /></el-icon>{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <el-icon><Refresh /></el-icon>{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="info" plain @click="handleRefresh">
          <el-icon><Refresh /></el-icon>{{ t('common.refresh') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="instanceList">
      <el-table-column :label="t('workflow.initiated.processName')" prop="processName" min-width="150" sortable show-overflow-tooltip />
      <el-table-column label="流程实例ID" prop="id" width="200" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="instance-id">{{ row.id }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.initiated.businessTitle')" prop="businessTitle" min-width="200" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.initiated.currentNode')" prop="currentNodeName" width="150" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.initiated.instanceStatus')" prop="instanceStatus" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.instanceStatus)">
            {{ getStatusName(row.instanceStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.initiated.startTime')" prop="startTime" width="180" align="center" sortable>
        <template #default="{ row }">
          {{ parseTime(row.startTime) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.initiated.endTime')" prop="endTime" width="180" align="center" sortable>
        <template #default="{ row }">
          {{ row.endTime ? parseTime(row.endTime) : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="150" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button type="primary" link size="small" @click="handleProgress(row)">
              {{ t('workflow.initiated.progress') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more">
                <MoreVertical :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="detail">
                    <FileText :size="14" style="margin-right: 6px;" />
                    {{ t('common.detail') }}
                  </el-dropdown-item>
                  <el-dropdown-item v-if="(row.instanceStatus === 'REJECTED' || row.instanceStatus === 'CANCELLED') && isLatestResumable(row)" command="continue" divided>
                    <RefreshCw :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    继续发起
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.instanceStatus === 'RUNNING'" command="withdraw">
                    <Undo2 :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('workflow.initiated.withdraw') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container" v-show="total > 0">
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 流程进度弹窗 -->
    <el-dialog
      :title="t('workflow.initiated.progressDialogTitle')"
      v-model="progressVisible"
      width="700px"
      append-to-body
      class="progress-dialog"
    >
      <ApprovalHistory :records="approvalRecords" :process-instance-id="currentProcessInstanceId" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { Search, Refresh } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyInitiatedPage, withdrawProcess, getApprovalRecords } from '@/api/workflow/instance'
import { parseTime } from '@/utils'
import ApprovalHistory from '@/components/workflow/ApprovalHistory.vue'

const { t } = useI18n()
const router = useRouter()

const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const instanceList = ref([])
const progressVisible = ref(false)
const approvalRecords = ref([])
const currentProcessInstanceId = ref(null)

const queryParams = ref({
  page: 1,
  size: 20,
  status: '',
  keyword: ''
})

// 追踪每个业务最新可继续发起的记录（REJECTED 或 CANCELLED 状态，只有最新一条可以继续发起）
const latestResumableMap = computed(() => {
  const map = {}
  instanceList.value.forEach(row => {
    if (row.instanceStatus === 'REJECTED' || row.instanceStatus === 'CANCELLED') {
      const key = `${row.businessType}_${row.businessId}`
      if (!map[key] || (row.createTime && row.createTime > map[key].createTime)) {
        map[key] = row
      }
    }
  })
  return map
})

// 判断某条记录是否是该业务最新可继续发起的记录
const isLatestResumable = (row) => {
  if (row.instanceStatus !== 'REJECTED' && row.instanceStatus !== 'CANCELLED') return false
  const key = `${row.businessType}_${row.businessId}`
  return latestResumableMap.value[key]?.id === row.id
}

const getList = async () => {
  loading.value = true
  try {
    const res = await getMyInitiatedPage(queryParams.value)
    instanceList.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (error) {
    console.error('获取我发起的流程列表失败', error)
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.value.page = 1
  getList()
}

const resetQuery = () => {
  queryParams.value = {
    page: 1,
    size: 20,
    status: '',
    keyword: ''
  }
  getList()
}

const handleRefresh = () => {
  getList()
}

const handleProgress = async (row) => {
  try {
    currentProcessInstanceId.value = row.id
    const res = await getApprovalRecords(row.id)
    approvalRecords.value = res.data || []
    progressVisible.value = true
  } catch (error) {
    console.error('获取审批记录失败', error)
    ElMessage.error(t('workflow.initiated.getApprovalRecordsFailed'))
  }
}

const handleWithdraw = (row) => {
  ElMessageBox.prompt(t('workflow.initiated.withdrawReasonPlaceholder'), t('workflow.initiated.withdrawConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    inputPlaceholder: t('workflow.initiated.withdrawReasonPlaceholder'),
    type: 'warning'
  }).then(async ({ value }) => {
    try {
      await withdrawProcess(row.id, value)
      ElMessage.success(t('workflow.initiated.withdrawSuccess'))
      getList()
    } catch (error) {
      ElMessage.error(error.message || t('workflow.initiated.withdrawFailed'))
    }
  }).catch(() => {})
}

const handleCommand = (command, row) => {
  switch (command) {
    case 'detail':
      handleDetail(row)
      break
    case 'withdraw':
      handleWithdraw(row)
      break
    case 'continue':
      handleContinue(row)
      break
  }
}

const handleDetail = (row) => {
  const url = row.businessUrl || buildBusinessUrl(row.businessType, row.businessId)
  if (url) {
    router.push(url)
  } else {
    ElMessage.info(t('workflow.initiated.noBusinessUrl'))
  }
}

// 根据业务类型和业务ID构建详情页URL
const buildBusinessUrl = (businessType, businessId) => {
  if (!businessType || !businessId) return null
  // 联营合同子类型
  if (businessType.startsWith('JOINT_CONTRACT')) {
    return `/contract/joint-contract?id=${businessId}`
  }
  // 租赁合同类
  if (businessType.startsWith('CONTRACT')) {
    return `/contract/rent?id=${businessId}`
  }
  // 账单
  if (businessType === 'BILL') {
    return `/bill/detail/${businessId}`
  }
  // 退场
  if (businessType === 'CONTRACT_TERMINATION') {
    return `/merchant-exit?id=${businessId}`
  }
  return null
}

// 继续发起 - 跳转到业务详情页
const handleContinue = (row) => {
  // 直接跳转到业务详情页，让用户先看到详细内容再操作
  const url = row.businessUrl || buildBusinessUrl(row.businessType, row.businessId)
  if (url) {
    router.push(url)
  } else {
    ElMessage.info('无法构建业务详情页链接')
  }
}

const getStatusType = (status) => {
  const typeMap = {
    'RUNNING': 'primary',
    'COMPLETED': 'success',
    'REJECTED': 'danger',
    'CANCELLED': 'info',
    'SUSPENDED': 'warning',
    'SUPERSEDED': 'info'
  }
  return typeMap[status] || 'info'
}

const getStatusName = (status) => {
  const statusMap = {
    'RUNNING': t('workflow.initiated.statusRunning'),
    'COMPLETED': t('workflow.initiated.statusCompleted'),
    'REJECTED': t('workflow.initiated.statusRejected'),
    'CANCELLED': t('workflow.initiated.statusCancelled'),
    'SUSPENDED': t('workflow.initiated.statusSuspended'),
    'SUPERSEDED': '已废弃'
  }
  return statusMap[status] || status
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.mb8 {
  margin-bottom: 8px;
}

.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}

.instance-id {
  font-family: monospace;
  font-size: 12px;
  color: var(--text-secondary);
}
</style>

<!-- append-to-body 的 dialog 需要非 scoped 样式 -->
<style lang="scss">
.progress-dialog {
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
</style>
