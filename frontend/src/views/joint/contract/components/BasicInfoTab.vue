<template>
  <div class="basic-info-tab">
    <el-form :model="formData" label-width="120px">

      <!-- 合同基础 -->
      <div class="section-title">{{ t('joint.contract.sectionContractBase') }}</div>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.contractNo')">
            <el-input v-model="formData.contractNo" disabled :placeholder="t('common.autoGenerate') || 'Auto'" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.manualContractNo')">
            <el-input v-model="formData.manualNo" :disabled="!isEditing" :placeholder="t('common.inputPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.signingDept')">
            <el-select
              v-model="formData.signDepartment"
              :disabled="!isEditing"
              :placeholder="t('joint.contract.signingDeptPlaceholder')"
              style="width: 100%"
              :teleported="false"
              filterable
            >
              <el-option
                v-for="item in signingDeptOptions"
                :key="item.id"
                :label="item.deptName"
                :value="item.deptName"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.recruiter')">
            <el-select
              v-model="formData.signUserId"
              :disabled="!isEditing"
              filterable
              clearable
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              :teleported="false"
              @change="handleRecruiterChange"
            >
              <el-option
                v-for="item in recruiterOptions"
                :key="item.id"
                :label="item.realName || item.username"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.signDate')">
            <el-date-picker
              v-model="formData.signDate"
              :disabled="!isEditing"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 商户信息 -->
      <div class="section-title">{{ t('joint.contract.sectionMerchantInfo') }}</div>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.merchant')" required>
            <el-select
              v-model="formData.merchantId"
              :disabled="!isEditing"
              filterable
              :loading="loadingMerchants"
              :placeholder="t('joint.contract.merchantPlaceholder')"
              style="width: 100%"
              :teleported="false"
              @change="handleMerchantChange"
            >
              <el-option
                v-for="item in merchantOptions"
                :key="item.id"
                :label="item.merchantName"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.businessType')">
            <el-select
              v-model="formData.businessType"
              :disabled="!isEditing"
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              :teleported="false"
              clearable
              @change="handleBusinessTypeChange"
            >
              <el-option
                v-for="item in businessTypeOptions"
                :key="item.typeCode"
                :label="item.typeName"
                :value="item.typeCode"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.category')">
            <el-tree-select
              v-model="formData.categoryId"
              :disabled="!isEditing || !formData.businessType"
              :data="categoryTreeData"
              :placeholder="t('joint.contract.categoryPlaceholder')"
              style="width: 100%"
              :teleported="false"
              clearable
              check-strictly
              :render-after-expand="false"
              @change="handleCategoryChange"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.salesDept')">
            <el-select
              v-model="formData.salesDeptId"
              :disabled="!isEditing"
              filterable
              clearable
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              :teleported="false"
              @change="handleSalesDeptChange"
            >
              <el-option
                v-for="item in salesDeptOptions"
                :key="item.id"
                :label="item.deptName"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 品牌选择 - 单独一行 -->
      <el-row :gutter="20">
        <el-col :span="16">
          <el-form-item :label="t('joint.contract.brandLabel')">
            <!-- Editing mode -->
            <div class="multi-select-area" v-if="isEditing">
              <span
                v-for="brand in selectedBrands"
                :key="brand.id"
                class="select-tag"
                :class="{ primary: String(formData.mainBrandId) === String(brand.id) }"
                @click="handleSetMainBrand(brand.id)"
              >
                <span v-if="String(formData.mainBrandId) === String(brand.id)" class="star-mark">★</span>
                {{ brand.brandName || brand.name }}
                <span class="close" @click.stop="handleRemoveBrand(brand.id)">&times;</span>
              </span>
              <el-select
                v-model="brandSelectValue"
                :placeholder="t('joint.contract.addBrand')"
                filterable
                :loading="loadingBrands"
                class="add-tag-btn"
                :teleported="false"
                @change="handleBrandAdded"
              >
                <el-option
                  v-for="item in availableBrandOptions"
                  :key="item.id"
                  :label="item.brandName"
                  :value="item.id"
                />
              </el-select>
            </div>
            <!-- View mode -->
            <div v-else class="brand-display">
              <el-tag
                v-for="brand in selectedBrands"
                :key="brand.id"
                :type="String(formData.mainBrandId) === String(brand.id) ? 'warning' : 'info'"
                size="small"
                style="margin-right: 4px;"
                :class="{ 'main-brand-tag': String(formData.mainBrandId) === String(brand.id) }"
              >
                <span v-if="String(formData.mainBrandId) === String(brand.id)">★ </span>
                {{ brand.brandName || brand.name }}
              </el-tag>
              <span v-if="selectedBrands.length === 0">-</span>
            </div>
            <div class="brand-hint" v-if="isEditing && selectedBrands.length > 0">
              {{ t('joint.contract.clickToSetMainBrand') }}
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 签约公司 -->
      <el-row :gutter="20">
        <el-col :span="24">
          <el-form-item :label="t('joint.contract.signCompany')">
            <div class="multi-select-area" v-if="isEditing">
              <template v-if="selectedSignCompanies.length > 0">
                <span
                  v-for="company in selectedSignCompanies"
                  :key="company.id"
                  class="select-tag"
                >
                  {{ company.companyName || company.orgName }}
                  <span class="close" @click.stop="handleRemoveSignCompany(company.id)">&times;</span>
                </span>
              </template>
              <el-select
                v-model="signCompanySelectValue"
                :placeholder="t('joint.contract.addCompany')"
                filterable
                :loading="loadingSignCompanies"
                class="add-tag-btn"
                :teleported="false"
                @change="handleSignCompanyAdded"
              >
                <el-option
                  v-for="item in availableSignCompanyOptions"
                  :key="item.id"
                  :label="item.companyName || item.orgName"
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
                {{ company.companyName || company.orgName }}
              </el-tag>
              <span v-if="selectedSignCompanies.length === 0">-</span>
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 铺位信息 -->
      <div class="section-title">{{ t('joint.contract.sectionShopInfo') }}</div>

      <el-row :gutter="20">
        <el-col :span="16">
          <el-form-item :label="t('joint.contract.selectShop')" required>
            <div class="multi-select-area" v-if="isEditing">
              <span
                v-for="asset in selectedAssets"
                :key="asset.id"
                class="select-tag"
              >
                {{ asset.shopName || asset.name }} ({{ asset.area || asset.shopArea || 0 }}㎡)
                <span class="close" @click.stop="handleRemoveAsset(asset.id)">&times;</span>
              </span>
              <el-select
                v-model="assetSelectValue"
                :placeholder="t('joint.contract.addShop')"
                filterable
                :loading="loadingAssets"
                class="add-tag-btn"
                :teleported="false"
                @change="handleAssetAdded"
              >
                <el-option
                  v-for="item in availableAssetOptions"
                  :key="item.id"
                  :label="`${item.shopName || item.name} (${item.area || item.shopArea || 0}㎡)`"
                  :value="item.id"
                />
              </el-select>
            </div>
            <div v-else>
              <div class="asset-display">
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
            </div>
            <div class="area-summary" v-if="selectedAssets.length > 0">
              <span class="label">{{ t('joint.contract.selectedShops') }}</span>
              <span class="value">{{ selectedAssets.length }} {{ t('joint.contract.selectedShopsCount', { count: selectedAssets.length }) }}</span>
              <span class="separator">|</span>
              <span class="label">{{ t('joint.contract.totalArea') }}</span>
              <span class="value">{{ totalArea }} {{ t('joint.contract.unitSqm') }}</span>
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.leaseArea')">
            <el-input-number
              v-model="formData.totalArea"
              :disabled="!isEditing"
              :precision="2"
              :controls="false"
              :min="0"
              style="width: 200px"
            />
            <span class="unit-text">{{ t('joint.contract.unitSqm') }}</span>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 合同期限 -->
      <div class="section-title">{{ t('joint.contract.sectionContractPeriod') }}</div>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.startDate')" required>
            <el-date-picker
              v-model="formData.startDate"
              :disabled="!isEditing"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.endDate')" required>
            <el-date-picker
              v-model="formData.endDate"
              :disabled="!isEditing"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.decorationStartDate')">
            <el-date-picker
              v-model="formData.decorationStartDate"
              :disabled="!isEditing"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.decorationEndDate')">
            <el-date-picker
              v-model="formData.decorationEndDate"
              :disabled="!isEditing"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.openingDate')">
            <el-date-picker
              v-model="formData.openingDate"
              :disabled="!isEditing"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

    </el-form>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { userApi } from '@/api/system/user'
