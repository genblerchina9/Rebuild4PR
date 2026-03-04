<template>
  <div class="layer-toolbar">
    <div class="toolbar-row toolbar-main">
      <div class="toolbar-left">
        <!-- 楼栋选择 -->
        <el-select
          v-model="currentBuilding"
          :placeholder="t('merchant.workbench.selectBuilding')"
          @change="handleBuildingChange"
          style="width: 160px"
        >
          <el-option
            v-for="building in buildings"
            :key="building.id"
            :label="building.buildingName"
            :value="building.id"
          />
        </el-select>

        <!-- 楼层选择 -->
        <el-select
          v-model="currentFloor"
          :placeholder="t('merchant.workbench.selectFloor')"
          @change="handleFloorChange"
          style="width: 140px"
        >
          <el-option
            v-for="floor in floors"
            :key="floor.id"
            :label="floor.floorName"
            :value="floor.id"
          />
        </el-select>
      </div>

      <!-- 工作阶段切换（核心功能区） -->
      <div class="toolbar-center">
        <el-radio-group v-model="currentPhase" size="default" @change="handlePhaseChange">
          <el-radio-button value="ANALYTICS">
            <el-icon><PieChart /></el-icon>
            {{ t('merchant.workbench.phaseAnalytics') }}
          </el-radio-button>
          <el-radio-button value="PROGRESS">
            <el-icon><Promotion /></el-icon>
            {{ t('merchant.workbench.phaseProgress') }}
          </el-radio-button>
        </el-radio-group>
      </div>

      <div class="toolbar-right">
        <!-- 视图切换（招商执行阶段显示） -->
        <el-radio-group
          v-if="currentPhase === 'PROGRESS'"
          v-model="viewMode"
          size="small"
          class="view-mode-toggle"
        >
          <el-radio-button value="list">
            <el-icon><List /></el-icon>
            {{ t('merchant.workbench.viewList') }}
          </el-radio-button>
          <el-radio-button value="canvas">
            <el-icon><Monitor /></el-icon>
            {{ t('merchant.workbench.viewCanvas') }}
          </el-radio-button>
        </el-radio-group>

        <!-- 筛选切换按钮 -->
        <el-button
          :type="showFilters ? 'primary' : 'default'"
          plain
          @click="showFilters = !showFilters"
        >
          <el-icon><Filter /></el-icon>
          {{ t('merchant.workbench.filter') }}
          <el-badge v-if="activeFilterCount > 0" :value="activeFilterCount" class="filter-badge" />
        </el-button>

        <!-- 刷新按钮 -->
        <el-button
          :loading="loading"
          @click="handleRefresh"
        >
          <el-icon><Refresh /></el-icon>
          {{ t('common.refresh') }}
        </el-button>

        <!-- 全屏按钮 -->
        <el-button
          @click="handleToggleFullscreen"
        >
          <el-icon><FullScreen v-if="!fullscreen" /><Close v-else /></el-icon>
          {{ fullscreen ? t('merchant.workbench.exitFullscreen') : t('merchant.workbench.fullscreen') }}
        </el-button>
      </div>
    </div>

    <!-- 筛选条件行（可折叠） -->
    <el-collapse-transition>
      <div v-show="showFilters" class="toolbar-row toolbar-filters">
        <!-- 资产名称搜索 -->
        <el-input
          v-model="searchKeyword"
          :placeholder="t('merchant.workbench.searchAssetName')"
          clearable
          style="width: 200px"
          @input="handleSearchInput"
          @clear="handleSearchClear"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <!-- 资产类型筛选 -->
        <el-select
          v-model="assetType"
          :placeholder="t('merchant.workbench.assetType')"
          clearable
          style="width: 140px"
          @change="handleAssetTypeChange"
        >
          <el-option :label="t('merchant.workbench.assetTypeShop')" value="SHOP" />
          <el-option :label="t('merchant.workbench.assetTypeParking')" value="PARKING" />
          <el-option :label="t('merchant.workbench.assetTypeSharedSpace')" value="SHARED_SPACE" />
          <el-option :label="t('merchant.workbench.assetTypeWarehouse')" value="WAREHOUSE" />
          <el-option :label="t('merchant.workbench.assetTypeAdvertising')" value="ADVERTISING" />
        </el-select>

        <!-- 业态筛选（招商执行阶段显示） -->
        <el-select
          v-if="currentPhase === 'PROGRESS'"
          v-model="businessType"
          :placeholder="t('merchant.workbench.businessTypeFilter')"
          clearable
          style="width: 140px"
          @change="handleBusinessTypeChange"
        >
          <el-option
            v-for="item in businessTypeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <!-- 进度状态筛选（招商执行阶段显示） -->
        <el-select
          v-if="currentPhase === 'PROGRESS'"
          v-model="progressStatus"
          :placeholder="t('merchant.workbench.progressFilter')"
          clearable
          style="width: 140px"
          @change="handleProgressStatusChange"
        >
          <el-option
            v-for="item in progressStatusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <!-- 清空筛选按钮 -->
        <el-button
          v-if="activeFilterCount > 0"
          text
          type="primary"
          @click="handleClearFilters"
        >
          {{ t('merchant.workbench.clearFilters') }}
        </el-button>
      </div>
    </el-collapse-transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { storeToRefs } from 'pinia'
import { useMerchantWorkbenchStore } from '@/stores/merchantWorkbench'
import { useUserStore } from '@/stores/user'
import { Filter, Search, PieChart, Promotion, Refresh, FullScreen, Close, List, Monitor } from '@element-plus/icons-vue'
import { debounce } from 'lodash-es'
import { LAYER_TYPES } from '@/config/merchantWorkbench'

const { t } = useI18n()
const workbenchStore = useMerchantWorkbenchStore()
const userStore = useUserStore()

