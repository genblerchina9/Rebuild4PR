<template>
  <view class="form-page">
    <scroll-view scroll-y class="form-scroll" :style="{ height: scrollHeight + 'px' }">

      <!-- 基本信息 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">{{ isEdit ? '修改销售数据' : '填报今日销售' }}</text>
        </view>

        <!-- 商户选择 -->
        <view v-if="showMerchantSelect" class="form-item">
          <text class="form-label">商户</text>
          <view class="form-picker" @click="showMerchantPicker">
            <text :class="{ placeholder: !form.merchantName }">{{ form.merchantName || '请选择商户' }}</text>
            <text class="picker-arrow">&#x203A;</text>
          </view>
        </view>

        <!-- 合同选择 -->
        <view v-if="showContractSelect" class="form-item">
          <text class="form-label">合同</text>
          <view class="form-picker" @click="showContractPicker">
            <text :class="{ placeholder: !form.contractNo }">{{ form.contractNo || '请选择合同' }}</text>
            <text class="picker-arrow">&#x203A;</text>
          </view>
        </view>

        <!-- 日期 -->
        <view class="form-item">
          <text class="form-label">上报日期</text>
          <picker v-if="!isEdit" mode="date" :value="form.reportDate" @change="onDateChange">
            <view class="form-picker">
              <text :class="{ placeholder: !form.reportDate }">{{ form.reportDate || '请选择日期' }}</text>
              <text class="picker-arrow">&#x203A;</text>
            </view>
          </picker>
          <view v-else class="form-value-static"><text>{{ form.reportDate }}</text></view>
        </view>

        <!-- 终端号 -->
        <view class="form-item">
          <text class="form-label">终端号</text>
          <input :value="form.terminalNo" class="text-input text-input-readonly" placeholder="自动生成" disabled />
        </view>
      </view>

      <!-- 销售明细（按行） -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">销售明细</text>
        </view>
        <view v-for="(item, index) in form.items" :key="index" class="sales-row">
          <view class="sales-row-top">
            <view class="sales-type-btn" @click="openTypePicker(index)">
              <text :class="{ placeholder: !item.salesType }">{{ getSalesTypeLabel(item.salesType) || '选择类型' }}</text>
              <text class="picker-arrow">›</text>
            </view>
            <!-- 删除 -->
            <view v-if="form.items.length > 1" class="row-delete" @click="removeItemRow(index)">
              <text class="delete-text">删除</text>
            </view>
          </view>
          <view class="sales-row-bottom">
            <view class="field-group">
              <text class="field-label">数量</text>
              <input v-model="item.quantity" type="number" class="field-input" placeholder="1" @input="calcRowSubtotal(item)" />
            </view>
            <view class="field-group">
              <text class="field-label">金额(元)</text>
              <input v-model="item.amount" type="digit" class="field-input" placeholder="0.00" @input="calcRowSubtotal(item)" />
            </view>
          </view>
        </view>
        <!-- 添加行 -->
        <view class="add-row-btn" @click="addItemRow">
          <text class="add-row-text">＋ 添加一行</text>
        </view>
        <!-- 合计 -->
        <view class="total-bar">
          <text class="total-label">合计：</text>
          <text class="total-value">¥ {{ totalAmount }}</text>
        </view>
      </view>

      <!-- 支付方式 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">支付方式</text>
        </view>
        <view v-for="(pm, pidx) in form.payments" :key="pm.code" class="payment-row">
          <text class="payment-name">{{ pm.name }}</text>
          <view class="payment-right">
            <input v-model="pm.amount" type="digit" class="payment-input" placeholder="0.00" />
            <view class="payment-remove" @click="removePayment(pidx)">
              <text class="delete-text">×</text>
            </view>
          </view>
        </view>
        <view class="add-row-btn" @click="addPayment">
          <text class="add-row-text">＋ 添加支付方式</text>
        </view>
        <view v-if="form.payments.length > 0" class="total-bar">
          <text class="total-label">支付合计：</text>
          <text class="total-value">¥ {{ paymentTotal }}</text>
        </view>
      </view>

      <!-- 小票上传 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">小票上传 <text class="optional">(选填，最多5张)</text></text>
        </view>
        <view class="upload-area">
          <view v-for="(att, idx) in form.attachments" :key="idx" class="upload-item">
            <image :src="resolveImageUrl(att.url)" class="upload-img" mode="aspectFill" @click="previewImage(att.url)" />
            <view class="upload-remove" @click="removeAttachment(idx)">
              <text class="remove-x">×</text>
            </view>
          </view>
          <view v-if="form.attachments.length < 5" class="upload-add" @click="chooseReceipt">
            <text class="upload-plus">＋</text>
          </view>
        </view>
      </view>

      <!-- 备注 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">备注 <text class="optional">(选填)</text></text>
        </view>
        <textarea v-model="form.remark" class="remark-input" placeholder="请输入备注信息" :maxlength="500" auto-height></textarea>
      </view>

      <!-- 提交 -->
      <view class="submit-bar">
        <view class="submit-btn" :class="{ disabled: !canSubmit || submitting }" @tap="handleSubmit">
          <text>{{ submitting ? '提交中...' : (isEdit ? '保存修改' : '提交填报') }}</text>
        </view>
      </view>
      <view class="bottom-spacer"></view>
    </scroll-view>

    <!-- 自定义销售类型选择弹窗 -->
    <view v-if="showTypePicker" class="picker-mask" @click="closeTypePicker">
      <view class="picker-sheet" @click.stop>
        <view class="picker-sheet-header">
          <text class="picker-sheet-title">选择销售类型</text>
          <view class="picker-sheet-close" @click="closeTypePicker">
            <text class="close-x">✕</text>
          </view>
        </view>
        <view v-for="opt in getAvailableTypes(pickingIndex)" :key="opt.value" class="picker-sheet-item" @click="onTypePickedFromSheet(opt.value)">
          <text class="picker-sheet-label">{{ opt.label }}</text>
          <text v-if="form.items[pickingIndex] && form.items[pickingIndex].salesType === opt.value" class="picker-check">✓</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, reactive, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'
