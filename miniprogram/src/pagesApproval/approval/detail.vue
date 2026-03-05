<template>
  <view class="detail-page">
    <!-- 加载状态 -->
    <view v-if="loading" class="loading-wrapper">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <!-- 内容 -->
    <scroll-view v-else scroll-y class="detail-scroll">
      <!-- 状态头部 -->
      <view class="status-header" :class="'status-bg-' + headerType">
        <text class="status-icon">{{ headerIcon }}</text>
        <text class="status-text">{{ headerText }}</text>
      </view>

      <!-- 业务信息 -->
      <view class="section-title">
        <text>业务信息</text>
      </view>
      <view class="info-card">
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

      <!-- 审批历史 -->
      <view class="section-title">
        <text>审批历史</text>
      </view>
      <view class="timeline" v-if="history.length > 0">
        <view
          v-for="(record, idx) in history"
          :key="idx"
          class="timeline-item"
        >
          <view class="timeline-left">
            <view
              class="timeline-dot"
              :class="getTimelineDotClass(record)"
            >
              <text>{{ getTimelineIcon(record) }}</text>
            </view>
            <view v-if="idx < history.length - 1" class="timeline-line"></view>
          </view>
          <view class="timeline-content">
            <text class="timeline-title">{{ record.taskName || '审批节点' }}</text>
            <text class="timeline-operator">{{ record.assigneeName || '-' }} &middot; {{ getActionLabel(record) }}</text>
            <text class="timeline-time">{{ formatDate(record.completeTime || record.receiveTime, 'YYYY-MM-DD HH:mm') }}</text>
            <text v-if="record.comment" class="timeline-comment">{{ record.comment }}</text>
          </view>
        </view>
      </view>
      <view v-else class="empty-timeline">
        <text>暂无审批记录</text>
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
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getTaskDetail, completeTask } from '../api/task'
import { formatDate } from '@/utils/format'

var taskId = ref('')
var task = ref({})
var history = ref([])
var loading = ref(false)
var submitting = ref(false)
var showCommentModal = ref(false)
var commentAction = ref('')
var commentText = ref('')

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

