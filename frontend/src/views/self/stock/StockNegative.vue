<template>
  <div class="page-container">
    <div class="page-header">
      <h3 class="page-title">库存预警</h3>
    </div>

    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="组织">
          <el-select
            v-model="queryParams.orgId"
            placeholder="全部组织"
            clearable
            style="width: 200px"
            :teleported="false"
          >
            <el-option
              v-for="item in orgList"
              :key="item.id"
              :label="item.orgName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">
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

    <el-alert
      title="以下列表展示库存数量为负的异常记录，请及时处理"
      type="warning"
      show-icon
      :closable="false"
      style="margin-bottom: 16px"
    />

    <el-table v-loading="loading" :data="tableData" size="small" stripe border :row-class-name="rowClassName">
      <el-table-column prop="skuCode" label="SKU编码" min-width="130" show-overflow-tooltip />
      <el-table-column prop="skuName" label="SKU名称" min-width="160" show-overflow-tooltip />
      <el-table-column prop="warehouseName" label="库位" min-width="120" show-overflow-tooltip />
      <el-table-column prop="qty" label="库存数量" width="110" align="right">
        <template #default="{ row }">
          <span class="text-danger">{{ row.qty }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="avgCost" label="加权均价" width="120" align="right">
        <template #default="{ row }">
          <span class="amount">{{ formatMoney(row.avgCost) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="totalCost" label="库存金额" width="120" align="right">
        <template #default="{ row }">
          <span class="amount text-danger">{{ formatMoney(row.totalCost) }}</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import * as api from '@/api/self/index'
import { getOrganizationList } from '@/api/organization'

const loading = ref(false)
const tableData = ref([])
const orgList = ref([])

const queryParams = reactive({
  orgId: null
})

const formatMoney = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toFixed(2)
}

const rowClassName = ({ row }) => {
  if (row.qty < 0) return 'negative-row'
  return ''
}

const loadOrgList = async () => {
  try {
    const res = await getOrganizationList()
    if (res.code === 200) {
      orgList.value = res.data || []
    }
  } catch (e) {
    console.error('Load org list failed:', e)
  }
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await api.getStockNegative(queryParams.orgId || undefined)
    if (res.code === 200) {
      tableData.value = res.data || []
    }
  } catch (e) {
    console.error('Load stock negative failed:', e)
  } finally {
    loading.value = false
  }
}

const resetQuery = () => {
  queryParams.orgId = null
  loadData()
}

onMounted(() => {
  loadOrgList()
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

:deep(.negative-row) {
  background-color: rgba(239, 68, 68, 0.06) !important;

  td {
    color: var(--danger);
  }
}
</style>
