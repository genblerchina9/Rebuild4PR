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

    <!-- 左右分栏布局 -->
    <div class="menu-layout">
      <!-- 左侧树面板 -->
      <el-card class="left-panel" :body-style="{ padding: 0, flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden' }">
        <div class="tree-search">
          <el-input
            v-model="filterText"
            :placeholder="t('systemMgmt.menu.searchPlaceholder') || '搜索菜单...'"
            clearable
            size="default"
          >
            <template #prefix>
              <Icon name="Search" :size="16" />
            </template>
          </el-input>
        </div>
        <div class="tree-wrapper" v-loading="loading">
          <el-tree
            ref="treeRef"
            :data="menuList"
            :props="{ label: 'menuName', children: 'children' }"
            node-key="id"
            highlight-current
            :default-expanded-keys="defaultExpandedKeys"
            :expand-on-click-node="false"
            :filter-node-method="filterNode"
            draggable
            :allow-drop="allowDrop"
            :allow-drag="allowDrag"
            @node-click="handleNodeClick"
            @node-drop="handleNodeDrop"
            @node-drag-start="handleDragStart"
            @node-drag-end="handleDragEnd"
          >
            <template #default="{ data }">
              <div class="tree-node" :class="{ 'is-disabled': data.status === 0 || data.menuType === 'F' }">
                <Icon name="GripVertical" :size="12" class="tree-node-drag-handle" />
                <Icon v-if="data.icon" :name="getIconName(data.icon)" :size="15" class="tree-node-icon" />
                <span class="tree-node-label">{{ data.menuName }}</span>
                <el-tag v-if="data.menuType === 'M'" size="small" type="info" effect="plain" class="tree-node-type">目录</el-tag>
                <el-tag v-if="data.menuType === 'C'" size="small" type="success" effect="plain" class="tree-node-type">菜单</el-tag>
                <el-tag v-if="data.menuType === 'F'" size="small" type="warning" effect="plain" class="tree-node-type">按钮</el-tag>
              </div>
            </template>
          </el-tree>
        </div>
        <div class="tree-footer">
          <el-button text size="small" @click="handleExpandAll">
            <Icon name="ChevronsDown" :size="14" />
            {{ t('systemMgmt.menu.expandAll') }}
          </el-button>
          <el-button text size="small" @click="handleCollapseAll">
            <Icon name="ChevronsUp" :size="14" />
            {{ t('systemMgmt.menu.collapseAll') }}
          </el-button>
        </div>
      </el-card>

      <!-- 右侧详情面板 -->
      <div class="right-panel">
        <!-- 空状态 -->
        <el-card v-if="!selectedMenu" key="empty" class="empty-state">
          <div class="empty-content">
            <Icon name="Menu" :size="48" class="empty-icon" />
            <p class="empty-text">请从左侧选择一个菜单节点</p>
          </div>
        </el-card>

        <template v-else key="detail">
          <!-- 菜单详情卡片 -->
          <el-card class="detail-card">
            <template #header>
              <div class="detail-header">
                <div class="detail-title-left">
                  <Icon v-if="selectedMenu.icon" :name="getIconName(selectedMenu.icon)" :size="20" class="detail-icon" />
                  <h3 class="detail-name">{{ selectedMenu.menuName }}</h3>
                  <el-tag v-if="selectedMenu.menuType === 'M'" size="small" type="info">目录</el-tag>
                  <el-tag v-if="selectedMenu.menuType === 'C'" size="small" type="success">菜单</el-tag>
                  <el-tag v-if="selectedMenu.menuType === 'F'" size="small" type="warning">按钮</el-tag>
                  <el-tag v-if="selectedMenu.status === 0" type="danger" size="small" effect="light">停用</el-tag>
                </div>
                <div class="detail-actions">
                  <el-button size="small" @click="handleAddChild(selectedMenu)" v-if="selectedMenu.menuType !== 'F'">
                    <Icon name="Plus" :size="14" />
                    添加子菜单
                  </el-button>
                  <el-button size="small" type="primary" @click="handleEdit(selectedMenu)">
                    <Icon name="Edit" :size="14" />
                    {{ t('common.edit') }}
                  </el-button>
                  <el-button size="small" type="danger" plain @click="handleDelete(selectedMenu)">
                    <Icon name="Trash2" :size="14" />
                    {{ t('common.delete') }}
                  </el-button>
                </div>
              </div>
            </template>
            <el-descriptions :column="3" border size="default" class="detail-desc">
              <el-descriptions-item :label="t('systemMgmt.menu.routePath')" class-name="desc-content-wrap">
                {{ selectedMenu.path || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.menu.component')" class-name="desc-content-wrap">
                {{ selectedMenu.component || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.menu.perms')" class-name="desc-content-wrap">
                {{ selectedMenu.perms || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.menu.displayOrder')">
                {{ selectedMenu.orderNum ?? '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('common.status')">
                <el-switch
                  :model-value="selectedMenu.status"
                  :active-value="1"
                  :inactive-value="0"
                  @change="handleStatusChange(selectedMenu)"
                  inline-prompt
                  active-text="正常"
                  inactive-text="停用"
                  size="small"
                />
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.menu.visibleStatus')">
                {{ selectedMenu.visible === 1 ? '显示' : '隐藏' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('common.remark')" :span="2">
                <el-text type="info" size="small">{{ selectedMenu.remark || '-' }}</el-text>
              </el-descriptions-item>
            </el-descriptions>
          </el-card>

          <!-- 子菜单列表 -->
          <el-card v-if="selectedMenuChildren.length > 0" class="children-card">
            <template #header>
              <div class="children-header">
                <span class="children-title">子菜单（{{ selectedMenuChildren.length }}）</span>
              </div>
            </template>
            <el-table :data="selectedMenuChildren" size="default" border style="width: 100%">
              <el-table-column prop="menuName" label="菜单名称" min-width="200" show-overflow-tooltip>
                <template #default="{ row }">
                  <div class="child-name-cell">
                    <Icon v-if="row.icon" :name="getIconName(row.icon)" :size="15" />
                    <span>{{ row.menuName }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column prop="menuType" label="类型" width="80" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.menuType === 'M'" size="small" type="info">目录</el-tag>
                  <el-tag v-if="row.menuType === 'C'" size="small" type="success">菜单</el-tag>
                  <el-tag v-if="row.menuType === 'F'" size="small" type="warning">按钮</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="orderNum" label="排序" width="60" align="center" />
              <el-table-column prop="path" label="路由路径" min-width="150" show-overflow-tooltip />
              <el-table-column prop="perms" label="权限标识" min-width="150" show-overflow-tooltip />
              <el-table-column prop="status" label="状态" width="70" align="center">
                <template #default="{ row }">
                  <el-switch
                    v-model="row.status"
                    :active-value="1"
                    :inactive-value="0"
                    @change="handleStatusChange(row)"
                    inline-prompt
                    active-text="正常"
                    inactive-text="停用"
                    size="small"
                  />
                </template>
              </el-table-column>
              <el-table-column :label="t('common.operation')" width="120" align="center">
                <template #default="{ row }">
                  <div class="op-cell">
                    <el-button link type="primary" size="small" @click="handleEdit(row)">{{ t('common.edit') }}</el-button>
                    <el-button link type="danger" size="small" @click="handleDelete(row)">{{ t('common.delete') }}</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </template>
      </div>
    </div>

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
import { ref, reactive, onMounted, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getMenuTree,
  getMenuInfo,
  createMenu,
  updateMenu,
  deleteMenu,
  updateMenuStatus,
  updateMenuOrders
} from '@/api/menu'

const { t } = useI18n()

// 图标名称映射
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
const isExpandAll = ref(true)
const menuList = ref([])
const menuTreeOptions = ref([])
const filterText = ref('')
const selectedMenu = ref(null)
const draggingNodeData = ref(null)
const defaultExpandedKeys = ref([])

// 树引用
const treeRef = ref(null)
const menuFormRef = ref(null)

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

// 计算选中菜单的直接子菜单
const selectedMenuChildren = computed(() => {
  if (!selectedMenu.value || !selectedMenu.value.children) return []
  return selectedMenu.value.children
})

// 对话框标题
const dialogTitle = computed(() => {
  return menuForm.id ? t('systemMgmt.menu.editMenu') : t('systemMgmt.menu.addMenu')
})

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

// 树节点过滤
const filterNode = (value, data) => {
  if (!value) return true
  return data.menuName.toLowerCase().includes(value.toLowerCase())
}

watch(filterText, (val) => {
  treeRef.value?.filter(val)
})

// 标记路径是否被用户手动编辑过（编辑时path来自数据库，不应自动覆盖）
const pathManuallyEdited = ref(false)

// 监听菜单名称变化，自动生成路由地址和组件路径
watch(() => menuForm.menuName, (newName) => {
  if (!newName) {
    // 清空时也清空path和component
    if (!menuForm.id) {
      // 只有新增时清空，编辑时保持原值
      menuForm.path = ''
      menuForm.component = ''
    }
    pathManuallyEdited.value = false
    return
  }

  // 如果是编辑模式（已有id），且用户之前手动编辑过path，不覆盖
  if (menuForm.id && pathManuallyEdited.value) return

  // 获取父级路径
  const parentPath = getParentPath(menuForm.parentId)
  const fullPath = generateFullPath(newName, parentPath)

  // 如果path为空或是自动生成的，才更新
  if (!menuForm.path || !pathManuallyEdited.value) {
    menuForm.path = fullPath
    pathManuallyEdited.value = false

    // 检查路径是否重复
    warnPathDuplicate(fullPath)

    // 自动生成component（仅对菜单类型有效）
    if (menuForm.menuType === 'C' && fullPath) {
      menuForm.component = `${fullPath}/index`
    }
  }
})

// 监听路径手动编辑
watch(() => menuForm.path, (newPath, oldPath) => {
  if (newPath && newPath !== oldPath) {
    pathManuallyEdited.value = true
  }
})

// 监听父菜单变化，重新生成路径
watch(() => menuForm.parentId, (newParentId) => {
  if (!menuForm.menuName) return
  // 如果用户没有手动编辑过path，则重新生成
  if (!pathManuallyEdited.value) {
    const parentPath = getParentPath(newParentId)
    menuForm.path = generateFullPath(menuForm.menuName, parentPath)
    warnPathDuplicate(menuForm.path)
    if (menuForm.menuType === 'C') {
      menuForm.component = menuForm.path ? `${menuForm.path}/index` : ''
    }
  }
})

// 监听菜单类型变化
watch(() => menuForm.menuType, (newType) => {
  if (newType === 'C' && menuForm.path && !menuForm.component) {
    menuForm.component = `${menuForm.path}/index`
  }
})

// 加载菜单树
const loadMenuTree = async () => {
  try {
    loading.value = true
    const response = await getMenuTree()
    if (response.code === 200) {
      menuList.value = response.data || []
      menuTreeOptions.value = [
        { id: 0, menuName: t('systemMgmt.menu.mainDir'), children: response.data || [] }
      ]
      // 默认只展开根节点
      defaultExpandedKeys.value = (response.data || []).map(m => m.id)
    } else {
      ElMessage.error(response.message || t('systemMgmt.menu.fetchFailed'))
    }
  } catch (error) {
    console.error('loadMenuTree failed:', error)
    ElMessage.error(t('systemMgmt.menu.fetchFailed'))
  } finally {
    loading.value = false
  }
}

// 树节点点击
const handleNodeClick = (data) => {
  selectedMenu.value = data
}

// 展开/收起
const handleExpandAll = () => {
  const tree = treeRef.value
  if (!tree) return
  isExpandAll.value = !isExpandAll.value
  const nodes = tree.store._getAllNodes()
  nodes.forEach(node => { node.expanded = isExpandAll.value })
}

const handleCollapseAll = () => {
  const tree = treeRef.value
  if (!tree) return
  isExpandAll.value = false
  const nodes = tree.store._getAllNodes()
  nodes.forEach(node => { node.expanded = false })
}

// 拖拽开始
const handleDragStart = (node, event) => {
  draggingNodeData.value = node.data
}

// 拖拽放下限制：按钮节点不能作为拖入目标；不能拖入自己
const allowDrop = (draggingNode, dropNode, type) => {
  if (!draggingNode || !dropNode) return false
  // 按钮节点不能作为拖入目标
  if (dropNode.data.menuType === 'F') return false
  // 不能拖入自己
  if (draggingNode.data.id === dropNode.data.id) return false
  return true
}

// 允许拖拽：按钮(type=F)不能单独拖拽；目录和菜单都可以拖拽（调整顺序或拖入其他目录）
const allowDrag = (node) => {
  // 按钮不允许拖拽（只能跟随父菜单一起移动）
  if (node.data.menuType === 'F') return false
  return true
}

// 根据父ID查找父级路径
const getParentPath = (parentId) => {
  if (!parentId || parentId === 0) return ''
  // 在 menuTreeOptions 中查找（包含顶级"主目录"）
  const findPath = (nodes) => {
    for (const node of nodes) {
      if (node.id === parentId) return node.path || ''
      if (node.children && node.children.length > 0) {
        const found = findPath(node.children)
        if (found) return found
      }
    }
    return ''
  }
  return findPath(menuTreeOptions.value)
}

// 从菜单名称生成路径slug（中文转拼音，用连字符分隔词段）
const generatePathSlug = (name) => {
  if (!name) return ''
  // 如果是纯英文（已有路径），直接返回
  if (/^[a-zA-Z][a-zA-Z0-9/-]*$/.test(name)) return name.toLowerCase()
  // 中文转拼音映射（按词组长短排列，先匹配长词组）
  const chineseToPinyin = {
    // 多字词组优先匹配
    '发票管理': 'invoice', '业态规划': 'business-plan',
    '资源库': 'resource', '驾驶舱': 'dashboard',
    // 常用双字词
    '系统': 'system', '用户': 'user', '角色': 'role', '菜单': 'menu',
    '部门': 'dept', '日志': 'log', '权限': 'perm', '组织': 'org',
    '资产': 'asset', '招商': 'merchant', '合同': 'contract', '营运': 'operation',
    '运营': 'operation', '缴费': 'payment', '能源': 'energy', '报表': 'report',
    '商场': 'mall', '物业': 'property', '营销': 'marketing', '凭证': 'voucher',
    '工作': 'work', '流程': 'flow', '费用': 'fee', '付款': 'pay',
    '通知': 'notification', '打印': 'print', '任务': 'task', '定时': 'schedule',
    '商品': 'product', '品牌': 'brand', '商户': 'merchant', '广场': 'plaza',
    '楼层': 'floor', '工单': 'workorder', '设备': 'device', '抄表': 'meter',
    '单价': 'price', '账单': 'bill', '收款': 'receive', '保证金': 'deposit',
    '发票': 'invoice', '开票': 'invoice',
    '意向': 'intention', '落位': 'placement', '洽谈': 'negotiation',
    '正式': 'formal', '规划': 'planning', '进度': 'progress', '经营': 'business',
    '租户': 'tenant', '租赁': 'rental', '共享': 'shared', '空间': 'space',
    '广告': 'advertising', '仪表': 'meter', '考核': 'assessment',
    '模板': 'template', '配置': 'config', '规则': 'rule', '编码': 'code',
    '业态': 'businessType', '支付': 'payment', '工具': 'tool',
    '账号': 'account', '编辑': 'edit', '查询': 'query', '新增': 'add',
    '删除': 'delete', '导出': 'export', '导入': 'import', '重置': 'reset',
    '分配': 'assign', '查看': 'view', '授权': 'grant', '撤销': 'revoke',
    '管理': 'manage', '设置': 'setting', '首页': 'index',
    '销售': 'sales', '数据': 'data', '现场': 'site', '筹备': 'preparation',
    '进场': 'entry', '验收': 'acceptance', '开业': 'opening', '完工': 'complete',
    '审图': 'blueprint', '审批': 'approve', '提交': 'submit', '审核': 'audit',
    '退场': 'exit', '录入': 'entry', '批量': 'batch', '刷新': 'refresh',
    '生成': 'generate', '登记': 'register', '手动': 'manual', '拆分': 'split',
    '转换': 'convert', '退款': 'refund', '抵扣': 'deduct', '接收': 'receive',
    '扣款': 'deduct', '执行': 'execute', '发起': 'initiate', '激活': 'activate',
    '挂起': 'suspend', '终止': 'terminate', '撤回': 'withdraw', '转办': 'transfer',
    '委托': 'delegate', '签收': 'claim', '完成': 'complete', '作废': 'cancel',
    '旅程': 'journey', '生命周期': 'lifecycle', '档案': 'archive',
    '资源': 'resource', '规划': 'planning', '执行': 'execute',
    '盘点': 'inventory', '仓库': 'warehouse', '记录': 'record',
    '分析': 'analysis', '统计': 'statistics', '监控': 'monitor',
    '审批': 'approve', '预警': 'alert', '提醒': 'remind'
  }

  // 按中文长度降序排列，确保长词组优先匹配
  const sortedEntries = Object.entries(chineseToPinyin)
    .sort((a, b) => b[0].length - a[0].length)

  let result = name.trim()

  // 用空格包裹替换结果，以便后续用连字符分隔
  for (const [cn, py] of sortedEntries) {
    result = result.replace(new RegExp(cn, 'g'), ` ${py} `)
  }

  // 未匹配的中文字符用首字母拼音映射
  const pinyinInitials = {
    '资': 'z', '源': 'y', '库': 'k', '执': 'z', '行': 'x',
    '规': 'g', '划': 'h', '招': 'z', '商': 's', '管': 'g', '理': 'l',
    '合': 'h', '同': 't', '营': 'y', '运': 'y', '物': 'w', '业': 'y',
    '设': 's', '备': 'b', '用': 'y', '户': 'h', '角': 'j', '色': 's',
    '菜': 'c', '单': 'd', '部': 'b', '门': 'm', '日': 'r', '志': 'z',
    '权': 'q', '限': 'x', '组': 'z', '织': 'z', '资': 'z', '产': 'c',
    '报': 'b', '表': 'b', '工': 'g', '作': 'z', '流': 'l', '程': 'c',
    '任': 'r', '务': 'w', '费': 'f', '通': 't', '知': 'z', '打': 'd',
    '印': 'y', '商': 's', '场': 'c', '品': 'p', '牌': 'p', '楼': 'l',
    '层': 'c', '订': 'd', '单': 'd', '能': 'n', '源': 'y', '缴': 'j',
    '付': 'f', '营': 'y', '销': 'x', '数': 's', '据': 'j', '考': 'k',
    '核': 'h', '监': 'j', '控': 'k', '预': 'y', '警': 'j', '提': 't',
    '醒': 'x', '盘': 'p', '点': 'd', '仓': 'c', '储': 'c', '记': 'j',
    '录': 'l', '分': 'f', '析': 'x', '统': 't', '计': 'j'
  }
  result = result.replace(/[一-龥]/g, (ch) => {
    return pinyinInitials[ch] ? ` ${pinyinInitials[ch]} ` : ''
  })

  // 清理：合并空格 → 用连字符连接 → 转小写
  result = result
    .replace(/[^\w\s]/g, '')
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .join('-')
    .toLowerCase()

  return result || ''
}

// 根据父级路径和菜单名称生成完整路径
const generateFullPath = (menuName, parentPath) => {
  const slug = generatePathSlug(menuName)
  if (!slug) return ''
  if (!parentPath) return slug
  return `${parentPath}/${slug}`
}

// 检查路径是否与现有菜单重复（排除当前编辑项）
const isPathDuplicate = (path) => {
  if (!path) return false
  const currentId = menuForm.id ? String(menuForm.id) : ''
  const checkNodes = (nodes) => {
    for (const node of nodes) {
      if (node.path === path && String(node.id) !== currentId) return true
      if (node.children && node.children.length > 0 && checkNodes(node.children)) return true
    }
    return false
  }
  return checkNodes(menuTreeOptions.value)
}

// 路径重复警告（防抖）
let pathDuplicateWarningTimer = null
const warnPathDuplicate = (path) => {
  clearTimeout(pathDuplicateWarningTimer)
  pathDuplicateWarningTimer = setTimeout(() => {
    if (isPathDuplicate(path)) {
      ElMessage.warning(`路径 "${path}" 已存在，请修改以避免重复`)
    }
  }, 500)
}

// 拖拽结束（未成功放置）
const handleDragEnd = () => {
  draggingNodeData.value = null
}

// 拖拽放下
const handleNodeDrop = async (draggingNode, dropNode, dropType) => {
  try {
    const draggingData = draggingNode.data

    // 防御检查
    if (!draggingData.id || !dropNode.data.id) {
      ElMessage.error('拖拽数据无效')
      await loadMenuTree()
      return
    }

    // 所有ID都保持字符串形式，避免JavaScript大数字精度丢失
    // 后端Jackson已配置Long序列化为String，前端收到的JSON中大ID都是字符串
    let newParentId
    let dropTargetName = ''

    if (dropType === 'inner') {
      // inner: 成为 dropTarget 的子节点，parentId = dropTarget.id（直接用字符串）
      newParentId = String(dropNode.data.id)
      dropTargetName = dropNode.data.menuName
    } else {
      // before/after: 保持与 dropTarget 相同的父级
      const rawParentId = dropNode.data.parentId
      newParentId = (rawParentId != null && rawParentId !== '') ? String(rawParentId) : '0'
      // 获取父节点名称
      const parentNode = dropNode.parent
      dropTargetName = parentNode && parentNode.data && parentNode.data.menuName
        ? parentNode.data.menuName
        : (newParentId === '0' ? '根目录' : `ID=${newParentId}`)
    }

    // 验证 newParentId 非空
    if (!newParentId || newParentId === 'NaN') {
      ElMessage.error('拖拽目标无效')
      await loadMenuTree()
      return
    }

    // 计算排序
    let siblings = []

    if (dropType === 'inner') {
      // inner: 直接使用 dropTarget 的 childNodes
      siblings = (dropNode.childNodes || []).map(n => n.data)
      if (!siblings.some(n => String(n.id) === String(draggingData.id))) {
        siblings.push(draggingData)
      }
    } else {
      // before/after: 从 dropNode.parent.childNodes 获取所有同级节点
      const parent = dropNode.parent
      if (!parent || !parent.childNodes || parent.childNodes.length === 0) {
        ElMessage.error('无法获取同级节点')
        await loadMenuTree()
        return
      }

      siblings = parent.childNodes.map(n => n.data)
      const dragIdx = siblings.findIndex(n => String(n.id) === String(draggingData.id))
      const dropIdx = siblings.findIndex(n => String(n.id) === String(dropNode.data.id))

      if (dragIdx < 0 || dropIdx < 0) {
        ElMessage.error('节点位置异常')
        await loadMenuTree()
        return
      }

      // 先移除 draggingNode
      siblings.splice(dragIdx, 1)
      const adjustedDropIdx = dragIdx < dropIdx ? dropIdx - 1 : dropIdx
      const insertIdx = dropType === 'before' ? adjustedDropIdx : adjustedDropIdx + 1
      siblings.splice(insertIdx, 0, draggingData)
    }

    // 重新计算所有同级节点的 orderNum
    // id 和 parentId 都保持字符串形式发送
    const updates = siblings.map((item, index) => ({
      id: String(item.id),
      parentId: newParentId,
      orderNum: index
    }))

    const validUpdates = updates.filter(u => u.id != null)
    if (validUpdates.length === 0) {
      ElMessage.error('没有有效的排序数据')
      await loadMenuTree()
      return
    }

    // ===== 确认提示 =====
    const dropAction = dropType === 'inner'
      ? `将「${draggingData.menuName}」移入「${dropTargetName}」`
      : `将「${draggingData.menuName}」调整到「${dropTargetName}」下`

    try {
      await ElMessageBox.confirm(
        `${dropAction}，共 ${validUpdates.length} 个节点将更新排序，是否确认？`,
        '确认调整',
        {
          confirmButtonText: '确认',
          cancelButtonText: '取消',
          type: 'info'
        }
      )
    } catch {
      // 用户取消，刷新树恢复原状态
      await loadMenuTree()
      ElMessage.info('已取消调整')
      return
    }

    // 用户确认，执行更新
    await updateMenuOrders(validUpdates)
    ElMessage.success('排序更新成功')

    draggingNodeData.value = null
    await loadMenuTree()

    // 恢复选中状态
    nextTick(() => {
      if (treeRef.value) {
        const key = String(draggingData.id)
        treeRef.value.setCurrentKey(key)
        const node = treeRef.value.getNode(key)
        if (node) {
          selectedMenu.value = node.data
        }
      }
    })
  } catch (error) {
    console.error('handleNodeDrop failed:', error)
    ElMessage.error('排序更新失败')
    await loadMenuTree()
  }
}


// 新增根菜单
const handleAdd = () => {
  resetForm()
  menuForm.parentId = 0
  dialogVisible.value = true
}

// 新增子菜单
const handleAddChild = (parent) => {
  resetForm()
  menuForm.parentId = parent.id
  dialogVisible.value = true
}

// 编辑菜单
const handleEdit = async (row) => {
  try {
    const { data } = await getMenuInfo(row.id)
    Object.assign(menuForm, {
      id: data.id,
      parentId: data.parentId || 0,
      menuName: data.menuName,
      menuType: data.menuType,
      orderNum: data.orderNum,
      path: data.path || '',
      component: data.component || '',
      icon: data.icon || '',
      perms: data.perms || '',
      visible: data.visible,
      status: data.status,
      remark: data.remark || ''
    })
    // 编辑时标记path已被手动编辑（已有数据，不应被自动覆盖）
    pathManuallyEdited.value = true
    dialogVisible.value = true
  } catch (error) {
    console.error('getMenuInfo failed:', error)
    ElMessage.error(t('systemMgmt.menu.fetchInfoFailed'))
  }
}

// 删除菜单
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
      if (selectedMenu.value && selectedMenu.value.id === row.id) {
        selectedMenu.value = null
      }
      loadMenuTree()
    } catch (error) {
      console.error('deleteMenu failed:', error)
      ElMessage.error(t('systemMgmt.menu.deleteFailed'))
    }
  }).catch(() => {})
}

// 状态变更
const handleStatusChange = async (row) => {
  try {
    await updateMenuStatus(row.id, row.status)
    ElMessage.success(t('systemMgmt.menu.statusUpdateSuccess'))
    loadMenuTree()
  } catch (error) {
    console.error('updateMenuStatus failed:', error)
    ElMessage.error(t('systemMgmt.menu.statusUpdateFailed'))
    // 回滚
    row.status = row.status === 1 ? 0 : 1
  }
}

// 提交表单
const handleSubmit = async () => {
  if (!menuFormRef.value) return

  try {
    await menuFormRef.value.validate()
    submitLoading.value = true

    // 检查路径是否与现有菜单重复
    if (isPathDuplicate(menuForm.path)) {
      ElMessage.warning(`路径 "${menuForm.path}" 已存在，请修改后再提交`)
      submitLoading.value = false
      return
    }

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
    loadMenuTree()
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

// 重置表单
const resetForm = () => {
  pathManuallyEdited.value = false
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

const handleRefresh = () => {
  loadMenuTree()
}

// 生命周期
onMounted(() => {
  loadMenuTree()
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

// 左右分栏
.menu-layout {
  display: flex;
  gap: var(--space-md);
  height: calc(100vh - 180px);
}

// 左侧树面板
.left-panel {
  width: 340px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
}

.tree-search {
  padding: var(--space-sm) var(--space-md);
  border-bottom: 1px solid var(--border-light);
}

.tree-wrapper {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-xs) 0;
}

.tree-footer {
  display: flex;
  justify-content: center;
  gap: var(--space-sm);
  padding: var(--space-xs) var(--space-sm);
  border-top: 1px solid var(--border-light);
}

// 树节点样式
.tree-node {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
  overflow: hidden;
  font-size: 13px;

  &.is-disabled {
    opacity: 0.5;
  }
}

.tree-node-drag-handle {
  flex-shrink: 0;
  color: var(--text-placeholder);
  cursor: grab;
  opacity: 0.4;
  transition: opacity 0.15s;

  .tree-node:hover & {
    opacity: 1;
  }

  .is-disabled & {
    cursor: not-allowed;
    opacity: 0.2;
  }
}

.tree-node-icon {
  flex-shrink: 0;
  color: var(--text-secondary);
}

.tree-node-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.tree-node-type {
  flex-shrink: 0;
  font-size: 10px;
  padding: 0 4px;
}

// 右侧面板
.right-panel {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  min-width: 0;
}

// 空状态
.empty-state {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-md);
  padding: var(--space-xl) 0;
}

.empty-icon {
  color: var(--text-secondary);
  opacity: 0.3;
}

.empty-text {
  color: var(--text-secondary);
  font-size: var(--font-size-secondary);
  margin: 0;
}

// 详情卡片
.detail-card {
  :deep(.el-card__header) {
    padding: var(--space-sm) var(--space-lg);
  }
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-sm);
}

.detail-title-left {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
}

.detail-icon {
  color: var(--primary);
}

.detail-name {
  font-size: 18px;
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin: 0;
}

.detail-actions {
  display: flex;
  gap: var(--space-xs);
  flex-wrap: wrap;
}

.detail-desc {
  table-layout: fixed;

  :deep(.el-descriptions__body) {
    padding: var(--space-md);
  }

  :deep(.el-descriptions__table) {
    table-layout: fixed;
    width: 100%;
  }

  :deep(.el-descriptions__label) {
    width: 80px !important;
    min-width: 80px !important;
    white-space: nowrap;
  }

  :deep(.desc-content-wrap) {
    word-break: break-all;
    white-space: normal;
    line-height: 1.5;
  }
}

// 子菜单列表
.children-card {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;

  :deep(.el-card__header) {
    padding: var(--space-sm) var(--space-md);
  }

  :deep(.el-card__body) {
    flex: 1;
    overflow-y: auto;
    padding: 0;
  }

  :deep(.el-table) {
    height: 100%;
  }

  // 强制内部 table 元素始终 100% 宽度，拖拽列宽时不会撑大表格
  :deep(.el-table__header),
  :deep(.el-table__body) {
    width: 100% !important;
  }

  :deep(.el-table__header-wrapper) {
    position: sticky;
    top: 0;
    z-index: 2;
    background: var(--bg-card, #fff);
  }
}

.children-header {
  display: flex;
  align-items: center;
}

.children-title {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium);
  color: var(--text-primary);
}

.child-name-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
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
