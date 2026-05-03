# 资产调整管理页面实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将拆分+合并功能统一为"资产调整"独立管理页面，采用列表+表单切换模式。

**Architecture:** 新建 `frontend/src/views/asset/adjustment/` 目录，主页面 index.vue 通过 `showForm` 状态在列表视图和表单视图间切换。复用现有 split-order/merge-order 后端 API，前端按调整类型路由到不同 API。菜单从数据库动态加载。

**Tech Stack:** Vue 3 + Element Plus + Vue I18n + Vite

---

## 文件结构

```
frontend/src/views/asset/adjustment/
├── index.vue                    # 主页面（列表/表单双状态切换）
├── components/
│   ├── AdjustmentTable.vue      # 列表表格
│   ├── SplitFormContent.vue     # 拆分表单内容区
│   └── MergeFormContent.vue     # 合并表单内容区

frontend/src/locales/zh-CN/asset.js   # 新增 adjustment i18n 键
frontend/src/locales/en-US/asset.js   # 新增 adjustment i18n 键

# 修改的现有文件
frontend/src/views/asset/components/AssetLineageTree.vue  # 溯源跳转
```

---

### Task 1: 创建 i18n 国际化键

**Files:**
- Modify: `frontend/src/locales/zh-CN/asset.js`
- Modify: `frontend/src/locales/en-US/asset.js`

- [ ] **Step 1: 在 zh-CN/asset.js 的 asset 对象中添加 adjustment 键**

在 `splitMerge` 键之后，添加：

```javascript
    adjustment: {
      title: '资产调整',
      adjustType: '调整类型',
      split: '拆分',
      merge: '合并',
      all: '全部',
      orderNo: '单号',
      sourceInfo: '源资产',
      effectiveDate: '生效日期',
      reason: '原因',
      status: '状态',
      createTime: '创建时间',
      createBy: '创建人',
      operation: '操作',
      addSplit: '新增拆分',
      addMerge: '新增合并',
      batchDelete: '批量删除',
      backToList: '返回列表',
      save: '保存',
      submit: '提交审核',
      approve: '审核通过',
      reject: '驳回',
      cancel: '取消',
      view: '查看',
      edit: '编辑',
      delete: '删除',
      newRecord: '新建',
      sourceAssetType: '源资产类型',
      sourceAssetId: '源资产ID',
      buildingId: '建筑',
      floorId: '楼层',
      splitMethod: '拆分方式',
      visual: '可视化',
      form: '表单',
      splitItems: '拆分明细',
      addItem: '新增行',
      removeItem: '删除',
      newCode: '新编码',
      newName: '新名称',
      newArea: '新面积',
      areaSummary: '面积合计',
      areaUnit: '㎡',
      areaExceeded: '面积超出源资产',
      sourceAssets: '源资产列表',
      addAsset: '添加资产',
      isAdjacent: '是否相邻',
      adjacent: '相邻',
      notAdjacent: '非相邻',
      targetCode: '合并后编码',
      targetName: '合并后名称',
      targetArea: '合并后面积',
      otherInfo: '其他信息',
      filterBuilding: '楼栋',
      filterFloor: '楼层',
      filterDateRange: '日期范围',
      search: '搜索',
      reset: '重置',
      noData: '暂无数据',
      confirmDelete: '确定删除该记录？',
      confirmCancel: '确定取消该记录？',
      rejectReason: '驳回原因',
      approveSuccess: '审批通过成功',
      rejectSuccess: '驳回成功',
      cancelSuccess: '取消成功',
      deleteSuccess: '删除成功',
      saveSuccess: '保存成功',
      submitSuccess: '提交审核成功',
      statusDraft: '草稿',
      statusPending: '待审核',
      statusApproved: '已通过',
      statusEffective: '已生效',
      statusCancelled: '已取消',
    },
```

- [ ] **Step 2: 在 en-US/asset.js 的 asset 对象中添加对应英文键**

在 `splitMerge` 键之后，添加对应的英文翻译（与 zh-CN 结构相同，值为英文）。

- [ ] **Step 3: 验证编译**

Run: `cd frontend && npx vite build --mode development 2>&1 | tail -3`
Expected: `✓ built in`

---

### Task 2: 创建 AdjustmentTable 组件

