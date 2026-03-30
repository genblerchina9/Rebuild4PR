<template>
  <el-dialog
    :model-value="visible"
    :title="t('merchant.invoice.detailTitle')"
    width="750px"
    append-to-body
    destroy-on-close
    @update:model-value="$emit('update:visible', $event)"
    :close-on-click-modal="false"
    class="invoice-detail-dialog"
  >
    <div v-loading="loading">
      <!-- 发票基本信息 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('merchant.invoice.invoiceInfo') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.invoice.requestNo')">
            {{ requestData?.requestNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceNo')">
            {{ recordData?.invoiceNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceType')">
            <el-tag v-if="recordData?.invoiceType === '2'" type="danger" size="small">
              {{ t('merchant.invoice.invoiceTypeSpecial') }}
            </el-tag>
            <el-tag v-else-if="recordData?.invoiceType === '1'" type="info" size="small">
              {{ t('merchant.invoice.invoiceTypeOrdinary') }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceAmount')">
            <span class="amount">{{ formatMoney(recordData?.invoiceAmount || requestData?.totalAmount) }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceDate')">
            {{ recordData?.invoiceDate || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.status')">
            <el-tag :type="getStatusType(recordData?.status)" size="small">
              {{ getStatusLabel(recordData?.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.exTaxAmount')" v-if="recordData?.exTaxAmount">
            {{ formatMoney(recordData.exTaxAmount) }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.taxAmount')" v-if="recordData?.taxAmount">
            {{ formatMoney(recordData.taxAmount) }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 购方信息 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('merchant.invoice.buyerInfo') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.invoice.buyerName')">
            {{ recordData?.buyerName || invoiceInfo?.titleName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.taxNo')">
            {{ invoiceInfo?.taxNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.phone')">
            {{ invoiceInfo?.phone || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.email')">
            {{ invoiceInfo?.email || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.bankName')">
            {{ invoiceInfo?.bankName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.bankAccount')">
            {{ invoiceInfo?.bankAccount || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.address')" :span="2">
            {{ invoiceInfo?.address || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 关联账单 -->
      <div class="detail-section" v-if="billList && billList.length > 0">
        <h4 class="detail-section__title">{{ t('merchant.invoice.relatedBills') }}</h4>
        <el-table :data="billList" border size="small" max-height="180">
          <el-table-column prop="billNo" :label="t('merchant.invoice.billNo')" min-width="140" />
          <el-table-column prop="amount" :label="t('merchant.invoice.amount')" width="120" align="right">
            <template #default="{ row }">
              {{ formatMoney(row.amount) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('common.operation')" width="80" align="center">
            <template #default="{ row }">
              <el-button type="primary" link size="small" @click="handleViewBill(row)">
                {{ t('common.view') }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 红冲信息 -->
      <div class="detail-section" v-if="recordData?.status === 'RED_FLUSHED'">
        <h4 class="detail-section__title">{{ t('merchant.invoice.redFlushInfo') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.invoice.redFlushReason')" :span="2">
            <span class="red-text">{{ recordData.redFlushReason }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.redFlushTime')">
            {{ recordData.redFlushTime || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.redFlushBy')">
            {{ recordData.redFlushBy || '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <!-- 红字发票信息 -->
        <div v-if="detailData?.redInvoice" style="margin-top: 16px;">
          <h4 class="detail-section__title">{{ t('merchant.invoice.redInvoice') }}</h4>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.invoice.invoiceNo')">
              <span class="red-text">{{ detailData.redInvoice.invoiceNo || '-' }}</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.elecInvoiceNumber')">
              <span class="red-text">{{ detailData.redInvoice.elecInvoiceNumber || '-' }}</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.invoiceAmount')">
              <span class="red-text">{{ detailData.redInvoice.invoiceAmount || '-' }}</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.invoice.invoiceDate')">
              {{ detailData.redInvoice.invoiceDate || '-' }}
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </div>

      <!-- 红字发票显示原蓝票信息 -->
      <div class="detail-section" v-if="recordData?.status === 'RED_INVOICE' && detailData?.originalInvoice">
        <h4 class="detail-section__title">原蓝票信息</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.invoice.invoiceNo')">
            {{ detailData.originalInvoice.invoiceNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.elecInvoiceNumber')">
            {{ detailData.originalInvoice.elecInvoiceNumber || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceAmount')">
            {{ detailData.originalInvoice.invoiceAmount || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceDate')">
            {{ detailData.originalInvoice.invoiceDate || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 发票二维码 -->
      <div class="detail-section" v-if="recordData?.qrCode">
        <h4 class="detail-section__title">{{ t('merchant.invoice.qrCode') }}</h4>
        <div class="qr-code-wrap">
          <el-image
            :src="`https://api.qrserver.com/v1/create-qr-code/?size=120x120&data=${encodeURIComponent(recordData.qrCode)}`"
            style="width: 120px; height: 120px"
            fit="contain"
          />
        </div>
      </div>
    </div>

    <!-- 账单详情弹窗 -->
    <BillDetailDialog
      v-model:visible="billDetailVisible"
      :bill="currentBill"
    />

    <template #footer>
      <div class="dialog-footer">
        <el-button
          v-if="recordData && recordData.pdfUrl"
          type="primary"
          plain
          @click="handleViewPdf"
        >
          <Icon name="FileText" :size="14" style="margin-right:4px;" />
          PDF
        </el-button>
        <el-button
          v-if="recordData && recordData.ofdUrl"
          type="success"
          plain
          @click="handleViewOfd"
        >
          <Icon name="FileText" :size="14" style="margin-right:4px;" />
          OFD
        </el-button>
        <el-button
          v-if="recordData && recordData.xmlUrl"
          type="warning"
          plain
          @click="handleViewXml"
        >
          <Icon name="FileCode" :size="14" style="margin-right:4px;" />
          XML
        </el-button>
        <el-button @click="$emit('update:visible', false)">{{ t('common.close') }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { invoiceApi } from '@/api/invoice'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import BillDetailDialog from '@/views/merchant/billing/components/BillDetailDialog.vue'

const { t } = useI18n()

const props = defineProps({
  visible: Boolean,
  recordId: [String, Number],
  requestId: [String, Number]
})

const emit = defineEmits(['update:visible'])

const loading = ref(false)
const recordData = ref(null)
const invoiceInfo = ref(null)
const requestData = ref(null)
const detailData = ref(null) // 存储完整响应数据，包含 redInvoice/originalInvoice

// 账单列表 - 兼容两种数据格式
// getRecordDetail 返回 billItems 数组
// getRequestDetail 返回 items 数组（BillInvoiceRequestItem 对象）
const billList = computed(() => {
  if (requestData.value?.billItems) {
    return requestData.value.billItems
  }
  if (requestData.value?.items) {
    // items 是 BillInvoiceRequestItem 对象，需要提取 billId, billNo, amount
    return requestData.value.items.map(item => ({
      billId: item.billId,
      billNo: item.billNo,
      amount: item.amount
    }))
  }
  return []
})

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 获取状态标签类型
const getStatusType = (status) => {
  const types = {
    PENDING: 'warning',
    PROCESSING: 'info',
    DONE: 'success',
    ISSUED: 'success',
    ACTIVE: 'success',
    RED_FLUSHED: 'danger',
    CANCELLED: 'info',
    // 兼容平台原始状态码
    '01': 'success',  // 百望青云：开票完成
    '02': 'danger',   // 百望青云：已红冲
    '03': 'info',     // 百望青云：已作废
    '0': 'info',      // 诺诺：开票中
    '1': 'success',   // 诺诺：开票完成
    '2': 'danger'     // 诺诺：已红冲
  }
  return types[status] ?? 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const keyMap = {
    PENDING: 'merchant.invoice.statusPending',
    PROCESSING: 'merchant.invoice.statusProcessing',
    DONE: 'merchant.invoice.statusDone',
    ISSUED: 'merchant.invoice.statusDone',
    ACTIVE: 'merchant.invoice.statusDone',
    RED_FLUSHED: 'merchant.invoice.redFlush',
    CANCELLED: 'common.cancelled',
    // 兼容平台原始状态码
    '01': 'merchant.invoice.statusDone',   // 百望青云：开票完成
    '02': 'merchant.invoice.redFlush',     // 百望青云：已红冲
    '03': 'common.cancelled',              // 百望青云：已作废
    '0': 'merchant.invoice.statusProcessing', // 诺诺：开票中
    '1': 'merchant.invoice.statusDone',       // 诺诺：开票完成
    '2': 'merchant.invoice.redFlush'          // 诺诺：已红冲
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// 查看 PDF
const handleViewPdf = () => {
  if (recordData.value?.pdfUrl) {
    window.open(recordData.value.pdfUrl, '_blank')
  }
}

// 查看 OFD
const handleViewOfd = () => {
  if (recordData.value?.ofdUrl) {
    window.open(recordData.value.ofdUrl, '_blank')
  }
}

// 查看 XML
const handleViewXml = () => {
  if (recordData.value?.xmlUrl) {
    window.open(recordData.value.xmlUrl, '_blank')
  }
}

// 账单详情弹窗
const billDetailVisible = ref(false)
const currentBill = ref(null)

// 查看账单详情
const handleViewBill = async (bill) => {
  try {
    const res = await paymentPlanApi.getById(bill.billId)
    if (res.code === 200 && res.data) {
      currentBill.value = res.data
      billDetailVisible.value = true
    }
  } catch (e) {
    console.error('Load bill detail failed:', e)
  }
}

// 加载详情
const loadDetail = async () => {
  if (!props.recordId && !props.requestId) return

  loading.value = true
  try {
    // 优先通过 recordId 查询
    if (props.recordId) {
      const res = await invoiceApi.getRecordDetail(props.recordId)
      if (res.code === 200 && res.data) {
        console.log('Record detail data:', res.data)
        detailData.value = res.data // 存储完整响应
        recordData.value = res.data.record
        invoiceInfo.value = res.data.invoiceInfo
        requestData.value = res.data.request

        // 如果状态是 PROCESSING，主动刷新一次
        if (recordData.value?.status === 'PROCESSING') {
          const refreshRes = await invoiceApi.refreshInvoiceStatus(props.recordId)
          if (refreshRes.code === 200 && refreshRes.data) {
            detailData.value = refreshRes.data
            recordData.value = refreshRes.data.record
            invoiceInfo.value = refreshRes.data.invoiceInfo
            requestData.value = refreshRes.data.request
          }
        }
      }
    } else if (props.requestId) {
      // 通过 requestId 查询申请详情
      const res = await invoiceApi.getRequestDetail(props.requestId)
      if (res.code === 200 && res.data) {
        console.log('Request detail data:', res.data)
        recordData.value = res.data.request
        invoiceInfo.value = res.data.invoiceInfo
        requestData.value = res.data.request
      }
    }
  } catch (error) {
    console.error('Load detail failed:', error)
  } finally {
    loading.value = false
  }
}

// 监听弹窗打开
watch(() => props.visible, (val) => {
  if (val && (props.recordId || props.requestId)) {
    recordData.value = null
    invoiceInfo.value = null
    requestData.value = null
    loadDetail()
  }
})
</script>

<style lang="scss" scoped>
.detail-section {
  margin-bottom: 16px;

  &:last-child {
    margin-bottom: 0;
  }

  .detail-section__title {
    font-size: 14px;
    font-weight: 600;
    color: var(--el-text-color-primary);
    margin: 0 0 10px 0;
    padding-left: 10px;
    border-left: 3px solid var(--el-color-primary);
  }
}

.qr-code-wrap {
  display: flex;
  justify-content: flex-start;
  padding: 8px;
  background: #f5f7fa;
  border-radius: 4px;
  width: fit-content;
}

.amount {
  font-weight: 600;
  color: #f56c6c;
}

.red-text {
  color: #f56c6c;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>

<!-- 全局样式：append-to-body 后 scoped 样式失效，需要用全局样式 -->
<style lang="scss">
.invoice-detail-dialog {
  .el-dialog {
    max-height: 80vh !important;
    margin-top: 10vh !important;
    display: flex;
    flex-direction: column;
  }
  .el-dialog__body {
    padding: 12px 16px !important;
    max-height: calc(80vh - 120px) !important;
    overflow-y: auto !important;
    flex: 1;
  }
}
</style>
