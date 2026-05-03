<template>
  <el-dialog
    :model-value="visible"
    :title="t('merchant.invoice.createRequest')"
    width="900px"
    :close-on-click-modal="false"
    class="create-request-dialog"
    @update:model-value="val => !val && handleClose()"
    @close="handleClose"
  >
    <div class="request-form-content">
      <!-- 账单选择区域 -->
      <div class="bill-selection-section">
        <div class="section-label">
          <span class="label-text">{{ t('merchant.invoice.selectBills') }}</span>
          <span class="required-mark">*</span>
        </div>
        <div class="bill-selection-wrapper">
          <!-- 未选择时显示虚线框 -->
          <div
            v-if="selectedBills.length === 0"
            class="bill-selection-empty"
            @click="showBillSelector = true"
          >
            <div class="empty-icon">
              <Icon name="FilePlus" :size="24" />
            </div>
            <div class="empty-text">{{ t('merchant.invoice.selectBillsPlaceholder') || '点击选择需要开票的账单' }}</div>
            <el-button type="primary" size="small">
              <Icon name="Search" :size="14" />
              {{ t('merchant.invoice.selectBills') }}
            </el-button>
          </div>

          <!-- 已选择时显示账单信息 -->
          <div v-else class="bill-selection-filled">
            <div class="selection-header">
              <div class="selection-info">
                <el-tag type="success" size="small">
                  <Icon name="Check" :size="12" />
                  {{ t('merchant.invoice.selected') }}: {{ requestForm.billIds.length }} {{ t('merchant.invoice.billsUnit') || '笔' }}
                </el-tag>
              </div>
              <el-button type="primary" size="small" @click="showBillSelector = true">
                <Icon name="Plus" :size="14" />
                {{ t('merchant.invoice.addMore') || '添加更多' }}
              </el-button>
            </div>

            <!-- 已选账单表格 -->
            <div class="selected-bills-table">
              <vxe-table
                :data="selectedBills"
                border
                stripe
                show-overflow="tooltip"
                max-height="200"
                size="small"
              >
                <vxe-column field="billNo" :title="t('merchant.billing.billNo')" min-width="140" />
                <vxe-column field="contractNo" :title="t('merchant.billing.contractNo')" min-width="120" />
                <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="100">
                  <template #default="{ row }">
                    {{ row.merchantName || '-' }}
                  </template>
                </vxe-column>
                <vxe-column field="periodNum" :title="t('merchant.billing.periodNum')" width="60" align="center" />
                <vxe-column :title="t('merchant.billing.planAmount')" width="100" align="right">
                  <template #default="{ row }">
                    <span class="amount-cell">{{ formatMoney(row.planAmount) }}</span>
                  </template>
                </vxe-column>
                <vxe-column :title="t('common.operation')" width="60" align="center">
                  <template #default="{ row }">
                    <el-button link type="danger" size="small" @click="removeBill(row.id)">
                      <Icon name="X" :size="14" />
                    </el-button>
                  </template>
                </vxe-column>
              </vxe-table>
            </div>

            <!-- 金额汇总 -->
            <div class="total-summary">
              <span class="summary-label">{{ t('merchant.invoice.totalAmount') }}</span>
              <span class="summary-currency">¥</span>
              <span class="summary-amount">{{ formatMoney(totalAmount) }}</span>
            </div>
          </div>
        </div>
      </div>

      <el-divider />

      <!-- 表单区域（两列布局） -->
      <div class="form-section-grid">
        <!-- 左列：开票信息选择 -->
        <div class="form-column">
          <div class="form-label-wrapper">
            <span class="form-label">{{ t('merchant.invoice.selectInvoiceInfo') }}</span>
            <span class="required-mark">*</span>
          </div>
          <el-select
            v-model="requestForm.invoiceInfoId"
            :placeholder="t('merchant.invoice.selectInvoiceInfoPlaceholder')"
            @change="handleInvoiceInfoChange"
            class="form-select-full"
            :disabled="!selectedBills.length"
            :teleported="false"
          >
            <el-option
              v-for="info in invoiceInfoList"
              :key="info.id"
              :value="info.id"
              :label="info.titleName"
            >
              <div class="invoice-option">
                <span class="title-name">{{ info.titleName }}</span>
                <el-tag v-if="info.isDefault === 1" type="success" size="small">
                  {{ t('common.default') }}
                </el-tag>
                <span class="tax-no">{{ info.taxNo }}</span>
              </div>
            </el-option>
          </el-select>
          <el-button
            v-if="selectedBills.length > 0 && currentMerchantId"
            link
            type="primary"
            class="manage-btn"
            @click="handleManageInvoiceInfo"
          >
            {{ t('merchant.invoice.manageInvoiceInfo') }}
          </el-button>
        </div>

        <!-- 右列：收件邮箱 + 发票类型 -->
        <div class="form-column">
          <div class="form-label-wrapper">
            <span class="form-label">{{ t('merchant.invoice.buyerEmail') }}</span>
            <span class="required-mark">*</span>
          </div>
          <el-input
            v-model="requestForm.buyerEmail"
            :placeholder="t('merchant.invoice.buyerEmailPlaceholder')"
            class="form-input-full"
          />
          <div class="form-label-wrapper" style="margin-top: 12px">
            <span class="form-label">发票类型</span>
            <span class="required-mark">*</span>
          </div>
          <el-select
            v-model="requestForm.invoiceType"
            placeholder="请选择发票类型"
            class="form-select-full"
            :teleported="false"
          >
            <el-option label="数电普票" value="1" />
            <el-option label="数电专票" value="2" />
          </el-select>
        </div>
      </div>

      <!-- 开票信息详情卡片 -->
      <div class="invoice-info-card" v-if="selectedInvoiceInfo">
        <div class="info-card-grid">
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.titleType') }}</span>
            <span class="info-value">
              <el-tag :type="selectedInvoiceInfo.titleType === 1 ? 'primary' : 'success'" size="small">
                {{ selectedInvoiceInfo.titleType === 1 ? t('merchant.invoice.titleTypeCompany') : t('merchant.invoice.titleTypePersonal') }}
              </el-tag>
            </span>
          </div>
          <div class="info-card-item">
            <span class="info-label">发票类型</span>
            <span class="info-value">
              <el-tag :type="requestForm.invoiceType === '2' ? 'danger' : 'primary'" size="small">
                {{ requestForm.invoiceType === '2' ? '数电专票' : '数电普票' }}
              </el-tag>
            </span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.titleName') }}</span>
            <span class="info-value">{{ selectedInvoiceInfo.titleName || '-' }}</span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.taxNo') }}</span>
            <span class="info-value font-mono">{{ selectedInvoiceInfo.taxNo || '-' }}</span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.bankName') }}</span>
            <span class="info-value">{{ selectedInvoiceInfo.bankName || '-' }}</span>
          </div>
          <div class="info-card-item">
            <span class="info-label">{{ t('merchant.invoice.bankAccount') }}</span>
            <span class="info-value font-mono">{{ selectedInvoiceInfo.bankAccount || '-' }}</span>
          </div>
          <div class="info-card-item full-width">
            <span class="info-label">{{ t('merchant.invoice.address') }}</span>
            <span class="info-value">{{ selectedInvoiceInfo.address || '-' }}</span>
          </div>
        </div>
      </div>

      <el-divider />

      <!-- 备注 -->
      <div class="remark-section">
        <div class="form-label-wrapper">
          <span class="form-label">{{ t('merchant.invoice.remark') }}</span>
        </div>
        <el-input
          v-model="requestForm.remark"
          type="textarea"
          :rows="2"
          :placeholder="t('merchant.invoice.remarkPlaceholder')"
          class="remark-input"
        />
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        <Icon name="Send" :size="14" />
        {{ t('common.confirm') }}
      </el-button>
    </template>

    <!-- 账单选择弹窗 -->
    <BillSelectorDialog
      v-model:visible="showBillSelector"
      :selected-ids="requestForm.billIds"
      @confirm="handleBillsSelected"
    />

    <!-- 开票信息管理弹窗 -->
    <el-dialog
      v-model="showInvoiceInfoDialog"
      :title="t('merchant.invoice.manageInvoiceInfo')"
      width="700px"
      :close-on-click-modal="false"
      append-to-body
    >
      <el-table :data="invoiceInfoList" border style="width: 100%">
        <el-table-column :label="t('merchant.invoice.titleName')" prop="titleName" min-width="150" />
        <el-table-column :label="t('merchant.invoice.titleType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.titleType === 1 ? 'primary' : 'success'" size="small">
              {{ row.titleType === 1 ? t('merchant.invoice.titleTypeCompany') : t('merchant.invoice.titleTypePersonal') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.invoice.taxNo')" prop="taxNo" min-width="150" />
        <el-table-column :label="t('common.operation')" width="120" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.isDefault !== 1"
              link
              type="primary"
              size="small"
              @click="handleSetDefaultInvoiceInfo(row)"
            >
              {{ t('common.setAsDefault') }}
            </el-button>
            <el-tag v-else type="success" size="small">{{ t('common.default') }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showInvoiceInfoDialog = false">{{ t('common.close') }}</el-button>
        </span>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { invoiceApi } from '@/api/invoice'
import { useInvoiceRequestStore } from '@/stores/invoice-request'
import BillSelectorDialog from './BillSelectorDialog.vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible', 'success'])

const { t } = useI18n()

// 使用 store
const store = useInvoiceRequestStore()

// 表单数据
const requestForm = reactive({
  billIds: [],
  invoiceInfoId: null,
  deliverType: '2',
  buyerEmail: '',
  remark: '',
  invoiceType: '1'
})

// 商户开票信息列表
const invoiceInfoList = ref([])
const loadingBills = ref(false)

// 使用 store 状态
const selectedBills = computed(() => store.selectedBills)
const selectedInvoiceInfo = computed(() => store.selectedInvoiceInfo)
const currentMerchantId = computed(() => store.currentMerchantId)
const totalAmount = computed(() => store.totalAmount)

// 提交状态
const submitting = ref(false)

// 弹窗状态
const showBillSelector = ref(false)
const showInvoiceInfoDialog = ref(false)

// 监听 visible 变化，重置表单
watch(() => props.visible, (newVal) => {
  if (newVal) {
    // 弹窗打开时，从 store 恢复状态
    requestForm.billIds = [...store.billIds]
    requestForm.invoiceInfoId = store.invoiceInfoId
    requestForm.deliverType = store.deliverType || '2'
    requestForm.buyerEmail = store.buyerEmail || ''
    requestForm.remark = store.remark || ''
  }
})

// 监听 requestForm 变化，同步到 store
watch(
  () => ({
    deliverType: requestForm.deliverType,
    buyerEmail: requestForm.buyerEmail,
    remark: requestForm.remark
  }),
  (newVals) => {
    store.setDeliverType(newVals.deliverType)
    store.setBuyerEmail(newVals.buyerEmail)
    store.setRemark(newVals.remark)
  },
  { deep: true }
)

// 监听 store 的 billIds 和 invoiceInfoId 变化
watch(
  () => [store.billIds, store.invoiceInfoId],
  ([newBillIds, newInvoiceInfoId]) => {
    requestForm.billIds = [...newBillIds]
    requestForm.invoiceInfoId = newInvoiceInfoId
  }
)

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 移除账单
const removeBill = (billId) => {
  store.removeBill(billId)
  if (!store.hasSelectedBills) {
    invoiceInfoList.value = []
  }
}

// 账单选择确认
const handleBillsSelected = async (bills) => {
  store.setSelectedBills(bills)
  requestForm.billIds = bills.map(b => b.id)

  if (bills.length > 0) {
    const firstBill = bills[0]
    store.setCurrentMerchantId(firstBill.contractId)
    await loadInvoiceInfoList(firstBill.contractId)
  }
}

// 加载商户开票信息列表
const loadInvoiceInfoList = async (contractId) => {
  if (!contractId) return
  try {
    loadingBills.value = true
    const res = await invoiceApi.getInvoiceInfoListByContract(contractId)
    if (res.code === 200 && res.data) {
      invoiceInfoList.value = res.data
      if (!store.invoiceInfoId) {
        const defaultInfo = res.data.find(info => info.isDefault === 1) || res.data[0]
        if (defaultInfo) {
          store.setInvoiceInfo(defaultInfo)
          requestForm.invoiceInfoId = defaultInfo.id
          if (defaultInfo.email) {
            requestForm.buyerEmail = defaultInfo.email
          }
        }
      }
    } else {
      invoiceInfoList.value = []
    }
  } catch (error) {
    console.error('Load invoice info list failed:', error)
    invoiceInfoList.value = []
  } finally {
    loadingBills.value = false
  }
}

// 开票信息选择变更
const handleInvoiceInfoChange = (infoId) => {
  const info = invoiceInfoList.value.find(i => i.id === infoId)
  store.setInvoiceInfo(info)
  requestForm.invoiceInfoId = infoId
  if (info && info.email) {
    requestForm.buyerEmail = info.email
  }
}

// 管理开票信息对话框
const handleManageInvoiceInfo = () => {
  showInvoiceInfoDialog.value = true
}

// 设置默认开票信息
const handleSetDefaultInvoiceInfo = async (row) => {
  try {
    const res = await invoiceApi.setDefaultInvoiceInfo({
      merchantId: store.currentMerchantId,
      infoId: row.id
    })
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.setDefaultSuccess'))
      await loadInvoiceInfoList(store.currentMerchantId)
      if (store.invoiceInfoId === row.id) {
        store.setInvoiceInfo({ ...row, isDefault: 1 })
      }
    } else {
      ElMessage.error(res.message || t('merchant.invoice.setDefaultFailed'))
    }
  } catch (error) {
    console.error('Set default invoice info failed:', error)
    ElMessage.error(t('merchant.invoice.setDefaultFailed'))
  }
}

