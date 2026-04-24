<template>
  <div class="stage-detail">
    <el-descriptions :column="2" size="small" border>
      <!-- 首次接触阶段 -->
      <template v-if="stage.stageType === 'FIRST_CONTACT'">
        <el-descriptions-item :label="t('merchant.journey.negotiationRounds')">
          {{ stage.details?.negotiationRounds || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.firstContact')">
          {{ stage.startDate || '-' }}
        </el-descriptions-item>
      </template>

      <!-- 意向阶段 -->
      <template v-if="stage.stageType === 'INTENTION'">
        <el-descriptions-item :label="t('merchant.journey.intentionShop')">
          {{ stage.details?.shopCode || stage.details?.shopName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.intentionStatus')">
          <el-tag size="small">{{ stage.details?.intentionStatus || '-' }}</el-tag>
        </el-descriptions-item>
      </template>

      <!-- 合同签约阶段 -->
      <template v-if="stage.stageType === 'CONTRACT_SIGNED'">
        <el-descriptions-item :label="t('merchant.journey.contractNo')">
          {{ stage.details?.contractNo || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.leaseShop')">
          {{ stage.details?.shopCode || stage.details?.shopName || '-' }}
          <span v-if="stage.details?.leaseArea"> ({{ stage.details.leaseArea }} ㎡)</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.leasePeriod')">
          {{ stage.startDate || '-' }} ~ {{ stage.endDate || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.rentMode')">
          {{ stage.details?.rentCalculation || '-' }}
          <span v-if="stage.details?.standardRent"> ¥{{ formatMoney(stage.details.standardRent) }}/{{ t('merchant.journey.monthlySales') }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.approvalStatus')">
          <el-tag :type="getApprovalType(stage.details?.approvalStatus)" size="small">
            {{ getApprovalLabel(stage.details?.approvalStatus) }}
          </el-tag>
        </el-descriptions-item>
      </template>

      <!-- 装修阶段 -->
      <template v-if="stage.stageType === 'RENOVATION'">
        <el-descriptions-item :label="t('merchant.journey.renovationType')">
          {{ stage.details?.renovationType || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.renovationPeriod')">
          {{ stage.details?.startDate || stage.startDate || '-' }} ~ {{ stage.details?.endDate || stage.endDate || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.renovationProgress')">
          {{ stage.details?.progressStatus || '-' }}
        </el-descriptions-item>
      </template>

      <!-- 经营阶段 -->
      <template v-if="stage.stageType === 'OPERATION'">
        <el-descriptions-item :label="t('merchant.journey.leasePeriod')">
          {{ stage.startDate || '-' }} ~ {{ stage.endDate || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.monthlySales')">
          {{ stage.details?.monthlySalesAvg ? `¥${formatMoney(stage.details.monthlySalesAvg)}` : '-' }}
        </el-descriptions-item>
      </template>

      <!-- 退场阶段 -->
      <template v-if="stage.stageType === 'EXIT'">
        <el-descriptions-item :label="t('merchant.journey.exitReason')">
          {{ stage.details?.terminationReason || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.journey.exitDate')">
          {{ stage.details?.terminationDate || stage.endDate || '-' }}
        </el-descriptions-item>
      </template>
    </el-descriptions>

    <!-- 状态标签 -->
    <div class="stage-status">
      <el-tag
        :type="stage.status === 'COMPLETED' ? 'success' : stage.status === 'IN_PROGRESS' ? 'primary' : 'info'"
        size="small"
      >
        {{ stage.status === 'COMPLETED' ? t('merchant.journey.statusCompleted') : stage.status === 'IN_PROGRESS' ? t('merchant.journey.statusInProgress') : t('merchant.journey.statusUpcoming') }}
      </el-tag>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
defineProps({
  stage: {
    type: Object,
    required: true
  }
})

const formatMoney = (val) => {
  if (!val) return '0'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const getApprovalType = (status) => {
  if (status === 'APPROVED') return 'success'
  if (status === 'PENDING') return 'warning'
  if (status === 'REJECTED') return 'danger'
  return 'info'
}

const getApprovalLabel = (status) => {
  if (status === 'APPROVED') return '已通过'
  if (status === 'PENDING') return '待审批'
  if (status === 'REJECTED') return '已驳回'
  return '未提交'
}
</script>

<style lang="scss" scoped>
.stage-detail {
  .stage-status {
    margin-top: 12px;
  }
}
</style>
