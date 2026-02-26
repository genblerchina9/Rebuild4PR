<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.policy.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.negotiation.contentPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.intention.merchant')" prop="merchantId">
        <el-select v-model="queryParams.merchantId" :placeholder="t('common.all')" clearable filterable style="width: 150px">
          <el-option v-for="m in merchantOptions" :key="m.id" :label="m.merchantName" :value="m.id" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.negotiation.brand')" prop="brandId">
        <el-select v-model="queryParams.brandId" :placeholder="t('common.all')" clearable filterable style="width: 150px">
          <el-option v-for="b in brandOptions" :key="b.id" :label="b.brandName" :value="b.id" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.negotiation.method')" prop="negotiationType">
        <el-select v-model="queryParams.negotiationType" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.negotiation.result')" prop="result">
        <el-select v-model="queryParams.result" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
        <el-button :icon="Refresh" @click="resetQuery">{{ t('common.reset') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain :icon="Plus" @click="handleAdd" v-hasPermi="['merchant:negotiation:add']">{{ t('common.add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain :icon="Delete" :disabled="multiple" @click="handleBatchDelete" v-hasPermi="['merchant:negotiation:remove']">{{ t('common.delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button :icon="showSearch ? 'View' : 'Hide'" @click="showSearch = !showSearch">{{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="negotiationList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="t('merchant.intention.merchant')" align="center" prop="merchantName" min-width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.brand')" align="center" prop="brandName" min-width="100" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.shop')" align="center" prop="assetName" min-width="100" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.method')" align="center" prop="negotiationType" width="100" sortable>
        <template #default="scope">
          <el-tag size="small">{{ getTypeLabel(scope.row.negotiationType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.date')" align="center" width="170">
        <template #default="scope">
          {{ formatDateTime(scope.row.negotiationDate) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.content')" align="left" prop="negotiationContent" min-width="200" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.result')" align="center" width="100" sortable>
        <template #default="scope">
          <el-tag :type="getResultTagType(scope.row.result)" size="small">{{ getResultLabel(scope.row.result) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.successRate')" align="center" width="80" sortable>
        <template #default="scope">
          {{ scope.row.probability != null ? scope.row.probability + '%' : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.responsible')" align="center" prop="negotiator" width="100" sortable show-overflow-tooltip />
      <el-table-column :label="t('common.status')" align="center" width="80" sortable>
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? t('common.enable') : t('common.disable') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['merchant:negotiation:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="hasAnyPermission(['merchant:negotiation:edit'])">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="createIntention" v-if="!scope.row.intentionId && hasAnyPermission(['merchant:intention:add'])">
                    <Icon name="FileText" :size="14" style="margin-right: 6px; color: var(--success);" />
                    {{ t('merchant.negotiation.createIntention') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="hasAnyPermission(['merchant:negotiation:remove'])">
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

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 添加或修改洽谈对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogOpen" width="700px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.intention.merchant')" prop="merchantId">
              <el-select v-model="form.merchantId" :placeholder="t('merchant.negotiation.selectMerchant')" filterable clearable style="width: 100%" :loading="loadingMerchants" :teleported="false">
                <el-option v-for="m in merchantOptions" :key="m.id" :label="m.merchantName" :value="m.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.brand')">
              <el-select v-model="form.brandId" :placeholder="t('common.selectPlaceholder')" filterable clearable style="width: 100%" :loading="loadingBrands" :teleported="false">
                <el-option v-for="brand in brandOptions" :key="brand.id" :label="brand.brandName" :value="brand.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.shop')">
              <el-select v-model="form.assetIds" :placeholder="t('merchant.negotiation.shopPlaceholder')" filterable clearable multiple collapse-tags collapse-tags-tooltip style="width: 100%" :loading="loadingShops" :teleported="false">
                <el-option v-for="shop in shopOptions" :key="shop.id" :label="shop.shopName" :value="shop.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.method')" prop="negotiationType">
              <el-select v-model="form.negotiationType" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.date')" prop="negotiationDate">
              <el-date-picker v-model="form.negotiationDate" type="datetime" :placeholder="t('merchant.negotiation.selectDate')" style="width: 100%" value-format="YYYY-MM-DDTHH:mm:ss" :teleported="false" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.location')" prop="location">
              <el-input v-model="form.location" :placeholder="t('merchant.negotiation.locationPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.responsible')" prop="negotiator">
              <el-input v-model="form.negotiator" :placeholder="t('merchant.negotiation.responsiblePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.participants')" prop="participants">
              <el-input v-model="form.participants" :placeholder="t('merchant.negotiation.participantsPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.negotiation.content')" prop="negotiationContent">
              <el-input v-model="form.negotiationContent" type="textarea" :rows="3" :placeholder="t('merchant.negotiation.contentPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.negotiation.merchantDemand')" prop="merchantRequirements">
              <el-input v-model="form.merchantRequirements" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.merchantDemandPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.negotiation.ourProposal')" prop="proposedSolution">
              <el-input v-model="form.proposedSolution" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.ourProposalPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.negotiation.nextPlan')" prop="nextSteps">
              <el-input v-model="form.nextSteps" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.nextPlanPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="8">
            <el-form-item :label="t('merchant.negotiation.result')" prop="result">
              <el-select v-model="form.result" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.negotiation.successRate')" prop="probability">
              <el-input-number v-model="form.probability" :min="0" :max="100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.negotiation.followUpDate')" prop="followUpDate">
              <el-date-picker v-model="form.followUpDate" type="date" :placeholder="t('merchant.negotiation.selectDate')" style="width: 100%" value-format="YYYY-MM-DD" :teleported="false" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('common.remark')" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.remarkPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
        <el-button @click="dialogOpen = false">{{ t('common.cancel') }}</el-button>
      </template>
    </el-dialog>

    <!-- 从洽谈创建意向弹窗 -->
    <IntentionFormDialog
      v-model="intentionDialogVisible"
      :shop-list="currentNegotiationShopList"
      :negotiation-data="currentNegotiationData"
      @success="handleIntentionCreated"
    />

    <!-- 洽谈详情对话框 -->
    <el-dialog :title="t('merchant.negotiation.negotiationDetail')" v-model="detailOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('merchant.intention.merchant')">{{ detailData.merchantName || detailData.merchantId || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.brand')">{{ detailData.brandName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.shop')">{{ detailData.assetName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.method')">{{ getTypeLabel(detailData.negotiationType) }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.date')">{{ formatDateTime(detailData.negotiationDate) }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.location')">{{ detailData.location || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.responsible')">{{ detailData.negotiator || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.participants')">{{ detailData.participants || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.content')" :span="2">
          <div class="text-content">{{ detailData.negotiationContent || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.merchantDemand')" :span="2">
          <div class="text-content">{{ detailData.merchantRequirements || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.ourProposal')" :span="2">
          <div class="text-content">{{ detailData.proposedSolution || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.nextPlan')" :span="2">
          <div class="text-content">{{ detailData.nextSteps || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.result')">
          <el-tag :type="getResultTagType(detailData.result)" size="small">{{ getResultLabel(detailData.result) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.successRate')">{{ detailData.probability != null ? detailData.probability + '%' : '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('merchant.negotiation.followUpDate')">{{ detailData.followUpDate || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.status')">
          <el-tag :type="detailData.status === 1 ? 'success' : 'danger'" size="small">{{ detailData.status === 1 ? t('common.enable') : t('common.disable') }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detailData.createTime) }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.remark')">{{ detailData.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantNegotiation">
import { ref, reactive, computed, toRefs } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Delete } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { hasAnyPermission } from '@/utils/auth'
import {
  getNegotiationPage, getNegotiationById,
  createNegotiation, updateNegotiation,
  deleteNegotiation, updateNegotiationStatus
} from '@/api/merchant/negotiation'
import { getMerchantList } from '@/api/merchant/info'
import { getShopsWithPolicy } from '@/api/asset/shop'
import IntentionFormDialog from '@/views/merchant/intention/components/IntentionFormDialog.vue'

const { t } = useI18n()
const route = useRoute()
const formRef = ref(null)
const queryFormRef = ref(null)

const negotiationList = ref([])
const dialogOpen = ref(false)
const detailOpen = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const loadingBrands = ref(false)
const brandOptions = ref([])
const loadingMerchants = ref(false)
const merchantOptions = ref([])
const loadingShops = ref(false)
const shopOptions = ref([])
const intentionDialogVisible = ref(false)
const currentNegotiationData = ref(null)
const currentNegotiationShopList = ref([])

const loadBrands = async () => {
  loadingBrands.value = true
  try {
    const { default: request } = await import('@/utils/request')
    const res = await request({ url: '/merchant/brand/scene/NEGOTIATION', method: 'get' })
    brandOptions.value = res.data || []
  } catch (e) {
    brandOptions.value = []
  } finally {
    loadingBrands.value = false
  }
}

const loadMerchants = async () => {
  loadingMerchants.value = true
  try {
    const res = await getMerchantList()
    merchantOptions.value = res.data || []
  } catch (e) {
    merchantOptions.value = []
  } finally {
    loadingMerchants.value = false
  }
}

const loadShops = async () => {
  loadingShops.value = true
  try {
    const res = await getShopsWithPolicy()
    shopOptions.value = res.data || []
  } catch (e) {
    shopOptions.value = []
  } finally {
    loadingShops.value = false
  }
}
const total = ref(0)
const dialogTitle = ref('')
const detailData = ref({})

// 洽谈方式选项
const typeOptions = computed(() => [
  { label: t('merchant.negotiation.methodVisit'), value: 'VISIT' },
  { label: t('merchant.negotiation.methodPhone'), value: 'PHONE' },
  { label: t('merchant.negotiation.methodOnline'), value: 'ONLINE' }
])

// 洽谈结果选项
const resultOptions = computed(() => [
  { label: t('merchant.negotiation.resultContinue'), value: 'CONTINUE' },
  { label: t('merchant.negotiation.resultNegotiating'), value: 'NEGOTIATE' },
  { label: t('merchant.negotiation.resultSigned'), value: 'SIGN' },
  { label: t('merchant.negotiation.resultTerminated'), value: 'TERMINATE' }
])

const getTypeLabel = (val) => {
  const item = typeOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getResultLabel = (val) => {
  const item = resultOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getResultTagType = (val) => {
  const map = { CONTINUE: 'warning', NEGOTIATE: '', SIGN: 'success', TERMINATE: 'danger' }
  return map[val] || 'info'
}

const initFormData = () => ({
  id: null,
  merchantId: null,
  brandId: null,
  assetIds: [],
  negotiationType: 'VISIT',
  negotiationDate: null,
  location: null,
  participants: null,
  negotiationContent: null,
  merchantRequirements: null,
  proposedSolution: null,
  nextSteps: null,
  result: 'CONTINUE',
  probability: 0,
  negotiator: null,
  followUpDate: null,
  sortOrder: 0,
  status: 1,
  remark: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    merchantId: null,
    brandId: null,
    negotiationType: null,
    result: null,
    assetId: null
  },
  rules: {
    merchantId: [{ required: true, message: () => t('merchant.negotiation.merchantRequired'), trigger: 'change' }],
    negotiationType: [{ required: true, message: () => t('merchant.negotiation.methodRequired'), trigger: 'change' }]
  }
})

const { queryParams, form, rules } = toRefs(data)

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const mi = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${mi}`
}

function getList() {
  loading.value = true
  getNegotiationPage(queryParams.value).then(response => {
    negotiationList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
  }).catch(() => {}).finally(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value = { page: 1, size: 10, keyword: null, merchantId: null, brandId: null, negotiationType: null, result: null }
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function handleAdd() {
  form.value = initFormData()
  dialogOpen.value = true
  dialogTitle.value = t('merchant.negotiation.addNegotiation')
}

function handleView(row) {
  getNegotiationById(row.id).then(response => {
    detailData.value = response.data || {}
    detailOpen.value = true
  })
}

function handleUpdate(row) {
  getNegotiationById(row.id).then(response => {
    const data = response.data || {}
    // 编辑时把 assetId 转为 assetIds 数组供多选组件使用
    data.assetIds = data.assetId ? [data.assetId] : []
    form.value = data
    dialogOpen.value = true
    dialogTitle.value = t('merchant.negotiation.editNegotiation')
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    if (form.value.id != null) {
      // 编辑模式：取第一个铺位作为 assetId
      const editData = { ...form.value }
      editData.assetId = editData.assetIds?.[0] || null
      delete editData.assetIds
      updateNegotiation(editData).then(() => {
        ElMessage.success(t('merchant.common.editSuccess'))
        dialogOpen.value = false
        getList()
      })
    } else {
      // 新增模式：为每个铺位创建一条洽谈记录
      const assetIds = form.value.assetIds || []
      const baseData = { ...form.value }
      delete baseData.assetIds

      if (assetIds.length === 0) {
        // 无铺位，创建一条不关联铺位的记录
        createNegotiation({ ...baseData, assetId: null }).then(() => {
          ElMessage.success(t('merchant.common.addSuccess'))
          dialogOpen.value = false
          getList()
        })
      } else {
        // 多铺位，逐个创建
        Promise.all(assetIds.map(assetId => createNegotiation({ ...baseData, assetId }))).then(() => {
          ElMessage.success(assetIds.length > 1
            ? t('merchant.negotiation.batchCreateSuccess', { count: assetIds.length })
            : t('merchant.common.addSuccess'))
          dialogOpen.value = false
          getList()
        }).catch(() => {
          ElMessage.error(t('merchant.negotiation.addFailed'))
        })
      }
    }
  })
}

function handleCommand(command, row) {
  if (command === 'edit') {
    handleUpdate(row)
  } else if (command === 'delete') {
    handleDelete(row)
  } else if (command === 'createIntention') {
    handleCreateIntentionFromNeg(row)
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(t('merchant.negotiation.deleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return deleteNegotiation(row.id)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch((err) => {
    if (err !== 'cancel' && err !== 'close') {
      console.error('Delete failed:', err)
    }
  })
}

function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning(t('merchant.common.selectDataFirst'))
    return
  }
  ElMessageBox.confirm(t('merchant.negotiation.batchDeleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return Promise.all(ids.value.map(id => deleteNegotiation(id)))
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch((err) => {
    if (err !== 'cancel' && err !== 'close') {
      console.error('Batch delete failed:', err)
    }
  })
}

function handleCreateIntentionFromNeg(row) {
  currentNegotiationData.value = {
    id: row.id,
    merchantId: row.merchantId,
    merchantName: row.merchantName,
    brandId: row.brandId,
    brandName: row.brandName,
    assetId: row.assetId
  }
  // 构造简单铺位对象用于独立模式
  if (row.assetId) {
    currentNegotiationShopList.value = [{ id: row.assetId, shopName: row.assetName || row.assetId }]
  } else {
    currentNegotiationShopList.value = []
  }
  intentionDialogVisible.value = true
}

function handleIntentionCreated() {
  currentNegotiationData.value = null
  intentionDialogVisible.value = false
  getList()
}

// 从工作台跳转时，预设铺位过滤条件
if (route.query.assetId) {
  queryParams.value.assetId = route.query.assetId
}

// 初始化
getList()
loadBrands()
loadMerchants()
loadShops()
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
.text-content {
  white-space: pre-wrap;
  line-height: 1.6;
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
