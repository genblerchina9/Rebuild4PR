<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :model="queryParams" inline style="margin-bottom: 12px">
        <el-form-item :label="$t('plan.adjustment.adjustmentStatus')">
          <el-select v-model="queryParams.adjustmentStatus" clearable style="width: 130px">
            <el-option v-for="(label, key) in statusMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">{{ $t('common.search') }}</el-button>
          <el-button type="success" @click="handleCreate">{{ $t('plan.adjustment.create') }}</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column :label="$t('plan.adjustment.adjustmentNo')" prop="adjustmentNo" min-width="160" />
        <el-table-column :label="$t('plan.adjustment.originalValue')" prop="originalValue" min-width="120" align="right">
          <template #default="{ row }">{{ formatValue(row.originalValue) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.adjustment.proposedValue')" prop="proposedValue" min-width="120" align="right">
          <template #default="{ row }">{{ formatValue(row.proposedValue) }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.adjustment.adjustmentReason')" prop="adjustmentReason" min-width="200" show-overflow-tooltip />
        <el-table-column :label="$t('plan.adjustment.effectiveDate')" prop="effectiveDate" min-width="120" />
        <el-table-column :label="$t('plan.adjustment.adjustmentStatus')" prop="adjustmentStatus" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.adjustmentStatus)" size="small">{{ statusMap[row.adjustmentStatus] || row.adjustmentStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="$t('common.operation')" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button v-if="row.adjustmentStatus === 'DRAFT'" link type="primary" size="small" @click="handleSubmit(row)">{{ $t('plan.adjustment.submit') }}</el-button>
              <el-button v-if="row.adjustmentStatus === 'PENDING_APPROVAL'" link type="primary" size="small" @click="handleApprove(row)">{{ $t('plan.adjustment.approve') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-if="row.adjustmentStatus === 'PENDING_APPROVAL'" command="reject">
                      <Icon name="XCircle" :size="14" style="margin-right: 6px; color: var(--warning);" />
                      {{ $t('plan.adjustment.reject') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.adjustmentStatus === 'DRAFT'" command="delete" divided>
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                      {{ $t('common.delete') }}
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

    <!-- 申请调整弹窗 -->
    <el-dialog v-model="dialogVisible" :title="$t('plan.adjustment.create')" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" label-width="100px">
        <el-form-item :label="$t('plan.adjustment.annualPlan')">
          <el-select v-model="form.annualPlanId" style="width: 100%" :teleported="false">
            <el-option v-for="p in annualPlans" :key="p.id" :label="p.planName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('plan.adjustment.targetIndicator')">
          <el-select v-model="form.deptTargetId" style="width: 100%" :teleported="false">
            <el-option v-for="tgt in deptTargets" :key="tgt.id" :label="tgt.indicatorName || (t('plan.adjustment.targetLabel') + '-' + tgt.department)" :value="tgt.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('plan.adjustment.proposedValue')">
          <el-input-number v-model="form.proposedValue" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="$t('plan.adjustment.effectiveDate')">
          <el-date-picker v-model="form.effectiveDate" value-format="YYYY-MM-DD" style="width: 100%" :teleported="false" />
        </el-form-item>
        <el-form-item :label="$t('plan.adjustment.adjustmentReason')">
          <el-input v-model="form.adjustmentReason" type="textarea" :rows="3" />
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
import { ref, reactive, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getPlanAdjustmentPage, createPlanAdjustment, submitPlanAdjustment, approvePlanAdjustment, deletePlanAdjustment } from '@/api/plan/adjustment'
import { getPlanAnnualPage } from '@/api/plan/annual'
import { getTargetsByAnnualPlan } from '@/api/plan/deptTarget'

const { t } = useI18n()
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const form = ref({})
const annualPlans = ref([])
const deptTargets = ref([])

const queryParams = reactive({ page: 1, size: 20, adjustmentStatus: '' })

const statusMap = computed(() => ({
  DRAFT: t('plan.adjustment.status.DRAFT'),
  PENDING_APPROVAL: t('plan.adjustment.status.PENDING_APPROVAL'),
  APPROVED: t('plan.adjustment.status.APPROVED'),
  REJECTED: t('plan.adjustment.status.REJECTED')
}))

const statusTagType = (status) => {
  switch (status) {
    case 'APPROVED': return 'success'
    case 'REJECTED': return 'danger'
    case 'PENDING_APPROVAL': return 'warning'
    default: return 'info'
  }
}

const formatValue = (val) => (val == null ? '-' : Number(val).toLocaleString())

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getPlanAdjustmentPage(queryParams)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = res.data?.total || 0
    }
  } catch (e) { console.error(e) }
  loading.value = false
}

const handleQuery = () => { queryParams.page = 1; fetchData() }

const handleCreate = async () => {
  form.value = { annualPlanId: null, deptTargetId: null, proposedValue: null, effectiveDate: '', adjustmentReason: '' }
  dialogVisible.value = true
  try {
    const res = await getPlanAnnualPage({ page: 1, size: 100 })
    if (res.code === 200) annualPlans.value = res.data?.records || []
  } catch (e) { console.error(e) }
}

const submitForm = async () => {
  try {
    const res = await createPlanAdjustment(form.value)
    if (res.code === 200) { ElMessage.success(t('common.addSuccess')); dialogVisible.value = false; fetchData() }
    else { ElMessage.error(res.message || t('common.operationFailed')) }
  } catch (e) { ElMessage.error(e.message) }
}

const handleSubmit = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.adjustment.submitConfirm'), t('common.tip'))
    const res = await submitPlanAdjustment(row.id)
    if (res.code === 200) { ElMessage.success(t('common.submitSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleApprove = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt(t('plan.adjustment.approvalPrompt'), t('plan.adjustment.approve'), { inputType: 'textarea' })
    const res = await approvePlanAdjustment(row.id, { approved: true, approvalComments: value })
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleReject = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt(t('plan.adjustment.rejectionPrompt'), t('plan.adjustment.reject'), { inputType: 'textarea', inputValidator: (v) => v ? true : t('common.pleaseInput') })
    const res = await approvePlanAdjustment(row.id, { approved: false, approvalComments: value })
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.adjustment.deleteConfirm'), t('common.tip'), { type: 'warning' })
    const res = await deletePlanAdjustment(row.id)
    if (res.code === 200) { ElMessage.success(t('common.deleteSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleCommand = (cmd, row) => {
  switch (cmd) {
    case 'reject': handleReject(row); break
    case 'delete': handleDelete(row); break
  }
}

fetchData()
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
