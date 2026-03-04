<template>
  <el-dialog
    :title="t('systemMgmt.user.assignRole')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="role-assign-content">
      <div class="user-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('systemMgmt.user.username')">
            {{ user?.username }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.user.realname')">
            {{ user?.realname }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="role-selection">
        <h4>{{ t('systemMgmt.user.selectRole') }}</h4>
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
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ t('common.confirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api/system/user'
import { roleApi } from '@/api/system/role'

const { t } = useI18n()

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

const fetchRoles = async () => {
  loading.value = true
  try {
    const response = await roleApi.getRoleList({})
    if (response.code === 200) {
      roleList.value = response.data.rows || []
    } else {
      ElMessage.error(response.message || t('systemMgmt.user.fetchRolesFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch role list:', error)
    ElMessage.error(t('systemMgmt.user.fetchRolesFailed'))
  } finally {
    loading.value = false
  }
}

const fetchUserRoles = async () => {
  if (!props.user?.id) return

  try {
    const response = await userApi.getUserRoles(props.user.id)
    if (response.code === 200) {
      selectedRoleIds.value = (response.data || []).map(role => role.id)
    }
  } catch (error) {
    console.error('Failed to fetch user roles:', error)
  }
}

watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.user) {
      await fetchRoles()
      await fetchUserRoles()
    }
  }
)

const handleClose = () => {
  emit('update:modelValue', false)
  selectedRoleIds.value = []
}

const handleSubmit = async () => {
  if (!props.user?.id) {
    ElMessage.error(t('systemMgmt.user.userInvalid'))
    return
  }

  submitLoading.value = true
  try {
    const response = await userApi.assignRoles(props.user.id, selectedRoleIds.value)
    if (response.code === 200) {
      ElMessage.success(t('systemMgmt.user.roleAssignSuccess'))
      emit('success')
    } else {
      ElMessage.error(response.message || t('systemMgmt.user.roleAssignFailed'))
    }
  } catch (error) {
    console.error('Failed to assign roles:', error)
    ElMessage.error(t('systemMgmt.user.roleAssignFailed'))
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
      color: var(--text-primary);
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
      border: 1px solid var(--border-base);
      border-radius: 6px;
      transition: all 0.3s;
      cursor: pointer;

      &:hover {
        border-color: var(--primary);
        background-color: var(--bg-info-light);
      }

      .role-info {
        margin-left: 24px;

        .role-name {
          font-size: 14px;
          font-weight: 500;
          color: var(--text-primary);
          margin-bottom: 4px;
        }

        .role-key {
          font-size: 12px;
          color: var(--text-secondary);
          margin-bottom: 4px;
        }

        .role-desc {
          font-size: 12px;
          color: var(--text-regular);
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
    border-color: var(--primary);
    background-color: var(--bg-info-light);
  }
}
</style>
