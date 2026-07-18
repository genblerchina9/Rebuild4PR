<template>
  <div class="page-container">
    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="发票号码">
          <el-input v-model="queryParams.invoiceNo" placeholder="请输入发票号码" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="发票代码">
          <el-input v-model="queryParams.invoiceCode" placeholder="请输入发票代码" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="queryParams.partnerId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
            <el-option v-for="item in partnerList" :key="item.id" :label="item.merchantName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已认证" value="VERIFIED" />
            <el-option label="已入账" value="ACCOUNTED" />
          </el-select>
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

    <!-- 工具栏 -->
    <div class="toolbar-section">
      <el-button type="primary" @click="handleAdd">
        <Plus :size="14" />
        登记发票
      </el-button>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="tableData" size="small" stripe border show-overflow-tooltip>
      <el-table-column prop="invoiceNo" label="发票号码" min-width="140" />
      <el-table-column prop="invoiceCode" label="发票代码" min-width="120" />
      <el-table-column prop="partnerName" label="供应商" min-width="120" />
      <el-table-column prop="invoiceAmount" label="发票金额" width="120" align="right">
        <template #default="{ row }">
          <span class="money">{{ (Number(row.invoiceAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="taxAmount" label="税额" width="110" align="right">
        <template #default="{ row }">
          <span class="money">{{ (Number(row.taxAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="invoiceDate" label="开票日期" width="120" />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="invoiceStatusType(row.status)" size="small">
            {{ invoiceStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right" align="center">
        <template #default="{ row }">
          <el-button type="primary" size="small" link @click="handleDetail(row)">
            <Eye :size="14" />
            详情
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @current-change="loadData"
        @size-change="loadData"
      />
    </div>

    <!-- 新增/详情弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="发票号码" prop="invoiceNo">
              <el-input v-model="form.invoiceNo" placeholder="请输入发票号码" :disabled="isDetail" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发票代码" prop="invoiceCode">
              <el-input v-model="form.invoiceCode" placeholder="请输入发票代码" :disabled="isDetail" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="供应商" prop="partnerId">
              <el-select v-model="form.partnerId" placeholder="请选择供应商" style="width: 100%" filterable :disabled="isDetail" :teleported="false">
                <el-option v-for="item in partnerList" :key="item.id" :label="item.merchantName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开票日期" prop="invoiceDate">
              <el-date-picker v-model="form.invoiceDate" type="date" placeholder="请选择" value-format="YYYY-MM-DD" style="width: 100%" :disabled="isDetail" :teleported="false" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="发票金额" prop="invoiceAmount">
              <el-input-number v-model="form.invoiceAmount" :min="0" :precision="2" :controls="false" style="width: 100%" :disabled="isDetail" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="税额" prop="taxAmount">
              <el-input-number v-model="form.taxAmount" :min="0" :precision="2" :controls="false" style="width: 100%" :disabled="isDetail" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" show-word-limit :disabled="isDetail" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-if="!isDetail" type="primary" :loading="submitting" @click="handleSubmit">确认登记</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const partnerList = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  invoiceNo: '',
  invoiceCode: '',
  partnerId: null,
  status: ''
})

// 弹窗
const dialogVisible = ref(false)
const dialogTitle = ref('登记发票')
const isDetail = ref(false)
const submitting = ref(false)
const formRef = ref(null)

const form = reactive({
  invoiceNo: '',
  invoiceCode: '',
  partnerId: null,
  invoiceDate: '',
  invoiceAmount: null,
  taxAmount: null,
  remark: ''
})

const formRules = {
  invoiceNo: [{ required: true, message: '请输入发票号码', trigger: 'blur' }],
  invoiceCode: [{ required: true, message: '请输入发票代码', trigger: 'blur' }],
  partnerId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  invoiceDate: [{ required: true, message: '请选择开票日期', trigger: 'change' }],
  invoiceAmount: [{ required: true, message: '请输入发票金额', trigger: 'blur' }]
}

function invoiceStatusType(status) {
  const map = { DRAFT: 'info', VERIFIED: 'success', ACCOUNTED: 'primary' }
  return map[status] || 'info'
}

function invoiceStatusLabel(status) {
  const map = { DRAFT: '草稿', VERIFIED: '已认证', ACCOUNTED: '已入账' }
  return map[status] || status
}

// 加载列表
async function loadData() {
  loading.value = true
  try {
    const res = await api.getInvoicePage(queryParams)
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (e) {
    console.error('获取进项发票列表失败:', e)
  } finally {
    loading.value = false
  }
}

// 加载供应商下拉
async function loadPartners() {
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 200 }).catch(() => ({ data: { records: [] } }))
    partnerList.value = res.data?.records || []
  } catch (e) {
    console.error('加载供应商列表失败:', e)
  }
}

function handleQuery() {
  queryParams.pageNum = 1
  loadData()
}

function resetQuery() {
  queryParams.pageNum = 1
  queryParams.pageSize = 20
  queryParams.invoiceNo = ''
  queryParams.invoiceCode = ''
  queryParams.partnerId = null
  queryParams.status = ''
  loadData()
}

function handleAdd() {
  dialogTitle.value = '登记发票'
  isDetail.value = false
  form.invoiceNo = ''
  form.invoiceCode = ''
  form.partnerId = null
  form.invoiceDate = ''
  form.invoiceAmount = null
  form.taxAmount = null
  form.remark = ''
  dialogVisible.value = true
}

async function handleDetail(row) {
  dialogTitle.value = '发票详情'
  isDetail.value = true
  try {
    const res = await api.getInvoiceDetail(row.id)
    const detail = res.data || {}
    form.invoiceNo = detail.invoiceNo
    form.invoiceCode = detail.invoiceCode
    form.partnerId = detail.partnerId
    form.invoiceDate = detail.invoiceDate
    form.invoiceAmount = detail.invoiceAmount
    form.taxAmount = detail.taxAmount
    form.remark = detail.remark
    dialogVisible.value = true
  } catch (e) {
    console.error('获取发票详情失败:', e)
  }
}

async function handleSubmit() {
  try {
    await formRef.value.validate()
    submitting.value = true
    await api.createInvoice({ ...form })
    ElMessage.success('登记成功')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    if (e !== false) {
      console.error('登记发票失败:', e)
    }
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadData()
  loadPartners()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 20px;
}

.filter-section {
  padding: 16px;
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: 8px;
  margin-bottom: 16px;
}

.toolbar-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.money {
  font-family: var(--font-family-number);
}
</style>
