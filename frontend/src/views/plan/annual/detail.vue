<template>
  <div class="page-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div>
        <button class="back-btn" @click="handleBack">
          <Icon name="ArrowLeft" :size="16" />
          {{ $t('common.back') }}
        </button>
        <span class="page-title-text">{{ plan?.planName || $t('plan.annual.title') }}</span>
        <el-tag v-if="plan?.planStatus" :type="getStatusTagType(plan.planStatus)" size="small">
          {{ statusMap[plan.planStatus] || plan.planStatus }}
        </el-tag>
      </div>
      <div class="page-header-actions">
        <el-button
          v-if="plan?.planStatus === 'DRAFT'"
          type="warning"
          @click="handleSubmitApproval"
        >
          <Icon name="Send" :size="16" />
          {{ $t('plan.annual.submit') }}
        </el-button>
        <el-button
          v-if="plan?.planStatus === 'APPROVED'"
          type="success"
          @click="handleActivate"
        >
          <Icon name="Play" :size="16" />
          {{ $t('plan.annual.activate') }}
        </el-button>
      </div>
    </div>

    <!-- 进度步骤条 -->
    <el-card class="steps-card" :body-style="{ padding: '16px 24px' }">
      <el-steps :active="planStep" finish-status="success" align-center>
        <el-step v-for="(label, idx) in stepLabels" :key="idx" :title="label" />
      </el-steps>
    </el-card>

    <el-tabs v-model="activeTab" type="border-card">
      <!-- 概览 Tab -->
      <el-tab-pane :label="$t('plan.annual.detailTab.overview')" name="overview">
        <div v-loading="loading" class="tab-content">
          <el-descriptions :column="3" border>
            <el-descriptions-item :label="$t('plan.annual.planName')">{{ plan?.planName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('plan.annual.planYear')">{{ plan?.planYear || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('plan.annual.orgName')">{{ orgName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('plan.annual.planStatus')">
              <el-tag v-if="plan?.planStatus" :type="getStatusTagType(plan.planStatus)" size="small">{{ statusMap[plan.planStatus] }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item>
              <template #label>
                {{ $t('plan.annual.totalIncomeTarget') }}
                <el-tag size="small" type="info" style="margin-left: 4px">{{ $t('plan.annual.autoCalc') }}</el-tag>
              </template>
              {{ plan?.totalIncomeTarget ? Number(plan.totalIncomeTarget).toLocaleString() : '-' }}
            </el-descriptions-item>
            <el-descriptions-item>
              <template #label>
                {{ $t('plan.annual.noiTarget') }}
                <el-tag size="small" type="info" style="margin-left: 4px">{{ $t('plan.annual.autoCalc') }}</el-tag>
              </template>
              {{ plan?.noiTarget ? Number(plan.noiTarget).toLocaleString() : '-' }}
            </el-descriptions-item>
            <el-descriptions-item>
              <template #label>
                {{ $t('plan.annual.leaseRateTarget') }}
                <el-tag size="small" type="info" style="margin-left: 4px">{{ $t('plan.annual.autoCalc') }}</el-tag>
              </template>
              {{ plan?.overallLeaseRateTarget ? plan.overallLeaseRateTarget + '%' : '-' }}
            </el-descriptions-item>
            <el-descriptions-item>
              <template #label>
                {{ $t('plan.annual.budgetTotal') }}
                <el-tag size="small" type="info" style="margin-left: 4px">{{ $t('plan.annual.autoCalc') }}</el-tag>
              </template>
              {{ plan?.budgetTotal ? Number(plan.budgetTotal).toLocaleString() : '-' }}
            </el-descriptions-item>
            <el-descriptions-item :label="$t('plan.annual.preparedBy')">{{ plan?.preparedBy || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('common.createTime')">{{ plan?.createTime || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('plan.annual.description')" :span="3">{{ plan?.description || '-' }}</el-descriptions-item>
          </el-descriptions>

          <!-- 目标来源明细 -->
          <div v-if="summarySources?.hasData" class="summary-sources">
            <h4 class="section-title">{{ $t('plan.annual.summarySource.title') }}</h4>
            <div class="source-list">
              <div v-for="(items, role) in summarySources.sources" :key="role" class="source-group">
                <div class="source-role-label">
                  <span class="role-tag">{{ getSummaryRoleName(role) }}</span>
                  <span class="role-value">{{ getSummaryRoleValue(role) }}</span>
                </div>
                <div v-for="item in items" :key="item.deptTargetId" class="source-item">
                  <span class="source-dept">{{ item.deptName }}</span>
                  <span class="source-value">{{ item.targetValue != null ? item.targetValue : '-' }}</span>
                  <span class="source-indicator">({{ $t('plan.annual.summarySource.fromIndicator') }} "{{ item.indicatorName }}")</span>
                </div>
              </div>
            </div>
          </div>
          <div v-else-if="summarySources && !summarySources.hasData" class="summary-empty">
            <Icon name="Info" :size="16" />
            <span>{{ $t('plan.annual.summarySource.noTargetHint') }}</span>
          </div>
        </div>
      </el-tab-pane>

      <!-- 部门目标 Tab -->
      <el-tab-pane :label="$t('plan.annual.detailTab.deptTarget')" name="deptTarget">
        <div class="tab-content">
          <!-- 工具栏 -->
          <div class="table-header">
            <div class="table-header-left">
              <el-select
                v-model="deptFilter"
                :placeholder="$t('plan.indicator.deptCategory')"
                clearable
                size="small"
                style="width: 140px"
              >
                <el-option
                  v-for="cat in deptCategories"
                  :key="cat.code"
                  :label="cat.description"
                  :value="cat.code"
                />
              </el-select>
              <el-select
                v-model="deptNameFilter"
                :placeholder="$t('plan.deptTarget.deptName')"
                clearable
                size="small"
                style="width: 160px; margin-left: 8px"
              >
                <el-option
                  v-for="d in availableDepts"
                  :key="d.id"
                  :label="d.name"
                  :value="d.id"
                />
              </el-select>
            </div>
            <div class="table-header-right">
              <el-button type="primary" size="small" @click="handleInitTargets" :loading="initLoading">
                <Icon name="Plus" :size="14" />
                {{ $t('plan.deptTarget.initTargets') }}
              </el-button>
              <el-button size="small" @click="handleDecompose" :loading="decomposeLoading">
                {{ $t('plan.deptTarget.decompose') }}
              </el-button>
            </div>
          </div>

          <el-table :data="filteredTargets" border v-loading="deptLoading" size="small" v-if="deptTargets.length > 0">
            <el-table-column :label="$t('plan.deptTarget.deptName')" prop="deptId" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ deptMap[String(row.deptId)] || row.department }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.kpi.indicatorName')" prop="indicatorId" min-width="150" show-overflow-tooltip>
              <template #default="{ row }">{{ indicatorMap[String(row.indicatorId)] || '-' }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.deptTarget.annualTarget')" prop="annualTarget" min-width="120" align="right">
              <template #default="{ row }">{{ row.annualTarget != null ? row.annualTarget : '-' }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.report.q1')" prop="q1Target" min-width="90" align="right">
              <template #default="{ row }">{{ row.q1Target != null ? row.q1Target : '-' }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.report.q2')" prop="q2Target" min-width="90" align="right">
              <template #default="{ row }">{{ row.q2Target != null ? row.q2Target : '-' }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.report.q3')" prop="q3Target" min-width="90" align="right">
              <template #default="{ row }">{{ row.q3Target != null ? row.q3Target : '-' }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.report.q4')" prop="q4Target" min-width="90" align="right">
              <template #default="{ row }">{{ row.q4Target != null ? row.q4Target : '-' }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.deptTarget.weight')" prop="weight" min-width="70" align="center">
              <template #default="{ row }">{{ row.weight != null ? row.weight + '%' : '-' }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.deptTarget.responsiblePerson')" prop="responsiblePerson" min-width="100" />
            <el-table-column :label="$t('common.operation')" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="handleEditTarget(row)">{{ $t('common.edit') }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-else :description="$t('plan.deptTarget.emptyHint')" />
        </div>
      </el-tab-pane>

      <!-- 季度计划 Tab -->
      <el-tab-pane :label="$t('plan.annual.detailTab.quarterly')" name="quarterly">
        <div class="tab-content">
          <el-row :gutter="16">
            <el-col :span="6" v-for="q in quarterlyList" :key="q.id">
              <el-card shadow="hover" :body-style="{ padding: '16px' }">
                <div style="text-align: center; margin-bottom: 8px">
                  <el-tag :type="q.quarterStatus === 'COMPLETED' ? 'success' : q.quarterStatus === 'ACTIVE' ? 'primary' : 'info'" size="large">
                    {{ q.yearQuarter || ('Q' + q.quarter) }}
                  </el-tag>
                </div>
                <div style="font-size: 13px; color: var(--text-secondary); margin-bottom: 4px">{{ q.startDate }} ~ {{ q.endDate }}</div>
                <div style="font-size: 12px; color: var(--text-secondary)">{{ $t('plan.quarterly.responsiblePerson') }}: {{ q.responsiblePerson || '-' }}</div>
                <div v-if="q.keyTasks" style="margin-top: 8px; font-size: 12px; color: var(--text-secondary); white-space: pre-line">{{ q.keyTasks }}</div>
                <div style="margin-top: 12px; text-align: center">
                  <el-button v-if="q.quarterStatus === 'DRAFT'" size="small" type="primary" @click="handleActivateQuarterly(q)">
                    <Icon name="Play" :size="14" />
                    {{ $t('plan.quarterly.activateBtn') }}
                  </el-button>
                  <el-button v-if="q.quarterStatus === 'ACTIVE'" size="small" type="success" @click="handleCompleteQuarterly(q)">
                    <Icon name="CheckCircle" :size="14" />
                    {{ $t('plan.quarterly.completeBtn') }}
                  </el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <el-empty v-if="!quarterlyList.length && !quarterlyLoading" :description="$t('plan.quarterly.emptyMessage')" />
        </div>
      </el-tab-pane>

      <!-- 执行任务 Tab -->
      <el-tab-pane :label="$t('plan.annual.detailTab.task')" name="task">
        <div class="tab-content">
          <el-table :data="tasks" border v-loading="taskLoading" size="small">
            <el-table-column :label="$t('plan.task.taskName')" prop="taskName" min-width="180" show-overflow-tooltip />
            <el-table-column :label="$t('plan.task.department')" prop="department" min-width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small">{{ getDeptCategoryName(row.department) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="$t('plan.task.priority')" prop="priority" min-width="70" align="center">
              <template #default="{ row }">
                <el-tag :type="row.priority === 'HIGH' ? 'danger' : row.priority === 'LOW' ? 'info' : 'warning'" size="small">{{ priorityMap[row.priority] || row.priority }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="$t('plan.task.taskStatus')" prop="taskStatus" min-width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.taskStatus === 'COMPLETED' ? 'success' : row.taskStatus === 'OVERDUE' ? 'danger' : row.taskStatus === 'IN_PROGRESS' ? 'primary' : 'info'" size="small">{{ taskStatusMap[row.taskStatus] || row.taskStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="$t('plan.task.progress')" prop="progress" min-width="120" align="center">
              <template #default="{ row }">
                <el-progress :percentage="row.progress || 0" :stroke-width="12" :text-inside="true" />
              </template>
            </el-table-column>
            <el-table-column :label="$t('plan.task.assignedTo')" prop="assignedTo" min-width="90" />
            <el-table-column :label="$t('plan.task.deadline')" prop="deadline" min-width="100" />
          </el-table>
          <el-empty v-if="!tasks.length && !taskLoading" :description="$t('common.noData')" />
        </div>
      </el-tab-pane>

      <!-- KPI监控 Tab -->
      <el-tab-pane :label="$t('plan.annual.detailTab.kpi')" name="kpi">
        <div class="tab-content">
          <div style="margin-bottom: 12px; text-align: right">
            <el-button type="primary" size="small" @click="handleCaptureKpi" :loading="kpiCapturing">
              <Icon name="RefreshCw" :size="14" />
              {{ $t('plan.kpi.refresh') }}
            </el-button>
          </div>
          <el-row :gutter="16">
            <el-col :span="8" v-for="item in kpiData" :key="item.indicatorCode">
              <el-card shadow="hover" :body-style="{ padding: '16px' }" style="margin-bottom: 12px">
                <div style="font-size: 13px; color: var(--text-secondary); margin-bottom: 8px">{{ item.indicatorName }}</div>
                <div style="display: flex; justify-content: space-between; align-items: baseline">
                  <div>
                    <span style="font-size: 20px; font-weight: 600; color: var(--text-primary)">{{ item.actualValue != null ? item.actualValue : '-' }}</span>
                    <span style="font-size: 12px; color: var(--text-secondary); margin-left: 4px">{{ item.unit || '' }}</span>
                  </div>
                  <div style="text-align: right">
                    <div style="font-size: 12px; color: var(--text-secondary)">{{ $t('plan.kpi.targetValue') }}: {{ item.targetValue != null ? item.targetValue : '-' }}</div>
                    <div :style="{ fontSize: '14px', fontWeight: 600, color: getAchievementColor(item.achievementRate) }">
                      {{ item.achievementRate != null ? item.achievementRate + '%' : '-' }}
                    </div>
                  </div>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <el-empty v-if="!kpiData.length && !kpiLoading" :description="$t('plan.dashboard.noData')" />
        </div>
      </el-tab-pane>

      <!-- 复盘记录 Tab -->
      <el-tab-pane :label="$t('plan.annual.detailTab.review')" name="review">
        <div class="tab-content">
          <el-table :data="reviews" border v-loading="reviewLoading" size="small">
            <el-table-column :label="$t('plan.review.reviewType')" prop="reviewType" min-width="100" align="center">
              <template #default="{ row }">{{ reviewTypeMap[row.reviewType] || row.reviewType }}</template>
            </el-table-column>
            <el-table-column :label="$t('plan.review.reviewPeriod')" prop="reviewPeriod" min-width="120" />
            <el-table-column :label="$t('plan.review.reviewDate')" prop="reviewDate" min-width="110" />
            <el-table-column :label="$t('plan.review.summary')" prop="summary" min-width="200" show-overflow-tooltip />
            <el-table-column :label="$t('plan.review.score')" prop="score" min-width="80" align="center">
              <template #default="{ row }">
                <span :style="{ color: getScoreColor(row.score), fontWeight: 'bold' }">{{ row.score != null ? row.score : '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="$t('plan.review.reviewStatus')" prop="reviewStatus" min-width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="row.reviewStatus === 'PUBLISHED' ? 'success' : 'info'" size="small">{{ reviewStatusMap[row.reviewStatus] || row.reviewStatus }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!reviews.length && !reviewLoading" :description="$t('common.noData')" />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 编辑部门KPI目标Dialog -->
    <el-dialog
      v-model="targetDialogVisible"
      :title="$t('plan.deptTarget.editTarget')"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="targetForm" label-width="100px">
        <el-form-item :label="$t('plan.deptTarget.deptName')">
          <el-input :value="deptMap[String(targetForm.deptId)] || '-'" disabled />
        </el-form-item>
        <el-form-item :label="$t('plan.kpi.indicatorName')">
          <el-input :value="indicatorMap[String(targetForm.indicatorId)] || '-'" disabled />
        </el-form-item>
        <el-form-item :label="$t('plan.deptTarget.annualTarget')">
          <el-input-number v-model="targetForm.annualTarget" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <div style="display: flex; gap: 12px; margin-bottom: 18px">
          <div style="flex: 1">
            <div style="font-size: 12px; color: var(--text-secondary); line-height: 32px; padding-bottom: 2px">{{ $t('plan.report.q1') }}</div>
            <el-input-number v-model="targetForm.q1Target" :precision="2" :controls="false" style="width: 100%" />
          </div>
          <div style="flex: 1">
            <div style="font-size: 12px; color: var(--text-secondary); line-height: 32px; padding-bottom: 2px">{{ $t('plan.report.q2') }}</div>
            <el-input-number v-model="targetForm.q2Target" :precision="2" :controls="false" style="width: 100%" />
          </div>
          <div style="flex: 1">
            <div style="font-size: 12px; color: var(--text-secondary); line-height: 32px; padding-bottom: 2px">{{ $t('plan.report.q3') }}</div>
            <el-input-number v-model="targetForm.q3Target" :precision="2" :controls="false" style="width: 100%" />
          </div>
          <div style="flex: 1">
            <div style="font-size: 12px; color: var(--text-secondary); line-height: 32px; padding-bottom: 2px">{{ $t('plan.report.q4') }}</div>
            <el-input-number v-model="targetForm.q4Target" :precision="2" :controls="false" style="width: 100%" />
          </div>
        </div>
        <el-form-item :label="$t('plan.deptTarget.weight')">
          <el-input-number v-model="targetForm.weight" :min="0" :max="100" :precision="1" :controls="false" style="width: 100px" />
          <span style="margin-left: 4px">%</span>
        </el-form-item>
        <el-form-item :label="$t('plan.deptTarget.responsiblePerson')">
          <el-input v-model="targetForm.responsiblePerson" />
        </el-form-item>
        <el-form-item :label="$t('plan.deptTarget.measurementRule')">
          <el-input v-model="targetForm.measurementRule" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="targetDialogVisible = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSaveTarget" :loading="savingTarget">{{ $t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getPlanAnnualById, getSummarySources, submitPlanAnnual, activatePlanAnnual } from '@/api/plan/annual'
import { getTargetsByAnnualPlan, initializeTargets, updateDeptTarget, decomposeToQuarterly } from '@/api/plan/deptTarget'
import { getIndicatorList, getDeptCategories } from '@/api/plan/indicator'
import { getQuarterlyByAnnualPlan, activateQuarterly, completeQuarterly } from '@/api/plan/quarterly'
import { getPlanTaskPage } from '@/api/plan/task'
import { captureKpiSnapshot, getKpiDashboard } from '@/api/plan/kpiSnapshot'
import { getPlanReviewPage } from '@/api/plan/review'
import { getDeptList } from '@/api/dept'
import { getOrgsForSelect } from '@/api/organization'

const { t } = useI18n()

const props = defineProps({
  planId: { type: [String, Number], required: true }
})
const emit = defineEmits(['back'])

const loading = ref(false)
const plan = ref(null)
const activeTab = ref('overview')
const orgName = ref('')
const orgList = ref([])

// Dynamic department & indicator maps
const deptMap = ref({})        // { deptId: deptName }
const deptCategories = ref([]) // [{code, description}]
const indicatorMap = ref({})   // { indicatorId: indicatorName }

// Dept targets
const deptTargets = ref([])
const deptLoading = ref(false)
const deptFilter = ref(null)
const deptNameFilter = ref(null)
const initLoading = ref(false)
const decomposeLoading = ref(false)

// Target edit dialog
const targetDialogVisible = ref(false)
const savingTarget = ref(false)
const targetForm = reactive({
  id: null, deptId: null, indicatorId: null, annualTarget: null,
  q1Target: null, q2Target: null, q3Target: null, q4Target: null,
  weight: null, responsiblePerson: '', measurementRule: ''
})

// Summary sources
const summarySources = ref(null)

// Quarterly
const quarterlyList = ref([])
const quarterlyLoading = ref(false)

// Tasks
const tasks = ref([])
const taskLoading = ref(false)

// KPI
const kpiData = ref([])
const kpiLoading = ref(false)
const kpiCapturing = ref(false)

// Reviews
const reviews = ref([])
const reviewLoading = ref(false)

// Step calculation
const stepLabels = computed(() => [
  t('plan.annual.steps.create'),
  t('plan.annual.steps.setTarget'),
  t('plan.annual.steps.splitQuarter'),
  t('plan.annual.steps.activate'),
  t('plan.annual.steps.monitor'),
  t('plan.annual.steps.complete')
])

const planStep = computed(() => {
  if (!plan.value) return 0
  let step = 1
  if (deptTargets.value.some(t => t.annualTarget != null)) step = 2
  if (quarterlyList.value.length > 0) step = 3
  if (plan.value.planStatus === 'ACTIVE' || plan.value.planStatus === 'COMPLETED') step = 4
  if (kpiData.value.length > 0) step = 5
  if (reviews.value.length > 0 && plan.value.planStatus === 'COMPLETED') step = 6
  return step
})

const statusMap = computed(() => ({
  DRAFT: t('plan.annual.status.DRAFT'),
  PENDING_APPROVAL: t('plan.annual.status.PENDING_APPROVAL'),
  APPROVED: t('plan.annual.status.APPROVED'),
  ACTIVE: t('plan.annual.status.ACTIVE'),
  COMPLETED: t('plan.annual.status.COMPLETED'),
  ADJUSTING: t('plan.annual.status.ADJUSTING')
}))

const priorityMap = computed(() => ({
  HIGH: t('plan.task.priorityMap.HIGH'),
  NORMAL: t('plan.task.priorityMap.NORMAL'),
  LOW: t('plan.task.priorityMap.LOW')
}))

const taskStatusMap = computed(() => ({
  PENDING: t('plan.task.status.PENDING'),
  IN_PROGRESS: t('plan.task.status.IN_PROGRESS'),
  COMPLETED: t('plan.task.status.COMPLETED'),
  CANCELLED: t('plan.task.status.CANCELLED'),
  OVERDUE: t('plan.task.status.OVERDUE')
}))

const reviewTypeMap = computed(() => ({
  WEEKLY: t('plan.review.type.WEEKLY'),
  MONTHLY: t('plan.review.type.MONTHLY'),
  QUARTERLY: t('plan.review.type.QUARTERLY'),
  ANNUAL: t('plan.review.type.ANNUAL')
}))

const reviewStatusMap = computed(() => ({
  DRAFT: t('plan.review.status.DRAFT'),
  PUBLISHED: t('plan.review.status.PUBLISHED')
}))

const availableDepts = computed(() => {
  const seen = new Map()
  for (const t of deptTargets.value) {
    const id = String(t.deptId)
    if (!seen.has(id)) {
      seen.set(id, { id, name: deptMap.value[id] || t.department })
    }
  }
  return Array.from(seen.values())
})

const filteredTargets = computed(() => {
  let list = deptTargets.value
  if (deptFilter.value) {
    list = list.filter(t => t.department === deptFilter.value)
  }
  if (deptNameFilter.value) {
    list = list.filter(t => String(t.deptId) === String(deptNameFilter.value))
  }
  return list
})

const getDeptCategoryName = (code) => {
  const cat = deptCategories.value.find(c => c.code === code)
  return cat ? cat.description : code || '-'
}

const getStatusTagType = (status) => {
  const map = { DRAFT: 'info', PENDING_APPROVAL: 'warning', APPROVED: 'success', ACTIVE: 'primary', COMPLETED: 'success', ADJUSTING: 'warning' }
  return map[status] || 'info'
}

const getAchievementColor = (rate) => {
  if (rate == null) return 'var(--text-secondary)'
  if (rate >= 100) return 'var(--success, #67c23a)'
  if (rate >= 80) return 'var(--warning, #e6a23c)'
  return 'var(--danger, #f56c6c)'
}

const getScoreColor = (score) => {
  if (score == null) return 'var(--text-secondary)'
  if (score >= 80) return '#67c23a'
  if (score >= 60) return '#e6a23c'
  return '#f56c6c'
}

const getSummaryRoleName = (role) => {
  const map = {
    TOTAL_INCOME: t('plan.annual.totalIncomeTarget'),
    NOI: t('plan.annual.noiTarget'),
    LEASE_RATE: t('plan.annual.leaseRateTarget'),
    BUDGET: t('plan.annual.budgetTotal')
  }
  return map[role] || role
}

const getSummaryRoleValue = (role) => {
  if (!plan.value) return '-'
  const map = {
    TOTAL_INCOME: plan.value.totalIncomeTarget,
    NOI: plan.value.noiTarget,
    LEASE_RATE: plan.value.overallLeaseRateTarget ? plan.value.overallLeaseRateTarget + '%' : null,
    BUDGET: plan.value.budgetTotal
  }
  const val = map[role]
  return val != null ? (typeof val === 'number' ? val.toLocaleString() : val) : '-'
}

const handleBack = () => emit('back')

// --- Submit & Activate with validation ---

const validateBeforeSubmit = () => {
  const warnings = []
  if (deptTargets.value.length === 0) {
    warnings.push(t('plan.annual.submitValidation.noTargets'))
  } else if (!deptTargets.value.some(t => t.annualTarget != null)) {
    warnings.push(t('plan.annual.submitValidation.emptyTargets'))
  }
  if (quarterlyList.value.length === 0) {
    warnings.push(t('plan.annual.submitValidation.noQuarters'))
  }
  return warnings
}

const handleSubmitApproval = async () => {
  const warnings = validateBeforeSubmit()
  if (warnings.length > 0) {
    ElMessageBox.alert(
      warnings.join('<br>'),
      t('plan.annual.submitValidation.incompleteTitle'),
      { type: 'error', dangerouslyUseHTMLString: true, confirmButtonText: t('common.confirm') }
    )
    return
  }
  try {
    await ElMessageBox.confirm(t('plan.annual.submitConfirm'), t('common.tip'), { type: 'warning' })
  } catch (e) { return }
  try {
    const res = await submitPlanAnnual(props.planId)
    if (res.code === 200) {
      ElMessage.success(t('common.submitSuccess'))
      fetchPlan()
    } else {
      ElMessage.error(res.message || t('common.submitFailed'))
    }
  } catch (e) {
    ElMessage.error(t('common.submitFailed'))
  }
}

const handleActivate = async () => {
  try {
    await ElMessageBox.confirm(t('plan.annual.activateConfirm'), t('common.tip'), { type: 'warning' })
    const res = await activatePlanAnnual(props.planId)
    if (res.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchPlan()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (e) { /* cancelled */ }
}

// --- Fetch functions ---

const fetchBaseData = async () => {
  // Load departments from sys_dept
  try {
    const deptRes = await getDeptList()
    if (deptRes.code === 200) {
      const depts = deptRes.data || []
      const map = {}
      depts.forEach(d => { map[String(d.id)] = d.deptName })
      deptMap.value = map
    }
  } catch (e) { console.error(e) }

  // Load dept categories from backend enum
  try {
    const catRes = await getDeptCategories()
    if (catRes.code === 200) deptCategories.value = catRes.data || []
  } catch (e) { console.error(e) }

  // Load indicators for name mapping
  try {
    const indRes = await getIndicatorList()
    if (indRes.code === 200) {
      const map = {}
      ;(indRes.data || []).forEach(i => { map[String(i.id)] = i.indicatorName })
      indicatorMap.value = map
    }
  } catch (e) { console.error(e) }
}

const fetchPlan = async () => {
  loading.value = true
  try {
    const res = await getPlanAnnualById(props.planId)
    if (res.code === 200) {
      plan.value = res.data
      // Resolve org name
      if (plan.value?.orgId) {
        const org = orgList.value.find(o => String(o.id) === String(plan.value.orgId))
        orgName.value = org ? org.orgName : ''
      }
    }
  } catch (e) { console.error(e) }
  loading.value = false
}

const fetchSummarySources = async () => {
  try {
    const res = await getSummarySources(props.planId)
    if (res.code === 200) summarySources.value = res.data
  } catch (e) { console.error(e) }
}

const fetchDeptTargets = async () => {
  deptLoading.value = true
  try {
    const res = await getTargetsByAnnualPlan(props.planId)
    if (res.code === 200) deptTargets.value = res.data || []
  } catch (e) { console.error(e) }
  deptLoading.value = false
}

const fetchQuarterly = async () => {
  quarterlyLoading.value = true
  try {
    const res = await getQuarterlyByAnnualPlan(props.planId)
    if (res.code === 200) quarterlyList.value = res.data || []
  } catch (e) { console.error(e) }
  quarterlyLoading.value = false
}

const handleActivateQuarterly = async (q) => {
  try {
    await ElMessageBox.confirm(`${t('plan.quarterly.activateBtn')} ${q.yearQuarter || ('Q' + q.quarter)}？`, t('common.tip'))
    const res = await activateQuarterly(q.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchQuarterly() }
  } catch (e) { /* cancelled */ }
}

const handleCompleteQuarterly = async (q) => {
  try {
    await ElMessageBox.confirm(`${t('plan.quarterly.completeBtn')} ${q.yearQuarter || ('Q' + q.quarter)}？`, t('common.tip'))
    const res = await completeQuarterly(q.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchQuarterly() }
  } catch (e) { /* cancelled */ }
}

const fetchTasks = async () => {
  taskLoading.value = true
  try {
    const res = await getPlanTaskPage({ page: 1, size: 100, annualPlanId: props.planId })
    if (res.code === 200) tasks.value = res.data?.records || []
  } catch (e) { console.error(e) }
  taskLoading.value = false
}

const fetchKpi = async () => {
  kpiLoading.value = true
  try {
    const res = await getKpiDashboard(props.planId)
    if (res.code === 200) {
      const depts = res.data?.departments || {}
      const flat = []
      for (const key in depts) {
        if (Array.isArray(depts[key])) flat.push(...depts[key])
      }
      kpiData.value = flat
    }
  } catch (e) { console.error(e) }
  kpiLoading.value = false
}

const handleCaptureKpi = async () => {
  kpiCapturing.value = true
  try {
    const res = await captureKpiSnapshot(props.planId)
    if (res.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchKpi()
    }
  } catch (e) { console.error(e) }
  kpiCapturing.value = false
}

const fetchReviews = async () => {
  reviewLoading.value = true
  try {
    const res = await getPlanReviewPage({ page: 1, size: 100, annualPlanId: props.planId })
    if (res.code === 200) reviews.value = res.data?.records || []
  } catch (e) { console.error(e) }
  reviewLoading.value = false
}

// --- Dept target actions ---

const handleInitTargets = () => {
  ElMessageBox.confirm(t('plan.deptTarget.initConfirm'), t('common.confirm'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'info'
  }).then(async () => {
    initLoading.value = true
    try {
      const res = await initializeTargets(props.planId)
      if (res.code === 200) {
        ElMessage.success(t('plan.deptTarget.initSuccess'))
        fetchDeptTargets()
        fetchSummarySources()
      } else {
        ElMessage.error(res.message || t('common.operationFailed'))
      }
    } catch (e) {
      console.error(e)
      ElMessage.error(t('common.operationFailed'))
    }
    initLoading.value = false
  }).catch(() => {})
}

const handleDecompose = () => {
  decomposeLoading.value = true
  decomposeToQuarterly(props.planId).then(res => {
    if (res.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchQuarterly()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  }).catch(() => ElMessage.error(t('common.operationFailed')))
  .finally(() => { decomposeLoading.value = false })
}

const handleEditTarget = (row) => {
  Object.assign(targetForm, {
    id: row.id, deptId: row.deptId, indicatorId: row.indicatorId,
    annualTarget: row.annualTarget, q1Target: row.q1Target, q2Target: row.q2Target,
    q3Target: row.q3Target, q4Target: row.q4Target, weight: row.weight,
    responsiblePerson: row.responsiblePerson || '', measurementRule: row.measurementRule || ''
  })
  targetDialogVisible.value = true
}

const handleSaveTarget = async () => {
  savingTarget.value = true
  try {
    const res = await updateDeptTarget({
      id: targetForm.id,
      annualPlanId: props.planId,
      annualTarget: targetForm.annualTarget,
      q1Target: targetForm.q1Target,
      q2Target: targetForm.q2Target,
      q3Target: targetForm.q3Target,
      q4Target: targetForm.q4Target,
      weight: targetForm.weight,
      responsiblePerson: targetForm.responsiblePerson,
      measurementRule: targetForm.measurementRule
    })
    if (res.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      targetDialogVisible.value = false
      fetchDeptTargets()
      fetchSummarySources()
      fetchPlan() // Refresh summary fields
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (e) {
    console.error(e)
    ElMessage.error(t('common.operationFailed'))
  }
  savingTarget.value = false
}

// --- Tab lazy loading ---

const loadedTabs = new Set(['overview'])

const handleTabChange = (tab) => {
  if (loadedTabs.has(tab)) return
  loadedTabs.add(tab)
  switch (tab) {
    case 'deptTarget': fetchDeptTargets(); break
    case 'quarterly': fetchQuarterly(); break
    case 'task': fetchTasks(); break
    case 'kpi': fetchKpi(); break
    case 'review': fetchReviews(); break
  }
}

watch(activeTab, (val) => handleTabChange(val))

watch(() => props.planId, async (newId) => {
  if (!newId) return
  activeTab.value = 'overview'
  await fetchBaseData()
  try {
    const orgRes = await getOrgsForSelect()
    if (orgRes.code === 200) orgList.value = orgRes.data || []
  } catch (e) { console.error(e) }
  fetchPlan()
  fetchSummarySources()
  fetchDeptTargets()
  fetchQuarterly()
}, { immediate: true })
</script>

<style lang="scss" scoped>
.page-container {
  padding: var(--content-padding);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
}

.page-header-actions {
  display: flex;
  gap: 8px;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border: 1px solid var(--border-light);
  border-radius: 6px;
  background: var(--bg-white);
  color: var(--text-regular);
  cursor: pointer;
  font-size: 13px;
  margin-right: 12px;
  transition: all 0.2s;

  &:hover {
    color: var(--primary);
    border-color: var(--primary);
  }
}

.page-title-text {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin-right: 8px;
}

.steps-card {
  margin-bottom: var(--space-md);
}

.tab-content {
  padding: 16px;
  min-height: 300px;
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.table-header-right {
  display: flex;
  gap: 8px;
}

.summary-sources {
  margin-top: 20px;

  .section-title {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary);
    margin: 0 0 12px 0;
  }

  .source-group {
    margin-bottom: 12px;
    padding: 10px 12px;
    background: var(--bg-page);
    border-radius: 6px;
  }

  .source-role-label {
    margin-bottom: 6px;

    .role-tag {
      font-weight: 600;
      color: var(--text-primary);
      margin-right: 8px;
    }

    .role-value {
      color: var(--text-secondary);
      font-size: 13px;
    }
  }

  .source-item {
    font-size: 13px;
    color: var(--text-secondary);
    padding-left: 16px;
    line-height: 1.8;

    .source-dept {
      color: var(--text-primary);
    }

    .source-value {
      margin: 0 4px;
      font-weight: 500;
    }

    .source-indicator {
      font-size: 12px;
    }
  }
}

.summary-empty {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 16px;
  padding: 10px 12px;
  background: var(--bg-page);
  border-radius: 6px;
  font-size: 13px;
  color: var(--text-secondary);
}
</style>
