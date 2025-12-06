<template>
  <el-dialog
    title="分配角色"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="role-assign-content">
      <div class="user-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户名">
            {{ user?.username }}
          </el-descriptions-item>
          <el-descriptions-item label="姓名">
            {{ user?.realname }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="role-selection">
        <h4>选择角色</h4>
        <el-checkbox-group v-model="selectedRoleIds" v-loading="loading">
          <div class="role-list">
            <el-checkbox
              v-for="role in roleList"
              :key="role.id"
              :label="role.id"
              class="role-item"
            >
              <div class="role-info">
                <div class="role-name">{{ role.roleName }}</div>
                <div class="role-key">{{ role.roleKey }}</div>
                <div class="role-desc" v-if="role.remark">{{ role.remark }}</div>
              </div>
            </el-checkbox>
          </div>
        </el-checkbox-group>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          确定
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api/system/user'
import { roleApi } from '@/api/system/role'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  user: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const loading = ref(false)
const submitLoading = ref(false)
const roleList = ref([])
const selectedRoleIds = ref([])

// 获取角色列表
const fetchRoles = async () => {
  loading.value = true
  try {
    const response = await roleApi.getRoleList({})
    if (response.code === 200) {
      roleList.value = response.data.rows || []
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

// 获取用户当前角色
const fetchUserRoles = async () => {
  if (!props.user?.id) return

  try {
    const response = await userApi.getUserRoles(props.user.id)
    if (response.code === 200) {
      selectedRoleIds.value = (response.data || []).map(role => role.id)
    }
  } catch (error) {
    console.error('获取用户角色失败:', error)
  }
}

// 监听对话框显示状态
watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.user) {
      await fetchRoles()
      await fetchUserRoles()
    }
  }
)

// 关闭对话框
const handleClose = () => {
  emit('update:modelValue', false)
  selectedRoleIds.value = []
}

// 提交角色分配
const handleSubmit = async () => {
  if (!props.user?.id) {
    ElMessage.error('用户信息无效')
    return
  }

  submitLoading.value = true
  try {
    const response = await userApi.assignRoles(props.user.id, selectedRoleIds.value)
    if (response.code === 200) {
      ElMessage.success('角色分配成功')
      emit('success')
    } else {
      ElMessage.error(response.message || '角色分配失败')
    }
  } catch (error) {
    console.error('角色分配失败:', error)
    ElMessage.error('角色分配失败')
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.role-assign-content {
  .user-info {
    margin-bottom: 24px;
  }

  .role-selection {
    h4 {
      margin: 0 0 16px 0;
      font-size: 16px;
      font-weight: 500;
      color: #303133;
    }

    .role-list {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
      gap: 12px;
      max-height: 400px;
      overflow-y: auto;
      padding: 4px;
    }

    .role-item {
      margin: 0;
      padding: 12px;
      border: 1px solid #e4e7ed;
      border-radius: 6px;
      transition: all 0.3s;
      cursor: pointer;

      &:hover {
        border-color: #409eff;
        background-color: #f0f9ff;
      }

      .role-info {
        margin-left: 24px;

        .role-name {
          font-size: 14px;
          font-weight: 500;
          color: #303133;
          margin-bottom: 4px;
        }

        .role-key {
          font-size: 12px;
          color: #909399;
          margin-bottom: 4px;
        }

        .role-desc {
          font-size: 12px;
          color: #606266;
          line-height: 1.4;
          word-break: break-all;
        }
      }
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

:deep(.el-checkbox__input.is-checked + .el-checkbox__label) {
  .role-item {
    border-color: #409eff;
    background-color: #f0f9ff;
  }
}
</style>