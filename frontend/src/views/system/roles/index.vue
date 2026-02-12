<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">角色管理</h1>
        <p class="page-subtitle">管理系统角色和权限配置</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:role:add')"
        >
          <Icon name="Plus" :size="16" />
          新增角色
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :model="searchParams" :inline="true">
        <el-form-item label="角色名称">
          <el-input
            v-model="searchParams.roleName"
            placeholder="请输入角色名称"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="角色标识">
          <el-input
            v-model="searchParams.roleKey"
            placeholder="请输入角色标识"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select
            v-model="searchParams.status"
            placeholder="请选择状态"
            clearable
          >
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="16" />
            搜索
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card">
      <div class="table-header">
        <h3 class="table-title">角色列表</h3>
        <div class="table-actions">
          <el-button
            type="danger"
            plain
            @click="handleBatchDelete"
            :disabled="!selectedRoles.length"
            v-if="hasPermission('system:role:remove')"
          >
            <Icon name="Trash2" :size="14" />
            批量删除
          </el-button>
          <el-button
            type="success"
            plain
            @click="handleExport"
            v-if="hasPermission('system:role:export')"
          >
            <Icon name="Download" :size="14" />
            导出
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
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)" v-if="hasPermission('system:role:edit')">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)" v-if="hasPermission('system:role:remove')">删除</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="permissions" v-if="hasPermission('system:role:permissions')">
                    <Icon name="Key" :size="14" style="margin-right: 8px;" />
                    权限
                  </el-dropdown-item>
                  <el-dropdown-item command="dataScope" v-if="hasPermission('system:role:dataScope')">
                    <Icon name="Lock" :size="14" style="margin-right: 8px;" />
                    数据权限
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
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
import Icon from '@/components/Icon/index.vue'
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
const handleCommand = (command, row) => {
  switch (command) {
    case 'permissions':
      handlePermissions(row)
      break
    case 'dataScope':
      handleDataScope(row)
      break
  }
}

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
</style>
