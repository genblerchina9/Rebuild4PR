<template>
  <el-dialog
    :title="mode === 'add' ? t('systemMgmt.dept.addDept') : t('systemMgmt.dept.editDept')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="720px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    class="dept-form-dialog"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      class="dept-form"
    >
      <el-row :gutter="20">
        <el-col :span="24">
          <el-form-item :label="t('systemMgmt.dept.parentDept')" prop="parentId">
            <el-tree-select
              v-model="formData.parentId"
              :data="deptTree"
              :render-after-expand="false"
              :props="{
                label: 'deptName',
                children: 'children',
                value: 'id'
              }"
              :placeholder="t('systemMgmt.dept.parentDeptPlaceholder')"
              check-strictly
              filterable
              clearable
              :teleported="false"
              default-expand-all
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="24">
          <el-form-item :label="t('systemMgmt.dept.belongOrg')">
            <el-input
              :model-value="currentOrgName"
              disabled
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.dept.deptName')" prop="deptName">
            <el-input
              v-model="formData.deptName"
              :placeholder="t('systemMgmt.dept.deptNamePlaceholder')"
              maxlength="50"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item :label="t('systemMgmt.dept.deptCode')" prop="deptCode">
            <div class="dept-code-input">
              <el-input
                v-if="parentCodePrefix"
                :model-value="parentCodePrefix"
                disabled
                class="code-prefix-input"
                style="width: auto"
              />
              <el-input
                v-model="deptCodeSegment"
                :placeholder="segmentPlaceholder"
                :maxlength="segmentMaxLength"
                class="code-segment-input"
              />
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="18">
          <el-form-item :label="t('systemMgmt.dept.deptCategory')" prop="deptCategory">
            <el-select
              v-model="formData.deptCategory"
              :placeholder="t('systemMgmt.dept.deptCategoryPlaceholder')"
              clearable
              :teleported="false"
              style="width: 100%"
            >
              <el-option
                v-for="item in filteredDeptCategoryOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
                :disabled="item.disabled"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item :label="t('systemMgmt.dept.isLeaf')">
            <el-switch
              v-model="formData.isLeaf"
              :active-value="1"
              :inactive-value="0"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.dept.sortOrder')" prop="sortOrder">
            <el-input-number
              v-model="formData.sortOrder"
              :min="0"
              :max="999"
              controls-position="right"
              :placeholder="t('systemMgmt.dept.sortPlaceholder')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio :value="1">{{ t('systemMgmt.common.statusNormal') }}</el-radio>
              <el-radio :value="0">{{ t('systemMgmt.common.statusStopped') }}</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('systemMgmt.dept.leader')" prop="leader">
        <el-input
          v-model="formData.leader"
          :placeholder="t('systemMgmt.dept.leaderPlaceholder')"
          maxlength="50"
          show-word-limit
        />
      </el-form-item>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.dept.leaderPhone')" prop="phone">
            <el-input
              v-model="formData.phone"
              :placeholder="t('systemMgmt.dept.phonePlaceholder')"
              maxlength="20"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.email')" prop="email">
            <el-input
              v-model="formData.email"
              :placeholder="t('systemMgmt.dept.emailPlaceholder')"
              maxlength="100"
              show-word-limit
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('common.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('systemMgmt.dept.remarkPlaceholder')"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ mode === 'add' ? t('systemMgmt.common.create') : t('systemMgmt.common.update') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, nextTick, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getDeptTree, createDept, updateDept, getDeptCodeConfig } from '@/api/dept'
import { getOrgsForSelect } from '@/api/organization'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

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
    default: 'add'
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const submitLoading = ref(false)
const deptTree = ref([])
const orgList = ref([])

// 编码级次配置
const levelLengths = ref([2, 2, 2, 2, 2, 3])
const maxLevel = ref(6)
const deptCodeSegment = ref('')

// ---- 表单数据（必须在 computed/watch 之前声明） ----
const formData = reactive({
  id: null,
  parentId: null,
  orgId: null,
  deptName: '',
  deptCode: '',
  deptCategory: null,
  isLeaf: 0,
  sortOrder: 1,
  leader: '',
  phone: '',
  email: '',
  status: 1,
  remark: ''
})

// ---- 编码级次辅助 ----
const findDeptInTree = (tree, id) => {
  if (!id || !tree?.length) return null
  for (const node of tree) {
    if (String(node.id) === String(id)) return node
    if (node.children) {
      const found = findDeptInTree(node.children, id)
      if (found) return found
    }
  }
  return null
}

const currentLevel = computed(() => {
  if (!formData.parentId) return 1
  // 优先通过父部门编码长度推算层级，不依赖树遍历（避免树未加载导致层级错误）
  const prefix = parentCodePrefix.value
  if (prefix) {
    let pos = 0
    for (let i = 0; i < levelLengths.value.length && pos < prefix.length; i++) {
      pos += levelLengths.value[i]
      if (pos === prefix.length) return i + 2 // 父级是第(i+1)级，当前是第(i+2)级
    }
  }
  // 回退：通过树遍历
  let level = 1
  let currentId = formData.parentId
  const visited = new Set()
  while (currentId && !visited.has(String(currentId))) {
    level++
    visited.add(String(currentId))
    const dept = findDeptInTree(deptTree.value, currentId)
    if (!dept) break
    currentId = dept.parentId
  }
  return level
})

const parentCodePrefix = computed(() => {
  if (!formData.parentId) return ''
  const parent = findDeptInTree(deptTree.value, formData.parentId)
  return parent?.deptCode || ''
})

const currentSegmentLength = computed(() => {
  const idx = currentLevel.value - 1
  return levelLengths.value[idx] || 2
})

const segmentMaxLength = computed(() => {
  // 编辑模式下的旧版非数字编码不做长度限制
  if (props.mode === 'edit' && formData.deptCode && !isNumericCode(formData.deptCode)) {
    return undefined
  }
  const max = currentSegmentLength.value
  // 当前值已超过预期位数（树未加载导致未拆分等情况），放开限制避免输入框"卡死"
  if (deptCodeSegment.value.length > max) {
    return undefined
  }
  return max
})

const segmentPlaceholder = computed(() => {
  const len = currentSegmentLength.value
  const level = currentLevel.value
  return t('systemMgmt.dept.segmentPlaceholder', { level, length: len })
})

const assembleDeptCode = () => {
  const prefix = parentCodePrefix.value || ''
  const segment = deptCodeSegment.value || ''
  formData.deptCode = prefix + segment
}

// 级次编码段变化 → 组装完整编码
watch(deptCodeSegment, () => {
  assembleDeptCode()
})

// 父部门变更 → 重置本级段 + 重新自动填充组织
watch(() => formData.parentId, () => {
  deptCodeSegment.value = ''
  assembleDeptCode()
  autoFillOrgId()
})

// 判断编码是否为数字格式（兼容旧版字母编码）
const isNumericCode = (code) => /^\d+$/.test(code || '')

// 编辑模式：从完整编码中提取本级段
const extractSegmentFromFullCode = () => {
  const code = formData.deptCode
  if (!code) {
    deptCodeSegment.value = ''
    return
  }
  // 旧格式编码（含字母等）不做拆分，整段显示
  if (!isNumericCode(code)) {
    deptCodeSegment.value = code
    return
  }
  if (parentCodePrefix.value) {
    deptCodeSegment.value = code.slice(parentCodePrefix.value.length)
  } else {
    deptCodeSegment.value = code
  }
}

// 自动填充组织：从父部门继承，否则用当前登录组织
const autoFillOrgId = () => {
  if (props.mode !== 'add') return
  if (formData.parentId) {
    const parent = findDeptInTree(deptTree.value, formData.parentId)
    if (parent && parent.orgId) {
      formData.orgId = parent.orgId
      return
    }
  }
  // 根部门 → 用登录用户的组织
  const loginOrgId = userStore.orgId
  if (loginOrgId) {
    formData.orgId = Number(loginOrgId)
  }
}

const deptCategoryOptions = [
  { value: 'HEADQUARTERS', label: t('systemMgmt.dept.categoryHeadquarters') },
  { value: 'PROJECT',      label: t('systemMgmt.dept.categoryProject') },
  { value: 'STORE',        label: t('systemMgmt.dept.categoryStore') },
  { value: 'NORMAL',       label: t('systemMgmt.dept.categoryNormal') },
  { value: 'SALES',        label: t('systemMgmt.dept.categorySales') },
  { value: 'PURCHASE',     label: t('systemMgmt.dept.categoryPurchase') },
  { value: 'WAREHOUSE',    label: t('systemMgmt.dept.categoryWarehouse') },
  { value: 'FINANCE',      label: t('systemMgmt.dept.categoryFinance') },
  { value: 'OPERATION',    label: t('systemMgmt.dept.categoryOperation') },
  { value: 'INVESTMENT',   label: t('systemMgmt.dept.categoryInvestment') }
]

// 允许的子部门类型映射（按父部门类型）
// 层级结构：总部 → 项目/门店 → 基层组织
const allowedChildCategories = {
  HEADQUARTERS: ['PROJECT', 'STORE'],
  PROJECT:      ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  STORE:        ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  // 基层组织类型不能有总部/项目/门店类型的子部门，只能继续创建同级基层组织
  NORMAL:       ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  SALES:        ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  PURCHASE:     ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  WAREHOUSE:    ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  FINANCE:      ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  OPERATION:   ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT'],
  INVESTMENT:   ['NORMAL', 'SALES', 'PURCHASE', 'WAREHOUSE', 'FINANCE', 'OPERATION', 'INVESTMENT']
}

// 按父部门类型过滤后的选项
const filteredDeptCategoryOptions = computed(() => {
  // 根部门（无父部门）可选择所有类型
  if (!formData.parentId || formData.parentId === 0) {
    return deptCategoryOptions
  }
  const parentDept = findDeptInTree(deptTree.value, formData.parentId)
  if (!parentDept) {
    return deptCategoryOptions
  }
  const parentCategory = parentDept.deptCategory
  const allowed = allowedChildCategories[parentCategory]
  if (!allowed) {
    return deptCategoryOptions
  }
  // 编辑时保留当前已选的值（即使不符合层级规则）
  const currentValue = formData.deptCategory
  return deptCategoryOptions.map(opt => ({
    ...opt,
    disabled: !allowed.includes(opt.value) && opt.value !== currentValue
  }))
})

const formRules = computed(() => ({
  parentId: [
    { required: true, message: t('systemMgmt.dept.parentDeptRequired'), trigger: 'change' }
  ],
  orgId: [
    { required: true, message: t('systemMgmt.dept.orgRequired'), trigger: 'change' }
  ],
  deptName: [
    { required: true, message: t('systemMgmt.dept.deptNameRequired'), trigger: 'blur' },
    { min: 2, max: 50, message: t('systemMgmt.dept.deptNameLength'), trigger: 'blur' }
  ],
  deptCode: [
    { required: true, message: t('systemMgmt.dept.deptCodeRequired'), trigger: 'blur' }
  ],
  sortOrder: [
    { required: true, message: t('systemMgmt.dept.sortOrderRequired'), trigger: 'blur' },
    { type: 'number', min: 0, max: 999, message: t('systemMgmt.dept.sortOrderRange'), trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: t('systemMgmt.dept.phonePattern'), trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: t('systemMgmt.dept.emailPattern'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('systemMgmt.dept.statusRequired'), trigger: 'change' }
  ]
}))

const resetForm = () => {
  Object.assign(formData, {
    id: null,
    parentId: null,
    orgId: null,
    deptName: '',
    deptCode: '',
    deptCategory: null,
    isLeaf: 0,
    sortOrder: 1,
    leader: '',
    phone: '',
    email: '',
    status: 1,
    remark: ''
  })
  deptCodeSegment.value = ''
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

const loadDeptTree = async () => {
  try {
    const response = await getDeptTree()
    if (response.code === 200) {
      deptTree.value = response.data || []
      // 编辑模式下提取编码段
      if (props.mode === 'edit' && formData.deptCode) {
        extractSegmentFromFullCode()
      }
    }
  } catch (error) {
    console.error('Failed to load dept tree:', error)
  }
}

const loadCodeConfig = async () => {
  try {
    const response = await getDeptCodeConfig()
    if (response.code === 200 && response.data) {
      levelLengths.value = response.data.levelLengths || [2, 2, 2, 2, 2, 3]
      maxLevel.value = response.data.maxLevel || 6
    }
  } catch (e) {
    console.error('Failed to load dept code config:', e)
  }
}

// 当前组织名称（用于只读显示）
const currentOrgName = computed(() => {
  const org = orgList.value.find(o => String(o.id) === String(formData.orgId))
  return org ? org.orgName : ''
})

const loadOrgs = async () => {
  try {
    const response = await getOrgsForSelect()
    if (response.code === 200) {
      orgList.value = response.data || []
    } else {
      ElMessage.warning(t('systemMgmt.dept.orgLoadFailed'))
    }
  } catch (error) {
    console.error('Failed to load org list:', error)
    ElMessage.error(t('systemMgmt.dept.orgLoadError'))
  }
}

onMounted(() => {
  loadDeptTree()
  loadOrgs()
  loadCodeConfig()
  nextTick(() => autoFillOrgId())
})

watch(
  () => props.dept,
  (dept) => {
    if (dept) {
      // 新增模式：先重置表单清除残留数据，再只赋值预填字段
      if (props.mode === 'add') {
        resetForm()
        formData.parentId = dept.parentId || null
        if (dept.orgId) formData.orgId = dept.orgId
      } else {
        Object.assign(formData, dept)
      }
      nextTick(() => {
        if (props.mode === 'edit') extractSegmentFromFullCode()
        autoFillOrgId()
      })
    } else {
      resetForm()
      nextTick(() => autoFillOrgId())
    }
  },
  { immediate: true, deep: true }
)

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      loadDeptTree()
      loadOrgs()
      loadCodeConfig()
      // 仅在「新增根部门」（无预设数据）时重置表单
      // 「新增子部门」由 dept watch 处理（带 parentId 预填）
      if (props.mode === 'add' && !props.dept) {
        resetForm()
        nextTick(() => autoFillOrgId())
      }
    }
  }
)

