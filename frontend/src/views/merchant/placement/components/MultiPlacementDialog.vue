<template>
  <el-dialog
    :title="t('merchant.placement.multiAssignTitle')"
    :model-value="modelValue"
    :before-close="handleClose"
    width="680px"
    top="8vh"
    append-to-body
    destroy-on-close
    class="multi-placement-dialog"
    @update:model-value="$emit('update:modelValue', $event)"
  >
    <el-form ref="formRef" :model="formData" :rules="formRules" label-width="110px">
      <!-- 铺位信息 -->
      <div class="shop-info-section">
        <div class="section-title">{{ t('merchant.placement.shopInfo') }}</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">{{ t('merchant.placement.shopCode') }}:</span>
              <span class="info-value">{{ shopInfo?.shopCode || '-' }}</span>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">{{ t('merchant.placement.shopName') }}:</span>
              <span class="info-value">{{ shopInfo?.shopName || '-' }}</span>
            </div>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">{{ t('merchant.placement.area') }}:</span>
              <span class="info-value">{{ shopInfo?.area || '-' }} m²</span>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">{{ t('merchant.placement.businessType') }}:</span>
              <!-- 如果铺位有规划业态，显示文本；否则显示下拉选择 -->
              <template v-if="shopInfo?.plannedBusinessTypeId">
                <span class="info-value">{{ shopInfo?.plannedBusinessTypeName || '-' }}</span>
              </template>
              <template v-else>
                <el-select
                  v-model="selectedBusinessTypeId"
                  :placeholder="t('merchant.placement.selectBusinessType')"
                  style="width: 160px"
                  :teleported="false"
                  filterable
                  size="small"
                >
                  <el-option
                    v-for="item in businessTypeOptions"
                    :key="item.id"
                    :label="item.typeName"
                    :value="item.id"
                  />
                </el-select>
              </template>
            </div>
          </el-col>
        </el-row>
      </div>

      <!-- 已有落位品牌 -->
      <div v-if="existingPlacements.length > 0" class="existing-section">
        <div class="section-title">{{ t('merchant.placement.existingBrands') }}</div>
        <div v-for="item in existingPlacements" :key="item.id" class="existing-item">
          <el-row :gutter="8" align="middle">
            <el-col :span="3">
              <el-tag
                :type="item.placementType === 'PRIMARY' ? 'success' : item.placementType === 'SECONDARY' ? 'primary' : 'info'"
                class="brand-tag"
              >
                {{ item.placementType === 'PRIMARY' ? t('merchant.placement.preferred') : item.placementType === 'SECONDARY' ? t('merchant.placement.secondary') : t('merchant.placement.alternative') }}
              </el-tag>
            </el-col>
            <el-col :span="12">
              <span class="existing-brand-name">
                {{ item.brandName || '-' }}
                <el-tag v-if="item.brandLevel" size="small" type="warning" style="margin-left: 4px;">{{ item.brandLevel }}</el-tag>
              </span>
            </el-col>
            <el-col :span="9">
              <span class="existing-rent" v-if="item.proposedRent != null">{{ item.proposedRent }} {{ t('merchant.placement.unitYuan') }}</span>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 落位品牌 -->
      <div class="brand-section">
        <div class="section-title">{{ existingPlacements.length > 0 ? t('merchant.placement.addMoreBrands') : t('merchant.placement.placementBrands') }}</div>

        <!-- 首选 -->
        <div class="brand-option">
          <el-row :gutter="8" align="middle">
            <el-col :span="3">
              <el-tag type="success" class="brand-tag">{{ t('merchant.placement.preferred') }}</el-tag>
            </el-col>
            <el-col :span="12">
              <el-form-item label-width="0" prop="preferred.brandId">
                <el-select
                  v-model="formData.preferred.brandId"
                  :placeholder="t('merchant.placement.selectBrand')"
                  style="width: 100%"
                  :teleported="false"
                  filterable
                  clearable
                  :loading="brandLoading"
                  @change="handleBrandChange('preferred', $event)"
                >
                  <el-option
                    v-for="item in brandOptions"
                    :key="item.id"
                    :label="`${item.brandName}${item.brandLevel ? ' [' + item.brandLevel + ']' : ''}`"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="9">
              <el-input-number
                v-model="formData.preferred.proposedRent"
                :min="0"
                :precision="2"
                :placeholder="t('merchant.placement.proposedRent')"
                style="width: 100%"
                controls-position="right"
              />
            </el-col>
          </el-row>
          <el-row v-if="formData.preferred.brandId" :gutter="8">
            <el-col :offset="3" :span="21">
              <div class="brand-extra">
                <span class="extra-label">{{ t('merchant.placement.merchant') }}:</span>
                <el-select
                  v-model="formData.preferred.merchantId"
                  :placeholder="t('merchant.placement.selectMerchant')"
                  style="width: 200px"
                  :teleported="false"
                  filterable
                  clearable
                  size="small"
                >
                  <el-option
                    v-for="item in merchantOptions"
                    :key="item.id"
                    :label="item.merchantName"
                    :value="item.id"
                  />
                </el-select>
              </div>
            </el-col>
          </el-row>
        </div>

        <!-- 次选 -->
        <div class="brand-option">
          <el-row :gutter="8" align="middle">
            <el-col :span="3">
              <el-tag type="primary" class="brand-tag">{{ t('merchant.placement.secondary') }}</el-tag>
            </el-col>
            <el-col :span="12">
              <el-form-item label-width="0">
                <el-select
                  v-model="formData.secondary.brandId"
                  :placeholder="t('merchant.placement.selectBrand')"
                  style="width: 100%"
                  :teleported="false"
                  filterable
                  clearable
                  :loading="brandLoading"
                  @change="handleBrandChange('secondary', $event)"
                >
                  <el-option
                    v-for="item in brandOptions"
                    :key="item.id"
                    :label="`${item.brandName}${item.brandLevel ? ' [' + item.brandLevel + ']' : ''}`"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="9">
              <el-input-number
                v-model="formData.secondary.proposedRent"
                :min="0"
                :precision="2"
                :placeholder="t('merchant.placement.proposedRent')"
                style="width: 100%"
                controls-position="right"
              />
            </el-col>
          </el-row>
          <el-row v-if="formData.secondary.brandId" :gutter="8">
            <el-col :offset="3" :span="21">
              <div class="brand-extra">
                <span class="extra-label">{{ t('merchant.placement.merchant') }}:</span>
                <el-select
                  v-model="formData.secondary.merchantId"
                  :placeholder="t('merchant.placement.selectMerchant')"
                  style="width: 200px"
                  :teleported="false"
                  filterable
                  clearable
                  size="small"
                >
                  <el-option
                    v-for="item in merchantOptions"
                    :key="item.id"
                    :label="item.merchantName"
                    :value="item.id"
                  />
                </el-select>
              </div>
            </el-col>
          </el-row>
        </div>

        <!-- 备选 -->
        <div class="brand-option">
          <el-row :gutter="8" align="middle">
            <el-col :span="3">
              <el-tag type="info" class="brand-tag">{{ t('merchant.placement.alternative') }}</el-tag>
            </el-col>
            <el-col :span="12">
              <el-form-item label-width="0">
                <el-select
                  v-model="formData.alternative.brandId"
                  :placeholder="t('merchant.placement.selectBrand')"
                  style="width: 100%"
                  :teleported="false"
                  filterable
                  clearable
                  :loading="brandLoading"
                  @change="handleBrandChange('alternative', $event)"
                >
                  <el-option
                    v-for="item in brandOptions"
                    :key="item.id"
                    :label="`${item.brandName}${item.brandLevel ? ' [' + item.brandLevel + ']' : ''}`"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="9">
              <el-input-number
                v-model="formData.alternative.proposedRent"
                :min="0"
                :precision="2"
                :placeholder="t('merchant.placement.proposedRent')"
                style="width: 100%"
                controls-position="right"
              />
            </el-col>
          </el-row>
          <el-row v-if="formData.alternative.brandId" :gutter="8">
            <el-col :offset="3" :span="21">
              <div class="brand-extra">
                <span class="extra-label">{{ t('merchant.placement.merchant') }}:</span>
                <el-select
                  v-model="formData.alternative.merchantId"
                  :placeholder="t('merchant.placement.selectMerchant')"
                  style="width: 200px"
                  :teleported="false"
                  filterable
                  clearable
                  size="small"
                >
                  <el-option
                    v-for="item in merchantOptions"
                    :key="item.id"
                    :label="item.merchantName"
                    :value="item.id"
                  />
                </el-select>
              </div>
            </el-col>
          </el-row>
        </div>
      </div>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
          {{ t('common.confirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { getCandidateBrands, getShopPlacements } from '@/api/merchant/placement'
import { getMerchantList } from '@/api/merchant/info'
import { getBusinessTypeTree } from '@/api/system/businessType'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  shopInfo: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'submit'])

const formRef = ref(null)
const submitLoading = ref(false)
const brandLoading = ref(false)

const brandOptions = ref([])
const merchantOptions = ref([])
const businessTypeOptions = ref([])
const selectedBusinessTypeId = ref(null)
const existingPlacements = ref([])
const existingLoading = ref(false)

const formData = reactive({
  preferred: { brandId: null, businessTypeId: null, merchantId: null, proposedRent: null, priority: 1 },
  secondary: { brandId: null, businessTypeId: null, merchantId: null, proposedRent: null, priority: 2 },
  alternative: { brandId: null, businessTypeId: null, merchantId: null, proposedRent: null, priority: 3 }
})

const formRules = computed(() => ({
  'preferred.brandId': [{ required: existingPlacements.value.length === 0, message: t('merchant.placement.preferredBrandRequired'), trigger: 'change' }]
}))

function loadBrands() {
  const shopId = props.shopInfo?.shopId
  if (!shopId) {
    brandOptions.value = []
    return
  }
  brandLoading.value = true
  getCandidateBrands(shopId).then(res => {
    brandOptions.value = res.data || []
  }).catch(() => {
    brandOptions.value = []
  }).finally(() => {
    brandLoading.value = false
  })
}

function loadMerchants() {
  getMerchantList().then(res => {
    merchantOptions.value = res.data || []
  }).catch(() => {})
}

function loadBusinessTypes() {
  getBusinessTypeTree().then(res => {
    // 将树形数据扁平化，并添加父级前缀显示层级关系
    const flatList = []
    const flattenTree = (nodes, parentName = '') => {
      if (!nodes || !Array.isArray(nodes)) return
      nodes.forEach(node => {
        const displayName = parentName ? `${parentName} > ${node.typeName}` : node.typeName
        flatList.push({
          id: node.id,
          typeName: displayName,
          originalName: node.typeName,
          parentId: node.parentId
        })
        if (node.children && node.children.length > 0) {
          flattenTree(node.children, node.typeName)
        }
      })
    }
    flattenTree(res.data || [])
    businessTypeOptions.value = flatList
  }).catch(() => {
    businessTypeOptions.value = []
  })
}

function loadExistingPlacements() {
  const shopId = props.shopInfo?.shopId
  if (!shopId) {
    existingPlacements.value = []
    return
  }
  existingLoading.value = true
  getShopPlacements(shopId).then(res => {
    existingPlacements.value = res.data || []
  }).catch(() => {
    existingPlacements.value = []
  }).finally(() => {
    existingLoading.value = false
  })
}

function handleBrandChange(type, brandId) {
  const brand = brandOptions.value.find(b => b.id === brandId)
  if (brand) {
    formData[type].businessTypeId = brand.businessTypeId || props.shopInfo?.plannedBusinessTypeId || selectedBusinessTypeId.value
  }
}

function handleClose() {
  emit('update:modelValue', false)
  resetForm()
}

function resetForm() {
  formData.preferred = { brandId: null, businessTypeId: null, merchantId: null, proposedRent: null, priority: 1 }
  formData.secondary = { brandId: null, businessTypeId: null, merchantId: null, proposedRent: null, priority: 2 }
  formData.alternative = { brandId: null, businessTypeId: null, merchantId: null, proposedRent: null, priority: 3 }
  selectedBusinessTypeId.value = null
  existingPlacements.value = []
  if (formRef.value) {
    formRef.value.clearValidate()
  }
}

function handleSubmit() {
  formRef.value.validate(valid => {
    if (valid) {
      const placements = []
      const shopId = props.shopInfo?.shopId
      // 优先使用铺位规划业态，其次使用用户选择的业态
      const defaultBusinessTypeId = props.shopInfo?.plannedBusinessTypeId || selectedBusinessTypeId.value

      if (!defaultBusinessTypeId) {
        emit('error', t('merchant.placement.businessTypeRequired'))
        return
      }

      // 首选
      if (formData.preferred.brandId) {
        placements.push({
          shopId,
          brandId: formData.preferred.brandId,
          businessTypeId: formData.preferred.businessTypeId || defaultBusinessTypeId,
          merchantId: formData.preferred.merchantId,
          proposedRent: formData.preferred.proposedRent,
          priority: 1
        })
      }

      // 次选
      if (formData.secondary.brandId) {
        placements.push({
          shopId,
          brandId: formData.secondary.brandId,
          businessTypeId: formData.secondary.businessTypeId || defaultBusinessTypeId,
          merchantId: formData.secondary.merchantId,
          proposedRent: formData.secondary.proposedRent,
          priority: 2
        })
      }

      // 备选
      if (formData.alternative.brandId) {
        placements.push({
          shopId,
          brandId: formData.alternative.brandId,
          businessTypeId: formData.alternative.businessTypeId || defaultBusinessTypeId,
          merchantId: formData.alternative.merchantId,
          proposedRent: formData.alternative.proposedRent,
          priority: 3
        })
      }

      if (placements.length === 0) {
        return
      }

      submitLoading.value = true
      emit('submit', placements)
      // 由父组件处理关闭和loading
    }
  })
}

watch(() => props.modelValue, (val) => {
  if (val) {
    // 重置loading状态
    submitLoading.value = false
    loadBrands()
    loadExistingPlacements()
    if (merchantOptions.value.length === 0) {
      loadMerchants()
    }
    if (businessTypeOptions.value.length === 0) {
      loadBusinessTypes()
    }
  }
})

watch(() => props.shopInfo, (info) => {
  if (info && props.modelValue) {
    loadBrands()
  }
}, { deep: true })

defineExpose({
  resetForm,
  setLoading: (loading) => { submitLoading.value = loading }
})
</script>

<style scoped>
.shop-info-section {
  background: var(--bg-section);
  padding: 16px;
  border-radius: 4px;
  margin-bottom: 20px;
}

.section-title {
  font-weight: 600;
  font-size: 14px;
  color: var(--text-primary);
  margin-bottom: 12px;
}

.info-item {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.info-label {
  color: var(--text-secondary);
  font-size: 13px;
  min-width: 80px;
}

.info-value {
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 500;
}

.existing-section {
  margin-bottom: 20px;
}

.existing-item {
  padding: 10px 12px;
  background: var(--bg-success-light);
  border-radius: 4px;
  border: 1px solid var(--success);
  margin-bottom: 8px;
}

.existing-item:last-child {
  margin-bottom: 0;
}

.existing-brand-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.existing-rent {
  font-size: 13px;
  color: var(--success);
  font-weight: 500;
}

.brand-section {
  margin-bottom: 10px;
}

.brand-option {
  margin-bottom: 16px;
  padding: 12px;
  background: var(--bg-muted);
  border-radius: 4px;
  border: 1px solid var(--border-light);
}

.brand-option:last-child {
  margin-bottom: 0;
}

.brand-tag {
  width: 60px;
  text-align: center;
  font-weight: 500;
}

.brand-extra {
  display: flex;
  align-items: center;
  margin-top: 8px;
  padding-left: 0;
}

.extra-label {
  color: var(--text-secondary);
  font-size: 13px;
  margin-right: 8px;
}

.dialog-footer {
  text-align: right;
}

:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>

<!-- 独立 unscoped 样式块：append-to-body 后 dialog 脱离组件 DOM，scoped 样式无法命中 -->
<style>
.multi-placement-dialog .el-dialog__body {
  max-height: calc(84vh - 120px);
  overflow-y: auto;
  padding: 20px;
}
</style>
