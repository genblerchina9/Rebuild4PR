<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">权限矩阵配置</h1>
        <p class="page-subtitle">配置用户或角色的数据访问权限矩阵</p>
      </div>
      <div class="page-actions">
        <el-button @click="handleRefresh">
          <Icon name="RefreshCw" :size="16" />
          刷新
        </el-button>
      </div>
    </div>

    <!-- 配置选项区 -->
    <el-card class="config-card">
      <el-row :gutter="20" class="config-row">
        <el-col :span="6">
          <el-form-item label="资源类型">
            <el-select
              v-model="selectedResourceType"
              placeholder="请选择资源类型"
              @change="handleResourceTypeChange"
              style="width: 100%"
              value-key="value">
              <el-option
                v-for="type in resourceTypes"
                :key="type.value"
                :label="type.label"
                :value="type.value">
                <Icon :name="type.icon" :size="16" style="margin-right: 8px" />
                {{ type.label }}
              </el-option>
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="6">
          <el-form-item label="权限主体">
            <el-select
              v-model="selectedSubjectType"
              placeholder="请选择权限主体"
              @change="handleSubjectTypeChange"
              style="width: 100%">
              <el-option label="用户权限" value="USER" />
              <el-option label="角色权限" value="ROLE" />
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="8">
          <el-form-item label="选择用户/角色">
            <el-select
              v-model="selectedSubjectId"
              placeholder="请选择用户或角色"
              filterable
              style="width: 100%"
              :disabled="!selectedSubjectType"
              value-key="value">
              <el-option
                v-for="item in subjectOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value">
                <Icon :name="selectedSubjectType === 'USER' ? 'User' : 'Users'" :size="16" style="margin-right: 8px" />
                {{ item.label }}
              </el-option>
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="4">
          <el-form-item>
            <el-button
              type="primary"
              @click="loadPermissionMatrix"
              :disabled="!selectedResourceType || !selectedSubjectId"
              :loading="loading">
              加载权限矩阵
            </el-button>
          </el-form-item>
        </el-col>
      </el-row>
    </el-card>

    <!-- 权限矩阵配置区域 -->
    <el-card v-if="permissionMatrixData.length > 0" class="matrix-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            {{ selectedResourceTypeLabel }} - {{ selectedSubjectTypeLabel }}权限矩阵
          </span>
          <div class="header-actions">
            <el-button @click="handleResetPermission">重置权限</el-button>
            <el-button type="primary" @click="handleSavePermission" :loading="saving">
              <Icon name="Check" :size="16" />
              保存权限配置
            </el-button>
          </div>
        </div>
      </template>

      <!-- 权限矩阵表格 -->
      <div class="matrix-table-container">
        <el-table
          :data="permissionMatrixData"
          border
          style="width: 100%"
          :max-height="500">
          <el-table-column prop="operationName" label="操作类型" width="120" fixed="left">
            <template #default="{ row }">
              <div class="operation-cell">
                <Icon :name="row.operationIcon" :size="16" />
                <span>{{ row.operationName }}</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column
            v-for="scope in permissionScopes"
            :key="scope.value"
            :label="scope.label"
            :width="150">
            <template #header>
              <div class="scope-header">
                <Icon :name="scope.icon" :size="16" />
                <span>{{ scope.label }}</span>
                <el-tooltip :content="scope.description" placement="top">
                  <Icon name="Info" :size="14" class="info-icon" />
                </el-tooltip>
              </div>
            </template>

            <template #default="{ row }">
              <el-checkbox
                v-model="row.permissions[scope.value]"
                @change="handlePermissionChange(row, scope.value)"
                :disabled="row.readOnly && scope.value === 1">
                <span class="permission-text">{{ getPermissionText(row.permissions[scope.value]) }}</span>
              </el-checkbox>

              <!-- 自定义权限配置 -->
              <div v-if="row.permissions[scope.value] && scope.value === 2" class="custom-config">
                <el-button
                  size="small"
                  link
                  type="primary"
                  @click="handleCustomConfig(row, scope.value)">
                  <Icon name="Settings" :size="14" />
                  自定义配置
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>

    <!-- 权限预览区域 -->
    <el-card v-if="permissionMatrixData.length > 0" class="preview-card">
      <template #header>
        <span class="card-title">权限预览</span>
      </template>

      <el-descriptions :column="3" border>
        <el-descriptions-item label="当前配置">
          {{ permissionSummary.configuredCount }} / {{ permissionSummary.totalCount }} 项已配置
        </el-descriptions-item>
        <el-descriptions-item label="权限范围">
          <el-tag
            v-for="scope in configuredScopes"
            :key="scope.value"
            size="small"
            class="scope-tag">
            {{ scope.label }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="最后更新">
          {{ lastUpdateTime || '暂无' }}
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- 自定义权限配置对话框 -->
    <el-dialog
      v-model="customConfigDialog.visible"
      title="自定义权限配置"
      width="600px"
      :before-close="handleCustomConfigClose">
      <div class="custom-config-content">
        <el-form :model="customConfigDialog.form" label-width="120px">
          <el-form-item label="操作类型">
            <span>{{ customConfigDialog.currentRow?.operationName }}</span>
          </el-form-item>

          <el-form-item label="权限表达式">
            <el-input
              v-model="customConfigDialog.form.sqlCondition"
              type="textarea"
              :rows="4"
              placeholder="请输入SQL条件表达式，例如：dept_id IN (1,2,3)" />
          </el-form-item>

          <el-form-item label="配置说明">
            <el-input
              v-model="customConfigDialog.form.description"
              placeholder="请输入权限配置说明" />
          </el-form-item>
        </el-form>

        <div class="config-help">
          <el-alert
            title="配置说明"
            type="info"
            :closable="false"
            show-icon>
            <p>• 支持SQL条件表达式来定义权限范围</p>
            <p>• 可以使用字段名、比较运算符、IN、LIKE等</p>
            <p>• 示例：dept_id IN (1,2,3) 或 create_time >= '2024-01-01'</p>
          </el-alert>
        </div>
      </div>

      <template #footer>
        <el-button @click="customConfigDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveCustomConfig">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import * as permissionMatrixApi from '@/api/permissionMatrix'
import request from '@/utils/request'

// 响应式数据
const loading = ref(false)
const saving = ref(false)
const selectedResourceType = ref('')
const selectedSubjectType = ref('')
const selectedSubjectId = ref('')
const resourceTypes = ref([])
const subjectOptions = ref([])
const permissionMatrixData = ref([])
const lastUpdateTime = ref('')

// 自定义配置对话框
const customConfigDialog = reactive({
  visible: false,
  currentRow: null,
  form: {
    sqlCondition: '',
    description: ''
  }
})

// 权限范围定义
const permissionScopes = ref([
  {
    value: 1,
    label: '全部数据',
    icon: 'Monitor',
    description: '可以访问所有数据，不受限制'
  },
  {
    value: 2,
    label: '自定义数据',
    icon: 'Settings',
    description: '根据自定义条件筛选数据'
  },
  {
    value: 3,
    label: '本部门数据',
    icon: 'Building2',
    description: '只能访问本部门的数据'
  },
  {
    value: 4,
    label: '本部门及以下',
    icon: 'GitBranch',
    description: '可以访问本部门及下级部门的数据'
  },
  {
    value: 5,
    label: '个人数据',
    icon: 'User',
    description: '只能访问个人创建的数据'
  }
])

// 计算属性
const selectedResourceTypeLabel = computed(() => {
  const type = resourceTypes.value.find(t => t.value === selectedResourceType.value)
  return type ? type.label : ''
})

const selectedSubjectTypeLabel = computed(() => {
  return selectedSubjectType.value === 'USER' ? '用户' : '角色'
})

const permissionSummary = computed(() => {
  let configuredCount = 0
  let totalCount = 0

  permissionMatrixData.value.forEach(row => {
    Object.values(row.permissions).forEach(permission => {
      totalCount++
      if (permission) configuredCount++
    })
  })

  return { configuredCount, totalCount }
})

const configuredScopes = computed(() => {
  const scopes = new Set()
  permissionMatrixData.value.forEach(row => {
    Object.entries(row.permissions).forEach(([scopeValue, hasPermission]) => {
      if (hasPermission) {
        scopes.add(parseInt(scopeValue))
      }
    })
  })
  return permissionScopes.value.filter(scope => scopes.has(scope.value))
})

// 方法
const handleRefresh = async () => {
  await loadResourceTypes()
  if (selectedResourceType.value && selectedSubjectType.value && selectedSubjectId.value) {
    await loadPermissionMatrix()
  }
}

const handleResourceTypeChange = () => {
  selectedSubjectId.value = ''
  permissionMatrixData.value = []
  if (selectedResourceType.value && selectedSubjectType.value) {
    loadSubjectOptions()
  }
}

const handleSubjectTypeChange = () => {
  selectedSubjectId.value = ''
  permissionMatrixData.value = []
  if (selectedResourceType.value && selectedSubjectType.value) {
    loadSubjectOptions()
  }
}

const handlePermissionChange = (row, scopeValue) => {
  // 如果选择了自定义权限，自动取消其他权限
  if (scopeValue === 2 && row.permissions[2]) {
    Object.keys(row.permissions).forEach(key => {
      if (key !== '2') {
        row.permissions[key] = false
      }
    })
  } else if (scopeValue !== 2 && row.permissions[scopeValue]) {
    row.permissions[2] = false
  }
}

const handleCustomConfig = (row, scopeValue) => {
  customConfigDialog.currentRow = row
  customConfigDialog.form.sqlCondition = row.customConfig?.sqlCondition || ''
  customConfigDialog.form.description = row.customConfig?.description || ''
  customConfigDialog.visible = true
}

const handleCustomConfigClose = () => {
  customConfigDialog.visible = false
  customConfigDialog.currentRow = null
  customConfigDialog.form = { sqlCondition: '', description: '' }
}

const handleSaveCustomConfig = () => {
  if (!customConfigDialog.form.sqlCondition.trim()) {
    ElMessage.warning('请输入权限表达式')
    return
  }

  customConfigDialog.currentRow.customConfig = {
    sqlCondition: customConfigDialog.form.sqlCondition,
    description: customConfigDialog.form.description
  }

  customConfigDialog.visible = false
  ElMessage.success('自定义配置保存成功')
}

const handleResetPermission = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要重置当前权限配置吗？此操作不可恢复。',
      '重置权限',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    permissionMatrixData.value.forEach(row => {
      Object.keys(row.permissions).forEach(key => {
        row.permissions[key] = false
      })
      row.customConfig = null
    })

    ElMessage.success('权限配置已重置')
  } catch {
    // 用户取消操作
  }
}

