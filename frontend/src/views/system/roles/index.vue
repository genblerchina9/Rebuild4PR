<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.role.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.role.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:role:add')"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.role.addRole') }}
        </el-button>
      </div>
    </div>

    <el-card class="search-card">
      <el-form :model="searchParams" :inline="true">
        <el-form-item :label="t('systemMgmt.role.roleName')">
          <el-input
            v-model="searchParams.roleName"
            :placeholder="t('systemMgmt.role.roleNamePlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.role.roleKey')">
          <el-input
            v-model="searchParams.roleKey"
            :placeholder="t('systemMgmt.role.roleKeyPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="searchParams.status"
            :placeholder="t('systemMgmt.role.statusPlaceholder')"
            clearable
          >
            <el-option :label="t('systemMgmt.common.statusNormal')" :value="1" />
            <el-option :label="t('systemMgmt.common.statusDisabled')" :value="0" />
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

    <el-card class="table-card">
      <div class="table-header">
        <h3 class="table-title">{{ t('systemMgmt.role.roleList') }}</h3>
        <div class="table-actions">
          <el-button
            type="danger"
            plain
            @click="handleBatchDelete"
            :disabled="!selectedRoles.length"
            v-if="hasPermission('system:role:remove')"
          >
            <Icon name="Trash2" :size="14" />
            {{ t('common.batchDelete') }}
          </el-button>
          <el-button
            type="success"
            plain
            @click="handleExport"
            v-if="hasPermission('system:role:export')"
          >
            <Icon name="Download" :size="14" />
            {{ t('common.export') }}
          </el-button>
        </div>
      </div>

      <el-table
        :data="roleList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        border
        class="data-table"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column
          prop="roleKey"
          :label="t('systemMgmt.role.roleKey')"
          width="120"
          sortable
          show-overflow-tooltip
        />
        <el-table-column
          prop="roleName"
          :label="t('systemMgmt.role.roleName')"
          width="150"
          sortable
          show-overflow-tooltip
        />
        <el-table-column prop="roleSort" :label="t('systemMgmt.role.roleSort')" width="80" align="center" sortable />
        <el-table-column prop="remark" :label="t('systemMgmt.role.roleDesc')" show-overflow-tooltip />
        <el-table-column prop="status" :label="t('common.status')" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('system:role:edit')"
              @change="handleToggleStatus(row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" :label="t('common.createTime')" width="180" sortable />
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('system:role:edit')">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="permissions" v-if="hasPermission('system:role:permissions')">
                      <Icon name="Key" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.role.permAssign') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="dataScope" v-if="hasPermission('system:role:dataScope')">
                      <Icon name="Lock" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.role.dataScope') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" v-if="hasPermission('system:role:remove')">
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

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="searchParams.pageNum"
          v-model:page-size="searchParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <RoleForm
      v-model:visible="formDialogVisible"
      :role="currentRole"
      :mode="formMode"
      @success="handleFormSuccess"
    />

    <PermissionAssign
      v-model:visible="permissionDialogVisible"
      :role="currentRole"
      @success="handlePermissionSuccess"
    />

    <DataScopeAssign
      v-model:visible="dataScopeDialogVisible"
      :role="currentRole"
      @success="handleDataScopeSuccess"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox, ElLoading } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { roleApi } from '@/api/system/role'
import { useUserStore } from '@/stores/user'
import RoleForm from './components/RoleForm.vue'
import PermissionAssign from './components/PermissionAssign.vue'
import DataScopeAssign from './components/DataScopeAssign.vue'

const { t } = useI18n()
const userStore = useUserStore()

const loading = ref(false)
const roleList = ref([])
const selectedRoles = ref([])
const total = ref(0)
const formDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const dataScopeDialogVisible = ref(false)
const currentRole = ref(null)
const formMode = ref('add')

const searchParams = reactive({
  pageNum: 1,
  pageSize: 20,
  roleName: '',
  roleKey: '',
  status: ''
})

