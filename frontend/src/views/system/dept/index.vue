<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.dept.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.dept.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-select
          v-model="filterOrgId"
          :placeholder="t('systemMgmt.dept.orgFilterPlaceholder')"
          clearable
          filterable
          style="width: 200px"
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
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('system:dept:add')"
        >
          <Plus :size="16" />
          {{ t('systemMgmt.dept.addDept') }}
        </el-button>
      </div>
    </div>

    <!-- 左右分栏布局 -->
    <div class="dept-layout">
      <!-- 左侧树面板 -->
      <el-card class="left-panel" :body-style="{ padding: 0, flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden' }">
        <div class="tree-search">
          <el-input
            v-model="filterText"
            :placeholder="t('systemMgmt.dept.searchPlaceholder')"
            clearable
            size="default"
          >
            <template #prefix>
              <Search :size="16" />
            </template>
          </el-input>
        </div>
        <div class="tree-wrapper" v-loading="loading">
          <el-tree
            ref="treeRef"
            :data="deptList"
            :props="{ label: 'deptName', children: 'children' }"
            node-key="id"
            highlight-current
            default-expand-all
            :expand-on-click-node="false"
            :filter-node-method="filterNode"
            @node-click="handleNodeClick"
          >
            <template #default="{ node, data }">
              <div class="tree-node" :class="{ 'is-disabled': data.status === 0 }">
                <Icon :name="getDeptIcon(data)" :size="15" class="tree-node-icon" />
                <span class="tree-node-label">{{ data.deptName }}</span>
                <span v-if="data.deptCode" class="tree-node-code">{{ data.deptCode }}</span>
                <el-tag v-if="data.isLeaf === 1" type="success" size="small" effect="light" class="tree-node-tag">
                  {{ t('systemMgmt.dept.isLeaf') }}
                </el-tag>
                <span v-if="data.status === 0" class="status-dot stopped" />
              </div>
            </template>
          </el-tree>
        </div>
        <div class="tree-footer">
          <el-button text size="small" @click="handleExpandAll">
            <ChevronsDown :size="14" />
            {{ t('systemMgmt.dept.expandAll') }}
          </el-button>
          <el-button text size="small" @click="handleCollapseAll">
            <ChevronsUp :size="14" />
            {{ t('systemMgmt.dept.collapseAll') }}
          </el-button>
        </div>
      </el-card>

      <!-- 右侧详情面板 -->
      <div class="right-panel">
        <!-- 空状态 -->
        <el-card v-if="!selectedDept" key="empty" class="empty-state">
          <div class="empty-content">
            <Building2 :size="48" class="empty-icon" />
            <p class="empty-text">{{ t('systemMgmt.dept.selectNodeTip') || '请从左侧选择一个部门' }}</p>
          </div>
        </el-card>

        <template v-else key="detail">
          <!-- 部门详情卡片 -->
          <el-card class="detail-card">
            <div class="detail-header">
              <div class="detail-title-row">
                <div class="detail-title-left">
                  <Icon :name="getDeptIcon(selectedDept)" :size="22" class="detail-icon" />
                  <h3 class="detail-name">{{ selectedDept.deptName }}</h3>
                  <el-tag v-if="selectedDept.deptCategory" size="small" :type="getDeptCategoryTagType(selectedDept.deptCategory)" effect="light">
                    {{ getDeptCategoryLabel(selectedDept.deptCategory) }}
                  </el-tag>
                  <el-tag v-if="selectedDept.status === 0" type="danger" size="small" effect="light">
                    {{ t('systemMgmt.common.statusStopped') }}
                  </el-tag>
                </div>
                <div class="detail-actions">
                  <el-button size="small" @click="handleViewUsers(selectedDept)">
                    <Users :size="14" />
                    {{ t('systemMgmt.dept.deptUsers') }}
                  </el-button>
                  <el-button size="small" type="primary" @click="handleAddChild" v-if="hasPermission('system:dept:add') && selectedDept.isLeaf !== 1">
                    <Plus :size="14" />
                    {{ t('systemMgmt.dept.addDept') }}
                  </el-button>
                  <el-button size="small" @click="handleEdit(selectedDept)" v-if="hasPermission('system:dept:edit')">
                    <Pencil :size="14" />
                    {{ t('common.edit') }}
                  </el-button>
                  <el-button size="small" type="danger" plain @click="handleDelete(selectedDept)" v-if="hasPermission('system:dept:remove')">
                    <Trash2 :size="14" />
                    {{ t('common.delete') }}
                  </el-button>
                </div>
              </div>
            </div>

            <el-descriptions :column="3" border size="default" class="detail-desc">
              <el-descriptions-item :label="t('systemMgmt.dept.deptCode')">
                <span v-if="selectedDept.deptCode">{{ selectedDept.deptCode }}</span>
                <el-text v-else type="info" size="small">-</el-text>
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.dept.belongOrg')">
                <el-tag v-if="selectedDept.orgId" size="small" effect="plain">{{ getOrgName(selectedDept.orgId) }}</el-tag>
                <el-text v-else type="info" size="small">{{ t('systemMgmt.dept.notBound') }}</el-text>
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.dept.leader')">
                <span v-if="selectedDept.leader">{{ selectedDept.leader }}</span>
                <el-text v-else type="info" size="small">-</el-text>
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.dept.leaderPhone')">
                <span v-if="selectedDept.phone">{{ selectedDept.phone }}</span>
                <el-text v-else type="info" size="small">-</el-text>
              </el-descriptions-item>
              <el-descriptions-item :label="t('common.email')">
                <span v-if="selectedDept.email">{{ selectedDept.email }}</span>
                <el-text v-else type="info" size="small">-</el-text>
              </el-descriptions-item>
              <el-descriptions-item :label="t('systemMgmt.dept.sortOrder')">
                {{ selectedDept.sortOrder ?? '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('common.status')">
                <el-switch
                  :model-value="selectedDept.status"
                  :active-value="1"
                  :inactive-value="0"
                  :disabled="!hasPermission('system:dept:edit')"
                  @change="handleToggleStatus(selectedDept)"
                  inline-prompt
                  :active-text="t('systemMgmt.common.enableShort')"
                  :inactive-text="t('systemMgmt.common.stopShort')"
                  size="small"
                />
              </el-descriptions-item>
              <el-descriptions-item :label="t('common.remark')" :span="2">
                <span v-if="selectedDept.remark">{{ selectedDept.remark }}</span>
                <el-text v-else type="info" size="small">-</el-text>
              </el-descriptions-item>
            </el-descriptions>
          </el-card>

          <!-- 子部门列表 -->
          <el-card v-if="selectedDeptChildren.length > 0" class="children-card">
            <template #header>
              <div class="children-header">
                <span class="children-title">{{ t('systemMgmt.dept.childDeptList') || '子部门列表' }}（{{ selectedDeptChildren.length }}）</span>
              </div>
            </template>
            <el-table :data="selectedDeptChildren" size="default" border style="width: 100%">
              <el-table-column prop="deptName" :label="t('systemMgmt.dept.deptName')" min-width="180" show-overflow-tooltip>
                <template #default="{ row }">
                  <div class="child-name-cell">
                    <Icon :name="getDeptIcon(row)" :size="15" />
                    <span>{{ row.deptName }}</span>
                    <el-tag v-if="row.isLeaf === 1" type="success" size="small" effect="light">{{ t('systemMgmt.dept.isLeaf') }}</el-tag>
                  </div>
                </template>
              </el-table-column>
              <el-table-column prop="deptCode" :label="t('systemMgmt.dept.deptCode')" width="120" show-overflow-tooltip>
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
              <el-table-column prop="sortOrder" :label="t('systemMgmt.dept.sortOrder')" width="60" align="center" />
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
              <el-table-column :label="t('common.operation')" width="100" align="center">
                <template #default="{ row }">
                  <div class="op-cell">
                    <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('system:dept:edit')">{{ t('common.edit') }}</el-button>
                    <el-button link type="danger" size="small" @click="handleDelete(row)" v-if="hasPermission('system:dept:remove')">{{ t('common.delete') }}</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </el-card>

          <!-- 库存地点绑定 -->
          <el-card v-if="isLocationBindingDept" class="location-card">
            <template #header>
              <div class="children-header">
                <span class="children-title">库存地点（{{ deptLocations.length }}）</span>
                <el-button size="small" type="primary" link @click="handleAddLocation" v-if="hasPermission('self:warehouse:create')">
                  <Plus :size="14" />
                  添加地点
                </el-button>
              </div>
            </template>
            <el-table v-loading="locationLoading" :data="deptLocations" size="default" border style="width: 100%">
              <el-table-column prop="warehouseCode" label="地点编码" min-width="130" show-overflow-tooltip />
              <el-table-column prop="warehouseName" label="地点名称" min-width="160" show-overflow-tooltip />
              <el-table-column prop="locationType" label="类型" width="120" align="center">
                <template #default="{ row }">
                  <el-tag size="small" :type="locationTypeTag(row.locationType)">
                    {{ row.locationTypeLabel || row.locationType }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="allowSales" label="允许销售" width="90" align="center">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.allowSales === 1 ? 'success' : 'info'" effect="light">
                    {{ row.allowSales === 1 ? '是' : '否' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="70" align="center">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
                    {{ row.status === 1 ? '启用' : '停用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="80" align="center">
                <template #default="{ row }">
                  <el-button link type="danger" size="small" @click="handleRemoveLocation(row)" v-if="hasPermission('self:warehouse:delete')">移除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </template>
      </div>
    </div>

    <!-- 部门编辑对话框 -->
    <DeptForm
      v-model="deptDialogVisible"
      :dept="currentDept"
      :mode="formMode"
      @success="handleDeptFormSuccess"
    />

    <!-- 部门用户查看对话框 -->
    <DeptUsers
      v-model="usersDialogVisible"
      :dept="currentDept"
    />

    <!-- 添加库存地点对话框 -->
    <el-dialog
      v-model="locationDialogVisible"
      title="添加库存地点"
      width="500px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="locationFormRef" :model="locationForm" :rules="locationFormRules" label-width="90px">
        <el-form-item label="地点编码" prop="warehouseCode">
          <el-input v-model="locationForm.warehouseCode" placeholder="如 WH-001、CTR-DIOR-01" />
        </el-form-item>
        <el-form-item label="地点名称" prop="warehouseName">
          <el-input v-model="locationForm.warehouseName" placeholder="如 中央仓库、Dior专柜" />
        </el-form-item>
        <el-form-item label="地点类型" prop="locationType">
          <el-select v-model="locationForm.locationType" placeholder="请选择" style="width: 100%" :teleported="false">
            <el-option label="仓库" value="WAREHOUSE" />
            <el-option label="柜台" value="COUNTER" />
            <el-option label="采配中心" value="DISTRIBUTION_CENTER" />
          </el-select>
        </el-form-item>
        <el-form-item label="允许销售">
          <el-switch v-model="locationForm.allowSales" :active-value="1" :inactive-value="0" active-text="是" inactive-text="否" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="locationDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="locationSubmitting" @click="handleSubmitLocation">确认添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { deptApi } from '@/api/system/dept'
import { getOrgsForSelect } from '@/api/organization'
import { useUserStore } from '@/stores/user'
import DeptForm from './components/DeptForm.vue'

import DeptUsers from './components/DeptUsers.vue'
import { getLocationByDept, createWarehouse, deleteWarehouse } from '@/api/self/index'

const { t } = useI18n()
const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const deptList = ref([])
const filterOrgId = ref(null)
const orgList = ref([])
const selectedDept = ref(null)

// 树相关
const treeRef = ref(null)
const filterText = ref('')

// 对话框状态
const deptDialogVisible = ref(false)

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

// 选中部门的直接子部门
const selectedDeptChildren = computed(() => {
  if (!selectedDept.value?.children) return []
  return selectedDept.value.children
})

// 库存地点绑定
const LOCATION_BINDING_CATEGORIES = ['SALES', 'PURCHASE', 'WAREHOUSE']
const isLocationBindingDept = computed(() => {
  return selectedDept.value && selectedDept.value.isLeaf === 1 && LOCATION_BINDING_CATEGORIES.includes(selectedDept.value.deptCategory)
})
const deptLocations = ref([])
const locationLoading = ref(false)

const locationTypeTag = (type) => {
  const map = { WAREHOUSE: 'success', COUNTER: 'primary', DISTRIBUTION_CENTER: 'warning' }
  return map[type] || 'info'
}

const loadDeptLocations = async () => {
  if (!selectedDept.value?.id || !isLocationBindingDept.value) {
    deptLocations.value = []
    return
  }
  locationLoading.value = true
  try {
    const res = await getLocationByDept(selectedDept.value.id)
    if (res.code === 200) {
      deptLocations.value = res.data || []
    }
  } catch (e) {
    console.error('Load dept locations failed:', e)
  } finally {
    locationLoading.value = false
  }
}

const handleAddLocation = () => {
  locationForm.warehouseCode = ''
  locationForm.warehouseName = ''
  locationForm.locationType = 'WAREHOUSE'
  locationForm.allowSales = 0
  locationDialogVisible.value = true
}

// 库存地点添加弹窗
const locationDialogVisible = ref(false)
const locationSubmitting = ref(false)
const locationFormRef = ref(null)
const locationForm = reactive({
  warehouseCode: '',
  warehouseName: '',
  locationType: 'WAREHOUSE',
  allowSales: 0
})
const locationFormRules = {
  warehouseCode: [{ required: true, message: '请输入地点编码', trigger: 'blur' }],
  warehouseName: [{ required: true, message: '请输入地点名称', trigger: 'blur' }],
  locationType: [{ required: true, message: '请选择地点类型', trigger: 'change' }]
}

const handleSubmitLocation = async () => {
  if (!locationFormRef.value) return
  try { await locationFormRef.value.validate() } catch { return }

  locationSubmitting.value = true
  try {
    const res = await createWarehouse({
      warehouseCode: locationForm.warehouseCode,
      warehouseName: locationForm.warehouseName,
      locationType: locationForm.locationType,
      allowSales: locationForm.allowSales,
      deptId: selectedDept.value.id,
      orgId: selectedDept.value.orgId,
      status: 1
    })
    if (res.code === 200) {
      ElMessage.success('添加成功')
      locationDialogVisible.value = false
      loadDeptLocations()
    } else {
      ElMessage.error(res.message || '添加失败')
    }
  } catch (e) {
    console.error('Create location failed:', e)
    ElMessage.error('添加失败')
  } finally {
    locationSubmitting.value = false
  }
}

const handleRemoveLocation = (row) => {
  ElMessageBox.confirm(
    `确认移除库存地点「${row.warehouseName}」？移除后该地点将从当前部门解绑。`,
    '移除确认',
    { confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    try {
      const res = await deleteWarehouse(row.id)
      if (res.code === 200) {
        ElMessage.success('移除成功')
        loadDeptLocations()
      } else {
        ElMessage.error(res.message || '移除失败')
      }
    } catch (e) {
      console.error('Remove location failed:', e)
      ElMessage.error('移除失败')
    }
  }).catch(() => {})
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
    OPERATION: 'Settings',
    INVESTMENT: 'TrendingUp'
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
    NORMAL: 'info',
    INVESTMENT: 'warning'
  }
  return typeMap[category]
}

// 部门类型标签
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
    OPERATION:    t('systemMgmt.dept.categoryOperation'),
    INVESTMENT:   t('systemMgmt.dept.categoryInvestment')
  }
  return labelMap[category] || category
}

// 树节点过滤
const filterNode = (value, data) => {
  if (!value) return true
  const keyword = value.toLowerCase()
  return (data.deptName && data.deptName.toLowerCase().includes(keyword)) ||
         (data.deptCode && data.deptCode.toLowerCase().includes(keyword))
}

watch(filterText, (val) => {
  treeRef.value?.filter(val)
})

// 树节点点击
const handleNodeClick = (data) => {
  selectedDept.value = data
  loadDeptLocations()
}

// 展开/收起
const handleExpandAll = () => {
  const tree = treeRef.value
  if (!tree) return
  const nodes = tree.store._getAllNodes()
  nodes.forEach(node => { node.expanded = true })
}

const handleCollapseAll = () => {
  const tree = treeRef.value
  if (!tree) return
  const nodes = tree.store._getAllNodes()
  nodes.forEach(node => { node.expanded = false })
}

// 新增根部门
const handleAdd = () => {
  currentDept.value = null
  formMode.value = 'add'
  deptDialogVisible.value = true
}

// 新增子部门
const handleAddChild = () => {
  if (!selectedDept.value) return
  currentDept.value = { parentId: selectedDept.value.id }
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
        // 如果删除的是选中节点，清空选中
        if (selectedDept.value && String(selectedDept.value.id) === String(row.id)) {
          selectedDept.value = null
        }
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

// 查看部门用户
const handleViewUsers = (row) => {
  currentDept.value = { ...row }
  usersDialogVisible.value = true
}

// 表单成功回调
const handleDeptFormSuccess = () => {
  deptDialogVisible.value = false
  const prevId = selectedDept.value?.id
  fetchDepts().then(() => {
    // 刷新后重新定位选中节点
    if (prevId && deptList.value.length > 0) {
      const found = findDeptInList(deptList.value, prevId)
      if (found) {
        selectedDept.value = found
        nextTick(() => {
          treeRef.value?.setCurrentKey(found.id)
        })
      }
    }
  })
}

// 在树数据中查找部门
const findDeptInList = (list, id) => {
  for (const item of list) {
    if (String(item.id) === String(id)) return item
    if (item.children) {
      const found = findDeptInList(item.children, id)
      if (found) return found
    }
  }
  return null
}

// 获取部门列表
const fetchDepts = async () => {
  loading.value = true
  try {
    const response = await deptApi.getDeptTree(filterOrgId.value || undefined)
    if (response.code === 200) {
      deptList.value = response.data || []
      // 默认选中第一个节点
      if (deptList.value.length > 0 && !selectedDept.value) {
        selectedDept.value = deptList.value[0]
        nextTick(() => {
          treeRef.value?.setCurrentKey(deptList.value[0].id)
        })
      }
    } else {
      ElMessage.error(response.message || t('systemMgmt.dept.fetchFailed'))
    }
  } catch (error) {
    console.error('fetchDepts failed:', error)
    ElMessage.error(t('systemMgmt.dept.fetchFailed'))
  } finally {
    loading.value = false
  }
  // Return a promise-like for chaining
  return Promise.resolve()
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
  selectedDept.value = null
  fetchDepts()
}

// 生命周期
onMounted(async () => {
  await loadOrgs()
  // 默认加载当前登录用户所属组织的数据
  const loginOrgId = userStore.orgId
  if (loginOrgId) {
    filterOrgId.value = Number(loginOrgId)
  }
  fetchDepts()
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
  margin-bottom: var(--space-md);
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
  align-items: center;
}

// 左右分栏
.dept-layout {
  display: flex;
  gap: var(--space-md);
  height: calc(100vh - 180px);
}

// 左侧树面板
.left-panel {
  width: 400px;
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

.tree-node-icon {
  flex-shrink: 0;
  color: var(--text-secondary);
}

.tree-node-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tree-node-code {
  font-size: 11px;
  color: var(--text-secondary);
  flex-shrink: 0;
  margin-left: 2px;
}

.tree-node-tag {
  flex-shrink: 0;
  margin-left: 2px;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-left: auto;

  &.stopped {
    background: var(--el-color-danger, #f56c6c);
  }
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
  :deep(.el-card__body) {
    padding: 0;
  }
}

.detail-header {
  padding: var(--space-md) var(--space-lg);
  border-bottom: 1px solid var(--border-light);
}

.detail-title-row {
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
  :deep(.el-descriptions__body) {
    padding: 0 var(--space-md) var(--space-md);
  }
}

// 子部门列表
.children-card {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;

  :deep(.el-card__header) {
    padding: var(--space-sm) var(--space-md);
    flex-shrink: 0;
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

// 库存地点绑定卡片（与子部门列表卡片样式一致）
.location-card {
  :deep(.el-card__header) {
    padding: var(--space-sm) var(--space-md);
    flex-shrink: 0;
  }

  :deep(.el-card__body) {
    padding: 0;
  }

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
</style>
