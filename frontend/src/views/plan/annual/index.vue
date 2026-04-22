<template>
  <div class="page-container">
    <!-- 列表模式 -->
    <div v-if="!showDetail">
      <!-- 页面标题区 -->
      <div class="page-header">
        <div>
          <h1 class="page-title">{{ $t('plan.annual.title') }}</h1>
          <p class="page-subtitle">{{ $t('plan.annual.subtitle') }}</p>
        </div>
        <div class="page-actions">
          <el-button v-if="hasPermission('plan:annual:create')" type="primary" @click="handleCreate">
            <Icon name="Plus" :size="16" />
            {{ $t('plan.annual.create') }}
          </el-button>
        </div>
      </div>

      <!-- 搜索筛选区 -->
      <el-card class="search-card">
        <el-form :model="queryParams" :inline="true">
          <el-form-item :label="$t('plan.annual.planName')">
            <el-input v-model="queryParams.keyword" :placeholder="$t('common.searchPlaceholder')" clearable style="width: 200px" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item :label="$t('plan.annual.planStatus')">
            <el-select v-model="queryParams.planStatus" :placeholder="$t('common.all')" clearable style="width: 150px">
              <el-option v-for="(label, key) in statusMap" :key="key" :label="label" :value="key" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery">
              <Icon name="Search" :size="16" />
              {{ $t('common.search') }}
            </el-button>
            <el-button @click="resetQuery">{{ $t('common.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 数据表格 -->
      <el-card class="table-card">
        <div class="table-header">
          <h3 class="table-title">{{ $t('plan.annual.listTitle') }}</h3>
        </div>

        <el-table :data="tableData" v-loading="loading" border row-key="id" class="data-table">
          <el-table-column prop="planName" :label="$t('plan.annual.planName')" min-width="180" show-overflow-tooltip />
          <el-table-column prop="orgId" :label="$t('plan.annual.orgName')" min-width="140" align="center">
            <template #default="{ row }">{{ getOrgName(row.orgId) }}</template>
          </el-table-column>
          <el-table-column prop="planYear" :label="$t('plan.annual.planYear')" min-width="100" align="center" />
          <el-table-column prop="planStatus" :label="$t('plan.annual.planStatus')" min-width="120" align="center">
            <template #default="{ row }">
              <el-tag :type="getStatusTagType(row.planStatus)" size="small">{{ statusMap[row.planStatus] || row.planStatus }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="preparedBy" :label="$t('plan.annual.preparedBy')" min-width="100" />
          <el-table-column prop="createTime" :label="$t('common.createTime')" min-width="170" />
          <el-table-column :label="$t('common.operation')" width="100" fixed="right" align="center">
            <template #default="{ row }">
              <div class="op-cell">
                <el-button link type="primary" size="small" @click="handleView(row)">{{ $t('common.view') }}</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                  <el-button link type="info" size="small" class="op-more">
                    <Icon name="MoreVertical" :size="14" />
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="edit" v-if="row.planStatus === 'DRAFT' && hasPermission('plan:annual:update')">
                        <Icon name="Edit" :size="14" style="margin-right: 6px;" />
                        {{ $t('common.edit') }}
                      </el-dropdown-item>
                      <el-dropdown-item command="submit" v-if="row.planStatus === 'DRAFT' && hasPermission('plan:annual:approve')">
                        <Icon name="Send" :size="14" style="margin-right: 6px; color: var(--warning);" />
                        {{ $t('plan.annual.submit') }}
                      </el-dropdown-item>
                      <el-dropdown-item command="activate" v-if="row.planStatus === 'APPROVED' && hasPermission('plan:annual:approve')">
                        <Icon name="Play" :size="14" style="margin-right: 6px; color: var(--success);" />
                        {{ $t('plan.annual.activate') }}
                      </el-dropdown-item>
                      <el-dropdown-item command="delete" v-if="row.planStatus === 'DRAFT' && hasPermission('plan:annual:delete')" divided>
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

        <!-- 分页 -->
        <div class="pagination-wrapper">
          <el-pagination v-model:current-page="queryParams.page"
            v-model:page-size="queryParams.size" :total="total" :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleQuery" @current-change="handleQuery" />
        </div>
      </el-card>

      <!-- 新建/编辑弹窗 -->
      <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px" destroy-on-close>
        <el-form ref="formRef" :model="form" label-width="120px">
          <el-form-item :label="$t('plan.annual.planName')" prop="planName" :rules="[{ required: true, message: $t('common.pleaseInput') + $t('plan.annual.planName') }]">
            <el-input v-model="form.planName" />
          </el-form-item>
          <el-form-item :label="$t('plan.annual.orgName')" prop="orgId" :rules="[{ required: true, message: $t('plan.annual.orgRequired') }]">
            <el-select v-model="form.orgId" :placeholder="$t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option v-for="org in orgList" :key="org.id" :label="org.orgName" :value="org.id" />
            </el-select>
          </el-form-item>
          <el-form-item :label="$t('plan.annual.planYear')" prop="planYear" :rules="[{ required: true, message: $t('common.pleaseInput') + $t('plan.annual.planYear') }]">
            <el-date-picker v-model="form.planYear" type="year" value-format="YYYY" :teleported="false" />
          </el-form-item>
          <el-form-item :label="$t('plan.annual.description')">
            <el-input v-model="form.description" type="textarea" :rows="3" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="dialogVisible = false">{{ $t('common.cancel') }}</el-button>
          <el-button type="primary" @click="submitForm">{{ $t('common.confirm') }}</el-button>
        </template>
      </el-dialog>
    </div>

    <!-- 详情模式 -->
    <AnnualDetail v-else :plan-id="selectedPlanId" @back="handleBackToList" />
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { useUserStore } from '@/stores/user'
import { getPlanAnnualPage, createPlanAnnual, updatePlanAnnual, deletePlanAnnual, submitPlanAnnual, activatePlanAnnual } from '@/api/plan/annual'
import { getTargetsByAnnualPlan } from '@/api/plan/deptTarget'
import { getQuarterlyByAnnualPlan } from '@/api/plan/quarterly'
import { getOrgsForSelect } from '@/api/organization'
import AnnualDetail from './detail.vue'

const { t } = useI18n()
const userStore = useUserStore()

const hasPermission = (perm) => userStore.hasPermission(perm)
const loading = ref(false)
const orgList = ref([])
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref(null)
const form = ref({})
const isEdit = ref(false)

// Detail mode
const showDetail = ref(false)
const selectedPlanId = ref(null)

const queryParams = reactive({ page: 1, size: 20, keyword: '', planStatus: '' })

const statusMap = computed(() => ({
  DRAFT: t('plan.annual.status.DRAFT'),
  PENDING_APPROVAL: t('plan.annual.status.PENDING_APPROVAL'),
  APPROVED: t('plan.annual.status.APPROVED'),
  ACTIVE: t('plan.annual.status.ACTIVE'),
  COMPLETED: t('plan.annual.status.COMPLETED'),
  ADJUSTING: t('plan.annual.status.ADJUSTING')
}))

const dialogTitle = computed(() => isEdit.value ? t('plan.annual.edit') : t('plan.annual.create'))

const getStatusTagType = (status) => {
  const map = { DRAFT: 'info', PENDING_APPROVAL: 'warning', APPROVED: 'success', ACTIVE: 'primary', COMPLETED: 'success', ADJUSTING: 'warning' }
  return map[status] || 'info'
}

const getOrgName = (orgId) => {
  if (!orgId) return '-'
  const org = orgList.value.find(o => String(o.id) === String(orgId))
  return org ? org.orgName : '-'
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getPlanAnnualPage(queryParams)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = res.data?.total || 0
    }
  } catch (e) { console.error(e) }
  loading.value = false
}

const handleQuery = () => { queryParams.page = 1; fetchData() }
const resetQuery = () => { queryParams.keyword = ''; queryParams.planStatus = ''; handleQuery() }
const handleView = (row) => {
  selectedPlanId.value = row.id
  showDetail.value = true
}
const handleBackToList = () => {
  showDetail.value = false
  selectedPlanId.value = null
  fetchData()
}

const handleCreate = () => {
  isEdit.value = false
  form.value = { planYear: new Date().getFullYear().toString(), planName: '', orgId: null, description: '' }
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  form.value = { ...row }
  dialogVisible.value = true
}

const submitForm = async () => {
  try {
    const data = { ...form.value, planYear: form.value.planYear ? parseInt(form.value.planYear) : null }
    const res = isEdit.value ? await updatePlanAnnual(data) : await createPlanAnnual(data)
    if (res.code === 200) {
      ElMessage.success(isEdit.value ? t('common.editSuccess') : t('common.addSuccess'))
      dialogVisible.value = false
      fetchData()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (e) { ElMessage.error(e.message) }
}

const handleSubmit = async (row) => {
  // Hard block: check if dept targets and quarters are set
  try {
    const [targetRes, quarterRes] = await Promise.all([
      getTargetsByAnnualPlan(row.id),
      getQuarterlyByAnnualPlan(row.id)
    ])
    const targets = targetRes.code === 200 ? (targetRes.data || []) : []
    const quarters = quarterRes.code === 200 ? (quarterRes.data || []) : []

    const errors = []
    if (targets.length === 0) {
      errors.push(t('plan.annual.submitValidation.noTargets'))
    } else if (!targets.some(t => t.annualTarget != null)) {
      errors.push(t('plan.annual.submitValidation.emptyTargets'))
    }
    if (quarters.length === 0) {
      errors.push(t('plan.annual.submitValidation.noQuarters'))
    }
    if (errors.length > 0) {
      ElMessageBox.alert(
        errors.join('<br>'),
        t('plan.annual.submitValidation.incompleteTitle'),
        { type: 'error', dangerouslyUseHTMLString: true, confirmButtonText: t('common.confirm') }
      )
      return
    }
  } catch (e) { /* validation fetch failed, proceed */ }

  try {
    await ElMessageBox.confirm(t('plan.annual.submitConfirm'), t('common.tip'), { type: 'warning' })
    const res = await submitPlanAnnual(row.id)
    if (res.code === 200) { ElMessage.success(t('common.submitSuccess')); fetchData() }
    else { ElMessage.error(res.message || t('common.submitFailed')) }
  } catch (e) { /* cancelled */ }
}

const handleActivate = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.annual.activateConfirm'), t('common.tip'), { type: 'warning' })
    const res = await activatePlanAnnual(row.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
    else { ElMessage.error(res.message || t('common.operationFailed')) }
  } catch (e) { /* cancelled */ }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.annual.deleteConfirm'), t('common.tip'), { type: 'warning' })
    const res = await deletePlanAnnual(row.id)
    if (res.code === 200) { ElMessage.success(t('common.deleteSuccess')); fetchData() }
    else { ElMessage.error(res.message || t('common.deleteFailed')) }
  } catch (e) { /* cancelled */ }
}

const handleCommand = (cmd, row) => {
  switch (cmd) {
    case 'edit': handleEdit(row); break
    case 'submit': handleSubmit(row); break
    case 'activate': handleActivate(row); break
    case 'delete': handleDelete(row); break
  }
}

const fetchOrgList = async () => {
  try {
    const res = await getOrgsForSelect()
    if (res.code === 200) orgList.value = res.data || []
  } catch (e) { console.error(e) }
}
fetchOrgList()
fetchData()
</script>

<style lang="scss" scoped>
.page-container {
  padding: var(--content-padding);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-lg);
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin: 0 0 var(--space-xs) 0;
}

.page-subtitle {
  font-size: var(--font-size-secondary);
  color: var(--text-secondary);
  margin: 0;
}

.page-actions {
  display: flex;
  gap: var(--space-sm);
}

.search-card {
  margin-bottom: var(--space-md);
}

.table-card {
  :deep(.el-card__body) {
    padding: 0;
  }
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--space-md) var(--space-lg);
  border-bottom: 1px solid var(--border-light);
}

.table-title {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium);
  color: var(--text-primary);
  margin: 0;
}

.data-table {
  :deep(.el-table__header-wrapper) {
    .el-table__header {
      background-color: var(--bg-page);
    }
  }
}

.pagination-wrapper {
  padding: var(--space-md) var(--space-lg);
  display: flex;
  justify-content: flex-end;
  border-top: 1px solid var(--border-light);
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}
</style>
