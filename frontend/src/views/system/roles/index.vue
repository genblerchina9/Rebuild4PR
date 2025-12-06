<template>
  <div class="role-management">
    <div class="page-header">
      <h2>角色管理</h2>
      <p>管理系统角色和权限配置</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:role:add')"
        >
          <el-icon><Plus /></el-icon>
          新增角色
        </el-button>
        <el-button
          type="danger"
          @click="handleBatchDelete"
          :disabled="!selectedRoles.length"
          v-if="hasPermission('system:role:remove')"
        >
          <el-icon><Delete /></el-icon>
          批量删除
        </el-button>
        <el-button
          type="success"
          @click="handleExport"
          v-if="hasPermission('system:role:export')"
        >
          <el-icon><Download /></el-icon>
          导出
        </el-button>
        <div class="search-box">
          <el-input
            v-model="searchParams.roleName"
            placeholder="角色名称"
            clearable
            @keyup.enter="handleSearch"
            style="width: 150px;"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-input
            v-model="searchParams.roleKey"
            placeholder="角色标识"
            clearable
            @keyup.enter="handleSearch"
            style="width: 150px;"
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
        :data="roleList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        stripe
        height="calc(100vh - 280px)"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column
          prop="roleKey"
          label="角色标识"
          width="120"
          show-overflow-tooltip
        />
        <el-table-column
          prop="roleName"
          label="角色名称"
          width="150"
          show-overflow-tooltip
        />
        <el-table-column prop="roleSort" label="排序" width="80" align="center" />
        <el-table-column prop="remark" label="描述" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100" align="center">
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
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              @click="handleEdit(row)"
              v-if="hasPermission('system:role:edit')"
            >
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              type="success"
              size="small"
              @click="handlePermissions(row)"
              v-if="hasPermission('system:role:permissions')"
            >
              <el-icon><Key /></el-icon>
              权限
            </el-button>
            <el-button
              type="info"
              size="small"
              @click="handleDataScope(row)"
              v-if="hasPermission('system:role:dataScope')"
            >
              <el-icon><Lock /></el-icon>
              数据权限
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click="handleDelete(row)"
              v-if="hasPermission('system:role:remove')"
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

    <!-- 角色表单对话框 -->
    <RoleForm
      v-model:visible="formDialogVisible"
      :role="currentRole"
      :mode="formMode"
      @success="handleFormSuccess"
    />

    <!-- 权限配置对话框 -->
    <PermissionAssign
      v-model:visible="permissionDialogVisible"
      :role="currentRole"
      @success="handlePermissionSuccess"
    />

    <!-- 数据权限配置对话框 -->
    <DataScopeAssign
      v-model:visible="dataScopeDialogVisible"
      :role="currentRole"
      @success="handleDataScopeSuccess"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, ElLoading } from 'element-plus'
import {
  Plus,
  Delete,
  Edit,
  Search,
  Refresh,
  Download,
  Key,
  Lock
} from '@element-plus/icons-vue'
import { roleApi } from '@/api/system/role'
import { useUserStore } from '@/stores/user'
import RoleForm from './components/RoleForm.vue'
import PermissionAssign from './components/PermissionAssign.vue'
import DataScopeAssign from './components/DataScopeAssign.vue'

const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const roleList = ref([])
const selectedRoles = ref([])
const total = ref(0)
const formDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const dataScopeDialogVisible = ref(false)
const currentRole = ref(null)
const formMode = ref('add')

