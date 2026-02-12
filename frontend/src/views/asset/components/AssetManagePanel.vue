<template>
  <div class="asset-manage-panel">
    <!-- 楼层选择器 -->
    <FloorTabSelector
      ref="floorTabSelectorRef"
      :building-id="buildingId"
      v-model="selectedFloorId"
      :disabled="isVisualEditing"
      @add-floor="$emit('floor-add')"
      @edit-floor="$emit('floor-edit', $event)"
      @delete-floor="handleFloorDeleteProxy"
    />

    <!-- 工具栏 -->
    <div class="panel-toolbar">
      <div class="toolbar-left">
        <el-button-group>
          <el-button
            :type="viewMode === 'visual' ? 'primary' : ''"
            icon="DataBoard"
            @click="viewMode = 'visual'"
          >
            可视化
          </el-button>
          <el-button
            :type="viewMode === 'list' ? 'primary' : ''"
            icon="List"
            @click="viewMode = 'list'"
          >
            列表
          </el-button>
        </el-button-group>
      </div>

      <div class="toolbar-center">
        <!-- 统计信息 -->
        <div class="statistics-items">
          <div class="stat-item">
            <span class="stat-value">{{ statistics.total }}</span>
            <span class="stat-label">总资产</span>
          </div>
          <el-divider direction="vertical" />
          <div class="stat-item" v-for="(stat, key) in typeStatistics" :key="key">
            <span class="stat-value" :style="{ color: stat.color }">{{ stat.count }}</span>
            <span class="stat-label">{{ stat.label }}</span>
          </div>
        </div>
      </div>

      <div class="toolbar-right">
        <el-dropdown
          v-if="viewMode === 'list'"
          @command="handleAddAsset"
          trigger="click"
        >
          <el-button type="primary" icon="Plus">
            新增资产 <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item
                v-for="type in assetTypeOptions"
                :key="type.value"
                :command="type.value"
              >
                <span class="type-dot" :style="{ background: type.color }"></span>
                {{ type.label }}
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button icon="Refresh" @click="refresh">刷新</el-button>
      </div>
    </div>

    <!-- 内容区 -->
    <div class="panel-content">
      <div v-if="!selectedFloorId" class="empty-placeholder">
        <el-empty description="请先选择楼层" />
      </div>
      <div v-else-if="loading" class="loading-placeholder">
        <el-icon class="is-loading" :size="40"><Loading /></el-icon>
        <p>加载中...</p>
      </div>
      <template v-else>
        <AssetVisual
          v-show="viewMode === 'visual'"
          ref="assetVisualRef"
          :floor-id="selectedFloorId"
          :assets="assets"
          @asset-select="handleAssetSelect"
          @asset-edit="handleAssetEdit"
          @asset-delete="handleAssetDelete"
          @asset-create="handleAssetCreate"
          @svg-parsed="handleSvgParsed"
          @refresh="loadAssets"
        />
        <AssetTable
          v-show="viewMode === 'list'"
          :assets="assets"
          :loading="loading"
          @edit="handleAssetEdit"
          @delete="handleAssetDelete"
        />
      </template>
    </div>

    <!-- 铺位表单 -->
    <ShopForm
      ref="shopFormRef"
      @success="handleFormSuccess"
    />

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

    <!-- 车位表单 -->
    <ParkingForm
      ref="parkingFormRef"
      @success="handleFormSuccess"
    />

    <!-- SVG导入对话框 -->
    <SvgImportDialog
      ref="svgImportDialogRef"
      :floor-id="selectedFloorId"
      :building-id="props.buildingId"
      @confirm="handleSvgImportConfirm"
    />
  </div>
</template>

<script setup name="AssetManagePanel">
import { ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Loading } from '@element-plus/icons-vue'
import FloorTabSelector from './FloorTabSelector.vue'
import AssetVisual from './AssetVisual.vue'
import AssetTable from './AssetTable.vue'
import ShopForm from './ShopForm.vue'
import AdvertisingForm from './AdvertisingForm.vue'
import SharedSpaceForm from './SharedSpaceForm.vue'
import WarehouseForm from './WarehouseForm.vue'
import ParkingForm from './ParkingForm.vue'
import SvgImportDialog from './SvgImportDialog.vue'
import { getFloorAssets, batchCreateAssets, clearFloorAssets } from '@/api/asset/visualization'
import { deleteShop } from '@/api/asset/shop'
import { deleteAdvertising } from '@/api/asset/advertising'
import { deleteSharedSpace } from '@/api/asset/sharedSpace'
import { deleteWarehouse } from '@/api/asset/warehouse'
import { deleteParking } from '@/api/asset/parking'
import { ASSET_TYPES, ASSET_STATUS } from '@/config/assetTypes'

