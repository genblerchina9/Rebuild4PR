<template>
  <div class="page-container">
    <div class="page-header">
      <h3 class="page-title">采购冲红</h3>
    </div>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <!-- Tab 1: 可冲红入库单 -->
      <el-tab-pane label="可冲红入库单" name="reversible">
        <div class="filter-section">
          <el-form :inline="true" :model="reversibleQuery" size="default">
            <el-form-item label="入库单号">
              <el-input v-model="reversibleQuery.keyword" placeholder="入库单号/供应商" clearable style="width: 180px" @keyup.enter="handleReversibleQuery" />
            </el-form-item>
            <el-form-item label="供应商">
              <el-select v-model="reversibleQuery.supplierId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
                <el-option v-for="p in supplierOptions" :key="p.id" :label="p.merchantName" :value="p.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="入库日期">
              <el-date-picker
                v-model="reversibleQuery.dateRange"
                type="daterange"
                value-format="YYYY-MM-DD"
                start-placeholder="开始"
                end-placeholder="结束"
                style="width: 240px"
                :teleported="false"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleReversibleQuery"><Search :size="14" /> 搜索</el-button>
              <el-button @click="resetReversibleQuery"><RefreshCcw :size="14" /> 重置</el-button>
            </el-form-item>
          </el-form>
        </div>

        <el-table v-loading="reversibleLoading" :data="reversibleList" border stripe size="small" style="width: 100%">
          <el-table-column prop="inboundNo" label="入库单号" width="180" show-overflow-tooltip>
            <template #default="{ row }"><span class="code-col">{{ row.inboundNo }}</span></template>
          </el-table-column>
          <el-table-column prop="supplierName" label="供应商" min-width="130" show-overflow-tooltip />
          <el-table-column prop="storeName" label="门店" width="120" show-overflow-tooltip />
          <el-table-column prop="warehouseName" label="库位" width="120" show-overflow-tooltip />
          <el-table-column prop="inboundDate" label="入库日期" width="110" align="center" />
          <el-table-column prop="totalQty" label="收货数量" width="100" align="right" />
          <el-table-column prop="totalAmount" label="收货金额(含税)" width="130" align="right">
            <template #default="{ row }">
              <span v-if="row.totalAmount != null">{{ Number(row.totalAmount).toFixed(2) }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="冲红状态" width="120" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.hasReversal" type="warning" size="small" effect="plain">已冲红</el-tag>
              <el-tag v-else-if="row.canReverse" type="success" size="small" effect="plain">可冲红</el-tag>
              <el-tag v-else type="info" size="small" effect="plain">不可冲红</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="viewOriginalDetail(row)"><Eye :size="13" /> 详情</el-button>
              <el-button v-if="row.canReverse && !row.hasReversal" link type="danger" size="small" @click="openReversalDialog(row)"><FileUp :size="13" /> 冲红</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-section">
          <el-pagination
            v-model:current-page="reversibleQuery.pageNum"
            v-model:page-size="reversibleQuery.pageSize"
            :page-sizes="[10, 20, 50]"
            :total="reversibleTotal"
            layout="total, sizes, prev, pager, next"
            @size-change="loadReversibleList"
            @current-change="loadReversibleList"
          />
        </div>
      </el-tab-pane>

      <!-- Tab 2: 冲红记录 -->
      <el-tab-pane label="冲红记录" name="records">
        <div class="filter-section">
          <el-form :inline="true" :model="recordsQuery" size="default">
            <el-form-item label="冲红单号">
              <el-input v-model="recordsQuery.keyword" placeholder="冲红单号/原入库单号" clearable style="width: 200px" @keyup.enter="handleRecordsQuery" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="recordsQuery.status" placeholder="全部" clearable style="width: 120px" :teleported="false">
                <el-option label="草稿" value="DRAFT" />
                <el-option label="已确认" value="CONFIRMED" />
                <el-option label="已取消" value="CANCELLED" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleRecordsQuery"><Search :size="14" /> 搜索</el-button>
              <el-button @click="resetRecordsQuery"><RefreshCcw :size="14" /> 重置</el-button>
            </el-form-item>
          </el-form>
        </div>

        <el-table v-loading="recordsLoading" :data="recordsList" border stripe size="small" style="width: 100%">
          <el-table-column prop="inboundNo" label="冲红单号" width="180" show-overflow-tooltip>
            <template #default="{ row }"><span class="code-col reversal-no">{{ row.inboundNo }}</span></template>
          </el-table-column>
          <el-table-column prop="reversalOfNo" label="原入库单号" width="180" show-overflow-tooltip>
            <template #default="{ row }"><span class="code-col">{{ row.reversalOfNo || '-' }}</span></template>
          </el-table-column>
          <el-table-column prop="supplierName" label="供应商" min-width="130" show-overflow-tooltip />
          <el-table-column prop="totalQty" label="冲红数量" width="100" align="right">
            <template #default="{ row }">
              <span class="reversal-text">{{ row.totalQty || 0 }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="totalAmount" label="冲红金额(含税)" width="130" align="right">
            <template #default="{ row }">
              <span class="reversal-text">{{ row.totalAmount != null ? Number(row.totalAmount).toFixed(2) : '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="reversalStatusType(row.status)" size="small" effect="plain">{{ reversalStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="冲红原因" min-width="140" show-overflow-tooltip />
          <el-table-column prop="createTime" label="创建时间" width="160" align="center" />
          <el-table-column label="操作" width="180" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="viewReversalDetail(row)"><Eye :size="13" /> 查看</el-button>
              <el-button v-if="row.status === 'DRAFT'" link type="success" size="small" @click="handleConfirmReversal(row)"><Check :size="13" /> 确认</el-button>
              <el-button v-if="row.status === 'DRAFT'" link type="warning" size="small" @click="handleCancelReversal(row)"><X :size="13" /> 取消</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-section">
          <el-pagination
            v-model:current-page="recordsQuery.pageNum"
            v-model:page-size="recordsQuery.pageSize"
            :page-sizes="[10, 20, 50]"
            :total="recordsTotal"
            layout="total, sizes, prev, pager, next"
            @size-change="loadRecordsList"
            @current-change="loadRecordsList"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 入库单详情弹窗 -->
    <el-dialog v-model="detailVisible" title="入库单详情" width="1100px" append-to-body :close-on-click-modal="false">
      <template v-if="detailData">
        <div class="detail-info-grid">
          <div class="detail-item"><label>入库单号</label><span>{{ detailData.inboundNo }}</span></div>
          <div class="detail-item"><label>供应商</label><span>{{ detailData.supplierName }}</span></div>
          <div class="detail-item"><label>门店</label><span>{{ detailData.storeName }}</span></div>
          <div class="detail-item"><label>库位</label><span>{{ detailData.warehouseName }}</span></div>
          <div class="detail-item"><label>入库日期</label><span>{{ detailData.inboundDate }}</span></div>
          <div class="detail-item"><label>合同号</label><span>{{ detailData.contractNo || '-' }}</span></div>
          <div class="detail-item"><label>经营方式</label><span>{{ detailData.bizMode === 'CONSIGN' ? '代销' : '自营采购' }}</span></div>
          <div class="detail-item"><label>收货数量</label><span>{{ detailData.totalQty }}</span></div>
          <div class="detail-item"><label>收货金额(含税)</label><span>{{ detailData.totalAmount != null ? Number(detailData.totalAmount).toFixed(2) : '-' }}</span></div>
          <div class="detail-item"><label>收货金额</label><span>{{ detailData.totalNetAmount != null ? Number(detailData.totalNetAmount).toFixed(2) : '-' }}</span></div>
          <div class="detail-item"><label>税额</label><span>{{ detailData.totalTaxAmount != null ? Number(detailData.totalTaxAmount).toFixed(2) : '-' }}</span></div>
          <div class="detail-item" v-if="detailData.canReverse !== undefined">
            <label>批次校验</label>
            <el-tag :type="detailData.canReverse ? 'success' : 'danger'" size="small">{{ detailData.canReverse ? '全部未变动，可冲红' : '存在变动批次，不可冲红' }}</el-tag>
          </div>
        </div>
        <div v-if="detailData.remark" style="margin-top: 8px;">
          <label>备注：</label><span>{{ detailData.remark }}</span>
        </div>
        <div style="margin-top: 16px;">
          <div class="section-title">商品明细</div>
          <el-table :data="detailData.items || []" border size="small">
            <el-table-column prop="skuCode" label="SKU编码" width="120" show-overflow-tooltip />
            <el-table-column prop="skuBarcode" label="SKU条码" width="130" show-overflow-tooltip>
              <template #default="{ row }">{{ row.skuBarcode || '-' }}</template>
            </el-table-column>
            <el-table-column prop="skuName" label="商品名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="specValues" label="规格" width="80" show-overflow-tooltip />
            <el-table-column prop="qty" label="数量" width="80" align="right" />
            <el-table-column prop="taxInclusivePrice" label="含税单价" width="100" align="right">
              <template #default="{ row }">{{ row.taxInclusivePrice != null ? Number(row.taxInclusivePrice).toFixed(2) : '-' }}</template>
            </el-table-column>
            <el-table-column prop="taxRate" label="税率" width="80" align="center">
              <template #default="{ row }">{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</template>
            </el-table-column>
            <el-table-column prop="grossAmount" label="金额(含税)" width="110" align="right">
              <template #default="{ row }">{{ row.grossAmount != null ? Number(row.grossAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
            <el-table-column prop="taxAmount" label="税额" width="100" align="right">
              <template #default="{ row }">{{ row.taxAmount != null ? Number(row.taxAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
            <el-table-column prop="netAmount" label="金额" width="100" align="right">
              <template #default="{ row }">{{ row.netAmount != null ? Number(row.netAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
          </el-table>
        </div>
      </template>
    </el-dialog>

    <!-- 冲红确认弹窗 -->
    <el-dialog v-model="reversalDialogVisible" title="确认冲红" width="500px" append-to-body :close-on-click-modal="false">
      <template v-if="reversalTarget">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="原入库单号">{{ reversalTarget.inboundNo }}</el-descriptions-item>
          <el-descriptions-item label="供应商">{{ reversalTarget.supplierName }}</el-descriptions-item>
          <el-descriptions-item label="入库日期">{{ reversalTarget.inboundDate }}</el-descriptions-item>
          <el-descriptions-item label="收货数量">{{ reversalTarget.totalQty }}</el-descriptions-item>
          <el-descriptions-item label="收货金额(含税)">{{ reversalTarget.totalAmount != null ? Number(reversalTarget.totalAmount).toFixed(2) : '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-form style="margin-top: 16px;">
          <el-form-item label="冲红原因">
            <el-input v-model="reversalReason" type="textarea" :rows="3" placeholder="请输入冲红原因" />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="reversalDialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="reversalSubmitting" @click="submitReversal">确认冲红</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getReversiblePage, getReversalRecords, getReversalDetail,
  createReversal, confirmReversal, cancelReversal
} from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'

// ==================== 公共数据 ====================
const supplierOptions = ref([])
const loadSuppliers = async () => {
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 500 })
    supplierOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) { console.error(e) }
}

// ==================== Tab 控制 ====================
const activeTab = ref('reversible')

// ==================== 可冲红入库单 ====================
const reversibleLoading = ref(false)
const reversibleList = ref([])
const reversibleTotal = ref(0)
const reversibleQuery = reactive({
  pageNum: 1, pageSize: 20,
  keyword: '', supplierId: null, dateRange: null
})

const loadReversibleList = async () => {
  reversibleLoading.value = true
  try {
    const params = {
      pageNum: reversibleQuery.pageNum,
      pageSize: reversibleQuery.pageSize,
      keyword: reversibleQuery.keyword || undefined,
      supplierId: reversibleQuery.supplierId || undefined,
      startDate: reversibleQuery.dateRange?.[0] || undefined,
      endDate: reversibleQuery.dateRange?.[1] || undefined
    }
    const res = await getReversiblePage(params)
    if (res.code === 200 && res.data) {
      reversibleList.value = res.data.records || []
      reversibleTotal.value = Number(res.data.total) || 0
    }
  } catch (e) { console.error(e) } finally { reversibleLoading.value = false }
}

const handleReversibleQuery = () => { reversibleQuery.pageNum = 1; loadReversibleList() }
const resetReversibleQuery = () => {
  reversibleQuery.pageNum = 1; reversibleQuery.keyword = ''
  reversibleQuery.supplierId = null; reversibleQuery.dateRange = null
  loadReversibleList()
}

// ==================== 冲红记录 ====================
const recordsLoading = ref(false)
const recordsList = ref([])
const recordsTotal = ref(0)
const recordsQuery = reactive({
  pageNum: 1, pageSize: 20,
  keyword: '', status: null
})

const loadRecordsList = async () => {
  recordsLoading.value = true
  try {
    const params = {
      pageNum: recordsQuery.pageNum,
      pageSize: recordsQuery.pageSize,
      keyword: recordsQuery.keyword || undefined,
      status: recordsQuery.status || undefined
    }
    const res = await getReversalRecords(params)
    if (res.code === 200 && res.data) {
      recordsList.value = res.data.records || []
      recordsTotal.value = Number(res.data.total) || 0
    }
  } catch (e) { console.error(e) } finally { recordsLoading.value = false }
}

const handleRecordsQuery = () => { recordsQuery.pageNum = 1; loadRecordsList() }
const resetRecordsQuery = () => {
  recordsQuery.pageNum = 1; recordsQuery.keyword = ''
  recordsQuery.status = null; loadRecordsList()
}

const handleTabChange = (tab) => {
  if (tab === 'reversible') loadReversibleList()
  else loadRecordsList()
}

// ==================== 状态工具 ====================
const reversalStatusType = (s) => ({ DRAFT: 'info', CONFIRMED: 'danger', CANCELLED: 'warning' }[s] || 'info')
const reversalStatusLabel = (s) => ({ DRAFT: '草稿', CONFIRMED: '已确认', CANCELLED: '已取消' }[s] || s || '-')

// ==================== 详情弹窗 ====================
const detailVisible = ref(false)
const detailData = ref(null)
const isReversalDetail = ref(false)

const viewOriginalDetail = async (row) => {
  try {
    const res = await getReversalDetail(row.id)
    detailData.value = (res.code === 200 ? res.data : res) || row
    isReversalDetail.value = false
    detailVisible.value = true
  } catch (e) { console.error(e); ElMessage.error('加载详情失败') }
}

const viewReversalDetail = async (row) => {
  try {
    const res = await getReversalDetail(row.reversalOf || row.id)
    const original = (res.code === 200 ? res.data : res) || row
    detailData.value = { ...original, inboundNo: row.inboundNo, remark: row.remark, status: row.status }
    isReversalDetail.value = true
    detailVisible.value = true
  } catch (e) { console.error(e); ElMessage.error('加载详情失败') }
}

// ==================== 冲红操作 ====================
const reversalDialogVisible = ref(false)
const reversalTarget = ref(null)
const reversalReason = ref('')
const reversalSubmitting = ref(false)

const openReversalDialog = async (row) => {
  reversalTarget.value = row
  reversalReason.value = ''
  reversalDialogVisible.value = true
}

const submitReversal = async () => {
  if (!reversalTarget.value) return
  reversalSubmitting.value = true
  try {
    const res = await createReversal(reversalTarget.value.id, reversalReason.value)
    if (res.code === 200) {
      ElMessage.success('冲红单已创建')
      reversalDialogVisible.value = false
      loadReversibleList()
    } else {
      ElMessage.error(res.message || '创建冲红失败')
    }
  } catch (e) { console.error(e); ElMessage.error('创建冲红失败') }
  finally { reversalSubmitting.value = false }
}

const handleConfirmReversal = (row) => {
  ElMessageBox.confirm(`确认执行冲红 ${row.inboundNo}？此操作将冲减原入库单库存且不可撤销。`, '确认冲红', { type: 'warning' })
    .then(async () => {
      try {
        const res = await confirmReversal(row.id)
        if (res.code === 200) {
          ElMessage.success('冲红执行成功')
          loadRecordsList()
          loadReversibleList()
        } else {
          ElMessage.error(res.message || '冲红执行失败')
        }
      } catch (e) { console.error(e); ElMessage.error('冲红执行失败') }
    })
    .catch(() => {})
}

const handleCancelReversal = (row) => {
  ElMessageBox.confirm(`确定取消冲红单 ${row.inboundNo}？`, '取消冲红', { type: 'warning' })
    .then(async () => {
      try {
        const res = await cancelReversal(row.id)
        if (res.code === 200) {
          ElMessage.success('已取消')
          loadRecordsList()
          loadReversibleList()
        } else {
          ElMessage.error(res.message || '取消失败')
        }
      } catch (e) { console.error(e); ElMessage.error('取消失败') }
    })
    .catch(() => {})
}

// ==================== 初始化 ====================
onMounted(() => { loadSuppliers(); loadReversibleList() })
</script>

<style lang="scss" scoped>
.page-container { padding: 16px; }
.page-header { margin-bottom: 16px; .page-title { font-size: 18px; font-weight: 600; color: var(--text-primary); margin: 0; } }
.filter-section { background: var(--bg-card); border-radius: 8px; border: 1px solid var(--border-light); padding: 16px 20px 4px; margin-bottom: 12px; }
.pagination-section { display: flex; justify-content: flex-end; padding: 14px 0 4px; }
.code-col { font-family: 'SF Mono', 'Menlo', 'Consolas', monospace; color: var(--text-secondary); font-size: 12px; }

.section-title {
  display: flex; align-items: center; font-size: 14px; font-weight: 600; color: var(--text-primary);
  padding: 12px 0 8px; margin-bottom: 8px; border-bottom: 1px solid var(--border-light);
}

.reversal-no { color: var(--danger); font-weight: 500; }
.reversal-text { color: var(--danger); font-weight: 500; }

.detail-info-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px 24px;
  .detail-item {
    display: flex; gap: 8px;
    label { color: var(--text-secondary); white-space: nowrap; min-width: 100px; }
    span { color: var(--text-primary); font-weight: 500; }
  }
}
</style>
