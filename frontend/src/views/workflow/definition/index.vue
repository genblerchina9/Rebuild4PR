<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="流程名称" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入流程名称/标识"
          clearable
          style="width: 240px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="业务类型" prop="businessType">
        <el-select
          v-model="queryParams.businessType"
          placeholder="请选择业务类型"
          clearable
          style="width: 150px"
        >
          <el-option label="全部" value="" />
          <el-option label="合同" value="CONTRACT" />
          <el-option label="招商" value="MERCHANT" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <el-icon><Search /></el-icon>搜索
        </el-button>
        <el-button @click="resetQuery">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain @click="handleAdd">
          <el-icon><Plus /></el-icon>新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="info" plain @click="handleRefresh">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
      </el-col>
    </el-row>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="definitionList">
      <el-table-column label="流程标识" prop="processKey" width="150" show-overflow-tooltip />
      <el-table-column label="流程名称" prop="processName" min-width="200" show-overflow-tooltip />
      <el-table-column label="版本" prop="processVersion" width="80" align="center">
        <template #default="{ row }">
          <el-tag size="small">V{{ row.processVersion }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="业务类型" prop="businessType" width="100" align="center">
        <template #default="{ row }">
          <el-tag>{{ getBusinessTypeName(row.businessType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="status" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">
            {{ row.status === 1 ? '已启用' : '未启用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发布状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.deployed === 1 ? 'success' : 'warning'">
            {{ row.deployed === 1 ? '已发布' : '未发布' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" prop="createTime" width="180" align="center">
        <template #default="{ row }">
          {{ parseTime(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleDesign(row)">
            设计
          </el-button>
          <el-button type="primary" link @click="handleEdit(row)">
            编辑
          </el-button>
          <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
            <el-button link type="info">
              <Icon name="MoreVertical" :size="14" />
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="deploy" v-if="row.deployed !== 1">
                  发布
                </el-dropdown-item>
                <el-dropdown-item command="toggleStatus" v-if="row.deployed === 1">
                  {{ row.status === 1 ? '停用' : '启用' }}
                </el-dropdown-item>
                <el-dropdown-item command="delete" divided>
                  删除
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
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
        <el-form-item label="流程标识" prop="processKey">
          <el-input
            v-model="form.processKey"
            placeholder="请输入流程标识（英文字母开头）"
            :disabled="form.id != null"
          />
        </el-form-item>
        <el-form-item label="流程名称" prop="processName">
          <el-input v-model="form.processName" placeholder="请输入流程名称" />
        </el-form-item>
        <el-form-item label="业务类型" prop="businessType">
          <el-select v-model="form.businessType" placeholder="请选择业务类型" style="width: 100%">
            <el-option label="合同" value="CONTRACT" />
            <el-option label="招商" value="MERCHANT" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="流程分类" prop="category">
          <el-input v-model="form.category" placeholder="请输入流程分类" />
        </el-form-item>
        <el-form-item label="流程描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="请输入流程描述"
          />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
            确 定
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 流程设计器弹窗 -->
    <el-dialog
      title="流程设计"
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
          <el-button @click="designerVisible = false">关 闭</el-button>
          <el-button type="primary" @click="handleSaveDesign" :loading="designSaveLoading" v-if="!isDesignerReadonly">
            保存流程
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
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
    { required: true, message: '请输入流程标识', trigger: 'blur' },
    { pattern: /^[a-zA-Z][a-zA-Z0-9_-]*$/, message: '流程标识只能包含字母、数字、下划线和短横线，且必须以字母开头', trigger: 'blur' }
  ],
  processName: [
    { required: true, message: '请输入流程名称', trigger: 'blur' }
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
  dialogTitle.value = '新增流程定义'
  dialogVisible.value = true
}

const handleEdit = async (row) => {
  resetForm()
  try {
    const res = await getDefinitionById(row.id)
    form.value = res.data || {}
    dialogTitle.value = '编辑流程定义'
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error('获取流程定义详情失败')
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
    ElMessage.error('获取流程定义详情失败')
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
          ElMessage.success('更新成功')
        } else {
          await createDefinition(form.value)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        getList()
      } catch (error) {
        ElMessage.error(error.message || '操作失败')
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

    ElMessage.success('流程保存成功')
    getList()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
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
  ElMessageBox.confirm('确定要删除该流程定义吗？', '删除确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await deleteDefinition(row.id)
      ElMessage.success('删除成功')
      getList()
    } catch (error) {
      ElMessage.error(error.message || '删除失败')
    }
  }).catch(() => {})
}

const handleDeploy = (row) => {
  ElMessageBox.confirm('确定要发布该流程定义吗？发布后将无法修改流程结构。', '发布确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await deployDefinition(row.id)
      ElMessage.success('发布成功')
      getList()
    } catch (error) {
      ElMessage.error(error.message || '发布失败')
    }
  }).catch(() => {})
}

const handleStatusChange = (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const statusText = newStatus === 1 ? '启用' : '停用'

  ElMessageBox.confirm(`确定要${statusText}该流程定义吗？`, '状态变更确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await updateDefinitionStatus(row.id, newStatus)
      ElMessage.success(`${statusText}成功`)
      getList()
    } catch (error) {
      ElMessage.error(error.message || `${statusText}失败`)
    }
  }).catch(() => {})
}

const getBusinessTypeName = (type) => {
  const typeMap = {
    'CONTRACT': '合同',
    'MERCHANT': '招商',
    'OTHER': '其他'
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
</style>
