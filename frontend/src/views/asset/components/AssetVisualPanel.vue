<template>
  <div class="asset-visual-panel">
    <!-- 面板头部 -->
    <div class="panel-header">
      <div class="header-left">
        <h4 class="panel-title">{{ t('asset.visualPanel.title') }}</h4>
        <el-tag v-if="floorId" size="small" type="info">
          {{ t('asset.visualPanel.floorSelected') }}
        </el-tag>
      </div>
      <div class="header-right">
        <el-button icon="Refresh" circle size="small" @click="refresh" />
      </div>
    </div>

    <!-- 统计信息 -->
    <div class="statistics-bar" v-if="statistics">
      <div class="stat-item" v-for="(stat, key) in statisticsDisplay" :key="key">
        <span class="stat-value" :style="{ color: stat.color }">{{ stat.value }}</span>
        <span class="stat-label">{{ stat.label }}</span>
      </div>
    </div>

    <!-- 可视化内容 -->
    <div class="visual-content">
      <div v-if="!floorId" class="empty-placeholder">
        <el-empty :description="t('asset.manage.selectFloorFirst')" />
      </div>
      <div v-else-if="loading" class="loading-placeholder">
        <el-icon class="is-loading" :size="40"><Loading /></el-icon>
        <p>{{ t('common.loading') }}</p>
      </div>
      <template v-else>
        <el-tabs v-model="activeTab" class="visual-tabs">
          <el-tab-pane :label="t('asset.splitMerge.visual')" name="visual">
            <AssetVisual
              ref="assetVisualRef"
              :floor-id="floorId"
              :assets="assets"
              @asset-select="handleAssetSelect"
              @asset-edit="handleAssetEdit"
              @asset-delete="handleAssetDelete"
              @asset-create="handleAssetCreate"
              @refresh="refresh"
              @asset-split="handleAssetSplit"
              @asset-merge="handleAssetMerge"
              @asset-lineage="handleAssetLineage"
            />
          </el-tab-pane>
          <el-tab-pane :label="t('asset.splitMerge.splitOrder') + '/' + t('asset.splitMerge.mergeOrder')" name="orders">
            <SplitMergeOrderList ref="orderListRef" :floor-id="floorId" @create-split="handleCreateSplit" @create-merge="handleCreateMerge" />
          </el-tab-pane>
        </el-tabs>
      </template>
    </div>

    <!-- 广告位表单 -->
    <AdvertisingForm
      ref="advertisingFormRef"
      @success="handleFormSuccess"
    />

    <!-- 共享空间表单 -->
    <SharedSpaceForm
      ref="sharedSpaceFormRef"
      @success="handleFormSuccess"
    />

    <!-- 仓库表单 -->
    <WarehouseForm
      ref="warehouseFormRef"
      @success="handleFormSuccess"
    />

    <!-- 拆分表单 -->
    <SplitFormDialog ref="splitFormRef" @success="handleFormSuccess" />

    <!-- 合并表单 -->
    <MergeFormDialog ref="mergeFormRef" @success="handleFormSuccess" />

    <!-- 溯源树 -->
    <AssetLineageTree ref="lineageTreeRef" />
  </div>
</template>

<script setup name="AssetVisualPanel">
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
import { Loading } from '@element-plus/icons-vue'
import AssetVisual from './AssetVisual.vue'
import AdvertisingForm from './AdvertisingForm.vue'
import SharedSpaceForm from './SharedSpaceForm.vue'
import WarehouseForm from './WarehouseForm.vue'
import SplitMergeOrderList from './SplitMergeOrderList.vue'
import SplitFormDialog from './SplitFormDialog.vue'
import MergeFormDialog from './MergeFormDialog.vue'
import AssetLineageTree from './AssetLineageTree.vue'
import { getFloorAssets } from '@/api/asset/visualization'
import { deleteShop } from '@/api/asset/shop'
import { deleteAdvertising } from '@/api/asset/advertising'
import { deleteSharedSpace } from '@/api/asset/sharedSpace'
import { deleteWarehouse } from '@/api/asset/warehouse'
import { ASSET_STATUS } from '@/config/assetTypes'

