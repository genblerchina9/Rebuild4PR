<template>
  <div class="page-container">
    <div class="page-header">
      <h3 class="page-title">库存盘点</h3>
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
      <el-table-column prop="stocktakingNo" label="盘点单号" min-width="150" show-overflow-tooltip />
      <el-table-column prop="warehouseName" label="库位" min-width="120" show-overflow-tooltip />
      <el-table-column prop="totalSystemQty" label="系统数量" width="100" align="right" />
      <el-table-column prop="totalActualQty" label="实盘数量" width="100" align="right" />
      <el-table-column prop="totalDiffQty" label="差异数量" width="100" align="right">
        <template #default="{ row }">
          <span :class="{ 'text-danger': row.totalDiffQty < 0, 'text-success': row.totalDiffQty > 0 }">
            {{ row.totalDiffQty }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="totalDiffAmount" label="差异金额" width="120" align="right">
        <template #default="{ row }">
          <span :class="{ 'text-danger': row.totalDiffAmount < 0, 'text-success': row.totalDiffAmount > 0 }">
            {{ formatMoney(row.totalDiffAmount) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="120" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="stocktakingDate" label="盘点日期" width="110" align="center" />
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
      :title="isView ? '盘点单详情' : '新增盘点单'"
      width="800px"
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
        <el-form-item label="盘点日期" prop="stocktakingDate">
          <el-date-picker
            v-model="form.stocktakingDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择盘点日期"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>

        <el-divider content-position="left">盘点明细</el-divider>

        <el-table :data="form.items" border size="small" style="margin-bottom: 12px">
          <el-table-column label="SKU编码" min-width="130">
            <template #default="{ row }">
              <el-input v-model="row.skuCode" :disabled="isView" placeholder="编码" />
            </template>
          </el-table-column>
          <el-table-column label="SKU名称" min-width="150">
            <template #default="{ row }">
              <el-input v-model="row.skuName" :disabled="isView" placeholder="名称" />
            </template>
          </el-table-column>
          <el-table-column label="系统数量" width="110" align="right">
            <template #default="{ row }">
              <span>{{ row.systemQty }}</span>
            </template>
          </el-table-column>
          <el-table-column label="实盘数量" width="130">
            <template #default="{ row }">
              <el-input-number
                v-model="row.actualQty"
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

        <el-button v-if="!isView" type="primary" link @click="form.items.push({ skuCode: '', skuName: '', systemQty: 0, actualQty: 0 })">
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
import Icon from '@/components/Icon/index.vue'
import * as api from '@/api/self/index'
import { useUserStore } from '@/stores/user'

const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouseList = ref([])
const dialogVisible = ref(false)
const isView = ref(false)
const formRef = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20
})

const defaultForm = () => ({
  warehouseId: null,
  stocktakingDate: '',
  remark: '',
  items: [{ skuCode: '', skuName: '', systemQty: 0, actualQty: 0 }]
})

const form = reactive(defaultForm())

const formRules = {
  warehouseId: [{ required: true, message: '请选择库位', trigger: 'change' }],
  stocktakingDate: [{ required: true, message: '请选择盘点日期', trigger: 'change' }]
}

const formatMoney = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toFixed(2)
}

const statusTagType = (status) => {
  const map = {
    DRAFT: 'info',
    PENDING_APPROVAL: 'warning',
    APPROVED: 'success',
    ADJUSTED: '',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

const statusLabel = (status) => {
  const map = {
    DRAFT: '草稿',
    PENDING_APPROVAL: '待审批',
    APPROVED: '已审批',
    ADJUSTED: '已调整',
    CANCELLED: '已取消'
  }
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

const loadData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    }
    const res = await api.getStocktakePage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (e) {
    console.error('Load stocktaking list failed:', e)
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
    const res = await api.getStocktakeDetail(row.id)
    if (res.code === 200 && res.data) {
      isView.value = true
      form.warehouseId = res.data.warehouseId
      form.stocktakingDate = res.data.stocktakingDate
      form.remark = res.data.remark || ''
      form.items = (res.data.items || []).map(item => ({
        skuCode: item.skuCode || '',
        skuName: item.skuName || '',
        systemQty: item.systemQty || 0,
        actualQty: item.actualQty || 0
      }))
      dialogVisible.value = true
    }
  } catch (e) {
    console.error('Load stocktaking detail failed:', e)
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

  const validItems = form.items.filter(item => item.skuCode || item.skuName)
  if (validItems.length === 0) {
    ElMessage.warning('请至少添加一条盘点明细')
    return
  }

  submitting.value = true
  try {
    const userStore = useUserStore()
    const res = await api.createStocktake({
      orgId: userStore.orgId,
      warehouseId: form.warehouseId,
      stocktakingDate: form.stocktakingDate,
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
    console.error('Create stocktaking failed:', e)
    ElMessage.error('创建失败')
  } finally {
    submitting.value = false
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