import { getBusinessTypesByLevel, getChildrenByParentId } from '@/api/system/businessType'
import { getDeptList } from '@/api/dept'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const props = defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false },
  merchantOptions: { type: Array, default: () => [] },
  brandOptions: { type: Array, default: () => [] },
  assetOptions: { type: Array, default: () => [] },
  signCompanyOptions: { type: Array, default: () => [] },
  loadingMerchants: { type: Boolean, default: false },
  loadingBrands: { type: Boolean, default: false },
  loadingAssets: { type: Boolean, default: false },
  loadingSignCompanies: { type: Boolean, default: false }
})

// ==================== Recruiter ====================
const recruiterOptions = ref([])

const loadRecruiters = async () => {
  try {
    const res = await userApi.getUserList({ status: 1 })
    if (res && res.data) {
      recruiterOptions.value = Array.isArray(res.data) ? res.data : (res.data.records || [])
    }
  } catch (e) {
    console.error('加载人员列表失败:', e)
  }
}

loadRecruiters()

const handleRecruiterChange = (userId) => {
  const selected = recruiterOptions.value.find(item => item.id === userId)
  props.formData.signUserName = selected ? (selected.realName || selected.username) : ''
}

const handleMerchantChange = (merchantId) => {
  const selected = props.merchantOptions.find(item => item.id === merchantId)
  if (selected) {
    props.formData.merchantName = selected.merchantName || ''
  }
}

