<template>
  <el-dialog
    :title="isEdit ? t('merchant.policy.editPolicy') : t('merchant.policy.addPolicy')"
    v-model="visible"
    width="1000px"
    top="4vh"
    append-to-body
    :before-close="handleBeforeClose"
    class="policy-dialog"
  >
    <el-form ref="formRef" :model="form" label-width="90px" :disabled="loading" class="compact-form">
      <el-tabs v-model="activeTab" type="border-card">
        <!-- Tab 1: 基本政策 -->
        <el-tab-pane :label="t('merchant.policy.tabBasicPolicy')" name="basic">
          <el-scrollbar max-height="62vh" class="tab-scroll">
            <!-- 核心信息 -->
            <div class="section-block">
              <div class="section-title">{{ t('merchant.policy.coreInfo') }}</div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item :label="t('merchant.policy.project')" prop="orgId" :rules="[{ required: true, message: () => t('merchant.policy.projectRequired'), trigger: 'change' }]">
                    <el-select v-model="form.orgId" :placeholder="t('merchant.policy.projectPlaceholder')" filterable :teleported="false" style="width: 100%">
                      <el-option v-for="org in orgList" :key="org.id" :label="org.orgName" :value="org.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item :label="t('merchant.policy.year')" prop="year" :rules="[{ required: true, message: () => t('merchant.policy.yearRequired'), trigger: 'change' }]">
                    <el-date-picker v-model="yearProxy" type="year" :placeholder="t('merchant.policy.yearPlaceholder')" value-format="YYYY" :teleported="false" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item :label="t('merchant.policy.policyName')" prop="policyName" :rules="[{ required: true, message: () => t('merchant.policy.policyNameRequired'), trigger: 'blur' }]">
                    <el-input v-model="form.policyName" :placeholder="t('merchant.policy.policyNamePlaceholder')" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item :label="t('merchant.policy.policyType')" prop="policyType">
                    <el-select v-model="form.policyType" :placeholder="t('merchant.common.pleaseSelect')" :teleported="false" style="width: 100%">
                      <el-option :label="t('merchant.policy.policyTypeRent')" value="RENT" />
                      <el-option :label="t('merchant.policy.policyTypePromotion')" value="PROMOTION" />
                      <el-option :label="t('merchant.policy.policyTypeOther')" value="OTHER" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item :label="t('merchant.policy.effectiveDate')" prop="effectiveDate">
                    <el-date-picker v-model="form.effectiveDate" type="date" value-format="YYYY-MM-DD" :placeholder="t('merchant.common.pleaseSelect')" :teleported="false" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item :label="t('merchant.policy.expiryDate')" prop="expiryDate">
                    <el-date-picker v-model="form.expiryDate" type="date" value-format="YYYY-MM-DD" :placeholder="t('merchant.common.pleaseSelect')" :teleported="false" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item :label="t('common.status')" prop="status">
                    <el-select v-model="form.status" :teleported="false" style="width: 100%">
                      <el-option :label="t('merchant.policy.statusEnabled')" :value="1" />
                      <el-option :label="t('merchant.policy.statusDisabled')" :value="0" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="16">
                  <el-form-item :label="t('common.remark')" prop="remark">
                    <el-input v-model="form.remark" :placeholder="t('common.remarkPlaceholder')" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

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
                  <el-form-item :label="t('merchant.policy.paymentCycle')" prop="paymentMethod">
                    <el-select v-model="form.paymentMethod" :placeholder="t('merchant.common.pleaseSelect')" clearable :teleported="false" style="width: 100%">
                      <el-option v-for="item in paymentMethodList" :key="item.id" :label="item.methodName" :value="item.methodCode" />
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
          </el-scrollbar>
        </el-tab-pane>

        <!-- Tab 2: 专项配置 -->
        <el-tab-pane name="special">
          <template #label>
            <span>
              {{ t('merchant.policy.specialConfig') }}
              <el-tag v-if="form.assetTypeId" size="small" type="success" style="margin-left: 6px">{{ currentAssetTypeName }}</el-tag>
            </span>
          </template>
          <el-scrollbar max-height="62vh" class="tab-scroll">
            <el-alert
              :title="t('merchant.policy.specialConfigTip')"
              type="info"
              show-icon
              :closable="false"
              style="margin-bottom: 16px"
            />

            <!-- 资产类型选择 -->
            <div class="section-block">
              <div class="section-title">{{ t('merchant.policy.assetTypeLabel') }}</div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item :label="t('merchant.policy.assetTypeLabel')" prop="assetTypeId">
                    <el-select
                      v-model="form.assetTypeId"
                      :placeholder="t('merchant.policy.assetTypePlaceholder')"
                      clearable
                      :teleported="false"
                      style="width: 100%"
                      @change="handleAssetTypeChange"
                    >
                      <el-option v-for="item in assetTypeList" :key="item.id" :label="item.typeName" :value="item.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8" v-if="form.assetTypeId">
                  <el-button type="danger" plain size="small" @click="clearSpecialConfig" style="margin-top: 32px">
                    {{ t('merchant.policy.clearSpecialConfig') }}
                  </el-button>
                </el-col>
              </el-row>
            </div>

            <!-- 动态字段组 -->
            <template v-if="activeFieldGroups.length > 0">
              <DynamicFieldGroup
                v-for="group in activeFieldGroups"
                :key="group.key"
                :group="group"
                :formModel="form"
              />
            </template>
            <el-empty v-else-if="!form.assetTypeId" :description="t('merchant.policy.selectAssetTypeFirst')" :image-size="80" />
          </el-scrollbar>
        </el-tab-pane>
      </el-tabs>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleCancel">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ t('common.save') }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import DynamicFieldGroup from './DynamicFieldGroup.vue'
