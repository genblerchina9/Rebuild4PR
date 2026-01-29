<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="关键词" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入业务标题/任务名称"
          clearable
          style="width: 240px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <el-icon><Search /></el-icon>搜索
        </el-button>
        <el-button @click="resetQuery">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="info" plain @click="handleRefresh">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
      </el-col>
    </el-row>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="taskList">
      <el-table-column label="任务名称" prop="taskName" min-width="150" show-overflow-tooltip />
      <el-table-column label="业务标题" prop="businessTitle" min-width="200" show-overflow-tooltip />
      <el-table-column label="业务类型" prop="businessType" width="100" align="center">
        <template #default="{ row }">
          <el-tag>{{ getBusinessTypeName(row.businessType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审批动作" prop="action" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getActionType(row.action)">
            {{ getActionName(row.action) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审批意见" prop="comment" min-width="150" show-overflow-tooltip />
      <el-table-column label="完成时间" prop="completeTime" width="180" align="center">
        <template #default="{ row }">
          {{ parseTime(row.completeTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" align="center" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleDetail(row)">
            详情
          </el-button>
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
import { Search, Refresh } from '@element-plus/icons-vue'
import { getDonePage } from '@/api/workflow/task'
import { parseTime } from '@/utils'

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
    total.value = res.data?.total || 0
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

const handleDetail = (row) => {
  // TODO: 跳转到业务详情页或流程详情页
  console.log('查看详情', row)
}

const getBusinessTypeName = (type) => {
  const typeMap = {
    'CONTRACT': '合同',
    'MERCHANT': '招商',
    'OTHER': '其他'
  }
  return typeMap[type] || type
}

const getActionType = (action) => {
  const typeMap = {
    'APPROVE': 'success',
    'REJECT': 'danger',
    'TRANSFER': 'warning',
    'DELEGATE': 'warning'
  }
  return typeMap[action] || ''
}

const getActionName = (action) => {
  const actionMap = {
    'APPROVE': '通过',
    'REJECT': '驳回',
    'TRANSFER': '转办',
    'DELEGATE': '委托'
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
</style>
