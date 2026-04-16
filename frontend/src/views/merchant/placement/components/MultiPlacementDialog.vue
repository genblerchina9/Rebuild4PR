<template>
  <el-dialog
    :title="t('merchant.placement.multiAssignTitle')"
    :model-value="modelValue"
    :before-close="handleClose"
    width="750px"
    top="6vh"
    append-to-body
    destroy-on-close
    class="multi-placement-dialog"
    @update:model-value="$emit('update:modelValue', $event)"
  >
      <!-- 铺位信息 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">{{ t('merchant.placement.shopInfo') }}</span>
        </template>
        <el-descriptions :column="3" border>
          <el-descriptions-item :label="t('merchant.placement.shopCode')">{{ shopInfo?.shopCode || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.placement.shopName')">{{ shopInfo?.shopName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.placement.area')">{{ shopInfo?.area ? `${shopInfo.area} m²` : '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.placement.shopType')">
            <el-tag v-if="shopInfo?.shopType" :type="getShopTypeTagType(shopInfo.shopType)" size="small">{{ getShopTypeLabel(shopInfo.shopType) }}</el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.placement.businessType')" :span="2">
            <template v-if="shopInfo?.plannedBusinessTypeId">{{ shopInfo?.plannedBusinessTypeName || '-' }}</template>
            <template v-else>
              <el-select v-model="selectedBusinessTypeId" :placeholder="t('merchant.placement.selectBusinessType')" style="width: 100%" :teleported="false" filterable size="small">
                <el-option v-for="item in businessTypeOptions" :key="item.id" :label="item.typeName" :value="item.id" />
              </el-select>
            </template>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 已有落位品牌 -->
      <el-card v-if="existingPlacements.length > 0" shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">{{ t('merchant.placement.existingBrands') }}</span>
        </template>
        <el-descriptions :column="1" border>
          <el-descriptions-item v-for="item in existingPlacements" :key="item.id" label="">
            <div class="existing-brand-row">
              <el-tag :type="item.placementType === 'PRIMARY' ? 'success' : item.placementType === 'SECONDARY' ? 'primary' : 'info'" size="small" class="placement-tag">
                {{ item.placementType === 'PRIMARY' ? t('merchant.placement.preferred') : item.placementType === 'SECONDARY' ? t('merchant.placement.secondary') : t('merchant.placement.alternative') }}
              </el-tag>
              <span class="brand-name">{{ item.brandName || '-' }}</span>
              <el-tag v-if="item.brandLevel" size="small" type="warning">{{ getBrandLevelShort(item.brandLevel) }}</el-tag>
            </div>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 品牌筛选 + 落位选择 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <div class="brand-section-header">
            <span class="group-title">{{ existingPlacements.length > 0 ? t('merchant.placement.addMoreBrands') : t('merchant.placement.placementBrands') }}</span>
            <span class="filter-count">{{ filteredBrandOptions.length }} / {{ allBrandOptions.length }}</span>
          </div>
        </template>

        <!-- 品牌筛选 -->
        <div class="filter-row">
          <el-select v-model="brandFilters.industryId" :placeholder="t('merchant.placement.filterIndustry')" clearable size="small" style="width: 100%" :teleported="false">
            <el-option v-for="item in industryOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <el-select v-model="brandFilters.brandLevel" :placeholder="t('merchant.placement.filterBrandLevel')" clearable size="small" style="width: 100%" :teleported="false">
            <el-option value="INTERNATIONAL" :label="t('merchant.brand.levelInternational')" />
            <el-option value="NATIONAL" :label="t('merchant.brand.levelNational')" />
            <el-option value="ORDINARY" :label="t('merchant.brand.levelOrdinary')" />
          </el-select>
          <el-select v-model="brandFilters.brandType" :placeholder="t('merchant.placement.filterBrandType')" clearable size="small" style="width: 100%" :teleported="false">
            <el-option value="ANCHOR" :label="t('merchant.brand.typeAnchor')" />
            <el-option value="SUB_ANCHOR" :label="t('merchant.brand.typeSubAnchor')" />
            <el-option value="STANDARD" :label="t('merchant.brand.typeStandard')" />
          </el-select>
        </div>

        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="80px" class="placement-form">
          <!-- 首选 -->
          <div class="brand-row">
            <el-tag type="success" size="small" class="placement-tag">{{ t('merchant.placement.preferred') }}</el-tag>
            <el-form-item label-width="0" prop="preferred.brandId" class="brand-select-item">
              <el-select v-model="formData.preferred.brandId" :placeholder="t('merchant.placement.selectBrand')" style="width: 100%" :teleported="false" filterable clearable :loading="brandLoading" @change="handleBrandChange('preferred', $event)">
                <el-option v-for="item in filteredBrandOptions" :key="item.id" :label="item.brandName" :value="item.id">
                  <span>{{ item.brandName }}</span>
                  <el-tag v-if="item.brandLevel" size="small" type="warning" style="margin-left: 6px;">{{ getBrandLevelShort(item.brandLevel) }}</el-tag>
                  <el-tag v-if="item.brandType" size="small" style="margin-left: 4px;">{{ getBrandTypeShort(item.brandType) }}</el-tag>
                </el-option>
              </el-select>
            </el-form-item>
            <el-select v-if="formData.preferred.brandId" v-model="formData.preferred.merchantId" :placeholder="t('merchant.placement.selectMerchant')" style="width: 180px" :teleported="false" filterable clearable size="small">
              <el-option v-for="item in merchantOptions" :key="item.id" :label="item.merchantName" :value="item.id" />
            </el-select>
          </div>

          <!-- 次选 -->
          <div class="brand-row">
            <el-tag type="primary" size="small" class="placement-tag">{{ t('merchant.placement.secondary') }}</el-tag>
            <el-form-item label-width="0" class="brand-select-item">
              <el-select v-model="formData.secondary.brandId" :placeholder="t('merchant.placement.selectBrand')" style="width: 100%" :teleported="false" filterable clearable :loading="brandLoading" @change="handleBrandChange('secondary', $event)">
                <el-option v-for="item in filteredBrandOptions" :key="item.id" :label="item.brandName" :value="item.id">
                  <span>{{ item.brandName }}</span>
                  <el-tag v-if="item.brandLevel" size="small" type="warning" style="margin-left: 6px;">{{ getBrandLevelShort(item.brandLevel) }}</el-tag>
                  <el-tag v-if="item.brandType" size="small" style="margin-left: 4px;">{{ getBrandTypeShort(item.brandType) }}</el-tag>
                </el-option>
              </el-select>
            </el-form-item>
            <el-select v-if="formData.secondary.brandId" v-model="formData.secondary.merchantId" :placeholder="t('merchant.placement.selectMerchant')" style="width: 180px" :teleported="false" filterable clearable size="small">
              <el-option v-for="item in merchantOptions" :key="item.id" :label="item.merchantName" :value="item.id" />
            </el-select>
          </div>

          <!-- 备选 -->
          <div class="brand-row">
            <el-tag type="info" size="small" class="placement-tag">{{ t('merchant.placement.alternative') }}</el-tag>
            <el-form-item label-width="0" class="brand-select-item">
              <el-select v-model="formData.alternative.brandId" :placeholder="t('merchant.placement.selectBrand')" style="width: 100%" :teleported="false" filterable clearable :loading="brandLoading" @change="handleBrandChange('alternative', $event)">
                <el-option v-for="item in filteredBrandOptions" :key="item.id" :label="item.brandName" :value="item.id">
                  <span>{{ item.brandName }}</span>
                  <el-tag v-if="item.brandLevel" size="small" type="warning" style="margin-left: 6px;">{{ getBrandLevelShort(item.brandLevel) }}</el-tag>
                  <el-tag v-if="item.brandType" size="small" style="margin-left: 4px;">{{ getBrandTypeShort(item.brandType) }}</el-tag>
                </el-option>
              </el-select>
            </el-form-item>
            <el-select v-if="formData.alternative.brandId" v-model="formData.alternative.merchantId" :placeholder="t('merchant.placement.selectMerchant')" style="width: 180px" :teleported="false" filterable clearable size="small">
              <el-option v-for="item in merchantOptions" :key="item.id" :label="item.merchantName" :value="item.id" />
            </el-select>
          </div>
        </el-form>
      </el-card>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitLoading" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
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
  modelValue: { type: Boolean, default: false },
  shopInfo: { type: Object, default: null }
})

