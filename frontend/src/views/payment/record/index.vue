<template>
  <div class="payment-record-page page-container">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header-left">
        <h1 class="page-title">收款记录</h1>
      </div>
      <div class="page-header-right">
        <el-button type="primary" @click="$router.push('/payment/register')">
          <Icon name="Plus" :size="16" style="margin-right: 4px" />
          新建收款登记
        </el-button>
      </div>
    </div>

    <!-- Filter Card -->
    <div class="filter-card">
      <el-form :inline="true" :model="filters" class="filter-form">
        <el-form-item label="状态">
          <el-select v-model="filters.status" clearable placeholder="全部" style="width: 120px">
            <el-option label="待审核" value="PENDING" />
            <el-option label="已确认" value="CONFIRMED" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款日期">
          <el-date-picker
            v-model="filters.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始"
            end-placeholder="结束"
            style="width: 240px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">
            <Icon name="Search" :size="16" />
            查询
          </el-button>
          <el-button @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Data Table -->
    <div class="data-card">
      <el-table :data="records" border size="small" v-loading="loading">
        <el-table-column label="商户名称" prop="merchantName" min-width="140" />
        <el-table-column label="收款日期" prop="paymentDate" width="110" />
        <el-table-column label="收款金额" prop="totalAmount" width="120" align="right">
          <template #default="{ row }">
            <span class="mono text-primary">{{ formatMoney(row.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="冲抵金额" prop="totalOffsetAmount" width="110" align="right">
          <template #default="{ row }">
            <span class="mono">{{ formatMoney(row.totalOffsetAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="滞纳金" prop="totalLateFee" width="100" align="right">
          <template #default="{ row }">
            <span class="mono">{{ formatMoney(row.totalLateFee) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="付款方式" width="100">
          <template #default="{ row }">
            {{ getPaymentMethodLabel(row.paymentMethod) }}
          </template>
        </el-table-column>
        <el-table-column label="提交人" prop="submitBy" width="100" />
        <el-table-column label="提交时间" prop="submitTime" width="160">
          <template #default="{ row }">
            {{ formatDateTime(row.submitTime) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small" round>
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button type="success" size="small" link @click="handleConfirm(row)">通过</el-button>
              <el-button type="danger" size="small" link @click="handleReject(row)">驳回</el-button>
            </template>
            <el-button type="primary" size="small" link @click="showDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- Pagination -->
      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </div>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" title="收款记录详情" width="700px">
      <template v-if="detail">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="商户名称">{{ detail.merchantName }}</el-descriptions-item>
          <el-descriptions-item label="收款日期">{{ detail.paymentDate }}</el-descriptions-item>
          <el-descriptions-item label="付款方式">{{ getPaymentMethodLabel(detail.paymentMethod) }}</el-descriptions-item>
          <el-descriptions-item label="银行回单号">{{ detail.bankReceiptNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="收款金额">{{ formatMoney(detail.totalAmount) }}</el-descriptions-item>
          <el-descriptions-item label="冲抵金额">{{ formatMoney(detail.totalOffsetAmount) }}</el-descriptions-item>
          <el-descriptions-item label="滞纳金">{{ formatMoney(detail.totalLateFee) }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="getStatusType(detail.status)" size="small">{{ getStatusLabel(detail.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="提交人">{{ detail.submitBy }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(detail.submitTime) }}</el-descriptions-item>
          <el-descriptions-item label="审核人">{{ detail.confirmBy || '-' }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ formatDateTime(detail.confirmTime) }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.remark || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.rejectReason" label="驳回原因" :span="2">
            <span class="text-danger">{{ detail.rejectReason }}</span>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paymentRecordApi } from '@/api/payment/record'

const loading = ref(false)
const records = ref([])
const detailVisible = ref(false)
const detail = ref(null)

const filters = reactive({
  status: '',
  dateRange: null
})

const pagination = reactive({
  page: 1,
  size: 20,
  total: 0
})

onMounted(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size,
      status: filters.status || undefined,
      dateStart: filters.dateRange?.[0] || undefined,
      dateEnd: filters.dateRange?.[1] || undefined
    }
    const res = await paymentRecordApi.getPage(params)
    records.value = res.data?.records || res.records || []
    pagination.total = Number(res.data?.total || res.total) || 0
  } catch (e) {
    console.error('Failed to load records:', e)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.status = ''
  filters.dateRange = null
  pagination.page = 1
  loadData()
}

async function handleConfirm(row) {
  try {
    await ElMessageBox.confirm(
      `确认审核通过该收款记录？\n商户：${row.merchantName}\n金额：${formatMoney(row.totalAmount)}`,
      '审核通过',
      { type: 'info' }
    )
    await paymentRecordApi.confirm(row.id)
    ElMessage.success('审核通过')
    loadData()
  } catch {
    // cancelled
  }
}

async function handleReject(row) {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回', {
      inputType: 'textarea',
      inputPlaceholder: '请说明驳回原因',
      inputValidator: (val) => !!val || '请输入驳回原因'
    })
    if (value) {
      await paymentRecordApi.reject(row.id, value)
      ElMessage.success('已驳回')
      loadData()
    }
  } catch {
    // cancelled
  }
}

async function showDetail(row) {
  try {
    const res = await paymentRecordApi.getDetail(row.id)
    detail.value = res.data || res
    detailVisible.value = true
  } catch {
    ElMessage.error('获取详情失败')
  }
}

// ── Helpers ──

function formatMoney(val) {
  const n = Number(val) || 0
  return '\u00A5' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatDateTime(str) {
  if (!str) return '-'
  return str.replace('T', ' ').substring(0, 19)
}

function getPaymentMethodLabel(method) {
  const map = { BANK: '银行转账', WECHAT: '微信', ALIPAY: '支付宝', CASH: '现金', CHECK: '支票' }
  return map[method] || method || '-'
}

function getStatusLabel(status) {
  const map = { PENDING: '待审核', CONFIRMED: '已确认', REJECTED: '已驳回' }
  return map[status] || status
}

function getStatusType(status) {
  const map = { PENDING: 'warning', CONFIRMED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}
</script>

<style lang="scss" scoped>
.payment-record-page {
  padding: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-bold);
  color: var(--text-primary);
}

.filter-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
  margin-bottom: 16px;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.data-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.mono {
  font-family: var(--font-family-number);
}

.text-primary { color: var(--primary); }
.text-danger { color: var(--danger); }
</style>
