<template>
  <div class="asset-adjustment-page">
    <!-- ==================== 列表视图 ==================== -->
    <template v-if="!showForm">
      <div class="page-header">
        <h3 class="page-title">{{ t('asset.adjustment.title') }}</h3>
      </div>

      <!-- 筛选区域 -->
      <div class="filter-section">
        <el-form :inline="true" :model="queryParams" size="default">
          <el-form-item :label="t('asset.adjustment.adjustType')">
            <el-select
              v-model="queryParams.adjustmentType"
              :placeholder="t('asset.adjustment.all')"
              clearable
              style="width: 140px"
            >
              <el-option value="" :label="t('asset.adjustment.all')" />
              <el-option value="split" :label="t('asset.adjustment.split')" />
              <el-option value="merge" :label="t('asset.adjustment.merge')" />
            </el-select>
          </el-form-item>

          <el-form-item :label="t('asset.adjustment.status')">
            <el-select
              v-model="queryParams.status"
              :placeholder="t('asset.adjustment.all')"
              clearable
              style="width: 140px"
            >
              <el-option value="" :label="t('asset.adjustment.all')" />
              <el-option value="DRAFT" :label="t('asset.adjustment.statusDraft')" />
              <el-option value="PENDING" :label="t('asset.adjustment.statusPending')" />
              <el-option value="APPROVED" :label="t('asset.adjustment.statusApproved')" />
              <el-option value="EFFECTIVE" :label="t('asset.adjustment.statusEffective')" />
              <el-option value="CANCELLED" :label="t('asset.adjustment.statusCancelled')" />
            </el-select>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="handleSearch">
              <Icon name="Search" :size="14" />
              {{ t('asset.adjustment.search') }}
            </el-button>
            <el-button @click="handleReset">
              <Icon name="RefreshCcw" :size="14" />
              {{ t('asset.adjustment.reset') }}
            </el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 工具栏 -->
      <div class="toolbar-section">
        <el-button type="primary" @click="handleAdd('split')">
          <Icon name="Plus" :size="14" />
          {{ t('asset.adjustment.addSplit') }}
        </el-button>
        <el-button type="success" @click="handleAdd('merge')">
          <Icon name="Plus" :size="14" />
          {{ t('asset.adjustment.addMerge') }}
        </el-button>
        <el-button
          type="danger"
          :disabled="selectedRows.length === 0"
          @click="handleBatchDelete"
        >
          <Icon name="Trash2" :size="14" />
          {{ t('asset.adjustment.batchDelete') }}
        </el-button>
      </div>

      <!-- 数据表格 -->
      <div class="list-view">
        <AdjustmentTable
          :table-data="tableData"
          :loading="loading"
          @view="handleView"
          @edit="handleEdit"
          @delete="handleDelete"
          @approve="handleApprove"
          @reject="handleReject"
          @cancel="handleCancel"
          @selection-change="handleSelectionChange"
        />
      </div>

      <!-- 分页 -->
      <div class="pagination-section">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </template>

    <!-- ==================== 表单视图 ==================== -->
    <div v-else class="form-view">
      <el-card shadow="never">
        <template #header>
          <div class="form-header">
            <div class="header-left">
              <el-button @click="handleBack">
                <Icon name="ArrowLeft" :size="14" />
                {{ t('asset.adjustment.backToList') }}
              </el-button>
              <span v-if="formData.orderNo" class="order-no">{{ formData.orderNo }}</span>
              <el-tag v-if="formData.status" :type="statusTypeMap[formData.status] || 'info'" size="small">
                {{ statusLabel(formData.status) }}
              </el-tag>
              <el-tag
                :type="adjustmentType === 'split' ? 'primary' : 'success'"
                size="small"
              >
                {{ adjustmentType === 'split' ? t('asset.adjustment.split') : t('asset.adjustment.merge') }}
              </el-tag>
            </div>
            <div class="header-actions">
              <!-- 查看 + 编辑模式 -->
              <template v-if="isView">
                <el-button
                  v-if="formData.status === 'DRAFT'"
                  type="primary"
                  @click="switchToEdit"
                >
                  <Icon name="Edit" :size="14" />
                  {{ t('asset.adjustment.edit') }}
                </el-button>
                <el-button
                  v-if="formData.status === 'DRAFT' || formData.status === 'PENDING'"
                  type="success"
                  @click="handleApproveCurrentOrder"
                >
                  <Icon name="CheckCircle" :size="14" />
                  {{ t('asset.adjustment.approve') }}
                </el-button>
                <el-button
                  v-if="formData.status === 'DRAFT' || formData.status === 'PENDING'"
                  type="danger"
                  @click="handleRejectCurrentOrder"
                >
                  <Icon name="XCircle" :size="14" />
                  {{ t('asset.adjustment.reject') }}
                </el-button>
                <el-button
                  v-if="formData.status === 'DRAFT' || formData.status === 'PENDING'"
                  type="info"
                  @click="handleCancelCurrentOrder"
                >
                  <Icon name="X" :size="14" />
                  {{ t('asset.adjustment.cancel') }}
                </el-button>
              </template>
              <!-- 新建/编辑模式 -->
              <template v-else>
                <el-button @click="handleBack">{{ t('common.cancel') }}</el-button>
                <el-button type="primary" @click="handleSave" :loading="saving">
                  <Icon name="Save" :size="14" />
                  {{ t('asset.adjustment.save') }}
                </el-button>
              </template>
            </div>
          </div>
        </template>

        <el-form
          ref="formRef"
          :model="formData"
          :rules="formRules"
          label-width="120px"
          size="default"
        >
          <!-- 拆分表单 -->
          <SplitFormContent
            v-if="adjustmentType === 'split'"
            :form-data="formData"
            :is-view="isView"
            :source-area="formData.sourceArea || 0"
          />

          <!-- 合并表单 -->
          <MergeFormContent
            v-if="adjustmentType === 'merge'"
            :form-data="formData"
            :source-assets="mergeSourceAssets"
            :is-view="isView"
            @add-asset="handleAddMergeAsset"
            @remove-asset="handleRemoveMergeAsset"
          />

          <!-- 其他信息 -->
          <div class="section-title">{{ t('asset.adjustment.otherInfo') }}</div>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('asset.adjustment.effectiveDate')" prop="effectiveDate">
                <el-date-picker
                  v-if="!isView"
                  v-model="formData.effectiveDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  :placeholder="t('asset.adjustment.effectiveDate')"
                  style="width: 100%"
                />
                <span v-else class="form-text">{{ formData.effectiveDate || '-' }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('asset.adjustment.reason')">
                <el-input
                  v-if="!isView"
                  v-model="formData.reason"
                  :placeholder="t('asset.adjustment.reason')"
                />
                <span v-else class="form-text">{{ formData.reason || '-' }}</span>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  createSplitOrder, updateSplitOrder,
  approveSplitOrder, rejectSplitOrder, cancelSplitOrder,
  getSplitOrderPage, getSplitOrderDetail, deleteSplitOrder
} from '@/api/asset/splitOrder'
import {
  createMergeOrder, updateMergeOrder,
  approveMergeOrder, rejectMergeOrder, cancelMergeOrder,
  getMergeOrderPage, getMergeOrderDetail, deleteMergeOrder
} from '@/api/asset/mergeOrder'
import AdjustmentTable from './components/AdjustmentTable.vue'
import SplitFormContent from './components/SplitFormContent.vue'
import MergeFormContent from './components/MergeFormContent.vue'

