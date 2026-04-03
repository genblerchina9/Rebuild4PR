<template>
  <el-dialog
    :title="t('systemMgmt.role.permissionConfig') + ' - ' + role?.roleName"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="800px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
  >
    <div class="permission-content">
      <div class="role-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('systemMgmt.role.roleName')">
            {{ role?.roleName }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.role.roleKey')">
            {{ role?.roleKey }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="permission-tree">
        <div class="tree-header">
          <h4>{{ t('systemMgmt.role.permissionConfig') }}</h4>
          <div class="tree-actions">
            <el-button size="small" @click="handleExpandAll">
              <Icon name="ChevronsDown" :size="14" />
              {{ t('systemMgmt.role.expandAll') }}
            </el-button>
            <el-button size="small" @click="handleCollapseAll">
              <Icon name="ChevronsUp" :size="14" />
              {{ t('systemMgmt.role.collapseAll') }}
            </el-button>
            <el-button size="small" @click="handleCheckAll">
              <Icon name="CheckSquare" :size="14" />
              {{ t('systemMgmt.role.checkAll') }}
            </el-button>
            <el-button size="small" @click="handleUncheckAll">
              <Icon name="Square" :size="14" />
              {{ t('systemMgmt.role.uncheckAll') }}
            </el-button>
          </div>
        </div>

        <el-tree
          ref="permissionTree"
          :data="permissionTreeData"
          :props="{ children: 'children', label: 'menuName' }"
          show-checkbox
          node-key="id"
          :default-expanded-keys="expandedKeys"
          class="permission-tree-component"
          @check="handleCheckChange"
        />
      </div>

      <div class="selected-permissions">
        <h4>{{ t('systemMgmt.role.selectedPermissions') }}</h4>
        <el-tag
          v-for="permission in selectedPermissionLabels"
          :key="permission.id"
          closable
          @close="handleRemovePermission(permission.id)"
          class="permission-tag"
        >
          {{ permission.menuName }}
        </el-tag>
        <div v-if="selectedPermissionLabels.length === 0" class="empty-tip">
          {{ t('systemMgmt.role.noPermissionSelected') }}
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ t('systemMgmt.role.savePermConfig') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { roleApi } from '@/api/system/role'

const { t } = useI18n()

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

const fetchPermissionTree = async () => {
  try {
    const response = await roleApi.getRolePermissionsTree()
    if (response.code === 200) {
      permissionTreeData.value = response.data || []
      expandedKeys.value = permissionTreeData.value.map(node => node.id)
    } else {
      ElMessage.error(response.message || t('systemMgmt.role.fetchPermTreeFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch permission tree:', error)
    ElMessage.error(t('systemMgmt.role.fetchPermTreeFailed'))
  }
}

const fetchRolePermissions = async () => {
  if (!props.role?.id) return

  try {
    const response = await roleApi.getRolePermissions(props.role.id)
    if (response.code === 200) {
      selectedPermissions.value = response.data || []
    }
  } catch (error) {
    console.error('Failed to fetch role permissions:', error)
  }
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

watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.role) {
      await fetchPermissionTree()
      await fetchRolePermissions()
      nextTick(() => {
        if (permissionTree.value) {
          // el-tree 非 check-strictly 模式下，setCheckedKeys 只对叶子节点生效
          // 如果传入父节点ID会导致其所有子节点被自动全选，所以必须过滤掉非叶子节点
          const leafIds = getLeafNodeIds(permissionTreeData.value)
          const leafOnlyKeys = selectedPermissions.value.filter(id => leafIds.has(id))
          permissionTree.value.setCheckedKeys(leafOnlyKeys)
          // 设置完后重新同步（包含半选父节点）
          const checkedKeys = permissionTree.value.getCheckedKeys()
          const halfCheckedKeys = permissionTree.value.getHalfCheckedKeys()
          selectedPermissions.value = [...checkedKeys, ...halfCheckedKeys]
        }
      })
    }
  }
)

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

const handleCheckChange = (data, checked) => {
  // 必须同时获取全选和半选的key，否则半选的父目录不会保存，导致子菜单变成孤儿节点
  const checkedKeys = permissionTree.value.getCheckedKeys()
  const halfCheckedKeys = permissionTree.value.getHalfCheckedKeys()
  selectedPermissions.value = [...checkedKeys, ...halfCheckedKeys]
}

const handleRemovePermission = (permissionId) => {
  selectedPermissions.value = selectedPermissions.value.filter(id => id !== permissionId)
  nextTick(() => {
    if (permissionTree.value) {
      permissionTree.value.setCheckedKeys(selectedPermissions.value)
      // 重新同步半选状态
      const checkedKeys = permissionTree.value.getCheckedKeys()
      const halfCheckedKeys = permissionTree.value.getHalfCheckedKeys()
      selectedPermissions.value = [...checkedKeys, ...halfCheckedKeys]
    }
  })
}

const handleClose = () => {
  emit('update:modelValue', false)
  selectedPermissions.value = []
}

const handleSubmit = async () => {
  if (!props.role?.id) {
    ElMessage.error(t('systemMgmt.role.roleInvalid'))
    return
  }

  submitLoading.value = true
  try {
    const response = await roleApi.assignRolePermissions(props.role.id, selectedPermissions.value)
    if (response.code === 200) {
      ElMessage.success(t('systemMgmt.role.permSaveSuccess', { count: selectedPermissions.value.length }))
      emit('success')
    } else {
      ElMessage.error(response.message || t('systemMgmt.role.permSaveFailed', { errors: '' }))
    }
  } catch (error) {
    console.error('Failed to save role permissions:', error)
    ElMessage.error(t('systemMgmt.role.permSaveFailed', { errors: '' }))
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
        color: var(--text-primary);
      }

      .tree-actions {
        display: flex;
        gap: 8px;
      }
    }

    .permission-tree-component {
      max-height: 400px;
      overflow-y: auto;
      border: 1px solid var(--border-base);
      border-radius: 4px;
      padding: 8px;
    }
  }

  .selected-permissions {
    h4 {
      margin: 0 0 12px 0;
      font-size: 16px;
      font-weight: 500;
      color: var(--text-primary);
    }

    .permission-tag {
      margin: 0 8px 8px 0;
    }

    .empty-tip {
      color: var(--text-secondary);
      font-size: 14px;
      text-align: center;
      padding: 20px 0;
      background-color: var(--bg-section);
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
      background-color: var(--bg-section);
    }
  }

  .el-tree-node__expand-icon {
    color: var(--text-placeholder);

    &.is-leaf {
      visibility: hidden;
    }
  }
}
</style>
