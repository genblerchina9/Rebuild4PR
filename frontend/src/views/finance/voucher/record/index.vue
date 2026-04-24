<template>
  <div class="voucher-record-page page-container">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header-left">
        <h1 class="page-title">结转记录</h1>
      </div>
    </div>

    <!-- Filter Card -->
    <div class="filter-card">
      <el-form :inline="true" :model="filters" class="filter-form">
        <el-form-item label="凭证名称">
          <el-input v-model="filters.voucherName" clearable placeholder="请输入" style="width: 160px" />
        </el-form-item>
        <el-form-item label="ERP类型">
          <el-select v-model="filters.erpType" clearable placeholder="全部" style="width: 130px">
            <el-option label="用友NC" value="NC" />
            <el-option label="金蝶" value="KINGDEE" />
            <el-option label="SAP" value="SAP" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" clearable placeholder="全部" style="width: 120px">
            <el-option label="成功" value="SUCCESS" />
            <el-option label="失败" value="FAILED" />
            <el-option label="预演" value="PREVIEW" />
            <el-option label="部分成功" value="PARTIAL" />
            <el-option label="处理中" value="PROCESSING" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="filters.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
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
        <el-table-column label="凭证名称" prop="voucherName" min-width="160" show-overflow-tooltip />
        <el-table-column label="ERP类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getErpTagType(row.erpType)" size="small" round>
              {{ getErpLabel(row.erpType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="凭证日期" width="120">
          <template #default="{ row }">
            {{ formatDate(row.voucherDate) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small" round>
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="凭证号" prop="voucherNo" width="140" show-overflow-tooltip />
        <el-table-column label="录入人" prop="inputUserName" width="100" />
        <el-table-column label="录入日期" width="160">
          <template #default="{ row }">
            {{ formatDateTime(row.inputDate) }}
          </template>
        </el-table-column>
        <el-table-column label="错误信息" prop="errorMessage" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button type="primary" size="small" link @click="handleViewDetail(row)">详情</el-button>
              <el-button
                v-if="row.status === 'FAILED' || row.status === 'PARTIAL'"
                type="warning"
                size="small"
                link
                @click="handleReupload(row)"
              >重新上传</el-button>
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

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" title="结转记录详情" width="960px" destroy-on-close class="voucher-record-dialog">
      <div v-if="detailData" class="detail-content">
        <!-- Header Info -->
        <div class="detail-section">
          <h4 class="section-title">凭证头信息</h4>
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="ERP类型">
              <el-tag :type="getErpTagType(detailData.erpType)" size="small" round>
                {{ getErpLabel(detailData.erpType) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="凭证日期">{{ formatDate(detailData.voucherDate) }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="getStatusType(detailData.status)" size="small" round>
                {{ getStatusLabel(detailData.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="凭证号">{{ detailData.voucherNo || '-' }}</el-descriptions-item>
            <el-descriptions-item label="录入人">{{ detailData.inputUserName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="录入日期">{{ formatDateTime(detailData.inputDate) }}</el-descriptions-item>
            <el-descriptions-item v-if="detailData.errorMessage" label="错误信息" :span="3">
              <span class="text-danger">{{ detailData.errorMessage }}</span>
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- Entry Detail -->
        <div v-if="detailData.entries && detailData.entries.length" class="detail-section">
          <h4 class="section-title">分录明细</h4>
          <el-table :data="detailData.entries" border size="small" class="entry-detail-table">
            <el-table-column type="expand">
              <template #default="{ row }">
                <div class="expand-content">
                  <!-- Auxiliary Entries -->
                  <div v-if="row.auxiliaries && row.auxiliaries.length" class="expand-section">
                    <h5 class="expand-subtitle">辅助核算</h5>
                    <el-table :data="row.auxiliaries" border size="small">
                      <el-table-column label="核算类型编码" prop="checkTypeCode" width="130" />
                      <el-table-column label="核算类型名称" prop="checkTypeName" min-width="120" />
                      <el-table-column label="核算值编码" prop="checkValueCode" width="130" />
                      <el-table-column label="核算值名称" prop="checkValueName" min-width="120" />
                    </el-table>
                  </div>
                  <!-- Cash Flow Entries -->
                  <div v-if="row.cashFlows && row.cashFlows.length" class="expand-section">
                    <h5 class="expand-subtitle">现金流量</h5>
                    <el-table :data="row.cashFlows" border size="small">
                      <el-table-column label="流量项目编码" prop="cashFlowCode" width="130" />
                      <el-table-column label="流量项目名称" prop="cashFlowName" min-width="160" />
                      <el-table-column label="金额" width="130" align="right">
                        <template #default="{ row: cf }">
                          <span class="mono">{{ formatMoney(cf.amount) }}</span>
                        </template>
                      </el-table-column>
                      <el-table-column label="方向" prop="direction" width="80" align="center" />
                    </el-table>
                  </div>
                  <div v-if="(!row.auxiliaries || !row.auxiliaries.length) && (!row.cashFlows || !row.cashFlows.length)" class="expand-empty">
                    暂无辅助核算和现金流量数据
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="序号" prop="detailIndex" width="60" align="center" />
            <el-table-column label="科目编码" prop="subjectCode" width="120" />
            <el-table-column label="科目名称" prop="subjectName" min-width="140" />
            <el-table-column label="摘要" prop="summary" min-width="160" show-overflow-tooltip />
            <el-table-column label="借方金额" width="130" align="right">
              <template #default="{ row }">
                <span v-if="row.debitAmount && Number(row.debitAmount) > 0" class="mono text-danger">
                  {{ formatMoney(row.debitAmount) }}
                </span>
                <span v-else class="mono">-</span>
              </template>
            </el-table-column>
            <el-table-column label="贷方金额" width="130" align="right">
              <template #default="{ row }">
                <span v-if="row.creditAmount && Number(row.creditAmount) > 0" class="mono text-success">
                  {{ formatMoney(row.creditAmount) }}
                </span>
                <span v-else class="mono">-</span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- Upload Detail (Grouped) -->
        <div v-if="detailData.uploadDetails && detailData.uploadDetails.length" class="detail-section">
          <h4 class="section-title">上传明细（分组）</h4>
          <el-table :data="detailData.uploadDetails" border size="small">
            <el-table-column label="分组值" prop="groupValue" min-width="140" />
            <el-table-column label="分录行数" prop="itemCount" width="100" align="center" />
            <el-table-column label="借方合计" width="130" align="right">
              <template #default="{ row }">
                <span class="mono text-danger">{{ formatMoney(row.debitAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="贷方合计" width="130" align="right">
              <template #default="{ row }">
                <span class="mono text-success">{{ formatMoney(row.creditAmount) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getUploadStatusType(row.status)" size="small" round>
                  {{ getUploadStatusLabel(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="ERP凭证号" prop="erpVoucherNo" width="140" />
            <el-table-column label="错误信息" prop="errorMessage" min-width="160" show-overflow-tooltip />
          </el-table>
        </div>
      </div>
      <el-empty v-else description="暂无详情数据" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { voucherRecordApi } from '@/api/finance/voucherRecord'

var loading = ref(false)
var records = ref([])
var detailVisible = ref(false)
var detailData = ref(null)

var filters = reactive({
  voucherName: '',
  erpType: '',
  status: '',
  dateRange: null
})

var pagination = reactive({
  page: 1,
  size: 20,
  total: 0
})

onMounted(function () {
  loadData()
})

function loadData() {
  loading.value = true
  var params = {
    page: pagination.page,
    size: pagination.size,
    voucherName: filters.voucherName || undefined,
    erpType: filters.erpType || undefined,
    status: filters.status || undefined,
    voucherDateStart: filters.dateRange?.[0] || undefined,
    voucherDateEnd: filters.dateRange?.[1] || undefined
  }
  voucherRecordApi.getPage(params).then(function (res) {
    var data = res.data
    records.value = data?.records || []
    pagination.total = Number(data?.total) || 0
  }).catch(function (e) {
    console.error('Failed to load records:', e)
    ElMessage.error('获取结转记录失败')
  }).finally(function () {
    loading.value = false
  })
}

function resetFilters() {
  filters.voucherName = ''
  filters.erpType = ''
  filters.status = ''
  filters.dateRange = null
  pagination.page = 1
  loadData()
}

function handleViewDetail(row) {
  voucherRecordApi.getDetail(row.id).then(function (res) {
    detailData.value = res.data || null
    // Merge header fields from row into detail for display
    if (detailData.value) {
      detailData.value.erpType = detailData.value.erpType || row.erpType
      detailData.value.voucherDate = detailData.value.voucherDate || row.voucherDate
      detailData.value.status = detailData.value.status || row.status
      detailData.value.voucherNo = detailData.value.voucherNo || row.voucherNo
      detailData.value.inputUserName = detailData.value.inputUserName || row.inputUserName
      detailData.value.inputDate = detailData.value.inputDate || row.inputDate
    }
    detailVisible.value = true
  }).catch(function (e) {
    console.error('Failed to get detail:', e)
    ElMessage.error('获取详情失败')
  })
}

function handleReupload(row) {
  ElMessageBox.confirm(
    '确定要重新上传该凭证至ERP吗？',
    '重新上传确认',
    { type: 'warning' }
  ).then(function () {
    return voucherRecordApi.reupload(row.id)
  }).then(function (res) {
    if (res.data) {
      ElMessage.success('重新上传成功')
    } else {
      ElMessage.success('重新上传已提交')
    }
    loadData()
  }).catch(function (e) {
    if (e !== 'cancel') {
      console.error('Reupload failed:', e)
    }
  })
}

// -- Helpers --

function formatDate(str) {
  if (!str) return '-'
  return String(str).replace('T', ' ').substring(0, 10)
}

function formatDateTime(str) {
  if (!str) return '-'
  return String(str).replace('T', ' ').substring(0, 19)
}

function formatMoney(val) {
  var n = Number(val) || 0
  return '\u00A5' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function getErpLabel(type) {
  var map = { NC: '用友NC', KINGDEE: '金蝶', SAP: 'SAP' }
  return map[type] || type || '-'
}

function getErpTagType(type) {
  var map = { NC: '', KINGDEE: 'warning', SAP: 'success' }
  return map[type] || 'info'
}

function getStatusLabel(status) {
  var map = { SUCCESS: '成功', FAILED: '失败', PREVIEW: '预演', PARTIAL: '部分成功', PROCESSING: '处理中' }
  return map[status] || status || '-'
}

function getStatusType(status) {
  var map = { SUCCESS: 'success', FAILED: 'danger', PREVIEW: 'info', PARTIAL: 'warning', PROCESSING: '' }
  return map[status] || 'info'
}

function getUploadStatusLabel(status) {
  var map = { PENDING: '待上传', SUCCESS: '成功', FAILED: '失败' }
  return map[status] || status || '-'
}

function getUploadStatusType(status) {
  var map = { PENDING: 'info', SUCCESS: 'success', FAILED: 'danger' }
  return map[status] || 'info'
}
</script>

<style lang="scss" scoped>
.voucher-record-page {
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

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.mono {
  font-family: var(--font-family-number);
}

.text-danger { color: var(--danger); }
.text-success { color: var(--success); }

.detail-content {
  max-height: 65vh;
  overflow-y: auto;
}

.detail-section {
  margin-bottom: 20px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 12px 0;
  padding-left: 8px;
  border-left: 3px solid var(--primary);
}

.expand-content {
  padding: 12px 20px;
}

.expand-section {
  margin-bottom: 12px;
}

.expand-subtitle {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
  margin: 0 0 8px 0;
}

.expand-empty {
  color: var(--text-secondary);
  font-size: 13px;
  text-align: center;
  padding: 8px 0;
}
</style>

<style lang="scss">
/* Non-scoped styles for dialog */
.voucher-record-dialog {
  .el-dialog__body {
    max-height: 70vh;
    overflow-y: auto;
  }
}
</style>
