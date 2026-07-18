<template>
  <div class="page-container">
    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="供应商">
          <el-select v-model="queryParams.partnerId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
            <el-option v-for="item in partnerList" :key="item.id" :label="item.merchantName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="queryParams.billSource" placeholder="全部" clearable style="width: 130px" :teleported="false">
            <el-option label="采购入库" value="PURCHASE" />
            <el-option label="代销结算" value="CONSIGN" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="未付款" value="UNPAID" />
            <el-option label="部分付款" value="PARTIAL" />
            <el-option label="已结清" value="SETTLED" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 240px"
            :teleported="false"
            @change="handleDateChange"
          />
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

    <!-- KPI 统计卡片 -->
    <el-row :gutter="16" class="summary-cards">
      <el-col :span="8">
        <div class="summary-card">
          <div class="summary-icon gross">
            <Receipt :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">应付总额</div>
            <div class="summary-value">{{ formatMoney(summary.totalGross) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="summary-card">
          <div class="summary-icon paid">
            <CheckCircle :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">已付金额</div>
            <div class="summary-value text-success">{{ formatMoney(summary.totalPaid) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="summary-card">
          <div class="summary-icon unpaid">
            <Clock :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">未付金额</div>
            <div class="summary-value text-danger">{{ formatMoney(summary.totalUnpaid) }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="tableData" size="small" stripe border show-overflow-tooltip>
      <el-table-column prop="billNo" label="账单编号" min-width="140" />
      <el-table-column prop="partnerName" label="供应商" min-width="120" />
      <el-table-column prop="billSource" label="来源" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="row.billSource === 'PURCHASE' ? 'primary' : 'warning'" size="small">
            {{ row.billSource === 'PURCHASE' ? '采购入库' : '代销结算' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="grossAmount" label="应付金额" width="120" align="right">
        <template #default="{ row }">
          <span class="money">{{ (Number(row.grossAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="paidAmount" label="已付金额" width="120" align="right">
        <template #default="{ row }">
          <span class="money text-success">{{ (Number(row.paidAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="unpaidAmount" label="未付金额" width="120" align="right">
        <template #default="{ row }">
          <span class="money text-danger">{{ (Number(row.unpaidAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="dueDate" label="到期日" width="120" />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="payableStatusType(row.status)" size="small">
            {{ payableStatusLabel(row.status) }}
          </el-tag>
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
import * as api from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const partnerList = ref([])
const dateRange = ref(null)

const summary = reactive({
  totalGross: 0,
  totalPaid: 0,
  totalUnpaid: 0
})

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  partnerId: null,
  billSource: '',
  status: '',
  startDate: '',
  endDate: ''
})

function payableStatusType(status) {
  const map = { UNPAID: 'danger', PARTIAL: 'warning', SETTLED: 'success' }
  return map[status] || 'info'
}

function payableStatusLabel(status) {
  const map = { UNPAID: '未付款', PARTIAL: '部分付款', SETTLED: '已结清' }
  return map[status] || status
}

function formatMoney(val) {
  const n = Number(val) || 0
  return '¥' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function handleDateChange(val) {
  queryParams.startDate = val ? val[0] : ''
  queryParams.endDate = val ? val[1] : ''
}

// 加载列表
async function loadData() {
  loading.value = true
  try {
    const res = await api.getPayablePage(queryParams)
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (e) {
    console.error('获取应付账款列表失败:', e)
  } finally {
    loading.value = false
  }
}

// 加载汇总
async function loadSummary() {
  try {
    const res = await api.getPayableSummary(queryParams)
    const data = res.data || {}
    summary.totalGross = data.totalGross || 0
    summary.totalPaid = data.totalPaid || 0
    summary.totalUnpaid = data.totalUnpaid || 0
  } catch (e) {
    console.error('获取应付汇总失败:', e)
  }
}

// 加载供应商下拉
async function loadPartners() {
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 200 }).catch(() => ({ data: { records: [] } }))
    partnerList.value = res.data?.records || []
  } catch (e) {
    console.error('加载供应商列表失败:', e)
  }
}

function handleQuery() {
  queryParams.pageNum = 1
  loadData()
  loadSummary()
}

function resetQuery() {
  queryParams.pageNum = 1
  queryParams.pageSize = 20
  queryParams.partnerId = null
  queryParams.billSource = ''
  queryParams.status = ''
  queryParams.startDate = ''
  queryParams.endDate = ''
  dateRange.value = null
  loadData()
  loadSummary()
}

onMounted(() => {
  loadData()
  loadSummary()
  loadPartners()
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

.summary-cards {
  margin-bottom: 16px;

  .summary-card {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;

    .summary-icon {
      width: 44px;
      height: 44px;
      border-radius: 8px;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;

      &.gross {
        background: var(--bg-primary-light);
        color: var(--primary);
      }

      &.paid {
        background: var(--bg-success-light);
        color: var(--success);
      }

      &.unpaid {
        background: var(--bg-danger-light);
        color: var(--danger);
      }
    }

    .summary-content {
      .summary-label {
        font-size: 12px;
        color: var(--text-secondary);
        margin-bottom: 4px;
      }

      .summary-value {
        font-size: 18px;
        font-weight: 600;
        color: var(--text-primary);

        &.text-success { color: var(--success); }
        &.text-danger { color: var(--danger); }
      }
    }
  }
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.money {
  font-family: var(--font-family-number);
}

.text-success { color: var(--success); }
.text-danger { color: var(--danger); }
</style>