defineOptions({ name: 'AssetAdjustment' })

const route = useRoute()
const { t } = useI18n()

// ==================== 列表相关状态 ====================
const showForm = ref(false)
const loading = ref(false)
const saving = ref(false)
const tableData = ref([])
const total = ref(0)
const selectedRows = ref([])
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  adjustmentType: '',
  status: ''
})

// ==================== 表单相关状态 ====================
const isView = ref(false)
const adjustmentType = ref('split')
const formRef = ref(null)
const formData = reactive({
  id: null,
  orderNo: '',
  status: 'DRAFT',
  sourceAssetType: 'SHOP',
  sourceAssetId: null,
  sourceArea: 0,
  buildingId: null,
  buildingName: '',
  floorId: null,
  floorName: '',
  splitMethod: 'FORM',
  effectiveDate: '',
  reason: '',
  // split items
  items: [
    { newCode: '', newName: '', newArea: 0 },
    { newCode: '', newName: '', newArea: 0 }
  ],
  // merge fields
  sourceAssetIds: [],
  isAdjacent: 0,
  targetCode: '',
  targetName: '',
  targetArea: 0
})
const mergeSourceAssets = ref([])

// ==================== 表单校验 ====================
const formRules = {
  effectiveDate: [{ required: true, message: () => t('common.required'), trigger: 'change' }],
  sourceAssetType: [{ required: true, message: () => t('common.required'), trigger: 'change' }],
  targetCode: [{ required: true, message: () => t('common.required'), trigger: 'blur' }]
}

