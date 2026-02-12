<template>
  <div class="role-management">
    <div class="page-header">
      <h2>角色管理</h2>
      <p>管理系统角色和权限配置</p>
    </div>

    <div class="content-card">
      <div class="toolbar">
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          新增角色
        </el-button>
        <div class="search-box">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索角色名称或描述"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
        </div>
      </div>

      <el-table :data="roleList" v-loading="loading" stripe>
        <el-table-column prop="roleKey" label="角色标识" width="120" />
        <el-table-column prop="roleName" label="角色名称" width="150" />
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status == 1 ? 'success' : 'danger'">
              {{ row.status == 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="permissions">
                    <Icon name="Key" :size="14" style="margin-right: 8px;" />
                    权限配置
                  </el-dropdown-item>
                  <el-dropdown-item :command="row.status == 1 ? 'disable' : 'enable'">
                    <Icon :name="row.status == 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 8px;" />
                    {{ row.status == 1 ? '禁用' : '启用' }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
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
      :title="isEdit ? '编辑角色' : '新增角色'"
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
        <el-form-item label="角色名称" prop="roleName">
          <el-input
            v-model="roleForm.roleName"
            placeholder="请输入角色名称"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="权限字符" prop="roleKey">
          <el-input
            v-model="roleForm.roleKey"
            placeholder="请输入权限字符"
            maxlength="100"
            show-word-limit
            :disabled="isEdit"
          />
          <div class="form-tip">权限字符将用于系统中标识该角色</div>
        </el-form-item>
        <el-form-item label="显示顺序" prop="roleSort">
          <el-input-number
            v-model="roleForm.roleSort"
            :min="0"
            :max="999"
            controls-position="right"
          />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="roleForm.status">
            <el-radio :label="1">正常</el-radio>
            <el-radio :label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="roleForm.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入角色备注"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleCancelRole">取消</el-button>
        <el-button type="primary" @click="handleSaveRole" :loading="roleSubmitting">
          {{ isEdit ? '更新' : '创建' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 权限配置对话框 -->
    <el-dialog
      v-model="permissionDialogVisible"
      :title="`配置角色权限 - ${currentRole?.roleName || ''}`"
      width="900px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      @opened="handleDialogOpened"
      @closed="handleDialogClosed"
    >
      <div class="permission-content" v-if="permissionDialogVisible">
        <el-tabs v-model="activePermissionTab" type="border-card">
          <!-- 权限配置 -->
          <el-tab-pane label="权限配置" name="permissions">
            <div class="permission-section">
              <div class="section-header">
                <h4>菜单与功能权限</h4>
                <p class="section-desc">配置角色可以访问的菜单、页面和功能操作权限</p>
              </div>
              <el-tree
                ref="permissionTreeRef"
                :data="permissionTree"
                :props="permissionTreeProps"
                show-checkbox
                node-key="id"
                default-expand-all
                :check-strictly="true"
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
          <el-tab-pane label="数据权限" name="data">
            <div class="permission-section">
              <div class="section-header">
                <h4>数据访问范围</h4>
                <p class="section-desc">配置角色可以访问的数据范围</p>
              </div>

              <el-form :model="dataPermissionForm" label-width="140px" class="data-permission-form">
                <el-form-item label="数据权限范围">
                  <el-radio-group v-model="dataPermissionForm.dataScope" @change="handleDataScopeChange">
                    <el-radio label="1">
                      <div class="radio-option">
                        <div class="option-title">全部数据权限</div>
                        <div class="option-desc">可以查看所有数据</div>
                      </div>
                    </el-radio>
                    <el-radio label="2">
                      <div class="radio-option">
                        <div class="option-title">自定义数据权限</div>
                        <div class="option-desc">可以查看指定部门的数据</div>
                      </div>
                    </el-radio>
                    <el-radio label="3">
                      <div class="radio-option">
                        <div class="option-title">本部门数据权限</div>
                        <div class="option-desc">只能查看本部门的数据</div>
                      </div>
                    </el-radio>
                    <el-radio label="4">
                      <div class="radio-option">
                        <div class="option-title">本部门及以下数据权限</div>
                        <div class="option-desc">可以查看本部门及子部门的数据</div>
                      </div>
                    </el-radio>
                  </el-radio-group>
                </el-form-item>

                <el-form-item v-if="dataPermissionForm.dataScope === '2'" label="自定义部门权限">
                  <div class="custom-data-scope">
                    <p class="scope-tip">选择角色可以访问的部门：</p>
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
        <el-button @click="handleCancelPermissions">取消</el-button>
        <el-button type="primary" @click="handleSavePermissions" :loading="permissionSaving">
          保存权限配置
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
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

// 模拟数据已移除，现在使用真实API

// 表单验证规则
const roleRules = {
  roleName: [
    { required: true, message: '请输入角色名称', trigger: 'blur' },
    { min: 2, max: 50, message: '角色名称长度在 2 到 50 个字符', trigger: 'blur' },
    {
      validator: async (rule, value, callback) => {
        if (!value) {
          callback()
          return
        }
        try {
          const response = await checkRoleNameUnique(value, roleForm.id)
          if (response.code === 200 && !response.data) {
            callback(new Error('角色名称已存在'))
          } else {
            callback()
          }
        } catch (error) {
          console.error('检查角色名称唯一性失败:', error)
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  roleKey: [
    { required: true, message: '请输入权限字符', trigger: 'blur' },
    { min: 2, max: 100, message: '权限字符长度在 2 到 100 个字符', trigger: 'blur' },
    {
      validator: async (rule, value, callback) => {
        if (!value) {
          callback()
          return
        }
        try {
          const response = await checkRoleKeyUnique(value, roleForm.id)
          if (response.code === 200 && !response.data) {
            callback(new Error('权限字符已存在'))
          } else {
            callback()
          }
        } catch (error) {
          console.error('检查权限字符唯一性失败:', error)
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  roleSort: [
    { required: true, message: '请输入显示顺序', trigger: 'blur' },
    { type: 'number', min: 0, max: 999, message: '显示顺序必须在 0 到 999 之间', trigger: 'blur' }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ]
}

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
        // 递归处理子项，保持原有树形结构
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
    // 目录类型 - 文件夹图标
    return 'Folder'
  } else if (menuType === 'C') {
    // 菜单类型 - 文档图标
    return 'Document'
  } else if (menuType === 'F') {
    // 功能权限 - 根据权限类型显示不同图标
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
      return '目录'
    case 'C':
      return '菜单'
    case 'F':
      return '功能'
    default:
      return '未知'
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

    // 获取角色详情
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
      ElMessage.error(response.message || '获取角色信息失败')
    }
  } catch (error) {
    console.error('获取角色信息失败:', error)
    ElMessage.error('获取角色信息失败')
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
      ElMessage.error(treeResponse.message || '获取权限树失败')
      return
    }

    // 处理部门树数据
    if (deptResponse.code === 200) {
      deptTree.value = deptResponse.data || []
    } else {
      console.warn('获取部门树失败:', deptResponse.message)
      deptTree.value = []
    }

    // 处理角色已有权限和数据权限
    if (roleResponse.code === 200) {
      const roleData = roleResponse.data

      // 设置数据权限范围
      dataPermissionForm.dataScope = roleData.dataScope?.toString() || '1'

      // 获取角色已有菜单权限
      const permissionResponse = await getRolePermissions(row.id)
      if (permissionResponse.code === 200 && permissionResponse.data) {
        const rolePermissions = permissionResponse.data
        // 过滤掉无效的权限ID（如0，null，undefined等）
        const validPermissions = rolePermissions.filter(id => id && id > 0)
        // 存储角色权限数据，供弹窗打开时使用
        currentRolePermissions.value = validPermissions
        console.debug('获取角色权限数据:', rolePermissions, '过滤后:', validPermissions)
      } else {
        currentRolePermissions.value = []
      }

      // 如果是自定义数据权限，获取角色部门权限
      if (dataPermissionForm.dataScope === '2') {
        try {
          // 这里应该调用获取角色部门权限的API，暂时使用空数组
          const roleDeptIds = []
          await nextTick()
          if (deptTreeRef.value) {
            deptTreeRef.value.setCheckedKeys(roleDeptIds)
          }
          dataPermissionForm.deptIds = roleDeptIds
        } catch (error) {
          console.warn('获取角色部门权限失败:', error)
        }
      }
    } else {
      ElMessage.error(roleResponse.message || '获取角色信息失败')
      return
    }

    // 使用nextTick确保DOM更新完成
    await nextTick()

    // 先显示弹窗（权限选中状态将在opened事件中设置）
    permissionDialogVisible.value = true
  } catch (error) {
    console.error('打开权限配置弹窗失败:', error)
    ElMessage.error('打开权限配置失败')
  } finally {
    loading.value = false
  }
}

const handleSavePermissions = async () => {
  try {
    if (!currentRole.value) {
      ElMessage.error('未选择角色')
      return
    }

    permissionSaving.value = true
    const roleId = currentRole.value.id

    // 1. 获取统一权限树中选中的权限（不再包含半选中的父节点）
    let allPermissionIds = []

    if (permissionTreeRef.value) {
      const checkedKeys = permissionTreeRef.value.getCheckedKeys()
      // 由于设置了check-strictly="true"，不再处理半选中的父节点
      allPermissionIds = [...checkedKeys]
    }

    // 过滤掉无效的权限ID（如0，null，undefined等）
    const validPermissionIds = allPermissionIds.filter(id => id && id > 0)
    console.log('用户选中的权限:', allPermissionIds, '过滤后:', validPermissionIds)

    // 2. 保存数据权限
    const dataScope = parseInt(dataPermissionForm.dataScope)
    let deptIds = []

    if (dataScope === 2 && deptTreeRef.value) {
      const deptCheckedKeys = deptTreeRef.value.getCheckedKeys()
      // 由于设置了check-strictly="true"，不再处理半选中的父节点
      deptIds = [...deptCheckedKeys]
    }

    console.log('数据权限范围:', dataScope)
    console.log('自定义部门权限:', deptIds)
    console.log('当前角色信息:', { id: roleId, name: currentRole.value.roleName })

    // 并行保存权限配置
    const savePromises = []

    // 保存菜单和功能权限
    if (validPermissionIds.length > 0) {
      savePromises.push(
        assignRolePermissions(roleId, {
          menuIds: validPermissionIds
        })
      )
    }

    // 保存数据权限（需要更新角色的dataScope字段）
    savePromises.push(
      updateRole({
        id: roleId,
        dataScope: dataScope.toString(),
        roleName: currentRole.value.roleName,
        roleKey: currentRole.value.roleKey,
        roleSort: currentRole.value.roleSort,
        status: parseInt(currentRole.value.status) // 确保status为整数类型
      })
    )
    console.log('保存角色数据权限:', {
      id: roleId,
      dataScope: dataScope.toString(),
      roleName: currentRole.value.roleName,
      roleKey: currentRole.value.roleKey,
      roleSort: currentRole.value.roleSort,
      status: currentRole.value.status
    })

    // 保存自定义部门权限（如果有对应的API）
    if (dataScope === 2 && deptIds.length > 0) {
      // 这里需要调用保存角色部门权限的API
      console.log('保存自定义部门权限:', deptIds)
      // TODO: 实现保存角色部门权限的API调用
    }

    // 等待所有保存操作完成
    console.log('开始执行保存操作，共', savePromises.length, '个任务')
    const results = await Promise.allSettled(savePromises)
    console.log('保存操作完成，结果:', results)

    // 检查保存结果
    const failedSaves = results.filter(result => result.status === 'rejected')
    const successfulSaves = results.filter(result => result.status === 'fulfilled')

    console.log('成功保存数量:', successfulSaves.length, '失败数量:', failedSaves.length)

    if (failedSaves.length === 0) {
      ElMessage.success(`权限配置保存成功（共执行${successfulSaves.length}项操作）`)
      permissionDialogVisible.value = false
      // 刷新角色列表以显示最新状态
      await getRoleList()
    } else {
      const errors = failedSaves.map(result => {
        const reason = result.reason
        if (reason && reason.response) {
          return reason.response.data?.message || reason.message || '保存失败'
        }
        return reason?.message || '保存失败'
      })
      console.error('保存失败的详细信息:', failedSaves)

      if (successfulSaves.length > 0) {
        ElMessage.warning(`部分权限保存成功（${successfulSaves.length}项），失败（${failedSaves.length}项）：${errors.join(', ')}`)
      } else {
        ElMessage.error(`权限保存失败：${errors.join(', ')}`)
      }
    }
  } catch (error) {
    console.error('保存权限配置时出现异常:', error)
    if (error.response) {
      console.error('API响应错误:', error.response.status, error.response.data)
      ElMessage.error(`保存失败：${error.response.data?.message || error.message || '网络错误'}`)
    } else {
      ElMessage.error(`保存失败：${error.message || '未知错误'}`)
    }
  } finally {
    permissionSaving.value = false
    console.log('权限保存流程结束，按钮状态已重置')
  }
}

const handleCancelPermissions = () => {
  permissionDialogVisible.value = false
}

const handleDialogOpened = () => {
  // 弹窗完全打开后，设置权限树选中状态
  nextTick(() => {
    if (permissionTreeRef.value && currentRolePermissions.value.length > 0) {
      try {
        permissionTreeRef.value.setCheckedKeys(currentRolePermissions.value)
        console.debug('弹窗打开后设置权限树选中状态:', currentRolePermissions.value)

        // 验证设置是否成功
        const checkedKeys = permissionTreeRef.value.getCheckedKeys()
        console.debug('弹窗打开后权限树选中状态:', checkedKeys)
      } catch (error) {
        console.error('弹窗打开后设置权限树选中状态失败:', error)
      }
    }
  })
}

const handleDialogClosed = () => {
  // 清理数据，防止内存泄漏
  currentRole.value = null
  currentRolePermissions.value = [] // 清理权限数据
  activePermissionTab.value = 'menu'
  permissionTree.value = []
  deptTree.value = []
  permissionSaving.value = false

  // 重置数据权限表单
  dataPermissionForm.dataScope = '1'
  dataPermissionForm.deptIds = []

  // 安全地清理选中状态
  if (permissionTreeRef.value && typeof permissionTreeRef.value.clearCheckedKeys === 'function') {
    permissionTreeRef.value.clearCheckedKeys()
  }
  if (deptTreeRef.value && typeof deptTreeRef.value.clearCheckedKeys === 'function') {
    deptTreeRef.value.clearCheckedKeys()
  }
}

// 角色表单相关方法
const handleSaveRole = async () => {
  if (!roleFormRef.value) {
    ElMessage.error('表单未初始化')
    return
  }

  try {
    await roleFormRef.value.validate()
    roleSubmitting.value = true

    const response = isEdit.value
      ? await updateRole(roleForm)
      : await createRole(roleForm)

    if (response.code === 200) {
      ElMessage.success(isEdit.value ? '角色更新成功' : '角色创建成功')
      roleDialogVisible.value = false
      fetchRoles()
    } else {
      ElMessage.error(response.message || (isEdit.value ? '角色更新失败' : '角色创建失败'))
    }
  } catch (error) {
    if (error.message) {
      ElMessage.error(error.message)
    } else {
      console.error('保存角色失败:', error)
      ElMessage.error('保存失败')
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
      `确定要删除角色 "${row.roleName}" 吗？`,
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const response = await deleteRole(row.id)
    if (response.code === 200) {
      ElMessage.success('删除成功')
      fetchRoles()
    } else {
      ElMessage.error(response.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除角色失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

const handleToggleStatus = async (row) => {
  try {
    const action = row.status == 1 ? '禁用' : '启用'
    const newStatus = row.status == 1 ? 0 : 1

    await ElMessageBox.confirm(
      `确定要${action}角色 "${row.roleName}" 吗？`,
      `${action}确认`,
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const response = await updateRoleStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(`${action}成功`)
      fetchRoles()
    } else {
      ElMessage.error(response.message || `${action}失败`)
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('切换角色状态失败:', error)
      ElMessage.error('操作失败')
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
      // 后端目前返回的是列表，暂时模拟分页
      total.value = roleList.value.length

      // 如果有搜索关键词，在前端进行过滤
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
        // 前端分页
        const start = (currentPage.value - 1) * pageSize.value
        const end = start + pageSize.value
        roleList.value = roleList.value.slice(start, end)
      }
    } else {
      ElMessage.error(response.message || '获取角色列表失败')
    }
  } catch (error) {
    console.error('获取角色列表失败:', error)
    ElMessage.error('获取角色列表失败')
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
      color: #303133;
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
      border-bottom: 1px solid #ebeef5;

      h4 {
        margin: 0 0 6px 0;
        color: #303133;
        font-size: 16px;
        font-weight: 600;
      }

      .section-desc {
        margin: 0;
        color: #909399;
        font-size: 13px;
        line-height: 1.4;
      }
    }

    .permission-tree {
      max-height: 400px;
      overflow-y: auto;
      border: 1px solid #dcdfe6;
      border-radius: 6px;
      padding: 12px;
      background-color: #fafafa;

      :deep(.el-tree-node__content) {
        padding: 8px 4px;

        &:hover {
          background-color: #f0f9ff;
        }
      }

      :deep(.el-tree-node__expand-icon) {
        color: #409eff;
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
          color: #e6a23c; // 目录 - 橙色
        }

        &.icon-C {
          color: #67c23a; // 菜单 - 绿色
        }

        &.icon-F {
          color: #409eff; // 功能 - 蓝色
        }
      }

      .node-label {
        flex: 1;
        color: #606266;
        font-weight: 500;
      }

      .permission-tag {
        font-size: 11px;
        padding: 2px 6px;
        background: #f0f9ff;
        border-color: #b3d8ff;
        color: #409eff;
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
      border: 1px solid #dcdfe6;
      border-radius: 8px;
      transition: all 0.3s;

      &:hover {
        border-color: #409eff;
        background-color: #f0f9ff;
      }

      .option-title {
        font-weight: 600;
        color: #303133;
        margin-bottom: 4px;
      }

      .option-desc {
        color: #909399;
        font-size: 12px;
        line-height: 1.4;
      }
    }

    .custom-data-scope {
      .scope-tip {
        margin: 0 0 12px 0;
        color: #606266;
        font-size: 13px;
      }

      .dept-tree {
        max-height: 200px;
        overflow-y: auto;
        border: 1px solid #dcdfe6;
        border-radius: 6px;
        padding: 12px;
        background-color: #fafafa;
      }
    }
  }

  .form-tip {
    font-size: 12px;
    color: #909399;
    margin-top: 4px;
    line-height: 1.4;
  }
}
</style>