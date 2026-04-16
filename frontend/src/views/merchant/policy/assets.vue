<template>
  <div class="app-container">
    <!-- 顶部信息栏 -->
    <div class="policy-header">
      <el-page-header @back="goBack">
        <template #content>
          <span class="header-title">{{ t('merchant.policy.assetPolicy') }}</span>
          <el-tag type="primary" size="large" style="margin-left: 12px">{{ parentPolicy.policyName || t('common.loading') }}</el-tag>
          <span v-if="parentPolicy.standardRent != null" class="header-info">
            {{ t('merchant.policy.baseRent') }}: <strong>{{ parentPolicy.standardRent }}</strong> {{ t('merchant.policy.unitYuanPerSqmMonth') }}
          </span>
          <span v-if="parentPolicy.year" class="header-info">
            {{ t('merchant.policy.year') }}: {{ parentPolicy.year }}
          </span>
        </template>
      </el-page-header>
    </div>

    <!-- 搜索栏 -->
    <el-form :inline="true" class="search-bar">
      <el-form-item>
        <el-input
          v-model="keyword"
          :placeholder="t('merchant.policy.searchAssetPlaceholder')"
          clearable
          style="width: 220px"
          @keyup.enter="loadAssetPolicies"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="loadAssetPolicies">{{ t('common.search') }}</el-button>
      </el-form-item>
      <el-form-item>
        <el-button type="success" :icon="Plus" @click="showAddDialog" v-hasPermi="['merchant:policy:add']">{{ t('merchant.policy.addResource') }}</el-button>
      </el-form-item>
      <el-form-item>
        <el-button type="warning" @click="showBatchDialog" v-hasPermi="['merchant:policy:add']">{{ t('merchant.policy.batchAdd') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- 资源政策列表 -->
    <el-table v-loading="loading" :data="assetPolicyList" border stripe>
      <el-table-column :label="t('merchant.policy.assetCode')" align="center" width="120">
        <template #default="scope">
          {{ scope.row.assetInfo ? scope.row.assetInfo.split(' ')[0] : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.policy.assetName')" align="center" min-width="120" show-overflow-tooltip>
        <template #default="scope">
          {{ scope.row.assetInfo ? scope.row.assetInfo.split(' ').slice(1).join(' ') : scope.row.policyName }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.policy.buildingFloor')" align="center" width="150">
        <template #default="scope">
          <span v-if="scope.row.assetBuildingName || scope.row.assetFloorName">
            {{ scope.row.assetBuildingName || '' }}{{ scope.row.assetBuildingName && scope.row.assetFloorName ? ' / ' : '' }}{{ scope.row.assetFloorName || '' }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.policy.areaSqm')" align="center" width="100">
        <template #default="scope">
          {{ scope.row.assetArea != null ? scope.row.assetArea : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.policy.shopType')" align="center" width="100">
        <template #default="scope">
          {{ formatShopType(scope.row.assetShopType) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.policy.standardRent')" align="center" prop="standardRent" width="110">
        <template #default="scope">
          {{ scope.row.standardRent != null ? scope.row.standardRent : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.policy.comparisonBase')" align="center" width="110">
        <template #default="scope">
          <span v-if="parentPolicy.standardRent != null && scope.row.standardRent != null">
            <span v-if="scope.row.standardRent > parentPolicy.standardRent" class="diff-up">
              +{{ (scope.row.standardRent - parentPolicy.standardRent).toFixed(2) }}
            </span>
            <span v-else-if="scope.row.standardRent < parentPolicy.standardRent" class="diff-down">
              {{ (scope.row.standardRent - parentPolicy.standardRent).toFixed(2) }}
            </span>
            <span v-else class="diff-same">-- {{ t('merchant.policy.comparisonBaseline') }}</span>
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.policy.managementFee')" align="center" prop="managementFee" width="100">
        <template #default="scope">
          {{ scope.row.managementFee != null ? scope.row.managementFee : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.status')" align="center" prop="status" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? t('merchant.policy.statusEnabled') : t('merchant.policy.statusDisabled') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="100" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleEdit(scope.row)" v-hasPermi="['merchant:policy:edit']">{{ t('common.edit') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleAssetCommand(cmd, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="view" v-if="hasAnyPermission(['merchant:policy:query'])">
                    <Icon name="Eye" :size="14" style="margin-right: 6px;" />
                    {{ t('common.detail') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="hasAnyPermission(['merchant:policy:remove'])" divided>
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加资源弹窗 -->
    <el-dialog :title="t('merchant.policy.addResourceDialog')" v-model="addDialogVisible" width="900px" append-to-body>
      <!-- 筛选条件 -->
      <el-form :inline="true" size="default" class="dialog-filter">
        <el-form-item :label="t('merchant.policy.building')">
          <el-select
            v-model="filterBuildingId"
            :placeholder="t('merchant.policy.buildingPlaceholder')"
            clearable
            filterable
            :teleported="false"
            style="width: 180px"
            @change="handleFilterBuildingChange"
          >
            <el-option v-for="item in buildingList" :key="item.id" :label="item.buildingName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.policy.floor')">
          <el-select
            v-model="filterFloorId"
            :placeholder="t('merchant.policy.floorPlaceholder')"
            clearable
            filterable
            :teleported="false"
            style="width: 180px"
            :disabled="!filterBuildingId"
            @change="loadFilteredAssets"
          >
            <el-option v-for="item in floorList" :key="item.id" :label="item.floorName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.policy.shopType')">
          <el-select
            v-model="filterShopType"
            :placeholder="t('merchant.policy.shopTypePlaceholder')"
            clearable
            :teleported="false"
            style="width: 130px"
            @change="loadFilteredAssets"
          >
            <el-option :label="t('merchant.policy.shopTypeRetail')" value="RETAIL" />
            <el-option :label="t('merchant.policy.shopTypeFood')" value="FOOD" />
            <el-option :label="t('merchant.policy.shopTypeEntertainment')" value="ENTERTAINMENT" />
            <el-option :label="t('merchant.policy.shopTypeService')" value="SERVICE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="resetFilter">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>

      <el-table
        v-loading="availableLoading"
        :data="availableAssets"
        border
        stripe
        @selection-change="handleAssetSelectionChange"
        ref="assetTableRef"
        max-height="350"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('merchant.policy.assetCode')" align="center" prop="assetCode" width="120" />
        <el-table-column :label="t('merchant.policy.assetName')" align="center" prop="assetName" min-width="130" show-overflow-tooltip />
        <el-table-column :label="t('merchant.policy.buildingFloor')" align="center" width="150">
          <template #default="scope">
            <span v-if="scope.row.buildingName || scope.row.floorName">
              {{ scope.row.buildingName || '' }}{{ scope.row.buildingName && scope.row.floorName ? ' / ' : '' }}{{ scope.row.floorName || '' }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.policy.areaSqm')" align="center" prop="area" width="100" />
        <el-table-column :label="t('merchant.policy.shopType')" align="center" width="100">
          <template #default="scope">
            {{ formatShopType(scope.row.shopType) }}
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="addDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="addSubmitting" @click="handleAddAssets">
          {{ t('merchant.policy.confirmAdd') }} ({{ selectedAssetIds.length }})
        </el-button>
      </template>
    </el-dialog>

    <!-- 编辑资源政策弹窗 -->
    <AssetPolicyForm
      v-model="editDialogVisible"
      :policyId="currentAssetPolicyId"
      :parentPolicy="parentPolicy"
      @success="loadAssetPolicies"
    />

    <!-- 详情弹窗 -->
    <PolicyDetail
      v-model="detailOpen"
      :policyId="currentAssetPolicyId"
    />
  </div>
</template>

<script setup name="AssetPolicyPage">
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import {
  getPolicyById,
  getAssetPolicies,
  getAvailableAssets,
  createAssetPolicy,
  batchCreateAssetPolicies,
  deletePolicy
} from '@/api/merchant/policy'
import AssetPolicyForm from './components/AssetPolicyForm.vue'
import PolicyDetail from './components/PolicyDetail.vue'
import { hasAnyPermission } from '@/utils/auth'
import { getBuildingList } from '@/api/asset/building'
import { getFloorsByBuildingId } from '@/api/asset/floor'

const { t } = useI18n()

function formatShopType(type) {
  const map = {
    RETAIL: t('merchant.policy.shopTypeRetail'),
    FOOD: t('merchant.policy.shopTypeFood'),
    ENTERTAINMENT: t('merchant.policy.shopTypeEntertainment'),
    SERVICE: t('merchant.policy.shopTypeService')
  }
  return type ? (map[type] || type) : '-'
}

const route = useRoute()
const router = useRouter()
const parentId = ref(route.params.parentId)

const loading = ref(false)
const keyword = ref('')
const parentPolicy = ref({})
const assetPolicyList = ref([])

// 添加资源相关
const addDialogVisible = ref(false)
const availableLoading = ref(false)
const availableAssets = ref([])
const selectedAssetIds = ref([])
const addSubmitting = ref(false)
const assetTableRef = ref(null)

// 弹窗筛选条件
const filterBuildingId = ref(null)
const filterFloorId = ref(null)
const filterShopType = ref(null)
const buildingList = ref([])
const floorList = ref([])

// 编辑/详情相关
const editDialogVisible = ref(false)
const detailOpen = ref(false)
const currentAssetPolicyId = ref(null)

function goBack() {
  router.push('/merchant/policy')
}

/** 加载大政策信息 */
async function loadParentPolicy() {
  try {
    const res = await getPolicyById(parentId.value)
    parentPolicy.value = res.data || {}
  } catch (e) {
    ElMessage.error(t('merchant.policy.loadParentFailed'))
    console.error(e)
  }
}

/** 加载资源政策列表 */
async function loadAssetPolicies() {
  loading.value = true
  try {
    const res = await getAssetPolicies(parentId.value, { keyword: keyword.value || undefined })
    assetPolicyList.value = res.data || []
  } catch (e) {
    ElMessage.error(t('merchant.policy.loadAssetListFailed'))
    console.error(e)
  } finally {
    loading.value = false
  }
}

/** 显示添加资源弹窗 */
async function showAddDialog() {
  addDialogVisible.value = true
  selectedAssetIds.value = []
  filterBuildingId.value = null
  filterFloorId.value = null
  filterShopType.value = null
  floorList.value = []
  // 加载楼栋列表（基于大政策的orgId）
  await loadBuildingList()
  await loadFilteredAssets()
}

async function loadBuildingList() {
  try {
    const params = {}
    if (parentPolicy.value.orgId) params.orgId = parentPolicy.value.orgId
    const res = await getBuildingList(params)
    buildingList.value = res.data || res.rows || []
  } catch (e) {
    console.error('加载楼栋列表失败', e)
  }
}

async function handleFilterBuildingChange(buildingId) {
  filterFloorId.value = null
  floorList.value = []
  if (buildingId) {
    try {
      const res = await getFloorsByBuildingId(buildingId)
      floorList.value = res.data || []
    } catch (e) {
      console.error('加载楼层列表失败', e)
    }
  }
  loadFilteredAssets()
}

function resetFilter() {
  filterBuildingId.value = null
  filterFloorId.value = null
  filterShopType.value = null
  floorList.value = []
  loadFilteredAssets()
}

async function loadFilteredAssets() {
  availableLoading.value = true
  try {
    const params = {}
    if (filterBuildingId.value) params.buildingId = filterBuildingId.value
    if (filterFloorId.value) params.floorId = filterFloorId.value
    if (filterShopType.value) params.shopType = filterShopType.value
    const res = await getAvailableAssets(parentId.value, params)
    availableAssets.value = res.data || []
  } catch (e) {
    ElMessage.error(t('merchant.policy.loadAvailableFailed'))
    console.error(e)
  } finally {
    availableLoading.value = false
  }
}

/** 批量添加入口（同一个弹窗） */
function showBatchDialog() {
  showAddDialog()
}

/** 资源选择变更 */
function handleAssetSelectionChange(selection) {
  selectedAssetIds.value = selection.map(item => item.id)
}

/** 确认添加资源 */
async function handleAddAssets() {
  if (selectedAssetIds.value.length === 0) {
    ElMessage.warning(t('merchant.policy.selectAtLeastOne'))
    return
  }
  addSubmitting.value = true
  try {
    if (selectedAssetIds.value.length === 1) {
      await createAssetPolicy(parentId.value, selectedAssetIds.value[0])
    } else {
      await batchCreateAssetPolicies(parentId.value, selectedAssetIds.value)
    }
    ElMessage.success(t('merchant.policy.addResourceSuccess', { count: selectedAssetIds.value.length }))
    addDialogVisible.value = false
    loadAssetPolicies()
  } catch (e) {
    ElMessage.error(t('merchant.policy.addResourceFailed'))
    console.error(e)
  } finally {
    addSubmitting.value = false
  }
}

/** 操作列更多命令 */
function handleAssetCommand(cmd, row) {
  if (cmd === 'view') {
    handleView(row)
  } else if (cmd === 'delete') {
    handleDeleteAsset(row)
  }
}

/** 编辑资源政策 */
function handleEdit(row) {
  currentAssetPolicyId.value = row.id
  editDialogVisible.value = true
}

/** 查看详情 */
function handleView(row) {
  currentAssetPolicyId.value = row.id
  detailOpen.value = true
}

/** 删除资源政策 */
async function handleDeleteAsset(row) {
  try {
    await ElMessageBox.confirm(t('merchant.policy.deleteAssetConfirm'), t('common.warning'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    })
  } catch {
    return // 用户取消
  }
  try {
    await deletePolicy(row.id)
    ElMessage.success(t('common.deleteSuccess'))
    loadAssetPolicies()
  } catch (e) {
    ElMessage.error(t('common.deleteFailed') + ': ' + (e.message || ''))
    console.error('删除资源政策失败', e)
  }
}

onMounted(() => {
  loadParentPolicy()
  loadAssetPolicies()
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.policy-header {
  margin-bottom: 20px;
  padding: 12px 0;
  border-bottom: 1px solid var(--border-light);
}
.header-title {
  font-size: 16px;
  font-weight: 600;
}
.header-info {
  margin-left: 20px;
  color: var(--text-regular);
  font-size: 14px;
}
.header-info strong {
  color: var(--primary);
  font-size: 16px;
}
.search-bar {
  margin-bottom: 16px;
}
.diff-up {
  color: #e6a23c;
  font-weight: 600;
}
.diff-down {
  color: #67c23a;
  font-weight: 600;
}
.diff-same {
  color: var(--text-secondary);
}
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
.dialog-filter {
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-light);
}
.dialog-filter .el-form-item {
  margin-bottom: 0;
}
</style>
