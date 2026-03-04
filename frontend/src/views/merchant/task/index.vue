<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.policy.keyword')" prop="keyword">
        <el-input v-model="queryParams.keyword" :placeholder="t('merchant.common.pleaseInput') + t('merchant.task.taskName')" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item :label="t('merchant.task.taskType')" prop="taskType">
        <el-select v-model="queryParams.taskType" :placeholder="t('common.all')" clearable style="width: 130px">
          <el-option v-for="item in taskTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.task.taskStatus')" prop="taskStatus">
        <el-select v-model="queryParams.taskStatus" :placeholder="t('common.all')" clearable style="width: 130px">
          <el-option v-for="item in taskStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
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
        <el-button type="primary" plain @click="handleAdd" v-hasPermi="['merchant:task:add']">
          <Plus class="el-icon--left" />{{ t('common.add') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">{{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="taskList" border stripe>
      <el-table-column :label="t('merchant.task.taskName')" prop="taskName" min-width="160" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.task.taskType')" prop="taskType" width="100" align="center" sortable>
        <template #default="scope">
          <el-tag :type="getTaskTypeTag(scope.row.taskType)" size="small">
            {{ getTaskTypeLabel(scope.row.taskType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.task.assignedTo')" prop="assignedTo" width="100" align="center" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.task.deadline')" prop="deadline" width="120" align="center" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.task.taskStatus')" prop="taskStatus" width="100" align="center" sortable>
        <template #default="scope">
          <el-tag :type="getTaskStatusTag(scope.row.taskStatus)" size="small">
            {{ getTaskStatusLabel(scope.row.taskStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.task.progress')" prop="progress" width="140" align="center">
        <template #default="scope">
          <el-progress
            :percentage="scope.row.progress || 0"
            :status="scope.row.taskStatus === 'COMPLETED' ? 'success' : (scope.row.taskStatus === 'OVERDUE' ? 'exception' : '')"
            :stroke-width="8"
          />
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.task.targetIncome')" prop="targetIncome" width="120" align="center" sortable>
        <template #default="scope">
          {{ scope.row.targetIncome != null ? '¥' + Number(scope.row.targetIncome).toLocaleString() : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" prop="createTime" width="170" align="center" sortable>
        <template #default="scope">{{ formatDateTime(scope.row.createTime) }}</template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="120" align="center" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['merchant:task:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="scope.row.taskStatus !== 'COMPLETED' && scope.row.taskStatus !== 'CANCELLED' && hasAnyPermission(['merchant:task:edit'])">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="start" v-if="scope.row.taskStatus === 'PENDING'">
                    <Icon name="Play" :size="14" style="margin-right: 6px;" />
                    {{ t('merchant.task.startExecution') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="complete" v-if="scope.row.taskStatus === 'IN_PROGRESS'">
                    <Icon name="CheckCircle" :size="14" style="margin-right: 6px;" />
                    {{ t('merchant.task.completeTask') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="cancel" v-if="scope.row.taskStatus !== 'COMPLETED' && scope.row.taskStatus !== 'CANCELLED'" divided>
                    <Icon name="XCircle" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('merchant.task.cancelTask') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="hasAnyPermission(['merchant:task:remove'])" divided>
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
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
            <el-form-item :label="t('merchant.task.taskName')" prop="taskName">
              <el-input v-model="form.taskName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.task.taskName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.task.taskType')" prop="taskType">
              <el-select v-model="form.taskType" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                <el-option v-for="item in taskTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.task.relatedPlan')" prop="planId">
              <el-select v-model="form.planId" :placeholder="t('merchant.task.relatedPlanPlaceholder')" style="width: 100%" :teleported="false" filterable clearable>
                <el-option v-for="item in planOptions" :key="item.id" :label="item.planName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.task.assignedTo')" prop="assignedTo">
              <el-input v-model="form.assignedTo" :placeholder="t('merchant.common.pleaseInput') + t('merchant.task.assignedTo')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.task.deadline')" prop="deadline">
              <el-date-picker v-model="form.deadline" type="date" value-format="YYYY-MM-DD" :placeholder="t('merchant.task.deadline')" style="width: 100%" :teleported="false" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.task.targetIncome')" prop="targetIncome">
              <el-input-number v-model="form.targetIncome" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.task.targetMerchantCount')" prop="targetMerchantCount">
              <el-input-number v-model="form.targetMerchantCount" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.task.targetAssetType')" prop="targetAssetType">
              <el-input v-model="form.targetAssetType" :placeholder="t('merchant.task.targetAssetTypePlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.task.taskDescription')" prop="taskDescription">
              <el-input v-model="form.taskDescription" type="textarea" :rows="3" :placeholder="t('merchant.common.pleaseInput') + t('merchant.task.taskDescription')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.task.taskRequirements')" prop="taskRequirements">
              <el-input v-model="form.taskRequirements" type="textarea" :rows="3" :placeholder="t('merchant.common.pleaseInput') + t('merchant.task.taskRequirements')" />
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

    <!-- 完成任务对话框 -->
    <el-dialog :title="t('merchant.task.completeTaskTitle')" v-model="completeVisible" width="500px" append-to-body>
      <el-form ref="completeFormRef" :model="completeForm" label-width="100px">
        <el-form-item :label="t('merchant.task.completionResult')" prop="actualResults">
          <el-input v-model="completeForm.actualResults" type="textarea" :rows="4" :placeholder="t('merchant.common.pleaseInput') + t('merchant.task.completionResult')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitComplete">{{ t('merchant.task.confirmComplete') }}</el-button>
        <el-button @click="completeVisible = false">{{ t('common.cancel') }}</el-button>
      </template>
    </el-dialog>

    <!-- 详情对话框 -->
    <el-dialog :title="t('merchant.task.taskDetail')" v-model="detailVisible" width="800px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('merchant.task.taskName')">{{ detailData.taskName }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.taskType')">
          <el-tag :type="getTaskTypeTag(detailData.taskType)" size="small">{{ getTaskTypeLabel(detailData.taskType) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.taskStatus')">
          <el-tag :type="getTaskStatusTag(detailData.taskStatus)" size="small">{{ getTaskStatusLabel(detailData.taskStatus) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.progress')">
          <el-progress :percentage="detailData.progress || 0" :stroke-width="8" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.assignedTo')">{{ detailData.assignedTo || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.deadline')">{{ detailData.deadline || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.targetIncome')">{{ detailData.targetIncome != null ? '¥' + Number(detailData.targetIncome).toLocaleString() : '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.targetMerchantCount')">{{ detailData.targetMerchantCount || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.targetAssetType')">{{ detailData.targetAssetType || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.completionDate')">{{ formatDateTime(detailData.completionDate) || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.taskDescription')" :span="2">{{ detailData.taskDescription || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.taskRequirements')" :span="2">{{ detailData.taskRequirements || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.task.completionResult')" :span="2">{{ detailData.actualResults || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detailData.createTime) }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.remark')" :span="2">{{ detailData.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantTask">
import { ref, reactive, computed, toRefs, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTaskPage, getTaskById, createTask, updateTask, deleteTask, updateTaskStatus, completeTask } from "@/api/merchant/task"
import { getPlanList } from "@/api/merchant/plan"
import { hasAnyPermission } from '@/utils/auth'

const { t } = useI18n()
const formRef = ref(null)
const queryFormRef = ref(null)
const taskList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const dialogVisible = ref(false)
const dialogTitle = ref('')
const detailVisible = ref(false)
const detailData = ref({})
const completeVisible = ref(false)
const completeForm = ref({ id: null, actualResults: null })
const planOptions = ref([])

const taskTypeOptions = computed(() => [
  { label: t('merchant.task.typeMerchant'), value: 'RECRUITMENT', type: 'primary' },
  { label: t('merchant.task.typeNegotiation'), value: 'NEGOTIATION', type: 'warning' },
  { label: t('merchant.task.typeContract'), value: 'SIGNING', type: 'success' },
  { label: t('merchant.task.typeOther'), value: 'OTHER', type: 'info' }
])

const taskStatusOptions = computed(() => [
  { label: t('merchant.task.statusPending'), value: 'PENDING', type: 'info' },
  { label: t('merchant.task.statusInProgress'), value: 'IN_PROGRESS', type: '' },
  { label: t('merchant.task.statusCompleted'), value: 'COMPLETED', type: 'success' },
  { label: t('merchant.task.statusCancelled'), value: 'CANCELLED', type: 'warning' },
  { label: t('merchant.task.statusOverdue'), value: 'OVERDUE', type: 'danger' }
])

const initFormData = () => ({
  id: null,
  planId: null,
  taskName: null,
  taskType: 'RECRUITMENT',
  targetAssetType: null,
  targetAssetId: null,
  targetMerchantId: null,
  targetMerchantCount: null,
  targetIncome: null,
  deadline: null,
  assignedTo: null,
  taskDescription: null,
  taskRequirements: null,
  remark: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    taskType: null,
    taskStatus: null
  },
  rules: {
    taskName: [{ required: true, message: () => t('merchant.task.taskNameRequired'), trigger: 'blur' }],
    taskType: [{ required: true, message: () => t('merchant.task.taskTypeRequired'), trigger: 'change' }],
    deadline: [{ required: true, message: () => t('merchant.task.deadlineRequired'), trigger: 'change' }],
    assignedTo: [{ required: true, message: () => t('merchant.task.assignedToRequired'), trigger: 'blur' }]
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

function getTaskTypeLabel(val) {
  const opt = taskTypeOptions.value.find(i => i.value === val)
  return opt ? opt.label : val || '-'
}
function getTaskTypeTag(val) {
  const opt = taskTypeOptions.value.find(i => i.value === val)
  return opt ? opt.type : 'info'
}
function getTaskStatusLabel(val) {
  const opt = taskStatusOptions.value.find(i => i.value === val)
  return opt ? opt.label : val || '-'
}
function getTaskStatusTag(val) {
  const opt = taskStatusOptions.value.find(i => i.value === val)
  return opt ? opt.type : 'info'
}

function loadPlanOptions() {
  getPlanList().then(res => {
    planOptions.value = res.data || []
  }).catch(() => {})
}

function getList() {
  loading.value = true
  getTaskPage(queryParams.value).then(res => {
    taskList.value = res.data?.records || []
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
  queryParams.value.taskType = null
  queryParams.value.taskStatus = null
  queryParams.value.page = 1
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
}

function handleAdd() {
  form.value = initFormData()
  dialogTitle.value = t('merchant.task.addTask')
  dialogVisible.value = true
}

function handleUpdate(row) {
  form.value = initFormData()
  getTaskById(row.id).then(res => {
    form.value = res.data
    dialogTitle.value = t('merchant.task.editTask')
    dialogVisible.value = true
  })
}

function handleView(row) {
  getTaskById(row.id).then(res => {
    detailData.value = res.data || {}
    detailVisible.value = true
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateTask(form.value).then(() => {
          ElMessage.success(t('merchant.common.editSuccess'))
          dialogVisible.value = false
          getList()
        })
      } else {
        createTask(form.value).then(() => {
          ElMessage.success(t('merchant.common.addSuccess'))
          dialogVisible.value = false
          getList()
        })
      }
    }
  })
}

function submitComplete() {
  completeTask(completeForm.value.id, { actualResults: completeForm.value.actualResults }).then(() => {
    ElMessage.success(t('merchant.task.taskCompleted'))
    completeVisible.value = false
    getList()
  })
}

function handleCommand(cmd, row) {
  if (cmd === 'edit') {
    handleUpdate(row)
  } else if (cmd === 'start') {
    updateTaskStatus(row.id, 'IN_PROGRESS').then(() => {
      ElMessage.success(t('merchant.task.taskStarted'))
      getList()
    })
  } else if (cmd === 'complete') {
    completeForm.value = { id: row.id, actualResults: null }
    completeVisible.value = true
  } else if (cmd === 'cancel') {
    ElMessageBox.confirm(t('merchant.task.cancelConfirm'), t('merchant.common.warning'), {
      confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning'
    }).then(() => updateTaskStatus(row.id, 'CANCELLED')).then(() => {
      getList()
      ElMessage.success(t('merchant.task.taskCancelled'))
    }).catch(() => {})
  } else if (cmd === 'delete') {
    ElMessageBox.confirm(t('merchant.task.deleteConfirm'), t('merchant.common.warning'), {
      confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning'
    }).then(() => deleteTask(row.id)).then(() => {
      getList()
      ElMessage.success(t('common.deleteSuccess'))
    }).catch(() => {})
  }
}

onMounted(() => {
  getList()
  loadPlanOptions()
})
</script>

<style scoped>
.app-container { padding: 20px; }
.mb8 { margin-bottom: 8px; }
.pagination-container { margin-top: 20px; display: flex; justify-content: flex-end; }
.op-cell { display: inline-flex; align-items: center; gap: 2px; }
.op-more { padding: 2px 4px !important; }
</style>
