<template>
  <el-dialog
    :title="t('systemMgmt.role.dataPermission') + ' - ' + role?.roleName"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
  >
    <div class="data-scope-content">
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

      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        class="data-scope-form"
      >
        <el-form-item :label="t('systemMgmt.role.dataPermission')" prop="dataScope">
          <el-radio-group v-model="formData.dataScope" @change="handleDataScopeChange">
            <el-radio :value="1">{{ t('systemMgmt.role.allDataScope') }}</el-radio>
            <el-radio :value="2">{{ t('systemMgmt.role.customDataScope') }}</el-radio>
            <el-radio :value="3">{{ t('systemMgmt.role.deptDataScope') }}</el-radio>
            <el-radio :value="4">{{ t('systemMgmt.role.deptAndChildDataScope') }}</el-radio>
            <el-radio :value="5">{{ t('systemMgmt.role.selfDataScope') }}</el-radio>
          </el-radio-group>
          <div class="data-scope-tips">
            <div v-if="formData.dataScope === 1" class="tip-item">
              <Icon name="Info" :size="16" />
              {{ t('systemMgmt.role.allDataScopeDesc') }}
            </div>
            <div v-if="formData.dataScope === 2" class="tip-item">
              <Icon name="Info" :size="16" />
              {{ t('systemMgmt.role.customDataScopeDesc') }}
            </div>
            <div v-if="formData.dataScope === 3" class="tip-item">
              <Icon name="Info" :size="16" />
              {{ t('systemMgmt.role.deptDataScopeDesc') }}
            </div>
            <div v-if="formData.dataScope === 4" class="tip-item">
              <Icon name="Info" :size="16" />
              {{ t('systemMgmt.role.deptAndChildDataScopeDesc') }}
            </div>
            <div v-if="formData.dataScope === 5" class="tip-item">
              <Icon name="Info" :size="16" />
              {{ t('systemMgmt.role.selfDataScopeDesc') }}
            </div>
          </div>
        </el-form-item>

        <el-form-item
          :label="t('systemMgmt.role.customDeptPerm')"
          prop="deptIds"
          v-if="formData.dataScope === 2"
        >
          <el-tree-select
            v-model="formData.deptIds"
            :data="deptTreeData"
            multiple
            show-checkbox
            check-strictly
            :render-after-expand="false"
            :placeholder="t('systemMgmt.role.selectDeptPlaceholder')"
            style="width: 100%"
            clearable
            :teleported="false"
            :props="{ label: 'deptName', value: 'id', children: 'children' }"
          />
          <div class="dept-tips">
            <Icon name="Info" :size="16" />
            {{ t('systemMgmt.role.deptTip') }}
          </div>
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ t('systemMgmt.role.saveConfig') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { roleApi } from '@/api/system/role'
import { deptApi } from '@/api/system/dept'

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

const formRef = ref()
const submitLoading = ref(false)
const deptTreeData = ref([])

const formData = reactive({
  roleId: null,
  dataScope: 1,
  deptIds: []
})

const formRules = computed(() => ({
  dataScope: [
    { required: true, message: t('systemMgmt.role.dataScopeRange'), trigger: 'change' }
  ],
  deptIds: [
    {
      validator: (rule, value, callback) => {
        if (formData.dataScope === 2 && (!value || value.length === 0)) {
          callback(new Error(t('systemMgmt.role.customDeptRequired')))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}))

const fetchDeptTree = async () => {
  try {
    const response = await deptApi.getDeptTree()
    if (response.code === 200) {
      deptTreeData.value = response.data || []
    } else {
      ElMessage.error(response.message || t('systemMgmt.role.fetchDeptTreeFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch dept tree:', error)
    ElMessage.error(t('systemMgmt.role.fetchDeptTreeFailed'))
  }
}

const handleDataScopeChange = (value) => {
  if (value !== 2) {
    formData.deptIds = []
  }
}

const fetchRoleDataScope = async () => {
  if (!props.role?.id) return

  try {
    const response = await roleApi.getRoleDataScope(props.role.id)
    if (response.code === 200) {
      const data = response.data || {}
      formData.roleId = props.role.id
      formData.dataScope = data.dataScope || 1
      formData.deptIds = data.deptIds || []
    }
  } catch (error) {
    console.error('Failed to fetch role data scope:', error)
  }
}

watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.role) {
      await fetchDeptTree()
      await fetchRoleDataScope()
    }
  }
)

const handleClose = () => {
  emit('update:modelValue', false)
  resetForm()
}

const resetForm = () => {
  Object.assign(formData, {
    roleId: null,
    dataScope: 1,
    deptIds: []
  })
  formRef.value?.clearValidate()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitLoading.value = true

    const data = {
      roleId: props.role.id,
      dataScope: formData.dataScope,
      deptIds: formData.dataScope === 2 ? formData.deptIds : []
    }

    const response = await roleApi.assignRoleDataScope(data)
    if (response.code === 200) {
      ElMessage.success(t('systemMgmt.role.dataScopeSaveSuccess'))
      emit('success')
    } else {
      ElMessage.error(response.message || t('systemMgmt.role.dataScopeSaveFailed'))
    }
  } catch (error) {
    console.error('Failed to save role data scope:', error)
    ElMessage.error(t('systemMgmt.role.dataScopeSaveFailed'))
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.data-scope-content {
  .role-info {
    margin-bottom: 24px;
  }

  .data-scope-form {
    .el-form-item {
      margin-bottom: 24px;

      .el-radio-group {
        display: flex;
        flex-direction: column;
        gap: 12px;

        .el-radio {
          margin-right: 0;
          margin-left: 0 !important;

          &:first-child {
            margin-top: 0;
          }
        }
      }
    }

    .data-scope-tips {
      margin-top: 12px;
      padding: 12px;
      background-color: var(--bg-info-light);
      border: 1px solid #bfdbfe;
      border-radius: 6px;

      .tip-item {
        display: flex;
        align-items: flex-start;
        gap: 8px;
        font-size: 13px;
        color: #1e40af;
        line-height: 1.5;

        .el-icon {
          margin-top: 2px;
          flex-shrink: 0;
        }
      }
    }

    .dept-tips {
      display: flex;
      align-items: center;
      gap: 6px;
      margin-top: 8px;
      font-size: 13px;
      color: var(--text-secondary);
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

:deep(.el-radio) {
  margin-right: 0;
  padding: 8px 12px;
  border: 1px solid var(--border-base);
  border-radius: 6px;
  transition: all 0.3s;

  &:hover {
    border-color: #3b82f6;
    background-color: var(--bg-info-light);
  }

  &.is-checked {
    border-color: #3b82f6;
    background-color: #dbeafe;
  }
}

:deep(.el-tree-select) {
  width: 100%;
}
</style>
