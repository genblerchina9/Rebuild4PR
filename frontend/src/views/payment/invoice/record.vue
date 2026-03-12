<template>
  <div class="invoice-record-page app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.invoice.recordTitle') }}</h3>
    </div>

    <!-- 发票记录列表 -->
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ t('merchant.invoice.recordList') }}</span>
        </div>
      </template>

      <vxe-table
        ref="tableRef"
        :data="recordList"
        border
        stripe
        show-overflow="tooltip"
        :height="500"
        v-loading="loading"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="recordNo" :title="t('merchant.invoice.requestNo')" width="140" align="center" />
        <vxe-column field="invoiceNo" :title="t('merchant.invoice.invoiceNo')" width="150" align="center" />
        <vxe-column field="invoiceType" :title="t('merchant.invoice.invoiceType')" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.invoiceType === '1'" size="small">{{ t('merchant.invoice.invoiceTypeSpecial') }}</el-tag>
            <el-tag v-else size="small" type="info">{{ t('merchant.invoice.invoiceTypeOrdinary') }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="invoiceAmount" :title="t('merchant.invoice.invoiceAmount')" width="120" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.invoiceAmount) }}
          </template>
        </vxe-column>
        <vxe-column field="invoiceDate" :title="t('merchant.invoice.invoiceDate')" width="110" align="center" />
        <vxe-column field="buyerName" :title="t('merchant.invoice.buyerName')" min-width="150" />
        <vxe-column field="status" :title="t('merchant.invoice.status')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="createTime" :title="t('merchant.invoice.requestTime')" width="160" align="center" />
        <vxe-column :title="t('common.operation')" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleViewDetail(row)">
              {{ t('merchant.invoice.viewDetail') }}
            </el-button>
            <el-button
              v-if="row.pdfUrl"
              link
              type="success"
              size="small"
              @click="handleDownloadPdf(row)"
            >
              {{ t('merchant.invoice.downloadPdf') }}
            </el-button>
            <el-button
              v-if="row.status === 'ACTIVE'"
              link
              type="danger"
              size="small"
              @click="handleRedFlush(row)"
            >
              {{ t('merchant.invoice.redFlush') }}
            </el-button>
          </template>
        </vxe-column>
      </vxe-table>

      <!-- 分页 -->
      <vxe-pager
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
        @page-change="loadInvoiceRecords"
      />
    </el-card>

    <!-- 发票详情弹窗 -->
    <RecordDetailDialog
      v-model:visible="showDetailDialog"
      :record-id="currentRecordId"
    />

    <!-- 红冲弹窗 -->
    <el-dialog
      v-model="showRedFlushDialog"
      :title="t('merchant.invoice.redFlush')"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="redFlushForm" :rules="redFlushRules" ref="redFlushFormRef" label-width="100px">
        <el-form-item :label="t('merchant.invoice.invoiceNo')">
          <span>{{ currentRecord?.invoiceNo }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.redFlushReason')" prop="reason" required>
          <el-input
            v-model="redFlushForm.reason"
            type="textarea"
            :rows="3"
            :placeholder="t('merchant.invoice.redFlushReasonPlaceholder')"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showRedFlushDialog = false">{{ t('common.cancel') }}</el-button>
        <el-button type="danger" :loading="redFlushing" @click="handleConfirmRedFlush">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { invoiceApi } from '@/api/invoice'
import RecordDetailDialog from './components/RecordDetailDialog.vue'

const { t } = useI18n()

// 数据
const loading = ref(false)
const recordList = ref([])
const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 详情弹窗
const showDetailDialog = ref(false)
const currentRecordId = ref(null)
const currentRecord = ref(null)

// 红冲弹窗
const showRedFlushDialog = ref(false)
const redFlushing = ref(false)
const redFlushFormRef = ref()

const redFlushForm = reactive({
  reason: ''
})

const redFlushRules = {
  reason: [{ required: true, message: t('common.pleaseInput'), trigger: 'blur' }]
}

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

// 加载发票记录
const loadInvoiceRecords = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size
    }

    const res = await invoiceApi.getInvoiceRecords(params)
    if (res.code === 200) {
      recordList.value = res.data?.records || []
      pagination.total = Number(res.data?.total) || 0
    }
  } catch (error) {
    console.error('Load records failed:', error)
  } finally {
    loading.value = false
  }
}

// 查看详情
const handleViewDetail = (row) => {
  currentRecordId.value = row.id
  showDetailDialog.value = true
}

// 下载PDF
const handleDownloadPdf = (row) => {
  if (row.pdfUrl) {
    window.open(row.pdfUrl, '_blank')
  }
}

// 红冲
const handleRedFlush = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.invoice.redFlushConfirm'),
      t('common.confirm'),
      { type: 'warning' }
    )

    currentRecord.value = row
    redFlushForm.reason = ''
    showRedFlushDialog.value = true
  } catch (error) {
    // 用户取消
  }
}

// 确认红冲
const handleConfirmRedFlush = async () => {
  try {
    await redFlushFormRef.value.validate()

    redFlushing.value = true
    const data = {
      recordId: currentRecord.value.id,
      reason: redFlushForm.reason
    }

    const res = await invoiceApi.redFlushInvoice(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.redFlushSuccess'))
      showRedFlushDialog.value = false
      loadInvoiceRecords()
    } else {
      ElMessage.error(res.message || t('merchant.invoice.redFlushFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Red flush failed:', error)
    }
  } finally {
    redFlushing.value = false
  }
}

// 初始化
loadInvoiceRecords()
</script>

<style lang="scss" scoped>
.invoice-record-page {
  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  .card-header {
    font-weight: 600;
    color: var(--text-primary);
  }
}
</style>
