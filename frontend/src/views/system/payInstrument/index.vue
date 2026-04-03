<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.payInstrument.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.payInstrument.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-hasPermi="['base:payInstrument:add']"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.payInstrument.addItem') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('common.search')">
          <el-input
            v-model="queryParams.keyword"
            :placeholder="t('systemMgmt.payInstrument.searchPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('common.all')"
            clearable
            style="width: 120px"
            :teleported="false"
          >
            <el-option :label="t('common.enable')" :value="1" />
            <el-option :label="t('common.disable')" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="16" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card">
      <el-table :data="tableData" v-loading="loading" border class="data-table">
        <el-table-column prop="instrumentCode" :label="t('systemMgmt.payInstrument.instrumentCode')" width="130" show-overflow-tooltip />
        <el-table-column prop="instrumentName" :label="t('systemMgmt.payInstrument.instrumentName')" min-width="140" show-overflow-tooltip />
        <el-table-column prop="instrumentType" :label="t('systemMgmt.payInstrument.instrumentType')" width="120" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="getTypeTag(row.instrumentType)">
              {{ getTypeLabel(row.instrumentType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="isSales" :label="t('systemMgmt.payInstrument.isSales')" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isSales === 1" type="success" size="small">{{ t('common.yes') }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="isInvoice" :label="t('systemMgmt.payInstrument.isInvoice')" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isInvoice === 1" type="success" size="small">{{ t('common.yes') }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" :label="t('systemMgmt.payInstrument.sortOrder')" width="80" align="center" />
        <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('base:payInstrument:edit')"
              @change="handleToggleStatus(row)"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-hasPermi="['base:payInstrument:edit']">{{ t('common.edit') }}</el-button>
              <el-button link type="danger" size="small" @click="handleDelete(row)" v-hasPermi="['base:payInstrument:delete']">{{ t('common.delete') }}</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formMode === 'add' ? t('systemMgmt.payInstrument.addItem') : t('systemMgmt.payInstrument.editItem')"
      width="520px"
      append-to-body
      destroy-on-close
      :close-on-click-modal="false"
      class="payinstrument-form-dialog"
    >
      <el-form :model="formData" :rules="formRules" ref="formRef" label-width="120px">
        <el-form-item :label="t('systemMgmt.payInstrument.instrumentCode')" prop="instrumentCode">
          <el-input v-model="formData.instrumentCode" :placeholder="t('systemMgmt.payInstrument.instrumentCodePlaceholder')" :disabled="formMode === 'edit'" />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.payInstrument.instrumentName')" prop="instrumentName">
          <el-input v-model="formData.instrumentName" :placeholder="t('systemMgmt.payInstrument.instrumentNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.payInstrument.instrumentType')" prop="instrumentType">
          <el-select v-model="formData.instrumentType" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.payInstrument.processMode')" prop="processMode">
          <el-select v-model="formData.processMode" style="width: 100%" :teleported="false">
            <el-option v-for="item in processModeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.payInstrument.isSales')">
              <el-switch v-model="formData.isSales" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.payInstrument.isInvoice')">
              <el-switch v-model="formData.isInvoice" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('systemMgmt.payInstrument.sortOrder')" prop="sortOrder">
          <el-input-number v-model="formData.sortOrder" :min="0" :max="999" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('common.remark')">
          <el-input v-model="formData.remark" type="textarea" :rows="3" :placeholder="t('common.remarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { payInstrumentApi } from '@/api/system/payInstrument'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const loading = ref(false)
const tableData = ref([])
const formDialogVisible = ref(false)
const formMode = ref('add')
const submitLoading = ref(false)
const formRef = ref(null)

const queryParams = reactive({
  keyword: '',
  status: null
})

const defaultFormData = () => ({
  id: null,
  instrumentCode: '',
  instrumentName: '',
  instrumentType: 0,
  processMode: 0,
  isSales: 1,
  isInvoice: 0,
  sortOrder: 0,
  status: 1,
  remark: ''
})

const formData = reactive(defaultFormData())

const formRules = {
  instrumentCode: [{ required: true, message: () => t('systemMgmt.payInstrument.instrumentCodeRequired'), trigger: 'blur' }],
  instrumentName: [{ required: true, message: () => t('systemMgmt.payInstrument.instrumentNameRequired'), trigger: 'blur' }]
}

const typeOptions = [
  { value: 0, label: '现金' },
  { value: 1, label: '微信' },
  { value: 2, label: '支付宝' },
  { value: 3, label: '优惠券' },
  { value: 4, label: '银行卡' },
  { value: 5, label: '支票' },
  { value: 6, label: '礼品卡' }
]

const processModeOptions = [
  { value: 0, label: '无限制' },
  { value: 1, label: '余额不找零' },
  { value: 2, label: '不可超额' }
]

const getTypeLabel = (type) => {
  const found = typeOptions.find(o => o.value === type)
  return found ? found.label : '-'
}

const getTypeTag = (type) => {
  const map = { 0: 'primary', 1: 'success', 2: 'primary', 3: 'warning', 4: 'info', 5: 'danger', 6: 'primary' }
  return map[type] ?? 'info'
}

const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

const handleReset = () => {
  queryParams.keyword = ''
  queryParams.status = null
  fetchList()
}

const handleAdd = () => {
  Object.assign(formData, defaultFormData())
  formMode.value = 'add'
  formDialogVisible.value = true
}

const handleEdit = (row) => {
  Object.assign(formData, { ...row })
  formMode.value = 'edit'
  formDialogVisible.value = true
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.payInstrument.deleteConfirm', { name: row.instrumentName }),
    t('common.deleteTitle'),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(async () => {
    try {
      const response = await payInstrumentApi.delete(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchList()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
  }).catch(() => {})
}

const handleToggleStatus = async (row) => {
  try {
    const response = await payInstrumentApi.updateStatus(row.id, row.status)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
    } else {
      row.status = row.status === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = row.status === 1 ? 0 : 1
    ElMessage.error(t('common.operationFailed'))
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  submitLoading.value = true
  try {
    const api = formMode.value === 'add' ? payInstrumentApi.create : payInstrumentApi.update
    const response = await api({ ...formData })
    if (response.code === 200) {
      ElMessage.success(formMode.value === 'add' ? t('common.addSuccess') : t('common.editSuccess'))
      formDialogVisible.value = false
      fetchList()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    ElMessage.error(error.message || t('common.operationFailed'))
  } finally {
    submitLoading.value = false
  }
}

const fetchList = async () => {
  loading.value = true
  try {
    const response = await payInstrumentApi.getPage(queryParams)
    if (response.code === 200) {
      tableData.value = response.data?.records || response.data || []
    } else {
      ElMessage.error(response.message || t('systemMgmt.payInstrument.fetchFailed'))
    }
  } catch (error) {
    ElMessage.error(t('systemMgmt.payInstrument.fetchFailed'))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchList()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: var(--content-padding);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-lg);
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin: 0 0 var(--space-xs) 0;
}

.page-subtitle {
  font-size: var(--font-size-secondary);
  color: var(--text-secondary);
  margin: 0;
}

.page-actions {
  display: flex;
  gap: var(--space-sm);
}

.search-card {
  margin-bottom: var(--space-md);
}

.table-card {
  :deep(.el-card__body) {
    padding: 0;
  }
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: var(--space-md) var(--space-lg);
  border-top: 1px solid var(--border-light);
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
</style>
