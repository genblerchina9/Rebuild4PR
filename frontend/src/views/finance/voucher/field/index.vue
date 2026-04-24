<template>
  <div class="voucher-field-page page-container">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header-left">
        <h1 class="page-title">凭证字段定义</h1>
      </div>
      <div class="page-header-right">
        <el-button type="primary" @click="handleAdd">
          <Icon name="Plus" :size="16" style="margin-right: 4px" />
          新增字段
        </el-button>
      </div>
    </div>

    <!-- Filter Card -->
    <div class="filter-card">
      <el-form :inline="true" :model="filters" class="filter-form">
        <el-form-item label="ERP类型">
          <el-select v-model="filters.erpType" clearable placeholder="全部" style="width: 130px">
            <el-option label="用友NC" value="NC" />
            <el-option label="金蝶" value="KINGDEE" />
            <el-option label="SAP" value="SAP" />
          </el-select>
        </el-form-item>
        <el-form-item label="字段类型">
          <el-select v-model="filters.type" clearable placeholder="全部" style="width: 160px">
            <el-option label="ufinterface根节点" :value="0" />
            <el-option label="凭证头" :value="1" />
            <el-option label="辅助账" :value="2" />
            <el-option label="分录字段" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">
            <Icon name="Search" :size="16" />
            查询
          </el-button>
          <el-button @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Data Table -->
    <div class="data-card">
      <el-table :data="records" border size="small" v-loading="loading">
        <el-table-column label="字段名称" prop="name" min-width="160" />
        <el-table-column label="字段类型" width="140" align="center">
          <template #default="{ row }">
            <el-tag :type="getTypeTagType(row.type)" size="small" round>
              {{ getTypeLabel(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="显示顺序" prop="seq" width="100" align="center" />
        <el-table-column label="是否显示" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.display === 1"
              @change="(val) => handleDisplayChange(row, val)"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column label="ERP类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getErpTagType(row.erpType)" size="small" round>
              {{ getErpLabel(row.erpType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="字段说明" prop="illustration" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
              <el-button type="danger" size="small" link @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Add/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑字段定义' : '新增字段定义'"
      width="560px"
      destroy-on-close
      class="voucher-field-dialog"
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="字段名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入字段名称" />
        </el-form-item>
        <el-form-item label="ERP类型" prop="erpType">
          <el-select v-model="form.erpType" :teleported="false" style="width: 100%">
            <el-option label="用友NC" value="NC" />
            <el-option label="金蝶" value="KINGDEE" />
            <el-option label="SAP" value="SAP" />
          </el-select>
        </el-form-item>
        <el-form-item label="字段类型" prop="type">
          <el-select v-model="form.type" :teleported="false" style="width: 100%">
            <el-option label="ufinterface根节点" :value="0" />
            <el-option label="凭证头" :value="1" />
            <el-option label="辅助账" :value="2" />
            <el-option label="分录字段" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="显示顺序" prop="seq">
          <el-input-number v-model="form.seq" :min="1" :max="999" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="是否显示">
          <el-switch
            v-model="form.displayValue"
            active-text="显示"
            inactive-text="隐藏"
            inline-prompt
          />
        </el-form-item>
        <el-form-item label="字段说明">
          <el-input
            v-model="form.illustration"
            type="textarea"
            :rows="3"
            placeholder="请输入字段说明"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { voucherFieldApi } from '@/api/finance/voucherField'

var loading = ref(false)
var submitLoading = ref(false)
var records = ref([])
var dialogVisible = ref(false)
var isEdit = ref(false)
var formRef = ref(null)

var filters = reactive({
  erpType: '',
  type: ''
})

var form = reactive({
  id: null,
  name: '',
  erpType: 'NC',
  type: 1,
  seq: 1,
  displayValue: true,
  illustration: ''
})

var formRules = {
  name: [{ required: true, message: '请输入字段名称', trigger: 'blur' }],
  erpType: [{ required: true, message: '请选择ERP类型', trigger: 'change' }],
  type: [{ required: true, message: '请选择字段类型', trigger: 'change' }],
  seq: [{ required: true, message: '请输入显示顺序', trigger: 'blur' }]
}

onMounted(function () {
  loadData()
})

function loadData() {
  loading.value = true
  var params = {
    erpType: filters.erpType || undefined,
    type: filters.type !== '' && filters.type !== null ? filters.type : undefined
  }
  voucherFieldApi.list(params).then(function (res) {
    records.value = res.data || []
  }).catch(function (e) {
    console.error('Failed to load field defs:', e)
    ElMessage.error('获取字段定义列表失败')
  }).finally(function () {
    loading.value = false
  })
}

function resetFilters() {
  filters.erpType = ''
  filters.type = ''
  loadData()
}

function handleAdd() {
  isEdit.value = false
  form.id = null
  form.name = ''
  form.erpType = 'NC'
  form.type = 1
  form.seq = 1
  form.displayValue = true
  form.illustration = ''
  dialogVisible.value = true
}

function handleEdit(row) {
  isEdit.value = true
  form.id = row.id
  form.name = row.name || ''
  form.erpType = row.erpType || 'NC'
  form.type = row.type != null ? row.type : 1
  form.seq = row.seq != null ? row.seq : 1
  form.displayValue = row.display === 1
  form.sqlFieldType = row.sqlFieldType != null ? row.sqlFieldType : 0
  form.illustration = row.illustration || ''
  dialogVisible.value = true
}

function handleSubmit() {
  formRef.value?.validate().then(function () {
    submitLoading.value = true
    var payload = {
      name: form.name,
      erpType: form.erpType,
      type: form.type,
      seq: form.seq,
      display: form.displayValue ? 1 : 0,
      illustration: form.illustration || null
    }
    var promise
    if (isEdit.value) {
      payload.id = form.id
      promise = voucherFieldApi.update(payload)
    } else {
      promise = voucherFieldApi.create(payload)
    }
    promise.then(function () {
      ElMessage.success(isEdit.value ? '修改成功' : '创建成功')
      dialogVisible.value = false
      loadData()
    }).catch(function (e) {
      console.error('Failed to submit:', e)
    }).finally(function () {
      submitLoading.value = false
    })
  }).catch(function () {
    // validation failed
  })
}

function handleDisplayChange(row, val) {
  var payload = {
    id: row.id,
    name: row.name,
    erpType: row.erpType,
    type: row.type,
    seq: row.seq,
    display: val ? 1 : 0,
    illustration: row.illustration
  }
  voucherFieldApi.update(payload).then(function () {
    ElMessage.success(val ? '已设为显示' : '已设为隐藏')
    loadData()
  }).catch(function (e) {
    console.error('Failed to change display:', e)
  })
}

function handleDelete(row) {
  ElMessageBox.confirm(
    '确定要删除字段定义"' + row.name + '"吗？',
    '删除确认',
    { type: 'warning' }
  ).then(function () {
    return voucherFieldApi.delete(row.id)
  }).then(function () {
    ElMessage.success('删除成功')
    loadData()
  }).catch(function () {
    // cancelled or error
  })
}

// -- Helpers --

function getTypeLabel(type) {
  var map = { 0: 'ufinterface', 1: '凭证头', 2: '辅助账', 3: '分录字段' }
  return map[type] != null ? map[type] : '-'
}

function getTypeTagType(type) {
  var map = { 0: 'info', 1: 'primary', 2: 'warning', 3: 'success' }
  return map[type] != null ? map[type] : 'info'
}

function getErpLabel(type) {
  var map = { NC: '用友NC', KINGDEE: '金蝶', SAP: 'SAP' }
  return map[type] || type || '-'
}

function getErpTagType(type) {
  var map = { NC: 'primary', KINGDEE: 'warning', SAP: 'success' }
  return map[type] || 'info'
}
</script>

<style lang="scss" scoped>
.voucher-field-page {
  padding: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-bold);
  color: var(--text-primary);
}

.filter-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
  margin-bottom: 16px;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.data-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
</style>

<style lang="scss">
/* Non-scoped styles for dialog */
.voucher-field-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
  }
}
</style>