const props = defineProps({
  buildingId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['floor-add', 'floor-edit', 'floor-delete'])

// 楼层删除事件代理
function handleFloorDeleteProxy(floor) {
  console.log('[AssetManagePanel] floor-delete proxy, floor:', floor?.id, floor?.floorName)
  emit('floor-delete', floor)
}

// 引用
const floorTabSelectorRef = ref(null)
const assetVisualRef = ref(null)
const shopFormRef = ref(null)
const advertisingFormRef = ref(null)
const sharedSpaceFormRef = ref(null)
const warehouseFormRef = ref(null)
const parkingFormRef = ref(null)
const svgImportDialogRef = ref(null)

// 状态
const selectedFloorId = ref(null)
const viewMode = ref('visual')
const loading = ref(false)
const assets = ref([])
const isDeletingAsset = ref(false) // 防止同时打开多个删除确认框

// 可视化画布是否处于编辑模式（编辑时锁定楼层切换）
const isVisualEditing = computed(() => {
  return assetVisualRef.value?.editMode ?? false
})

// 资产类型选项
const assetTypeOptions = computed(() => {
  return Object.values(ASSET_TYPES).map(item => ({
    value: item.type,
    label: item.label,
    color: item.color
  }))
})

// 统计数据
const statistics = computed(() => {
  return {
    total: assets.value.length
  }
})

const typeStatistics = computed(() => {
  const counts = {
    SHOP: { label: '铺位', count: 0, color: ASSET_TYPES.SHOP?.color || '#409EFF' },
    ADVERTISING: { label: '广告位', count: 0, color: ASSET_TYPES.ADVERTISING?.color || '#E91E63' },
    SHARED_SPACE: { label: '共享空间', count: 0, color: ASSET_TYPES.SHARED_SPACE?.color || '#9C27B0' },
    WAREHOUSE: { label: '仓库', count: 0, color: ASSET_TYPES.WAREHOUSE?.color || '#795548' },
    PARKING: { label: '车位', count: 0, color: ASSET_TYPES.PARKING?.color || '#607D8B' }
  }

  assets.value.forEach(asset => {
    if (counts[asset.assetType]) {
      counts[asset.assetType].count++
    }
  })

  return counts
})

// 加载资产数据
async function loadAssets() {
  if (!selectedFloorId.value) {
    assets.value = []
    return
  }

  loading.value = true
  try {
    const res = await getFloorAssets(selectedFloorId.value)
    if (res.code === 200) {
      assets.value = res.data || []
    } else {
      throw new Error(res.message || '加载失败')
    }
  } catch (error) {
    console.error('加载资产数据失败', error)
    ElMessage.error('加载资产数据失败')
    assets.value = []
  } finally {
    loading.value = false
  }
}

// 刷新
function refresh() {
  floorTabSelectorRef.value?.refresh()
  loadAssets()
}

// 新增资产
function handleAddAsset(assetType) {
  if (!selectedFloorId.value) {
    ElMessage.warning('请先选择楼层')
    return
  }

  switch (assetType) {
    case 'SHOP':
      shopFormRef.value?.open(null, props.buildingId, selectedFloorId.value)
      break
    case 'ADVERTISING':
      advertisingFormRef.value?.open(null, props.buildingId, selectedFloorId.value)
      break
    case 'SHARED_SPACE':
      sharedSpaceFormRef.value?.open(null, props.buildingId, selectedFloorId.value)
      break
    case 'WAREHOUSE':
      warehouseFormRef.value?.open(null, props.buildingId, selectedFloorId.value)
      break
    case 'PARKING':
      parkingFormRef.value?.open(null, props.buildingId, selectedFloorId.value)
      break
  }
}

// 处理资产选择
function handleAssetSelect(asset) {
  // 可以在这里处理选择事件
}

// 处理资产编辑
function handleAssetEdit(asset) {
  switch (asset.assetType) {
    case 'SHOP':
      shopFormRef.value?.open(asset.id, props.buildingId, selectedFloorId.value)
      break
    case 'ADVERTISING':
      advertisingFormRef.value?.open(asset.id, props.buildingId, selectedFloorId.value)
      break
    case 'SHARED_SPACE':
      sharedSpaceFormRef.value?.open(asset.id, props.buildingId, selectedFloorId.value)
      break
    case 'WAREHOUSE':
      warehouseFormRef.value?.open(asset.id, props.buildingId, selectedFloorId.value)
      break
    case 'PARKING':
      parkingFormRef.value?.open(asset.id, props.buildingId, selectedFloorId.value)
      break
  }
}

// 处理资产删除
async function handleAssetDelete(asset, onSuccess, onError) {
  // 防止同时打开多个删除确认框
  if (isDeletingAsset.value) {
    console.warn('已有删除操作在进行中')
    if (typeof onError === 'function') {
      onError()
    }
    return
  }

  const typeLabels = {
    SHOP: '铺位',
    ADVERTISING: '广告位',
    SHARED_SPACE: '共享空间',
    WAREHOUSE: '仓库',
    PARKING: '车位'
  }

  // 设置删除中状态
  isDeletingAsset.value = true

  // 检查是否在全屏模式，如果是则临时退出
  const wasFullscreen = !!document.fullscreenElement
  let fullscreenElement = null
  if (wasFullscreen) {
    fullscreenElement = document.fullscreenElement
    await document.exitFullscreen().catch(err => {
      console.warn('退出全屏失败:', err)
    })
    // 等待全屏动画完成
    await new Promise(resolve => setTimeout(resolve, 100))
  }

  ElMessageBox.confirm(
    `确认删除${typeLabels[asset.assetType] || '资产'}"${asset.name || asset.code}"？`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      let res
      switch (asset.assetType) {
        case 'SHOP':
          res = await deleteShop(asset.id)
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
        case 'PARKING':
          res = await deleteParking(asset.id)
          break
      }

      if (res && res.code === 200) {
        ElMessage.success('删除成功')
        // 从本地数据中移除
        const index = assets.value.findIndex(a => a.id === asset.id)
        if (index > -1) {
          assets.value.splice(index, 1)
        }
        // 如果有成功回调（从可视化组件传来），执行回调
        if (typeof onSuccess === 'function') {
          onSuccess()
        }
      } else {
        throw new Error(res?.message || '删除失败')
      }
    } catch (error) {
      console.error('删除资产失败', error)
      ElMessage.error(error.message || '删除失败')
      // 调用失败回调
      if (typeof onError === 'function') {
        onError()
      }
    } finally {
      // 无论成功还是失败，都重置删除状态
      isDeletingAsset.value = false
      // 如果之前是全屏，恢复全屏
      if (wasFullscreen && fullscreenElement) {
        await fullscreenElement.requestFullscreen().catch(err => {
          console.warn('恢复全屏失败:', err)
        })
      }
    }
  }).catch(async () => {
    // 用户取消删除，调用失败回调和重置状态
    isDeletingAsset.value = false
    if (typeof onError === 'function') {
      onError()
    }
    // 如果之前是全屏，恢复全屏
    if (wasFullscreen && fullscreenElement) {
      await fullscreenElement.requestFullscreen().catch(err => {
        console.warn('恢复全屏失败:', err)
      })
    }
  })
}

