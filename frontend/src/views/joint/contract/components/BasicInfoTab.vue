<template>
  <div class="basic-info-tab">
    <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">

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
          <el-form-item :label="t('joint.contract.signingDept')" prop="signDepartment">
            <el-tree-select
              v-if="isEditing"
              v-model="formData.signDepartment"
              :data="signingDeptOptions"
              :props="{ label: 'deptName', value: 'deptName', children: 'children' }"
              filterable
              clearable
              check-strictly
              :placeholder="t('joint.contract.signingDeptPlaceholder')"
              style="width: 100%"
              @change="handleSigningDeptChange"
            />
            <span v-else>{{ deptNameDisplay || formData.signDepartment || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.recruiter')" prop="signUserId">
            <el-select
              v-if="isEditing"
              v-model="formData.signUserId"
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
                :label="codeLabel(item.userCode, item.realname || item.realName || item.username)"
                :value="item.id"
              />
            </el-select>
            <span v-else>{{ signPersonDisplay || formData.signUserName || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.signDate')" prop="signDate" required>
            <el-date-picker
              v-if="isEditing"
              v-model="formData.signDate"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.signDate || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.signCompany')" prop="signCompanyIds" required>
            <el-select
              v-if="isEditing"
              v-model="formData.signCompanyIds"
              :placeholder="t('joint.contract.addCompany')"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :loading="loadingSignCompanies"
              style="width: 100%"
              :teleported="false"
              @change="handleSignCompanyChange"
            >
              <el-option
                v-for="item in signCompanyOptions"
                :key="item.id"
                :label="codeLabel(item.companyCode, item.companyName || item.orgName)"
                :value="item.id"
              />
            </el-select>
            <div v-else>
              <template v-if="selectedSignCompanies.length > 0">
                <el-tag
                  v-for="company in selectedSignCompanies"
                  :key="company.id"
                  type="info"
                  size="small"
                  style="margin-right: 4px;"
                >
                  {{ codeLabel(company.companyCode, company.companyName || company.orgName) }}
                </el-tag>
              </template>
              <template v-else-if="formData.signCompany">
                <el-tag
                  v-for="name in formData.signCompany.split(',')"
                  :key="name"
                  type="info"
                  size="small"
                  style="margin-right: 4px;"
                >
                  {{ name.trim() }}
                </el-tag>
              </template>
              <span v-else>-</span>
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 商户信息 -->
      <div class="section-title">{{ t('joint.contract.sectionMerchantInfo') }}</div>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.merchant')" prop="merchantId" required>
            <el-select
              v-if="isEditing"
              v-model="formData.merchantId"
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
                :label="codeLabel(item.merchantCode, item.merchantName)"
                :value="item.id"
              />
            </el-select>
            <span v-else>{{ selectedMerchantName || formData.merchantName || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.businessType')" prop="businessType">
            <el-select
              v-if="isEditing"
              v-model="formData.businessType"
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              :teleported="false"
              clearable
              @change="handleBusinessTypeChange"
            >
              <el-option
                v-for="item in businessTypeOptions"
                :key="item.typeCode"
                :label="codeLabel(item.typeCode, item.typeName)"
                :value="item.typeCode"
              />
            </el-select>
            <span v-else>{{ businessTypeCodeToName || formData.businessTypeName || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.category')" prop="categoryId">
            <el-tree-select
              v-if="isEditing"
              v-model="formData.categoryId"
              :disabled="!formData.businessType"
              :data="categoryTreeData"
              :placeholder="t('joint.contract.categoryPlaceholder')"
              style="width: 100%"
              :teleported="false"
              clearable
              check-strictly
              :render-after-expand="false"
              @change="handleCategoryChange"
            />
            <span v-else>{{ categoryNameDisplay || formData.categoryName || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.salesDept')" prop="salesDeptId">
            <el-tree-select
              v-if="isEditing"
              v-model="formData.salesDeptId"
              :data="salesDeptOptions"
              :props="{ label: 'deptName', value: 'id', children: 'children', disabled: (data) => data.isLeaf !== 1 }"
              filterable
              clearable
              check-strictly
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              @change="handleSalesDeptChange"
            />
            <span v-else>{{ salesDeptDisplay || formData.salesDeptName || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.brandLabel')" prop="brandIds" required>
            <el-select
              v-if="isEditing"
              v-model="formData.brandIds"
              :placeholder="t('joint.contract.addBrand')"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :loading="loadingBrands"
              style="width: 100%"
              :teleported="false"
              @change="handleBrandChange"
            >
              <el-option
                v-for="item in brandOptions"
                :key="item.id"
                :label="codeLabel(item.brandCode, item.brandName)"
                :value="item.id"
              />
            </el-select>
            <div v-else>
              <template v-if="selectedBrands.length > 0">
                <el-tag
                  v-for="brand in selectedBrands"
                  :key="brand.id"
                  :type="String(formData.mainBrandId) === String(brand.id) ? 'warning' : 'info'"
                  size="small"
                  style="margin-right: 4px;"
                >
                  <span v-if="String(formData.mainBrandId) === String(brand.id)">★ </span>
                  {{ codeLabel(brand.brandCode, brand.brandName || brand.name) }}
                </el-tag>
              </template>
              <template v-else-if="formData.mainBrand">
                <el-tag type="warning" size="small">★ {{ formData.mainBrand }}</el-tag>
              </template>
              <span v-else>-</span>
            </div>
            <div v-if="isEditing && selectedBrands.length > 0" style="margin-top: 4px;">
              <span style="font-size: 12px; color: var(--el-text-color-secondary);">
                主品牌：
                <el-button
                  v-for="brand in selectedBrands"
                  :key="brand.id"
                  :type="String(formData.mainBrandId) === String(brand.id) ? 'warning' : 'default'"
                  size="small"
                  link
                  @click="handleSetMainBrand(brand.id)"
                >
                  {{ brand.brandName || brand.name }}
                </el-button>
              </span>
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 铺位信息 -->
      <div class="section-title">{{ t('joint.contract.sectionShopInfo') }}</div>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.selectShop')" required>
            <el-select
              v-if="isEditing"
              v-model="formData.shopIds"
              :placeholder="t('joint.contract.addShop')"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :loading="loadingAssets"
              style="width: 100%"
              :teleported="false"
              @change="handleShopChange"
            >
              <el-option
                v-for="item in assetOptions"
                :key="item.id"
                :label="`${codeLabel(item.shopCode, item.shopName || item.name)} (${item.area || item.shopArea || 0}㎡)`"
                :value="item.id"
              />
            </el-select>
            <div v-else>
              <template v-if="selectedAssets.length > 0">
                <el-tag
                  v-for="asset in selectedAssets"
                  :key="asset.id"
                  type="info"
                  size="small"
                  style="margin-right: 4px; margin-bottom: 4px;"
                >
                  {{ codeLabel(asset.shopCode, asset.shopName || asset.name) }} ({{ asset.area || asset.shopArea || 0 }}㎡)
                </el-tag>
              </template>
              <template v-else-if="formData.shopNames && formData.shopNames.length > 0">
                <el-tag
                  v-for="name in formData.shopNames"
                  :key="name"
                  type="info"
                  size="small"
                  style="margin-right: 4px; margin-bottom: 4px;"
                >
                  {{ name }}
                </el-tag>
              </template>
              <span v-else>-</span>
            </div>
            <div class="area-summary" v-if="selectedAssets.length > 0 || (formData.shopNames && formData.shopNames.length > 0)">
              <span class="label">{{ t('joint.contract.selectedShops') }}</span>
              <span class="value">{{ selectedAssets.length || (formData.shopNames ? formData.shopNames.length : 0) }}</span>
              <span class="separator">|</span>
              <span class="label">{{ t('joint.contract.totalArea') }}</span>
              <span class="value">{{ formData.totalArea || totalArea }} {{ t('joint.contract.unitSqm') }}</span>
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.leaseArea')">
            <el-input-number
              v-model="formData.totalArea"
              :disabled="!isEditing"
              :precision="2"
              :min="0"
              controls-position="right"
              style="width: 100%"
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
              v-if="isEditing"
              v-model="formData.startDate"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.startDate || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.endDate')" required>
            <el-date-picker
              v-if="isEditing"
              v-model="formData.endDate"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.endDate || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.decorationStartDate')">
            <el-date-picker
              v-if="isEditing"
              v-model="formData.decorationStartDate"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.decorationStartDate || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.decorationEndDate')">
            <el-date-picker
              v-if="isEditing"
              v-model="formData.decorationEndDate"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.decorationEndDate || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('joint.contract.openingDate')">
            <el-date-picker
              v-if="isEditing"
              v-model="formData.openingDate"
              type="date"
              :placeholder="t('common.selectDate') || 'Select date'"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.openingDate || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

    </el-form>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { userApi } from '@/api/system/user'
import { getBusinessTypesByLevel, getChildrenByParentId } from '@/api/system/businessType'
import { getDeptTree } from '@/api/dept'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const codeLabel = (code, name) => code ? code + ' - ' + name : (name || '')
const findInTree = (nodes, predicate) => {
  if (!nodes) return null
  for (const n of nodes) {
    if (predicate(n)) return n
    const found = findInTree(n.children, predicate)
    if (found) return found
  }
  return null
}
const filterDeptTree = (nodes, predicate) => {
  if (!nodes || !nodes.length) return []
  const result = []
  for (const node of nodes) {
    const children = filterDeptTree(node.children, predicate)
    if (predicate(node) || children.length > 0) {
      result.push({ ...node, children: children.length > 0 ? children : undefined })
    }
  }
  return result
}
const formRef = ref(null)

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
  props.formData.signUserName = selected ? (selected.realname || selected.realName || selected.username) : ''
}

const handleMerchantChange = (merchantId) => {
  const selected = props.merchantOptions.find(item => item.id === merchantId)
  if (selected) {
    props.formData.merchantName = selected.merchantName || ''
  }
}

// ==================== 签订部门 + 销售部门 ====================
const deptTree = ref([])
const signingDeptOptions = computed(() => {
  return deptTree.value
})
const salesDeptOptions = computed(() => {
  return filterDeptTree(deptTree.value, d => d.deptCategory === 'SALES' && d.status === 1)
})

const loadAllDepts = async () => {
  try {
    const orgLevel = Number(userStore.orgLevel)
    const orgId = orgLevel === 2 ? userStore.orgId : undefined
    const res = await getDeptTree(orgId)
    deptTree.value = res.data || []
  } catch (e) {
    console.error('加载部门列表失败:', e)
  }
}

const handleSalesDeptChange = (deptId) => {
  const selected = findInTree(salesDeptOptions.value, d => String(d.id) === String(deptId))
  props.formData.salesDeptName = selected ? selected.deptName : ''
  if (selected) {
    const orgId = selected.orgId || findOrgIdFromDept(deptTree.value, d => String(d.id) === String(deptId))
    if (orgId) props.formData.orgId = orgId
  }
}

const handleSigningDeptChange = (deptName) => {
  if (!deptName) return
  const selected = findInTree(signingDeptOptions.value, d => d.deptName === deptName)
  if (selected) {
    const orgId = selected.orgId || findOrgIdFromDept(deptTree.value, d => d.deptName === deptName)
    if (orgId) props.formData.orgId = orgId
  }
}

// 从部门树向上查找 orgId（当前节点没有则取父节点的）
const findOrgIdFromDept = (nodes, predicate, parentOrgId = null) => {
  if (!nodes) return parentOrgId
  for (const n of nodes) {
    const currentOrgId = n.orgId || parentOrgId
    if (predicate(n)) return currentOrgId
    const found = findOrgIdFromDept(n.children, predicate, currentOrgId)
    if (found) return found
  }
  return null
}

// ==================== Read-only Display Computeds ====================
const deptNameDisplay = computed(() => {
  if (!props.formData.signDepartment) return ''
  const dept = findInTree(signingDeptOptions.value, d => d.deptName === props.formData.signDepartment)
  if (dept) return codeLabel(dept.deptCode, dept.deptName)
  return ''
})

const signPersonDisplay = computed(() => {
  if (!props.formData.signUserId) return ''
  const user = recruiterOptions.value.find(u => String(u.id) === String(props.formData.signUserId))
  if (user) return codeLabel(user.userCode, user.realname || user.realName || user.username)
  return ''
})

const selectedMerchantName = computed(() => {
  if (!props.formData.merchantId) return ''
  const merchant = props.merchantOptions.find(m => String(m.id) === String(props.formData.merchantId))
  if (merchant) return codeLabel(merchant.merchantCode, merchant.merchantName)
  return ''
})

const businessTypeCodeToName = computed(() => {
  if (!props.formData.businessType) return ''
  const bt = businessTypeOptions.value.find(b => b.typeCode === props.formData.businessType)
  if (bt) return codeLabel(bt.typeCode, bt.typeName)
  return ''
})

const categoryNameDisplay = computed(() => {
  if (!props.formData.categoryId) return ''
  const cat = categoryTreeData.value.find(c => String(c.id) === String(props.formData.categoryId))
  if (cat) return cat.label
  return ''
})

const salesDeptDisplay = computed(() => {
  if (!props.formData.salesDeptId) return ''
  const dept = findInTree(salesDeptOptions.value, d => String(d.id) === String(props.formData.salesDeptId))
  if (dept) return codeLabel(dept.deptCode, dept.deptName)
  return ''
})

// ==================== Form Rules ====================
const formRules = reactive({
  signDepartment: [{ required: true, message: t('joint.contract.signingDeptRequired'), trigger: 'change' }],
  signUserId: [{ required: true, message: t('joint.contract.recruiterRequired'), trigger: 'change' }],
  merchantId: [{ required: true, message: t('joint.contract.merchantRequired'), trigger: 'change' }],
  businessType: [{ required: true, message: t('joint.contract.businessTypeRequired'), trigger: 'change' }],
  categoryId: [{ required: true, message: t('joint.contract.categoryRequired'), trigger: 'change' }],
  salesDeptId: [{ required: true, message: t('joint.contract.salesDeptRequired'), trigger: 'change' }],
  brandIds: [{
    validator: (rule, value, callback) => {
      if (!value || value.length === 0) {
        callback(new Error(t('joint.contract.brandRequired')))
      } else {
        callback()
      }
    }, trigger: 'change'
  }],
  signCompanyIds: [{
    validator: (rule, value, callback) => {
      if (!value || value.length === 0) {
        callback(new Error(t('joint.contract.signCompanyRequired')))
      } else {
        callback()
      }
    }, trigger: 'change'
  }],
  signDate: [{ required: true, message: t('joint.contract.signDateRequired'), trigger: 'change' }]
})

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

const loadCategoryTree = async (typeCode) => {
  if (!typeCode) return
  const bt = businessTypeOptions.value.find(b => b.typeCode === typeCode)
  if (!bt) return
  try {
    const res = await getChildrenByParentId(bt.id)
    const children = res.data || []
    categoryTreeData.value = children.map(c => ({
      id: c.id,
      label: codeLabel(c.typeCode, c.typeName),
      value: c.id
    }))
  } catch (e) {
    console.error('加载分类列表失败:', e)
  }
}

const handleBusinessTypeChange = async (typeCode) => {
  props.formData.categoryId = null
  props.formData.categoryName = ''
  categoryTreeData.value = []

  if (!typeCode) return
  await loadCategoryTree(typeCode)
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

// 编辑模式回显：当已有 businessType 且选项已加载时加载分类
watch(
  [() => props.formData.businessType, () => businessTypeOptions.value.length],
  ([val, optLen]) => {
    if (val && optLen > 0 && categoryTreeData.value.length === 0) {
      loadCategoryTree(val)
    }
  },
  { immediate: true }
)

// ==================== Brand ====================
const toArray = (val) => Array.isArray(val) ? val : (val ? [val] : [])

const selectedBrands = computed(() => {
  const ids = toArray(props.formData.brandIds).map(String)
  return props.brandOptions.filter(b => ids.includes(String(b.id)))
})

const handleBrandChange = (values) => {
  if (values.length > 0 && !props.formData.mainBrandId) {
    props.formData.mainBrandId = values[0]
    const brand = props.brandOptions.find(b => b.id === values[0])
    props.formData.mainBrand = brand?.brandName || ''
  }
  if (values.length === 0) {
    props.formData.mainBrandId = null
    props.formData.mainBrand = ''
  }
  if (props.formData.mainBrandId && !values.includes(props.formData.mainBrandId)) {
    props.formData.mainBrandId = values.length > 0 ? values[0] : null
    const brand = props.brandOptions.find(b => b.id === values[0])
    props.formData.mainBrand = brand?.brandName || ''
  }
}

const handleSetMainBrand = (id) => {
  props.formData.mainBrandId = id
  const brand = props.brandOptions.find(b => b.id === id)
  props.formData.mainBrand = brand?.brandName || ''
}

// ==================== Sign Company ====================
const selectedSignCompanies = computed(() => {
  const ids = toArray(props.formData.signCompanyIds).map(String)
  return props.signCompanyOptions.filter(c => ids.includes(String(c.id)))
})

const handleSignCompanyChange = () => {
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
const selectedAssets = computed(() => {
  const ids = toArray(props.formData.shopIds).map(String)
  return props.assetOptions.filter(a => ids.includes(String(a.id)))
})

const totalArea = computed(() => {
  return selectedAssets.value.reduce((sum, a) => sum + (Number(a.area || a.shopArea) || 0), 0).toFixed(2)
})

const handleShopChange = (values) => {
  const selected = props.assetOptions.filter(a => values.map(String).includes(String(a.id)))
  props.formData.shopNames = selected.map(a => a.shopName || a.name)
  props.formData.totalArea = selected.reduce((sum, a) => sum + (Number(a.area || a.shopArea) || 0), 0)
}

// ==================== Validate ====================
const validate = async () => {
  if (!formRef.value) return true
  return formRef.value.validate()
}

defineExpose({ validate })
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

  &.compact {
    min-height: 36px;
    padding: 6px 8px;
    gap: 4px;

    .select-tag {
      padding: 2px 8px;
      font-size: 12px;
    }

    .add-tag-btn {
      min-width: 60px;
    }
  }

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
