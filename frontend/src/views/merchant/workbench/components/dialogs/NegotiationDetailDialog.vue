<template>
  <el-dialog
    :title="t('merchant.dialogs.negotiationDetailTitle')"
    v-model="visible"
    width="750px"
    top="6vh"
    append-to-body
    destroy-on-close
    class="negotiation-detail-dialog"
  >
    <el-scrollbar max-height="70vh">
      <div v-loading="loading">
        <!-- 基本信息 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">{{ t('merchant.dialogs.detailBasicInfo') }}</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.dialogs.merchantLabel')">{{ detail.merchantName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailNegotiationType')">{{ getNegotiationTypeLabel(detail.negotiationType) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailNegotiationDate')">{{ formatDateTime(detail.negotiationDate) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.round')">
              <el-tag v-if="detail.negotiationRound" size="small" :type="roundTagType(detail.negotiationRound)">{{ getRoundLabel(detail.negotiationRound) }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.locationType')">{{ getLocationTypeLabel(detail.locationType) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailLocation')">{{ detail.location || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailNegotiator')">{{ detail.negotiator || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailParticipants')">{{ detail.participants || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 带看信息 -->
        <el-card shadow="never" class="detail-card" v-if="hasViewingData">
          <template #header>
            <span class="group-title">{{ t('merchant.negotiation.sectionViewing') }}</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.negotiation.viewingShops')" :span="2">
              <span v-if="detail.viewingAssetNames && detail.viewingAssetNames.length">{{ detail.viewingAssetNames.join('、') }}</span>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.viewingResult')">
              <el-tag v-if="detail.viewingResult" size="small" :type="viewingResultTagType(detail.viewingResult)">{{ getViewingResultLabel(detail.viewingResult) }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.siteEvaluation')">
              <div class="text-content">{{ detail.siteEvaluation || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.viewingRemark')" :span="2">
              <div class="text-content">{{ detail.viewingRemark || '-' }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 洽谈核心内容 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">{{ t('merchant.negotiation.sectionCore') }}</span>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item :label="t('merchant.dialogs.negotiationContent')">
              <div class="text-content">{{ detail.negotiationContent || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.ourOffer')" v-if="detail.ourOffer">
              <div class="text-content">{{ detail.ourOffer }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailMerchantRequirements')" v-if="detail.merchantRequirements">
              <div class="text-content">{{ detail.merchantRequirements }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.disputes')" v-if="detail.disputes">
              <div class="text-content">{{ detail.disputes }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.agreementStatus')">
              <el-tag v-if="detail.agreementStatus" size="small" :type="agreementTagType(detail.agreementStatus)">{{ getAgreementLabel(detail.agreementStatus) }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 洽谈结果 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">{{ t('merchant.dialogs.detailResultSection') }}</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.dialogs.negotiationResult')">
              <el-tag :type="getResultTagType(detail.result)" size="small">
                {{ getResultLabel(detail.result) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailProbability')">
              <span v-if="detail.probability != null">{{ detail.probability }}%</span>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailFollowUpDate')">{{ detail.followUpDate || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.dialogs.detailNextSteps')" v-if="detail.nextSteps">
              <div class="text-content">{{ detail.nextSteps }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('common.remark')" :span="2" v-if="detail.remark">{{ detail.remark }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </div>
    </el-scrollbar>

    <template #footer>
      <el-button @click="visible = false">{{ t('common.close') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getNegotiationById } from '@/api/merchant/negotiation'

const { t } = useI18n()

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  negotiationId: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const detail = ref({})

const hasViewingData = computed(() => {
  return detail.value.viewingAssetIds || detail.value.viewingResult || detail.value.siteEvaluation || detail.value.viewingRemark
})

watch(() => props.modelValue, async (val) => {
  if (val && props.negotiationId) {
    await loadDetail(props.negotiationId)
  }
}, { immediate: true })

async function loadDetail(id) {
  loading.value = true
  try {
    const res = await getNegotiationById(id)
    detail.value = res.data || {}
  } catch (e) {
    ElMessage.error(t('merchant.dialogs.detailLoadFailed'))
    console.error(e)
  } finally {
    loading.value = false
  }
}

function getNegotiationTypeLabel(val) {
  const map = {
    VISIT: t('merchant.dialogs.detailTypeVisit'),
    PHONE: t('merchant.dialogs.detailTypePhone'),
    ONLINE: t('merchant.dialogs.detailTypeOnline')
  }
  return map[val] || val || '-'
}

function getRoundLabel(val) {
  const map = { FIRST: t('merchant.negotiation.roundFirst'), SECOND: t('merchant.negotiation.roundSecond'), FINAL: t('merchant.negotiation.roundFinal') }
  return map[val] || val || '-'
}

function roundTagType(val) {
  const map = { FIRST: 'primary', SECOND: 'warning', FINAL: 'danger' }
  return map[val] || 'info'
}

function getLocationTypeLabel(val) {
  const map = { ON_SITE: t('merchant.negotiation.locationTypeOnSite'), MEETING_ROOM: t('merchant.negotiation.locationTypeMeetingRoom'), OTHER: t('merchant.negotiation.locationTypeOther') }
  return map[val] || val || '-'
}

function getViewingResultLabel(val) {
  const map = { VERY_INTERESTED: t('merchant.negotiation.viewingResultVeryInterested'), GENERAL: t('merchant.negotiation.viewingResultGeneral'), NOT_INTERESTED: t('merchant.negotiation.viewingResultNotInterested') }
  return map[val] || val || '-'
}

function viewingResultTagType(val) {
  const map = { VERY_INTERESTED: 'success', GENERAL: 'warning', NOT_INTERESTED: 'danger' }
  return map[val] || 'info'
}

function getAgreementLabel(val) {
  const map = { NONE: t('merchant.negotiation.agreementNone'), PRELIMINARY: t('merchant.negotiation.agreementPreliminary'), FULL: t('merchant.negotiation.agreementFull') }
  return map[val] || val || '-'
}

function agreementTagType(val) {
  const map = { NONE: 'danger', PRELIMINARY: 'warning', FULL: 'success' }
  return map[val] || 'info'
}

function getResultLabel(val) {
  const map = {
    CONTINUE: t('merchant.dialogs.detailResultContinue'),
    NEGOTIATE: t('merchant.dialogs.detailResultNegotiate'),
    SIGN: t('merchant.dialogs.detailResultSign'),
    TERMINATE: t('merchant.dialogs.detailResultTerminate')
  }
  return map[val] || val || '-'
}

function getResultTagType(val) {
  const map = { CONTINUE: 'warning', NEGOTIATE: '', SIGN: 'success', TERMINATE: 'danger' }
  return map[val] || 'info'
}

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}
</script>

<style scoped>
.negotiation-detail-dialog :deep(.el-dialog__body) {
  padding: 12px 20px;
}
.detail-card {
  margin-bottom: 12px;
}
.detail-card:last-child {
  margin-bottom: 0;
}
.detail-card :deep(.el-card__header) {
  padding: 8px 16px;
  background: var(--bg-section);
  border-bottom: 1px solid var(--border-light);
}
.detail-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.group-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}
.text-content {
  white-space: pre-wrap;
  line-height: 1.6;
  color: var(--text-regular);
}
</style>