const handleClose = () => {
  emit('update:modelValue', false)
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitLoading.value = true

    const submitData = {
      ...formData,
      orgId: formData.orgId ? Number(formData.orgId) : null,
      phone: formData.phone || null,
      email: formData.email || null,
      leader: formData.leader || null,
      remark: formData.remark || null
    }

    const response = props.mode === 'add'
      ? await createDept(submitData)
      : await updateDept(submitData)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? t('systemMgmt.dept.createSuccess') : t('systemMgmt.dept.updateSuccess'))
      emit('success')
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Failed to submit dept form:', error)
    if (error !== false) {
      ElMessage.error(t('common.operationFailed'))
    }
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
    color: var(--text-secondary);
    margin-top: 4px;
    line-height: 1.4;
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.dept-code-input {
  display: flex;
  gap: 0;
  max-width: 360px;

  .code-prefix-input {
    :deep(.el-input__wrapper) {
      border-top-right-radius: 0;
      border-bottom-right-radius: 0;
      background: var(--el-fill-color-light);
    }
    width: auto;
    flex-shrink: 0;
  }

  .code-segment-input {
    flex: 1;
    min-width: 100px;

    :deep(.el-input__wrapper) {
      border-top-left-radius: 0;
      border-bottom-left-radius: 0;
    }
  }
}
</style>

<style lang="scss">
.dept-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>

<style lang="scss">
.payinstrument-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
