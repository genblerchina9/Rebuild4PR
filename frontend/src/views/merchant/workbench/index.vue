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
            @asset-select="handleAssetSelect"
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
            :loading="detailLoading"
            @close="handleClosePanel"
            @action="handleLifecycleAction"
          />
        </div>
      </Transition>
    </div>

    <!-- 快速创建意向弹窗 -->
    <QuickIntentionDialog
      v-model="intentionDialogVisible"
      :asset-id="selectedAssetId"
      @success="handleIntentionSuccess"
    />
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import { storeToRefs } from 'pinia'
import { useMerchantWorkbenchStore } from '@/stores/merchantWorkbench'
import { ElMessage } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import LayerToolbar from './components/LayerToolbar.vue'
import LegendPanel from './components/LegendPanel.vue'
import MerchantPanel from './components/MerchantPanel.vue'
import StatisticsCharts from './components/StatisticsCharts.vue'
import AssetVisual from '@/views/asset/components/AssetVisual.vue'
import QuickIntentionDialog from './components/QuickIntentionDialog.vue'

const workbenchStore = useMerchantWorkbenchStore()

const {
  enhancedAssets,
  selectedAssetId,
  assetDetail,
  lifecycleData,
  loading,
  detailLoading,
  chartStatistics,
  chartLoading,
  chartsCollapsed,
  fullscreen,
  hasSelectedAsset
} = storeToRefs(workbenchStore)

const intentionDialogVisible = ref(false)

const handleAssetSelect = (asset) => {
  const assetId = typeof asset === 'object' ? asset.id : asset
  workbenchStore.selectAsset(parseInt(assetId))
}

const handleClosePanel = () => {
  workbenchStore.clearSelection()
}

const handleLifecycleAction = (action) => {
  if (action.label === '创建意向') {
    intentionDialogVisible.value = true
  }
}

const handleIntentionSuccess = () => {
  ElMessage.success('创建意向成功')
  workbenchStore.refresh()
}

const handleToggleCharts = () => {
  workbenchStore.toggleChartsCollapsed()
}

const handleRefreshStatistics = () => {
  workbenchStore.loadStatistics()
}

// Esc 键关闭右侧面板
const handleKeydown = (e) => {
  if (e.key === 'Escape' && hasSelectedAsset.value) {
    workbenchStore.clearSelection()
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
