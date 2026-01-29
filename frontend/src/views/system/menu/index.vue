<template>
  <div class="menu-management">
    <!-- 页面标题和操作按钮 -->
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">菜单管理</h2>
        <p class="page-description">管理系统菜单结构和权限配置</p>
      </div>
      <div class="header-right">
        <el-button type="primary" @click="handleAdd" :icon="Plus">
          新增菜单
        </el-button>
        <el-button @click="handleExpandAll">
          {{ isExpandAll ? '收起全部' : '展开全部' }}
        </el-button>
        <el-button @click="handleRefresh" :icon="Refresh">
          刷新
        </el-button>
      </div>
    </div>

    <!-- 搜索栏 -->
    <div class="search-bar">
      <el-form :model="searchForm" inline>
        <el-form-item label="菜单名称">
          <el-input
            v-model="searchForm.menuName"
            placeholder="请输入菜单名称"
            clearable
            @clear="handleSearch"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select
            v-model="searchForm.status"
            placeholder="菜单状态"
            clearable
            @clear="handleSearch"
            @change="handleSearch"
          >
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch" :icon="Search">
            搜索
          </el-button>
          <el-button @click="handleReset" :icon="RefreshLeft">
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 菜单表格 -->
    <div class="table-container">
      <el-table
        v-loading="loading"
        :data="menuList"
        row-key="id"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        :default-expand-all="isExpandAll"
        border
        stripe
      >
        <el-table-column prop="menuName" label="菜单名称" min-width="200">
          <template #default="{ row }">
            <div class="menu-name-cell">
              <el-icon v-if="row.icon" class="menu-icon">
                <component :is="getIconComponent(row.icon)" />
              </el-icon>
              <span>{{ row.menuName }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="menuType" label="菜单类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag
              :type="getMenuTypeTagType(row.menuType)"
              size="small"
            >
              {{ getMenuTypeText(row.menuType) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="orderNum" label="排序" width="80" align="center" />

        <el-table-column prop="path" label="路由地址" min-width="150" />

        <el-table-column prop="component" label="组件路径" min-width="150" />

        <el-table-column prop="perms" label="权限标识" min-width="150" />

        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="handleStatusChange(row)"
            />
          </template>
        </el-table-column>

        <el-table-column prop="createTime" label="创建时间" width="160" />

        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              size="small"
              @click="handleAddChild(row)"
              v-if="row.menuType !== 'F'"
            >
              新增
            </el-button>
            <el-button
              type="primary"
              link
              size="small"
              @click="handleEdit(row)"
            >
              编辑
            </el-button>
            <el-button
              type="danger"
              link
              size="small"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="menuFormRef"
        :model="menuForm"
        :rules="menuRules"
        label-width="120px"
      >
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="上级菜单">
              <el-tree-select
                v-model="menuForm.parentId"
                :data="menuTreeOptions"
                :props="{ label: 'menuName', value: 'id' }"
                value-key="id"
                placeholder="选择上级菜单"
                check-strictly
                clearable
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="菜单类型" prop="menuType">
              <el-radio-group v-model="menuForm.menuType">
                <el-radio label="M">目录</el-radio>
                <el-radio label="C">菜单</el-radio>
                <el-radio label="F">按钮</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="菜单名称" prop="menuName">
              <el-input v-model="menuForm.menuName" placeholder="请输入菜单名称" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20" v-if="menuForm.menuType !== 'F'">
          <el-col :span="12">
            <el-form-item label="路由地址" prop="path">
              <el-input v-model="menuForm.path" placeholder="请输入路由地址" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示排序" prop="orderNum">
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
            <el-form-item label="组件路径" prop="component">
              <el-input v-model="menuForm.component" placeholder="请输入组件路径" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="菜单图标">
              <el-input v-model="menuForm.icon" placeholder="请输入图标名称">
                <template #prepend>
                  <el-icon v-if="menuForm.icon">
                    <component :is="menuForm.icon" />
                  </el-icon>
                  <el-icon v-else><Menu /></el-icon>
                </template>
              </el-input>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="权限标识" prop="perms" v-if="menuForm.menuType !== 'M'">
              <el-input v-model="menuForm.perms" placeholder="请输入权限标识，如：system:user:list" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20" v-if="menuForm.menuType !== 'F'">
          <el-col :span="12">
            <el-form-item label="显示状态">
              <el-radio-group v-model="menuForm.visible">
                <el-radio :label="0">显示</el-radio>
                <el-radio :label="1">隐藏</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="菜单状态">
              <el-radio-group v-model="menuForm.status">
                <el-radio :label="1">启用</el-radio>
                <el-radio :label="0">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input
                v-model="menuForm.remark"
                type="textarea"
                :rows="3"
                placeholder="请输入备注信息"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
            确定
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Refresh,
  Search,
  RefreshLeft,
  Menu,
  Setting,
  User,
  UserFilled,
  OfficeBuilding,
  Document,
  Grid,
  Shop,
  Money,
  Promotion,
  Bell,
  Ticket,
  TrendCharts,
  Histogram,
  DataBoard,
  House,
  Lock,
  Edit,
  VideoPlay,
  Guide,
  Monitor,
  Key,
  List,
  Finished,
  Tickets
} from '@element-plus/icons-vue'

// 图标映射表
const iconComponents = {
  'Setting': Setting,
  'User': User,
  'UserFilled': UserFilled,
  'OfficeBuilding': OfficeBuilding,
  'Document': Document,
  'Grid': Grid,
  'Shop': Shop,
  'Money': Money,
  'Promotion': Promotion,
  'Bell': Bell,
  'Ticket': Ticket,
  'TrendCharts': TrendCharts,
  'Histogram': Histogram,
  'DataBoard': DataBoard,
  'House': House,
  'Lock': Lock,
  'Menu': Menu,
  'Edit': Edit,
  'VideoPlay': VideoPlay,
  'Guide': Guide,
  'Monitor': Monitor,
  'Key': Key,
  'List': List,
  'Finished': Finished,
  'Tickets': Tickets,
  'Plus': Plus,
  'Refresh': Refresh,
  'Search': Search,
  // 后端图标名称映射
  'system': Setting,
  'user': UserFilled,
  'peoples': User,
  'tree-table': Menu,
  'tree': OfficeBuilding,
  'build': OfficeBuilding,
  'list': Document,
  'component': Grid,
  'video': VideoPlay,
  'example': Promotion,
  'edit': Edit,
  'people': User,
  'guide': Guide,
  'documentation': Document,
  'form': Document,
  'monitor': Monitor,
  'money': Money,
  'chart': Histogram,
  'dashboard': DataBoard
}

// 获取图标组件
const getIconComponent = (iconName) => {
  if (!iconName) return null
  return iconComponents[iconName] || Menu
}
import {
  getMenuTree,
  getMenuInfo,
  createMenu,
  updateMenu,
  deleteMenu,
  updateMenuStatus
} from '@/api/menu'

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
  visible: '0',
  status: '1',
  remark: ''
})

