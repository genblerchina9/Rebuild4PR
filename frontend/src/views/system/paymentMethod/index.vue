<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.paymentMethod.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.paymentMethod.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-hasPermi="['base:paymentMethod:add']"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.paymentMethod.addMethod') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('common.search')">
          <el-input
            v-model="queryParams.keyword"
            :placeholder="t('systemMgmt.paymentMethod.searchPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('common.all')"
            clearable
            style="width: 120px"
            :teleported="false"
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
      <el-table
        :data="tableData"
        v-loading="loading"
        border
        class="data-table"
        table-layout="fixed"
      >
        <el-table-column prop="methodCode" :label="t('systemMgmt.paymentMethod.methodCode')" width="120" show-overflow-tooltip />
        <el-table-column prop="methodName" :label="t('systemMgmt.paymentMethod.methodName')" min-width="140" show-overflow-tooltip />
        <el-table-column prop="cycleType" :label="t('systemMgmt.paymentMethod.cycleType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ getCycleTypeLabel(row.cycleType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('systemMgmt.paymentMethod.cycleDays')" width="90" align="center">
          <template #default="{ row }">
            {{ row.cycleDays }} {{ row.cycleUnit === 'MONTHS' ? t('systemMgmt.paymentMethod.unitMonths') : t('systemMgmt.paymentMethod.unitDays') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('systemMgmt.paymentMethod.defaultDueDays')" width="100" align="center">
          <template #default="{ row }">
            <template v-if="row.dueDateType === 'SPECIFIC_DAY'">
              {{ row.dueDate }}{{ t('systemMgmt.paymentMethod.unitDay') }}
            </template>
            <template v-else>
              {{ row.defaultDueDays }}{{ t('systemMgmt.paymentMethod.unitDays') }}
            </template>
          </template>
        </el-table-column>
        <el-table-column prop="defaultBillType" :label="t('systemMgmt.paymentMethod.billTiming')" width="100" align="center">
          <template #default="{ row }">
            {{ getBillTimingLabel(row.defaultBillType) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('systemMgmt.paymentMethod.billDay')" width="80" align="center">
          <template #default="{ row }">
            {{ row.defaultBillDay === -1 ? t('systemMgmt.paymentMethod.endOfMonth') : row.defaultBillDay + t('systemMgmt.paymentMethod.unitDay') }}
          </template>
        </el-table-column>
        <el-table-column prop="lateFeeEnabled" :label="t('systemMgmt.paymentMethod.lateFee')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.lateFeeEnabled === 1" type="warning" size="small">{{ t('common.enabled') }}</el-tag>
            <el-tag v-else type="info" size="small">{{ t('common.disabled') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!!row.isSystem || !hasPermission('base:paymentMethod:edit')"
              @change="handleToggleStatus(row)"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column prop="isSystem" :label="t('systemMgmt.paymentMethod.isSystem')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isSystem" type="info" size="small">{{ t('common.yes') }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" min-width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-hasPermi="['base:paymentMethod:edit']">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="delete" :disabled="!!row.isSystem" v-if="hasAnyPermission(['base:paymentMethod:delete'])">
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
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <PaymentMethodForm
      v-model="formDialogVisible"
      :payment-method="currentMethod"
      :mode="formMode"
      @success="handleFormSuccess"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentMethodApi } from '@/api/system/paymentMethod'
import { useUserStore } from '@/stores/user'
import PaymentMethodForm from './components/PaymentMethodForm.vue'
import { hasAnyPermission } from '@/utils/auth'

const { t } = useI18n()
const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const tableData = ref([])
const total = ref(0)

// 查询参数
const queryParams = reactive({
  page: 1,
  size: 20,
  keyword: '',
  status: null
})

// 对话框状态
const formDialogVisible = ref(false)

// 当前操作数据
const currentMethod = ref(null)
const formMode = ref('add')

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 周期类型映射
const cycleTypeMap = {
  MONTHLY: 'systemMgmt.paymentMethod.cycleMonth',
  QUARTERLY: 'systemMgmt.paymentMethod.cycleQuarter',
  HALF_YEARLY: 'systemMgmt.paymentMethod.cycleSemiAnnual',
  YEARLY: 'systemMgmt.paymentMethod.cycleYear',
  CUSTOM: 'systemMgmt.paymentMethod.cycleCustom',
  ONE_TIME: 'systemMgmt.paymentMethod.cycleCustom'
}

const getCycleTypeLabel = (type) => {
  if (!type || typeof type !== 'string') return '-'
  return t(cycleTypeMap[type] || type)
}

// 出单时机映射
const billTimingMap = {
  CURRENT: 'systemMgmt.paymentMethod.billCurrent',
  ADVANCE: 'systemMgmt.paymentMethod.billAdvance',
  NEXT: 'systemMgmt.paymentMethod.billNext'
}

const getBillTimingLabel = (timing) => {
  if (!timing) return '-'
  return t(billTimingMap[timing] || timing)
}

// 搜索
const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

// 重置
const handleReset = () => {
  queryParams.keyword = ''
  queryParams.status = null
  queryParams.page = 1
  fetchList()
}

// 分页
const handleSizeChange = (size) => {
  queryParams.size = size
  queryParams.page = 1
  fetchList()
}

const handlePageChange = (page) => {
  queryParams.page = page
  fetchList()
}

// 新增
const handleAdd = () => {
  currentMethod.value = getDefaultFormData()
  formMode.value = 'add'
  formDialogVisible.value = true
}

// 编辑
const handleEdit = (row) => {
  currentMethod.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

// 删除
const handleDelete = (row) => {
  if (row.isSystem) {
    ElMessage.warning(t('systemMgmt.paymentMethod.cannotDeleteSystem'))
    return
  }

  ElMessageBox.confirm(
    t('systemMgmt.paymentMethod.deleteConfirm', { name: row.methodName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await paymentMethodApi.delete(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchList()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Delete payment method failed:', error)
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
  }).catch(() => {})
}

// 切换状态
const handleToggleStatus = async (row) => {
  if (row.isSystem) {
    ElMessage.warning(t('systemMgmt.paymentMethod.cannotDisableSystem'))
    row.status = 1
    return
  }

  const newStatus = row.status === 1 ? 0 : 1

  try {
    const response = await paymentMethodApi.updateStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchList()
    } else {
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = newStatus === 1 ? 0 : 1
    console.error('Toggle payment method status failed:', error)
    ElMessage.error(t('common.operationFailed'))
  }
}

// 更多操作
const handleCommand = (cmd, row) => {
  if (cmd === 'delete') {
    handleDelete(row)
  }
}

// 表单成功回调
const handleFormSuccess = () => {
  formDialogVisible.value = false
  fetchList()
}

// 默认表单数据
const getDefaultFormData = () => ({
  id: null,
  methodCode: '',
  methodName: '',
  cycleDays: 30,
  cycleType: 'MONTHLY',
  defaultDueDays: 5,
  defaultBillType: 'CURRENT',
  defaultBillDay: 25,
  lateFeeEnabled: false,
  lateFeeType: 'PERCENT_DAILY',
  lateFeeValue: 0,
  lateFeeCap: 0,
  graceDays: 0,
  status: 1,
  remark: ''
})

// 获取列表
const fetchList = async () => {
  loading.value = true
  try {
    const response = await paymentMethodApi.getPage(queryParams)
    if (response.code === 200) {
      tableData.value = response.data?.records || []
      total.value = Number(response.data?.total) || 0
    } else {
      ElMessage.error(response.message || t('systemMgmt.paymentMethod.fetchFailed'))
    }
  } catch (error) {
    console.error('Fetch payment method list failed:', error)
    ElMessage.error(t('systemMgmt.paymentMethod.fetchFailed'))
  } finally {
    loading.value = false
  }
}

// 生命周期
onMounted(() => {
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

.data-table {
  :deep(.el-table__header-wrapper) {
    .el-table__header {
      background-color: var(--bg-page);
    }
  }
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: var(--space-md) var(--space-lg);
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
