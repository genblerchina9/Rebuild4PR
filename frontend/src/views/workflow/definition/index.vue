<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item :label="t('workflow.definition.processName')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('workflow.definition.processNamePlaceholder')"
          clearable
          style="width: 240px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('workflow.definition.businessType')" prop="businessType">
        <el-select
          v-model="queryParams.businessType"
          :placeholder="t('workflow.definition.businessTypePlaceholder')"
          clearable
          style="width: 150px"
        >
          <el-option :label="t('common.all')" value="" />
          <el-option :label="t('workflow.definition.businessTypeContract')" value="CONTRACT" />
          <el-option :label="t('workflow.definition.businessTypeMerchant')" value="MERCHANT" />
          <el-option :label="t('workflow.definition.businessTypeOther')" value="OTHER" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <el-icon><Search /></el-icon>{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <el-icon><Refresh /></el-icon>{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain @click="handleAdd">
          <el-icon><Plus /></el-icon>{{ t('common.add') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="info" plain @click="handleRefresh">
          <el-icon><Refresh /></el-icon>{{ t('common.refresh') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="definitionList">
      <el-table-column :label="t('workflow.definition.processKey')" prop="processKey" width="150" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.definition.processName')" prop="processName" min-width="200" sortable show-overflow-tooltip />
      <el-table-column :label="t('workflow.definition.processVersion')" prop="processVersion" width="80" align="center">
        <template #default="{ row }">
          <el-tag size="small">V{{ row.processVersion }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.definition.businessType')" prop="businessType" width="100" align="center">
        <template #default="{ row }">
          <el-tag>{{ getBusinessTypeName(row.businessType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.status')" prop="status" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">
            {{ row.status === 1 ? t('workflow.definition.enabled') : t('workflow.definition.notEnabled') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('workflow.definition.deployStatus')" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.deployed === 1 ? 'success' : 'warning'">
            {{ row.deployed === 1 ? t('workflow.definition.deployed') : t('workflow.definition.notDeployed') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" prop="createTime" width="180" align="center" sortable>
        <template #default="{ row }">
          {{ parseTime(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="120" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button type="primary" link size="small" @click="handleDesign(row)">
              {{ t('workflow.definition.design') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="deploy" v-if="row.deployed !== 1">
                    <Icon name="Rocket" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('workflow.definition.deploy') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="toggleStatus" v-if="row.deployed === 1">
                    <Icon name="ToggleLeft" :size="14" style="margin-right: 6px;" />
                    {{ row.status === 1 ? t('common.disable') : t('common.enable') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" divided>
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container" v-show="total > 0">
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 新增/编辑基本信息弹窗 -->
    <el-dialog
      :title="dialogTitle"
      v-model="dialogVisible"
      width="600px"
      append-to-body
      @close="handleDialogClose"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item :label="t('workflow.definition.processKey')" prop="processKey">
          <el-input
            v-model="form.processKey"
            :placeholder="t('workflow.definition.processKeyPlaceholder')"
            :disabled="form.id != null"
          />
        </el-form-item>
        <el-form-item :label="t('workflow.definition.processName')" prop="processName">
          <el-input v-model="form.processName" :placeholder="t('workflow.definition.processNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('workflow.definition.businessType')" prop="businessType">
          <el-select v-model="form.businessType" :placeholder="t('workflow.definition.businessTypePlaceholder')" style="width: 100%">
            <el-option :label="t('workflow.definition.businessTypeContract')" value="CONTRACT" />
            <el-option :label="t('workflow.definition.businessTypeMerchant')" value="MERCHANT" />
            <el-option :label="t('workflow.definition.businessTypeOther')" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('workflow.definition.category')" prop="category">
          <el-input v-model="form.category" :placeholder="t('workflow.definition.categoryPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('workflow.definition.processDescription')" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            :placeholder="t('workflow.definition.processDescriptionPlaceholder')"
          />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('workflow.definition.remarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
            {{ t('common.confirm') }}
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 流程设计器弹窗 -->
    <el-dialog
      :title="t('workflow.definition.designerTitle')"
      v-model="designerVisible"
      width="90%"
      top="5vh"
      append-to-body
      destroy-on-close
      @close="handleDesignerClose"
    >
      <div class="designer-wrapper">
        <ProcessDesigner
          ref="processDesignerRef"
          v-model="currentGraphData"
          :readonly="isDesignerReadonly"
          @save="handleDesignerSave"
        />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="designerVisible = false">{{ t('common.close') }}</el-button>
          <el-button type="primary" @click="handleSaveDesign" :loading="designSaveLoading" v-if="!isDesignerReadonly">
            {{ t('workflow.definition.saveProcess') }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDefinitionPage,
  getDefinitionById,
  createDefinition,
  updateDefinition,
  updateGraphData,
  deleteDefinition,
  deployDefinition,
  updateDefinitionStatus
} from '@/api/workflow/definition'
import { parseTime } from '@/utils'
import ProcessDesigner from '@/components/workflow/ProcessDesigner.vue'

const { t } = useI18n()

const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const definitionList = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitLoading = ref(false)
const formRef = ref(null)

// 设计器相关
const designerVisible = ref(false)
const processDesignerRef = ref(null)
const currentGraphData = ref('')
const currentDefinitionId = ref(null)
const isDesignerReadonly = ref(false)
const designSaveLoading = ref(false)

const queryParams = ref({
  page: 1,
  size: 20,
  keyword: '',
  businessType: ''
})

const form = ref({
  id: null,
  processKey: '',
  processName: '',
  businessType: '',
  category: '',
  description: '',
  graphData: '',
  remark: ''
})

const rules = {
  processKey: [
    { required: true, message: t('workflow.definition.processKeyRequired'), trigger: 'blur' },
    { pattern: /^[a-zA-Z][a-zA-Z0-9_-]*$/, message: t('workflow.definition.processKeyRule'), trigger: 'blur' }
  ],
  processName: [
    { required: true, message: t('workflow.definition.processNameRequired'), trigger: 'blur' }
  ]
}

const getList = async () => {
  loading.value = true
  try {
    const res = await getDefinitionPage(queryParams.value)
    definitionList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error('获取流程定义列表失败', error)
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.value.page = 1
  getList()
}

const resetQuery = () => {
  queryParams.value = {
    page: 1,
    size: 20,
    keyword: '',
    businessType: ''
  }
  getList()
}

const handleRefresh = () => {
  getList()
}

const resetForm = () => {
  form.value = {
    id: null,
    processKey: '',
    processName: '',
    businessType: '',
    category: '',
    description: '',
    graphData: '',
    remark: ''
  }
}

const handleAdd = () => {
  resetForm()
  dialogTitle.value = t('workflow.definition.addTitle')
  dialogVisible.value = true
}

const handleEdit = async (row) => {
  resetForm()
  try {
    const res = await getDefinitionById(row.id)
    form.value = res.data || {}
    dialogTitle.value = t('workflow.definition.editTitle')
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error(t('workflow.definition.getDetailFailed'))
  }
}

// 打开流程设计器
const handleDesign = async (row) => {
  try {
    const res = await getDefinitionById(row.id)
    const definition = res.data || {}
    currentDefinitionId.value = definition.id
    currentGraphData.value = definition.graphData || ''
    isDesignerReadonly.value = definition.deployed === 1
    designerVisible.value = true
  } catch (error) {
    ElMessage.error(t('workflow.definition.getDetailFailed'))
  }
}

const handleDialogClose = () => {
  formRef.value?.resetFields()
}

const handleDesignerClose = () => {
  currentDefinitionId.value = null
  currentGraphData.value = ''
}

const handleSubmit = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        submitLoading.value = true
        if (form.value.id) {
          await updateDefinition(form.value)
          ElMessage.success(t('workflow.definition.updateSuccess'))
        } else {
          await createDefinition(form.value)
          ElMessage.success(t('workflow.definition.createSuccess'))
        }
        dialogVisible.value = false
        getList()
      } catch (error) {
        ElMessage.error(error.message || t('common.operationFailed'))
      } finally {
        submitLoading.value = false
      }
    }
  })
}

// 保存流程设计
const handleSaveDesign = async () => {
  if (!processDesignerRef.value || !currentDefinitionId.value) return

  try {
    designSaveLoading.value = true
    const graphJson = processDesignerRef.value.getGraphJson()

    await updateGraphData({
      id: currentDefinitionId.value,
      graphData: graphJson
    })

    ElMessage.success(t('workflow.definition.processSaveSuccess'))
    getList()
  } catch (error) {
    ElMessage.error(error.message || t('workflow.definition.saveFailed'))
  } finally {
    designSaveLoading.value = false
  }
}

// 设计器内部保存回调
const handleDesignerSave = (graphJson) => {
  currentGraphData.value = graphJson
}

const handleCommand = (command, row) => {
  switch (command) {
    case 'edit':
      handleEdit(row)
      break
    case 'deploy':
      handleDeploy(row)
      break
    case 'toggleStatus':
      handleStatusChange(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(t('workflow.definition.deleteConfirm'), t('workflow.definition.deleteConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(async () => {
    try {
      await deleteDefinition(row.id)
      ElMessage.success(t('workflow.definition.deleteSuccess'))
      getList()
    } catch (error) {
      ElMessage.error(error.message || t('workflow.definition.deleteFailed'))
    }
  }).catch(() => {})
}

const handleDeploy = (row) => {
  ElMessageBox.confirm(t('workflow.definition.deployConfirm'), t('workflow.definition.deployConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(async () => {
    try {
      await deployDefinition(row.id)
      ElMessage.success(t('workflow.definition.deploySuccess'))
      getList()
    } catch (error) {
      ElMessage.error(error.message || t('workflow.definition.deployFailed'))
    }
  }).catch(() => {})
}

const handleStatusChange = (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const statusText = newStatus === 1 ? t('common.enable') : t('common.disable')

  ElMessageBox.confirm(t('workflow.definition.statusChangeConfirm', { action: statusText }), t('workflow.definition.statusChangeConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(async () => {
    try {
      await updateDefinitionStatus(row.id, newStatus)
      ElMessage.success(newStatus === 1 ? t('workflow.definition.enableSuccess') : t('workflow.definition.disableSuccess'))
      getList()
    } catch (error) {
      ElMessage.error(error.message || (newStatus === 1 ? t('workflow.definition.enableFailed') : t('workflow.definition.disableFailed')))
    }
  }).catch(() => {})
}

const getBusinessTypeName = (type) => {
  const typeMap = {
    'CONTRACT': t('workflow.definition.businessTypeContract'),
    'MERCHANT': t('workflow.definition.businessTypeMerchant'),
    'OTHER': t('workflow.definition.businessTypeOther')
  }
  return typeMap[type] || type || '-'
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.mb8 {
  margin-bottom: 8px;
}

.dialog-footer {
  text-align: right;
}

.designer-wrapper {
  height: 70vh;
}

.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}
</style>
