<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入洽谈内容/地点"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="洽谈方式" prop="negotiationType">
        <el-select v-model="queryParams.negotiationType" placeholder="全部" clearable style="width: 120px">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="洽谈结果" prop="result">
        <el-select v-model="queryParams.result" placeholder="全部" clearable style="width: 120px">
          <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="handleQuery">搜索</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain :icon="Plus" @click="handleAdd" v-hasPermi="['merchant:negotiation:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain :icon="Delete" :disabled="multiple" @click="handleBatchDelete" v-hasPermi="['merchant:negotiation:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button :icon="showSearch ? 'View' : 'Hide'" @click="showSearch = !showSearch">{{ showSearch ? '隐藏搜索' : '显示搜索' }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="negotiationList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="商户" align="center" prop="merchantName" min-width="120" show-overflow-tooltip />
      <el-table-column label="洽谈方式" align="center" prop="negotiationType" width="100">
        <template #default="scope">
          <el-tag size="small">{{ getTypeLabel(scope.row.negotiationType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="洽谈日期" align="center" width="170">
        <template #default="scope">
          {{ formatDateTime(scope.row.negotiationDate) }}
        </template>
      </el-table-column>
      <el-table-column label="洽谈内容" align="left" prop="negotiationContent" min-width="200" show-overflow-tooltip />
      <el-table-column label="洽谈结果" align="center" width="100">
        <template #default="scope">
          <el-tag :type="getResultTagType(scope.row.result)" size="small">{{ getResultLabel(scope.row.result) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="概率" align="center" width="80">
        <template #default="scope">
          {{ scope.row.probability != null ? scope.row.probability + '%' : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="负责人" align="center" prop="negotiator" width="100" />
      <el-table-column label="状态" align="center" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="200" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleView(scope.row)" v-hasPermi="['merchant:negotiation:query']">详情</el-button>
          <el-button link type="primary" @click="handleUpdate(scope.row)" v-hasPermi="['merchant:negotiation:edit']">修改</el-button>
          <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, scope.row)">
            <el-button link type="info">
              <el-icon><MoreFilled /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="delete" v-hasPermi="['merchant:negotiation:remove']">删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 添加或修改洽谈对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogOpen" width="700px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="商户ID" prop="merchantId">
              <el-input v-model="form.merchantId" placeholder="请输入商户ID" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="洽谈方式" prop="negotiationType">
              <el-select v-model="form.negotiationType" placeholder="请选择" style="width: 100%">
                <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="洽谈日期" prop="negotiationDate">
              <el-date-picker v-model="form.negotiationDate" type="datetime" placeholder="选择日期时间" style="width: 100%" value-format="YYYY-MM-DDTHH:mm:ss" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="洽谈地点" prop="location">
              <el-input v-model="form.location" placeholder="请输入洽谈地点" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="负责人" prop="negotiator">
              <el-input v-model="form.negotiator" placeholder="请输入洽谈负责人" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="参与人员" prop="participants">
              <el-input v-model="form.participants" placeholder="请输入参与人员" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="洽谈内容" prop="negotiationContent">
              <el-input v-model="form.negotiationContent" type="textarea" :rows="3" placeholder="请输入洽谈内容" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="商户需求" prop="merchantRequirements">
              <el-input v-model="form.merchantRequirements" type="textarea" :rows="2" placeholder="请输入商户需求" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="我方提议" prop="proposedSolution">
              <el-input v-model="form.proposedSolution" type="textarea" :rows="2" placeholder="请输入我方提议" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="下一步计划" prop="nextSteps">
              <el-input v-model="form.nextSteps" type="textarea" :rows="2" placeholder="请输入下一步计划" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="8">
            <el-form-item label="洽谈结果" prop="result">
              <el-select v-model="form.result" placeholder="请选择" style="width: 100%">
                <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="成功概率" prop="probability">
              <el-input-number v-model="form.probability" :min="0" :max="100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="跟进日期" prop="followUpDate">
              <el-date-picker v-model="form.followUpDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="dialogOpen = false">取 消</el-button>
      </template>
    </el-dialog>

    <!-- 洽谈详情对话框 -->
    <el-dialog title="洽谈详情" v-model="detailOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="商户">{{ detailData.merchantName || detailData.merchantId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="洽谈方式">{{ getTypeLabel(detailData.negotiationType) }}</el-descriptions-item>
        <el-descriptions-item label="洽谈日期">{{ formatDateTime(detailData.negotiationDate) }}</el-descriptions-item>
        <el-descriptions-item label="洽谈地点">{{ detailData.location || '-' }}</el-descriptions-item>
        <el-descriptions-item label="负责人">{{ detailData.negotiator || '-' }}</el-descriptions-item>
        <el-descriptions-item label="参与人员">{{ detailData.participants || '-' }}</el-descriptions-item>
        <el-descriptions-item label="洽谈内容" :span="2">
          <div class="text-content">{{ detailData.negotiationContent || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="商户需求" :span="2">
          <div class="text-content">{{ detailData.merchantRequirements || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="我方提议" :span="2">
          <div class="text-content">{{ detailData.proposedSolution || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="下一步计划" :span="2">
          <div class="text-content">{{ detailData.nextSteps || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="洽谈结果">
          <el-tag :type="getResultTagType(detailData.result)" size="small">{{ getResultLabel(detailData.result) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="成功概率">{{ detailData.probability != null ? detailData.probability + '%' : '-' }}</el-descriptions-item>
        <el-descriptions-item label="跟进日期">{{ detailData.followUpDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detailData.status === 1 ? 'success' : 'danger'" size="small">{{ detailData.status === 1 ? '启用' : '禁用' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDateTime(detailData.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ detailData.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantNegotiation">
import { ref, reactive, toRefs } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Delete, Edit, View, MoreFilled } from '@element-plus/icons-vue'
import {
  getNegotiationPage, getNegotiationById,
  createNegotiation, updateNegotiation,
  deleteNegotiation, updateNegotiationStatus
} from '@/api/merchant/negotiation'

const formRef = ref(null)
const queryFormRef = ref(null)

const negotiationList = ref([])
const dialogOpen = ref(false)
const detailOpen = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const dialogTitle = ref('')
const detailData = ref({})

// 洽谈方式选项
const typeOptions = [
  { label: '现场拜访', value: 'VISIT' },
  { label: '电话沟通', value: 'PHONE' },
  { label: '线上沟通', value: 'ONLINE' }
]

// 洽谈结果选项
const resultOptions = [
  { label: '继续跟进', value: 'CONTINUE' },
  { label: '洽谈中', value: 'NEGOTIATE' },
  { label: '达成签约', value: 'SIGN' },
  { label: '终止', value: 'TERMINATE' }
]

const getTypeLabel = (val) => {
  const item = typeOptions.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getResultLabel = (val) => {
  const item = resultOptions.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getResultTagType = (val) => {
  const map = { CONTINUE: 'warning', NEGOTIATE: '', SIGN: 'success', TERMINATE: 'danger' }
  return map[val] || 'info'
}

const initFormData = () => ({
  id: null,
  merchantId: null,
  assetId: null,
  negotiationType: 'VISIT',
  negotiationDate: null,
  location: null,
  participants: null,
  negotiationContent: null,
  merchantRequirements: null,
  proposedSolution: null,
  nextSteps: null,
  result: 'CONTINUE',
  probability: 0,
  negotiator: null,
  followUpDate: null,
  sortOrder: 0,
  status: 1,
  remark: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    negotiationType: null,
    result: null
  },
  rules: {
    merchantId: [{ required: true, message: '商户ID不能为空', trigger: 'blur' }],
    negotiationType: [{ required: true, message: '请选择洽谈方式', trigger: 'change' }]
  }
})

const { queryParams, form, rules } = toRefs(data)

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const mi = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${mi}`
}

function getList() {
  loading.value = true
  getNegotiationPage(queryParams.value).then(response => {
    negotiationList.value = response.data?.records || []
    total.value = response.data?.total || 0
  }).catch(() => {}).finally(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value = { page: 1, size: 10, keyword: null, negotiationType: null, result: null }
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function handleAdd() {
  form.value = initFormData()
  dialogOpen.value = true
  dialogTitle.value = '新增洽谈记录'
}

function handleView(row) {
  getNegotiationById(row.id).then(response => {
    detailData.value = response.data || {}
    detailOpen.value = true
  })
}

function handleUpdate(row) {
  getNegotiationById(row.id).then(response => {
    form.value = response.data || {}
    dialogOpen.value = true
    dialogTitle.value = '修改洽谈记录'
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    const action = form.value.id != null ? updateNegotiation(form.value) : createNegotiation(form.value)
    action.then(() => {
      ElMessage.success(form.value.id != null ? '修改成功' : '新增成功')
      dialogOpen.value = false
      getList()
    })
  })
}

function handleCommand(command, row) {
  if (command === 'delete') {
    handleDelete(row)
  }
}

function handleDelete(row) {
  ElMessageBox.confirm('是否确认删除该洽谈记录？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return deleteNegotiation(row.id)
  }).then(() => {
    getList()
    ElMessage.success('删除成功')
  }).catch((err) => {
    if (err !== 'cancel' && err !== 'close') {
      console.error('删除失败:', err)
    }
  })
}

function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning('请选择要删除的数据')
    return
  }
  ElMessageBox.confirm('是否确认删除选中的洽谈记录？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return Promise.all(ids.value.map(id => deleteNegotiation(id)))
  }).then(() => {
    getList()
    ElMessage.success('删除成功')
  }).catch((err) => {
    if (err !== 'cancel' && err !== 'close') {
      console.error('批量删除失败:', err)
    }
  })
}

// 初始化
getList()
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
.text-content {
  white-space: pre-wrap;
  line-height: 1.6;
}
</style>
