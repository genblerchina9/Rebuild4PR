<template>
  <div class="app-container">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="handleFilterByStatus('CANDIDATE')">
          <div class="stat-icon candidate">
            <Target :size="24" />
          </div>
          <div class="stat-content">
            <div class="stat-value">{{ stats.candidateCount || 0 }}</div>
            <div class="stat-label">{{ t('merchant.formalPlacement.candidateIntentions') }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="handleFilterByStatus('PENDING')">
          <div class="stat-icon pending">
            <Clock :size="24" />
          </div>
          <div class="stat-content">
            <div class="stat-value">{{ stats.pendingCount || 0 }}</div>
            <div class="stat-label">{{ t('merchant.formalPlacement.pendingPlacements') }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="handleFilterByStatus('EFFECTIVE')">
          <div class="stat-icon effective">
            <CheckCircle :size="24" />
          </div>
          <div class="stat-content">
            <div class="stat-value">{{ stats.effectiveCount || 0 }}</div>
            <div class="stat-label">{{ t('merchant.formalPlacement.effectivePlacements') }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="handleFilterByStatus('CANCELLED')">
          <div class="stat-icon cancelled">
            <XCircle :size="24" />
          </div>
          <div class="stat-content">
            <div class="stat-value">{{ stats.cancelledCount || 0 }}</div>
            <div class="stat-label">{{ t('merchant.formalPlacement.cancelledPlacements') }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Tab 切换 -->
    <el-tabs v-model="activeTab" class="main-tabs" @tab-change="handleTabChange">
      <!-- 可落位意向 -->
      <el-tab-pane :label="t('merchant.formalPlacement.candidatesTab')" name="candidates">
        <el-table
          :data="candidateList"
          v-loading="candidateLoading"
          border
          stripe
          :empty-text="t('common.noData')"
        >
          <el-table-column :label="t('merchant.formalPlacement.intentionNo')" prop="intentionNo" width="140" />
          <el-table-column :label="t('merchant.formalPlacement.brandName')" prop="brandName" min-width="120" />
          <el-table-column :label="t('merchant.formalPlacement.merchantName')" prop="merchantName" min-width="120" />
          <el-table-column :label="t('merchant.formalPlacement.shopName')" prop="shopName" min-width="120" />
          <el-table-column :label="t('merchant.formalPlacement.proposedRent')" prop="proposedRent" width="100" align="right">
            <template #default="{ row }">
              {{ row.proposedRent ? `¥${row.proposedRent}` : '-' }}
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.formalPlacement.depositStatus')" width="100">
            <template #default="{ row }">
              <el-tag :type="row.depositReceived ? 'success' : 'warning'" size="small">
                {{ row.depositReceived ? t('common.yes') : t('common.no') }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('common.operation')" width="120" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" size="small" @click="handleCreatePlacement(row)">
                {{ t('merchant.formalPlacement.createPlacement') }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="pagination-container">
          <el-pagination
            v-model:current-page="candidateQuery.page"
            v-model:page-size="candidateQuery.size"
            :total="candidateTotal"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            @size-change="loadCandidates"
            @current-change="loadCandidates"
          />
        </div>
      </el-tab-pane>

      <!-- 落位记录 -->
      <el-tab-pane :label="t('merchant.formalPlacement.placementsTab')" name="placements">
        <!-- 搜索栏 -->
        <el-form :inline="true" class="search-form">
          <el-form-item :label="t('merchant.formalPlacement.keyword')">
            <el-input
              v-model="placementQuery.keyword"
              :placeholder="t('common.inputPlaceholder')"
              clearable
              @keyup.enter="loadPlacements"
            />
          </el-form-item>
          <el-form-item :label="t('merchant.formalPlacement.statusLabel')">
            <el-select v-model="placementQuery.status" :placeholder="t('common.all')" clearable style="width: 140px">
              <el-option
                v-for="item in statusOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="loadPlacements">
              <Search :size="14" style="margin-right: 4px" />
              {{ t('common.search') }}
            </el-button>
            <el-button @click="resetPlacementQuery">
              <RefreshCw :size="14" style="margin-right: 4px" />
              {{ t('common.reset') }}
            </el-button>
          </el-form-item>
        </el-form>

        <el-table
          :data="placementList"
          v-loading="placementLoading"
          border
          stripe
          :empty-text="t('common.noData')"
        >
          <el-table-column :label="t('merchant.formalPlacement.placementNo')" prop="placementNo" width="160" />
          <el-table-column :label="t('merchant.formalPlacement.intentionNo')" prop="intentionNo" width="160" />
          <el-table-column :label="t('merchant.formalPlacement.brandName')" prop="brandName" min-width="120" />
          <el-table-column :label="t('merchant.formalPlacement.shopName')" prop="shopName" min-width="120" />
          <el-table-column :label="t('merchant.formalPlacement.merchantName')" prop="merchantName" min-width="120" />
          <el-table-column :label="t('merchant.formalPlacement.startDate')" prop="startDate" width="110" />
          <el-table-column :label="t('merchant.formalPlacement.statusLabel')" prop="placementStatus" width="100">
            <template #default="{ row }">
              <el-tag :type="getStatusType(row.placementStatus)" size="small">
                {{ getStatusLabel(row.placementStatus) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('common.createTime')" prop="createTime" width="160" />
          <el-table-column :label="t('common.operation')" width="120" fixed="right" align="left">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 4px;">
                <el-button type="primary" link size="small" @click="handleViewPlacement(row)">
                  {{ t('common.detail') }}
                </el-button>
                <el-dropdown v-if="row.placementStatus === 'PLACED'" trigger="click" @command="(cmd) => handlePlacementCommand(cmd, row)">
                  <el-button link type="primary" size="small">
                    <MoreVertical :size="16" />
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="effect">
                        <CheckCircle :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                        {{ t('merchant.formalPlacement.effect') }}
                      </el-dropdown-item>
                      <el-dropdown-item command="cancel">
                        <XCircle :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                        {{ t('merchant.formalPlacement.cancelPlacement') }}
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div class="pagination-container">
          <el-pagination
            v-model:current-page="placementQuery.page"
            v-model:page-size="placementQuery.size"
            :total="placementTotal"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            @size-change="loadPlacements"
            @current-change="loadPlacements"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 创建落位弹窗 -->
    <el-dialog
      v-model="createDialogVisible"
      :title="t('merchant.formalPlacement.createPlacement')"
      width="700px"
      append-to-body
      destroy-on-close
    >
      <!-- 校验结果提示 -->
      <el-alert
        v-if="validateResult && !validateResult.valid"
        :title="validateResult.message"
        type="error"
        show-icon
        :closable="false"
        style="margin-bottom: 16px"
      />

      <!-- 意向信息展示 -->
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('merchant.formalPlacement.intentionNo')">
          {{ selectedIntention?.intentionNo || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.shopName')">
          {{ selectedIntention?.shopName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.merchantName')">
          {{ selectedIntention?.merchantName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.brandName')">
          {{ selectedIntention?.brandName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.proposedRent')">
          {{ selectedIntention?.proposedRent != null ? `¥${selectedIntention.proposedRent}` : '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.depositStatus')">
          <el-tag :type="selectedIntention?.depositReceived ? 'success' : 'warning'" size="small">
            {{ selectedIntention?.depositReceived ? t('common.yes') : t('common.no') }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <el-divider />

      <el-form
        ref="createFormRef"
        :model="createForm"
        :rules="createRules"
        label-width="100px"
        :disabled="validateLoading || (validateResult && !validateResult.valid)"
      >
        <el-form-item :label="t('merchant.formalPlacement.startDate')" prop="startDate">
          <el-date-picker
            v-model="createForm.startDate"
            type="date"
            :placeholder="t('common.selectPlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.formalPlacement.engineeringReqs')" prop="engineeringRequirements">
          <el-input
            v-model="createForm.engineeringRequirements"
            type="textarea"
            :rows="3"
            :placeholder="t('common.inputPlaceholder')"
          />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input
            v-model="createForm.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('common.inputPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button
          type="primary"
          @click="handleConfirmCreate"
          :loading="createLoading"
          :disabled="validateLoading || (validateResult && !validateResult.valid)"
        >
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 落位详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="t('merchant.formalPlacement.placementDetail')"
      width="700px"
      append-to-body
    >
      <el-descriptions :column="2" border v-if="selectedPlacement">
        <el-descriptions-item :label="t('merchant.formalPlacement.placementNo')">
          {{ selectedPlacement.placementNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.statusLabel')">
          <el-tag :type="getStatusType(selectedPlacement.placementStatus)" size="small">
            {{ getStatusLabel(selectedPlacement.placementStatus) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.intentionNo')">
          {{ selectedPlacement.intentionNo || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.brandName')">
          {{ selectedPlacement.brandName }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.merchantName')">
          {{ selectedPlacement.merchantName }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.shopName')">
          {{ selectedPlacement.shopName }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.proposedRent')">
          {{ selectedPlacement.proposedRent != null ? `¥${selectedPlacement.proposedRent}` : '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.startDate')">
          {{ selectedPlacement.startDate || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.engineeringReqs')" :span="2">
          {{ selectedPlacement.engineeringRequirements || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('common.remark')" :span="2">
          {{ selectedPlacement.remark || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('common.createTime')">
          {{ selectedPlacement.createTime }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.formalPlacement.effectiveTime')">
          {{ selectedPlacement.effectiveTime || '-' }}
        </el-descriptions-item>
        <el-descriptions-item v-if="selectedPlacement.cancelReason" :label="t('merchant.formalPlacement.cancelReason')" :span="2">
          {{ selectedPlacement.cancelReason }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 取消落位弹窗 -->
    <el-dialog
      v-model="cancelDialogVisible"
      :title="t('merchant.formalPlacement.cancelPlacement')"
      width="500px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="cancelFormRef" :model="cancelForm" :rules="cancelRules" label-width="100px">
        <el-form-item :label="t('merchant.formalPlacement.cancelReason')" prop="reason">
          <el-input
            v-model="cancelForm.reason"
            type="textarea"
            :rows="4"
            :placeholder="t('common.inputPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="danger" @click="handleConfirmCancel" :loading="cancelLoading">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getCandidates,
  getFormalPlacementPage,
  validatePlacement,
  createFormalPlacement,
  effectPlacement,
  cancelPlacement,
  generateFormalPlacementNo
} from '@/api/merchant/placement'

const { t } = useI18n()
const route = useRoute()

// 统计数据
const stats = ref({
  candidateCount: 0,
  pendingCount: 0,
  effectiveCount: 0,
  cancelledCount: 0
})

// Tab 状态
const activeTab = ref('candidates')

// 可落位意向列表
const candidateLoading = ref(false)
const candidateList = ref([])
const candidateTotal = ref(0)
const candidateQuery = reactive({
  page: 1,
  size: 10
})

// 落位记录列表
const placementLoading = ref(false)
const placementList = ref([])
const placementTotal = ref(0)
const placementQuery = reactive({
  page: 1,
  size: 10,
  keyword: '',
  status: ''
})

// 状态选项
const statusOptions = computed(() => [
  { label: t('merchant.formalPlacement.statusPending'), value: 'PLACED' },
  { label: t('merchant.formalPlacement.statusEffective'), value: 'EFFECTIVE' },
  { label: t('merchant.formalPlacement.statusCancelled'), value: 'CANCELLED' }
])

// 弹窗状态
const createDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const cancelDialogVisible = ref(false)

// 选中的意向
const selectedIntention = ref(null)

// 校验状态
const validateLoading = ref(false)
const validateResult = ref(null)

// 创建表单
const createFormRef = ref(null)
const createLoading = ref(false)
const createForm = ref({
  intentionId: null,
  shopId: null,
  placementNo: '',
  startDate: '',
  engineeringRequirements: '',
  remark: ''
})
const createRules = computed(() => ({
  startDate: [{ required: true, message: t('common.selectRequired'), trigger: 'change' }]
}))

// 取消表单
const cancelFormRef = ref(null)
const cancelLoading = ref(false)
const cancelForm = ref({ reason: '' })
const selectedPlacement = ref(null)
const cancelRules = computed(() => ({
  reason: [{ required: true, message: t('common.inputRequired'), trigger: 'blur' }]
}))

// 加载可落位意向
async function loadCandidates() {
  candidateLoading.value = true
  try {
    const res = await getCandidates()
    candidateList.value = res.data || []
    candidateTotal.value = candidateList.value.length
    // 更新统计
    stats.value.candidateCount = candidateList.value.length
  } catch (error) {
    console.error('Load candidates error:', error)
  } finally {
    candidateLoading.value = false
  }
}

// 加载落位记录
async function loadPlacements() {
  placementLoading.value = true
  try {
    const res = await getFormalPlacementPage({
      page: placementQuery.page,
      size: placementQuery.size,
      keyword: placementQuery.keyword || undefined,
      status: placementQuery.status || undefined
    })
    placementList.value = res.data?.records || []
    placementTotal.value = res.data?.total || 0
    // 更新统计
    stats.value.pendingCount = placementList.value.filter(p => p.placementStatus === 'PLACED').length
    stats.value.effectiveCount = placementList.value.filter(p => p.placementStatus === 'EFFECTIVE').length
    stats.value.cancelledCount = placementList.value.filter(p => p.placementStatus === 'CANCELLED').length
  } catch (error) {
    console.error('Load placements error:', error)
  } finally {
    placementLoading.value = false
  }
}

// Tab 切换
function handleTabChange(tab) {
  if (tab === 'candidates') {
    loadCandidates()
  } else {
    loadPlacements()
  }
}

// 统计卡片筛选
function handleFilterByStatus(status) {
  if (status === 'CANDIDATE') {
    activeTab.value = 'candidates'
    loadCandidates()
  } else {
    activeTab.value = 'placements'
    placementQuery.status = status
    loadPlacements()
  }
}

// 重置查询
function resetPlacementQuery() {
  placementQuery.keyword = ''
  placementQuery.status = ''
  placementQuery.page = 1
  loadPlacements()
}

// 创建落位
async function handleCreatePlacement(row) {
  selectedIntention.value = row
  validateResult.value = null
  validateLoading.value = true

  try {
    // 生成落位编号
    const noRes = await generateFormalPlacementNo()
    const _intentionId = row.intentionId || row.id
    const _shopId = row.shopId || row.assetId
    createForm.value = {
      intentionId: _intentionId,
      shopId: _shopId,
      startDate: null,
      engineeringRequirements: '',
      remark: ''
    }

    // 校验是否可以落位
    const validateRes = await validatePlacement(_intentionId, _shopId)
    validateResult.value = validateRes.data || { valid: true }
  } catch (error) {
    console.error('Validate error:', error)
    validateResult.value = { valid: false, message: t('merchant.formalPlacement.validateError') }
  } finally {
    validateLoading.value = false
  }

  createDialogVisible.value = true
}

// 确认创建
async function handleConfirmCreate() {
  try {
    await createFormRef.value.validate()
  } catch {
    return
  }

  createLoading.value = true
  try {
    await createFormalPlacement(createForm.value)
    ElMessage.success(t('common.saveSuccess'))
    createDialogVisible.value = false
    loadCandidates()
    loadPlacements()
  } catch (error) {
    console.error('Create placement error:', error)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    createLoading.value = false
  }
}

// 落位记录操作命令
function handlePlacementCommand(command, row) {
  if (command === 'effect') {
    handleEffectPlacement(row)
  } else if (command === 'cancel') {
    handleCancelPlacement(row)
  }
}

// 查看详情
function handleViewPlacement(row) {
  selectedPlacement.value = row
  detailDialogVisible.value = true
}

// 生效落位
async function handleEffectPlacement(row) {
  try {
    await ElMessageBox.confirm(
      t('merchant.formalPlacement.effectConfirm'),
      t('common.confirm'),
      { type: 'warning' }
    )
    await effectPlacement(row.id)
    ElMessage.success(t('common.saveSuccess'))
    loadPlacements()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Effect placement error:', error)
      ElMessage.error(t('common.saveFailed'))
    }
  }
}

// 取消落位
function handleCancelPlacement(row) {
  selectedPlacement.value = row
  cancelForm.value = { reason: '' }
  cancelDialogVisible.value = true
}

// 确认取消
async function handleConfirmCancel() {
  try {
    await cancelFormRef.value.validate()
  } catch {
    return
  }

  cancelLoading.value = true
  try {
    await cancelPlacement(selectedPlacement.value.id, cancelForm.value.reason)
    ElMessage.success(t('common.saveSuccess'))
    cancelDialogVisible.value = false
    loadPlacements()
  } catch (error) {
    console.error('Cancel placement error:', error)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    cancelLoading.value = false
  }
}

// 状态标签
function getStatusType(status) {
  const map = {
    PLACED: 'warning',
    EFFECTIVE: 'success',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

function getStatusLabel(status) {
  const opt = statusOptions.value.find(s => s.value === status)
  return opt ? opt.label : status
}

// 初始化
onMounted(async () => {
  await loadCandidates()

  // 从意向页面跳转过来时，自动查找该意向并打开创建弹窗
  const intentionId = route.query.intentionId
  if (intentionId) {
    const target = candidateList.value.find(c => String(c.intentionId) == String(intentionId))
    if (target) {
      handleCreatePlacement(target)
    }
  }
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}

.stat-cards {
  margin-bottom: 20px;
}

.stat-card {
  cursor: pointer;
  transition: all 0.3s;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.stat-icon.candidate {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.stat-icon.pending {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.stat-icon.effective {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.stat-icon.cancelled {
  background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%);
  color: #666;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
}

.main-tabs {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 16px;
}

.search-form {
  margin-bottom: 16px;
}

.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.validate-alert {
  margin-bottom: 16px;
}

.intention-info {
  margin-bottom: 0;
}
</style>