// 表单引用
const menuFormRef = ref(null)

// 表单验证规则
const menuRules = {
  menuName: [
    { required: true, message: '请输入菜单名称', trigger: 'blur' },
    { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
  ],
  menuType: [
    { required: true, message: '请选择菜单类型', trigger: 'change' }
  ],
  orderNum: [
    { required: true, message: '请输入显示排序', trigger: 'blur' }
  ],
  path: [
    { required: true, message: '请输入路由地址', trigger: 'blur' }
  ]
}

// 计算属性
const dialogTitle = computed(() => {
  return menuForm.id ? '编辑菜单' : '新增菜单'
})

// 方法
const getMenuTypeText = (type) => {
  const typeMap = {
    'M': '目录',
    'C': '菜单',
    'F': '按钮'
  }
  return typeMap[type] || '未知'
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

    // 构建树形选择器选项
    menuTreeOptions.value = [
      { id: 0, menuName: '主目录', children: data || [] }
    ]
  } catch (error) {
    console.error('获取菜单列表失败:', error)
    ElMessage.error('获取菜单列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  // TODO: 实现搜索逻辑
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
    console.error('获取菜单信息失败:', error)
    ElMessage.error('获取菜单信息失败')
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除菜单"${row.menuName}"吗？删除后不可恢复！`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await deleteMenu(row.id)
      ElMessage.success('删除成功')
      loadMenuList()
    } catch (error) {
      console.error('删除菜单失败:', error)
      ElMessage.error('删除菜单失败')
    }
  }).catch(() => {
    // 用户取消删除
  })
}

const handleStatusChange = async (row) => {
  try {
    await updateMenuStatus(row.id, row.status)
    ElMessage.success('状态更新成功')
  } catch (error) {
    console.error('更新状态失败:', error)
    ElMessage.error('更新状态失败')
    // 恢复原状态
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
      ElMessage.success('更新成功')
    } else {
      await createMenu(formData)
      ElMessage.success('创建成功')
    }

    dialogVisible.value = false
    loadMenuList()
  } catch (error) {
    if (error.message) {
      console.error('表单验证失败:', error)
    } else {
      console.error('提交失败:', error)
      ElMessage.error('操作失败')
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
    visible: '0',
    status: '1',
    remark: ''
  })
}

// 生命周期
onMounted(() => {
  loadMenuList()
})
</script>

<style lang="scss" scoped>
.menu-management {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;

  .header-left {
    .page-title {
      margin: 0 0 8px 0;
      font-size: 24px;
      font-weight: 600;
      color: #303133;
    }

    .page-description {
      margin: 0;
      color: #909399;
      font-size: 14px;
    }
  }

  .header-right {
    display: flex;
    gap: 12px;
  }
}

.search-bar {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  margin-bottom: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.table-container {
  background: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.menu-name-cell {
  display: flex;
  align-items: center;
  gap: 8px;

  .menu-icon {
    font-size: 16px;
    color: #409EFF;
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>