const emit = defineEmits(['update:modelValue', 'submit'])

const formRef = ref(null)
const submitLoading = ref(false)
const brandLoading = ref(false)

const allBrandOptions = ref([])
const merchantOptions = ref([])
const businessTypeOptions = ref([])
const selectedBusinessTypeId = ref(null)
const existingPlacements = ref([])
const existingLoading = ref(false)

// 品牌筛选条件
const brandFilters = reactive({ industryId: null, brandLevel: null, brandType: null })

// 行业选项
const industryOptions = computed(() => [
  { id: '1', name: t('merchant.industry.food') },
  { id: '2', name: t('merchant.industry.retail') },
  { id: '3', name: t('merchant.industry.entertainment') },
  { id: '4', name: t('merchant.industry.service') },
  { id: '5', name: t('merchant.industry.children') },
  { id: '6', name: t('merchant.industry.other') }
])

// 筛选后的品牌列表
const filteredBrandOptions = computed(() => {
  let list = allBrandOptions.value
  if (brandFilters.industryId) list = list.filter(b => b.industryId == brandFilters.industryId)
  if (brandFilters.brandLevel) list = list.filter(b => b.brandLevel === brandFilters.brandLevel)
  if (brandFilters.brandType) list = list.filter(b => b.brandType === brandFilters.brandType)
  return list
})

