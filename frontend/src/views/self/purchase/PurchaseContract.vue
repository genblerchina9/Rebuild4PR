<template>
  <div class="page-container">
    <!-- 搜索区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="合同编号">
          <el-input v-model="queryParams.contractNo" placeholder="请输入合同编号" clearable style="width: 180px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="queryParams.partnerId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
            <el-option v-for="p in partnerOptions" :key="p.id" :label="p.merchantName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="生效" value="EFFECTIVE" />
            <el-option label="过期" value="EXPIRED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Search :size="14" /> 搜索
          </el-button>
          <el-button @click="resetQuery">
            <RefreshCcw :size="14" /> 重置
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar-section">
      <el-button type="primary" @click="handleAdd">
        <Plus :size="14" /> 新增
      </el-button>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="tableData" border stripe size="small" style="width: 100%">
      <el-table-column prop="contractNo" label="合同编号" width="180" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="code-col">{{ row.contractNo }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="partnerName" label="供应商" min-width="140" show-overflow-tooltip />
      <el-table-column prop="startDate" label="开始日期" width="110" align="center" />
      <el-table-column prop="endDate" label="结束日期" width="110" align="center" />
      <el-table-column prop="totalAmount" label="总金额" width="110" align="right">
        <template #default="{ row }">
          <span v-if="row.totalAmount != null">{{ Number(row.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small" effect="plain">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">{{ row.remark || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" size="small" :disabled="row.status !== 'DRAFT'" @click="handleEdit(row)">
            <Edit :size="13" /> 编辑
          </el-button>
          <el-button link type="danger" size="small" :disabled="row.status !== 'DRAFT'" @click="handleDelete(row)">
            <Trash2 :size="13" /> 删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-section">
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="loadData"
        @current-change="loadData"
      />
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-form-item label="供应商" prop="partnerId">
          <el-select v-model="formData.partnerId" placeholder="请选择供应商" filterable style="width: 100%" :teleported="false">
            <el-option v-for="p in partnerOptions" :key="p.id" :label="p.merchantName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="合同编号">
          <el-input v-model="formData.contractNo" placeholder="自动生成" disabled />
        </el-form-item>
        <el-form-item label="开始日期" prop="startDate">
          <el-date-picker v-model="formData.startDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择开始日期" style="width: 100%" :teleported="false" />
        </el-form-item>
        <el-form-item label="结束日期" prop="endDate">
          <el-date-picker v-model="formData.endDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择结束日期" style="width: 100%" :teleported="false" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="formData.remark" type="textarea" :rows="3" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getPurchaseContractPage,
  createPurchaseContract,
  updatePurchaseContract,
  deletePurchaseContract
} from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'

// ---------- 数据 ----------
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  contractNo: '',
  partnerId: null,
  status: null
})

// ---------- 下拉选项 ----------
const partnerOptions = ref([])
const loadPartners = async () => {
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 500 }).catch(() => ({ data: { records: [] } }))
    partnerOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) {
    console.error('加载供应商失败', e)
  }
}

// ---------- 状态映射 ----------
const statusTagType = (status) => {
  const map = { DRAFT: 'info', EFFECTIVE: 'success', EXPIRED: 'danger' }
  return map[status] || 'info'
}
const statusLabel = (status) => {
  const map = { DRAFT: '草稿', EFFECTIVE: '生效', EXPIRED: '过期' }
  return map[status] || status
}

// ---------- 列表 ----------
const loadData = async () => {
  loading.value = true
  try {
    const res = await getPurchaseContractPage(queryParams)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || []
      total.value = Number(res.data.total) || 0
    }
  } catch (e) {
    console.error('加载采购合同失败', e)
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNum = 1
  loadData()
}

const resetQuery = () => {
  queryParams.contractNo = ''
  queryParams.partnerId = null
  queryParams.status = null
  queryParams.pageNum = 1
  loadData()
}

// ---------- 弹窗 ----------
const dialogVisible = ref(false)
const dialogTitle = ref('新增采购合同')
const submitting = ref(false)
const formRef = ref(null)
const editingId = ref(null)

const defaultFormData = () => ({
  partnerId: null,
  contractNo: '',
  startDate: '',
  endDate: '',
  remark: ''
})
const formData = reactive(defaultFormData())

const formRules = {
  partnerId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  endDate: [{ required: true, message: '请选择结束日期', trigger: 'change' }]
}

const handleAdd = () => {
  editingId.value = null
  dialogTitle.value = '新增采购合同'
  Object.assign(formData, defaultFormData())
  dialogVisible.value = true
}

const handleEdit = (row) => {
  editingId.value = row.id
  dialogTitle.value = '编辑采购合同'
  Object.assign(formData, {
    partnerId: row.partnerId,
    contractNo: row.contractNo,
    startDate: row.startDate,
    endDate: row.endDate,
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch { return }
  submitting.value = true
  try {
    const data = { ...formData }
    if (editingId.value) {
      data.id = editingId.value
      await updatePurchaseContract(data)
    } else {
      await createPurchaseContract(data)
    }
    ElMessage.success(editingId.value ? '修改成功' : '新增成功')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    console.error('保存采购合同失败', e)
  } finally {
    submitting.value = false
  }
}

// ---------- 删除 ----------
const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除合同 ${row.contractNo} 吗？`, '提示', { type: 'warning' })
    .then(async () => {
      try {
        await deletePurchaseContract(row.id)
        ElMessage.success('删除成功')
        loadData()
      } catch (e) {
        console.error('删除采购合同失败', e)
      }
    }).catch(() => {})
}

// ---------- 初始化 ----------
onMounted(() => {
  loadData()
  loadPartners()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 16px;
}
.filter-section {
  background: var(--bg-card);
  border-radius: 8px;
  border: 1px solid var(--border-light);
  padding: 16px 20px 4px;
  margin-bottom: 12px;
}
.toolbar-section {
  margin-bottom: 12px;
}
.pagination-section {
  display: flex;
  justify-content: flex-end;
  padding: 14px 0 4px;
}
.code-col {
  font-family: 'SF Mono', 'Menlo', 'Consolas', monospace;
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