import { getFieldGroupsByKeys, getExtAttrFields } from '../config/fieldGroups.js'
import { getAssetTypeList } from '@/api/base/assetType'
import { getOrgsForSelect } from '@/api/organization'
import { createPolicy, updatePolicy, getPolicyById } from '@/api/merchant/policy'
import { paymentMethodApi } from '@/api/system/paymentMethod'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  policyId: { type: [Number, String], default: null }
})

const { t } = useI18n()

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const isEdit = computed(() => !!props.policyId)

const formRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
const assetTypeList = ref([])
const orgList = ref([])
const paymentMethodList = ref([])
const currentAssetType = ref(null)
const activeTab = ref('basic')

// 年度代理：el-date-picker 绑定字符串，form.year 存整数
const yearProxy = computed({
  get: () => form.value.year ? String(form.value.year) : null,
  set: (val) => { form.value.year = val ? parseInt(val) : null }
})

// 表单数据
const form = ref(createEmptyForm())

// 当前选中的资产类型名称
const currentAssetTypeName = computed(() => {
  if (!form.value.assetTypeId) return ''
  const found = assetTypeList.value.find(item => item.id === form.value.assetTypeId)
  return found ? found.typeName : ''
})

// 专项配置是否有数据（用于关闭拦截）
const hasSpecialConfigData = computed(() => {
  if (!form.value.assetTypeId) return false
  return activeFieldGroups.value.some(group =>
    group.fields.some(field => {
      const val = form.value[field.prop]
      if (val == null || val === '') return false
      if (typeof val === 'number' && val === 0) return false
      return true
    })
  )
})

// 当前激活的字段组（去掉已在表单中手动展示的字段组）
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

function createEmptyForm() {
  return {
    id: null,
    orgId: null,
    year: null,
    policyName: null,
    assetTypeId: null,
    policyType: 'RENT',
    businessTypeId: null,
    effectiveDate: null,
    expiryDate: null,
    status: 1,
    sortOrder: 0,
    remark: null,
    // 租金
    rentCalculation: null,
    standardRent: null,
    minRent: null,
    maxRent: null,
    commissionRate: null,
    guaranteedAmount: null,
    excessThreshold: null,
    // 管理
    managementFee: null,
    promotionFund: null,
    // 期限
    minLeaseYears: null,
    maxLeaseYears: null,
    paymentMethod: null,
    depositMonths: null,
    // 优惠
    rentFreePeriod: null,
    operationFreePeriod: null,
    decorationPeriod: null,
    decorationSubsidy: null,
    // 递增
    annualIncreaseRate: null,
    increaseCycle: null,
    // 系数
    floorCoefficient: null,
    positionCoefficient: null,
    rentAreaType: null,
    // 品牌
    brandLevelRequirement: null,
    preferredBrands: null,
    alternativeBrands: null,
    // 经营
    minTurnover: null,
    minEfficiency: null,
    exclusivityClause: null,
    operationHours: null,
    // 布局
    layoutRequirements: null,
    otherConditions: null,
    // 计费
    billingCycle: null,
    minRentalPeriod: null,
    maxRentalPeriod: null,
    // 扩展属性
    extAttributes: null,
    industryRestriction: null,
    priorityRules: null,
    allowedCategories: null,
    safetyRequirements: null,
    usagePermission: null,
    restrictions: null
  }
}

// 监听弹窗打开
watch(() => props.modelValue, async (val) => {
  if (val) {
    activeTab.value = 'basic'
    await Promise.all([loadAssetTypes(), loadOrgs(), loadPaymentMethods()])
    if (props.policyId) {
      await loadPolicyData(props.policyId)
    } else {
      form.value = createEmptyForm()
    }
  }
}, { immediate: true })

async function loadOrgs() {
  try {
    const res = await getOrgsForSelect()
    orgList.value = (res.data || []).filter(org => org.orgLevel === 2)
    if (!form.value.orgId && orgList.value.length === 1) {
      form.value.orgId = orgList.value[0].id
    }
  } catch (e) {
    console.error('加载项目列表失败', e)
  }
}

