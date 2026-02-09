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

      <!-- 资产基本信息 -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header">
            <el-icon><Document /></el-icon>
            <span>基本信息</span>
          </div>
        </template>
        <el-descriptions :column="1" size="small" border>
          <el-descriptions-item label="资产编码">
            {{ assetDetail?.code || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="面积">
            {{ assetDetail?.area ? `${assetDetail.area} ㎡` : '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="getStatusType(assetDetail?.status)" size="small">
              {{ getStatusLabel(assetDetail?.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="业态">
            {{ assetDetail?.businessTypeName || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 招商政策 -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header">
            <el-icon><Tickets /></el-icon>
            <span>招商政策</span>
            <div class="card-actions" v-if="assetDetail?.policyId">
              <el-button
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_POLICY')"
              >
                查看详情
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:policy:add')"
                type="warning"
                text
                size="small"
                @click="emitAction('EDIT_POLICY')"
              >
                修改政策
              </el-button>
            </div>
            <el-button
              v-else-if="userStore.hasPermission('merchant:policy:add')"
              type="primary"
              text
              size="small"
              @click="emitAction('SET_POLICY')"
            >
              设置政策
            </el-button>
          </div>
        </template>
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
      </el-card>

      <!-- 意向信息 -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header">
            <el-icon><UserFilled /></el-icon>
            <span>意向信息</span>
            <div class="card-actions">
              <el-button
                v-if="!assetDetail?.intentionId && userStore.hasPermission('merchant:intention:add')"
                type="primary"
                text
                size="small"
                @click="emitAction('CREATE_INTENTION')"
              >
                创建意向
              </el-button>
              <template v-if="assetDetail?.intentionStatus === 'ACTIVE'">
                <el-button
                  v-if="userStore.hasPermission('merchant:contract:add')"
                  type="primary"
                  text
                  size="small"
                  :disabled="pendingApprovals.length > 0"
                  @click="emitAction('SIGN_CONTRACT')"
                >
                  正式签约
                </el-button>
                <el-button
                  v-if="userStore.hasPermission('merchant:intention:edit')"
                  type="success"
                  text
                  size="small"
                  :disabled="pendingApprovals.length > 0"
                  @click="emitAction('CONVERT_CONTRACT')"
                >
                  签约转化
                </el-button>
                <el-button
                  v-if="userStore.hasPermission('merchant:intention:edit')"
                  type="danger"
                  text
                  size="small"
                  @click="emitAction('CANCEL_INTENTION')"
                >
                  取消意向
                </el-button>
              </template>
            </div>
          </div>
        </template>
        <template v-if="assetDetail?.intentionId">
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
            <el-descriptions-item label="洽谈次数">
              {{ assetDetail?.negotiationCount || 0 }} 次
            </el-descriptions-item>
            <el-descriptions-item label="意向编号">
              {{ assetDetail?.intentionNo || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="意向金状态">
              <el-tag v-if="assetDetail?.intentionDepositStatus"
                :type="getDepositStatusType(assetDetail.intentionDepositStatus)" size="small">
                {{ getDepositStatusLabel(assetDetail.intentionDepositStatus) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item label="已缴意向金">
              {{ assetDetail?.depositPaidAmount ? `${assetDetail.depositPaidAmount} 元` : '-' }}
            </el-descriptions-item>
          </el-descriptions>
        </template>
        <el-empty v-else description="暂无招商意向" :image-size="60" />
      </el-card>

      <!-- 合同信息 -->
      <el-card v-if="assetDetail?.contractId" class="info-card" shadow="never">
        <template #header>
          <div class="card-header">
            <el-icon><Document /></el-icon>
            <span>合同信息</span>
            <el-button
              type="primary"
              text
              size="small"
              @click="emitAction('VIEW_CONTRACT')"
            >
              查看合同
            </el-button>
          </div>
        </template>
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
      </el-card>

      <!-- 洽谈记录 -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header">
            <el-icon><ChatDotRound /></el-icon>
            <span>洽谈记录</span>
            <el-button
              v-if="userStore.hasPermission('merchant:negotiation:add')"
              type="primary"
              text
              size="small"
              @click="emitAction('ADD_NEGOTIATION')"
            >
              新增洽谈
            </el-button>
          </div>
        </template>
        <template v-if="negotiationRecords.length > 0">
          <div class="negotiation-list">
            <div
              v-for="record in negotiationRecords"
              :key="record.id"
              class="negotiation-item"
            >
              <div class="negotiation-header">
                <span class="negotiation-merchant">{{ record.merchantName || '未知商户' }}</span>
                <div class="negotiation-header-right">
                  <span class="negotiation-date">{{ formatDate(record.negotiationDate || record.createTime) }}</span>
                  <el-button
                    type="primary"
                    text
                    size="small"
                    @click="emitAction('VIEW_NEGOTIATION', record)"
                  >
                    查看
                  </el-button>
                </div>
              </div>
              <div class="negotiation-content">{{ record.content || record.negotiationContent || '-' }}</div>
              <el-tag size="small" :type="getNegotiationResultType(record.result || record.negotiationResult)">
                {{ record.result || record.negotiationResult || '待跟进' }}
              </el-tag>
            </div>
          </div>
        </template>
        <el-empty v-else description="暂无洽谈记录" :image-size="60" />
      </el-card>

      <!-- 生命周期时间轴 -->
      <el-card class="info-card lifecycle-card" shadow="never">
        <template #header>
          <div class="card-header">
            <el-icon><Timer /></el-icon>
            <span>生命周期</span>
          </div>
        </template>
        <LifecycleTimeline
          :lifecycle-data="lifecycleData"
          :pending-approvals="pendingApprovals"
          @action="handleLifecycleAction"
        />
      </el-card>
    </el-scrollbar>
  </div>
</template>

<script setup>
import { Document, Tickets, UserFilled, Timer, ChatDotRound } from '@element-plus/icons-vue'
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

// 状态映射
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

// 意向状态映射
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

// 意向金状态映射
const getDepositStatusType = (s) => ({ UNPAID: 'info', PAID: 'success', REFUNDED: 'warning' }[s] || 'info')
const getDepositStatusLabel = (s) => ({ UNPAID: '未缴纳', PAID: '已缴纳', REFUNDED: '已退还' }[s] || '未知')

// 合同状态映射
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

.negotiation-list {
  .negotiation-item {
    padding: 8px 0;
    border-bottom: 1px solid #f0f0f0;

    &:last-child {
      border-bottom: none;
    }

    .negotiation-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 4px;

      .negotiation-merchant {
        font-size: 13px;
        font-weight: 600;
        color: #303133;
      }

      .negotiation-header-right {
        display: flex;
        align-items: center;
        gap: 4px;
      }

      .negotiation-date {
        font-size: 12px;
        color: #909399;
      }
    }

    .negotiation-content {
      font-size: 13px;
      color: #606266;
      margin-bottom: 6px;
      line-height: 1.5;
      overflow: hidden;
      text-overflow: ellipsis;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
    }
  }
}
</style>
