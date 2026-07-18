<template>
  <div class="page-container">
    <div class="page-header">
      <h3 class="page-title">报损报溢</h3>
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
        <el-form-item label="类型">
          <el-select
            v-model="queryParams.lossType"
            placeholder="全部类型"
            clearable
            style="width: 140px"
            :teleported="false"
          >
            <el-option label="盘点差异" value="STOCKTAKING" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="queryParams.dateRange"
            type="daterange"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 240px"
            :teleported="false"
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

    <el-table v-loading="loading" :data="tableData" size="small" stripe border>
      <el-table-column prop="skuCode" label="SKU编码" min-width="130" show-overflow-tooltip />
      <el-table-column prop="skuName" label="SKU名称" min-width="160" show-overflow-tooltip />
      <el-table-column prop="warehouseName" label="库位" min-width="120" show-overflow-tooltip />
      <el-table-column prop="lossType" label="类型" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="row.lossType === 'STOCKTAKING' ? 'primary' : 'info'" size="small">
            {{ row.lossType === 'STOCKTAKING' ? '盘点差异' : '其他' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="qty" label="数量" width="100" align="right">
        <template #default="{ row }">
          <span :class="{ 'text-danger': row.qty < 0, 'text-success': row.qty > 0 }">{{ row.qty }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="unitCost" label="单位成本" width="110" align="right">
        <template #default="{ row }">
          <span class="amount">{{ formatMoney(row.unitCost) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="amount" label="金额" width="120" align="right">
        <template #default="{ row }">
          <span class="amount" :class="{ 'text-danger': row.amount < 0, 'text-success': row.amount > 0 }">
            {{ formatMoney(row.amount) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="lossDate" label="日期" width="110" align="center" />
      <el-table-column prop="status" label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'CONFIRMED' ? 'success' : 'info'" size="small">
            {{ row.status === 'CONFIRMED' ? '已确认' : '待确认' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="80" align="center" fixed="right">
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

    <!-- 查看详情弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      title="报损报溢详情"
      width="600px"
      destroy-on-close
    >
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="SKU编码">{{ detailData.skuCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="SKU名称">{{ detailData.skuName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="库位">{{ detailData.warehouseName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <el-tag :type="detailData.lossType === 'STOCKTAKING' ? 'primary' : 'info'" size="small">
            {{ detailData.lossType === 'STOCKTAKING' ? '盘点差异' : '其他' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="数量">
          <span :class="{ 'text-danger': detailData.qty < 0, 'text-success': detailData.qty > 0 }">
            {{ detailData.qty }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="单位成本">{{ formatMoney(detailData.unitCost) }}</el-descriptions-item>
        <el-descriptions-item label="金额">
          <span :class="{ 'text-danger': detailData.amount < 0, 'text-success': detailData.amount > 0 }">
            {{ formatMoney(detailData.amount) }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="日期">{{ detailData.lossDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detailData.status === 'CONFIRMED' ? 'success' : 'info'" size="small">
            {{ detailData.status === 'CONFIRMED' ? '已确认' : '待确认' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detailData.remark || '-' }}</el-descriptions-item>
      </el-descriptions>

      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import * as api from '@/api/self/index'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouseList = ref([])
const dialogVisible = ref(false)
const detailData = ref({})

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  warehouseId: null,
  lossType: null,
  dateRange: null
})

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

const loadData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      warehouseId: queryParams.warehouseId || undefined,
      lossType: queryParams.lossType || undefined,
      lossDateStart: queryParams.dateRange?.[0] || undefined,
      lossDateEnd: queryParams.dateRange?.[1] || undefined
    }
    const res = await api.getLossPage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (e) {
    console.error('Load loss list failed:', e)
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
  queryParams.lossType = null
  queryParams.dateRange = null
  loadData()
}

const handleViewDetail = async (row) => {
  try {
    const res = await api.getLossDetail(row.id)
    if (res.code === 200 && res.data) {
      detailData.value = res.data
      dialogVisible.value = true
    }
  } catch (e) {
    console.error('Load loss detail failed:', e)
    ElMessage.error('加载详情失败')
  }
}

onMounted(() => {
  loadWarehouseList()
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

.text-success {
  color: var(--success);
  font-weight: 500;
}

.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