const props = defineProps({
  buildingId: {
    type: [String, Number],
    default: null
  },
  floorId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['shop-add', 'shop-edit', 'shop-delete'])

// 引用
const assetVisualRef = ref(null)
const advertisingFormRef = ref(null)
const sharedSpaceFormRef = ref(null)
const warehouseFormRef = ref(null)
const splitFormRef = ref(null)
const mergeFormRef = ref(null)
const lineageTreeRef = ref(null)
const orderListRef = ref(null)

// 状态
const loading = ref(false)
const assets = ref([])
const activeTab = ref('visual')

// 统计数据
const statistics = computed(() => {
  const stats = {
    total: assets.value.length,
    shop: 0,
    advertising: 0,
    sharedSpace: 0,
    warehouse: 0,
    available: 0,
    rented: 0
  }

  assets.value.forEach(asset => {
    switch (asset.assetType) {
      case 'SHOP':
        stats.shop++
        break
      case 'ADVERTISING':
        stats.advertising++
        break
      case 'SHARED_SPACE':
        stats.sharedSpace++
        break
      case 'WAREHOUSE':
        stats.warehouse++
        break
    }

    if (asset.status === 'AVAILABLE') {
      stats.available++
    } else if (asset.status === 'RENTED') {
      stats.rented++
    }
  })

  return stats
})

const statisticsDisplay = computed(() => {
  return {
    total: { label: t('asset.manage.totalAssets'), value: statistics.value.total, color: 'var(--text-primary)' },
    shop: { label: t('asset.manage.assetTypeShop'), value: statistics.value.shop, color: '#409EFF' },
    advertising: { label: t('asset.manage.assetTypeAdvertising'), value: statistics.value.advertising, color: '#E91E63' },
    sharedSpace: { label: t('asset.manage.assetTypeSharedSpace'), value: statistics.value.sharedSpace, color: '#9C27B0' },
    warehouse: { label: t('asset.manage.assetTypeWarehouse'), value: statistics.value.warehouse, color: '#795548' },
    available: { label: t('asset.shop.statAvailable'), value: statistics.value.available, color: ASSET_STATUS.AVAILABLE.color },
    rented: { label: t('asset.shop.statRented'), value: statistics.value.rented, color: ASSET_STATUS.RENTED.color }
  }
})

// 加载资产数据
async function loadAssets() {
  if (!props.floorId) {
    assets.value = []
    return
  }

  loading.value = true
  try {
    const res = await getFloorAssets(props.floorId)
    if (res.code === 200) {
      assets.value = res.data || []
    } else {
      throw new Error(res.message || t('asset.manage.loadFailed'))
    }
  } catch (error) {
    console.error(t('asset.manage.loadFailed'), error)
    ElMessage.error(t('asset.manage.loadFailed'))
    assets.value = []
  } finally {
    loading.value = false
  }
}

// 刷新
function refresh() {
  loadAssets()
}

// 处理资产选择
function handleAssetSelect(asset) {
  // 可以在这里处理选择事件
}

// 处理资产编辑
function handleAssetEdit(asset) {
  switch (asset.assetType) {
    case 'SHOP':
      emit('shop-edit', { id: asset.id })
      break
    case 'ADVERTISING':
      advertisingFormRef.value?.open(asset.id, props.buildingId, props.floorId)
      break
    case 'SHARED_SPACE':
      sharedSpaceFormRef.value?.open(asset.id, props.buildingId, props.floorId)
      break
    case 'WAREHOUSE':
      warehouseFormRef.value?.open(asset.id, props.buildingId, props.floorId)
      break
  }
}

// 处理资产删除
function handleAssetDelete(asset) {
  const typeLabels = {
    SHOP: t('asset.manage.assetTypeShop'),
    ADVERTISING: t('asset.manage.assetTypeAdvertising'),
    SHARED_SPACE: t('asset.manage.assetTypeSharedSpace'),
    WAREHOUSE: t('asset.manage.assetTypeWarehouse')
  }

  ElMessageBox.confirm(
    t('asset.manage.deleteAssetConfirm', { type: typeLabels[asset.assetType] || '', name: asset.name || asset.code }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      let res
      switch (asset.assetType) {
        case 'SHOP':
          res = await deleteShop(asset.id)
          emit('shop-delete', { id: asset.id })
          break
        case 'ADVERTISING':
          res = await deleteAdvertising(asset.id)
          break
        case 'SHARED_SPACE':
          res = await deleteSharedSpace(asset.id)
          break
        case 'WAREHOUSE':
          res = await deleteWarehouse(asset.id)
          break
      }

      if (res && res.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        refresh()
      } else {
        throw new Error(res?.message || t('asset.manage.deleteFailed'))
      }
    } catch (error) {
      console.error('deleteAsset failed', error)
      ElMessage.error(error.message || t('asset.manage.deleteFailed'))
    }
  }).catch(() => {})
}