// ==================== 签订部门 + 销售部门 ====================
const allDepts = ref([])
const signingDeptOptions = computed(() => {
  let depts = allDepts.value.filter(d => d.status === 1)
  if (userStore.orgLevel === 2) {
    depts = depts.filter(d => String(d.orgId) === String(userStore.orgId))
  }
  return depts
})
const salesDeptOptions = computed(() => {
  let depts = allDepts.value.filter(d => d.deptCategory === 'SALES' && d.status === 1 && d.isLeaf === 1)
  if (userStore.orgLevel === 2) {
    depts = depts.filter(d => String(d.orgId) === String(userStore.orgId))
  }
  return depts
})

const loadAllDepts = async () => {
  try {
    const res = await getDeptList()
    allDepts.value = res.data || []
  } catch (e) {
    console.error('加载部门列表失败:', e)
  }
}

const handleSalesDeptChange = (deptId) => {
  const selected = salesDeptOptions.value.find(d => d.id === deptId)
  props.formData.salesDeptName = selected ? selected.deptName : ''
}

// ==================== 业态分类级联 ====================
const businessTypeOptions = ref([])
const categoryTreeData = ref([])

const loadBusinessTypes = async () => {
  try {
    const res = await getBusinessTypesByLevel(1)
    businessTypeOptions.value = res.data || []
  } catch (e) {
    console.error('加载业态列表失败:', e)
  }
}

const handleBusinessTypeChange = async (typeCode) => {
  props.formData.categoryId = null
  props.formData.categoryName = ''
  categoryTreeData.value = []

  if (!typeCode) return

  const bt = businessTypeOptions.value.find(b => b.typeCode === typeCode)
  if (!bt) return

  try {
    const res = await getChildrenByParentId(bt.id)
    const children = res.data || []
    categoryTreeData.value = children.map(c => ({
      id: c.id,
      label: c.typeName,
      value: c.id
    }))
  } catch (e) {
    console.error('加载分类列表失败:', e)
  }
}

