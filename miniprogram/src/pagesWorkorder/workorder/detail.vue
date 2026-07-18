<template>
  <view class="detail-page">
    <!-- 渐变状态头 -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor"></view>
      <view class="g-top">
        <view class="g-back" @tap="goBack">
          <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
        </view>
        <text class="g-title">工单详情</text>
        <view class="g-placeholder"></view>
      </view>
      <view class="g-body">
        <text class="g-name">{{ detail.title || detail.orderNo || '工单详情' }}</text>
        <view class="g-meta">
          <text class="g-no">{{ detail.orderNo || '-' }}</text>
          <view :class="['badge', 'badge--' + getStatusBadgeType(detail.status)]">
            <text>{{ getStatusLabel(detail.status) }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 内容滚动 -->
    <scroll-view scroll-y class="detail-scroll">
      <!-- 步骤条 -->
      <view class="steps-card">
        <view class="steps">
          <view
            v-for="(step, idx) in steps"
            :key="idx"
            class="step"
            :class="{ done: idx < currentStep, current: idx === currentStep }"
          >
            <view class="step-dot">
              <AppIcon v-if="idx < currentStep" name="check" color="#FFFFFF" :size="24" />
              <text v-else class="step-num">{{ idx + 1 }}</text>
            </view>
            <text class="step-label">{{ step }}</text>
            <view v-if="idx < steps.length - 1" class="step-line"></view>
          </view>
        </view>
      </view>

      <!-- 基本信息 -->
      <view class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">基本信息</text>
        </view>
        <view class="info-card">
          <view class="info-row">
            <text class="info-key">工单编号</text>
            <text class="info-val">{{ detail.orderNo || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="info-key">类型</text>
            <view class="info-val info-val--inline">
              <AppIcon :name="getTypeIcon(detail.type)" color="#3C3C43" :size="32" />
              <text>{{ getTypeLabel(detail.type) }}</text>
            </view>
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
      </view>

      <!-- 问题描述 -->
      <view class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">问题描述</text>
        </view>
        <view class="info-card">
          <text class="desc-text">{{ detail.description || '暂无描述' }}</text>
        </view>
      </view>

      <!-- 现场照片 -->
      <view v-if="detail.images && detail.images.length > 0" class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">现场照片</text>
        </view>
        <view class="photo-row">
          <image
            v-for="(img, idx) in detail.images"
            :key="idx"
            :src="resolveImageUrl(img)"
            mode="aspectFill"
            class="photo-thumb"
            @tap="previewImage(img)"
          />
        </view>
      </view>

      <!-- 处理记录 -->
      <view class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">处理记录</text>
        </view>
        <view class="info-card tl-card" v-if="timeline.length > 0">
          <view
            v-for="(record, idx) in timeline"
            :key="idx"
            class="tl-item"
          >
            <view class="tl-left">
              <view class="tl-dot" :class="idx === 0 ? 'active' : (record.type === 'done' ? 'success' : '')">
                <AppIcon
                  :name="record.icon || 'edit'"
                  :color="idx === 0 ? '#FFFFFF' : (record.type === 'done' ? '#33A45E' : '#3B6FE0')"
                  :size="28"
                />
              </view>
              <view v-if="idx < timeline.length - 1" class="tl-line"></view>
            </view>
            <view class="tl-content">
              <text class="tl-title">{{ record.title }}</text>
              <text class="tl-time">{{ record.time }} · {{ record.operator }}</text>
              <text v-if="record.desc" class="tl-desc">{{ record.desc }}</text>
              <view v-if="record.photos && record.photos.length > 0" class="tl-photos">
                <image
                  v-for="(p, pIdx) in record.photos"
                  :key="pIdx"
                  :src="resolveImageUrl(p)"
                  mode="aspectFill"
                  class="tl-photo"
                  @tap="previewImage(p)"
                />
              </view>
            </view>
          </view>
        </view>
        <view v-else class="empty-card">
          <text>暂无处理记录</text>
        </view>
      </view>

      <!-- 评论交流 -->
      <view class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">评论交流<text v-if="comments.length > 0" class="count">({{ comments.length }})</text></text>
          <view class="sec-add" @tap="showCommentInput = true">
            <AppIcon name="plus" color="#2563EB" :size="28" />
            <text>发表</text>
          </view>
        </view>
        <view class="info-card" v-if="comments.length > 0">
          <view v-for="(c, idx) in comments" :key="c.id || idx" class="cm-item">
            <view class="cm-avatar">
              <text>{{ (c.userName || '?').charAt(0) }}</text>
            </view>
            <view class="cm-body">
              <view class="cm-header">
                <text class="cm-user">{{ c.userName || '用户' }}</text>
                <text class="cm-type" :class="'type-' + (c.userType || 'STAFF').toLowerCase()">
                  {{ c.userType === 'MERCHANT' ? '商户' : '员工' }}
                </text>
                <text class="cm-time">{{ formatRelativeTime(c.createTime) }}</text>
              </view>
              <text class="cm-content">{{ c.content }}</text>
              <view v-if="c.images" class="cm-images">
                <image
                  v-for="(img, imgIdx) in parseImages(c.images)"
                  :key="imgIdx"
                  :src="resolveImageUrl(img)"
                  mode="aspectFill"
                  class="cm-img"
                  @tap="previewImage(img)"
                />
              </view>
            </view>
          </view>
        </view>
        <view v-else class="empty-card" @tap="showCommentInput = true">
          <text>暂无评论，点击发表</text>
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
        class="action-btn btn-primary"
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
            <view v-if="selectedHandlerId === (h.userId || h.id)" class="handler-check">
              <AppIcon name="check" color="#3B6FE0" :size="24" />
            </view>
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
  'CREATE':         { title: '创建工单',   icon: 'list', type: 'create' },
  'ASSIGN':         { title: '派单',       icon: 'account', type: 'assign' },
  'POOL':           { title: '进入抢单池', icon: 'pool', type: 'assign' },
  'CLAIM':          { title: '认领工单',   icon: 'account', type: 'accept' },
  'ACCEPT':         { title: '接单处理',   icon: 'check', type: 'accept' },
  'PROCESS':        { title: '处理进展',   icon: 'workorderRepair', type: 'process' },
  'COMPLETE':       { title: '处理完成',   icon: 'checkCircle', type: 'done' },
  'VERIFY':         { title: '验收通过',   icon: 'check',  type: 'done' },
  'REJECT':         { title: '验收不通过', icon: 'close', type: 'reject' },
  'CLOSE':          { title: '归档关闭',   icon: 'lock', type: 'close' },
  'FORCE_CLOSE':    { title: '强制关闭',   icon: 'lock', type: 'close' },
  'CANCEL':         { title: '撤回工单',   icon: 'arrowLeft',  type: 'cancel' },
  'TRANSFER':       { title: '转单',       icon: 'reload', type: 'transfer' },
  'SUSPEND':        { title: '挂起',       icon: 'pause',  type: 'suspend' },
  'RESUME':         { title: '恢复处理',   icon: 'play',  type: 'process' },
  'URGE':           { title: '催办',       icon: 'bell', type: 'urge' },
  'SUBMIT_APPROVAL':{ title: '提交审批',   icon: 'approval', type: 'create' },
}

const timeline = computed(() => {
  var logs = detail.value.logs || []
  return logs.map(function(log) {
    var meta = ACTION_META[log.action] || { title: log.action || '操作', icon: 'edit', type: 'default' }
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

// 状态栏高度
const statusBarPx = ref(0)

// 状态徽章类型映射
function getStatusBadgeType(status) {
  const s = (status || '').toUpperCase()
  if (s === 'COMPLETED' || s === 'VERIFIED') return 'success'
  if (s === 'PROCESSING' || s === 'ASSIGNED') return 'warning'
  if (s === 'CANCELLED') return 'info'
  if (s === 'CLOSED') return 'info'
  if (s === 'PENDING' || s === 'POOL') return 'primary'
  return 'primary'
}
function getStatusLabel(status) {
  const s = (status || '').toUpperCase()
  const map = {
    CREATED: '已创建', PENDING: '待派单', POOL: '工单池',
    ASSIGNED: '待处理', PROCESSING: '处理中', SUSPENDED: '已挂起',
    COMPLETED: '已完成', VERIFIED: '已验收', CLOSED: '已关闭', CANCELLED: '已取消'
  }
  return map[s] || status || '未知'
}

function getTypeIcon(type) {
  const icons = { repair: 'workorderRepair', inspection: 'workorderInspect', other: 'workorderOther' }
  return icons[type] || 'workorder'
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

function goBack() {
  uni.navigateBack()
}

onLoad((options) => {
  orderId.value = options.id
  loadDetail()
})

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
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
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 渐变状态头 */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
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
  margin-top: 16rpx;
}
.g-no {
  font-size: 24rpx;
  color: rgba(255,255,255,0.85);
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 5rpx 18rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  font-weight: 600;
}
.badge--primary { background: rgba(255,255,255,0.28); color: #fff; }
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--warning { background: #FFF1E0; color: #FA8C16; }
.badge--danger { background: #FFEEEE; color: #F5483B; }
.badge--info { background: rgba(255,255,255,0.22); color: #fff; }

/* 滚动内容 */
.detail-scroll {
  flex: 1;
}

/* 步骤条卡 */
.steps-card {
  background: #fff;
  border-radius: 32rpx;
  margin: 24rpx 28rpx 0;
  padding: 28rpx 16rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.steps {
  display: flex;
  align-items: flex-start;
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
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: #E5E8EE;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22rpx;
  font-weight: 600;
  color: #fff;
  z-index: 1;
}
.step.done .step-dot {
  background: #3B6FE0;
}
.step.current .step-dot {
  background: #FA8C16;
  box-shadow: 0 0 0 8rpx rgba(250,140,22,0.18);
}
.step-check {
  font-size: 22rpx;
  color: #fff;
  font-weight: 700;
}
.step-num {
  font-size: 22rpx;
  color: #9AA3B2;
}
.step.done .step-num,
.step.current .step-num {
  color: #fff;
}
.step-label {
  font-size: 20rpx;
  color: #9AA3B2;
  text-align: center;
}
.step.done .step-label {
  color: #3B6FE0;
}
.step.current .step-label {
  color: #FA8C16;
  font-weight: 600;
}
.step-line {
  position: absolute;
  top: 22rpx;
  left: 55%;
  right: -45%;
  height: 2rpx;
  background: #E5E8EE;
}
.step.done .step-line {
  background: #3B6FE0;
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
  background: #3B6FE0;
  border-radius: 6rpx;
  margin-right: 14rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #1A1F36;
  flex: 1;
}
.info-val--inline {
  display: flex;
  align-items: center;
  gap: 8rpx;
}
.sec-add {
  font-size: 24rpx;
  color: #3B6FE0;
  font-weight: 500;
  display: inline-flex;
  align-items: center;
  gap: 6rpx;
}
.count {
  font-size: 24rpx;
  color: #9AA3B2;
  margin-left: 6rpx;
  font-weight: 400;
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
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

/* 优先级 */
.priority {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
  font-weight: 600;
}
.priority-dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
}
.priority-high .priority-dot { background: #F5483B; }
.priority-high { color: #F5483B; }
.priority-medium .priority-dot { background: #FA8C16; }
.priority-medium { color: #FA8C16; }
.priority-low .priority-dot { background: #33A45E; }
.priority-low { color: #33A45E; }

/* 描述文本 */
.desc-text {
  display: block;
  font-size: 28rpx;
  color: #5A6273;
  line-height: 1.7;
  padding: 20rpx 0;
}

/* 照片行 */
.photo-row {
  display: flex;
  gap: 16rpx;
  flex-wrap: wrap;
}
.photo-thumb {
  width: 156rpx;
  height: 156rpx;
  border-radius: 20rpx;
  background: #F2F4F8;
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
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: #EBF3FF;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 22rpx;
}
.tl-dot.active {
  background: #3B6FE0;
}
.tl-dot.success {
  background: #EAFBEF;
}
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
.tl-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
}
.tl-time {
  display: block;
  font-size: 22rpx;
  color: #9AA3B2;
  margin-top: 6rpx;
}
.tl-desc {
  display: block;
  font-size: 26rpx;
  color: #5A6273;
  margin-top: 10rpx;
  line-height: 1.6;
}
.tl-photos {
  display: flex;
  gap: 12rpx;
  margin-top: 14rpx;
}
.tl-photo {
  width: 120rpx;
  height: 120rpx;
  border-radius: 16rpx;
  background: #F2F4F8;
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

/* 评论 */
.cm-item {
  display: flex;
  padding: 22rpx 0;
  gap: 18rpx;
}
.cm-item:not(:last-child) {
  border-bottom: 1rpx solid #F6F7F9;
}
.cm-avatar {
  width: 64rpx; height: 64rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 26rpx;
  font-weight: 600;
  flex-shrink: 0;
}
.cm-body {
  flex: 1;
  min-width: 0;
}
.cm-header {
  display: flex;
  align-items: center;
  margin-bottom: 8rpx;
}
.cm-user {
  font-size: 26rpx;
  font-weight: 600;
  color: #1A1F36;
  margin-right: 12rpx;
}
.cm-type {
  font-size: 20rpx;
  padding: 2rpx 12rpx;
  border-radius: 8rpx;
  margin-right: 12rpx;
}
.cm-type.type-merchant { background: #EBF3FF; color: #3B6FE0; }
.cm-type.type-staff { background: #FFF1E0; color: #FA8C16; }
.cm-time {
  font-size: 22rpx;
  color: #B8BFCC;
}
.cm-content {
  font-size: 28rpx;
  color: #5A6273;
  line-height: 1.6;
}
.cm-images {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 12rpx;
}
.cm-img {
  width: 120rpx;
  height: 120rpx;
  border-radius: 16rpx;
}

/* 底部间距 */
.bottom-spacer {
  height: 200rpx;
}

/* 底部操作 */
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
  z-index: 49;
  border-top: 1rpx solid #F2F4F8;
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
.btn-primary {
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  color: #fff;
  flex: 2;
  box-shadow: 0 8rpx 20rpx rgba(59,111,224,0.28);
}
.btn-success {
  background: linear-gradient(135deg, #4CC38A, #33A45E);
  color: #fff;
}
.btn-outline {
  background: #fff;
  color: #3B6FE0;
  border: 2rpx solid #3B6FE0;
  box-sizing: border-box;
}
.btn-warning {
  background: #FFF1E0;
  color: #FA8C16;
  border: 2rpx solid #FA8C16;
  box-sizing: border-box;
}
.btn-danger {
  background: #FFEEEE;
  color: #F5483B;
  border: 2rpx solid #F5483B;
  box-sizing: border-box;
}

/* 弹窗遮罩 */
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
  background: #fff;
  border-radius: 28rpx;
  overflow: hidden;
}
.modal-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  color: #1A1F36;
  text-align: center;
  margin-bottom: 24rpx;
}

/* 转单弹窗 */
.transfer-modal {
  padding: 36rpx;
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
  border-radius: 20rpx;
  margin-bottom: 10rpx;
  background: #F4F6FB;
}
.handler-item.selected {
  background: #EBF3FF;
  border: 2rpx solid #3B6FE0;
}
.handler-avatar {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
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
  font-weight: 600;
  color: #1A1F36;
}
.handler-dept {
  display: block;
  font-size: 22rpx;
  color: #9AA3B2;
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
  color: #FA8C16;
}
.load-label {
  font-size: 20rpx;
  color: #9AA3B2;
}
.handler-check {
  color: #3B6FE0;
  font-size: 32rpx;
  font-weight: 700;
}
.transfer-remark {
  width: 100%;
  height: 120rpx;
  padding: 16rpx 20rpx;
  font-size: 26rpx;
  background: #F4F6FB;
  border-radius: 20rpx;
  margin-bottom: 24rpx;
  box-sizing: border-box;
}

/* 评论输入弹窗 */
.comment-modal {
  padding: 36rpx;
}
.comment-textarea {
  width: 100%;
  height: 200rpx;
  padding: 20rpx;
  font-size: 28rpx;
  background: #F4F6FB;
  border-radius: 20rpx;
  margin-bottom: 24rpx;
  box-sizing: border-box;
}

.modal-actions {
  display: flex;
  gap: 20rpx;
}
.modal-btn {
  flex: 1;
  height: 84rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 14rpx;
  font-size: 28rpx;
  font-weight: 600;
}
.modal-btn.btn-cancel {
  background: #F4F6FB;
  color: #5A6273;
}
.modal-btn.btn-confirm {
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  color: #fff;
}
.modal-btn.btn-confirm.disabled {
  opacity: 0.5;
}
.modal-btn.btn-danger-confirm {
  background: #FFEEEE;
  color: #F5483B;
}

/* 关闭工单弹窗 */
.close-modal {
  padding: 36rpx;
}
.modal-desc {
  font-size: 26rpx;
  color: #5A6273;
  margin-bottom: 24rpx;
  line-height: 1.6;
}
.close-reason-textarea {
  width: 100%;
  height: 160rpx;
  padding: 20rpx;
  font-size: 28rpx;
  background: #F4F6FB;
  border-radius: 20rpx;
  margin-bottom: 24rpx;
  box-sizing: border-box;
}
</style>
