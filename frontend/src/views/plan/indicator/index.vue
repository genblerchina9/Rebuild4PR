<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('plan.indicator.title') }}</h1>
        <p class="page-subtitle">{{ t('plan.indicator.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('plan:indicator:create')"
        >
          <Icon name="Plus" :size="16" />
          {{ t('plan.indicator.create') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('plan.indicator.deptCategory')">
          <el-select
            v-model="queryParams.department"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            style="width: 150px"
          >
            <el-option
              v-for="cat in deptCategories"
              :key="cat.code"
              :label="cat.description"
              :value="cat.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('plan.indicator.calcMode')">
          <el-select
            v-model="queryParams.calcMode"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            style="width: 130px"
          >
            <el-option value="AUTO" :label="t('plan.indicator.calcModeMap.AUTO')" />
            <el-option value="MANUAL" :label="t('plan.indicator.calcModeMap.MANUAL')" />
            <el-option value="HYBRID" :label="t('plan.indicator.calcModeMap.HYBRID')" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            style="width: 100px"
          >
            <el-option :label="t('common.enable')" :value="1" />
            <el-option :label="t('common.disable')" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="16" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card">
      <div class="table-header">
        <h3 class="table-title">{{ t('plan.indicator.title') }}</h3>
      </div>

      <el-table
        :data="tableData"
        v-loading="loading"
        border
        class="data-table"
      >
        <el-table-column prop="indicatorCode" :label="t('plan.indicator.indicatorCode')" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <el-text type="info" size="small">{{ row.indicatorCode }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="indicatorName" :label="t('plan.indicator.indicatorName')" min-width="140" show-overflow-tooltip />
        <el-table-column prop="indicatorNameEn" :label="t('plan.indicator.indicatorNameEn')" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.indicatorNameEn || '-' }}</template>
        </el-table-column>
        <el-table-column prop="department" :label="t('plan.indicator.deptCategory')" min-width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small">{{ getDeptCategoryName(row.department) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="category" :label="t('plan.indicator.category')" min-width="80" align="center">
          <template #default="{ row }">{{ row.category || '-' }}</template>
        </el-table-column>
        <el-table-column prop="unit" :label="t('plan.indicator.unit')" min-width="70" align="center">
          <template #default="{ row }">{{ unitDisplayMap[row.unit] || row.unit || '-' }}</template>
        </el-table-column>
        <el-table-column prop="calcMode" :label="t('plan.indicator.calcMode')" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.calcMode === 'AUTO' ? 'primary' : row.calcMode === 'MANUAL' ? 'warning' : 'success'">
              {{ t(`plan.indicator.calcModeMap.${row.calcMode}`) || row.calcMode }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="summaryRole" :label="t('plan.indicator.summaryRole')" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.summaryRole" size="small" type="success">
              {{ t(`plan.indicator.summaryRoleMap.${row.summaryRole}`) || row.summaryRole }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" :label="t('plan.indicator.sortOrder')" min-width="70" align="center" />
        <el-table-column prop="status" :label="t('common.status')" min-width="70" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('plan:indicator:update')"
              @change="handleToggleStatus(row)"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('plan:indicator:update')">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="delete" v-if="hasPermission('plan:indicator:delete')">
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
    </el-card>

    <!-- 新建/编辑Dialog -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formMode === 'add' ? t('plan.indicator.create') : t('plan.indicator.edit')"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="110px">
        <el-form-item :label="t('plan.indicator.indicatorCode')" prop="indicatorCode">
          <el-input v-model="formData.indicatorCode" :disabled="formMode === 'edit'" :placeholder="t('plan.indicator.codeRequired')" />
        </el-form-item>
        <el-form-item :label="t('plan.indicator.indicatorName')" prop="indicatorName">
          <el-input v-model="formData.indicatorName" :placeholder="t('plan.indicator.nameRequired')" />
        </el-form-item>
        <el-form-item :label="t('plan.indicator.indicatorNameEn')">
          <el-input v-model="formData.indicatorNameEn" />
        </el-form-item>
        <el-form-item :label="t('plan.indicator.deptCategory')" prop="department">
          <el-select v-model="formData.department" style="width: 100%" :teleported="false">
            <el-option
              v-for="cat in deptCategories"
              :key="cat.code"
              :label="cat.description"
              :value="cat.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('plan.indicator.category')">
          <el-select v-model="formData.category" style="width: 100%" :teleported="false" clearable>
            <el-option v-for="cat in categoryList" :key="cat" :label="cat" :value="cat" />
          </el-select>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="t('plan.indicator.unit')">
              <el-select v-model="formData.unit" style="width: 100%" :teleported="false" clearable>
                <el-option value="%" label="%" />
                <el-option value="YUAN" :label="t('plan.indicator.unitMap.YUAN')" />
                <el-option value="COUNT" :label="t('plan.indicator.unitMap.COUNT')" />
                <el-option value="RATIO" :label="t('plan.indicator.unitMap.RATIO')" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('plan.indicator.calcMode')">
              <el-select v-model="formData.calcMode" style="width: 100%" :teleported="false">
                <el-option value="AUTO" :label="t('plan.indicator.calcModeMap.AUTO')" />
                <el-option value="MANUAL" :label="t('plan.indicator.calcModeMap.MANUAL')" />
                <el-option value="HYBRID" :label="t('plan.indicator.calcModeMap.HYBRID')" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('plan.indicator.summaryRole')">
          <el-select v-model="formData.summaryRole" style="width: 100%" :teleported="false" clearable>
            <el-option value="" :label="t('plan.indicator.summaryRoleMap.NONE')" />
            <el-option value="TOTAL_INCOME" :label="t('plan.indicator.summaryRoleMap.TOTAL_INCOME')" />
            <el-option value="NOI" :label="t('plan.indicator.summaryRoleMap.NOI')" />
            <el-option value="LEASE_RATE" :label="t('plan.indicator.summaryRoleMap.LEASE_RATE')" />
            <el-option value="BUDGET" :label="t('plan.indicator.summaryRoleMap.BUDGET')" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('plan.indicator.calcExpression')">
          <el-input v-model="formData.calcExpression" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item :label="t('plan.indicator.dataSource')">
          <el-input v-model="formData.dataSource" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="t('plan.indicator.sortOrder')">
              <el-input-number v-model="formData.sortOrder" :min="0" :max="999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.status')">
              <el-switch v-model="formData.status" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getIndicatorList, createIndicator, updateIndicator, deleteIndicator, getDeptCategories } from '@/api/plan/indicator'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const deptCategories = ref([])
const formDialogVisible = ref(false)
const formMode = ref('add')
const formRef = ref(null)

const queryParams = reactive({
  department: null,
  calcMode: null,
  status: null
})

const categoryList = computed(() => t('plan.indicator.categoryList').split(','))

const unitDisplayMap = computed(() => ({
  '%': '%',
  PERCENT: '%',
  YUAN: t('plan.indicator.unitMap.YUAN'),
  COUNT: t('plan.indicator.unitMap.COUNT'),
  RATIO: t('plan.indicator.unitMap.RATIO')
}))

const formData = reactive({
  id: null,
  indicatorCode: '',
  indicatorName: '',
  indicatorNameEn: '',
  department: null,
  category: null,
  unit: null,
  calcMode: 'AUTO',
  summaryRole: null,
  calcExpression: '',
  dataSource: '',
  sortOrder: 0,
  status: 1
})

const formRules = computed(() => ({
  indicatorCode: [{ required: true, message: t('plan.indicator.codeRequired'), trigger: 'blur' }],
  indicatorName: [{ required: true, message: t('plan.indicator.nameRequired'), trigger: 'blur' }],
  department: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }]
}))

const hasPermission = (perm) => userStore.hasPermission(perm)

const getDeptCategoryName = (code) => {
  const cat = deptCategories.value.find(c => c.code === code)
  return cat ? cat.description : code || '-'
}

const handleSearch = () => fetchList()
const handleReset = () => {
  queryParams.department = null
  queryParams.calcMode = null
  queryParams.status = null
  fetchList()
}

const handleAdd = () => {
  Object.assign(formData, {
    id: null, indicatorCode: '', indicatorName: '', indicatorNameEn: '',
    department: null, category: null, unit: null, calcMode: 'AUTO',
    summaryRole: null, calcExpression: '', dataSource: '', sortOrder: 0, status: 1
  })
  formMode.value = 'add'
  formDialogVisible.value = true
}

const handleEdit = (row) => {
  Object.assign(formData, { ...row, summaryRole: row.summaryRole || null })
  formMode.value = 'edit'
  formDialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  submitting.value = true
  try {
    const api = formMode.value === 'add' ? createIndicator : updateIndicator
    const res = await api({ ...formData, summaryRole: formData.summaryRole || null })
    if (res.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      formDialogVisible.value = false
      fetchList()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (e) {
    console.error(e)
    ElMessage.error(t('common.operationFailed'))
  }
  submitting.value = false
}

const handleToggleStatus = async (row) => {
  try {
    const res = await updateIndicator({ id: row.id, status: row.status })
    if (res.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchList()
    } else {
      row.status = row.status === 1 ? 0 : 1
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (e) {
    row.status = row.status === 1 ? 0 : 1
    ElMessage.error(t('common.operationFailed'))
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(t('plan.indicator.deleteConfirm'), t('common.deleteTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(async () => {
    try {
      const res = await deleteIndicator(row.id)
      if (res.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchList()
      } else {
        ElMessage.error(res.message || t('common.deleteFailed'))
      }
    } catch (e) {
      ElMessage.error(t('common.deleteFailed'))
    }
  }).catch(() => {})
}

const handleCommand = (cmd, row) => {
  if (cmd === 'delete') handleDelete(row)
}

const fetchList = async () => {
  loading.value = true
  try {
    const params = {}
    if (queryParams.department) params.department = queryParams.department
    const res = await getIndicatorList(params)
    if (res.code === 200) {
      let data = res.data || []
      if (queryParams.calcMode) data = data.filter(d => d.calcMode === queryParams.calcMode)
      if (queryParams.status !== null && queryParams.status !== undefined) data = data.filter(d => d.status === queryParams.status)
      tableData.value = data
    }
  } catch (e) {
    console.error(e)
  }
  loading.value = false
}

const fetchDeptCategories = async () => {
  try {
    const res = await getDeptCategories()
    if (res.code === 200) deptCategories.value = res.data || []
  } catch (e) {
    console.error(e)
  }
}

onMounted(() => {
  fetchDeptCategories()
  fetchList()
})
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

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}
</style>
