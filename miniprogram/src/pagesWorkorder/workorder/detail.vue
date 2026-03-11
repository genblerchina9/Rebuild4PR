<template>
  <view class="detail-page">
    <!-- 步骤条 -->
    <view class="steps-bar">
      <view
        v-for="(step, idx) in steps"
        :key="idx"
        class="step"
        :class="{ done: idx < currentStep, current: idx === currentStep }"
      >
        <view class="step-dot">
          <text v-if="idx < currentStep">✓</text>
          <text v-else>{{ idx + 1 }}</text>
        </view>
        <text class="step-label">{{ step }}</text>
        <view v-if="idx < steps.length - 1" class="step-line"></view>
      </view>
    </view>

    <!-- 内容滚动 -->
    <scroll-view scroll-y class="detail-scroll">
      <!-- 基本信息 -->
      <view class="info-section">
        <view class="info-row">
          <text class="info-key">工单编号</text>
          <text class="info-val">{{ detail.orderNo || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">类型</text>
          <text class="info-val">{{ getTypeIcon(detail.type) }} {{ getTypeLabel(detail.type) }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">优先级</text>
          <view class="info-val">
            <view class="priority" :class="'priority-' + (detail.priority || 'medium')">
              <view class="priority-dot"></view>
              <text>{{ getPriorityLabel(detail.priority) }}</text>
            </view>
          </view>
        </view>
        <view class="info-row">
          <text class="info-key">位置</text>
          <text class="info-val">{{ detail.location || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">处理人</text>
          <text class="info-val">{{ detail.handler || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">创建时间</text>
          <text class="info-val">{{ formatDate(detail.createTime) }}</text>
        </view>
      </view>

      <!-- 问题描述 -->
      <view class="section-title">
        <text>问题描述</text>
      </view>
      <view class="desc-card">
        <text class="desc-text">{{ detail.description || '暂无描述' }}</text>
      </view>

      <!-- 现场照片 -->
      <view v-if="detail.images && detail.images.length > 0" class="section-title">
        <text>现场照片</text>
      </view>
      <view v-if="detail.images && detail.images.length > 0" class="photo-row">
        <image
          v-for="(img, idx) in detail.images"
          :key="idx"
          :src="resolveImageUrl(img)"
          mode="aspectFill"
          class="photo-thumb"
          @tap="previewImage(img)"
        />
      </view>

      <!-- 处理记录 -->
      <view class="section-title">
        <text>处理记录</text>
      </view>
      <view class="timeline">
        <view
          v-for="(record, idx) in timeline"
          :key="idx"
          class="timeline-item"
        >
          <view class="timeline-left">
            <view
              class="timeline-dot"
              :class="idx === 0 ? 'active' : (record.type === 'done' ? 'success' : '')"
            >
              <text>{{ record.icon || '📝' }}</text>
            </view>
            <view v-if="idx < timeline.length - 1" class="timeline-line"></view>
          </view>
          <view class="timeline-content">
            <text class="timeline-title">{{ record.title }}</text>
            <text class="timeline-time">{{ record.time }} · {{ record.operator }}</text>
            <text v-if="record.desc" class="timeline-desc">{{ record.desc }}</text>
            <view v-if="record.photos && record.photos.length > 0" class="timeline-photos">
              <image
                v-for="(p, pIdx) in record.photos"
                :key="pIdx"
                :src="resolveImageUrl(p)"
                mode="aspectFill"
                class="timeline-photo"
                @tap="previewImage(p)"
              />
            </view>
          </view>
        </view>

        <!-- 空时间线 -->
        <view v-if="timeline.length === 0" class="empty-timeline">
          <text>暂无处理记录</text>
        </view>
      </view>

      <!-- 评论区 -->
      <view class="section-title">
        <text>评论交流</text>
        <text class="comment-count" v-if="comments.length > 0">({{ comments.length }})</text>
      </view>
      <view class="comment-section">
        <!-- 评论列表 -->
        <view v-if="comments.length > 0" class="comment-list">
          <view v-for="(c, idx) in comments" :key="c.id || idx" class="comment-item">
            <view class="comment-avatar">
              <text>{{ (c.userName || '?').charAt(0) }}</text>
            </view>
            <view class="comment-body">
              <view class="comment-header">
                <text class="comment-user">{{ c.userName || '用户' }}</text>
                <text class="comment-type" :class="'type-' + (c.userType || 'STAFF').toLowerCase()">
                  {{ c.userType === 'MERCHANT' ? '商户' : '员工' }}
                </text>
                <text class="comment-time">{{ formatRelativeTime(c.createTime) }}</text>
              </view>
              <text class="comment-content">{{ c.content }}</text>
              <view v-if="c.images" class="comment-images">
                <image
                  v-for="(img, imgIdx) in parseImages(c.images)"
                  :key="imgIdx"
                  :src="resolveImageUrl(img)"
                  mode="aspectFill"
                  class="comment-img"
                  @tap="previewImage(img)"
                />
              </view>
            </view>
          </view>
        </view>
        <view v-else class="empty-comments">
          <text>暂无评论</text>
        </view>

        <!-- 添加评论按钮 -->
        <view class="add-comment-btn" @tap="showCommentInput = true">
          <text>+ 发表评论</text>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>

    <!-- 底部操作 -->
    <view class="bottom-actions" v-if="showActions">
      <view
        v-if="canTransfer"
        class="action-btn btn-outline"
        @tap="handleTransfer"
      >
        <text>转单</text>
      </view>
      <view
        v-if="canProcess"
        class="action-btn btn-primary"
        @tap="handleProcess"
      >
        <text>添加处理记录</text>
      </view>
      <view
        v-if="canComplete"
        class="action-btn btn-success"
        @tap="handleComplete"
      >
        <text>完成</text>
      </view>
      <view
        v-if="canAccept"
        class="action-btn btn-primary"
        @tap="handleAccept"
      >
        <text>接单</text>
      </view>
      <view
        v-if="canClaim"
        class="action-btn btn-primary"
        @tap="handleClaim"
      >
        <text>认领</text>
      </view>
      <view
        v-if="canCancel"
        class="action-btn btn-warning"
        @tap="handleCancel"
      >
        <text>撤回</text>
      </view>
      <view
        v-if="canForceClose"
        class="action-btn btn-danger"
        @tap="handleForceClose"
      >
        <text>关闭</text>
      </view>
    </view>

    <!-- 转单弹窗 -->
    <view v-if="showTransferModal" class="modal-mask" @tap="showTransferModal = false">
      <view class="modal-content transfer-modal" @tap.stop>
        <text class="modal-title">选择处理人</text>
        <scroll-view scroll-y class="handler-list">
          <view
            v-for="h in handlerList"
            :key="h.userId || h.id"
            class="handler-item"
            :class="{ selected: selectedHandlerId === (h.userId || h.id) }"
            @tap="selectedHandlerId = (h.userId || h.id)"
          >
            <view class="handler-avatar">
              <text>{{ (h.realname || h.username || '?').charAt(0) }}</text>
            </view>
            <view class="handler-info">
              <text class="handler-name">{{ h.realname || h.username }}</text>
              <text class="handler-dept">{{ h.deptName || '' }}</text>
            </view>
            <view class="handler-load">
              <text class="load-num">{{ h.processingCount || 0 }}</text>
              <text class="load-label">进行中</text>
            </view>
            <view v-if="selectedHandlerId === (h.userId || h.id)" class="handler-check">✓</view>
          </view>
        </scroll-view>
        <textarea
          class="transfer-remark"
          v-model="transferRemark"
          placeholder="转单备注（选填）"
          :maxlength="200"
        ></textarea>
        <view class="modal-actions">
          <view class="modal-btn btn-cancel" @tap="showTransferModal = false">
            <text>取消</text>
          </view>
          <view
            class="modal-btn btn-confirm"
            :class="{ disabled: !selectedHandlerId || transferring }"
            @tap="confirmTransfer"
          >
            <text>{{ transferring ? '提交中...' : '确认转单' }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 关闭工单弹窗 -->
    <view v-if="showCloseModal" class="modal-mask" @tap="showCloseModal = false">
      <view class="modal-content close-modal" @tap.stop>
        <text class="modal-title">关闭工单</text>
        <text class="modal-desc">确认关闭该工单？关闭后不可恢复。</text>
        <textarea
          class="close-reason-textarea"
          v-model="closeReason"
          placeholder="请输入关闭原因（选填）"
          :maxlength="200"
        ></textarea>
        <view class="modal-actions">
          <view class="modal-btn btn-cancel" @tap="showCloseModal = false">
            <text>取消</text>
          </view>
          <view class="modal-btn btn-danger-confirm" @tap="confirmForceClose">
            <text>确认关闭</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 评论输入弹窗 -->
    <view v-if="showCommentInput" class="modal-mask" @tap="showCommentInput = false">
      <view class="modal-content comment-modal" @tap.stop>
        <text class="modal-title">发表评论</text>
        <textarea
          class="comment-textarea"
          v-model="commentContent"
          placeholder="请输入评论内容..."
          :maxlength="500"
        ></textarea>
        <view class="modal-actions">
          <view class="modal-btn btn-cancel" @tap="showCommentInput = false">
            <text>取消</text>
          </view>
          <view class="modal-btn btn-confirm" :class="{ disabled: !commentContent.trim() }" @tap="submitComment">
            <text>发送</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getDetail, acceptOrder, processOrder, completeOrder, claimOrder, cancelOrder, forceCloseOrder, transferOrder, getHandlers } from '@/api/workOrder'
import { getWorkOrderComments, addWorkOrderComment } from '../api/comment'
import { formatDate, formatRelativeTime } from '@/utils/format'
import { resolveImageUrl } from '../utils/image'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// 当前身份是否是商户
const isMerchant = computed(() => userStore.isMerchant)

// 监听身份切换，重新加载详情
watch(() => userStore.activeIdentity, (newVal, oldVal) => {
  if (newVal !== oldVal && orderId.value) {
    loadDetail()
  }
})

const orderId = ref('')
const detail = ref({})
const loading = ref(false)

// 评论相关
const comments = ref([])
const showCommentInput = ref(false)
const commentContent = ref('')

// 转单相关
const showTransferModal = ref(false)
const handlerList = ref([])
const selectedHandlerId = ref(null)
const transferRemark = ref('')
const transferring = ref(false)

const steps = ['创建', '派单', '处理中', '完成', '验收']

const currentStep = computed(() => {
  const s = (detail.value.status || '').toUpperCase()
  const statusStepMap = {
    'CREATED': 0,
    'PENDING': 0,
    'POOL': 0,
    'ASSIGNED': 1,
    'PROCESSING': 2,
    'COMPLETED': 3,
    'VERIFIED': 4,
    'CLOSED': 4,
    'CANCELLED': 4
  }
  return statusStepMap[s] || 0
})

const ACTION_META = {
  'CREATE':         { title: '创建工单',   icon: '📋', type: 'create' },
  'ASSIGN':         { title: '派单',       icon: '👤', type: 'assign' },
  'POOL':           { title: '进入抢单池', icon: '📥', type: 'assign' },
  'CLAIM':          { title: '认领工单',   icon: '🙋', type: 'accept' },
  'ACCEPT':         { title: '接单处理',   icon: '✅', type: 'accept' },
  'PROCESS':        { title: '处理进展',   icon: '🔧', type: 'process' },
  'COMPLETE':       { title: '处理完成',   icon: '🎉', type: 'done' },
  'VERIFY':         { title: '验收通过',   icon: '✓',  type: 'done' },
  'REJECT':         { title: '验收不通过', icon: '❌', type: 'reject' },
  'CLOSE':          { title: '归档关闭',   icon: '🔒', type: 'close' },
  'FORCE_CLOSE':    { title: '强制关闭',   icon: '🔒', type: 'close' },
  'CANCEL':         { title: '撤回工单',   icon: '↩',  type: 'cancel' },
  'TRANSFER':       { title: '转单',       icon: '🔄', type: 'transfer' },
  'SUSPEND':        { title: '挂起',       icon: '⏸',  type: 'suspend' },
  'RESUME':         { title: '恢复处理',   icon: '▶',  type: 'process' },
  'URGE':           { title: '催办',       icon: '⚡', type: 'urge' },
  'SUBMIT_APPROVAL':{ title: '提交审批',   icon: '📤', type: 'create' },
}

const timeline = computed(() => {
  var logs = detail.value.logs || []
  return logs.map(function(log) {
    var meta = ACTION_META[log.action] || { title: log.action || '操作', icon: '📝', type: 'default' }
    var photos = []
    if (log.images) {
      try {
        photos = typeof log.images === 'string' ? JSON.parse(log.images) : log.images
      } catch (e) {
        photos = []
      }
    }
    return {
      title: meta.title,
      icon: meta.icon,
      type: meta.type,
      time: formatDate(log.createTime),
      operator: log.operatorName || '-',
      desc: log.remark || '',
      photos: photos
    }
  })
})

const showActions = computed(() => {
  const s = (detail.value.status || '').toUpperCase()
  return s && s !== 'CLOSED' && s !== 'VERIFIED' && s !== 'CANCELLED'
})

// 接单/处理/完成/转单：仅商管身份
const canAccept = computed(() => !isMerchant.value && (detail.value.status || '').toUpperCase() === 'ASSIGNED')
const canProcess = computed(() => !isMerchant.value && (detail.value.status || '').toUpperCase() === 'PROCESSING')
const canComplete = computed(() => !isMerchant.value && (detail.value.status || '').toUpperCase() === 'PROCESSING')
const canTransfer = computed(() => !isMerchant.value && ['ASSIGNED', 'PROCESSING'].includes((detail.value.status || '').toUpperCase()))

// 认领：仅商管身份 + PENDING状态（抢单池）
const canClaim = computed(() => {
  if (isMerchant.value) return false
  const s = (detail.value.status || '').toUpperCase()
  return s === 'PENDING' || s === 'POOL'
})

// 撤回：仅商户身份 + 创建者 + PENDING或POOL状态
const canCancel = computed(() => {
  if (!isMerchant.value) return false
  const s = (detail.value.status || '').toUpperCase()
  const isCreator = String(detail.value.creatorId) === String(userStore.userId)
  return isCreator && (s === 'PENDING' || s === 'POOL')
})

// 关闭：
// - 商户身份：不能关闭（只能撤回）
// - 商管身份：创建者或处理人 + 非CLOSED/CANCELLED状态
const canForceClose = computed(() => {
  if (isMerchant.value) return false  // 商户不能主动关闭
  const s = (detail.value.status || '').toUpperCase()
  if (s === 'CLOSED' || s === 'CANCELLED') return false
  const isCreator = String(detail.value.creatorId) === String(userStore.userId)
  const isHandler = String(detail.value.assignedTo) === String(userStore.userId)
  return isCreator || isHandler
})

function getTypeIcon(type) {
  const icons = { repair: '🔧', inspection: '🔍', other: '📦' }
  return icons[type] || '📋'
}

function getTypeLabel(type) {
  const labels = { repair: '报修', inspection: '巡检', other: '其他' }
  return labels[type] || type || '其他'
}

function getPriorityLabel(priority) {
  const labels = { high: '紧急', medium: '一般', low: '低' }
  return labels[priority] || '一般'
}

function previewImage(url) {
  if (!url) return
  var allImages = (detail.value.images || []).concat(
    (timeline.value || []).reduce(function(acc, r) { return acc.concat(r.photos || []) }, [])
  )
  var urls = allImages.map(function(u) { return resolveImageUrl(u) })
  uni.previewImage({ current: resolveImageUrl(url), urls: urls })
}

onLoad((options) => {
  orderId.value = options.id
  loadDetail()
})

async function loadDetail() {
  if (!orderId.value) return
  loading.value = true
  try {
    const res = await getDetail(orderId.value)
    const data = res.data || {}

    // 解析 images 字段（JSON字符串转为数组）
    if (data.images && typeof data.images === 'string') {
      try {
        data.images = JSON.parse(data.images)
      } catch (e) {
        data.images = []
      }
    }

    // 解析 logs 中的 images 字段
    if (data.logs && Array.isArray(data.logs)) {
      data.logs.forEach(log => {
        if (log.images && typeof log.images === 'string') {
          try {
            log.images = JSON.parse(log.images)
          } catch (e) {
            log.images = []
          }
        }
      })
    }

    detail.value = data

    // 加载评论列表
    loadComments()
  } catch (e) {
    uni.showToast({ title: '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function handleAccept() {
  try {
    await acceptOrder(orderId.value)
    uni.showToast({ title: '已接单', icon: 'success' })
    loadDetail()
  } catch (e) {
    uni.showToast({ title: '操作失败', icon: 'none' })
  }
}

function handleProcess() {
  // 简单处理记录输入
  uni.showModal({
    title: '添加处理记录',
    editable: true,
    placeholderText: '请输入处理进展...',
    success: async (res) => {
      if (res.confirm && res.content) {
        try {
          await processOrder(orderId.value, { content: res.content })
          uni.showToast({ title: '已添加', icon: 'success' })
          loadDetail()
        } catch (e) {
          uni.showToast({ title: '操作失败', icon: 'none' })
        }
      }
    }
  })
}

async function handleComplete() {
  uni.showModal({
    title: '完成工单',
    content: '确认该工单已处理完成？',
    success: async (res) => {
      if (res.confirm) {
        try {
          await completeOrder(orderId.value)
          uni.showToast({ title: '已完成', icon: 'success' })
          loadDetail()
        } catch (e) {
          uni.showToast({ title: '操作失败', icon: 'none' })
        }
      }
    }
  })
}

async function handleTransfer() {
  try {
    const res = await getHandlers()
    handlerList.value = res.data || []
    if (handlerList.value.length === 0) {
      uni.showToast({ title: '暂无可用处理人', icon: 'none' })
      return
    }
    selectedHandlerId.value = null
    transferRemark.value = ''
    showTransferModal.value = true
  } catch (e) {
    uni.showToast({ title: '获取处理人失败', icon: 'none' })
  }
}

async function confirmTransfer() {
  if (!selectedHandlerId.value) {
    uni.showToast({ title: '请选择处理人', icon: 'none' })
    return
  }
  if (transferring.value) return
  transferring.value = true
  try {
    await transferOrder(orderId.value, {
      assignedTo: selectedHandlerId.value,
      remark: transferRemark.value.trim() || undefined
    })
    showTransferModal.value = false
    uni.showToast({ title: '转单成功', icon: 'success' })
    loadDetail()
  } catch (e) {
    uni.showToast({ title: e.message || '转单失败', icon: 'none' })
  } finally {
    transferring.value = false
  }
}

async function handleClaim() {
  try {
    await claimOrder(orderId.value)
    uni.showToast({ title: '已认领', icon: 'success' })
    loadDetail()
  } catch (e) {
    uni.showToast({ title: '操作失败', icon: 'none' })
  }
}

async function handleCancel() {
  uni.showModal({
    title: '撤回工单',
    content: '确认撤回该工单？撤回后工单将取消。',
    success: async (res) => {
      if (res.confirm) {
        try {
          await cancelOrder(orderId.value)
          uni.showToast({ title: '已撤回', icon: 'success' })
          setTimeout(() => {
            uni.navigateBack()
          }, 1200)
        } catch (e) {
          uni.showToast({ title: e.message || '操作失败', icon: 'none' })
        }
      }
    }
  })
}

// 关闭工单
const showCloseModal = ref(false)
const closeReason = ref('')

async function handleForceClose() {
  closeReason.value = ''
  showCloseModal.value = true
}

async function confirmForceClose() {
  showCloseModal.value = false
  try {
    await forceCloseOrder(orderId.value, closeReason.value || null)
    uni.showToast({ title: '已关闭', icon: 'success' })
    setTimeout(() => {
      uni.navigateBack()
    }, 1200)
  } catch (e) {
    uni.showToast({ title: e.message || '操作失败', icon: 'none' })
  }
}

// ============ 评论功能 ============

// 加载评论列表
async function loadComments() {
  if (!orderId.value) return
  try {
    var res = await getWorkOrderComments(orderId.value)
    comments.value = res.data || []
  } catch (e) {
    console.error('加载评论失败', e)
  }
}

// 解析图片JSON
function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try {
    return JSON.parse(images)
  } catch (e) {
    return []
  }
}

// 提交评论
async function submitComment() {
  if (!commentContent.value.trim()) {
    uni.showToast({ title: '请输入评论内容', icon: 'none' })
    return
  }
  try {
    await addWorkOrderComment(orderId.value, {
      content: commentContent.value.trim()
    })
    uni.showToast({ title: '评论成功', icon: 'success' })
    commentContent.value = ''
    showCommentInput.value = false
    loadComments()
  } catch (e) {
    uni.showToast({ title: e.message || '评论失败', icon: 'none' })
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

// 步骤条
.steps-bar {
  display: flex;
  align-items: flex-start;
  padding: 32rpx 24rpx;
  background: $bg-card;
  flex-shrink: 0;
}

.step {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  flex: 1;
  position: relative;
}

.step-dot {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  background: $border-color;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22rpx;
  font-weight: 600;
  color: #fff;
  z-index: 1;
}

.step.done .step-dot {
  background: $color-success;
}

.step.current .step-dot {
  background: $brand-primary;
  box-shadow: 0 0 0 8rpx rgba(43, 90, 237, 0.2);
}

.step-label {
  font-size: 20rpx;
  color: $text-muted;
  text-align: center;
}

.step.done .step-label {
  color: $color-success;
}

.step.current .step-label {
  color: $brand-primary;
  font-weight: 600;
}

.step-line {
  position: absolute;
  top: 24rpx;
  left: 55%;
  right: -45%;
  height: 4rpx;
  background: $border-color;
}

.step.done .step-line {
  background: $color-success;
}

.step.current .step-line {
  background: linear-gradient(90deg, $brand-primary, $border-color);
}

// 滚动内容
.detail-scroll {
  flex: 1;
}

// 信息Section
.info-section {
  background: $bg-card;
  margin: 16rpx 32rpx;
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
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

// 优先级
.priority {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 22rpx;
  font-weight: 600;
}

.priority-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
}

.priority-high .priority-dot { background: $color-danger; }
.priority-high { color: $color-danger; }
.priority-medium .priority-dot { background: $color-warning; }
.priority-medium { color: #D49800; }
.priority-low .priority-dot { background: $color-success; }
.priority-low { color: $color-success; }

// Section标题
.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: $text-primary;
  padding: 32rpx 32rpx 16rpx;
}

// 描述卡片
.desc-card {
  margin: 0 32rpx;
  background: $bg-card;
  border-radius: $radius-md;
  padding: 24rpx 28rpx;
}

.desc-text {
  font-size: 26rpx;
  color: $text-secondary;
  line-height: 1.6;
}

// 照片行
.photo-row {
  display: flex;
  gap: 12rpx;
  padding: 0 32rpx;
  flex-wrap: wrap;
}

.photo-thumb {
  width: 128rpx;
  height: 128rpx;
  border-radius: 12rpx;
  background: #F0F2F5;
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

  &.active {
    background: $brand-primary;
    color: #fff;
  }

  &.success {
    background: #E6FFF5;
    color: $color-success;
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

.timeline-time {
  display: block;
  font-size: 24rpx;
  color: $text-muted;
  margin-top: 4rpx;
}

.timeline-desc {
  display: block;
  font-size: 26rpx;
  color: $text-secondary;
  margin-top: 8rpx;
  line-height: 1.5;
}

.timeline-photos {
  display: flex;
  gap: 12rpx;
  margin-top: 16rpx;
}

.timeline-photo {
  width: 128rpx;
  height: 128rpx;
  border-radius: 12rpx;
  background: #F0F2F5;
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

// 底部操作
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

.btn-primary {
  background: $brand-primary;
  color: #fff;
  flex: 2;
}

.btn-success {
  background: $color-success;
  color: #fff;
}

.btn-outline {
  background: $bg-card;
  color: $brand-primary;
  border: 2rpx solid $brand-primary;
  box-sizing: border-box;
}

.btn-warning {
  background: $color-warning;
  color: #fff;
}

.btn-danger {
  background: $color-danger;
  color: #fff;
}

// 评论区样式
.comment-section {
  background: $bg-card;
  margin: 16rpx 32rpx;
  border-radius: $radius-md;
  padding: 24rpx;
}

.comment-count {
  font-size: 24rpx;
  color: $text-muted;
  margin-left: 8rpx;
}

.comment-list {
  margin-bottom: 20rpx;
}

.comment-item {
  display: flex;
  padding: 16rpx 0;
  border-bottom: 2rpx solid $bg-page;

  &:last-child {
    border-bottom: none;
  }
}

.comment-avatar {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, $brand-primary, $brand-primary-light);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 28rpx;
  font-weight: 600;
  flex-shrink: 0;
  margin-right: 16rpx;
}

.comment-body {
  flex: 1;
  min-width: 0;
}

.comment-header {
  display: flex;
  align-items: center;
  margin-bottom: 8rpx;
}

.comment-user {
  font-size: 26rpx;
  font-weight: 600;
  color: $text-primary;
  margin-right: 12rpx;
}

.comment-type {
  font-size: 20rpx;
  padding: 2rpx 12rpx;
  border-radius: 6rpx;
  margin-right: 12rpx;

  &.type-merchant {
    background: #E8F4FF;
    color: $brand-primary;
  }

  &.type-staff {
    background: #FFF8E6;
    color: #D49800;
  }
}

.comment-time {
  font-size: 22rpx;
  color: $text-muted;
}

.comment-content {
  font-size: 26rpx;
  color: $text-secondary;
  line-height: 1.6;
}

.comment-images {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 12rpx;
}

.comment-img {
  width: 120rpx;
  height: 120rpx;
  border-radius: 12rpx;
}

.empty-comments {
  text-align: center;
  padding: 40rpx 0;
  color: $text-muted;
  font-size: 26rpx;
}

.add-comment-btn {
  text-align: center;
  padding: 20rpx;
  color: $brand-primary;
  font-size: 26rpx;
  font-weight: 500;
  border-top: 2rpx solid $bg-page;

  &:active {
    opacity: 0.7;
  }
}

// 转单弹窗
.transfer-modal {
  padding: 32rpx;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
}

.handler-list {
  max-height: 480rpx;
  margin: 16rpx 0;
}

.handler-item {
  display: flex;
  align-items: center;
  padding: 20rpx 16rpx;
  border-radius: $radius-md;
  margin-bottom: 8rpx;
  background: $bg-page;
  position: relative;

  &.selected {
    background: #E8F0FF;
    border: 2rpx solid $brand-primary;
  }
}

.handler-avatar {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, $brand-primary, $brand-primary-light);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 28rpx;
  font-weight: 600;
  flex-shrink: 0;
  margin-right: 20rpx;
}

.handler-info {
  flex: 1;
  min-width: 0;
}

.handler-name {
  display: block;
  font-size: 28rpx;
  font-weight: 500;
  color: $text-primary;
}

.handler-dept {
  display: block;
  font-size: 22rpx;
  color: $text-muted;
  margin-top: 4rpx;
}

.handler-load {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-right: 16rpx;
}

.load-num {
  font-size: 28rpx;
  font-weight: 600;
  color: $color-warning;
}

.load-label {
  font-size: 20rpx;
  color: $text-muted;
}

.handler-check {
  color: $brand-primary;
  font-size: 32rpx;
  font-weight: 700;
}

.transfer-remark {
  width: 100%;
  height: 120rpx;
  padding: 16rpx 20rpx;
  font-size: 26rpx;
  background: $bg-page;
  border-radius: $radius-md;
  margin-bottom: 24rpx;
}

// 评论输入弹窗
.comment-modal {
  padding: 32rpx;
}

.comment-textarea {
  width: 100%;
  height: 200rpx;
  padding: 20rpx;
  font-size: 28rpx;
  background: $bg-page;
  border-radius: $radius-md;
  margin-bottom: 24rpx;
}

.modal-actions {
  display: flex;
  gap: 20rpx;
}

.modal-btn {
  flex: 1;
  height: 80rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: $radius-md;
  font-size: 28rpx;
  font-weight: 500;

  &.btn-cancel {
    background: $bg-page;
    color: $text-secondary;
  }

  &.btn-confirm {
    background: $brand-primary;
    color: #fff;

    &.disabled {
    opacity: 0.5;
  }
  }

  &.btn-danger-confirm {
    background: #ff4d4f;
    color: #fff;
  }
}

// 关闭工单弹窗
.close-modal {
  padding: 32rpx;
}

.modal-desc {
  font-size: 26rpx;
  color: $text-secondary;
  margin-bottom: 24rpx;
  line-height: 1.6;
}

.close-reason-textarea {
  width: 100%;
  height: 160rpx;
  padding: 20rpx;
  font-size: 28rpx;
  background: $bg-page;
  border-radius: $radius-md;
  margin-bottom: 24rpx;
  box-sizing: border-box;
}

// 弹窗遮罩（fixed全屏）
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
  z-index: 200;
}

.modal-content {
  width: 640rpx;
  background: $bg-card;
  border-radius: 24rpx;
  overflow: hidden;
}

.modal-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: $text-primary;
  text-align: center;
  margin-bottom: 24rpx;
}
</style>
