<template>
  <div class="page-container">
    <!-- 搜索区域 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item :label="t('workflow.done.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('workflow.done.keywordPlaceholder')"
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
    <el-table v-loading="loading" :data="taskList">
      <el-table-column :label="t('workflow.done.taskName')" prop="taskName" min-width="150" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.done.businessTitle')" prop="businessTitle" min-width="200" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.done.businessType')" prop="businessType" width="100" align="center">
        <template #default="{ row }">
          <el-tag>{{ getBusinessTypeName(row.businessType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.done.action')" prop="action" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getActionType(row.action)">
            {{ getActionName(row.action) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.done.comment')" prop="comment" min-width="150" show-overflow-tooltip />
      <el-table-column :label="t('workflow.done.completeTime')" prop="completeTime" width="180" align="center" sortable>
        <template #default="{ row }">
          {{ parseTime(row.completeTime) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="80" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button type="primary" link size="small" @click="handleDetail(row)">
              {{ t('common.detail') }}
            </el-button>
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
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { getDonePage } from '@/api/workflow/task'
import { parseTime } from '@/utils'
import { useBusinessTypes } from '@/composables/useBusinessTypes'

const { t } = useI18n()
const { getTypeName: getBusinessTypeName } = useBusinessTypes()
const router = useRouter()

const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const taskList = ref([])

const queryParams = ref({
  page: 1,
  size: 20,
  keyword: ''
})

const getList = async () => {
  loading.value = true
  try {
    const res = await getDonePage(queryParams.value)
    taskList.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (error) {
    console.error('获取已办任务列表失败', error)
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

const getBusinessUrl = (row) => {
  // 合同类业务类型（CONTRACT / CONTRACT_NEW / CONTRACT_RENEWAL / CONTRACT_AMENDMENT）统一跳转合同详情
  if (row.businessType && row.businessType.startsWith('CONTRACT')) {
    return '/contract/rent?id=' + row.businessId
  }
  // 账单类型跳转账单详情页
  if (row.businessType === 'BILL') {
    return '/bill/detail/' + row.businessId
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

const getActionType = (action) => {
  const typeMap = {
    'APPROVE': 'success',
    'REJECT': 'danger',
    'TRANSFER': 'warning',
    'DELEGATE': 'warning'
  }
  return typeMap[action] || 'info'
}

const getActionName = (action) => {
  const actionMap = {
    'APPROVE': t('workflow.done.actionApprove'),
    'REJECT': t('workflow.done.actionReject'),
    'TRANSFER': t('workflow.done.actionTransfer'),
    'DELEGATE': t('workflow.done.actionDelegate')
  }
  return actionMap[action] || action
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
