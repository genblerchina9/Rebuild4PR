<template>
  <div class="rent-terms">
    <!-- 区块1: 计租方式 -->
    <div class="section-title">{{ t('merchant.contract.rentCalculation') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.rentCalculation')" prop="rentCalculation">
          <el-select
            v-if="isEditing"
            v-model="formData.rentCalculation"
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
          >
            <el-option :label="t('merchant.contract.rentFixed')" value="FIXED" />
            <el-option :label="t('merchant.contract.rentCommission')" value="COMMISSION" />
            <el-option :label="t('merchant.contract.rentGuaranteedHigher')" value="GUARANTEED_HIGHER" />
          </el-select>
          <span v-else>{{ rentCalculationLabel }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块2: 租金标准 -->
    <div class="section-title">{{ t('merchant.contract.rentStandard') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.standardRent')">
          <el-input-number
            v-model="formData.standardRent"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitYuanPerSqmMonth') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12" v-if="formData.rentCalculation === 'COMMISSION' || formData.rentCalculation === 'GUARANTEED_HIGHER'">
        <el-form-item :label="t('merchant.contract.commissionRate')">
          <el-input-number
            v-model="formData.commissionRate"
            :disabled="!isEditing"
            :min="0"
            :max="100"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitPercent') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12" v-if="formData.rentCalculation === 'GUARANTEED_HIGHER'">
        <el-form-item :label="t('merchant.contract.guaranteedAmount')">
          <el-input-number
            v-model="formData.guaranteedAmount"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitYuanPerMonth') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.managementFee')">
          <el-input-number
            v-model="formData.managementFee"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitYuanPerSqmMonth') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.promotionFund')">
          <el-input-number
            v-model="formData.promotionFund"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitYuanPerMonth') }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块3: 免租与递增 -->
    <div class="section-title">{{ t('merchant.contract.freeRentAndIncrease') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.rentFreePeriod')">
          <el-input-number
            v-model="formData.rentFreePeriod"
            :disabled="!isEditing"
            :min="0"
            :max="36"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitMonth') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.operationFreePeriod')">
          <el-input-number
            v-model="formData.operationFreePeriod"
            :disabled="!isEditing"
            :min="0"
            :max="36"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitMonth') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.annualIncreaseRate')">
          <el-input-number
            v-model="formData.annualIncreaseRate"
            :disabled="!isEditing"
            :min="0"
            :max="100"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitPercent') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.increaseCycle')">
          <el-input-number
            v-model="formData.increaseCycle"
            :disabled="!isEditing"
            :min="1"
            :max="10"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitYear') }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块4: 保证金与付款 -->
    <div class="section-title">{{ t('merchant.contract.depositAndPayment') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.deposit')">
          <el-input-number
            v-model="formData.depositAmount"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitYuan') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.depositMonths')">
          <el-input-number
            v-model="formData.depositMonths"
            :disabled="!isEditing"
            :min="0"
            :max="12"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitMonth') }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.paymentMethod')">
          <el-select
            v-if="isEditing"
            v-model="formData.paymentMethod"
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
          >
            <el-option :label="t('merchant.contract.paymentMonthly')" value="MONTHLY" />
            <el-option :label="t('merchant.contract.paymentQuarterly')" value="QUARTERLY" />
            <el-option :label="t('merchant.contract.paymentSemiAnnual')" value="SEMI_ANNUAL" />
            <el-option :label="t('merchant.contract.paymentYearly')" value="YEARLY" />
          </el-select>
          <span v-else>{{ paymentMethodLabel }}</span>
        </el-form-item>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false }
})

// 只读模式下的显示文本
const rentCalculationLabel = computed(() => {
  const map = {
    FIXED: t('merchant.contract.rentFixed'),
    COMMISSION: t('merchant.contract.rentCommission'),
    GUARANTEED_HIGHER: t('merchant.contract.rentGuaranteedHigher')
  }
  return map[props.formData.rentCalculation] || props.formData.rentCalculation || '-'
})

const paymentMethodLabel = computed(() => {
  const map = {
    MONTHLY: t('merchant.contract.paymentMonthly'),
    QUARTERLY: t('merchant.contract.paymentQuarterly'),
    SEMI_ANNUAL: t('merchant.contract.paymentSemiAnnual'),
    YEARLY: t('merchant.contract.paymentYearly')
  }
  return map[props.formData.paymentMethod] || props.formData.paymentMethod || '-'
})
</script>

<style scoped lang="scss">
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}
.unit-text {
  margin-left: 8px;
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
