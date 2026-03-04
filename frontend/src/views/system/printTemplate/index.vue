<template>
  <div class="print-template-management">
    <!-- Header -->
    <div class="page-header">
      <h2>{{ t('systemMgmt.printTemplate.title') }}</h2>
      <p class="page-subtitle">{{ t('systemMgmt.printTemplate.subtitle') }}</p>
    </div>

    <!-- Content card -->
    <div class="content-card">
      <!-- Toolbar -->
      <div class="toolbar">
        <el-button type="primary" v-hasPermi="['system:printTemplate:add']" @click="handleAdd">
          <Plus :size="16" style="margin-right: 4px" />
          {{ t('systemMgmt.printTemplate.addTemplate') }}
        </el-button>
        <div class="search-box">
          <el-select
            v-model="queryParams.templateKey"
            :placeholder="t('systemMgmt.printTemplate.templateKeyPlaceholder')"
            clearable
            style="width: 140px; margin-right: 8px"
          >
            <el-option
              v-for="opt in templateKeyOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
          <el-select
            v-model="queryParams.status"
            :placeholder="t('systemMgmt.printTemplate.statusPlaceholder')"
            clearable
            style="width: 120px; margin-right: 8px"
          >
            <el-option :label="t('common.enable')" :value="1" />
            <el-option :label="t('common.disable')" :value="0" />
          </el-select>
          <el-input
            v-model="queryParams.templateName"
            :placeholder="t('systemMgmt.printTemplate.searchPlaceholder')"
            clearable
            style="width: 200px; margin-right: 8px"
            @keyup.enter="handleSearch"
          >
            <template #prefix><Search :size="14" /></template>
          </el-input>
          <el-button type="primary" @click="handleSearch">{{ t('common.search') }}</el-button>
        </div>
      </div>

      <!-- Table -->
      <el-table :data="tableData" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="templateName" :label="t('systemMgmt.printTemplate.templateName')" min-width="160" show-overflow-tooltip />
        <el-table-column prop="templateKey" :label="t('systemMgmt.printTemplate.templateKey')" width="120">
          <template #default="{ row }">
            <el-tag size="small">{{ getKeyLabel(row.templateKey) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="paperType" :label="t('systemMgmt.printTemplate.paperType')" width="90" align="center" />
        <el-table-column prop="orientation" :label="t('systemMgmt.printTemplate.orientation')" width="90" align="center">
          <template #default="{ row }">
            {{ row.orientation === 'LANDSCAPE' ? t('systemMgmt.printTemplate.landscape') : t('systemMgmt.printTemplate.portrait') }}
          </template>
        </el-table-column>
        <el-table-column prop="isDefault" :label="t('systemMgmt.printTemplate.isDefault')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault === 1" type="success" size="small">{{ t('systemMgmt.printTemplate.isDefault') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" :label="t('systemMgmt.printTemplate.version')" width="70" align="center">
          <template #default="{ row }">v{{ row.version }}</template>
        </el-table-column>
        <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? t('common.enable') : t('common.disable') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="160" />
        <el-table-column :label="t('common.operation')" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" v-hasPermi="['system:printTemplate:edit']" @click="handleDesign(row)">
              {{ t('systemMgmt.printTemplate.design') }}
            </el-button>
            <el-button link type="primary" v-hasPermi="['system:printTemplate:edit']" @click="handleEdit(row)">
              {{ t('common.edit') }}
            </el-button>
            <el-dropdown @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info"><MoreVertical :size="14" /></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.isDefault !== 1" command="setDefault">
                    {{ t('systemMgmt.printTemplate.setDefault') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="clone">
                    {{ t('systemMgmt.printTemplate.cloneTemplate') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" divided>
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <!-- Pagination -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </div>

    <!-- Add/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? t('systemMgmt.printTemplate.editTemplate') : t('systemMgmt.printTemplate.addTemplate')"
      width="550px"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item :label="t('systemMgmt.printTemplate.templateName')" prop="templateName">
          <el-input v-model="form.templateName" :placeholder="t('systemMgmt.printTemplate.templateNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.printTemplate.templateKey')" prop="templateKey">
          <el-select v-model="form.templateKey" :placeholder="t('systemMgmt.printTemplate.templateKeyPlaceholder')" :disabled="isEdit" :teleported="false">
            <el-option v-for="opt in templateKeyOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.printTemplate.paperType')">
          <el-select v-model="form.paperType" :teleported="false">
            <el-option v-for="opt in paperOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('systemMgmt.printTemplate.orientation')">
          <el-radio-group v-model="form.orientation">
            <el-radio value="PORTRAIT">{{ t('systemMgmt.printTemplate.portrait') }}</el-radio>
            <el-radio value="LANDSCAPE">{{ t('systemMgmt.printTemplate.landscape') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item :label="t('common.remark')">
          <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('systemMgmt.printTemplate.remarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">{{ t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getTemplatePage,
  createTemplate,
  updateTemplate,
  deleteTemplate,
  setDefaultTemplate,
  cloneTemplate
} from '@/api/system/printTemplate'

const { t } = useI18n()
const router = useRouter()

// ========== State ==========
const tableData = ref([])
const loading = ref(false)
const saving = ref(false)
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref(null)

const queryParams = reactive({
  templateKey: '',
  templateName: '',
  status: null,
  page: 1,
  size: 20,
})

const form = reactive({
  id: null,
  templateName: '',
  templateKey: '',
  paperType: 'A4',
  orientation: 'PORTRAIT',
  status: 1,
  remark: '',
  templateJson: '',
})

// ========== Options ==========
const templateKeyOptions = computed(() => [
  { label: t('systemMgmt.printTemplate.keyContract'), value: 'CONTRACT' },
  { label: t('systemMgmt.printTemplate.keyBill'), value: 'BILL' },
  { label: t('systemMgmt.printTemplate.keyMonthlyFee'), value: 'MONTHLY_FEE' },
  { label: t('systemMgmt.printTemplate.keyRenovation'), value: 'RENOVATION_NOTICE' },
  { label: t('systemMgmt.printTemplate.keyCollection'), value: 'COLLECTION_NOTICE' },
])

const paperOptions = computed(() => [
  { label: t('systemMgmt.printTemplate.paperA4'), value: 'A4' },
  { label: t('systemMgmt.printTemplate.paperA5'), value: 'A5' },
  { label: t('systemMgmt.printTemplate.paperCustom'), value: 'CUSTOM' },
])

const formRules = computed(() => ({
  templateName: [{ required: true, message: t('systemMgmt.printTemplate.templateNameRequired'), trigger: 'blur' }],
  templateKey: [{ required: true, message: t('systemMgmt.printTemplate.templateKeyRequired'), trigger: 'change' }],
}))

// ========== Methods ==========
function getKeyLabel(key) {
  var found = templateKeyOptions.value.find(function (opt) { return opt.value === key })
  return found ? found.label : key
}

async function fetchData() {
  loading.value = true
  try {
    var res = await getTemplatePage(queryParams)
    tableData.value = res.data.records || []
    total.value = Number(res.data.total) || 0
  } catch (e) {
    ElMessage.error(t('systemMgmt.printTemplate.fetchFailed'))
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  queryParams.page = 1
  fetchData()
}

function handleAdd() {
  isEdit.value = false
  Object.assign(form, {
    id: null,
    templateName: '',
    templateKey: '',
    paperType: 'A4',
    orientation: 'PORTRAIT',
    status: 1,
    remark: '',
    templateJson: '{}',
  })
  dialogVisible.value = true
}

function handleEdit(row) {
  isEdit.value = true
  Object.assign(form, {
    id: row.id,
    templateName: row.templateName,
    templateKey: row.templateKey,
    paperType: row.paperType,
    orientation: row.orientation,
    status: row.status,
    remark: row.remark,
  })
  dialogVisible.value = true
}

function handleDesign(row) {
  router.push({
    path: '/system/printTemplate/designer',
    query: { id: row.id, templateKey: row.templateKey }
  })
}

async function handleSave() {
  try {
    await formRef.value.validate()
  } catch (_) {
    return
  }
  saving.value = true
  try {
    if (isEdit.value) {
      await updateTemplate(form)
      ElMessage.success(t('systemMgmt.printTemplate.updateSuccess'))
    } else {
      await createTemplate(form)
      ElMessage.success(t('systemMgmt.printTemplate.createSuccess'))
    }
    dialogVisible.value = false
    fetchData()
  } catch (e) {
    ElMessage.error(e.message || t('common.saveFailed'))
  } finally {
    saving.value = false
  }
}

async function handleCommand(cmd, row) {
  if (cmd === 'setDefault') {
    try {
      await setDefaultTemplate(row.id)
      ElMessage.success(t('systemMgmt.printTemplate.setDefaultSuccess'))
      fetchData()
    } catch (e) {
      ElMessage.error(e.message)
    }
  } else if (cmd === 'clone') {
    try {
      await cloneTemplate(row.id)
      ElMessage.success(t('systemMgmt.printTemplate.cloneSuccess'))
      fetchData()
    } catch (e) {
      ElMessage.error(e.message)
    }
  } else if (cmd === 'delete') {
    try {
      await ElMessageBox.confirm(
        t('systemMgmt.printTemplate.deleteConfirm', { name: row.templateName }),
        t('common.deleteTitle'),
        { type: 'warning' }
      )
      await deleteTemplate(row.id)
      ElMessage.success(t('common.deleteSuccess'))
      fetchData()
    } catch (_) {
      // cancelled
    }
  }
}

function resetForm() {
  formRef.value?.resetFields()
}

// ========== Init ==========
onMounted(function () {
  fetchData()
})
</script>

<style lang="scss" scoped>
.print-template-management {
  padding: 16px;

  .page-header {
    margin-bottom: 16px;
    h2 { margin: 0 0 4px; font-size: 20px; }
    .page-subtitle { margin: 0; color: var(--text-secondary); font-size: 13px; }
  }

  .content-card {
    background: var(--bg-card);
    border-radius: 8px;
    padding: 16px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  }

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    flex-wrap: wrap;
    gap: 8px;
  }

  .search-box {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 0;
  }

  .pagination-wrapper {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }
}
</style>
