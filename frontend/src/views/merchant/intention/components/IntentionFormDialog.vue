<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.intentionFormTitle')"
    width="700px"
    top="5vh"
    append-to-body
    class="intention-form-dialog"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <!-- 铺位选择区域 -->
      <div class="asset-select-section">
        <div class="form-section-title" style="margin-top: 0;">{{ t('merchant.dialogs.selectShop') }}</div>
        <el-form-item :label="t('merchant.dialogs.shopLabel')" prop="assetIds">
          <el-select
            v-model="formData.assetIds"
            multiple
            filterable
            collapse-tags
            collapse-tags-tooltip
            :placeholder="t('merchant.dialogs.shopPlaceholder')"
            :teleported="false"
            style="width: 100%"
          >
            <el-option
              v-for="shop in normalizedShopOptions"
              :key="shop.id"
              :label="shop._displayLabel"
              :value="shop.id"
              :disabled="shop._disabled"
            >
              <div class="shop-option" v-if="!isStandaloneMode">
                <span class="shop-status-dot" :style="{ background: shop.layerColor || '#DCDFE6' }"></span>
                <span class="shop-option-name">{{ shop._displayName }}</span>
                <span class="shop-option-meta">
                  {{ shop.area ? shop.area + '㎡' : '' }}
                  <el-tag :type="getShopTagType(shop)" size="small">{{ getShopProgressLabel(shop) }}</el-tag>
                </span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <div class="asset-select-tip" v-if="formData.assetIds.length > 1">
          {{ t('merchant.dialogs.batchTip', { count: formData.assetIds.length }) }}
        </div>
      </div>

      <!-- 分组1: 商户信息 -->
      <div class="form-section-title">{{ t('merchant.dialogs.merchantInfo') }}</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.merchantLabel')" prop="merchantId">
            <div style="display: flex; gap: 8px; width: 100%">
              <el-select
                v-model="formData.merchantId"
                :placeholder="t('merchant.dialogs.merchantPlaceholder')"
                filterable
                :teleported="false"
                style="flex: 1"
                :loading="loadingMerchants"
              >
                <el-option
                  v-for="merchant in merchantOptions"
                  :key="merchant.id"
                  :label="merchant.merchantName || merchant.name"
                  :value="merchant.id"
                />
              </el-select>
              <el-button
                v-if="userStore.hasPermission('merchant:info:create')"
                type="primary"
                :icon="Plus"
                @click="quickMerchantVisible = true"
              />
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.brandLabel')">
            <el-select
              v-model="formData.brandId"
              :placeholder="t('merchant.dialogs.brandPlaceholder')"
              filterable
              clearable
              :teleported="false"
              style="width: 100%"
              :loading="loadingBrands"
            >
              <el-option
                v-for="brand in brandOptions"
                :key="brand.id"
                :label="brand.brandName"
                :value="brand.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.signCompanyLabel')">
            <el-input v-model="formData.signCompany" :placeholder="t('merchant.dialogs.signCompanyPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <!-- 意向日期 -->
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.intention.intentionDate')" prop="intentionDate">
            <el-date-picker
              v-model="formData.intentionDate"
              type="date"
              value-format="YYYY-MM-DD"
              :placeholder="t('merchant.intention.intentionDatePlaceholder')"
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.intention.expiryDate')">
            <el-date-picker
              v-model="formData.expiryDate"
              type="date"
              value-format="YYYY-MM-DD"
              :placeholder="t('merchant.intention.expiryDatePlaceholder')"
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组2: 租赁条款 -->
      <div class="form-section-title">{{ t('merchant.dialogs.leaseTerms') }}</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.proposedRent')" prop="proposedRent">
            <el-input-number
              v-model="formData.proposedRent"
              :min="0"
              :precision="2"
              controls-position="right"
              :placeholder="t('merchant.contract.unitYuanPerSqmMonth')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.rentCalculation')">
            <el-select v-model="formData.rentCalculation" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.dialogs.rentFixed')" value="FIXED" />
              <el-option :label="t('merchant.dialogs.rentCommission')" value="COMMISSION" />
              <el-option :label="t('merchant.dialogs.rentGuaranteedHigher')" value="GUARANTEED_HIGHER" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.proposedArea')">
            <el-input-number
              v-model="formData.proposedArea"
              :min="0"
              :precision="2"
              controls-position="right"
              :placeholder="t('merchant.contract.unitSqm')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.managementFee')">
            <el-input-number
              v-model="formData.managementFee"
              :min="0"
              :precision="2"
              controls-position="right"
              :placeholder="t('merchant.contract.unitYuanPerSqmMonth')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12" v-if="formData.rentCalculation === 'COMMISSION' || formData.rentCalculation === 'GUARANTEED_HIGHER'">
          <el-form-item :label="t('merchant.dialogs.commissionRate')">
            <el-input-number
              v-model="formData.commissionRate"
              :min="0"
              :max="100"
              :precision="2"
              controls-position="right"
              placeholder="%"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12" v-if="formData.rentCalculation === 'GUARANTEED_HIGHER'">
          <el-form-item :label="t('merchant.dialogs.guaranteedAmount')">
            <el-input-number
              v-model="formData.guaranteedAmount"
              :min="0"
              :precision="2"
              controls-position="right"
              :placeholder="t('merchant.contract.unitYuanPerMonth')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组3: 合同期限 -->
      <div class="form-section-title">{{ t('merchant.dialogs.contractPeriod') }}</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.startDate')">
            <el-date-picker
              v-model="formData.proposedStartDate"
              type="date"
              :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
              :teleported="false"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.endDate')">
            <el-date-picker
              v-model="formData.proposedEndDate"
              type="date"
              :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
              :teleported="false"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.rentFreePeriod')">
            <el-input-number
              v-model="formData.rentFreePeriod"
              :min="0"
              :max="36"
              controls-position="right"
              :placeholder="t('merchant.contract.unitMonth')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.annualIncreaseRate')">
            <el-input-number
              v-model="formData.annualIncreaseRate"
              :min="0"
              :max="100"
              :precision="2"
              controls-position="right"
              placeholder="%"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组4: 费用信息 -->
      <div class="form-section-title">{{ t('merchant.dialogs.feeInfo') }}</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.depositAmount')">
            <el-input-number
              v-model="formData.depositAmount"
              :min="0"
              :precision="2"
              controls-position="right"
              :placeholder="t('merchant.contract.unitYuan')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.paymentMethod')">
            <el-select v-model="formData.paymentMethod" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.dialogs.payMonthly')" value="MONTHLY" />
              <el-option :label="t('merchant.dialogs.payQuarterly')" value="QUARTERLY" />
              <el-option :label="t('merchant.dialogs.payYearly')" value="YEARLY" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.intentionDepositStatus')">
            <el-select v-model="formData.intentionDepositStatus" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.dialogs.depositUnpaid')" value="UNPAID" />
              <el-option :label="t('merchant.dialogs.depositPaid')" value="PAID" />
              <el-option :label="t('merchant.dialogs.depositRefunded')" value="REFUNDED" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.depositPaidAmount')">
            <el-input-number
              v-model="formData.depositPaidAmount"
              :min="0"
              :precision="2"
              controls-position="right"
              :placeholder="t('merchant.contract.unitYuan')"
              style="width: 100%"
              :disabled="formData.intentionDepositStatus === 'UNPAID'"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组5: 其他 -->
      <div class="form-section-title">{{ t('merchant.dialogs.otherInfo') }}</div>
      <el-form-item :label="t('merchant.dialogs.businessPlanLabel')">
        <el-input
          v-model="formData.businessPlan"
          type="textarea"
          :rows="2"
          :placeholder="t('merchant.dialogs.businessPlanPlaceholder')"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.dialogs.specialRequirements')">
        <el-input
          v-model="formData.specialRequirements"
          type="textarea"
          :rows="2"
          :placeholder="t('merchant.dialogs.specialRequirementsPlaceholder')"
        />
      </el-form-item>
      <el-form-item :label="t('common.remark')">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="2"
          :placeholder="t('common.remarkPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>

  <!-- 快速新建商户二级弹窗 -->
  <QuickMerchantDialog
    v-model="quickMerchantVisible"
    @success="handleMerchantCreated"
  />
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Plus } from '@element-plus/icons-vue'
import { quickCreateIntention, batchCreateIntention } from '@/api/merchant/workbench'
import { createIntention, getIntentionById } from '@/api/merchant/intention'
import { getMerchantList } from '@/api/merchant/info'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useMerchantWorkbenchStore } from '@/stores/merchantWorkbench'
import QuickMerchantDialog from '@/views/merchant/workbench/components/dialogs/QuickMerchantDialog.vue'

