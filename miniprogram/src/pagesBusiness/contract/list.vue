<template>
  <view class="ct-page">
    <!-- 渐变标题头 -->
    <view class="grad-head">
      <view class="decor"></view>
      <view class="g-title">合同管理</view>
      <view class="g-sub">共 {{ list.length }} 份合同 · 点击查看详情</view>

      <!-- 搜索栏（嵌入头部） -->
      <view class="head-search">
        <AppIcon name="search" color="#9AA3B2" :size="32" />
        <input
          class="hs-input"
          type="text"
          placeholder="搜索合同号/商户/品牌"
          placeholder-class="hs-ph"
          v-model="keyword"
          @confirm="doSearch"
          @input="onSearchInput"
        />
        <AppIcon v-if="keyword" name="close" color="#9AA3B2" :size="28" @tap="clearSearch" />
      </view>
    </view>

    <!-- 胶囊筛选 -->
    <scroll-view scroll-x class="filters" :show-scrollbar="false">
      <view class="filters-inner">
        <view
          v-for="tab in statusTabs"
          :key="tab.key"
          :class="['filter', { on: activeStatus === tab.key }]"
          @tap="switchStatus(tab.key)"
        >
          <text>{{ tab.label }}</text>
        </view>
      </view>
    </scroll-view>

    <!-- 列表 -->
    <scroll-view
      scroll-y
      class="ct-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty">
        <AppIcon name="contract" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无合同记录</text>
      </view>

      <!-- 合同卡列表 -->
      <view class="list-card" v-if="list.length > 0">
        <view
          v-for="item in list"
          :key="item.id"
          class="li-item"
          @tap="showContractInfo(item)"
        >
          <view class="li-ico" :style="{ background: iconBg(item.status) }">
            <AppIcon name="contract" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <text class="li-t">{{ item.merchantName || '-' }}</text>
            <text class="li-s">{{ item.contractNo || '-' }} · {{ item.brandName || '无品牌' }}</text>
            <text class="li-s2">¥{{ item.standardRent ? formatMoney(item.standardRent) : '-' }}/月 · {{ formatDate(item.contractStart) }}~{{ formatDate(item.contractEnd) }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getStatusType(item.contractStatus)]">
              <text>{{ getStatusLabel(item.contractStatus) }}</text>
            </view>
            <text v-if="isExpiringSoon(item.contractEnd)" class="li-tag">即将到期</text>
          </view>
        </view>
      </view>

      <view v-if="loading" class="loading-more"><text>加载中...</text></view>
      <view v-if="!loading && noMore && list.length > 0" class="loading-more"><text>没有更多了</text></view>
    </scroll-view>

    <!-- 合同信息弹窗(简要展示) -->
    <view v-if="showModal" class="modal-mask" @tap="showModal = false">
      <view class="modal-content" @tap.stop>
        <text class="modal-title">合同信息</text>
        <view class="modal-body">
          <view class="modal-row">
            <text class="modal-key">合同编号</text>
            <text class="modal-val">{{ selectedItem.contractNo || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">商户</text>
            <text class="modal-val">{{ selectedItem.merchantName || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">品牌</text>
            <text class="modal-val">{{ selectedItem.brandName || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">铺位</text>
            <text class="modal-val">{{ selectedItem.assetName || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">合同期限</text>
            <text class="modal-val">{{ formatDate(selectedItem.contractStart) }} ~ {{ formatDate(selectedItem.contractEnd) }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">基础租金</text>
            <text class="modal-val">{{ selectedItem.standardRent ? formatMoney(selectedItem.standardRent) + ' 元' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">物业费</text>
            <text class="modal-val">{{ selectedItem.managementFee ? formatMoney(selectedItem.managementFee) + ' 元' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">面积</text>
            <text class="modal-val">{{ selectedItem.leaseArea ? selectedItem.leaseArea + ' ㎡' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">保证金</text>
            <text class="modal-val">{{ selectedItem.depositAmount ? formatMoney(selectedItem.depositAmount) + ' 元' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">签约人</text>
            <text class="modal-val">{{ selectedItem.signPerson || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">收费主体</text>
            <text class="modal-val">{{ selectedItem.signCompany || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">类型</text>
            <text class="modal-val">{{ getContractTypeLabel(selectedItem.contractType) }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">状态</text>
            <text class="modal-val">{{ getStatusLabel(selectedItem.contractStatus) }}</text>
          </view>
        </view>
        <view class="modal-footer" @tap="showModal = false">
          <text>关闭</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getContractPage } from '../api/contract'
import { formatDate, formatMoney } from '@/utils/format'

var activeStatus = ref('')
var loading = ref(false)
var refreshing = ref(false)
var noMore = ref(false)
var list = ref([])
var scrollHeight = ref(500)
var showModal = ref(false)
var selectedItem = ref({})
var keyword = ref('')

var queryParams = reactive({
  page: 1,
  size: 20,
  contractStatus: '',
  keyword: ''
})

// 搜索相关
var searchTimer = null
function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(function() {
    doSearch()
  }, 500)
}

function doSearch() {
  queryParams.keyword = keyword.value.trim()
  loadData()
}

function clearSearch() {
  keyword.value = ''
  queryParams.keyword = ''
  loadData()
}

var statusTabs = [
  { key: '', label: '全部' },
  { key: 'ACTIVE', label: '生效中' },
  { key: 'PENDING_EFFECTIVE', label: '待生效' },
  { key: 'DRAFT', label: '草稿' },
  { key: 'PENDING', label: '待审批' },
  { key: 'EXPIRED', label: '已到期' },
  { key: 'TERMINATED', label: '已终止' }
]

var statusMap = {
  DRAFT: { label: '草稿', type: 'info' },
  PENDING: { label: '待审批', type: 'warning' },
  ACTIVE: { label: '生效中', type: 'success' },
  PENDING_EFFECTIVE: { label: '待生效', type: 'warning' },
  EXPIRED: { label: '已到期', type: 'warning' },
  TERMINATED: { label: '已终止', type: 'danger' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getContractTypeLabel(type) {
  var map = { NEW: '新签', RENEWAL: '续签' }
  return map[type] || type || '-'
}

function isExpiringSoon(contractEnd) {
  if (!contractEnd) return false
  var diff = new Date(contractEnd).getTime() - Date.now()
  return diff > 0 && diff < 90 * 24 * 60 * 60 * 1000
}

// 图标软背景（按状态）
function iconBg(s) {
  if (s === 'ACTIVE') return '#EAFBEF'
  if (s === 'TERMINATED') return '#FFEEEE'
  if (s === 'EXPIRED' || s === 'PENDING' || s === 'PENDING_EFFECTIVE') return '#FFF1E0'
  return '#F3EEFF'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 260
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  queryParams.contractStatus = activeStatus.value
  noMore.value = false
  try {
    var res = await getContractPage(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = data.records
      noMore.value = data.records.length < queryParams.size
    } else if (Array.isArray(data)) {
      list.value = data
      noMore.value = true
    } else {
      list.value = []
      noMore.value = true
    }
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (loading.value || noMore.value) return
  queryParams.page++
  loading.value = true
  try {
    var res = await getContractPage(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = list.value.concat(data.records)
      noMore.value = data.records.length < queryParams.size
    } else {
      noMore.value = true
    }
  } catch (e) {
    queryParams.page--
  } finally {
    loading.value = false
  }
}

async function onRefresh() {
  refreshing.value = true
  await loadData()
  refreshing.value = false
}

function switchStatus(key) {
  activeStatus.value = key
  loadData()
}

function showContractInfo(item) {
  selectedItem.value = item
  showModal.value = true
}

</script>

<style lang="scss" scoped>
.ct-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 渐变标题头（紫） */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #9B8CFF 0%, #722ED1 100%);
  padding: 32rpx 36rpx 40rpx;
  border-radius: 0 0 52rpx 52rpx;
  overflow: hidden;
}
.decor {
  position: absolute;
  top: -120rpx; right: -80rpx;
  width: 320rpx; height: 320rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
  border-radius: 50%;
}
.g-title {
  font-size: 42rpx;
  font-weight: 800;
  color: #fff;
  position: relative;
  z-index: 2;
}
.g-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.85);
  margin-top: 10rpx;
  position: relative;
  z-index: 2;
}

/* 搜索栏（嵌入头部） */
.head-search {
  margin-top: 24rpx;
  display: flex;
  align-items: center;
  background: rgba(255,255,255,0.96);
  border-radius: 36rpx;
  padding: 14rpx 26rpx;
  position: relative;
  z-index: 2;
  box-shadow: 0 6rpx 18rpx rgba(114,45,209,0.12);
}
.hs-icon {
  font-size: 28rpx;
  margin-right: 14rpx;
  color: #9AA3B2;
}
.hs-input {
  flex: 1;
  font-size: 26rpx;
  color: #1A1F36;
}
.hs-ph {
  color: #B8BFCC;
}
.hs-clear {
  font-size: 26rpx;
  color: #9AA3B2;
  padding: 6rpx;
}

/* 胶囊筛选 */
.filters {
  white-space: nowrap;
  padding: 24rpx 28rpx 16rpx;
  flex-shrink: 0;
}
.filters-inner {
  display: inline-flex;
  gap: 18rpx;
}
.filter {
  display: inline-flex;
  align-items: center;
  padding: 14rpx 34rpx;
  border-radius: 36rpx;
  font-size: 26rpx;
  color: #6E7585;
  background: #fff;
  box-shadow: 0 4rpx 12rpx rgba(28,34,48,0.05);
  flex-shrink: 0;
}
.filter.on {
  background: #722ED1;
  color: #fff;
  font-weight: 600;
}

.ct-scroll {
  flex: 1;
}

/* 白卡列表 */
.list-card {
  background: #fff;
  border-radius: 32rpx;
  margin: 0 28rpx 28rpx;
  padding: 8rpx 28rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.li-item {
  display: flex;
  align-items: center;
  gap: 22rpx;
  padding: 26rpx 0;
  border-bottom: 1rpx solid #F2F4F8;
}
.li-item:last-child {
  border-bottom: none;
}
.li-ico {
  width: 76rpx; height: 76rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.li-emoji {
  font-size: 36rpx;
}
.li-txt {
  flex: 1;
  min-width: 0;
}
.li-t {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-s {
  display: block;
  font-size: 24rpx;
  color: #9AA3B2;
  margin-top: 6rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-s2 {
  display: block;
  font-size: 22rpx;
  color: #B8BFCC;
  margin-top: 4rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-right {
  text-align: right;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8rpx;
}
.li-tag {
  font-size: 20rpx;
  color: #F5483B;
  background: #FFEEEE;
  padding: 3rpx 12rpx;
  border-radius: 14rpx;
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 5rpx 18rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  font-weight: 600;
}
.badge--primary { background: #EBF3FF; color: #3B6FE0; }
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--warning { background: #FFF1E0; color: #FA8C16; }
.badge--danger { background: #FFEEEE; color: #F5483B; }
.badge--info { background: #F2F4F8; color: #6E7585; }

/* 空状态 */
.empty {
  text-align: center;
  padding: 140rpx 0;
}
.empty-icon {
  font-size: 96rpx;
  display: block;
}
.empty-text {
  font-size: 28rpx;
  color: #9AA3B2;
  display: block;
  margin-top: 20rpx;
}

.loading-more {
  text-align: center;
  padding: 28rpx;
  font-size: 24rpx;
  color: #B8BFCC;
}

/* 弹窗 */
.modal-mask {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: flex-end; justify-content: center;
  z-index: 100;
}
.modal-content {
  width: 100%; background: #fff;
  border-radius: 32rpx 32rpx 0 0; padding: 40rpx 32rpx;
  max-height: 80vh;
}
.modal-title {
  display: block; font-size: 32rpx; font-weight: 600; color: #1A1F36;
  text-align: center; margin-bottom: 32rpx;
}
.modal-body {
  max-height: 60vh; overflow-y: auto;
}
.modal-row {
  display: flex; padding: 16rpx 0; font-size: 26rpx;
}
.modal-row:not(:last-child) { border-bottom: 1rpx solid #F2F4F8; }
.modal-key { color: #9AA3B2; width: 160rpx; flex-shrink: 0; }
.modal-val { color: #1A1F36; flex: 1; text-align: right; font-weight: 500; }
.modal-footer {
  margin-top: 32rpx; height: 80rpx; border-radius: 40rpx;
  background: #722ED1; color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 28rpx; font-weight: 600;
}
</style>