// ==================== 状态映射 ====================
function statusLabel(status) {
  const map = {
    DRAFT: t('asset.adjustment.statusDraft'),
    PENDING: t('asset.adjustment.statusPending'),
    APPROVED: t('asset.adjustment.statusApproved'),
    EFFECTIVE: t('asset.adjustment.statusEffective'),
    CANCELLED: t('asset.adjustment.statusCancelled')
  }
  return map[status] || status
}

const statusTypeMap = {
  DRAFT: 'info',
  PENDING: 'warning',
  APPROVED: 'success',
  EFFECTIVE: '',
  CANCELLED: 'danger'
}

// ==================== 重置表单数据 ====================
function resetFormData() {
  formData.id = null
  formData.orderNo = ''
  formData.status = 'DRAFT'
  formData.sourceAssetType = 'SHOP'
  formData.sourceAssetId = null
  formData.sourceArea = 0
  formData.buildingId = null
  formData.buildingName = ''
  formData.floorId = null
  formData.floorName = ''
  formData.splitMethod = 'FORM'
  formData.effectiveDate = ''
  formData.reason = ''
  formData.items = [
    { newCode: '', newName: '', newArea: 0 },
    { newCode: '', newName: '', newArea: 0 }
  ]
  formData.sourceAssetIds = []
  formData.isAdjacent = 0
  formData.targetCode = ''
  formData.targetName = ''
  formData.targetArea = 0
  mergeSourceAssets.value = []
}

// ==================== 数据加载 ====================
async function loadData() {
  loading.value = true
  try {
    const results = []
    const typeFilter = queryParams.adjustmentType
    const statusFilter = queryParams.status || undefined

    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      status: statusFilter
    }

    // Load split orders
    if (!typeFilter || typeFilter === 'split') {
      try {
        const splitRes = await getSplitOrderPage(params)
        const splitList = splitRes.data?.records || splitRes.data?.list || []
        splitList.forEach(item => {
          item.adjustmentType = 'split'
          // 从快照解析源资产显示信息
          if (item.sourceSnapshot) {
            try {
              const snap = JSON.parse(item.sourceSnapshot)
              item.sourceInfo = (snap.sourceAssetCode || '') + ' - ' + (snap.sourceAssetName || '')
            } catch (e) { /* ignore */ }
          }
          if (!item.sourceInfo) item.sourceInfo = String(item.sourceAssetId || '')
        })
        results.push(...splitList)
      } catch (e) {
        console.error('Failed to load split orders:', e)
      }
    }

    // Load merge orders
    if (!typeFilter || typeFilter === 'merge') {
      try {
        const mergeRes = await getMergeOrderPage(params)
        const mergeList = mergeRes.data?.records || mergeRes.data?.list || []
        mergeList.forEach(item => {
          item.adjustmentType = 'merge'
          // 从快照解析源资产显示信息
          if (item.sourceSnapshot) {
            try {
              const snap = JSON.parse(item.sourceSnapshot)
              if (snap.mergeAssets && snap.mergeAssets.length > 0) {
                item.sourceInfo = snap.mergeAssets.map(a => (a.code || '') + '-' + (a.name || '')).join(', ')
              }
            } catch (e) { /* ignore */ }
          }
          if (!item.sourceInfo) item.sourceInfo = String(item.sourceCount || '') + ' 个资产'
        })
        results.push(...mergeList)
      } catch (e) {
        console.error('Failed to load merge orders:', e)
      }
    }

    // Sort by createTime descending
    results.sort((a, b) => {
      const timeA = a.createTime ? new Date(a.createTime).getTime() : 0
      const timeB = b.createTime ? new Date(b.createTime).getTime() : 0
      return timeB - timeA
    })

    tableData.value = results
    // Total is approximate since we merge two paginated sources
    total.value = results.length >= queryParams.pageSize
      ? queryParams.pageNum * queryParams.pageSize + queryParams.pageSize
      : (queryParams.pageNum - 1) * queryParams.pageSize + results.length
  } catch (error) {
    console.error('Failed to load adjustment data:', error)
  } finally {
    loading.value = false
  }
}