// 处理资产创建
function handleAssetCreate(assetData) {
  switch (assetData.assetType) {
    case 'SHOP':
      emit('shop-add', {
        position: JSON.stringify(assetData.position)
      })
      break
    case 'ADVERTISING':
      advertisingFormRef.value?.open(null, props.buildingId, props.floorId, assetData.position)
      break
    case 'SHARED_SPACE':
      sharedSpaceFormRef.value?.open(null, props.buildingId, props.floorId, assetData.position)
      break
    case 'WAREHOUSE':
      warehouseFormRef.value?.open(null, props.buildingId, props.floorId, assetData.position)
      break
  }
}

// 表单成功回调
function handleFormSuccess() {
  refresh()
  orderListRef.value?.loadData()
}

// 拆分处理（从画布右键或列表页新建）
function handleAssetSplit(asset) {
  console.log('[AssetVisualPanel] handleAssetSplit called, splitFormRef:', splitFormRef.value, 'asset:', asset)
  splitFormRef.value?.open(asset)
}

// 从列表页新建拆分单（无预选资产）
function handleCreateSplit() {
  console.log('[AssetVisualPanel] handleCreateSplit called, splitFormRef:', splitFormRef.value)
  splitFormRef.value?.open(null)
}

// 从列表页新建合并单（无预选资产）
function handleCreateMerge() {
  console.log('[AssetVisualPanel] handleCreateMerge called, mergeFormRef:', mergeFormRef.value)
  mergeFormRef.value?.open([], false)
}

// 合并处理
function handleAssetMerge({ assets, isAdjacent }) {
  console.log('[AssetVisualPanel] handleAssetMerge called, mergeFormRef:', mergeFormRef.value, 'assets:', assets)
  mergeFormRef.value?.open(assets, isAdjacent)
}

// 溯源处理
function handleAssetLineage({ assetType, assetId }) {
  console.log('[AssetVisualPanel] handleAssetLineage called, lineageTreeRef:', lineageTreeRef.value, 'type:', assetType, 'id:', assetId)
  lineageTreeRef.value?.open(assetType, assetId)
}

// 监听楼层变化
watch(() => props.floorId, () => {
  loadAssets()
}, { immediate: true })

// 暴露方法
defineExpose({
  refresh,
  loadAssets
})
</script>

<style scoped lang="scss">
.asset-visual-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;

  .panel-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    border-bottom: 1px solid var(--border-base);
    background: var(--bg-card);

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;

      .panel-title {
        margin: 0;
        font-size: 16px;
        font-weight: 600;
        color: var(--text-primary);
      }
    }
  }

  .statistics-bar {
    display: flex;
    padding: 12px 16px;
    background: var(--bg-muted);
    border-bottom: 1px solid var(--border-base);
    gap: 24px;
    flex-wrap: wrap;

    .stat-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      min-width: 60px;

      .stat-value {
        font-size: 20px;
        font-weight: 600;
        line-height: 1.2;
      }

      .stat-label {
        font-size: 12px;
        color: var(--text-secondary);
        margin-top: 4px;
      }
    }
  }

  .visual-content {
    flex: 1;
    overflow: hidden;
    position: relative;
    display: flex;
    flex-direction: column;

    .visual-tabs {
      flex: 1;
      display: flex;
      flex-direction: column;
      overflow: hidden;

      :deep(.el-tabs__content) {
        flex: 1;
        overflow: auto;
      }
      :deep(.el-tab-pane) {
        height: 100%;
      }
    }

    .empty-placeholder,
    .loading-placeholder {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;
      color: var(--text-secondary);

      p {
        margin-top: 12px;
        font-size: 14px;
      }
    }
  }
}
</style>
