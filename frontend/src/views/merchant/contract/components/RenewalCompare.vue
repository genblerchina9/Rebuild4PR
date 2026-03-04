<template>
  <el-card shadow="never" class="renewal-compare">
    <!-- 未加载状态：显示加载按钮 -->
    <div v-if="!compareData" class="compare-placeholder">
      <div class="placeholder-left">
        <el-tag type="warning" size="small">{{ t('merchant.contract.typeRenewal') }}</el-tag>
        <span class="placeholder-text">{{ t('merchant.contract.compareHint') }}</span>
      </div>
      <el-button type="primary" size="small" :loading="loading" @click="emit('load')">
        <Icon v-if="!loading" name="BarChart3" :size="14" />
        {{ t('merchant.contract.compareAnalysis') }}
      </el-button>
    </div>

    <!-- 已加载状态：显示对比内容 -->
    <template v-else>
      <!-- 头部：原合同信息 + 折叠按钮 -->
      <div class="compare-header" @click="collapsed = !collapsed">
        <div class="header-left">
          <el-tag type="warning" size="small">{{ t('merchant.contract.typeRenewal') }}</el-tag>
          <span class="label">{{ t('merchant.contract.renewalOriginal') }}:</span>
          <span class="original-no">{{ compareData.original?.contractNo }}</span>
          <span class="separator">|</span>
          <span class="original-info">{{ compareData.original?.merchantName }} / {{ compareData.original?.assetName }}</span>
        </div>
        <el-button link type="primary" size="small">
          <Icon :name="collapsed ? 'ChevronDown' : 'ChevronUp'" :size="14" />
          {{ collapsed ? t('merchant.contract.expandCompare') : t('merchant.contract.collapseCompare') }}
        </el-button>
      </div>

      <!-- 对比内容区 -->
      <el-collapse-transition>
        <div v-show="!collapsed" class="compare-body">

        <!-- 合同期限对比（始终展示） -->
        <div class="period-bar">
          <div class="period-item">
            <span class="period-label">{{ t('merchant.contract.renewalOriginalValue') }}</span>
            <span class="period-value">{{ formatPeriod(compareData.original) }}</span>
          </div>
          <Icon name="ArrowRight" :size="18" class="period-arrow" />
          <div class="period-item">
            <span class="period-label">{{ t('merchant.contract.renewalNewValue') }}</span>
            <span class="period-value highlight">{{ formatPeriod(compareData.current) }}</span>
          </div>
        </div>

        <!-- 无任何变化时的提示 -->
        <div v-if="!hasFeeChanges && !hasTermChanges && !hasOtherChanges" class="all-same-hint">
          {{ t('merchant.contract.noFeeChanges') }}
        </div>

        <!-- 区域1：费用影响分析 -->
        <div v-if="hasFeeChanges" class="section fee-section">
          <div class="section-title">
            <Icon name="TrendingUp" :size="16" />
            <span>{{ t('merchant.contract.feeImpactTitle') }}</span>
          </div>
          <div class="fee-cards">
            <div v-for="item in compareData.feeChanges" :key="item.field" class="fee-card">
              <div class="fee-card-header">
                <span class="fee-label">{{ item.label }}</span>
                <el-tag v-if="item.impact != null" :type="item.impact > 0 ? 'danger' : 'success'" size="small" effect="plain">
                  {{ item.impact > 0 ? '+' : '' }}{{ formatMoney(item.impact) }}
                </el-tag>
              </div>
              <!-- 单价变化 -->
              <div class="fee-card-row">
                <span class="row-label">{{ t('merchant.contract.perUnit') }}</span>
                <span class="old-val">{{ formatMoneyValue(item.oldValue) }}</span>
                <Icon name="ArrowRight" :size="14" class="arrow-icon" />
                <span class="new-val" :class="valueChangeClass(item.oldValue, item.newValue)">
                  {{ formatMoneyValue(item.newValue) }}
                </span>
              </div>
              <!-- 合同期总额（如果有） -->
              <div v-if="item.oldTotal != null" class="fee-card-row">
                <span class="row-label">{{ t('merchant.contract.contractTotal') }}</span>
                <span class="old-val">{{ formatMoney(item.oldTotal) }}</span>
                <Icon name="ArrowRight" :size="14" class="arrow-icon" />
                <span class="new-val" :class="valueChangeClass(item.oldTotal, item.newTotal)">
                  {{ formatMoney(item.newTotal) }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- 区域2：合同条款变化（排除合同期限，已在顶部展示） -->
        <div v-if="filteredTermChanges.length > 0" class="section term-section">
          <div class="section-title">
            <Icon name="FileText" :size="16" />
            <span>{{ t('merchant.contract.termChangesTitle') }}</span>
          </div>
          <el-table :data="filteredTermChanges" border stripe size="small">
            <el-table-column :label="t('merchant.contract.fieldLabel')" prop="label" width="140" />
            <el-table-column :label="t('merchant.contract.renewalOriginalValue')" min-width="140">
              <template #default="{ row }">
                <span>{{ row.oldLabel || row.oldValue || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.renewalNewValue')" min-width="140">
              <template #default="{ row }">
                <span class="changed-value">{{ row.newLabel || row.newValue || '-' }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 区域3：其他信息变化（可折叠） -->
        <div class="section other-section" v-if="hasOtherChanges">
          <el-collapse>
            <el-collapse-item :title="t('merchant.contract.otherChangesTitle')">
              <div v-for="item in compareData.otherChanges" :key="item.field" class="other-item">
                <span class="other-label">{{ item.label }}</span>
                <div class="other-values">
                  <div class="other-old">{{ item.oldValue || '-' }}</div>
                  <Icon name="ArrowRight" :size="14" class="arrow-icon" />
                  <div class="other-new">{{ item.newValue || '-' }}</div>
                </div>
              </div>
            </el-collapse-item>
          </el-collapse>
        </div>

        </div>
      </el-collapse-transition>
    </template>
  </el-card>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  compareData: { type: Object, default: null },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['load'])

const collapsed = ref(false)

const hasFeeChanges = computed(() => {
  return props.compareData?.feeChanges && props.compareData.feeChanges.length > 0
})

const hasTermChanges = computed(() => {
  return props.compareData?.termChanges && props.compareData.termChanges.length > 0
})

// 条款变化过滤掉合同期限（已在顶部展示）
const filteredTermChanges = computed(() => {
  if (!props.compareData?.termChanges) return []
  return props.compareData.termChanges.filter(item => item.field !== 'contractPeriod')
})

const hasOtherChanges = computed(() => {
  return props.compareData?.otherChanges && props.compareData.otherChanges.length > 0
})

const formatPeriod = (summary) => {
  if (!summary) return '-'
  const s = summary.contractStart || '?'
  const e = summary.contractEnd || '?'
  return `${s} ~ ${e}`
}

const formatMoney = (val) => {
  if (val == null) return '-'
  return '¥' + Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const formatMoneyValue = (val) => {
  if (val == null) return '-'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const valueChangeClass = (oldVal, newVal) => {
  if (oldVal == null || newVal == null) return ''
  const o = Number(oldVal)
  const n = Number(newVal)
  if (isNaN(o) || isNaN(n) || o === n) return ''
  return n > o ? 'val-up' : 'val-down'
}
</script>

<style scoped lang="scss">
.renewal-compare {
  margin-bottom: 16px;

  :deep(.el-card__body) {
    padding: 12px 16px;
  }

  .compare-placeholder {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .placeholder-left {
      display: flex;
      align-items: center;
      gap: 8px;

      .placeholder-text {
        font-size: 13px;
        color: var(--el-text-color-secondary);
      }
    }
  }

  .compare-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    cursor: pointer;
    user-select: none;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;

      .label {
        color: var(--el-text-color-secondary);
      }

      .original-no {
        font-weight: 600;
        color: var(--el-color-warning);
      }

      .separator {
        color: var(--el-border-color);
      }

      .original-info {
        color: var(--el-text-color-regular);
      }
    }
  }

  .compare-body {
    margin-top: 12px;
    display: flex;
    flex-direction: column;
    gap: 16px;

    // 合同期限对比横幅
    .period-bar {
      display: flex;
      align-items: center;
      gap: 16px;
      padding: 10px 16px;
      background: var(--el-fill-color-light);
      border-radius: 6px;
      border: 1px solid var(--el-border-color-lighter);

      .period-item {
        display: flex;
        flex-direction: column;
        gap: 2px;
        flex: 1;

        .period-label {
          font-size: 12px;
          color: var(--el-text-color-secondary);
        }

        .period-value {
          font-size: 14px;
          font-weight: 600;
          color: var(--el-text-color-primary);

          &.highlight {
            color: var(--el-color-primary);
          }
        }
      }

      .period-arrow {
        color: var(--el-text-color-placeholder);
        flex-shrink: 0;
      }
    }

    // 全部一致时的提示
    .all-same-hint {
      color: var(--el-text-color-secondary);
      font-size: 13px;
      text-align: center;
      padding: 8px 0;
      background: var(--el-fill-color-lighter);
      border-radius: 4px;
    }

    .section-title {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      font-weight: 600;
      color: var(--el-text-color-primary);
      margin-bottom: 10px;
    }

    // 区域1：费用影响卡片
    .fee-cards {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
      gap: 12px;
    }

    .fee-card {
      border: 1px solid var(--el-border-color-light);
      border-radius: 6px;
      padding: 12px;
      background: var(--el-fill-color-blank);

      .fee-card-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 8px;

        .fee-label {
          font-size: 13px;
          font-weight: 600;
          color: var(--el-text-color-primary);
        }
      }

      .fee-card-row {
        display: flex;
        align-items: center;
        gap: 6px;
        font-size: 12px;
        line-height: 24px;

        .row-label {
          color: var(--el-text-color-secondary);
          min-width: 80px;
        }

        .old-val {
          color: var(--el-text-color-regular);
        }

        .arrow-icon {
          color: var(--el-text-color-placeholder);
          flex-shrink: 0;
        }

        .new-val {
          font-weight: 600;

          &.val-up {
            color: var(--el-color-danger);
          }

          &.val-down {
            color: var(--el-color-success);
          }
        }
      }
    }

    // 区域2：合同条款
    .term-section {
      .changed-value {
        color: var(--el-color-primary);
        font-weight: 600;
      }
    }

    // 区域3：其他信息
    .other-section {
      :deep(.el-collapse) {
        border: none;

        .el-collapse-item__header {
          font-size: 14px;
          font-weight: 600;
          color: var(--el-text-color-primary);
          height: 36px;
          line-height: 36px;
        }

        .el-collapse-item__wrap {
          border-bottom: none;
        }
      }

      .other-item {
        padding: 8px 0;
        border-bottom: 1px dashed var(--el-border-color-lighter);

        &:last-child {
          border-bottom: none;
        }

        .other-label {
          font-size: 12px;
          font-weight: 600;
          color: var(--el-text-color-secondary);
          display: block;
          margin-bottom: 4px;
        }

        .other-values {
          display: flex;
          align-items: flex-start;
          gap: 8px;
          font-size: 12px;

          .other-old {
            color: var(--el-text-color-regular);
            flex: 1;
            word-break: break-all;
          }

          .arrow-icon {
            color: var(--el-text-color-placeholder);
            flex-shrink: 0;
            margin-top: 2px;
          }

          .other-new {
            color: var(--el-color-primary);
            font-weight: 600;
            flex: 1;
            word-break: break-all;
          }
        }
      }
    }
  }
}
</style>
