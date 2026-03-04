<template>
  <div class="shop-ledger-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('report.shopLedger.title') }}</h3>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon total-icon">
            <Icon name="Building2" :size="22" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.totalShops') }}</div>
            <div class="stat-value color-primary">{{ stats.totalShops ?? '-' }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon gla-icon">
            <Icon name="Maximize2" :size="22" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.totalGLA') }}</div>
            <div class="stat-value color-info">{{ formatArea(stats.totalGLA) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon rented-icon">
            <Icon name="CheckCircle" :size="22" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.rentedArea') }}</div>
            <div class="stat-value color-success">{{ formatArea(stats.rentedArea) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon vacant-icon">
            <Icon name="AlertCircle" :size="22" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.vacantArea') }}</div>
            <div class="stat-value color-danger">{{ formatArea(stats.vacantArea) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon rate-icon">
            <Icon name="TrendingUp" :size="22" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.leaseRate') }}</div>
            <div class="stat-value color-warning">{{ formatPercent(stats.leaseRate) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon price-icon">
            <Icon name="DollarSign" :size="22" />
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ t('report.shopLedger.avgRentPrice') }}</div>
            <div class="stat-value color-primary">{{ formatMoney(stats.avgRentPrice) }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 筛选条件 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item :label="t('report.shopLedger.building')">
          <el-select
            v-model="queryParams.buildingId"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            style="width: 160px"
            @change="handleBuildingChange"
          >
            <el-option
              v-for="item in buildingList"
              :key="item.id"
              :label="item.buildingName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.shopLedger.floor')">
          <el-select
            v-model="queryParams.floorId"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            :disabled="!queryParams.buildingId"
            style="width: 140px"
          >
            <el-option
              v-for="item in floorList"
              :key="item.id"
              :label="item.floorName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.shopLedger.businessType')">
          <el-select
            v-model="queryParams.businessType"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            style="width: 130px"
          >
            <el-option
              v-for="item in businessTypeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.shopLedger.shopStatus')">
          <el-select
            v-model="queryParams.shopStatus"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            style="width: 130px"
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
            v-model="queryParams.keyword"
            :placeholder="t('report.shopLedger.keywordPlaceholder')"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <Icon name="Search" :size="14" />
            </template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="14" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.reset') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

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
        highlight-hover-row
        highlight-current-row
        resizable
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
import Icon from '@/components/Icon/index.vue'
import { getShopLedger } from '@/api/report/index'
import { getBuildingList } from '@/api/asset/building'
import { getFloorsByBuildingId } from '@/api/asset/floor'

const { t } = useI18n()

// ==================== 状态 ====================
const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const tableHeight = ref(480)

// 查询参数
const queryParams = reactive({
  page: 1,
  size: 20,
  buildingId: '',
  floorId: '',
  businessType: '',
  shopStatus: '',
  keyword: ''
})

const total = ref(0)
const tableData = ref([])

// 统计数据
const stats = ref({
  totalShops: 0,
  totalGLA: 0,
  rentedArea: 0,
  vacantArea: 0,
  leaseRate: 0,
  avgRentPrice: 0
})

// 楼栋/楼层列表
const buildingList = ref([])
const floorList = ref([])

// ==================== 下拉选项 (computed) ====================
const businessTypeOptions = computed(() => [
  { label: t('config.businessType.retail'), value: 'retail' },
  { label: t('config.businessType.food'), value: 'food' },
  { label: t('config.businessType.entertainment'), value: 'entertainment' },
  { label: t('config.businessType.service'), value: 'service' },
  { label: t('config.businessType.mixed'), value: 'mixed' }
])

const shopStatusOptions = computed(() => [
  { label: t('report.shopLedger.statusRented'), value: 'RENTED' },
  { label: t('report.shopLedger.statusAvailable'), value: 'AVAILABLE' },
  { label: t('report.shopLedger.statusReserved'), value: 'RESERVED' },
  { label: t('report.shopLedger.statusMaintenance'), value: 'MAINTENANCE' }
])

// 导出配置
const exportConfig = {
  types: ['xlsx', 'csv', 'html'],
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
    RENOVATING: '',
    SIGNED: '',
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
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: queryParams.page,
      size: queryParams.size,
      buildingId: queryParams.buildingId || undefined,
      floorId: queryParams.floorId || undefined,
      businessType: queryParams.businessType || undefined,
      status: queryParams.shopStatus || undefined,
      keyword: queryParams.keyword || undefined
    }
    const res = await getShopLedger(params)
    if (res.code === 200) {
      const d = res.data || {}
      tableData.value = d.list || []
      total.value = tableData.value.length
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

// 加载楼栋列表
const loadBuildingList = async () => {
  try {
    const res = await getBuildingList()
    if (res.code === 200) {
      buildingList.value = res.data || []
    }
  } catch (error) {
    console.error('Load building list failed:', error)
  }
}

// 加载楼层列表
const loadFloorList = async (buildingId) => {
  if (!buildingId) {
    floorList.value = []
    return
  }
  try {
    const res = await getFloorsByBuildingId(buildingId)
    if (res.code === 200) {
      floorList.value = res.data || []
    }
  } catch (error) {
    console.error('Load floor list failed:', error)
  }
}

// ==================== 事件处理 ====================
const handleBuildingChange = (val) => {
  queryParams.floorId = ''
  if (val) {
    loadFloorList(val)
  } else {
    floorList.value = []
  }
}

const handleSearch = () => {
  queryParams.page = 1
  loadData()
}

const handleReset = () => {
  queryParams.page = 1
  queryParams.size = 20
  queryParams.buildingId = ''
  queryParams.floorId = ''
  queryParams.businessType = ''
  queryParams.shopStatus = ''
  queryParams.keyword = ''
  floorList.value = []
  loadData()
}

const handlePageChange = () => {
  loadData()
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
  loadBuildingList()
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
      color: #1e293b;
      margin: 0;
    }
  }

  // 统计卡片
  .stat-cards {
    margin-bottom: 16px;

    .stat-card {
      :deep(.el-card__body) {
        display: flex;
        align-items: center;
        gap: 12px;
        padding: 16px;
      }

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
          color: #2563eb;
        }

        &.gla-icon {
          background: var(--bg-info-light);
          color: #0284c7;
        }

        &.rented-icon {
          background: var(--bg-success-light);
          color: #16a34a;
        }

        &.vacant-icon {
          background: var(--bg-danger-light);
          color: #dc2626;
        }

        &.rate-icon {
          background: var(--bg-card)beb;
          color: #d97706;
        }

        &.price-icon {
          background: #faf5ff;
          color: #7c3aed;
        }
      }

      .stat-body {
        flex: 1;
        min-width: 0;

        .stat-label {
          font-size: 12px;
          color: var(--text-secondary);
          margin-bottom: 4px;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .stat-value {
          font-size: 28px;
          font-weight: 600;
          line-height: 1.2;

          &.color-primary {
            color: #2563eb;
          }

          &.color-info {
            color: #0284c7;
          }

          &.color-success {
            color: #16a34a;
          }

          &.color-danger {
            color: #dc2626;
          }

          &.color-warning {
            color: #d97706;
          }
        }
      }
    }
  }

  // 筛选区
  .filter-section {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    margin-bottom: 16px;

    :deep(.el-form-item) {
      margin-bottom: 0;
    }
  }

  // 表格容器
  .table-container {
    background: var(--bg-card);
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    margin-bottom: 16px;

    .shop-code {
      font-family: monospace;
      font-size: 12px;
      color: #2563eb;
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
