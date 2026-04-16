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
        <el-dropdown
          trigger="click"
          @command="handleAddAsset"
          v-if="selectedBuildingId"
          :disabled="!selectedFloorId"
        >
          <el-button type="success" icon="Plus">
            {{ t('asset.manage.addAsset') }} <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item
                v-for="type in assetTypeOptions"
                :key="type.value"
                :command="type.value"
                :disabled="!selectedFloorId"
                :title="!selectedFloorId ? t('asset.manage.selectFloorFirst') : ''"
              >
                <span class="type-dot" :style="{ background: type.color }"></span>
                {{ type.label }}
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button type="primary" icon="Plus" @click="handleAddBuilding" v-hasPermi="['asset:building:create']">
          {{ t('asset.building.addTitle') }}
        </el-button>
      </div>
    </div>

    <!-- 单栏布局 -->
    <div class="asset-content">
      <AssetManagePanel
        ref="assetManagePanelRef"
        :building-id="selectedBuildingId"
        :buildings="buildings"
        @building-change="handleBuildingChange"
        @building-edit="handleBuildingEdit"
        @building-delete="handleBuildingDelete"
        @floor-add="handleFloorAdd"
        @floor-edit="handleFloorEdit"
        @floor-delete="handleFloorDelete"
        @floor-change="handleFloorChange"
      />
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
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()
import { deleteFloor as apiDeleteFloor } from '@/api/asset/floor'
import { getBuildingList, deleteBuilding as apiDeleteBuilding } from '@/api/asset/building'
import { useUserStore } from '@/stores/user'
import { ASSET_TYPES } from '@/config/assetTypes'

// 组件导入
import AssetManagePanel from './components/AssetManagePanel.vue'
import BuildingForm from './components/BuildingForm.vue'
import FloorForm from './components/FloorForm.vue'
import OrgSelector from '@/components/OrgSelector/index.vue'

const userStore = useUserStore()

// 引用
const assetManagePanelRef = ref(null)
const buildingFormRef = ref(null)
const floorFormRef = ref(null)

// 状态
const selectedOrgId = ref(
  String(userStore.orgLevel) === '2' ? userStore.orgId : null
)
const selectedBuildingId = ref(null)
const selectedFloorId = ref(null)
const buildings = ref([])

// 资产类型选项
const assetTypeOptions = computed(() => {
  return Object.values(ASSET_TYPES).map(item => ({
    value: item.type,
    label: t(item.label),
    color: item.color
  }))
})

// 加载建筑物列表
async function loadBuildings() {
  try {
    const params = {}
    if (selectedOrgId.value != null) {
      params.orgId = selectedOrgId.value
    }
    const res = await getBuildingList(params)
    buildings.value = res.data || []
    // 自动选择第一个建筑物
    if (buildings.value.length > 0 && !selectedBuildingId.value) {
      selectedBuildingId.value = buildings.value[0].id
    }
  } catch (e) {
    buildings.value = []
  }
}

// 组织切换
function handleOrgChange() {
  selectedBuildingId.value = null
  loadBuildings()
}

// 建筑物切换（从AssetManagePanel发出）
function handleBuildingChange(buildingId) {
  selectedBuildingId.value = buildingId
}

// 楼层切换（从AssetManagePanel发出）
function handleFloorChange(floorId) {
  selectedFloorId.value = floorId
}

// 新增建筑物
function handleAddBuilding() {
  buildingFormRef.value?.open(null)
}

// 新增资产（从页面头部按钮调用，委托给面板组件）
function handleAddAsset(type) {
  assetManagePanelRef.value?.handleAddAsset(type)
}

// 编辑建筑物
function handleBuildingEdit(building) {
  buildingFormRef.value?.open(building?.id || null)
}

// 删除建筑物
function handleBuildingDelete(building) {
  ElMessageBox.confirm(
    t('asset.manage.deleteBuildingConfirm', { name: building?.buildingName || '' }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      await apiDeleteBuilding(building.id)
      ElMessage.success(t('common.deleteSuccess'))
      if (selectedBuildingId.value === building.id) {
        selectedBuildingId.value = null
      }
      loadBuildings()
    } catch (error) {
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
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
      const res = await apiDeleteFloor(floor.id)
      if (res.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        assetManagePanelRef.value?.refresh()
      } else {
        throw new Error(res.message || t('common.deleteFailed'))
      }
    } catch (error) {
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
  loadBuildings()
}

// 楼层表单成功回调
function handleFloorFormSuccess() {
  assetManagePanelRef.value?.refresh()
}

// 初始化加载
loadBuildings()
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
    flex: 1;
    overflow: hidden;
    padding: 16px;

    :deep(> *) {
      height: 100%;
      background: var(--bg-card);
      border-radius: 4px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
    }
  }
}
</style>
