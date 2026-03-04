<template>
  <div class="asset-manage-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <h3 class="page-title">{{ t('asset.manage.title') }}</h3>
        <span class="page-subtitle">{{ t('asset.manage.subtitle') }}</span>
        <OrgSelector v-model="selectedOrgId" @change="handleOrgChange" class="org-selector" />
      </div>
      <div class="header-right">
        <el-button type="primary" icon="Plus" @click="handleAddBuilding" v-hasPermi="['asset:building:create']">
          {{ t('asset.building.addTitle') }}
        </el-button>
      </div>
    </div>

    <!-- 两栏布局 -->
    <div class="asset-content">
      <!-- 左侧：建筑物树形导航 -->
      <div class="building-panel">
        <BuildingPanel
          ref="buildingPanelRef"
          :org-id="selectedOrgId"
          @building-select="handleBuildingSelect"
          @building-edit="handleBuildingEdit"
          @building-delete="handleBuildingDelete"
        />
      </div>

      <!-- 右侧：资产管理面板（包含楼层选择和资产可视化/列表） -->
      <div class="asset-manage-panel-wrapper" v-show="selectedBuildingId">
        <AssetManagePanel
          ref="assetManagePanelRef"
          :building-id="selectedBuildingId"
          @floor-add="handleFloorAdd"
          @floor-edit="handleFloorEdit"
          @floor-delete="handleFloorDelete"
        />
      </div>

      <!-- 未选择建筑物时的提示 -->
      <div class="empty-panel" v-show="!selectedBuildingId">
        <el-empty :description="t('asset.manage.selectBuildingFirst')" />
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
  </div>
</template>

<script setup name="AssetManage">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
import { deleteFloor as apiDeleteFloor } from '@/api/asset/floor'
import { useUserStore } from '@/stores/user'

// 组件导入
import BuildingPanel from './components/BuildingPanel.vue'
import AssetManagePanel from './components/AssetManagePanel.vue'
import BuildingForm from './components/BuildingForm.vue'
import FloorForm from './components/FloorForm.vue'
import OrgSelector from '@/components/OrgSelector/index.vue'

const userStore = useUserStore()

// 引用
const buildingPanelRef = ref(null)
const assetManagePanelRef = ref(null)
const buildingFormRef = ref(null)
const floorFormRef = ref(null)

// 状态 — 门店用户直接初始化orgId，避免先加载全量再过滤的竞态
const selectedOrgId = ref(
  String(userStore.orgLevel) === '2' ? userStore.orgId : null
)
const selectedBuildingId = ref(null)

// 组织切换
function handleOrgChange() {
  selectedBuildingId.value = null
}

// 处理建筑物选择
function handleBuildingSelect(building) {
  selectedBuildingId.value = building.id
}

// 新增建筑物
function handleAddBuilding() {
  buildingFormRef.value?.open(null)
}

// 编辑建筑物
function handleBuildingEdit(building) {
  buildingFormRef.value?.open(building?.id || null)
}

// 删除建筑物
function handleBuildingDelete(building) {
  ElMessageBox.confirm(
    t('asset.manage.deleteBuildingConfirm', { name: building.buildingName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(() => {
    buildingPanelRef.value?.deleteBuilding(building.id)
  }).catch(() => {})
}

// 新增楼层
function handleFloorAdd() {
  if (!selectedBuildingId.value) {
    ElMessage.warning(t('asset.manage.selectBuildingFirst'))
    return
  }
  floorFormRef.value?.open(null, selectedBuildingId.value)
}

// 编辑楼层
function handleFloorEdit(floor) {
  floorFormRef.value?.open(floor.id, selectedBuildingId.value)
}

// 删除楼层
async function handleFloorDelete(floor) {
  console.log('[index] handleFloorDelete called, floor:', floor?.id, floor?.floorName)

  // 如果在全屏模式，先退出全屏（否则 ElMessageBox 会被遮挡）
  const wasFullscreen = !!document.fullscreenElement
  let fullscreenElement = null
  if (wasFullscreen) {
    fullscreenElement = document.fullscreenElement
    await document.exitFullscreen().catch(err => {
      console.warn('退出全屏失败:', err)
    })
    await new Promise(resolve => setTimeout(resolve, 100))
  }

  ElMessageBox.confirm(
    t('asset.manage.deleteFloorConfirm', { name: floor?.floorName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      console.log('[index] 正在调用删除API, floor.id:', floor?.id)
      const res = await apiDeleteFloor(floor.id)
      if (res.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        assetManagePanelRef.value?.refresh()
      } else {
        throw new Error(res.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('deleteFloor failed', error)
      ElMessage.error(error.message || t('common.deleteFailed'))
    } finally {
      if (wasFullscreen && fullscreenElement) {
        await fullscreenElement.requestFullscreen().catch(() => {})
      }
    }
  }).catch(async () => {
    if (wasFullscreen && fullscreenElement) {
      await fullscreenElement.requestFullscreen().catch(() => {})
    }
  })
}

// 建筑物表单成功回调
function handleBuildingFormSuccess() {
  buildingPanelRef.value?.refresh()
}

// 楼层表单成功回调
function handleFloorFormSuccess() {
  assetManagePanelRef.value?.refresh()
}

// 刷新全部
function refreshAll() {
  buildingPanelRef.value?.refresh()
  selectedBuildingId.value = null
}
</script>

<style scoped lang="scss">
.asset-manage-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--bg-section);

  .page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px 20px;
    background: var(--bg-card);
    border-bottom: 1px solid var(--border-base);

    .header-left {
      display: flex;
      align-items: center;

      .page-title {
        margin: 0;
        font-size: 18px;
        font-weight: 600;
        color: var(--text-primary);
      }

      .page-subtitle {
        margin-left: 12px;
        font-size: 14px;
        color: var(--text-secondary);
      }

      .org-selector {
        margin-left: 16px;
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
      flex-shrink: 0;
      background: var(--bg-card);
      border-radius: 4px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
      overflow: hidden;
    }

    .asset-manage-panel-wrapper {
      flex: 1;
      min-width: 0;
      background: var(--bg-card);
      border-radius: 4px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
      overflow: hidden;
    }

    .empty-panel {
      flex: 1;
      display: flex;
      align-items: center;
      justify-content: center;
      background: var(--bg-card);
      border-radius: 4px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
    }
  }
}
</style>
