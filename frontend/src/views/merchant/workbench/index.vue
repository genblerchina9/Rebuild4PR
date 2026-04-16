<template>
  <div class="merchant-workbench" :class="{ fullscreen }">
    <!-- 工具栏 -->
    <LayerToolbar />

    <!-- 主内容区 -->
    <div class="workbench-main">
      <!-- 数据分析页签：全屏展示统计图表 -->
      <div v-if="isAnalyticsPhase" class="analytics-area" v-loading="chartLoading">
        <StatisticsCharts
          :statistics="chartStatistics"
          :loading="chartLoading"
          @refresh="handleRefreshStatistics"
        />
      </div>

      <!-- 招商执行页签 -->
      <template v-else>
        <!-- 左侧图例面板（悬浮 overlay，仅画布模式） -->
        <LegendPanel v-if="isCanvasMode" class="legend-overlay" />

        <!-- 内容区 -->
        <div class="canvas-area" v-loading="loading">
          <!-- 列表模式 -->
          <div v-if="isListMode" class="list-container">
            <AssetListView
              :assets="enhancedAssets"
              :selected-asset-id="selectedAssetId"
              @select="handleAssetSelect"
              @contextmenu="handleListContextMenu"
            />
          </div>

          <!-- 画布模式 -->
          <div v-else class="canvas-container">
            <AssetVisual
              v-if="enhancedAssets.length > 0"
              :floor-id="currentFloorId"
              :assets="enhancedAssets"
              :read-only="true"
              :show-legend="false"
              :show-type-filter="false"
              :selected-asset-id="selectedAssetId"
              @asset-select="handleAssetSelect"
              @contextmenu.prevent="handleCanvasContextMenu"
            />
            <el-empty
              v-else
              :description="t('merchant.workbench.noAssetData')"
              :image-size="200"
            />
          </div>
        </div>

        <!-- 右侧面板：点击铺位后显示资产详情面板 -->
        <Transition name="slide-right">
          <div v-if="isProgressPhase && hasSelectedAsset" class="info-panel-overlay">
            <MerchantPanel
              :asset-detail="assetDetail"
              :lifecycle-data="lifecycleData"
              :intention-records="intentionRecords"
              :negotiation-records="negotiationRecords"
              :contract-records="contractRecords"
              :placement-records="placementRecords"
              :pending-approvals="pendingApprovals"
              :loading="detailLoading"
              @close="handleClosePanel"
              @action="handleAction"
            />
          </div>
        </Transition>
      </template>
    </div>

    <!-- 右键菜单（招商执行阶段） -->
    <ContextMenu
      v-if="isProgressPhase"
      :visible="contextMenuVisible"
      :position="contextMenuPosition"
      :asset-detail="assetDetail"
      :pending-approvals="pendingApprovals"
      @action="handleAction"
      @close="contextMenuVisible = false"
    />

    <!-- 政策详情弹窗 -->
    <PolicyDetail
      v-model="policyDetailVisible"
      :policy-id="assetDetail?.policyId"
    />

    <!-- 政策编辑弹窗（修改已有政策） -->
    <PolicyForm
      v-model="policyFormVisible"
      :policy-id="assetDetail?.policyId"
      @success="handleOperationSuccess"
    />

    <!-- 普通业务弹窗 -->
    <NegotiationFormDialog
      v-model="negotiationDialogVisible"
      :asset-detail="assetDetail"
      @success="handleOperationSuccess"
    />
    <IntentionFormDialog
      v-model="intentionDialogVisible"
      :asset-detail="assetDetail"
      :negotiation-data="currentNegotiationData"
      @success="handleIntentionSuccess"
    />

    <!-- 签约弹窗 -->
    <ContractFormDialog
      v-model="contractDialogVisible"
      :asset-detail="assetDetail"
      @success="handleOperationSuccess"
    />

    <MerchantEntryDialog
      v-model="entryDialogVisible"
      :asset-detail="assetDetail"
      @success="handleOperationSuccess"
    />
    <MerchantExitDialog
      v-model="exitDialogVisible"
      :asset-detail="assetDetail"
      @success="handleOperationSuccess"
    />

    <!-- 洽谈记录详情弹窗 -->
    <NegotiationDetailDialog
      v-model="negotiationDetailVisible"
      :negotiation-id="currentNegotiationId"
    />
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { useMerchantWorkbenchStore } from '@/stores/merchantWorkbench'
import { useUserStore } from '@/stores/user'
import { cancelIntention } from '@/api/merchant/intention'
import { ElMessage, ElMessageBox } from 'element-plus'
import { LAYER_TYPES } from '@/config/merchantWorkbench'

// 布局组件
import LayerToolbar from './components/LayerToolbar.vue'
import LegendPanel from './components/LegendPanel.vue'
import MerchantPanel from './components/MerchantPanel.vue'
import StatisticsCharts from './components/StatisticsCharts.vue'
import AssetVisual from '@/views/asset/components/AssetVisual.vue'
import AssetListView from './components/AssetListView.vue'
import ContextMenu from './components/ContextMenu.vue'