const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

const fetchRoles = async () => {
  loading.value = true
  try {
    const response = await roleApi.getRoleList(searchParams)
    if (response.code === 200) {
      roleList.value = response.data.rows || []
      total.value = Number(response.data.total) || 0
    } else {
      ElMessage.error(response.message || t('systemMgmt.role.fetchFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch role list:', error)
    ElMessage.error(t('systemMgmt.role.fetchFailed'))
  } finally {
    loading.value = false
  }
}

const handleCommand = (command, row) => {
  switch (command) {
    case 'permissions':
      handlePermissions(row)
      break
    case 'dataScope':
      handleDataScope(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

const handleSearch = () => {
  searchParams.pageNum = 1
  fetchRoles()
}

const handleReset = () => {
  searchParams.pageNum = 1
  searchParams.roleName = ''
  searchParams.roleKey = ''
  searchParams.status = ''
  fetchRoles()
}

const handleSizeChange = (val) => {
  searchParams.pageSize = val
  fetchRoles()
}

const handleCurrentChange = (val) => {
  searchParams.pageNum = val
  fetchRoles()
}

const handleSelectionChange = (selection) => {
  selectedRoles.value = selection
}

const handleAdd = () => {
  currentRole.value = null
  formMode.value = 'add'
  formDialogVisible.value = true
}

const handleEdit = (row) => {
  currentRole.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.role.deleteConfirmIrreversible', { name: row.roleName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await roleApi.deleteRole(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchRoles()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Failed to delete role:', error)
      ElMessage.error(t('common.deleteFailed'))
    }
  })
}

const handleBatchDelete = () => {
  const roleIds = selectedRoles.value.map(role => role.id)
  ElMessageBox.confirm(
    t('systemMgmt.role.batchDeleteConfirm', { count: roleIds.length }),
    t('systemMgmt.role.batchDeleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await roleApi.batchDeleteRoles(roleIds)
      if (response.code === 200) {
        ElMessage.success(t('systemMgmt.role.batchDeleteSuccess'))
        selectedRoles.value = []
        fetchRoles()
      } else {
        ElMessage.error(response.message || t('systemMgmt.role.batchDeleteFailed'))
      }
    } catch (error) {
      console.error('Failed to batch delete:', error)
      ElMessage.error(t('systemMgmt.role.batchDeleteFailed'))
    }
  })
}

const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? t('systemMgmt.common.enable') : t('systemMgmt.common.disable')

  try {
    const response = await roleApi.updateRoleStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchRoles()
    } else {
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = newStatus === 1 ? 0 : 1
    console.error('Failed to toggle role status:', error)
    ElMessage.error(t('common.operationFailed'))
  }
}

const handlePermissions = (row) => {
  currentRole.value = { ...row }
  permissionDialogVisible.value = true
}

const handleDataScope = (row) => {
  currentRole.value = { ...row }
  dataScopeDialogVisible.value = true
}

const handleExport = async () => {
  const loading = ElLoading.service({
    lock: true,
    text: t('systemMgmt.role.exportLoading'),
    background: 'rgba(0, 0, 0, 0.7)'
  })

  try {
    const params = { ...searchParams }
    delete params.pageNum
    delete params.pageSize

    const response = await roleApi.exportRoles(params)
    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `role_data_${new Date().toISOString().slice(0, 10)}.xlsx`
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)

    ElMessage.success(t('common.operationSuccess'))
  } catch (error) {
    console.error('Failed to export roles:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    loading.close()
  }
}

const handleFormSuccess = () => {
  formDialogVisible.value = false
  fetchRoles()
}

const handlePermissionSuccess = () => {
  permissionDialogVisible.value = false
  fetchRoles()
}

const handleDataScopeSuccess = () => {
  dataScopeDialogVisible.value = false
  fetchRoles()
}

onMounted(() => {
  fetchRoles()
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

.table-actions {
  display: flex;
  gap: var(--space-xs);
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
