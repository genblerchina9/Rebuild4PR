<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.businessType.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.businessType.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('base:businessType:add')"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.businessType.addType') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('common.search')">
          <el-input
            v-model="searchKeyword"
            :placeholder="t('systemMgmt.businessType.searchPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select v-model="filterStatus" :placeholder="t('systemMgmt.businessType.statusPlaceholder')" clearable style="width: 100px">
            <el-option :label="t('common.enable')" :value="1" />
            <el-option :label="t('common.disable')" :value="0" />
          </el-select>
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
        <h3 class="table-title">{{ t('systemMgmt.businessType.typeList') }}</h3>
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
        :data="filteredList"
        v-loading="loading"
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        ref="typeTable"
        :default-expand-all="expandAll"
        border
        class="data-table"
      >
        <el-table-column prop="typeName" :label="t('systemMgmt.businessType.typeName')" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="type-name-cell">
              <span
                class="color-dot"
                :style="{ backgroundColor: row.color || '#909399' }"
              />
              <Icon
                v-if="row.icon"
                :name="row.icon"
                :size="16"
                class="type-icon"
              />
              <span class="type-name-text">{{ row.typeName }}</span>
              <el-tag v-if="isRootNode(row)" type="warning" size="small" effect="light">{{ t('systemMgmt.businessType.topLevel') }}</el-tag>
              <el-tag v-else-if="row.children && row.children.length > 0" type="info" size="small" effect="light">
                {{ t('systemMgmt.businessType.childItems', { count: row.children.length }) }}
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="typeCode" :label="t('systemMgmt.businessType.typeCode')" width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <el-text type="info" size="small">{{ row.typeCode }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="level" :label="t('systemMgmt.businessType.level')" width="60" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">L{{ row.level || 1 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="color" :label="t('systemMgmt.businessType.color')" width="80" align="center">
          <template #default="{ row }">
            <div class="color-preview" :style="{ backgroundColor: row.color || '#909399' }" />
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" :label="t('systemMgmt.businessType.sortOrder')" width="60" align="center" sortable />
        <el-table-column prop="status" :label="t('common.status')" width="70" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('base:businessType:edit')"
              @change="handleToggleStatus(row)"
              inline-prompt
              :active-text="t('systemMgmt.businessType.activeText')"
              :inactive-text="t('systemMgmt.businessType.inactiveText')"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('base:businessType:edit')">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="addChild" v-if="hasPermission('base:businessType:add')">
                      <Icon name="Plus" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.businessType.addChildBtn') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" v-if="hasPermission('base:businessType:delete')">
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

    <!-- 业态分类编辑对话框 -->
    <BusinessTypeForm
      v-model="formDialogVisible"
      :businessType="currentType"
      :parentList="typeList"
      :mode="formMode"
      @success="handleFormSuccess"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { businessTypeApi } from '@/api/system/businessType'
import { useUserStore } from '@/stores/user'
import BusinessTypeForm from './components/BusinessTypeForm.vue'

const { t } = useI18n()
const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const typeList = ref([])
const searchKeyword = ref('')
const filterStatus = ref(null)
const expandAll = ref(false)
const typeTable = ref(null)

// 对话框状态
const formDialogVisible = ref(false)

// 当前操作数据
const currentType = ref(null)
const formMode = ref('add')

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 判断是否为根节点
const isRootNode = (row) => {
  return !row.parentId || row.parentId === '0' || row.parentId === 0
}

// 过滤后的列表
const filteredList = computed(() => {
  let result = typeList.value

  // 状态过滤
  if (filterStatus.value !== null) {
    result = filterByStatus(result, filterStatus.value)
  }

  // 关键字过滤
  if (searchKeyword.value) {
    result = filterByKeyword(result, searchKeyword.value.toLowerCase())
  }

  return result
})

// 按状态过滤
const filterByStatus = (list, status) => {
  return list
    .map(item => {
      const matches = item.status === status
      const filteredChildren = item.children ? filterByStatus(item.children, status) : []

      if (matches || filteredChildren.length > 0) {
        return { ...item, children: filteredChildren }
      }
      return null
    })
    .filter(item => item !== null)
}

// 按关键字过滤
const filterByKeyword = (list, keyword) => {
  return list
    .map(item => {
      const matches = item.typeName.toLowerCase().includes(keyword) ||
                      item.typeCode.toLowerCase().includes(keyword)
      const filteredChildren = item.children ? filterByKeyword(item.children, keyword) : []

      if (matches || filteredChildren.length > 0) {
        return { ...item, children: filteredChildren }
      }
      return null
    })
    .filter(item => item !== null)
}

// 展开收起控制
const handleExpandAll = () => {
  expandAll.value = true
  if (typeTable.value) {
    expandAllNodes(typeList.value)
  }
}

const handleCollapseAll = () => {
  expandAll.value = false
  if (typeTable.value) {
    collapseAllNodes(typeList.value)
  }
}

const expandAllNodes = (list) => {
  list.forEach(item => {
    if (typeTable.value) {
      typeTable.value.toggleRowExpansion(item, true)
    }
    if (item.children && item.children.length > 0) {
      expandAllNodes(item.children)
    }
  })
}

const collapseAllNodes = (list) => {
  list.forEach(item => {
    if (typeTable.value) {
      typeTable.value.toggleRowExpansion(item, false)
    }
    if (item.children && item.children.length > 0) {
      collapseAllNodes(item.children)
    }
  })
}

// 更多操作下拉
const handleCommand = (command, row) => {
  switch (command) {
    case 'addChild':
      handleAddChild(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

// 搜索重置
const handleSearch = () => {
  // 搜索由计算属性自动处理
}

const handleReset = () => {
  searchKeyword.value = ''
  filterStatus.value = null
  expandAll.value = false
  fetchTypeList()
}

// 新增一级分类
const handleAdd = () => {
  currentType.value = { parentId: 0, level: 1, status: 1, sortOrder: 0 }
  formMode.value = 'add'
  formDialogVisible.value = true
}

// 添加子级分类
const handleAddChild = (row) => {
  currentType.value = { parentId: row.id, level: (row.level || 1) + 1, status: 1, sortOrder: 0 }
  formMode.value = 'addChild'
  formDialogVisible.value = true
}

// 编辑分类
const handleEdit = (row) => {
  currentType.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

// 删除分类
const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.businessType.deleteConfirm', { name: row.typeName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await businessTypeApi.deleteBusinessType(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchTypeList()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Delete business type failed:', error)
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
  }).catch(() => {})
}

// 切换状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? t('systemMgmt.common.enable') : t('systemMgmt.common.stop')

  try {
    const response = await businessTypeApi.updateBusinessTypeStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchTypeList()
    } else {
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = newStatus === 1 ? 0 : 1
    console.error('Toggle business type status failed:', error)
    ElMessage.error(t('common.operationFailed'))
  }
}

// 表单成功回调
const handleFormSuccess = () => {
  formDialogVisible.value = false
  fetchTypeList()
}

// 获取业态分类列表
const fetchTypeList = async () => {
  loading.value = true
  try {
    const response = await businessTypeApi.getBusinessTypeTree()
    if (response.code === 200) {
      typeList.value = response.data || []
    } else {
      ElMessage.error(response.message || t('systemMgmt.businessType.fetchFailed'))
    }
  } catch (error) {
    console.error('Fetch business type list failed:', error)
    ElMessage.error(t('systemMgmt.businessType.fetchFailed'))
  } finally {
    loading.value = false
  }
}

// 生命周期
onMounted(() => {
  fetchTypeList()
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

.type-name-cell {
  display: flex;
  align-items: center;
  gap: 6px;

  .color-dot {
    width: 10px;
    height: 10px;
    border-radius: 50%;
    flex-shrink: 0;
  }

  .type-icon {
    color: var(--text-secondary);
  }

  .type-name-text {
    font-weight: 400;
  }
}

.color-preview {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  display: inline-block;
  border: 1px solid var(--border-light);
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
