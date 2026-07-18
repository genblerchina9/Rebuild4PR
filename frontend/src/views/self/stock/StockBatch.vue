<template>
  <div class="page-container">
    <div class="page-header">
      <h3 class="page-title">批次台账</h3>
    </div>

    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="库位">
          <el-select
            v-model="queryParams.warehouseId"
            placeholder="全部库位"
            clearable
            style="width: 180px"
            :teleported="false"
          >
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="(item.locationTypeLabel ? item.locationTypeLabel + ' - ' : '') + item.warehouseName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="部门">
          <el-tree-select
            v-model="queryParams.deptId"
            :data="deptOptions"
            :props="{ value: 'id', label: 'label', children: 'children' }"
            placeholder="全部部门"
            clearable
            check-strictly
            filterable
            style="width: 180px"
            :teleported="false"
            :render-after-expand="false"
          />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input
            v-model="queryParams.keyword"
            placeholder="SKU编码/名称"
            clearable
            style="width: 200px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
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

    <el-table v-loading="loading" :data="tableData" size="small" stripe border show-summary :summary-method="getSummary">
      <el-table-column prop="skuCode" label="SKU编码" min-width="130" show-overflow-tooltip />
      <el-table-column prop="skuName" label="SKU名称" min-width="160" show-overflow-tooltip />
      <el-table-column prop="orgName" label="门店" width="120" show-overflow-tooltip />
      <el-table-column prop="deptName" label="部门" width="100" show-overflow-tooltip />
      <el-table-column prop="batchNo" label="批次号" min-width="140" show-overflow-tooltip />
      <el-table-column prop="warehouseName" label="库位" min-width="120" show-overflow-tooltip />
      <el-table-column prop="originalQty" label="入库数量" width="100" align="right" />
      <el-table-column prop="remainingQty" label="结存数量" width="100" align="right">
        <template #default="{ row }">
          <span :class="{ 'text-danger': row.remainingQty < 0 }">{{ row.remainingQty }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="unitCost" label="批次成本" width="110" align="right">
        <template #default="{ row }">
          <span class="amount">{{ formatMoney(row.unitCost) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="taxRate" label="税率" width="80" align="right">
        <template #default="{ row }">
          <span>{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="totalCost" label="结存金额" width="120" align="right">
        <template #default="{ row }">
          <span class="amount">{{ formatMoney(row.totalCost) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="inboundNo" label="入库单号" min-width="150" show-overflow-tooltip />
      <el-table-column prop="inboundDate" label="入库日期" width="110" align="center" />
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import * as api from '@/api/self/index'
import { useDeptTree } from '@/composables/useDeptTree'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouseList = ref([])
const { treeData: deptOptions, load: loadDeptList } = useDeptTree()

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  warehouseId: null,
  deptId: null,
  keyword: ''
})

const formatMoney = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toFixed(2)
}

const getSummary = ({ columns, data }) => {
  const sums = []
  const numFields = ['originalQty', 'remainingQty', 'totalCost']
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = ''; return }
    if (index === 1) { sums[index] = '合计'; return }
    if (numFields.includes(col.property)) {
      const val = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0)
      sums[index] = col.property.includes('Qty') ? val : val.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    } else { sums[index] = '' }
  })
  return sums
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

const loadData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      warehouseId: queryParams.warehouseId || undefined,
      deptId: queryParams.deptId || undefined,
      keyword: queryParams.keyword || undefined
    }
    const res = await api.getStockBatchPage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (e) {
    console.error('Load stock batch failed:', e)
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
  queryParams.warehouseId = null
  queryParams.deptId = null
  queryParams.keyword = ''
  loadData()
}

onMounted(() => {
  loadWarehouseList()
  loadDeptList()
  loadData()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 16px;
}

.page-header {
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

.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