const handleSavePermission = async () => {
  saving.value = true
  try {
    const permissionData = permissionMatrixData.value.map(row => ({
      operationType: row.operationType,
      permissions: row.permissions,
      customConfig: row.customConfig
    }))

    await permissionMatrixApi.savePermissionConfig({
      resourceType: selectedResourceType.value,
      subjectType: selectedSubjectType.value,
      subjectId: selectedSubjectId.value,
      permissions: permissionData
    })

    lastUpdateTime.value = new Date().toLocaleString()
    ElMessage.success('权限配置保存成功')
  } catch (error) {
    ElMessage.error('保存失败：' + (error.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

const getPermissionText = (hasPermission) => {
  return hasPermission ? '已授权' : '未授权'
}

// API调用
const loadResourceTypes = async () => {
  try {
    console.log('开始加载资源类型...')
    const response = await permissionMatrixApi.getResourceTypes()
    console.log('资源类型API响应:', response)

    if (response && response.data) {
      resourceTypes.value = response.data.map(type => ({
        value: type,
        label: getResourceTypeLabel(type),
        icon: getResourceTypeIcon(type)
      }))
      console.log('资源类型加载成功:', resourceTypes.value)

      // 默认选择第一个资源类型
      if (resourceTypes.value.length > 0 && !selectedResourceType.value) {
        selectedResourceType.value = resourceTypes.value[0].value
        console.log('自动选择资源类型:', selectedResourceType.value)
      }
    } else {
      console.warn('资源类型API响应数据为空')
      ElMessage.warning('资源类型数据为空')
    }
  } catch (error) {
    console.error('加载资源类型失败:', error)
    ElMessage.error('加载资源类型失败：' + (error.message || '未知错误'))
  }
}

const loadSubjectOptions = async () => {
  try {
    console.log('开始加载主体选项...', { subjectType: selectedSubjectType.value })

    const url = selectedSubjectType.value === 'USER'
      ? 'user/list'
      : 'role/list'

    console.log('请求URL:', url)
    const response = await request.get(url)
    console.log('主体选项API响应:', response)

    const data = response.data.records || response.data || []

    // 格式化选项数据，确保有正确的显示名称和值
    subjectOptions.value = data.map(item => {
      if (selectedSubjectType.value === 'USER') {
        return {
          value: item.id,
          label: item.realname || item.username,
          username: item.username,
          realname: item.realname,
          email: item.email
        }
      } else {
        return {
          value: item.id,
          label: item.roleName,
          roleKey: item.roleKey,
          roleName: item.roleName
        }
      }
    })

    console.log('主体选项加载成功:', subjectOptions.value)
  } catch (error) {
    console.error('加载用户/角色列表失败:', error)
    ElMessage.error('加载用户/角色列表失败：' + (error.message || '未知错误'))
  }
}

const loadPermissionMatrix = async () => {
  loading.value = true
  try {
    console.log('开始加载权限矩阵...', {
      subjectType: selectedSubjectType.value,
      subjectId: selectedSubjectId.value,
      resourceType: selectedResourceType.value
    })

    let response
    if (selectedSubjectType.value === 'USER') {
      response = await permissionMatrixApi.getUserPermissionMatrix(selectedSubjectId.value, selectedResourceType.value)
    } else {
      response = await permissionMatrixApi.getRolePermissionMatrix(selectedSubjectId.value, selectedResourceType.value)
    }

    console.log('权限矩阵API响应:', response)

    // 初始化权限矩阵数据
    const operations = ['READ', 'CREATE', 'UPDATE', 'DELETE']
    permissionMatrixData.value = operations.map(operation => ({
      operationType: operation,
      operationName: getOperationLabel(operation),
      operationIcon: getOperationIcon(operation),
      permissions: {
        '1': false,
        '2': false,
        '3': false,
        '4': false,
        '5': false
      },
      customConfig: null,
      readOnly: operation === 'READ'
    }))

    console.log('初始化权限矩阵数据:', permissionMatrixData.value)

    // 如果有现有权限数据，加载它们
    if (response && response.data && response.data.permissions) {
      console.log('加载现有权限数据:', response.data.permissions)
      response.data.permissions.forEach(permission => {
        const row = permissionMatrixData.value.find(r => r.operationType === permission.operationType)
        if (row) {
          row.permissions = { ...row.permissions, ...permission.permissions }
          row.customConfig = permission.customConfig
          console.log(`更新权限行 ${permission.operationType}:`, row)
        }
      })
    } else {
      console.warn('权限矩阵响应数据为空或格式不正确')
    }

    console.log('最终权限矩阵数据:', permissionMatrixData.value)
    ElMessage.success('权限矩阵加载成功')
  } catch (error) {
    console.error('加载权限矩阵失败:', error)
    ElMessage.error('加载权限矩阵失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

// 辅助函数
const getResourceTypeLabel = (type) => {
  const labels = {
    'DEPT': '部门数据',
    'ASSET': '资产数据',
    'MERCHANT': '商户数据'
  }
  return labels[type] || type
}

const getResourceTypeIcon = (type) => {
  const icons = {
    'DEPT': 'Building2',
    'ASSET': 'Home',
    'MERCHANT': 'ShoppingBag'
  }
  return icons[type] || 'Settings'
}

const getOperationLabel = (operation) => {
  const labels = {
    'READ': '查看',
    'CREATE': '新增',
    'UPDATE': '修改',
    'DELETE': '删除'
  }
  return labels[operation] || operation
}

const getOperationIcon = (operation) => {
  const icons = {
    'READ': 'Eye',
    'CREATE': 'PlusCircle',
    'UPDATE': 'Edit',
    'DELETE': 'Trash2'
  }
  return icons[operation] || 'Eye'
}

// 生命周期
onMounted(() => {
  console.log('权限矩阵组件挂载，开始初始化...')
  loadResourceTypes()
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

.config-card {
  margin-bottom: var(--space-md);
}

.config-row {
  margin-top: var(--space-md);
}

.matrix-card {
  margin-bottom: var(--space-md);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium);
  color: var(--text-primary);
}

.header-actions {
  display: flex;
  gap: var(--space-sm);
}

.matrix-table-container {
  margin-top: var(--space-md);
}

.operation-cell {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
}

.scope-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-xs);

  .info-icon {
    color: var(--text-secondary);
    cursor: help;
  }
}

.permission-text {
  font-size: var(--font-size-secondary);
  color: var(--text-regular);
}

.custom-config {
  margin-top: var(--space-xs);
}

.preview-card {
  margin-bottom: var(--space-md);
}

.scope-tag {
  margin-right: var(--space-sm);
}

.custom-config-content {
  max-height: 400px;
  overflow-y: auto;
}

.config-help {
  margin-top: var(--space-md);

  p {
    margin: 4px 0;
    font-size: var(--font-size-secondary);
    color: var(--text-regular);
  }
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .config-row :deep(.el-col) {
    margin-bottom: var(--space-md);
  }
}
</style>
