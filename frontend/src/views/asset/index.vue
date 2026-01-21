<template>
  <div class="asset-manage-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <h3 class="page-title">资产管理</h3>
        <span class="page-subtitle">建筑物 · 楼层 · 多类型资产统一管理</span>
      </div>
      <div class="header-right">
        <el-button type="primary" icon="Plus" @click="handleAddBuilding" v-hasPermi="['asset:building:create']">
          新增建筑物
        </el-button>
        <el-button icon="Refresh" @click="refreshAll">刷新</el-button>
      </div>
    </div>

    <!-- 三栏布局 -->
    <div class="asset-content">
      <!-- 左侧：建筑物树形导航 -->
      <div class="building-panel">
        <BuildingPanel
          ref="buildingPanelRef"
          @building-select="handleBuildingSelect"
          @building-edit="handleBuildingEdit"
          @building-delete="handleBuildingDelete"
        />
      </div>

      <!-- 中间：楼层面板 -->
      <div class="floor-panel" v-show="selectedBuildingId">
        <FloorPanel
          ref="floorPanelRef"
          :building-id="selectedBuildingId"
          @floor-select="handleFloorSelect"
          @floor-add="handleFloorAdd"
          @floor-edit="handleFloorEdit"
          @floor-delete="handleFloorDelete"
        />
      </div>

      <!-- 右侧：统一资产可视化面板 -->
      <div class="asset-visual-panel-wrapper" v-show="selectedFloorId">
        <AssetVisualPanel
          ref="assetVisualPanelRef"
          :building-id="selectedBuildingId"
          :floor-id="selectedFloorId"
          @shop-add="handleShopAdd"
          @shop-edit="handleShopEdit"
          @shop-delete="handleShopDelete"
        />
      </div>
    </div>

    <!-- 建筑物表单对话框 -->
    <BuildingForm
      ref="buildingFormRef"
      @success="handleBuildingFormSuccess"
    />

    <!-- 楼层表单对话框 -->
    <FloorForm
      ref="floorFormRef"
      @success="handleFloorFormSuccess"
    />

    <!-- 铺位表单对话框 -->
    <ShopForm
      ref="shopFormRef"
      @success="handleShopFormSuccess"
    />
  </div>
</template>

<script setup name="AssetManage">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

// 组件导入
import BuildingPanel from './components/BuildingPanel.vue'
import FloorPanel from './components/FloorPanel.vue'
import AssetVisualPanel from './components/AssetVisualPanel.vue'
import BuildingForm from './components/BuildingForm.vue'
import FloorForm from './components/FloorForm.vue'
import ShopForm from './components/ShopForm.vue'

// 引用
const buildingPanelRef = ref(null)
const floorPanelRef = ref(null)
const assetVisualPanelRef = ref(null)
const buildingFormRef = ref(null)
const floorFormRef = ref(null)
const shopFormRef = ref(null)

// 状态
const selectedBuildingId = ref(null)
const selectedFloorId = ref(null)

// 处理建筑物选择
function handleBuildingSelect(building) {
  selectedBuildingId.value = building.id
  selectedFloorId.value = null // 清空楼层选择
}

// 处理楼层选择
function handleFloorSelect(floor) {
  selectedFloorId.value = floor.id
}

// 新增建筑物
function handleAddBuilding() {
  buildingFormRef.value?.open(null)
}

// 编辑建筑物
function handleBuildingEdit(building) {
  buildingFormRef.value?.open(building.id)
}

// 删除建筑物
function handleBuildingDelete(building) {
  ElMessageBox.confirm(
    `确认删除建筑物"${building.buildingName}"？删除后将同时删除关联的所有楼层和铺位。`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    buildingPanelRef.value?.deleteBuilding(building.id)
  }).catch(() => {})
}

// 新增楼层
function handleFloorAdd() {
  if (!selectedBuildingId.value) {
    ElMessage.warning('请先选择建筑物')
    return
  }
  floorFormRef.value?.open(null, selectedBuildingId.value)
}

// 编辑楼层
function handleFloorEdit(floor) {
  floorFormRef.value?.open(floor.id, selectedBuildingId.value)
}

// 删除楼层
function handleFloorDelete(floor) {
  ElMessageBox.confirm(
    `确认删除楼层"${floor.floorName}"？删除后将同时删除关联的所有铺位。`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    floorPanelRef.value?.deleteFloor(floor.id)
  }).catch(() => {})
}

// 新增铺位
function handleShopAdd() {
  if (!selectedFloorId.value) {
    ElMessage.warning('请先选择楼层')
    return
  }
  shopFormRef.value?.open(null, selectedBuildingId.value, selectedFloorId.value)
}

// 编辑铺位
function handleShopEdit(shop) {
  shopFormRef.value?.open(shop.id, selectedBuildingId.value, selectedFloorId.value)
}

// 删除铺位
function handleShopDelete(shop) {
  ElMessageBox.confirm(
    `确认删除铺位"${shop.shopName}"？`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    shopPanelRef.value?.deleteShop(shop.id)
  }).catch(() => {})
}

// 建筑物表单成功回调
function handleBuildingFormSuccess() {
  buildingPanelRef.value?.refresh()
}

// 楼层表单成功回调
function handleFloorFormSuccess() {
  floorPanelRef.value?.refresh()
}

// 铺位表单成功回调
function handleShopFormSuccess() {
  assetVisualPanelRef.value?.refresh()
}

// 刷新全部
function refreshAll() {
  buildingPanelRef.value?.refresh()
  selectedBuildingId.value = null
  selectedFloorId.value = null
}
</script>

<style scoped lang="scss">
.asset-manage-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #f5f7fa;

  .page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px 20px;
    background: #fff;
    border-bottom: 1px solid #e4e7ed;

    .header-left {
      .page-title {
        margin: 0;
        font-size: 18px;
        font-weight: 600;
        color: #303133;
      }

      .page-subtitle {
        margin-left: 12px;
        font-size: 14px;
        color: #909399;
      }
    }
  }

  .asset-content {
    display: flex;
    flex: 1;
    overflow: hidden;
    padding: 16px;
    gap: 16px;

    .building-panel {
      width: 280px;
      background: #fff;
      border-radius: 4px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
      overflow: hidden;
    }

    .floor-panel {
      flex: 1;
      min-width: 300px;
      max-width: 500px;
      background: #fff;
      border-radius: 4px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
      overflow: hidden;
    }

    .asset-visual-panel-wrapper {
      flex: 2;
      background: #fff;
      border-radius: 4px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
      overflow: hidden;
    }
  }
}
</style>
