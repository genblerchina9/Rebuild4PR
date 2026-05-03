<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.notificationTemplate.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.notificationTemplate.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-hasPermi="['system:notificationTemplate:add']"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.notificationTemplate.addTemplate') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('systemMgmt.notificationTemplate.templateKey')">
          <el-input
            v-model="queryParams.templateKey"
            :placeholder="t('systemMgmt.notificationTemplate.templateKeyPlaceholder')"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.notificationTemplate.templateName')">
          <el-input
            v-model="queryParams.templateName"
            :placeholder="t('systemMgmt.notificationTemplate.templateNamePlaceholder')"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.notificationTemplate.type')">
          <el-select
            v-model="queryParams.type"
            :placeholder="t('common.all')"
            clearable
            style="width: 120px"
          >
            <el-option :label="t('systemMgmt.notificationTemplate.typeBusiness')" value="BUSINESS" />
            <el-option :label="t('systemMgmt.notificationTemplate.typeApproval')" value="APPROVAL" />
            <el-option :label="t('systemMgmt.notificationTemplate.typeSystem')" value="SYSTEM" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.notificationTemplate.bizType')">
          <el-select
            v-model="queryParams.bizType"
            :placeholder="t('common.all')"
            clearable
            style="width: 120px"
          >
            <el-option :label="t('systemMgmt.notificationTemplate.bizTypeContract')" value="CONTRACT" />
            <el-option :label="t('systemMgmt.notificationTemplate.bizTypeBilling')" value="BILLING" />
            <el-option :label="t('systemMgmt.notificationTemplate.bizTypeRenovation')" value="RENOVATION" />
            <el-option :label="t('systemMgmt.notificationTemplate.bizTypeIntention')" value="INTENTION" />
            <el-option :label="t('systemMgmt.notificationTemplate.bizTypeWorkOrder')" value="WORK_ORDER" />
            <el-option :label="t('systemMgmt.notificationTemplate.bizTypeTask')" value="TASK" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('common.all')"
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
      <el-table
        :data="tableData"
        v-loading="loading"
        border
        class="data-table"
      >
        <el-table-column prop="templateKey" :label="t('systemMgmt.notificationTemplate.templateKey')" width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="template-key">{{ row.templateKey }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="templateName" :label="t('systemMgmt.notificationTemplate.templateName')" min-width="160" show-overflow-tooltip />
        <el-table-column prop="type" :label="t('systemMgmt.notificationTemplate.type')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getTypeTagType(row.type)" size="small" effect="plain">
              {{ getTypeLabel(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="titlePattern" :label="t('systemMgmt.notificationTemplate.titlePattern')" min-width="200" show-overflow-tooltip />
        <el-table-column prop="bizType" :label="t('systemMgmt.notificationTemplate.bizType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ getBizTypeLabel(row.bizType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="priority" :label="t('systemMgmt.notificationTemplate.priority')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getPriorityTagType(row.priority)" size="small">
              {{ getPriorityLabel(row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="notifyCreator" :label="t('systemMgmt.notificationTemplate.notifyCreator')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.notifyCreator" type="success" size="small">{{ t('common.yes') }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('system:notificationTemplate:edit')"
              @change="handleToggleStatus(row)"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column prop="isSystem" :label="t('systemMgmt.notificationTemplate.isSystem')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isSystem" type="info" size="small">{{ t('common.yes') }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-hasPermi="['system:notificationTemplate:edit']">
                {{ t('common.edit') }}
              </el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="delete" :disabled="row.isSystem" v-if="hasAnyPermission(['system:notificationTemplate:remove'])">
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
    <NotificationTemplateForm
      v-model="formDialogVisible"
      :template="currentTemplate"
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
import { notificationTemplateApi } from '@/api/system/notificationTemplate'
import { useUserStore } from '@/stores/user'
import NotificationTemplateForm from './components/NotificationTemplateForm.vue'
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
  templateKey: '',
  templateName: '',
  type: null,
  bizType: null,
  status: null
})

// 对话框状态
const formDialogVisible = ref(false)

// 当前操作数据
const currentTemplate = ref(null)
const formMode = ref('add')

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 类型标签样式
const getTypeTagType = (type) => {
  const typeMap = {
    'BUSINESS': 'primary',
    'APPROVAL': 'warning',
    'SYSTEM': 'info'
  }
  return typeMap[type] || 'info'
}

// 类型标签翻译
const getTypeLabel = (type) => {
  const labelMap = {
    'BUSINESS': t('systemMgmt.notificationTemplate.typeBusiness'),
    'APPROVAL': t('systemMgmt.notificationTemplate.typeApproval'),
    'SYSTEM': t('systemMgmt.notificationTemplate.typeSystem')
  }
  return labelMap[type] || type
}

// 优先级标签样式
const getPriorityTagType = (priority) => {
  const priorityMap = {
    'HIGH': 'danger',
    'NORMAL': 'info',
    'LOW': 'success'
  }
  return priorityMap[priority] || 'info'
}

// 优先级标签翻译
const getPriorityLabel = (priority) => {
  const labelMap = {
    'HIGH': t('systemMgmt.notificationTemplate.priorityHigh'),
    'NORMAL': t('systemMgmt.notificationTemplate.priorityNormal'),
    'LOW': t('systemMgmt.notificationTemplate.priorityLow')
  }
  return labelMap[priority] || priority
}

// 业务类型标签
const getBizTypeLabel = (bizType) => {
  const labelMap = {
    'CONTRACT': t('systemMgmt.notificationTemplate.bizTypeContract'),
    'BILLING': t('systemMgmt.notificationTemplate.bizTypeBilling'),
    'RENOVATION': t('systemMgmt.notificationTemplate.bizTypeRenovation'),
    'INTENTION': t('systemMgmt.notificationTemplate.bizTypeIntention'),
    'WORK_ORDER': t('systemMgmt.notificationTemplate.bizTypeWorkOrder'),
    'TASK': t('systemMgmt.notificationTemplate.bizTypeTask')
  }
  return labelMap[bizType] || bizType
}

// 搜索
const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

// 重置
const handleReset = () => {
  queryParams.templateKey = ''
  queryParams.templateName = ''
  queryParams.type = null
  queryParams.bizType = null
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
  currentTemplate.value = getDefaultFormData()
  formMode.value = 'add'
  formDialogVisible.value = true
}

// 编辑
const handleEdit = (row) => {
  currentTemplate.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

// 删除
const handleDelete = (row) => {
  if (row.isSystem) {
    ElMessage.warning(t('systemMgmt.notificationTemplate.cannotDeleteSystem'))
    return
  }

  ElMessageBox.confirm(
    t('systemMgmt.notificationTemplate.deleteConfirm', { name: row.templateName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await notificationTemplateApi.delete(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchList()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Delete notification template failed:', error)
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
  }).catch(() => {})
}

// 切换状态
const handleToggleStatus = async (row) => {
  try {
    const response = await notificationTemplateApi.toggleStatus(row.id)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchList()
    } else {
      row.status = row.status === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = row.status === 1 ? 0 : 1
    console.error('Toggle notification template status failed:', error)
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
  templateKey: '',
  templateName: '',
  type: 'BUSINESS',
  titlePattern: '',
  contentPattern: '',
  linkPattern: '',
  recipientRoles: '',
  notifyCreator: false,
  priority: 'NORMAL',
  bizType: 'CONTRACT',
  channels: 'IN_APP',
  description: '',
  status: 1,
  sortOrder: 0
})

// 获取列表
const fetchList = async () => {
  loading.value = true
  try {
    const response = await notificationTemplateApi.getPage(queryParams)
    if (response.code === 200) {
      tableData.value = response.data?.records || []
      total.value = Number(response.data?.total) || 0
    } else {
      ElMessage.error(response.message || t('systemMgmt.notificationTemplate.fetchFailed'))
    }
  } catch (error) {
    console.error('Fetch notification template list failed:', error)
    ElMessage.error(t('systemMgmt.notificationTemplate.fetchFailed'))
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

.template-key {
  font-family: var(--font-mono, monospace);
  font-size: 12px;
  color: var(--text-secondary);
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
