<template>
  <view class="invoice-info-page">
    <!-- 顶部提示 -->
    <view class="tip-card" v-if="invoiceList.length === 0 && !loading">
      <text class="tip-text">您还没有开票信息，请先添加开票抬头</text>
    </view>

    <!-- 开票信息列表 -->
    <view class="invoice-list" v-if="invoiceList.length > 0">
      <view
        class="invoice-card"
        v-for="item in invoiceList"
        :key="item.id"
        @click="handleSelect(item)"
      >
        <view class="card-header">
          <view class="title-row">
            <text class="title-type" :class="item.titleType === 1 ? 'company' : 'personal'">
              {{ item.titleType === 1 ? '企业' : '个人' }}
            </text>
            <text class="title-name">{{ item.titleName }}</text>
          </view>
          <view class="default-tag" v-if="item.isDefault === 1">默认</view>
        </view>
        <view class="card-body">
          <view class="info-row" v-if="item.taxNo">
            <text class="label">税号：</text>
            <text class="value">{{ item.taxNo }}</text>
          </view>
          <view class="info-row" v-if="item.phone">
            <text class="label">电话：</text>
            <text class="value">{{ item.phone }}</text>
          </view>
          <view class="info-row" v-if="item.email">
            <text class="label">邮箱：</text>
            <text class="value">{{ item.email }}</text>
          </view>
        </view>
        <view class="card-footer">
          <view class="btn-set-default" v-if="item.isDefault !== 1" @click.stop="handleSetDefault(item)">
            设为默认
          </view>
          <view class="btn-edit" @click.stop="handleEdit(item)">编辑</view>
          <view class="btn-delete" @click.stop="handleDelete(item)">删除</view>
        </view>
      </view>
    </view>

    <!-- 加载中 -->
    <view class="loading-container" v-if="loading">
      <uni-load-more status="loading" />
    </view>

    <!-- 底部按钮 -->
    <view class="bottom-bar">
      <button class="add-btn" @click="handleAdd">
        <AppIcon name="plus" color="#FFFFFF" :size="32" />
        <text>添加开票信息</text>
      </button>
    </view>
  </view>
</template>

<script>
import request from '@/utils/request'

export default {
  data() {
    return {
      loading: false,
      invoiceList: [],
      selectMode: false,
      eventChannel: null
    }
  },
  methods: {
    async loadList() {
      this.loading = true
      try {
        const res = await request({
          url: '/merchant/invoice-info/my-list',
          method: 'get'
        })
        if (res.code === 200) {
          this.invoiceList = res.data || []
        }
      } catch (e) {
        console.error('加载开票信息失败', e)
      } finally {
        this.loading = false
      }
    },

    handleAdd() {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/invoice-info-edit'
      })
    },

    handleEdit(item) {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/invoice-info-edit?id=' + item.id
      })
    },

    async handleSetDefault(item) {
      try {
        uni.showLoading({ title: '设置中...' })
        const res = await request({
          url: '/merchant/invoice-info/set-default',
          method: 'put',
          data: { infoId: item.id }
        })
        uni.hideLoading()
        if (res.code === 200) {
          uni.showToast({ title: '设置成功', icon: 'success' })
          this.loadList()
        } else {
          uni.showToast({ title: res.message || '设置失败', icon: 'none' })
        }
      } catch (e) {
        uni.hideLoading()
        uni.showToast({ title: '设置失败', icon: 'none' })
      }
    },

    async handleDelete(item) {
      const [err] = await uni.showModal({
        title: '提示',
        content: '确定要删除此开票信息吗？'
      })
      if (err) return

      try {
        uni.showLoading({ title: '删除中...' })
        const res = await request({
          url: '/merchant/invoice-info/' + item.id,
          method: 'delete'
        })
        uni.hideLoading()
        if (res.code === 200) {
          uni.showToast({ title: '删除成功', icon: 'success' })
          this.loadList()
        } else {
          uni.showToast({ title: res.message || '删除失败', icon: 'none' })
        }
      } catch (e) {
        uni.hideLoading()
        uni.showToast({ title: '删除失败', icon: 'none' })
      }
    },

    handleSelect(item) {
      if (!this.selectMode) return
      // 通过 eventChannel 传递数据
      if (this.eventChannel) {
        this.eventChannel.emit('selectInvoiceInfo', item)
      }
      uni.navigateBack()
    }
  },
  onLoad(options) {
    if (options.select === 'true') {
      this.selectMode = true
      uni.setNavigationBarTitle({ title: '选择开票信息' })
      // 获取 eventChannel
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      this.eventChannel = currentPage.getOpenerEventChannel?.()
    }
    this.loadList()
  }
}
</script>

<style lang="scss" scoped>
.invoice-info-page {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 120rpx;
}

.tip-card {
  margin: 30rpx;
  padding: 40rpx;
  background-color: #fff;
  border-radius: 16rpx;
  text-align: center;

  .tip-text {
    color: #999;
    font-size: 28rpx;
  }
}

.invoice-list {
  padding: 20rpx;
}

.invoice-card {
  background-color: #fff;
  border-radius: 16rpx;
  margin-bottom: 20rpx;
  padding: 30rpx;

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20rpx;

    .title-row {
      display: flex;
      align-items: center;
      gap: 16rpx;

      .title-type {
        padding: 4rpx 16rpx;
        border-radius: 8rpx;
        font-size: 22rpx;

        &.company {
          background-color: #e6f7ff;
          color: #1890ff;
        }

        &.personal {
          background-color: #f6ffed;
          color: #52c41a;
        }
      }

      .title-name {
        font-size: 32rpx;
        font-weight: 600;
        color: #333;
      }
    }

    .default-tag {
      padding: 4rpx 16rpx;
      background-color: #fff7e6;
      color: #fa8c16;
      border-radius: 8rpx;
      font-size: 22rpx;
    }
  }

  .card-body {
    .info-row {
      display: flex;
      margin-bottom: 12rpx;

      .label {
        color: #999;
        font-size: 26rpx;
        width: 100rpx;
      }

      .value {
        color: #666;
        font-size: 26rpx;
        flex: 1;
      }
    }
  }

  .card-footer {
    display: flex;
    justify-content: flex-end;
    gap: 20rpx;
    margin-top: 20rpx;
    padding-top: 20rpx;
    border-top: 1rpx solid #eee;

    view {
      padding: 10rpx 24rpx;
      border-radius: 8rpx;
      font-size: 24rpx;
    }

    .btn-set-default {
      color: #1890ff;
      background-color: #e6f7ff;
    }

    .btn-edit {
      color: #52c41a;
      background-color: #f6ffed;
    }

    .btn-delete {
      color: #ff4d4f;
      background-color: #fff1f0;
    }
  }
}

.loading-container {
  padding: 40rpx;
}

.bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 20rpx 30rpx;
  background-color: #fff;
  box-shadow: 0 -2rpx 10rpx rgba(0,0,0,0.05);

  .add-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10rpx;
    background-color: #1890ff;
    color: #fff;
    border: none;
    border-radius: 50rpx;
    height: 88rpx;
    font-size: 30rpx;

    .btn-icon {
      font-size: 36rpx;
    }
  }
}
</style>
