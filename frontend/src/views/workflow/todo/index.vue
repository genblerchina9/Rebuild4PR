<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item :label="t('workflow.todo.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('workflow.todo.keywordPlaceholder')"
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
    <el-table v-loading="loading" :data="taskList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="t('workflow.todo.taskName')" prop="taskName" min-width="150" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.todo.businessTitle')" prop="businessTitle" min-width="200" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.todo.businessType')" prop="businessType" width="100" align="center">
        <template #default="{ row }">
          <el-tag>{{ getBusinessTypeName(row.businessType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.todo.taskStatus')" prop="taskStatus" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.taskStatus)">
            {{ getStatusName(row.taskStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.todo.receiveTime')" prop="receiveTime" width="180" align="center" sortable>
        <template #default="{ row }">
          {{ parseTime(row.receiveTime) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="120" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button type="primary" link size="small" @click="handleApproval(row)">
              {{ t('workflow.todo.approval') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="detail">
                    <Icon name="FileText" :size="14" style="margin-right: 6px;" />
                    {{ t('common.detail') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="transfer">
                    <Icon name="Forward" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('workflow.todo.transfer') }}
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

    <!-- 审批弹窗 -->
    <ApprovalForm
      v-model="approvalVisible"
      :task-id="currentTask?.id"
      :task-name="currentTask?.taskName"
      @success="getList"
    />

    <!-- 转办弹窗 -->
    <TransferDialog
      v-model="transferVisible"
      :task-id="currentTask?.id"
      type="transfer"
      @success="getList"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { getTodoPage } from '@/api/workflow/task'
import { parseTime } from '@/utils'
import ApprovalForm from '@/components/workflow/ApprovalForm.vue'
import TransferDialog from '@/components/workflow/TransferDialog.vue'
import { useBusinessTypes } from '@/composables/useBusinessTypes'

const { t } = useI18n()
const { getTypeName: getBusinessTypeName } = useBusinessTypes()
const router = useRouter()

const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const taskList = ref([])
const selectedIds = ref([])
const currentTask = ref(null)
const approvalVisible = ref(false)
const transferVisible = ref(false)

const queryParams = ref({
  page: 1,
  size: 20,
  keyword: ''
})

const getList = async () => {
  loading.value = true
  try {
    const res = await getTodoPage(queryParams.value)
    taskList.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (error) {
    console.error('获取待办任务列表失败', error)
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
    keyword: ''
  }
  getList()
}

const handleRefresh = () => {
  getList()
}

const handleSelectionChange = (selection) => {
  selectedIds.value = selection.map(item => item.id)
}

const handleApproval = (row) => {
  currentTask.value = row
  approvalVisible.value = true
}

const handleTransfer = (row) => {
  currentTask.value = row
  transferVisible.value = true
}

const handleCommand = (command, row) => {
  switch (command) {
    case 'detail':
      handleDetail(row)
      break
    case 'transfer':
      handleTransfer(row)
      break
  }
}

const getBusinessUrl = (row) => {
  // 合同类业务类型（CONTRACT / CONTRACT_NEW / CONTRACT_RENEWAL / CONTRACT_AMENDMENT）统一跳转合同详情
  if (row.businessType && row.businessType.startsWith('CONTRACT')) {
    return '/contract/rent?id=' + row.businessId + '&taskId=' + row.id
  }
  const urlMap = {
    'INTENTION_CONVERT': '/merchant/workbench',
    'MERCHANT_ENTRY': '/merchant/workbench',
    'MERCHANT_EXIT': '/merchant/workbench'
  }
  return urlMap[row.businessType] || null
}

const handleDetail = (row) => {
  const url = getBusinessUrl(row)
  if (url) {
    router.push(url)
  } else {
    ElMessage.info(t('workflow.initiated.noBusinessUrl'))
  }
}

const getStatusType = (status) => {
  const typeMap = {
    'PENDING': 'warning',
    'CLAIMED': 'primary'
  }
  return typeMap[status] || 'info'
}

const getStatusName = (status) => {
  const statusMap = {
    'PENDING': t('workflow.todo.statusPending'),
    'CLAIMED': t('workflow.todo.statusClaimed')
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
</style>
