<template>
  <div class="history-panel" v-loading="loading">
    <!-- 合同链路 -->
    <div v-if="chainData?.chain?.length > 1" class="chain-section">
      <div class="section-title">
        <Icon name="GitBranch" :size="16" style="margin-right: 6px;" />
        {{ t('merchant.contract.contractChain') }}
      </div>
      <div class="chain-timeline">
        <div
          v-for="(node, idx) in chainData.chain"
          :key="node.id"
          class="chain-node"
          :class="{ active: node.current, archived: node.contractStatus === 'ARCHIVED' }"
          @click="$emit('view-contract', node)"
        >
          <div class="node-dot" />
          <div class="node-content">
            <div class="node-header">
              <span class="contract-no">{{ node.contractNo }}</span>
              <el-tag :type="getChainStatusType(node.contractStatus)" size="small">
                {{ node.current ? t('merchant.contract.currentContract') : getChainStatusLabel(node.contractStatus) }}
              </el-tag>
              <el-tag v-if="node.contractType === 'RENEWAL'" type="warning" size="small" style="margin-left: 4px;">
                {{ t('merchant.contract.typeRenewal') }}
              </el-tag>
            </div>
            <div class="node-period" v-if="node.contractStart && node.contractEnd">
              {{ node.contractStart }} ~ {{ node.contractEnd }}
            </div>
          </div>
          <div v-if="idx < chainData.chain.length - 1" class="node-connector" />
        </div>
      </div>
    </div>

    <!-- 历史版本时间线 -->
    <div class="history-section">
      <div class="section-title">
        <Icon name="Clock" :size="16" style="margin-right: 6px;" />
        {{ t('merchant.contract.versionTimeline') }}
      </div>

      <div v-if="!chainData?.histories?.length" class="empty-tip">
        {{ t('merchant.contract.noHistory') }}
      </div>

      <el-timeline v-else>
        <el-timeline-item
          v-for="item in chainData.histories"
          :key="item.id"
          :timestamp="formatDateTime(item.createTime)"
          placement="top"
          :type="getActionColor(item.actionType)"
        >
          <el-card shadow="hover" class="history-card">
            <div class="history-header">
              <el-tag :type="getActionTagType(item.actionType)" size="small">
                {{ getActionLabel(item.actionType) }}
              </el-tag>
              <span class="version-badge" v-if="item.version">v{{ item.version }}</span>
              <span class="operator" v-if="item.operator">
                <Icon name="User" :size="12" style="margin-right: 2px;" />
                {{ item.operator }}
              </span>
            </div>
            <div class="history-summary" v-if="item.changeSummary">
              {{ item.changeSummary }}
            </div>
            <div class="history-actions">
              <el-button link type="primary" size="small" @click="handleViewSnapshot(item)">
                <Icon name="Eye" :size="12" style="margin-right: 4px;" />
                {{ t('merchant.contract.viewSnapshot') }}
              </el-button>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
    </div>

    <!-- 快照查看弹窗 -->
    <el-dialog
      v-model="snapshotVisible"
      :title="t('merchant.contract.snapshotDetail')"
      width="800px"
      destroy-on-close
    >
      <div v-if="snapshotData" class="snapshot-content">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item :label="t('merchant.contract.contractNo')">
            {{ snapshotData.contractNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.contractVersion')">
            v{{ snapshotData.version || 1 }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.merchantName')">
            {{ snapshotData.merchantName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.shopName')">
            {{ snapshotData.assetName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.contractPeriod')" :span="2">
            {{ snapshotData.contractStart || '-' }} ~ {{ snapshotData.contractEnd || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.standardRent')">
            {{ snapshotData.standardRent != null ? '¥' + snapshotData.standardRent : '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.commissionRate')">
            {{ snapshotData.commissionRate != null ? snapshotData.commissionRate + '%' : '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.managementFee')">
            {{ snapshotData.managementFee != null ? '¥' + snapshotData.managementFee : '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.promotionFund')">
            {{ snapshotData.promotionFund != null ? '¥' + snapshotData.promotionFund : '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.guaranteedAmount')">
            {{ snapshotData.guaranteedAmount != null ? '¥' + snapshotData.guaranteedAmount : '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.annualIncreaseRate')">
            {{ snapshotData.annualIncreaseRate != null ? snapshotData.annualIncreaseRate + '%' : '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.paymentMethod')">
            {{ snapshotData.paymentMethod || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.depositAmount')">
            {{ snapshotData.depositAmount != null ? '¥' + snapshotData.depositAmount : '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.contract.specialTerms')" :span="2">
            {{ snapshotData.specialTerms || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { getContractChain, getHistoryDetail } from '@/api/merchant/contract'

const { t } = useI18n()

const props = defineProps({
  contractId: { type: [String, Number], default: null }
})

defineEmits(['view-contract'])

const loading = ref(false)
const chainData = ref(null)
const snapshotVisible = ref(false)
const snapshotData = ref(null)

const getChainStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', ACTIVE: 'success', PENDING_EFFECTIVE: 'warning', EXPIRED: 'info', TERMINATED: 'danger', ARCHIVED: 'info' }
  return map[status] || 'info'
}

const getChainStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.contract.statusDraft'),
    ACTIVE: t('merchant.contract.statusActive'),
    PENDING_EFFECTIVE: t('merchant.contract.statusPendingEffective'),
    EXPIRED: t('merchant.contract.statusExpired'),
    TERMINATED: t('merchant.contract.statusTerminated'),
    ARCHIVED: t('merchant.contract.statusArchived')
  }
  return map[status] || status
}

const getActionColor = (type) => {
  const map = { INITIAL: 'primary', AMENDMENT: 'warning', RENEWAL: 'success' }
  return map[type] || 'primary'
}

const getActionTagType = (type) => {
  const map = { INITIAL: 'primary', AMENDMENT: 'warning', RENEWAL: 'success' }
  return map[type] || 'primary'
}

const getActionLabel = (type) => {
  const map = {
    INITIAL: t('merchant.contract.actionInitial'),
    AMENDMENT: t('merchant.contract.actionAmendment'),
    RENEWAL: t('merchant.contract.actionRenewal')
  }
  return map[type] || type
}

const formatDateTime = (dt) => {
  if (!dt) return '-'
  return new Date(dt).toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit'
  })
}

const loadChainData = async () => {
  if (!props.contractId) return
  loading.value = true
  try {
    const res = await getContractChain(props.contractId)
    chainData.value = res.data || null
  } catch (e) {
    console.error('加载合同链路数据失败:', e)
  } finally {
    loading.value = false
  }
}

const handleViewSnapshot = async (item) => {
  try {
    const res = await getHistoryDetail(item.id)
    // snapshotJson is a JSON string containing the contract detail snapshot
    if (res.data?.snapshotJson) {
      snapshotData.value = JSON.parse(res.data.snapshotJson)
    } else {
      snapshotData.value = res.data || null
    }
    snapshotVisible.value = true
  } catch (e) {
    console.error('加载快照失败:', e)
    // Fallback: try to parse if the response is the history record itself
    snapshotData.value = null
    snapshotVisible.value = true
  }
}

watch(() => props.contractId, () => {
  if (props.contractId) {
    loadChainData()
  }
}, { immediate: true })

defineExpose({ loadChainData })
</script>

<style scoped lang="scss">
.history-panel {
  .section-title {
    display: flex;
    align-items: center;
    font-size: 14px;
    font-weight: 600;
    margin-bottom: 16px;
    color: var(--el-text-color-primary);
  }

  .chain-section {
    margin-bottom: 24px;
    padding-bottom: 16px;
    border-bottom: 1px solid var(--el-border-color-lighter);
  }

  .chain-timeline {
    display: flex;
    align-items: flex-start;
    gap: 0;
    overflow-x: auto;
    padding: 8px 0;
  }

  .chain-node {
    position: relative;
    display: flex;
    flex-direction: column;
    align-items: center;
    min-width: 180px;
    cursor: pointer;
    padding: 8px 12px;
    border-radius: 6px;
    transition: background-color 0.2s;

    &:hover {
      background: var(--el-fill-color-light);
    }

    &.active {
      background: var(--el-color-primary-light-9);
    }

    &.archived {
      opacity: 0.7;
    }

    .node-dot {
      width: 12px;
      height: 12px;
      border-radius: 50%;
      background: var(--el-color-primary);
      margin-bottom: 8px;
      z-index: 1;
    }

    &.archived .node-dot {
      background: var(--el-text-color-placeholder);
    }

    &.active .node-dot {
      background: var(--el-color-success);
      box-shadow: 0 0 0 3px var(--el-color-success-light-7);
    }

    .node-content {
      text-align: center;

      .node-header {
        display: flex;
        align-items: center;
        gap: 6px;
        justify-content: center;
        flex-wrap: wrap;

        .contract-no {
          font-weight: 600;
          font-size: 13px;
        }
      }

      .node-period {
        font-size: 12px;
        color: var(--el-text-color-secondary);
        margin-top: 4px;
      }
    }

    .node-connector {
      position: absolute;
      top: 14px;
      right: -50%;
      width: 100%;
      height: 2px;
      background: var(--el-border-color);
      z-index: 0;
    }
  }

  .history-section {
    .empty-tip {
      text-align: center;
      padding: 40px 0;
      color: var(--el-text-color-placeholder);
    }

    .history-card {
      :deep(.el-card__body) {
        padding: 12px 16px;
      }

      .history-header {
        display: flex;
        align-items: center;
        gap: 8px;

        .version-badge {
          font-size: 12px;
          font-weight: 600;
          color: var(--el-color-primary);
          background: var(--el-color-primary-light-9);
          padding: 1px 6px;
          border-radius: 3px;
        }

        .operator {
          font-size: 12px;
          color: var(--el-text-color-secondary);
          display: flex;
          align-items: center;
          margin-left: auto;
        }
      }

      .history-summary {
        margin-top: 8px;
        font-size: 13px;
        color: var(--el-text-color-regular);
      }

      .history-actions {
        margin-top: 8px;
        display: flex;
        gap: 8px;
      }
    }
  }

  .snapshot-content {
    max-height: 60vh;
    overflow-y: auto;
  }
}
</style>
