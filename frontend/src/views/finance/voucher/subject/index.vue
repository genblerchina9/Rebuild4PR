<template>
  <div class="finance-subject-page page-container">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header-left">
        <h1 class="page-title">科目对照</h1>
      </div>
    </div>

    <!-- Tab Card -->
    <div class="data-card">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <!-- Tab 1: 费用项对照 -->
        <el-tab-pane label="费用项对照" name="FEE_ITEM">
          <div class="tab-toolbar">
            <el-form :inline="true" :model="feeItemFilter" class="filter-form">
              <el-form-item label="ERP类型">
                <el-select v-model="feeItemFilter.erpType" clearable placeholder="全部" style="width: 130px">
                  <el-option label="用友NC" value="NC" />
                  <el-option label="金蝶" value="KINGDEE" />
                  <el-option label="SAP" value="SAP" />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-input v-model="feeItemFilter.keyword" clearable placeholder="费用项/科目编码" style="width: 180px" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="loadData('FEE_ITEM')">
                  <Icon name="Search" :size="16" />
                  查询
                </el-button>
                <el-button type="primary" @click="handleAdd('FEE_ITEM')">
                  <Icon name="Plus" :size="16" />
                  新增
                </el-button>
              </el-form-item>
            </el-form>
          </div>
          <el-table :data="feeItemList" border size="small" v-loading="feeItemLoading">
            <el-table-column label="费用项编码" prop="feeItemCode" width="130" />
            <el-table-column label="费用项名称" prop="feeItemName" min-width="160" show-overflow-tooltip />
            <el-table-column label="科目编码" prop="subjectCode" width="130" />
            <el-table-column label="科目名称" prop="subjectName" min-width="160" show-overflow-tooltip />
            <el-table-column label="ERP类型" width="100">
              <template #default="{ row }">
                <el-tag :type="getErpTagType(row.erpType)" size="small" round>{{ getErpLabel(row.erpType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <div class="op-cell">
                  <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
                  <el-button type="danger" size="small" link @click="handleDelete(row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- Tab 2: 往来单位按门店对照 -->
        <el-tab-pane label="往来单位按门店" name="SUPPLIER_CHANNEL">
          <div class="tab-toolbar">
            <el-form :inline="true" :model="supplierChannelFilter" class="filter-form">
              <el-form-item label="ERP类型">
                <el-select v-model="supplierChannelFilter.erpType" clearable placeholder="全部" style="width: 130px">
                  <el-option label="用友NC" value="NC" />
                  <el-option label="金蝶" value="KINGDEE" />
                  <el-option label="SAP" value="SAP" />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-input v-model="supplierChannelFilter.keyword" clearable placeholder="往来单位/门店/收费主体/科目" style="width: 260px" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="loadData('SUPPLIER_CHANNEL')">
                  <Icon name="Search" :size="16" />
                  查询
                </el-button>
                <el-button type="primary" @click="handleAdd('SUPPLIER_CHANNEL')">
                  <Icon name="Plus" :size="16" />
                  新增
                </el-button>
              </el-form-item>
            </el-form>
          </div>
          <el-table :data="supplierChannelList" border size="small" v-loading="supplierChannelLoading">
            <el-table-column label="往来单位代码" prop="supplierCode" width="120" />
            <el-table-column label="往来单位名称" prop="supplierName" min-width="130" show-overflow-tooltip />
            <el-table-column label="门店代码" prop="channelCode" width="100" />
            <el-table-column label="门店名称" prop="channelName" min-width="120" show-overflow-tooltip />
            <el-table-column label="收费主体" prop="signCompanyName" min-width="130" show-overflow-tooltip />
            <el-table-column label="科目编码" prop="subjectCode" width="120" />
            <el-table-column label="科目名称" prop="subjectName" min-width="130" show-overflow-tooltip />
            <el-table-column label="ERP类型" width="90">
              <template #default="{ row }">
                <el-tag :type="getErpTagType(row.erpType)" size="small" round>{{ getErpLabel(row.erpType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <div class="op-cell">
                  <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
                  <el-button type="danger" size="small" link @click="handleDelete(row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- Tab 3: 部门对照 -->
        <el-tab-pane label="部门对照" name="DEPARTMENT">
          <div class="tab-toolbar">
            <el-form :inline="true" :model="deptFilter" class="filter-form">
              <el-form-item label="ERP类型">
                <el-select v-model="deptFilter.erpType" clearable placeholder="全部" style="width: 130px">
                  <el-option label="用友NC" value="NC" />
                  <el-option label="金蝶" value="KINGDEE" />
                  <el-option label="SAP" value="SAP" />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-input v-model="deptFilter.keyword" clearable placeholder="部门名称/编码/科目编码" style="width: 220px" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="loadData('DEPARTMENT')">
                  <Icon name="Search" :size="16" />
                  查询
                </el-button>
                <el-button type="primary" @click="handleAdd('DEPARTMENT')">
                  <Icon name="Plus" :size="16" />
                  新增
                </el-button>
              </el-form-item>
            </el-form>
          </div>
          <el-table :data="deptList" border size="small" v-loading="deptLoading">
            <el-table-column label="部门编码" prop="deptCode" width="130" />
            <el-table-column label="部门名称" prop="deptName" min-width="160" show-overflow-tooltip />
            <el-table-column label="科目编码" prop="subjectCode" width="130" />
            <el-table-column label="科目名称" prop="subjectName" min-width="160" show-overflow-tooltip />
            <el-table-column label="ERP类型" width="100">
              <template #default="{ row }">
                <el-tag :type="getErpTagType(row.erpType)" size="small" round>{{ getErpLabel(row.erpType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <div class="op-cell">
                  <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
                  <el-button type="danger" size="small" link @click="handleDelete(row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- Add/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="680px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="ERP类型" prop="erpType">
              <el-select v-model="form.erpType" :teleported="false" style="width: 100%">
                <el-option label="用友NC" value="NC" />
                <el-option label="金蝶" value="KINGDEE" />
                <el-option label="SAP" value="SAP" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="对照类型" prop="mappingType">
              <el-select v-model="form.mappingType" :teleported="false" style="width: 100%" :disabled="isEdit">
                <el-option label="费用项对照" value="FEE_ITEM" />
                <el-option label="往来单位按门店" value="SUPPLIER_CHANNEL" />
                <el-option label="部门对照" value="DEPARTMENT" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 费用项对照字段 -->
        <template v-if="form.mappingType === 'FEE_ITEM'">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="费用项" prop="feeItemId">
                <el-select
                  v-model="form.feeItemId"
                  :teleported="false"
                  filterable
                  clearable
                  placeholder="请选择费用项"
                  style="width: 100%"
                  @change="handleFeeItemChange"
                >
                  <el-option
                    v-for="item in feeItemOptions"
                    :key="item.id"
                    :label="item.itemName"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="费用项编码">
                <el-input v-model="form.feeItemCode" disabled placeholder="自动填充" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 往来单位按门店对照字段 -->
        <template v-if="form.mappingType === 'SUPPLIER_CHANNEL'">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="往来单位" prop="supplierId">
                <el-select
                  v-model="form.supplierId"
                  :teleported="false"
                  filterable
                  clearable
                  placeholder="请选择往来单位"
                  style="width: 100%"
                  @change="handleSupplierChange"
                >
                  <el-option
                    v-for="item in merchantOptions"
                    :key="item.id"
                    :label="item.merchantName"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="往来单位代码">
                <el-input v-model="form.supplierCode" disabled placeholder="自动填充" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="门店" prop="channelId">
                <el-select
                  v-model="form.channelId"
                  :teleported="false"
                  filterable
                  clearable
                  placeholder="请选择组织门店"
                  style="width: 100%"
                  @change="handleChannelChange"
                >
                  <el-option
                    v-for="item in orgStoreOptions"
                    :key="item.id"
                    :label="item.orgName"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="收费主体">
                <el-select
                  v-model="form.signCompanyId"
                  :teleported="false"
                  filterable
                  clearable
                  placeholder="请选择收费主体"
                  style="width: 100%"
                  @change="handleSignCompanyChange"
                >
                  <el-option
                    v-for="item in signCompanyOptions"
                    :key="item.id"
                    :label="item.companyName"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 部门对照字段 -->
        <template v-if="form.mappingType === 'DEPARTMENT'">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="部门" prop="deptId">
                <el-select
                  v-model="form.deptId"
                  :teleported="false"
                  filterable
                  clearable
                  placeholder="请选择部门"
                  style="width: 100%"
                  @change="handleDeptChange"
                >
                  <el-option
                    v-for="item in deptOptions"
                    :key="item.id"
                    :label="item.deptName"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="部门编码">
                <el-input v-model="form.deptCode" disabled placeholder="自动填充" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 科目信息（所有类型共有） -->
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="科目编码" prop="subjectCode">
              <el-input v-model="form.subjectCode" placeholder="请输入ERP科目编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="科目名称" prop="subjectName">
              <el-input v-model="form.subjectName" placeholder="请输入ERP科目名称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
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
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { financeSubjectApi } from '@/api/finance/financeSubject'
import { getActiveFeeItems } from '@/api/system/feeItem'
import { getMerchantList } from '@/api/merchant/info'
import { getOrgsByLevel } from '@/api/organization'
import { getAvailableSignCompanies } from '@/api/system/signCompany'
import { deptApi } from '@/api/system/dept'

// ---- Tab state ----
var activeTab = ref('FEE_ITEM')

// ---- Data per tab ----
var feeItemLoading = ref(false)
var feeItemList = ref([])
var feeItemFilter = reactive({ erpType: '', keyword: '' })

var supplierChannelLoading = ref(false)
var supplierChannelList = ref([])
var supplierChannelFilter = reactive({ erpType: '', keyword: '' })

var deptLoading = ref(false)
var deptList = ref([])
var deptFilter = reactive({ erpType: '', keyword: '' })

// ---- Dialog ----
var dialogVisible = ref(false)
var isEdit = ref(false)
var submitLoading = ref(false)
var formRef = ref(null)

var form = reactive({
  id: null,
  mappingType: 'FEE_ITEM',
  erpType: 'NC',
  feeItemId: null,
  feeItemName: '',
  feeItemCode: '',
  supplierId: null,
  supplierCode: '',
  supplierName: '',
  channelId: null,
  channelCode: '',
  channelName: '',
  signCompanyId: null,
  signCompanyName: '',
  deptId: null,
  deptCode: '',
  deptName: '',
  subjectCode: '',
  subjectName: '',
  remark: ''
})

var formRules = {
  erpType: [{ required: true, message: '请选择ERP类型', trigger: 'change' }],
  mappingType: [{ required: true, message: '请选择对照类型', trigger: 'change' }],
  subjectCode: [{ required: true, message: '请输入科目编码', trigger: 'blur' }],
  subjectName: [{ required: true, message: '请输入科目名称', trigger: 'blur' }]
}

// ---- Dropdown options ----
var feeItemOptions = ref([])
var merchantOptions = ref([])
var orgStoreOptions = ref([])
var signCompanyOptions = ref([])
var deptOptions = ref([])

// ---- Computed ----
var dialogTitle = computed(function () {
  var type = form.mappingType
  var typeName = type === 'FEE_ITEM' ? '费用项' : type === 'SUPPLIER_CHANNEL' ? '往来单位按门店' : '部门'
  return (isEdit.value ? '编辑' : '新增') + typeName + '科目对照'
})

// ---- Lifecycle ----
onMounted(function () {
  loadDropdownOptions()
  loadData('FEE_ITEM')
})

// ---- Methods ----
function loadDropdownOptions() {
  getActiveFeeItems().then(function (res) {
    feeItemOptions.value = res.data || []
  }).catch(function (e) { console.error('Failed to load fee items:', e) })

  getMerchantList({ pageSize: 9999 }).then(function (res) {
    merchantOptions.value = res.data?.records || res.data || []
  }).catch(function (e) { console.error('Failed to load merchants:', e) })

  // 组织门店（level 2）
  getOrgsByLevel(2).then(function (res) {
    orgStoreOptions.value = res.data || []
  }).catch(function (e) { console.error('Failed to load org stores:', e) })

  getAvailableSignCompanies().then(function (res) {
    signCompanyOptions.value = res.data || []
  }).catch(function (e) { console.error('Failed to load sign companies:', e) })

  // 部门列表
  deptApi.getDeptList({ pageSize: 9999 }).then(function (res) {
    deptOptions.value = res.data?.records || res.data || []
  }).catch(function (e) { console.error('Failed to load departments:', e) })
}

function loadData(mappingType) {
  var filter, list, loading
  if (mappingType === 'FEE_ITEM') {
    filter = feeItemFilter; list = feeItemList; loading = feeItemLoading
  } else if (mappingType === 'SUPPLIER_CHANNEL') {
    filter = supplierChannelFilter; list = supplierChannelList; loading = supplierChannelLoading
  } else {
    filter = deptFilter; list = deptList; loading = deptLoading
  }
  loading.value = true
  financeSubjectApi.list({
    mappingType: mappingType,
    erpType: filter.erpType || undefined,
    keyword: filter.keyword || undefined
  }).then(function (res) {
    var data = res.data || {}
    list.value = data.records || data || []
  }).catch(function (e) {
    console.error('Failed to load subjects:', e)
    ElMessage.error('获取科目列表失败')
  }).finally(function () {
    loading.value = false
  })
}

function handleTabChange(tab) {
  loadData(tab)
}

function handleFeeItemChange(val) {
  var item = feeItemOptions.value.find(function (f) { return f.id === val })
  if (item) {
    form.feeItemName = item.itemName || ''
    form.feeItemCode = item.itemCode || ''
  }
}

function handleSupplierChange(val) {
  var item = merchantOptions.value.find(function (m) { return m.id === val })
  if (item) {
    form.supplierCode = item.merchantCode || ''
    form.supplierName = item.merchantName || ''
  }
}

function handleChannelChange(val) {
  var item = orgStoreOptions.value.find(function (s) { return s.id === val })
  if (item) {
    form.channelCode = item.orgCode || ''
    form.channelName = item.orgName || ''
  }
}

function handleSignCompanyChange(val) {
  var item = signCompanyOptions.value.find(function (s) { return s.id === val })
  if (item) {
    form.signCompanyName = item.companyName || ''
  }
}

function handleDeptChange(val) {
  var item = deptOptions.value.find(function (d) { return d.id === val })
  if (item) {
    form.deptCode = item.deptCode || ''
    form.deptName = item.deptName || ''
  }
}

function resetForm() {
  form.id = null
  form.mappingType = 'FEE_ITEM'
  form.erpType = 'NC'
  form.feeItemId = null
  form.feeItemName = ''
  form.feeItemCode = ''
  form.supplierId = null
  form.supplierCode = ''
  form.supplierName = ''
  form.channelId = null
  form.channelCode = ''
  form.channelName = ''
  form.signCompanyId = null
  form.signCompanyName = ''
  form.deptId = null
  form.deptCode = ''
  form.deptName = ''
  form.subjectCode = ''
  form.subjectName = ''
  form.remark = ''
}

function handleAdd(mappingType) {
  isEdit.value = false
  resetForm()
  form.mappingType = mappingType
  dialogVisible.value = true
}

function handleEdit(row) {
  isEdit.value = true
  form.id = row.id
  form.mappingType = row.mappingType || 'FEE_ITEM'
  form.erpType = row.erpType || 'NC'
  form.feeItemId = row.feeItemId
  form.feeItemName = row.feeItemName || ''
  form.feeItemCode = row.feeItemCode || ''
  form.supplierId = row.supplierId
  form.supplierCode = row.supplierCode || ''
  form.supplierName = row.supplierName || ''
  form.channelId = row.channelId
  form.channelCode = row.channelCode || ''
  form.channelName = row.channelName || ''
  form.signCompanyId = row.signCompanyId
  form.signCompanyName = row.signCompanyName || ''
  form.deptId = row.deptId
  form.deptCode = row.deptCode || ''
  form.deptName = row.deptName || ''
  form.subjectCode = row.subjectCode || ''
  form.subjectName = row.subjectName || ''
  form.remark = row.remark || ''
  dialogVisible.value = true
}

function handleSubmit() {
  formRef.value.validate().then(function () {
    submitLoading.value = true
    var payload = {
      mappingType: form.mappingType,
      erpType: form.erpType,
      subjectCode: form.subjectCode,
      subjectName: form.subjectName,
      remark: form.remark || null
    }
    if (form.mappingType === 'FEE_ITEM') {
      payload.feeItemId = form.feeItemId
      payload.feeItemName = form.feeItemName
      payload.feeItemCode = form.feeItemCode
    } else if (form.mappingType === 'SUPPLIER_CHANNEL') {
      payload.supplierId = form.supplierId
      payload.supplierCode = form.supplierCode
      payload.supplierName = form.supplierName
      payload.channelId = form.channelId
      payload.channelCode = form.channelCode
      payload.channelName = form.channelName
      payload.signCompanyId = form.signCompanyId
      payload.signCompanyName = form.signCompanyName
    } else if (form.mappingType === 'DEPARTMENT') {
      payload.deptId = form.deptId
      payload.deptCode = form.deptCode
      payload.deptName = form.deptName
    }
    var promise
    if (isEdit.value) {
      payload.id = form.id
      promise = financeSubjectApi.update(payload)
    } else {
      promise = financeSubjectApi.create(payload)
    }
    promise.then(function () {
      ElMessage.success(isEdit.value ? '修改成功' : '创建成功')
      dialogVisible.value = false
      loadData(form.mappingType)
    }).catch(function (e) {
      console.error('Failed to submit:', e)
    }).finally(function () {
      submitLoading.value = false
    })
  }).catch(function () {
    // validation failed
  })
}

function handleDelete(row) {
  ElMessageBox.confirm('确定要删除该科目对照吗？', '删除确认', { type: 'warning' }).then(function () {
    return financeSubjectApi.delete(row.id)
  }).then(function () {
    ElMessage.success('删除成功')
    loadData(row.mappingType || activeTab.value)
  }).catch(function () {
    // cancelled or error
  })
}

// ---- Helpers ----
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
.finance-subject-page {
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
.data-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
}
.tab-toolbar {
  margin-bottom: 12px;
}
.filter-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
</style>
