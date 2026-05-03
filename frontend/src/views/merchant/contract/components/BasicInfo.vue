<template>
  <div class="basic-info">
    <!-- 区块1: 合同基础 -->
    <div class="section-title">{{ t('merchant.contract.basicInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.contractNo')">
          <el-input v-model="formData.contractNo" disabled :placeholder="t('merchant.contract.autoGenerate')" />
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.manualContractNo')">
          <el-input v-model="formData.manualContractNo" :disabled="!isEditing" :placeholder="t('common.inputPlaceholder')" />
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.signingDept')" prop="deptId">
          <el-tree-select
            v-if="isEditing"
            v-model="formData.deptId"
            :data="deptOptions"
            :props="{ label: 'deptName', value: 'id', children: 'children' }"
            filterable
            clearable
            check-strictly
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            @change="handleDeptChange"
          />
          <span v-else>{{ deptNameDisplay }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.signingPerson')" prop="signPersonId">
          <el-select
            v-if="isEditing"
            v-model="formData.signPersonId"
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
              :label="codeLabel(item.userCode, item.realname || item.realName || item.username)"
              :value="item.id"
            />
          </el-select>
          <span v-else>{{ signPersonDisplay }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.signDate')" prop="signDate" required>
          <el-date-picker
            v-if="isEditing"
            v-model="formData.signDate"
            type="date"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            value-format="YYYY-MM-DD"
            :teleported="false"
          />
          <span v-else>{{ formData.signDate || '-' }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.signingCompany')" prop="signCompanyIds">
          <!-- 收费主体多选区域 -->
          <div class="multi-select-area compact" v-if="isEditing && !isAmendment">
            <template v-if="selectedSignCompanies.length > 0">
              <span
                v-for="company in selectedSignCompanies"
                :key="company.id"
                class="select-tag"
              >
                {{ codeLabel(company.companyCode, company.companyName || company.orgName) }}
                <span class="close" @click="handleRemoveSignCompany(company.id)">&times;</span>
              </span>
            </template>
            <el-select
              v-model="signCompanySelectValues"
              :placeholder="t('merchant.contract.addCompany')"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :loading="loadingSignCompanies"
              class="add-tag-btn"
              :teleported="false"
              @change="handleAddSignCompanies"
            >
              <el-option
                v-for="item in availableSignCompanyOptions"
                :key="item.id"
                :label="codeLabel(item.companyCode, item.companyName || item.orgName)"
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
              {{ codeLabel(company.companyCode, company.companyName || company.orgName) }}
            </el-tag>
            <span v-if="selectedSignCompanies.length === 0">-</span>
          </div>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块2: 商户信息 -->
    <div class="section-title">{{ t('merchant.contract.merchantInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.merchant')" prop="merchantId">
          <!-- 变更模式下显示只读文本 -->
          <el-input
            v-if="isAmendment"
            :model-value="selectedMerchantName"
            disabled
            :placeholder="t('common.selectPlaceholder')"
          />
          <el-select
            v-else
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
              :label="codeLabel(item.merchantCode, item.merchantName || item.name)"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.businessType')" prop="businessType">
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
              :key="item.id"
              :label="codeLabel(item.typeCode, item.typeName)"
              :value="item.typeCode"
            />
          </el-select>
          <span v-else>{{ businessTypeCodeToName || formData.businessTypeName || '-' }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.category')" prop="categoryId">
          <el-tree-select
            v-if="isEditing"
            v-model="formData.categoryId"
            :disabled="!formData.businessType"
            :data="categoryTreeData"
            :placeholder="t('merchant.contract.categoryPlaceholder')"
            style="width: 100%"
            :teleported="false"
            clearable
            check-strictly
            :render-after-expand="false"
            @change="handleCategoryChange"
          />
          <span v-else>{{ categoryNameDisplay }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.salesDept')" prop="salesDeptId">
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
          <span v-else>{{ salesDeptDisplay }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.brandName')" prop="brandIds">
          <!-- 品牌多选区域 -->
          <div class="multi-select-area compact" v-if="isEditing && !isAmendment">
            <template v-if="selectedBrands.length > 0">
              <span
                v-for="brand in selectedBrands"
                :key="brand.id"
                class="select-tag"
                :class="{ primary: String(formData.mainBrandId) === String(brand.id) }"
                @click="handleSetMainBrand(brand.id)"
              >
                <span v-if="String(formData.mainBrandId) === String(brand.id)" class="star-mark">★</span>
                {{ codeLabel(brand.brandCode, brand.brandName || brand.name) }}
                <span class="close" @click.stop="handleRemoveBrand(brand.id)">&times;</span>
              </span>
            </template>
            <el-select
              v-model="brandSelectValues"
              :placeholder="t('merchant.contract.addBrand')"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :loading="loadingBrands"
              class="add-tag-btn"
              :teleported="false"
              @change="handleAddBrands"
            >
              <el-option
                v-for="item in availableBrandOptions"
                :key="item.id"
                :label="codeLabel(item.brandCode, item.brandName)"
                :value="item.id"
              />
            </el-select>
          </div>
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
              {{ codeLabel(brand.brandCode, brand.brandName || brand.name) }}
            </el-tag>
            <span v-if="selectedBrands.length === 0">-</span>
          </div>
          <div class="brand-hint" v-if="isEditing && selectedBrands.length > 0">
            {{ t('merchant.contract.clickToSetMainBrand') }}
          </div>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块3: 资产信息 -->
    <div class="section-title">{{ t('merchant.contract.assetInfo') }}</div>
    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.assetType')" prop="assetType">
          <el-select
            v-if="isEditing && !isAmendment && !formData.intentionId"
            v-model="formData.assetType"
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            :teleported="false"
            @change="handleAssetTypeChange"
          >
            <el-option
              v-for="item in assetTypeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <span v-else>{{ currentAssetTypeName }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="currentAssetLabel" prop="assetIds">
          <!-- 资产多选区域 -->
          <div class="multi-select-area compact" v-if="isEditing && !isAmendment && !formData.intentionId">
            <template v-if="selectedAssets.length > 0">
              <span
                v-for="asset in selectedAssets"
                :key="asset.id"
                class="select-tag"
              >
                {{ asset.name || asset.shopName }} ({{ getAssetDisplayInfo(asset) }})
                <span class="close" @click="handleRemoveAsset(asset.id)">&times;</span>
              </span>
            </template>
            <el-select
              v-model="assetSelectValues"
              :placeholder="currentAssetPlaceholder"
              filterable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :loading="loadingAssets"
              class="add-tag-btn"
              :teleported="false"
              @change="handleAddAssets"
            >
              <el-option
                v-for="item in availableAssetOptions"
                :key="item.id"
                :label="`${item.name || item.shopName} (${getAssetDisplayInfo(item)})`"
                :value="item.id"
                :disabled="item.status && item.status !== 'AVAILABLE'"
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
              {{ asset.name || asset.shopName }} ({{ getAssetDisplayInfo(asset) }})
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
              {{ asset.name || asset.shopName }} ({{ getAssetDisplayInfo(asset) }})
            </el-tag>
            <span v-if="selectedAssets.length === 0">-</span>
          </div>
          <!-- 资产合计信息 -->
          <div class="area-summary" v-if="selectedAssets.length > 0">
            <template v-if="showAreaFields">
              <span class="label">{{ t('merchant.contract.selectedShops') }}</span>
              <span class="value">{{ selectedAssets.length }} {{ t('merchant.contract.unitCount') }}</span>
              <span class="separator">|</span>
              <span class="label">{{ t('merchant.contract.totalArea') }}</span>
              <span class="value">{{ totalArea.toFixed(2) }} {{ t('merchant.contract.unitSqm') }}</span>
            </template>
            <template v-else>
              <span class="label">{{ t('merchant.contract.selectedCount') }}</span>
              <span class="value">{{ selectedAssets.length }} {{ t('merchant.contract.unitCount') }}</span>
            </template>
          </div>
          <!-- 参考价提示 -->
          <div class="ref-price-hint" v-if="selectedAssets.length > 0 && hasRefPrice">
            {{ t('merchant.contract.refPriceHint') }}：{{ refPriceSummary }}
          </div>
        </el-form-item>
      </el-col>
      <el-col :span="8" v-if="showAreaFields">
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
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.contractStart')" prop="contractStart">
          <el-date-picker
            v-model="formData.contractStart"
            :disabled="isMainFieldDisabled"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.contractEnd')" prop="contractEnd">
          <el-date-picker
            v-model="formData.contractEnd"
            :disabled="isContractEndDisabled"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('merchant.contract.selectDate')"
            style="width: 100%"
            :teleported="false"
            :disabled-date="contractEndDisabledDate"
          />
          <div v-if="isAmendment && originalContractEnd" class="field-hint">
            {{ t('merchant.contract.canOnlyExtend') }}
          </div>
        </el-form-item>
      </el-col>
      <el-col :span="8">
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
      <el-col :span="8">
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
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.openingDate')" prop="openingDate">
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

    <!-- 区块5: 收款方式 & 商品信息 -->
    <div class="section-title" style="display: flex; align-items: center; justify-content: space-between;">
      <span>{{ t('merchant.contract.paymentCollectionInfo') }}</span>
      <el-button type="primary" plain size="small" @click="openProductDialog" :disabled="!formData.id">
        <Icon name="Package" :size="14" />
        {{ t('merchant.product.viewProductList') }}
      </el-button>
    </div>
    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.paymentCollectionType')">
          <el-select
            v-if="isEditing"
            v-model="formData.paymentCollectionType"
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
          <span v-else>{{ paymentCollectionTypeLabel }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('merchant.contract.salesCollectionMethod')">
          <el-select
            v-if="isEditing"
            v-model="formData.salesCollectionMethod"
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            :teleported="false"
            clearable
          >
            <el-option :label="t('merchant.contract.salesMethodPOS')" value="POS" />
            <el-option :label="t('merchant.contract.salesMethodMerchant')" value="MERCHANT_REPORT" />
            <el-option :label="t('merchant.contract.salesMethodAuto')" value="AUTO_COLLECT" />
            <el-option :label="t('merchant.contract.salesMethodOther')" value="OTHER" />
          </el-select>
          <span v-else>{{ salesCollectionMethodLabel }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 商品列表弹窗 -->
    <el-dialog
      v-model="productDialogVisible"
      :title="t('merchant.product.title')"
      width="720px"
      destroy-on-close
    >
      <el-table
        v-loading="productDialogLoading"
        :data="productDialogData"
        border
        size="small"
        style="width: 100%"
      >
        <el-table-column :label="t('merchant.product.productCode')" prop="productCode" width="140" />
        <el-table-column :label="t('merchant.product.productName')" prop="productName" min-width="160" />
        <el-table-column :label="t('merchant.product.commissionRate')" prop="commissionRate" width="100" align="center">
          <template #default="{ row }">
            {{ row.commissionRate != null ? row.commissionRate + '%' : '-' }}
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.product.settlementMethod')" prop="settlementMethod" width="100" align="center">
          <template #default="{ row }">
            {{ getSettlementLabel(row.settlementMethod) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.product.isDefault')" prop="isDefault" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault === 1" type="success" size="small">{{ t('merchant.product.yes') }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!productDialogLoading && productDialogData.length === 0" :image-size="80" />
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, watch, nextTick, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { getProductListByContract } from '@/api/merchant/product'
import { getBusinessTypesByLevel, getChildrenByParentId } from '@/api/system/businessType'
import { getAssetsByType } from '@/api/merchant/contract'

const { t } = useI18n()

const props = defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false },
  isAmendment: { type: Boolean, default: false }, // 是否为变更模式
  originalContractEnd: { type: String, default: null }, // 原合同结束日期（变更时用于限制）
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

// ==================== 通用编码+名称拼接 ====================
const codeLabel = (code, name) => {
  return code ? code + ' - ' + name : name
}

// 树结构递归查找
const findInTree = (nodes, id) => {
  if (!nodes) return null
  for (const n of nodes) {
    if (String(n.id) === String(id)) return n
    const found = findInTree(n.children, id)
    if (found) return found
  }
  return null
}

// ==================== 只读模式下的显示文本 ====================
// 签约部门名称
const deptNameDisplay = computed(() => {
  if (!props.formData.deptId) return '-'
  const dept = findInTree(props.deptOptions, props.formData.deptId)
  if (!dept) return props.formData.deptName || '-'
  return codeLabel(dept.deptCode, dept.deptName)
})

// 业态名称（优先用 businessTypeName，否则从选项查找）
const businessTypeCodeToName = computed(() => {
  if (!props.formData.businessType) return ''
  const bt = businessTypeOptions.value.find(b => b.typeCode === props.formData.businessType)
  if (!bt) return props.formData.businessType
  return codeLabel(bt.typeCode, bt.typeName)
})

// 收款方式显示
const paymentCollectionTypeLabel = computed(() => {
  const map = {
    UNIFIED: t('merchant.contract.paymentCollectionUnified'),
    SELF: t('merchant.contract.paymentCollectionSelf')
  }
  return map[props.formData.paymentCollectionType] || props.formData.paymentCollectionType || '-'
})

// 销售采集方式显示
const salesCollectionMethodLabel = computed(() => {
  const map = {
    POS: t('merchant.contract.salesMethodPOS'),
    MERCHANT_REPORT: t('merchant.contract.salesMethodMerchant'),
    AUTO_COLLECT: t('merchant.contract.salesMethodAuto'),
    OTHER: t('merchant.contract.salesMethodOther')
  }
  return map[props.formData.salesCollectionMethod] || props.formData.salesCollectionMethod || '-'
})

// 销售部门显示（含编码）
const salesDeptDisplay = computed(() => {
  if (!props.formData.salesDeptId) return '-'
  const dept = findInTree(salesDeptOptions.value, props.formData.salesDeptId)
  if (!dept) return props.formData.salesDeptName || '-'
  return codeLabel(dept.deptCode, dept.deptName)
})

// 招商人员显示（含编码）
const signPersonDisplay = computed(() => {
  if (!props.formData.signPersonId) return '-'
  const user = props.signPersonOptions.find(u => String(u.id) === String(props.formData.signPersonId))
  if (!user) return props.formData.signPerson || '-'
  const name = user.realname || user.realName || user.username
  return user.userCode ? user.userCode + ' - ' + name : name
})

// 变更模式下，主体信息禁用（商户、品牌、收费主体、铺位、合同开始日期）
const isMainFieldDisabled = computed(() => !props.isEditing || props.isAmendment)
// 变更模式下，合同结束日期只能延长
const isContractEndDisabled = computed(() => !props.isEditing)
// 合同结束日期限制：变更模式下不能早于原结束日期
const contractEndDisabledDate = (time) => {
  if (props.isAmendment && props.originalContractEnd) {
    const originalEnd = new Date(props.originalContractEnd)
    originalEnd.setHours(0, 0, 0, 0)
    return time.getTime() < originalEnd.getTime()
  }
  return false
}

const emit = defineEmits(['dept-change', 'sign-person-change', 'asset-type-change'])

// ==================== 资产类型选择 ====================
const assetTypeOptions = [
  { value: 'SHOP', label: '铺位' },
  { value: 'OFFICE_SPACE', label: '写字楼' },
  { value: 'ADVERTISING', label: '广告位' },
  { value: 'WAREHOUSE', label: '仓库' },
  { value: 'PARKING', label: '车位' },
  { value: 'SHARED_SPACE', label: '共享空间' }
]

const assetTypeLabelMap = {
  SHOP: '铺位',
  OFFICE_SPACE: '写字楼',
  ADVERTISING: '广告位',
  WAREHOUSE: '仓库',
  PARKING: '车位',
  SHARED_SPACE: '共享空间'
}

// 资产类型无 area 的类型
const noAreaTypes = ['ADVERTISING', 'PARKING']

// 资产展示信息：优先用后端返回的 specInfo，否则用面积
const getAssetDisplayInfo = (asset) => {
  if (asset.specInfo) return asset.specInfo
  const area = asset.area || asset.shopArea || 0
  return area > 0 ? area + '㎡' : '-'
}

// 参考价：已选资产中是否有参考价
const hasRefPrice = computed(() => {
  return selectedAssets.value.some(a => a.refPrice != null)
})

// 参考价摘要
const refPriceSummary = computed(() => {
  const withPrice = selectedAssets.value.filter(a => a.refPrice != null)
  if (withPrice.length === 0) return ''
  const first = withPrice[0]
  if (withPrice.length === 1) {
    return `${first.refPrice} ${first.priceUnit || ''}`
  }
  const prices = withPrice.map(a => a.refPrice)
  const min = Math.min(...prices)
  const max = Math.max(...prices)
  return `${min}~${max} ${first.priceUnit || ''}`
})

const currentAssetTypeName = computed(() => {
  return assetTypeLabelMap[props.formData.assetType] || '铺位'
})

const currentAssetLabel = computed(() => {
  const type = props.formData.assetType || 'SHOP'
  return '选择' + (assetTypeLabelMap[type] || '资产')
})

const currentAssetPlaceholder = computed(() => {
  const type = props.formData.assetType || 'SHOP'
  return '添加' + (assetTypeLabelMap[type] || '资产')
})

// 显示面积相关的区块
const showAreaFields = computed(() => {
  const type = props.formData.assetType || 'SHOP'
  return !noAreaTypes.includes(type)
})

const handleAssetTypeChange = (assetType) => {
  // 切换资产类型时清空已选资产
  props.formData.assetIds = []
  props.formData.assetId = null
  props.formData.leaseArea = null
  // 通知父组件重新加载资产列表
  emit('asset-type-change', assetType)
}

// ==================== 销售部门（SALES 子树，保留层级） ====================
const filterDeptTree = (nodes) => {
  if (!nodes || !nodes.length) return []
  const result = []
  for (const node of nodes) {
    const children = filterDeptTree(node.children)
    if (node.deptCategory === 'SALES' || children.length > 0) {
      result.push({ ...node, children: children.length > 0 ? children : undefined })
    }
  }
  return result
}
const salesDeptOptions = computed(() => {
  return filterDeptTree(props.deptOptions)
})

const handleSalesDeptChange = (deptId) => {
  const selected = findInTree(salesDeptOptions.value, deptId)
  if (selected) {
    props.formData.salesDeptName = codeLabel(selected.deptCode, selected.deptName)
    // 如果 orgId 还没有值，从销售部门取
    if (!props.formData.orgId && selected.orgId) {
      props.formData.orgId = selected.orgId
    }
  } else {
    props.formData.salesDeptName = ''
  }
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

// 仅加载分类树数据（不清空表单，用于回显场景）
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
      value: c.id,
      typeCode: c.typeCode,
      typeName: c.typeName
    }))
  } catch (e) {
    console.error('加载分类列表失败:', e)
  }
}

// 用户手动切换业态（清空分类）
const handleBusinessTypeChange = async (typeCode) => {
  props.formData.categoryId = null
  props.formData.categoryName = ''
  categoryTreeData.value = []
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

// 经营分类显示（优先从树数据查找含编码的名称）
const categoryNameDisplay = computed(() => {
  if (!props.formData.categoryId) return '-'
  const cat = categoryTreeData.value.find(c => String(c.id) === String(props.formData.categoryId))
  if (cat) return cat.label
  return props.formData.categoryName || '-'
})

// 初始化时加载业态列表
onMounted(() => {
  loadBusinessTypes()
})

// 当已有 businessType 且 options 加载完成后加载分类树（不清空表单）
watch(
  [() => props.formData.businessType, () => businessTypeOptions.value.length],
  ([val, optLen]) => {
    if (val && optLen > 0 && categoryTreeData.value.length === 0) {
      loadCategoryTree(val)
    }
  },
  { immediate: true }
)

// ==================== 签约部门和招商人员 ====================
// 签约部门变更时同步更新 deptName
const handleDeptChange = (deptId) => {
  const selectedDept = findInTree(props.deptOptions, deptId)
  if (selectedDept) {
    props.formData.deptName = codeLabel(selectedDept.deptCode, selectedDept.deptName)
    // 从部门节点获取 orgId（当前节点有则用，没有则向上追溯）
    if (selectedDept.orgId) {
      props.formData.orgId = selectedDept.orgId
    } else if (deptId) {
      const orgId = findOrgIdFromDeptTree(props.deptOptions, deptId)
      if (orgId) props.formData.orgId = orgId
    }
  } else {
    props.formData.deptName = ''
  }
  emit('dept-change', deptId, selectedDept)
}

// 从部门树向上查找 orgId
const findOrgIdFromDeptTree = (tree, targetId, parentOrgId = null) => {
  if (!tree || !tree.length) return parentOrgId
  for (const node of tree) {
    const currentOrgId = node.orgId || parentOrgId
    if (String(node.id) === String(targetId)) return currentOrgId
    if (node.children && node.children.length) {
      const found = findOrgIdFromDeptTree(node.children, targetId, currentOrgId)
      if (found) return found
    }
  }
  return null
}

// 招商人员变更时同步更新 signPerson
const handleSignPersonChange = (userId) => {
  const selectedUser = props.signPersonOptions.find(item => item.id === userId)
  if (selectedUser) {
    const name = selectedUser.realname || selectedUser.realName || selectedUser.username
    props.formData.signPerson = codeLabel(selectedUser.userCode, name)
  } else {
    props.formData.signPerson = ''
  }
  emit('sign-person-change', userId, selectedUser)
}

// ==================== 铺位多选 ====================
const assetSelectValues = ref([])

// 已选择的铺位列表（基于 assetIds 数组从 assetOptions 中查找）
const selectedAssets = computed(() => {
  const ids = (props.formData.assetIds || []).map(String)
  if (!ids.length) return []
  return props.assetOptions.filter(item => ids.includes(String(item.id)))
})

// 可选的铺位列表（排除已选中的）
const availableAssetOptions = computed(() => {
  const selectedIds = (props.formData.assetIds || []).map(String)
  return props.assetOptions.filter(item => !selectedIds.includes(String(item.id)))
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

// 批量添加铺位
const handleAddAssets = (selectedIds) => {
  const currentIds = (props.formData.assetIds || []).map(String)
  const newIds = selectedIds.map(String).filter(id => !currentIds.includes(id))
  if (newIds.length > 0) {
    props.formData.assetIds = [...currentIds, ...newIds]
    props.formData.leaseArea = totalArea.value
    props.formData.assetId = props.formData.assetIds[0]
  }
  nextTick(() => { assetSelectValues.value = [] })
}

// 移除铺位
const handleRemoveAsset = (assetId) => {
  const currentIds = (props.formData.assetIds || []).map(String)
  const newIds = currentIds.filter(id => String(id) !== String(assetId))
  props.formData.assetIds = newIds
  if (newIds.length > 0) {
    props.formData.leaseArea = totalArea.value
    props.formData.assetId = newIds[0]
  } else {
    props.formData.assetId = null
  }
}

// ==================== 品牌多选 ====================
const brandSelectValues = ref([])

// 已选商户名称（用于变更模式下只读显示）
const selectedMerchantName = computed(() => {
  if (!props.formData.merchantId) return ''
  const merchant = props.merchantOptions.find(item => String(item.id) === String(props.formData.merchantId))
  if (!merchant) return props.formData.merchantName || ''
  return codeLabel(merchant.merchantCode, merchant.merchantName || merchant.name)
})

// 已选择的品牌列表（基于 brandIds 数组从 brandOptions 中查找）
const selectedBrands = computed(() => {
  const ids = (props.formData.brandIds || []).map(String)
  if (!ids.length) return []
  return props.brandOptions.filter(item => ids.includes(String(item.id)))
})

// 可选的品牌列表（排除已选中的）
const availableBrandOptions = computed(() => {
  const selectedIds = (props.formData.brandIds || []).map(String)
  return props.brandOptions.filter(item => !selectedIds.includes(String(item.id)))
})

// 批量添加品牌
const handleAddBrands = (selectedIds) => {
  const currentIds = (props.formData.brandIds || []).map(String)
  const newIds = selectedIds.map(String).filter(id => !currentIds.includes(id))
  if (newIds.length > 0) {
    props.formData.brandIds = [...currentIds, ...newIds]
    if (currentIds.length === 0) {
      props.formData.mainBrandId = newIds[0]
    }
    props.formData.brandId = props.formData.mainBrandId || newIds[0]
  }
  nextTick(() => { brandSelectValues.value = [] })
}

// 移除品牌
const handleRemoveBrand = (brandId) => {
  const currentIds = (props.formData.brandIds || []).map(String)
  const newIds = currentIds.filter(id => String(id) !== String(brandId))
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
  props.formData.mainBrandId = String(brandId)
  // 兼容旧字段
  props.formData.brandId = brandId
}

// ==================== 收费主体多选 ====================
const signCompanySelectValues = ref([])

// 已选择的收费主体列表（基于 signCompanyIds 数组从 signCompanyOptions 中查找）
const selectedSignCompanies = computed(() => {
  const ids = (props.formData.signCompanyIds || []).map(String)
  if (!ids.length) return []
  return props.signCompanyOptions.filter(item => ids.includes(String(item.id)))
})

// 可选的收费主体列表（排除已选中的）
const availableSignCompanyOptions = computed(() => {
  const selectedIds = (props.formData.signCompanyIds || []).map(String)
  return props.signCompanyOptions.filter(item => !selectedIds.includes(String(item.id)))
})

// 批量添加收费主体
const handleAddSignCompanies = (selectedIds) => {
  const currentIds = (props.formData.signCompanyIds || []).map(String)
  const newIds = selectedIds.map(String).filter(id => !currentIds.includes(id))
  if (newIds.length > 0) {
    props.formData.signCompanyIds = [...currentIds, ...newIds]
    updateSignCompanyField()
  }
  nextTick(() => { signCompanySelectValues.value = [] })
}

// 移除收费主体
const handleRemoveSignCompany = (companyId) => {
  const currentIds = (props.formData.signCompanyIds || []).map(String)
  const newIds = currentIds.filter(id => String(id) !== String(companyId))
  props.formData.signCompanyIds = newIds
  updateSignCompanyField()
}

// 更新 signCompany 字符串字段（逗号分隔的公司名称）
const updateSignCompanyField = () => {
  const names = selectedSignCompanies.value.map(c => {
    const name = c.companyName || c.orgName
    return codeLabel(c.companyCode, name)
  })
  props.formData.signCompany = names.join(',')
}

// ==================== 商品列表弹窗（按需加载） ====================
const productDialogVisible = ref(false)
const productDialogLoading = ref(false)
const productDialogData = ref([])

const openProductDialog = async () => {
  productDialogVisible.value = true
  productDialogLoading.value = true
  productDialogData.value = []
  try {
    const res = await getProductListByContract(props.formData.id)
    if (res.code === 200) {
      productDialogData.value = res.data || []
    }
  } catch (e) {
    console.error('加载商品列表失败:', e)
  } finally {
    productDialogLoading.value = false
  }
}

const getSettlementLabel = (method) => {
  const map = {
    RENT: t('merchant.product.settlementRent'),
    COMMISSION: t('merchant.product.settlementCommission'),
    PURCHASE: t('merchant.product.settlementPurchase')
  }
  return map[method] || method || '-'
}

// ==================== 初始化数据兼容（兜底） ====================
// 主要数据由 index.vue 的 populateMultiSelectArrays() 处理
// 以下 watch 仅作为兜底，处理旧数据或从意向转换等场景

watch(
  () => props.formData.assetId,
  (newVal) => {
    if (newVal && (!props.formData.assetIds || props.formData.assetIds.length === 0)) {
      props.formData.assetIds = [newVal]
    }
  },
  { immediate: true }
)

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

// 收费主体：当选项列表加载完成后，尝试从名称匹配ID
watch(
  [() => props.formData.signCompany, () => props.signCompanyOptions],
  ([newVal, options]) => {
    if (newVal && options?.length > 0 && (!props.formData.signCompanyIds || props.formData.signCompanyIds.length === 0)) {
      const names = newVal.split(',').map(n => n.trim()).filter(n => n)
      const matchedIds = options
        .filter(opt => names.includes(opt.companyName) || names.includes(opt.orgName))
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
.field-hint {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 4px;
}

// 多选区域样式
.multi-select-area {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 12px;
  border: 1px dashed var(--border-base);
  border-radius: 8px;
  min-height: 50px;
  background: var(--bg-muted);
  width: 100%;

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
    gap: 6px;
    padding: 4px 10px;
    background: var(--bg-card);
    border: 1px solid var(--primary);
    border-radius: 16px;
    font-size: 13px;
    color: var(--primary);
    cursor: default;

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

    &.primary {
      background: var(--primary);
      color: var(--text-inverse);
      border-color: var(--primary);

      .close {
        color: var(--text-inverse);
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

// 面积合计样式
.area-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: linear-gradient(135deg, var(--bg-info-light) 0%, var(--primary-lightest) 100%);
  border-radius: 8px;
  margin-top: 10px;
  border: 1px solid var(--primary-lightest);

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

// 品牌提示
.brand-hint {
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-secondary);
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

// 参考价提示
.ref-price-hint {
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-secondary);
  padding: 4px 8px;
  background: var(--bg-muted);
  border-radius: 4px;
}

// 主品牌标签样式
.main-brand-tag {
  background-color: var(--primary);
  color: var(--text-inverse);
  border-color: var(--primary);
}

</style>
