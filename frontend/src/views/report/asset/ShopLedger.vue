<template>
  <div class="shop-ledger-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('report.shopLedger.title') }}</h3>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="4">
        <div class="stat-card">
          <div class="stat-icon total-icon">
            <Icon name="Building2" :size="24" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.totalShops') }}</div>
            <div class="stat-value color-primary">{{ stats.totalShops ?? '-' }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="stat-card">
          <div class="stat-icon gla-icon">
            <Icon name="Maximize2" :size="24" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.totalGLA') }}</div>
            <div class="stat-value color-info">{{ formatArea(stats.totalGLA) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="stat-card">
          <div class="stat-icon rented-icon">
            <Icon name="CheckCircle" :size="24" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.rentedArea') }}</div>
            <div class="stat-value color-success">{{ formatArea(stats.rentedArea) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="stat-card">
          <div class="stat-icon vacant-icon">
            <Icon name="AlertCircle" :size="24" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.vacantArea') }}</div>
            <div class="stat-value color-danger">{{ formatArea(stats.vacantArea) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="stat-card">
          <div class="stat-icon rate-icon">
            <Icon name="TrendingUp" :size="24" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.leaseRate') }}</div>
            <div class="stat-value color-warning">{{ formatPercent(stats.leaseRate) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="stat-card">
          <div class="stat-icon price-icon">
            <Icon name="DollarSign" :size="24" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.avgRentPrice') }}</div>
            <div class="stat-value color-primary">{{ formatMoney(stats.avgRentPrice) }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      show-floor
      show-biz-type
      @search="handleSearch"
      @export="handleExport"
    >
      <template #extra>
        <el-form-item :label="t('report.shopLedger.shopStatus')">
          <el-select
            v-model="shopStatus"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            style="width: 130px"
            :teleported="false"
          >
            <el-option
              v-for="item in shopStatusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.shopLedger.keyword')">
          <el-input
            v-model="keyword"
            :placeholder="t('report.shopLedger.keywordPlaceholder')"
            clearable
            style="width: 160px"
          />
        </el-form-item>
      </template>
    </ReportFilter>

    <!-- 工具栏 -->
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #buttons>
        <el-button @click="loadData">
          <Icon name="RefreshCcw" :size="14" />
          {{ t('common.refresh') }}
        </el-button>
      </template>
      <template #tools>
        <el-button
          circle
          :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')"
          @click="toggleFullscreen"
        >
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>

    <!-- 数据表格 -->
    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="tableData"
        :export-config="exportConfig"
        :print-config="{}"
        border
        stripe
        show-overflow="tooltip"
        :row-config="{ isHover: true, isCurrent: true }"
        :height="tableHeight"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="buildingName" :title="t('report.shopLedger.colBuilding')" min-width="100" />
        <vxe-column field="floorName" :title="t('report.shopLedger.colFloor')" min-width="80" />
        <vxe-column field="shopCode" :title="t('report.shopLedger.colShopCode')" min-width="120">
          <template #default="{ row }">
            <span class="shop-code">{{ row.shopCode }}</span>
          </template>
        </vxe-column>
        <vxe-column field="shopName" :title="t('report.shopLedger.colShopName')" min-width="120" />
        <vxe-column field="area" :title="t('report.shopLedger.colArea')" width="100" align="right">
          <template #default="{ row }">
            {{ formatArea(row.area) }}
          </template>
        </vxe-column>
        <vxe-column field="rentableArea" :title="t('report.shopLedger.colRentableArea')" width="110" align="right">
          <template #default="{ row }">
            {{ formatArea(row.rentableArea) }}
          </template>
        </vxe-column>
        <vxe-column field="businessTypeName" :title="t('report.shopLedger.colBusinessType')" width="100" align="center">
          <template #default="{ row }">
            {{ row.businessTypeName || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="status" :title="t('report.shopLedger.colShopStatus')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getShopStatusType(row.status)" size="small">
              {{ getShopStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.shopLedger.colMerchant')" min-width="120">
          <template #default="{ row }">
            {{ row.merchantName || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="brandName" :title="t('report.shopLedger.colBrand')" min-width="100">
          <template #default="{ row }">
            {{ row.brandName || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="contractNo" :title="t('report.shopLedger.colContractNo')" min-width="140">
          <template #default="{ row }">
            <span v-if="row.contractNo" class="contract-no">{{ row.contractNo }}</span>
            <span v-else>-</span>
          </template>
        </vxe-column>
        <vxe-column :title="t('report.shopLedger.colContractPeriod')" min-width="180">
          <template #default="{ row }">
            <span v-if="row.contractStart && row.contractEnd">
              {{ row.contractStart }} ~ {{ row.contractEnd }}
            </span>
            <span v-else>-</span>
          </template>
        </vxe-column>
        <vxe-column field="monthlyRent" :title="t('report.shopLedger.colMonthlyRent')" width="120" align="right">
          <template #default="{ row }">
            <span v-if="row.monthlyRent != null" class="amount">{{ formatMoney(row.monthlyRent) }}</span>
            <span v-else>-</span>
          </template>
        </vxe-column>
        <vxe-column field="progressStatus" :title="t('report.shopLedger.colLeasingStatus')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.progressStatus" :type="getLeasingStatusType(row.progressStatus)" size="small">
              {{ getLeasingStatusLabel(row.progressStatus) }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </vxe-column>
      </vxe-table>
    </div>

    <!-- 分页 -->
    <vxe-pager
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { exportToExcel } from '@/utils/excelExport'
import { getShopLedger } from '@/api/report/index'

const { t } = useI18n()

// ==================== 状态 ====================
const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(480)

// ReportFilter 自定义筛选字段
const shopStatus = ref('')
const keyword = ref('')

// 查询参数（分页 + 由 ReportFilter 合并后的筛选条件）
const queryParams = reactive({
  page: 1,
  size: 20
})

const total = ref(0)
const allData = ref([])
const tableData = computed(() => {
  const start = (queryParams.page - 1) * queryParams.size
  return allData.value.slice(start, start + queryParams.size)
})

// 统计数据
const stats = ref({
  totalShops: 0,
  totalGLA: 0,
  rentedArea: 0,
  vacantArea: 0,
  leaseRate: 0,
  avgRentPrice: 0
})

// ==================== 下拉选项 (computed) ====================
const shopStatusOptions = computed(() => [
  { label: t('report.shopLedger.statusRented'), value: 'RENTED' },
  { label: t('report.shopLedger.statusAvailable'), value: 'AVAILABLE' },
  { label: t('report.shopLedger.statusReserved'), value: 'RESERVED' },
  { label: t('report.shopLedger.statusMaintenance'), value: 'MAINTENANCE' }
])

// 导出配置
const exportConfig = {
  types: ['csv', 'html'],
  modes: ['current', 'all']
}

// ==================== 格式化函数 ====================
const formatArea = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  }) + ' ' + t('common.squareMeter')
}

const formatMoney = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const formatPercent = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toFixed(1) + '%'
}

// ==================== 状态映射 ====================

// 业态标签
const getBusinessTypeLabel = (type) => {
  if (!type) return '-'
  const keyMap = {
    retail: 'config.businessType.retail',
    food: 'config.businessType.food',
    entertainment: 'config.businessType.entertainment',
    service: 'config.businessType.service',
    mixed: 'config.businessType.mixed'
  }
  return keyMap[type] ? t(keyMap[type]) : type
}

// 铺位状态 Tag 类型
const getShopStatusType = (status) => {
  const types = {
    RENTED: 'success',
    AVAILABLE: 'primary',
    RESERVED: 'warning',
    MAINTENANCE: 'danger'
  }
  return types[status] ?? 'info'
}

// 铺位状态标签
const getShopStatusLabel = (status) => {
  const keyMap = {
    RENTED: 'report.shopLedger.statusRented',
    AVAILABLE: 'report.shopLedger.statusAvailable',
    RESERVED: 'report.shopLedger.statusReserved',
    MAINTENANCE: 'report.shopLedger.statusMaintenance'
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// 招商状态 Tag 类型
const getLeasingStatusType = (status) => {
  const types = {
    ENTERED: 'success',
    RENOVATING: 'primary',
    SIGNED: 'success',
    ACTIVE: 'warning',
    NEGOTIATING: 'warning',
    VACANT: 'info',
    RESERVED: 'info',
    MAINTENANCE: 'danger'
  }
  return types[status] ?? 'info'
}

// 招商状态标签
const getLeasingStatusLabel = (status) => {
  const keyMap = {
    ENTERED: 'config.progressStatus.entered',
    RENOVATING: 'config.progressStatus.renovating',
    SIGNED: 'config.progressStatus.signed',
    ACTIVE: 'config.progressStatus.active',
    NEGOTIATING: 'config.progressStatus.negotiating',
    VACANT: 'config.progressStatus.vacant',
    RESERVED: 'config.progressStatus.reserved',
    MAINTENANCE: 'config.progressStatus.maintenance'
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// ==================== 数据加载 ====================
const loadData = async (filterParams = {}) => {
  loading.value = true
  try {
    const params = {
      page: queryParams.page,
      size: queryParams.size,
      buildingId: filterParams.buildingId || undefined,
      floorId: filterParams.floorId || undefined,
      businessType: filterParams.businessType || undefined,
      status: shopStatus.value || undefined,
      keyword: keyword.value || undefined
    }
    const res = await getShopLedger(params)
    if (res.code === 200) {
      const d = res.data || {}
      allData.value = d.list || []
      total.value = allData.value.length
      // 更新统计卡片
      const s = d.summary || {}
      stats.value = {
        totalShops: Number(s.totalShops) || 0,
        totalGLA: Number(s.totalGLA) || 0,
        rentedArea: Number(s.rentedArea) || 0,
        vacantArea: Number(s.vacantArea) || 0,
        leaseRate: Number(s.leaseRate) || 0,
        avgRentPrice: Number(s.avgRentPrice) || 0
      }
    }
  } catch (error) {
    console.error('Load shop ledger data failed:', error)
  } finally {
    loading.value = false
  }
}

// ==================== 事件处理 ====================
const handleSearch = (params) => {
  queryParams.page = 1
  loadData(params)
}

const handleExport = () => {
  if (!allData.value || allData.value.length === 0) {
    ElMessage.warning(t('common.noData') || '暂无数据可导出')
    return
  }
  const columns = [
    { key: 'buildingName', title: t('report.shopLedger.colBuilding') },
    { key: 'floorName', title: t('report.shopLedger.colFloor') },
    { key: 'shopCode', title: t('report.shopLedger.colShopCode') },
    { key: 'shopName', title: t('report.shopLedger.colShopName') },
    { key: 'area', title: t('report.shopLedger.colArea') },
    { key: 'rentableArea', title: t('report.shopLedger.colRentableArea') },
    { key: 'businessTypeName', title: t('report.shopLedger.colBusinessType') },
    { key: 'status', title: t('report.shopLedger.colShopStatus') },
    { key: 'merchantName', title: t('report.shopLedger.colMerchant') },
    { key: 'brandName', title: t('report.shopLedger.colBrand') },
    { key: 'contractNo', title: t('report.shopLedger.colContractNo') },
    { key: 'monthlyRent', title: t('report.shopLedger.colMonthlyRent') },
    { key: 'progressStatus', title: t('report.shopLedger.colLeasingStatus') }
  ]
  // Map status/progressStatus labels for export
  const exportData = allData.value.map(row => ({
    ...row,
    status: getShopStatusLabel(row.status),
    progressStatus: getLeasingStatusLabel(row.progressStatus)
  }))
  exportToExcel(exportData, columns, t('report.shopLedger.title'))
}

const handlePageChange = () => {
  const filterParams = filterRef.value?.getParams() || {}
  loadData(filterParams)
}

const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  tableHeight.value = isFullscreen.value ? window.innerHeight - 340 : 480
}

// ==================== 初始化 ====================
onMounted(() => {
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
  loadData()
})
</script>

<style lang="scss" scoped>
.shop-ledger-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  // 统计卡片
  .stat-cards {
    margin-bottom: 16px;

    .stat-card {
      background: var(--bg-card);
      border-radius: 8px;
      padding: 16px 20px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
      display: flex;
      align-items: center;
      gap: 14px;
      min-height: 88px;
      box-sizing: border-box;

      .stat-icon {
        width: 48px;
        height: 48px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        &.total-icon {
          background: var(--bg-info-light);
          color: var(--primary);
        }

        &.gla-icon {
          background: var(--bg-info-light);
          color: var(--primary);
        }

        &.rented-icon {
          background: var(--bg-success-light);
          color: var(--success);
        }

        &.vacant-icon {
          background: var(--bg-danger-light);
          color: var(--danger);
        }

        &.rate-icon {
          background: var(--bg-info-light);
          color: var(--warning);
        }

        &.price-icon {
          background: var(--bg-info-light);
          color: var(--primary);
        }
      }

      .stat-body {
        flex: 1;
        min-width: 0;

        .stat-label {
          font-size: 13px;
          color: var(--text-secondary);
          margin-bottom: 6px;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .stat-value {
          font-size: 22px;
          font-weight: 700;
          line-height: 1.2;
          color: var(--text-primary);
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;

          &.color-primary {
            color: var(--primary);
          }

          &.color-info {
            color: var(--primary);
          }

          &.color-success {
            color: var(--success);
          }

          &.color-danger {
            color: var(--danger);
          }

          &.color-warning {
            color: var(--warning);
          }
        }
      }
    }
  }

  // 表格容器
  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .shop-code {
      font-family: monospace;
      font-size: 12px;
      color: var(--primary);
    }

    .contract-no {
      font-family: monospace;
      font-size: 12px;
    }

    .amount {
      font-weight: 500;
    }
  }
}
</style>