import { submitSalesReport, updateSalesReport, getPaymentMethods, getSalesReportDetail } from '../api/salesReport'
import { BASE_URL } from '@/utils/request'

var userStore = useUserStore()

var scrollHeight = ref(500)
var submitting = ref(false)
var isEdit = ref(false)
var editId = ref(null)

var showTypePicker = ref(false)
var pickingIndex = ref(-1)

var salesTypeOptions = [
  { label: '堂食', value: 'DINE_IN' },
  { label: '外卖', value: 'TAKEOUT' },
  { label: '团购', value: 'GROUP_BUY' },
  { label: '配送', value: 'DELIVERY' },
  { label: '线上电商', value: 'ONLINE' },
  { label: '线下门店', value: 'OFFLINE' },
  { label: '其他', value: 'OTHER' }
]

var allPaymentOptions = []

var form = reactive({
  merchantId: '',
  merchantName: '',
  contractId: '',
  contractNo: '',
  reportDate: '',
  terminalNo: '',
  remark: '',
  items: [{ salesType: null, quantity: '1', amount: '' }],
  payments: [],
  attachments: []
})

var showMerchantSelect = computed(function() {
  return userStore.isMerchant && userStore.merchantCount > 1
})

var showContractSelect = computed(function() {
  if (!userStore.isMerchant) return false
  var merchant = userStore.currentMerchant
  return merchant && merchant.contracts && merchant.contracts.length > 1
})

var totalAmount = computed(function() {
  var sum = 0
  for (var i = 0; i < form.items.length; i++) {
    var amt = parseFloat(form.items[i].amount) || 0
    sum += amt
  }
  return sum.toFixed(2)
})

