<template>
  <div class="page-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input v-model="queryParams.keyword" placeholder="编码/名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">搜索</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain @click="handleAdd">
          <template #icon><Plus :size="14" /></template>新增
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="tableData" border stripe size="small">
      <el-table-column label="仓库编码" align="center" prop="warehouseCode" show-overflow-tooltip />
      <el-table-column label="仓库名称" align="center" prop="warehouseName" show-overflow-tooltip />
      <el-table-column label="地点类型" align="center" prop="locationType" width="110">
        <template #default="scope">
          <el-tag :type="locationTypeTag(scope.row.locationType)" size="small">
            {{ scope.row.locationTypeLabel || locationTypeLabel(scope.row.locationType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="地址" align="center" prop="address" show-overflow-tooltip />
      <el-table-column label="管理员" align="center" prop="managerName" show-overflow-tooltip />
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="允许销售" align="center" prop="allowSales" width="90">
        <template #default="scope">
          <el-tag :type="scope.row.allowSales === 1 ? 'success' : 'info'" size="small" effect="light">
            {{ scope.row.allowSales === 1 ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="120" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button link type="danger" size="small" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="仓库编码" prop="warehouseCode">
          <el-input v-model="form.warehouseCode" placeholder="请输入仓库编码" />
        </el-form-item>
        <el-form-item label="仓库名称" prop="warehouseName">
          <el-input v-model="form.warehouseName" placeholder="请输入仓库名称" />
        </el-form-item>
        <el-form-item label="地点类型" prop="locationType">
          <el-select v-model="form.locationType" placeholder="请选择地点类型" style="width: 100%" :teleported="false">
            <el-option label="仓库" value="WAREHOUSE" />
            <el-option label="柜台" value="COUNTER" />
            <el-option label="采配中心" value="DISTRIBUTION_CENTER" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.locationType === 'COUNTER'" label="关联铺位" prop="shopId">
          <el-input v-model="form.shopId" placeholder="请输入铺位ID" />
        </el-form-item>
        <el-form-item label="地址" prop="address">
          <el-input v-model="form.address" placeholder="请输入地址" />
        </el-form-item>
        <el-form-item label="管理员" prop="managerName">
          <el-input v-model="form.managerName" placeholder="请输入管理员姓名" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="允许销售">
          <el-switch v-model="form.allowSales" :active-value="1" :inactive-value="0" active-text="是" inactive-text="否" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getWarehousePage, createWarehouse, updateWarehouse, deleteWarehouse } from '@/api/self/index'
import { useUserStore } from '@/stores/user'

const formRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const dialogTitle = ref('')

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  keyword: ''
})

const initForm = () => {
  const userStore = useUserStore()
  return {
    id: null,
    orgId: userStore.orgId,
    warehouseCode: '',
    warehouseName: '',
    locationType: 'WAREHOUSE',
    allowSales: 0,
    shopId: null,
    address: '',
    managerName: '',
    status: 1
  }
}

const form = reactive(initForm())

const rules = {
  warehouseCode: [{ required: true, message: '请输入仓库编码', trigger: 'blur' }],
  warehouseName: [{ required: true, message: '请输入仓库名称', trigger: 'blur' }],
  locationType: [{ required: true, message: '请选择地点类型', trigger: 'change' }]
}

const locationTypeMap = {
  WAREHOUSE: '仓库',
  COUNTER: '柜台',
  DISTRIBUTION_CENTER: '采配中心'
}

function locationTypeLabel(value) {
  return locationTypeMap[value] || value || '-'
}

function locationTypeTag(value) {
  const map = { WAREHOUSE: '', COUNTER: 'success', DISTRIBUTION_CENTER: 'warning' }
  return map[value] || 'info'
}

function getList() {
  loading.value = true
  getWarehousePage(queryParams).then(res => {
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  queryParams.keyword = ''
  queryParams.pageNum = 1
  getList()
}

function handleAdd() {
  Object.assign(form, initForm())
  dialogTitle.value = '新增仓库'
  dialogVisible.value = true
}

function handleEdit(row) {
  Object.assign(form, { ...row })
  dialogTitle.value = '编辑仓库'
  dialogVisible.value = true
}

function handleSubmit() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    const api = form.id ? updateWarehouse : createWarehouse
    api(form).then(() => {
      ElMessage.success(form.id ? '修改成功' : '新增成功')
      dialogVisible.value = false
      getList()
    }).finally(() => {
      submitting.value = false
    })
  })
}

function handleDelete(row) {
  ElMessageBox.confirm(`确认删除仓库「${row.warehouseName}」？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    deleteWarehouse(row.id).then(() => {
      ElMessage.success('删除成功')
      getList()
    })
  }).catch(() => {})
}

getList()
</script>

<style scoped>
.page-container { padding: 0; }
.mb8 { margin-bottom: 8px; }
.pagination-container { margin-top: 12px; display: flex; justify-content: flex-end; }
</style>
