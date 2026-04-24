<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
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
            :disabled="isEdit"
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
          <el-form-item :label="t('merchant.dialogs.brandLabel')" prop="brandIds">
            <el-select
              v-model="formData.brandIds"
              :placeholder="t('merchant.dialogs.brandPlaceholder')"
              filterable
              clearable
              multiple
              collapse-tags
              collapse-tags-tooltip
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
      <div class="form-section-title">
        {{ t('merchant.dialogs.feeInfo') }}
        <el-button type="primary" link style="float: right; margin-top: -2px;" @click="handleAddFeeItem">
          <Plus :size="14" style="margin-right: 4px;" />
          {{ t('merchant.dialogs.addFeeItem') }}
        </el-button>
      </div>
      <div class="fee-list-wrapper">
        <div v-if="formData.feeItems.length === 0" class="fee-empty-tip">{{ t('merchant.dialogs.feeItemEmpty') }}</div>
        <div v-for="(row, $index) in formData.feeItems" :key="$index" class="fee-row">
          <el-row :gutter="8" align="middle">
            <el-col :span="8">
              <el-select
                v-model="row.feeItemId"
                :placeholder="t('merchant.dialogs.feeItemSelectPlaceholder')"
                :teleported="false"
                filterable
                style="width: 100%"
                size="small"
                @change="(val) => handleFeeItemChange(val, $index)"
              >
                <el-option
                  v-for="item in feeItemOptions"
                  :key="item.id"
                  :label="item.itemName"
                  :value="item.id"
                  :disabled="isFeeItemSelected(item.id, $index)"
                />
              </el-select>
            </el-col>
            <el-col :span="5">
              <el-input-number
                v-model="row.amount"
                :min="0"
                :precision="2"
                controls-position="right"
                :placeholder="t('merchant.dialogs.feeItemAmount')"
                style="width: 100%"
                size="small"
              />
            </el-col>
            <el-col :span="3" style="text-align: center; line-height: 24px;">
              <el-tag :type="row.isRefundable ? 'success' : 'info'" size="small">
                {{ row.isRefundable ? t('common.yes') : t('common.no') }}
              </el-tag>
            </el-col>
            <el-col :span="6">
              <el-input v-model="row.remark" :placeholder="t('common.remarkPlaceholder')" size="small" />
            </el-col>
            <el-col :span="2" style="text-align: center;">
              <el-button type="danger" link size="small" @click="handleRemoveFeeItem($index)">
                <Trash2 :size="14" />
              </el-button>
            </el-col>
          </el-row>
        </div>
        <div class="fee-total" v-if="formData.feeItems.length > 0">
          {{ t('merchant.dialogs.feeItemTotal') }}：<span class="fee-total-amount">¥ {{ feeTotalAmount }}</span>
        </div>
      </div>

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
import { Plus, Trash2 } from 'lucide-vue-next'
import { quickCreateIntention, batchCreateIntention } from '@/api/merchant/workbench'
import { createIntention, getIntentionById, updateIntention } from '@/api/merchant/intention'
import { getMerchantList } from '@/api/merchant/info'
import { getActiveFeeItems } from '@/api/system/feeItem'
import { saveFees, getConfiguredFees } from '@/api/merchant/intentionDeposit'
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

/** 是否编辑模式 */
const isEdit = computed(() => !!props.intentionId)

/** 弹窗标题 */
const dialogTitle = computed(() => {
  return isEdit.value ? t('merchant.dialogs.intentionEditTitle') : t('merchant.dialogs.intentionFormTitle')
})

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

const feeItemOptions = ref([])

const initFormData = () => ({
  intentionNo: '',
  assetIds: [],
  merchantId: null,
  brandIds: [],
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
  feeItems: [],
  businessPlan: '',
  specialRequirements: '',
  remark: ''
})

const formData = ref(initFormData())