// 搜索参数
const searchParams = reactive({
  pageNum: 1,
  pageSize: 20,
  roleName: '',
  roleKey: '',
  status: ''
})

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 获取角色列表
const fetchRoles = async () => {
  loading.value = true
  try {
    const response = await roleApi.getRoleList(searchParams)
    if (response.code === 200) {
      roleList.value = response.data.rows || []
      total.value = response.data.total || 0
    } else {
      ElMessage.error(response.message || '获取角色列表失败')
    }
  } catch (error) {
    console.error('获取角色列表失败:', error)
    ElMessage.error('获取角色列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  searchParams.pageNum = 1
  fetchRoles()
}

// 重置搜索
const handleReset = () => {
  searchParams.pageNum = 1
  searchParams.roleName = ''
  searchParams.roleKey = ''
  searchParams.status = ''
  fetchRoles()
}

// 分页大小改变
const handleSizeChange = (val) => {
  searchParams.pageSize = val
  fetchRoles()
}

// 当前页改变
const handleCurrentChange = (val) => {
  searchParams.pageNum = val
  fetchRoles()
}

// 选择改变
const handleSelectionChange = (selection) => {
  selectedRoles.value = selection
}

// 新增角色
const handleAdd = () => {
  currentRole.value = null
  formMode.value = 'add'
  formDialogVisible.value = true
}

// 编辑角色
const handleEdit = (row) => {
  currentRole.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

// 删除角色
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除角色 "${row.roleName}" 吗？此操作不可恢复！`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await roleApi.deleteRole(row.id)
      if (response.code === 200) {
        ElMessage.success('删除成功')
        fetchRoles()
      } else {
        ElMessage.error(response.message || '删除失败')
      }
    } catch (error) {
      console.error('删除角色失败:', error)
      ElMessage.error('删除失败')
    }
  })
}

// 批量删除角色
const handleBatchDelete = () => {
  const roleIds = selectedRoles.value.map(role => role.id)
  ElMessageBox.confirm(
    `确定要删除选中的 ${roleIds.length} 个角色吗？此操作不可恢复！`,
    '批量删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await roleApi.batchDeleteRoles(roleIds)
      if (response.code === 200) {
        ElMessage.success('批量删除成功')
        selectedRoles.value = []
        fetchRoles()
      } else {
        ElMessage.error(response.message || '批量删除失败')
      }
    } catch (error) {
      console.error('批量删除失败:', error)
      ElMessage.error('批量删除失败')
    }
  })
}

// 切换角色状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '启用' : '禁用'

  try {
    const response = await roleApi.updateRoleStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(`${action}成功`)
      fetchRoles()
    } else {
      // 恢复原状态
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || `${action}失败`)
    }
  } catch (error) {
    // 恢复原状态
    row.status = newStatus === 1 ? 0 : 1
    console.error(`${action}角色失败:`, error)
    ElMessage.error(`${action}失败`)
  }
}

// 权限配置
const handlePermissions = (row) => {
  currentRole.value = { ...row }
  permissionDialogVisible.value = true
}

// 数据权限配置
const handleDataScope = (row) => {
  currentRole.value = { ...row }
  dataScopeDialogVisible.value = true
}

// 导出角色
const handleExport = async () => {
  const loading = ElLoading.service({
    lock: true,
    text: '正在导出角色数据...',
    background: 'rgba(0, 0, 0, 0.7)'
  })

  try {
    const params = { ...searchParams }
    delete params.pageNum
    delete params.pageSize

    const response = await roleApi.exportRoles(params)
    // 处理文件下载 - 直接处理Blob响应
    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `角色数据_${new Date().toISOString().slice(0, 10)}.xlsx`
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)

    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出角色失败:', error)
    ElMessage.error('导出失败')
  } finally {
    loading.close()
  }
}

// 表单成功回调
const handleFormSuccess = () => {
  formDialogVisible.value = false
  fetchRoles()
}

// 权限配置成功回调
const handlePermissionSuccess = () => {
  permissionDialogVisible.value = false
  fetchRoles()
}

// 数据权限配置成功回调
const handleDataScopeSuccess = () => {
  dataScopeDialogVisible.value = false
  fetchRoles()
}

// 生命周期
onMounted(() => {
  fetchRoles()
})
</script>

<style lang="scss" scoped>
.role-management {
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