const formData = reactive({
  preferred: { brandId: null, businessTypeId: null, merchantId: null, priority: 1 },
  secondary: { brandId: null, businessTypeId: null, merchantId: null, priority: 2 },
  alternative: { brandId: null, businessTypeId: null, merchantId: null, priority: 3 }
})

const formRules = computed(() => ({
  'preferred.brandId': [{ required: existingPlacements.value.length === 0, message: t('merchant.placement.preferredBrandRequired'), trigger: 'change' }]
}))

// 铺位类型映射
function getShopTypeLabel(type) {
  const map = { RETAIL: t('merchant.placement.shopTypeRetail'), FOOD: t('merchant.placement.shopTypeFood'), ENTERTAINMENT: t('merchant.placement.shopTypeEntertainment'), SERVICE: t('merchant.placement.shopTypeService') }
  return map[type] || type || '-'
}
function getShopTypeTagType(type) {
  const map = { RETAIL: 'primary', FOOD: 'warning', ENTERTAINMENT: 'danger', SERVICE: 'success' }
  return map[type] || 'info'
}
function getBrandLevelShort(level) {
  const map = { INTERNATIONAL: t('merchant.brand.levelInternational'), NATIONAL: t('merchant.brand.levelNational'), ORDINARY: t('merchant.brand.levelOrdinary') }
  return map[level] || level || ''
}
function getBrandTypeShort(type) {
  const map = { ANCHOR: t('merchant.brand.typeAnchor'), SUB_ANCHOR: t('merchant.brand.typeSubAnchor'), STANDARD: t('merchant.brand.typeStandard') }
  return map[type] || type || ''
}

function loadBrands() {
  const shopId = props.shopInfo?.shopId
  if (!shopId) { allBrandOptions.value = []; return }
  brandLoading.value = true
  getCandidateBrands(shopId).then(res => { allBrandOptions.value = res.data || [] }).catch(() => { allBrandOptions.value = [] }).finally(() => { brandLoading.value = false })
}

function loadMerchants() {
  getMerchantList().then(res => { merchantOptions.value = res.data || [] }).catch(() => {})
}

function loadBusinessTypes() {
  getBusinessTypeTree().then(res => {
    const flatList = []
    const flattenTree = (nodes, parentName = '') => {
      if (!nodes || !Array.isArray(nodes)) return
      nodes.forEach(node => {
        const displayName = parentName ? `${parentName} > ${node.typeName}` : node.typeName
        flatList.push({ id: node.id, typeName: displayName, originalName: node.typeName, parentId: node.parentId })
        if (node.children && node.children.length > 0) flattenTree(node.children, node.typeName)
      })
    }
    flattenTree(res.data || [])
    businessTypeOptions.value = flatList
  }).catch(() => { businessTypeOptions.value = [] })
}

