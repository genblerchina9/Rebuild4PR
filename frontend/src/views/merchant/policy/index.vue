<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="年度" prop="year">
        <el-date-picker
          v-model="queryYear"
          type="year"
          placeholder="全部年度"
          value-format="YYYY"
          clearable
          style="width: 130px"
          @change="handleYearChange"
        />
      </el-form-item>
      <el-form-item label="资源类型" prop="assetTypeId">
        <el-select
          v-model="queryParams.assetTypeId"
          placeholder="全部"
          clearable
          style="width: 160px"
          @change="handleQuery"
        >
          <el-option
            v-for="item in assetTypeList"
            :key="item.id"
            :label="item.typeName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入政策名称"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="handleQuery">搜索</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          :icon="Plus"
          @click="handleAdd"
          v-hasPermi="['merchant:policy:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          :disabled="multiple"
          @click="handleBatchDelete"
          v-hasPermi="['merchant:policy:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          :icon="showSearch ? 'View' : 'Hide'"
          @click="showSearch = !showSearch"
        >{{ showSearch ? '隐藏搜索' : '显示搜索' }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="policyList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="政策名称" align="center" prop="policyName" min-width="180" show-overflow-tooltip />
      <el-table-column label="年度" align="center" prop="year" width="80">
        <template #default="scope">
          {{ scope.row.year || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="资源类型" align="center" prop="assetTypeName" width="110">
        <template #default="scope">
          <el-tag v-if="scope.row.assetTypeName" type="primary" size="small">{{ scope.row.assetTypeName }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="生效日期" align="center" prop="effectiveDate" width="120" />
      <el-table-column label="失效日期" align="center" prop="expiryDate" width="120" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="170">
        <template #default="scope">
          <span>{{ formatDateTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="280" fixed="right">
        <template #default="scope">
          <el-button
            link
            type="primary"
            :icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['merchant:policy:query']"
          >详情</el-button>
          <el-button
            link
            type="primary"
            :icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:policy:edit']"
          >修改</el-button>
          <el-button
            link
            type="warning"
            @click="handleAssetPricing(scope.row)"
            v-hasPermi="['merchant:policy:list']"
          >资源政策</el-button>
          <el-dropdown @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['merchant:policy:edit']">
            <el-button link type="primary">
              更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="enable" v-if="scope.row.status === 0">启用</el-dropdown-item>
                <el-dropdown-item command="disable" v-if="scope.row.status === 1">停用</el-dropdown-item>
                <el-dropdown-item command="delete" divided>删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 新增/修改弹窗 -->
    <PolicyForm
      v-model="formOpen"
      :policyId="currentPolicyId"
      @success="getList"
    />

    <!-- 详情弹窗 -->
    <PolicyDetail
      v-model="detailOpen"
      :policyId="currentPolicyId"
    />
  </div>
</template>

<script setup name="MerchantPolicy">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Delete, Edit, View, ArrowDown } from '@element-plus/icons-vue'
import { getPolicyPage, deletePolicy, deletePolicies, updatePolicyStatus } from '@/api/merchant/policy'
import { getAssetTypeList } from '@/api/base/assetType'
import PolicyForm from './components/PolicyForm.vue'
import PolicyDetail from './components/PolicyDetail.vue'

const router = useRouter()

const queryFormRef = ref(null)
const policyList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const multiple = ref(true)
const total = ref(0)
const formOpen = ref(false)
const detailOpen = ref(false)
const currentPolicyId = ref(null)
const assetTypeList = ref([])
const queryYear = ref(null)

const queryParams = ref({
  page: 1,
  size: 10,
  keyword: null,
  policyType: null,
  assetTypeId: null,
  policyLevel: 0,
  year: null
})

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

/** 年度变更 */
function handleYearChange(val) {
  queryParams.value.year = val ? parseInt(val) : null
  handleQuery()
}

/** 加载资源类型列表 */
async function loadAssetTypes() {
  try {
    const res = await getAssetTypeList()
    assetTypeList.value = res.data || []
  } catch (e) {
    ElMessage.error('加载资源类型列表失败: ' + (e.message || '网络异常'))
    console.error('加载资源类型列表失败', e)
  }
}

/** 查询政策列表 */
function getList() {
  loading.value = true
  getPolicyPage(queryParams.value).then(response => {
    policyList.value = response.data?.records || []
    total.value = response.data?.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 搜索 */
function handleQuery() {
  queryParams.value.page = 1
  getList()
}

/** 重置 */
function resetQuery() {
  queryYear.value = null
  queryParams.value = {
    page: 1,
    size: 10,
    keyword: null,
    policyType: null,
    assetTypeId: null,
    policyLevel: 0,
    year: null
  }
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
}

/** 多选 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  multiple.value = !selection.length
}

/** 新增 */
function handleAdd() {
  currentPolicyId.value = null
  formOpen.value = true
}

/** 修改 */
function handleUpdate(row) {
  currentPolicyId.value = row.id
  formOpen.value = true
}

/** 详情 */
function handleView(row) {
  currentPolicyId.value = row.id
  detailOpen.value = true
}

/** 资源定价 */
function handleAssetPricing(row) {
  router.push({ path: `/merchant/policy/${row.id}/assets` })
}

/** 删除 */
function handleDelete(row) {
  ElMessageBox.confirm('是否确认删除该招商政策？删除后其下所有资源政策也将被删除。', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return deletePolicy(row.id)
  }).then(() => {
    getList()
    ElMessage.success('删除成功')
  }).catch(() => {})
}

/** 批量删除 */
function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning('请选择要删除的数据')
    return
  }
  ElMessageBox.confirm(`是否确认删除选中的 ${ids.value.length} 条政策？`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return deletePolicies(ids.value)
  }).then(() => {
    getList()
    ElMessage.success('删除成功')
  }).catch(() => {})
}

/** 更多操作 */
function handleCommand(command, row) {
  if (command === 'enable') {
    updatePolicyStatus(row.id, 1).then(() => {
      ElMessage.success('启用成功')
      getList()
    })
  } else if (command === 'disable') {
    updatePolicyStatus(row.id, 0).then(() => {
      ElMessage.success('停用成功')
      getList()
    })
  } else if (command === 'delete') {
    handleDelete(row)
  }
}

// 初始化
onMounted(() => {
  loadAssetTypes()
  getList()
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
