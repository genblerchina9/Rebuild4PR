<template>
  <div class="merchant-journey-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <h3>{{ t('merchant.journey.title') }}</h3>
      <MerchantSelector @select="handleMerchantSelect" />
    </div>

    <!-- 空状态 -->
    <div v-if="!journeyData" class="empty-state">
      <el-empty :description="t('merchant.journey.noMerchant')" :image-size="160" />
    </div>

    <!-- 有数据时 -->
    <template v-else>
      <!-- 商户概况卡片 -->
      <el-card class="profile-card" shadow="never">
        <div class="profile-content">
          <div class="profile-main">
            <h4 class="merchant-name">{{ journeyData.merchantName }}</h4>
            <span v-if="journeyData.brandName" class="brand-name">{{ journeyData.brandName }}</span>
          </div>
          <div class="profile-meta">
            <div class="meta-item">
              <span class="meta-label">{{ t('merchant.journey.firstContact') }}</span>
              <span class="meta-value">{{ journeyData.firstContactDate || '-' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">{{ t('merchant.journey.currentStatusLabel') }}</span>
              <span class="meta-value">
                <el-tag :type="getCurrentStatusType(journeyData.currentStatus)" size="small">
                  {{ getCurrentStatusLabel(journeyData.currentStatus) }}
                </el-tag>
              </span>
            </div>
            <div class="meta-item">
              <span class="meta-label">{{ t('merchant.journey.relatedShops') }}</span>
              <span class="meta-value">{{ (journeyData.relatedShops || []).join(', ') || '-' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">{{ t('merchant.journey.contractCount') }}</span>
              <span class="meta-value">{{ journeyData.contractCount || 0 }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 横向时间轴 -->
      <el-card class="timeline-card" shadow="never">
        <template #header>
          <span>{{ t('merchant.journey.timelineTitle') }}</span>
        </template>
        <JourneyTimeline
          :stages="journeyData.stages || []"
          :active-stage="activeStage"
          @stage-click="handleStageClick"
        />
      </el-card>

      <!-- 阶段详情 -->
      <el-card v-if="selectedStage" class="detail-card" shadow="never">
        <template #header>
          <span>{{ t('merchant.journey.stageDetail') }} - {{ getStageName(selectedStage.stageType) }}</span>
        </template>
        <StageDetailCard :stage="selectedStage" />
      </el-card>

      <!-- 经营数据面板 -->
      <el-card v-if="journeyData.salesSummary" class="sales-card" shadow="never">
        <template #header>
          <span>{{ t('merchant.journey.monthlySales') }}</span>
        </template>
        <SalesChartPanel :sales-summary="journeyData.salesSummary" />
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { getMerchantJourney } from '@/api/merchant/journey'
import MerchantSelector from './components/MerchantSelector.vue'
import JourneyTimeline from './components/JourneyTimeline.vue'
import StageDetailCard from './components/StageDetailCard.vue'
import SalesChartPanel from './components/SalesChartPanel.vue'

const { t } = useI18n()

const journeyData = ref(null)
const activeStage = ref(null)
const selectedStage = ref(null)

const handleMerchantSelect = async (merchantId) => {
  try {
    const res = await getMerchantJourney(merchantId)
    journeyData.value = res.data
    // 默认选中第一个进行中的阶段
    const stages = res.data?.stages || []
    const inProgress = stages.find(s => s.status === 'IN_PROGRESS')
    const firstCompleted = stages.find(s => s.status === 'COMPLETED')
    const defaultStage = inProgress || firstCompleted || stages[0] || null
    activeStage.value = defaultStage?.stageType || null
    selectedStage.value = defaultStage
  } catch (e) {
    console.error('加载商户旅程失败:', e)
  }
}

const handleStageClick = (stage) => {
  activeStage.value = stage.stageType
  selectedStage.value = stage
}

const getStageName = (stageType) => {
  const map = {
    FIRST_CONTACT: t('merchant.journey.stageFirstContact'),
    INTENTION: t('merchant.journey.stageIntention'),
    CONTRACT_SIGNED: t('merchant.journey.stageContractSigned'),
    RENOVATION: t('merchant.journey.stageRenovation'),
    OPERATION: t('merchant.journey.stageOperation'),
    EXIT: t('merchant.journey.stageExit')
  }
  return map[stageType] || stageType
}

const getCurrentStatusType = (status) => {
  const map = {
    RECRUITING: 'info',
    NEGOTIATING: 'info',
    INTENTION: 'warning',
    CONTRACTING: 'primary',
    OPERATING: 'success',
    EXITED: 'danger'
  }
  return map[status] || 'info'
}

const getCurrentStatusLabel = (status) => {
  const map = {
    RECRUITING: t('merchant.journey.statusRecruiting'),
    NEGOTIATING: t('merchant.journey.statusNegotiating'),
    INTENTION: t('merchant.journey.statusIntention'),
    CONTRACTING: t('merchant.journey.statusContracting'),
    OPERATING: t('merchant.journey.statusOperating'),
    EXITED: t('merchant.journey.statusExited')
  }
  return map[status] || t('common.unknown')
}
</script>

<style lang="scss" scoped>
.merchant-journey-page {
  padding: 20px;

  .page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;

    h3 {
      margin: 0;
      font-size: 18px;
      font-weight: 600;
    }
  }

  .empty-state {
    display: flex;
    justify-content: center;
    padding: 80px 0;
  }

  .profile-card {
    margin-bottom: 16px;

    .profile-content {
      .profile-main {
        display: flex;
        align-items: baseline;
        gap: 8px;
        margin-bottom: 12px;

        .merchant-name {
          margin: 0;
          font-size: 16px;
          font-weight: 600;
        }

        .brand-name {
          color: var(--text-secondary);
          font-size: 14px;
        }
      }

      .profile-meta {
        display: flex;
        gap: 32px;
        flex-wrap: wrap;

        .meta-item {
          display: flex;
          flex-direction: column;
          gap: 4px;

          .meta-label {
            font-size: 12px;
            color: var(--text-secondary);
          }

          .meta-value {
            font-size: 14px;
            font-weight: 500;
          }
        }
      }
    }
  }

  .timeline-card {
    margin-bottom: 16px;
  }

  .detail-card {
    margin-bottom: 16px;
  }

  .sales-card {
    margin-bottom: 16px;
  }
}
</style>
