<template>
  <div class="merchant-panel" v-loading="loading">
    <!-- 面板头部 -->
    <div class="panel-header">
      <h3>{{ assetDetail?.name || '资产详情' }}</h3>
      <el-button icon="Close" text @click="handleClose" />
    </div>

    <el-scrollbar class="panel-content">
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
      <el-card class="info-card" shadow="never" v-if="assetDetail?.policyId">
        <template #header>
          <div class="card-header">
            <el-icon><Tickets /></el-icon>
            <span>招商政策</span>
          </div>
        </template>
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
      </el-card>
      <el-card class="info-card" shadow="never" v-else>
        <template #header>
          <div class="card-header">
            <el-icon><Tickets /></el-icon>
            <span>招商政策</span>
          </div>
        </template>
        <el-empty description="暂无关联政策" :image-size="60" />
      </el-card>

      <!-- 意向信息 -->
      <el-card class="info-card" shadow="never" v-if="assetDetail?.intentionId">
        <template #header>
          <div class="card-header">
            <el-icon><UserFilled /></el-icon>
            <span>意向信息</span>
          </div>
        </template>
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
        </el-descriptions>
      </el-card>
      <el-card class="info-card" shadow="never" v-else>
        <template #header>
          <div class="card-header">
            <el-icon><UserFilled /></el-icon>
            <span>意向信息</span>
          </div>
        </template>
        <el-empty description="暂无招商意向" :image-size="60" />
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
          @action="handleLifecycleAction"
        />
      </el-card>
    </el-scrollbar>
  </div>
</template>

<script setup>
import { Document, Tickets, UserFilled, Timer } from '@element-plus/icons-vue'
import LifecycleTimeline from './LifecycleTimeline.vue'

const props = defineProps({
  assetDetail: {
    type: Object,
    default: null
  },
  lifecycleData: {
    type: Object,
    default: null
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

const handleClose = () => {
  emit('close')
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
</style>