const handleCategoryChange = (categoryId) => {
  if (!categoryId) {
    props.formData.categoryName = ''
    return
  }
  const cat = categoryTreeData.value.find(c => c.id === categoryId)
  props.formData.categoryName = cat ? cat.label : ''
}

// 初始化加载
onMounted(() => {
  loadBusinessTypes()
  loadAllDepts()
})

// 编辑模式回显：当已有 businessType 时加载分类
watch(
  () => props.formData.businessType,
  (val) => {
    if (val && categoryTreeData.value.length === 0) {
      handleBusinessTypeChange(val)
    }
  },
  { immediate: true }
)

// ==================== Brand ====================
const brandSelectValue = ref(null)

const toArray = (val) => Array.isArray(val) ? val : (val ? [val] : [])

const selectedBrands = computed(() => {
  const ids = toArray(props.formData.brandIds).map(String)
  return props.brandOptions.filter(b => ids.includes(String(b.id)))
})

const availableBrandOptions = computed(() => {
  const ids = toArray(props.formData.brandIds).map(String)
  return props.brandOptions.filter(b => !ids.includes(String(b.id)))
})

const handleBrandAdded = (val) => {
  if (val && !props.formData.brandIds?.map(String).includes(String(val))) {
    if (!props.formData.brandIds) props.formData.brandIds = []
    props.formData.brandIds.push(val)
    if (props.formData.brandIds.length === 1) {
      props.formData.mainBrandId = val
    }
  }
  nextTick(() => { brandSelectValue.value = null })
}

const handleRemoveBrand = (id) => {
  const idx = props.formData.brandIds?.findIndex(b => String(b) === String(id))
  if (idx > -1) props.formData.brandIds.splice(idx, 1)
  if (String(props.formData.mainBrandId) === String(id)) {
    props.formData.mainBrandId = props.formData.brandIds?.length > 0 ? props.formData.brandIds[0] : null
    props.formData.mainBrand = ''
  }
}

const handleSetMainBrand = (id) => {
  props.formData.mainBrandId = id
  const brand = props.brandOptions.find(b => b.id === id)
  props.formData.mainBrand = brand?.brandName || ''
}

// ==================== Sign Company ====================
const signCompanySelectValue = ref(null)

const selectedSignCompanies = computed(() => {
  const ids = toArray(props.formData.signCompanyIds).map(String)
  return props.signCompanyOptions.filter(c => ids.includes(String(c.id)))
})

const availableSignCompanyOptions = computed(() => {
  const ids = toArray(props.formData.signCompanyIds).map(String)
  return props.signCompanyOptions.filter(c => !ids.includes(String(c.id)))
})

const handleSignCompanyAdded = (val) => {
  if (val && !props.formData.signCompanyIds?.map(String).includes(String(val))) {
    if (!props.formData.signCompanyIds) props.formData.signCompanyIds = []
    props.formData.signCompanyIds.push(val)
    updateSignCompanyField()
  }
  nextTick(() => { signCompanySelectValue.value = null })
}

const handleRemoveSignCompany = (id) => {
  const idx = props.formData.signCompanyIds?.findIndex(c => String(c) === String(id))
  if (idx > -1) props.formData.signCompanyIds.splice(idx, 1)
  updateSignCompanyField()
}

const updateSignCompanyField = () => {
  const names = selectedSignCompanies.value.map(c => c.companyName || c.orgName)
  props.formData.signCompany = names.join(',')
}

