<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="流程状态" prop="status">
        <el-select
          v-model="queryParams.status"
          placeholder="请选择流程状态"
          clearable
          style="width: 150px"
        >
          <el-option label="全部" value="" />
          <el-option label="进行中" value="RUNNING" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="已驳回" value="REJECTED" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键词" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入业务标题/流程名称"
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
    <el-table v-loading="loading" :data="instanceList">
      <el-table-column label="流程名称" prop="processName" min-width="150" show-overflow-tooltip />
      <el-table-column label="业务标题" prop="businessTitle" min-width="200" show-overflow-tooltip />
      <el-table-column label="当前节点" prop="currentNodeName" width="150" show-overflow-tooltip />
      <el-table-column label="流程状态" prop="instanceStatus" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.instanceStatus)">
            {{ getStatusName(row.instanceStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发起时间" prop="startTime" width="180" align="center">
        <template #default="{ row }">
          {{ parseTime(row.startTime) }}
        </template>
      </el-table-column>
      <el-table-column label="结束时间" prop="endTime" width="180" align="center">
        <template #default="{ row }">
          {{ row.endTime ? parseTime(row.endTime) : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleProgress(row)">
            进度
          </el-button>
          <el-button type="info" link @click="handleDetail(row)">
            详情
          </el-button>
          <el-dropdown v-if="row.instanceStatus === 'RUNNING'" trigger="click" @command="(cmd) => handleCommand(cmd, row)">
            <el-button link type="info">
              <Icon name="MoreVertical" :size="14" />
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="withdraw">
                  撤回
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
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
      title="流程进度"
      v-model="progressVisible"
      width="600px"
      append-to-body
    >
      <ApprovalHistory :records="approvalRecords" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyInitiatedPage, withdrawProcess, getApprovalRecords } from '@/api/workflow/instance'
import { parseTime } from '@/utils'
import ApprovalHistory from '@/components/workflow/ApprovalHistory.vue'

const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const instanceList = ref([])
const progressVisible = ref(false)
const approvalRecords = ref([])

const queryParams = ref({
  page: 1,
  size: 20,
  status: '',
  keyword: ''
})

const getList = async () => {
  loading.value = true
  try {
    const res = await getMyInitiatedPage(queryParams.value)
    instanceList.value = res.data?.records || []
    total.value = res.data?.total || 0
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
    const res = await getApprovalRecords(row.id)
    approvalRecords.value = res.data || []
    progressVisible.value = true
  } catch (error) {
    console.error('获取审批记录失败', error)
    ElMessage.error('获取审批记录失败')
  }
}

const handleWithdraw = (row) => {
  ElMessageBox.prompt('请输入撤回原因', '撤回确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPlaceholder: '请输入撤回原因（可选）',
    type: 'warning'
  }).then(async ({ value }) => {
    try {
      await withdrawProcess(row.id, value)
      ElMessage.success('撤回成功')
      getList()
    } catch (error) {
      ElMessage.error(error.message || '撤回失败')
    }
  }).catch(() => {})
}

const handleCommand = (command, row) => {
  if (command === 'withdraw') {
    handleWithdraw(row)
  }
}

const handleDetail = (row) => {
  // TODO: 跳转到业务详情页
  console.log('查看详情', row)
}

const getStatusType = (status) => {
  const typeMap = {
    'RUNNING': 'primary',
    'COMPLETED': 'success',
    'REJECTED': 'danger',
    'CANCELLED': 'info',
    'SUSPENDED': 'warning'
  }
  return typeMap[status] || ''
}

const getStatusName = (status) => {
  const statusMap = {
    'RUNNING': '进行中',
    'COMPLETED': '已完成',
    'REJECTED': '已驳回',
    'CANCELLED': '已取消',
    'SUSPENDED': '已挂起'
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
</style>