var paymentTotal = computed(function() {
  var sum = 0
  for (var i = 0; i < form.payments.length; i++) {
    sum += parseFloat(form.payments[i].amount) || 0
  }
  return sum.toFixed(2)
})

var canSubmit = computed(function() {
  if (!form.reportDate) return false
  var hasValidItem = false
  for (var i = 0; i < form.items.length; i++) {
    if (form.items[i].salesType && parseFloat(form.items[i].amount) > 0) {
      hasValidItem = true
      break
    }
  }
  if (!hasValidItem) return false
  if (userStore.isMerchant && (!form.merchantId || !form.contractId)) return false
  return true
})

onLoad(function(options) {
  if (options.id) {
    isEdit.value = true
    editId.value = options.id
  } else {
    var d = new Date()
    var year = d.getFullYear()
    var month = String(d.getMonth() + 1).padStart(2, '0')
    var day = String(d.getDate()).padStart(2, '0')
    form.reportDate = year + '-' + month + '-' + day
  }
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight

  // 自动生成终端号
  form.terminalNo = '999' + String(Date.now()).slice(-6)

  // 商户身份：自动填充
  if (userStore.isMerchant) {
    initMerchantInfo()
  }
  // 加载支付方式
  loadPaymentMethods()

  // 编辑模式：从服务器加载完整数据
  if (isEdit.value && editId.value) {
    loadEditData()
  }
})

function initMerchantInfo() {
  var merchant = userStore.currentMerchant
  var contract = userStore.currentContract
  if (merchant) {
    form.merchantId = merchant.merchantId
    form.merchantName = merchant.merchantName
  }
  if (contract) {
    form.contractId = contract.contractId
    form.contractNo = contract.contractNo
  }
}

async function loadEditData() {
  try {
    var res = await getSalesReportDetail(editId.value)
    var data = res.data
    if (!data) return

    form.reportDate = data.reportDate || ''
    form.terminalNo = data.terminalNo || form.terminalNo
    form.remark = data.remark || ''
    form.merchantId = data.merchantId || form.merchantId
    form.merchantName = data.merchantName || form.merchantName
    form.contractId = data.contractId || form.contractId
    form.contractNo = data.contractNo || form.contractNo

    // 回填销售明细
    if (data.items && data.items.length > 0) {
      form.items = data.items.map(function(it) {
        return {
          salesType: it.salesType || null,
          quantity: String(it.quantity || 1),
          amount: it.subtotal != null ? String(it.subtotal) : (it.unitPrice != null ? String(it.unitPrice) : '')
        }
      })
    }

    // 回填支付明细
    if (data.payments && data.payments.length > 0) {
      form.payments = data.payments.map(function(pm) {
        return {
          code: pm.paymentMethodCode || '',
          name: pm.paymentMethodName || pm.paymentMethodCode || '',
          amount: pm.amount != null ? String(pm.amount) : ''
        }
      })
    }

    // 回填附件
    if (data.attachments) {
      try {
        var atts = typeof data.attachments === 'string' ? JSON.parse(data.attachments) : data.attachments
        if (Array.isArray(atts)) {
          form.attachments = atts
        }
      } catch (e) { /* ignore */ }
    }
  } catch (e) {
    uni.showToast({ title: '加载数据失败', icon: 'none' })
  }
}

function loadPaymentMethods() {
  getPaymentMethods().then(function(res) {
    var list = res.data || []
    allPaymentOptions = list.map(function(pm) {
      return { code: pm.instrumentCode, name: pm.instrumentName }
    })
  }).catch(function() {
    allPaymentOptions = [
      { code: 'WECHAT', name: '微信支付' },
      { code: 'ALIPAY', name: '支付宝' },
      { code: 'CASH', name: '现金' }
    ]
  })
}

