<template>
  <div class="organization-management">
    <div class="page-header">
      <h2>组织管理</h2>
      <p>管理系统组织架构（总部、门店/项目）</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:org:add')"
        >
          <el-icon><Plus /></el-icon>
          新增组织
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
            placeholder="搜索组织名称或编码"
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
        :data="filteredOrgList"
        v-loading="loading"
        stripe
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        ref="orgTable"
        :default-expand-all="expandAll"
        height="calc(100vh - 320px)"
      >
        <el-table-column prop="orgName" label="组织名称" width="250" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="org-name-cell">
              <el-icon v-if="row.orgLevel === 1" class="org-icon headquarters">
                <OfficeBuilding />
              </el-icon>
              <el-icon v-else-if="row.orgLevel === 2" class="org-icon store">
                <Shop />
              </el-icon>
              <el-icon v-else class="org-icon dept">
                <Share />
              </el-icon>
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
              <el-icon><User /></el-icon>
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
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              @click="handleEdit(row)"
              v-if="hasPermission('system:org:edit')"
            >
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click="handleDelete(row)"
              v-if="hasPermission('system:org:remove') && !row.children?.length"
            >
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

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
import { ref, reactive, onMounted, nextTick, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Minus,
  Search,
  Refresh,
  OfficeBuilding,
  Shop,
  Share,
  User,
  Edit,
  Delete
} from '@element-plus/icons-vue'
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
.organization-management {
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

  .org-name-cell {
    display: flex;
    align-items: center;
    gap: 8px;

    .org-icon {
      &.headquarters {
        color: #f56c6c;
      }

      &.store {
        color: #67c23a;
      }

      &.dept {
        color: #e6a23c;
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
