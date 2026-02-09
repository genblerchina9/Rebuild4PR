<template>
  <div class="app-container">
    <!-- 顶部信息栏 -->
    <div class="policy-header">
      <el-page-header @back="goBack">
        <template #content>
          <span class="header-title">资源政策</span>
          <el-tag type="primary" size="large" style="margin-left: 12px">{{ parentPolicy.policyName || '加载中...' }}</el-tag>
          <span v-if="parentPolicy.standardRent != null" class="header-info">
            基准租金: <strong>{{ parentPolicy.standardRent }}</strong> 元/㎡/月
          </span>
          <span v-if="parentPolicy.year" class="header-info">
            年度: {{ parentPolicy.year }}
          </span>
        </template>
      </el-page-header>
    </div>

    <!-- 搜索栏 -->
    <el-form :inline="true" class="search-bar">
      <el-form-item>
        <el-input
          v-model="keyword"
          placeholder="搜索资源编号/名称"
          clearable
          style="width: 220px"
          @keyup.enter="loadAssetPolicies"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="loadAssetPolicies">搜索</el-button>
      </el-form-item>
      <el-form-item>
        <el-button type="success" :icon="Plus" @click="showAddDialog" v-hasPermi="['merchant:policy:add']">添加资源</el-button>
      </el-form-item>
      <el-form-item>
        <el-button type="warning" @click="showBatchDialog" v-hasPermi="['merchant:policy:add']">批量添加</el-button>
      </el-form-item>
    </el-form>

    <!-- 资源政策列表 -->
    <el-table v-loading="loading" :data="assetPolicyList" border stripe>
      <el-table-column label="资源编号" align="center" width="120">
        <template #default="scope">
          {{ scope.row.assetInfo ? scope.row.assetInfo.split(' ')[0] : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="资源名称" align="center" min-width="120" show-overflow-tooltip>
        <template #default="scope">
          {{ scope.row.assetInfo ? scope.row.assetInfo.split(' ').slice(1).join(' ') : scope.row.policyName }}
        </template>
      </el-table-column>
      <el-table-column label="楼栋/楼层" align="center" width="150">
        <template #default="scope">
          <span v-if="scope.row.assetBuildingName || scope.row.assetFloorName">
            {{ scope.row.assetBuildingName || '' }}{{ scope.row.assetBuildingName && scope.row.assetFloorName ? ' / ' : '' }}{{ scope.row.assetFloorName || '' }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="面积(㎡)" align="center" width="100">
        <template #default="scope">
          {{ scope.row.assetArea != null ? scope.row.assetArea : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="铺位类型" align="center" width="100">
        <template #default="scope">
          {{ formatShopType(scope.row.assetShopType) }}
        </template>
      </el-table-column>
      <el-table-column label="标准租金" align="center" prop="standardRent" width="110">
        <template #default="scope">
          {{ scope.row.standardRent != null ? scope.row.standardRent : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="对比基准" align="center" width="110">
        <template #default="scope">
          <span v-if="parentPolicy.standardRent != null && scope.row.standardRent != null">
            <span v-if="scope.row.standardRent > parentPolicy.standardRent" class="diff-up">
              +{{ (scope.row.standardRent - parentPolicy.standardRent).toFixed(2) }}
            </span>
            <span v-else-if="scope.row.standardRent < parentPolicy.standardRent" class="diff-down">
              {{ (scope.row.standardRent - parentPolicy.standardRent).toFixed(2) }}
            </span>
            <span v-else class="diff-same">-- 基准</span>
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="物业费" align="center" prop="managementFee" width="100">
        <template #default="scope">
          {{ scope.row.managementFee != null ? scope.row.managementFee : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="200" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleEdit(scope.row)" v-hasPermi="['merchant:policy:edit']">编辑</el-button>
          <el-button link type="primary" @click="handleView(scope.row)" v-hasPermi="['merchant:policy:query']">详情</el-button>
          <el-button link type="danger" @click="handleDeleteAsset(scope.row)" v-hasPermi="['merchant:policy:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加资源弹窗 -->
    <el-dialog title="添加资源" v-model="addDialogVisible" width="800px" append-to-body>
      <el-table
        v-loading="availableLoading"
        :data="availableAssets"
        border
        stripe
        @selection-change="handleAssetSelectionChange"
        ref="assetTableRef"
        max-height="400"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="资源编号" align="center" prop="assetCode" width="120" />
        <el-table-column label="资源名称" align="center" prop="assetName" min-width="130" show-overflow-tooltip />
        <el-table-column label="楼栋/楼层" align="center" width="150">
          <template #default="scope">
            <span v-if="scope.row.buildingName || scope.row.floorName">
              {{ scope.row.buildingName || '' }}{{ scope.row.buildingName && scope.row.floorName ? ' / ' : '' }}{{ scope.row.floorName || '' }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="面积(㎡)" align="center" prop="area" width="100" />
        <el-table-column label="铺位类型" align="center" width="100">
          <template #default="scope">
            {{ formatShopType(scope.row.shopType) }}
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="addSubmitting" @click="handleAddAssets">
          确认添加 ({{ selectedAssetIds.length }})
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

const SHOP_TYPE_MAP = {
  RETAIL: '零售',
  FOOD: '餐饮',
  ENTERTAINMENT: '娱乐',
  SERVICE: '服务'
}

function formatShopType(type) {
  return type ? (SHOP_TYPE_MAP[type] || type) : '-'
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
    ElMessage.error('加载大政策信息失败')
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
    ElMessage.error('加载资源政策列表失败')
    console.error(e)
  } finally {
    loading.value = false
  }
}

/** 显示添加资源弹窗 */
async function showAddDialog() {
  addDialogVisible.value = true
  selectedAssetIds.value = []
  availableLoading.value = true
  try {
    const res = await getAvailableAssets(parentId.value)
    availableAssets.value = res.data || []
  } catch (e) {
    ElMessage.error('加载可用资源列表失败')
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
    ElMessage.warning('请选择至少一个资源')
    return
  }
  addSubmitting.value = true
  try {
    if (selectedAssetIds.value.length === 1) {
      await createAssetPolicy(parentId.value, selectedAssetIds.value[0])
    } else {
      await batchCreateAssetPolicies(parentId.value, selectedAssetIds.value)
    }
    ElMessage.success(`成功添加 ${selectedAssetIds.value.length} 个资源政策`)
    addDialogVisible.value = false
    loadAssetPolicies()
  } catch (e) {
    ElMessage.error('添加资源政策失败')
    console.error(e)
  } finally {
    addSubmitting.value = false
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
    await ElMessageBox.confirm('是否确认删除该资源政策？', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return // 用户取消
  }
  try {
    await deletePolicy(row.id)
    ElMessage.success('删除成功')
    loadAssetPolicies()
  } catch (e) {
    ElMessage.error('删除失败: ' + (e.message || '未知错误'))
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
  border-bottom: 1px solid #ebeef5;
}
.header-title {
  font-size: 16px;
  font-weight: 600;
}
.header-info {
  margin-left: 20px;
  color: #606266;
  font-size: 14px;
}
.header-info strong {
  color: #409eff;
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
  color: #909399;
}
</style>