**Files:**
- Create: `frontend/src/views/asset/adjustment/components/AdjustmentTable.vue`

- [ ] **Step 1: 创建组件文件**

```vue
<template>
  <div class="adjustment-table">
    <el-table
      ref="tableRef"
      :data="tableData"
      v-loading="loading"
      stripe
      border
      height="100%"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="40" />
      <el-table-column prop="orderNo" :label="t('asset.adjustment.orderNo')" width="160" show-overflow-tooltip />
      <el-table-column :label="t('asset.adjustment.adjustType')" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.adjustmentType === 'split' ? 'warning' : 'success'" size="small">
            {{ row.adjustmentType === 'split' ? t('asset.adjustment.split') : t('asset.adjustment.merge') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('asset.adjustment.sourceInfo')" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.sourceCode || '-' }} / {{ row.sourceName || '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('asset.adjustment.status')" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTypeMap[row.status] || 'info'" size="small">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="effectiveDate" :label="t('asset.adjustment.effectiveDate')" width="120" />
      <el-table-column prop="reason" :label="t('asset.adjustment.reason')" min-width="150" show-overflow-tooltip />
      <el-table-column prop="createBy" :label="t('asset.adjustment.createBy')" width="100" />
      <el-table-column prop="createTime" :label="t('asset.adjustment.createTime')" width="160" sortable />
      <el-table-column :label="t('asset.adjustment.operation')" width="200" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="emit('view', row)">
            {{ t('asset.adjustment.view') }}
          </el-button>
          <el-button v-if="row.status === 'DRAFT'" link type="primary" size="small" @click="emit('edit', row)">
            {{ t('asset.adjustment.edit') }}
          </el-button>
          <el-button v-if="row.status === 'DRAFT'" link type="success" size="small" @click="emit('submit', row)">
            {{ t('asset.adjustment.submit') }}
          </el-button>
          <el-button v-if="row.status === 'DRAFT'" link type="danger" size="small" @click="emit('delete', row)">
            {{ t('asset.adjustment.delete') }}
          </el-button>
          <el-button v-if="row.status === 'PENDING'" link type="success" size="small" @click="emit('approve', row)">
            {{ t('asset.adjustment.approve') }}
          </el-button>
          <el-button v-if="row.status === 'PENDING'" link type="warning" size="small" @click="emit('reject', row)">
            {{ t('asset.adjustment.reject') }}
          </el-button>
          <el-button v-if="['DRAFT','PENDING'].includes(row.status)" link type="info" size="small" @click="emit('cancel', row)">
            {{ t('asset.adjustment.cancel') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  tableData: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['view', 'edit', 'submit', 'delete', 'approve', 'reject', 'cancel', 'selection-change'])

const tableRef = ref(null)

const statusTypeMap = {
  DRAFT: 'info',
  PENDING: 'warning',
  APPROVED: 'success',
  EFFECTIVE: '',
  CANCELLED: 'danger'
}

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

function handleSelectionChange(selection) {
  emit('selection-change', selection)
}

import { ref } from 'vue'
</script>
```

- [ ] **Step 2: 验证编译**

Run: `cd frontend && npx vite build --mode development 2>&1 | tail -3`
Expected: `✓ built in`

---

### Task 3: 创建 SplitFormContent 组件

**Files:**
- Create: `frontend/src/views/asset/adjustment/components/SplitFormContent.vue`

- [ ] **Step 1: 创建拆分表单内容组件**