// Watch signCompanyOptions to match names to IDs (for loading existing data)
watch(
  [() => props.formData.signCompany, () => props.signCompanyOptions],
  ([nameVal, options]) => {
    if (nameVal && options?.length > 0 && (!props.formData.signCompanyIds || props.formData.signCompanyIds.length === 0)) {
      const names = nameVal.split(',').map(n => n.trim()).filter(n => n)
      const matchedIds = options
        .filter(opt => names.includes(opt.companyName || opt.orgName))
        .map(opt => opt.id)
      if (matchedIds.length > 0) {
        props.formData.signCompanyIds = matchedIds
      }
    }
  },
  { immediate: true }
)

// ==================== Asset ====================
const assetSelectValue = ref(null)

const selectedAssets = computed(() => {
  const ids = toArray(props.formData.shopIds).map(String)
  return props.assetOptions.filter(a => ids.includes(String(a.id)))
})

const availableAssetOptions = computed(() => {
  const ids = toArray(props.formData.shopIds).map(String)
  return props.assetOptions.filter(a => !ids.includes(String(a.id)))
})

const totalArea = computed(() => {
  return selectedAssets.value.reduce((sum, a) => sum + (Number(a.area || a.shopArea) || 0), 0).toFixed(2)
})

const handleAssetAdded = (val) => {
  if (val && !props.formData.shopIds?.map(String).includes(String(val))) {
    if (!props.formData.shopIds) props.formData.shopIds = []
    props.formData.shopIds.push(val)
  }
  const selected = props.assetOptions.filter(a => props.formData.shopIds.map(String).includes(String(a.id)))
  props.formData.shopNames = selected.map(a => a.shopName || a.name)
  props.formData.totalArea = selected.reduce((sum, a) => sum + (Number(a.area || a.shopArea) || 0), 0)
  nextTick(() => { assetSelectValue.value = null })
}

const handleRemoveAsset = (id) => {
  const idx = props.formData.shopIds?.findIndex(s => String(s) === String(id))
  if (idx > -1) {
    props.formData.shopIds.splice(idx, 1)
    const selected = props.assetOptions.filter(a => props.formData.shopIds.map(String).includes(String(a.id)))
    props.formData.shopNames = selected.map(a => a.shopName || a.name)
    props.formData.totalArea = selected.reduce((sum, a) => sum + (Number(a.area || a.shopArea) || 0), 0)
  }
}
</script>

<style lang="scss" scoped>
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

.multi-select-area {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  min-height: 40px;
  padding: 10px;
  border: 1px dashed var(--border-base);
  border-radius: 8px;
  background: var(--bg-muted);

  .select-tag {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 4px 10px;
    border: 1px solid var(--primary);
    border-radius: 16px;
    font-size: 13px;
    color: var(--primary);
    background: var(--bg-card);
    cursor: pointer;

    &.primary {
      background: var(--primary);
      color: var(--text-inverse);
      border-color: var(--primary);

      .close {
        color: var(--text-inverse);
      }
    }

    .star-mark {
      color: var(--warning);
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
  }

  .add-tag-btn {
    min-width: 100px;

    :deep(.el-input__wrapper) {
      background: transparent;
      border: 1px dashed var(--border-base);
      border-radius: 16px;
      box-shadow: none;
      padding: 1px 10px;

      &:hover {
        border-color: var(--primary);
      }
    }

    :deep(.el-input__inner) {
      font-size: 13px;
      color: var(--text-secondary);

      &::placeholder {
        color: var(--text-secondary);
      }
    }
  }
}

.area-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: linear-gradient(135deg, var(--bg-info-light, #f0f9ff), var(--primary-lightest, #ecf5ff));
  border-radius: 8px;
  margin-top: 10px;
  border: 1px solid var(--primary-lightest, #ecf5ff);

  .label {
    font-size: 13px;
    color: var(--text-secondary);
  }

  .value {
    font-size: 16px;
    font-weight: 600;
    color: var(--primary);
  }

  .separator {
    color: var(--text-placeholder);
  }
}

.brand-hint {
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-secondary);
}

.brand-display,
.asset-display,
.company-display {
  min-height: 32px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.main-brand-tag {
  background-color: var(--primary);
  color: var(--text-inverse);
  border-color: var(--primary);
}
</style>