// 处理资产创建（从画布绘制）
function handleAssetCreate(assetData) {
  const position = assetData.position
  switch (assetData.assetType) {
    case 'SHOP':
      shopFormRef.value?.open(null, props.buildingId, selectedFloorId.value, position)
      break
    case 'ADVERTISING':
      advertisingFormRef.value?.open(null, props.buildingId, selectedFloorId.value, assetData.position)
      break
    case 'SHARED_SPACE':
      sharedSpaceFormRef.value?.open(null, props.buildingId, selectedFloorId.value, assetData.position)
      break
    case 'WAREHOUSE':
      warehouseFormRef.value?.open(null, props.buildingId, selectedFloorId.value, assetData.position)
      break
    case 'PARKING':
      parkingFormRef.value?.open(null, props.buildingId, selectedFloorId.value, assetData.position)
      break
  }
}

// 表单成功回调（静默刷新，不设loading，避免AssetVisual组件被v-if销毁重建导致editMode丢失）
async function handleFormSuccess() {
  if (!selectedFloorId.value) return
  try {
    const res = await getFloorAssets(selectedFloorId.value)
    if (res.code === 200) {
      assets.value = res.data || []
    }
  } catch (error) {
    console.error('刷新资产数据失败', error)
  }
}

// SVG 解析完成 → 打开映射对话框
function handleSvgParsed({ shapes, svgContent }) {
  if (!shapes || shapes.length === 0) {
    ElMessage.warning('SVG中未识别到有效形状')
    return
  }
  svgImportDialogRef.value?.open(shapes, svgContent)
}