```vue
<template>
  <div class="split-form-content">
    <!-- 基本信息 -->
    <h4 class="section-title">{{ t('asset.splitMerge.sourceAsset') }}</h4>
    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item :label="t('asset.adjustment.sourceAssetType')" prop="sourceAssetType">
          <el-select v-model="formData.sourceAssetType" :teleported="false" style="width: 100%" :disabled="isView">
            <el-option value="SHOP" label="铺位" />
            <el-option value="SHARED_SPACE" label="共享空间" />
            <el-option value="WAREHOUSE" label="仓库" />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('asset.adjustment.sourceAssetId')" prop="sourceAssetId">
          <el-input v-model="formData.sourceAssetId" :disabled="isView" />
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('asset.adjustment.splitMethod')">
          <el-radio-group v-model="formData.splitMethod" :disabled="isView">
            <el-radio value="FORM">{{ t('asset.adjustment.form') }}</el-radio>
            <el-radio value="CANVAS">{{ t('asset.adjustment.visual') }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 拆分明细 -->
    <h4 class="section-title">{{ t('asset.adjustment.splitItems') }}</h4>
    <el-button v-if="!isView" icon="Plus" size="small" @click="addItem" style="margin-bottom: 8px">
      {{ t('asset.adjustment.addItem') }}
    </el-button>
    <el-table :data="formData.items" border size="small" style="width: 100%">
      <el-table-column :label="t('asset.adjustment.newCode')" min-width="140">
        <template #default="{ row, $index }">
          <el-input v-if="!isView" v-model="row.newCode" size="small" />
          <span v-else>{{ row.newCode }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('asset.adjustment.newName')" min-width="140">
        <template #default="{ row }">
          <el-input v-if="!isView" v-model="row.newName" size="small" />
          <span v-else>{{ row.newName }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('asset.adjustment.newArea')" width="130">
        <template #default="{ row }">
          <el-input-number v-if="!isView" v-model="row.newArea" :min="0.01" :precision="2" :controls="false" size="small" style="width: 100%" />
          <span v-else>{{ row.newArea }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="!isView" width="60" align="center">
        <template #default="{ $index }">
          <el-button link type="danger" size="small" :disabled="formData.items.length <= 2" @click="removeItem($index)">
            <Icon name="Trash2" :size="14" />
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="area-summary" :class="{ error: areaExceeded }">
      {{ t('asset.adjustment.areaSummary') }}: {{ totalArea }} ㎡
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  formData: { type: Object, required: true },
  isView: { type: Boolean, default: false },
  sourceArea: { type: Number, default: 0 }
})

const totalArea = computed(() => props.formData.items.reduce((s, i) => s + (i.newArea || 0), 0))
const areaExceeded = computed(() => props.sourceArea > 0 && totalArea.value > props.sourceArea)

function addItem() {
  const idx = props.formData.items.length + 1
  props.formData.items.push({ newCode: `-${idx}`, newName: `-${idx}`, newArea: 0 })
}

function removeItem(index) {
  props.formData.items.splice(index, 1)
}
</script>

<style scoped>
.section-title { margin: 16px 0 8px; font-size: 14px; font-weight: 600; color: var(--text-primary, #303133); }
.area-summary { margin-top: 8px; font-size: 13px; color: var(--text-secondary, #909399); }
.area-summary.error { color: var(--el-color-danger, #f56c6c); }
</style>
```

- [ ] **Step 2: 验证编译**

---

### Task 4: 创建 MergeFormContent 组件

**Files:**
- Create: `frontend/src/views/asset/adjustment/components/MergeFormContent.vue`

- [ ] **Step 1: 创建合并表单内容组件**

```vue
<template>
  <div class="merge-form-content">
    <!-- 源资产列表 -->
    <h4 class="section-title">{{ t('asset.adjustment.sourceAssets') }}</h4>
    <el-button v-if="!isView" icon="Plus" size="small" @click="emit('add-asset')" style="margin-bottom: 8px">
      {{ t('asset.adjustment.addAsset') }}
    </el-button>
    <el-table :data="sourceAssets" border size="small" style="width: 100%">
      <el-table-column prop="code" label="编码" min-width="120" />
      <el-table-column prop="name" label="名称" min-width="150" />
      <el-table-column prop="area" label="面积" width="100">
        <template #default="{ row }">{{ row.area }} ㎡</template>
      </el-table-column>
      <el-table-column v-if="!isView" width="60" align="center">
        <template #default="{ $index }">
          <el-button link type="danger" size="small" :disabled="sourceAssets.length <= 2" @click="emit('remove-asset', $index)">
            <Icon name="Trash2" :size="14" />
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <div style="margin-top: 8px">
      {{ t('asset.adjustment.isAdjacent') }}:
      <el-tag :type="formData.isAdjacent === 1 ? 'success' : 'warning'" size="small">
        {{ formData.isAdjacent === 1 ? t('asset.adjustment.adjacent') : t('asset.adjustment.notAdjacent') }}
      </el-tag>
    </div>

    <!-- 合并后目标 -->
    <h4 class="section-title">{{ t('asset.adjustment.targetAsset') }}</h4>
    <el-row :gutter="20">
      <el-col :span="8">
        <el-form-item :label="t('asset.adjustment.targetCode')" prop="targetCode">
          <el-input v-model="formData.targetCode" :disabled="isView" />
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('asset.adjustment.targetName')" prop="targetName">
          <el-input v-model="formData.targetName" :disabled="isView" />
        </el-form-item>
      </el-col>
      <el-col :span="8">
        <el-form-item :label="t('asset.adjustment.targetArea')">
          <el-input :model-value="totalSourceArea.toFixed(2) + ' ㎡'" disabled />
        </el-form-item>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  formData: { type: Object, required: true },
  sourceAssets: { type: Array, default: () => [] },
  isView: { type: Boolean, default: false }
})

const emit = defineEmits(['add-asset', 'remove-asset'])

const totalSourceArea = computed(() => props.sourceAssets.reduce((s, a) => s + (a.area || 0), 0))
</script>

<style scoped>
.section-title { margin: 16px 0 8px; font-size: 14px; font-weight: 600; color: var(--text-primary, #303133); }
</style>
```

