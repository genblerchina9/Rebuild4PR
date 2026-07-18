<template>
  <div class="basic-info-tab">
    <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">

      <!-- 合同基础 -->
      <div class="section-title">合同基础</div>
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="合同编号">
            <el-input v-model="formData.contractNo" disabled placeholder="自动生成" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="手工编号">
            <el-input v-model="formData.manualNo" :disabled="!isEditing" placeholder="请输入手工编号" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="签订部门" prop="signDepartment">
            <el-tree-select
              v-if="isEditing"
              v-model="formData.signDepartment"
              :data="deptOptions"
              :props="{ label: (data) => codeLabel(data.deptCode, data.deptName), value: 'deptName', children: 'children' }"
              filterable
              clearable
              check-strictly
              placeholder="请选择签订部门"
              style="width: 100%"
            />
            <span v-else>{{ signDeptDisplay || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="签订人" prop="signUserId">
            <el-select
              v-if="isEditing"
              v-model="formData.signUserId"
              filterable
              clearable
              placeholder="请选择签订人"
              style="width: 100%"
              :teleported="false"
              @change="handleSignUserChange"
            >
              <el-option
                v-for="item in userOptions"
                :key="item.id"
                :label="item.realname || item.realName || item.username"
                :value="item.id"
              />
            </el-select>
            <span v-else>{{ formData.signUserName || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="签订日期" prop="signDate">
            <el-date-picker
              v-if="isEditing"
              v-model="formData.signDate"
              type="date"
              placeholder="请选择签订日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.signDate || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="收费主体" prop="signCompanyIds">
            <el-select
              v-if="isEditing"
              v-model="formData.signCompanyIds"
              placeholder="请选择收费主体"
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
              <template v-if="selectedSignCompanyLabels.length > 0">
                <el-tag
                  v-for="label in selectedSignCompanyLabels"
                  :key="label"
                  type="info"
                  size="small"
                  style="margin-right: 4px;"
                >{{ label }}</el-tag>
              </template>
              <span v-else>-</span>
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 供应商信息 -->
      <div class="section-title">供应商信息</div>
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="供应商" prop="supplierId">
            <el-select
              v-if="isEditing"
              v-model="formData.supplierId"
              filterable
              :loading="loadingSuppliers"
              placeholder="请选择供应商"
              style="width: 100%"
              :teleported="false"
              @change="handleSupplierChange"
            >
              <el-option
                v-for="item in supplierOptions"
                :key="item.id"
                :label="codeLabel(item.merchantCode, item.merchantName || item.name)"
                :value="item.id"
              />
            </el-select>
            <span v-else>{{ selectedSupplierLabel || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="经营业态" prop="businessType">
            <el-select
              v-if="isEditing"
              v-model="formData.businessType"
              placeholder="请选择业态"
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
            <span v-else>{{ businessTypeDisplay || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="经营分类" prop="categoryId">
            <el-tree-select
              v-if="isEditing"
              v-model="formData.categoryId"
              :disabled="!formData.businessType"
              :data="categoryTreeData"
              placeholder="请选择经营分类"
              style="width: 100%"
              :teleported="false"
              clearable
              check-strictly
              :render-after-expand="false"
              @change="handleCategoryChange"
            />
            <span v-else>{{ formData.categoryName || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="品牌" prop="brandIds">
            <el-select
              v-if="isEditing"
              v-model="formData.brandIds"
              placeholder="请选择品牌"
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
                :label="codeLabel(item.brandCode, item.brandName || item.name)"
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
                  <span v-if="String(formData.mainBrandId) === String(brand.id)">&#9733; </span>
                  {{ codeLabel(brand.brandCode, brand.brandName || brand.name) }}
                </el-tag>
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
                >{{ brand.brandName || brand.name }}</el-button>
              </span>
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 铺位信息 -->
      <div class="section-title">铺位信息</div>
      <el-row :gutter="20">
        <el-col :span="16">
          <el-form-item label="铺位" prop="shopIds">
            <el-select
              v-if="isEditing"
              v-model="formData.shopIds"
              placeholder="请选择铺位"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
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
                >{{ name }}</el-tag>
              </template>
              <span v-else>-</span>
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="租赁面积(㎡)">
            <el-input-number
              v-model="formData.totalArea"
              :disabled="!isEditing"
              :precision="2"
              :min="0"
              :controls="false"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 采购信息 -->
      <div class="section-title">采购信息</div>
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="采购方式" prop="purchaseMode">
            <el-select
              v-if="isEditing"
              v-model="formData.purchaseMode"
              placeholder="请选择采购方式"
              style="width: 100%"
              :teleported="false"
            >
              <el-option label="直采" value="DIRECT" />
              <el-option label="买断" value="BUYOUT" />
              <el-option label="代销" value="CONSIGNMENT" />
            </el-select>
            <span v-else>{{ getPurchaseModeLabel(formData.purchaseMode) }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="开始日期" prop="startDate">
            <el-date-picker
              v-if="isEditing"
              v-model="formData.startDate"
              type="date"
              placeholder="请选择开始日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.startDate || '-' }}</span>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="结束日期" prop="endDate">
            <el-date-picker
              v-if="isEditing"
              v-model="formData.endDate"
              type="date"
              placeholder="请选择结束日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
            <span v-else>{{ formData.endDate || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="税率(%)">
            <el-input-number
              v-model="formData.taxRate"
              :disabled="!isEditing"
              :min="0"
              :max="100"
              :precision="2"
              :controls="false"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="付款条件">
            <el-input v-model="formData.paymentTerms" :disabled="!isEditing" placeholder="请输入付款条件" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="16">
          <el-form-item label="采购部门" prop="deptIds">
            <el-tree-select
              v-if="isEditing"
              v-model="formData.deptIds"
              :data="deptOptions"
              :props="{ label: (data) => codeLabel(data.deptCode, data.deptName), value: 'id', children: 'children' }"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
              check-strictly
              placeholder="请选择采购部门(可多选)"
              style="width: 100%"
              :teleported="false"
            />
            <div v-else>
              <template v-if="deptDisplayNames.length > 0">
                <el-tag v-for="name in deptDisplayNames" :key="name" type="info" size="small" style="margin-right: 4px;">{{ name }}</el-tag>
              </template>
              <span v-else>-</span>
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="销售部门" prop="saleDeptId">
            <el-tree-select
              v-if="isEditing"
              v-model="formData.saleDeptId"
              :data="deptOptions"
              :props="{ label: (data) => codeLabel(data.deptCode, data.deptName), value: 'id', children: 'children' }"
              filterable
              clearable
              check-strictly
              placeholder="请选择销售部门"
              style="width: 100%"
              :teleported="false"
              @change="handleSaleDeptChange"
            />
            <span v-else>{{ saleDeptDisplay || '-' }}</span>
          </el-form-item>
        </el-col>
      </el-row>

    </el-form>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, reactive } from 'vue'
import { userApi } from '@/api/system/user'
import { getDeptTree } from '@/api/dept'
import { getAvailableSignCompanies } from '@/api/system/signCompany'
import { getBusinessTypesByLevel, getChildrenByParentId } from '@/api/system/businessType'
import { getBrandsByScene } from '@/api/merchant/brand'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false },
  supplierOptions: { type: Array, default: () => [] },
  loadingSuppliers: { type: Boolean, default: false },
  assetOptions: { type: Array, default: () => [] }
})

const userStore = useUserStore()
const formRef = ref(null)

// 下拉选项
const userOptions = ref([])
const deptOptions = ref([])
const signCompanyOptions = ref([])
const loadingSignCompanies = ref(false)
const brandOptions = ref([])
const loadingBrands = ref(false)

// 业态分类
const businessTypeOptions = ref([])
const categoryTreeData = ref([])

const codeLabel = (code, name) => code ? code + ' - ' + name : (name || '')

// ==================== 查看模式回显（照抄联营合同 computed 方式） ====================

const toArray = (val) => Array.isArray(val) ? val : (val ? [val] : [])

// 供应商回显
const selectedSupplierLabel = computed(() => {
  if (!props.formData.supplierId) return props.formData.supplierName || ''
  const supplier = props.supplierOptions.find(s => String(s.id) === String(props.formData.supplierId))
  return supplier ? codeLabel(supplier.merchantCode, supplier.merchantName || supplier.name) : (props.formData.supplierName || '')
})

// 业态回显
const businessTypeDisplay = computed(() => {
  if (!props.formData.businessType) return ''
  const bt = businessTypeOptions.value.find(b => b.typeCode === props.formData.businessType)
  return bt ? codeLabel(bt.typeCode, bt.typeName) : ''
})

// 收费主体回显
const selectedSignCompanyLabels = computed(() => {
  const ids = toArray(props.formData.signCompanyIds).map(String)
  if (ids.length > 0) {
    return ids.map(id => {
      const company = signCompanyOptions.value.find(c => String(c.id) === id)
      return company ? codeLabel(company.companyCode, company.companyName || company.orgName) : ''
    }).filter(Boolean)
  }
  // fallback: 从 signCompany 字符串回显
  if (props.formData.signCompany) {
    return props.formData.signCompany.split(',').map(n => n.trim()).filter(Boolean)
  }
  return []
})

// 签订部门回显
const signDeptDisplay = computed(() => {
  if (!props.formData.signDepartment) return ''
  const dept = findInTree(deptOptions.value, d => d.deptName === props.formData.signDepartment)
  return dept ? codeLabel(dept.deptCode, dept.deptName) : (props.formData.signDepartment || '')
})

// 采购部门回显
const deptDisplayNames = computed(() => {
  const ids = (toArray(props.formData.deptIds)).map(String)
  if (ids.length === 0) return []
  const names = []
  const collect = (nodes) => {
    if (!nodes) return
    for (const n of nodes) {
      if (ids.includes(String(n.id))) names.push(codeLabel(n.deptCode, n.deptName))
      collect(n.children)
    }
  }
  collect(deptOptions.value)
  return names
})

// 销售部门回显
const saleDeptDisplay = computed(() => {
  if (!props.formData.saleDeptId) return props.formData.saleDeptName || ''
  const dept = findInTree(deptOptions.value, d => String(d.id) === String(props.formData.saleDeptId))
  return dept ? codeLabel(dept.deptCode, dept.deptName) : (props.formData.saleDeptName || '')
})

// 品牌回显
const selectedBrands = computed(() => {
  const ids = toArray(props.formData.brandIds).map(String)
  return brandOptions.value.filter(b => ids.includes(String(b.id)))
})

// 铺位回显
const selectedAssets = computed(() => {
  const ids = toArray(props.formData.shopIds).map(String)
  return props.assetOptions.filter(a => ids.includes(String(a.id)))
})

// ==================== 数据加载 ====================

const loadUsers = async () => {
  try {
    const res = await userApi.getUserList({ status: 1 })
    if (res && res.data) {
      userOptions.value = Array.isArray(res.data) ? res.data : (res.data.records || [])
    }
  } catch (e) {
    console.error('加载人员列表失败:', e)
  }
}

const loadDepts = async () => {
  try {
    const orgLevel = Number(userStore.orgLevel)
    const orgId = orgLevel === 2 ? userStore.orgId : undefined
    const res = await getDeptTree(orgId)
    deptOptions.value = res.data || []
  } catch (e) {
    console.error('加载部门列表失败:', e)
  }
}

const loadSignCompanies = async () => {
  loadingSignCompanies.value = true
  try {
    const res = await getAvailableSignCompanies()
    signCompanyOptions.value = res.data || []
  } catch (e) {
    console.error('加载签约主体失败:', e)
  } finally {
    loadingSignCompanies.value = false
  }
}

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

const loadBrands = async () => {
  loadingBrands.value = true
  try {
    const res = await getBrandsByScene('CONTRACT').catch(() => ({ data: [] }))
    brandOptions.value = res.data || []
  } catch (e) {
    console.error('加载品牌列表失败:', e)
  } finally {
    loadingBrands.value = false
  }
}

onMounted(() => {
  loadUsers()
  loadDepts()
  loadSignCompanies()
  loadBusinessTypes()
  loadBrands()
})

// 编辑模式回显：有 businessType 且选项已加载时加载分类
watch(
  [() => props.formData.businessType, () => businessTypeOptions.value.length],
  ([val, optLen]) => {
    if (val && optLen > 0 && categoryTreeData.value.length === 0) {
      loadCategoryTree(val)
    }
  },
  { immediate: true }
)

// ==================== 辅助函数 ====================

const findInTree = (nodes, predicate) => {
  if (!nodes) return null
  for (const n of nodes) {
    if (predicate(n)) return n
    const found = findInTree(n.children, predicate)
    if (found) return found
  }
  return null
}

const getPurchaseModeLabel = (mode) => {
  const map = { DIRECT: '直采', BUYOUT: '买断', CONSIGNMENT: '代销' }
  return map[mode] || mode || '-'
}

// ==================== 事件处理 ====================

const handleSignUserChange = (userId) => {
  const user = userOptions.value.find(u => String(u.id) === String(userId))
  props.formData.signUserName = user ? (user.realname || user.realName || user.username) : ''
}

const handleSignCompanyChange = () => {
  const ids = (props.formData.signCompanyIds || []).map(String)
  const names = signCompanyOptions.value
    .filter(c => ids.includes(String(c.id)))
    .map(c => c.companyName || c.orgName)
  props.formData.signCompany = names.join(',')
}

const handleSupplierChange = (supplierId) => {
  const supplier = props.supplierOptions.find(s => String(s.id) === String(supplierId))
  props.formData.supplierName = supplier ? (supplier.merchantName || supplier.name) : ''
}

const handleSaleDeptChange = (deptId) => {
  const dept = findInTree(deptOptions.value, d => String(d.id) === String(deptId))
  props.formData.saleDeptName = dept ? dept.deptName : ''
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

const handleBrandChange = (values) => {
  if (values.length > 0 && !props.formData.mainBrandId) {
    props.formData.mainBrandId = values[0]
    const brand = brandOptions.value.find(b => b.id === values[0])
    props.formData.mainBrand = brand?.brandName || ''
  }
  if (values.length === 0) {
    props.formData.mainBrandId = null
    props.formData.mainBrand = ''
  }
  if (props.formData.mainBrandId && !values.includes(props.formData.mainBrandId)) {
    props.formData.mainBrandId = values.length > 0 ? values[0] : null
    const brand = brandOptions.value.find(b => b.id === values[0])
    props.formData.mainBrand = brand?.brandName || ''
  }
}

const handleSetMainBrand = (id) => {
  props.formData.mainBrandId = id
  const brand = brandOptions.value.find(b => b.id === id)
  props.formData.mainBrand = brand?.brandName || ''
}

const handleShopChange = (values) => {
  const selected = props.assetOptions.filter(a => values.map(String).includes(String(a.id)))
  props.formData.shopNames = selected.map(a => a.shopName || a.name)
  props.formData.totalArea = selected.reduce((sum, a) => sum + (Number(a.area || a.shopArea) || 0), 0)
}

// ==================== 表单校验 ====================

const formRules = reactive({
  signDepartment: [{ required: true, message: '请选择签订部门', trigger: 'change' }],
  signUserId: [{ required: true, message: '请选择签订人', trigger: 'change' }],
  signDate: [{ required: true, message: '请选择签订日期', trigger: 'change' }],
  signCompanyIds: [{
    required: true, type: 'array', min: 1, message: '请选择收费主体', trigger: 'change'
  }],
  supplierId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  businessType: [{ required: true, message: '请选择经营业态', trigger: 'change' }],
  categoryId: [{ required: true, message: '请选择经营分类', trigger: 'change' }],
  brandIds: [{
    required: true, type: 'array', min: 1, message: '请选择品牌', trigger: 'change'
  }],
  purchaseMode: [{ required: true, message: '请选择采购方式', trigger: 'change' }],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  endDate: [{ required: true, message: '请选择结束日期', trigger: 'change' }],
  deptIds: [{
    required: true, type: 'array', min: 1, message: '请选择采购部门', trigger: 'change'
  }],
  shopIds: [{
    required: true, type: 'array', min: 1, message: '请选择铺位', trigger: 'change'
  }],
  saleDeptId: [{ required: true, message: '请选择销售部门', trigger: 'change' }]
})

const validate = () => formRef.value?.validate()

defineExpose({ validate, signCompanyOptions })
</script>

<style lang="scss" scoped>
.basic-info-tab {
  :deep(.el-card__body) {
    padding: 16px 20px;
  }
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

.mt-16 {
  margin-top: 16px;
}
</style>
