<template>
  <div class="user-management">
    <div class="page-header">
      <h2>{{ t('systemMgmt.user.title') }}</h2>
      <p>{{ t('systemMgmt.user.subtitle') }}</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <el-button type="primary" @click="handleAdd" v-if="hasPermission('system:user:add')">
          <el-icon><Plus /></el-icon>
          {{ t('systemMgmt.user.addUser') }}
        </el-button>
        <el-button
          type="danger"
          @click="handleBatchDelete"
          :disabled="!selectedUsers.length"
          v-if="hasPermission('system:user:remove')"
        >
          <el-icon><Delete /></el-icon>
          {{ t('common.batchDelete') }}
        </el-button>
        <el-button type="success" @click="handleExport" v-if="hasPermission('system:user:export')">
          <el-icon><Download /></el-icon>
          {{ t('systemMgmt.user.batchExport') }}
        </el-button>
        <el-button type="info" @click="handleImport" v-if="hasPermission('system:user:import')">
          <el-icon><Upload /></el-icon>
          {{ t('systemMgmt.user.batchImport') }}
        </el-button>
        <div class="search-box">
          <el-input
            v-model="searchParams.username"
            :placeholder="t('systemMgmt.user.usernamePlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-input>
          <el-input
            v-model="searchParams.realname"
            :placeholder="t('systemMgmt.user.realnamePlaceholder')"
            clearable
            @keyup.enter="handleSearch"
            style="width: 120px;"
          />
          <el-select
            v-model="searchParams.status"
            :placeholder="t('common.status')"
            clearable
            style="width: 100px;"
          >
            <el-option :label="t('systemMgmt.common.statusNormal')" value="1" />
            <el-option :label="t('systemMgmt.common.statusDisabled')" value="0" />
          </el-select>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon>
            {{ t('common.reset') }}
          </el-button>
        </div>
      </div>

      <el-table
        :data="userList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        stripe
        height="calc(100vh - 280px)"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="username" :label="t('systemMgmt.user.username')" width="120" sortable show-overflow-tooltip />
        <el-table-column prop="userCode" :label="t('systemMgmt.user.userCode')" width="130" show-overflow-tooltip />
        <el-table-column prop="realname" :label="t('systemMgmt.user.realname')" width="120" sortable show-overflow-tooltip />
        <el-table-column prop="email" :label="t('common.email')" width="180" show-overflow-tooltip />
        <el-table-column prop="phone" :label="t('common.phone')" width="120" show-overflow-tooltip />
        <el-table-column prop="deptName" :label="t('systemMgmt.user.deptName')" width="120" show-overflow-tooltip />
        <el-table-column prop="status" :label="t('common.status')" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('system:user:edit')"
              @change="handleToggleStatus(row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" :label="t('common.createTime')" width="180" sortable />
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('system:user:edit')">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="assignRoles" v-if="hasPermission('system:user:role')">
                      <Icon name="Users" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.user.roleAssign') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="resetPassword" v-if="hasPermission('system:user:resetPwd')">
                      <Icon name="Key" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.user.resetPassword') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" v-if="hasPermission('system:user:remove')">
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

      <div class="pagination">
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
    </div>

    <UserForm
      v-model:visible="formDialogVisible"
      :user="currentUser"
      :mode="formMode"
      @success="handleFormSuccess"
    />

    <RoleAssign
      v-model:visible="roleDialogVisible"
      :user="currentUser"
      @success="handleRoleAssignSuccess"
    />

    <ImportDialog
      v-model:visible="importDialogVisible"
      @success="handleImportSuccess"
    />

    <ExportDialog
      v-model:visible="exportDialogVisible"
      :search-params="searchParams"
      :current-count="total"
      :total-count="totalCount"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox, ElLoading } from 'element-plus'
import { useRouter } from 'vue-router'
import {
  Plus,
  Delete,
  Edit,
  Search,
  Refresh,
  Download,
  Upload,
  User,
  UserFilled,
  Key
} from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { userApi } from '@/api/system/user'
import { useUserStore } from '@/stores/user'
import UserForm from './components/UserForm.vue'
import RoleAssign from './components/RoleAssign.vue'
import ImportDialog from './components/ImportDialog.vue'
import ExportDialog from './components/ExportDialog.vue'

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const userList = ref([])
const selectedUsers = ref([])
const total = ref(0)
const totalCount = ref(0)
const formDialogVisible = ref(false)
const roleDialogVisible = ref(false)
const importDialogVisible = ref(false)
const exportDialogVisible = ref(false)
const currentUser = ref(null)
const formMode = ref('add')

const searchParams = reactive({
  pageNum: 1,
  pageSize: 20,
  username: '',
  realname: '',
  status: ''
})

const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