const { t } = useI18n()

const userStore = useUserStore()
const workbenchStore = useMerchantWorkbenchStore()

const props = defineProps({
  modelValue: Boolean,
  assetDetail: {
    type: Object,
    default: null
  },
  intentionId: {
    type: [String, Number],
    default: null
  },
  /** 外部传入铺位列表（独立模式）；为 null 时使用工作台 store 的楼层铺位 */
  shopList: {
    type: Array,
    default: null
  },
  /** 从洽谈记录预填充数据 */
  negotiationData: {
    type: Object,
    default: null
    // 结构: { id, merchantId, merchantName, brandId, brandName, assetId, assetName }
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

/** 是否独立模式（从意向管理页调用，而非工作台） */
const isStandaloneMode = computed(() => props.shopList !== null)

const formRef = ref()
const submitting = ref(false)
const loadingMerchants = ref(false)
const loadingBrands = ref(false)
const merchantOptions = ref([])
const brandOptions = ref([])
const quickMerchantVisible = ref(false)

// ==================== 铺位选项 ====================

/** 标准化铺位选项，兼容两种数据格式 */
const normalizedShopOptions = computed(() => {
  const list = props.shopList ?? (workbenchStore.floorAssets || [])
  return list.map(shop => {
    const name = shop.shopName || shop.name || shop.code || ''
    const areaStr = shop.area ? ` (${shop.area}㎡)` : ''
    return {
      ...shop,
      _displayName: name,
      _displayLabel: name + areaStr,
      _disabled: shop.status === 'RENTED' || shop.status === 'MAINTENANCE'
    }
  })
})

// ==================== 铺位状态标签（工作台模式） ====================

const getShopProgressLabel = (shop) => {
  if (shop.status === 'RENTED') return t('merchant.dialogs.progressRented')
  if (shop.intentionStatus === 'CONVERTED') return t('merchant.dialogs.progressSigned')
  if (shop.intentionStatus === 'ACTIVE') return t('merchant.dialogs.progressIntention')
  if (shop.negotiationCount > 0) return t('merchant.dialogs.progressNegotiating')
  if (shop.status === 'RESERVED') return t('merchant.dialogs.progressReserved')
  if (shop.status === 'MAINTENANCE') return t('merchant.dialogs.progressMaintenance')
  return t('merchant.dialogs.progressVacant')
}

const getShopTagType = (shop) => {
  if (shop.status === 'RENTED') return 'success'
  if (shop.intentionStatus === 'CONVERTED') return 'primary'
  if (shop.intentionStatus === 'ACTIVE') return 'warning'
  if (shop.negotiationCount > 0) return 'warning'
  if (shop.status === 'RESERVED') return 'info'
  if (shop.status === 'MAINTENANCE') return 'danger'
  return 'info'
}

// ==================== 快速新建商户 ====================

const handleMerchantCreated = (merchant) => {
  if (merchant) {
    merchantOptions.value.unshift(merchant)
    formData.value.merchantId = merchant.id
  }
}

// ==================== 表单数据 ====================

const initFormData = () => ({
  assetIds: [],
  merchantId: null,
  brandId: null,
  signCompany: '',
  intentionDate: null,
  expiryDate: null,
  proposedRent: null,
  proposedArea: null,
  rentCalculation: 'FIXED',
  managementFee: null,
  commissionRate: null,
  guaranteedAmount: null,
  proposedStartDate: null,
  proposedEndDate: null,
  rentFreePeriod: 0,
  annualIncreaseRate: null,
  depositAmount: null,
  paymentMethod: 'MONTHLY',
  intentionDepositStatus: 'UNPAID',
  depositPaidAmount: null,
  businessPlan: '',
  specialRequirements: '',
  remark: ''
})

const formData = ref(initFormData())

const rules = {
  assetIds: [{ required: true, type: 'array', min: 1, message: () => t('merchant.dialogs.shopRequired'), trigger: 'change' }],
  merchantId: [{ required: true, message: () => t('merchant.dialogs.merchantRequired'), trigger: 'change' }],
  proposedRent: [{ required: true, message: () => t('merchant.dialogs.proposedRentRequired'), trigger: 'blur' }]
}

// ==================== 数据加载 ====================

const loadMerchants = async () => {
  loadingMerchants.value = true
  try {
    const res = await getMerchantList()
    merchantOptions.value = res.data || []
  } catch (e) {
    console.error('加载商户列表失败:', e)
  } finally {
    loadingMerchants.value = false
  }
}

const loadBrands = async () => {
  loadingBrands.value = true
  try {
    const { default: request } = await import('@/utils/request')
    const res = await request({ url: '/merchant/brand/scene/INTENTION', method: 'get' })
    brandOptions.value = res.data || []
  } catch (e) {
    console.error('加载品牌列表失败:', e)
    brandOptions.value = []
  } finally {
    loadingBrands.value = false
  }
}

// ==================== 表单操作 ====================

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    const { assetIds, ...restData } = formData.value

    if (isStandaloneMode.value) {
      // 独立模式：逐个铺位调用标准创建接口
      let successCount = 0
      let errorCount = 0
      for (const assetId of assetIds) {
        try {
          await createIntention({ assetId, assetType: 'SHOP', ...restData })
          successCount++
        } catch (e) {
          errorCount++
        }
      }
      if (successCount > 0) {
        const msg = successCount > 1
          ? t('merchant.dialogs.intentionBatchCreateSuccess', { count: successCount })
          : t('merchant.dialogs.intentionCreateSuccess')
        ElMessage.success(msg)
      }
      if (errorCount > 0) {
        ElMessage.warning(t('merchant.intention.createPartialFailed', { count: errorCount }))
      }
      if (successCount > 0) {
        emit('success')
        handleClose()
      }
    } else {
      // 工作台模式：走工作台专用接口
      if (assetIds.length === 1) {
        await quickCreateIntention({ assetId: assetIds[0], ...restData })
      } else {
        await batchCreateIntention({ assetIds, ...restData })
      }
      const count = assetIds.length
      ElMessage.success(count > 1 ? t('merchant.dialogs.intentionBatchCreateSuccess', { count }) : t('merchant.dialogs.intentionCreateSuccess'))
      emit('success')
      handleClose()
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('merchant.dialogs.intentionCreateFailed'))
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = initFormData()
  formRef.value?.clearValidate()
}

// ==================== 弹窗打开时初始化 ====================

watch(visible, async (val) => {
  if (val) {
    resetForm()
    loadMerchants()
    loadBrands()

    // 编辑模式：加载意向详情
    if (props.intentionId) {
      try {
        const res = await getIntentionById(props.intentionId)
        const data = res.data
        if (data) {
          formData.value = {
            assetIds: data.assetId ? [data.assetId] : [],
            merchantId: data.merchantId,
            brandId: data.brandId,
            signCompany: data.signCompany || '',
            intentionDate: data.intentionDate || null,
            expiryDate: data.expiryDate || null,
            proposedRent: data.proposedRent,
            proposedArea: data.proposedArea,
            rentCalculation: data.rentCalculation || 'FIXED',
            managementFee: data.managementFee,
            commissionRate: data.commissionRate,
            guaranteedAmount: data.guaranteedAmount,
            proposedStartDate: data.proposedStartDate,
            proposedEndDate: data.proposedEndDate,
            rentFreePeriod: data.rentFreePeriod || 0,
            annualIncreaseRate: data.annualIncreaseRate,
            depositAmount: data.depositAmount,
            paymentMethod: data.paymentMethod || 'MONTHLY',
            intentionDepositStatus: data.intentionDepositStatus || 'UNPAID',
            depositPaidAmount: data.depositPaidAmount,
            businessPlan: data.businessPlan || '',
            specialRequirements: data.specialRequirements || '',
            remark: data.remark || ''
          }
        }
      } catch (e) {
        console.error('加载意向详情失败:', e)
        ElMessage.error(t('merchant.dialogs.intentionCreateFailed'))
        visible.value = false
      }
      return
    }

    // 从洽谈记录预填充
    if (props.negotiationData) {
      const neg = props.negotiationData
      if (neg.assetId) {
        formData.value.assetIds = [neg.assetId]
      }
      if (neg.merchantId) {
        formData.value.merchantId = neg.merchantId
      }
      if (neg.brandId) {
        formData.value.brandId = neg.brandId
      }
      // 同时从 assetDetail 填充政策信息（租金、面积、物业费）
      const detail = props.assetDetail
      if (detail) {
        if (detail.standardRent != null) {
          formData.value.proposedRent = Number(detail.standardRent)
        }
        if (detail.managementFee != null) {
          formData.value.managementFee = Number(detail.managementFee)
        }
        if (detail.area != null) {
          formData.value.proposedArea = Number(detail.area)
        }
      }
    } else {
      // 新增模式：从 assetDetail 预填充（工作台场景）
      const detail = props.assetDetail
      if (detail) {
        if (detail.id) {
          formData.value.assetIds = [detail.id]
        }
        if (detail.standardRent != null) {
          formData.value.proposedRent = Number(detail.standardRent)
        }
        if (detail.managementFee != null) {
          formData.value.managementFee = Number(detail.managementFee)
        }
        if (detail.area != null) {
          formData.value.proposedArea = Number(detail.area)
        }
      }
    }
  }
})
</script>

<style scoped lang="scss">
.asset-select-section {
  margin-bottom: 8px;

  .asset-select-tip {
    padding: 6px 12px;
    margin-top: 4px;
    background: #fdf6ec;
    border: 1px solid #faecd8;
    border-radius: 4px;
    font-size: 12px;
    color: #e6a23c;
  }
}

.shop-option {
  display: flex;
  align-items: center;
  width: 100%;

  .shop-status-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
    margin-right: 8px;
  }

  .shop-option-name {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .shop-option-meta {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 6px;
    margin-left: 8px;
    color: #909399;
    font-size: 12px;
  }
}

.form-section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding: 8px 0;
  margin: 12px 0 8px;
  border-bottom: 1px solid #ebeef5;

  &:first-child {
    margin-top: 0;
  }
}
</style>

<style lang="scss">
.intention-form-dialog .el-dialog__body {
  max-height: calc(90vh - 120px);
  overflow-y: auto;
}
</style>
