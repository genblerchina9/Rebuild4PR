<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.negotiationFormTitle')"
    width="650px"
    append-to-body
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
      label-width="100px"
    >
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

      <el-form-item :label="t('merchant.dialogs.brandLabel')">
        <div style="display: flex; gap: 8px; width: 100%">
          <el-select
            v-model="formData.brandId"
            :placeholder="t('merchant.dialogs.brandPlaceholder')"
            filterable
            clearable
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

      <el-form-item :label="t('merchant.dialogs.negotiationType')" prop="negotiationType">
        <el-select v-model="formData.negotiationType" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
          <el-option :label="t('merchant.dialogs.negotiationTypePhone')" value="PHONE" />
          <el-option :label="t('merchant.dialogs.negotiationTypeFace')" value="FACE_TO_FACE" />
          <el-option :label="t('merchant.dialogs.negotiationTypeWechat')" value="WECHAT" />
          <el-option :label="t('merchant.dialogs.negotiationTypeEmail')" value="EMAIL" />
          <el-option :label="t('merchant.dialogs.negotiationTypeOther')" value="OTHER" />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('merchant.dialogs.negotiationDate')" prop="negotiationDate">
        <el-date-picker
          v-model="formData.negotiationDate"
          type="date"
          :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
          :teleported="false"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.dialogs.negotiationContent')" prop="negotiationContent">
        <el-input
          v-model="formData.negotiationContent"
          type="textarea"
          :rows="4"
          :placeholder="t('merchant.dialogs.negotiationContentPlaceholder')"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.dialogs.negotiationResult')">
        <el-select v-model="formData.negotiationResult" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
          <el-option :label="t('merchant.dialogs.resultPending')" value="PENDING" />
          <el-option :label="t('merchant.dialogs.resultInterested')" value="INTERESTED" />
          <el-option :label="t('merchant.dialogs.resultNotInterested')" value="NOT_INTERESTED" />
          <el-option :label="t('merchant.dialogs.resultReached')" value="REACHED" />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('merchant.dialogs.nextFollowDate')">
        <el-date-picker
          v-model="formData.nextFollowDate"
          type="date"
          :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
          :teleported="false"
          style="width: 100%"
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

  <!-- 快速新建品牌二级弹窗 -->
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
import { getMerchantList } from '@/api/merchant/info'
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
const merchantOptions = ref([])
const brandOptions = ref([])
const quickMerchantVisible = ref(false)
const quickBrandVisible = ref(false)

const handleMerchantCreated = (merchant) => {
  if (merchant) {
    merchantOptions.value.unshift(merchant)
    formData.value.merchantId = merchant.id
  }
}

const handleBrandCreated = (brand) => {
  if (brand) {
    brandOptions.value.unshift(brand)
    formData.value.brandId = brand.id
  }
}

const formData = ref({
  merchantId: null,
  brandId: null,
  negotiationType: 'FACE_TO_FACE',
  negotiationDate: new Date(),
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

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    await createNegotiation({
      assetId: assetId.value,
      ...formData.value
    })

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
    brandId: null,
    negotiationType: 'FACE_TO_FACE',
    negotiationDate: new Date(),
    negotiationContent: '',
    negotiationResult: 'PENDING',
    nextFollowDate: null,
    remark: ''
  }
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
    loadMerchants()
    loadBrands()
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
  border: 1px solid #b3d8ff;
  border-radius: 4px;
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--primary);

  .asset-info-label {
    font-weight: 600;
  }
}
</style>
