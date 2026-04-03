<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.menu.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.menu.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button type="primary" @click="handleAdd">
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.menu.addMenu') }}
        </el-button>
        <el-button @click="handleExpandAll">
          <Icon :name="isExpandAll ? 'ChevronsUp' : 'ChevronsDown'" :size="14" />
          {{ isExpandAll ? t('systemMgmt.menu.collapseAll') : t('systemMgmt.menu.expandAll') }}
        </el-button>
        <el-button @click="handleRefresh">
          <Icon name="RefreshCw" :size="14" />
          {{ t('common.refresh') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :model="searchForm" :inline="true">
        <el-form-item :label="t('systemMgmt.menu.menuName')">
          <el-input
            v-model="searchForm.menuName"
            :placeholder="t('systemMgmt.menu.menuNamePlaceholder')"
            clearable
            @clear="handleSearch"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="searchForm.status"
            :placeholder="t('systemMgmt.menu.menuStatus')"
            clearable
            @clear="handleSearch"
            @change="handleSearch"
          >
            <el-option :label="t('systemMgmt.common.enable')" :value="1" />
            <el-option :label="t('systemMgmt.common.disable')" :value="0" />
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
        <h3 class="table-title">{{ t('systemMgmt.menu.menuList') }}</h3>
      </div>

      <el-table
        v-loading="loading"
        :data="menuList"
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        :default-expand-all="isExpandAll"
        border
        class="data-table"
      >
        <el-table-column prop="menuName" :label="t('systemMgmt.menu.menuName')" min-width="200">
          <template #default="{ row }">
            <div class="menu-name-cell">
              <Icon v-if="row.icon" :name="getIconName(row.icon)" :size="16" class="menu-icon" />
              <span>{{ row.menuName }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="menuType" :label="t('systemMgmt.menu.menuType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getMenuTypeTagType(row.menuType)" size="small">
              {{ getMenuTypeText(row.menuType) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="orderNum" :label="t('systemMgmt.menu.orderNum')" width="80" align="center" sortable />

        <el-table-column prop="path" :label="t('systemMgmt.menu.routePath')" min-width="150" show-overflow-tooltip />

        <el-table-column prop="component" :label="t('systemMgmt.menu.component')" min-width="150" show-overflow-tooltip />

        <el-table-column prop="perms" :label="t('systemMgmt.menu.perms')" min-width="150" show-overflow-tooltip />

        <el-table-column prop="status" :label="t('common.status')" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="handleStatusChange(row)"
            />
          </template>
        </el-table-column>

        <el-table-column prop="createTime" :label="t('common.createTime')" width="160" sortable />

        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="delete">
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                      {{ t('common.delete') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.menuType !== 'F'" command="addChild" divided>
                      <Icon name="Plus" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.menu.addChildMenu') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="800px"
      append-to-body
      destroy-on-close
      :close-on-click-modal="false"
      class="menu-form-dialog"
    >
      <el-form
        ref="menuFormRef"
        :model="menuForm"
        :rules="menuRules"
        label-width="120px"
      >
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('systemMgmt.menu.parentMenu')">
              <el-tree-select
                v-model="menuForm.parentId"
                :data="menuTreeOptions"
                :props="{ label: 'menuName', value: 'id' }"
                value-key="id"
                :placeholder="t('systemMgmt.menu.parentMenuPlaceholder')"
                check-strictly
                clearable
                :teleported="false"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.menuType')" prop="menuType">
              <el-radio-group v-model="menuForm.menuType">
                <el-radio value="M">{{ t('systemMgmt.menu.typeDir') }}</el-radio>
                <el-radio value="C">{{ t('systemMgmt.menu.typeMenu') }}</el-radio>
                <el-radio value="F">{{ t('systemMgmt.menu.typeBtn') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.menuName')" prop="menuName">
              <el-input v-model="menuForm.menuName" :placeholder="t('systemMgmt.menu.menuNamePlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20" v-if="menuForm.menuType !== 'F'">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.routePath')" prop="path">
              <el-input v-model="menuForm.path" :placeholder="t('systemMgmt.menu.routePathPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.displayOrder')" prop="orderNum">
              <el-input-number
                v-model="menuForm.orderNum"
                :min="0"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20" v-if="menuForm.menuType === 'C'">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.component')" prop="component">
              <el-input v-model="menuForm.component" :placeholder="t('systemMgmt.menu.componentPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.menuIcon')">
              <el-input v-model="menuForm.icon" :placeholder="t('systemMgmt.menu.iconPlaceholder')">
                <template #prepend>
                  <Icon :name="menuForm.icon || 'Menu'" :size="16" />
                </template>
              </el-input>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('systemMgmt.menu.perms')" prop="perms" v-if="menuForm.menuType !== 'M'">
              <el-input v-model="menuForm.perms" :placeholder="t('systemMgmt.menu.permsPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20" v-if="menuForm.menuType !== 'F'">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.visibleStatus')">
              <el-radio-group v-model="menuForm.visible">
                <el-radio :value="1">{{ t('systemMgmt.menu.show') }}</el-radio>
                <el-radio :value="0">{{ t('systemMgmt.menu.hide') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.menu.menuStatus')">
              <el-radio-group v-model="menuForm.status">
                <el-radio :value="1">{{ t('systemMgmt.common.enable') }}</el-radio>
                <el-radio :value="0">{{ t('systemMgmt.common.disable') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('common.remark')">
              <el-input
                v-model="menuForm.remark"
                type="textarea"
                :rows="3"
                :placeholder="t('systemMgmt.menu.remarkPlaceholder')"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
            {{ t('common.confirm') }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getMenuTree,
  getMenuInfo,
  createMenu,
  updateMenu,
  deleteMenu,
  updateMenuStatus
} from '@/api/menu'

const { t } = useI18n()

// 图标名称映射（Element Plus -> Lucide）
const iconNameMap = {
  'Setting': 'Settings',
  'User': 'User',
  'UserFilled': 'User',
  'OfficeBuilding': 'Building2',
  'Document': 'FileText',
  'Grid': 'Grid3x3',
  'Shop': 'ShoppingBag',
  'Money': 'DollarSign',
  'Promotion': 'Megaphone',
  'Bell': 'Bell',
  'Ticket': 'Ticket',
  'TrendCharts': 'TrendingUp',
  'Histogram': 'BarChart3',
  'DataBoard': 'LayoutDashboard',
  'House': 'Home',
  'Lock': 'Lock',
  'Menu': 'Menu',
  'Edit': 'Edit',
  'VideoPlay': 'Play',
  'Guide': 'Compass',
  'Monitor': 'Monitor',
  'Key': 'Key',
  'List': 'List',
  'Finished': 'CheckCircle2',
  'Tickets': 'Tickets',
  'Plus': 'Plus',
  'Refresh': 'RefreshCw',
  'Search': 'Search',
  'system': 'Settings',
  'user': 'User',
  'peoples': 'Users',
  'tree-table': 'Table',
  'tree': 'GitBranch',
  'build': 'Building2',
  'list': 'List',
  'component': 'Package',
  'video': 'Play',
  'example': 'Code',
  'edit': 'Edit',
  'people': 'Users',
  'guide': 'Compass',
  'documentation': 'FileText',
  'form': 'FileEdit',
  'monitor': 'Monitor',
  'money': 'DollarSign',
  'chart': 'BarChart3',
  'dashboard': 'LayoutDashboard'
}

const getIconName = (iconName) => {
  if (!iconName) return 'Menu'
  return iconNameMap[iconName] || 'Menu'
}

// 响应式数据
const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const isExpandAll = ref(false)
const menuList = ref([])
const menuTreeOptions = ref([])

// 搜索表单
const searchForm = reactive({
  menuName: '',
  status: null
})

// 菜单表单
const menuForm = reactive({
  id: null,
  parentId: 0,
  menuName: '',
  menuType: 'M',
  orderNum: 0,
  path: '',
  component: '',
  icon: '',
  perms: '',
  visible: 1,
  status: 1,
  remark: ''
})

const menuFormRef = ref(null)

// 表单验证规则
const menuRules = computed(() => ({
  menuName: [
    { required: true, message: t('systemMgmt.menu.menuNameRequired'), trigger: 'blur' },
    { min: 2, max: 50, message: t('systemMgmt.menu.menuNameLength'), trigger: 'blur' }
  ],
  menuType: [
    { required: true, message: t('systemMgmt.menu.menuTypeRequired'), trigger: 'change' }
  ],
  orderNum: [
    { required: true, message: t('systemMgmt.menu.orderNumRequired'), trigger: 'blur' }
  ],
  path: [
    { required: true, message: t('systemMgmt.menu.routePathRequired'), trigger: 'blur' }
  ]
}))

// 计算属性
const dialogTitle = computed(() => {
  return menuForm.id ? t('systemMgmt.menu.editMenu') : t('systemMgmt.menu.addMenu')
})

// 方法
const getMenuTypeText = (type) => {
  const typeMap = {
    'M': t('systemMgmt.menu.typeDir'),
    'C': t('systemMgmt.menu.typeMenu'),
    'F': t('systemMgmt.menu.typeBtn')
  }
  return typeMap[type] || ''
}

const getMenuTypeTagType = (type) => {
  const typeMap = {
    'M': 'info',
    'C': 'success',
    'F': 'warning'
  }
  return typeMap[type] || 'info'
}

const loadMenuList = async () => {
  try {
    loading.value = true
    const { data } = await getMenuTree()
    menuList.value = data || []

    menuTreeOptions.value = [
      { id: 0, menuName: t('systemMgmt.menu.mainDir'), children: data || [] }
    ]
  } catch (error) {
    console.error('loadMenuList failed:', error)
    ElMessage.error(t('systemMgmt.menu.fetchFailed'))
  } finally {
    loading.value = false
  }
}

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

const handleSearch = () => {
  loadMenuList()
}

const handleReset = () => {
  searchForm.menuName = ''
  searchForm.status = null
  loadMenuList()
}

const handleRefresh = () => {
  loadMenuList()
}

const handleExpandAll = () => {
  isExpandAll.value = !isExpandAll.value
}

const handleAdd = () => {
  resetForm()
  dialogVisible.value = true
}

const handleAddChild = (row) => {
  resetForm()
  menuForm.parentId = row.id
  dialogVisible.value = true
}

const handleEdit = async (row) => {
  try {
    const { data } = await getMenuInfo(row.id)
    Object.assign(menuForm, data)
    dialogVisible.value = true
  } catch (error) {
    console.error('getMenuInfo failed:', error)
    ElMessage.error(t('systemMgmt.menu.fetchInfoFailed'))
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.menu.deleteConfirm', { name: row.menuName }),
    t('systemMgmt.menu.deleteWarning'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      await deleteMenu(row.id)
      ElMessage.success(t('common.deleteSuccess'))
      loadMenuList()
    } catch (error) {
      console.error('deleteMenu failed:', error)
      ElMessage.error(t('systemMgmt.menu.deleteFailed'))
    }
  }).catch(() => {})
}

const handleStatusChange = async (row) => {
  try {
    await updateMenuStatus(row.id, row.status)
    ElMessage.success(t('systemMgmt.menu.statusUpdateSuccess'))
  } catch (error) {
    console.error('updateMenuStatus failed:', error)
    ElMessage.error(t('systemMgmt.menu.statusUpdateFailed'))
    row.status = row.status === 1 ? 0 : 1
  }
}

const handleSubmit = async () => {
  if (!menuFormRef.value) return

  try {
    await menuFormRef.value.validate()

    submitLoading.value = true

    const formData = { ...menuForm }
    delete formData.id

    if (menuForm.id) {
      await updateMenu({ ...formData, id: menuForm.id })
      ElMessage.success(t('systemMgmt.menu.updateSuccess'))
    } else {
      await createMenu(formData)
      ElMessage.success(t('systemMgmt.menu.createSuccess'))
    }

    dialogVisible.value = false
    loadMenuList()
  } catch (error) {
    if (error.message) {
      console.error('Form validation failed:', error)
    } else {
      console.error('submitMenu failed:', error)
      ElMessage.error(t('common.operationFailed'))
    }
  } finally {
    submitLoading.value = false
  }
}

const resetForm = () => {
  if (menuFormRef.value) {
    menuFormRef.value.resetFields()
  }
  Object.assign(menuForm, {
    id: null,
    parentId: 0,
    menuName: '',
    menuType: 'M',
    orderNum: 0,
    path: '',
    component: '',
    icon: '',
    perms: '',
    visible: 1,
    status: 1,
    remark: ''
  })
}

// 生命周期
onMounted(() => {
  loadMenuList()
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

.data-table {
  :deep(.el-table__header-wrapper) {
    .el-table__header {
      background-color: var(--bg-page);
    }
  }
}

.menu-name-cell {
  display: flex;
  align-items: center;
  gap: var(--space-sm);

  .menu-icon {
    color: var(--primary);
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

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-sm);
}
</style>

<style lang="scss">
.menu-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
