<template>
  <div class="bill-detail-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <button class="back-btn" @click="handleBack">
          <Icon name="ArrowLeft" :size="16" />
          返回
        </button>
        <span class="bill-no">{{ bill?.billNo || '加载中...' }}</span>
        <el-tag v-if="bill?.status" :type="getStatusType(bill.status)" size="small">
          {{ getStatusLabel(bill.status) }}
        </el-tag>
      </div>
      <div class="header-actions">
        <el-button @click="handlePrint">
          <Icon name="Printer" :size="14" />
          打印
        </el-button>
        <el-button v-if="showApprovalBtn" type="primary" @click="showApprovalDialog">
          <Icon name="CheckCircle" :size="14" />
          审批
        </el-button>
        <el-button v-if="showResubmitBtn" type="primary" @click="handleResubmitApproval">
          <Icon name="RefreshCw" :size="14" />
          提交审批
        </el-button>
      </div>
    </div>

    <!-- 基本信息卡片 -->
    <div class="info-card card">
      <div class="card-header">
        <span class="card-title">
          <Icon name="FileText" :size="16" />
          基本信息
        </span>
        <!-- 审批状态按钮 -->
        <div v-if="bill?.approvalStatus" class="approval-status-wrapper" v-click-outside="closeApprovalPopover">
          <button class="approval-status-btn" :class="{ expanded: showApprovalPopover }" @click="toggleApprovalPopover">
            <span class="dot" :class="{ pending: bill?.approvalStatus === 'APPROVING' }"></span>
            <span>{{ approvalStatusText }}</span>
            <Icon name="ChevronDown" :size="14" class="arrow" />
          </button>
          <!-- 审批详情浮层 -->
          <div v-show="showApprovalPopover" class="approval-detail-popover">
            <div class="popover-header">审批进度</div>
            <div class="popover-body">
              <div class="progress-steps">
                <div
                  v-for="(step, index) in approvalSteps"
                  :key="index"
                  class="progress-step"
                  :class="{ completed: step.completed, rejected: step.status === 'REJECTED' }"
                >
                  <div class="step-icon" :class="step.status">
                    <Icon v-if="step.completed" name="Check" :size="12" />
                    <Icon v-else-if="step.status === 'REJECTED'" name="X" :size="12" />
                    <span v-else>{{ index + 1 }}</span>
                  </div>
                  <div class="step-content">
                    <div class="step-title">{{ step.nodeName }}</div>
                    <div v-if="step.completed && step.approverName" class="step-info">
                      {{ step.approverName }} · {{ step.approveTime }}
                    </div>
                    <div v-if="step.status === 'current'" class="step-info">等待审批...</div>
                    <div v-if="step.comment" class="step-comment">{{ step.comment }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div class="card-body">
        <div class="info-grid">
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">账单编号</span>
              <span class="info-value highlight">{{ bill?.billNo || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">合同编号</span>
              <span class="info-value">{{ bill?.contractNo || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">商户名称</span>
              <span class="info-value">{{ bill?.merchantName || '-' }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">品牌名称</span>
              <span class="info-value">{{ bill?.brandName || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">铺位位置</span>
              <span class="info-value">{{ bill?.assetName || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">期数</span>
              <span class="info-value">{{ bill?.periodNum ? `第 ${bill.periodNum} 期` : '-' }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">账单日期</span>
              <span class="info-value">{{ bill?.billDate || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">到期日期</span>
              <span class="info-value" :class="{ warning: isExpiring || isOverdue }">
                {{ bill?.dueDate || '-' }}
                <span v-if="isOverdue" class="tag-danger">逾期{{ bill.overdueDays }}天</span>
                <span v-else-if="isExpiring" class="tag-warning">即将到期</span>
              </span>
            </div>
            <div class="info-item">
              <span class="info-label">账单周期</span>
              <span class="info-value">{{ bill?.periodStart }} ~ {{ bill?.periodEnd }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">费用来源</span>
              <span class="info-value">{{ getFeeSourceLabel(bill?.feeSource) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">账单状态</span>
              <span class="info-value">
                <el-tag :type="getStatusType(bill?.status)" size="small">
                  {{ getStatusLabel(bill?.status) }}
                </el-tag>
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 费用明细 -->
    <div class="fee-section card">
      <div class="card-header">
        <span class="card-title">
          <Icon name="List" :size="16" />
          费用明细
        </span>
        <span class="fee-count">共 {{ feeList.length }} 项 · 滚动查看 ↓</span>
      </div>
      <div class="card-body">
        <div class="fee-table-wrapper">
          <table class="fee-table">
            <thead>
              <!-- 合计行 -->
              <tr class="summary-header">
                <th colspan="4">
                  <div class="summary-row">
                    <div class="summary-main">
                      <span class="summary-label">应收金额</span>
                      <span class="summary-amount">¥ {{ formatMoney(bill?.planAmount || 0) }}</span>
                    </div>
                    <div class="summary-sub">
                      <span>已收 <strong class="success">¥ {{ formatMoney(bill?.paidAmount || 0) }}</strong></span>
                      <span>滞纳金 <strong>¥ {{ formatMoney(bill?.lateFeeAmount || 0) }}</strong></span>
                      <span>欠款 <strong class="danger">¥ {{ formatMoney(outstandingAmount) }}</strong></span>
                    </div>
                  </div>
                </th>
              </tr>
              <tr>
                <th>费用项目</th>
                <th class="text-center">月份</th>
                <th class="text-center">铺位</th>
                <th class="text-right">金额</th>
              </tr>
            </thead>
            <tbody>
              <template v-for="group in feeGroups" :key="group.name">
                <tr class="fee-group-header">
                  <td colspan="4">
                    <div class="group-name">
                      <Icon :name="getGroupIcon(group.name)" :size="14" />
                      {{ group.name }}
                      <span class="group-badge">{{ group.items.length }} 项</span>
                    </div>
                  </td>
                </tr>
                <tr v-for="fee in group.items" :key="fee.id">
                  <td>{{ fee.feeItemName }}</td>
                  <td class="text-center">{{ fee.yearMonth }}</td>
                  <td class="text-center">{{ fee.assetName || '-' }}</td>
                  <td class="text-right amount-cell">¥ {{ formatMoney(fee.actualAmount) }}</td>
                </tr>
                <tr class="total-row">
                  <td colspan="3"><strong>{{ group.name }}小计</strong></td>
                  <td class="text-right amount-cell"><strong>¥ {{ formatMoney(group.total) }}</strong></td>
                </tr>
              </template>
              <el-empty v-if="feeList.length === 0" :description="'暂无费用数据'" :image-size="60" />
            </tbody>
          </table>
        </div>

        <!-- 备注 -->
        <div class="remark-section">
          <div class="remark-label">备注信息</div>
          <div class="remark-content" :class="{ empty: !bill?.remark }">
            {{ bill?.remark || '暂无备注信息' }}
          </div>
        </div>
      </div>
    </div>

    <!-- 底部信息栏 -->
    <div class="page-footer">
      <div class="footer-info">
        <span>
          <Icon name="Clock" :size="14" />
          创建于 {{ bill?.createTime || '-' }}
        </span>
        <span>
          <Icon name="User" :size="14" />
          创建人：{{ bill?.createBy || '-' }}
        </span>
        <span>
          <Icon name="Edit3" :size="14" />
          最后更新：{{ bill?.updateTime || '-' }}
        </span>
      </div>
    </div>

    <!-- 审批弹窗 -->
    <ApprovalForm
      v-model="approvalDialogVisible"
      :task-id="taskId"
      task-name="账单审批"
      @success="handleApprovalSuccess"
    />

    <!-- 打印预览 -->
    <PrintPreviewDialog
      v-model:visible="printDialogVisible"
      title="缴费通知单"
    >
      <HiprintRenderer
        v-if="printDialogVisible && billPrint.hasCustomTemplate.value"
        :template-json="billPrint.customTemplate.value"
        :print-data="billPrintData"
      />
      <BillPrintTemplate
        v-else-if="printDialogVisible && bill"
        :bill="bill"
        :fees="feeList"
      />
    </PrintPreviewDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { getFeesByBillId } from '@/api/merchant/contractMonthlyFee'
import { getProcessProgress, getApprovalRecordsByBusiness } from '@/api/workflow/instance'
import { getMyTodoByBusiness } from '@/api/workflow/task'
import ApprovalForm from '@/components/workflow/ApprovalForm.vue'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import BillPrintTemplate from '@/components/PrintPreview/templates/BillPrintTemplate.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 状态
const loading = ref(false)
const bill = ref(null)
const feeList = ref([])
const taskId = ref(null)
const showApprovalPopover = ref(false)
const approvalDialogVisible = ref(false)
const printDialogVisible = ref(false)
const approvalSteps = ref([])

// 打印相关
const billPrint = usePrintTemplate('BILL')
const billPrintData = ref({})

// 当前账单ID - 用于检测ID变化
const currentBillId = ref(route.params.id)

// 计算属性
const outstandingAmount = computed(() => {
  return (bill.value?.planAmount || 0) - (bill.value?.paidAmount || 0)
})

const isExpiring = computed(() => {
  if (!bill.value?.dueDate) return false
  const dueDate = new Date(bill.value.dueDate)
  const now = new Date()
  const diffDays = Math.ceil((dueDate - now) / (1000 * 60 * 60 * 24))
  return diffDays > 0 && diffDays <= 3 && bill.value?.status !== 'PAID'
})

const isOverdue = computed(() => {
  return bill.value?.overdueDays > 0
})

const showApprovalBtn = computed(() => {
  return taskId.value && bill.value?.approvalStatus === 'APPROVING'
})

// 显示提交审批按钮：账单状态为 PENDING 或 OVERDUE， 且未在审批中或已通过
// - approvalStatus 为空/null：首次提交
// - approvalStatus 为 REJECTED：驳回后重新提交
// - approvalStatus 为 PENDING：撤回后重新提交
// - 不显示：APPROVING（审批中）、APPROVED（已通过）
// - 只有账单创建人或管理员可以重新提交审批
const showResubmitBtn = computed(() => {
  const isBillStatusValid = bill.value?.status === 'PENDING' || bill.value?.status === 'OVERDUE'
  const approvalStatus = bill.value?.approvalStatus
  const canSubmit = !approvalStatus || approvalStatus === 'REJECTED' || approvalStatus === 'PENDING'
  // 只有账单创建人或管理员可以重新提交审批
  const isCreator = bill.value?.createBy === userStore.username
  const isAdmin = userStore.roles.includes('admin')
  return isBillStatusValid && canSubmit && (isCreator || isAdmin)
})

const approvalStatusText = computed(() => {
  if (!bill.value?.approvalStatus) return ''
  const completedCount = approvalSteps.value.filter(s => s.completed).length
  const totalCount = approvalSteps.value.length
  if (bill.value.approvalStatus === 'APPROVED') return '审批已通过'
  if (bill.value.approvalStatus === 'REJECTED') return '审批已驳回'
  return `${completedCount}/${totalCount} 步骤完成`
})

// 费用分组
const feeGroups = computed(() => {
  const groups = {}
  feeList.value.forEach(fee => {
    const groupName = fee.feeTypeName || '其他费用'
    if (!groups[groupName]) {
      groups[groupName] = { name: groupName, items: [], total: 0 }
    }
    groups[groupName].items.push(fee)
    groups[groupName].total += Number(fee.actualAmount || 0)
  })
  return Object.values(groups)
})

// 方法
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '0.00'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const getStatusType = (status) => {
  const types = {
    PLAN: '',
    PENDING: 'info',
    REVIEWING: 'warning',
    CONFIRMED: 'success',
    PARTIAL: 'warning',
    PAID: 'success',
    OVERDUE: 'danger'
  }
  return types[status] ?? 'info'
}

const getStatusLabel = (status) => {
  const labels = {
    PLAN: '计划中',
    PENDING: '待确认',
    REVIEWING: '审批中',
    CONFIRMED: '已确认',
    PARTIAL: '部分收款',
    PAID: '已收款',
    OVERDUE: '已逾期'
  }
  return labels[status] || status || '-'
}

const getFeeSourceLabel = (source) => {
  const labels = {
    CONTRACT: '合同生成',
    MANUAL: '手工录入',
    PLAN: '计划生成'
  }
  return labels[source] || source || '-'
}

const getGroupIcon = (name) => {
  const icons = {
    '租金': 'Home',
    '物业管理费': 'Building',
    '推广费': 'Star',
    '其他费用': 'MoreHorizontal'
  }
  return icons[name] || 'FileText'
}

const toggleApprovalPopover = () => {
  showApprovalPopover.value = !showApprovalPopover.value
}

const closeApprovalPopover = () => {
  showApprovalPopover.value = false
}

const showApprovalDialog = () => {
  approvalDialogVisible.value = true
}

const handleApprovalSuccess = () => {
  loadBillDetail()
  loadApprovalProgress()
}

// 重新提交审批
const handleResubmitApproval = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要提交审批吗？',
      '提交审批',
      { type: 'info' }
    )
  } catch {
    return
  }

  try {
    const res = await paymentPlanApi.submitBillApproval(bill.value.id)
    if (res.code === 200) {
      ElMessage.success('提交审批成功')
      loadBillDetail()
      loadApprovalProgress()
    } else {
      ElMessage.error(res.message || '提交审批失败')
    }
  } catch (error) {
    console.error('Submit approval failed:', error)
    ElMessage.error('提交审批失败')
  }
}

const handleBack = () => {
  // 返回上一页或待办列表
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/workflow/todo')
  }
}

const handlePrint = async () => {
  await billPrint.loadCustomTemplate()
  if (billPrint.hasCustomTemplate.value) {
    billPrintData.value = billPrint.mapData(bill.value, feeList.value)
  }
  printDialogVisible.value = true
}

// 加载账单详情
const loadBillDetail = async () => {
  const billId = route.params.id
  if (!billId) {
    ElMessage.error('账单ID不存在')
    return
  }

  loading.value = true
  try {
    // 加载账单信息
    const res = await paymentPlanApi.getById(billId)
    if (res.code === 200 && res.data) {
      bill.value = res.data
      // 加载费用明细
      await loadFees(billId)
      // 检查是否有待办任务
      await checkTodoTask(billId)
      // 加载审批进度
      if (res.data.approvalStatus === 'APPROVING' || res.data.approvalStatus === 'APPROVED' || res.data.approvalStatus === 'REJECTED') {
        await loadApprovalProgress()
      }
    } else {
      ElMessage.error('加载账单详情失败')
    }
  } catch (error) {
    console.error('Load bill detail failed:', error)
    ElMessage.error('加载账单详情失败')
  } finally {
    loading.value = false
  }
}

// 加载费用明细
const loadFees = async (billId) => {
  try {
    const res = await getFeesByBillId(billId)
    console.log('费用明细API返回:', res)
    if (res.code === 200) {
      feeList.value = res.data || []
      console.log('feeList:', feeList.value.length, feeList.value)
    }
  } catch (error) {
    console.error('Load fees failed:', error)
  }
}

// 检查待办任务
const checkTodoTask = async (billId) => {
  try {
    const res = await getMyTodoByBusiness({ businessType: 'BILL', businessId: billId })
    console.log('checkTodoTask response:', res)
    if (res.data) {
      taskId.value = res.data
      console.log('taskId set to:', taskId.value)
    } else {
      console.log('checkTodoTask: no taskId returned')
    }
  } catch (error) {
    console.error('checkTodoTask error:', error)
  }
}

// 加载审批进度
const loadApprovalProgress = async () => {
  try {
    let steps = []

    // 优先使用 approvalInstanceId 获取 nodeList（包含完整的 status 字段）
    if (bill.value?.approvalInstanceId) {
      const res = await getProcessProgress(bill.value.approvalInstanceId)
      if (res.code === 200 && res.data) {
        // nodeList 包含 nodeId, nodeName, status (PENDING/CURRENT/COMPLETED/REJECTED), assigneeName, completeTime, comment
        const nodeList = res.data.nodeList || []
        if (nodeList.length > 0) {
          steps = nodeList.map(node => ({
            nodeId: node.nodeId,
            nodeName: node.nodeName,
            approverName: node.assigneeName || '',
            approveTime: node.completeTime || '',
            comment: node.comment || '',
            status: node.status,
            completed: node.status === 'COMPLETED'
          }))
        }
      }
    } else if (bill.value?.id) {
      // 备用方案：通过业务类型和业务ID获取审批记录
      const res = await getApprovalRecordsByBusiness({ businessType: 'BILL', businessId: bill.value.id })
      if (res.code === 200 && res.data && res.data.length > 0) {
        // WfApprovalRecord 的 action 字段需要映射为 status
        steps = res.data
          .filter(r => r.action && r.action !== 'START')
          .map(record => ({
            nodeId: record.nodeId,
            nodeName: record.nodeName,
            approverName: record.operatorName || '',
            approveTime: record.operateTime || '',
            comment: record.comment || '',
            // action → status 映射: APPROVE→COMPLETED, REJECT→REJECTED
            status: record.action === 'APPROVE' ? 'COMPLETED' : (record.action === 'REJECT' ? 'REJECTED' : 'PENDING'),
            completed: record.action === 'APPROVE'
          }))
      }
    }

    if (steps.length > 0) {
      approvalSteps.value = steps
    }
  } catch (error) {
    console.error('Load approval progress failed:', error)
  }
}

// 自定义指令：点击外部关闭
const vClickOutside = {
  mounted(el, binding) {
    el._clickOutside = (event) => {
      if (!(el === event.target || el.contains(event.target))) {
        binding.value()
      }
    }
    document.addEventListener('click', el._clickOutside)
  },
  unmounted(el) {
    document.removeEventListener('click', el._clickOutside)
  }
}

// 监听路由参数变化，当ID改变时刷新数据（解决 keep-alive 缓存导致的数据不刷新问题）
watch(
  () => route.params.id,
  (newId, oldId) => {
    if (newId && newId !== oldId) {
      currentBillId.value = newId
      // 重置状态
      bill.value = null
      feeList.value = []
      taskId.value = null
      approvalSteps.value = []
      // 重新加载数据
      loadBillDetail()
    }
  }
)

onMounted(() => {
  loadBillDetail()
})
</script>

<style lang="scss" scoped>
.bill-detail-page {
  padding: 20px;
  width: 100%;
  box-sizing: border-box;
}

/* 页面头部 */
.page-header {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px 24px;
  margin-bottom: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: transparent;
  border: 1px solid var(--border-base);
  border-radius: var(--radius-base);
  color: var(--text-secondary);
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;

  &:hover {
    border-color: var(--primary);
    color: var(--primary);
  }
}

.bill-no {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.header-actions {
  display: flex;
  gap: 10px;
}

/* 卡片通用 */
.card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  overflow: hidden;
  margin-bottom: 16px;
}

/* 基本信息卡片 - 允许审批弹窗溢出 */
.info-card {
  overflow: visible;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  background: var(--bg-section);
  border-bottom: 1px solid var(--border-base);
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);

  .icon {
    color: var(--accent);
  }
}

.card-body {
  padding: 0;
}

/* 审批状态按钮 */
.approval-status-wrapper {
  position: relative;
}

.approval-status-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  background: rgba(45, 138, 86, 0.08);
  border: 1px solid rgba(45, 138, 86, 0.2);
  border-radius: var(--radius-base);
  color: var(--success);
  cursor: pointer;
  font-size: 13px;
  transition: all 0.2s;

  &:hover {
    background: rgba(45, 138, 86, 0.12);
  }

  .dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: var(--success);
  }

  .dot.pending {
    background: var(--warning);
    animation: blink 1.5s infinite;
  }

  .arrow {
    transition: transform 0.3s;
  }

  &.expanded .arrow {
    transform: rotate(180deg);
  }
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

/* 审批详情浮层 */
.approval-detail-popover {
  position: absolute;
  top: 100%;
  right: 0;
  margin-top: 8px;
  width: 360px;
  max-height: 400px;
  overflow-y: auto;
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.15);
  z-index: 1000;
}

.popover-header {
  padding: 12px 16px;
  border-bottom: 1px solid var(--border-light);
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.popover-body {
  padding: 16px;
}

.progress-steps {
  display: flex;
  flex-direction: column;
}

.progress-step {
  display: flex;
  gap: 12px;
  position: relative;

  &:not(:last-child)::after {
    content: '';
    position: absolute;
    left: 14px;
    top: 32px;
    bottom: 0;
    width: 2px;
    background: var(--border-light);
  }

  &.completed:not(:last-child)::after {
    background: var(--success);
  }

  &.rejected:not(:last-child)::after {
    background: var(--danger);
  }
}

.step-icon {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;

  &.completed {
    background: var(--success);
    color: white;
  }

  &.current {
    background: var(--primary);
    color: white;
  }

  &.pending {
    background: var(--border-light);
    color: var(--text-secondary);
  }

  &.REJECTED {
    background: var(--danger);
    color: white;
  }
}

.step-content {
  flex: 1;
  padding-bottom: 16px;
}

.step-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  margin-bottom: 2px;
}

.step-info {
  font-size: 12px;
  color: var(--text-secondary);
}

.step-comment {
  margin-top: 6px;
  padding: 8px 10px;
  background: var(--bg-section);
  border-radius: var(--radius-sm);
  font-size: 12px;
  color: var(--text-primary);
  border-left: 3px solid var(--success);
}

.progress-step.rejected .step-comment {
  border-left-color: var(--danger);
}

/* 信息网格 */
.info-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
}

.info-col {
  padding: 16px 20px;
  border-right: 1px solid var(--border-light);

  &:last-child {
    border-right: none;
  }
}

.info-item {
  display: flex;
  align-items: flex-start;
  padding: 6px 0;
}

.info-label {
  width: 64px;
  flex-shrink: 0;
  font-size: 12px;
  color: var(--text-secondary);
}

.info-value {
  flex: 1;
  font-size: 13px;
  color: var(--text-primary);

  &.highlight {
    font-weight: 600;
    color: var(--primary);
  }

  &.warning {
    color: var(--warning);
  }
}

.tag-danger {
  display: inline-block;
  margin-left: 4px;
  padding: 1px 6px;
  font-size: 10px;
  background: rgba(197, 48, 48, 0.1);
  color: var(--danger);
  border-radius: 3px;
}

.tag-warning {
  display: inline-block;
  margin-left: 4px;
  padding: 1px 6px;
  font-size: 10px;
  background: rgba(212, 132, 10, 0.1);
  color: var(--warning);
  border-radius: 3px;
}

/* 费用明细 */
.fee-count {
  font-size: 12px;
  color: var(--text-secondary);
}

.fee-table-wrapper {
  max-height: calc(100vh - 380px);
  overflow-y: auto;
}

.fee-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;

  th, td {
    padding: 12px 16px;
    text-align: left;
    border-bottom: 1px solid var(--border-light);
  }

  th {
    background: var(--bg-section);
    font-weight: 500;
    color: var(--text-secondary);
    font-size: 12px;
    position: sticky;
    top: 0;
    z-index: 1;
  }

  td {
    color: var(--text-primary);
  }

  tr:hover td {
    background: var(--bg-section);
  }

  .text-right { text-align: right; }
  .text-center { text-align: center; }

  .amount-cell {
    font-weight: 500;
    font-family: var(--font-family-number);
  }
}

/* 合计行 */
.summary-header {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-light) 100%);

  th {
    background: transparent;
    color: white;
    font-weight: 600;
    border-bottom: none;
    padding: 14px 16px;
  }
}

.summary-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.summary-main {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.summary-label {
  font-size: 13px;
  opacity: 0.85;
}

.summary-amount {
  font-size: 22px;
  font-weight: 700;
}

.summary-sub {
  display: flex;
  align-items: center;
  gap: 20px;
  font-size: 12px;
  font-weight: 400;

  span {
    opacity: 0.85;
  }

  strong {
    opacity: 1;

    &.success { color: #7DD3B5; }
    &.danger { color: #FFB4AB; }
  }
}

/* 分组标题 */
.fee-group-header {
  background: var(--bg-section);

  td {
    font-weight: 600;
    color: var(--text-primary);
    font-size: 12px;
    padding: 8px 16px;
  }
}

.group-name {
  display: flex;
  align-items: center;
  gap: 8px;
}

.group-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  background: var(--accent);
  color: white;
  border-radius: 10px;
  font-size: 11px;
}

/* 小计行 */
.total-row {
  background: rgba(196, 154, 108, 0.08);

  td {
    font-weight: 600;
    color: var(--primary);
    border-bottom: none;
  }
}

/* 备注 */
.remark-section {
  padding: 16px 20px;
  border-top: 1px solid var(--border-base);
}

.remark-label {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.remark-content {
  font-size: 13px;
  color: var(--text-primary);
  line-height: 1.6;
  padding: 12px 14px;
  background: var(--bg-section);
  border-radius: var(--radius-base);
  min-height: 50px;

  &.empty {
    color: var(--text-placeholder);
    font-style: italic;
  }
}

/* 底部信息栏 */
.page-footer {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 12px 24px;
}

.footer-info {
  display: flex;
  align-items: center;
  gap: 24px;
  font-size: 12px;
  color: var(--text-secondary);

  span {
    display: flex;
    align-items: center;
    gap: 6px;
  }
}

/* 响应式 */
@media (max-width: 1200px) {
  .info-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .info-col:nth-child(2) {
    border-right: none;
  }

  .info-col:nth-child(1),
  .info-col:nth-child(2) {
    border-bottom: 1px solid var(--border-light);
  }
}

@media (max-width: 768px) {
  .info-grid {
    grid-template-columns: 1fr;
  }

  .info-col {
    border-right: none;
    border-bottom: 1px solid var(--border-light);

    &:last-child {
      border-bottom: none;
    }
  }

  .summary-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .summary-sub {
    flex-wrap: wrap;
    gap: 12px;
  }
}
</style>
