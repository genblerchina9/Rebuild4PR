<template>
  <el-dialog
    :title="t('merchant.policy.assetPolicyTitle')"
    v-model="visible"
    width="1000px"
    top="4vh"
    append-to-body
    @close="handleClose"
    class="policy-dialog"
  >
    <el-scrollbar max-height="78vh">
      <!-- 资源信息（只读） -->
      <div class="section-block info-block">
        <div class="section-title">{{ t('merchant.policy.assetInfo') }}</div>
        <el-descriptions :column="3" border size="small" class="compact-desc">
          <el-descriptions-item :label="t('merchant.policy.assetCode')">{{ assetCode || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.assetName')">{{ assetName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.buildingFloor')">
            <span v-if="form.assetBuildingName || form.assetFloorName">
              {{ form.assetBuildingName || '' }}{{ form.assetBuildingName && form.assetFloorName ? ' / ' : '' }}{{ form.assetFloorName || '' }}
            </span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.areaSqm')">{{ form.assetArea != null ? form.assetArea : '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.shopType')">{{ formatShopType(form.assetShopType) }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.assetStatus')">{{ formatAssetStatus(form.assetStatus) }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.parentPolicyLabel')">{{ parentPolicy.policyName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.policy.baseRent')">
            {{ parentPolicy.standardRent != null ? parentPolicy.standardRent + ' ' + t('merchant.policy.unitYuanPerSqmMonth') : '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <el-form ref="formRef" :model="form" label-width="90px" :disabled="loading" class="compact-form">
        <!-- 租金策略 -->
        <div class="section-block">
          <div class="section-title">{{ t('merchant.policy.rentStrategy') }}</div>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.rentCalculation')" prop="rentCalculation">
                <el-select v-model="form.rentCalculation" :placeholder="t('merchant.common.pleaseSelect')" clearable :teleported="false" style="width: 100%">
                  <el-option :label="t('merchant.policy.rentFixed')" value="FIXED" />
                  <el-option :label="t('merchant.policy.rentCommission')" value="COMMISSION" />
                  <el-option :label="t('merchant.policy.rentGuaranteedHigher')" value="GUARANTEED_HIGHER" />
                  <el-option :label="t('merchant.policy.rentFixedPlusExcess')" value="FIXED_PLUS_EXCESS" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.standardRent')" prop="standardRent">
                <el-input-number v-model="form.standardRent" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.managementFee')" prop="managementFee">
                <el-input-number v-model="form.managementFee" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.minRent')" prop="minRent">
                <el-input-number v-model="form.minRent" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.maxRent')" prop="maxRent">
                <el-input-number v-model="form.maxRent" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuanPerSqmMonth') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.promotionFund')" prop="promotionFund">
                <el-input-number v-model="form.promotionFund" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuanPerMonth') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.commissionRate')" prop="commissionRate">
                <el-input-number v-model="form.commissionRate" :min="0" :max="100" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitPercent') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.guaranteedAmount')" prop="guaranteedAmount">
                <el-input-number v-model="form.guaranteedAmount" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuanPerMonth') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.excessThreshold')" prop="excessThreshold">
                <el-input-number v-model="form.excessThreshold" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuanPerMonth') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 合同与优惠 -->
        <div class="section-block">
          <div class="section-title">{{ t('merchant.policy.contractAndIncentive') }}</div>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.minLeaseYears')" prop="minLeaseYears">
                <el-input-number v-model="form.minLeaseYears" :min="1" :controls="false" placeholder="1" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYear') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.maxLeaseYears')" prop="maxLeaseYears">
                <el-input-number v-model="form.maxLeaseYears" :min="1" :controls="false" placeholder="10" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYear') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.paymentMethod')" prop="paymentMethod">
                <el-select v-model="form.paymentMethod" :placeholder="t('merchant.common.pleaseSelect')" clearable :teleported="false" style="width: 100%">
                  <el-option :label="t('merchant.policy.paymentMonthly')" value="MONTHLY" />
                  <el-option :label="t('merchant.policy.paymentQuarterly')" value="QUARTERLY" />
                  <el-option :label="t('merchant.policy.paymentSemiAnnual')" value="SEMI_ANNUAL" />
                  <el-option :label="t('merchant.policy.paymentYearly')" value="YEARLY" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.depositMonths')" prop="depositMonths">
                <el-input-number v-model="form.depositMonths" :min="0" :controls="false" placeholder="3" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.rentFree')" prop="rentFreePeriod">
                <el-input-number v-model="form.rentFreePeriod" :min="0" :controls="false" placeholder="0" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.operationFree')" prop="operationFreePeriod">
                <el-input-number v-model="form.operationFreePeriod" :min="0" :controls="false" placeholder="0" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.decorationPeriod')" prop="decorationPeriod">
                <el-input-number v-model="form.decorationPeriod" :min="0" :controls="false" placeholder="0" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitMonth') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.decorationSubsidy')" prop="decorationSubsidy">
                <el-input-number v-model="form.decorationSubsidy" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYuan') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.annualIncreaseRate')" prop="annualIncreaseRate">
                <el-input-number v-model="form.annualIncreaseRate" :min="0" :max="100" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitPercent') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.policy.increaseCycle')" prop="increaseCycle">
                <el-input-number v-model="form.increaseCycle" :min="1" :controls="false" placeholder="1" style="width: 100%" />
                <span class="field-unit">{{ t('merchant.policy.unitYear') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 专项配置（动态字段组） -->
        <template v-if="activeFieldGroups.length > 0">
          <DynamicFieldGroup
            v-for="group in activeFieldGroups"
            :key="group.key"
            :group="group"
            :formModel="form"
          />
        </template>
      </el-form>
    </el-scrollbar>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ t('common.save') }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import DynamicFieldGroup from './DynamicFieldGroup.vue'
import { getFieldGroupsByKeys, getExtAttrFields } from '../config/fieldGroups.js'
import { getAssetTypeList } from '@/api/base/assetType'
import { updatePolicy, getPolicyById } from '@/api/merchant/policy'

const { t } = useI18n()

function formatShopType(type) {
  const map = {
    RETAIL: t('merchant.policy.shopTypeRetail'),
    FOOD: t('merchant.policy.shopTypeFood'),
    ENTERTAINMENT: t('merchant.policy.shopTypeEntertainment'),
    SERVICE: t('merchant.policy.shopTypeService')
  }
  return type ? (map[type] || type) : '-'
}

function formatAssetStatus(status) {
  const map = {
    AVAILABLE: t('merchant.policy.assetStatusAvailable'),
    RENTED: t('merchant.policy.assetStatusRented'),
    MAINTENANCE: t('merchant.policy.assetStatusMaintenance'),
    RESERVED: t('merchant.policy.assetStatusReserved')
  }
  return status ? (map[status] || status) : '-'
}

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  policyId: { type: [Number, String], default: null },
  parentPolicy: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
const assetTypeList = ref([])
const currentAssetType = ref(null)

const form = ref({})

// 从 assetInfo 解析编号和名称
const assetCode = computed(() => {
  const info = form.value.assetInfo
  return info ? info.split(' ')[0] : ''
})
const assetName = computed(() => {
  const info = form.value.assetInfo
  return info ? info.split(' ').slice(1).join(' ') : ''
})

// 当前激活的字段组（排除已在上方固定显示的组）
const activeFieldGroups = computed(() => {
  if (!currentAssetType.value || !currentAssetType.value.policyFieldGroups) return []
  try {
    const keys = typeof currentAssetType.value.policyFieldGroups === 'string'
      ? JSON.parse(currentAssetType.value.policyFieldGroups)
      : currentAssetType.value.policyFieldGroups
    const manualGroups = ['basic', 'rent', 'rent_simple', 'management', 'lease_term', 'lease_term_simple', 'incentive', 'incentive_simple', 'increment']
    return getFieldGroupsByKeys(keys).filter(g => !manualGroups.includes(g.key))
  } catch {
    return []
  }
})

// 监听弹窗打开
watch(() => props.modelValue, async (val) => {
  if (val && props.policyId) {
    await loadAssetTypes()
    await loadPolicyData(props.policyId)
  }
}, { immediate: true })

async function loadAssetTypes() {
  try {
    const res = await getAssetTypeList()
    assetTypeList.value = res.data || []
  } catch (e) {
    console.error('加载资源类型失败', e)
  }
}

async function loadPolicyData(id) {
  loading.value = true
  try {
    const res = await getPolicyById(id)
    const data = res.data
    // 展平 extAttributes
    if (data.extAttributes) {
      try {
        const ext = typeof data.extAttributes === 'string' ? JSON.parse(data.extAttributes) : data.extAttributes
        Object.assign(data, ext)
      } catch { /* ignore */ }
    }
    form.value = { ...data }

    // 找到对应的资源类型
    if (data.assetTypeId) {
      currentAssetType.value = assetTypeList.value.find(t => t.id === data.assetTypeId) || null
    }
  } catch (e) {
    ElMessage.error(t('merchant.policy.loadDetailFailed'))
    console.error(e)
  } finally {
    loading.value = false
  }
}

async function handleSubmit() {
  if (!formRef.value) {
    ElMessage.warning(t('merchant.policy.formNotReady'))
    return
  }

  try {
    await formRef.value.validate()
  } catch {
    ElMessage.warning(t('merchant.policy.checkRequired'))
    return
  }

  submitting.value = true
  try {
    const submitData = { ...form.value }

    // 收集 extAttr 字段
    const extAttrFields = getExtAttrFields(activeFieldGroups.value)
    if (extAttrFields.length > 0) {
      const extObj = {}
      for (const key of extAttrFields) {
        if (submitData[key] != null && submitData[key] !== '') {
          extObj[key] = submitData[key]
        }
        delete submitData[key]
      }
      submitData.extAttributes = Object.keys(extObj).length > 0 ? JSON.stringify(extObj) : null
    }

    // 清理非持久化字段
    delete submitData.assetTypeName
    delete submitData.orgName
    delete submitData.businessTypeName
    delete submitData.assetInfo
    delete submitData.parentPolicyName
    delete submitData.assetArea
    delete submitData.assetFloorName
    delete submitData.assetBuildingName
    delete submitData.assetShopType
    delete submitData.assetStatus

    await updatePolicy(submitData)
    ElMessage.success(t('common.saveSuccess'))
    emit('success')
    handleClose()
  } catch (e) {
    ElMessage.error(t('merchant.policy.saveFailed'))
    console.error(e)
  } finally {
    submitting.value = false
  }
}

function handleClose() {
  visible.value = false
  form.value = {}
  currentAssetType.value = null
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}
</script>

<style scoped>
/* 弹窗内部减少 padding */
.policy-dialog :deep(.el-dialog__body) {
  padding: 12px 20px;
}

/* 紧凑表单 */
.compact-form :deep(.el-form-item) {
  margin-bottom: 14px;
}
.compact-form :deep(.el-form-item__label) {
  font-size: 13px;
  padding-right: 8px;
}

/* 分区块 */
.section-block {
  margin-bottom: 8px;
  padding: 12px 16px 2px;
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: 4px;
}
.info-block {
  padding-bottom: 12px;
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

/* 紧凑 descriptions */
.compact-desc :deep(.el-descriptions__label) {
  width: 80px;
  font-size: 13px;
}
.compact-desc :deep(.el-descriptions__content) {
  font-size: 13px;
}

.field-unit {
  font-size: 12px;
  color: var(--text-secondary);
  margin-left: 4px;
  white-space: nowrap;
}
.dialog-footer {
  text-align: right;
}
</style>