- [ ] **Step 2: 验证编译**

---

### Task 5: 创建主页面 index.vue

**Files:**
- Create: `frontend/src/views/asset/adjustment/index.vue`

这是核心文件，包含列表/表单双状态切换、筛选、分页、API 调用、状态操作等全部逻辑。

- [ ] **Step 1: 创建主页面**

创建 `frontend/src/views/asset/adjustment/index.vue`，包含以下核心逻辑：

**模板结构**：
```vue
<template>
  <div class="asset-adjustment-page">
    <!-- 列表视图 -->
    <div v-if="!showForm" class="list-view">
      <div class="filter-section">
        <el-form :inline="true" :model="queryParams" size="default">
          <el-form-item :label="t('asset.adjustment.adjustType')">
            <el-select v-model="queryParams.adjustmentType" clearable :teleported="false" style="width: 100px">
              <el-option value="" :label="t('asset.adjustment.all')" />
              <el-option value="split" :label="t('asset.adjustment.split')" />
              <el-option value="merge" :label="t('asset.adjustment.merge')" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('asset.adjustment.status')">
            <el-select v-model="queryParams.status" clearable :teleported="false" style="width: 100px">
              <el-option value="DRAFT" :label="t('asset.adjustment.statusDraft')" />
              <el-option value="PENDING" :label="t('asset.adjustment.statusPending')" />
              <el-option value="APPROVED" :label="t('asset.adjustment.statusApproved')" />
              <el-option value="EFFECTIVE" :label="t('asset.adjustment.statusEffective')" />
              <el-option value="CANCELLED" :label="t('asset.adjustment.statusCancelled')" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">{{ t('asset.adjustment.search') }}</el-button>
            <el-button @click="handleReset">{{ t('asset.adjustment.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="toolbar-section">
        <el-button type="primary" @click="handleAdd('split')">{{ t('asset.adjustment.addSplit') }}</el-button>
        <el-button type="success" @click="handleAdd('merge')">{{ t('asset.adjustment.addMerge') }}</el-button>
        <el-button type="danger" :disabled="!selectedRows.length" @click="handleBatchDelete">{{ t('asset.adjustment.batchDelete') }}</el-button>
      </div>

      <AdjustmentTable
        :table-data="tableData"
        :loading="loading"
        @view="handleView"
        @edit="handleEdit"
        @submit="handleSubmitOrder"
        @delete="handleDelete"
        @approve="handleApprove"
        @reject="handleReject"
        @cancel="handleCancel"
        @selection-change="handleSelectionChange"
      />

      <div class="pagination-section">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </div>

    <!-- 表单视图 -->
    <div v-else class="form-view">
      <el-card shadow="never">
        <template #header>
          <div class="form-header">
            <div class="header-left">
              <el-button @click="handleBack">{{ t('asset.adjustment.backToList') }}</el-button>
              <span v-if="formData.orderNo" class="order-no">{{ formData.orderNo }}</span>
              <el-tag v-if="formData.status" :type="statusTypeMap[formData.status] || 'info'" size="small">
                {{ statusLabel(formData.status) }}
              </el-tag>
              <el-tag v-if="adjustmentType" :type="adjustmentType === 'split' ? 'warning' : 'success'" size="small" style="margin-left: 4px">
                {{ adjustmentType === 'split' ? t('asset.adjustment.split') : t('asset.adjustment.merge') }}
              </el-tag>
            </div>
            <div class="header-actions">
              <el-button v-if="isEditing && !isView" type="primary" @click="handleSave">{{ t('asset.adjustment.save') }}</el-button>
              <el-button v-if="isEditing && formData.status === 'DRAFT'" type="success" @click="handleSubmitOrder">{{ t('asset.adjustment.submit') }}</el-button>
              <el-button v-if="isView && formData.status === 'DRAFT'" type="primary" @click="isView = false">{{ t('asset.adjustment.edit') }}</el-button>
              <el-button v-if="isView && formData.status === 'PENDING'" type="success" @click="handleApprove(formData)">{{ t('asset.adjustment.approve') }}</el-button>
              <el-button v-if="isView && formData.status === 'PENDING'" type="warning" @click="handleReject(formData)">{{ t('asset.adjustment.reject') }}</el-button>
              <el-button v-if="isView && ['DRAFT','PENDING'].includes(formData.status)" type="info" @click="handleCancel(formData)">{{ t('asset.adjustment.cancel') }}</el-button>
            </div>
          </div>
        </template>

        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">
          <SplitFormContent v-if="adjustmentType === 'split'" :form-data="formData" :is-view="isView" />
          <MergeFormContent v-if="adjustmentType === 'merge'" :form-data="formData" :source-assets="mergeSourceAssets" :is-view="isView" @add-asset="handleAddMergeAsset" @remove-asset="handleRemoveMergeAsset" />

          <h4 class="section-title">{{ t('asset.adjustment.otherInfo') }}</h4>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item :label="t('asset.adjustment.effectiveDate')" prop="effectiveDate">
                <el-date-picker v-model="formData.effectiveDate" type="date" value-format="YYYY-MM-DD" :teleported="false" style="width: 100%" :disabled="isView" />
              </el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item :label="t('asset.adjustment.reason')" prop="reason">
                <el-input v-model="formData.reason" :disabled="isView" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </el-card>
    </div>
  </div>
</template>
```

