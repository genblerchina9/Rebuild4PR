<template>
  <el-dialog
    :model-value="visible"
    :title="t('merchant.invoice.detailTitle')"
    width="800px"
    append-to-body
    destroy-on-close
    @update:model-value="$emit('update:visible', $event)"
    class="invoice-request-detail-dialog"
  >
    <div v-loading="loading">
      <!-- 申请基本信息 -->
      <el-descriptions :column="2" border v-if="requestData">
        <el-descriptions-item :label="t('merchant.invoice.requestNo')" :span="2">
          <span class="mono">{{ requestData.requestNo }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.totalAmount')">
          <span class="amount">{{ formatMoney(requestData.totalAmount) }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.status')">
          <el-tag :type="getStatusType(requestData.status)" size="small">
            {{ getStatusLabel(requestData.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.billing.merchantName')">
          {{ requestData.merchantName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="发票类型">
          <el-tag :type="requestData.invoiceType === '2' ? 'danger' : 'primary'" size="small">
            {{ requestData.invoiceType === '2' ? '数电专票' : '数电普票' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.buyerEmail')">
          {{ requestData.buyerEmail || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.requestTime')">
          {{ requestData.createTime || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.remark')" :span="2" v-if="requestData.remark">
          {{ requestData.remark }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 商户开票信息 -->
      <div class="section" v-if="invoiceInfo">
        <div class="section-title">{{ t('merchant.invoice.merchantInvoiceInfo') }}</div>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.invoice.titleType')">
            <el-tag :type="invoiceInfo.titleType === 1 ? 'primary' : 'success'" size="small">
              {{ invoiceInfo.titleType === 1 ? t('merchant.invoice.titleTypeCompany') : t('merchant.invoice.titleTypePersonal') }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.isDefault')">
            <el-tag type="success" size="small" v-if="invoiceInfo.isDefault === 1">{{ t('common.yes') }}</el-tag>
            <el-tag type="info" size="small" v-else>{{ t('common.no') }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.titleName')" :span="2">
            {{ invoiceInfo.titleName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.taxNo')" :span="2">
            {{ invoiceInfo.taxNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.phone')">
            {{ invoiceInfo.phone || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.bankName')">
            {{ invoiceInfo.bankName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.bankAccount')" :span="2">
            {{ invoiceInfo.bankAccount || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.address')" :span="2">
            {{ invoiceInfo.address || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 关联账单明细 -->
      <div class="section" v-if="items.length > 0">
        <div class="section-title">{{ t('merchant.invoice.selectBills') }}</div>
        <el-table :data="items" border size="small" max-height="180">
          <el-table-column prop="billNo" :label="t('merchant.billing.billNo')" min-width="140" />
          <el-table-column prop="amount" :label="t('merchant.invoice.totalAmount')" width="120" align="right">
            <template #default="{ row }">
              {{ formatMoney(row.amount) }}
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 发票信息（已开票时显示） -->
      <div class="section invoice-section" v-if="requestData && requestData.invoiceRecord">
        <div class="section-title">{{ t('merchant.invoice.invoiceInfo') }}</div>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('merchant.invoice.invoiceNo')" :span="2">
            <span class="mono">{{ requestData.invoiceRecord.invoiceNo || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceType')">
            <el-tag size="small" v-if="requestData.invoiceRecord.invoiceType === '1'">
              {{ t('merchant.invoice.invoiceTypeSpecial') }}
            </el-tag>
            <el-tag size="small" type="info" v-else-if="requestData.invoiceRecord.invoiceType === '2'">
              {{ t('merchant.invoice.invoiceTypeOrdinary') }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceDate')">
            {{ requestData.invoiceRecord.invoiceDate || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceAmount')">
            <span class="amount">{{ formatMoney(requestData.invoiceRecord.invoiceAmount) }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.platform')">
            {{ requestData.invoiceRecord.platform || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.pdfUrl')" :span="2" v-if="requestData.invoiceRecord.pdfUrl">
            <el-link type="primary" :href="requestData.invoiceRecord.pdfUrl" target="_blank">
              {{ t('merchant.invoice.viewPdf') }}
            </el-link>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </div>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">{{ t('common.close') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { invoiceApi } from '@/api/invoice'

const { t } = useI18n()

const props = defineProps({
  visible: Boolean,
  requestId: [String, Number]
})

const emit = defineEmits(['update:visible'])

const loading = ref(false)
const requestData = ref(null)
const invoiceInfo = ref(null)

const items = computed(() => requestData.value?.items || [])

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
    PENDING: undefined,
    PROCESSING: 'warning',
    DONE: 'success',
    FAILED: 'danger'
  }
  return types[status] ?? 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const keyMap = {
    PENDING: 'merchant.invoice.statusPending',
    PROCESSING: 'merchant.invoice.statusProcessing',
    DONE: 'merchant.invoice.statusDone',
    FAILED: 'merchant.invoice.statusFailed'
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// 加载详情
const loadDetail = async () => {
  if (!props.requestId) return

  loading.value = true
  try {
    const res = await invoiceApi.getRequestDetail(props.requestId)
    if (res.code === 200 && res.data) {
      // 新接口返回格式：{ request, invoiceInfo }
      requestData.value = res.data.request
      invoiceInfo.value = res.data.invoiceInfo
    }
  } catch (error) {
    console.error('Load detail failed:', error)
  } finally {
    loading.value = false
  }
}

// 监听弹窗打开
watch(() => props.visible, (val) => {
  if (val && props.requestId) {
    requestData.value = null
    invoiceInfo.value = null
    loadDetail()
  }
})
</script>

<style lang="scss" scoped>
.section {
  margin-top: 16px;

  .section-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 10px;
    padding-left: 8px;
    border-left: 3px solid var(--primary);
  }
}

.invoice-section {
  .el-descriptions {
    background: var(--bg-info-light, #f0f7ff);
  }
}

.amount {
  font-weight: 600;
  color: var(--primary);
}

.mono {
  font-family: monospace;
  font-size: 13px;
}
</style>

<!-- 全局样式：append-to-body 后 scoped 样式失效，需要用全局样式 -->
<style lang="scss">
.invoice-request-detail-dialog {
  .el-dialog {
    max-height: 80vh !important;
    margin-top: 10vh !important;
    display: flex;
    flex-direction: column;
  }
  .el-dialog__body {
    padding: 12px 20px !important;
    max-height: calc(80vh - 120px) !important;
    overflow-y: auto !important;
    flex: 1;
  }
}
</style>