// 提交申请
const handleSubmit = async () => {
  // 验证
  if (!store.billIds || store.billIds.length === 0) {
    ElMessage.warning(t('merchant.invoice.selectAtLeastOne'))
    return
  }
  if (!store.invoiceInfoId) {
    ElMessage.warning(t('merchant.invoice.selectInvoiceInfoRequired'))
    return
  }
  if (!requestForm.buyerEmail) {
    ElMessage.warning(t('merchant.invoice.emailRequired'))
    return
  }
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(requestForm.buyerEmail)) {
    ElMessage.warning(t('merchant.invoice.invalidEmail'))
    return
  }

  try {
    submitting.value = true
    const data = {
      billIds: store.billIds,
      invoiceInfoId: store.invoiceInfoId,
      deliverType: store.deliverType,
      remark: store.remark,
      invoiceType: requestForm.invoiceType
    }

    if (store.deliverType === '2') {
      data.buyerEmail = requestForm.buyerEmail
    }

    const res = await invoiceApi.createRequest(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.requestSuccess'))
      handleClose()
      emit('success')
    } else {
      ElMessage.error(res.message || t('merchant.invoice.requestFailed'))
    }
  } catch (error) {
    console.error('Submit request failed:', error)
  } finally {
    submitting.value = false
  }
}

