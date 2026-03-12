<template>
  <el-dialog
    :model-value="visible"
    :title="t('merchant.invoice.detailTitle')"
    width="800px"
    @update:model-value="$emit('update:visible', $event)"
  >
    <div v-loading="loading">
      <el-descriptions :column="2" border v-if="recordData">
        <el-descriptions-item :label="t('merchant.invoice.recordNo')" :span="2">
          {{ recordData.recordNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.invoiceNo')" :span="2">
          {{ recordData.invoiceNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.platform')">
          {{ recordData.platform }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.platformBillNo')">
          {{ recordData.platformBillNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.invoiceType')">
          {{ recordData.invoiceType === '1' ? t('merchant.invoice.invoiceTypeSpecial') : t('merchant.invoice.invoiceTypeOrdinary') }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.invoiceAmount')">
          {{ formatMoney(recordData.invoiceAmount) }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.invoiceDate')" :span="2">
          {{ recordData.invoiceDate || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.status')" :span="2">
          <el-tag :type="getStatusType(recordData.status)" size="small">
            {{ getStatusLabel(recordData.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.buyerName')" :span="2">
          {{ recordData.buyerName }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.buyerTaxNo')" :span="2" v-if="recordData.buyerTaxNo">
          {{ recordData.buyerTaxNo }}
        </el-descriptions-item>

        <!-- 红冲信息 -->
        <template v-if="recordData.status === 'RED_FLUSHED'">
          <el-descriptions-item :label="t('merchant.invoice.redFlushReason')" :span="2">
            {{ recordData.redFlushReason }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.operation')" :span="2">
            {{ recordData.redFlushTime }}
          </el-descriptions-item>
        </template>
      </el-descriptions>

      <!-- 发票二维码 -->
      <div class="qr-code-section" v-if="recordData && recordData.qrCode">
        <h4>{{ t('merchant.invoice.qrCode') }}</h4>
        <el-image :src="recordData.qrCode" style="width: 150px; height: 150px" />
      </div>

      <!-- PDF下载 -->
      <div class="pdf-section" v-if="recordData && recordData.pdfUrl">
        <el-button type="success" @click="handleDownloadPdf">
          <Icon name="Download" :size="14" />
          {{ t('merchant.invoice.downloadPdf') }}
        </el-button>
      </div>
    </div>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">{{ t('common.close') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { invoiceApi } from '@/api/invoice'

const { t } = useI18n()

const props = defineProps({
  visible: Boolean,
  recordId: [String, Number]
})

const emit = defineEmits(['update:visible'])

const loading = ref(false)
const recordData = ref(null)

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
    ACTIVE: 'success',
    RED_FLUSHED: 'danger',
    CANCELLED: 'info'
  }
  return types[status] ?? 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const keyMap = {
    ACTIVE: 'common.active',
    RED_FLUSHED: 'merchant.invoice.redFlush',
    CANCELLED: 'common.cancelled'
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// 下载PDF
const handleDownloadPdf = () => {
  if (recordData.value?.pdfUrl) {
    window.open(recordData.value.pdfUrl, '_blank')
  }
}

// 加载详情
const loadDetail = async () => {
  if (!props.recordId) return

  loading.value = true
  try {
    // 这里应该调用获取发票记录详情的接口
    // 暂时使用查询状态接口
    const res = await invoiceApi.queryInvoiceStatus(props.recordId)
    if (res.code === 200 && res.data) {
      recordData.value = res.data
    }
  } catch (error) {
    console.error('Load detail failed:', error)
  } finally {
    loading.value = false
  }
}

// 监听弹窗打开
watch(() => props.visible, (val) => {
  if (val && props.recordId) {
    loadDetail()
  }
})
</script>

<style lang="scss" scoped>
.qr-code-section,
.pdf-section {
  margin-top: 20px;

  h4 {
    font-size: 14px;
    margin: 0 0 12px 0;
    color: var(--text-primary);
  }
}
</style>
