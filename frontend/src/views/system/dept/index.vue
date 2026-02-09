<template>
  <div class="dept-management">
    <div class="page-header">
      <h2>部门管理</h2>
      <p>管理系统组织架构和部门层级关系</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:dept:add')"
        >
          <el-icon><Plus /></el-icon>
          新增部门
        </el-button>
        <el-button
          type="success"
          @click="handleExpandAll"
        >
          <el-icon><Plus /></el-icon>
          展开全部
        </el-button>
        <el-button
          type="info"
          @click="handleCollapseAll"
        >
          <el-icon><Minus /></el-icon>
          收起全部
        </el-button>
        <div class="search-box">
          <el-select
            v-model="filterOrgId"
            placeholder="按组织筛选"
            clearable
            filterable
            style="width: 180px;"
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
          <el-input
            v-model="searchKeyword"
            placeholder="搜索部门名称、编码或负责人"
            clearable
            @keyup.enter="handleSearch"
            style="width: 200px;"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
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
        :data="filteredDeptList"
        v-loading="loading"
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        ref="deptTable"
        :default-expand-all="expandAll"
        height="calc(100vh - 320px)"
        class="dept-tree-table"
      >
        <el-table-column prop="deptName" label="部门名称" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="dept-name-cell">
              <el-icon class="dept-icon" :class="getNodeClass(row)">
                <OfficeBuilding v-if="isRootNode(row)" />
                <FolderOpened v-else-if="row.children && row.children.length > 0" />
                <Document v-else />
              </el-icon>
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
              size="small"
              @click="handleEdit(row)"
              v-if="hasPermission('system:dept:edit')"
            >编辑</el-button>
            <el-button
              link
              type="danger"
              size="small"
              @click="handleDelete(row)"
              v-if="hasPermission('system:dept:remove')"
            >删除</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="primary" size="small">
                更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="leader" :icon="UserFilled">指定负责人</el-dropdown-item>
                  <el-dropdown-item command="users" :icon="Avatar">部门用户</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>
    </div>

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
import { ref, reactive, onMounted, nextTick, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Minus,
  Search,
  Refresh,
  OfficeBuilding,
  FolderOpened,
  Document,
  User,
  UserFilled,
  Avatar,
  Edit,
  Delete,
  ArrowDown
} from '@element-plus/icons-vue'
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
.dept-management {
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
    }
  }

  .dept-name-cell {
    display: flex;
    align-items: center;
    gap: 6px;

    .dept-icon {
      font-size: 16px;
      flex-shrink: 0;

      &.node-root {
        color: #e6a23c;
        font-size: 18px;
      }

      &.node-branch {
        color: #409eff;
      }

      &.node-leaf {
        color: #909399;
      }
    }

    .dept-name-text {
      font-weight: 400;
    }
  }
}

// 树形表格层级样式增强
:deep(.dept-tree-table) {
  .el-table__header-wrapper th {
    background-color: #f5f7fa;
    color: #606266;
    font-weight: 600;
  }

  // 行高优化
  .el-table__row {
    .el-table__cell .cell {
      padding: 6px 0;
    }
  }

  // 树形缩进增强 - 通过层级加深背景色
  .el-table__row--level-0 {
    font-weight: 500;
    background-color: #fafbfc;

    .dept-name-text {
      font-weight: 600;
      color: #303133;
    }
  }

  .el-table__row--level-1 {
    .dept-name-text {
      color: #606266;
    }
  }

  .el-table__row--level-2 {
    .dept-name-text {
      color: #909399;
    }
  }

  // 展开箭头样式
  .el-table__expand-icon {
    margin-right: 4px;
    color: #909399;
    transition: transform 0.2s;

    .el-icon {
      font-size: 14px;
    }
  }

  // 树形缩进线
  .el-table__indent {
    padding-left: 16px !important;
  }

  .el-table__placeholder {
    width: 18px;
  }
}
</style>