<template>
  <el-dialog
    :title="t('merchant.policy.policyDetail')"
    v-model="visible"
    width="900px"
    top="4vh"
    append-to-body
    destroy-on-close
    class="policy-detail-dialog"
  >
    <el-scrollbar max-height="80vh">
    <div v-loading="loading">
      <!-- 基本信息 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">{{ t('merchant.policy.sectionBasicInfo') }}</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.policy.policyName')">{{ detail.policyName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.policyType')">{{ getPolicyTypeLabel(detail.policyType) }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.effectiveDate')">{{ detail.effectiveDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.expiryDate')">{{ detail.expiryDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.status')">
            <el-tag :type="detail.status === 1 ? 'success' : 'danger'" size="small" v-if="detail.status != null">
              {{ detail.status === 1 ? t('merchant.policy.statusEnabled') : t('merchant.policy.statusDisabled') }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.year')">{{ detail.year || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.remark')" :span="2">{{ detail.remark || '-' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 关联铺位 -->
      <el-card shadow="never" class="detail-card" v-if="detail.assetInfo">
        <template #header>
          <span class="group-title">{{ t('merchant.policy.sectionAssetInfo') }}</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.policy.shopLabel')">{{ detail.assetInfo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.areaLabel')">
            <span v-if="detail.assetArea">{{ detail.assetArea }} {{ t('merchant.policy.unitSqm') }}</span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.buildingLabel')">{{ detail.assetBuildingName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.floorLabel')">{{ detail.assetFloorName || '-' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 租金策略 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">{{ t('merchant.policy.sectionRentStrategy') }}</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.policy.rentCalculation')">{{ getRentCalcLabel(detail.rentCalculation) }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.standardRent')">
            <span v-if="detail.standardRent != null">{{ detail.standardRent }} <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.minRent')">
            <span v-if="detail.minRent != null">{{ detail.minRent }} <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.maxRent')">
            <span v-if="detail.maxRent != null">{{ detail.maxRent }} <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.managementFeeLabel')">
            <span v-if="detail.managementFee != null">{{ detail.managementFee }} <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.promotionFund')">
            <span v-if="detail.promotionFund != null">{{ detail.promotionFund }} <span class="field-unit">{{ t('merchant.policy.unitYuanPerMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.commissionRate')">
            <span v-if="detail.commissionRate != null">{{ detail.commissionRate }} <span class="field-unit">{{ t('merchant.policy.unitPercent') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.guaranteedAmount')">
            <span v-if="detail.guaranteedAmount != null">{{ detail.guaranteedAmount }} <span class="field-unit">{{ t('merchant.policy.unitYuanPerMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 合同与优惠 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">{{ t('merchant.policy.sectionContractIncentive') }}</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.policy.minLeaseYearsLabel')">
            <span v-if="detail.minLeaseYears != null">{{ detail.minLeaseYears }} <span class="field-unit">{{ t('merchant.policy.unitYear') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.maxLeaseYearsLabel')">
            <span v-if="detail.maxLeaseYears != null">{{ detail.maxLeaseYears }} <span class="field-unit">{{ t('merchant.policy.unitYear') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.paymentMethod')">{{ getPaymentLabel(detail.paymentMethod) }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.depositMonthsLabel')">
            <span v-if="detail.depositMonths != null">{{ detail.depositMonths }} <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.rentFreePeriod')">
            <span v-if="detail.rentFreePeriod != null">{{ detail.rentFreePeriod }} <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.operationFreePeriod')">
            <span v-if="detail.operationFreePeriod != null">{{ detail.operationFreePeriod }} <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.decorationPeriod')">
            <span v-if="detail.decorationPeriod != null">{{ detail.decorationPeriod }} <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.decorationSubsidy')">
            <span v-if="detail.decorationSubsidy != null">{{ detail.decorationSubsidy }} <span class="field-unit">{{ t('merchant.policy.unitYuan') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.annualIncreaseRate')">
            <span v-if="detail.annualIncreaseRate != null">{{ detail.annualIncreaseRate }} <span class="field-unit">{{ t('merchant.policy.unitPercent') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.increaseCycle')">
            <span v-if="detail.increaseCycle != null">{{ detail.increaseCycle }} <span class="field-unit">{{ t('merchant.policy.unitYear') }}</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 系统信息 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">{{ t('merchant.policy.sectionSystemInfo') }}</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.policy.createdBy')">{{ detail.createBy || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.updatedBy')">{{ detail.updateBy || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.updateTime')">{{ formatDateTime(detail.updateTime) }}</el-descriptions-item>
        </el-descriptions>
      </el-card>
    </div>
    </el-scrollbar>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getPolicyById } from '@/api/merchant/policy'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  policyId: { type: [Number, String], default: null }
})

const { t } = useI18n()

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const detail = ref({})

watch(() => props.modelValue, async (val) => {
  if (val && props.policyId) {
    await loadDetail(props.policyId)
  }
}, { immediate: true })

async function loadDetail(id) {
  loading.value = true
  try {
    const res = await getPolicyById(id)
    detail.value = res.data || {}
  } catch (e) {
    ElMessage.error(t('merchant.policy.loadDetailFailed'))
    console.error(e)
  } finally {
    loading.value = false
  }
}

function getPolicyTypeLabel(val) {
  const map = {
    RENT: t('merchant.policy.policyTypeRent'),
    PROMOTION: t('merchant.policy.policyTypePromotion'),
    OTHER: t('merchant.policy.policyTypeOther')
  }
  return map[val] || val || '-'
}

function getRentCalcLabel(val) {
  const map = {
    FIXED: t('merchant.policy.rentFixed'),
    COMMISSION: t('merchant.policy.rentCommission'),
    GUARANTEED_HIGHER: t('merchant.policy.rentGuaranteedHigher'),
    FIXED_PLUS_EXCESS: t('merchant.policy.rentFixedPlusExcess')
  }
  return map[val] || val || '-'
}

function getPaymentLabel(val) {
  const map = {
    MONTHLY: t('merchant.policy.paymentMonthly'),
    QUARTERLY: t('merchant.policy.paymentQuarterly'),
    SEMI_ANNUAL: t('merchant.policy.paymentSemiAnnual'),
    YEARLY: t('merchant.policy.paymentYearly')
  }
  return map[val] || val || '-'
}

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}
</script>

<style scoped>
.policy-detail-dialog :deep(.el-dialog__body) {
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
.field-unit {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