// ==================== 列表操作 ====================
function handleSearch() {
  queryParams.pageNum = 1
  loadData()
}

function handleReset() {
  queryParams.adjustmentType = ''
  queryParams.status = ''
  queryParams.pageNum = 1
  loadData()
}

function handleSizeChange(size) {
  queryParams.pageSize = size
  queryParams.pageNum = 1
  loadData()
}

function handlePageChange(page) {
  queryParams.pageNum = page
  loadData()
}

function handleSelectionChange(selection) {
  selectedRows.value = selection
}

// ==================== 表单操作 ====================
function handleAdd(type) {
  resetFormData()
  adjustmentType.value = type
  isView.value = false
  showForm.value = true
}

function handleBack() {
  showForm.value = false
  resetFormData()
  loadData()
}

function switchToEdit() {
  isView.value = false
}

async function handleView(row) {
  await loadFormData(row.id, row.adjustmentType)
  adjustmentType.value = row.adjustmentType
  isView.value = true
  showForm.value = true
}

async function handleEdit(row) {
  await loadFormData(row.id, row.adjustmentType)
  adjustmentType.value = row.adjustmentType
  isView.value = false
  showForm.value = true
}

async function loadFormData(id, type) {
  try {
    const res = type === 'split'
      ? await getSplitOrderDetail(id)
      : await getMergeOrderDetail(id)
    const data = res.data || {}

    formData.id = data.id
    formData.orderNo = data.orderNo || ''
    formData.status = data.status || 'DRAFT'
    formData.sourceAssetType = data.sourceAssetType || 'SHOP'
    formData.sourceAssetId = data.sourceAssetId || null
    formData.sourceArea = data.sourceArea || 0
    formData.buildingId = data.buildingId || null
    formData.buildingName = data.buildingName || ''
    formData.floorId = data.floorId || null
    formData.floorName = data.floorName || ''
    formData.splitMethod = data.splitMethod || 'FORM'

    // 从 sourceSnapshot 恢复名称信息
    let snapshot = null
    if (data.sourceSnapshot) {
      try {
        snapshot = JSON.parse(data.sourceSnapshot)
      } catch (e) { /* ignore */ }
    }
    if (snapshot) {
      formData.sourceAssetCode = snapshot.sourceAssetCode || ''
      formData.sourceAssetName = snapshot.sourceAssetName || ''
      formData.sourceArea = snapshot.sourceAssetArea || data.sourceArea || 0
      formData.buildingName = snapshot.buildingName || ''
      formData.floorName = snapshot.floorName || ''
    }
    formData.effectiveDate = data.effectiveDate || ''
    formData.reason = data.reason || ''
    formData.isAdjacent = data.isAdjacent || 0
    formData.targetCode = data.targetCode || ''
    formData.targetName = data.targetName || ''
    formData.targetArea = data.targetArea || 0

    // Split items
    if (type === 'split' && Array.isArray(data.items)) {
      formData.items = data.items.map(item => ({
        newCode: item.newCode || '',
        newName: item.newName || '',
        newArea: item.newArea || 0
      }))
    } else if (type === 'split') {
      formData.items = [
        { newCode: '', newName: '', newArea: 0 },
        { newCode: '', newName: '', newArea: 0 }
      ]
    }

    // Merge source assets - 优先从 sourceSnapshot 恢复展示信息，再从 items 恢复 ID
    if (type === 'merge') {
      // 从 items 获取 sourceAssetIds
      if (Array.isArray(data.items)) {
        formData.sourceAssetIds = data.items.map(item => item.sourceAssetId).filter(Boolean)
      } else {
        formData.sourceAssetIds = data.sourceAssetIds || []
      }
      // 从 sourceSnapshot.mergeAssets 恢复展示用数据
      if (snapshot && Array.isArray(snapshot.mergeAssets) && snapshot.mergeAssets.length > 0) {
        mergeSourceAssets.value = snapshot.mergeAssets.map(a => ({
          id: a.id,
          code: a.code || '',
          name: a.name || '',
          area: a.area || 0,
          assetType: a.assetType || formData.sourceAssetType,
          buildingId: a.buildingId || null,
          floorId: a.floorId || null
        }))
      } else if (Array.isArray(data.sourceAssets)) {
        mergeSourceAssets.value = data.sourceAssets.map(a => ({
          id: a.id,
          code: a.code || '',
          name: a.name || '',
          area: a.area || 0,
          assetType: a.assetType || formData.sourceAssetType
        }))
      } else {
        mergeSourceAssets.value = []
      }
    }
  } catch (error) {
    console.error('Failed to load form data:', error)
    ElMessage.error('Failed to load detail')
  }
}

