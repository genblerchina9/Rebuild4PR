<template>
  <div class="page-container">
    <div class="page-header">
      <h3 class="page-title">暂估成本调整</h3>
      <el-button type="primary" @click="handleAdd">
        <Plus :size="14" />
        新增
      </el-button>
    </div>

    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Search :size="14" />
            搜索
          </el-button>
          <el-button @click="resetQuery">
            <RefreshCcw :size="14" />
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table v-loading="loading" :data="tableData" size="small" stripe border>
      <el-table-column prop="skuCode" label="SKU编码" min-width="130" show-overflow-tooltip />
      <el-table-column prop="skuName" label="SKU名称" min-width="160" show-overflow-tooltip />
      <el-table-column prop="warehouseName" label="库位" min-width="120" show-overflow-tooltip />
      <el-table-column prop="costDiff" label="成本差异" width="120" align="right">
        <template #default="{ row }">
          <span class="amount" :class="{ 'text-danger': row.costDiff < 0, 'text-success': row.costDiff > 0 }">
            {{ formatMoney(row.costDiff) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" min-width="200" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'CONFIRMED' ? 'success' : 'info'" size="small">
            {{ row.status === 'CONFIRMED' ? '已确认' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="100" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="handleViewDetail(row)">查看</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="queryParams.pageNum"
      v-model:page-size="queryParams.pageSize"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next"
      @current-change="loadData"
      @size-change="loadData"
    />

    <!-- 新增/查看弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isView ? '成本调整详情' : '新增成本调整'"
      width="600px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px" :disabled="isView">
        <el-form-item label="库位" prop="warehouseId">
          <el-select v-model="form.warehouseId" placeholder="请选择库位" style="width: 100%" :teleported="false">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="(item.locationTypeLabel ? item.locationTypeLabel + ' - ' : '') + item.warehouseName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="SKU" prop="skuId">
          <el-select
            v-model="form.skuId"
            placeholder="请选择SKU"
            filterable
            style="width: 100%"
            :teleported="false"
          >
            <el-option
              v-for="s in skuOptions"
              :key="s.id"
              :label="`${s.skuCode} - ${s.skuName}`"
              :value="s.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="成本差异" prop="costDiff">
          <el-input-number
            v-model="form.costDiff"
            :precision="2"
            controls-position="right"
            style="width: 100%"
            placeholder="正数为调增，负数为调减"
          />
        </el-form-item>
        <el-form-item label="原因" prop="reason">
          <el-input v-model="form.reason" type="textarea" :rows="3" placeholder="请输入调整原因" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button v-if="!isView" type="primary" :loading="submitting" @click="handleSubmit">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/self/index'
import { useUserStore } from '@/stores/user'
import { getProductPage } from '@/api/merchant/product'

const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouseList = ref([])
const skuOptions = ref([])
const dialogVisible = ref(false)
const isView = ref(false)
const formRef = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20
})

const defaultForm = () => ({
  warehouseId: null,
  skuId: null,
  costDiff: 0,
  reason: ''
})

const form = reactive(defaultForm())

const formRules = {
  warehouseId: [{ required: true, message: '请选择库位', trigger: 'change' }],
  skuId: [{ required: true, message: '请选择SKU', trigger: 'change' }],
  costDiff: [{ required: true, message: '请输入成本差异', trigger: 'blur' }],
  reason: [{ required: true, message: '请输入调整原因', trigger: 'blur' }]
}

const formatMoney = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toFixed(2)
}

const loadWarehouseList = async () => {
  try {
    const res = await api.getLocationList()
    if (res.code === 200) {
      warehouseList.value = res.data || []
    }
  } catch (e) {
    console.error('Load location list failed:', e)
  }
}

const loadSkuOptions = async () => {
  try {
    const res = await getProductPage({ pageNum: 1, pageSize: 500 }).catch(() => ({ data: { records: [] } }))
    if (res.code === 200) {
      skuOptions.value = res.data?.records || []
    }
  } catch (e) {
    console.error('Load SKU options failed:', e)
  }
}

const loadData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    }
    const res = await api.getCostAdjustmentPage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (e) {
    console.error('Load cost adjustment list failed:', e)
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNum = 1
  loadData()
}

const resetQuery = () => {
  queryParams.pageNum = 1
  queryParams.pageSize = 20
  loadData()
}

const handleAdd = () => {
  isView.value = false
  Object.assign(form, defaultForm())
  dialogVisible.value = true
}

const handleViewDetail = async (row) => {
  try {
    const res = await api.getCostAdjustmentDetail(row.id)
    if (res.code === 200 && res.data) {
      isView.value = true
      form.warehouseId = res.data.warehouseId
      form.skuId = res.data.skuId
      form.costDiff = res.data.costDiff
      form.reason = res.data.reason || ''
      dialogVisible.value = true
    }
  } catch (e) {
    console.error('Load cost adjustment detail failed:', e)
    ElMessage.error('加载详情失败')
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const userStore = useUserStore()
    const res = await api.createCostAdjustment({
      orgId: userStore.orgId,
      warehouseId: form.warehouseId,
      skuId: form.skuId,
      costDiff: form.costDiff,
      reason: form.reason
    })
    if (res.code === 200) {
      ElMessage.success('创建成功')
      dialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.message || '创建失败')
    }
  } catch (e) {
    console.error('Create cost adjustment failed:', e)
    ElMessage.error('创建失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadWarehouseList()
  loadSkuOptions()
  loadData()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 16px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;

  .page-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--text-primary);
    margin: 0;
  }
}

.filter-section {
  padding: 16px;
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: 8px;
  margin-bottom: 16px;
}

.amount {
  font-weight: 500;
  font-family: var(--font-family-number, monospace);
}

.text-danger {
  color: var(--danger);
  font-weight: 500;
}

.text-success {
  color: var(--success);
  font-weight: 500;
}

.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
