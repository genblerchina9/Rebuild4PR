<template>
  <div class="page-container">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--warning">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('property.workorder.statPending') }}</div>
              <div class="stat-card__value">{{ statistics.pendingCount || 0 }}</div>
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
              <div class="stat-card__label">{{ t('property.workorder.statProcessing') }}</div>
              <div class="stat-card__value">{{ statistics.processingCount || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <Hammer style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--success">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('property.workorder.statCompleted') }}</div>
              <div class="stat-card__value">{{ statistics.completedCount || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <CheckCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
          <div class="stat-card__sub">
            <span>{{ t('property.workorder.statTodayCompleted') }}: {{ statistics.todayCompleted || 0 }}</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--danger">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('property.workorder.statOverdue') }}</div>
              <div class="stat-card__value">{{ statistics.overdueCount || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <AlertTriangle style="width: 32px; height: 32px;" />
            </div>
          </div>
          <div class="stat-card__sub">
            <span>{{ t('property.workorder.statUrgent') }}: {{ statistics.urgentCount || 0 }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('property.workorder.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('property.workorder.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
          style="width: 200px"
        />
      </el-form-item>
      <el-form-item :label="t('property.workorder.orderType')" prop="orderType">
        <el-select v-model="queryParams.orderType" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option v-for="item in orderTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('property.workorder.status')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('property.workorder.priority')" prop="priority">
        <el-select v-model="queryParams.priority" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option v-for="item in priorityOptions" :key="item.value" :label="item.label" :value="item.value" />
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
        <el-button type="primary" plain @click="handleAdd" v-hasPermi="['wo:add']">
          <Plus class="el-icon--left" />{{ t('property.workorder.createOrder') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('property.workorder.hideSearch') : t('property.workorder.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="orderList" border stripe>
      <el-table-column :label="t('property.workorder.orderNo')" align="center" prop="orderNo" min-width="140" sortable show-overflow-tooltip />
      <el-table-column :label="t('property.workorder.orderTitle')" align="center" prop="title" min-width="160" show-overflow-tooltip />
      <el-table-column :label="t('property.workorder.orderType')" align="center" prop="orderType" width="90">
        <template #default="{ row }">
          <el-tag v-if="row.orderType" :type="getOrderTypeTagType(row.orderType)" size="small">
            {{ getOrderTypeLabel(row.orderType) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('property.workorder.priority')" align="center" prop="priority" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.priority" :type="getPriorityTagType(row.priority)" size="small" :effect="row.priority === 'URGENT' ? 'dark' : 'light'">
            {{ getPriorityLabel(row.priority) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.status')" align="center" prop="status" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.status" :type="getStatusTagType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('property.workorder.shopName')" align="center" prop="shopName" min-width="100" show-overflow-tooltip>
        <template #default="{ row }">{{ row.shopName || '-' }}</template>
      </el-table-column>
      <el-table-column :label="t('property.workorder.assignedName')" align="center" width="100">
        <template #default="{ row }">{{ row.assignedDeptName || '-' }}</template>
      </el-table-column>
      <el-table-column :label="t('property.workorder.deadline')" align="center" prop="deadline" width="160" sortable show-overflow-tooltip />
      <el-table-column :label="t('property.workorder.createTime')" align="center" prop="createTime" width="160" sortable show-overflow-tooltip />
      <el-table-column :label="t('common.operation')" align="center" width="130" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(row)" v-hasPermi="['wo:query']">
              {{ t('common.detail') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <!-- 派单相关 -->
                  <el-dropdown-item
                    v-if="row.status === 'PENDING' && checkPermi(['wo:assign'])"
                    command="assign"
                  >
                    <Icon name="UserPlus" :size="14" style="margin-right: 6px;" />
                    {{ t('property.workorder.assign') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="row.status === 'PENDING' && checkPermi(['wo:assign'])"
                    command="autoAssign"
                  >
                    <Icon name="Zap" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('property.workorder.autoAssign') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="row.status === 'PENDING' && checkPermi(['wo:assign'])"
                    command="putToPool"
                  >
                    <Icon name="Users" :size="14" style="margin-right: 6px;" />
                    {{ t('property.workorder.putToPool') }}
                  </el-dropdown-item>
                  <!-- 处理相关 -->
                  <el-dropdown-item
                    v-if="row.status === 'ASSIGNED' && checkPermi(['wo:process'])"
                    command="accept"
                  >
                    <Icon name="CheckSquare" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('property.workorder.accept') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="(row.status === 'ACCEPTED' || row.status === 'PROCESSING') && checkPermi(['wo:process'])"
                    command="addLog"
                  >
                    <Icon name="FileText" :size="14" style="margin-right: 6px;" />
                    {{ t('property.workorder.addLog') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="(row.status === 'ACCEPTED' || row.status === 'PROCESSING') && checkPermi(['wo:process'])"
                    command="complete"
                  >
                    <Icon name="CheckCircle" :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                    {{ t('property.workorder.complete') }}
                  </el-dropdown-item>
                  <!-- 验收/关闭 -->
                  <el-dropdown-item
                    v-if="row.status === 'COMPLETED' && checkPermi(['wo:verify'])"
                    command="verify"
                  >
                    <Icon name="ClipboardCheck" :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                    {{ t('property.workorder.verify') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="row.status === 'VERIFIED' && checkPermi(['wo:close'])"
                    command="close"
                  >
                    <Icon name="Archive" :size="14" style="margin-right: 6px;" />
                    {{ t('property.workorder.closeOrder') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="!['VERIFIED', 'CLOSED', 'CANCELLED'].includes(row.status) && checkPermi(['wo:close'])"
                    command="forceClose"
                  >
                    <Icon name="XCircle" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('property.workorder.closeOrder') }}
                  </el-dropdown-item>
                  <!-- 其他操作 -->
                  <el-dropdown-item
                    v-if="['ASSIGNED', 'ACCEPTED', 'PROCESSING'].includes(row.status) && checkPermi(['wo:assign'])"
                    command="transfer"
                  >
                    <Icon name="ArrowRightLeft" :size="14" style="margin-right: 6px;" />
                    {{ t('property.workorder.transfer') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="['ACCEPTED', 'PROCESSING'].includes(row.status) && checkPermi(['wo:process'])"
                    command="suspend"
                  >
                    <Icon name="Pause" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('property.workorder.suspend') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="row.status === 'SUSPENDED' && checkPermi(['wo:process'])"
                    command="resume"
                  >
                    <Icon name="Play" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('property.workorder.resume') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="['ASSIGNED', 'ACCEPTED', 'PROCESSING'].includes(row.status) && checkPermi(['wo:urge'])"
                    command="urge"
                  >
                    <Icon name="Bell" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('property.workorder.urge') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="row.status === 'POOL' && checkPermi(['wo:process'])"
                    command="claim"
                  >
                    <Icon name="Hand" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('property.workorder.claim') }}
                  </el-dropdown-item>
                  <!-- 编辑 -->
                  <el-dropdown-item
                    v-if="row.status === 'PENDING' && checkPermi(['wo:edit'])"
                    command="edit"
                  >
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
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

    <!-- 新建/编辑工单对话框 -->
    <WorkOrderForm ref="formDialogRef" @success="getList" />

    <!-- 派单对话框 -->
    <DispatchDialog ref="dispatchDialogRef" @success="getList" />

    <!-- 处理记录对话框 -->
    <ProcessLogDialog ref="processDialogRef" @success="getList" />

    <!-- 验收对话框 -->
    <VerifyDialog ref="verifyDialogRef" @success="getList" />

    <!-- 详情抽屉 -->
    <el-drawer
      v-model="detailDrawerVisible"
      :title="t('property.workorder.detailTitle')"
      size="600px"
      destroy-on-close
    >
      <template v-if="currentDetail">
        <!-- 基本信息 -->
        <div class="detail-section">
          <h4>{{ t('property.workorder.basicInfo') }}</h4>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item :label="t('property.workorder.orderNo')">{{ currentDetail.orderNo }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.status')">
              <el-tag :type="getStatusTagType(currentDetail.status)" size="small">{{ getStatusLabel(currentDetail.status) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.orderTitle')" :span="2">{{ currentDetail.title }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.orderType')">{{ getOrderTypeLabel(currentDetail.orderType) }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.priority')">
              <el-tag :type="getPriorityTagType(currentDetail.priority)" size="small">{{ getPriorityLabel(currentDetail.priority) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.shopName')">{{ currentDetail.shopName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.merchantName')">{{ currentDetail.merchantName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.source')">{{ getSourceLabel(currentDetail.source) }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.deadline')">{{ currentDetail.deadline || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.creatorName')">{{ currentDetail.createBy || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.createTime')">{{ currentDetail.createTime || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.formDescription')" :span="2">{{ currentDetail.description || '-' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 图片附件 -->
        <div v-if="currentDetail.images && currentDetail.images.length > 0" class="detail-section">
          <h4>图片附件</h4>
          <div class="image-list">
            <el-image
              v-for="(img, idx) in currentDetail.images"
              :key="idx"
              :src="resolveImageUrl(img)"
              :preview-src-list="currentDetail.images.map(resolveImageUrl)"
              :initial-index="idx"
              fit="cover"
              style="width: 100px; height: 100px; margin-right: 10px; border-radius: 4px;"
            />
          </div>
        </div>

        <!-- 报修信息 -->
        <div v-if="currentDetail.repairDetail" class="detail-section">
          <h4>{{ t('property.workorder.repairInfo') }}</h4>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item :label="t('property.workorder.repairType')">{{ getRepairTypeLabel(currentDetail.repairDetail.repairType) }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.faultLocation')">{{ currentDetail.repairDetail.faultLocation || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('property.workorder.faultDescription')" :span="2">{{ currentDetail.repairDetail.faultDescription || '-' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 处理时间线 -->
        <div class="detail-section">
          <h4>{{ t('property.workorder.processTimeline') }}</h4>
          <el-timeline v-if="currentDetail.logs && currentDetail.logs.length > 0">
            <el-timeline-item
              v-for="log in currentDetail.logs"
              :key="log.id"
              :timestamp="log.createTime"
              placement="top"
              :type="getTimelineType(log.action)"
            >
              <div class="timeline-content">
                <div class="timeline-action">{{ getTimelineLabel(log.action) }}</div>
                <div v-if="log.content" class="timeline-desc">{{ log.content }}</div>
                <div class="timeline-operator">{{ log.operatorName || '-' }}</div>
              </div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else :description="t('common.noData')" :image-size="60" />
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { checkPermi } from '@/directives/hasPermi'
import {
  getWorkOrderPage,
  getWorkOrderDetail,
  getWorkOrderStatistics,
  acceptOrder,
  autoAssignOrder,
  putToPool,
  closeOrder,
  forceCloseOrder,
  suspendOrder,
  resumeOrder,
  urgeOrder,
  claimOrder,
  submitApproval,
} from '@/api/property/workorder'
import WorkOrderForm from './components/WorkOrderForm.vue'
import DispatchDialog from './components/DispatchDialog.vue'
import ProcessLogDialog from './components/ProcessLogDialog.vue'
import VerifyDialog from './components/VerifyDialog.vue'

const { t } = useI18n()
const route = useRoute()
const loading = ref(false)
const showSearch = ref(true)
const orderList = ref([])
const total = ref(0)
const statistics = ref({})
const queryFormRef = ref()
const formDialogRef = ref()
const dispatchDialogRef = ref()
const processDialogRef = ref()
const verifyDialogRef = ref()
const detailDrawerVisible = ref(false)
const currentDetail = ref(null)

// 图片URL补全 /api 前缀
const resolveImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http') || url.startsWith('/api')) return url
  return '/api' + url
}

const queryParams = ref({
  page: 1,
  size: 20,
  orderType: null,
  status: null,
  priority: null,
  keyword: null,
  startTime: null,
  endTime: null,
  assignedTo: null,
  creatorId: null,
})

// ===== 枚举选项 =====
const orderTypeOptions = computed(() => [
  { label: t('property.workorder.typeRepair'), value: 'REPAIR' },
  { label: t('property.workorder.typeComplaint'), value: 'COMPLAINT' },
  { label: t('property.workorder.typeConsult'), value: 'CONSULT' },
  { label: t('property.workorder.typeInspection'), value: 'INSPECTION' },
  { label: t('property.workorder.typeOther'), value: 'OTHER' },
])

const statusOptions = computed(() => [
  { label: t('property.workorder.statusPending'), value: 'PENDING' },
  { label: t('property.workorder.statusAssigned'), value: 'ASSIGNED' },
  { label: t('property.workorder.statusAccepted'), value: 'ACCEPTED' },
  { label: t('property.workorder.statusProcessing'), value: 'PROCESSING' },
  { label: t('property.workorder.statusCompleted'), value: 'COMPLETED' },
  { label: t('property.workorder.statusVerified'), value: 'VERIFIED' },
  { label: t('property.workorder.statusClosed'), value: 'CLOSED' },
  { label: t('property.workorder.statusSuspended'), value: 'SUSPENDED' },
  { label: t('property.workorder.statusPool'), value: 'POOL' },
  { label: t('property.workorder.statusPendingApproval'), value: 'PENDING_APPROVAL' },
])

const priorityOptions = computed(() => [
  { label: t('property.workorder.priorityUrgent'), value: 'URGENT' },
  { label: t('property.workorder.priorityHigh'), value: 'HIGH' },
  { label: t('property.workorder.priorityNormal'), value: 'NORMAL' },
  { label: t('property.workorder.priorityLow'), value: 'LOW' },
])

// ===== 标签映射 =====
function getOrderTypeLabel(type) {
  const map = {
    REPAIR: t('property.workorder.typeRepair'),
    COMPLAINT: t('property.workorder.typeComplaint'),
    CONSULT: t('property.workorder.typeConsult'),
    INSPECTION: t('property.workorder.typeInspection'),
    OTHER: t('property.workorder.typeOther'),
  }
  return map[type] || type || '-'
}

function getOrderTypeTagType(type) {
  const map = { REPAIR: 'danger', COMPLAINT: 'warning', CONSULT: 'info', INSPECTION: 'primary' }
  return map[type] || undefined
}

function getPriorityLabel(priority) {
  const map = {
    URGENT: t('property.workorder.priorityUrgent'),
    HIGH: t('property.workorder.priorityHigh'),
    NORMAL: t('property.workorder.priorityNormal'),
    LOW: t('property.workorder.priorityLow'),
  }
  return map[priority] || priority || '-'
}

function getPriorityTagType(priority) {
  const map = { URGENT: 'danger', HIGH: 'warning', LOW: 'info' }
  return map[priority] || undefined
}

function getStatusLabel(status) {
  const map = {
    PENDING: t('property.workorder.statusPending'),
    ASSIGNED: t('property.workorder.statusAssigned'),
    ACCEPTED: t('property.workorder.statusAccepted'),
    PROCESSING: t('property.workorder.statusProcessing'),
    COMPLETED: t('property.workorder.statusCompleted'),
    VERIFIED: t('property.workorder.statusVerified'),
    CLOSED: t('property.workorder.statusClosed'),
    SUSPENDED: t('property.workorder.statusSuspended'),
    POOL: t('property.workorder.statusPool'),
    PENDING_APPROVAL: t('property.workorder.statusPendingApproval'),
  }
  return map[status] || status || '-'
}

function getStatusTagType(status) {
  const map = {
    PENDING: 'warning', ACCEPTED: 'primary',
    PROCESSING: 'primary', COMPLETED: 'success', VERIFIED: 'success',
    CLOSED: 'info', SUSPENDED: 'warning', PENDING_APPROVAL: 'warning',
  }
  return map[status] || undefined
}

function getSourceLabel(source) {
  const map = {
    SYSTEM: t('property.workorder.sourceSystem'),
    MERCHANT: t('property.workorder.sourceMerchant'),
    PUBLIC: t('property.workorder.sourcePublic'),
    INSPECTION: t('property.workorder.sourceInspection'),
  }
  return map[source] || source || '-'
}

function getRepairTypeLabel(type) {
  const map = {
    ELECTRIC: t('property.workorder.repairTypeElectric'),
    PLUMBING: t('property.workorder.repairTypePlumbing'),
    HVAC: t('property.workorder.repairTypeHvac'),
    ELEVATOR: t('property.workorder.repairTypeElevator'),
    FIRE: t('property.workorder.repairTypeFire'),
    SECURITY: t('property.workorder.repairTypeSecurity'),
    CLEANING: t('property.workorder.repairTypeCleaning'),
    OTHER: t('property.workorder.repairTypeOther'),
  }
  return map[type] || type || '-'
}

function getTimelineType(action) {
  const map = {
    CREATE: 'primary', ASSIGN: '', ACCEPT: 'primary', PROCESS: '',
    COMPLETE: 'success', VERIFY_PASS: 'success', VERIFY_REJECT: 'danger',
    CLOSE: 'info', SUSPEND: 'warning', RESUME: 'primary',
    TRANSFER: '', URGE: 'danger', CLAIM: 'primary',
  }
  return map[action] || ''
}

function getTimelineLabel(action) {
  const map = {
    CREATE: t('property.workorder.timelineCreated'),
    ASSIGN: t('property.workorder.timelineAssigned'),
    ACCEPT: t('property.workorder.timelineAccepted'),
    PROCESS: t('property.workorder.timelineProcess'),
    COMPLETE: t('property.workorder.timelineCompleted'),
    VERIFY_PASS: t('property.workorder.timelineVerified'),
    VERIFY_REJECT: t('property.workorder.verifyRejected'),
    CLOSE: t('property.workorder.timelineClosed'),
    SUSPEND: t('property.workorder.timelineSuspended'),
    RESUME: t('property.workorder.timelineResumed'),
    TRANSFER: t('property.workorder.timelineTransferred'),
    URGE: t('property.workorder.timelineUrged'),
    CLAIM: t('property.workorder.timelineClaimed'),
  }
  return map[action] || action || '-'
}

// ===== 数据加载 =====
async function getList() {
  loading.value = true
  try {
    const res = await getWorkOrderPage(queryParams.value)
    orderList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error('加载工单列表失败', e)
  } finally {
    loading.value = false
  }
}

async function loadStatistics() {
  try {
    const res = await getWorkOrderStatistics()
    statistics.value = res.data || {}
  } catch (e) {
    console.error('加载统计失败', e)
  }
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryFormRef.value?.resetFields()
  queryParams.value = { page: 1, size: 20, orderType: null, status: null, priority: null, keyword: null, startTime: null, endTime: null, assignedTo: null, creatorId: null }
  getList()
}

// ===== 操作处理 =====
function handleAdd() {
  formDialogRef.value?.open()
}

function handleView(row) {
  loadDetail(row.id)
}

async function loadDetail(id) {
  try {
    const res = await getWorkOrderDetail(id)
    const data = res.data

    // 解析 images 字段（JSON字符串转为数组）
    if (data.images && typeof data.images === 'string') {
      try {
        data.images = JSON.parse(data.images)
      } catch (e) {
        data.images = []
      }
    }

    currentDetail.value = data
    detailDrawerVisible.value = true
  } catch (e) {
    ElMessage.error(e.message || t('common.operationFailed'))
  }
}

function handleCommand(command, row) {
  const actions = {
    edit: () => formDialogRef.value?.open(row.id),
    assign: () => dispatchDialogRef.value?.open(row.id, 'assign'),
    autoAssign: () => handleAutoAssign(row),
    putToPool: () => handlePutToPool(row),
    accept: () => handleAccept(row),
    addLog: () => processDialogRef.value?.open(row.id, 'log'),
    complete: () => processDialogRef.value?.open(row.id, 'complete'),
    verify: () => verifyDialogRef.value?.open(row.id),
    close: () => handleClose(row),
    forceClose: () => handleForceClose(row),
    transfer: () => dispatchDialogRef.value?.open(row.id, 'transfer'),
    suspend: () => handleSuspend(row),
    resume: () => handleResume(row),
    urge: () => handleUrge(row),
    claim: () => handleClaim(row),
    submitApproval: () => handleSubmitApproval(row),
  }
  const action = actions[command]
  if (action) action()
}

async function handleForceClose(row) {
  try {
    const { value } = await ElMessageBox.prompt(
      t('property.workorder.forceCloseRemarkPlaceholder') || '请输入关闭原因',
      t('property.workorder.closeOrder'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        inputType: 'textarea',
      }
    )
    await forceCloseOrder(row.id, value)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleAccept(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmAccept'), t('common.tip'))
    await acceptOrder(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleAutoAssign(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmAutoAssign'), t('common.tip'))
    await autoAssignOrder(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handlePutToPool(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmPutToPool'), t('common.tip'))
    await putToPool(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleClose(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmClose'), t('common.tip'))
    await closeOrder(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleSuspend(row) {
  try {
    const { value } = await ElMessageBox.prompt(t('property.workorder.suspendRemarkPlaceholder'), t('property.workorder.suspendTitle'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
    })
    await suspendOrder(row.id, value)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleResume(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmResume'), t('common.tip'))
    await resumeOrder(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleUrge(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmUrge'), t('common.tip'))
    await urgeOrder(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleClaim(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmClaim'), t('common.tip'))
    await claimOrder(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

async function handleSubmitApproval(row) {
  try {
    await ElMessageBox.confirm(t('property.workorder.confirmSubmitApproval'), t('common.tip'))
    await submitApproval(row.id)
    ElMessage.success(t('common.operationSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

// ===== 初始化 =====
onMounted(() => {
  getList()
  loadStatistics()
  // 从工作台快捷入口跳转时自动打开新建弹窗
  if (route.query.action === 'create') {
    nextTick(() => {
      formDialogRef.value?.open()
    })
  }
})
</script>

<style lang="scss" scoped>
.stat-cards {
  margin-bottom: 16px;
}

.stat-card {
  border-radius: 8px;
  overflow: hidden;

  &--warning { border-top: 3px solid var(--el-color-warning); }
  &--primary { border-top: 3px solid var(--el-color-primary); }
  &--success { border-top: 3px solid var(--el-color-success); }
  &--danger { border-top: 3px solid var(--el-color-danger); }

  &__content {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  &__label {
    font-size: 14px;
    color: var(--el-text-color-secondary);
    margin-bottom: 8px;
  }

  &__value {
    font-size: 28px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  &__icon {
    color: var(--el-text-color-placeholder);
    opacity: 0.6;
  }

  &__sub {
    margin-top: 8px;
    font-size: 12px;
    color: var(--el-text-color-secondary);

    span + span { margin-left: 12px; }
  }
}

.op-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.op-more {
  padding: 2px !important;
}

.detail-section {
  margin-bottom: 24px;

  h4 {
    font-size: 15px;
    font-weight: 600;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px solid var(--el-border-color-lighter);
  }
}

.timeline-content {
  .timeline-action {
    font-weight: 500;
    margin-bottom: 4px;
  }

  .timeline-desc {
    color: var(--el-text-color-regular);
    font-size: 13px;
    margin-bottom: 4px;
  }

  .timeline-operator {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }
}

.mb8 {
  margin-bottom: 8px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0;
}
</style>