async function handleSave() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  saving.value = true
  try {
    const submitData = { ...formData }

    // 合并模式：自动填充必填字段
    if (adjustmentType.value === 'merge') {
      // 从源资产自动填充 buildingId / floorId
      if (!submitData.buildingId && mergeSourceAssets.value.length > 0) {
        const first = mergeSourceAssets.value[0]
        submitData.buildingId = first.buildingId || null
        submitData.floorId = first.floorId || null
      }
      // 自动计算合并后面积
      submitData.targetArea = mergeSourceAssets.value.reduce((sum, a) => sum + (a.area || 0), 0)
      // 自动设置源资产类型
      if (mergeSourceAssets.value.length > 0 && mergeSourceAssets.value[0].assetType) {
        submitData.sourceAssetType = mergeSourceAssets.value[0].assetType
      }
    }

    // 构建源资产快照，用于详情回显
    submitData.sourceSnapshot = JSON.stringify({
      sourceAssetCode: formData.sourceAssetCode || '',
      sourceAssetName: formData.sourceAssetName || '',
      sourceAssetArea: formData.sourceArea || 0,
      buildingName: formData.buildingName || '',
      floorName: formData.floorName || '',
      mergeAssets: adjustmentType.value === 'merge' ? (mergeSourceAssets.value || []) : undefined
    })

    if (adjustmentType.value === 'split') {
      if (submitData.id) {
        await updateSplitOrder(submitData)
      } else {
        const res = await createSplitOrder(submitData)
        if (res.data) {
          submitData.id = typeof res.data === 'object' ? res.data.id : res.data
          formData.id = submitData.id
        }
      }
    } else {
      if (submitData.id) {
        await updateMergeOrder(submitData)
      } else {
        const res = await createMergeOrder(submitData)
        if (res.data) {
          submitData.id = typeof res.data === 'object' ? res.data.id : res.data
          formData.id = submitData.id
        }
      }
    }

    ElMessage.success(t('asset.adjustment.saveSuccess'))

    // Reload detail to get server-generated fields (orderNo, etc.)
    if (submitData.id) {
      await loadFormData(submitData.id, adjustmentType.value)
    }
    // 保存成功后切到查看模式
    isView.value = true
    loadData()
  } catch (error) {
    ElMessage.error(error?.message || 'Save failed')
  } finally {
    saving.value = false
  }
}

// ==================== 行操作（从列表或表单触发） ====================

