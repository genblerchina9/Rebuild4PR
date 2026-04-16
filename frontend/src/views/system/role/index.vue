<template>
  <div class="role-management">
    <div class="page-header">
      <h2>{{ t('systemMgmt.role.title') }}</h2>
      <p>{{ t('systemMgmt.role.subtitle') }}</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          {{ t('systemMgmt.role.addRole') }}
        </el-button>
        <div class="search-box">
          <el-input
            v-model="searchKeyword"
            :placeholder="t('systemMgmt.role.searchPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" @click="handleSearch">{{ t('common.search') }}</el-button>
        </div>
      </div>

      <el-table :data="roleList" v-loading="loading" stripe border>
        <el-table-column prop="roleKey" :label="t('systemMgmt.role.roleKey')" width="120" sortable show-overflow-tooltip />
        <el-table-column prop="roleName" :label="t('systemMgmt.role.roleName')" width="150" sortable show-overflow-tooltip />
        <el-table-column prop="description" :label="t('systemMgmt.role.roleDesc')" show-overflow-tooltip />
        <el-table-column prop="status" :label="t('common.status')" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status == 1 ? 'success' : 'danger'">
              {{ row.status == 1 ? t('systemMgmt.common.statusNormal') : t('systemMgmt.common.statusDisabled') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" :label="t('common.createTime')" width="180" sortable />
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
                    <el-dropdown-item command="permissions">
                      <Icon name="Key" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.role.permConfig') }}
                    </el-dropdown-item>
                    <el-dropdown-item :command="row.status == 1 ? 'disable' : 'enable'">
                      <Icon :name="row.status == 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 6px;" />
                      {{ row.status == 1 ? t('systemMgmt.common.disable') : t('systemMgmt.common.enable') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete">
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

      <div class="pagination">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 角色编辑对话框 -->
    <el-dialog
      v-model="roleDialogVisible"
      :title="isEdit ? t('systemMgmt.role.editRole') : t('systemMgmt.role.addRole')"
      width="600px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      @closed="handleRoleDialogClosed"
    >
      <el-form
        ref="roleFormRef"
        :model="roleForm"
        :rules="roleRules"
        label-width="100px"
      >
        <el-form-item :label="t('systemMgmt.role.roleName')" prop="roleName">
          <el-input
            v-model="roleForm.roleName"
            :placeholder="t('systemMgmt.role.roleNamePlaceholder')"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.role.roleKeyAlt')" prop="roleKey">
          <el-input
            v-model="roleForm.roleKey"
            :placeholder="t('systemMgmt.role.roleKeyInputPlaceholder')"
            maxlength="100"
            show-word-limit
            :disabled="isEdit"
          />
          <div class="form-tip">{{ t('systemMgmt.role.roleKeyTip') }}</div>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.role.displayOrder')" prop="roleSort">
          <el-input-number
            v-model="roleForm.roleSort"
            :min="0"
            :max="999"
            controls-position="right"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')" prop="status">
          <el-radio-group v-model="roleForm.status">
            <el-radio :value="1">{{ t('systemMgmt.common.statusNormal') }}</el-radio>
            <el-radio :value="0">{{ t('systemMgmt.common.statusStopped') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input
            v-model="roleForm.remark"
            type="textarea"
            :rows="3"
            :placeholder="t('systemMgmt.role.remarkPlaceholder')"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleCancelRole">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSaveRole" :loading="roleSubmitting">
          {{ isEdit ? t('systemMgmt.common.update') : t('systemMgmt.common.create') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 权限配置对话框 -->
    <el-dialog
      v-model="permissionDialogVisible"
      :title="`${t('systemMgmt.role.permissionConfig')} - ${currentRole?.roleName || ''}`"
      width="900px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      @opened="handleDialogOpened"
      @closed="handleDialogClosed"
    >
      <div class="permission-content" v-if="permissionDialogVisible">
        <el-tabs v-model="activePermissionTab" type="border-card">
          <!-- 权限配置 -->
          <el-tab-pane :label="t('systemMgmt.role.permissionConfig')" name="permissions">
            <div class="permission-section">
              <div class="section-header">
                <h4>{{ t('systemMgmt.role.menuAndPermission') }}</h4>
                <p class="section-desc">{{ t('systemMgmt.role.menuAndPermissionDesc') }}</p>
              </div>
              <el-tree
                ref="permissionTreeRef"
                :data="permissionTree"
                :props="permissionTreeProps"
                show-checkbox
                node-key="id"
                default-expand-all
                class="permission-tree"
              >
                <template #default="{ node, data }">
                  <div class="permission-node" :class="`permission-node-${data.menuType}`">
                    <el-icon class="node-icon" :class="`icon-${data.menuType}`">
                      <component :is="getPermissionIcon(data.menuType, data.perms)" />
                    </el-icon>
                    <span class="node-label">{{ data.menuName }}</span>
                    <el-tag
                      v-if="data.perms && data.menuType === 'F'"
                      size="small"
                      type="info"
                      class="permission-tag"
                    >
                      {{ data.perms }}
                    </el-tag>
                    <el-tag
                      v-else-if="data.menuType"
                      size="small"
                      :type="getMenuTypeTagType(data.menuType)"
                      class="menu-type-tag"
                    >
                      {{ getMenuTypeLabel(data.menuType) }}
                    </el-tag>
                  </div>
                </template>
              </el-tree>
            </div>
          </el-tab-pane>

          <!-- 数据权限 -->
          <el-tab-pane :label="t('systemMgmt.role.dataPermission')" name="data">
            <div class="permission-section">
              <div class="section-header">
                <h4>{{ t('systemMgmt.role.dataAccessScope') }}</h4>
                <p class="section-desc">{{ t('systemMgmt.role.dataAccessScopeDesc') }}</p>
              </div>

              <el-form :model="dataPermissionForm" label-width="140px" class="data-permission-form">
                <el-form-item :label="t('systemMgmt.role.dataScopeRange')">
                  <el-radio-group v-model="dataPermissionForm.dataScope" @change="handleDataScopeChange">
                    <el-radio value="1">
                      <div class="radio-option">
                        <div class="option-title">{{ t('systemMgmt.role.allDataScope') }}</div>
                        <div class="option-desc">{{ t('systemMgmt.role.allDataScopeDesc') }}</div>
                      </div>
                    </el-radio>
                    <el-radio value="2">
                      <div class="radio-option">
                        <div class="option-title">{{ t('systemMgmt.role.customDataScope') }}</div>
                        <div class="option-desc">{{ t('systemMgmt.role.customDataScopeDesc') }}</div>
                      </div>
                    </el-radio>
                    <el-radio value="3">
                      <div class="radio-option">
                        <div class="option-title">{{ t('systemMgmt.role.deptDataScope') }}</div>
                        <div class="option-desc">{{ t('systemMgmt.role.deptDataScopeDesc') }}</div>
                      </div>
                    </el-radio>
                    <el-radio value="4">
                      <div class="radio-option">
                        <div class="option-title">{{ t('systemMgmt.role.deptAndChildDataScope') }}</div>
                        <div class="option-desc">{{ t('systemMgmt.role.deptAndChildDataScopeDesc') }}</div>
                      </div>
                    </el-radio>
                  </el-radio-group>
                </el-form-item>

                <el-form-item v-if="dataPermissionForm.dataScope === '2'" :label="t('systemMgmt.role.customDeptPerm')">
                  <div class="custom-data-scope">
                    <p class="scope-tip">{{ t('systemMgmt.role.selectDeptTip') }}</p>
                    <el-tree
                      ref="deptTreeRef"
                      :data="deptTree"
                      :props="deptTreeProps"
                      show-checkbox
                      node-key="id"
                      default-expand-all
                      :check-strictly="true"
                      class="dept-tree"
                    />
                  </div>
                </el-form-item>
              </el-form>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer>
        <el-button @click="handleCancelPermissions">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSavePermissions" :loading="permissionSaving">
          {{ t('systemMgmt.role.savePermConfig') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getRoleList,
  getRolePermissions,
  assignRolePermissions,
  getPermissionTree,
  deleteRole,
  updateRoleStatus,
  createRole,
  updateRole,
  getRoleById,
  checkRoleNameUnique,
  checkRoleKeyUnique
} from '@/api/role'
import { getDeptTree } from '@/api/dept'

const { t } = useI18n()

// 响应式数据
const loading = ref(false)
const roleList = ref([])
const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const permissionDialogVisible = ref(false)
const currentRole = ref(null)

// 权限相关数据
const activePermissionTab = ref('menu')
const permissionSaving = ref(false)

// 统一权限树
const permissionTree = ref([])
const permissionTreeRef = ref(null)

// 数据权限
const deptTree = ref([])
const deptTreeRef = ref(null)
const dataPermissionForm = reactive({
  dataScope: '1',
  deptIds: []
})

// 当前角色权限数据（用于弹窗打开时设置选中状态）
const currentRolePermissions = ref([])

// 角色表单相关
const roleDialogVisible = ref(false)
const roleFormRef = ref(null)
const isEdit = ref(false)
const roleSubmitting = ref(false)
const roleForm = reactive({
  id: null,
  roleName: '',
  roleKey: '',
  roleSort: 1,
  status: 0,
  remark: ''
})

// Tree组件配置
const permissionTreeProps = {
  children: 'children',
  label: 'menuName',
  disabled: 'disabled'
}

const deptTreeProps = {
  children: 'children',
  label: 'deptName',
  disabled: 'disabled'
}

// 表单验证规则
const roleRules = computed(() => ({
  roleName: [
    { required: true, message: t('systemMgmt.role.roleNameRequired'), trigger: 'blur' },
    { min: 2, max: 50, message: t('systemMgmt.role.roleNameLength'), trigger: 'blur' },
    {
      validator: async (rule, value, callback) => {
        if (!value) {
          callback()
          return
        }
        try {
          const response = await checkRoleNameUnique(value, roleForm.id)
          if (response.code === 200 && !response.data) {
            callback(new Error(t('systemMgmt.role.roleNameExists')))
          } else {
            callback()
          }
        } catch (error) {
          console.error('checkRoleNameUnique failed:', error)
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  roleKey: [
    { required: true, message: t('systemMgmt.role.roleKeyRequired'), trigger: 'blur' },
    { min: 2, max: 100, message: t('systemMgmt.role.roleKeyLength'), trigger: 'blur' },
    {
      validator: async (rule, value, callback) => {
        if (!value) {
          callback()
          return
        }
        try {
          const response = await checkRoleKeyUnique(value, roleForm.id)
          if (response.code === 200 && !response.data) {
            callback(new Error(t('systemMgmt.role.roleKeyExists')))
          } else {
            callback()
          }
        } catch (error) {
          console.error('checkRoleKeyUnique failed:', error)
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  roleSort: [
    { required: true, message: t('systemMgmt.role.roleSortRequired'), trigger: 'blur' },
    { type: 'number', min: 0, max: 999, message: t('systemMgmt.role.roleSortRange'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('systemMgmt.role.statusPlaceholder'), trigger: 'change' }
  ]
}))

// 工具方法
const getFunctionIcon = (perms) => {
  if (!perms) return 'Document'

  if (perms.includes(':list') || perms.includes(':query') || perms.includes(':get')) {
    return 'View'
  } else if (perms.includes(':create') || perms.includes(':add') || perms.includes(':insert')) {
    return 'Plus'
  } else if (perms.includes(':update') || perms.includes(':edit') || perms.includes(':modify')) {
    return 'Edit'
  } else if (perms.includes(':delete') || perms.includes(':remove')) {
    return 'Delete'
  } else if (perms.includes(':export')) {
    return 'Download'
  } else if (perms.includes(':import')) {
    return 'Upload'
  } else if (perms.includes(':approve') || perms.includes(':audit')) {
    return 'Check'
  } else if (perms.includes(':config') || perms.includes(':setting')) {
    return 'Setting'
  }

  return 'Operation'
}

// 数据权限范围变更处理
const handleDataScopeChange = (value) => {
  if (value !== '2') {
    dataPermissionForm.deptIds = []
    if (deptTreeRef.value) {
      deptTreeRef.value.setCheckedKeys([])
    }
  }
}

// 构建统一权限树（包含菜单和功能权限）
const buildUnifiedPermissionTree = (allPermissions) => {
  const buildTree = (items) => {
    return items.map(item => {
      const itemCopy = { ...item }

      if (item.children && item.children.length > 0) {
        itemCopy.children = buildTree(item.children)
      }

      return itemCopy
    })
  }

  return buildTree(allPermissions)
}

// 获取权限图标
const getPermissionIcon = (menuType, perms) => {
  if (menuType === 'M') {
    return 'Folder'
  } else if (menuType === 'C') {
    return 'Document'
  } else if (menuType === 'F') {
    if (perms) {
      if (perms.includes('add') || perms.includes('create')) {
        return 'Plus'
      } else if (perms.includes('edit') || perms.includes('update')) {
        return 'Edit'
      } else if (perms.includes('delete') || perms.includes('remove')) {
        return 'Delete'
      } else if (perms.includes('query') || perms.includes('list') || perms.includes('view')) {
        return 'View'
      } else if (perms.includes('export')) {
        return 'Download'
      } else if (perms.includes('import')) {
        return 'Upload'
      }
    }
    return 'Operation'
  }
  return 'Setting'
}

// 获取菜单类型标签
const getMenuTypeLabel = (menuType) => {
  switch (menuType) {
    case 'M':
      return t('systemMgmt.role.menuTypeDir')
    case 'C':
      return t('systemMgmt.role.menuTypeMenu')
    case 'F':
      return t('systemMgmt.role.menuTypeBtn')
    default:
      return ''
  }
}

// 获取菜单类型标签颜色
const getMenuTypeTagType = (menuType) => {
  switch (menuType) {
    case 'M':
      return 'warning'
    case 'C':
      return 'success'
    case 'F':
      return 'info'
    default:
      return ''
  }
}

// 方法
const handleAdd = () => {
  isEdit.value = false
  resetRoleForm()
  roleDialogVisible.value = true
}

const handleEdit = async (row) => {
  try {
    isEdit.value = true
    loading.value = true

    const response = await getRoleById(row.id)
    if (response.code === 200) {
      const roleData = response.data
      Object.assign(roleForm, {
        id: roleData.id,
        roleName: roleData.roleName,
        roleKey: roleData.roleKey,
        roleSort: roleData.roleSort,
        status: roleData.status,
        remark: roleData.remark || ''
      })
      roleDialogVisible.value = true
    } else {
      ElMessage.error(response.message || t('systemMgmt.role.fetchInfoFailed'))
    }
  } catch (error) {
    console.error('getRoleById failed:', error)
    ElMessage.error(t('systemMgmt.role.fetchInfoFailed'))
  } finally {
    loading.value = false
  }
}

// 重置角色表单
const resetRoleForm = () => {
  Object.assign(roleForm, {
    id: null,
    roleName: '',
    roleKey: '',
    roleSort: 1,
    status: 1,
    remark: ''
  })
  if (roleFormRef.value) {
    roleFormRef.value.clearValidate()
  }
}

const handlePermissions = async (row) => {
  try {
    loading.value = true
    currentRole.value = row

    // 重置表单数据
    activePermissionTab.value = 'permissions'
    dataPermissionForm.dataScope = '1'
    dataPermissionForm.deptIds = []

    // 并行获取所需数据
    const [treeResponse, deptResponse, roleResponse] = await Promise.all([
      getPermissionTree(),
      getDeptTree(),
      getRoleById(row.id)
    ])

    // 处理统一权限树数据
    if (treeResponse.code === 200) {
      const allPermissions = treeResponse.data || []
      permissionTree.value = buildUnifiedPermissionTree(allPermissions)
    } else {
      ElMessage.error(treeResponse.message || t('systemMgmt.role.fetchPermTreeFailed'))
      return
    }

    // 处理部门树数据
    if (deptResponse.code === 200) {
      deptTree.value = deptResponse.data || []
    } else {
      console.warn('getDeptTree failed:', deptResponse.message)
      deptTree.value = []
    }

    // 处理角色已有权限和数据权限
    if (roleResponse.code === 200) {
      const roleData = roleResponse.data

      dataPermissionForm.dataScope = roleData.dataScope?.toString() || '1'

      const permissionResponse = await getRolePermissions(row.id)
      if (permissionResponse.code === 200 && permissionResponse.data) {
        const rolePermissions = permissionResponse.data
        const validPermissions = rolePermissions.filter(id => id && id > 0)
        currentRolePermissions.value = validPermissions
        console.debug('Role permissions loaded:', rolePermissions, 'filtered:', validPermissions)
      } else {
        currentRolePermissions.value = []
      }

      if (dataPermissionForm.dataScope === '2') {
        try {
          const roleDeptIds = []
          await nextTick()
          if (deptTreeRef.value) {
            deptTreeRef.value.setCheckedKeys(roleDeptIds)
          }
          dataPermissionForm.deptIds = roleDeptIds
        } catch (error) {
          console.warn('getRoleDeptPermissions failed:', error)
        }
      }
    } else {
      ElMessage.error(roleResponse.message || t('systemMgmt.role.fetchInfoFailed'))
      return
    }

    await nextTick()

    permissionDialogVisible.value = true
  } catch (error) {
    console.error('openPermissionConfig failed:', error)
    ElMessage.error(t('systemMgmt.role.openPermFailed'))
  } finally {
    loading.value = false
  }
}

const handleSavePermissions = async () => {
  try {
    if (!currentRole.value) {
      ElMessage.error(t('systemMgmt.role.notSelected'))
      return
    }

    permissionSaving.value = true
    const roleId = currentRole.value.id

    let allPermissionIds = []

    if (permissionTreeRef.value) {
      const checkedKeys = permissionTreeRef.value.getCheckedKeys()
      const halfCheckedKeys = permissionTreeRef.value.getHalfCheckedKeys()
      allPermissionIds = [...checkedKeys, ...halfCheckedKeys]
    }

    const validPermissionIds = allPermissionIds.filter(id => id && id > 0)

    const dataScope = parseInt(dataPermissionForm.dataScope)
    let deptIds = []

    if (dataScope === 2 && deptTreeRef.value) {
      const deptCheckedKeys = deptTreeRef.value.getCheckedKeys()
      deptIds = [...deptCheckedKeys]
    }

    const savePromises = []

    if (validPermissionIds.length > 0) {
      savePromises.push(
        assignRolePermissions(roleId, {
          menuIds: validPermissionIds
        })
      )
    }

    savePromises.push(
      updateRole({
        id: roleId,
        dataScope: dataScope.toString(),
        roleName: currentRole.value.roleName,
        roleKey: currentRole.value.roleKey,
        roleSort: currentRole.value.roleSort,
        status: parseInt(currentRole.value.status)
      })
    )

    if (dataScope === 2 && deptIds.length > 0) {
      console.log('Save custom dept permissions:', deptIds)
    }

    const results = await Promise.allSettled(savePromises)

    const failedSaves = results.filter(result => result.status === 'rejected')
    const successfulSaves = results.filter(result => result.status === 'fulfilled')

    if (failedSaves.length === 0) {
      ElMessage.success(t('systemMgmt.role.permSaveSuccess', { count: successfulSaves.length }))
      permissionDialogVisible.value = false
      await getRoleList()
    } else {
      const errors = failedSaves.map(result => {
        const reason = result.reason
        if (reason && reason.response) {
          return reason.response.data?.message || reason.message || t('systemMgmt.role.saveFailed')
        }
        return reason?.message || t('systemMgmt.role.saveFailed')
      })

      if (successfulSaves.length > 0) {
        ElMessage.warning(t('systemMgmt.role.permSavePartial', { success: successfulSaves.length, failed: failedSaves.length, errors: errors.join(', ') }))
      } else {
        ElMessage.error(t('systemMgmt.role.permSaveFailed', { errors: errors.join(', ') }))
      }
    }
  } catch (error) {
    console.error('savePermissions failed:', error)
    if (error.response) {
      ElMessage.error(`${t('systemMgmt.role.saveFailed')}: ${error.response.data?.message || error.message}`)
    } else {
      ElMessage.error(`${t('systemMgmt.role.saveFailed')}: ${error.message}`)
    }
  } finally {
    permissionSaving.value = false
  }
}

const handleCancelPermissions = () => {
  permissionDialogVisible.value = false
}

// 收集树中所有叶子节点的ID
const getLeafNodeIds = (nodes) => {
  const leafIds = new Set()
  const collect = (list) => {
    for (const node of list) {
      if (node.children && node.children.length > 0) {
        collect(node.children)
      } else {
        leafIds.add(node.id)
      }
    }
  }
  collect(nodes)
  return leafIds
}

const handleDialogOpened = () => {
  nextTick(() => {
    if (permissionTreeRef.value && currentRolePermissions.value.length > 0) {
      try {
        // 非 check-strictly 模式下，setCheckedKeys 只对叶子节点生效
        // 如果传入父节点ID会导致其所有子节点被自动全选，所以必须过滤掉非叶子节点
        const leafIds = getLeafNodeIds(permissionTree.value)
        const leafOnlyKeys = currentRolePermissions.value.filter(id => leafIds.has(id))
        permissionTreeRef.value.setCheckedKeys(leafOnlyKeys)

        const checkedKeys = permissionTreeRef.value.getCheckedKeys()
        console.debug('Permission tree checked after dialog open:', checkedKeys)
      } catch (error) {
        console.error('setCheckedKeys failed:', error)
      }
    }
  })
}

const handleDialogClosed = () => {
  currentRole.value = null
  currentRolePermissions.value = []
  activePermissionTab.value = 'menu'
  permissionTree.value = []
  deptTree.value = []
  permissionSaving.value = false

  dataPermissionForm.dataScope = '1'
  dataPermissionForm.deptIds = []

  if (permissionTreeRef.value && typeof permissionTreeRef.value.clearCheckedKeys === 'function') {
    permissionTreeRef.value.clearCheckedKeys()
  }
  if (deptTreeRef.value && typeof deptTreeRef.value.clearCheckedKeys === 'function') {
    deptTreeRef.value.clearCheckedKeys()
  }
}

// 角色表单相关方法
const handleSaveRole = async () => {
  if (!roleFormRef.value) return

  try {
    await roleFormRef.value.validate()
    roleSubmitting.value = true

    const response = isEdit.value
      ? await updateRole(roleForm)
      : await createRole(roleForm)

    if (response.code === 200) {
      ElMessage.success(isEdit.value ? t('systemMgmt.role.roleUpdateSuccess') : t('systemMgmt.role.roleCreateSuccess'))
      roleDialogVisible.value = false
      fetchRoles()
    } else {
      ElMessage.error(response.message || (isEdit.value ? t('systemMgmt.role.roleUpdateFailed') : t('systemMgmt.role.roleCreateFailed')))
    }
  } catch (error) {
    if (error.message) {
      ElMessage.error(error.message)
    } else {
      console.error('saveRole failed:', error)
      ElMessage.error(t('systemMgmt.role.saveFailed'))
    }
  } finally {
    roleSubmitting.value = false
  }
}

const handleCancelRole = () => {
  roleDialogVisible.value = false
}

const handleRoleDialogClosed = () => {
  resetRoleForm()
  if (roleFormRef.value) {
    roleFormRef.value.clearValidate()
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('systemMgmt.role.deleteConfirm', { name: row.roleName }),
      t('common.deleteConfirm'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    )

    const response = await deleteRole(row.id)
    if (response.code === 200) {
      ElMessage.success(t('common.deleteSuccess'))
      fetchRoles()
    } else {
      ElMessage.error(response.message || t('common.deleteFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('deleteRole failed:', error)
      ElMessage.error(t('common.deleteFailed'))
    }
  }
}

const handleToggleStatus = async (row) => {
  try {
    const action = row.status == 1 ? t('systemMgmt.common.disable') : t('systemMgmt.common.enable')
    const newStatus = row.status == 1 ? 0 : 1

    await ElMessageBox.confirm(
      t('systemMgmt.role.toggleStatusConfirm', { action, name: row.roleName }),
      t('systemMgmt.role.toggleStatusTitle', { action }),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    )

    const response = await updateRoleStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchRoles()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('toggleRoleStatus failed:', error)
      ElMessage.error(t('common.operationFailed'))
    }
  }
}

const handleCommand = (command, row) => {
  switch (command) {
    case 'permissions':
      handlePermissions(row)
      break
    case 'disable':
    case 'enable':
      handleToggleStatus(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

const handleSearch = () => {
  currentPage.value = 1
  fetchRoles()
}

const handleSizeChange = (val) => {
  pageSize.value = val
  fetchRoles()
}

const handleCurrentChange = (val) => {
  currentPage.value = val
  fetchRoles()
}

const fetchRoles = async () => {
  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      size: pageSize.value
    }

    if (searchKeyword.value) {
      params.keyword = searchKeyword.value
    }

    const response = await getRoleList(params)
    if (response.code === 200) {
      roleList.value = response.data || []
      total.value = roleList.value.length

      if (searchKeyword.value) {
        const keyword = searchKeyword.value.toLowerCase()
        const filteredRoles = roleList.value.filter(role =>
          role.roleKey?.toLowerCase().includes(keyword) ||
          role.roleName?.toLowerCase().includes(keyword) ||
          role.description?.toLowerCase().includes(keyword)
        )
        total.value = filteredRoles.length
        const start = (currentPage.value - 1) * pageSize.value
        const end = start + pageSize.value
        roleList.value = filteredRoles.slice(start, end)
      } else {
        const start = (currentPage.value - 1) * pageSize.value
        const end = start + pageSize.value
        roleList.value = roleList.value.slice(start, end)
      }
    } else {
      ElMessage.error(response.message || t('systemMgmt.role.fetchFailed'))
    }
  } catch (error) {
    console.error('fetchRoles failed:', error)
    ElMessage.error(t('systemMgmt.role.fetchFailed'))
  } finally {
    loading.value = false
  }
}

// 生命周期
onMounted(() => {
  fetchRoles()
})
</script>

<style lang="scss" scoped>
.role-management {
  padding: 20px;

  .page-header {
    margin-bottom: 20px;

    h2 {
      margin: 0 0 8px 0;
      color: var(--text-primary);
    }

    p {
      margin: 0;
      color: var(--text-secondary);
      font-size: 14px;
    }
  }

  .content-card {
    background: var(--bg-card);
    border-radius: 8px;
    padding: 20px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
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
    }
  }

  .pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 20px;
  }

  .permission-content {
    max-height: 500px;
    overflow-y: auto;
  }

  .permission-section {
    .section-header {
      margin-bottom: 20px;
      padding-bottom: 12px;
      border-bottom: 1px solid var(--border-light);

      h4 {
        margin: 0 0 6px 0;
        color: var(--text-primary);
        font-size: 16px;
        font-weight: 600;
      }

      .section-desc {
        margin: 0;
        color: var(--text-secondary);
        font-size: 13px;
        line-height: 1.4;
      }
    }

    .permission-tree {
      max-height: 400px;
      overflow-y: auto;
      border: 1px solid var(--border-base);
      border-radius: 6px;
      padding: 12px;
      background-color: var(--bg-muted);

      :deep(.el-tree-node__content) {
        padding: 8px 4px;

        &:hover {
          background-color: var(--bg-info-light);
        }
      }

      :deep(.el-tree-node__expand-icon) {
        color: var(--primary);
      }
    }

    .permission-node {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;

      .node-icon {
        font-size: 14px;

        &.icon-M {
          color: #e6a23c;
        }

        &.icon-C {
          color: #67c23a;
        }

        &.icon-F {
          color: var(--primary);
        }
      }

      .node-label {
        flex: 1;
        color: var(--text-regular);
        font-weight: 500;
      }

      .permission-tag {
        font-size: 11px;
        padding: 2px 6px;
        background: var(--bg-info-light);
        border-color: #b3d8ff;
        color: var(--primary);
      }

      .menu-type-tag {
        font-size: 10px;
        padding: 1px 4px;
        opacity: 0.8;
      }
    }
  }

  .data-permission-form {
    .radio-option {
      margin-bottom: 16px;
      padding: 16px;
      border: 1px solid var(--border-base);
      border-radius: 8px;
      transition: all 0.3s;

      &:hover {
        border-color: var(--primary);
        background-color: var(--bg-info-light);
      }

      .option-title {
        font-weight: 600;
        color: var(--text-primary);
        margin-bottom: 4px;
      }

      .option-desc {
        color: var(--text-secondary);
        font-size: 12px;
        line-height: 1.4;
      }
    }

    .custom-data-scope {
      .scope-tip {
        margin: 0 0 12px 0;
        color: var(--text-regular);
        font-size: 13px;
      }

      .dept-tree {
        max-height: 200px;
        overflow-y: auto;
        border: 1px solid var(--border-base);
        border-radius: 6px;
        padding: 12px;
        background-color: var(--bg-muted);
      }
    }
  }

  .form-tip {
    font-size: 12px;
    color: var(--text-secondary);
    margin-top: 4px;
    line-height: 1.4;
  }

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }

  .op-more {
    padding: 2px 4px !important;
  }
}
</style>
