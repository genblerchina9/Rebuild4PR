<template>
  <el-dialog
    :title="mode === 'add' ? t('systemMgmt.org.addOrg') : t('systemMgmt.org.editOrg')"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="700px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    class="org-form-dialog"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      class="org-form"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.parentOrg')" prop="parentId">
            <el-tree-select
              v-model="formData.parentId"
              :data="orgTree"
              :render-after-expand="false"
              :props="{
                label: 'orgName',
                children: 'children',
                value: 'id'
              }"
              :placeholder="t('systemMgmt.org.parentOrgPlaceholder')"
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
          <el-form-item :label="t('systemMgmt.org.orgLevel')" prop="orgLevel">
            <el-select
              v-model="formData.orgLevel"
              :placeholder="t('systemMgmt.org.orgLevelPlaceholder')"
              style="width: 100%"
            >
              <el-option :value="1" :label="t('systemMgmt.org.headquarters')" />
              <el-option :value="2" :label="t('systemMgmt.org.storeProject')" />
            </el-select>
            <div class="form-tip">{{ t('systemMgmt.org.levelTip') }}</div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.orgName')" prop="orgName">
            <el-input
              v-model="formData.orgName"
              :placeholder="t('systemMgmt.org.orgNamePlaceholder')"
              maxlength="100"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.orgCode')" prop="orgCode">
            <el-input
              v-model="formData.orgCode"
              :placeholder="t('systemMgmt.org.orgCodePlaceholder')"
              maxlength="50"
              show-word-limit
            />
            <div class="form-tip">{{ t('systemMgmt.org.codeTip') }}</div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.leader')" prop="leader">
            <el-input
              v-model="formData.leader"
              :placeholder="t('systemMgmt.org.leaderPlaceholder')"
              maxlength="50"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.leaderPhone')" prop="leaderPhone">
            <el-input
              v-model="formData.leaderPhone"
              :placeholder="t('systemMgmt.org.leaderPhonePlaceholder')"
              maxlength="20"
              show-word-limit
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.contactPhone')" prop="contactPhone">
            <el-input
              v-model="formData.contactPhone"
              :placeholder="t('systemMgmt.org.contactPhonePlaceholder')"
              maxlength="20"
              show-word-limit
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.displayOrder')" prop="sortOrder">
            <el-input-number
              v-model="formData.sortOrder"
              :min="0"
              :max="999"
              controls-position="right"
              :placeholder="t('systemMgmt.org.sortPlaceholder')"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20" v-if="formData.orgLevel === 2">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.totalArea')" prop="totalArea">
            <el-input-number
              v-model="formData.totalArea"
              :min="0"
              :max="9999999999"
              :precision="2"
              :controls="false"
              :placeholder="t('systemMgmt.org.totalAreaPlaceholder')"
              style="width: 100%"
            />
            <div class="form-tip">{{ t('systemMgmt.org.areaTip') }}</div>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.org.rentableArea')" prop="rentableArea">
            <el-input-number
              v-model="formData.rentableArea"
              :min="0"
              :max="9999999999"
              :precision="2"
              :controls="false"
              :placeholder="t('systemMgmt.org.rentableAreaPlaceholder')"
              style="width: 100%"
            />
            <div class="form-tip">{{ t('systemMgmt.org.rentableAreaTip') }}</div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('systemMgmt.org.address')" prop="address">
        <el-input
          v-model="formData.address"
          :placeholder="t('systemMgmt.org.addressPlaceholder')"
          maxlength="200"
          show-word-limit
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.org.businessScope')" prop="businessScope">
        <el-input
          v-model="formData.businessScope"
          type="textarea"
          :rows="2"
          :placeholder="t('systemMgmt.org.businessScopePlaceholder')"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio :value="1">{{ t('systemMgmt.common.statusNormal') }}</el-radio>
              <el-radio :value="0">{{ t('systemMgmt.common.statusStopped') }}</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('common.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('systemMgmt.org.remarkPlaceholder')"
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
import { ref, reactive, computed, watch, nextTick, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import {
  getOrganizationTree,
  createOrganization,
  updateOrganization
} from '@/api/organization'

const { t } = useI18n()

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
  totalArea: null,
  rentableArea: null,
  address: '',
  businessScope: '',
  sortOrder: 0,
  status: 1,
  remark: ''
})

// 表单验证规则
const formRules = computed(() => ({
  orgName: [
    { required: true, message: t('systemMgmt.org.orgNameRequired'), trigger: 'blur' },
    { min: 2, max: 100, message: t('systemMgmt.org.orgNameLength'), trigger: 'blur' }
  ],
  orgCode: [
    { required: true, message: t('systemMgmt.org.orgCodeRequired'), trigger: 'blur' },
    { min: 2, max: 50, message: t('systemMgmt.org.orgCodeLength'), trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_-]+$/, message: t('systemMgmt.org.orgCodePattern'), trigger: 'blur' }
  ],
  orgLevel: [
    { required: true, message: t('systemMgmt.org.orgLevelRequired'), trigger: 'change' }
  ],
  sortOrder: [
    { type: 'number', min: 0, max: 999, message: t('systemMgmt.org.sortOrderRange'), trigger: 'blur' }
  ],
  leaderPhone: [
    { pattern: /^1[3-9]\d{9}$/, message: t('systemMgmt.org.leaderPhonePattern'), trigger: 'blur' }
  ],
  contactPhone: [
    { pattern: /^[\d-]+$/, message: t('systemMgmt.org.contactPhonePattern'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('systemMgmt.org.statusRequired'), trigger: 'change' }
  ]
}))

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
    totalArea: null,
    rentableArea: null,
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
    console.error('Load org tree failed:', error)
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
        totalArea: org.totalArea ?? null,
        rentableArea: org.rentableArea ?? null,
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
      totalArea: formData.totalArea ?? null,
      rentableArea: formData.rentableArea ?? null,
      address: formData.address || null,
      businessScope: formData.businessScope || null,
      remark: formData.remark || null
    }

    const response = props.mode === 'add'
      ? await createOrganization(submitData)
      : await updateOrganization(submitData)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? t('systemMgmt.org.createSuccess') : t('systemMgmt.org.updateSuccess'))
      emit('success')
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Submit organization form failed:', error)
    if (error !== false) {
      ElMessage.error(t('common.operationFailed'))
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

<style lang="scss">
.org-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
