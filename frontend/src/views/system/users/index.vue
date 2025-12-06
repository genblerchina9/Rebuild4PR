<template>
  <div class="user-management">
    <div class="page-header">
      <h2>用户管理</h2>
      <p>管理系统用户账户信息</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <el-button type="primary" @click="handleAdd" v-if="hasPermission('system:user:add')">
          <el-icon><Plus /></el-icon>
          新增用户
        </el-button>
        <el-button
          type="danger"
          @click="handleBatchDelete"
          :disabled="!selectedUsers.length"
          v-if="hasPermission('system:user:remove')"
        >
          <el-icon><Delete /></el-icon>
          批量删除
        </el-button>
        <el-button type="success" @click="handleExport" v-if="hasPermission('system:user:export')">
          <el-icon><Download /></el-icon>
          批量导出
        </el-button>
        <el-button type="info" @click="handleImport" v-if="hasPermission('system:user:import')">
          <el-icon><Upload /></el-icon>
          批量导入
        </el-button>
        <div class="search-box">
          <el-input
            v-model="searchParams.username"
            placeholder="用户名"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-input>
          <el-input
            v-model="searchParams.realname"
            placeholder="姓名"
            clearable
            @keyup.enter="handleSearch"
            style="width: 120px;"
          />
          <el-select
            v-model="searchParams.status"
            placeholder="状态"
            clearable
            style="width: 100px;"
          >
            <el-option label="正常" value="1" />
            <el-option label="禁用" value="0" />
          </el-select>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon>
            重置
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
        <el-table-column prop="username" label="用户名" width="120" show-overflow-tooltip />
        <el-table-column prop="realname" label="姓名" width="120" show-overflow-tooltip />
        <el-table-column prop="email" label="邮箱" width="180" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="120" />
        <el-table-column prop="deptName" label="部门" width="120" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100" align="center">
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
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              @click="handleEdit(row)"
              v-if="hasPermission('system:user:edit')"
            >
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              type="success"
              size="small"
              @click="handleAssignRoles(row)"
              v-if="hasPermission('system:user:role')"
            >
              <el-icon><UserFilled /></el-icon>
              角色
            </el-button>
            <el-button
              type="warning"
              size="small"
              @click="handleResetPassword(row)"
              v-if="hasPermission('system:user:resetPwd')"
            >
              <el-icon><Key /></el-icon>
              重置密码
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click="handleDelete(row)"
              v-if="hasPermission('system:user:remove')"
            >
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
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

    <!-- 用户表单对话框 -->
    <UserForm
      v-model:visible="formDialogVisible"
      :user="currentUser"
      :mode="formMode"
      @success="handleFormSuccess"
    />

    <!-- 角色分配对话框 -->
    <RoleAssign
      v-model:visible="roleDialogVisible"
      :user="currentUser"
      @success="handleRoleAssignSuccess"
    />

    <!-- 批量导入对话框 -->
    <ImportDialog
      v-model:visible="importDialogVisible"
      @success="handleImportSuccess"
    />

    <!-- 批量导出对话框 -->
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
import { userApi } from '@/api/system/user'
import { useUserStore } from '@/stores/user'
import UserForm from './components/UserForm.vue'
import RoleAssign from './components/RoleAssign.vue'
import ImportDialog from './components/ImportDialog.vue'
import ExportDialog from './components/ExportDialog.vue'

const router = useRouter()
const userStore = useUserStore()

// 响应式数据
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

// 搜索参数
const searchParams = reactive({
  pageNum: 1,
  pageSize: 20,
  username: '',
  realname: '',
  status: ''
})

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 获取用户列表
const fetchUsers = async () => {
  loading.value = true
  try {
    const response = await userApi.getUserList(searchParams)
    if (response.code === 200) {
      userList.value = response.data.rows || []
      total.value = response.data.total || 0
      // 同时获取总用户数用于导出
      await fetchTotalCount()
    } else {
      ElMessage.error(response.message || '获取用户列表失败')
    }
  } catch (error) {
    console.error('获取用户列表失败:', error)
    ElMessage.error('获取用户列表失败')
  } finally {
    loading.value = false
  }
}

// 获取总用户数
const fetchTotalCount = async () => {
  try {
    const response = await userApi.getUserList({ pageSize: 1 })
    if (response.code === 200) {
      totalCount.value = response.data.total || 0
    }
  } catch (error) {
    console.error('获取总用户数失败:', error)
  }
}

// 搜索
const handleSearch = () => {
  searchParams.pageNum = 1
  fetchUsers()
}

// 重置搜索
const handleReset = () => {
  searchParams.pageNum = 1
  searchParams.username = ''
  searchParams.realname = ''
  searchParams.status = ''
  fetchUsers()
}

