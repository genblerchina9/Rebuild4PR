<template>
  <el-dialog
    :title="mode === 'add' ? t('systemMgmt.dept.addDept') : t('systemMgmt.dept.editDept')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="720px"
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
          <el-form-item :label="t('systemMgmt.dept.belongOrg')" prop="orgId">
            <el-select
              v-model="formData.orgId"
              :placeholder="t('systemMgmt.dept.orgPlaceholder')"
              filterable
              :teleported="false"
              style="width: 100%"
            >
              <el-option
                v-for="org in orgList"
                :key="org.id"
                :label="org.orgName"
                :value="org.id"
              >
                <span>{{ org.orgName }}</span>
                <el-tag size="small" :type="org.orgLevel === 1 ? 'warning' : 'success'" style="margin-left: 8px;">
                  {{ org.orgLevel === 1 ? t('systemMgmt.dept.headquarters') : t('systemMgmt.dept.store') }}
                </el-tag>
              </el-option>
            </el-select>
            <div class="form-tip">{{ t('systemMgmt.dept.orgTip') }}</div>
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
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.dept.deptCode')" prop="deptCode">
            <el-input
              v-model="formData.deptCode"
              :placeholder="t('systemMgmt.dept.deptCodePlaceholder')"
              maxlength="100"
              show-word-limit
            />
            <div class="form-tip">{{ t('systemMgmt.dept.codeTip') }}</div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="24">
          <el-form-item :label="t('systemMgmt.dept.deptCategory')" prop="deptCategory">
            <el-select
              v-model="formData.deptCategory"
              :placeholder="t('systemMgmt.dept.deptCategoryPlaceholder')"
              clearable
              :teleported="false"
              style="width: 100%"
            >
              <el-option
                v-for="item in deptCategoryOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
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
import { getDeptTree, createDept, updateDept } from '@/api/dept'
import { getOrgsForSelect } from '@/api/organization'

const { t } = useI18n()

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

const deptCategoryOptions = [
  { value: 'HEADQUARTERS', label: t('systemMgmt.dept.categoryHeadquarters') },
  { value: 'PROJECT',      label: t('systemMgmt.dept.categoryProject') },
  { value: 'STORE',        label: t('systemMgmt.dept.categoryStore') },
  { value: 'NORMAL',       label: t('systemMgmt.dept.categoryNormal') },
  { value: 'SALES',        label: t('systemMgmt.dept.categorySales') },
  { value: 'PURCHASE',     label: t('systemMgmt.dept.categoryPurchase') },
  { value: 'WAREHOUSE',    label: t('systemMgmt.dept.categoryWarehouse') },
  { value: 'FINANCE',      label: t('systemMgmt.dept.categoryFinance') },
  { value: 'OPERATION',    label: t('systemMgmt.dept.categoryOperation') }
]

const formData = reactive({
  id: null,
  parentId: null,
  orgId: null,
  deptName: '',
  deptCode: '',
  deptCategory: null,
  sortOrder: 1,
  leader: '',
  phone: '',
  email: '',
  status: 1,
  remark: ''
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

const loadDeptTree = async () => {
  try {
    const response = await getDeptTree()
    if (response.code === 200) {
      deptTree.value = response.data || []
    }
  } catch (error) {
    console.error('Failed to load dept tree:', error)
  }
}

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
})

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

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      loadDeptTree()
      loadOrgs()
      if (props.mode === 'add') {
        resetForm()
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
</style>