async function handleApprove(row) {
  try {
    await ElMessageBox.confirm(t('common.confirm'), t('asset.adjustment.approve'), { type: 'success' })
    if (row.adjustmentType === 'split') {
      await approveSplitOrder(row.id, '')
    } else {
      await approveMergeOrder(row.id, '')
    }
    ElMessage.success(t('asset.adjustment.approveSuccess'))
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

async function handleApproveCurrentOrder() {
  if (!formData.id) return
  try {
    await ElMessageBox.confirm(t('common.confirm'), t('asset.adjustment.approve'), { type: 'success' })
    if (adjustmentType.value === 'split') {
      await approveSplitOrder(formData.id, '')
    } else {
      await approveMergeOrder(formData.id, '')
    }
    ElMessage.success(t('asset.adjustment.approveSuccess'))
    formData.status = 'APPROVED'
    isView.value = true
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

async function handleReject(row) {
  try {
    const { value: reason } = await ElMessageBox.prompt(
      t('asset.adjustment.rejectReason'),
      t('asset.adjustment.reject'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        inputType: 'textarea',
        inputValidator: (val) => (val && val.trim() ? true : t('common.required'))
      }
    )
    if (row.adjustmentType === 'split') {
      await rejectSplitOrder(row.id, reason)
    } else {
      await rejectMergeOrder(row.id, reason)
    }
    ElMessage.success(t('asset.adjustment.rejectSuccess'))
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

async function handleRejectCurrentOrder() {
  if (!formData.id) return
  try {
    const { value: reason } = await ElMessageBox.prompt(
      t('asset.adjustment.rejectReason'),
      t('asset.adjustment.reject'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        inputType: 'textarea',
        inputValidator: (val) => (val && val.trim() ? true : t('common.required'))
      }
    )
    if (adjustmentType.value === 'split') {
      await rejectSplitOrder(formData.id, reason)
    } else {
      await rejectMergeOrder(formData.id, reason)
    }
    ElMessage.success(t('asset.adjustment.rejectSuccess'))
    formData.status = 'CANCELLED'
    isView.value = true
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(
      t('asset.adjustment.confirmCancel'),
      t('asset.adjustment.cancel'),
      { type: 'warning' }
    )
    if (row.adjustmentType === 'split') {
      await cancelSplitOrder(row.id)
    } else {
      await cancelMergeOrder(row.id)
    }
    ElMessage.success(t('asset.adjustment.cancelSuccess'))
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

async function handleCancelCurrentOrder() {
  if (!formData.id) return
  try {
    await ElMessageBox.confirm(
      t('asset.adjustment.confirmCancel'),
      t('asset.adjustment.cancel'),
      { type: 'warning' }
    )
    if (adjustmentType.value === 'split') {
      await cancelSplitOrder(formData.id)
    } else {
      await cancelMergeOrder(formData.id)
    }
    ElMessage.success(t('asset.adjustment.cancelSuccess'))
    formData.status = 'CANCELLED'
    isView.value = true
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      t('asset.adjustment.confirmDelete'),
      t('common.confirm'),
      { type: 'warning' }
    )
    if (row.adjustmentType === 'split') {
      await deleteSplitOrder(row.id)
    } else {
      await deleteMergeOrder(row.id)
    }
    ElMessage.success(t('asset.adjustment.deleteSuccess'))
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

async function handleBatchDelete() {
  const draftRows = selectedRows.value.filter(r => r.status === 'DRAFT')
  if (draftRows.length === 0) {
    ElMessage.warning('Only DRAFT orders can be deleted')
    return
  }
  try {
    await ElMessageBox.confirm(
      `Confirm to delete ${draftRows.length} draft order(s)?`,
      t('common.confirm'),
      { type: 'warning' }
    )
    for (const row of draftRows) {
      if (row.adjustmentType === 'split') {
        await deleteSplitOrder(row.id)
      } else {
        await deleteMergeOrder(row.id)
      }
    }
    ElMessage.success(t('asset.adjustment.deleteSuccess'))
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || 'Operation failed')
  }
}

// ==================== Merge asset management ====================
function handleAddMergeAsset(asset) {
  // 防止重复添加
  const exists = mergeSourceAssets.value.some(a => a.id === asset.id)
  if (exists) {
    ElMessage.warning('该资产已在列表中')
    return
  }
  mergeSourceAssets.value.push({
    id: asset.id,
    code: asset.code,
    name: asset.name,
    area: asset.area,
    assetType: asset.assetType,
    buildingId: asset.buildingId || null,
    floorId: asset.floorId || null
  })
  formData.sourceAssetIds = mergeSourceAssets.value.map(a => a.id)
}

function handleRemoveMergeAsset(index) {
  mergeSourceAssets.value.splice(index, 1)
  formData.sourceAssetIds = mergeSourceAssets.value.map(a => a.id)
}

// ==================== URL query support ====================
onMounted(async () => {
  await loadData()
  if (route.query.id && route.query.type) {
    handleView({ id: route.query.id, adjustmentType: route.query.type })
  }
})
</script>

<style scoped lang="scss">
.asset-adjustment-page {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 16px;
  overflow: hidden;
  background: var(--bg-section);

  .page-header {
    margin-bottom: 12px;

    .page-title {
      margin: 0;
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }

  .filter-section {
    padding: 12px 16px;
    background: var(--bg-card);
    border-radius: 4px;
    margin-bottom: 12px;
  }

  .toolbar-section {
    padding: 8px 0;
    display: flex;
    gap: 8px;
  }

  .list-view {
    display: flex;
    flex-direction: column;
    flex: 1;
    overflow: hidden;
  }

  .pagination-section {
    display: flex;
    justify-content: flex-end;
    padding: 12px 0;
  }

  .form-view {
    flex: 1;
    overflow-y: auto;

    .form-text {
      font-size: 14px;
      color: var(--text-primary);
      line-height: 32px;
    }
  }

  .form-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .order-no {
      font-weight: 600;
      font-size: 15px;
      color: var(--text-primary);
    }

    .header-actions {
      display: flex;
      gap: 8px;
    }
  }

  .section-title {
    margin: 16px 0 8px;
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
  }
}
</style>