// 弹窗组件
import PolicyDetail from '@/views/merchant/policy/components/PolicyDetail.vue'
import PolicyForm from '@/views/merchant/policy/components/PolicyForm.vue'
import NegotiationFormDialog from './components/dialogs/NegotiationFormDialog.vue'
import IntentionFormDialog from '@/views/merchant/intention/components/IntentionFormDialog.vue'
import ContractFormDialog from './components/dialogs/ContractFormDialog.vue'
import MerchantEntryDialog from './components/dialogs/MerchantEntryDialog.vue'
import MerchantExitDialog from './components/dialogs/MerchantExitDialog.vue'
import NegotiationDetailDialog from './components/dialogs/NegotiationDetailDialog.vue'

const { t } = useI18n()
const router = useRouter()
const workbenchStore = useMerchantWorkbenchStore()
const userStore = useUserStore()

const {
  enhancedAssets,
  selectedAssetId,
  assetDetail,
  lifecycleData,
  intentionRecords,
  negotiationRecords,
  contractRecords,
  placementRecords,
  pendingApprovals,
  loading,
  detailLoading,
  chartStatistics,
  chartLoading,
  fullscreen,
  hasSelectedAsset,
  currentFloorId,
  currentLayerType,
  viewMode
} = storeToRefs(workbenchStore)

// ==================== 工作阶段判断 ====================
const isAnalyticsPhase = computed(() => currentLayerType.value === LAYER_TYPES.ANALYTICS)
const isProgressPhase = computed(() => currentLayerType.value === LAYER_TYPES.PROGRESS)
const isListMode = computed(() => viewMode.value === 'list')
const isCanvasMode = computed(() => viewMode.value === 'canvas')

// ==================== 右键菜单状态 ====================
const contextMenuVisible = ref(false)
const contextMenuPosition = ref({ x: 0, y: 0 })

// ==================== 弹窗可见性 ====================
const policyDetailVisible = ref(false)
const policyFormVisible = ref(false)
const negotiationDialogVisible = ref(false)
const intentionDialogVisible = ref(false)
const currentNegotiationData = ref(null)
const contractDialogVisible = ref(false)
const entryDialogVisible = ref(false)
const exitDialogVisible = ref(false)
const negotiationDetailVisible = ref(false)
const currentNegotiationId = ref(null)

// ==================== 事件处理 ====================

const handleAssetSelect = (asset) => {
  const assetId = typeof asset === 'object' ? asset.id : asset
  // 招商执行阶段才选中资产显示详情
  if (isProgressPhase.value) {
    // 注意：不要使用 parseInt，雪花 ID 会丢失精度
    workbenchStore.selectAsset(assetId)
  }
}

const handleCanvasContextMenu = (e) => {
  // 仅招商执行阶段且选中资产时显示右键菜单
  if (!isProgressPhase.value || !hasSelectedAsset.value) return
  contextMenuPosition.value = { x: e.clientX, y: e.clientY }
  contextMenuVisible.value = true
}

const handleListContextMenu = (e) => {
  // 列表模式右键菜单
  if (!isProgressPhase.value || !hasSelectedAsset.value) return
  contextMenuPosition.value = { x: e.clientX, y: e.clientY }
  contextMenuVisible.value = true
}

const handleClosePanel = () => {
  workbenchStore.clearSelection()
}

/**
 * 统一操作路由 — 面板按钮、右键菜单、生命周期按钮统一入口
 */
const handleAction = (actionObj) => {
  const actionType = typeof actionObj === 'string' ? actionObj : actionObj.action
  contextMenuVisible.value = false

  switch (actionType) {
    case 'VIEW_POLICY':
      policyDetailVisible.value = true
      break
    case 'EDIT_POLICY':
      policyFormVisible.value = true
      break
    case 'ADD_NEGOTIATION':
      negotiationDialogVisible.value = true
      break
    case 'SET_BUSINESS_TYPE':
      // 业态选择在 MerchantPanel 中内联处理
      break
    case 'VIEW_NEGOTIATION':
      currentNegotiationId.value = actionObj.data?.id || null
      negotiationDetailVisible.value = true
      break
    case 'CREATE_INTENTION':
      currentNegotiationData.value = null
      intentionDialogVisible.value = true
      break
    case 'CREATE_INTENTION_FROM_NEGOTIATION':
      currentNegotiationData.value = actionObj.data
      intentionDialogVisible.value = true
      break
    case 'SIGN_CONTRACT':
      contractDialogVisible.value = true
      break
    case 'VIEW_CONTRACT':
      if (assetDetail.value?.contractId) {
        router.push({ path: '/contract/rent', query: { id: assetDetail.value.contractId } })
      }
      break
    case 'VIEW_INTENTION_DETAIL':
      router.push({ path: '/merchant/intention', query: { assetId: selectedAssetId.value } })
      break
    case 'VIEW_NEGOTIATION_LIST':
      router.push({ path: '/merchant/negotiation', query: { assetId: selectedAssetId.value } })
      break
    case 'CANCEL_INTENTION':
      handleCancelIntention()
      break
    case 'REFRESH':
      handleOperationSuccess()
      break
    case 'MERCHANT_ENTER':
      entryDialogVisible.value = true
      break
    case 'MERCHANT_EXIT':
      exitDialogVisible.value = true
      break
    case 'VIEW_RENOVATION':
      router.push({ path: '/operation/renovation' })
      break
    case 'VIEW_PLACEMENT':
      router.push({ path: '/merchant/placement', query: { assetId: actionObj?.data?.assetId || selectedAssetId.value, floorId: currentFloorId.value || undefined } })
      break
    case 'VIEW_FORMAL_PLACEMENT':
      router.push({ path: '/merchant/formalPlacement', query: { assetId: selectedAssetId.value } })
      break
    case 'CREATE_FORMAL_PLACEMENT':
      router.push({ path: '/merchant/formalPlacement' })
      break
    case 'VIEW_BUSINESS_PLAN':
      router.push({ path: '/merchant/businessPlan' })
      break
    default:
      console.warn('未知操作类型:', actionType)
  }
}

