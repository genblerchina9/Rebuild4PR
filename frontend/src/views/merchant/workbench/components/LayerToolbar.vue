<template>
  <div class="layer-toolbar">
    <div class="toolbar-row toolbar-main">
      <div class="toolbar-left">
        <!-- 楼层选择 -->
        <el-select
          v-model="currentFloor"
          placeholder="选择楼层"
          @change="handleFloorChange"
          style="width: 140px"
        >
          <el-option
            v-for="floor in floorOptions"
            :key="floor.id"
            :label="floor.name"
            :value="floor.id"
          />
        </el-select>
      </div>

      <div class="toolbar-center">
        <!-- 图层Tab切换（移除@tab-change，只使用v-model避免重复调用） -->
        <el-tabs
          v-model="currentLayer"
          class="layer-tabs"
        >
          <el-tab-pane
            v-for="layer in visibleLayers"
            :key="layer.value"
            :label="layer.label"
            :name="layer.value"
          >
            <template #label>
              <span class="tab-label">
                <el-icon><component :is="layer.icon" /></el-icon>
                {{ layer.label }}
              </span>
            </template>
          </el-tab-pane>
        </el-tabs>
      </div>

      <div class="toolbar-right">
        <!-- 筛选切换按钮 -->
        <el-button
          :type="showFilters ? 'primary' : 'default'"
          plain
          @click="showFilters = !showFilters"
        >
          <el-icon><Filter /></el-icon>
          筛选
          <el-badge v-if="activeFilterCount > 0" :value="activeFilterCount" class="filter-badge" />
        </el-button>

        <!-- 刷新按钮 -->
        <el-button
          icon="Refresh"
          :loading="loading"
          @click="handleRefresh"
        >
          刷新
        </el-button>

        <!-- 全屏按钮 -->
        <el-button
          :icon="fullscreen ? 'Close' : 'FullScreen'"
          @click="handleToggleFullscreen"
        >
          {{ fullscreen ? '退出全屏' : '全屏' }}
        </el-button>
      </div>
    </div>

    <!-- 筛选条件行（可折叠） -->
    <el-collapse-transition>
      <div v-show="showFilters" class="toolbar-row toolbar-filters">
        <!-- 资产名称搜索 -->
        <el-input
          v-model="searchKeyword"
          placeholder="搜索资产名称"
          clearable
          style="width: 200px"
          @input="handleSearchInput"
          @clear="handleSearchClear"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <!-- 业态筛选 -->
        <el-select
          v-model="businessType"
          placeholder="业态筛选"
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

        <!-- 进度状态筛选 -->
        <el-select
          v-model="progressStatus"
          placeholder="进度筛选"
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
          清空筛选
        </el-button>
      </div>
    </el-collapse-transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useMerchantWorkbenchStore } from '@/stores/merchantWorkbench'
import { getLayerOptions } from '@/config/merchantWorkbench'
import { useUserStore } from '@/stores/user'
import { Filter, Search } from '@element-plus/icons-vue'
import { debounce } from 'lodash-es'

const workbenchStore = useMerchantWorkbenchStore()
const userStore = useUserStore()

const { currentFloorId, currentLayerType, loading, fullscreen, filters } = storeToRefs(workbenchStore)

const currentFloor = computed({
  get: () => currentFloorId.value,
  set: (val) => workbenchStore.switchFloor(val)
})

const currentLayer = computed({
  get: () => currentLayerType.value,
  set: (val) => workbenchStore.switchLayer(val)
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

const progressStatus = computed({
  get: () => filters.value.progressStatus,
  set: (val) => workbenchStore.setFilter('progressStatus', val)
})

// 激活的筛选条件数量
const activeFilterCount = computed(() => {
  let count = 0
  if (filters.value.searchKeyword) count++
  if (filters.value.businessType) count++
  if (filters.value.progressStatus) count++
  return count
})

// 楼层选项（模拟数据，实际应从API加载）
const floorOptions = ref([
  { id: 1, name: '1楼' },
  { id: 2, name: '2楼' },
  { id: 3, name: '3楼' }
])

// 业态选项
const businessTypeOptions = ref([
  { value: 'RETAIL', label: '零售' },
  { value: 'FOOD', label: '餐饮' },
  { value: 'ENTERTAINMENT', label: '娱乐' },
  { value: 'SERVICE', label: '服务' },
  { value: 'NONE', label: '未规划' }
])

// 进度状态选项
const progressStatusOptions = ref([
  { value: 'CONVERTED', label: '已签约' },
  { value: 'ACTIVE', label: '意向中' },
  { value: 'NEGOTIATING', label: '洽谈中' },
  { value: 'VACANT', label: '待招商' }
])

// 获取有权限的图层列表
const visibleLayers = computed(() => {
  const permissions = userStore.permissions
  return getLayerOptions(permissions)
})

const handleFloorChange = (floorId) => {
  workbenchStore.switchFloor(floorId)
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
  // 默认加载第1楼
  if (!currentFloor.value) {
    currentFloor.value = 1
  }
})
</script>

<style scoped lang="scss">
.layer-toolbar {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;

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
    }

    .toolbar-center {
      flex: 1;
      display: flex;
      justify-content: center;
    }
  }

  .toolbar-filters {
    gap: 12px;
    padding-top: 0;
    border-top: 1px dashed #e4e7ed;
  }

  .layer-tabs {
    :deep(.el-tabs__header) {
      margin: 0;
    }

    :deep(.el-tabs__nav-wrap) {
      &::after {
        display: none;
      }
    }

    .tab-label {
      display: flex;
      align-items: center;
      gap: 6px;
    }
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
