<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.negotiationFormTitle')"
    width="750px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    class="negotiation-wb-form-dialog"
    @close="handleClose"
  >
    <!-- 当前铺位信息 -->
    <div class="asset-info-bar" v-if="assetDetail">
      <span class="asset-info-label">{{ t('merchant.dialogs.currentShop') }}</span>
      <el-divider direction="vertical" />
      <span>{{ assetDetail.name || assetDetail.code || '-' }}</span>
      <template v-if="assetDetail.area">
        <el-divider direction="vertical" />
        <span>{{ assetDetail.area }}㎡</span>
      </template>
      <template v-if="assetDetail.floorName">
        <el-divider direction="vertical" />
        <span>{{ assetDetail.floorName }}</span>
      </template>
    </div>

    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="120px"
    >
      <!-- 基本信息 -->
      <el-row :gutter="20">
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
            <div style="display: flex; gap: 8px; width: 100%">
              <el-select
                v-model="formData.brandIds"
                :placeholder="t('merchant.dialogs.brandPlaceholder')"
                filterable
                clearable
                multiple
                collapse-tags
                collapse-tags-tooltip
                :teleported="false"
                style="flex: 1"
                :loading="loadingBrands"
              >
                <el-option
                  v-for="brand in brandOptions"
                  :key="brand.id"
                  :label="brand.brandName"
                  :value="brand.id"
                />
              </el-select>
              <el-button
                v-if="userStore.hasPermission('merchant:brand:create')"
                type="primary"
                :icon="Plus"
                @click="quickBrandVisible = true"
              />
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.negotiationType')" prop="negotiationType">
            <el-select v-model="formData.negotiationType" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false" @change="handleTypeChange">
              <el-option :label="t('merchant.dialogs.negotiationTypeFace')" value="FACE_TO_FACE" />
              <el-option :label="t('merchant.dialogs.negotiationTypePhone')" value="PHONE" />
              <el-option :label="t('merchant.dialogs.negotiationTypeWechat')" value="WECHAT" />
              <el-option :label="t('merchant.dialogs.negotiationTypeEmail')" value="EMAIL" />
              <el-option :label="t('merchant.dialogs.negotiationTypeOther')" value="OTHER" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.negotiationDate')" prop="negotiationDate">
            <el-date-picker
              v-model="formData.negotiationDate"
              type="datetime"
              :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
              :teleported="false"
              style="width: 100%"
              value-format="YYYY-MM-DDTHH:mm:ss"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('merchant.negotiation.round')">
            <el-select v-model="formData.negotiationRound" :placeholder="t('merchant.negotiation.roundPlaceholder')" clearable style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.negotiation.roundFirst')" value="FIRST" />
              <el-option :label="t('merchant.negotiation.roundSecond')" value="SECOND" />
              <el-option :label="t('merchant.negotiation.roundFinal')" value="FINAL" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.negotiation.locationType')">
            <el-select v-model="formData.locationType" :placeholder="t('merchant.negotiation.locationTypePlaceholder')" clearable style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.negotiation.locationTypeOnSite')" value="ON_SITE" />
              <el-option :label="t('merchant.negotiation.locationTypeMeetingRoom')" value="MEETING_ROOM" />
              <el-option :label="t('merchant.negotiation.locationTypeOther')" value="OTHER" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('merchant.dialogs.negotiationContent')" prop="negotiationContent">
        <el-input
          v-model="formData.negotiationContent"
          type="textarea"
          :rows="3"
          :placeholder="t('merchant.dialogs.negotiationContentPlaceholder')"
        />
      </el-form-item>

      <!-- 带看信息 -->
      <div class="viewing-section" v-if="showViewingSection">
        <div class="viewing-section-header">
          <span class="viewing-section-title">{{ t('merchant.negotiation.sectionViewing') }}</span>
          <el-switch v-if="!isVisitType" v-model="viewingEnabled" size="small" style="margin-left: 8px;" />
        </div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.viewingShops')">
              <el-select v-model="formData.viewingAssetIds" :placeholder="t('merchant.negotiation.viewingShopsPlaceholder')" filterable clearable multiple collapse-tags collapse-tags-tooltip style="width: 100%" :teleported="false" :loading="loadingShops">
                <el-option v-for="shop in shopOptions" :key="shop.id" :label="shop.shopName" :value="shop.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.viewingResult')">
              <el-select v-model="formData.viewingResult" :placeholder="t('merchant.negotiation.viewingResultPlaceholder')" clearable style="width: 100%" :teleported="false">
                <el-option :label="t('merchant.negotiation.viewingResultVeryInterested')" value="VERY_INTERESTED" />
                <el-option :label="t('merchant.negotiation.viewingResultGeneral')" value="GENERAL" />
                <el-option :label="t('merchant.negotiation.viewingResultNotInterested')" value="NOT_INTERESTED" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.viewingPerson')">
              <el-input v-model="formData.viewingPerson" :placeholder="t('merchant.negotiation.viewingPersonPlaceholder')" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.viewingCount')">
              <el-input-number v-model="formData.viewingCount" :min="1" :max="99" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('merchant.negotiation.viewingRemark')">
          <el-input v-model="formData.viewingRemark" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.viewingRemarkPlaceholder')" />
        </el-form-item>
      </div>

      <!-- 结果与后续 -->
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.negotiationResult')">
            <el-select v-model="formData.negotiationResult" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.dialogs.resultPending')" value="PENDING" />
              <el-option :label="t('merchant.dialogs.resultInterested')" value="INTERESTED" />
              <el-option :label="t('merchant.dialogs.resultNotInterested')" value="NOT_INTERESTED" />
              <el-option :label="t('merchant.dialogs.resultReached')" value="REACHED" />
              <el-option :label="t('merchant.dialogs.resultNone')" value="NONE" />
              <el-option :label="t('merchant.dialogs.resultPreliminary')" value="PRELIMINARY" />
              <el-option :label="t('merchant.dialogs.resultFull')" value="FULL" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.nextFollowDate')">
            <el-date-picker
              v-model="formData.nextFollowDate"
              type="date"
              :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
              :teleported="false"
              style="width: 100%"
              value-format="YYYY-MM-DD"
            />
          </el-form-item>
        </el-col>
      </el-row>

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

  <!-- 快速新建商户弹窗 -->
  <QuickMerchantDialog
    v-model="quickMerchantVisible"
    @success="handleMerchantCreated"
  />

  <!-- 快速新建品牌弹窗 -->
  <QuickBrandDialog
    v-model="quickBrandVisible"
    @success="handleBrandCreated"
  />
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Plus } from '@element-plus/icons-vue'
import { createNegotiation } from '@/api/merchant/negotiation'
import { getMerchantList, getMerchantBrands } from '@/api/merchant/info'
import { getShopsWithPolicy } from '@/api/asset/shop'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import QuickMerchantDialog from './QuickMerchantDialog.vue'
import QuickBrandDialog from './QuickBrandDialog.vue'