**Script 逻辑**（核心部分）：

```javascript
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdjustmentTable from './components/AdjustmentTable.vue'
import SplitFormContent from './components/SplitFormContent.vue'
import MergeFormContent from './components/MergeFormContent.vue'
import {
  getSplitOrderPage, getSplitOrderDetail, createSplitOrder, updateSplitOrder,
  submitSplitOrder, approveSplitOrder, rejectSplitOrder, cancelSplitOrder, deleteSplitOrder
} from '@/api/asset/splitOrder'
import {
  getMergeOrderPage, getMergeOrderDetail, createMergeOrder, updateMergeOrder,
  submitMergeOrder, approveMergeOrder, rejectMergeOrder, cancelMergeOrder, deleteMergeOrder
} from '@/api/asset/mergeOrder'

const { t } = useI18n()

// 列表状态
const showForm = ref(false)
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const selectedRows = ref([])
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  adjustmentType: '',
  status: ''
})

// 表单状态
const isView = ref(false)
const isEditing = ref(false)
const adjustmentType = ref('split') // 'split' or 'merge'
const formRef = ref(null)
const formData = reactive({
  id: null,
  orderNo: '',
  status: 'DRAFT',
  sourceAssetType: 'SHOP',
  sourceAssetId: null,
  buildingId: null,
  floorId: null,
  splitMethod: 'FORM',
  effectiveDate: '',
  reason: '',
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
const formRules = {
  effectiveDate: [{ required: true, message: t('common.required'), trigger: 'change' }],
  sourceAssetType: [{ required: true, message: t('common.required'), trigger: 'change' }],
  sourceAssetId: [{ required: true, message: t('common.required'), trigger: 'blur' }]
}
const statusTypeMap = { DRAFT: 'info', PENDING: 'warning', APPROVED: 'success', EFFECTIVE: '', CANCELLED: 'danger' }

function statusLabel(status) { /* same pattern as AdjustmentTable */ }

// ===== 列表操作 =====
async function loadData() {
  loading.value = true
  try {
    const type = queryParams.adjustmentType
    let allData = []
    if (!type || type === 'split') {
      const splitRes = await getSplitOrderPage({ ...queryParams, adjustmentType: undefined })
      if (splitRes.code === 200) {
        allData = allData.concat((splitRes.data?.records || []).map(r => ({ ...r, adjustmentType: 'split' })))
      }
    }
    if (!type || type === 'merge') {
      const mergeRes = await getMergeOrderPage({ ...queryParams, adjustmentType: undefined })
      if (mergeRes.code === 200) {
        allData = allData.concat((mergeRes.data?.records || []).map(r => ({ ...r, adjustmentType: 'merge' })))
      }
    }
    // 按创建时间排序
    allData.sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
    tableData.value = allData
    total.value = allData.length // 简化分页，后续可优化
  } catch (e) {
    console.error('Load adjustment data failed', e)
  } finally {
    loading.value = false
  }
}

function handleSearch() { queryParams.pageNum = 1; loadData() }
function handleReset() { queryParams.adjustmentType = ''; queryParams.status = ''; queryParams.pageNum = 1; loadData() }
function handleSelectionChange(rows) { selectedRows.value = rows }

// ===== 表单操作 =====
function handleAdd(type) {
  adjustmentType.value = type
  isView.value = false
  isEditing.value = true
  Object.assign(formData, { id: null, orderNo: '', status: 'DRAFT', sourceAssetType: 'SHOP', sourceAssetId: null, buildingId: null, floorId: null, splitMethod: 'FORM', effectiveDate: '', reason: '', items: [{ newCode: '', newName: '', newArea: 0 }, { newCode: '', newName: '', newArea: 0 }], sourceAssetIds: [], isAdjacent: 0, targetCode: '', targetName: '', targetArea: 0 })
  mergeSourceAssets.value = []
  showForm.value = true
}

async function handleView(row) {
  adjustmentType.value = row.adjustmentType
  isView.value = true
  isEditing.value = true
  await loadFormData(row.id, row.adjustmentType)
  showForm.value = true
}

async function handleEdit(row) {
  adjustmentType.value = row.adjustmentType
  isView.value = false
  isEditing.value = true
  await loadFormData(row.id, row.adjustmentType)
  showForm.value = true
}

async function loadFormData(id, type) {
  const res = type === 'split' ? await getSplitOrderDetail(id) : await getMergeOrderDetail(id)
  if (res.code === 200 && res.data) {
    const d = res.data
    Object.assign(formData, {
      id: d.id, orderNo: d.orderNo, status: d.status,
      sourceAssetType: d.sourceAssetType, sourceAssetId: d.sourceAssetId,
      buildingId: d.buildingId, floorId: d.floorId,
      effectiveDate: d.effectiveDate, reason: d.reason,
      splitMethod: d.splitMethod || 'FORM',
      items: d.items || [],
      sourceAssetIds: (d.items || []).map(i => i.sourceAssetId).filter(Boolean),
      isAdjacent: d.isAdjacent, targetCode: d.targetCode, targetName: d.targetName, targetArea: d.targetArea
    })
    if (type === 'merge' && d.items) {
      mergeSourceAssets.value = d.items.map(i => ({ id: i.sourceAssetId, code: i.sourceAssetCode, name: i.sourceAssetName, area: i.sourceAssetArea }))
    }
  }
}

function handleBack() { showForm.value = false; loadData() }

async function handleSave() {
  try { await formRef.value?.validate() } catch { return }
  try {
    if (adjustmentType.value === 'split') {
      const payload = { ...formData, items: formData.items.map((item, idx) => ({ newCode: item.newCode, newName: item.newName, newArea: item.newArea, sortOrder: idx + 1 })) }
      const res = formData.id ? await updateSplitOrder(payload) : await createSplitOrder(payload)
      if (res.code === 200) { ElMessage.success(t('asset.adjustment.saveSuccess')); if (res.data?.id) formData.id = res.data.id; formData.orderNo = formData.orderNo || res.data?.orderNo; formData.status = formData.status || 'DRAFT' }
      else throw new Error(res.message)
    } else {
      const payload = { ...formData, sourceAssetIds: formData.sourceAssetIds }
      const res = formData.id ? await updateMergeOrder(payload) : await createMergeOrder(payload)
      if (res.code === 200) { ElMessage.success(t('asset.adjustment.saveSuccess')); if (res.data?.id) formData.id = res.data.id; formData.orderNo = formData.orderNo || res.data?.orderNo; formData.status = formData.status || 'DRAFT' }
      else throw new Error(res.message)
    }
  } catch (e) { ElMessage.error(e.message) }
}

// ===== 状态操作 =====
async function handleSubmitOrder(row) {
  const id = row?.id || formData.id
  const type = row?.adjustmentType || adjustmentType.value
  if (!id) return
  try {
    const res = type === 'split' ? await submitSplitOrder(id) : await submitMergeOrder(id)
    if (res.code === 200) { ElMessage.success(t('asset.adjustment.submitSuccess')); if (showForm.value) { formData.status = 'PENDING' } else { loadData() } }
    else throw new Error(res.message)
  } catch (e) { ElMessage.error(e.message) }
}

async function handleApprove(row) {
  const id = row?.id || formData.id
  const type = row?.adjustmentType || adjustmentType.value
  if (!id) return
  try {
    const res = type === 'split' ? await approveSplitOrder(id, '') : await approveMergeOrder(id, '')
    if (res.code === 200) { ElMessage.success(t('asset.adjustment.approveSuccess')); if (showForm.value) { formData.status = 'APPROVED' } else { loadData() } }
    else throw new Error(res.message)
  } catch (e) { ElMessage.error(e.message) }
}

async function handleReject(row) {
  const id = row?.id || formData.id
  const type = row?.adjustmentType || adjustmentType.value
  if (!id) return
  try {
    const { value } = await ElMessageBox.prompt(t('asset.adjustment.rejectReason'), t('asset.adjustment.reject'), { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel') })
    const res = type === 'split' ? await rejectSplitOrder(id, value) : await rejectMergeOrder(id, value)
    if (res.code === 200) { ElMessage.success(t('asset.adjustment.rejectSuccess')); if (showForm.value) { formData.status = 'DRAFT' } else { loadData() } }
    else throw new Error(res.message)
  } catch (e) { if (e !== 'cancel') ElMessage.error(e.message) }
}

async function handleCancel(row) {
  const id = row?.id || formData.id
  const type = row?.adjustmentType || adjustmentType.value
  if (!id) return
  try {
    await ElMessageBox.confirm(t('asset.adjustment.confirmCancel'), t('common.confirm'), { type: 'warning' })
    const res = type === 'split' ? await cancelSplitOrder(id) : await cancelMergeOrder(id)
    if (res.code === 200) { ElMessage.success(t('asset.adjustment.cancelSuccess')); if (showForm.value) { formData.status = 'CANCELLED' } else { loadData() } }
    else throw new Error(res.message)
  } catch (e) { if (e !== 'cancel') ElMessage.error(e.message) }
}

async function handleDelete(row) {
  const id = row?.id
  const type = row?.adjustmentType
  if (!id) return
  try {
    await ElMessageBox.confirm(t('asset.adjustment.confirmDelete'), t('common.confirm'), { type: 'warning' })
    const res = type === 'split' ? await deleteSplitOrder(id) : await deleteMergeOrder(id)
    if (res.code === 200) { ElMessage.success(t('asset.adjustment.deleteSuccess')); loadData() }
    else throw new Error(res.message)
  } catch (e) { if (e !== 'cancel') ElMessage.error(e.message) }
}

async function handleBatchDelete() {
  const draftRows = selectedRows.value.filter(r => r.status === 'DRAFT')
  if (!draftRows.length) return
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${draftRows.length} 条草稿记录？`, t('common.confirm'), { type: 'warning' })
    for (const row of draftRows) {
      const api = row.adjustmentType === 'split' ? deleteSplitOrder : deleteMergeOrder
      await api(row.id)
    }
    ElMessage.success(t('asset.adjustment.deleteSuccess'))
    loadData()
  } catch (e) { if (e !== 'cancel') ElMessage.error(e.message) }
}

