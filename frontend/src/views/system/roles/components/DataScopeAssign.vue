<template>
  <el-dialog
    :title="`配置数据权限 - ${role?.roleName}`"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="data-scope-content">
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

      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        class="data-scope-form"
      >
        <el-form-item label="数据权限" prop="dataScope">
          <el-radio-group v-model="formData.dataScope" @change="handleDataScopeChange">
            <el-radio :label="1">全部数据权限</el-radio>
            <el-radio :label="2">自定义数据权限</el-radio>
            <el-radio :label="3">本部门数据权限</el-radio>
            <el-radio :label="4">本部门及以下数据权限</el-radio>
            <el-radio :label="5">仅本人数据权限</el-radio>
          </el-radio-group>
          <div class="data-scope-tips">
            <div v-if="formData.dataScope === 1" class="tip-item">
              <el-icon><InfoFilled /></el-icon>
              全部数据权限：可以查看和操作所有数据
            </div>
            <div v-if="formData.dataScope === 2" class="tip-item">
              <el-icon><InfoFilled /></el-icon>
              自定义数据权限：只能查看和操作指定部门的数据
            </div>
            <div v-if="formData.dataScope === 3" class="tip-item">
              <el-icon><InfoFilled /></el-icon>
              本部门数据权限：只能查看和操作本部门的数据
            </div>
            <div v-if="formData.dataScope === 4" class="tip-item">
              <el-icon><InfoFilled /></el-icon>
              本部门及以下数据权限：可以查看和操作本部门及子部门的数据
            </div>
            <div v-if="formData.dataScope === 5" class="tip-item">
              <el-icon><InfoFilled /></el-icon>
              仅本人数据权限：只能查看和操作自己的数据
            </div>
          </div>
        </el-form-item>

        <el-form-item
          label="权限部门"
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
            placeholder="请选择部门"
            style="width: 100%"
            clearable
            :props="{ label: 'deptName', value: 'id', children: 'children' }"
          />
          <div class="dept-tips">
            <el-icon><InfoFilled /></el-icon>
            选择该角色可以访问数据的部门范围
          </div>
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          保存配置
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import { roleApi } from '@/api/system/role'
import { deptApi } from '@/api/system/dept'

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

// 表单数据
const formData = reactive({
  roleId: null,
  dataScope: 1,
  deptIds: []
})

// 表单验证规则
const formRules = {
  dataScope: [
    { required: true, message: '请选择数据权限', trigger: 'change' }
  ],
  deptIds: [
    {
      validator: (rule, value, callback) => {
        if (formData.dataScope === 2 && (!value || value.length === 0)) {
          callback(new Error('自定义数据权限必须选择部门'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

// 获取部门树
const fetchDeptTree = async () => {
  try {
    const response = await deptApi.getDeptTree()
    if (response.code === 200) {
      deptTreeData.value = response.data || []
    } else {
      ElMessage.error(response.message || '获取部门树失败')
    }
  } catch (error) {
    console.error('获取部门树失败:', error)
    ElMessage.error('获取部门树失败')
  }
}

// 数据权限变化处理
const handleDataScopeChange = (value) => {
  if (value !== 2) {
    formData.deptIds = []
  }
}

// 获取角色数据权限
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
    console.error('获取角色数据权限失败:', error)
  }
}

// 监听对话框显示状态
watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.role) {
      await fetchDeptTree()
      await fetchRoleDataScope()
    }
  }
)

// 关闭对话框
const handleClose = () => {
  emit('update:modelValue', false)
  resetForm()
}

// 重置表单
const resetForm = () => {
  Object.assign(formData, {
    roleId: null,
    dataScope: 1,
    deptIds: []
  })
  formRef.value?.clearValidate()
}

// 提交表单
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
      ElMessage.success('数据权限配置保存成功')
      emit('success')
    } else {
      ElMessage.error(response.message || '数据权限配置保存失败')
    }
  } catch (error) {
    console.error('保存角色数据权限失败:', error)
    ElMessage.error('数据权限配置保存失败')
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
      background-color: #f0f9ff;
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
      color: #6b7280;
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
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  transition: all 0.3s;

  &:hover {
    border-color: #3b82f6;
    background-color: #f0f9ff;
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