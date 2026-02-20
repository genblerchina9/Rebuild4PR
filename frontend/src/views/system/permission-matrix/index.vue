<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.permMatrix.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.permMatrix.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button @click="handleRefresh">
          <Icon name="RefreshCw" :size="16" />
          {{ t('common.refresh') }}
        </el-button>
      </div>
    </div>

    <el-card class="config-card">
      <el-row :gutter="20" class="config-row">
        <el-col :span="6">
          <el-form-item :label="t('systemMgmt.permMatrix.resourceType')">
            <el-select
              v-model="selectedResourceType"
              :placeholder="t('systemMgmt.permMatrix.resourceTypePlaceholder')"
              @change="handleResourceTypeChange"
              style="width: 100%"
              value-key="value">
              <el-option
                v-for="type in resourceTypes"
                :key="type.value"
                :label="type.label"
                :value="type.value">
                <Icon :name="type.icon" :size="16" style="margin-right: 8px" />
                {{ type.label }}
              </el-option>
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="6">
          <el-form-item :label="t('systemMgmt.permMatrix.permSubject')">
            <el-select
              v-model="selectedSubjectType"
              :placeholder="t('systemMgmt.permMatrix.permSubjectPlaceholder')"
              @change="handleSubjectTypeChange"
              style="width: 100%">
              <el-option :label="t('systemMgmt.permMatrix.userPerm')" value="USER" />
              <el-option :label="t('systemMgmt.permMatrix.rolePerm')" value="ROLE" />
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="8">
          <el-form-item :label="t('systemMgmt.permMatrix.selectUserRole')">
            <el-select
              v-model="selectedSubjectId"
              :placeholder="t('systemMgmt.permMatrix.selectUserRolePlaceholder')"
              filterable
              style="width: 100%"
              :disabled="!selectedSubjectType"
              value-key="value">
              <el-option
                v-for="item in subjectOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value">
                <Icon :name="selectedSubjectType === 'USER' ? 'User' : 'Users'" :size="16" style="margin-right: 8px" />
                {{ item.label }}
              </el-option>
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="4">
          <el-form-item>
            <el-button
              type="primary"
              @click="loadPermissionMatrix"
              :disabled="!selectedResourceType || !selectedSubjectId"
              :loading="loading">
              {{ t('systemMgmt.permMatrix.loadMatrix') }}
            </el-button>
          </el-form-item>
        </el-col>
      </el-row>
    </el-card>

    <el-card v-if="permissionMatrixData.length > 0" class="matrix-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            {{ selectedResourceTypeLabel }} - {{ selectedSubjectTypeLabel }}
          </span>
          <div class="header-actions">
            <el-button @click="handleResetPermission">{{ t('systemMgmt.permMatrix.resetPerm') }}</el-button>
            <el-button type="primary" @click="handleSavePermission" :loading="saving">
              <Icon name="Check" :size="16" />
              {{ t('systemMgmt.permMatrix.savePermConfig') }}
            </el-button>
          </div>
        </div>
      </template>

      <div class="matrix-table-container">
        <el-table
          :data="permissionMatrixData"
          border
          style="width: 100%"
          :max-height="500">
          <el-table-column prop="operationName" :label="t('systemMgmt.permMatrix.operationType')" width="120" fixed="left">
            <template #default="{ row }">
              <div class="operation-cell">
                <Icon :name="row.operationIcon" :size="16" />
                <span>{{ row.operationName }}</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column
            v-for="scope in permissionScopes"
            :key="scope.value"
            :label="scope.label"
            :width="150">
            <template #header>
              <div class="scope-header">
                <Icon :name="scope.icon" :size="16" />
                <span>{{ scope.label }}</span>
                <el-tooltip :content="scope.description" placement="top">
                  <Icon name="Info" :size="14" class="info-icon" />
                </el-tooltip>
              </div>
            </template>

            <template #default="{ row }">
              <el-checkbox
                v-model="row.permissions[scope.value]"
                @change="handlePermissionChange(row, scope.value)"
                :disabled="row.readOnly && scope.value === 1">
                <span class="permission-text">{{ getPermissionText(row.permissions[scope.value]) }}</span>
              </el-checkbox>

              <div v-if="row.permissions[scope.value] && scope.value === 2" class="custom-config">
                <el-button
                  size="small"
                  link
                  type="primary"
                  @click="handleCustomConfig(row, scope.value)">
                  <Icon name="Settings" :size="14" />
                  {{ t('systemMgmt.permMatrix.customConfigBtn') }}
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>

    <el-card v-if="permissionMatrixData.length > 0" class="preview-card">
      <template #header>
        <span class="card-title">{{ t('systemMgmt.permMatrix.permPreview') }}</span>
      </template>

      <el-descriptions :column="3" border>
        <el-descriptions-item :label="t('systemMgmt.permMatrix.currentConfig')">
          {{ t('systemMgmt.permMatrix.configItemsCount', { configured: permissionSummary.configuredCount, total: permissionSummary.totalCount }) }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('systemMgmt.permMatrix.permRange')">
          <el-tag
            v-for="scope in configuredScopes"
            :key="scope.value"
            size="small"
            class="scope-tag">
            {{ scope.label }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('systemMgmt.permMatrix.lastUpdate')">
          {{ lastUpdateTime || t('systemMgmt.permMatrix.noData') }}
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-dialog
      v-model="customConfigDialog.visible"
      :title="t('systemMgmt.permMatrix.customPermConfig')"
      width="600px"
      :before-close="handleCustomConfigClose">
      <div class="custom-config-content">
        <el-form :model="customConfigDialog.form" label-width="120px">
          <el-form-item :label="t('systemMgmt.permMatrix.operationType')">
            <span>{{ customConfigDialog.currentRow?.operationName }}</span>
          </el-form-item>

          <el-form-item :label="t('systemMgmt.permMatrix.permExpression')">
            <el-input
              v-model="customConfigDialog.form.sqlCondition"
              type="textarea"
              :rows="4"
              :placeholder="t('systemMgmt.permMatrix.sqlPlaceholder')" />
          </el-form-item>

          <el-form-item :label="t('systemMgmt.permMatrix.configDesc')">
            <el-input
              v-model="customConfigDialog.form.description"
              :placeholder="t('common.inputPlaceholder')" />
          </el-form-item>
        </el-form>

        <div class="config-help">
          <el-alert
            :title="t('systemMgmt.permMatrix.configHelpTitle')"
            type="info"
            :closable="false"
            show-icon>
            <p>{{ t('systemMgmt.permMatrix.configHelpLine1') }}</p>
            <p>{{ t('systemMgmt.permMatrix.configHelpLine2') }}</p>
            <p>{{ t('systemMgmt.permMatrix.configHelpLine3') }}</p>
          </el-alert>
        </div>
      </div>

      <template #footer>
        <el-button @click="customConfigDialog.visible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSaveCustomConfig">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import * as permissionMatrixApi from '@/api/permissionMatrix'
import request from '@/utils/request'

const { t } = useI18n()

const loading = ref(false)
const saving = ref(false)
const selectedResourceType = ref('')
const selectedSubjectType = ref('')
const selectedSubjectId = ref('')
const resourceTypes = ref([])
const subjectOptions = ref([])
const permissionMatrixData = ref([])
const lastUpdateTime = ref('')

const customConfigDialog = reactive({
  visible: false,
  currentRow: null,
  form: {
    sqlCondition: '',
    description: ''
  }
})

const permissionScopes = computed(() => [
  {
    value: 1,
    label: t('systemMgmt.permMatrix.scopeAll'),
    icon: 'Monitor',
    description: t('systemMgmt.permMatrix.scopeAllDesc')
  },
  {
    value: 2,
    label: t('systemMgmt.permMatrix.scopeCustom'),
    icon: 'Settings',
    description: t('systemMgmt.permMatrix.scopeCustomDesc')
  },
  {
    value: 3,
    label: t('systemMgmt.permMatrix.scopeDept'),
    icon: 'Building2',
    description: t('systemMgmt.permMatrix.scopeDeptDesc')
  },
  {
    value: 4,
    label: t('systemMgmt.permMatrix.scopeDeptAndChild'),
    icon: 'GitBranch',
    description: t('systemMgmt.permMatrix.scopeDeptAndChildDesc')
  },
  {
    value: 5,
    label: t('systemMgmt.permMatrix.scopeSelf'),
    icon: 'User',
    description: t('systemMgmt.permMatrix.scopeSelfDesc')
  }
])

const selectedResourceTypeLabel = computed(() => {
  const type = resourceTypes.value.find(t => t.value === selectedResourceType.value)
  return type ? type.label : ''
})

const selectedSubjectTypeLabel = computed(() => {
  return selectedSubjectType.value === 'USER' ? t('systemMgmt.permMatrix.userLabel') : t('systemMgmt.permMatrix.roleLabel')
})

const permissionSummary = computed(() => {
  let configuredCount = 0
  let totalCount = 0

  permissionMatrixData.value.forEach(row => {
    Object.values(row.permissions).forEach(permission => {
      totalCount++
      if (permission) configuredCount++
    })
  })

  return { configuredCount, totalCount }
})

const configuredScopes = computed(() => {
  const scopes = new Set()
  permissionMatrixData.value.forEach(row => {
    Object.entries(row.permissions).forEach(([scopeValue, hasPermission]) => {
      if (hasPermission) {
        scopes.add(parseInt(scopeValue))
      }
    })
  })
  return permissionScopes.value.filter(scope => scopes.has(scope.value))
})

const handleRefresh = async () => {
  await loadResourceTypes()
  if (selectedResourceType.value && selectedSubjectType.value && selectedSubjectId.value) {
    await loadPermissionMatrix()
  }
}

const handleResourceTypeChange = () => {
  selectedSubjectId.value = ''
  permissionMatrixData.value = []
  if (selectedResourceType.value && selectedSubjectType.value) {
    loadSubjectOptions()
  }
}

const handleSubjectTypeChange = () => {
  selectedSubjectId.value = ''
  permissionMatrixData.value = []
  if (selectedResourceType.value && selectedSubjectType.value) {
    loadSubjectOptions()
  }
}

const handlePermissionChange = (row, scopeValue) => {
  if (scopeValue === 2 && row.permissions[2]) {
    Object.keys(row.permissions).forEach(key => {
      if (key !== '2') {
        row.permissions[key] = false
      }
    })
  } else if (scopeValue !== 2 && row.permissions[scopeValue]) {
    row.permissions[2] = false
  }
}

const handleCustomConfig = (row, scopeValue) => {
  customConfigDialog.currentRow = row
  customConfigDialog.form.sqlCondition = row.customConfig?.sqlCondition || ''
  customConfigDialog.form.description = row.customConfig?.description || ''
  customConfigDialog.visible = true
}

const handleCustomConfigClose = () => {
  customConfigDialog.visible = false
  customConfigDialog.currentRow = null
  customConfigDialog.form = { sqlCondition: '', description: '' }
}

const handleSaveCustomConfig = () => {
  if (!customConfigDialog.form.sqlCondition.trim()) {
    ElMessage.warning(t('systemMgmt.permMatrix.sqlExpressionRequired'))
    return
  }

  customConfigDialog.currentRow.customConfig = {
    sqlCondition: customConfigDialog.form.sqlCondition,
    description: customConfigDialog.form.description
  }

  customConfigDialog.visible = false
  ElMessage.success(t('systemMgmt.permMatrix.customConfigSaved'))
}

const handleResetPermission = async () => {
  try {
    await ElMessageBox.confirm(
      t('systemMgmt.permMatrix.resetConfirm'),
      t('systemMgmt.permMatrix.resetTitle'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    )

    permissionMatrixData.value.forEach(row => {
      Object.keys(row.permissions).forEach(key => {
        row.permissions[key] = false
      })
      row.customConfig = null
    })

    ElMessage.success(t('systemMgmt.permMatrix.permResetSuccess'))
  } catch {
    // user cancelled
  }
}

const handleSavePermission = async () => {
  saving.value = true
  try {
    const permissionData = permissionMatrixData.value.map(row => ({
      operationType: row.operationType,
      permissions: row.permissions,
      customConfig: row.customConfig
    }))

    await permissionMatrixApi.savePermissionConfig({
      resourceType: selectedResourceType.value,
      subjectType: selectedSubjectType.value,
      subjectId: selectedSubjectId.value,
      permissions: permissionData
    })

    lastUpdateTime.value = new Date().toLocaleString()
    ElMessage.success(t('systemMgmt.permMatrix.permSaveSuccess'))
  } catch (error) {
    ElMessage.error(t('systemMgmt.permMatrix.saveFailed') + ': ' + (error.message || ''))
  } finally {
    saving.value = false
  }
}

const getPermissionText = (hasPermission) => {
  return hasPermission ? t('systemMgmt.permMatrix.authorized') : t('systemMgmt.permMatrix.unauthorized')
}

const loadResourceTypes = async () => {
  try {
    const response = await permissionMatrixApi.getResourceTypes()

    if (response && response.data) {
      resourceTypes.value = response.data.map(type => ({
        value: type,
        label: getResourceTypeLabel(type),
        icon: getResourceTypeIcon(type)
      }))

      if (resourceTypes.value.length > 0 && !selectedResourceType.value) {
        selectedResourceType.value = resourceTypes.value[0].value
      }
    } else {
      ElMessage.warning(t('systemMgmt.permMatrix.resourceTypeEmpty'))
    }
  } catch (error) {
    console.error('Failed to load resource types:', error)
    ElMessage.error(t('systemMgmt.permMatrix.loadResourceTypesFailed') + ': ' + (error.message || ''))
  }
}

const loadSubjectOptions = async () => {
  try {
    const url = selectedSubjectType.value === 'USER'
      ? 'user/list'
      : 'role/list'

    const response = await request.get(url)

    const data = response.data.records || response.data || []

    subjectOptions.value = data.map(item => {
      if (selectedSubjectType.value === 'USER') {
        return {
          value: item.id,
          label: item.realname || item.username,
          username: item.username,
          realname: item.realname,
          email: item.email
        }
      } else {
        return {
          value: item.id,
          label: item.roleName,
          roleKey: item.roleKey,
          roleName: item.roleName
        }
      }
    })
  } catch (error) {
    console.error('Failed to load subject options:', error)
    ElMessage.error(t('systemMgmt.permMatrix.loadSubjectOptionsFailed') + ': ' + (error.message || ''))
  }
}

const loadPermissionMatrix = async () => {
  loading.value = true
  try {
    let response
    if (selectedSubjectType.value === 'USER') {
      response = await permissionMatrixApi.getUserPermissionMatrix(selectedSubjectId.value, selectedResourceType.value)
    } else {
      response = await permissionMatrixApi.getRolePermissionMatrix(selectedSubjectId.value, selectedResourceType.value)
    }

    const operations = ['READ', 'CREATE', 'UPDATE', 'DELETE']
    permissionMatrixData.value = operations.map(operation => ({
      operationType: operation,
      operationName: getOperationLabel(operation),
      operationIcon: getOperationIcon(operation),
      permissions: {
        '1': false,
        '2': false,
        '3': false,
        '4': false,
        '5': false
      },
      customConfig: null,
      readOnly: operation === 'READ'
    }))

    if (response && response.data && response.data.permissions) {
      response.data.permissions.forEach(permission => {
        const row = permissionMatrixData.value.find(r => r.operationType === permission.operationType)
        if (row) {
          row.permissions = { ...row.permissions, ...permission.permissions }
          row.customConfig = permission.customConfig
        }
      })
    }

    ElMessage.success(t('systemMgmt.permMatrix.permLoadSuccess'))
  } catch (error) {
    console.error('Failed to load permission matrix:', error)
    ElMessage.error(t('systemMgmt.permMatrix.loadFailed') + ': ' + (error.message || ''))
  } finally {
    loading.value = false
  }
}

const getResourceTypeLabel = (type) => {
  const labels = {
    'DEPT': t('systemMgmt.permMatrix.deptData'),
    'ASSET': t('systemMgmt.permMatrix.assetData'),
    'MERCHANT': t('systemMgmt.permMatrix.merchantData')
  }
  return labels[type] || type
}

const getResourceTypeIcon = (type) => {
  const icons = {
    'DEPT': 'Building2',
    'ASSET': 'Home',
    'MERCHANT': 'ShoppingBag'
  }
  return icons[type] || 'Settings'
}

const getOperationLabel = (operation) => {
  const labels = {
    'READ': t('systemMgmt.permMatrix.opView'),
    'CREATE': t('systemMgmt.permMatrix.opAdd'),
    'UPDATE': t('systemMgmt.permMatrix.opEdit'),
    'DELETE': t('systemMgmt.permMatrix.opDelete')
  }
  return labels[operation] || operation
}

const getOperationIcon = (operation) => {
  const icons = {
    'READ': 'Eye',
    'CREATE': 'PlusCircle',
    'UPDATE': 'Edit',
    'DELETE': 'Trash2'
  }
  return icons[operation] || 'Eye'
}

onMounted(() => {
  loadResourceTypes()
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

.config-card {
  margin-bottom: var(--space-md);
}

.config-row {
  margin-top: var(--space-md);
}

.matrix-card {
  margin-bottom: var(--space-md);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium);
  color: var(--text-primary);
}

.header-actions {
  display: flex;
  gap: var(--space-sm);
}

.matrix-table-container {
  margin-top: var(--space-md);
}

.operation-cell {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
}

.scope-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-xs);

  .info-icon {
    color: var(--text-secondary);
    cursor: help;
  }
}

.permission-text {
  font-size: var(--font-size-secondary);
  color: var(--text-regular);
}

.custom-config {
  margin-top: var(--space-xs);
}

.preview-card {
  margin-bottom: var(--space-md);
}

.scope-tag {
  margin-right: var(--space-sm);
}

.custom-config-content {
  max-height: 400px;
  overflow-y: auto;
}

.config-help {
  margin-top: var(--space-md);

  p {
    margin: 4px 0;
    font-size: var(--font-size-secondary);
    color: var(--text-regular);
  }
}

@media (max-width: 1200px) {
  .config-row :deep(.el-col) {
    margin-bottom: var(--space-md);
  }
}
</style>