function loadExistingPlacements() {
  const shopId = props.shopInfo?.shopId
  if (!shopId) { existingPlacements.value = []; return }
  existingLoading.value = true
  getShopPlacements(shopId).then(res => { existingPlacements.value = res.data || [] }).catch(() => { existingPlacements.value = [] }).finally(() => { existingLoading.value = false })
}

function handleBrandChange(type, brandId) {
  const brand = allBrandOptions.value.find(b => b.id === brandId)
  if (brand) {
    formData[type].businessTypeId = brand.businessTypeId || props.shopInfo?.plannedBusinessTypeId || selectedBusinessTypeId.value
  }
}

function handleClose() {
  emit('update:modelValue', false)
  resetForm()
}

function resetForm() {
  formData.preferred = { brandId: null, businessTypeId: null, merchantId: null, priority: 1 }
  formData.secondary = { brandId: null, businessTypeId: null, merchantId: null, priority: 2 }
  formData.alternative = { brandId: null, businessTypeId: null, merchantId: null, priority: 3 }
  selectedBusinessTypeId.value = null
  existingPlacements.value = []
  brandFilters.industryId = null
  brandFilters.brandLevel = null
  brandFilters.brandType = null
  if (formRef.value) formRef.value.clearValidate()
}

function handleSubmit() {
  formRef.value.validate(valid => {
    if (!valid) return
    const placements = []
    const shopId = props.shopInfo?.shopId
    const defaultBusinessTypeId = props.shopInfo?.plannedBusinessTypeId || selectedBusinessTypeId.value
    if (!defaultBusinessTypeId) { emit('error', t('merchant.placement.businessTypeRequired')); return }

    const types = ['preferred', 'secondary', 'alternative']
    types.forEach((type, idx) => {
      if (formData[type].brandId) {
        placements.push({
          shopId,
          brandId: formData[type].brandId,
          businessTypeId: formData[type].businessTypeId || defaultBusinessTypeId,
          merchantId: formData[type].merchantId,
          priority: idx + 1
        })
      }
    })

    if (placements.length === 0) return
    submitLoading.value = true
    emit('submit', placements)
  })
}

watch(() => props.modelValue, (val) => {
  if (val) {
    submitLoading.value = false
    loadBrands()
    loadExistingPlacements()
    if (merchantOptions.value.length === 0) loadMerchants()
    if (businessTypeOptions.value.length === 0) loadBusinessTypes()
  }
})

watch(() => props.shopInfo, (info) => {
  if (info && props.modelValue) loadBrands()
}, { deep: true })

defineExpose({ resetForm, setLoading: (loading) => { submitLoading.value = loading } })
</script>

<style scoped>
.detail-card {
  margin-bottom: 12px;
  overflow: visible;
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
  overflow: visible;
}
.group-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

/* 品牌区域头部 */
.brand-section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.filter-count {
  font-size: 12px;
  color: var(--text-secondary);
}

/* 筛选栏 */
.filter-row {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-light);
}
.filter-row .el-select {
  flex: 1;
}

/* 品牌选择行 */
.brand-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
.brand-row:last-child {
  margin-bottom: 0;
}
.placement-tag {
  min-width: 48px;
  text-align: center;
  flex-shrink: 0;
}
.brand-select-item {
  flex: 1;
  margin-bottom: 0 !important;
}

/* 已有品牌 */
.existing-brand-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.brand-name {
  font-weight: 500;
}

/* 表单重置 */
.placement-form :deep(.el-form-item) {
  margin-bottom: 0;
}

/* 防止下拉 popper 被裁剪 */
.detail-card :deep(.el-descriptions__body) {
  overflow: visible;
}
.detail-card :deep(.el-descriptions__body .el-descriptions__table) {
  overflow: visible;
}
.detail-card :deep(.el-descriptions__body td) {
  overflow: visible;
}
.placement-form :deep(.el-form-item__content) {
  overflow: visible;
}
</style>

<!-- append-to-body 后 dialog 脱离组件 DOM，scoped 样式无法命中 -->
<style>
.multi-placement-dialog .el-dialog__body {
  padding: 12px 20px;
}
</style>