function addPayment() {
  var usedCodes = form.payments.map(function(p) { return p.code })
  var available = allPaymentOptions.filter(function(o) {
    return usedCodes.indexOf(o.code) === -1
  })
  if (available.length === 0) {
    uni.showToast({ title: '已添加所有支付方式', icon: 'none' })
    return
  }
  var labels = available.map(function(o) { return o.name })
  uni.showActionSheet({
    itemList: labels,
    success: function(res) {
      var chosen = available[res.tapIndex]
      form.payments.push({ code: chosen.code, name: chosen.name, amount: '' })
    }
  })
}

function removePayment(index) {
  form.payments.splice(index, 1)
}

function getSalesTypeLabel(value) {
  for (var i = 0; i < salesTypeOptions.length; i++) {
    if (salesTypeOptions[i].value === value) return salesTypeOptions[i].label
  }
  return ''
}

function getAvailableTypes(index) {
  var usedTypes = form.items.map(function(r) { return r.salesType })
  return salesTypeOptions.filter(function(o) {
    return usedTypes.indexOf(o.value) === -1 || form.items[index].salesType === o.value
  })
}

function getAvailableTypeLabels(index) {
  return getAvailableTypes(index).map(function(o) { return o.label })
}

function openTypePicker(index) {
  pickingIndex.value = index
  showTypePicker.value = true
}

function onTypePickedFromSheet(typeValue) {
  var index = pickingIndex.value
  if (index < 0) return
  var item = JSON.parse(JSON.stringify(form.items[index]))
  item.salesType = typeValue
  form.items.splice(index, 1, item)
  showTypePicker.value = false
}

function closeTypePicker() {
  showTypePicker.value = false
}

function calcRowSubtotal(item) {
  // 金额和数量由用户输入，无需额外计算
}

function addItemRow() {
  form.items.push({ salesType: null, quantity: '1', amount: '' })
}

function removeItemRow(index) {
  form.items.splice(index, 1)
}

function showMerchantPicker() {
  var list = userStore.merchantList.map(function(m) { return m.merchantName })
  uni.showActionSheet({
    itemList: list,
    success: function(res) {
      var merchant = userStore.merchantList[res.tapIndex]
      userStore.switchMerchant(merchant)
      form.merchantId = merchant.merchantId
      form.merchantName = merchant.merchantName
      if (merchant.contracts && merchant.contracts.length > 0) {
        var contract = merchant.contracts[0]
        form.contractId = contract.contractId
        form.contractNo = contract.contractNo
      } else {
        form.contractId = ''
        form.contractNo = ''
      }
    }
  })
}

function showContractPicker() {
  var merchant = userStore.currentMerchant
  if (!merchant || !merchant.contracts) return
  var list = merchant.contracts.map(function(c) {
    var label = c.contractNo
    if (c.shops) label += ' - ' + c.shops
    return label
  })
  uni.showActionSheet({
    itemList: list,
    success: function(res) {
      var contract = merchant.contracts[res.tapIndex]
      userStore.switchContract(contract)
      form.contractId = contract.contractId
      form.contractNo = contract.contractNo
    }
  })
}

function onDateChange(e) {
  form.reportDate = e.detail.value
}

function chooseReceipt() {
  if (form.attachments.length >= 5) {
    uni.showToast({ title: '最多上传5张', icon: 'none' })
    return
  }
  uni.chooseImage({
    count: 5 - form.attachments.length,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: function(res) {
      res.tempFilePaths.forEach(function(path) {
        uni.uploadFile({
          url: BASE_URL + '/file/upload',
          filePath: path,
          name: 'file',
          header: { Authorization: 'Bearer ' + (userStore.token || '') },
          success: function(uploadRes) {
            try {
              var data = JSON.parse(uploadRes.data)
              if (data.code === 200 && data.data) {
                form.attachments.push({ name: data.data.originalName || 'receipt', url: data.data.url })
              }
            } catch (e) { /* ignore parse error */ }
          },
          fail: function() {
            uni.showToast({ title: '上传失败', icon: 'none' })
          }
        })
      })
    }
  })
}

