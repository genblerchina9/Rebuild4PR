/**
 * 开票申请状态管理
 * 用于在路由切换时保持选中账单和表单状态
 */
import { defineStore } from 'pinia'
import { ref, computed, watch } from 'vue'

const STORAGE_KEY = 'invoice-request-state'

// 从 sessionStorage 恢复状态
function loadState() {
  try {
    const saved = sessionStorage.getItem(STORAGE_KEY)
    if (saved) {
      return JSON.parse(saved)
    }
  } catch (e) {
    console.warn('Failed to load invoice request state:', e)
  }
  return null
}

// 保存状态到 sessionStorage
function saveState(state) {
  try {
    const toSave = {
      billIds: state.billIds,
      selectedBills: state.selectedBills,
      invoiceInfoId: state.invoiceInfoId,
      selectedInvoiceInfo: state.selectedInvoiceInfo,
      currentMerchantId: state.currentMerchantId,
      deliverType: state.deliverType,
      buyerEmail: state.buyerEmail,
      remark: state.remark
    }
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(toSave))
  } catch (e) {
    console.warn('Failed to save invoice request state:', e)
  }
}

// 清除 sessionStorage
function clearState() {
  try {
    sessionStorage.removeItem(STORAGE_KEY)
  } catch (e) {
    console.warn('Failed to clear invoice request state:', e)
  }
}

export const useInvoiceRequestStore = defineStore('invoiceRequest', () => {
  // 从 sessionStorage 恢复初始状态
  const savedState = loadState()

  // ========== 状态 ==========
  const billIds = ref(savedState?.billIds || [])
  const selectedBills = ref(savedState?.selectedBills || [])
  const invoiceInfoId = ref(savedState?.invoiceInfoId || null)
  const selectedInvoiceInfo = ref(savedState?.selectedInvoiceInfo || null)
  const currentMerchantId = ref(savedState?.currentMerchantId || null)

  // 表单状态
  const deliverType = ref(savedState?.deliverType || '1')
  const buyerEmail = ref(savedState?.buyerEmail || '')
  const remark = ref(savedState?.remark || '')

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
    deliverType.value = '1'
    buyerEmail.value = ''
    remark.value = ''
    clearState() // 清除持久化存储
  }

  // 监听状态变化，自动保存到 sessionStorage
  watch(
    () => ({
      billIds: billIds.value,
      selectedBills: selectedBills.value,
      invoiceInfoId: invoiceInfoId.value,
      selectedInvoiceInfo: selectedInvoiceInfo.value,
      currentMerchantId: currentMerchantId.value,
      deliverType: deliverType.value,
      buyerEmail: buyerEmail.value,
      remark: remark.value
    }),
    (newState) => {
      saveState(newState)
    },
    { deep: true }
  )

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