function handleAddMergeAsset() { /* 打开资产选择弹窗或手动输入 */ }
function handleRemoveMergeAsset(index) { formData.sourceAssetIds.splice(index, 1); mergeSourceAssets.value.splice(index, 1) }

onMounted(() => { loadData() })
```

**样式**：
```scss
<style scoped lang="scss">
.asset-adjustment-page { display: flex; flex-direction: column; height: 100%; padding: 16px; overflow: hidden; }
.filter-section { padding: 12px 16px; background: var(--bg-card, #fff); border-radius: 4px; margin-bottom: 12px; }
.toolbar-section { padding: 8px 0; display: flex; gap: 8px; }
.list-view { display: flex; flex-direction: column; height: 100%; overflow: hidden; }
.pagination-section { display: flex; justify-content: flex-end; padding: 12px 0; }
.form-view { height: 100%; overflow-y: auto; }
.form-header { display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 8px; }
.order-no { font-weight: 600; font-size: 15px; color: var(--text-primary, #303133); }
.section-title { margin: 16px 0 8px; font-size: 14px; font-weight: 600; color: var(--text-primary, #303133); }
</style>
```

- [ ] **Step 2: 验证编译**

Run: `cd frontend && npx vite build --mode development 2>&1 | tail -3`
Expected: `✓ built in`

---

### Task 6: 注册菜单（数据库）

**Files:** 数据库 `sys_menu` 表

- [ ] **Step 1: 查询现有菜单结构确定 parent_id 和 order_num**

Run: `python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT id, menu_name, parent_id, order_num, path, component FROM sys_menu WHERE parent_id = 10 ORDER BY order_num"`

- [ ] **Step 2: 插入菜单记录**

根据 Step 1 的结果，确定 parent_id（应为 10=资产管理）和 order_num（应在现有菜单之后），插入：

```sql
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, status, visible, perms, icon)
VALUES ('资产调整', 10, 30, 'adjustment', 'asset/adjustment/index', 'C', 1, 1, 'asset:adjustment:list', 'GitBranch');
```

注意：此 SQL 需要用户确认后通过数据库管理工具或后端接口执行，mysql-query 技能只允许 SELECT。

---

### Task 7: 更新溯源弹窗支持跳转

**Files:**
- Modify: `frontend/src/views/asset/components/AssetLineageTree.vue`

- [ ] **Step 1: 在树节点中添加单号跳转链接**

在 AssetLineageTree.vue 的 el-tree template 中，给有 orderId 的节点添加可点击的单号链接：

```vue
<!-- 在 tree-node 中添加 -->
<el-link v-if="data.orderId" type="primary" :underline="false" style="margin-left: 4px; font-size: 12px"
  @click.stop="goToAdjustment(data)">
  {{ data.orderNo || data.orderId }}
</el-link>
```

添加跳转方法：

```javascript
import { useRouter } from 'vue-router'
const router = useRouter()

function goToAdjustment(data) {
  router.push({ path: '/asset/adjustment', query: { id: data.orderId, type: data.changeType?.toLowerCase() || 'split' } })
}
```

- [ ] **Step 2: 在 index.vue 中支持 URL 参数自动打开详情**

在 Task 5 的 `onMounted` 中增加：

```javascript
import { useRoute } from 'vue-router'
const route = useRoute()

onMounted(() => {
  loadData()
  // 支持从溯源弹窗跳转直接打开详情
  if (route.query.id && route.query.type) {
    handleView({ id: route.query.id, adjustmentType: route.query.type })
  }
})
```

- [ ] **Step 3: 验证编译**

---

### Task 8: 前端编译验证 + 最终提交

- [ ] **Step 1: 全量编译验证**

Run: `cd frontend && npx vite build --mode development 2>&1 | tail -5`
Expected: `✓ built in`

- [ ] **Step 2: 清理旧代码中不必要的引用**

检查 `AssetVisualPanel.vue` 中是否有 SplitMergeOrderList 的引用需要调整（不删除原有组件，仅确保新页面独立可用）。

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/asset/adjustment/ frontend/src/locales/ frontend/src/views/asset/components/AssetLineageTree.vue docs/
git commit -m "feat(asset): add asset adjustment management page with list+form pattern"
```
