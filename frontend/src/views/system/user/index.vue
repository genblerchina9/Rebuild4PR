<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">用户管理</h1>
        <p class="page-subtitle">管理系统用户账户信息</p>
      </div>
      <div class="page-actions">
        <el-button type="primary" @click="handleAdd">
          <Icon name="Plus" :size="16" />
          新增用户
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :model="searchForm" :inline="true" class="search-form">
        <el-form-item label="关键词">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索用户名、姓名或邮箱"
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
            搜索
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card">
      <div class="table-header">
        <h3 class="table-title">用户列表</h3>
        <el-button
          type="danger"
          @click="handleBatchDelete"
          :disabled="!selectedUsers.length"
          plain
        >
          <Icon name="Trash2" :size="16" />
          批量删除 <span v-if="selectedUsers.length">({{ selectedUsers.length }})</span>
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
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="realname" label="姓名" min-width="100" />
        <el-table-column prop="orgId" label="所属组织" min-width="150">
          <template #default="{ row }">
            <span v-if="row.orgId">
              {{ getOrgName(row.orgId) }}
            </span>
            <el-tag v-else type="info" size="small">未设置</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="180" />
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="resetPassword">
                    <Icon name="Key" :size="14" style="margin-right: 8px;" />
                    重置密码
                  </el-dropdown-item>
                  <el-dropdown-item :command="row.status === 1 ? 'disable' : 'enable'">
                    <Icon :name="row.status === 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 8px;" />
                    {{ row.status === 1 ? '禁用' : '启用' }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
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
      :title="isEdit ? '编辑用户' : '新增用户'"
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
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" :disabled="isEdit" />
        </el-form-item>
        <template v-if="!isEdit">
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" show-password placeholder="请再次输入密码" />
          </el-form-item>
        </template>
        <el-form-item label="姓名" prop="realname">
          <el-input v-model="form.realname" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="form.gender">
            <el-radio :value="1">男</el-radio>
            <el-radio :value="0">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="所属组织" prop="orgId">
          <el-select
            v-model="form.orgId"
            placeholder="请选择所属组织"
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
                {{ org.orgLevel === 1 ? '总部' : '门店' }}
              </el-tag>
            </el-option>
          </el-select>
          <div class="form-tip">请先选择所属组织，部门将自动过滤</div>
        </el-form-item>
        <el-form-item label="部门" prop="deptId">
          <el-tree-select
            v-model="form.deptId"
            :data="filteredDeptTree"
            :render-after-expand="false"
            :props="{
              label: 'deptName',
              children: 'children',
              value: 'id'
            }"
            placeholder="请先选择组织后再选部门"
            check-strictly
            filterable
            clearable
            :teleported="false"
            :disabled="!form.orgId"
            style="width: 100%"
          />
          <div class="form-tip">选择组织后，仅显示该组织下的部门</div>
        </el-form-item>
        <el-form-item label="角色" prop="roleIds">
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
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 重置密码对话框 -->
    <el-dialog v-model="resetPwdVisible" title="重置密码" width="420px">
      <el-form ref="resetPwdFormRef" :model="resetPwdForm" :rules="resetPwdRules" label-width="100px">
        <el-form-item label="用户">
          <el-input :value="resetPwdForm.username" disabled />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="resetPwdForm.newPassword" type="password" show-password placeholder="请输入新密码" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="resetPwdForm.confirmPassword" type="password" show-password placeholder="请再次输入密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetPwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitResetPassword">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getUserList, createUser, updateUser, deleteUser, changeUserStatus, resetUserPassword, getUserRoles } from '@/api/user'
import { getRoleList } from '@/api/role'
import { getDeptTree } from '@/api/dept'
import { getOrgsForSelect } from '@/api/organization'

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
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