async function loadAssetTypes() {
  try {
    const res = await getAssetTypeList()
    assetTypeList.value = res.data || []
  } catch (e) {
    console.error('加载资源类型失败', e)
  }
}

async function loadPaymentMethods() {
  try {
    const res = await paymentMethodApi.getList()
    paymentMethodList.value = (res.data || []).filter(item => item.status === 1)
  } catch (e) {
    console.error('加载付款周期失败', e)
  }
}

async function loadPolicyData(id) {
  loading.value = true
  try {
    const res = await getPolicyById(id)
    const data = res.data
    if (data.extAttributes) {
      try {
        const ext = typeof data.extAttributes === 'string' ? JSON.parse(data.extAttributes) : data.extAttributes
        Object.assign(data, ext)
      } catch { /* ignore */ }
    }
    form.value = { ...createEmptyForm(), ...data }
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

function handleAssetTypeChange(assetTypeId) {
  currentAssetType.value = assetTypeId
    ? assetTypeList.value.find(t => t.id === assetTypeId) || null
    : null
}

function clearSpecialConfig() {
  // 清除资产类型和专项配置的所有字段
  const keepFields = ['id', 'orgId', 'year', 'policyName', 'policyType', 'businessTypeId',
    'effectiveDate', 'expiryDate', 'status', 'sortOrder', 'remark',
    'rentCalculation', 'standardRent', 'minRent', 'maxRent', 'commissionRate',
    'guaranteedAmount', 'excessThreshold', 'managementFee', 'promotionFund',
    'minLeaseYears', 'maxLeaseYears', 'paymentMethod', 'depositMonths',
    'rentFreePeriod', 'operationFreePeriod', 'decorationPeriod', 'decorationSubsidy',
    'annualIncreaseRate', 'increaseCycle']
  const empty = createEmptyForm()
  for (const key of Object.keys(form.value)) {
    if (!keepFields.includes(key)) {
      form.value[key] = empty[key]
    }
  }
  form.value.assetTypeId = null
  currentAssetType.value = null
}

// 关闭前拦截：专项配置有数据时提示确认
function handleBeforeClose(done) {
  if (activeTab.value === 'special' && hasSpecialConfigData.value) {
    ElMessageBox.confirm(
      t('merchant.policy.specialConfigUnsavedTip'),
      t('merchant.policy.closeConfirm'),
      { type: 'warning', confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel') }
    ).then(() => {
      done()
      resetForm()
    }).catch(() => {})
  } else {
    done()
    resetForm()
  }
}

function handleCancel() {
  if (activeTab.value === 'special' && hasSpecialConfigData.value) {
    ElMessageBox.confirm(
      t('merchant.policy.specialConfigUnsavedTip'),
      t('merchant.policy.closeConfirm'),
      { type: 'warning', confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel') }
    ).then(() => {
      visible.value = false
      resetForm()
    }).catch(() => {})
  } else {
    visible.value = false
    resetForm()
  }
}

function resetForm() {
  form.value = createEmptyForm()
  currentAssetType.value = null
  activeTab.value = 'basic'
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

async function handleSubmit() {
  if (!formRef.value) {
    ElMessage.warning(t('merchant.policy.formNotReady'))
    return
  }

  try {
    await formRef.value.validate()
  } catch (err) {
    // 如果验证失败且当前在专项配置tab，切换回基本政策tab
    activeTab.value = 'basic'
    ElMessage.warning(t('merchant.policy.checkRequired'))
    return
  }

  submitting.value = true
  try {
    const submitData = { ...form.value }

    // 收集 extAttr 字段到 extAttributes JSON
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

    // 清理非 extAttr 的展平字段
    const allExtKeys = ['industryRestriction', 'priorityRules', 'allowedCategories', 'safetyRequirements', 'usagePermission', 'restrictions']
    for (const key of allExtKeys) {
      if (!extAttrFields.includes(key)) {
        delete submitData[key]
      }
    }

    if (isEdit.value) {
      await updatePolicy(submitData)
      ElMessage.success(t('common.updateSuccess'))
    } else {
      await createPolicy(submitData)
      ElMessage.success(t('common.addSuccess'))
    }
    emit('success')
    visible.value = false
    resetForm()
  } catch (e) {
    ElMessage.error(isEdit.value ? t('merchant.policy.editFailed') : t('merchant.policy.addFailed'))
    console.error(e)
  } finally {
    submitting.value = false
  }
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

/* Tab 内容滚动 */
.tab-scroll {
  padding-right: 4px;
}

/* 分区块 */
.section-block {
  margin-bottom: 8px;
  padding: 12px 16px 2px;
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: 4px;
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  gap: 10px;
}
.section-tip {
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: normal;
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
