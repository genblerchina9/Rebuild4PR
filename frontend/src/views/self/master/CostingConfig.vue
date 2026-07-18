<template>
  <div class="page-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" label-width="80px">
      <el-form-item label="配置级别" prop="configType">
        <el-select v-model="queryParams.configType" placeholder="全部" clearable style="width: 160px" :teleported="false">
          <el-option label="全局" value="GLOBAL" />
          <el-option label="类目级" value="CATEGORY" />
          <el-option label="SKU级" value="SKU" />
        </el-select>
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
      <el-table-column label="配置级别" align="center" prop="configTypeLabel" width="120" />
      <el-table-column label="核算方式" align="center" prop="costingMethod" width="140">
        <template #default="{ row }">
          <el-tag size="small">{{ costingMethodLabel(row.costingMethod) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="适用对象" align="center" prop="targetName" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.targetName || (row.configType === 'GLOBAL' ? '全部商品' : '--') }}
        </template>
      </el-table-column>
      <el-table-column label="生效日期" align="center" prop="effectiveDate" width="120" />
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" align="center" prop="remark" show-overflow-tooltip />
      <el-table-column label="操作" align="center" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
          <el-button link type="danger" size="small" @click="handleDelete(row)" :disabled="row.configType === 'GLOBAL'">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="配置级别" prop="configType">
          <el-select v-model="form.configType" placeholder="请选择配置级别" style="width: 100%" :teleported="false" :disabled="!!form.id" @change="handleConfigTypeChange">
            <el-option label="全局" value="GLOBAL" />
            <el-option label="类目级" value="CATEGORY" />
            <el-option label="SKU级" value="SKU" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.configType === 'CATEGORY'" label="类目" prop="targetId">
          <el-select v-model="form.targetId" placeholder="请选择类目" style="width: 100%" :teleported="false" filterable>
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.configType === 'SKU'" label="商品SKU" prop="targetId">
          <el-select v-model="form.targetId" placeholder="请选择商品" style="width: 100%" :teleported="false" filterable>
            <el-option v-for="item in skuOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="核算方式" prop="costingMethod">
          <el-select v-model="form.costingMethod" placeholder="请选择核算方式" style="width: 100%" :teleported="false">
            <el-option label="先进先出法" value="FIFO" />
            <el-option label="加权平均法" value="WA" />
          </el-select>
        </el-form-item>
        <el-form-item label="生效日期" prop="effectiveDate">
          <el-date-picker v-model="form.effectiveDate" type="date" value-format="YYYY-MM-DD" placeholder="选择生效日期" style="width: 100%" :teleported="false" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCostingConfigList, createCostingConfig, updateCostingConfig, deleteCostingConfig } from '@/api/self/index'
import request from '@/utils/request'

const formRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('')
const categoryOptions = ref([])
const skuOptions = ref([])

const queryParams = reactive({
  configType: ''
})

const initForm = () => ({
  id: null,
  configType: '',
  targetId: null,
  costingMethod: '',
  effectiveDate: '',
  status: 1,
  remark: ''
})

const form = reactive(initForm())

const configTypeRules = {
  configType: [{ required: true, message: '请选择配置级别', trigger: 'change' }],
  costingMethod: [{ required: true, message: '请选择核算方式', trigger: 'change' }],
  targetId: [{ required: true, message: '请选择适用对象', trigger: 'change' }]
}

const rules = ref(configTypeRules)

const costingMethodMap = {
  FIFO: '先进先出法',
  WA: '加权平均法'
}

function costingMethodLabel(value) {
  return costingMethodMap[value] || value || '-'
}

function handleConfigTypeChange(val) {
  form.targetId = null
  if (val === 'GLOBAL') {
    rules.value = {
      configType: [{ required: true, message: '请选择配置级别', trigger: 'change' }],
      costingMethod: [{ required: true, message: '请选择核算方式', trigger: 'change' }]
    }
  } else {
    rules.value = configTypeRules
    loadTargetOptions(val)
  }
}

function getList() {
  loading.value = true
  const params = {}
  if (queryParams.configType) params.configType = queryParams.configType
  getCostingConfigList(params).then(res => {
    tableData.value = res.data || []
  }).finally(() => {
    loading.value = false
  })
}

function loadTargetOptions(configType) {
  if (configType === 'CATEGORY') {
    request({ url: '/self/costing-config/product/category-list', method: 'get' }).then(res => {
      categoryOptions.value = res.data || []
    }).catch(() => {
      categoryOptions.value = []
    })
  } else if (configType === 'SKU') {
    request({ url: '/self/costing-config/product/sku-list', method: 'get' }).then(res => {
      skuOptions.value = res.data || []
    }).catch(() => {
      skuOptions.value = []
    })
  }
}

function handleQuery() {
  getList()
}

function resetQuery() {
  queryParams.configType = ''
  getList()
}

function handleAdd() {
  Object.assign(form, initForm())
  rules.value = configTypeRules
  dialogTitle.value = '新增核算方式配置'
  dialogVisible.value = true
}

function handleEdit(row) {
  Object.assign(form, {
    id: row.id,
    configType: row.configType,
    targetId: row.targetId,
    costingMethod: row.costingMethod,
    effectiveDate: row.effectiveDate,
    status: row.status,
    remark: row.remark || ''
  })
  handleConfigTypeChange(row.configType)
  dialogTitle.value = '编辑核算方式配置'
  dialogVisible.value = true
}

function handleSubmit() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    const api = form.id ? updateCostingConfig : createCostingConfig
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
  if (row.configType === 'GLOBAL') {
    ElMessage.warning('全局默认配置不可删除')
    return
  }
  ElMessageBox.confirm('确认删除该核算方式配置？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    deleteCostingConfig(row.id).then(() => {
      ElMessage.success('删除成功')
      getList()
    })
  }).catch(() => {})
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.page-container { padding: 0; }
.mb8 { margin-bottom: 8px; }
</style>
