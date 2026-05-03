<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.org.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.org.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:org:add')"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.org.addOrg') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('common.search')">
          <el-input
            v-model="searchKeyword"
            :placeholder="t('systemMgmt.org.searchPlaceholder')"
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
        <h3 class="table-title">{{ t('systemMgmt.org.orgList') }}</h3>
        <div class="table-actions">
          <el-button type="success" plain @click="handleExpandAll">
            <Icon name="ChevronsDown" :size="14" />
            {{ t('systemMgmt.role.expandAll') }}
          </el-button>
          <el-button type="info" plain @click="handleCollapseAll">
            <Icon name="ChevronsUp" :size="14" />
            {{ t('systemMgmt.role.collapseAll') }}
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
        <el-table-column prop="orgName" :label="t('systemMgmt.org.orgName')" width="250" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="org-name-cell">
              <Icon
                :name="getOrgIcon(row.orgLevel)"
                :size="18"
                :class="getOrgIconClass(row.orgLevel)"
              />
              <span>{{ row.orgName }}</span>
              <el-tag v-if="row.orgLevel === 1" type="danger" size="small">{{ t('systemMgmt.org.headquarters') }}</el-tag>
              <el-tag v-else-if="row.orgLevel === 2" type="success" size="small">{{ t('systemMgmt.org.storeProject') }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="orgCode" :label="t('systemMgmt.org.orgCode')" width="120" show-overflow-tooltip />
        <el-table-column prop="orgLevel" :label="t('systemMgmt.org.orgLevel')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getOrgLevelType(row.orgLevel)" size="small">
              {{ getOrgLevelName(row.orgLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="leader" :label="t('systemMgmt.org.leader')" width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <div v-if="row.leader" class="leader-info">
              <Icon name="User" :size="14" />
              <span>{{ row.leader }}</span>
            </div>
            <el-text v-else type="info">{{ t('systemMgmt.dept.notSet') }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="contactPhone" :label="t('systemMgmt.org.contactPhone')" width="130" show-overflow-tooltip />
        <el-table-column prop="address" :label="t('common.address')" min-width="180" show-overflow-tooltip />
        <el-table-column prop="sortOrder" :label="t('common.sort')" width="80" align="center" sortable />
        <el-table-column prop="status" :label="t('common.status')" width="100" align="center">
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
        <el-table-column prop="createTime" :label="t('common.createTime')" width="180" sortable />
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('system:org:edit')">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item
                      command="signCompany"
                      v-if="(row.orgLevel === 1 || row.orgLevel === 2) && hasPermission('system:org:list')"
                    >
                      <Icon name="Building" :size="14" style="margin-right: 6px; color: var(--primary);" />
                      {{ t('systemMgmt.signCompany.title') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" v-if="hasPermission('system:org:remove') && !row.children?.length">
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

    <!-- 组织编辑对话框 -->
    <OrganizationForm
      v-model="orgDialogVisible"
      :organization="currentOrg"
      :mode="formMode"
      @success="handleOrgFormSuccess"
    />

    <!-- 收费主体管理弹窗 -->
    <SignCompanyDialog
      v-model="signCompanyDialogVisible"
      :org-id="signCompanyOrgId"
      :org-name="signCompanyOrgName"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getOrganizationTree,
  deleteOrganization,
  updateOrganizationStatus
} from '@/api/organization'
import { useUserStore } from '@/stores/user'
import OrganizationForm from './components/OrganizationForm.vue'
import SignCompanyDialog from './components/SignCompanyDialog.vue'

const { t } = useI18n()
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

// 收费主体弹窗状态
const signCompanyDialogVisible = ref(false)
const signCompanyOrgId = ref(null)
const signCompanyOrgName = ref('')

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 组织层级映射
const orgLevelMap = computed(() => ({
  1: { name: t('systemMgmt.org.headquarters'), type: 'danger' },
  2: { name: t('systemMgmt.org.storeProject'), type: 'success' },
  3: { name: t('systemMgmt.org.deptLevel'), type: 'warning' },
  4: { name: t('systemMgmt.org.teamLevel'), type: 'info' }
}))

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
  return orgLevelMap.value[level]?.name || t('common.unknown')
}

const getOrgLevelType = (level) => {
  return orgLevelMap.value[level]?.type || ''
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

// 更多操作下拉
const handleCommand = (command, row) => {
  switch (command) {
    case 'signCompany':
      handleOpenSignCompany(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

// 打开收费主体管理弹窗
const handleOpenSignCompany = (row) => {
  signCompanyOrgId.value = row.id
  signCompanyOrgName.value = row.orgName
  signCompanyDialogVisible.value = true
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
    t('systemMgmt.org.deleteConfirm', { name: row.orgName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await deleteOrganization(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchOrgs()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Delete organization failed:', error)
      ElMessage.error(t('common.deleteFailed'))
    }
  })
}

// 切换组织状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? t('systemMgmt.common.enable') : t('systemMgmt.common.stop')

  try {
    const response = await updateOrganizationStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchOrgs()
    } else {
      // 恢复原状态
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    // 恢复原状态
    row.status = newStatus === 1 ? 0 : 1
    console.error('Toggle organization status failed:', error)
    ElMessage.error(t('common.operationFailed'))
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
      ElMessage.error(response.message || t('systemMgmt.org.fetchFailed'))
    }
  } catch (error) {
    console.error('Fetch organization list failed:', error)
    ElMessage.error(t('systemMgmt.org.fetchFailed'))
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

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}
</style>
