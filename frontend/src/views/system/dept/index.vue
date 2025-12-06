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
        stripe
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        ref="deptTable"
        :default-expand-all="expandAll"
        height="calc(100vh - 320px)"
      >
        <el-table-column prop="deptName" label="部门名称" width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="dept-name-cell">
              <el-icon v-if="row.level === 0" class="dept-icon root">
                <OfficeBuilding />
              </el-icon>
              <el-icon v-else class="dept-icon child">
                <Share />
              </el-icon>
              <span>{{ row.deptName }}</span>
              <el-tag v-if="row.level === 0" type="warning" size="small">根节点</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="deptCode" label="部门编码" width="120" show-overflow-tooltip />
        <el-table-column prop="leader" label="负责人" width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <div v-if="row.leader" class="leader-info">
              <el-icon><User /></el-icon>
              <span>{{ row.leader }}</span>
            </div>
            <el-text v-else type="info">未设置</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" width="130" show-overflow-tooltip />
        <el-table-column prop="email" label="邮箱" width="180" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('system:dept:edit')"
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
              v-if="hasPermission('system:dept:edit')"
            >
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              type="success"
              size="small"
              @click="handleAssignLeader(row)"
              v-if="hasPermission('system:dept:leader')"
            >
              <el-icon><UserFilled /></el-icon>
              指定负责人
            </el-button>
            <el-button
              type="warning"
              size="small"
              @click="handleViewUsers(row)"
              v-if="hasPermission('system:dept:user')"
            >
              <el-icon><Avatar /></el-icon>
              部门用户
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click="handleDelete(row)"
              v-if="hasPermission('system:dept:remove')"
            >
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 部门编辑对话框 -->
    <DeptForm
      v-model:visible="deptDialogVisible"
      :dept="currentDept"
      :mode="formMode"
      @success="handleDeptFormSuccess"
    />

    <!-- 负责人分配对话框 -->
    <LeaderAssign
      v-model:visible="leaderDialogVisible"
      :dept="currentDept"
      @success="handleLeaderAssignSuccess"
    />

    <!-- 部门用户查看对话框 -->
    <DeptUsers
      v-model:visible="usersDialogVisible"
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
  Share,
  User,
  UserFilled,
  Avatar,
  Edit,
  Delete
} from '@element-plus/icons-vue'
import { deptApi } from '@/api/system/dept'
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
  expandAll.value = false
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

// 获取部门列表
const fetchDepts = async () => {
  loading.value = true
  try {
    const response = await deptApi.getDeptTree()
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

// 生命周期
onMounted(() => {
  fetchDepts()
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
    gap: 8px;

    .dept-icon {
      &.root {
        color: #f59e0b;
      }

      &.child {
        color: #3b82f6;
      }
    }
  }

  .leader-info {
    display: flex;
    align-items: center;
    gap: 6px;
    color: #1f2937;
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

  .el-table__cell {
    .cell {
      padding: 8px 0;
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

// 标签样式优化
:deep(.el-tag) {
  &.el-tag--small {
    height: 20px;
    line-height: 18px;
    padding: 0 6px;
  }
}
</style>