const fetchUsers = async () => {
  loading.value = true
  try {
    const response = await userApi.getUserList(searchParams)
    if (response.code === 200) {
      userList.value = response.data.rows || []
      total.value = Number(response.data.total) || 0
      await fetchTotalCount()
    } else {
      ElMessage.error(response.message || t('systemMgmt.user.fetchFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch user list:', error)
    ElMessage.error(t('systemMgmt.user.fetchFailed'))
  } finally {
    loading.value = false
  }
}

const fetchTotalCount = async () => {
  try {
    const response = await userApi.getUserList({ pageSize: 1 })
    if (response.code === 200) {
      totalCount.value = response.data.total || 0
    }
  } catch (error) {
    console.error('Failed to fetch total count:', error)
  }
}

const handleSearch = () => {
  searchParams.pageNum = 1
  fetchUsers()
}

const handleReset = () => {
  searchParams.pageNum = 1
  searchParams.username = ''
  searchParams.realname = ''
  searchParams.status = ''
  fetchUsers()
}

const handleSizeChange = (val) => {
  searchParams.pageSize = val
  fetchUsers()
}

const handleCurrentChange = (val) => {
  searchParams.pageNum = val
  fetchUsers()
}

const handleSelectionChange = (selection) => {
  selectedUsers.value = selection
}

const handleAdd = () => {
  currentUser.value = null
  formMode.value = 'add'
  formDialogVisible.value = true
}

const handleEdit = (row) => {
  currentUser.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.user.deleteConfirmIrreversible', { name: row.realname }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await userApi.deleteUser(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchUsers()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Failed to delete user:', error)
      ElMessage.error(t('common.deleteFailed'))
    }
  })
}

const handleBatchDelete = () => {
  const userIds = selectedUsers.value.map(user => user.id)
  ElMessageBox.confirm(
    t('systemMgmt.user.batchDeleteConfirmIrreversible', { count: userIds.length }),
    t('systemMgmt.user.batchDeleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await userApi.batchDeleteUsers(userIds)
      if (response.code === 200) {
        ElMessage.success(t('systemMgmt.user.batchDeleteSuccess'))
        selectedUsers.value = []
        fetchUsers()
      } else {
        ElMessage.error(response.message || t('systemMgmt.user.batchDeleteFailed'))
      }
    } catch (error) {
      console.error('Failed to batch delete:', error)
      ElMessage.error(t('systemMgmt.user.batchDeleteFailed'))
    }
  })
}

const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? t('systemMgmt.common.enable') : t('systemMgmt.common.disable')

  try {
    const response = await userApi.updateUserStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchUsers()
    } else {
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = newStatus === 1 ? 0 : 1
    console.error('Failed to toggle user status:', error)
    ElMessage.error(t('common.operationFailed'))
  }
}

const handleAssignRoles = (row) => {
  currentUser.value = { ...row }
  roleDialogVisible.value = true
}

const handleResetPassword = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.user.resetPasswordConfirm', { name: row.realname }),
    t('systemMgmt.user.resetPasswordTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await userApi.resetPassword({
        userId: row.id,
        newPassword: 'Mall@2024'
      })
      if (response.code === 200) {
        ElMessage.success(t('systemMgmt.user.resetPasswordSuccessWithPwd', { pwd: 'Mall@2024' }))
      } else {
        ElMessage.error(response.message || t('systemMgmt.user.resetPasswordFailed'))
      }
    } catch (error) {
      console.error('Failed to reset password:', error)
      ElMessage.error(t('systemMgmt.user.resetPasswordFailed'))
    }
  })
}

const handleCommand = (command, row) => {
  switch (command) {
    case 'assignRoles':
      handleAssignRoles(row)
      break
    case 'resetPassword':
      handleResetPassword(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

const handleExport = () => {
  exportDialogVisible.value = true
}

const handleImport = () => {
  importDialogVisible.value = true
}

const handleImportSuccess = () => {
  importDialogVisible.value = false
  fetchUsers()
}

const exportUsers = async () => {
  const loading = ElLoading.service({
    lock: true,
    text: t('systemMgmt.user.exportLoading'),
    background: 'rgba(0, 0, 0, 0.7)'
  })

  try {
    const params = { ...searchParams }
    delete params.pageNum
    delete params.pageSize

    const response = await userApi.exportUsers(params)
    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `user_data_${new Date().toISOString().slice(0, 10)}.xlsx`
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)

    ElMessage.success(t('systemMgmt.user.exportSuccess'))
  } catch (error) {
    console.error('Failed to export users:', error)
    ElMessage.error(t('systemMgmt.user.exportFailed'))
  } finally {
    loading.close()
  }
}

const handleFormSuccess = () => {
  formDialogVisible.value = false
  fetchUsers()
}

const handleRoleAssignSuccess = () => {
  roleDialogVisible.value = false
  fetchUsers()
}

onMounted(() => {
  fetchUsers()
})
</script>

<style lang="scss" scoped>
.user-management {
  padding: 20px;
  min-height: calc(100vh - 84px);

  .page-header {
    margin-bottom: 20px;

    h2 {
      margin: 0 0 8px 0;
      color: var(--text-primary);
      font-size: 20px;
      font-weight: 500;
    }

    p {
      margin: 0;
      color: var(--text-secondary);
      font-size: 14px;
    }
  }

  .content-card {
    background: var(--bg-card);
    border-radius: 8px;
    padding: 20px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
    min-height: calc(100vh - 200px);
  }

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    flex-wrap: wrap;
    gap: 16px;

    .search-box {
      display: flex;
      gap: 8px;
      align-items: center;
      flex-wrap: wrap;

      .el-input {
        width: 150px;
      }
    }
  }

  .pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 20px;
    padding-top: 16px;
    border-top: 1px solid var(--border-light);
  }
}

:deep(.el-table) {
  .el-table__header-wrapper {
    .el-table__header {
      background-color: var(--bg-muted);
    }
  }

  .el-table__row {
    &:hover {
      background-color: var(--bg-section);
    }
  }
}

:deep(.el-button--small) {
  padding: 5px 8px;
  font-size: 12px;
}

:deep(.el-switch) {
  .el-switch__core {
    border-color: var(--border-base);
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
