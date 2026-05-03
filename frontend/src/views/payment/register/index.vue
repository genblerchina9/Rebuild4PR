<template>
  <div class="payment-register-page page-container">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header-left">
        <h1 class="page-title">收款登记</h1>
      </div>
      <div class="page-header-right">
        <el-button type="primary" @click="$router.push('/payment/register/add')">
          <Icon name="Plus" :size="16" style="margin-right: 4px" />
          新增收款
        </el-button>
      </div>
    </div>

    <!-- Filter Card -->
    <div class="filter-card">
      <el-form :inline="true" :model="filters" class="filter-form">
        <el-form-item label="商户">
          <el-select
            v-model="filters.merchantId"
            filterable
            remote
            reserve-keyword
            clearable
            placeholder="请选择"
            :remote-method="searchMerchant"
            :loading="merchantSearchLoading"
            style="width: 180px"
          >
            <el-option
              v-for="item in merchantOptions"
              :key="item.id"
              :label="item.merchantName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="账单周期">
          <el-date-picker
            v-model="filters.periodMonth"
            type="month"
            value-format="YYYY-MM"
            placeholder="选择月份"
            clearable
            style="width: 130px"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" clearable placeholder="全部" style="width: 110px">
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
            :shortcuts="dateShortcuts"
            style="width: 260px"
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
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button type="info" size="small" link class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-if="row.status === 'PENDING'" command="confirm">
                      <Icon name="Check" :size="14" style="margin-right: 6px;" />
                      确认
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.status !== 'CONFIRMED'" command="delete">
                      <Icon name="Trash2" :size="14" style="margin-right: 6px;" />
                      删除
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paymentRecordApi } from '@/api/payment/record'
import { getMerchantList } from '@/api/merchant/info'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const merchantOptions = ref([])
const merchantSearchLoading = ref(false)

// 日期快捷选项
const dateShortcuts = [
  {
    text: '今天',
    value: () => {
      const today = new Date().toISOString().split('T')[0]
      return [today, today]
    }
  },
  {
    text: '昨天',
    value: () => {
      const yesterday = new Date()
      yesterday.setDate(yesterday.getDate() - 1)
      const str = yesterday.toISOString().split('T')[0]
      return [str, str]
    }
  },
  {
    text: '近7天',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setDate(start.getDate() - 6)
      return [start.toISOString().split('T')[0], end.toISOString().split('T')[0]]
    }
  },
  {
    text: '本月',
    value: () => {
      const start = new Date()
      start.setDate(1)
      const end = new Date()
      return [start.toISOString().split('T')[0], end.toISOString().split('T')[0]]
    }
  }
]

// 获取今天日期
function getToday() {
  return new Date().toISOString().split('T')[0]
}

const filters = reactive({
  status: '',
  dateRange: [getToday(), getToday()], // 默认今天
  merchantId: null,
  periodMonth: null
})

const pagination = reactive({
  page: 1,
  size: 20,
  total: 0
})

onMounted(() => {
  loadData()
})

// 商户搜索
async function searchMerchant(query) {
  if (!query || query.length < 1) {
    merchantOptions.value = []
    return
  }
  merchantSearchLoading.value = true
  try {
    const res = await getMerchantList({ merchantName: query, size: 20 })
    merchantOptions.value = res.data || res.records || []
  } catch (e) {
    console.error('Failed to search merchants:', e)
  } finally {
    merchantSearchLoading.value = false
  }
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size,
      status: filters.status || undefined,
      merchantId: filters.merchantId || undefined,
      periodMonth: filters.periodMonth || undefined,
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
  filters.dateRange = [getToday(), getToday()]
  filters.merchantId = null
  filters.periodMonth = null
  pagination.page = 1
  loadData()
}

async function handleConfirm(row) {
  try {
    await ElMessageBox.confirm(
      `确认审核通过该收款记录？\n商户：${row.merchantName}\n金额：${formatMoney(row.totalAmount)}`,
      '确认收款',
      { type: 'info' }
    )
    await paymentRecordApi.confirm(row.id)
    ElMessage.success('已确认')
    loadData()
  } catch {
    // cancelled
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除该收款记录？\n商户：${row.merchantName}\n金额：${formatMoney(row.totalAmount)}`,
      '删除确认',
      { type: 'warning' }
    )
    await paymentRecordApi.delete(row.id)
    ElMessage.success('已删除')
    loadData()
  } catch {
    // cancelled
  }
}

function handleEdit(row) {
  router.push(`/payment/register/edit/${row.id}`)
}

function handleCommand(command, row) {
  if (command === 'confirm') {
    handleConfirm(row)
  } else if (command === 'delete') {
    handleDelete(row)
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
.payment-register-page {
  .page-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  .filter-card {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;
  }

  .filter-form {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .data-card {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
  }

  .pagination-wrap {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }
}

.mono {
  font-family: var(--font-family-number);
}

.text-primary { color: var(--primary); }
.text-danger { color: var(--danger); }

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
  cursor: pointer;
}
</style>