const { currentBuildingId, currentFloorId, buildings, floors, loading, fullscreen, filters, currentLayerType, viewMode: storeViewMode } = storeToRefs(workbenchStore)

const currentBuilding = computed({
  get: () => currentBuildingId.value,
  set: (val) => workbenchStore.switchBuilding(val)
})

const currentFloor = computed({
  get: () => currentFloorId.value,
  set: (val) => workbenchStore.switchFloor(val)
})

// 工作阶段（数据分析/执行）
const currentPhase = computed({
  get: () => currentLayerType.value === LAYER_TYPES.ANALYTICS ? 'ANALYTICS' : 'PROGRESS',
  set: (val) => {
    const layerType = val === 'ANALYTICS' ? LAYER_TYPES.ANALYTICS : LAYER_TYPES.PROGRESS
    workbenchStore.switchLayer(layerType)
  }
})

// 视图模式（列表/画布）
const viewMode = computed({
  get: () => storeViewMode.value,
  set: (val) => workbenchStore.setViewMode(val)
})

// 筛选面板显示状态
const showFilters = ref(false)

// 筛选条件绑定
const searchKeyword = computed({
  get: () => filters.value.searchKeyword,
  set: (val) => workbenchStore.setFilter('searchKeyword', val)
})

const businessType = computed({
  get: () => filters.value.businessType,
  set: (val) => workbenchStore.setFilter('businessType', val)
})

const assetType = computed({
  get: () => filters.value.assetType,
  set: (val) => workbenchStore.setFilter('assetType', val)
})

const progressStatus = computed({
  get: () => filters.value.progressStatus,
  set: (val) => workbenchStore.setFilter('progressStatus', val)
})

// 激活的筛选条件数量
const activeFilterCount = computed(() => {
  let count = 0
  if (filters.value.searchKeyword) count++
  if (filters.value.assetType) count++
  if (filters.value.businessType) count++
  if (filters.value.progressStatus) count++
  return count
})

// 业态选项
const businessTypeOptions = computed(() => [
  { value: 'RETAIL', label: t('merchant.workbench.businessRetail') },
  { value: 'FOOD', label: t('merchant.workbench.businessFood') },
  { value: 'ENTERTAINMENT', label: t('merchant.workbench.businessEntertainment') },
  { value: 'SERVICE', label: t('merchant.workbench.businessService') },
  { value: 'NONE', label: t('merchant.workbench.businessNone') }
])

// 进度状态选项
const progressStatusOptions = computed(() => [
  { value: 'ENTERED', label: t('merchant.workbench.progressEntered') },
  { value: 'SIGNED', label: t('merchant.workbench.progressSigned') },
  { value: 'ACTIVE', label: t('merchant.workbench.progressActive') },
  { value: 'NEGOTIATING', label: t('merchant.workbench.progressNegotiating') },
  { value: 'VACANT', label: t('merchant.workbench.progressVacant') }
])

const handleBuildingChange = (buildingId) => {
  workbenchStore.switchBuilding(buildingId)
}

const handleFloorChange = (floorId) => {
  workbenchStore.switchFloor(floorId)
}

const handlePhaseChange = (phase) => {
  const layerType = phase === 'ANALYTICS' ? LAYER_TYPES.ANALYTICS : LAYER_TYPES.PROGRESS
  workbenchStore.switchLayer(layerType)
  // 切换阶段时清空选中状态
  workbenchStore.clearSelection()
}

const handleRefresh = () => {
  workbenchStore.refresh()
}

const handleToggleFullscreen = () => {
  workbenchStore.toggleFullscreen()
}

// 搜索输入防抖处理
const handleSearchInput = debounce((value) => {
  workbenchStore.setFilter('searchKeyword', value)
}, 300)

const handleSearchClear = () => {
  workbenchStore.setFilter('searchKeyword', '')
}

const handleAssetTypeChange = (value) => {
  workbenchStore.setFilter('assetType', value || '')
}

const handleBusinessTypeChange = (value) => {
  workbenchStore.setFilter('businessType', value || '')
}

const handleProgressStatusChange = (value) => {
  workbenchStore.setFilter('progressStatus', value || '')
}

const handleClearFilters = () => {
  workbenchStore.clearFilters()
}

onMounted(() => {
  // 加载楼栋列表：门店用户按orgId过滤，总公司用户看全部
  const orgId = String(userStore.orgLevel) !== '1' ? (userStore.orgId || null) : null
  workbenchStore.loadBuildings(orgId)
})
</script>

<style scoped lang="scss">
.layer-toolbar {
  background: var(--bg-card);
  border-bottom: 1px solid var(--border-base);

  .toolbar-row {
    display: flex;
    align-items: center;
    padding: 12px 16px;
  }

  .toolbar-main {
    justify-content: space-between;

    .toolbar-left,
    .toolbar-right {
      display: flex;
      align-items: center;
      gap: 12px;

      .view-mode-toggle {
        :deep(.el-radio-button__inner) {
          padding: 6px 12px;

          .el-icon {
            margin-right: 4px;
            vertical-align: middle;
          }
        }
      }
    }

    .toolbar-center {
      display: flex;
      align-items: center;

      :deep(.el-radio-group) {
        .el-radio-button__inner {
          padding: 10px 24px;
          font-weight: 500;

          .el-icon {
            margin-right: 6px;
            vertical-align: middle;
          }
        }
      }
    }
  }

  .toolbar-filters {
    gap: 12px;
    padding-top: 0;
    border-top: 1px dashed var(--border-base);
  }

  .filter-badge {
    margin-left: 4px;

    :deep(.el-badge__content) {
      height: 16px;
      line-height: 16px;
      padding: 0 5px;
    }
  }
}
</style>
