<template>
  <div class="merchant-panel" v-loading="loading">
    <!-- 面板头部 -->
    <div class="panel-header">
      <h3>{{ assetDetail?.name || '资产详情' }}</h3>
      <el-button icon="Close" text @click="handleClose" />
    </div>

    <el-scrollbar class="panel-content">
      <!-- 审批状态提示 -->
      <div v-if="pendingApprovals.length > 0" class="approval-banner">
        <el-alert type="warning" :closable="false" show-icon>
          <template #title>
            <span>有 {{ pendingApprovals.length }} 个审批进行中</span>
          </template>
        </el-alert>
      </div>

      <!-- 1. 基本信息（固定） -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('basic')" style="cursor: pointer;">
            <el-icon><Document /></el-icon>
            <span>基本信息</span>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.basic }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.basic">
            <el-descriptions :column="1" size="small" border>
              <el-descriptions-item label="资产编码">
                {{ assetDetail?.code || '-' }}
              </el-descriptions-item>
              <el-descriptions-item label="面积">
                {{ assetDetail?.area ? `${assetDetail.area} ㎡` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item label="铺位状态">
                <el-tag :type="getStatusType(assetDetail?.status)" size="small">
                  {{ getStatusLabel(assetDetail?.status) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="招商进度">
                <el-tag :type="merchantProgress.type" size="small">
                  {{ merchantProgress.label }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="业态">
                {{ assetDetail?.businessTypeName || '-' }}
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 2. 招商政策（固定） -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('policy')" style="cursor: pointer;">
            <el-icon><Tickets /></el-icon>
            <span>招商政策</span>
            <div class="card-actions" @click.stop>
              <el-button
                v-if="assetDetail?.policyId"
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_POLICY')"
              >
                详情
              </el-button>
              <el-button
                v-else-if="userStore.hasPermission('merchant:policy:add')"
                type="primary"
                text
                size="small"
                @click="emitAction('SET_POLICY')"
              >
                设置
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.policy }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.policy">
            <template v-if="assetDetail?.policyId">
              <el-descriptions :column="1" size="small" border>
                <el-descriptions-item label="政策名称">
                  {{ assetDetail?.policyName || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="标准租金">
                  {{ assetDetail?.standardRent ? `${assetDetail.standardRent} 元/㎡/月` : '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="物业费">
                  {{ assetDetail?.managementFee ? `${assetDetail.managementFee} 元/㎡/月` : '-' }}
                </el-descriptions-item>
              </el-descriptions>
            </template>
            <el-empty v-else description="暂无关联政策" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3. 动态业务卡片（根据状态三选一） -->

      <!-- 3a. 合同信息卡片 -->
      <el-card v-if="activeBusinessCard === 'CONTRACT'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('business')" style="cursor: pointer;">
            <el-icon><Document /></el-icon>
            <span>合同信息</span>
            <div class="card-actions" @click.stop>
              <el-button
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_CONTRACT')"
              >
                详情
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.business }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.business">
            <el-descriptions :column="1" size="small" border>
              <el-descriptions-item label="合同编号">
                {{ assetDetail?.contractNo || '-' }}
              </el-descriptions-item>
              <el-descriptions-item label="合同状态">
                <el-tag :type="getContractStatusType(assetDetail?.contractStatus)" size="small">
                  {{ getContractStatusLabel(assetDetail?.contractStatus) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="合同期限">
                <span v-if="assetDetail?.contractStart && assetDetail?.contractEnd">
                  {{ assetDetail.contractStart }} 至 {{ assetDetail.contractEnd }}
                </span>
                <span v-else>-</span>
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3b. 意向信息卡片 -->
      <el-card v-else-if="activeBusinessCard === 'INTENTION'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('business')" style="cursor: pointer;">
            <el-icon><UserFilled /></el-icon>
            <span>意向信息</span>
            <div class="card-actions" @click.stop>
              <el-button
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_INTENTION_DETAIL')"
              >
                详情
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:contract:add')"
                type="primary"
                text
                size="small"
                :disabled="pendingApprovals.length > 0"
                @click="emitAction('SIGN_CONTRACT')"
              >
                签约
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:intention:edit')"
                type="success"
                text
                size="small"
                :disabled="pendingApprovals.length > 0"
                @click="emitAction('CONVERT_CONTRACT')"
              >
                转化
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:intention:edit')"
                type="danger"
                text
                size="small"
                @click="emitAction('CANCEL_INTENTION')"
              >
                取消
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.business }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.business">
            <el-descriptions :column="1" size="small" border>
              <el-descriptions-item label="意向状态">
                <el-tag :type="getIntentionStatusType(assetDetail?.intentionStatus)" size="small">
                  {{ getIntentionStatusLabel(assetDetail?.intentionStatus) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="商户">
                {{ assetDetail?.merchantName || '-' }}
              </el-descriptions-item>
              <el-descriptions-item label="品牌">
                {{ assetDetail?.brandName || '-' }}
              </el-descriptions-item>
              <el-descriptions-item label="拟议租金">
                {{ assetDetail?.proposedRent ? `${assetDetail.proposedRent} 元/㎡/月` : '-' }}
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3c. 洽谈记录卡片（默认） -->
      <el-card v-else class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('business')" style="cursor: pointer;">
            <el-icon><ChatDotRound /></el-icon>
            <span>洽谈记录</span>
            <div class="card-actions" @click.stop>
              <el-button
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_NEGOTIATION_LIST')"
              >
                详情
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:negotiation:add')"
                type="primary"
                text
                size="small"
                @click="emitAction('ADD_NEGOTIATION')"
              >
                新增
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.business }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.business">
            <template v-if="latestNegotiation">
              <div class="negotiation-summary">
                <div class="negotiation-header">
                  <span class="negotiation-merchant">{{ latestNegotiation.merchantName || '未知商户' }}</span>
                  <span class="negotiation-date">{{ formatDate(latestNegotiation.negotiationDate || latestNegotiation.createTime) }}</span>
                </div>
                <el-tag size="small" :type="getNegotiationResultType(latestNegotiation.result || latestNegotiation.negotiationResult)">
                  {{ latestNegotiation.result || latestNegotiation.negotiationResult || '待跟进' }}
                </el-tag>
              </div>
            </template>
            <el-empty v-else description="暂无洽谈记录" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 4. 生命周期时间轴（固定，放最后） -->
      <el-card class="info-card lifecycle-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('lifecycle')" style="cursor: pointer;">
            <el-icon><Timer /></el-icon>
            <span>生命周期</span>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.lifecycle }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.lifecycle">
            <LifecycleTimeline
              :lifecycle-data="lifecycleData"
              :pending-approvals="pendingApprovals"
              @action="handleLifecycleAction"
            />
          </div>
        </el-collapse-transition>
      </el-card>
    </el-scrollbar>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Document, Tickets, UserFilled, Timer, ChatDotRound, ArrowUp } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import LifecycleTimeline from './LifecycleTimeline.vue'

const userStore = useUserStore()

const props = defineProps({
  assetDetail: {
    type: Object,
    default: null
  },
  lifecycleData: {
    type: Object,
    default: null
  },
  negotiationRecords: {
    type: Array,
    default: () => []
  },
  pendingApprovals: {
    type: Array,
    default: () => []
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['close', 'action'])

// ==================== 卡片收起/展开 ====================
const collapsedCards = ref({
  basic: false,
  policy: false,
  business: false,
  lifecycle: false
})

const toggleCard = (key) => {
  collapsedCards.value[key] = !collapsedCards.value[key]
}

// ==================== 动态业务卡片 ====================
const activeBusinessCard = computed(() => {
  if (props.assetDetail?.contractId) return 'CONTRACT'
  if (props.assetDetail?.intentionStatus === 'ACTIVE') return 'INTENTION'
  return 'NEGOTIATION'
})

const latestNegotiation = computed(() => {
  return props.negotiationRecords.length > 0 ? props.negotiationRecords[0] : null
})

// ==================== 招商进度（前端派生，独立于铺位状态） ====================
const merchantProgress = computed(() => {
  const detail = props.assetDetail
  if (!detail) return { label: '未知', type: 'info' }

  // 从最高级往低级判断
  if (detail.status === 'RENTED') return { label: '已入驻', type: 'success' }
  if (detail.contractId) {
    if (['DRAFT', 'PENDING'].includes(detail.contractStatus)) return { label: '签约中', type: 'warning' }
    return { label: '已签约', type: 'success' }
  }
  if (detail.intentionStatus === 'CONVERTED') return { label: '已签约', type: 'success' }
  if (detail.intentionStatus === 'ACTIVE') return { label: '意向中', type: 'warning' }
  if (props.negotiationRecords.length > 0 || detail.negotiationCount > 0) return { label: '洽谈中', type: '' }
  return { label: '待招商', type: 'info' }
})

// ==================== 状态映射 ====================
const getStatusType = (status) => {
  const map = {
    RENTED: 'success',
    AVAILABLE: 'primary',
    RESERVED: 'warning',
    MAINTENANCE: 'danger'
  }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    RENTED: '已出租',
    AVAILABLE: '空置',
    RESERVED: '预留',
    MAINTENANCE: '维修'
  }
  return map[status] || '未知'
}

const getIntentionStatusType = (status) => {
  const map = {
    CONVERTED: 'success',
    ACTIVE: 'warning',
    EXPIRED: 'info',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

const getIntentionStatusLabel = (status) => {
  const map = {
    CONVERTED: '已签约',
    ACTIVE: '意向中',
    EXPIRED: '已过期',
    CANCELLED: '已取消'
  }
  return map[status] || '未知'
}

const getContractStatusType = (status) => {
  const map = {
    DRAFT: 'info',
    PENDING: 'warning',
    ACTIVE: 'success',
    EXPIRED: '',
    TERMINATED: 'danger'
  }
  return map[status] || 'info'
}

const getContractStatusLabel = (status) => {
  const map = {
    DRAFT: '草稿',
    PENDING: '待审核',
    ACTIVE: '生效中',
    EXPIRED: '已到期',
    TERMINATED: '已终止'
  }
  return map[status] || '未知'
}

const getNegotiationResultType = (result) => {
  if (!result || result === '待跟进') return 'info'
  if (result.includes('成功') || result.includes('达成')) return 'success'
  if (result.includes('失败') || result.includes('拒绝')) return 'danger'
  return 'warning'
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

const handleClose = () => {
  emit('close')
}

const emitAction = (action, data) => {
  emit('action', { action, data })
}

const handleLifecycleAction = (action) => {
  emit('action', action)
}
</script>

<style scoped lang="scss">
.merchant-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;

  .panel-header {
    padding: 16px;
    border-bottom: 1px solid #e4e7ed;
    display: flex;
    justify-content: space-between;
    align-items: center;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
      color: #303133;
    }
  }

  .approval-banner {
    padding: 12px 16px 0;
  }

  .panel-content {
    flex: 1;
    overflow: hidden;

    .info-card {
      margin: 16px;
      margin-top: 0;

      &:first-child {
        margin-top: 16px;
      }

      .card-header {
        display: flex;
        align-items: center;
        gap: 8px;
        font-weight: 600;
        color: #303133;

        .el-button, .card-actions {
          margin-left: auto;
        }

        .card-actions {
          display: flex;
          gap: 4px;
          margin-left: auto;
        }

        .collapse-arrow {
          margin-left: 8px;
          transition: transform 0.3s;
          color: #909399;
          flex-shrink: 0;

          &.is-collapsed {
            transform: rotate(180deg);
          }
        }
      }

      :deep(.el-card__header) {
        padding: 12px 16px;
        background: #fafafa;
      }

      :deep(.el-card__body) {
        padding: 12px 16px;
      }

      :deep(.el-descriptions__label) {
        width: 80px;
        background: #fafafa;
      }

      :deep(.el-empty__description) {
        margin-top: 8px;
      }
    }

    .lifecycle-card {
      :deep(.el-card__body) {
        padding: 0;
      }
    }
  }
}

.negotiation-summary {
  .negotiation-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;

    .negotiation-merchant {
      font-size: 13px;
      font-weight: 600;
      color: #303133;
    }

    .negotiation-date {
      font-size: 12px;
      color: #909399;
    }
  }
}
</style>
