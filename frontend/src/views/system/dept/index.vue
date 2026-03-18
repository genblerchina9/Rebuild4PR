<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.dept.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.dept.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:dept:add')"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.dept.addDept') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('systemMgmt.dept.filterByOrg')">
          <el-select
            v-model="filterOrgId"
            :placeholder="t('systemMgmt.dept.orgPlaceholder')"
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
                {{ org.orgLevel === 1 ? t('systemMgmt.dept.headquarters') : t('systemMgmt.dept.store') }}
              </el-tag>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item :label="t('common.search')">
          <el-input
            v-model="searchKeyword"
            :placeholder="t('systemMgmt.dept.searchPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          />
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
      <div class="table-header">
        <h3 class="table-title">{{ t('systemMgmt.dept.deptList') }}</h3>
        <div class="table-actions">
          <el-button type="success" plain @click="handleExpandAll">
            <Icon name="ChevronsDown" :size="14" />
            {{ t('systemMgmt.dept.expandAll') }}
          </el-button>
          <el-button type="info" plain @click="handleCollapseAll">
            <Icon name="ChevronsUp" :size="14" />
            {{ t('systemMgmt.dept.collapseAll') }}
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
        <el-table-column prop="deptName" :label="t('systemMgmt.dept.deptName')" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="dept-name-cell">
              <Icon
                :name="getDeptIcon(row)"
                :size="isRootNode(row) ? 18 : 16"
                :class="getNodeClass(row)"
              />
              <span class="dept-name-text">{{ row.deptName }}</span>
              <el-tag v-if="isRootNode(row)" type="warning" size="small" effect="light">{{ t('systemMgmt.dept.root') }}</el-tag>
              <el-tag v-if="row.children && row.children.length > 0 && !isRootNode(row)" type="info" size="small" effect="light">{{ row.children.length }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="deptCode" :label="t('systemMgmt.dept.deptCode')" width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <el-text type="info" size="small">{{ row.deptCode || '-' }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="deptCategory" :label="t('systemMgmt.dept.deptCategory')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.deptCategory" size="small" :type="getDeptCategoryTagType(row.deptCategory)" effect="light">
              {{ getDeptCategoryLabel(row.deptCategory) }}
            </el-tag>
            <el-text v-else type="info" size="small">-</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="orgId" :label="t('systemMgmt.dept.belongOrg')" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="row.orgId" size="small" effect="plain">{{ getOrgName(row.orgId) }}</el-tag>
            <el-text v-else type="info" size="small">{{ t('systemMgmt.dept.notBound') }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="leader" :label="t('systemMgmt.dept.leader')" width="100" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.leader">{{ row.leader }}</span>
            <el-text v-else type="info" size="small">-</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" :label="t('systemMgmt.dept.sortOrder')" width="60" align="center" sortable />
        <el-table-column prop="status" :label="t('common.status')" width="70" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('system:dept:edit')"
              @change="handleToggleStatus(row)"
              inline-prompt
              :active-text="t('systemMgmt.common.enableShort')"
              :inactive-text="t('systemMgmt.common.stopShort')"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('system:dept:edit')">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="users">
                      <Icon name="Users" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.dept.deptUsers') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" v-if="hasPermission('system:dept:remove')">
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
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { deptApi } from '@/api/system/dept'
import { getOrgsForSelect } from '@/api/organization'
import { useUserStore } from '@/stores/user'
import DeptForm from './components/DeptForm.vue'
import LeaderAssign from './components/LeaderAssign.vue'
import DeptUsers from './components/DeptUsers.vue'

const { t } = useI18n()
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
  const iconMap = {
    HEADQUARTERS: 'Building2',
    PROJECT: 'Building',
    STORE: 'Store',
    SALES: 'TrendingUp',
    PURCHASE: 'ShoppingCart',
    WAREHOUSE: 'Warehouse',
    FINANCE: 'DollarSign',
    OPERATION: 'Settings'
  }
  if (isRootNode(row)) return 'Building2'
  if (row.deptCategory && iconMap[row.deptCategory]) return iconMap[row.deptCategory]
  if (row.children && row.children.length > 0) return 'FolderOpen'
  return 'File'
}

// 部门类型标签颜色
const getDeptCategoryTagType = (category) => {
  const typeMap = {
    HEADQUARTERS: 'warning',
    PROJECT: 'warning',
    STORE: 'success',
    SALES: 'primary',
    PURCHASE: 'primary',
    WAREHOUSE: 'success',
    FINANCE: 'danger',
    OPERATION: 'info',
    NORMAL: 'info'
  }
  return typeMap[category] // 如果不存在返回 undefined，而不是空字符串
}

// 部门类型中文标签
const getDeptCategoryLabel = (category) => {
  const labelMap = {
    HEADQUARTERS: t('systemMgmt.dept.categoryHeadquarters'),
    PROJECT:      t('systemMgmt.dept.categoryProject'),
    STORE:        t('systemMgmt.dept.categoryStore'),
    NORMAL:       t('systemMgmt.dept.categoryNormal'),
    SALES:        t('systemMgmt.dept.categorySales'),
    PURCHASE:     t('systemMgmt.dept.categoryPurchase'),
    WAREHOUSE:    t('systemMgmt.dept.categoryWarehouse'),
    FINANCE:      t('systemMgmt.dept.categoryFinance'),
    OPERATION:    t('systemMgmt.dept.categoryOperation')
  }
  return labelMap[category] || category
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
    case 'delete':
      handleDelete(row)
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
    t('systemMgmt.dept.deleteConfirm', { name: row.deptName }),
    t('common.deleteConfirm'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await deptApi.deleteDept(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchDepts()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('deleteDept failed:', error)
      ElMessage.error(t('common.deleteFailed'))
    }
  })
}

// 切换部门状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? t('systemMgmt.common.enable') : t('systemMgmt.common.stop')

  try {
    const response = await deptApi.updateDeptStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchDepts()
    } else {
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = newStatus === 1 ? 0 : 1
    console.error('updateDeptStatus failed:', error)
    ElMessage.error(t('common.operationFailed'))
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
    const response = await deptApi.getDeptTree(filterOrgId.value || undefined)
    if (response.code === 200) {
      deptList.value = response.data || []
    } else {
      ElMessage.error(response.message || t('systemMgmt.dept.fetchFailed'))
    }
  } catch (error) {
    console.error('fetchDepts failed:', error)
    ElMessage.error(t('systemMgmt.dept.fetchFailed'))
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
    console.error('loadOrgs failed:', error)
  }
}

// 根据组织ID获取组织名称
const getOrgName = (orgId) => {
  if (!orgId) return t('systemMgmt.dept.notBound')
  const org = orgList.value.find(o => String(o.id) === String(orgId))
  return org ? org.orgName : `ID: ${orgId}`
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

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}
</style>
