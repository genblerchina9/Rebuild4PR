<template>
  <div
    class="legend-panel"
    :class="{ expanded: !collapsed }"
    @mouseenter="collapsed = false"
    @mouseleave="collapsed = true"
  >
    <!-- 折叠态：图标栏 -->
    <div v-show="collapsed" class="collapsed-bar">
      <div class="dots-list">
        <el-tooltip
          v-for="item in legendItems"
          :key="item.key"
          :content="`${t(item.label)}: ${item.count || 0}`"
          placement="right"
        >
          <span class="color-dot" :style="{ background: item.color }"></span>
        </el-tooltip>
      </div>
      <div class="collapsed-total">{{ totalCount }}</div>
    </div>

    <!-- 展开态：完整面板 -->
    <div v-show="!collapsed" class="expanded-panel">
      <div class="panel-header">
        <h3>{{ currentLayerConfig?.label ? t(currentLayerConfig.label) : t('merchant.workbench.legendTitle') }}</h3>
        <p class="desc">{{ currentLayerConfig?.description ? t(currentLayerConfig.description) : '' }}</p>
      </div>

      <div class="legend-list">
        <div
          v-for="item in legendItems"
          :key="item.key"
          class="legend-item"
        >
          <span class="color-dot" :style="{ background: item.color }"></span>
          <span class="label">{{ t(item.label) }}</span>
          <span class="count">{{ item.count || 0 }}</span>
        </div>
      </div>

      <div class="panel-footer">
        <div class="total-info">
          <span>{{ t('merchant.workbench.legendTotal') }}</span>
          <span class="total-count">{{ totalCount }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { storeToRefs } from 'pinia'
import { useMerchantWorkbenchStore } from '@/stores/merchantWorkbench'
import { getLayerConfig, getLegendItems } from '@/config/merchantWorkbench'

const { t } = useI18n()
const workbenchStore = useMerchantWorkbenchStore()
const { currentLayerType, statistics } = storeToRefs(workbenchStore)

// 折叠状态（默认折叠）
const collapsed = ref(true)

// 当前图层配置
const currentLayerConfig = computed(() => {
  return getLayerConfig(currentLayerType.value)
})

// 图例项（含数量）
const legendItems = computed(() => {
  const items = getLegendItems(currentLayerType.value)
  return items.map(item => ({
    ...item,
    count: statistics.value[item.color] || 0
  }))
})

// 总数量
const totalCount = computed(() => {
  if (!statistics.value || typeof statistics.value !== 'object') {
    return 0
  }
  return Object.values(statistics.value).reduce((sum, count) => sum + count, 0)
})
</script>

<style scoped lang="scss">
.legend-panel {
  width: 48px;
  background: var(--bg-card);
  display: flex;
  flex-direction: column;
  transition: width 0.2s ease, box-shadow 0.2s ease;
  overflow: hidden;
  border-right: 1px solid var(--border-base);

  &.expanded {
    width: 220px;
    box-shadow: 4px 0 16px rgba(0, 0, 0, 0.08);
  }

  // === 折叠态 ===
  .collapsed-bar {
    width: 48px;
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 16px 0;

    .dots-list {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
      flex: 1;

      .color-dot {
        width: 14px;
        height: 14px;
        border-radius: 3px;
        flex-shrink: 0;
        cursor: default;
      }
    }

    .collapsed-total {
      margin-top: 12px;
      font-size: 13px;
      font-weight: 600;
      color: var(--primary);
    }
  }

  // === 展开态 ===
  .expanded-panel {
    width: 220px;
    height: 100%;
    display: flex;
    flex-direction: column;

    .panel-header {
      padding: 16px;
      border-bottom: 1px solid var(--border-base);

      h3 {
        margin: 0 0 6px 0;
        font-size: 15px;
        font-weight: 600;
        color: var(--text-primary);
      }

      .desc {
        margin: 0;
        font-size: 12px;
        color: var(--text-secondary);
        line-height: 1.5;
      }
    }

    .legend-list {
      flex: 1;
      padding: 12px 16px;
      overflow-y: auto;

      .legend-item {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 7px 0;
        font-size: 13px;

        .color-dot {
          width: 14px;
          height: 14px;
          border-radius: 3px;
          flex-shrink: 0;
        }

        .label {
          flex: 1;
          color: var(--text-regular);
        }

        .count {
          font-weight: 600;
          color: var(--text-primary);
        }
      }
    }

    .panel-footer {
      padding: 12px 16px;
      border-top: 1px solid var(--border-base);

      .total-info {
        display: flex;
        justify-content: space-between;
        font-size: 13px;
        font-weight: 600;
        color: var(--text-primary);

        .total-count {
          color: var(--primary);
        }
      }
    }
  }
}
</style>
