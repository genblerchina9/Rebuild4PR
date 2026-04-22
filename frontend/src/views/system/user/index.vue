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
        <el-table-column prop="userCode" :label="t('systemMgmt.user.userCode')" min-width="110" sortable show-overflow-tooltip />
        <el-table-column prop="realname" :label="t('systemMgmt.user.realname')" min-width="100" sortable show-overflow-tooltip />
        <el-table-column prop="orgId" :label="t('systemMgmt.user.org')" min-width="150">
          <template #default="{ row }">
            <span v-if="row.orgId">
              {{ getOrgName(row.orgId) }}
            </span>
            <el-tag v-else type="info" size="small">{{ t('systemMgmt.user.notSet') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deptId" :label="t('systemMgmt.user.dept')" min-width="150">
          <template #default="{ row }">
            <span v-if="row.deptId">
              {{ getDeptName(row.deptId) }}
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
        <el-table-column label="有效期" width="120" align="center">
          <template #default="{ row }">
            <template v-if="!row.expireTime">
              <el-tag type="info" size="small">长期</el-tag>
            </template>
            <template v-else-if="new Date(row.expireTime) < new Date()">
              <el-tag type="danger" size="small">已过期</el-tag>
            </template>
            <template v-else>
              <el-tag type="warning" size="small">{{ row.expireTime.substring(0, 10) }}</el-tag>
            </template>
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
                    <el-dropdown-item v-if="row.username !== 'admin'" command="resetPassword">
                      <Icon name="Key" :size="14" style="margin-right: 6px;" />
                      {{ t('systemMgmt.user.resetPassword') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.username !== 'admin'" :command="row.status === 1 ? 'disable' : 'enable'">
                      <Icon :name="row.status === 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 6px;" />
                      {{ row.status === 1 ? t('systemMgmt.common.disable') : t('systemMgmt.common.enable') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.username === 'admin'" disabled>
                      <Icon :name="row.status === 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 6px;" />
                      {{ row.status === 1 ? t('systemMgmt.common.disable') : t('systemMgmt.common.enable') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.username !== 'admin'" command="delete">
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                      {{ t('common.delete') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.username === 'admin'" disabled>
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--disabled);" />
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
      width="700px"
      append-to-body
      destroy-on-close
      :close-on-click-modal="false"
      class="user-form-dialog"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="120px"
        class="dialog-form"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.user.username')" prop="username">
              <el-input v-model="form.username" :placeholder="t('systemMgmt.user.usernamePlaceholderInput')" :disabled="isEdit" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.user.realname')" prop="realname">
              <el-input v-model="form.realname" :placeholder="t('systemMgmt.user.realnamePlaceholderInput')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.user.userCode')" prop="userCode">
              <el-input v-model="form.userCode" :placeholder="isEdit ? '' : (userCodeAuto ? '自动生成，无需填写' : userCodeConfig ? `请输入用户编码（${userCodeConfig.seqLength || 6}位数字）` : '请输入用户编码')" :disabled="isEdit || userCodeAuto" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.status')" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">{{ t('systemMgmt.common.statusNormal') }}</el-radio>
                <el-radio :value="0">{{ t('systemMgmt.common.statusDisabled') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20" v-if="!isEdit">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.user.password')" prop="password">
              <el-input v-model="form.password" type="password" show-password :placeholder="t('systemMgmt.user.passwordPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.user.confirmPassword')" prop="confirmPassword">
              <el-input v-model="form.confirmPassword" type="password" show-password :placeholder="t('systemMgmt.user.confirmPasswordPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('common.phone')" prop="phone">
              <el-input v-model="form.phone" :placeholder="t('systemMgmt.user.phonePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.email')" prop="email">
              <el-input v-model="form.email" :placeholder="t('systemMgmt.user.emailPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.user.gender')" prop="gender">
              <el-radio-group v-model="form.gender">
                <el-radio :value="1">{{ t('systemMgmt.user.male') }}</el-radio>
                <el-radio :value="0">{{ t('systemMgmt.user.female') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="账号有效期" prop="expireTime">
              <el-date-picker
                v-model="form.expireTime"
                type="date"
                placeholder="留空表示长期有效"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                :disabled-date="(date) => date < new Date(new Date().setHours(0,0,0,0))"
                clearable
                style="width: 100%"
                :teleported="false"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('systemMgmt.user.dept')" prop="deptId">
          <el-tree-select
            v-model="form.deptId"
            :data="orgDeptCombinedTree"
            :render-after-expand="false"
            :props="{
              label: 'label',
              children: 'children',
              value: 'id',
              disabled: 'disabled'
            }"
            :placeholder="t('systemMgmt.user.deptPlaceholder')"
            check-strictly
            filterable
            clearable
            :teleported="false"
            default-expand-all
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.user.role')" prop="roleIds">
          <el-checkbox-group v-model="form.roleIds">
            <el-checkbox
              v-for="role in roleList"
              :key="role.id"
              :value="role.id"
              :disabled="role.roleKey === 'admin' && form.username !== 'admin'"
            >
              {{ role.roleName }}
              <span v-if="role.roleKey === 'admin' && form.username !== 'admin'" style="color: #909399; font-size: 12px;">（仅限admin）</span>
            </el-checkbox>
          </el-checkbox-group>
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
import { getDeptList } from '@/api/dept'
import { getOrgsForSelect } from '@/api/organization'
import { getCodeConfig } from '@/api/system/codeRule'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const isCurrentUserAdmin = () => userStore.isAdmin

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
const userCodeAuto = ref(false) // 用户编码是否为自动生成模式
const userCodeConfig = ref(null) // 用户编码规则配置
const formRef = ref()

// 选项数据
const roleList = ref([])
const orgList = ref([])

// 表单
const initForm = () => ({
  id: null,
  username: '',
  userCode: '',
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
  expireTime: null,
  remark: ''
})
const form = reactive(initForm())

// 密码确认校验
const validatePwdStrength = (rule, value, callback) => {
  if (!value) { callback(); return }
  if (value.length < 8 || value.length > 32) {
    callback(new Error(t('systemMgmt.user.passwordLength')))
  } else if (!/[A-Z]/.test(value)) {
    callback(new Error('密码必须包含至少1个大写字母'))
  } else if (!/[a-z]/.test(value)) {
    callback(new Error('密码必须包含至少1个小写字母'))
  } else if (!/[0-9]/.test(value)) {
    callback(new Error('密码必须包含至少1个数字'))
  } else if (!/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(value)) {
    callback(new Error('密码必须包含至少1个特殊字符'))
  } else {
    callback()
  }
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error(t('systemMgmt.user.passwordMismatch')))
  } else {
    callback()
  }
}

// 用户编码校验
const validateUserCode = (rule, value, callback) => {
  if (!value || !value.trim()) {
    callback(new Error('请输入用户编码'))
    return
  }
  if (userCodeConfig.value) {
    const cfg = userCodeConfig.value
    if (cfg.codePattern === 'PURE_SEQ') {
      const seqLen = cfg.seqLength || 6
      const prefix = cfg.prefix || ''
      const sep = cfg.separator || ''
      // 期望格式: prefix + sep + N位数字
      const expectedLen = prefix.length + sep.length + seqLen
      if (value.length !== expectedLen) {
        callback(new Error(`编码长度应为${expectedLen}位（示例：${prefix}${sep}${String(1).padStart(seqLen, '0')}）`))
        return
      }
      const seqPart = value.substring(prefix.length + sep.length)
      if (!/^\d+$/.test(seqPart)) {
        callback(new Error(`编码序列部分必须为${seqLen}位数字`))
        return
      }
    }
  }
  callback()
}

// 表单校验规则
const formRules = computed(() => ({
  username: [
    { required: true, message: t('systemMgmt.user.usernameRequired'), trigger: 'blur' },
    { min: 3, max: 20, message: t('systemMgmt.user.usernameLength'), trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: t('systemMgmt.user.usernamePattern'), trigger: 'blur' }
  ],
  userCode: [
    { required: !userCodeAuto.value, message: '请输入用户编码', trigger: 'blur' },
    { validator: validateUserCode, trigger: 'blur' }
  ],
  password: [
    { required: true, message: t('systemMgmt.user.passwordRequired'), trigger: 'blur' },
    { validator: validatePwdStrength, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: t('systemMgmt.user.confirmPasswordRequired'), trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  realname: [
    { required: true, message: t('systemMgmt.user.realnameRequired'), trigger: 'blur' },
    { min: 2, max: 10, message: t('systemMgmt.user.realnameLength'), trigger: 'blur' }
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

// 组织-部门合并树（组织节点disabled不可选，部门节点可选）
const allDeptList = ref([])
const orgDeptCombinedTree = ref([])

// 构建组织-部门合并树
const buildOrgDeptTree = () => {
  if (!orgList.value.length || !allDeptList.value.length) return

  // 按orgId分组部门
  const deptsByOrg = {}
  const noOrgDepts = []
  allDeptList.value.forEach(dept => {
    const oid = dept.orgId
    if (oid) {
      const key = String(oid)
      if (!deptsByOrg[key]) deptsByOrg[key] = []
      deptsByOrg[key].push(dept)
    } else {
      noOrgDepts.push(dept)
    }
  })

  const tree = orgList.value.map(org => {
    const orgDepts = deptsByOrg[String(org.id)] || []
    // 收集本组织内所有部门ID
    const orgDeptIds = new Set(orgDepts.map(d => String(d.id)))
    // 根节点：parentId 不在本组织部门集合中的部门
    const roots = orgDepts.filter(d => !orgDeptIds.has(String(d.parentId)))
    const deptChildren = roots.map(d => buildDeptNode(orgDepts, d))
    return {
      id: 'org_' + org.id,
      label: org.orgName,
      disabled: true,
      children: deptChildren
    }
  }).filter(node => node.children.length > 0)

  // 未分配组织的部门
  if (noOrgDepts.length > 0) {
    const noOrgIds = new Set(noOrgDepts.map(d => String(d.id)))
    const noOrgRoots = noOrgDepts.filter(d => !noOrgIds.has(String(d.parentId)))
    if (noOrgRoots.length > 0) {
      tree.push({
        id: 'org_unassigned',
        label: t('systemMgmt.user.unassignedOrg'),
        disabled: true,
        children: noOrgRoots.map(d => buildDeptNode(noOrgDepts, d))
      })
    }
  }

  orgDeptCombinedTree.value = tree
}

// 构建单个部门节点及其子节点（递归）
const buildDeptNode = (orgDepts, dept) => {
  const children = orgDepts
    .filter(d => String(d.parentId) === String(dept.id))
    .map(d => buildDeptNode(orgDepts, d))
  return {
    id: dept.id,
    label: dept.deptName,
    disabled: false,
    children
  }
}

// 监听部门变化，自动推导组织ID
watch(() => form.deptId, (newDeptId) => {
  if (newDeptId) {
    const dept = allDeptList.value.find(d => String(d.id) === String(newDeptId))
    if (dept && dept.orgId) {
      form.orgId = dept.orgId
    }
  } else {
    form.orgId = null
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

const validateResetPwdStrength = (rule, value, callback) => {
  if (!value) { callback(); return }
  if (value.length < 8 || value.length > 32) {
    callback(new Error(t('systemMgmt.user.passwordLength')))
  } else if (!/[A-Z]/.test(value)) {
    callback(new Error('密码必须包含至少1个大写字母'))
  } else if (!/[a-z]/.test(value)) {
    callback(new Error('密码必须包含至少1个小写字母'))
  } else if (!/[0-9]/.test(value)) {
    callback(new Error('密码必须包含至少1个数字'))
  } else if (!/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(value)) {
    callback(new Error('密码必须包含至少1个特殊字符'))
  } else {
    callback()
  }
}

const resetPwdRules = computed(() => ({
  newPassword: [
    { required: true, message: t('systemMgmt.user.newPasswordRequired'), trigger: 'blur' },
    { validator: validateResetPwdStrength, trigger: 'blur' }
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
      total.value = Number(response.data?.total) || 0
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
      buildOrgDeptTree()
    } else {
      ElMessage.warning(t('systemMgmt.user.orgLoadFailed'))
    }
  } catch (error) {
    console.error('[User] loadOrgs failed:', error)
    ElMessage.error(t('systemMgmt.user.orgLoadError'))
  }
}

const loadAllDepts = async () => {
  try {
    const response = await getDeptList()
    if (response.code === 200) {
      allDeptList.value = response.data || []
      buildOrgDeptTree()
    }
  } catch (error) {
    console.error('[User] loadAllDepts failed:', error)
  }
}

// 新增
const handleAdd = async () => {
  isEdit.value = false

  // 获取用户编码规则
  try {
    const res = await getCodeConfig('USER')
    if (res.code === 200 && res.data) {
      userCodeConfig.value = res.data
      userCodeAuto.value = res.data.genMode === 'AUTO'
    }
  } catch (e) {
    userCodeConfig.value = null
    userCodeAuto.value = false
  }

  // 确保数据已加载
  if (!allDeptList.value.length) {
    await loadAllDepts()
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
  form.userCode = newForm.userCode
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
  form.expireTime = newForm.expireTime
  form.remark = newForm.remark

  dialogVisible.value = true
}

// 编辑
const handleEdit = async (row) => {
  isEdit.value = true

  // 确保数据已加载
  if (!allDeptList.value.length) {
    await loadAllDepts()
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
  form.userCode = row.userCode || ''
  form.realname = row.realname
  form.phone = row.phone || ''
  form.email = row.email || ''
  form.gender = row.sex != null ? parseInt(row.sex) : 1
  form.orgId = row.orgId || null
  form.deptId = row.deptId
  form.status = row.status
  form.expireTime = row.expireTime ? row.expireTime.substring(0, 10) : null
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
        userCode: form.userCode,
        realname: form.realname,
        phone: form.phone || null,
        email: form.email || null,
        gender: form.gender,
        deptId: form.deptId || null,
        orgId: form.orgId || null,
        roleIds: form.roleIds,
        status: form.status,
        expireTime: form.expireTime ? form.expireTime + 'T23:59:59' : null,
        remark: form.remark || null
      })
    } else {
      response = await createUser({
        username: form.username,
        userCode: form.userCode,
        password: form.password,
        confirmPassword: form.confirmPassword,
        realname: form.realname,
        phone: form.phone || null,
        email: form.email || null,
        gender: form.gender,
        deptId: form.deptId || null,
        orgId: form.orgId || null,
        roleIds: form.roleIds,
        status: form.status,
        expireTime: form.expireTime ? form.expireTime + 'T23:59:59' : null,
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

// 根据部门ID获取部门名称
const getDeptName = (deptId) => {
  if (!deptId) return t('systemMgmt.user.notSet')
  const dept = allDeptList.value.find(d => String(d.id) === String(deptId))
  return dept ? dept.deptName : `ID: ${deptId}`
}

onMounted(() => {
  fetchUsers()
  loadAllDepts()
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

<style lang="scss">
.user-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>

