<template>
  <el-dialog
    :title="`${orgName} - ${t('systemMgmt.signCompany.title')}`"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="1100px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
  >
    <!-- 工具栏 -->
    <div class="toolbar">
      <el-button type="primary" size="small" @click="handleAdd" v-if="hasPermission('system:org:add')">
        <Icon name="Plus" :size="14" />
        {{ t('common.add') }}
      </el-button>
    </div>

    <!-- 签约公司列表 -->
    <el-table :data="companyList" v-loading="loading" border stripe size="small" class="company-table">
      <el-table-column type="index" label="#" width="50" align="center" />
      <el-table-column prop="companyName" :label="t('systemMgmt.signCompany.companyName')" min-width="180" show-overflow-tooltip />
      <el-table-column prop="companyCode" :label="t('systemMgmt.signCompany.companyCode')" width="200" show-overflow-tooltip />
      <el-table-column prop="legalPerson" :label="t('systemMgmt.signCompany.legalPerson')" width="100" show-overflow-tooltip />
      <el-table-column prop="contactPhone" :label="t('common.phone')" width="130" show-overflow-tooltip />
      <el-table-column prop="businessScope" :label="t('systemMgmt.signCompany.businessScope')" min-width="160" show-overflow-tooltip />
      <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? t('systemMgmt.common.enable') : t('systemMgmt.common.stop') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="100" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('system:org:edit')">
              {{ t('common.edit') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleRowCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="delete" v-if="hasPermission('system:org:remove')">
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 编辑表单弹窗 -->
    <el-dialog
      :title="formMode === 'add' ? t('systemMgmt.signCompany.addCompany') : t('systemMgmt.signCompany.editCompany')"
      v-model="formVisible"
      width="860px"
      append-to-body
      destroy-on-close
      :close-on-click-modal="false"
      class="signcompany-inner-dialog signcompany-form-dialog"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
      >
        <el-form-item :label="t('systemMgmt.signCompany.companyName')" prop="companyName">
          <el-input
            v-model="formData.companyName"
            :placeholder="t('systemMgmt.signCompany.companyNamePh')"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.signCompany.companyCode')" prop="companyCode">
          <el-input
            v-model="formData.companyCode"
            :placeholder="t('systemMgmt.signCompany.companyCodePh')"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.signCompany.legalPerson')">
              <el-input
                v-model="formData.legalPerson"
                :placeholder="t('common.inputPlaceholder')"
                maxlength="50"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.phone')">
              <el-input
                v-model="formData.contactPhone"
                :placeholder="t('common.inputPlaceholder')"
                maxlength="20"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('common.address')">
          <el-input
            v-model="formData.address"
            :placeholder="t('common.inputPlaceholder')"
            maxlength="300"
          />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.signCompany.bankName')">
              <el-input
                v-model="formData.bankName"
                :placeholder="t('common.inputPlaceholder')"
                maxlength="100"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.signCompany.bankAccount')">
              <el-input
                v-model="formData.bankAccount"
                :placeholder="t('common.inputPlaceholder')"
                maxlength="50"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('systemMgmt.signCompany.businessScope')">
          <el-input
            v-model="formData.businessScope"
            type="textarea"
            :rows="2"
            :placeholder="t('systemMgmt.signCompany.businessScopePh')"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('common.status')" prop="status">
              <el-radio-group v-model="formData.status">
                <el-radio :value="1">{{ t('systemMgmt.common.enable') }}</el-radio>
                <el-radio :value="0">{{ t('systemMgmt.common.stop') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.sort')">
              <el-input-number
                v-model="formData.sortOrder"
                :min="0"
                :max="999"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('common.remark')">
          <el-input
            v-model="formData.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('common.inputPlaceholder')"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="formVisible = false">{{ t('common.cancel') }}</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
            {{ t('common.save') }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getSignCompanyList,
  createSignCompany,
  updateSignCompany,
  deleteSignCompany
} from '@/api/system/signCompany'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  orgId: {
    type: [String, Number],
    default: null
  },
  orgName: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['update:modelValue'])

// 权限检查
const hasPermission = (permission) => userStore.hasPermission(permission)

// 列表状态
const loading = ref(false)
const companyList = ref([])

// 表单状态
const formVisible = ref(false)
const formRef = ref()
const submitLoading = ref(false)
const formMode = ref('add')

const defaultFormData = () => ({
  id: null,
  orgId: props.orgId,
  companyName: '',
  companyCode: '',
  legalPerson: '',
  contactPhone: '',
  address: '',
  bankName: '',
  bankAccount: '',
  businessScope: '',
  sortOrder: 0,
  status: 1,
  remark: ''
})

const formData = reactive(defaultFormData())

// 表单验证规则
const formRules = computed(() => ({
  companyName: [
    { required: true, message: t('systemMgmt.signCompany.companyNameRequired'), trigger: 'blur' },
    { min: 2, max: 200, message: t('systemMgmt.signCompany.companyNameLength'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('systemMgmt.org.statusRequired'), trigger: 'change' }
  ]
}))

// 加载签约公司列表
const loadList = async () => {
  if (!props.orgId) return
  loading.value = true
  try {
    const res = await getSignCompanyList(props.orgId)
    if (res.code === 200) {
      companyList.value = res.data || []
    } else {
      ElMessage.error(res.message || t('systemMgmt.signCompany.fetchFailed'))
    }
  } catch (error) {
    console.error('Load sign company list failed:', error)
    ElMessage.error(t('systemMgmt.signCompany.fetchFailed'))
  } finally {
    loading.value = false
  }
}

// 监听弹窗打开，加载数据
watch(
  () => props.modelValue,
  (visible) => {
    if (visible && props.orgId) {
      loadList()
    }
  }
)

// 关闭弹窗
const handleClose = () => {
  emit('update:modelValue', false)
}

// 新增
const handleAdd = () => {
  Object.assign(formData, defaultFormData())
  formData.orgId = props.orgId
  formMode.value = 'add'
  formVisible.value = true
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

// 编辑
const handleEdit = (row) => {
  Object.assign(formData, {
    id: row.id,
    orgId: row.orgId,
    companyName: row.companyName || '',
    companyCode: row.companyCode || '',
    legalPerson: row.legalPerson || '',
    contactPhone: row.contactPhone || '',
    address: row.address || '',
    bankName: row.bankName || '',
    bankAccount: row.bankAccount || '',
    businessScope: row.businessScope || '',
    sortOrder: row.sortOrder || 0,
    status: row.status,
    remark: row.remark || ''
  })
  formMode.value = 'edit'
  formVisible.value = true
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}

// 行操作下拉
const handleRowCommand = (command, row) => {
  switch (command) {
    case 'delete':
      handleDelete(row)
      break
  }
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.signCompany.deleteConfirm', { name: row.companyName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const res = await deleteSignCompany(row.id)
      if (res.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        loadList()
      } else {
        ElMessage.error(res.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Delete sign company failed:', error)
      ElMessage.error(t('common.deleteFailed'))
    }
  })
}

// 提交表单
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true

    const submitData = { ...formData }

    const res = formMode.value === 'add'
      ? await createSignCompany(submitData)
      : await updateSignCompany(submitData)

    if (res.code === 200) {
      ElMessage.success(
        formMode.value === 'add'
          ? t('systemMgmt.signCompany.createSuccess')
          : t('systemMgmt.signCompany.updateSuccess')
      )
      formVisible.value = false
      loadList()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Submit sign company form failed:', error)
    if (error !== false) {
      ElMessage.error(t('common.operationFailed'))
    }
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}

.company-table {
  width: 100%;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.op-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.op-more {
  padding: 2px;
}
</style>

<style lang="scss">
.signcompany-inner-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