const rules = {
  assetIds: [{ required: true, type: 'array', min: 1, message: () => t('merchant.dialogs.shopRequired'), trigger: 'change' }],
  merchantId: [{ required: true, message: () => t('merchant.dialogs.merchantRequired'), trigger: 'change' }],
  brandIds: [{ required: true, type: 'array', min: 1, message: () => t('merchant.dialogs.brandRequired'), trigger: 'change' }],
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

// ==================== 费用项操作 ====================

const loadFeeItems = async () => {
  try {
    var res = await getActiveFeeItems()
    feeItemOptions.value = res.data || []
    console.log('[IntentionFormDialog] feeItemOptions loaded:', feeItemOptions.value.length, feeItemOptions.value.map(i => i.itemName))
  } catch (e) {
    console.error('加载费用项列表失败:', e)
    feeItemOptions.value = []
  }
}

const feeTotalAmount = computed(() => {
  return formData.value.feeItems
    .reduce((sum, item) => sum + (Number(item.amount) || 0), 0)
    .toFixed(2)
})

const handleAddFeeItem = () => {
  formData.value.feeItems.push({
    feeItemId: null,
    feeItemName: '',
    amount: null,
    isRefundable: false,
    remark: '',
    sortOrder: formData.value.feeItems.length
  })
}

const handleRemoveFeeItem = (index) => {
  formData.value.feeItems.splice(index, 1)
}

const handleFeeItemChange = (feeItemId, index) => {
  var selected = feeItemOptions.value.find(item => item.id === feeItemId)
  if (selected) {
    var row = formData.value.feeItems[index]
    row.feeItemName = selected.itemName
    row.isRefundable = selected.isRefundable === 1
    if (selected.defaultValue && !row.amount) {
      row.amount = Number(selected.defaultValue)
    }
  }
}

const isFeeItemSelected = (feeItemId, currentIndex) => {
  return formData.value.feeItems.some((item, idx) => idx !== currentIndex && item.feeItemId === feeItemId)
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

    // 编辑模式
    if (isEdit.value) {
      const { assetIds, brandIds, feeItems, ...editRest } = restData
      const brandId = brandIds && brandIds.length > 0 ? brandIds.join(',') : null
      const assetId = assetIds && assetIds.length > 0 ? assetIds[0] : null
      await updateIntention({
        id: props.intentionId,
        assetId,
        assetType: 'SHOP',
        brandId,
        ...editRest
      })
      // 保存费用明细
      if (formData.value.feeItems && formData.value.feeItems.length > 0) {
        try {
          const fees = formData.value.feeItems.map((item, idx) => ({
            feeItemId: item.feeItemId,
            amount: item.amount,
            remark: item.remark || '',
            sortOrder: idx
          }))
          await saveFees(props.intentionId, fees)
        } catch (feeErr) {
          console.error('保存费用明细失败:', feeErr)
        }
      }
      ElMessage.success(t('merchant.dialogs.intentionEditSuccess'))
      emit('success')
      handleClose()
      return
    }

    if (isStandaloneMode.value) {
      // 独立模式：逐个铺位调用标准创建接口
      // 后端 brandId 存储逗号分隔的多品牌ID
      const { brandIds, ...standaloneRest } = restData
      const brandId = brandIds && brandIds.length > 0 ? brandIds.join(',') : null
      let successCount = 0
      let errorCount = 0
      for (const assetId of assetIds) {
        try {
          await createIntention({ assetId, assetType: 'SHOP', brandId, ...standaloneRest })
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
      // 后端 brandId 存储逗号分隔的多品牌ID
      const { brandIds, ...rest } = restData
      const brandId = brandIds && brandIds.length > 0 ? brandIds.join(',') : null
      if (assetIds.length === 1) {
        await quickCreateIntention({ assetId: assetIds[0], brandId, ...rest })
      } else {
        await batchCreateIntention({ assetIds, brandId, ...rest })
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
    await loadBrands()
    loadFeeItems()

    // 编辑模式：加载意向详情
    if (props.intentionId) {
      try {
        const res = await getIntentionById(props.intentionId)
        const data = res.data
        if (data) {
          formData.value = {
            intentionNo: data.intentionNo || '',
            assetIds: data.assetId ? [data.assetId] : [],
            merchantId: data.merchantId,
            brandIds: data.brandId ? String(data.brandId).split(',').filter(id => id) : [],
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
            feeItems: [],
            businessPlan: data.businessPlan || '',
            specialRequirements: data.specialRequirements || '',
            remark: data.remark || ''
          }
          // 加载已配置的费用明细
          try {
            var feeRes = await getConfiguredFees(props.intentionId)
            if (feeRes.data && feeRes.data.length > 0) {
              formData.value.feeItems = feeRes.data.map(function(fee) {
                return {
                  feeItemId: fee.feeItemId,
                  feeItemName: fee.feeItemName,
                  amount: fee.amount,
                  isRefundable: false,
                  remark: fee.remark || '',
                  sortOrder: fee.sortOrder || 0
                }
              })
            }
          } catch (feeErr) {
            console.error('加载意向费用明细失败:', feeErr)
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
        formData.value.brandIds = String(neg.brandId).split(',').filter(id => id)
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
    background: var(--bg-warning-light);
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
    color: var(--text-secondary);
    font-size: 12px;
  }
}

.form-section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 8px 0;
  margin: 12px 0 8px;
  border-bottom: 1px solid var(--border-light);
  overflow: hidden;

  &:first-child {
    margin-top: 0;
  }
}

.fee-list-wrapper {
  margin-bottom: 16px;

  .fee-row {
    margin-bottom: 8px;
    padding: 6px 4px;
    border-bottom: 1px solid var(--border-lighter);

    &:last-of-type {
      border-bottom: none;
    }
  }

  .fee-empty-tip {
    padding: 20px;
    text-align: center;
    color: var(--text-secondary);
    font-size: 13px;
    border: 1px dashed var(--border-light);
    border-radius: 4px;
  }

  .fee-total {
    text-align: right;
    padding: 8px 12px;
    font-size: 13px;
    color: var(--text-regular);

    .fee-total-amount {
      font-weight: 600;
      color: var(--el-color-primary);
      font-size: 15px;
    }
  }
}
</style>

<style lang="scss">
.intention-form-dialog .el-dialog__body {
  max-height: calc(90vh - 120px);
  overflow-y: auto;
}
</style>

<style lang="scss">
.fee-item-popper {
  z-index: 10000 !important;
}
</style>