// SVG 导入确认 → 清除现有资产 → 批量创建资产
async function handleSvgImportConfirm(data) {
  if (!data.shapes || data.shapes.length === 0) return
  if (!selectedFloorId.value) {
    ElMessage.error('请先选择楼层')
    return
  }

  try {
    // 先清除该楼层现有资产
    if (assets.value.length > 0) {
      const clearRes = await clearFloorAssets(selectedFloorId.value)
      if (clearRes.code === 200) {
        ElMessage.info(`已清除楼层原有 ${clearRes.data.deletedCount} 个资产`)
      }
    }

    const items = data.shapes.map(s => ({
      assetType: s.assetType,
      buildingId: props.buildingId,
      floorId: selectedFloorId.value,
      position: s.position,
      name: s.name || null,
      code: s.code || null,
      area: s.area != null ? s.area : null
    }))

    const res = await batchCreateAssets(items)
    if (res.code === 200) {
      const result = res.data
      ElMessage.success(`导入成功：创建 ${result.successCount} 个资产` +
        (result.failCount > 0 ? `，${result.failCount} 个失败` : ''))

      // 如果选择了同时设为底图
      if (data.setAsBackground && data.svgContent) {
        const blob = new Blob([data.svgContent], { type: 'image/svg+xml' })
        const url = URL.createObjectURL(blob)
        await assetVisualRef.value?.applyBackgroundImage(url)
        URL.revokeObjectURL(url)
      }

      // 刷新画布
      await handleFormSuccess()
    } else {
      ElMessage.error(res.message || '批量创建失败')
    }
  } catch (error) {
    console.error('SVG导入创建资产失败', error)
    ElMessage.error('导入失败: ' + (error.message || '未知错误'))
  }
}

// 监听楼层变化
watch(selectedFloorId, () => {
  loadAssets()
})

// 监听建筑物变化
watch(() => props.buildingId, () => {
  selectedFloorId.value = null
  assets.value = []
})

// 暴露方法
defineExpose({
  refresh
})
</script>

<style scoped lang="scss">
.asset-manage-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;

  .panel-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: #fff;
    border-bottom: 1px solid #e4e7ed;
    gap: 16px;

    .toolbar-left,
    .toolbar-right {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-shrink: 0;
    }

    .toolbar-center {
      flex: 1;
      display: flex;
      justify-content: center;
      overflow: hidden;
    }

    .statistics-items {
      display: flex;
      align-items: center;
      gap: 16px;

      .stat-item {
        display: flex;
        flex-direction: column;
        align-items: center;
        min-width: 50px;

        .stat-value {
          font-size: 18px;
          font-weight: 600;
          line-height: 1.2;
        }

        .stat-label {
          font-size: 12px;
          color: #909399;
          margin-top: 2px;
        }
      }
    }

    .type-dot {
      display: inline-block;
      width: 10px;
      height: 10px;
      border-radius: 2px;
      margin-right: 6px;
    }
  }

  .panel-content {
    flex: 1;
    overflow: hidden;
    position: relative;

    .empty-placeholder,
    .loading-placeholder {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;
      color: #909399;

      p {
        margin-top: 12px;
        font-size: 14px;
      }
    }
  }
}
</style>
