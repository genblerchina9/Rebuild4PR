<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.policy.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.common.pleaseInput') + t('merchant.plan.planName')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.plan.planType')" prop="planType">
        <el-select v-model="queryParams.planType" :placeholder="t('common.all')" clearable style="width: 130px">
          <el-option v-for="item in planTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.plan.approvalStatus')" prop="approvalStatus">
        <el-select v-model="queryParams.approvalStatus" :placeholder="t('common.all')" clearable style="width: 130px">
          <el-option v-for="item in approvalStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery"><Search class="el-icon--left" />{{ t('common.search') }}</el-button>
        <el-button @click="resetQuery"><RefreshCw class="el-icon--left" />{{ t('common.reset') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain @click="handleAdd" v-hasPermi="['merchant:plan:add']">
          <Plus class="el-icon--left" />{{ t('common.add') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">{{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="planList" border stripe>
      <el-table-column :label="t('merchant.plan.planName')" prop="planName" min-width="160" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.plan.planType')" prop="planType" width="100" align="center" sortable>
        <template #default="scope">
          <el-tag :type="getPlanTypeTag(scope.row.planType)" size="small">
            {{ getPlanTypeLabel(scope.row.planType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.plan.targetPeriod')" width="200" align="center">
        <template #default="scope">
          {{ scope.row.targetStartDate || '-' }} ~ {{ scope.row.targetEndDate || '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.plan.targetRentRate')" prop="targetRentRate" width="110" align="center" sortable>
        <template #default="scope">
          {{ scope.row.targetRentRate != null ? scope.row.targetRentRate + '%' : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.plan.targetIncome')" prop="targetTotalIncome" width="120" align="center" sortable>
        <template #default="scope">
          {{ scope.row.targetTotalIncome != null ? '¥' + Number(scope.row.targetTotalIncome).toLocaleString() : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.plan.responsible')" prop="responsiblePerson" width="100" align="center" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.plan.approvalStatus')" prop="approvalStatus" width="100" align="center" sortable>
        <template #default="scope">
          <el-tag :type="getApprovalTag(scope.row.approvalStatus)" size="small">
            {{ getApprovalLabel(scope.row.approvalStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" prop="createTime" width="170" align="center" sortable>
        <template #default="scope">{{ formatDateTime(scope.row.createTime) }}</template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="120" align="center" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['merchant:plan:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" :disabled="scope.row.approvalStatus === 'PENDING'" v-if="hasAnyPermission(['merchant:plan:edit'])">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" :disabled="scope.row.approvalStatus === 'PENDING'" v-if="hasAnyPermission(['merchant:plan:remove'])">
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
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

    <!-- 新增/编辑对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="800px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.planName')" prop="planName">
              <el-input v-model="form.planName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.plan.planName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.planType')" prop="planType">
              <el-select v-model="form.planType" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                <el-option v-for="item in planTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.startDate')" prop="targetStartDate">
              <el-date-picker v-model="form.targetStartDate" type="date" value-format="YYYY-MM-DD" :placeholder="t('common.startDate')" style="width: 100%" :teleported="false" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.endDate')" prop="targetEndDate">
              <el-date-picker v-model="form.targetEndDate" type="date" value-format="YYYY-MM-DD" :placeholder="t('common.endDate')" style="width: 100%" :teleported="false" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.targetRentRate')" prop="targetRentRate">
              <el-input-number v-model="form.targetRentRate" :min="0" :max="100" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.targetTotalIncome')" prop="targetTotalIncome">
              <el-input-number v-model="form.targetTotalIncome" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.responsible')" prop="responsiblePerson">
              <el-input v-model="form.responsiblePerson" :placeholder="t('merchant.common.pleaseInput') + t('merchant.plan.responsible')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.plan.participants')" prop="participants">
              <el-input v-model="form.participants" :placeholder="t('merchant.common.pleaseInput') + t('merchant.plan.participants')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.plan.businessTypeTargets')" prop="businessTypeTargets">
              <el-input v-model="form.businessTypeTargets" type="textarea" :rows="3" :placeholder="t('merchant.plan.businessTypeTargetsPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.plan.keyTasks')" prop="keyTasks">
              <el-input v-model="form.keyTasks" type="textarea" :rows="3" :placeholder="t('merchant.common.pleaseInput') + t('merchant.plan.keyTasks')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.plan.planDescription')" prop="planDescription">
              <el-input v-model="form.planDescription" type="textarea" :rows="3" :placeholder="t('merchant.common.pleaseInput') + t('merchant.plan.planDescription')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('common.remark')" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('common.remark')" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
        <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
      </template>
    </el-dialog>

    <!-- 详情对话框 -->
    <el-dialog :title="t('merchant.plan.planDetail')" v-model="detailVisible" width="800px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('merchant.plan.planName')">{{ detailData.planName }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.planType')">
          <el-tag :type="getPlanTypeTag(detailData.planType)" size="small">{{ getPlanTypeLabel(detailData.planType) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.targetPeriod')">{{ detailData.targetStartDate || '-' }} ~ {{ detailData.targetEndDate || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.targetRentRate')">{{ detailData.targetRentRate != null ? detailData.targetRentRate + '%' : '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.targetTotalIncome')">{{ detailData.targetTotalIncome != null ? '¥' + Number(detailData.targetTotalIncome).toLocaleString() : '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.responsible')">{{ detailData.responsiblePerson || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.participants')">{{ detailData.participants || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.approvalStatus')">
          <el-tag :type="getApprovalTag(detailData.approvalStatus)" size="small">{{ getApprovalLabel(detailData.approvalStatus) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.approver')">{{ detailData.approver || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.approvalDate')">{{ formatDateTime(detailData.approvalDate) || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.approvalComments')" :span="2">{{ detailData.approvalComments || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.businessTypeTargets')" :span="2">{{ detailData.businessTypeTargets || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.keyTasks')" :span="2">{{ detailData.keyTasks || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.plan.planDescription')" :span="2">{{ detailData.planDescription || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detailData.createTime) }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.remark')" :span="2">{{ detailData.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantPlan">
import { ref, reactive, computed, toRefs, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getPlanPage, getPlanById, createPlan, updatePlan, deletePlan } from "@/api/merchant/plan"
import { hasAnyPermission } from '@/utils/auth'

const { t } = useI18n()
const formRef = ref(null)
const queryFormRef = ref(null)
const planList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const dialogVisible = ref(false)
const dialogTitle = ref('')
const detailVisible = ref(false)
const detailData = ref({})

const planTypeOptions = computed(() => [
  { label: t('merchant.plan.typeAnnual'), value: 'ANNUAL', type: 'danger' },
  { label: t('merchant.plan.typeQuarter'), value: 'QUARTERLY', type: 'warning' },
  { label: t('merchant.plan.typeMonthly'), value: 'MONTHLY', type: '' }
])

const approvalStatusOptions = computed(() => [
  { label: t('merchant.plan.statusDraft'), value: 'DRAFT', type: 'info' },
  { label: t('merchant.plan.statusPending'), value: 'PENDING', type: 'warning' },
  { label: t('merchant.plan.statusApproved'), value: 'APPROVED', type: 'success' },
  { label: t('merchant.plan.statusRejected'), value: 'REJECTED', type: 'danger' }
])

const initFormData = () => ({
  id: null,
  planName: null,
  planType: 'ANNUAL',
  targetStartDate: null,
  targetEndDate: null,
  targetRentRate: null,
  targetTotalIncome: null,
  businessTypeTargets: null,
  keyTasks: null,
  planDescription: null,
  responsiblePerson: null,
  participants: null,
  remark: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    planType: null,
    approvalStatus: null
  },
  rules: {
    planName: [{ required: true, message: () => t('merchant.plan.planNameRequired'), trigger: 'blur' }],
    planType: [{ required: true, message: () => t('merchant.plan.planTypeRequired'), trigger: 'change' }],
    targetStartDate: [{ required: true, message: () => t('merchant.plan.startDateRequired'), trigger: 'change' }],
    targetEndDate: [{ required: true, message: () => t('merchant.plan.endDateRequired'), trigger: 'change' }]
  }
})

const { queryParams, form, rules } = toRefs(data)

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const mi = String(date.getMinutes()).padStart(2, '0')
  const s = String(date.getSeconds()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${mi}:${s}`
}

function getPlanTypeLabel(val) {
  const opt = planTypeOptions.value.find(i => i.value === val)
  return opt ? opt.label : val || '-'
}
function getPlanTypeTag(val) {
  const opt = planTypeOptions.value.find(i => i.value === val)
  return opt ? opt.type : 'info'
}
function getApprovalLabel(val) {
  const opt = approvalStatusOptions.value.find(i => i.value === val)
  return opt ? opt.label : val || t('merchant.plan.statusDraft')
}
function getApprovalTag(val) {
  const opt = approvalStatusOptions.value.find(i => i.value === val)
  return opt ? opt.type : 'info'
}

function getList() {
  loading.value = true
  getPlanPage(queryParams.value).then(res => {
    planList.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
    loading.value = false
  }).catch(() => { loading.value = false })
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.planType = null
  queryParams.value.approvalStatus = null
  queryParams.value.page = 1
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
}

function handleAdd() {
  form.value = initFormData()
  dialogTitle.value = t('merchant.plan.addPlan')
  dialogVisible.value = true
}

function handleUpdate(row) {
  form.value = initFormData()
  getPlanById(row.id).then(res => {
    form.value = res.data
    dialogTitle.value = t('merchant.plan.editPlan')
    dialogVisible.value = true
  })
}

function handleView(row) {
  getPlanById(row.id).then(res => {
    detailData.value = res.data || {}
    detailVisible.value = true
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updatePlan(form.value).then(() => {
          ElMessage.success(t('merchant.common.editSuccess'))
          dialogVisible.value = false
          getList()
        })
      } else {
        createPlan(form.value).then(() => {
          ElMessage.success(t('merchant.common.addSuccess'))
          dialogVisible.value = false
          getList()
        })
      }
    }
  })
}

function handleCommand(cmd, row) {
  if (cmd === 'edit') {
    handleUpdate(row)
  } else if (cmd === 'delete') {
    ElMessageBox.confirm(t('merchant.plan.deleteConfirm'), t('merchant.common.warning'), {
      confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning'
    }).then(() => deletePlan(row.id)).then(() => {
      getList()
      ElMessage.success(t('common.deleteSuccess'))
    }).catch(() => {})
  }
}

onMounted(() => { getList() })
</script>

<style scoped>
.app-container { padding: 20px; }
.mb8 { margin-bottom: 8px; }
.pagination-container { margin-top: 20px; display: flex; justify-content: flex-end; }
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
</style>
