<template>
  <div class="page-container">
    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="付款单号">
          <el-input v-model="queryParams.keyword" placeholder="付款单号/供应商" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 130px" :teleported="false">
            <el-option label="待审批" value="PENDING" />
            <el-option label="已确认" value="CONFIRMED" />
            <el-option label="已驳回" value="REJECTED" />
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
        新增付款申请
      </el-button>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="tableData" size="small" stripe border show-overflow-tooltip>
      <el-table-column prop="paymentNo" label="付款单号" min-width="140" />
      <el-table-column prop="partnerName" label="供应商" min-width="120" />
      <el-table-column prop="amount" label="金额" width="120" align="right">
        <template #default="{ row }">
          <span class="money">{{ (Number(row.amount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="paymentMethod" label="付款方式" width="110" align="center">
        <template #default="{ row }">
          {{ paymentMethodLabel(row.paymentMethod) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="paymentStatusType(row.status)" size="small">
            {{ paymentStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="applyDate" label="申请日期" width="120" />
      <el-table-column prop="applicantName" label="申请人" width="100" />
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

    <!-- 新增付款申请弹窗 -->
    <el-dialog v-model="dialogVisible" title="新增付款申请" width="520px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="供应商" prop="partnerId">
          <el-select v-model="form.partnerId" placeholder="请选择供应商" style="width: 100%" filterable :teleported="false">
            <el-option v-for="item in partnerList" :key="item.id" :label="item.merchantName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额" prop="amount">
          <el-input-number v-model="form.amount" :min="0" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="付款方式" prop="paymentMethod">
          <el-select v-model="form.paymentMethod" placeholder="请选择付款方式" style="width: 100%" :teleported="false">
            <el-option label="银行转账" value="BANK_TRANSFER" />
            <el-option label="现金" value="CASH" />
            <el-option label="支票" value="CHECK" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">提交申请</el-button>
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
  keyword: '',
  status: ''
})

// 弹窗
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)

const form = reactive({
  partnerId: null,
  amount: null,
  paymentMethod: '',
  remark: ''
})

const formRules = {
  partnerId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
  paymentMethod: [{ required: true, message: '请选择付款方式', trigger: 'change' }]
}

function paymentMethodLabel(method) {
  const map = { BANK_TRANSFER: '银行转账', CASH: '现金', CHECK: '支票' }
  return map[method] || method
}

function paymentStatusType(status) {
  const map = { PENDING: 'warning', CONFIRMED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

function paymentStatusLabel(status) {
  const map = { PENDING: '待审批', CONFIRMED: '已确认', REJECTED: '已驳回' }
  return map[status] || status
}

// 加载列表
async function loadData() {
  loading.value = true
  try {
    const res = await api.getPaymentPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (e) {
    console.error('获取付款单列表失败:', e)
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
  queryParams.keyword = ''
  queryParams.status = ''
  loadData()
}

function handleAdd() {
  form.partnerId = null
  form.amount = null
  form.paymentMethod = ''
  form.remark = ''
  dialogVisible.value = true
}

async function handleSubmit() {
  try {
    await formRef.value.validate()
    submitting.value = true
    await api.submitPayment({ ...form })
    ElMessage.success('付款申请已提交')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    if (e !== false) {
      console.error('提交付款申请失败:', e)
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
