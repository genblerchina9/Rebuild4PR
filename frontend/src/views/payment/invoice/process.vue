<template>
  <div class="invoice-process-page app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.invoice.processTitle') }}</h3>
    </div>

    <!-- 待开票申请列表 -->
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ t('merchant.invoice.pendingRequests') }}</span>
        </div>
      </template>

      <vxe-table
        ref="tableRef"
        :data="requestList"
        border
        stripe
        show-overflow="tooltip"
        :height="500"
        v-loading="loading"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="requestNo" :title="t('merchant.invoice.requestNo')" width="150" align="center" />
        <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="100" />
        <vxe-column field="totalAmount" :title="t('merchant.invoice.totalAmount')" width="120" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.totalAmount) }}
          </template>
        </vxe-column>
        <vxe-column field="titleType" :title="t('merchant.invoice.titleType')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.titleType === 1" size="small">{{ t('merchant.invoice.titleTypePersonal') }}</el-tag>
            <el-tag v-else size="small" type="info">{{ t('merchant.invoice.titleTypeCompany') }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="buyerName" :title="t('merchant.invoice.buyerName')" min-width="150" />
        <vxe-column field="deliverType" :title="t('merchant.invoice.deliverType')" width="90" align="center">
          <template #default="{ row }">
            {{ row.deliverType === '1' ? t('merchant.invoice.deliverTypeWechat') : t('merchant.invoice.deliverTypeEmail') }}
          </template>
        </vxe-column>
        <vxe-column field="status" :title="t('merchant.invoice.status')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="createTime" :title="t('merchant.invoice.requestTime')" width="160" align="center" />
        <vxe-column :title="t('common.operation')" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING'"
              link
              type="primary"
              size="small"
              @click="handleIssue(row)"
            >
              {{ t('merchant.invoice.issueInvoice') }}
            </el-button>
            <el-button
              link
              type="info"
              size="small"
              @click="handleViewDetail(row)"
            >
              {{ t('merchant.invoice.viewDetail') }}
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
        @page-change="loadPendingRequests"
      />
    </el-card>

    <!-- 开票弹窗 -->
    <el-dialog
      v-model="showIssueDialog"
      :title="t('merchant.invoice.issueInvoice')"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="issueForm" :rules="issueRules" ref="issueFormRef" label-width="100px">
        <el-form-item :label="t('merchant.invoice.requestNo')">
          <span>{{ currentRequest?.requestNo }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.totalAmount')">
          <span class="amount">{{ formatMoney(currentRequest?.totalAmount) }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.buyerName')">
          <span>{{ currentRequest?.buyerName }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.buyerTaxNo')" v-if="currentRequest?.buyerTaxNo">
          <span>{{ currentRequest.buyerTaxNo }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.invoiceType')" prop="invoiceType" required>
          <el-radio-group v-model="issueForm.invoiceType">
            <el-radio label="1">{{ t('merchant.invoice.invoiceTypeSpecial') }}</el-radio>
            <el-radio label="2">{{ t('merchant.invoice.invoiceTypeOrdinary') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('merchant.invoice.remark')">
          <el-input
            v-model="issueForm.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('merchant.invoice.remarkPlaceholder')"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showIssueDialog = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="issuing" @click="handleConfirmIssue">
          {{ t('merchant.invoice.confirmIssue') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 申请详情弹窗 -->
    <RequestDetailDialog
      v-model:visible="showDetailDialog"
      :request-id="currentRequestId"
    />
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { invoiceApi } from '@/api/invoice'
import RequestDetailDialog from './components/RequestDetailDialog.vue'

const { t } = useI18n()

// 数据
const loading = ref(false)
const requestList = ref([])
const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 开票弹窗
const showIssueDialog = ref(false)
const showDetailDialog = ref(false)
const currentRequest = ref(null)
const currentRequestId = ref(null)
const issuing = ref(false)
const issueFormRef = ref()

const issueForm = reactive({
  invoiceType: '2',
  remark: ''
})

const issueRules = {
  invoiceType: [{ required: true, message: t('common.pleaseSelect'), trigger: 'change' }]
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

// 加载待开票申请
const loadPendingRequests = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size
    }

    const res = await invoiceApi.getPendingRequests(params)
    if (res.code === 200) {
      requestList.value = res.data?.records || []
      pagination.total = Number(res.data?.total) || 0
    }
  } catch (error) {
    console.error('Load requests failed:', error)
  } finally {
    loading.value = false
  }
}

// 开票
const handleIssue = (row) => {
  currentRequest.value = row
  issueForm.invoiceType = '2'
  issueForm.remark = ''
  showIssueDialog.value = true
}

// 确认开票
const handleConfirmIssue = async () => {
  try {
    await issueFormRef.value.validate()

    await ElMessageBox.confirm(
      t('merchant.invoice.confirmIssueTip'),
      t('common.confirm'),
      { type: 'warning' }
    )

    issuing.value = true
    const data = {
      requestId: currentRequest.value.id,
      invoiceType: issueForm.invoiceType,
      remark: issueForm.remark
    }

    const res = await invoiceApi.issueInvoice(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.issueSuccess'))
      showIssueDialog.value = false
      loadPendingRequests()
    } else {
      ElMessage.error(res.message || t('merchant.invoice.issueFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Issue invoice failed:', error)
    }
  } finally {
    issuing.value = false
  }
}

// 查看详情
const handleViewDetail = (row) => {
  currentRequestId.value = row.id
  showDetailDialog.value = true
}

// 初始化
loadPendingRequests()
</script>

<style lang="scss" scoped>
.invoice-process-page {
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

  .amount {
    font-size: 16px;
    font-weight: 600;
    color: var(--primary);
  }
}
</style>