// 分页大小改变
const handleSizeChange = (val) => {
  searchParams.pageSize = val
  fetchUsers()
}

// 当前页改变
const handleCurrentChange = (val) => {
  searchParams.pageNum = val
  fetchUsers()
}

// 选择改变
const handleSelectionChange = (selection) => {
  selectedUsers.value = selection
}

// 新增用户
const handleAdd = () => {
  currentUser.value = null
  formMode.value = 'add'
  formDialogVisible.value = true
}

// 编辑用户
const handleEdit = (row) => {
  currentUser.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

// 删除用户
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除用户 "${row.realname}" 吗？此操作不可恢复！`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await userApi.deleteUser(row.id)
      if (response.code === 200) {
        ElMessage.success('删除成功')
        fetchUsers()
      } else {
        ElMessage.error(response.message || '删除失败')
      }
    } catch (error) {
      console.error('删除用户失败:', error)
      ElMessage.error('删除失败')
    }
  })
}

// 批量删除用户
const handleBatchDelete = () => {
  const userIds = selectedUsers.value.map(user => user.id)
  ElMessageBox.confirm(
    `确定要删除选中的 ${userIds.length} 个用户吗？此操作不可恢复！`,
    '批量删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await userApi.batchDeleteUsers(userIds)
      if (response.code === 200) {
        ElMessage.success('批量删除成功')
        selectedUsers.value = []
        fetchUsers()
      } else {
        ElMessage.error(response.message || '批量删除失败')
      }
    } catch (error) {
      console.error('批量删除失败:', error)
      ElMessage.error('批量删除失败')
    }
  })
}

// 切换用户状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '启用' : '禁用'

  try {
    const response = await userApi.updateUserStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(`${action}成功`)
      fetchUsers()
    } else {
      // 恢复原状态
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || `${action}失败`)
    }
  } catch (error) {
    // 恢复原状态
    row.status = newStatus === 1 ? 0 : 1
    console.error(`${action}用户失败:`, error)
    ElMessage.error(`${action}失败`)
  }
}

// 分配角色
const handleAssignRoles = (row) => {
  currentUser.value = { ...row }
  roleDialogVisible.value = true
}

// 重置密码
const handleResetPassword = (row) => {
  ElMessageBox.confirm(
    `确定要重置用户 "${row.realname}" 的密码吗？新密码将被设置为系统默认密码。`,
    '重置密码确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await userApi.resetPassword({
        userId: row.id,
        newPassword: 'Mall@2024' // 可以在后端配置默认密码
      })
      if (response.code === 200) {
        ElMessage.success('密码重置成功，新密码为: Mall@2024')
      } else {
        ElMessage.error(response.message || '密码重置失败')
      }
    } catch (error) {
      console.error('重置密码失败:', error)
      ElMessage.error('密码重置失败')
    }
  })
}

// 批量导出用户
const handleExport = () => {
  exportDialogVisible.value = true
}

// 批量导入用户
const handleImport = () => {
  importDialogVisible.value = true
}

// 导入成功回调
const handleImportSuccess = () => {
  importDialogVisible.value = false
  fetchUsers()
}

// 原有的简单导出方法（保留作为备用）
const exportUsers = async () => {
  const loading = ElLoading.service({
    lock: true,
    text: '正在导出用户数据...',
    background: 'rgba(0, 0, 0, 0.7)'
  })

  try {
    const params = { ...searchParams }
    delete params.pageNum
    delete params.pageSize

    const response = await userApi.exportUsers(params)
    // 处理文件下载 - 直接处理Blob响应
    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `用户数据_${new Date().toISOString().slice(0, 10)}.xlsx`
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)

    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出用户失败:', error)
    ElMessage.error('导出失败')
  } finally {
    loading.close()
  }
}

// 表单成功回调
const handleFormSuccess = () => {
  formDialogVisible.value = false
  fetchUsers()
}

// 角色分配成功回调
const handleRoleAssignSuccess = () => {
  roleDialogVisible.value = false
  fetchUsers()
}

// 生命周期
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
      color: #303133;
      font-size: 20px;
      font-weight: 500;
    }

    p {
      margin: 0;
      color: #909399;
      font-size: 14px;
    }
  }

  .content-card {
    background: #fff;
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
    border-top: 1px solid #ebeef5;
  }
}

// 表格样式优化
:deep(.el-table) {
  .el-table__header-wrapper {
    .el-table__header {
      background-color: #fafafa;
    }
  }

  .el-table__row {
    &:hover {
      background-color: #f5f7fa;
    }
  }
}

// 按钮组样式优化
:deep(.el-button--small) {
  padding: 5px 8px;
  font-size: 12px;
}

// 开关样式优化
:deep(.el-switch) {
  .el-switch__core {
    border-color: #dcdfe6;
  }
}
</style>