// 关闭弹窗
const handleClose = () => {
  // 重置 store 和表单
  store.reset()
  requestForm.billIds = []
  requestForm.invoiceInfoId = null
  requestForm.deliverType = '2'
  requestForm.buyerEmail = ''
  requestForm.remark = ''
  requestForm.invoiceType = '1'
  invoiceInfoList.value = []
  emit('update:visible', false)
}

// 初始化时清除旧数据
onMounted(() => {
  sessionStorage.removeItem('invoice-request-state')
  store.reset()
})
</script>

<style lang="scss" scoped>
.create-request-dialog {
  :deep(.el-dialog__body) {
    max-height: 60vh;
    overflow-y: auto;
  }
}

.request-form-content {
  // 账单选择区域
  .bill-selection-section {
    margin-bottom: 16px;

    .section-label {
      display: flex;
      align-items: center;
      gap: 4px;
      margin-bottom: 12px;
      font-size: 14px;
      font-weight: 500;
      color: var(--text-primary);

      .required-mark {
        color: var(--danger, #f56c6c);
      }
    }
  }

  .bill-selection-wrapper {
    width: 100%;
  }

  .bill-selection-empty {
    border: 2px dashed var(--border-base);
    border-radius: 8px;
    padding: 32px 24px;
    text-align: center;
    background: var(--bg-page);
    cursor: pointer;
    transition: all 0.2s;

    &:hover {
      border-color: var(--primary);
      background: var(--primary-lightest);

      .empty-icon {
        background: var(--primary-alpha);
        color: var(--primary);
      }
    }

    .empty-icon {
      width: 56px;
      height: 56px;
      background: var(--bg-section);
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      margin: 0 auto 12px;
      color: var(--text-secondary);
      transition: all 0.2s;
    }

    .empty-text {
      font-size: 14px;
      color: var(--text-secondary);
      margin-bottom: 12px;
    }
  }

  .bill-selection-filled {
    border: 1px solid var(--border-base);
    border-radius: 8px;
    overflow: hidden;

    .selection-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 12px 16px;
      background: var(--bg-section);
      border-bottom: 1px solid var(--border-light);
    }
  }

  .selected-bills-table {
    .amount-cell {
      font-family: var(--font-family-number);
      font-weight: 500;
    }
  }

  // 金额汇总
  .total-summary {
    display: flex;
    align-items: baseline;
    justify-content: flex-end;
    gap: 8px;
    padding: 16px;
    background: linear-gradient(135deg, var(--primary-alpha) 0%, var(--accent-alpha, rgba(196, 154, 108, 0.08)) 100%);
    border-top: 1px solid var(--border-light);

    .summary-label {
      font-size: 13px;
      color: var(--text-secondary);
    }

    .summary-currency {
      font-size: 14px;
      font-weight: 500;
      color: var(--primary);
    }

    .summary-amount {
      font-family: var(--font-family-number);
      font-size: 24px;
      font-weight: 700;
      color: var(--primary);
    }
  }

  // 表单区域
  .form-section-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 24px;
    margin-bottom: 16px;
  }

  .form-column {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .form-label-wrapper {
    display: flex;
    align-items: center;
    gap: 4px;
  }

  .form-label {
    font-size: 14px;
    font-weight: 500;
    color: var(--text-primary);
  }

  .form-select-full,
  .form-input-full {
    width: 100%;
  }

  .manage-btn {
    align-self: flex-start;
    margin-top: 4px;
  }

  // 开票信息详情卡片
  .invoice-info-card {
    background: var(--bg-page, #f7f8fa);
    border-radius: 6px;
    padding: 16px;
    margin-top: 16px;

    .info-card-grid {
      display: grid;
      grid-template-columns: repeat(2, 1fr);
      gap: 12px;
    }

    .info-card-item {
      display: flex;
      align-items: baseline;
      gap: 8px;

      &.full-width {
        grid-column: 1 / -1;
      }

      .info-label {
        flex-shrink: 0;
        min-width: 70px;
        font-size: 13px;
        color: var(--text-secondary);
      }

      .info-value {
        font-size: 14px;
        color: var(--text-primary);
        word-break: break-all;

        &.font-mono {
          font-family: var(--font-family-number);
        }
      }
    }
  }

  // 备注区域
  .remark-section {
    margin-bottom: 16px;
  }

  .remark-input {
    width: 100%;
  }

  // 开票信息选择下拉选项
  .invoice-option {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;
    gap: 8px;

    .title-name {
      font-weight: 500;
      color: var(--text-primary);
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .tax-no {
      color: var(--text-secondary);
      font-size: 12px;
      font-family: var(--font-family-number);
    }
  }
}
</style>
