<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">权限分配</h1>
        <p class="page-subtitle">管理部门资源管辖权限和用户资源权限</p>
      </div>
    </div>

    <!-- 内容区域 -->
    <el-card class="content-card">
      <!-- 标签页切换 -->
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <!-- 部门资源管辖权限 -->
        <el-tab-pane label="部门资源管辖" name="department">
          <div class="toolbar">
            <el-button type="primary" @click="handleAssignDepartment">
              <Icon name="Plus" :size="16" />
              分配管辖权限
            </el-button>
            <div class="search-box">
              <el-select
                v-model="departmentSearch.resourceType"
                placeholder="资源类型"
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
                placeholder="选择部门"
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
                查询
              </el-button>
            </div>
          </div>

          <el-table :data="departmentManagers" v-loading="departmentLoading" border class="data-table">
            <el-table-column prop="resourceType" label="资源类型" width="120">
              <template #default="{ row }">
                <el-tag>{{ getResourceTypeName(row.resourceType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="resourceId" label="资源ID" width="100" />
            <el-table-column prop="departmentId" label="部门" width="150">
              <template #default="{ row }">
                {{ getDepartmentName(row.departmentId) }}
              </template>
            </el-table-column>
            <el-table-column prop="manageType" label="管理类型" width="120">
              <template #default="{ row }">
                <el-tag :type="getManageTypeTag(row.manageType)">
                  {{ getManageTypeName(row.manageType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="permissionScope" label="权限范围" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'danger'">
                  {{ row.status === 1 ? '启用' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" width="180" />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="handleEditDepartment(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeleteDepartment(row)">删除</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleDeptCommand(cmd, row)">
                  <el-button link type="info">
                    <Icon name="MoreVertical" :size="14" />
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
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

        <!-- 用户资源权限 -->
        <el-tab-pane label="用户资源权限" name="user">
          <div class="toolbar">
            <el-button type="primary" @click="handleAssignUser">
              <Icon name="Plus" :size="16" />
              分配用户权限
            </el-button>
            <div class="search-box">
              <el-select
                v-model="userSearch.resourceType"
                placeholder="资源类型"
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
                placeholder="选择用户"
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
                查询
              </el-button>
            </div>
          </div>

          <el-table :data="userPermissions" v-loading="userLoading" border class="data-table">
            <el-table-column prop="resourceType" label="资源类型" width="120">
              <template #default="{ row }">
                <el-tag>{{ getResourceTypeName(row.resourceType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="resourceId" label="资源ID" width="100" />
            <el-table-column prop="userId" label="用户" width="150">
              <template #default="{ row }">
                {{ getUserName(row.userId) }}
              </template>
            </el-table-column>
            <el-table-column prop="permissionType" label="权限类型" width="120">
              <template #default="{ row }">
                <el-tag :type="getPermissionTypeTag(row.permissionType)">
                  {{ getPermissionTypeName(row.permissionType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'danger'">
                  {{ row.status === 1 ? '启用' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" width="180" />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="handleEditUser(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeleteUser(row)">删除</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleUserCommand(cmd, row)">
                  <el-button link type="info">
                    <Icon name="MoreVertical" :size="14" />
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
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

    <!-- 部门管辖权限分配对话框 -->
    <el-dialog
      v-model="departmentDialogVisible"
      title="分配部门管辖权限"
      width="600px"
      @close="resetDepartmentForm"
    >
      <el-form
        ref="departmentFormRef"
        :model="departmentForm"
        :rules="departmentRules"
        label-width="120px"
      >
        <el-form-item label="资源类型" prop="resourceType">
          <el-select v-model="departmentForm.resourceType" placeholder="请选择资源类型">
            <el-option
              v-for="type in resourceTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="资源ID" prop="resourceId">
          <el-input-number
            v-model="departmentForm.resourceId"
            :min="1"
            placeholder="请输入资源ID"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="管辖部门" prop="departmentId">
          <el-select v-model="departmentForm.departmentId" placeholder="请选择部门">
            <el-option
              v-for="dept in departments"
              :key="dept.id"
              :label="dept.deptName"
              :value="dept.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="管理类型" prop="manageType">
          <el-select v-model="departmentForm.manageType" placeholder="请选择管理类型">
            <el-option
              v-for="type in manageTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="权限范围" prop="permissionScope">
          <el-input
            v-model="departmentForm.permissionScope"
            type="textarea"
            :rows="3"
            placeholder="请描述权限范围"
          />
        </el-form-item>
        <el-form-item label="生效时间" prop="startTime">
          <el-date-picker
            v-model="departmentForm.startTime"
            type="datetime"
            placeholder="开始时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="失效时间" prop="endTime">
          <el-date-picker
            v-model="departmentForm.endTime"
            type="datetime"
            placeholder="结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="departmentForm.remark"
            type="textarea"
            :rows="2"
            placeholder="备注信息"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="departmentDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveDepartmentManager" :loading="saving">
          保存
        </el-button>
      </template>
    </el-dialog>

    <!-- 用户权限分配对话框 -->
    <el-dialog
      v-model="userDialogVisible"
      title="分配用户资源权限"
      width="600px"
      @close="resetUserForm"
    >
      <el-form
        ref="userFormRef"
        :model="userForm"
        :rules="userRules"
        label-width="120px"
      >
        <el-form-item label="用户" prop="userId">
          <el-select v-model="userForm.userId" placeholder="请选择用户" filterable>
            <el-option
              v-for="user in users"
              :key="user.id"
              :label="user.realname || user.username"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="资源类型" prop="resourceType">
          <el-select v-model="userForm.resourceType" placeholder="请选择资源类型">
            <el-option
              v-for="type in resourceTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="资源ID" prop="resourceId">
          <el-input-number
            v-model="userForm.resourceId"
            :min="1"
            placeholder="请输入资源ID"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="权限类型" prop="permissionType">
          <el-select v-model="userForm.permissionType" placeholder="请选择权限类型">
            <el-option
              v-for="type in permissionTypes"
              :key="type.code"
              :label="type.name"
              :value="type.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="生效时间" prop="startTime">
          <el-date-picker
            v-model="userForm.startTime"
            type="datetime"
            placeholder="开始时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="失效时间" prop="endTime">
          <el-date-picker
            v-model="userForm.endTime"
            type="datetime"
            placeholder="结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="userForm.remark"
            type="textarea"
            :rows="2"
            placeholder="备注信息"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveUserPermission" :loading="saving">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import request from '@/utils/request'

// 响应式数据
const activeTab = ref('department')
const loading = ref(false)
const saving = ref(false)

// 部门管辖权限相关
const departmentLoading = ref(false)
const departmentManagers = ref([])
const departmentDialogVisible = ref(false)
const departmentFormRef = ref()

// 用户权限相关
const userLoading = ref(false)
const userPermissions = ref([])
const userDialogVisible = ref(false)
const userFormRef = ref()

// 选项数据
const resourceTypes = ref([])
const manageTypes = ref([])
const permissionTypes = ref([])
const departments = ref([])
const users = ref([])

// 搜索条件
const departmentSearch = reactive({
  resourceType: '',
  departmentId: ''
})

const userSearch = reactive({
  resourceType: '',
  userId: ''
})

// 分页数据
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

// 表单数据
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

// 表单验证规则
const departmentRules = {
  resourceType: [
    { required: true, message: '请选择资源类型', trigger: 'change' }
  ],
  resourceId: [
    { required: true, message: '请输入资源ID', trigger: 'blur' }
  ],
  departmentId: [
    { required: true, message: '请选择部门', trigger: 'change' }
  ],
  manageType: [
    { required: true, message: '请选择管理类型', trigger: 'change' }
  ]
}

const userRules = {
  userId: [
    { required: true, message: '请选择用户', trigger: 'change' }
  ],
  resourceType: [
    { required: true, message: '请选择资源类型', trigger: 'change' }
  ],
  resourceId: [
    { required: true, message: '请输入资源ID', trigger: 'blur' }
  ],
  permissionType: [
    { required: true, message: '请选择权限类型', trigger: 'change' }
  ]
}

const handleDeptCommand = (command, row) => {
  if (command === 'disable' || command === 'enable') {
    handleToggleDepartmentStatus(row)
  }
}

const handleUserCommand = (command, row) => {
  if (command === 'disable' || command === 'enable') {
    handleToggleUserStatus(row)
  }
}

// 页面加载时初始化
onMounted(() => {
  loadResourceTypes()
  loadManageTypes()
  loadPermissionTypes()
  loadDepartments()
  loadUsers()
  loadDepartmentManagers()
})

// 标签页切换
const handleTabChange = (tabName) => {
  if (tabName === 'department') {
    loadDepartmentManagers()
  } else {
    loadUserPermissions()
  }
}

// 加载资源类型
const loadResourceTypes = async () => {
  try {
    const response = await request.get('/rm/resource-types')
    if (response.code === 200) {
      resourceTypes.value = response.data
    }
  } catch (error) {
    ElMessage.error('加载资源类型失败')
  }
}

// 加载管理类型
const loadManageTypes = async () => {
  try {
    const response = await request.get('/rm/manage-types')
    if (response.code === 200) {
      manageTypes.value = response.data
    }
  } catch (error) {
    ElMessage.error('加载管理类型失败')
  }
}

// 加载权限类型
const loadPermissionTypes = async () => {
  try {
    const response = await request.get('/rm/permission-types')
    if (response.code === 200) {
      permissionTypes.value = response.data
    }
  } catch (error) {
    ElMessage.error('加载权限类型失败')
  }
}

// 加载部门列表
const loadDepartments = async () => {
  try {
    const response = await request.get('/dept/tree')
    if (response.code === 200) {
      departments.value = flattenDepartments(response.data)
    }
  } catch (error) {
    ElMessage.error('加载部门列表失败')
  }
}

// 加载用户列表
const loadUsers = async () => {
  try {
    const response = await request.get('/user/list')
    if (response.code === 200) {
      // /user/list返回分页对象PageResult，需要取records数组
      users.value = Array.isArray(response.data) ? response.data : (response.data.records || [])
    }
  } catch (error) {
    ElMessage.error('加载用户列表失败')
  }
}

// 加载部门管辖权限列表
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
      departmentPage.total = response.data.total
    }
  } catch (error) {
    ElMessage.error('加载部门管辖权限失败')
  } finally {
    departmentLoading.value = false
  }
}

// 加载用户权限列表
const loadUserPermissions = async () => {
  userLoading.value = true
  try {
    // TODO: 实现用户权限查询API
    userPermissions.value = []
    userPage.total = 0
  } catch (error) {
    ElMessage.error('加载用户权限失败')
  } finally {
    userLoading.value = false
  }
}

// 处理部门管辖权限分配
const handleAssignDepartment = () => {
  departmentDialogVisible.value = true
}

// 处理用户权限分配
const handleAssignUser = () => {
  userDialogVisible.value = true
}

// 保存部门管辖权限
const saveDepartmentManager = async () => {
  try {
    await departmentFormRef.value.validate()
    saving.value = true

    const url = departmentForm.id ? `/rm/department-managers/${departmentForm.id}` : '/rm/department-managers'
    const method = departmentForm.id ? 'put' : 'post'

    const response = await request[method](url, departmentForm)
    if (response.code === 200) {
      ElMessage.success('保存成功')
      departmentDialogVisible.value = false
      loadDepartmentManagers()
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error('保存失败')
    }
  } finally {
    saving.value = false
  }
}

// 保存用户权限
const saveUserPermission = async () => {
  try {
    await userFormRef.value.validate()
    saving.value = true

    // TODO: 实现用户权限保存API
    ElMessage.success('保存成功')
    userDialogVisible.value = false
    loadUserPermissions()
  } catch (error) {
    if (error !== false) {
      ElMessage.error('保存失败')
    }
  } finally {
    saving.value = false
  }
}

// 工具方法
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
  return dept ? dept.deptName : `部门${id}`
}

const getUserName = (id) => {
  const user = users.value.find(u => u.id === id)
  return user ? (user.realname || user.username) : `用户${id}`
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

// 重置表单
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

// 分页处理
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

// 编辑操作
const handleEditDepartment = (row) => {
  Object.assign(departmentForm, row)
  departmentDialogVisible.value = true
}

const handleEditUser = (row) => {
  Object.assign(userForm, row)
  userDialogVisible.value = true
}

// 状态切换
const handleToggleDepartmentStatus = async (row) => {
  try {
    const newStatus = row.status === 1 ? 0 : 1
    const response = await request.put(`/rm/department-managers/${row.id}/status/${newStatus}`)
    if (response.code === 200) {
      ElMessage.success('状态更新成功')
      loadDepartmentManagers()
    }
  } catch (error) {
    ElMessage.error('状态更新失败')
  }
}

const handleToggleUserStatus = async (row) => {
  // TODO: 实现用户权限状态切换API
  ElMessage.info('用户权限状态切换功能待实现')
}

// 删除操作
const handleDeleteDepartment = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除这条管辖权限记录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const response = await request.delete(`/rm/department-managers/${row.id}`)
    if (response.code === 200) {
      ElMessage.success('删除成功')
      loadDepartmentManagers()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleDeleteUser = async (row) => {
  // TODO: 实现用户权限删除API
  ElMessage.info('用户权限删除功能待实现')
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
</style>
