<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.user.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.user.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button type="primary" @click="handleAdd">
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.user.addUser') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :model="searchForm" :inline="true" class="search-form">
        <el-form-item :label="t('systemMgmt.common.keyword')">
          <el-input
            v-model="searchKeyword"
            :placeholder="t('systemMgmt.user.searchPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
            style="width: 280px"
          >
            <template #prefix>
              <Icon name="Search" :size="16" />
            </template>
          </el-input>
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
        <h3 class="table-title">{{ t('systemMgmt.user.userList') }}</h3>
        <el-button
          type="danger"
          @click="handleBatchDelete"
          :disabled="!selectedUsers.length"
          plain
        >
          <Icon name="Trash2" :size="16" />
          {{ t('common.batchDelete') }} <span v-if="selectedUsers.length">({{ selectedUsers.length }})</span>
        </el-button>
      </div>

      <el-table
        :data="userList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        border
        class="data-table"
      >
        <el-table-column type="selection" width="50" />
        <el-table-column prop="username" :label="t('systemMgmt.user.username')" min-width="120" sortable show-overflow-tooltip />
        <el-table-column prop="realname" :label="t('systemMgmt.user.realname')" min-width="100" sortable show-overflow-tooltip />
        <el-table-column prop="orgId" :label="t('systemMgmt.user.org')" min-width="150">
          <template #default="{ row }">
            <span v-if="row.orgId">
              {{ getOrgName(row.orgId) }}
            </span>
            <el-tag v-else type="info" size="small">{{ t('systemMgmt.user.notSet') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="email" :label="t('common.email')" min-width="180" show-overflow-tooltip />
        <el-table-column prop="phone" :label="t('common.phone')" min-width="130" show-overflow-tooltip />
        <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? t('systemMgmt.common.statusNormal') : t('systemMgmt.common.statusDisabled') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" :label="t('common.createTime')" min-width="180" sortable />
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
                    <el-dropdown-item command="resetPassword">
                      <Icon name="Key" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.user.resetPassword') }}
                    </el-dropdown-item>
                    <el-dropdown-item :command="row.status === 1 ? 'disable' : 'enable'">
                      <Icon :name="row.status === 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 6px;" />
                      {{ row.status === 1 ? t('systemMgmt.common.disable') : t('systemMgmt.common.enable') }}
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

      <!-- 分页 -->
      <div class="pagination-wrapper">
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
    </el-card>

    <!-- 新增/编辑用户对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? t('systemMgmt.user.editUser') : t('systemMgmt.user.addUser')"
      width="600px"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="100px"
        class="dialog-form"
      >
        <el-form-item :label="t('systemMgmt.user.username')" prop="username">
          <el-input v-model="form.username" :placeholder="t('systemMgmt.user.usernamePlaceholderInput')" :disabled="isEdit" />
        </el-form-item>
        <template v-if="!isEdit">
          <el-form-item :label="t('systemMgmt.user.password')" prop="password">
            <el-input v-model="form.password" type="password" show-password :placeholder="t('systemMgmt.user.passwordPlaceholder')" />
          </el-form-item>
          <el-form-item :label="t('systemMgmt.user.confirmPassword')" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" show-password :placeholder="t('systemMgmt.user.confirmPasswordPlaceholder')" />
          </el-form-item>
        </template>
        <el-form-item :label="t('systemMgmt.user.realname')" prop="realname">
          <el-input v-model="form.realname" :placeholder="t('systemMgmt.user.realnamePlaceholderInput')" />
        </el-form-item>
        <el-form-item :label="t('common.phone')" prop="phone">
          <el-input v-model="form.phone" :placeholder="t('systemMgmt.user.phonePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('common.email')" prop="email">
          <el-input v-model="form.email" :placeholder="t('systemMgmt.user.emailPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.user.gender')" prop="gender">
          <el-radio-group v-model="form.gender">
            <el-radio :value="1">{{ t('systemMgmt.user.male') }}</el-radio>
            <el-radio :value="0">{{ t('systemMgmt.user.female') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.user.org')" prop="orgId">
          <el-select
            v-model="form.orgId"
            :placeholder="t('systemMgmt.user.orgPlaceholder')"
            filterable
            clearable
            :teleported="false"
            style="width: 100%"
          >
            <el-option
              v-for="org in orgList"
              :key="org.id"
              :label="org.orgName"
              :value="org.id"
            >
              <span>{{ org.orgName }}</span>
              <el-tag :type="org.orgLevel === 1 ? 'warning' : 'success'" size="small" style="margin-left: 8px">
                {{ org.orgLevel === 1 ? t('systemMgmt.user.headquarters') : t('systemMgmt.user.store') }}
              </el-tag>
            </el-option>
          </el-select>
          <div class="form-tip">{{ t('systemMgmt.user.orgFilterTip') }}</div>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.user.dept')" prop="deptId">
          <el-tree-select
            v-model="form.deptId"
            :data="filteredDeptTree"
            :render-after-expand="false"
            :props="{
              label: 'deptName',
              children: 'children',
              value: 'id'
            }"
            :placeholder="t('systemMgmt.user.deptPlaceholder')"
            check-strictly
            filterable
            clearable
            :teleported="false"
            :disabled="!form.orgId"
            style="width: 100%"
          />
          <div class="form-tip">{{ t('systemMgmt.user.deptFilterTip') }}</div>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.user.role')" prop="roleIds">
          <el-checkbox-group v-model="form.roleIds">
            <el-checkbox
              v-for="role in roleList"
              :key="role.id"
              :value="role.id"
            >
              {{ role.roleName }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item :label="t('common.status')" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">{{ t('systemMgmt.common.statusNormal') }}</el-radio>
            <el-radio :value="0">{{ t('systemMgmt.common.statusDisabled') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('systemMgmt.user.remarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 重置密码对话框 -->
    <el-dialog v-model="resetPwdVisible" :title="t('systemMgmt.user.resetPassword')" width="420px">
      <el-form ref="resetPwdFormRef" :model="resetPwdForm" :rules="resetPwdRules" label-width="100px">
        <el-form-item :label="t('systemMgmt.common.user')">
          <el-input :value="resetPwdForm.username" disabled />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.user.newPassword')" prop="newPassword">
          <el-input v-model="resetPwdForm.newPassword" type="password" show-password :placeholder="t('systemMgmt.user.newPasswordPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.user.confirmPassword')" prop="confirmPassword">
          <el-input v-model="resetPwdForm.confirmPassword" type="password" show-password :placeholder="t('systemMgmt.user.confirmPasswordPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetPwdVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="submitResetPassword">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getUserList, createUser, updateUser, deleteUser, changeUserStatus, resetUserPassword, getUserRoles } from '@/api/user'
import { getRoleList } from '@/api/role'
import { getDeptTree } from '@/api/dept'
import { getOrgsForSelect } from '@/api/organization'

const { t } = useI18n()

// 列表数据
const loading = ref(false)
const userList = ref([])
const selectedUsers = ref([])
const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)

// 搜索表单
const searchForm = reactive({
  keyword: ''
})

// 对话框
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref()

// 选项数据
const deptTree = ref([])
const roleList = ref([])
const orgList = ref([])

// 表单
const initForm = () => ({
  id: null,
  username: '',
  password: '',
  confirmPassword: '',
  realname: '',
  phone: '',
  email: '',
  gender: 1,
  deptId: null,
  orgId: null,
  roleIds: [],
  status: 1,
  remark: ''
})
const form = reactive(initForm())

// 密码确认校验
const validateConfirmPassword = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error(t('systemMgmt.user.passwordMismatch')))
  } else {
    callback()
  }
}

// 表单校验规则
const formRules = computed(() => ({
  username: [
    { required: true, message: t('systemMgmt.user.usernameRequired'), trigger: 'blur' },
    { min: 3, max: 20, message: t('systemMgmt.user.usernameLength'), trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: t('systemMgmt.user.usernamePattern'), trigger: 'blur' }
  ],
  password: [
    { required: true, message: t('systemMgmt.user.passwordRequired'), trigger: 'blur' },
    { min: 8, max: 32, message: t('systemMgmt.user.passwordLength'), trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: t('systemMgmt.user.confirmPasswordRequired'), trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  realname: [
    { required: true, message: t('systemMgmt.user.realnameRequired'), trigger: 'blur' },
    { min: 2, max: 10, message: t('systemMgmt.user.realnameLength'), trigger: 'blur' }
  ],
  orgId: [
    { required: true, message: t('systemMgmt.user.orgRequired'), trigger: 'change' }
  ],
  deptId: [
    { required: true, message: t('systemMgmt.user.deptRequired'), trigger: 'change' }
  ],
  roleIds: [
    {
      validator: (rule, value, callback) => {
        if (!form.roleIds || form.roleIds.length === 0) {
          callback(new Error(t('systemMgmt.user.roleRequired')))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  status: [
    { required: true, message: t('systemMgmt.user.statusRequired'), trigger: 'change' }
  ]
}))

// 组织对应的部门树
const orgDeptTree = ref([])

// 组织-部门级联逻辑：直接使用从后端按 orgId 加载的部门树
const filteredDeptTree = computed(() => {
  return orgDeptTree.value
})

// 监听组织变化，重新加载该组织的部门树并清空部门选择
watch(() => form.orgId, async (newOrgId, oldOrgId) => {
  if (newOrgId !== oldOrgId) {
    form.deptId = null
    orgDeptTree.value = []
    if (newOrgId) {
      try {
        const response = await getDeptTree(newOrgId)
        if (response.code === 200) {
          orgDeptTree.value = response.data || []
        }
      } catch (error) {
        console.error('[User] loadOrgDeptTree failed:', error)
      }
    }
  }
})

// 重置密码
const resetPwdVisible = ref(false)
const resetPwdFormRef = ref()
const resetPwdForm = reactive({
  userId: null,
  username: '',
  newPassword: '',
  confirmPassword: ''
})

const validateResetConfirm = (rule, value, callback) => {
  if (value !== resetPwdForm.newPassword) {
    callback(new Error(t('systemMgmt.user.passwordMismatch')))
  } else {
    callback()
  }
}

const resetPwdRules = computed(() => ({
  newPassword: [
    { required: true, message: t('systemMgmt.user.newPasswordRequired'), trigger: 'blur' },
    { min: 8, max: 32, message: t('systemMgmt.user.passwordLength'), trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: t('systemMgmt.user.confirmPasswordRequired'), trigger: 'blur' },
    { validator: validateResetConfirm, trigger: 'blur' }
  ]
}))

// 加载数据
const fetchUsers = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      username: searchKeyword.value || undefined
    }
    const response = await getUserList(params)
    if (response.code === 200) {
      userList.value = response.data?.records || []
      total.value = response.data?.total || 0
    } else {
      ElMessage.error(response.message || t('systemMgmt.user.fetchFailed'))
    }
  } catch (error) {
    console.error('fetchUsers failed:', error)
    ElMessage.error(t('systemMgmt.user.fetchFailed'))
  } finally {
    loading.value = false
  }
}

const loadDeptTree = async () => {
  try {
    const response = await getDeptTree()
    if (response.code === 200) {
      deptTree.value = response.data || []
    }
  } catch (error) {
    console.error('loadDeptTree failed:', error)
  }
}

const loadRoleList = async () => {
  try {
    const response = await getRoleList({ pageNum: 1, pageSize: 999 })
    if (response.code === 200) {
      roleList.value = response.data?.records || response.data || []
    }
  } catch (error) {
    console.error('loadRoleList failed:', error)
  }
}

const loadOrgs = async () => {
  try {
    const response = await getOrgsForSelect()
    if (response.code === 200) {
      orgList.value = response.data || []
    } else {
      ElMessage.warning(t('systemMgmt.user.orgLoadFailed'))
    }
  } catch (error) {
    console.error('[User] loadOrgs failed:', error)
    ElMessage.error(t('systemMgmt.user.orgLoadError'))
  }
}

// 新增
const handleAdd = async () => {
  console.log('[User] handleAdd 被调用')
  isEdit.value = false

  // 确保部门、角色和组织数据已加载
  if (!deptTree.value || deptTree.value.length === 0) {
    await loadDeptTree()
  }
  if (!roleList.value || roleList.value.length === 0) {
    await loadRoleList()
  }
  if (!orgList.value || orgList.value.length === 0) {
    await loadOrgs()
  }

  // 重置表单
  const newForm = initForm()
  form.id = newForm.id
  form.username = newForm.username
  form.password = newForm.password
  form.confirmPassword = newForm.confirmPassword
  form.realname = newForm.realname
  form.phone = newForm.phone
  form.email = newForm.email
  form.gender = newForm.gender
  form.deptId = newForm.deptId
  form.orgId = newForm.orgId
  form.roleIds.length = 0
  form.status = newForm.status
  form.remark = newForm.remark

  dialogVisible.value = true
}

// 编辑
const handleEdit = async (row) => {
  isEdit.value = true

  // 确保部门、角色和组织数据已加载
  if (!deptTree.value || deptTree.value.length === 0) {
    await loadDeptTree()
  }
  if (!roleList.value || roleList.value.length === 0) {
    await loadRoleList()
  }
  if (!orgList.value || orgList.value.length === 0) {
    await loadOrgs()
  }

  // 先清空数组
  form.roleIds.length = 0

  form.id = row.id
  form.username = row.username
  form.realname = row.realname
  form.phone = row.phone || ''
  form.email = row.email || ''
  form.gender = row.gender
  form.deptId = row.deptId
  form.orgId = row.orgId || null
  form.status = row.status
  form.remark = row.remark || ''
  form.password = ''
  form.confirmPassword = ''

  // 加载用户角色
  try {
    const res = await getUserRoles(row.id)
    if (res.code === 200) {
      const roles = res.data || []
      roles.forEach(roleId => form.roleIds.push(roleId))
    }
  } catch (e) {
    console.error('getUserRoles failed', e)
  }

  // 如果用户有所属组织，加载该组织的部门树
  if (form.orgId) {
    try {
      const deptRes = await getDeptTree(form.orgId)
      if (deptRes.code === 200) {
        orgDeptTree.value = deptRes.data || []
      }
    } catch (e) {
      console.error('loadOrgDeptTree failed', e)
    }
  }

  dialogVisible.value = true
}

// 提交表单
const submitForm = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    let response
    if (isEdit.value) {
      response = await updateUser({
        id: form.id,
        username: form.username,
        realname: form.realname,
        phone: form.phone || null,
        email: form.email || null,
        gender: form.gender,
        deptId: Number(form.deptId),
        orgId: form.orgId ? Number(form.orgId) : null,
        roleIds: form.roleIds,
        status: form.status,
        remark: form.remark || null
      })
    } else {
      response = await createUser({
        username: form.username,
        password: form.password,
        confirmPassword: form.confirmPassword,
        realname: form.realname,
        phone: form.phone || null,
        email: form.email || null,
        gender: form.gender,
        deptId: Number(form.deptId),
        orgId: form.orgId ? Number(form.orgId) : null,
        roleIds: form.roleIds,
        status: form.status,
        remark: form.remark || null
      })
    }
    if (response.code === 200) {
      ElMessage.success(isEdit.value ? t('systemMgmt.user.editSuccess') : t('systemMgmt.user.addSuccess'))
      dialogVisible.value = false
      fetchUsers()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('submitForm failed:', error)
    const msg = error.response?.data?.message || error.message || t('common.operationFailed')
    ElMessage.error(msg)
  } finally {
    submitting.value = false
  }
}

// 重置密码
const handleResetPassword = (row) => {
  resetPwdForm.userId = row.id
  resetPwdForm.username = row.realname || row.username
  resetPwdForm.newPassword = ''
  resetPwdForm.confirmPassword = ''
  resetPwdVisible.value = true
}

const submitResetPassword = async () => {
  const valid = await resetPwdFormRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const response = await resetUserPassword({
      userId: resetPwdForm.userId,
      newPassword: resetPwdForm.newPassword
    })
    if (response.code === 200) {
      ElMessage.success(t('systemMgmt.user.resetPasswordSuccess'))
      resetPwdVisible.value = false
    } else {
      ElMessage.error(response.message || t('systemMgmt.user.resetPasswordFailed'))
    }
  } catch (error) {
    console.error('resetPassword failed:', error)
    ElMessage.error(t('systemMgmt.user.resetPasswordFailed'))
  } finally {
    submitting.value = false
  }
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.user.deleteConfirm', { name: row.realname || row.username }),
    t('common.deleteConfirm'),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(async () => {
    try {
      const response = await deleteUser(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchUsers()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('deleteUser failed:', error)
      ElMessage.error(t('common.deleteFailed'))
    }
  }).catch(() => {})
}

// 批量删除
const handleBatchDelete = () => {
  const ids = selectedUsers.value.map(u => u.id)
  ElMessageBox.confirm(
    t('systemMgmt.user.batchDeleteConfirm', { count: ids.length }),
    t('systemMgmt.user.batchDeleteTitle'),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(async () => {
    try {
      const response = await deleteUser(ids.join(','))
      if (response.code === 200) {
        ElMessage.success(t('systemMgmt.user.batchDeleteSuccess'))
        selectedUsers.value = []
        fetchUsers()
      } else {
        ElMessage.error(response.message || t('systemMgmt.user.batchDeleteFailed'))
      }
    } catch (error) {
      console.error('batchDeleteUsers failed:', error)
      ElMessage.error(t('systemMgmt.user.batchDeleteFailed'))
    }
  }).catch(() => {})
}

// 状态切换
const handleToggleStatus = (row) => {
  const action = row.status === 1 ? t('systemMgmt.common.disable') : t('systemMgmt.common.enable')
  const newStatus = row.status === 1 ? 0 : 1
  ElMessageBox.confirm(
    t('systemMgmt.user.toggleStatusConfirm', { action, name: row.realname || row.username }),
    t('systemMgmt.user.toggleStatusTitle', { action }),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(async () => {
    try {
      const response = await changeUserStatus(row.id, newStatus)
      if (response.code === 200) {
        row.status = newStatus
        ElMessage.success(t('common.operationSuccess'))
      } else {
        ElMessage.error(response.message || t('common.operationFailed'))
      }
    } catch (error) {
      console.error('changeUserStatus failed:', error)
      ElMessage.error(t('common.operationFailed'))
    }
  }).catch(() => {})
}

const handleSelectionChange = (selection) => {
  selectedUsers.value = selection
}

const handleSearch = () => {
  currentPage.value = 1
  fetchUsers()
}

const handleReset = () => {
  searchKeyword.value = ''
  currentPage.value = 1
  fetchUsers()
}

const handleCommand = (command, row) => {
  switch (command) {
    case 'resetPassword':
      handleResetPassword(row)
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

const handleSizeChange = () => {
  fetchUsers()
}

const handleCurrentChange = () => {
  fetchUsers()
}

const resetForm = () => {
  formRef.value?.resetFields()
  const newForm = initForm()
  form.id = newForm.id
  form.username = newForm.username
  form.password = newForm.password
  form.confirmPassword = newForm.confirmPassword
  form.realname = newForm.realname
  form.phone = newForm.phone
  form.email = newForm.email
  form.gender = newForm.gender
  form.deptId = newForm.deptId
  form.orgId = newForm.orgId
  form.roleIds.length = 0
  form.status = newForm.status
  form.remark = newForm.remark
}

// 根据组织ID获取组织名称
const getOrgName = (orgId) => {
  if (!orgId) return t('systemMgmt.user.notSet')
  const org = orgList.value.find(o => String(o.id) === String(orgId))
  return org ? org.orgName : `ID: ${orgId}`
}

onMounted(() => {
  fetchUsers()
  loadDeptTree()
  loadRoleList()
  loadOrgs()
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
  font-size: var(--font-size-base);
  color: var(--text-secondary);
  margin: 0;
}

.search-card {
  margin-bottom: var(--space-md);
}

.search-form {
  :deep(.el-form-item) {
    margin-bottom: 0;
  }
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
  font-size: var(--font-size-card-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin: 0;
}

.data-table {
  :deep(.el-table__header) {
    th {
      background: var(--bg-page);
    }
  }
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: var(--space-md) var(--space-lg);
  border-top: 1px solid var(--border-light);
}

.form-tip {
  font-size: var(--font-size-small);
  color: var(--text-secondary);
  margin-top: var(--space-xs);
  line-height: var(--line-height-text);
}

.dialog-form {
  :deep(.el-form-item__label) {
    color: var(--text-regular);
    font-weight: var(--font-weight-normal);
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
