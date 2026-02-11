<template>
  <div class="merchant-workbench" :class="{ fullscreen }">
    <!-- 工具栏 -->
    <LayerToolbar />

    <!-- 主内容区 -->
    <div class="workbench-main">
      <!-- 左侧图例面板（悬浮 overlay） -->
      <LegendPanel class="legend-overlay" />

      <!-- 画布区（占满） -->
      <div class="canvas-area" v-loading="loading">
        <div class="canvas-container">
          <AssetVisual
            v-if="enhancedAssets.length > 0"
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
            description="暂无资产数据，请选择楼层"
            :image-size="200"
          />
        </div>

        <!-- 统计图表区（悬浮在画布底部） -->
        <div class="statistics-area" :class="{ 'is-collapsed': chartsCollapsed }">
          <div class="statistics-toggle" @click="handleToggleCharts">
            <el-icon :class="{ 'is-collapsed': chartsCollapsed }">
              <ArrowDown />
            </el-icon>
            <span>{{ chartsCollapsed ? '展开统计图表' : '收起统计图表' }}</span>
          </div>
          <el-collapse-transition>
            <StatisticsCharts
              v-show="!chartsCollapsed"
              :statistics="chartStatistics"
              :loading="chartLoading"
              @refresh="handleRefreshStatistics"
            />
          </el-collapse-transition>
        </div>
      </div>

      <!-- 右侧招商信息面板（overlay 滑入） -->
      <Transition name="slide-right">
        <div v-if="hasSelectedAsset" class="info-panel-overlay">
          <MerchantPanel
            :asset-detail="assetDetail"
            :lifecycle-data="lifecycleData"
            :negotiation-records="negotiationRecords"
            :pending-approvals="pendingApprovals"
            :loading="detailLoading"
            @close="handleClosePanel"
            @action="handleAction"
          />
        </div>
      </Transition>
    </div>

    <!-- 右键菜单 -->
    <ContextMenu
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
    <PolicySelectDialog
      v-model="policyDialogVisible"
      :asset-id="selectedAssetId"
      @success="handleOperationSuccess"
    />
    <NegotiationFormDialog
      v-model="negotiationDialogVisible"
      :asset-detail="assetDetail"
      @success="handleOperationSuccess"
    />
    <IntentionFormDialog
      v-model="intentionDialogVisible"
      :asset-detail="assetDetail"
      @success="handleOperationSuccess"
    />

    <!-- 签约弹窗 -->
    <ContractFormDialog
      v-model="contractDialogVisible"
      :asset-detail="assetDetail"
      @success="handleOperationSuccess"
    />

    <!-- 审批业务弹窗 -->
    <IntentionConvertDialog
      v-model="convertDialogVisible"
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
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { useMerchantWorkbenchStore } from '@/stores/merchantWorkbench'
import { cancelIntention } from '@/api/merchant/intention'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'

// 布局组件
import LayerToolbar from './components/LayerToolbar.vue'
import LegendPanel from './components/LegendPanel.vue'
import MerchantPanel from './components/MerchantPanel.vue'
import StatisticsCharts from './components/StatisticsCharts.vue'
import AssetVisual from '@/views/asset/components/AssetVisual.vue'
import ContextMenu from './components/ContextMenu.vue'

// 弹窗组件
import PolicyDetail from '@/views/merchant/policy/components/PolicyDetail.vue'
import PolicyForm from '@/views/merchant/policy/components/PolicyForm.vue'
import PolicySelectDialog from './components/dialogs/PolicySelectDialog.vue'
import NegotiationFormDialog from './components/dialogs/NegotiationFormDialog.vue'
import IntentionFormDialog from './components/dialogs/IntentionFormDialog.vue'
import IntentionConvertDialog from './components/dialogs/IntentionConvertDialog.vue'
import ContractFormDialog from './components/dialogs/ContractFormDialog.vue'
import MerchantEntryDialog from './components/dialogs/MerchantEntryDialog.vue'
import MerchantExitDialog from './components/dialogs/MerchantExitDialog.vue'
import NegotiationDetailDialog from './components/dialogs/NegotiationDetailDialog.vue'

const router = useRouter()
const workbenchStore = useMerchantWorkbenchStore()

const {
  enhancedAssets,
  selectedAssetId,
  assetDetail,
  lifecycleData,
  negotiationRecords,
  pendingApprovals,
  loading,
  detailLoading,
  chartStatistics,
  chartLoading,
  chartsCollapsed,
  fullscreen,
  hasSelectedAsset
} = storeToRefs(workbenchStore)

// ==================== 右键菜单状态 ====================
const contextMenuVisible = ref(false)
const contextMenuPosition = ref({ x: 0, y: 0 })