const { t } = useI18n()

const userStore = useUserStore()

const props = defineProps({
  modelValue: Boolean,
  assetDetail: {
    type: Object,
    default: null
  }
})

const assetId = computed(() => props.assetDetail?.id)

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)
const loadingMerchants = ref(false)
const loadingBrands = ref(false)
const loadingShops = ref(false)
const merchantOptions = ref([])
const brandOptions = ref([])
const shopOptions = ref([])
const quickMerchantVisible = ref(false)
const quickBrandVisible = ref(false)
const viewingEnabled = ref(false)

const isVisitType = computed(() => formData.value.negotiationType === 'FACE_TO_FACE')
const showViewingSection = computed(() => isVisitType.value || viewingEnabled.value)

const handleMerchantCreated = async (merchant) => {
  await loadMerchants()
  if (merchant && merchant.id) {
    formData.value.merchantId = merchant.id
  }
}

const handleBrandCreated = async (brand) => {
  await loadBrands()
  if (brand && brand.id) {
    formData.value.brandIds.push(brand.id)
  }
}

const handleTypeChange = (val) => {
  if (val !== 'FACE_TO_FACE') {
    viewingEnabled.value = false
  }
}

const formData = ref({
  merchantId: null,
  brandIds: [],
  negotiationType: 'FACE_TO_FACE',
  negotiationDate: null,
  negotiationRound: null,
  locationType: null,
  viewingAssetIds: [],
  viewingResult: null,
  viewingPerson: null,
  viewingCount: 1,
  viewingRemark: null,
  negotiationContent: '',
  negotiationResult: 'PENDING',
  nextFollowDate: null,
  remark: ''
})

