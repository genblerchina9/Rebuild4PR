<template>
  <div class="page-container">
    <!-- ==================== 列表模式 ==================== -->
    <div v-if="!showDesigner">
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
            <template v-for="group in groupedTypes" :key="group.label || group.children[0]?.typeCode">
              <el-option-group v-if="group.label" :label="group.label">
                <el-option
                  v-for="item in group.children"
                  :key="item.typeCode"
                  :label="item.label"
                  :value="item.typeCode"
                />
              </el-option-group>
              <template v-else>
                <el-option
                  v-for="item in group.children"
                  :key="item.typeCode"
                  :label="item.label"
                  :value="item.typeCode"
                />
              </template>
            </template>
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
                    <el-dropdown-item command="undeploy" divided v-if="row.deployed === 1">
                      <Icon name="CornerUpLeft" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                      {{ t('workflow.definition.undeploy') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" v-if="row.deployed !== 1">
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
            <el-select v-model="form.businessType" :placeholder="t('workflow.definition.businessTypePlaceholder')" style="width: 100%" :teleported="false" @change="handleBusinessTypeChange">
              <template v-for="group in groupedTypes" :key="group.label || group.children[0]?.typeCode">
                <el-option-group v-if="group.label" :label="group.label">
                  <el-option
                    v-for="item in group.children"
                    :key="item.typeCode"
                    :label="item.label"
                    :value="item.typeCode"
                  />
                </el-option-group>
                <template v-else>
                  <el-option
                    v-for="item in group.children"
                    :key="item.typeCode"
                    :label="item.label"
                    :value="item.typeCode"
                  />
                </template>
              </template>
            </el-select>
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
    </div>

    <!-- ==================== 设计器内页模式 ==================== -->
    <div v-else class="designer-page">
      <el-card shadow="never">
        <template #header>
          <div class="designer-header">
            <div class="header-left">
              <el-button :icon="ArrowLeft" @click="handleBackToList">{{ t('workflow.definition.backToList') }}</el-button>
              <span class="process-name">{{ currentDefinition.processName }}</span>
              <el-tag type="info" size="small">{{ currentDefinition.processKey }}</el-tag>
              <el-tag v-if="currentDefinition.businessType" size="small">{{ getBusinessTypeName(currentDefinition.businessType) }}</el-tag>
              <el-tag v-if="currentDefinition.deployed === 1" type="warning" size="small">{{ t('workflow.definition.readonlyDeployed') }}</el-tag>
            </div>
            <div class="header-actions">
              <!-- 查看模式：显示编辑按钮（已发布流程不可编辑） -->
              <el-button
                v-if="!isEditing && currentDefinition.deployed !== 1"
                type="primary"
                plain
                @click="isEditing = true"
              >
                <el-icon><EditPen /></el-icon>
                {{ t('common.edit') }}
              </el-button>
              <!-- 编辑模式：显示保存和取消 -->
              <template v-if="isEditing">
                <el-button @click="isEditing = false">{{ t('common.cancel') }}</el-button>
                <el-button
                  type="primary"
                  :loading="designSaveLoading"
                  @click="handleSaveDesign"
                >{{ t('workflow.definition.saveProcess') }}</el-button>
              </template>
            </div>
          </div>
        </template>

        <div class="designer-content">
          <el-tabs v-model="designerTab" class="designer-tabs">
            <el-tab-pane :label="t('workflow.definition.processDesign')" name="designer">
              <ProcessDesigner
                ref="processDesignerRef"
                v-model="currentGraphData"
                :readonly="!isEditing"
                @save="handleDesignerSave"
              />
            </el-tab-pane>
            <el-tab-pane :label="t('workflow.definition.notificationConfig')" name="notification">
              <div class="notification-config-panel">
                <el-form label-width="120px" size="default">
                  <el-form-item :label="t('workflow.definition.enableNotification')">
                    <el-switch v-model="notificationConfig.enableNotification" :disabled="!isEditing" />
                  </el-form-item>
                  <template v-if="notificationConfig.enableNotification">
                    <el-form-item :label="t('workflow.definition.notifyCreator')">
                      <el-switch v-model="notificationConfig.notifyCreator" :disabled="!isEditing" />
                      <span class="form-tip">{{ t('workflow.definition.notifyCreatorTip') }}</span>
                    </el-form-item>
                    <el-form-item :label="t('workflow.definition.notifyPrevApprover')">
                      <el-switch v-model="notificationConfig.notifyPrevApprover" :disabled="!isEditing" />
                      <span class="form-tip">{{ t('workflow.definition.notifyPrevApproverTip') }}</span>
                    </el-form-item>
                    <el-form-item :label="t('workflow.definition.notifyRoles')">
                      <el-select v-model="notificationConfig.notifyRoles" multiple :disabled="!isEditing" style="width: 100%" :teleported="false" clearable :placeholder="t('workflow.definition.notifyRolesPlaceholder')">
                        <el-option v-for="r in roleOptions" :key="r.key" :label="r.label" :value="r.key" />
                      </el-select>
                      <span class="form-tip">{{ t('workflow.definition.notifyRolesTip') }}</span>
                    </el-form-item>
                    <el-form-item :label="t('workflow.definition.commentRequired')">
                      <el-switch v-model="notificationConfig.commentRequired" :disabled="!isEditing" />
                      <span class="form-tip">{{ t('workflow.definition.commentRequiredTip') }}</span>
                    </el-form-item>
                  </template>
                  <el-form-item v-if="isEditing">
                    <el-button type="primary" @click="handleSaveNotificationConfig" :loading="notificationSaveLoading">
                      {{ t('common.save') }}
                    </el-button>
                  </el-form-item>
                </el-form>
              </div>
            </el-tab-pane>
          </el-tabs>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { Search, Refresh, Plus, ArrowLeft, EditPen } from '@element-plus/icons-vue'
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
  undeployDefinition,
  updateDefinitionStatus,
  getProcessNotificationConfig,
  saveProcessNotificationConfig
} from '@/api/workflow/definition'
import { parseTime } from '@/utils'
import ProcessDesigner from '@/components/workflow/ProcessDesigner.vue'
import { useBusinessTypes } from '@/composables/useBusinessTypes'

const { t } = useI18n()
const { getTypeName: getBusinessTypeName, groupedTypes } = useBusinessTypes()

// ==================== 列表状态 ====================
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const definitionList = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitLoading = ref(false)
const formRef = ref(null)

// ==================== 设计器状态 ====================
const showDesigner = ref(false)
const processDesignerRef = ref(null)
const currentGraphData = ref('')
const currentDefinitionId = ref(null)
const currentDefinition = ref({})
const isEditing = ref(false)
const designSaveLoading = ref(false)
const designerTab = ref('designer')
const notificationConfig = ref({
  processDefinitionId: null,
  enableNotification: true,
  notifyCreator: true,
  notifyPrevApprover: false,
  notifyRoles: [],
  commentRequired: true,
  remark: ''
})
const notificationSaveLoading = ref(false)

const roleOptions = [
  { key: 'admin', label: '超级管理员' },
  { key: 'finance_manager', label: '财务经理' },
  { key: 'operation_manager', label: '营运经理' },
  { key: 'recruitment_manager', label: '招商经理' },
  { key: 'property_supervisor', label: '物业主管' },
  { key: 'merchant', label: '商户' }
]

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

// ==================== 列表操作 ====================
const getList = async () => {
  loading.value = true
  try {
    const res = await getDefinitionPage(queryParams.value)
    definitionList.value = res.data?.records || []
    total.value = Number(res.data?.total) || 0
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
    description: '',
    graphData: '',
    remark: ''
  }
}

/** 选择业务类型时自动生成 processKey 和 processName */
const handleBusinessTypeChange = (typeCode) => {
  if (!typeCode) return
  // 仅在新增模式且 processKey 为空时自动填充
  if (!form.value.id && !form.value.processKey) {
    form.value.processKey = typeCode.toLowerCase().replace(/_/g, '-')
  }
  // 自动填充 processName
  if (!form.value.processName) {
    const name = getBusinessTypeName(typeCode)
    if (name) {
      form.value.processName = name
    }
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

const handleDialogClose = () => {
  formRef.value?.resetFields()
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

// ==================== 设计器操作 ====================

// 进入设计器内页
const handleDesign = async (row) => {
  try {
    const res = await getDefinitionById(row.id)
    const definition = res.data || {}
    currentDefinitionId.value = definition.id
    currentDefinition.value = definition
    currentGraphData.value = definition.graphData || ''
    isEditing.value = false
    showDesigner.value = true
    designerTab.value = 'designer'
    // 加载通知配置
    await loadNotificationConfig(definition.id)
  } catch (error) {
    ElMessage.error(t('workflow.definition.getDetailFailed'))
  }
}

// 加载通知配置
const loadNotificationConfig = async (processDefinitionId) => {
  try {
    const res = await getProcessNotificationConfig(processDefinitionId)
    if (res.code === 200 && res.data) {
      notificationConfig.value = {
        processDefinitionId: processDefinitionId,
        enableNotification: res.data.enableNotification !== false,
        notifyCreator: res.data.notifyCreator !== false,
        notifyPrevApprover: res.data.notifyPrevApprover === true,
        notifyRoles: res.data.notifyRoles ? res.data.notifyRoles.split(',').filter(Boolean) : [],
        commentRequired: res.data.commentRequired !== false,
        remark: res.data.remark || ''
      }
    }
  } catch (error) {
    console.error('加载通知配置失败', error)
  }
}

// 保存通知配置
const handleSaveNotificationConfig = async () => {
  try {
    notificationSaveLoading.value = true
    const data = {
      processDefinitionId: currentDefinitionId.value,
      enableNotification: notificationConfig.value.enableNotification,
      notifyCreator: notificationConfig.value.notifyCreator,
      notifyPrevApprover: notificationConfig.value.notifyPrevApprover,
      notifyRoles: notificationConfig.value.notifyRoles.join(','),
      commentRequired: notificationConfig.value.commentRequired,
      remark: notificationConfig.value.remark
    }
    await saveProcessNotificationConfig(data)
    ElMessage.success(t('workflow.definition.notificationSaveSuccess'))
  } catch (error) {
    ElMessage.error(error.message || t('workflow.definition.notificationSaveFailed'))
  } finally {
    notificationSaveLoading.value = false
  }
}

// 返回列表
const handleBackToList = () => {
  showDesigner.value = false
  isEditing.value = false
  currentDefinitionId.value = null
  currentDefinition.value = {}
  currentGraphData.value = ''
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

// ==================== 其他操作 ====================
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
    case 'undeploy':
      handleUndeploy(row)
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

const handleUndeploy = (row) => {
  ElMessageBox.confirm(t('workflow.definition.undeployConfirm'), t('workflow.definition.undeployConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(async () => {
    try {
      await undeployDefinition(row.id)
      ElMessage.success(t('workflow.definition.undeploySuccess'))
      getList()
    } catch (error) {
      ElMessage.error(error.message || t('workflow.definition.undeployFailed'))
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

/* ==================== 设计器内页样式 ==================== */
/* 布局：navbar(56px) + tagsView(34px) + app-main padding(20px*2) = 130px */
.designer-page {
  height: calc(100vh - 130px);
  display: flex;
  flex-direction: column;
}

.designer-page :deep(.el-card) {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.designer-page :deep(.el-card__header) {
  flex-shrink: 0;
}

.designer-page :deep(.el-card__body) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0;
}

.designer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.process-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.header-actions {
  display: flex;
  gap: 8px;
}

.designer-content {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.designer-content :deep(.process-designer) {
  flex: 1;
}

.designer-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.designer-tabs :deep(.el-tabs__header) {
  flex-shrink: 0;
  margin: 0;
  padding: 0 12px;
}

.designer-tabs :deep(.el-tabs__nav-wrap) {
  padding: 0;
}

.designer-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
  padding: 0;
}

.designer-tabs :deep(.el-tab-pane) {
  height: 100%;
}

.designer-tabs :deep(.el-tab-pane:first-child) {
  display: flex;
  flex-direction: column;
}

.designer-tabs :deep(.el-tab-pane:first-child > div) {
  flex: 1;
  min-height: 0;
}

.notification-config-panel {
  padding: 20px;
  max-width: 600px;
}

.notification-config-panel .form-tip {
  margin-left: 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
