<template>
  <div class="page-container">
    <div class="page-header">
      <h3 class="page-title">调拨单</h3>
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
      <el-table-column prop="transferNo" label="调拨单号" min-width="150" show-overflow-tooltip />
      <el-table-column prop="fromWarehouseName" label="调出库位" min-width="120" show-overflow-tooltip />
      <el-table-column prop="toWarehouseName" label="调入库位" min-width="120" show-overflow-tooltip />
      <el-table-column prop="totalQty" label="总数量" width="100" align="right" />
      <el-table-column prop="status" label="状态" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">
            {{ statusLabel(row.status) }}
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
      :title="isView ? '调拨单详情' : '新增调拨单'"
      width="700px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px" :disabled="isView">
        <el-form-item label="调出库位" prop="fromWarehouseId">
          <el-select v-model="form.fromWarehouseId" placeholder="请选择调出库位" style="width: 100%" :teleported="false">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="(item.locationTypeLabel ? item.locationTypeLabel + ' - ' : '') + item.warehouseName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="调入库位" prop="toWarehouseId">
          <el-select v-model="form.toWarehouseId" placeholder="请选择调入库位" style="width: 100%" :teleported="false">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="(item.locationTypeLabel ? item.locationTypeLabel + ' - ' : '') + item.warehouseName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>

        <el-divider content-position="left">调拨明细</el-divider>

        <el-table :data="form.items" border size="small" style="margin-bottom: 12px">
          <el-table-column label="SKU" min-width="200">
            <template #default="{ row, $index }">
              <el-select
                v-model="row.skuId"
                placeholder="选择SKU"
                filterable
                style="width: 100%"
                :teleported="false"
                :disabled="isView"
              >
                <el-option
                  v-for="s in skuOptions"
                  :key="s.id"
                  :label="`${s.skuCode} - ${s.skuName}`"
                  :value="s.id"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="数量" width="150">
            <template #default="{ row }">
              <el-input-number
                v-model="row.qty"
                :min="1"
                :precision="0"
                controls-position="right"
                style="width: 100%"
                :disabled="isView"
              />
            </template>
          </el-table-column>
          <el-table-column v-if="!isView" label="操作" width="60" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" size="small" @click="form.items.splice($index, 1)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-button v-if="!isView" type="primary" link @click="form.items.push({ skuId: null, qty: 1 })">
          <Plus :size="14" />
          添加明细
        </el-button>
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
  fromWarehouseId: null,
  toWarehouseId: null,
  remark: '',
  items: [{ skuId: null, qty: 1 }]
})

const form = reactive(defaultForm())

const formRules = {
  fromWarehouseId: [{ required: true, message: '请选择调出库位', trigger: 'change' }],
  toWarehouseId: [{ required: true, message: '请选择调入库位', trigger: 'change' }]
}

const statusTagType = (status) => {
  const map = { DRAFT: 'info', CONFIRMED: 'success', CANCELLED: 'danger' }
  return map[status] || 'info'
}

const statusLabel = (status) => {
  const map = { DRAFT: '草稿', CONFIRMED: '已确认', CANCELLED: '已取消' }
  return map[status] || status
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
    const res = await api.getTransferPage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (e) {
    console.error('Load transfer list failed:', e)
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
    const res = await api.getTransferDetail(row.id)
    if (res.code === 200 && res.data) {
      isView.value = true
      form.fromWarehouseId = res.data.fromWarehouseId
      form.toWarehouseId = res.data.toWarehouseId
      form.remark = res.data.remark || ''
      form.items = (res.data.items || []).map(item => ({
        skuId: item.skuId,
        qty: item.qty
      }))
      dialogVisible.value = true
    }
  } catch (e) {
    console.error('Load transfer detail failed:', e)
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

  if (form.fromWarehouseId === form.toWarehouseId) {
    ElMessage.warning('调出库位与调入库位不能相同')
    return
  }

  const validItems = form.items.filter(item => item.skuId)
  if (validItems.length === 0) {
    ElMessage.warning('请至少添加一条调拨明细')
    return
  }

  submitting.value = true
  try {
    const userStore = useUserStore()
    const res = await api.createTransfer({
      orgId: userStore.orgId,
      fromWarehouseId: form.fromWarehouseId,
      toWarehouseId: form.toWarehouseId,
      remark: form.remark,
      items: validItems
    })
    if (res.code === 200) {
      ElMessage.success('创建成功')
      dialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.message || '创建失败')
    }
  } catch (e) {
    console.error('Create transfer failed:', e)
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

.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
