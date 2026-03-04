<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.permAssign.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.permAssign.subtitle') }}</p>
      </div>
    </div>

    <el-card class="content-card">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <!-- Department Resource Jurisdiction -->
        <el-tab-pane :label="t('systemMgmt.permAssign.deptResource')" name="department">
          <div class="toolbar">
            <el-button type="primary" @click="handleAssignDepartment">
              <Icon name="Plus" :size="16" />
              {{ t('systemMgmt.permAssign.assignDeptPerm') }}
            </el-button>
            <div class="search-box">
              <el-select
                v-model="departmentSearch.resourceType"
                :placeholder="t('systemMgmt.permAssign.resourceType')"
                clearable
                @change="loadDepartmentManagers"
              >
                <el-option
                  v-for="type in resourceTypes"
                  :key="type.code"
                  :label="type.name"
                  :value="type.code"
                />
              </el-select>
              <el-select
                v-model="departmentSearch.departmentId"
                :placeholder="t('systemMgmt.permAssign.selectDeptPlaceholder')"
                clearable
                @change="loadDepartmentManagers"
              >
                <el-option
                  v-for="dept in departments"
                  :key="dept.id"
                  :label="dept.deptName"
                  :value="dept.id"
                />
              </el-select>
              <el-button type="primary" @click="loadDepartmentManagers">
                <Icon name="Search" :size="16" />
                {{ t('systemMgmt.permAssign.query') }}
              </el-button>
            </div>
          </div>

          <el-table :data="departmentManagers" v-loading="departmentLoading" border class="data-table">
            <el-table-column prop="resourceType" :label="t('systemMgmt.permAssign.resourceType')" width="120">
              <template #default="{ row }">
                <el-tag>{{ getResourceTypeName(row.resourceType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="resourceId" :label="t('systemMgmt.permAssign.resourceId')" width="100" show-overflow-tooltip />
            <el-table-column prop="departmentId" :label="t('systemMgmt.dept.deptName')" width="150">
              <template #default="{ row }">
                {{ getDepartmentName(row.departmentId) }}
              </template>
            </el-table-column>
            <el-table-column prop="manageType" :label="t('systemMgmt.permAssign.manageType')" width="120">
              <template #default="{ row }">
                <el-tag :type="getManageTypeTag(row.manageType)">
                  {{ getManageTypeName(row.manageType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="permissionScope" :label="t('systemMgmt.permAssign.permissionScope')" show-overflow-tooltip />
            <el-table-column prop="status" :label="t('common.status')" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'danger'">
                  {{ row.status === 1 ? t('common.enable') : t('common.disable') }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" :label="t('common.createTime')" width="180" sortable />
            <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
              <template #default="{ row }">
                <div class="op-cell">
                  <el-button link type="primary" size="small" @click="handleEditDepartment(row)">{{ t('common.edit') }}</el-button>
                  <el-dropdown trigger="click" @command="(cmd) => handleDeptCommand(cmd, row)">
                    <el-button link type="info" size="small" class="op-more">
                      <Icon name="MoreVertical" :size="14" />
                    </el-button>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item command="delete">
                          <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                          {{ t('common.delete') }}
                        </el-dropdown-item>
                        <el-dropdown-item :command="row.status === 1 ? 'disable' : 'enable'">
                          <Icon :name="row.status === 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 6px;" />
                          {{ row.status === 1 ? t('common.disable') : t('common.enable') }}
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </div>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-wrapper">
            <el-pagination
              v-model:current-page="departmentPage.current"
              v-model:page-size="departmentPage.size"
              :page-sizes="[10, 20, 50, 100]"
              :total="departmentPage.total"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="handleDepartmentSizeChange"
              @current-change="handleDepartmentCurrentChange"
            />
          </div>
        </el-tab-pane>

        <!-- User Resource Permission -->
        <el-tab-pane :label="t('systemMgmt.permAssign.userResource')" name="user">
          <div class="toolbar">
            <el-button type="primary" @click="handleAssignUser">
              <Icon name="Plus" :size="16" />
              {{ t('systemMgmt.permAssign.assignUserPerm') }}
            </el-button>
            <div class="search-box">
              <el-select
                v-model="userSearch.resourceType"
                :placeholder="t('systemMgmt.permAssign.resourceType')"
                clearable
                @change="loadUserPermissions"
              >
                <el-option
                  v-for="type in resourceTypes"
                  :key="type.code"
                  :label="type.name"
                  :value="type.code"
                />
              </el-select>
              <el-select
                v-model="userSearch.userId"
                :placeholder="t('systemMgmt.permAssign.selectUserPlaceholder')"
                clearable
                filterable
                @change="loadUserPermissions"
              >
                <el-option
                  v-for="user in users"
                  :key="user.id"
                  :label="user.realname || user.username"
                  :value="user.id"
                />
              </el-select>
              <el-button type="primary" @click="loadUserPermissions">
                <Icon name="Search" :size="16" />
                {{ t('systemMgmt.permAssign.query') }}
              </el-button>
            </div>
          </div>

          <el-table :data="userPermissions" v-loading="userLoading" border class="data-table">
            <el-table-column prop="resourceType" :label="t('systemMgmt.permAssign.resourceType')" width="120">
              <template #default="{ row }">
                <el-tag>{{ getResourceTypeName(row.resourceType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="resourceId" :label="t('systemMgmt.permAssign.resourceId')" width="100" show-overflow-tooltip />
            <el-table-column prop="userId" :label="t('systemMgmt.common.user')" width="150">
              <template #default="{ row }">
                {{ getUserName(row.userId) }}
              </template>
            </el-table-column>
            <el-table-column prop="permissionType" :label="t('systemMgmt.permAssign.permissionType')" width="120">
              <template #default="{ row }">
                <el-tag :type="getPermissionTypeTag(row.permissionType)">
                  {{ getPermissionTypeName(row.permissionType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" :label="t('common.status')" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'danger'">
                  {{ row.status === 1 ? t('common.enable') : t('common.disable') }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" :label="t('common.createTime')" width="180" sortable />
            <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
              <template #default="{ row }">
                <div class="op-cell">
                  <el-button link type="primary" size="small" @click="handleEditUser(row)">{{ t('common.edit') }}</el-button>
                  <el-dropdown trigger="click" @command="(cmd) => handleUserCommand(cmd, row)">
                    <el-button link type="info" size="small" class="op-more">
                      <Icon name="MoreVertical" :size="14" />
                    </el-button>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item command="delete">
                          <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                          {{ t('common.delete') }}
                        </el-dropdown-item>
                        <el-dropdown-item :command="row.status === 1 ? 'disable' : 'enable'">
                          <Icon :name="row.status === 1 ? 'Ban' : 'Check'" :size="14" style="margin-right: 6px;" />
                          {{ row.status === 1 ? t('common.disable') : t('common.enable') }}
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </div>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-wrapper">
            <el-pagination
              v-model:current-page="userPage.current"
              v-model:page-size="userPage.size"
              :page-sizes="[10, 20, 50, 100]"
              :total="userPage.total"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="handleUserSizeChange"
              @current-change="handleUserCurrentChange"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- Department Jurisdiction Dialog -->
    <el-dialog
      v-model="departmentDialogVisible"
      :title="t('systemMgmt.permAssign.assignDeptTitle')"
      width="600px"
      @close="resetDepartmentForm"
    >
      <el-form
        ref="departmentFormRef"
        :model="departmentForm"
        :rules="departmentRules"
        label-width="120px"
      >
        <el-form-item :label="t('systemMgmt.permAssign.resourceType')" prop="resourceType">
          <el-select v-model="departmentForm.resourceType" :placeholder="t('systemMgmt.permAssign.selectResourceType')">
            <el-option
              v-for="type in resourceTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.resourceId')" prop="resourceId">
          <el-input-number
            v-model="departmentForm.resourceId"
            :min="1"
            :placeholder="t('systemMgmt.permAssign.inputResourceId')"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.manageDept')" prop="departmentId">
          <el-select v-model="departmentForm.departmentId" :placeholder="t('systemMgmt.permAssign.selectDeptPlaceholder')">
            <el-option
              v-for="dept in departments"
              :key="dept.id"
              :label="dept.deptName"
              :value="dept.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.manageType')" prop="manageType">
          <el-select v-model="departmentForm.manageType" :placeholder="t('systemMgmt.permAssign.selectManageType')">
            <el-option
              v-for="type in manageTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.permissionScope')" prop="permissionScope">
          <el-input
            v-model="departmentForm.permissionScope"
            type="textarea"
            :rows="3"
            :placeholder="t('systemMgmt.permAssign.scopeDescPlaceholder')"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.effectiveTime')" prop="startTime">
          <el-date-picker
            v-model="departmentForm.startTime"
            type="datetime"
            :placeholder="t('systemMgmt.permAssign.startTimePlaceholder')"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.expireTime')" prop="endTime">
          <el-date-picker
            v-model="departmentForm.endTime"
            type="datetime"
            :placeholder="t('systemMgmt.permAssign.endTimePlaceholder')"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input
            v-model="departmentForm.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('systemMgmt.permAssign.remarkPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="departmentDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="saveDepartmentManager" :loading="saving">
          {{ t('common.save') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- User Permission Dialog -->
    <el-dialog
      v-model="userDialogVisible"
      :title="t('systemMgmt.permAssign.assignUserTitle')"
      width="600px"
      @close="resetUserForm"
    >
      <el-form
        ref="userFormRef"
        :model="userForm"
        :rules="userRules"
        label-width="120px"
      >
        <el-form-item :label="t('systemMgmt.common.user')" prop="userId">
          <el-select v-model="userForm.userId" :placeholder="t('systemMgmt.permAssign.selectUserPlaceholder')" filterable>
            <el-option
              v-for="user in users"
              :key="user.id"
              :label="user.realname || user.username"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.resourceType')" prop="resourceType">
          <el-select v-model="userForm.resourceType" :placeholder="t('systemMgmt.permAssign.selectResourceType')">
            <el-option
              v-for="type in resourceTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.resourceId')" prop="resourceId">
          <el-input-number
            v-model="userForm.resourceId"
            :min="1"
            :placeholder="t('systemMgmt.permAssign.inputResourceId')"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.permissionType')" prop="permissionType">
          <el-select v-model="userForm.permissionType" :placeholder="t('systemMgmt.permAssign.selectPermType')">
            <el-option
              v-for="type in permissionTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.effectiveTime')" prop="startTime">
          <el-date-picker
            v-model="userForm.startTime"
            type="datetime"
            :placeholder="t('systemMgmt.permAssign.startTimePlaceholder')"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.permAssign.expireTime')" prop="endTime">
          <el-date-picker
            v-model="userForm.endTime"
            type="datetime"
            :placeholder="t('systemMgmt.permAssign.endTimePlaceholder')"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input
            v-model="userForm.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('systemMgmt.permAssign.remarkPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="saveUserPermission" :loading="saving">
          {{ t('common.save') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import request from '@/utils/request'

const { t } = useI18n()

const activeTab = ref('department')
const loading = ref(false)
const saving = ref(false)

const departmentLoading = ref(false)
const departmentManagers = ref([])
const departmentDialogVisible = ref(false)
const departmentFormRef = ref()

const userLoading = ref(false)
const userPermissions = ref([])
const userDialogVisible = ref(false)
const userFormRef = ref()

const resourceTypes = ref([])
const manageTypes = ref([])
const permissionTypes = ref([])
const departments = ref([])
const users = ref([])

const departmentSearch = reactive({
  resourceType: '',
  departmentId: ''
})

const userSearch = reactive({
  resourceType: '',
  userId: ''
})

const departmentPage = reactive({
  current: 1,
  size: 10,
  total: 0
})

const userPage = reactive({
  current: 1,
  size: 10,
  total: 0
})

const departmentForm = reactive({
  id: null,
  resourceType: '',
  resourceId: null,
  departmentId: null,
  manageType: 'FULL',
  permissionScope: '',
  startTime: null,
  endTime: null,
  remark: ''
})

const userForm = reactive({
  id: null,
  userId: null,
  resourceType: '',
  resourceId: null,
  permissionType: 'VIEW',
  startTime: null,
  endTime: null,
  remark: ''
})

const departmentRules = computed(() => ({
  resourceType: [
    { required: true, message: t('systemMgmt.permAssign.resourceTypeRequired'), trigger: 'change' }
  ],
  resourceId: [
    { required: true, message: t('systemMgmt.permAssign.resourceIdRequired'), trigger: 'blur' }
  ],
  departmentId: [
    { required: true, message: t('systemMgmt.permAssign.deptRequired'), trigger: 'change' }
  ],
  manageType: [
    { required: true, message: t('systemMgmt.permAssign.manageTypeRequired'), trigger: 'change' }
  ]
}))

const userRules = computed(() => ({
  userId: [
    { required: true, message: t('systemMgmt.permAssign.userRequired'), trigger: 'change' }
  ],
  resourceType: [
    { required: true, message: t('systemMgmt.permAssign.resourceTypeRequired'), trigger: 'change' }
  ],
  resourceId: [
    { required: true, message: t('systemMgmt.permAssign.resourceIdRequired'), trigger: 'blur' }
  ],
  permissionType: [
    { required: true, message: t('systemMgmt.permAssign.permTypeRequired'), trigger: 'change' }
  ]
}))

const handleDeptCommand = (command, row) => {
  if (command === 'delete') {
    handleDeleteDepartment(row)
  } else if (command === 'disable' || command === 'enable') {
    handleToggleDepartmentStatus(row)
  }
}

const handleUserCommand = (command, row) => {
  if (command === 'delete') {
    handleDeleteUser(row)
  } else if (command === 'disable' || command === 'enable') {
    handleToggleUserStatus(row)
  }
}

onMounted(() => {
  loadResourceTypes()
  loadManageTypes()
  loadPermissionTypes()
  loadDepartments()
  loadUsers()
  loadDepartmentManagers()
})

const handleTabChange = (tabName) => {
  if (tabName === 'department') {
    loadDepartmentManagers()
  } else {
    loadUserPermissions()
  }
}

const loadResourceTypes = async () => {
  try {
    const response = await request.get('/rm/resource-types')
    if (response.code === 200) {
      resourceTypes.value = response.data
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.fetchResourceTypesFailed'))
  }
}

const loadManageTypes = async () => {
  try {
    const response = await request.get('/rm/manage-types')
    if (response.code === 200) {
      manageTypes.value = response.data
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.fetchManageTypesFailed'))
  }
}

const loadPermissionTypes = async () => {
  try {
    const response = await request.get('/rm/permission-types')
    if (response.code === 200) {
      permissionTypes.value = response.data
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.fetchPermTypesFailed'))
  }
}

const loadDepartments = async () => {
  try {
    const response = await request.get('/dept/tree')
    if (response.code === 200) {
      departments.value = flattenDepartments(response.data)
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.fetchDeptsFailed'))
  }
}

const loadUsers = async () => {
  try {
    const response = await request.get('/user/list')
    if (response.code === 200) {
      users.value = Array.isArray(response.data) ? response.data : (response.data.records || [])
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.fetchUsersFailed'))
  }
}

const loadDepartmentManagers = async () => {
  departmentLoading.value = true
  try {
    const params = {
      page: departmentPage.current,
      size: departmentPage.size,
      ...departmentSearch
    }
    const response = await request.get('/rm/department-managers', { params })
    if (response.code === 200) {
      departmentManagers.value = response.data.records
      departmentPage.total = Number(response.data.total) || 0
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.fetchDeptPermFailed'))
  } finally {
    departmentLoading.value = false
  }
}

const loadUserPermissions = async () => {
  userLoading.value = true
  try {
    // TODO: implement user permission query API
    userPermissions.value = []
    userPage.total = 0
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.fetchUserPermFailed'))
  } finally {
    userLoading.value = false
  }
}

const handleAssignDepartment = () => {
  departmentDialogVisible.value = true
}

const handleAssignUser = () => {
  userDialogVisible.value = true
}

const saveDepartmentManager = async () => {
  try {
    await departmentFormRef.value.validate()
    saving.value = true

    const url = departmentForm.id ? `/rm/department-managers/${departmentForm.id}` : '/rm/department-managers'
    const method = departmentForm.id ? 'put' : 'post'

    const response = await request[method](url, departmentForm)
    if (response.code === 200) {
      ElMessage.success(t('common.saveSuccess'))
      departmentDialogVisible.value = false
      loadDepartmentManagers()
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('common.saveFailed'))
    }
  } finally {
    saving.value = false
  }
}

const saveUserPermission = async () => {
  try {
    await userFormRef.value.validate()
    saving.value = true

    // TODO: implement user permission save API
    ElMessage.success(t('common.saveSuccess'))
    userDialogVisible.value = false
    loadUserPermissions()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('common.saveFailed'))
    }
  } finally {
    saving.value = false
  }
}

const flattenDepartments = (depts) => {
  const result = []
  const traverse = (items) => {
    items.forEach(item => {
      result.push(item)
      if (item.children && item.children.length > 0) {
        traverse(item.children)
      }
    })
  }
  traverse(depts)
  return result
}

const getResourceTypeName = (code) => {
  const type = resourceTypes.value.find(t => t.code === code)
  return type ? type.name : code
}

const getManageTypeName = (code) => {
  const type = manageTypes.value.find(t => t.code === code)
  return type ? type.name : code
}

const getPermissionTypeName = (code) => {
  const type = permissionTypes.value.find(t => t.code === code)
  return type ? type.name : code
}

const getDepartmentName = (id) => {
  const dept = departments.value.find(d => d.id === id)
  return dept ? dept.deptName : `${t('systemMgmt.permAssign.deptPrefix')}${id}`
}

const getUserName = (id) => {
  const user = users.value.find(u => u.id === id)
  return user ? (user.realname || user.username) : `${t('systemMgmt.permAssign.userPrefix')}${id}`
}

const getManageTypeTag = (type) => {
  const tagMap = {
    'FULL': 'success',
    'PARTIAL': 'warning',
    'SUPERVISE': 'info'
  }
  return tagMap[type] || ''
}

const getPermissionTypeTag = (type) => {
  const tagMap = {
    'VIEW': 'info',
    'EDIT': 'warning',
    'DELETE': 'danger',
    'ASSIGN': 'success',
    'APPROVE': 'primary',
    'RENT': 'warning'
  }
  return tagMap[type] || ''
}

const resetDepartmentForm = () => {
  Object.assign(departmentForm, {
    id: null,
    resourceType: '',
    resourceId: null,
    departmentId: null,
    manageType: 'FULL',
    permissionScope: '',
    startTime: null,
    endTime: null,
    remark: ''
  })
  nextTick(() => {
    departmentFormRef.value?.clearValidate()
  })
}

const resetUserForm = () => {
  Object.assign(userForm, {
    id: null,
    userId: null,
    resourceType: '',
    resourceId: null,
    permissionType: 'VIEW',
    startTime: null,
    endTime: null,
    remark: ''
  })
  nextTick(() => {
    userFormRef.value?.clearValidate()
  })
}

const handleDepartmentSizeChange = (size) => {
  departmentPage.size = size
  departmentPage.current = 1
  loadDepartmentManagers()
}

const handleDepartmentCurrentChange = (current) => {
  departmentPage.current = current
  loadDepartmentManagers()
}

const handleUserSizeChange = (size) => {
  userPage.size = size
  userPage.current = 1
  loadUserPermissions()
}

const handleUserCurrentChange = (current) => {
  userPage.current = current
  loadUserPermissions()
}

const handleEditDepartment = (row) => {
  Object.assign(departmentForm, row)
  departmentDialogVisible.value = true
}

const handleEditUser = (row) => {
  Object.assign(userForm, row)
  userDialogVisible.value = true
}

const handleToggleDepartmentStatus = async (row) => {
  try {
    const newStatus = row.status === 1 ? 0 : 1
    const response = await request.put(`/rm/department-managers/${row.id}/status/${newStatus}`)
    if (response.code === 200) {
      ElMessage.success(t('systemMgmt.permAssign.statusUpdateSuccess'))
      loadDepartmentManagers()
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.permAssign.statusUpdateFailed'))
  }
}

const handleToggleUserStatus = async (row) => {
  ElMessage.info(t('systemMgmt.permAssign.userPermToggleTodo'))
}

const handleDeleteDepartment = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('systemMgmt.permAssign.deleteConfirm'),
      t('common.tip'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    )

    const response = await request.delete(`/rm/department-managers/${row.id}`)
    if (response.code === 200) {
      ElMessage.success(t('common.deleteSuccess'))
      loadDepartmentManagers()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(t('common.deleteFailed'))
    }
  }
}

const handleDeleteUser = async (row) => {
  ElMessage.info(t('systemMgmt.permAssign.userPermDeleteTodo'))
}
</script>

<style lang="scss" scoped>
.page-container {
  padding: var(--content-padding);
}

.page-header {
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

.content-card {
  :deep(.el-card__body) {
    padding: var(--space-lg);
  }
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
  flex-wrap: wrap;
  gap: var(--space-md);
}

.search-box {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  flex-wrap: wrap;
}

.data-table {
  :deep(.el-table__header-wrapper) {
    .el-table__header {
      background-color: var(--bg-page);
    }
  }
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding-top: var(--space-md);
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
