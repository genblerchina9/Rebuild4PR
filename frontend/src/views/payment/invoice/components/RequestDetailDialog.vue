<template>
  <el-dialog
    :model-value="visible"
    :title="t('merchant.invoice.detailTitle')"
    width="700px"
    @update:model-value="$emit('update:visible', $event)"
  >
    <div v-loading="loading">
      <el-descriptions :column="2" border v-if="requestData">
        <el-descriptions-item :label="t('merchant.invoice.requestNo')" :span="2">
          {{ requestData.requestNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.totalAmount')">
          {{ formatMoney(requestData.totalAmount) }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.status')">
          <el-tag :type="getStatusType(requestData.status)" size="small">
            {{ getStatusLabel(requestData.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.titleType')">
          {{ requestData.titleType === 1 ? t('merchant.invoice.titleTypePersonal') : t('merchant.invoice.titleTypeCompany') }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.deliverType')">
          {{ requestData.deliverType === '1' ? t('merchant.invoice.deliverTypeWechat') : t('merchant.invoice.deliverTypeEmail') }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.buyerName')" :span="2" v-if="requestData.buyerName">
          {{ requestData.buyerName }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.buyerTaxNo')" :span="2" v-if="requestData.buyerTaxNo">
          {{ requestData.buyerTaxNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.remark')" :span="2">
          {{ requestData.remark || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.invoice.requestTime')" :span="2">
          {{ requestData.createTime }}
        </el-descriptions-item>

        <!-- 发票信息（已开票时显示） -->
        <template v-if="requestData.invoiceRecord">
          <el-descriptions-item :label="t('merchant.invoice.invoiceNo')" :span="2">
            {{ requestData.invoiceRecord.invoiceNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.invoice.invoiceDate')" :span="2">
            {{ requestData.invoiceRecord.invoiceDate || '-' }}
          </el-descriptions-item>
        </template>
      </el-descriptions>

      <!-- 关联账单 -->
      <div class="bills-section" v-if="bills.length > 0">
        <h4>{{ t('merchant.invoice.selectBills') }}</h4>
        <el-table :data="bills" border max-height="200">
          <el-table-column prop="billNo" :title="t('merchant.billing.billNo')" width="140" />
          <el-table-column prop="contractNo" :title="t('merchant.billing.contractNo')" width="120" />
          <el-table-column prop="periodNum" :title="t('merchant.billing.periodNum')" width="60" align="center" />
          <el-table-column prop="paidAmount" :title="t('merchant.billing.paidAmount')" width="100" align="right">
            <template #default="{ row }">
              {{ formatMoney(row.paidAmount) }}
            </template>
          </el-table-column>
        </el-table>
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
import { invoiceApi } from '@/api/invoice'

const { t } = useI18n()

const props = defineProps({
  visible: Boolean,
  requestId: [String, Number]
})

const emit = defineEmits(['update:visible'])

const loading = ref(false)
const requestData = ref(null)
const bills = ref([])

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
    PENDING: '',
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
      requestData.value = res.data
      bills.value = res.data.items || []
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
    loadDetail()
  }
})
</script>

<style lang="scss" scoped>
.bills-section {
  margin-top: 20px;

  h4 {
    font-size: 14px;
    margin: 0 0 12px 0;
    color: var(--text-primary);
  }
}
</style>