// 表单校验规则
const formRules = reactive({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度在3-20个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '用户名只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 32, message: '密码长度在8-32个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  realname: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 10, message: '姓名长度在2-10个字符', trigger: 'blur' }
  ],
  orgId: [
    { required: true, message: '请选择所属组织', trigger: 'change' }
  ],
  deptId: [
    { required: true, message: '请选择部门', trigger: 'change' }
  ],
  roleIds: [
    {
      validator: (rule, value, callback) => {
        if (!form.roleIds || form.roleIds.length === 0) {
          callback(new Error('请至少选择一个角色'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ]
})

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
        console.error('[User] 加载组织部门树失败:', error)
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
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const resetPwdRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 32, message: '密码长度在8-32个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateResetConfirm, trigger: 'blur' }
  ]
}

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
      ElMessage.error(response.message || '获取用户列表失败')
    }
  } catch (error) {
    console.error('获取用户列表失败:', error)
    ElMessage.error('获取用户列表失败')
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
    console.error('加载部门树失败:', error)
  }
}

const loadRoleList = async () => {
  try {
    const response = await getRoleList({ pageNum: 1, pageSize: 999 })
    if (response.code === 200) {
      roleList.value = response.data?.records || response.data || []
    }
  } catch (error) {
    console.error('加载角色列表失败:', error)
  }
}

const loadOrgs = async () => {
  try {
    const response = await getOrgsForSelect()
    if (response.code === 200) {
      orgList.value = response.data || []
    } else {
      ElMessage.warning('组织列表加载失败')
    }
  } catch (error) {
    console.error('[User] 加载组织列表异常:', error)
    ElMessage.error('加载组织列表失败，请刷新页面重试')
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
    console.error('获取用户角色失败', e)
  }

  // 如果用户有所属组织，加载该组织的部门树
  if (form.orgId) {
    try {
      const deptRes = await getDeptTree(form.orgId)
      if (deptRes.code === 200) {
        orgDeptTree.value = deptRes.data || []
      }
    } catch (e) {
      console.error('加载组织部门树失败', e)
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
      ElMessage.success(isEdit.value ? '编辑成功' : '新增成功')
      dialogVisible.value = false
      fetchUsers()
    } else {
      ElMessage.error(response.message || '操作失败')
    }
  } catch (error) {
    console.error('提交失败:', error)
    const msg = error.response?.data?.message || error.message || '操作失败'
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
      ElMessage.success('密码重置成功')
      resetPwdVisible.value = false
    } else {
      ElMessage.error(response.message || '重置密码失败')
    }
  } catch (error) {
    console.error('重置密码失败:', error)
    ElMessage.error('重置密码失败')
  } finally {
    submitting.value = false
  }
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除用户 "${row.realname || row.username}" 吗？`,
    '删除确认',
    { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    try {
      const response = await deleteUser(row.id)
      if (response.code === 200) {
        ElMessage.success('删除成功')
        fetchUsers()
      } else {
        ElMessage.error(response.message || '删除失败')
      }
    } catch (error) {
      console.error('删除用户失败:', error)
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

// 批量删除
const handleBatchDelete = () => {
  const ids = selectedUsers.value.map(u => u.id)
  ElMessageBox.confirm(
    `确定要删除选中的 ${ids.length} 个用户吗？`,
    '批量删除确认',
    { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    try {
      const response = await deleteUser(ids.join(','))
      if (response.code === 200) {
        ElMessage.success('批量删除成功')
        selectedUsers.value = []
        fetchUsers()
      } else {
        ElMessage.error(response.message || '批量删除失败')
      }
    } catch (error) {
      console.error('批量删除失败:', error)
      ElMessage.error('批量删除失败')
    }
  }).catch(() => {})
}

// 状态切换
const handleToggleStatus = (row) => {
  const action = row.status === 1 ? '禁用' : '启用'
  const newStatus = row.status === 1 ? 0 : 1
  ElMessageBox.confirm(
    `确定要${action}用户 "${row.realname || row.username}" 吗？`,
    `${action}确认`,
    { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    try {
      const response = await changeUserStatus(row.id, newStatus)
      if (response.code === 200) {
        row.status = newStatus
        ElMessage.success(`${action}成功`)
      } else {
        ElMessage.error(response.message || `${action}失败`)
      }
    } catch (error) {
      console.error('修改用户状态失败:', error)
      ElMessage.error(`${action}失败`)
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
  if (!orgId) return '未设置'
  const org = orgList.value.find(o => String(o.id) === String(orgId))
  return org ? org.orgName : `组织ID: ${orgId}`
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
</style>
