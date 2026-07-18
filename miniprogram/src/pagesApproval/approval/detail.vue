<template>
  <view class="detail-page">
    <!-- 加载状态 -->
    <view v-if="loading" class="page-loading">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <!-- 内容 -->
    <template v-else>
      <!-- 紫渐变状态头 -->
      <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
        <view class="decor"></view>
        <view class="g-top">
          <view class="g-back" @tap="goBack">
            <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
          </view>
          <text class="g-title">审批详情</text>
          <view class="g-placeholder"></view>
        </view>
        <view class="g-body">
          <text class="g-name">{{ task.businessTitle || getBizTypeLabel(task.businessType) || '审批详情' }}</text>
          <view class="g-meta">
            <view :class="['badge', 'badge--' + headerBadgeType]">
              <text>{{ headerText }}</text>
            </view>
            <text v-if="task.dueDate" class="g-due" :class="{ 'overdue': isOverdue }">截止 {{ formatDate(task.dueDate, 'MM-DD HH:mm') }}</text>
          </view>
        </view>
      </view>

      <scroll-view scroll-y class="detail-scroll">
        <!-- 业务信息 -->
        <view class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">业务信息</text>
          </view>
          <view class="info-card">
            <view class="info-row">
              <text class="info-key">流程编号</text>
              <text class="info-val info-val--id">{{ task.processInstanceId || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">业务类型</text>
              <text class="info-val">{{ getBizTypeLabel(task.businessType) }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">标题</text>
              <text class="info-val">{{ task.businessTitle || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">任务名称</text>
              <text class="info-val">{{ task.taskName || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">接收时间</text>
              <text class="info-val">{{ formatDate(task.receiveTime, 'YYYY-MM-DD HH:mm') }}</text>
            </view>
            <view v-if="task.dueDate" class="info-row">
              <text class="info-key">截止时间</text>
              <text class="info-val" :class="{ 'text-danger': isOverdue }">{{ formatDate(task.dueDate, 'YYYY-MM-DD HH:mm') }}</text>
            </view>
            <view v-if="task.completeTime" class="info-row">
              <text class="info-key">处理时间</text>
              <text class="info-val">{{ formatDate(task.completeTime, 'YYYY-MM-DD HH:mm') }}</text>
            </view>
            <view v-if="task.comment" class="info-row">
              <text class="info-key">审批意见</text>
              <text class="info-val">{{ task.comment }}</text>
            </view>
          </view>
        </view>

        <!-- 审批历史 -->
        <view class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">审批历史</text>
          </view>
          <view v-if="history.length > 0" class="info-card tl-card">
            <view
              v-for="(record, idx) in history"
              :key="idx"
              class="tl-item"
            >
              <view class="tl-left">
                <view class="tl-dot" :class="getTimelineDotClass(record)">
                  <AppIcon
                    v-if="getTimelineIcon(record)"
                    :name="getTimelineIcon(record)"
                    :color="getTimelineIconColor(record)"
                    :size="24"
                  />
                </view>
                <view v-if="idx < history.length - 1" class="tl-line"></view>
              </view>
              <view class="tl-content">
                <view class="tl-header">
                  <text class="tl-title">{{ record.taskName || '审批节点' }}</text>
                  <view v-if="record.action" :class="['tl-action', 'act-' + getActionPlain(record.action)]">
                    <text>{{ getActionLabel(record) }}</text>
                  </view>
                </view>
                <text class="tl-operator">{{ record.assigneeName || '-' }}</text>
                <text class="tl-time">{{ formatDate(record.completeTime || record.receiveTime, 'YYYY-MM-DD HH:mm') }}</text>
                <text v-if="record.comment" class="tl-comment">{{ record.comment }}</text>
              </view>
            </view>
          </view>
          <view v-else class="empty-card">
            <text>暂无审批记录</text>
          </view>
        </view>

        <view class="bottom-spacer"></view>
      </scroll-view>

      <!-- 底部操作栏(仅待办) -->
      <view v-if="isPending" class="bottom-actions">
        <view class="action-btn btn-reject" @tap="handleReject">
          <text>驳回</text>
        </view>
        <view class="action-btn btn-approve" @tap="handleApprove">
          <text>通过</text>
        </view>
      </view>

      <!-- 意见输入弹窗 -->
      <view v-if="showCommentModal" class="modal-mask" @tap="showCommentModal = false">
        <view class="modal-content" @tap.stop>
          <text class="modal-title">{{ commentAction === 'APPROVE' ? '审批通过' : '驳回原因' }}</text>
          <textarea
            class="modal-textarea"
            v-model="commentText"
            :placeholder="commentAction === 'APPROVE' ? '请输入审批意见（选填）' : '请输入驳回原因'"
            :maxlength="200"
          ></textarea>
          <view class="modal-actions">
            <view class="modal-btn modal-cancel" @tap="showCommentModal = false">
              <text>取消</text>
            </view>
            <view class="modal-btn modal-confirm" @tap="submitAction">
              <text>确认</text>
            </view>
          </view>
        </view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getTaskDetail, completeTask, getDoneTasks } from '../api/task'
import { formatDate } from '@/utils/format'

var taskId = ref('')
var task = ref({})
var history = ref([])
var loading = ref(false)
var submitting = ref(false)
var showCommentModal = ref(false)
var commentAction = ref('')
var commentText = ref('')

// 状态栏高度
var statusBarPx = ref(0)

// 业务类型映射
var bizTypeMap = {
  CONTRACT: '合同审批',
  BILLING: '账单审批',
  RENOVATION: '筹备审批',
  INTENTION: '意向审批',
  TERMINATION: '终止审批',
  WORK_ORDER: '工单审批'
}

function getBizTypeLabel(type) {
  return bizTypeMap[type] || type || '审批'
}

var isPending = computed(function() {
  return task.value.taskStatus === 'PENDING'
})

var isOverdue = computed(function() {
  if (!task.value.dueDate) return false
  return new Date(task.value.dueDate).getTime() < Date.now()
})

var headerType = computed(function() {
  if (task.value.taskStatus === 'PENDING') return 'warning'
  if (task.value.action === 'APPROVE') return 'success'
  if (task.value.action === 'REJECT') return 'danger'
  return 'info'
})

var headerBadgeType = computed(function() {
  return headerType.value
})

var headerIcon = computed(function() {
  if (task.value.taskStatus === 'PENDING') return 'hourglass'
  if (task.value.action === 'APPROVE') return 'check'
  if (task.value.action === 'REJECT') return 'close'
  return 'info'
})

var headerText = computed(function() {
  if (task.value.taskStatus === 'PENDING') return '待审批'
  if (task.value.action === 'APPROVE') return '已通过'
  if (task.value.action === 'REJECT') return '已驳回'
  if (task.value.action === 'TRANSFER') return '已转办'
  return '已处理'
})

function getActionLabel(record) {
  if (record.action === 'APPROVE') return '通过'
  if (record.action === 'REJECT') return '驳回'
  if (record.action === 'TRANSFER') return '转办'
  if (record.taskStatus === 'PENDING') return '待处理'
  return '已处理'
}

function getActionPlain(action) {
  var a = (action || '').toLowerCase()
  if (a === 'approve') return 'approve'
  if (a === 'reject') return 'reject'
  if (a === 'transfer') return 'transfer'
  return 'done'
}

function getTimelineDotClass(record) {
  if (record.action === 'APPROVE') return 'dot-success'
  if (record.action === 'REJECT') return 'dot-danger'
  if (record.taskStatus === 'PENDING') return 'dot-active'
  return ''
}

/**
 * 审批时间线节点图标语义名
 * @param {object} record
 * @returns {string}
 */
function getTimelineIcon(record) {
  if (record.action === 'APPROVE') return 'check'
  if (record.action === 'REJECT') return 'close'
  if (record.taskStatus === 'PENDING') return 'clock'
  return 'info'
}

/**
 * 按节点背景选择可读的图标色（浅底用深色，深底用白色）
 * @param {object} record
 * @returns {string}
 */
function getTimelineIconColor(record) {
  if (record.action === 'APPROVE') return '#33A45E'
  if (record.action === 'REJECT') return '#F5483B'
  if (record.taskStatus === 'PENDING') return '#FFFFFF'
  return '#722ED1'
}

function goBack() {
  uni.navigateBack()
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
})

onLoad(function(options) {
  taskId.value = options.id
  loadDetail()
})

async function loadDetail() {
  if (!taskId.value) return
  loading.value = true
  try {
    var res = await getTaskDetail(taskId.value)
    task.value = res.data || {}
    // 加载同一流程实例的审批历史
    await loadHistory()
  } catch (e) {
    // request.js 已统一处理错误提示
  } finally {
    loading.value = false
  }
}

async function loadHistory() {
  // 尝试通过已办接口获取同一流程的审批记录
  if (!task.value.processInstanceId) {
    history.value = []
    return
  }
  try {
    var res = await getDoneTasks({ page: 1, size: 50, processInstanceId: task.value.processInstanceId })
    var data = res.data
    if (data && data.records) {
      history.value = data.records
    } else if (Array.isArray(data)) {
      history.value = data
    } else {
      history.value = []
    }
  } catch (e) {
    history.value = []
  }
}

function handleApprove() {
  commentAction.value = 'APPROVE'
  commentText.value = ''
  showCommentModal.value = true
}

function handleReject() {
  commentAction.value = 'REJECT'
  commentText.value = ''
  showCommentModal.value = true
}

async function submitAction() {
  if (commentAction.value === 'REJECT' && !commentText.value.trim()) {
    uni.showToast({ title: '请输入驳回原因', icon: 'none' })
    return
  }
  if (submitting.value) return
  submitting.value = true
  try {
    await completeTask(taskId.value, {
      action: commentAction.value,
      comment: commentText.value.trim() || null
    })
    showCommentModal.value = false
    uni.showToast({
      title: commentAction.value === 'APPROVE' ? '审批通过' : '已驳回',
      icon: 'success'
    })
    // 刷新详情
    setTimeout(function() {
      loadDetail()
    }, 500)
  } catch (e) {
    uni.showToast({ title: '操作失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

</script>

<style lang="scss" scoped>
.detail-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 加载 */
.page-loading {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
}
.loading-spinner {
  width: 56rpx; height: 56rpx;
  border: 4rpx solid #E5E8EE;
  border-top-color: #722ED1;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
.loading-text {
  font-size: 26rpx;
  color: #9AA3B2;
}

/* 紫渐变状态头 */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #9B8CFF 0%, #722ED1 100%);
  padding-bottom: 48rpx;
  border-radius: 0 0 44rpx 44rpx;
  overflow: hidden;
  flex-shrink: 0;
}
.decor {
  position: absolute;
  top: -120rpx; right: -80rpx;
  width: 320rpx; height: 320rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
  border-radius: 50%;
}
.g-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24rpx 24rpx;
  position: relative;
  z-index: 2;
}
.g-back {
  width: 64rpx; height: 64rpx;
  border-radius: 50%;
  background: rgba(255,255,255,0.22);
  display: flex;
  align-items: center;
  justify-content: center;
}
.g-back-icon {
  font-size: 44rpx;
  color: #fff;
  font-weight: 300;
  line-height: 1;
  margin-top: -4rpx;
}
.g-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #fff;
}
.g-placeholder {
  width: 64rpx;
}
.g-body {
  padding: 8rpx 36rpx 0;
  position: relative;
  z-index: 2;
}
.g-name {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: #fff;
  line-height: 1.3;
}
.g-meta {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 18rpx;
}
.g-due {
  font-size: 24rpx;
  color: rgba(255,255,255,0.85);
}
.g-due.overdue {
  color: #FFD9D4;
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 6rpx 20rpx;
  border-radius: 20rpx;
  font-size: 24rpx;
  font-weight: 600;
}
.badge--warning { background: #FFF1E0; color: #FA8C16; }
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--danger { background: #FFEEEE; color: #F5483B; }
.badge--info { background: rgba(255,255,255,0.28); color: #fff; }

/* 滚动内容 */
.detail-scroll {
  flex: 1;
}

/* 区块 */
.sec {
  margin: 28rpx 28rpx 0;
}
.sec-head {
  display: flex;
  align-items: center;
  margin-bottom: 16rpx;
}
.sec-bar {
  width: 8rpx; height: 30rpx;
  background: #722ED1;
  border-radius: 6rpx;
  margin-right: 14rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #1A1F36;
}

/* 信息卡 */
.info-card {
  background: #fff;
  border-radius: 32rpx;
  padding: 8rpx 28rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.info-row {
  display: flex;
  padding: 24rpx 0;
  font-size: 28rpx;
}
.info-row:not(:last-child) {
  border-bottom: 1rpx solid #F6F7F9;
}
.info-key {
  color: #9AA3B2;
  width: 168rpx;
  flex-shrink: 0;
  font-size: 28rpx;
}
.info-val {
  color: #1A1F36;
  flex: 1;
  text-align: right;
  font-weight: 500;
}
.info-val--id {
  font-family: monospace;
  font-size: 24rpx;
  color: #9AA3B2;
}
.text-danger {
  color: #F5483B !important;
}

/* 时间线卡 */
.tl-card {
  padding: 28rpx;
}
.tl-item {
  display: flex;
  gap: 24rpx;
  position: relative;
  padding-bottom: 36rpx;
}
.tl-item:last-child {
  padding-bottom: 0;
}
.tl-left {
  display: flex;
  flex-direction: column;
  align-items: center;
}
.tl-dot {
  width: 40rpx;
  height: 40rpx;
  border-radius: 50%;
  background: #F3EEFF;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.tl-dot.dot-success {
  background: #EAFBEF;
}
.tl-dot.dot-danger {
  background: #FFEEEE;
}
.tl-dot.dot-active {
  background: #722ED1;
}
.tl-dot-text {
  font-size: 22rpx;
  color: #722ED1;
}
.tl-dot.dot-success .tl-dot-text { color: #33A45E; }
.tl-dot.dot-danger .tl-dot-text { color: #F5483B; }
.tl-dot.dot-active .tl-dot-text { color: #fff; }
.tl-line {
  width: 2rpx;
  flex: 1;
  background: #E5E8EE;
  margin-top: 8rpx;
  min-height: 20rpx;
}
.tl-content {
  flex: 1;
  min-width: 0;
  padding-top: 2rpx;
}
.tl-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12rpx;
}
.tl-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
  flex: 1;
}
.tl-action {
  font-size: 20rpx;
  padding: 4rpx 14rpx;
  border-radius: 12rpx;
  flex-shrink: 0;
}
.act-approve { background: #EAFBEF; color: #33A45E; }
.act-reject { background: #FFEEEE; color: #F5483B; }
.act-transfer { background: #EBF3FF; color: #3B6FE0; }
.act-done { background: #F2F4F8; color: #6E7585; }
.tl-operator {
  display: block;
  font-size: 24rpx;
  color: #5A6273;
  margin-top: 6rpx;
}
.tl-time {
  display: block;
  font-size: 22rpx;
  color: #B8BFCC;
  margin-top: 4rpx;
}
.tl-comment {
  display: block;
  font-size: 24rpx;
  color: #5A6273;
  margin-top: 10rpx;
  padding: 14rpx 18rpx;
  background: #F6F7F9;
  border-radius: 14rpx;
  line-height: 1.5;
}

/* 空卡 */
.empty-card {
  background: #fff;
  border-radius: 32rpx;
  padding: 48rpx 0;
  text-align: center;
  font-size: 26rpx;
  color: #9AA3B2;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}

/* 底部间距 */
.bottom-spacer {
  height: 200rpx;
}

/* 底部操作栏 */
.bottom-actions {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #fff;
  padding: 18rpx 28rpx;
  padding-bottom: calc(18rpx + env(safe-area-inset-bottom));
  display: flex;
  gap: 18rpx;
  box-shadow: 0 -4rpx 24rpx rgba(28,34,48,0.06);
  border-top: 1rpx solid #F2F4F8;
  z-index: 49;
}
.action-btn {
  flex: 1;
  height: 92rpx;
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: 600;
}
.action-btn:active {
  opacity: 0.85;
}
.btn-approve {
  background: linear-gradient(135deg, #9B8CFF, #722ED1);
  color: #fff;
  flex: 2;
  box-shadow: 0 8rpx 20rpx rgba(114,46,209,0.28);
}
.btn-reject {
  background: #FFEEEE;
  color: #F5483B;
  border: 2rpx solid #F5483B;
  box-sizing: border-box;
}

/* 意见弹窗 */
.modal-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 999;
}
.modal-content {
  width: 600rpx;
  background: #fff;
  border-radius: 28rpx;
  padding: 40rpx;
}
.modal-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  color: #1A1F36;
  text-align: center;
  margin-bottom: 24rpx;
}
.modal-textarea {
  width: 100%;
  height: 200rpx;
  border: 2rpx solid #E5E8EE;
  border-radius: 16rpx;
  padding: 18rpx;
  font-size: 28rpx;
  color: #1A1F36;
  box-sizing: border-box;
  background: #F9FAFB;
}
.modal-actions {
  display: flex;
  gap: 20rpx;
  margin-top: 28rpx;
}
.modal-btn {
  flex: 1;
  height: 84rpx;
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: 600;
}
.modal-cancel {
  background: #F4F6FB;
  color: #5A6273;
}
.modal-confirm {
  background: linear-gradient(135deg, #9B8CFF, #722ED1);
  color: #fff;
}
</style>