var headerIcon = computed(function() {
  if (task.value.taskStatus === 'PENDING') return '\u23F3'
  if (task.value.action === 'APPROVE') return '\u2705'
  if (task.value.action === 'REJECT') return '\u274C'
  return '\u2139\uFE0F'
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

function getTimelineDotClass(record) {
  if (record.action === 'APPROVE') return 'dot-success'
  if (record.action === 'REJECT') return 'dot-danger'
  if (record.taskStatus === 'PENDING') return 'dot-active'
  return ''
}

function getTimelineIcon(record) {
  if (record.action === 'APPROVE') return '\u2713'
  if (record.action === 'REJECT') return '\u2717'
  if (record.taskStatus === 'PENDING') return '\u2022'
  return '\u2022'
}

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
    uni.showToast({ title: '加载失败', icon: 'none' })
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
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

// 加载状态
.loading-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-top: 200rpx;
}

.loading-spinner {
  width: 48rpx;
  height: 48rpx;
  border: 4rpx solid $border-color;
  border-top-color: $brand-primary;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-bottom: 16rpx;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-text {
  font-size: $font-sm;
  color: $text-secondary;
}

// 滚动内容
.detail-scroll {
  flex: 1;
}

// 状态头部
.status-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
  padding: 40rpx 32rpx;
  margin: 16rpx 32rpx;
  border-radius: $radius-md;
}

.status-bg-warning {
  background: linear-gradient(135deg, #FFF8E6, #FFECB3);
}

.status-bg-success {
  background: linear-gradient(135deg, #E6FFF5, #B2F5EA);
}

.status-bg-danger {
  background: linear-gradient(135deg, #FFE8EB, #FFC3CC);
}

.status-bg-info {
  background: linear-gradient(135deg, #F0F2F5, #E0E4EA);
}

.status-icon {
  font-size: 48rpx;
}

.status-text {
  font-size: 32rpx;
  font-weight: 600;
  color: $text-primary;
}

// Section标题
.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: $text-primary;
  padding: 32rpx 32rpx 16rpx;
}

// 信息卡片
.info-card {
  background: $bg-card;
  margin: 0 32rpx;
  border-radius: $radius-md;
  padding: 4rpx 0;
}

.info-row {
  display: flex;
  padding: 20rpx 28rpx;
  font-size: 26rpx;

  &:not(:last-child) {
    border-bottom: 2rpx solid $bg-page;
  }
}

.info-key {
  color: $text-secondary;
  width: 160rpx;
  flex-shrink: 0;
}

.info-val {
  color: $text-primary;
  flex: 1;
  text-align: right;
  font-weight: 500;
}

.text-danger {
  color: $color-danger !important;
}

// 时间线
.timeline {
  padding: 0 32rpx;
}

.timeline-item {
  display: flex;
  gap: 24rpx;
  position: relative;
  padding-bottom: 40rpx;
}

.timeline-left {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.timeline-dot {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  background: #E8EEFF;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 24rpx;
  color: $brand-primary;

  &.dot-active {
    background: $brand-primary;
    color: #fff;
  }

  &.dot-success {
    background: #E6FFF5;
    color: $color-success;
  }

  &.dot-danger {
    background: #FFE8EB;
    color: $color-danger;
  }
}

.timeline-line {
  width: 4rpx;
  flex: 1;
  background: $border-color;
  margin-top: 8rpx;
}

.timeline-content {
  flex: 1;
  min-width: 0;
  padding-top: 4rpx;
}

.timeline-title {
  display: block;
  font-size: 28rpx;
  font-weight: 500;
  color: $text-primary;
}

.timeline-operator {
  display: block;
  font-size: 24rpx;
  color: $text-secondary;
  margin-top: 4rpx;
}

.timeline-time {
  display: block;
  font-size: 22rpx;
  color: $text-muted;
  margin-top: 4rpx;
}

.timeline-comment {
  display: block;
  font-size: 24rpx;
  color: $text-secondary;
  margin-top: 8rpx;
  padding: 12rpx 16rpx;
  background: $bg-page;
  border-radius: 8rpx;
  line-height: 1.5;
}

.empty-timeline {
  text-align: center;
  padding: 40rpx;
  font-size: 26rpx;
  color: $text-muted;
}

// 底部间距
.bottom-spacer {
  height: 240rpx;
}

// 底部操作栏
.bottom-actions {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: $bg-card;
  padding: 24rpx 32rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  display: flex;
  gap: 20rpx;
  box-shadow: 0 -4rpx 24rpx rgba(0, 0, 0, 0.06);
  z-index: 49;
}

.action-btn {
  flex: 1;
  height: 80rpx;
  border-radius: $radius-sm;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: 600;

  &:active {
    opacity: 0.85;
  }
}

.btn-approve {
  background: $color-success;
  color: #fff;
  flex: 2;
}

.btn-reject {
  background: $bg-card;
  color: $color-danger;
  border: 2rpx solid $color-danger;
}

// 意见弹窗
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
  z-index: 100;
}

.modal-content {
  width: 600rpx;
  background: $bg-card;
  border-radius: 24rpx;
  padding: 40rpx;
}

.modal-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: $text-primary;
  text-align: center;
  margin-bottom: 24rpx;
}

.modal-textarea {
  width: 100%;
  height: 200rpx;
  border: 2rpx solid $border-color;
  border-radius: 12rpx;
  padding: 16rpx;
  font-size: 26rpx;
  color: $text-primary;
  box-sizing: border-box;
}

.modal-actions {
  display: flex;
  gap: 20rpx;
  margin-top: 32rpx;
}

.modal-btn {
  flex: 1;
  height: 72rpx;
  border-radius: $radius-sm;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: 600;
}

.modal-cancel {
  background: $bg-page;
  color: $text-secondary;
}

.modal-confirm {
  background: $brand-primary;
  color: #fff;
}
</style>