// ==================== 弹窗可见性 ====================
const policyDetailVisible = ref(false)
const policyFormVisible = ref(false)
const policyDialogVisible = ref(false)
const negotiationDialogVisible = ref(false)
const intentionDialogVisible = ref(false)
const convertDialogVisible = ref(false)
const contractDialogVisible = ref(false)
const entryDialogVisible = ref(false)
const exitDialogVisible = ref(false)
const negotiationDetailVisible = ref(false)
const currentNegotiationId = ref(null)

// ==================== 事件处理 ====================

const handleAssetSelect = (asset) => {
  const assetId = typeof asset === 'object' ? asset.id : asset
  workbenchStore.selectAsset(parseInt(assetId))
}

const handleCanvasContextMenu = (e) => {
  // 仅当有选中资产时显示右键菜单
  if (!hasSelectedAsset.value) return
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
    case 'SET_POLICY':
      policyDialogVisible.value = true
      break
    case 'EDIT_POLICY':
      policyFormVisible.value = true
      break
    case 'ADD_NEGOTIATION':
      negotiationDialogVisible.value = true
      break
    case 'VIEW_NEGOTIATION':
      currentNegotiationId.value = actionObj.data?.id || null
      negotiationDetailVisible.value = true
      break
    case 'CREATE_INTENTION':
      intentionDialogVisible.value = true
      break
    case 'CONVERT_CONTRACT':
      convertDialogVisible.value = true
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
      if (assetDetail.value?.intentionId) {
        router.push({ path: '/merchant/intention', query: { id: assetDetail.value.intentionId } })
      }
      break
    case 'VIEW_NEGOTIATION_LIST':
      router.push({ path: '/merchant/negotiation', query: { assetId: selectedAssetId.value } })
      break
    case 'CANCEL_INTENTION':
      handleCancelIntention()
      break
    case 'MERCHANT_ENTER':
      entryDialogVisible.value = true
      break
    case 'MERCHANT_EXIT':
      exitDialogVisible.value = true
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
    await ElMessageBox.confirm('确定要取消该意向吗？此操作不可恢复。', '取消意向', {
      type: 'warning',
      confirmButtonText: '确定取消',
      cancelButtonText: '返回'
    })

    await cancelIntention(assetDetail.value.intentionId)
    ElMessage.success('意向已取消')
    handleOperationSuccess()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('取消意向失败')
    }
  }
}

/**
 * 操作成功后统一刷新
 */
const handleOperationSuccess = () => {
  workbenchStore.refresh()
}

const handleToggleCharts = () => {
  workbenchStore.toggleChartsCollapsed()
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
  background: #f0f2f5;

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

    // 左侧图例面板（悬浮 overlay）
    .legend-overlay {
      position: absolute;
      left: 0;
      top: 0;
      bottom: 0;
      z-index: 20;
    }

    // 画布区（占满整个区域）
    .canvas-area {
      width: 100%;
      height: 100%;
      background: #fff;
      position: relative;
      display: flex;
      flex-direction: column;
      padding-left: 48px; // 给折叠图标栏让位

      .canvas-container {
        flex: 1;
        width: 100%;
        min-height: 0;
      }

      // 统计区域悬浮在画布底部
      .statistics-area {
        position: absolute;
        bottom: 0;
        left: 48px;
        right: 0;
        background: #fff;
        box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
        z-index: 10;
        max-height: 50%;
        overflow: hidden;

        &.is-collapsed {
          left: auto;
          right: 16px;
          bottom: 16px;
          width: auto;
          border-radius: 6px;
          box-shadow: 0 2px 12px rgba(0, 0, 0, 0.15);

          .statistics-toggle {
            border-bottom: none;
            border-radius: 6px;
          }
        }

        .statistics-toggle {
          padding: 8px 16px;
          display: flex;
          align-items: center;
          gap: 8px;
          cursor: pointer;
          color: #606266;
          font-size: 13px;
          user-select: none;
          border-bottom: 1px solid #e4e7ed;
          background: #fafafa;
          transition: background 0.2s;

          &:hover {
            background: #f0f2f5;
          }

          .el-icon {
            transition: transform 0.3s;

            &.is-collapsed {
              transform: rotate(180deg);
            }
          }
        }
      }
    }

    // 右侧招商信息面板（overlay 滑入）
    .info-panel-overlay {
      position: absolute;
      right: 0;
      top: 0;
      bottom: 0;
      width: 360px;
      z-index: 20;
      background: #fff;
      box-shadow: -4px 0 16px rgba(0, 0, 0, 0.08);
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
