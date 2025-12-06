<template>
  <el-dialog
    :title="`配置角色权限 - ${role?.roleName}`"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="800px"
    :close-on-click-modal="false"
  >
    <div class="permission-content">
      <div class="role-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="角色名称">
            {{ role?.roleName }}
          </el-descriptions-item>
          <el-descriptions-item label="角色标识">
            {{ role?.roleKey }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="permission-tree">
        <div class="tree-header">
          <h4>权限配置</h4>
          <div class="tree-actions">
            <el-button size="small" @click="handleExpandAll">
              <el-icon><Plus /></el-icon>
              展开全部
            </el-button>
            <el-button size="small" @click="handleCollapseAll">
              <el-icon><Minus /></el-icon>
              收起全部
            </el-button>
            <el-button size="small" @click="handleCheckAll">
              <el-icon><Check /></el-icon>
              全选
            </el-button>
            <el-button size="small" @click="handleUncheckAll">
              <el-icon><Close /></el-icon>
              取消全选
            </el-button>
          </div>
        </div>

        <el-tree
          ref="permissionTree"
          :data="permissionTreeData"
          :props="{ children: 'children', label: 'label' }"
          show-checkbox
          node-key="id"
          :default-checked-keys="selectedPermissions"
          :default-expanded-keys="expandedKeys"
          class="permission-tree-component"
          @check="handleCheckChange"
        />
      </div>

      <div class="selected-permissions">
        <h4>已选权限</h4>
        <el-tag
          v-for="permission in selectedPermissionLabels"
          :key="permission.id"
          closable
          @close="handleRemovePermission(permission.id)"
          class="permission-tag"
        >
          {{ permission.label }}
        </el-tag>
        <div v-if="selectedPermissionLabels.length === 0" class="empty-tip">
          暂未选择任何权限
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          保存权限配置
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Plus,
  Minus,
  Check,
  Close
} from '@element-plus/icons-vue'
import { roleApi } from '@/api/system/role'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  role: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const permissionTree = ref()
const submitLoading = ref(false)
const permissionTreeData = ref([])
const selectedPermissions = ref([])
const expandedKeys = ref([])

// 获取权限标签列表
const selectedPermissionLabels = computed(() => {
  const labels = []
  const findNodeById = (nodes, id) => {
    for (const node of nodes) {
      if (node.id === id) {
        return node
      }
      if (node.children) {
        const found = findNodeById(node.children, id)
        if (found) return found
      }
    }
    return null
  }

  selectedPermissions.value.forEach(id => {
    const node = findNodeById(permissionTreeData.value, id)
    if (node) {
      labels.push(node)
    }
  })

  return labels
})

// 获取权限树
const fetchPermissionTree = async () => {
  try {
    const response = await roleApi.getRolePermissionsTree()
    if (response.code === 200) {
      permissionTreeData.value = response.data || []
      // 默认展开一级节点
      expandedKeys.value = permissionTreeData.value.map(node => node.id)
    } else {
      ElMessage.error(response.message || '获取权限树失败')
    }
  } catch (error) {
    console.error('获取权限树失败:', error)
    ElMessage.error('获取权限树失败')
  }
}

// 获取角色权限
const fetchRolePermissions = async () => {
  if (!props.role?.id) return

  try {
    const response = await roleApi.getRolePermissions(props.role.id)
    if (response.code === 200) {
      selectedPermissions.value = (response.data || []).map(perm => perm.menuId)
    }
  } catch (error) {
    console.error('获取角色权限失败:', error)
  }
}

// 监听对话框显示状态
watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.role) {
      await fetchPermissionTree()
      await fetchRolePermissions()
      nextTick(() => {
        // 确保树组件渲染完成后再设置选中状态
        if (permissionTree.value) {
          permissionTree.value.setCheckedKeys(selectedPermissions.value)
        }
      })
    }
  }
)

// 展开/收起操作
const handleExpandAll = () => {
  if (permissionTree.value) {
    const allKeys = []
    const getAllKeys = (nodes) => {
      nodes.forEach(node => {
        allKeys.push(node.id)
        if (node.children) {
          getAllKeys(node.children)
        }
      })
    }
    getAllKeys(permissionTreeData.value)
    expandedKeys.value = allKeys
  }
}

const handleCollapseAll = () => {
  expandedKeys.value = []
}

const handleCheckAll = () => {
  if (permissionTree.value) {
    const allKeys = []
    const getAllKeys = (nodes) => {
      nodes.forEach(node => {
        allKeys.push(node.id)
        if (node.children) {
          getAllKeys(node.children)
        }
      })
    }
    getAllKeys(permissionTreeData.value)
    permissionTree.value.setCheckedKeys(allKeys)
    selectedPermissions.value = allKeys
  }
}

const handleUncheckAll = () => {
  if (permissionTree.value) {
    permissionTree.value.setCheckedKeys([])
    selectedPermissions.value = []
  }
}

// 选择权限变化
const handleCheckChange = (data, checked) => {
  selectedPermissions.value = permissionTree.value.getCheckedKeys()
}

// 移除权限
const handleRemovePermission = (permissionId) => {
  selectedPermissions.value = selectedPermissions.value.filter(id => id !== permissionId)
  nextTick(() => {
    if (permissionTree.value) {
      permissionTree.value.setCheckedKeys(selectedPermissions.value)
    }
  })
}

// 关闭对话框
const handleClose = () => {
  emit('update:modelValue', false)
  selectedPermissions.value = []
}

// 提交权限配置
const handleSubmit = async () => {
  if (!props.role?.id) {
    ElMessage.error('角色信息无效')
    return
  }

  submitLoading.value = true
  try {
    const response = await roleApi.assignRolePermissions(props.role.id, selectedPermissions.value)
    if (response.code === 200) {
      ElMessage.success('权限配置保存成功')
      emit('success')
    } else {
      ElMessage.error(response.message || '权限配置保存失败')
    }
  } catch (error) {
    console.error('保存角色权限失败:', error)
    ElMessage.error('权限配置保存失败')
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.permission-content {
  .role-info {
    margin-bottom: 24px;
  }

  .permission-tree {
    margin-bottom: 24px;

    .tree-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16px;

      h4 {
        margin: 0;
        font-size: 16px;
        font-weight: 500;
        color: #303133;
      }

      .tree-actions {
        display: flex;
        gap: 8px;
      }
    }

    .permission-tree-component {
      max-height: 400px;
      overflow-y: auto;
      border: 1px solid #e4e7ed;
      border-radius: 4px;
      padding: 8px;
    }
  }

  .selected-permissions {
    h4 {
      margin: 0 0 12px 0;
      font-size: 16px;
      font-weight: 500;
      color: #303133;
    }

    .permission-tag {
      margin: 0 8px 8px 0;
    }

    .empty-tip {
      color: #909399;
      font-size: 14px;
      text-align: center;
      padding: 20px 0;
      background-color: #f5f7fa;
      border-radius: 4px;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

:deep(.el-tree) {
  .el-tree-node__content {
    height: 36px;

    &:hover {
      background-color: #f5f7fa;
    }
  }

  .el-tree-node__expand-icon {
    color: #c0c4cc;

    &.is-leaf {
      visibility: hidden;
    }
  }
}
</style>