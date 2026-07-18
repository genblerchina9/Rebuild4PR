<template>
  <div class="page-container">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--info">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('merchant.termination.statDraft') }}</div>
              <div class="stat-card__value">{{ statistics.DRAFT || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <FileEdit style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--warning">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('merchant.termination.statPending') }}</div>
              <div class="stat-card__value">{{ statistics.PENDING || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <Clock style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--success">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('merchant.termination.statCompleted') }}</div>
              <div class="stat-card__value">{{ statistics.COMPLETED || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <CheckCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--danger">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('merchant.termination.statCancelled') }}</div>
              <div class="stat-card__value">{{ statistics.CANCELLED || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <XCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.termination.keywordSearch')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.termination.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.termination.colStatus')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.termination.typeFilter')" prop="terminationType">
        <el-select v-model="queryParams.terminationType" :placeholder="t('common.all')" clearable style="width: 150px">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <Search class="el-icon--left" />{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <RefreshCw class="el-icon--left" />{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="terminationList" border stripe>
      <el-table-column :label="t('merchant.termination.colTerminationNo')" align="center" prop="terminationNo" min-width="160" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.termination.colContractNo')" align="center" prop="contractNo" min-width="150" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.termination.colMerchant')" align="center" prop="merchantName" min-width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.termination.colAsset')" align="center" prop="assetName" min-width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.termination.colType')" align="center" prop="terminationType" width="120">
        <template #default="{ row }">
          <el-tag v-if="row.terminationType" :type="getTypeTagType(row.terminationType)" size="small">
            {{ getTypeLabel(row.terminationType) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.termination.colExitDate')" align="center" prop="exitDate" width="120" sortable />
      <el-table-column :label="t('merchant.termination.colNetSettlement')" align="center" prop="netSettlement" width="130" sortable>
        <template #default="{ row }">
          <span :class="['amount-cell', getNetClass(row.netSettlement)]">
            {{ formatMoney(row.netSettlement) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.termination.colStatus')" align="center" prop="status" width="100" sortable>
        <template #default="{ row }">
          <el-tag v-if="row.status" :type="getStatusTagType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(row)" v-hasPermi="['merchant:termination:query']">
              {{ t('common.detail') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more">
                <MoreVertical :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    v-if="row.status === 'DRAFT' && checkPermi(['merchant:termination:submit'])"
                    command="submit"
                  >
                    <Send :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('merchant.termination.submitApproval') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="goContract">
                    <FileText :size="14" style="margin-right: 6px;" />
                    {{ t('merchant.termination.goContract') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="row.status === 'DRAFT' && checkPermi(['merchant:termination:delete'])"
                    command="delete"
                    divided
                  >
                    <Trash2 :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 详情对话框 -->
    <el-dialog :title="t('merchant.termination.detailTitle')" v-model="detailOpen" width="750px" append-to-body top="5vh" class="detail-dialog" destroy-on-close>
      <!-- 流程进度 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('merchant.termination.processProgress') }}</h4>
        <el-timeline>
          <el-timeline-item
            :type="getTimelineType('DRAFT', detailData.status)"
            :hollow="!isNodeReached('DRAFT', detailData.status)"
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('merchant.termination.statDraft') }}</div>
              <div class="timeline-node__info" v-if="detailData.createTime">
                <span>{{ detailData.createTime }}</span>
                <span v-if="detailData.createBy" class="timeline-node__user"> - {{ detailData.createBy }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineType('PENDING', detailData.status)"
            :hollow="!isNodeReached('PENDING', detailData.status)"
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('merchant.termination.nodeRecruitment') }}</div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineType('FINANCE', detailData.status)"
            :hollow="!isNodeReached('FINANCE', detailData.status)"
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('merchant.termination.nodeFinance') }}</div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineType('OPERATION', detailData.status)"
            :hollow="!isNodeReached('OPERATION', detailData.status)"
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('merchant.termination.nodeOperation') }}</div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineType('COMPLETED', detailData.status)"
            :hollow="!isNodeReached('COMPLETED', detailData.status)"
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('merchant.termination.statCompleted') }}</div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 基本信息 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('merchant.termination.detailTitle') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.termination.colTerminationNo')">{{ detailData.terminationNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.colContractNo')">{{ detailData.contractNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.colMerchant')">{{ detailData.merchantName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.colAsset')">{{ detailData.assetName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.colType')">
            <el-tag v-if="detailData.terminationType" :type="getTypeTagType(detailData.terminationType)" size="small">
              {{ getTypeLabel(detailData.terminationType) }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.exitDate')">{{ detailData.exitDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.contractEnd')">{{ detailData.contractEndDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.exitReason')">{{ getReasonLabel(detailData.exitReason) }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.colStatus')">
            <el-tag v-if="detailData.status" :type="getStatusTagType(detailData.status)" size="small">
              {{ getStatusLabel(detailData.status) }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.createBy')">{{ detailData.createBy || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.termination.remark')" :span="2">{{ detailData.remark || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 费用结算 -->
      <div class="detail-section" v-if="settlementData">
        <h4 class="detail-section__title">{{ t('merchant.termination.viewSettlement') }}</h4>
        <TerminationSettlement :data="settlementData" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantTermination">
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import TerminationSettlement from '@/views/merchant/contract/components/TerminationSettlement.vue'
import {
  getTerminationPage,
  getTerminationDetail,
  submitTermination,
  deleteTermination,
  getSettlement,
  getTerminationStatistics
} from '@/api/merchant/contractTermination'
import { checkPermi } from '@/directives/hasPermi'

const { t } = useI18n()
const router = useRouter()
const route = useRoute()

// Refs
const queryFormRef = ref(null)

// Data
const terminationList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const detailOpen = ref(false)
const detailData = ref({})
const settlementData = ref(null)

// Statistics
const statistics = ref({
  DRAFT: 0,
  PENDING: 0,
  COMPLETED: 0,
  CANCELLED: 0
})

// Query params
const queryParams = ref({
  page: 1,
  size: 10,
  keyword: null,
  status: null,
  terminationType: null
})

// Options
const statusOptions = computed(() => [
  { label: t('merchant.termination.statusDraft'), value: 'DRAFT' },
  { label: t('merchant.termination.statusPending'), value: 'PENDING' },
  { label: t('merchant.termination.statusCompleted'), value: 'COMPLETED' },
  { label: t('merchant.termination.statusCancelled'), value: 'CANCELLED' }
])

const typeOptions = computed(() => [
  { label: t('merchant.termination.normalExpiry'), value: 'NORMAL_EXPIRY' },
  { label: t('merchant.termination.earlyTermination'), value: 'EARLY_TERMINATION' },
  { label: t('merchant.termination.normalExpiry'), value: 'NORMAL' },
  { label: t('merchant.termination.earlyTermination'), value: 'EARLY' }
])

// Status flow order for timeline
const statusOrder = ['DRAFT', 'PENDING', 'FINANCE', 'OPERATION', 'COMPLETED']

// --- Helper functions ---

function getStatusLabel(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.label : status || '-'
}

function getStatusTagType(status) {
  const map = { DRAFT: 'info', PENDING: 'warning', COMPLETED: 'success', CANCELLED: 'danger' }
  return map[status] || 'info'
}

function getTypeLabel(type) {
  const opt = typeOptions.value.find(item => item.value === type)
  return opt ? opt.label : type || '-'
}

function getTypeTagType(type) {
  return (type === 'EARLY_TERMINATION' || type === 'EARLY') ? 'danger' : 'primary'
}

function getReasonLabel(reason) {
  if (!reason) return '-'
  const map = {
    EXPIRED: t('merchant.termination.reasonExpired'),
    BREACH: t('merchant.termination.reasonBreach'),
    NEGOTIATED: t('merchant.termination.reasonNegotiated'),
    OTHER: t('merchant.termination.reasonOther')
  }
  return map[reason] || reason
}

function formatMoney(val) {
  if (val == null) return '-'
  return '¥' + Number(val).toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

function getNetClass(val) {
  const n = Number(val || 0)
  return n > 0 ? 'positive' : n < 0 ? 'negative' : ''
}

function isNodeReached(nodeStatus, currentStatus) {
  if (currentStatus === 'CANCELLED') return nodeStatus === 'DRAFT'
  const currentIdx = statusOrder.indexOf(currentStatus)
  const nodeIdx = statusOrder.indexOf(nodeStatus)
  if (currentIdx === -1) return false
  return nodeIdx <= currentIdx
}

function getTimelineType(nodeStatus, currentStatus) {
  return isNodeReached(nodeStatus, currentStatus) ? 'success' : 'info'
}

// --- 操作列命令分发 ---

function handleCommand(cmd, row) {
  switch (cmd) {
    case 'submit': handleSubmit(row); break
    case 'goContract': handleGoContract(row); break
    case 'delete': handleDelete(row); break
  }
}

// --- CRUD ---

function getList() {
  loading.value = true
  getTerminationPage(queryParams.value).then(response => {
    terminationList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function loadStatistics() {
  getTerminationStatistics().then(res => {
    statistics.value = res.data || {}
  }).catch(() => {})
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.status = null
  queryParams.value.terminationType = null
  queryParams.value.page = 1
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
}

function handleView(row) {
  const id = row?.id
  if (!id) return
  getTerminationDetail(id).then(res => {
    detailData.value = res.data || {}
    detailOpen.value = true
  }).catch(() => {
    ElMessage.error(t('merchant.termination.loadFailed'))
  })
  // Load settlement
  getSettlement(id).then(res => {
    settlementData.value = res.data || {}
  }).catch(() => {
    settlementData.value = null
  })
}

function handleSubmit(row) {
  ElMessageBox.confirm(
    t('merchant.termination.submitConfirmMsg'),
    t('merchant.termination.submitConfirmTitle'),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(() => {
    submitTermination(row.id).then(() => {
      ElMessage.success(t('merchant.termination.submitSuccess'))
      getList()
      loadStatistics()
    }).catch(() => {
      ElMessage.error(t('merchant.termination.submitFailed'))
    })
  }).catch(() => {})
}

function handleDelete(row) {
  ElMessageBox.confirm(
    t('merchant.termination.deleteConfirmMsg'),
    t('merchant.termination.deleteConfirmTitle'),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(() => {
    deleteTermination(row.id).then(() => {
      ElMessage.success(t('merchant.termination.deleteSuccess'))
      getList()
      loadStatistics()
    }).catch(() => {
      ElMessage.error(t('merchant.termination.deleteFailed'))
    })
  }).catch(() => {})
}

function handleGoContract(row) {
  if (row.contractId) {
    router.push({ path: '/merchant/contract', query: { id: row.contractId } })
  }
}

// --- Init ---

onMounted(() => {
  const id = route.query.id
  if (id) {
    handleView({ id })
  }
  getList()
  loadStatistics()
})
</script>

<style scoped>
.page-container {
  padding: 0;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

/* 统计卡片样式 */
.stat-cards {
  margin-bottom: 20px;
}
.stat-card {
  border-radius: 8px;
}
.stat-card__content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-card__info {
  display: flex;
  flex-direction: column;
}
.stat-card__label {
  font-size: 14px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
.stat-card__value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1;
}
.stat-card__icon {
  color: var(--text-placeholder);
}
.stat-card--info .stat-card__value { color: var(--el-color-info); }
.stat-card--info .stat-card__icon { color: var(--el-color-info); }
.stat-card--warning .stat-card__value { color: var(--warning); }
.stat-card--warning .stat-card__icon { color: var(--warning); }
.stat-card--success .stat-card__value { color: var(--success); }
.stat-card--success .stat-card__icon { color: var(--success); }
.stat-card--danger .stat-card__value { color: var(--danger); }
.stat-card--danger .stat-card__icon { color: var(--danger); }

/* 金额样式 */
.amount-cell {
  font-weight: 600;
}
.amount-cell.positive {
  color: var(--el-color-danger);
}
.amount-cell.negative {
  color: var(--el-color-success);
}

/* 详情对话框样式 */
.detail-section {
  margin-bottom: 24px;
}
.detail-section__title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}
.timeline-node__title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}
.timeline-node__info {
  font-size: 13px;
  color: var(--text-secondary);
  margin-top: 4px;
}
.timeline-node__user {
  color: var(--text-regular);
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

<style lang="scss">
.detail-dialog {
  .el-dialog__body {
    max-height: calc(90vh - 110px);
    overflow-y: auto;
    padding-top: 12px;
  }
}
</style>
