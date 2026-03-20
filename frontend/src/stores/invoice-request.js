/**
 * 开票申请状态管理
 * 注意：不使用持久化存储，页面刷新后数据会清空
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useInvoiceRequestStore = defineStore('invoiceRequest', () => {
  // ========== 状态 ==========
  const billIds = ref([])
  const selectedBills = ref([])
  const invoiceInfoId = ref(null)
  const selectedInvoiceInfo = ref(null)
  const currentMerchantId = ref(null)

  // 表单状态
  // 后台PC端固定为邮箱方式，微信卡包仅小程序端支持
  const deliverType = ref('2')
  const buyerEmail = ref('')
  const remark = ref('')

  // ========== 计算属性 ==========
  const totalAmount = computed(() => {
    return selectedBills.value.reduce((sum, bill) => {
      const amount = bill.status === 'PAID' || bill.status === 'PARTIAL'
        ? (bill.paidAmount || 0)
        : (bill.planAmount || 0)
      return sum + amount
    }, 0)
  })

  const hasSelectedBills = computed(() => billIds.value.length > 0)

  // ========== 方法 ==========

  function setSelectedBills(bills) {
    selectedBills.value = bills
    billIds.value = bills.map(b => b.id)
  }

  function removeBill(billId) {
    const index = billIds.value.indexOf(billId)
    if (index > -1) {
      billIds.value.splice(index, 1)
      selectedBills.value = selectedBills.value.filter(b => b.id !== billId)

      // 如果没有选中账单了，清空相关状态
      if (selectedBills.value.length === 0) {
        clearInvoiceInfo()
      }
    }
  }

  function setInvoiceInfo(info) {
    selectedInvoiceInfo.value = info
    if (info) {
      invoiceInfoId.value = info.id
      // 自动填充邮箱
      if (info.email && !buyerEmail.value) {
        buyerEmail.value = info.email
      }
    }
  }

  function setCurrentMerchantId(merchantId) {
    currentMerchantId.value = merchantId
  }

  function clearInvoiceInfo() {
    invoiceInfoId.value = null
    selectedInvoiceInfo.value = null
  }

  function setDeliverType(type) {
    deliverType.value = type
  }

  function setBuyerEmail(email) {
    buyerEmail.value = email
  }

  function setRemark(text) {
    remark.value = text
  }

  function reset() {
    billIds.value = []
    selectedBills.value = []
    invoiceInfoId.value = null
    selectedInvoiceInfo.value = null
    currentMerchantId.value = null
    deliverType.value = '2'  // 固定为邮箱
    buyerEmail.value = ''
    remark.value = ''
  }

  return {
    // 状态
    billIds,
    selectedBills,
    invoiceInfoId,
    selectedInvoiceInfo,
    currentMerchantId,
    deliverType,
    buyerEmail,
    remark,

    // 计算属性
    totalAmount,
    hasSelectedBills,

    // 方法
    setSelectedBills,
    removeBill,
    setInvoiceInfo,
    setCurrentMerchantId,
    clearInvoiceInfo,
    setDeliverType,
    setBuyerEmail,
    setRemark,
    reset
  }
})
