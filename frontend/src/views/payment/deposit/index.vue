<template>
  <div class="deposit-page page-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ $t('deposit.title') }}</h3>
    </div>

    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item :label="$t('deposit.merchantName')">
          <el-select
            v-model="queryParams.merchantId"
            filterable
            remote
            reserve-keyword
            clearable
            :placeholder="$t('common.selectPlaceholder')"
            :remote-method="searchMerchant"
            :loading="merchantSearchLoading"
            style="width: 180px"
            :teleported="false"
          >
            <el-option
              v-for="item in merchantList"
              :key="item.id"
              :label="item.merchantName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('deposit.depositType')">
          <el-select v-model="queryParams.depositType" clearable :placeholder="$t('common.selectPlaceholder')" style="width: 140px" :teleported="false">
            <el-option v-for="(name, key) in depositTypes" :key="key" :label="name" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('deposit.status')">
          <el-select v-model="queryParams.status" clearable :placeholder="$t('common.selectPlaceholder')" style="width: 120px" :teleported="false">
            <el-option v-for="(name, key) in statusList" :key="key" :label="name" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('deposit.sourceType')">
          <el-select v-model="queryParams.sourceType" clearable :placeholder="$t('common.selectPlaceholder')" style="width: 120px" :teleported="false">
            <el-option v-for="(name, key) in sourceTypes" :key="key" :label="name" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Icon name="Search" :size="14" />
            {{ $t('common.search') }}
          </el-button>
          <el-button @click="resetQuery">
            <Icon name="RefreshCcw" :size="14" />
            {{ $t('common.reset') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- KPI 统计卡片 -->
    <el-row :gutter="16" class="summary-cards">
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon pending">
            <Icon name="Clock" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ $t('deposit.summary.pending') }}</div>
            <div class="summary-value">{{ formatMoney(summary.pendingAmount) }}</div>
            <div class="summary-sub">{{ summary.pendingCount }} {{ $t('deposit.summary.countUnit') }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon collected">
            <Icon name="CheckCircle" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ $t('deposit.summary.collected') }}</div>
            <div class="summary-value text-success">{{ formatMoney(summary.collectedAmount) }}</div>
            <div class="summary-sub">{{ summary.collectedCount }} {{ $t('deposit.summary.countUnit') }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon processing">
            <Icon name="RefreshCw" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ $t('deposit.summary.processing') }}</div>
            <div class="summary-value text-warning">{{ formatMoney(summary.processingAmount) }}</div>
            <div class="summary-sub">{{ summary.processingCount }} {{ $t('deposit.summary.countUnit') }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon total">
            <Icon name="Wallet" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ $t('deposit.summary.total') }}</div>
            <div class="summary-value text-primary">{{ formatMoney(summary.totalAmount) }}</div>
            <div class="summary-sub">{{ summary.totalCount }} {{ $t('deposit.summary.countUnit') }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 工具栏 -->
    <div class="toolbar-section">
      <div class="toolbar-left">
        <el-button type="primary" @click="handleAdd">
          <Icon name="Plus" :size="14" />
          {{ $t('common.add') }}
        </el-button>
      </div>
    </div>

    <!-- 数据表格 -->
    <div class="table-container" v-loading="loading">
      <el-table :data="tableData" border stripe show-overflow-tooltip>
        <el-table-column prop="depositNo" :label="$t('deposit.depositNo')" width="150" />
        <el-table-column prop="merchantName" :label="$t('deposit.merchantName')" min-width="120" />
        <el-table-column prop="depositType" :label="$t('deposit.depositType')" width="120">
          <template #default="{ row }">
            <el-tag :type="getTypeTagType(row.depositType)" size="small">
              {{ row.feeItemName || depositTypes[row.depositType] || row.depositType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalAmount" :label="$t('deposit.totalAmount')" width="110" align="right">
          <template #default="{ row }">
            <span class="money">{{ formatMoney(row.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="balance" :label="$t('deposit.balance')" width="110" align="right">
          <template #default="{ row }">
            <span class="money text-success">{{ formatMoney(row.balance || 0) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" :label="$t('deposit.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row.status)" size="small" round>
              {{ statusList[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sourceNo" :label="$t('deposit.sourceNo')" width="130" />
        <el-table-column :label="$t('common.operation')" width="140" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button v-if="row.status === 'PENDING'" type="primary" size="small" link @click="handleEdit(row)">{{ $t('common.edit') }}</el-button>
              <el-button v-else type="info" size="small" link @click="handleDetail(row)">{{ $t('common.view') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button type="info" size="small" link class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-if="row.status === 'PENDING'" command="receive">
                      <Icon name="Check" :size="14" style="margin-right: 6px" />
                      {{ $t('deposit.action.receive') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.status === 'COLLECTED'" command="deduct">
                      <Icon name="Minus" :size="14" style="margin-right: 6px" />
                      {{ $t('deposit.action.deduct') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.status === 'COLLECTED'" command="refund">
                      <Icon name="ArrowLeft" :size="14" style="margin-right: 6px" />
                      {{ $t('deposit.action.refund') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.isIntention === 1 && row.convertedToContract !== 1" command="convert">
                      <Icon name="ArrowRight" :size="14" style="margin-right: 6px" />
                      {{ $t('deposit.action.convert') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="detail">
                      <Icon name="Eye" :size="14" style="margin-right: 6px" />
                      {{ $t('common.detail') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.status === 'PENDING'" command="delete" divided>
                      <Icon name="Trash2" :size="14" style="margin-right: 6px" />
                      <span style="color: var(--el-color-danger)">{{ $t('common.delete') }}</span>
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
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
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </div>

    <!-- 弹窗 -->
    <ReceiveDialog ref="receiveDialogRef" @success="getList" />
    <DeductDialog ref="deductDialogRef" @success="getList" />
    <RefundDialog ref="refundDialogRef" @success="getList" />
    <ConvertDialog ref="convertDialogRef" @success="getList" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { depositApi } from '@/api/payment/deposit'
import { getMerchantList } from '@/api/merchant/info'
import ReceiveDialog from './components/ReceiveDialog.vue'
import DeductDialog from './components/DeductDialog.vue'
import RefundDialog from './components/RefundDialog.vue'
import ConvertDialog from './components/ConvertDialog.vue'

const router = useRouter()
const route = useRoute()
const { t } = useI18n()

// 状态
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const merchantList = ref([])
const merchantSearchLoading = ref(false)

// 统计数据
const summary = reactive({
  pendingAmount: 0,
  pendingCount: 0,
  collectedAmount: 0,
  collectedCount: 0,
  processingAmount: 0,
  processingCount: 0,
  totalAmount: 0,
  totalCount: 0
})

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  merchantId: null,
  depositType: '',
  status: '',
  sourceType: ''
})

// 动态类型
const depositTypes = ref({})
const intentionTypes = ref({})

const statusList = computed(() => ({
  PENDING: t('deposit.statusName.PENDING'),
  COLLECTED: t('deposit.statusName.COLLECTED'),
  DEDUCTING: t('deposit.statusName.DEDUCTING'),
  REFUNDING: t('deposit.statusName.REFUNDING'),
  REFUNDED: t('deposit.statusName.REFUNDED'),
  CLOSED: t('deposit.statusName.CLOSED')
}))

const sourceTypes = computed(() => ({
  CONTRACT: t('deposit.source.CONTRACT'),
  RENOVATION: t('deposit.source.RENOVATION'),
  UTILITY: t('deposit.source.UTILITY'),
  INTENTION: t('deposit.source.INTENTION'),
  MANUAL: t('deposit.source.MANUAL')
}))

// 弹窗引用
const receiveDialogRef = ref(null)
const deductDialogRef = ref(null)
const refundDialogRef = ref(null)
const convertDialogRef = ref(null)

// 加载保证金类型（下拉用）
const loadTypes = async () => {
  try {
    const [depRes, intRes] = await Promise.all([
      depositApi.getDepositTypes(),
      depositApi.getIntentionTypes()
    ])
    const depMap = {}
    ;(depRes.data || []).forEach(item => { depMap[item.id] = item.itemName })
    ;(intRes.data || []).forEach(item => { depMap[item.id] = item.itemName })
    depositTypes.value = depMap
    intentionTypes.value = intRes.data || []
  } catch (error) {
    console.error('加载保证金类型失败:', error)
  }
}

// 获取列表
const getList = async () => {
  loading.value = true
  try {
    const res = await depositApi.getPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (error) {
    console.error('获取保证金列表失败:', error)
  } finally {
    loading.value = false
  }
}

// 获取统计
const getSummary = async () => {
  try {
    const res = await depositApi.getSummary()
    const data = res.data || {}
    const statusSummary = data.statusSummary || []

    // 重置
    summary.pendingAmount = 0
    summary.pendingCount = 0
    summary.collectedAmount = 0
    summary.collectedCount = 0
    summary.processingAmount = 0
    summary.processingCount = 0
    summary.totalAmount = data.total?.totalAmount || 0
    summary.totalCount = data.total?.totalCount || 0

    // 遍历状态汇总
    statusSummary.forEach(item => {
      if (item.status === 'PENDING') {
        summary.pendingAmount = item.totalAmount || 0
        summary.pendingCount = item.count || 0
      } else if (item.status === 'COLLECTED') {
        summary.collectedAmount = item.totalAmount || 0
        summary.collectedCount = item.count || 0
      } else if (['DEDUCTING', 'REFUNDING'].includes(item.status)) {
        summary.processingAmount += item.totalAmount || 0
        summary.processingCount += item.count || 0
      }
    })
  } catch (error) {
    console.error('获取统计失败:', error)
  }
}

// 商户搜索
async function searchMerchant(query) {
  if (!query || query.length < 1) {
    merchantList.value = []
    return
  }
  merchantSearchLoading.value = true
  try {
    const res = await getMerchantList({ merchantName: query, size: 20 })
    merchantList.value = res.data || res.records || []
  } catch (e) {
    console.error('搜索商户失败:', e)
  } finally {
    merchantSearchLoading.value = false
  }
}

// 搜索
const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

// 重置
const resetQuery = () => {
  queryParams.pageNum = 1
  queryParams.pageSize = 20
  queryParams.merchantId = null
  queryParams.depositType = ''
  queryParams.status = ''
  queryParams.sourceType = ''
  getList()
}

// 新增
const handleAdd = () => {
  router.push('/payment/deposit/form')
}

// 编辑
const handleEdit = (row) => {
  router.push({
    path: '/payment/deposit/form',
    query: { id: String(row.id) }
  })
}

// 查看详情
const handleDetail = (row) => {
  router.push({
    path: '/payment/deposit/form',
    query: { id: String(row.id), mode: 'detail' }
  })
}

// 下拉命令处理
const handleCommand = (command, row) => {
  switch (command) {
    case 'receive':
      receiveDialogRef.value?.open(row)
      break
    case 'deduct':
      deductDialogRef.value?.open(row)
      break
    case 'refund':
      refundDialogRef.value?.open(row)
      break
    case 'convert':
      convertDialogRef.value?.open(row)
      break
    case 'detail':
      handleDetail(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

// 删除保证金
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除保证金 "${row.depositNo}" 吗？`,
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    await depositApi.delete(row.id)
    ElMessage.success('删除成功')
    getList()
    getSummary()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
    }
  }
}

// 工具函数
function formatMoney(val) {
  const n = Number(val) || 0
  return '\u00A5' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const getTypeTagType = (type) => {
  const map = {
    RENT_DEPOSIT: 'primary',
    PROPERTY_DEPOSIT: 'success',
    RENOVATION_DEPOSIT: 'warning',
    UTILITY_DEPOSIT: 'info',
    INTENTION_DEPOSIT: 'danger',
    DEPOSIT: 'primary',
    INTENTION: 'warning'
  }
  return map[type] || 'info'
}

const getStatusTagType = (status) => {
  const map = {
    PENDING: 'info',
    COLLECTED: 'success',
    DEDUCTING: 'warning',
    REFUNDING: 'warning',
    REFUNDED: 'danger',
    CLOSED: 'info'
  }
  return map[status] || 'info'
}

onMounted(() => {
  loadTypes()
  getList()
  getSummary()
})

// 监听路由 query 变化，当 t 参数变化时刷新列表（从表单页返回时触发）
watch(
  () => route.query.t,
  (newVal, oldVal) => {
    if (newVal && newVal !== oldVal) {
      getList()
      getSummary()
    }
  }
)
</script>

<style lang="scss" scoped>
.deposit-page {
  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  .filter-section {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;
  }

  // KPI 统计卡片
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
      transition: box-shadow 0.2s;

      &:hover {
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      }

      .summary-icon {
        width: 44px;
        height: 44px;
        border-radius: 8px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        &.pending {
          background: var(--bg-info-light);
          color: var(--primary);
        }

        &.collected {
          background: var(--bg-success-light);
          color: var(--success);
        }

        &.processing {
          background: var(--bg-warning-light);
          color: var(--warning);
        }

        &.total {
          background: var(--bg-primary-light);
          color: var(--primary);
        }
      }

      .summary-content {
        flex: 1;
        min-width: 0;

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
          &.text-primary { color: var(--primary); }
          &.text-warning { color: var(--warning); }
          &.text-danger { color: var(--danger); }
        }

        .summary-sub {
          font-size: 11px;
          color: var(--text-secondary);
          margin-top: 2px;
        }
      }
    }
  }

  .toolbar-section {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;
  }

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    padding: 16px;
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

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }

  .op-more {
    padding: 2px 4px !important;
    cursor: pointer;
  }
}
</style>
