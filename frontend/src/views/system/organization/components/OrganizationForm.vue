<template>
  <el-dialog
    :title="mode === 'add' ? '新增组织' : '编辑组织'"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="700px"
    :close-on-click-modal="false"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="110px"
      class="org-form"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="上级组织" prop="parentId">
            <el-tree-select
              v-model="formData.parentId"
              :data="orgTree"
              :render-after-expand="false"
              :props="{
                label: 'orgName',
                children: 'children',
                value: 'id'
              }"
              placeholder="选择上级组织（不选则为根组织）"
              check-strictly
              filterable
              clearable
              :teleported="false"
              default-expand-all
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="组织层级" prop="orgLevel">
            <el-select
              v-model="formData.orgLevel"
              placeholder="选择组织层级"
              style="width: 100%"
            >
              <el-option :value="1" label="总部" />
              <el-option :value="2" label="门店/项目" />
            </el-select>
            <div class="form-tip">仅支持总部和门店/项目两个层级</div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="组织名称" prop="orgName">
            <el-input
              v-model="formData.orgName"
              placeholder="请输入组织名称"
              maxlength="100"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="组织编码" prop="orgCode">
            <el-input
              v-model="formData.orgCode"
              placeholder="请输入组织编码"
              maxlength="50"
              show-word-limit
            />
            <div class="form-tip">组织编码用于系统内部标识</div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="负责人" prop="leader">
            <el-input
              v-model="formData.leader"
              placeholder="请输入负责人姓名"
              maxlength="50"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="负责人电话" prop="leaderPhone">
            <el-input
              v-model="formData.leaderPhone"
              placeholder="请输入负责人电话"
              maxlength="20"
              show-word-limit
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input
              v-model="formData.contactPhone"
              placeholder="请输入联系电话"
              maxlength="20"
              show-word-limit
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

      <el-form-item label="地址" prop="address">
        <el-input
          v-model="formData.address"
          placeholder="请输入地址"
          maxlength="200"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="业务范围" prop="businessScope">
        <el-input
          v-model="formData.businessScope"
          type="textarea"
          :rows="2"
          placeholder="请输入业务范围"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>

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
          placeholder="请输入备注信息"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ mode === 'add' ? '创建' : '更新' }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, nextTick, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getOrganizationTree,
  createOrganization,
  updateOrganization
} from '@/api/organization'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  organization: {
    type: Object,
    default: null
  },
  mode: {
    type: String,
    default: 'add'
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const submitLoading = ref(false)
const orgTree = ref([])

// 表单数据
const formData = reactive({
  id: null,
  parentId: null,
  orgName: '',
  orgCode: '',
  orgLevel: 2,
  leader: '',
  leaderPhone: '',
  contactPhone: '',
  address: '',
  businessScope: '',
  sortOrder: 0,
  status: 1,
  remark: ''
})

// 表单验证规则
const formRules = {
  orgName: [
    { required: true, message: '请输入组织名称', trigger: 'blur' },
    { min: 2, max: 100, message: '组织名称长度在 2 到 100 个字符', trigger: 'blur' }
  ],
  orgCode: [
    { required: true, message: '请输入组织编码', trigger: 'blur' },
    { min: 2, max: 50, message: '组织编码长度在 2 到 50 个字符', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_-]+$/, message: '组织编码只能包含字母、数字、下划线和横线', trigger: 'blur' }
  ],
  orgLevel: [
    { required: true, message: '请选择组织层级', trigger: 'change' }
  ],
  sortOrder: [
    { type: 'number', min: 0, max: 999, message: '排序必须在 0 到 999 之间', trigger: 'blur' }
  ],
  leaderPhone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号码', trigger: 'blur' }
  ],
  contactPhone: [
    { pattern: /^[\d-]+$/, message: '联系电话格式不正确', trigger: 'blur' }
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
    orgName: '',
    orgCode: '',
    orgLevel: 2,
    leader: '',
    leaderPhone: '',
    contactPhone: '',
    address: '',
    businessScope: '',
    sortOrder: 0,
    status: 1,
    remark: ''
  })
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

// 加载组织树 - 只加载 org_level <= 2 的数据
const loadOrgTree = async () => {
  try {
    const response = await getOrganizationTree()
    if (response.code === 200) {
      // 过滤掉 orgLevel > 2 的数据（部门和团队）
      orgTree.value = filterOrgsByLevel(response.data || [], 2)
    }
  } catch (error) {
    console.error('加载组织树失败:', error)
  }
}

// 递归过滤组织树，只保留指定层级及以下
const filterOrgsByLevel = (orgs, maxLevel) => {
  return orgs
    .filter(org => org.orgLevel <= maxLevel)
    .map(org => ({
      ...org,
      children: org.children ? filterOrgsByLevel(org.children, maxLevel) : []
    }))
}

// 组件挂载时立即加载
onMounted(() => {
  loadOrgTree()
})

// 监听组织数据变化（编辑模式填充表单）
watch(
  () => props.organization,
  (org) => {
    if (org) {
      Object.assign(formData, {
        id: org.id,
        parentId: org.parentId,
        orgName: org.orgName,
        orgCode: org.orgCode,
        orgLevel: org.orgLevel,
        leader: org.leader || '',
        leaderPhone: org.leaderPhone || '',
        contactPhone: org.contactPhone || '',
        address: org.address || '',
        businessScope: org.businessScope || '',
        sortOrder: org.sortOrder || 0,
        status: org.status,
        remark: org.remark || ''
      })
    } else {
      resetForm()
    }
  },
  { immediate: true, deep: true }
)

// 监听对话框打开，刷新组织树
watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      loadOrgTree()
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

    const submitData = {
      ...formData,
      parentId: formData.parentId ? Number(formData.parentId) : null,
      leader: formData.leader || null,
      leaderPhone: formData.leaderPhone || null,
      contactPhone: formData.contactPhone || null,
      address: formData.address || null,
      businessScope: formData.businessScope || null,
      remark: formData.remark || null
    }

    const response = props.mode === 'add'
      ? await createOrganization(submitData)
      : await updateOrganization(submitData)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? '新增成功' : '更新成功')
      emit('success')
    } else {
      ElMessage.error(response.message || '操作失败')
    }
  } catch (error) {
    console.error('提交组织表单失败:', error)
    if (error !== false) { // 不是验证失败
      ElMessage.error('操作失败')
    }
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.org-form {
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
