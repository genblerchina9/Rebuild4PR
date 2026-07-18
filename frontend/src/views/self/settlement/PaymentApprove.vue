<template>
  <div class="page-container">
    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 130px" :teleported="false">
            <el-option label="待审批" value="PENDING" />
            <el-option label="已确认" value="CONFIRMED" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="queryParams.keyword" placeholder="付款单号/供应商" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Search :size="14" />
            搜索
          </el-button>
          <el-button @click="resetQuery">
            <RefreshCcw :size="14" />
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="tableData" size="small" stripe border show-overflow-tooltip>
      <el-table-column prop="paymentNo" label="付款单号" min-width="140" />
      <el-table-column prop="partnerName" label="供应商" min-width="120" />
      <el-table-column prop="amount" label="金额" width="120" align="right">
        <template #default="{ row }">
          <span class="money">{{ (Number(row.amount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="paymentMethod" label="付款方式" width="110" align="center">
        <template #default="{ row }">
          {{ paymentMethodLabel(row.paymentMethod) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="paymentStatusType(row.status)" size="small">
            {{ paymentStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="applyDate" label="申请日期" width="120" />
      <el-table-column prop="applicantName" label="申请人" width="100" />
      <el-table-column label="操作" width="180" fixed="right" align="center">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING'">
            <el-button type="success" size="small" link @click="handleApprove(row)">
              <CheckCircle :size="14" />
              通过
            </el-button>
            <el-button type="danger" size="small" link @click="handleReject(row)">
              <XCircle :size="14" />
              驳回
            </el-button>
          </template>
          <span v-else class="text-muted">已处理</span>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @current-change="loadData"
        @size-change="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/self/index'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  status: '',
  keyword: ''
})

function paymentMethodLabel(method) {
  const map = { BANK_TRANSFER: '银行转账', CASH: '现金', CHECK: '支票' }
  return map[method] || method
}

function paymentStatusType(status) {
  const map = { PENDING: 'warning', CONFIRMED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

function paymentStatusLabel(status) {
  const map = { PENDING: '待审批', CONFIRMED: '已确认', REJECTED: '已驳回' }
  return map[status] || status
}

// 加载列表
async function loadData() {
  loading.value = true
  try {
    const res = await api.getPaymentPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (e) {
    console.error('获取付款审批列表失败:', e)
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  queryParams.pageNum = 1
  loadData()
}

function resetQuery() {
  queryParams.pageNum = 1
  queryParams.pageSize = 20
  queryParams.status = ''
  queryParams.keyword = ''
  loadData()
}

async function handleApprove(row) {
  try {
    await ElMessageBox.confirm(
      `确认通过付款单 "${row.paymentNo}"（金额 ${(Number(row.amount) || 0).toFixed(2)}）？`,
      '审批确认',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    await api.confirmPayment(row.id)
    ElMessage.success('审批通过')
    loadData()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('审批通过失败:', e)
    }
  }
}

async function handleReject(row) {
  try {
    await ElMessageBox.confirm(
      `确认驳回付款单 "${row.paymentNo}"？`,
      '驳回确认',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    await api.rejectPayment(row.id)
    ElMessage.success('已驳回')
    loadData()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('驳回失败:', e)
    }
  }
}

onMounted(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 20px;
}

.filter-section {
  padding: 16px;
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: 8px;
  margin-bottom: 16px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.money {
  font-family: var(--font-family-number);
}

.text-muted {
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
