<template>
  <el-dialog
    :model-value="visible"
    title="选择商品SKU"
    width="1000px"
    append-to-body
    :close-on-click-modal="false"
    @update:model-value="$emit('update:visible', $event)"
    @open="handleOpen"
  >
    <!-- 搜索栏 -->
    <div class="filter-section" style="margin-bottom: 12px;">
      <el-form :inline="true" :model="queryParams" size="default" @submit.prevent="handleSearch">
        <el-form-item label="商品编码">
          <el-input
            v-model="queryParams.productCode"
            placeholder="商品编码"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="SKU编码">
          <el-input
            v-model="queryParams.skuCode"
            placeholder="SKU编码"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="名称">
          <el-input
            v-model="queryParams.keyword"
            placeholder="商品名称/条码"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          >
            <template #prefix><Search :size="14" /></template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Search :size="14" /> 搜索
          </el-button>
          <el-button @click="handleReset">
            <RefreshCcw :size="14" /> 重置
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 商品SKU表格 -->
    <el-table
      ref="tableRef"
      v-loading="loading"
      :data="tableData"
      border
      size="small"
      max-height="360"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column prop="productCode" label="商品编码" min-width="110" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="code-col">{{ row.productCode || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="skuCode" label="SKU编码" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="code-col">{{ row.skuCode || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="skuBarcode" label="SKU条码" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="code-col">{{ row.skuBarcode || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="skuName" label="SKU名称" min-width="140" show-overflow-tooltip />
      <el-table-column prop="retailPrice" label="零售价" width="100" align="right">
        <template #default="{ row }">
          {{ row.retailPrice != null ? Number(row.retailPrice).toFixed(2) : '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="specValues" label="规格" min-width="100" show-overflow-tooltip>
        <template #default="{ row }">{{ row.specValues || '-' }}</template>
      </el-table-column>
    </el-table>

    <!-- 底部：分页 + 操作按钮 -->
    <div class="dialog-footer-bar">
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next"
        size="small"
        @size-change="loadData"
        @current-change="loadData"
      />
      <div class="footer-actions">
        <span v-if="selectedRows.length" class="selected-hint">
          已选 <b>{{ selectedRows.length }}</b> 项
        </span>
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :disabled="selectedRows.length === 0" @click="handleConfirm">
          确认选择
        </el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, RefreshCcw } from 'lucide-vue-next'
import { getSkuPage } from '@/api/merchant/product'

const props = defineProps({
  visible: { type: Boolean, default: false },
  supplierId: { type: [String, Number], default: null }
})

const emit = defineEmits(['update:visible', 'select'])

const tableRef = ref()
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const selectedRows = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  keyword: '',
  productCode: '',
  skuCode: ''
})

// ---------- 数据加载 ----------
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    }
    if (queryParams.keyword) {
      params.keyword = queryParams.keyword
    }
    if (queryParams.productCode) {
      params.productCode = queryParams.productCode
    }
    if (queryParams.skuCode) {
      params.skuCode = queryParams.skuCode
    }
    const res = await getSkuPage(params)
    const data = res.code === 200 ? res.data : res
    tableData.value = (data?.records || []).map(item => ({
      skuId: item.skuId,
      productId: item.productId,
      productCode: item.productCode || '',
      skuCode: item.skuCode || '',
      skuBarcode: item.skuBarcode || '',
      skuName: item.skuName || '',
      retailPrice: item.retailPrice ?? null,
      costPrice: item.costPrice ?? null,
      taxRate: item.taxRate ?? null,
      specValues: item.specValues || ''
    }))
    total.value = Number(data?.total) || 0
  } catch (e) {
    console.error('加载商品SKU失败', e)
  } finally {
    loading.value = false
  }
}

// ---------- 搜索/重置 ----------
const handleSearch = () => {
  queryParams.pageNum = 1
  loadData()
}

const handleReset = () => {
  queryParams.keyword = ''
  queryParams.productCode = ''
  queryParams.skuCode = ''
  queryParams.pageNum = 1
  loadData()
}

// ---------- 多选 ----------
const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

// ---------- 弹窗打开 ----------
const handleOpen = () => {
  queryParams.keyword = ''
  queryParams.productCode = ''
  queryParams.skuCode = ''
  queryParams.pageNum = 1
  selectedRows.value = []
  loadData()
}

// ---------- 确认 ----------
const handleConfirm = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请至少选择一项')
    return
  }
  emit('select', selectedRows.value)
  handleClose()
}

// ---------- 关闭 ----------
const handleClose = () => {
  emit('update:visible', false)
}
</script>

<style lang="scss" scoped>
.code-col {
  font-family: 'SF Mono', 'Menlo', 'Consolas', monospace;
  color: var(--text-secondary);
  font-size: 12px;
}
.filter-section {
  background: var(--bg-card);
  border-radius: 8px;
  border: 1px solid var(--border-light);
  padding: 16px 20px 4px;
}
</style>

<style lang="scss">
.dialog-footer-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;

  .footer-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .selected-hint {
    font-size: 13px;
    color: var(--text-secondary);
  }
}
</style>
