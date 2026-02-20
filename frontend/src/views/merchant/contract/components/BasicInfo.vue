<template>
  <div class="basic-info">
    <!-- 区块1: 合同基础 -->
    <div class="section-title">{{ t('merchant.contract.basicInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.contractNo')">
          <el-input v-model="formData.contractNo" disabled :placeholder="t('merchant.contract.autoGenerate')" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.manualContractNo')">
          <el-input v-model="formData.manualContractNo" :disabled="!isEditing" :placeholder="t('common.inputPlaceholder')" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.signingDept')">
          <el-select
            v-model="formData.deptId"
            :disabled="!isEditing"
            filterable
            clearable
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            :loading="loadingDepts"
            :teleported="false"
            @change="handleDeptChange"
          >
            <el-option
              v-for="item in deptOptions"
              :key="item.id"
              :label="item.orgName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.signingPerson')">
          <el-select
            v-model="formData.signPersonId"
            :disabled="!isEditing"
            filterable
            clearable
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            :loading="loadingSignPersons"
            :teleported="false"
            @change="handleSignPersonChange"
          >
            <el-option
              v-for="item in signPersonOptions"
              :key="item.id"
              :label="item.realName || item.username"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块2: 商户信息 -->
    <div class="section-title">{{ t('merchant.contract.merchantInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.merchant')" prop="merchantId">
          <el-select
            v-model="formData.merchantId"
            :disabled="!isEditing"
            filterable
            :placeholder="t('merchant.contract.merchantRequired')"
            style="width: 100%"
            :loading="loadingMerchants"
            :teleported="false"
          >
            <el-option
              v-for="item in merchantOptions"
              :key="item.id"
              :label="item.merchantName || item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.brandName')">
          <!-- 品牌多选区域 -->
          <div class="multi-select-area" v-if="isEditing">
            <template v-if="selectedBrands.length > 0">
              <span
                v-for="brand in selectedBrands"
                :key="brand.id"
                class="select-tag"
                :class="{ primary: formData.mainBrandId === brand.id }"
                @click="handleSetMainBrand(brand.id)"
              >
                <span v-if="formData.mainBrandId === brand.id" class="star-mark">★</span>
                {{ brand.brandName || brand.name }}
                <span class="close" @click.stop="handleRemoveBrand(brand.id)">&times;</span>
              </span>
            </template>
            <el-select
              v-model="brandSelectValue"
              :placeholder="t('merchant.contract.addBrand')"
              filterable
              clearable
              :loading="loadingBrands"
              class="add-tag-btn"
              :teleported="false"
              @change="handleAddBrand"
            >
              <el-option
                v-for="item in availableBrandOptions"
                :key="item.id"
                :label="item.brandName"
                :value="item.id"
              />
            </el-select>
          </div>
          <div v-else class="brand-display">
            <el-tag
              v-for="brand in selectedBrands"
              :key="brand.id"
              :type="formData.mainBrandId === brand.id ? '' : 'info'"
              size="small"
              style="margin-right: 4px;"
              :class="{ 'main-brand-tag': formData.mainBrandId === brand.id }"
            >
              <span v-if="formData.mainBrandId === brand.id">★ </span>
              {{ brand.brandName || brand.name }}
            </el-tag>
            <span v-if="selectedBrands.length === 0">-</span>
          </div>
          <div class="brand-hint" v-if="isEditing && selectedBrands.length > 0">
            {{ t('merchant.contract.clickToSetMainBrand') }}
          </div>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.signingCompany')">
          <!-- 签约公司多选区域 -->
          <div class="multi-select-area" v-if="isEditing">
            <template v-if="selectedSignCompanies.length > 0">
              <span
                v-for="company in selectedSignCompanies"
                :key="company.id"
                class="select-tag"
              >
                {{ company.orgName }}
                <span class="close" @click="handleRemoveSignCompany(company.id)">&times;</span>
              </span>
            </template>
            <el-select
              v-model="signCompanySelectValue"
              :placeholder="t('merchant.contract.addCompany')"
              filterable
              clearable
              :loading="loadingSignCompanies"
              class="add-tag-btn"
              :teleported="false"
              @change="handleAddSignCompany"
            >
              <el-option
                v-for="item in availableSignCompanyOptions"
                :key="item.id"
                :label="item.orgName"
                :value="item.id"
              />
            </el-select>
          </div>
          <div v-else class="company-display">
            <el-tag
              v-for="company in selectedSignCompanies"
              :key="company.id"
              type="info"
              size="small"
              style="margin-right: 4px;"
            >
              {{ company.orgName }}
            </el-tag>
            <span v-if="selectedSignCompanies.length === 0">-</span>
          </div>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块3: 铺位信息 -->
    <div class="section-title">{{ t('merchant.contract.shopInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="24">
        <el-form-item :label="t('merchant.contract.selectShop')" prop="assetIds">
          <!-- 铺位多选区域 -->
          <div class="multi-select-area" v-if="isEditing && !formData.intentionId">
            <template v-if="selectedAssets.length > 0">
              <span
                v-for="asset in selectedAssets"
                :key="asset.id"
                class="select-tag"
              >
                {{ asset.shopName || asset.name }} ({{ asset.area || asset.shopArea || 0 }}㎡)
                <span class="close" @click="handleRemoveAsset(asset.id)">&times;</span>
              </span>
            </template>
            <el-select
              v-model="assetSelectValue"
              :placeholder="t('merchant.contract.addShop')"
              filterable
              clearable
              :loading="loadingAssets"
              class="add-tag-btn"
              :teleported="false"
              @change="handleAddAsset"
            >
              <el-option
                v-for="item in availableAssetOptions"
                :key="item.id"
                :label="`${item.shopName || item.name} (${item.area || item.shopArea || 0}㎡)`"
                :value="item.id"
              />
            </el-select>
          </div>
          <!-- 从意向转过来的，只读展示 -->
          <div v-else-if="formData.intentionId" class="asset-display">
            <el-tag
              v-for="asset in selectedAssets"
              :key="asset.id"
              type="info"
              size="small"
              style="margin-right: 4px; margin-bottom: 4px;"
            >
              {{ asset.shopName || asset.name }} ({{ asset.area || asset.shopArea || 0 }}㎡)
            </el-tag>
            <span v-if="selectedAssets.length === 0">-</span>
          </div>
          <div v-else class="asset-display">
            <el-tag
              v-for="asset in selectedAssets"
              :key="asset.id"
              type="info"
              size="small"
              style="margin-right: 4px; margin-bottom: 4px;"
            >
              {{ asset.shopName || asset.name }} ({{ asset.area || asset.shopArea || 0 }}㎡)
            </el-tag>
            <span v-if="selectedAssets.length === 0">-</span>
          </div>
          <!-- 面积合计 -->
          <div class="area-summary" v-if="selectedAssets.length > 0">
            <span class="label">{{ t('merchant.contract.selectedShops') }}</span>
            <span class="value">{{ selectedAssets.length }} {{ t('merchant.contract.unitCount') }}</span>
            <span class="separator">|</span>
            <span class="label">{{ t('merchant.contract.totalArea') }}</span>
            <span class="value">{{ totalArea.toFixed(2) }} {{ t('merchant.contract.unitSqm') }}</span>
          </div>
        </el-form-item>
      </el-col>
    </el-row>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.leaseArea')">
          <el-input-number
            v-model="computedLeaseArea"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">{{ t('merchant.contract.unitSqm') }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块4: 合同期限 -->
    <div class="section-title">{{ t('merchant.contract.periodInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.contractStart')" prop="contractStart">
          <el-date-picker
            v-model="formData.contractStart"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.contractEnd')" prop="contractEnd">
          <el-date-picker
            v-model="formData.contractEnd"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.renovationStart')">
          <el-date-picker
            v-model="formData.renovationStart"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.renovationEnd')">
          <el-date-picker
            v-model="formData.renovationEnd"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.openingDate')">
          <el-date-picker
            v-model="formData.openingDate"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块5: 收款方式 -->
    <div class="section-title">{{ t('merchant.contract.paymentCollectionInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('merchant.contract.paymentCollectionType')">
          <el-select
            v-model="formData.paymentCollectionType"
            :disabled="!isEditing"
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            :teleported="false"
          >
            <el-option
              :label="t('merchant.contract.paymentCollectionUnified')"
              value="UNIFIED"
            />
            <el-option
              :label="t('merchant.contract.paymentCollectionSelf')"
              value="SELF"
            />
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false },
  merchantOptions: { type: Array, default: () => [] },
  brandOptions: { type: Array, default: () => [] },
  assetOptions: { type: Array, default: () => [] },
  deptOptions: { type: Array, default: () => [] },
  signPersonOptions: { type: Array, default: () => [] },
  signCompanyOptions: { type: Array, default: () => [] },
  loadingMerchants: { type: Boolean, default: false },
  loadingBrands: { type: Boolean, default: false },
  loadingAssets: { type: Boolean, default: false },
  loadingDepts: { type: Boolean, default: false },
  loadingSignPersons: { type: Boolean, default: false },
  loadingSignCompanies: { type: Boolean, default: false }
})

const emit = defineEmits(['dept-change', 'sign-person-change'])

// ==================== 签约部门和招商人员 ====================
// 签约部门变更时同步更新 deptName
const handleDeptChange = (deptId) => {
  const selectedDept = props.deptOptions.find(item => item.id === deptId)
  props.formData.deptName = selectedDept ? selectedDept.orgName : ''
  emit('dept-change', deptId, selectedDept)
}

// 招商人员变更时同步更新 signPerson
const handleSignPersonChange = (userId) => {
  const selectedUser = props.signPersonOptions.find(item => item.id === userId)
  props.formData.signPerson = selectedUser ? (selectedUser.realName || selectedUser.username) : ''
  emit('sign-person-change', userId, selectedUser)
}

// ==================== 铺位多选 ====================
const assetSelectValue = ref(null)

// 已选择的铺位列表（基于 assetIds 数组从 assetOptions 中查找）
const selectedAssets = computed(() => {
  const ids = props.formData.assetIds || []
  if (!ids.length) return []
  return props.assetOptions.filter(item => ids.includes(item.id))
})

// 可选的铺位列表（排除已选中的）
const availableAssetOptions = computed(() => {
  const selectedIds = props.formData.assetIds || []
  return props.assetOptions.filter(item => !selectedIds.includes(item.id))
})

// 计算总面积
const totalArea = computed(() => {
  return selectedAssets.value.reduce((sum, asset) => {
    return sum + (Number(asset.area) || Number(asset.shopArea) || 0)
  }, 0)
})

// 租赁面积：如果铺位有选中则使用合计面积，否则使用手动输入的值
const computedLeaseArea = computed({
  get() {
    if (selectedAssets.value.length > 0) {
      return totalArea.value
    }
    return props.formData.leaseArea
  },
  set(val) {
    props.formData.leaseArea = val
  }
})

// 添加铺位
const handleAddAsset = (assetId) => {
  if (!assetId) return
  const currentIds = props.formData.assetIds || []
  if (!currentIds.includes(assetId)) {
    props.formData.assetIds = [...currentIds, assetId]
    // 自动更新租赁面积为合计面积
    props.formData.leaseArea = totalArea.value
    // 兼容旧字段（设置第一个为 assetId）
    if (!props.formData.assetId) {
      props.formData.assetId = assetId
    }
  }
  assetSelectValue.value = null
}

// 移除铺位
const handleRemoveAsset = (assetId) => {
  const currentIds = props.formData.assetIds || []
  const newIds = currentIds.filter(id => id !== assetId)
  props.formData.assetIds = newIds
  // 自动更新租赁面积
  if (newIds.length > 0) {
    props.formData.leaseArea = totalArea.value
    // 兼容旧字段（更新为第一个）
    props.formData.assetId = newIds[0]
  } else {
    props.formData.assetId = null
  }
}

// ==================== 品牌多选 ====================
const brandSelectValue = ref(null)

// 已选择的品牌列表（基于 brandIds 数组从 brandOptions 中查找）
const selectedBrands = computed(() => {
  const ids = props.formData.brandIds || []
  if (!ids.length) return []
  return props.brandOptions.filter(item => ids.includes(item.id))
})

// 可选的品牌列表（排除已选中的）
const availableBrandOptions = computed(() => {
  const selectedIds = props.formData.brandIds || []
  return props.brandOptions.filter(item => !selectedIds.includes(item.id))
})

// 添加品牌
const handleAddBrand = (brandId) => {
  if (!brandId) return
  const currentIds = props.formData.brandIds || []
  if (!currentIds.includes(brandId)) {
    props.formData.brandIds = [...currentIds, brandId]
    // 如果是第一个品牌，自动设为主品牌
    if (currentIds.length === 0) {
      props.formData.mainBrandId = brandId
    }
    // 兼容旧字段
    props.formData.brandId = brandId
  }
  brandSelectValue.value = null
}

// 移除品牌
const handleRemoveBrand = (brandId) => {
  const currentIds = props.formData.brandIds || []
  const newIds = currentIds.filter(id => id !== brandId)
  props.formData.brandIds = newIds
  // 如果移除的是主品牌，自动选择第一个剩余品牌作为主品牌
  if (props.formData.mainBrandId === brandId) {
    props.formData.mainBrandId = newIds.length > 0 ? newIds[0] : null
  }
  // 兼容旧字段
  if (newIds.length > 0) {
    props.formData.brandId = props.formData.mainBrandId || newIds[0]
  } else {
    props.formData.brandId = null
  }
}

// 设置主品牌
const handleSetMainBrand = (brandId) => {
  props.formData.mainBrandId = brandId
  // 兼容旧字段
  props.formData.brandId = brandId
}

// ==================== 签约公司多选 ====================
const signCompanySelectValue = ref(null)

// 已选择的签约公司列表（基于 signCompanyIds 数组从 signCompanyOptions 中查找）
const selectedSignCompanies = computed(() => {
  const ids = props.formData.signCompanyIds || []
  if (!ids.length) return []
  return props.signCompanyOptions.filter(item => ids.includes(item.id))
})

// 可选的签约公司列表（排除已选中的）
const availableSignCompanyOptions = computed(() => {
  const selectedIds = props.formData.signCompanyIds || []
  return props.signCompanyOptions.filter(item => !selectedIds.includes(item.id))
})

// 添加签约公司
const handleAddSignCompany = (companyId) => {
  if (!companyId) return
  const currentIds = props.formData.signCompanyIds || []
  if (!currentIds.includes(companyId)) {
    props.formData.signCompanyIds = [...currentIds, companyId]
    // 同步更新 signCompany 字符串字段（兼容旧数据）
    updateSignCompanyField()
  }
  signCompanySelectValue.value = null
}

// 移除签约公司
const handleRemoveSignCompany = (companyId) => {
  const currentIds = props.formData.signCompanyIds || []
  const newIds = currentIds.filter(id => id !== companyId)
  props.formData.signCompanyIds = newIds
  // 同步更新 signCompany 字符串字段
  updateSignCompanyField()
}

// 更新 signCompany 字符串字段（逗号分隔的公司名称）
const updateSignCompanyField = () => {
  const names = selectedSignCompanies.value.map(c => c.orgName)
  props.formData.signCompany = names.join(',')
}

// ==================== 初始化数据兼容 ====================
// 初始化：如果没有 assetIds 但有 assetId，则转换
watch(
  () => props.formData.assetId,
  (newVal) => {
    if (newVal && (!props.formData.assetIds || props.formData.assetIds.length === 0)) {
      props.formData.assetIds = [newVal]
    }
  },
  { immediate: true }
)

// 初始化：如果没有 brandIds 但有 brandId，则转换
watch(
  () => props.formData.brandId,
  (newVal) => {
    if (newVal && (!props.formData.brandIds || props.formData.brandIds.length === 0)) {
      props.formData.brandIds = [newVal]
      if (!props.formData.mainBrandId) {
        props.formData.mainBrandId = newVal
      }
    }
  },
  { immediate: true }
)

// 初始化：如果没有 signCompanyIds 但有 signCompany（字符串），尝试从选项中匹配
watch(
  () => props.formData.signCompany,
  (newVal) => {
    if (newVal && (!props.formData.signCompanyIds || props.formData.signCompanyIds.length === 0)) {
      // signCompany 是逗号分隔的公司名称
      const names = newVal.split(',').map(n => n.trim()).filter(n => n)
      const matchedIds = props.signCompanyOptions
        .filter(opt => names.includes(opt.orgName))
        .map(opt => opt.id)
      if (matchedIds.length > 0) {
        props.formData.signCompanyIds = matchedIds
      }
    }
  },
  { immediate: true }
)
</script>

<style scoped lang="scss">
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
.unit-text {
  margin-left: 8px;
  color: #909399;
  font-size: 13px;
}

// 多选区域样式
.multi-select-area {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 12px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  min-height: 50px;
  background: #fafafa;
  width: 100%;

  .select-tag {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 4px 10px;
    background: #fff;
    border: 1px solid #409eff;
    border-radius: 16px;
    font-size: 13px;
    color: #409eff;
    cursor: default;

    .star-mark {
      color: #f59e0b;
      font-weight: bold;
    }

    .close {
      cursor: pointer;
      opacity: 0.6;
      font-size: 14px;
      margin-left: 2px;

      &:hover {
        opacity: 1;
      }
    }

    &.primary {
      background: #409eff;
      color: #fff;
      border-color: #409eff;

      .close {
        color: #fff;
      }
    }
  }

  .add-tag-btn {
    min-width: 100px;
    :deep(.el-input__wrapper) {
      background: transparent;
      border: 1px dashed #dcdfe6;
      border-radius: 16px;
      box-shadow: none;
      padding: 1px 10px;

      &:hover {
        border-color: #409eff;
      }
    }
    :deep(.el-input__inner) {
      font-size: 13px;
      color: #909399;

      &::placeholder {
        color: #909399;
      }
    }
  }
}

// 面积合计样式
.area-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: linear-gradient(135deg, #eff6ff 0%, #dbeafe 100%);
  border-radius: 8px;
  margin-top: 10px;
  border: 1px solid #bfdbfe;

  .label {
    font-size: 13px;
    color: #64748b;
  }

  .value {
    font-size: 16px;
    font-weight: 600;
    color: #2563eb;
  }

  .separator {
    color: #cbd5e1;
  }
}

// 品牌提示
.brand-hint {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

// 非编辑模式下的展示样式
.brand-display,
.asset-display,
.company-display {
  min-height: 32px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

// 主品牌标签样式
.main-brand-tag {
  background-color: #409eff;
  color: #fff;
  border-color: #409eff;
}
</style>
