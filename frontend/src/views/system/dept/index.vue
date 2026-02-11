<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">部门管理</h1>
        <p class="page-subtitle">管理系统组织架构和部门层级关系</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:dept:add')"
        >
          <Icon name="Plus" :size="16" />
          新增部门
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item label="按组织筛选">
          <el-select
            v-model="filterOrgId"
            placeholder="请选择组织"
            clearable
            filterable
            @change="handleOrgFilterChange"
          >
            <el-option
              v-for="org in orgList"
              :key="org.id"
              :label="org.orgName"
              :value="org.id"
            >
              <span>{{ org.orgName }}</span>
              <el-tag size="small" :type="org.orgLevel === 1 ? 'warning' : 'success'" style="margin-left: 8px;">
                {{ org.orgLevel === 1 ? '总部' : '门店' }}
              </el-tag>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="搜索">
          <el-input
            v-model="searchKeyword"
            placeholder="部门名称、编码或负责人"
            clearable
            @keyup.enter="handleSearch"
          />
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
        <h3 class="table-title">部门列表</h3>
        <div class="table-actions">
          <el-button type="success" plain @click="handleExpandAll">
            <Icon name="ChevronsDown" :size="14" />
            展开全部
          </el-button>
          <el-button type="info" plain @click="handleCollapseAll">
            <Icon name="ChevronsUp" :size="14" />
            收起全部
          </el-button>
        </div>
      </div>

      <el-table
        :data="filteredDeptList"
        v-loading="loading"
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        ref="deptTable"
        :default-expand-all="expandAll"
        border
        class="data-table"
      >
        <el-table-column prop="deptName" label="部门名称" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="dept-name-cell">
              <Icon
                :name="getDeptIcon(row)"
                :size="isRootNode(row) ? 18 : 16"
                :class="getNodeClass(row)"
              />
              <span class="dept-name-text">{{ row.deptName }}</span>
              <el-tag v-if="isRootNode(row)" type="warning" size="small" effect="light">根</el-tag>
              <el-tag v-if="row.children && row.children.length > 0 && !isRootNode(row)" type="info" size="small" effect="light">{{ row.children.length }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="deptCode" label="编码" width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <el-text type="info" size="small">{{ row.deptCode || '-' }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="orgId" label="所属组织" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="row.orgId" size="small" effect="plain">{{ getOrgName(row.orgId) }}</el-tag>
            <el-text v-else type="info" size="small">未绑定</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="leader" label="负责人" width="100" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.leader">{{ row.leader }}</span>
            <el-text v-else type="info" size="small">-</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="60" align="center" />
        <el-table-column prop="status" label="状态" width="70" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('system:dept:edit')"
              @change="handleToggleStatus(row)"
              inline-prompt
              active-text="启"
              inactive-text="停"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              @click="handleEdit(row)"
              v-if="hasPermission('system:dept:edit')"
            >
              <Icon name="Edit" :size="14" />
              编辑
            </el-button>
            <el-button
              link
              type="danger"
              @click="handleDelete(row)"
              v-if="hasPermission('system:dept:remove')"
            >
              <Icon name="Trash2" :size="14" />
              删除
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="primary">
                更多
                <Icon name="ChevronDown" :size="14" style="margin-left: 4px;" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="leader">
                    <Icon name="User" :size="14" style="margin-right: 8px;" />
                    指定负责人
                  </el-dropdown-item>
                  <el-dropdown-item command="users">
                    <Icon name="Users" :size="14" style="margin-right: 8px;" />
                    部门用户
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 部门编辑对话框 -->
    <DeptForm
      v-model="deptDialogVisible"
      :dept="currentDept"
      :mode="formMode"
      @success="handleDeptFormSuccess"
    />

    <!-- 负责人分配对话框 -->
    <LeaderAssign
      v-model="leaderDialogVisible"
      :dept="currentDept"
      @success="handleLeaderAssignSuccess"
    />

    <!-- 部门用户查看对话框 -->
    <DeptUsers
      v-model="usersDialogVisible"
      :dept="currentDept"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { deptApi } from '@/api/system/dept'
import { getOrgsForSelect } from '@/api/organization'
import { useUserStore } from '@/stores/user'
import DeptForm from './components/DeptForm.vue'
import LeaderAssign from './components/LeaderAssign.vue'
import DeptUsers from './components/DeptUsers.vue'

const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const deptList = ref([])
const searchKeyword = ref('')
const expandAll = ref(false)
const deptTable = ref(null)
const filterOrgId = ref(null)
const orgList = ref([])

// 对话框状态
const deptDialogVisible = ref(false)
const leaderDialogVisible = ref(false)
const usersDialogVisible = ref(false)

// 当前操作数据
const currentDept = ref(null)
const formMode = ref('add')

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 判断是否为根节点
const isRootNode = (row) => {
  return !row.parentId || row.parentId === '0' || row.parentId === 0
}

// 获取部门图标
const getDeptIcon = (row) => {
  if (isRootNode(row)) return 'Building2'
  if (row.children && row.children.length > 0) return 'FolderOpen'
  return 'File'
}

// 获取节点样式类
const getNodeClass = (row) => {
  if (isRootNode(row)) return 'node-root'
  if (row.children && row.children.length > 0) return 'node-branch'
  return 'node-leaf'
}

// 更多操作下拉
const handleCommand = (command, row) => {
  switch (command) {
    case 'leader':
      handleAssignLeader(row)
      break
    case 'users':
      handleViewUsers(row)
      break
  }
}

// 过滤后的部门列表
const filteredDeptList = computed(() => {
  if (!searchKeyword.value) {
    return deptList.value
  }

  const keyword = searchKeyword.value.toLowerCase()
  const filterDept = (depts) => {
    return depts
      .map(dept => {
        const matches = dept.deptName.toLowerCase().includes(keyword) ||
                        (dept.deptCode && dept.deptCode.toLowerCase().includes(keyword)) ||
                        (dept.leader && dept.leader.toLowerCase().includes(keyword)) ||
                        (dept.phone && dept.phone.includes(keyword))

        const filteredChildren = dept.children ? filterDept(dept.children) : []

        // 如果当前部门匹配或有匹配的子部门，则保留
        if (matches || filteredChildren.length > 0) {
          return {
            ...dept,
            children: filteredChildren
          }
        }
        return null
      })
      .filter(dept => dept !== null)
  }

  return filterDept(deptList.value)
})

// 展开收起控制
const handleExpandAll = () => {
  expandAll.value = true
  if (deptTable.value) {
    expandAllNodes(deptList.value)
  }
}

const handleCollapseAll = () => {
  expandAll.value = false
  if (deptTable.value) {
    collapseAllNodes(deptList.value)
  }
}

const expandAllNodes = (depts) => {
  depts.forEach(dept => {
    if (deptTable.value) {
      deptTable.value.toggleRowExpansion(dept, true)
    }
    if (dept.children && dept.children.length > 0) {
      expandAllNodes(dept.children)
    }
  })
}

const collapseAllNodes = (depts) => {
  depts.forEach(dept => {
    if (deptTable.value) {
      deptTable.value.toggleRowExpansion(dept, false)
    }
    if (dept.children && dept.children.length > 0) {
      collapseAllNodes(dept.children)
    }
  })
}

// 搜索重置
const handleSearch = () => {
  // 搜索由计算属性自动处理
}

const handleReset = () => {
  searchKeyword.value = ''
  filterOrgId.value = null
  expandAll.value = false
  fetchDepts()
}

// 新增部门
const handleAdd = () => {
  currentDept.value = null
  formMode.value = 'add'
  deptDialogVisible.value = true
}

// 编辑部门
const handleEdit = (row) => {
  currentDept.value = { ...row }
  formMode.value = 'edit'
  deptDialogVisible.value = true
}

// 删除部门
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除部门 "${row.deptName}" 吗？此操作不可恢复！`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await deptApi.deleteDept(row.id)
      if (response.code === 200) {
        ElMessage.success('删除成功')
        fetchDepts()
      } else {
        ElMessage.error(response.message || '删除失败')
      }
    } catch (error) {
      console.error('删除部门失败:', error)
      ElMessage.error('删除失败')
    }
  })
}

// 切换部门状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '启用' : '停用'

  try {
    const response = await deptApi.updateDeptStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(`${action}成功`)
      fetchDepts()
    } else {
      // 恢复原状态
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || `${action}失败`)
    }
  } catch (error) {
    // 恢复原状态
    row.status = newStatus === 1 ? 0 : 1
    console.error(`${action}部门失败:`, error)
    ElMessage.error(`${action}失败`)
  }
}

// 指定负责人
const handleAssignLeader = (row) => {
  currentDept.value = { ...row }
  leaderDialogVisible.value = true
}

// 查看部门用户
const handleViewUsers = (row) => {
  currentDept.value = { ...row }
  usersDialogVisible.value = true
}

// 表单成功回调
const handleDeptFormSuccess = () => {
  deptDialogVisible.value = false
  fetchDepts()
}

// 负责人分配成功回调
const handleLeaderAssignSuccess = () => {
  leaderDialogVisible.value = false
  fetchDepts()
}

// 获取部门列表（支持按组织过滤）
const fetchDepts = async () => {
  loading.value = true
  try {
    const response = await deptApi.getDeptTree(filterOrgId.value || undefined)
    if (response.code === 200) {
      deptList.value = response.data || []
    } else {
      ElMessage.error(response.message || '获取部门列表失败')
    }
  } catch (error) {
    console.error('获取部门列表失败:', error)
    ElMessage.error('获取部门列表失败')
  } finally {
    loading.value = false
  }
}

// 加载可选组织列表
const loadOrgs = async () => {
  try {
    const response = await getOrgsForSelect()
    if (response.code === 200) {
      orgList.value = response.data || []
    }
  } catch (error) {
    console.error('加载组织列表失败:', error)
  }
}

// 根据组织ID获取组织名称
const getOrgName = (orgId) => {
  if (!orgId) return '未绑定'
  const org = orgList.value.find(o => String(o.id) === String(orgId))
  return org ? org.orgName : `组织ID: ${orgId}`
}

// 组织筛选变更
const handleOrgFilterChange = () => {
  fetchDepts()
}

// 生命周期
onMounted(() => {
  fetchDepts()
  loadOrgs()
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

.dept-name-cell {
  display: flex;
  align-items: center;
  gap: 6px;

  .node-root {
    color: var(--warning);
  }

  .node-branch {
    color: var(--primary);
  }

  .node-leaf {
    color: var(--text-secondary);
  }

  .dept-name-text {
    font-weight: 400;
  }
}

.data-table {
  :deep(.el-table__header-wrapper) {
    .el-table__header {
      background-color: var(--bg-page);
    }
  }
}
</style>
