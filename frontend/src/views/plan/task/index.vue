<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :model="queryParams" inline style="margin-bottom: 12px">
        <el-form-item :label="$t('plan.task.department')">
          <el-select v-model="queryParams.department" clearable style="width: 120px">
            <el-option v-for="(label, key) in deptMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('plan.task.taskStatus')">
          <el-select v-model="queryParams.taskStatus" clearable style="width: 120px">
            <el-option v-for="(label, key) in statusMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">{{ $t('common.search') }}</el-button>
          <el-button v-hasPermi="['plan:task:create']" type="success" @click="handleCreate">{{ $t('plan.task.create') }}</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column :label="$t('plan.task.taskName')" prop="taskName" min-width="200" show-overflow-tooltip />
        <el-table-column :label="$t('plan.task.department')" prop="department" min-width="80" align="center">
          <template #default="{ row }">{{ deptMap[row.department] || row.department }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.task.priority')" prop="priority" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.priority === 'HIGH' ? 'danger' : row.priority === 'LOW' ? 'info' : 'warning'" size="small">{{ priorityMap[row.priority] || row.priority }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="$t('plan.task.taskStatus')" prop="taskStatus" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.taskStatus === 'COMPLETED' ? 'success' : row.taskStatus === 'OVERDUE' ? 'danger' : row.taskStatus === 'IN_PROGRESS' ? 'primary' : 'info'" size="small">{{ statusMap[row.taskStatus] || row.taskStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="$t('plan.task.progress')" prop="progress" min-width="140" align="center">
          <template #default="{ row }">
            <el-progress :percentage="row.progress || 0" :stroke-width="14" :text-inside="true" />
          </template>
        </el-table-column>
        <el-table-column :label="$t('plan.task.assignedTo')" prop="assignedTo" min-width="100" />
        <el-table-column :label="$t('plan.task.deadline')" prop="deadline" min-width="110" />
        <el-table-column :label="$t('common.operation')" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button v-if="row.taskStatus === 'PENDING'" v-hasPermi="['plan:task:update']" link type="primary" size="small" @click="handleStart(row)">{{ $t('plan.task.start') }}</el-button>
              <el-button v-if="row.taskStatus === 'IN_PROGRESS'" v-hasPermi="['plan:task:update']" link type="primary" size="small" @click="handleProgress(row)">{{ $t('plan.task.updateProgress') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-if="row.taskStatus === 'IN_PROGRESS'" command="complete">
                      <Icon name="CheckCircle" :size="14" style="margin-right: 6px; color: var(--success);" />
                      {{ $t('plan.task.complete') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.taskStatus === 'PENDING' || row.taskStatus === 'IN_PROGRESS'" command="cancel" divided>
                      <Icon name="XCircle" :size="14" style="margin-right: 6px; color: var(--warning);" />
                      {{ $t('plan.task.cancel') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top: 12px; justify-content: flex-end" v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size" :total="total" :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
    </el-card>

    <!-- 新建任务弹窗 -->
    <el-dialog v-model="dialogVisible" :title="$t('plan.task.create')" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" label-width="100px">
        <el-form-item :label="$t('plan.task.taskName')" :rules="[{ required: true, message: $t('plan.task.taskNameRequired') }]">
          <el-input v-model="form.taskName" />
        </el-form-item>
        <el-form-item :label="$t('plan.task.department')">
          <el-select v-model="form.department" style="width: 100%" :teleported="false">
            <el-option v-for="(label, key) in deptMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('plan.task.targetValue')">
          <el-input-number v-model="form.targetValue" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="$t('plan.task.deadline')">
          <el-date-picker v-model="form.deadline" value-format="YYYY-MM-DD" style="width: 100%" :teleported="false" />
        </el-form-item>
        <el-form-item :label="$t('plan.task.assignedTo')">
          <el-input v-model="form.assignedTo" />
        </el-form-item>
        <el-form-item :label="$t('plan.task.priority')">
          <el-select v-model="form.priority" style="width: 100%" :teleported="false">
            <el-option v-for="(label, key) in priorityMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('plan.task.description')">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submitForm">{{ $t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getPlanTaskPage, createPlanTask, startPlanTask, completePlanTask, cancelPlanTask, updatePlanTaskProgress } from '@/api/plan/task'
import { getDeptCategories } from '@/api/plan/indicator'

const { t } = useI18n()
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const form = ref({})

const queryParams = reactive({ page: 1, size: 20, department: '', taskStatus: '', quarterlyPlanId: null, assignedTo: '' })

// Dynamic department categories from backend enum
const deptCategories = ref([])

const deptMap = computed(() => {
  const map = {}
  deptCategories.value.forEach(cat => { map[cat.code] = cat.description })
  return map
})

const statusMap = computed(() => ({
  PENDING: t('plan.task.status.PENDING'),
  IN_PROGRESS: t('plan.task.status.IN_PROGRESS'),
  COMPLETED: t('plan.task.status.COMPLETED'),
  CANCELLED: t('plan.task.status.CANCELLED'),
  OVERDUE: t('plan.task.status.OVERDUE')
}))

const priorityMap = computed(() => ({
  HIGH: t('plan.task.priorityMap.HIGH'),
  NORMAL: t('plan.task.priorityMap.NORMAL'),
  LOW: t('plan.task.priorityMap.LOW')
}))

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getPlanTaskPage(queryParams)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = res.data?.total || 0
    }
  } catch (e) { console.error(e) }
  loading.value = false
}

const handleQuery = () => { queryParams.page = 1; fetchData() }

const handleCreate = () => {
  form.value = { taskName: '', department: deptCategories.value.length ? deptCategories.value[0].code : '', targetValue: null, deadline: '', assignedTo: '', priority: 'NORMAL', description: '' }
  dialogVisible.value = true
}

const submitForm = async () => {
  try {
    const res = await createPlanTask(form.value)
    if (res.code === 200) { ElMessage.success(t('common.addSuccess')); dialogVisible.value = false; fetchData() }
    else { ElMessage.error(res.message || t('common.operationFailed')) }
  } catch (e) { ElMessage.error(e.message) }
}

const handleStart = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.task.startConfirm'), t('common.tip'))
    const res = await startPlanTask(row.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleProgress = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt(t('plan.task.progressPrompt'), t('plan.task.updateProgress'), { inputPattern: /^\d+$/, inputErrorMessage: t('plan.task.progressInputError'), inputValue: row.progress || 0 })
    const res = await updatePlanTaskProgress(row.id, { progress: parseInt(value) })
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleComplete = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt(t('plan.task.completionPrompt'), t('plan.task.complete'), { inputType: 'textarea' })
    const res = await completePlanTask(row.id, { actualResults: value })
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleCancel = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.task.cancelConfirm'), t('common.tip'), { type: 'warning' })
    const res = await cancelPlanTask(row.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleCommand = (cmd, row) => {
  switch (cmd) {
    case 'complete': handleComplete(row); break
    case 'cancel': handleCancel(row); break
  }
}

// Load dept categories then fetch data
const init = async () => {
  try {
    const res = await getDeptCategories()
    if (res.code === 200) deptCategories.value = res.data || []
  } catch (e) { console.error(e) }
  fetchData()
}
init()
</script>

<style lang="scss" scoped>
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
</style>