const rules = {
  merchantId: [{ required: true, message: () => t('merchant.dialogs.merchantRequired'), trigger: 'change' }],
  negotiationType: [{ required: true, message: () => t('merchant.dialogs.negotiationTypeRequired'), trigger: 'change' }],
  negotiationDate: [{ required: true, message: () => t('merchant.dialogs.negotiationDateRequired'), trigger: 'change' }],
  negotiationContent: [{ required: true, message: () => t('merchant.dialogs.negotiationContentRequired'), trigger: 'blur' }]
}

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
    const res = await request({ url: '/merchant/brand/scene/NEGOTIATION', method: 'get' })
    brandOptions.value = res.data || []
  } catch (e) {
    console.error('加载品牌列表失败:', e)
    brandOptions.value = []
  } finally {
    loadingBrands.value = false
  }
}

// 根据商户ID加载关联品牌
const loadBrandsByMerchant = async (merchantId) => {
  if (!merchantId) {
    formData.value.brandIds = []
    brandOptions.value = []
    return
  }
  loadingBrands.value = true
  try {
    const res = await getMerchantBrands(merchantId)
    const brandIds = res.data || []

    if (brandIds.length === 1) {
      // 只有一个品牌时自动带出
      formData.value.brandIds = [brandIds[0]]
      // 同时加载品牌列表供其他场景使用
      await loadBrands()
    } else if (brandIds.length > 1) {
      // 多个品牌时加载全部品牌列表供用户手动选择
      await loadBrands()
    } else {
      // 没有关联品牌，加载全部品牌列表
      await loadBrands()
    }
  } catch (e) {
    console.error('加载商户关联品牌失败:', e)
    await loadBrands()
  } finally {
    loadingBrands.value = false
  }
}

// 监听商户变化，自动带出品牌
watch(() => formData.value.merchantId, (newMerchantId) => {
  if (newMerchantId) {
    loadBrandsByMerchant(newMerchantId)
  }
})

const loadShops = async () => {
  loadingShops.value = true
  try {
    const res = await getShopsWithPolicy()
    shopOptions.value = res.data || []
  } catch (e) {
    console.error('加载铺位列表失败:', e)
    shopOptions.value = []
  } finally {
    loadingShops.value = false
  }
}

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    const submitData = {
      assetId: assetId.value,
      ...formData.value
    }
    // 后端 brandId 存储逗号分隔的多品牌ID
    if (submitData.brandIds && submitData.brandIds.length > 0) {
      submitData.brandId = submitData.brandIds.join(',')
    }
    delete submitData.brandIds
    // viewingAssetIds 数组转 JSON
    if (Array.isArray(submitData.viewingAssetIds)) {
      submitData.viewingAssetIds = submitData.viewingAssetIds.length > 0
        ? JSON.stringify(submitData.viewingAssetIds)
        : null
    }
    // 确保字段名与后端一致
    submitData.result = submitData.negotiationResult || 'PENDING'
    delete submitData.negotiationResult
    submitData.status = 1
    if (!submitData.agreementStatus) {
      submitData.agreementStatus = 'NONE'
    }

    await createNegotiation(submitData)

    ElMessage.success(t('merchant.dialogs.negotiationCreateSuccess'))
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('merchant.dialogs.negotiationCreateFailed'))
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    merchantId: null,
    brandIds: [],
    negotiationType: 'FACE_TO_FACE',
    negotiationDate: null,
    negotiationRound: null,
    locationType: null,
    viewingAssetIds: [],
    viewingResult: null,
    viewingPerson: null,
    viewingCount: 1,
    viewingRemark: null,
    negotiationContent: '',
    negotiationResult: 'PENDING',
    nextFollowDate: null,
    remark: ''
  }
  viewingEnabled.value = false
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
    loadMerchants()
    loadBrands()
    loadShops()
    // 如果当前有铺位信息，默认带看当前铺位
    if (assetId.value) {
      formData.value.viewingAssetIds = [assetId.value]
    }
  }
})
</script>

<style scoped lang="scss">
.asset-info-bar {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 10px 16px;
  background: var(--bg-info-light);
  border: 1px solid var(--primary-light);
  border-radius: 4px;
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--primary);

  .asset-info-label {
    font-weight: 600;
  }
}
.viewing-section {
  margin-bottom: 16px;
  padding: 12px;
  border: 1px dashed var(--border-light);
  border-radius: 6px;
  background: var(--bg-page);
}
.viewing-section-header {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
}
.viewing-section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}
</style>

<style lang="scss">
.negotiation-wb-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
