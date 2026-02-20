<template>
  <div class="app-container">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--warning">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statPendingReview') }}</div>
              <div class="stat-card__value">{{ statistics.applied || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <Clock style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--primary">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statInProgress') }}</div>
              <div class="stat-card__value">{{ statistics.inProgress || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <Building2 style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--success">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statPendingAcceptance') }}</div>
              <div class="stat-card__value">{{ statistics.completed || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <ClipboardCheck style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--accepted">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statCompleted') }}</div>
              <div class="stat-card__value">{{ statistics.accepted || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <CheckCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('operation.renovation.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('operation.renovation.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('operation.renovation.renovationStatus')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <Search class="el-icon--left" />{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <RefreshCw class="el-icon--left" />{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          @click="handleAdd"
          v-hasPermi="['operation:renovation:add']"
        ><Plus class="el-icon--left" />{{ t('operation.renovation.newApplication') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('operation.renovation.hideSearch') : t('operation.renovation.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="renovationList" border stripe>
      <el-table-column :label="t('operation.renovation.shopName')" align="center" prop="shopName" min-width="120" sortable>
        <template #default="scope">
          <span>{{ scope.row.shopName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.merchantName')" align="center" prop="merchantName" min-width="120" sortable>
        <template #default="scope">
          <span>{{ scope.row.merchantName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.brandName')" align="center" prop="brandName" min-width="120" sortable>
        <template #default="scope">
          <span>{{ scope.row.brandName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.contractNo')" align="center" prop="contractNo" min-width="140" sortable>
        <template #default="scope">
          <span>{{ scope.row.contractNo || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.applyDate')" align="center" prop="applyDate" width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('operation.renovation.plannedConstructionPeriod')" align="center" min-width="200">
        <template #default="scope">
          <span v-if="scope.row.plannedStartDate && scope.row.plannedEndDate">
            {{ scope.row.plannedStartDate }} ~ {{ scope.row.plannedEndDate }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.status')" align="center" prop="status" width="110" sortable>
        <template #default="scope">
          <el-tag
            v-if="scope.row.status"
            :type="getStatusTagType(scope.row.status)"
            :effect="scope.row.status === 'ACCEPTED' ? 'dark' : 'light'"
            size="small"
          >
            {{ getStatusLabel(scope.row.status) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" align="center" prop="createTime" width="170" sortable>
        <template #default="scope">
          <span>{{ formatDateTime(scope.row.createTime) || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['operation:renovation:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    v-if="scope.row.status === 'APPLIED'"
                    command="edit"
                    v-hasPermi="['operation:renovation:edit']"
                  >
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'APPLIED'"
                    command="permit"
                    v-hasPermi="['operation:renovation:edit']"
                  >
                    <Icon name="ShieldCheck" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('operation.renovation.permit') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'PERMITTED'"
                    command="start"
                    v-hasPermi="['operation:renovation:edit']"
                  >
                    <Icon name="Play" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('operation.renovation.startConstruction') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'IN_PROGRESS'"
                    command="complete"
                    v-hasPermi="['operation:renovation:edit']"
                  >
                    <Icon name="CheckCircle" :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                    {{ t('operation.renovation.complete') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'COMPLETED'"
                    command="accept"
                    v-hasPermi="['operation:renovation:edit']"
                  >
                    <Icon name="ClipboardCheck" :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                    {{ t('operation.renovation.accept') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'APPLIED'"
                    command="delete"
                    divided
                    v-hasPermi="['operation:renovation:remove']"
                  >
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

    <!-- 新建/编辑申请对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogOpen" width="600px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item :label="t('operation.renovation.shop')" prop="shopId">
          <el-select
            v-model="form.shopId"
            :placeholder="t('operation.renovation.shopPlaceholder')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
            @change="handleShopChange"
          >
            <el-option
              v-for="item in shopOptions"
              :key="item.id"
              :label="item.shopName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.relatedContract')" prop="contractId">
          <el-select
            v-model="form.contractId"
            :placeholder="t('operation.renovation.contractPlaceholder')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
          >
            <el-option
              v-for="item in contractOptions"
              :key="item.id"
              :label="item.contractNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.merchant')" prop="merchantId">
          <el-select
            v-model="form.merchantId"
            :placeholder="t('operation.renovation.merchantAutoFill')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
          >
            <el-option
              v-for="item in merchantOptions"
              :key="item.id"
              :label="item.merchantName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.brand')" prop="brandId">
          <el-select
            v-model="form.brandId"
            :placeholder="t('operation.renovation.merchantAutoFill')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
          >
            <el-option
              v-for="item in brandOptions"
              :key="item.id"
              :label="item.brandName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.plannedDateRange')" prop="plannedDateRange">
          <el-date-picker
            v-model="plannedDateRange"
            type="daterange"
            :range-separator="t('operation.renovation.dateTo')"
            :start-placeholder="t('operation.renovation.plannedStartPlaceholder')"
            :end-placeholder="t('operation.renovation.plannedEndPlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :teleported="false"
            @change="handleDateRangeChange"
          />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.renovationDescription')" prop="renovationDescription">
          <el-input
            v-model="form.renovationDescription"
            type="textarea"
            :rows="4"
            :placeholder="t('operation.renovation.renovationDescriptionPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancelForm">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 详情对话框 -->
    <el-dialog :title="t('operation.renovation.detailTitle')" v-model="detailOpen" width="700px" append-to-body>
      <!-- 流程时间线 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('operation.renovation.processProgress') }}</h4>
        <el-timeline>
          <el-timeline-item
            :type="getTimelineNodeType('APPLIED', detailData.status)"
            :hollow="!isNodeReached('APPLIED', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodeApply') }}</div>
              <div class="timeline-node__info" v-if="detailData.applyDate">
                <span>{{ detailData.applyDate }}</span>
                <span v-if="detailData.applyBy" class="timeline-node__user"> - {{ detailData.applyBy }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('PERMITTED', detailData.status)"
            :hollow="!isNodeReached('PERMITTED', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodePermit') }}</div>
              <div class="timeline-node__info" v-if="detailData.permitDate">
                <span>{{ detailData.permitDate }}</span>
                <span v-if="detailData.permitBy" class="timeline-node__user"> - {{ detailData.permitBy }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('IN_PROGRESS', detailData.status)"
            :hollow="!isNodeReached('IN_PROGRESS', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodeConstruction') }}</div>
              <div class="timeline-node__info" v-if="detailData.startDate">
                <span>{{ detailData.startDate }}</span>
                <span v-if="detailData.startBy" class="timeline-node__user"> - {{ detailData.startBy }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('COMPLETED', detailData.status)"
            :hollow="!isNodeReached('COMPLETED', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodeComplete') }}</div>
              <div class="timeline-node__info" v-if="detailData.completeDate">
                <span>{{ detailData.completeDate }}</span>
                <span v-if="detailData.completeBy" class="timeline-node__user"> - {{ detailData.completeBy }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('ACCEPTED', detailData.status)"
            :hollow="!isNodeReached('ACCEPTED', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodeAccept') }}</div>
              <div class="timeline-node__info" v-if="detailData.acceptDate">
                <span>{{ detailData.acceptDate }}</span>
                <span v-if="detailData.acceptBy" class="timeline-node__user"> - {{ detailData.acceptBy }}</span>
              </div>
              <div class="timeline-node__info" v-if="detailData.status === 'REJECTED'">
                <el-tag type="danger" size="small">{{ t('operation.renovation.acceptanceFailed') }}</el-tag>
                <span v-if="detailData.acceptRemark" class="timeline-node__remark">{{ detailData.acceptRemark }}</span>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 基本信息 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('operation.renovation.basicInfo') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('operation.renovation.shopName')">{{ detailData.shopName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.merchantName')">{{ detailData.merchantName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.brandName')">{{ detailData.brandName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.contractNo')">{{ detailData.contractNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.applyDate')">{{ detailData.applyDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.currentStatus')">
            <el-tag
              v-if="detailData.status"
              :type="getStatusTagType(detailData.status)"
              :effect="detailData.status === 'ACCEPTED' ? 'dark' : 'light'"
              size="small"
            >
              {{ getStatusLabel(detailData.status) }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.plannedStartDate')">{{ detailData.plannedStartDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.plannedEndDate')">{{ detailData.plannedEndDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.renovationDescription')" :span="2">{{ detailData.renovationDescription || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.acceptRemark')" :span="2" v-if="detailData.acceptRemark">{{ detailData.acceptRemark }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detailData.createTime) || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.updateTime')">{{ formatDateTime(detailData.updateTime) || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

    <!-- 验收对话框 -->
    <el-dialog :title="t('operation.renovation.acceptTitle')" v-model="acceptOpen" width="500px" append-to-body destroy-on-close>
      <el-form ref="acceptFormRef" :model="acceptForm" :rules="acceptRules" label-width="90px">
        <el-form-item :label="t('operation.renovation.acceptResult')" prop="result">
          <el-radio-group v-model="acceptForm.result">
            <el-radio value="PASSED">{{ t('operation.renovation.acceptResultPassed') }}</el-radio>
            <el-radio value="FAILED">{{ t('operation.renovation.acceptResultFailed') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.acceptRemarkLabel')" prop="remark">
          <el-input
            v-model="acceptForm.remark"
            type="textarea"
            :rows="4"
            :placeholder="t('operation.renovation.acceptRemarkPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitAccept">{{ t('common.confirm') }}</el-button>
          <el-button @click="acceptOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="OperationRenovation">
import { ref, reactive, toRefs, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getRenovationPage,
  getRenovationById,
  createRenovation,
  updateRenovation,
  permitRenovation,
  startRenovation,
  completeRenovation,
  acceptRenovation,
  deleteRenovation,
  getRenovationStatistics
} from '@/api/merchant/renovation'
import { getShopList } from '@/api/asset/shop'
import { getContractPage } from '@/api/merchant/contract'
import { getMerchantList } from '@/api/merchant/info'
import { getBrandList } from '@/api/merchant/brand'

const { t } = useI18n()

// Refs
const formRef = ref(null)
const queryFormRef = ref(null)
const acceptFormRef = ref(null)

// Data
const renovationList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const dialogOpen = ref(false)
const dialogTitle = ref('')
const detailOpen = ref(false)
const detailData = ref({})
const acceptOpen = ref(false)
const acceptingId = ref(null)
const plannedDateRange = ref(null)

// Statistics
const statistics = ref({
  applied: 0,
  inProgress: 0,
  completed: 0,
  accepted: 0
})

// Dropdown options
const shopOptions = ref([])
const contractOptions = ref([])
const merchantOptions = ref([])
const brandOptions = ref([])

// Status options
const statusOptions = computed(() => [
  { label: t('operation.renovation.statusApplied'), value: 'APPLIED', type: 'warning' },
  { label: t('operation.renovation.statusPermitted'), value: 'PERMITTED', type: 'primary' },
  { label: t('operation.renovation.statusInProgress'), value: 'IN_PROGRESS', type: '' },
  { label: t('operation.renovation.statusCompleted'), value: 'COMPLETED', type: 'success' },
  { label: t('operation.renovation.statusAccepted'), value: 'ACCEPTED', type: 'success' },
  { label: t('operation.renovation.statusRejected'), value: 'REJECTED', type: 'danger' }
])

// Status flow order for timeline
const statusOrder = ['APPLIED', 'PERMITTED', 'IN_PROGRESS', 'COMPLETED', 'ACCEPTED']

// Form
const initFormData = () => ({
  id: null,
  shopId: null,
  contractId: null,
  merchantId: null,
  brandId: null,
  plannedStartDate: null,
  plannedEndDate: null,
  renovationDescription: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    status: null
  },
  rules: {
    shopId: [
      { required: true, message: t('operation.renovation.shopRequired'), trigger: 'change' }
    ],
    contractId: [
      { required: true, message: t('operation.renovation.contractRequired'), trigger: 'change' }
    ]
  }
})

const acceptForm = ref({
  result: 'PASSED',
  remark: ''
})

const acceptRules = {
  result: [
    { required: true, message: t('operation.renovation.acceptResultRequired'), trigger: 'change' }
  ]
}

const { queryParams, form, rules } = toRefs(data)

// --- Helper functions ---

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

function getStatusLabel(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.label : status || '-'
}

function getStatusTagType(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.type : 'info'
}

function isNodeReached(nodeStatus, currentStatus) {
  if (!currentStatus) return false
  // REJECTED counts as having reached COMPLETED step
  const effective = currentStatus === 'REJECTED' ? 'COMPLETED' : currentStatus
  const nodeIdx = statusOrder.indexOf(nodeStatus)
  const currentIdx = statusOrder.indexOf(effective)
  return nodeIdx <= currentIdx
}

function getTimelineNodeType(nodeStatus, currentStatus) {
  if (!currentStatus) return 'info'
  if (currentStatus === 'REJECTED' && nodeStatus === 'ACCEPTED') return 'danger'
  if (isNodeReached(nodeStatus, currentStatus)) return 'success'
  return 'info'
}

// --- 操作列命令分发 ---

function handleCommand(cmd, row) {
  switch (cmd) {
    case 'edit':
      handleEdit(row)
      break
    case 'permit':
      handlePermit(row)
      break
    case 'start':
      handleStart(row)
      break
    case 'complete':
      handleComplete(row)
      break
    case 'accept':
      handleAccept(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
}

// --- Load dropdown options ---

function loadShopOptions() {
  getShopList().then(res => {
    shopOptions.value = res.data || []
  }).catch(() => {})
}

function loadContractOptions() {
  getContractPage({ page: 1, size: 1000 }).then(res => {
    contractOptions.value = res.data?.records || res.data || []
  }).catch(() => {})
}

function loadMerchantOptions() {
  getMerchantList().then(res => {
    merchantOptions.value = res.data || []
  }).catch(() => {})
}

function loadBrandOptions() {
  getBrandList().then(res => {
    brandOptions.value = res.data || []
  }).catch(() => {})
}

function loadStatistics() {
  getRenovationStatistics().then(res => {
    statistics.value = res.data || {}
  }).catch(() => {})
}

// --- Shop change auto-fill ---

function handleShopChange(shopId) {
  if (!shopId) {
    form.value.merchantId = null
    form.value.brandId = null
    return
  }
  const shop = shopOptions.value.find(s => s.id == shopId)
  if (shop) {
    if (shop.merchantId) form.value.merchantId = shop.merchantId
    if (shop.brandId) form.value.brandId = shop.brandId
  }
}

function handleDateRangeChange(val) {
  if (val && val.length === 2) {
    form.value.plannedStartDate = val[0]
    form.value.plannedEndDate = val[1]
  } else {
    form.value.plannedStartDate = null
    form.value.plannedEndDate = null
  }
}

// --- CRUD operations ---

function getList() {
  loading.value = true
  getRenovationPage(queryParams.value).then(response => {
    renovationList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.status = null
  queryParams.value.page = 1
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
}

function resetForm() {
  form.value = initFormData()
  plannedDateRange.value = null
  if (formRef.value) {
    formRef.value.resetFields()
  }
}

function cancelForm() {
  dialogOpen.value = false
  resetForm()
}

function handleAdd() {
  resetForm()
  dialogOpen.value = true
  dialogTitle.value = t('operation.renovation.addTitle')
}

function handleEdit(row) {
  resetForm()
  const _id = row?.id
  if (!_id) return
  getRenovationById(_id).then(response => {
    const resData = response.data || {}
    form.value = {
      id: resData.id,
      shopId: resData.shopId,
      contractId: resData.contractId,
      merchantId: resData.merchantId,
      brandId: resData.brandId,
      plannedStartDate: resData.plannedStartDate,
      plannedEndDate: resData.plannedEndDate,
      renovationDescription: resData.renovationDescription
    }
    if (resData.plannedStartDate && resData.plannedEndDate) {
      plannedDateRange.value = [resData.plannedStartDate, resData.plannedEndDate]
    }
    dialogOpen.value = true
    dialogTitle.value = t('operation.renovation.editTitle')
  })
}

function handleView(row) {
  const _id = row?.id
  if (!_id) return
  getRenovationById(_id).then(response => {
    detailData.value = response.data || {}
    detailOpen.value = true
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateRenovation(form.value).then(() => {
          ElMessage.success(t('operation.renovation.updateSuccess'))
          dialogOpen.value = false
          getList()
          loadStatistics()
        })
      } else {
        createRenovation(form.value).then(() => {
          ElMessage.success(t('operation.renovation.submitSuccess'))
          dialogOpen.value = false
          getList()
          loadStatistics()
        })
      }
    }
  })
}

function handleDelete(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.renovation.deleteConfirm'), t('operation.renovation.deleteWarning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return deleteRenovation(_id)
  }).then(() => {
    getList()
    loadStatistics()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

// --- Status transition operations ---

function handlePermit(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.renovation.permitConfirm'), t('operation.renovation.permitConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'info'
  }).then(() => {
    return permitRenovation(_id)
  }).then(() => {
    ElMessage.success(t('operation.renovation.permitSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function handleStart(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.renovation.startConfirm'), t('operation.renovation.startConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'info'
  }).then(() => {
    return startRenovation(_id)
  }).then(() => {
    ElMessage.success(t('operation.renovation.startSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function handleComplete(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.renovation.completeConfirm'), t('operation.renovation.completeConfirmTitle'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'info'
  }).then(() => {
    return completeRenovation(_id)
  }).then(() => {
    ElMessage.success(t('operation.renovation.completeSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function handleAccept(row) {
  acceptingId.value = row?.id
  acceptForm.value = {
    result: 'PASSED',
    remark: ''
  }
  acceptOpen.value = true
}

function submitAccept() {
  acceptFormRef.value.validate(valid => {
    if (valid) {
      acceptRenovation(acceptingId.value, acceptForm.value).then(() => {
        ElMessage.success(t('operation.renovation.acceptSuccess'))
        acceptOpen.value = false
        getList()
        loadStatistics()
      })
    }
  })
}

// --- Init ---

onMounted(() => {
  getList()
  loadStatistics()
  loadShopOptions()
  loadContractOptions()
  loadMerchantOptions()
  loadBrandOptions()
})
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
.dialog-footer {
  text-align: right;
}

/* 统计卡片样式 */
.stat-cards {
  margin-bottom: 20px;
}
.stat-card {
  border-radius: 8px;
}
.stat-card__content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-card__info {
  display: flex;
  flex-direction: column;
}
.stat-card__label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}
.stat-card__value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1;
}
.stat-card__icon {
  color: #c0c4cc;
}
.stat-card--warning .stat-card__value {
  color: #e6a23c;
}
.stat-card--warning .stat-card__icon {
  color: #e6a23c;
}
.stat-card--primary .stat-card__value {
  color: #409eff;
}
.stat-card--primary .stat-card__icon {
  color: #409eff;
}
.stat-card--success .stat-card__value {
  color: #67c23a;
}
.stat-card--success .stat-card__icon {
  color: #67c23a;
}
.stat-card--accepted .stat-card__value {
  color: #529b2e;
  font-weight: 800;
}
.stat-card--accepted .stat-card__icon {
  color: #529b2e;
}

/* 详情对话框样式 */
.detail-section {
  margin-bottom: 24px;
}
.detail-section__title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
.timeline-node__title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.timeline-node__info {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}
.timeline-node__user {
  color: #606266;
}
.timeline-node__remark {
  display: block;
  margin-top: 4px;
  color: #f56c6c;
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
