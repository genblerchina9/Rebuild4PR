<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">组织管理</h1>
        <p class="page-subtitle">管理系统组织架构（总部、门店/项目）</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:org:add')"
        >
          <Icon name="Plus" :size="16" />
          新增组织
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item label="搜索">
          <el-input
            v-model="searchKeyword"
            placeholder="组织名称或编码"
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
        <h3 class="table-title">组织列表</h3>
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
        :data="filteredOrgList"
        v-loading="loading"
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        ref="orgTable"
        :default-expand-all="expandAll"
        border
        class="data-table"
      >
        <el-table-column prop="orgName" label="组织名称" width="250" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="org-name-cell">
              <Icon
                :name="getOrgIcon(row.orgLevel)"
                :size="18"
                :class="getOrgIconClass(row.orgLevel)"
              />
              <span>{{ row.orgName }}</span>
              <el-tag v-if="row.orgLevel === 1" type="danger" size="small">总部</el-tag>
              <el-tag v-else-if="row.orgLevel === 2" type="success" size="small">门店</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="orgCode" label="组织编码" width="120" show-overflow-tooltip />
        <el-table-column prop="orgLevel" label="组织层级" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getOrgLevelType(row.orgLevel)" size="small">
              {{ getOrgLevelName(row.orgLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="leader" label="负责人" width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <div v-if="row.leader" class="leader-info">
              <Icon name="User" :size="14" />
              <span>{{ row.leader }}</span>
            </div>
            <el-text v-else type="info">未设置</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="contactPhone" label="联系电话" width="130" show-overflow-tooltip />
        <el-table-column prop="address" label="地址" width="180" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('system:org:edit')"
              @change="handleToggleStatus(row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              @click="handleEdit(row)"
              v-if="hasPermission('system:org:edit')"
            >
              <Icon name="Edit" :size="14" />
              编辑
            </el-button>
            <el-button
              link
              type="danger"
              @click="handleDelete(row)"
              v-if="hasPermission('system:org:remove') && !row.children?.length"
            >
              <Icon name="Trash2" :size="14" />
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 组织编辑对话框 -->
    <OrganizationForm
      v-model="orgDialogVisible"
      :organization="currentOrg"
      :mode="formMode"
      @success="handleOrgFormSuccess"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getOrganizationTree,
  deleteOrganization,
  updateOrganizationStatus
} from '@/api/organization'
import { useUserStore } from '@/stores/user'
import OrganizationForm from './components/OrganizationForm.vue'

const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const orgList = ref([])
const searchKeyword = ref('')
const expandAll = ref(false)
const orgTable = ref(null)

// 对话框状态
const orgDialogVisible = ref(false)
const currentOrg = ref(null)
const formMode = ref('add')

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 组织层级映射
const orgLevelMap = {
  1: { name: '总部', type: 'danger' },
  2: { name: '门店/项目', type: 'success' },
  3: { name: '部门', type: 'warning' },
  4: { name: '团队', type: 'info' }
}

// 获取组织图标
const getOrgIcon = (level) => {
  const iconMap = {
    1: 'Building2',
    2: 'ShoppingBag',
    3: 'Building',
    4: 'Users'
  }
  return iconMap[level] || 'Building'
}

// 获取组织图标样式类
const getOrgIconClass = (level) => {
  const classMap = {
    1: 'headquarters',
    2: 'store',
    3: 'dept',
    4: 'team'
  }
  return classMap[level] || ''
}

const getOrgLevelName = (level) => {
  return orgLevelMap[level]?.name || '未知'
}

const getOrgLevelType = (level) => {
  return orgLevelMap[level]?.type || ''
}

// 过滤后的组织列表
const filteredOrgList = computed(() => {
  if (!searchKeyword.value) {
    return orgList.value
  }

  const keyword = searchKeyword.value.toLowerCase()
  const filterOrg = (orgs) => {
    return orgs
      .map(org => {
        const matches = org.orgName.toLowerCase().includes(keyword) ||
                        (org.orgCode && org.orgCode.toLowerCase().includes(keyword)) ||
                        (org.leader && org.leader.toLowerCase().includes(keyword))

        const filteredChildren = org.children ? filterOrg(org.children) : []

        // 如果当前组织匹配或有匹配的子组织，则保留
        if (matches || filteredChildren.length > 0) {
          return {
            ...org,
            children: filteredChildren
          }
        }
        return null
      })
      .filter(org => org !== null)
  }

  return filterOrg(orgList.value)
})

// 展开收起控制
const handleExpandAll = () => {
  expandAll.value = true
  if (orgTable.value) {
    expandAllNodes(orgList.value)
  }
}

const handleCollapseAll = () => {
  expandAll.value = false
  if (orgTable.value) {
    collapseAllNodes(orgList.value)
  }
}

const expandAllNodes = (orgs) => {
  orgs.forEach(org => {
    if (orgTable.value) {
      orgTable.value.toggleRowExpansion(org, true)
    }
    if (org.children && org.children.length > 0) {
      expandAllNodes(org.children)
    }
  })
}

const collapseAllNodes = (orgs) => {
  orgs.forEach(org => {
    if (orgTable.value) {
      orgTable.value.toggleRowExpansion(org, false)
    }
    if (org.children && org.children.length > 0) {
      collapseAllNodes(org.children)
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

// 新增组织
const handleAdd = () => {
  currentOrg.value = null
  formMode.value = 'add'
  orgDialogVisible.value = true
}

// 编辑组织
const handleEdit = (row) => {
  currentOrg.value = { ...row }
  formMode.value = 'edit'
  orgDialogVisible.value = true
}

// 删除组织
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除组织 "${row.orgName}" 吗？此操作不可恢复！`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await deleteOrganization(row.id)
      if (response.code === 200) {
        ElMessage.success('删除成功')
        fetchOrgs()
      } else {
        ElMessage.error(response.message || '删除失败')
      }
    } catch (error) {
      console.error('删除组织失败:', error)
      ElMessage.error('删除失败')
    }
  })
}

// 切换组织状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '启用' : '停用'

  try {
    const response = await updateOrganizationStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(`${action}成功`)
      fetchOrgs()
    } else {
      // 恢复原状态
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || `${action}失败`)
    }
  } catch (error) {
    // 恢复原状态
    row.status = newStatus === 1 ? 0 : 1
    console.error(`${action}组织失败:`, error)
    ElMessage.error(`${action}失败`)
  }
}

// 表单成功回调
const handleOrgFormSuccess = () => {
  orgDialogVisible.value = false
  fetchOrgs()
}

// 获取组织列表
const fetchOrgs = async () => {
  loading.value = true
  try {
    const response = await getOrganizationTree()
    if (response.code === 200) {
      orgList.value = response.data || []
    } else {
      ElMessage.error(response.message || '获取组织列表失败')
    }
  } catch (error) {
    console.error('获取组织列表失败:', error)
    ElMessage.error('获取组织列表失败')
  } finally {
    loading.value = false
  }
}

// 生命周期
onMounted(() => {
  fetchOrgs()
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

.org-name-cell {
  display: flex;
  align-items: center;
  gap: var(--space-sm);

  .headquarters {
    color: var(--danger);
  }

  .store {
    color: var(--success);
  }

  .dept {
    color: var(--warning);
  }

  .team {
    color: var(--info);
  }
}

.leader-info {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--text-regular);
}

.data-table {
  :deep(.el-table__header-wrapper) {
    .el-table__header {
      background-color: var(--bg-page);
    }
  }
}
</style>