function previewImage(url) {
  var fullUrl = resolveImageUrl(url)
  uni.previewImage({ urls: [fullUrl], current: fullUrl })
}

function removeAttachment(idx) {
  form.attachments.splice(idx, 1)
}

function resolveImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return BASE_URL + url
}

async function handleSubmit() {
  if (!canSubmit.value || submitting.value) return
  submitting.value = true
  try {
    var submitData = {
      reportDate: form.reportDate,
      terminalNo: form.terminalNo,
      remark: form.remark,
      contractId: form.contractId || undefined,
      merchantId: form.merchantId || undefined,
      items: form.items.filter(function(r) { return r.salesType && parseFloat(r.amount) > 0 }).map(function(r) {
        return { salesType: r.salesType, quantity: parseInt(r.quantity) || 1, amount: parseFloat(r.amount) || 0 }
      }),
      payments: form.payments.filter(function(p) { return parseFloat(p.amount) > 0 }).map(function(p) {
        return { paymentMethodCode: p.code, amount: parseFloat(p.amount) || 0 }
      }),
      attachments: form.attachments.length > 0 ? JSON.stringify(form.attachments) : undefined
    }

    if (isEdit.value) {
      await updateSalesReport(editId.value, {
        salesAmount: totalAmount.value,
        remark: form.remark,
        attachments: form.attachments.length > 0 ? JSON.stringify(form.attachments) : undefined,
        items: submitData.items,
        payments: submitData.payments
      })
      uni.showToast({ title: '修改成功', icon: 'success' })
    } else {
      await submitSalesReport(submitData)
      uni.showToast({ title: '提交成功', icon: 'success' })
    }
    setTimeout(function() { uni.navigateBack() }, 1500)
  } catch (e) {
    uni.showToast({ title: e.message || '提交失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.form-page {
  min-height: 100vh;
  background: $bg-page;
}

.section-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
}
.section-header { margin-bottom: 24rpx; }
.section-title { font-size: 30rpx; font-weight: 600; color: $text-primary; }
.optional { color: $text-muted; font-weight: 400; font-size: 24rpx; }

/* Form items */
.form-item {
  margin-bottom: 28rpx;
  &:last-child { margin-bottom: 0; }
}
.form-label {
  display: block; font-size: 26rpx; font-weight: 500; color: $text-primary; margin-bottom: 12rpx;
}
.form-picker {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16rpx 20rpx; background: $bg-page; border-radius: 8rpx;
  font-size: 28rpx; color: $text-primary;
}
.placeholder { color: $text-muted; }
.picker-arrow { font-size: 28rpx; color: $text-muted; }
.form-value-static {
  padding: 16rpx 20rpx; background: $bg-page; border-radius: 8rpx;
  font-size: 28rpx; color: $text-secondary;
}
.text-input {
  padding: 16rpx 20rpx; background: $bg-page; border-radius: 8rpx;
  font-size: 28rpx; border: 2rpx solid $border-color;
}
.text-input-readonly { opacity: 0.6; color: $text-muted; }

/* Sales rows */
.sales-row {
  background: $bg-page; border-radius: 8rpx; padding: 20rpx; margin-bottom: 16rpx;
}
.sales-row-top {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 16rpx;
}
.sales-type-btn {
  display: flex; align-items: center; gap: 8rpx;
  padding: 12rpx 24rpx; background: #fff; border-radius: 8rpx;
  border: 2rpx solid $border-color; font-size: 28rpx;
}
.row-delete { padding: 8rpx 16rpx; }
.delete-text { font-size: 26rpx; color: #f56c6c; }
.sales-row-bottom {
  display: flex; gap: 20rpx;
}
.field-group { flex: 1; }
.field-label { display: block; font-size: 24rpx; color: $text-muted; margin-bottom: 8rpx; }
.field-input {
  padding: 12rpx 16rpx; background: #fff; border-radius: 8rpx;
  border: 2rpx solid $border-color; font-size: 28rpx;
}
.add-row-btn {
  text-align: center; padding: 20rpx; margin-top: 8rpx;
  border: 2rpx dashed $border-color; border-radius: 8rpx;
}
.add-row-text { font-size: 28rpx; color: $brand-primary; }
.total-bar {
  display: flex; justify-content: flex-end; align-items: center;
  margin-top: 20rpx; padding-top: 16rpx; border-top: 2rpx solid $border-color;
}
.total-label { font-size: 28rpx; color: $text-secondary; }
.total-value { font-size: 34rpx; font-weight: 700; color: $text-primary; margin-left: 8rpx; }

/* Payment */
.payment-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 12rpx 0; border-bottom: 2rpx solid $border-color;
  &:last-child { border-bottom: none; }
}
.payment-name { font-size: 28rpx; color: $text-primary; }
.payment-right { display: flex; align-items: center; gap: 12rpx; }
.payment-input {
  width: 200rpx; text-align: right; font-size: 28rpx;
  padding: 8rpx 16rpx; background: #fff; border-radius: 8rpx;
  border: 2rpx solid $border-color;
}
.payment-remove {
  width: 48rpx; height: 48rpx; display: flex; align-items: center; justify-content: center;
}
.payment-remove .delete-text { font-size: 32rpx; color: #f56c6c; }

/* Upload */
.upload-area {
  display: flex; flex-wrap: wrap; gap: 16rpx;
}
.upload-item {
  width: 160rpx; height: 160rpx; position: relative; border-radius: 8rpx; overflow: hidden;
}
.upload-img { width: 100%; height: 100%; }
.upload-remove {
  position: absolute; top: 0; right: 0; width: 40rpx; height: 40rpx;
  background: rgba(0,0,0,0.5); display: flex; align-items: center; justify-content: center;
}
.remove-x { color: #fff; font-size: 28rpx; }
.upload-add {
  width: 160rpx; height: 160rpx; border: 2rpx dashed $border-color;
  border-radius: 8rpx; display: flex; align-items: center; justify-content: center;
}
.upload-plus { font-size: 56rpx; color: $text-muted; }

/* Remark */
.remark-input {
  width: 100%; min-height: 120rpx; font-size: 26rpx; color: $text-primary;
  padding: 16rpx; box-sizing: border-box; background: $bg-page; border-radius: 8rpx;
}

/* Submit */
.submit-bar { padding: 24rpx 32rpx; }
.submit-btn {
  text-align: center; padding: 24rpx; border-radius: $radius-md;
  background: $brand-primary; color: #fff; font-size: 30rpx; font-weight: 600;
  &:active { opacity: 0.85; }
  &.disabled { opacity: 0.5; }
}
.bottom-spacer { height: 32rpx; }

/* Custom type picker sheet */
.picker-mask {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.5); z-index: 999;
  display: flex; align-items: flex-end; justify-content: center;
}
.picker-sheet {
  width: 100%; background: #fff; border-radius: 24rpx 24rpx 0 0;
  padding-bottom: env(safe-area-inset-bottom);
}
.picker-sheet-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 28rpx 32rpx; border-bottom: 2rpx solid #f0f0f0;
}
.picker-sheet-title { font-size: 32rpx; font-weight: 600; color: $text-primary; }
.picker-sheet-close { padding: 8rpx; }
.close-x { font-size: 32rpx; color: $text-muted; }
.picker-sheet-item {
  display: flex; justify-content: space-between; align-items: center;
  padding: 28rpx 32rpx; border-bottom: 2rpx solid #f5f5f5;
  &:active { background: #f5f5f5; }
  &:last-child { border-bottom: none; }
}
.picker-sheet-label { font-size: 34rpx; color: $text-primary; }
.picker-check { font-size: 34rpx; color: $brand-primary; font-weight: 600; }
</style>
