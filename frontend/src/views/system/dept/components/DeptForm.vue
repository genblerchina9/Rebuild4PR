<template>
  <el-dialog
    :title="formMode === 'add' ? '新增部门' : '编辑部门'"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
      class="dept-form"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="上级部门" prop="parentId">
            <el-tree-select
              v-model="formData.parentId"
              :data="deptTreeOptions"
              placeholder="选择上级部门（不选则为根部门）"
              clearable
              check-strictly
              :render-after-expand="false"
              :props="{ value: 'id', label: 'deptName', children: 'children' }"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="显示排序" prop="sortOrder">
            <el-input-number
              v-model="formData.sortOrder"
              :min="0"
              :max="999"
              controls-position="right"
              placeholder="排序号"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="部门名称" prop="deptName">
            <el-input
              v-model="formData.deptName"
              placeholder="请输入部门名称"
              maxlength="50"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="部门编码" prop="deptCode">
            <el-input
              v-model="formData.deptCode"
              placeholder="请输入部门编码"
              maxlength="100"
              show-word-limit
            />
            <div class="form-tip">部门编码用于系统内部标识</div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="负责人" prop="leader">
        <el-input
          v-model="formData.leader"
          placeholder="请输入负责人姓名"
          maxlength="50"
          show-word-limit
        />
      </el-form-item>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="联系电话" prop="phone">
            <el-input
              v-model="formData.phone"
              placeholder="请输入联系电话"
              maxlength="20"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="邮箱" prop="email">
            <el-input
              v-model="formData.email"
              placeholder="请输入邮箱地址"
              maxlength="100"
              show-word-limit
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio :label="1">正常</el-radio>
              <el-radio :label="0">停用</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          placeholder="请输入部门备注信息"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ formMode === 'add' ? '创建' : '更新' }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { deptApi } from '@/api/system/dept'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  dept: {
    type: Object,
    default: null
  },
  mode: {
    type: String,
    default: 'add' // 'add' | 'edit'
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const submitLoading = ref(false)
const deptTreeOptions = ref([])

// 表单数据
const formData = reactive({
  id: null,
  parentId: null,
  deptName: '',
  deptCode: '',
  sortOrder: 1,
  leader: '',
  phone: '',
  email: '',
  status: 1,
  remark: ''
})

// 表单验证规则
const formRules = {
  deptName: [
    { required: true, message: '请输入部门名称', trigger: 'blur' },
    { min: 2, max: 50, message: '部门名称长度在 2 到 50 个字符', trigger: 'blur' }
  ],
  sortOrder: [
    { required: true, message: '请输入显示排序', trigger: 'blur' },
    { type: 'number', min: 0, max: 999, message: '排序必须在 0 到 999 之间', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号码', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ]
}

// 重置表单
const resetForm = () => {
  Object.assign(formData, {
    id: null,
    parentId: null,
    deptName: '',
    deptCode: '',
    sortOrder: 1,
    leader: '',
    phone: '',
    email: '',
    status: 1,
    remark: ''
  })
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

// 获取部门树
const fetchDeptTree = async () => {
  try {
    const response = await deptApi.getDeptTree()
    if (response.code === 200) {
      deptTreeOptions.value = response.data || []
    } else {
      ElMessage.error(response.message || '获取部门树失败')
    }
  } catch (error) {
    console.error('获取部门树失败:', error)
    ElMessage.error('获取部门树失败')
  }
}

// 监听部门数据变化
watch(
  () => props.dept,
  (dept) => {
    if (dept) {
      Object.assign(formData, dept)
    } else {
      resetForm()
    }
  },
  { immediate: true, deep: true }
)

// 监听对话框显示状态
watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      fetchDeptTree()
      if (props.mode === 'add') {
        resetForm()
      }
    }
  }
)

// 关闭对话框
const handleClose = () => {
  emit('update:modelValue', false)
}

// 提交表单
const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitLoading.value = true

    const response = props.mode === 'add'
      ? await deptApi.createDept(formData)
      : await deptApi.updateDept(formData)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? '新增成功' : '更新成功')
      emit('success')
    } else {
      ElMessage.error(response.message || '操作失败')
    }
  } catch (error) {
    console.error('提交部门表单失败:', error)
    ElMessage.error('操作失败')
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.dept-form {
  .el-form-item {
    margin-bottom: 22px;
  }

  .form-tip {
    font-size: 12px;
    color: #909399;
    margin-top: 4px;
    line-height: 1.4;
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>