/**
 * 取消意向（需确认）
 */
const handleCancelIntention = async () => {
  if (!assetDetail.value?.intentionId) return

  try {
    await ElMessageBox.confirm(t('merchant.intention.cancelIntentionConfirm'), t('merchant.intention.cancelIntentionTitle'), {
      type: 'warning',
      confirmButtonText: t('merchant.intention.confirmCancel'),
      cancelButtonText: t('common.back')
    })

    await cancelIntention(assetDetail.value.intentionId)
    ElMessage.success(t('merchant.intention.cancelSuccess'))
    handleOperationSuccess()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(t('merchant.intention.cancelFailed'))
    }
  }
}

/**
 * 操作成功后统一刷新
 */
const handleOperationSuccess = () => {
  workbenchStore.refresh()
}

const handleIntentionSuccess = () => {
  currentNegotiationData.value = null
  workbenchStore.refresh()
}

const handleRefreshStatistics = () => {
  workbenchStore.loadStatistics()
}

// Esc 键关闭右侧面板和右键菜单
const handleKeydown = (e) => {
  if (e.key === 'Escape') {
    if (contextMenuVisible.value) {
      contextMenuVisible.value = false
    } else if (hasSelectedAsset.value) {
      workbenchStore.clearSelection()
    }
  }
}

onMounted(() => {
  document.addEventListener('keydown', handleKeydown)
})

onBeforeUnmount(() => {
  document.removeEventListener('keydown', handleKeydown)
})
</script>

<style scoped lang="scss">
.merchant-workbench {
  height: calc(100vh - 50px);
  display: flex;
  flex-direction: column;
  background: var(--bg-section);

  &.fullscreen {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 9999;
    height: 100vh;
  }

  .workbench-main {
    flex: 1;
    position: relative;
    overflow: hidden;
    min-height: 0;

    // 数据分析全屏展示区
    .analytics-area {
      width: 100%;
      height: 100%;
      background: var(--bg-card);
      overflow-y: auto;
    }

    // 左侧图例面板（悬浮 overlay）
    .legend-overlay {
      position: absolute;
      left: 0;
      top: 0;
      bottom: 0;
      z-index: 20;
    }

    // 内容区
    .canvas-area {
      width: 100%;
      height: 100%;
      background: var(--bg-card);
      position: relative;
      display: flex;
      flex-direction: column;

      .list-container {
        flex: 1;
        width: 100%;
        min-height: 0;
        padding: 12px;
      }

      .canvas-container {
        flex: 1;
        width: 100%;
        min-height: 0;
        padding-left: 48px; // 给折叠图标栏让位
      }
    }

    // 右侧招商信息面板（overlay 滑入）
    .info-panel-overlay {
      position: absolute;
      right: 0;
      top: 0;
      bottom: 0;
      width: 400px;
      z-index: 20;
      background: var(--bg-card);
      box-shadow: -4px 0 16px rgba(0, 0, 0, 0.08);
      display: flex;
      flex-direction: column;

      .panel-header {
        padding: 16px;
        border-bottom: 1px solid var(--border-base);
        display: flex;
        justify-content: space-between;
        align-items: center;
        flex-shrink: 0;

        h3 {
          margin: 0;
          font-size: 16px;
          font-weight: 600;
          color: var(--text-primary);
        }
      }

      .panel-content-wrapper {
        flex: 1;
        overflow: hidden;
        display: flex;
        flex-direction: column;
      }
    }

    // 右侧滑入/滑出动画
    .slide-right-enter-active,
    .slide-right-leave-active {
      transition: transform 0.3s ease;
    }

    .slide-right-enter-from,
    .slide-right-leave-to {
      transform: translateX(100%);
    }
  }
}
</style>
