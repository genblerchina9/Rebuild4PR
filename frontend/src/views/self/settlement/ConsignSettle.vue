<template>
  <div class="page-container">
    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item label="供应商">
          <el-select v-model="queryParams.partnerId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
            <el-option v-for="item in partnerList" :key="item.id" :label="item.merchantName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="结算状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已确认" value="CONFIRMED" />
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
        新增结算
      </el-button>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="tableData" size="small" stripe border show-overflow-tooltip>
      <el-table-column prop="settlementNo" label="结算单号" min-width="140" />
      <el-table-column prop="partnerName" label="供应商" min-width="120" />
      <el-table-column prop="period" label="结算周期" width="120" />
      <el-table-column prop="salesAmount" label="销售额" width="120" align="right">
        <template #default="{ row }">
          <span class="money">{{ (Number(row.salesAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="commissionAmount" label="佣金" width="110" align="right">
        <template #default="{ row }">
          <span class="money">{{ (Number(row.commissionAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="settledAmount" label="结算金额" width="120" align="right">
        <template #default="{ row }">
          <span class="money text-primary">{{ (Number(row.settledAmount) || 0).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'CONFIRMED' ? 'success' : 'info'" size="small">
            {{ row.status === 'CONFIRMED' ? '已确认' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right" align="center">
        <template #default="{ row }">
          <el-button v-if="row.status === 'DRAFT'" type="success" size="small" link @click="handleConfirm(row)">
            <CheckCircle :size="14" />
            确认结算
          </el-button>
          <span v-else class="text-muted">已确认</span>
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

    <!-- 新增结算弹窗 -->
    <el-dialog v-model="dialogVisible" title="新增代销结算" width="500px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="供应商" prop="partnerId">
          <el-select v-model="form.partnerId" placeholder="请选择供应商" style="width: 100%" filterable :teleported="false">
            <el-option v-for="item in partnerList" :key="item.id" :label="item.merchantName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="结算周期" prop="period">
          <el-date-picker v-model="form.period" type="month" placeholder="请选择月份" value-format="YYYY-MM" style="width: 100%" :teleported="false" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确认新增</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const partnerList = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  partnerId: null,
  status: ''
})

// 弹窗
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)

const form = reactive({
  partnerId: null,
  period: '',
  remark: ''
})

const formRules = {
  partnerId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  period: [{ required: true, message: '请选择结算周期', trigger: 'change' }]
}

// 加载列表
async function loadData() {
  loading.value = true
  try {
    const res = await api.getConsignSettlePage(queryParams)
    tableData.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
  } catch (e) {
    console.error('获取代销结算列表失败:', e)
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
  queryParams.partnerId = null
  queryParams.status = ''
  loadData()
}

function handleAdd() {
  form.partnerId = null
  form.period = ''
  form.remark = ''
  dialogVisible.value = true
}

async function handleSubmit() {
  try {
    await formRef.value.validate()
    submitting.value = true
    await api.createConsignSettle({ ...form })
    ElMessage.success('结算单已创建')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    if (e !== false) {
      console.error('创建代销结算失败:', e)
    }
  } finally {
    submitting.value = false
  }
}

async function handleConfirm(row) {
  try {
    await ElMessageBox.confirm(
      `确认结算单 "${row.settlementNo}"？确认后将不可修改。`,
      '确认结算',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    await api.confirmConsignSettle(row.id)
    ElMessage.success('结算已确认')
    loadData()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('确认结算失败:', e)
    }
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

.text-primary { color: var(--primary); }

.text-muted {
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
