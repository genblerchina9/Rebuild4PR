<template>
  <div class="invoice-request-page app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.invoice.requestTitle') }}</h3>
    </div>

    <!-- 创建开票申请区域 -->
    <el-card class="request-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ t('merchant.invoice.createRequest') }}</span>
        </div>
      </template>

      <el-form :model="requestForm" :rules="requestRules" ref="requestFormRef" label-width="100px">
        <!-- 账单选择 -->
        <el-form-item :label="t('merchant.invoice.selectBills')" prop="billIds" required>
          <div class="bill-selection-area">
            <el-button @click="showBillSelector = true" :disabled="loadingBills">
              <Icon name="Search" :size="14" />
              {{ t('merchant.invoice.selectBills') }}
            </el-button>
            <span class="selected-count" v-if="requestForm.billIds.length > 0">
              {{ t('merchant.invoice.selected') }}: {{ requestForm.billIds.length }}
            </span>
          </div>
        </el-form-item>

        <!-- 已选账单列表 -->
        <el-table v-if="selectedBills.length > 0" :data="selectedBills" border max-height="200">
          <el-table-column prop="billNo" :title="t('merchant.billing.billNo')" width="150" />
          <el-table-column prop="contractNo" :title="t('merchant.billing.contractNo')" width="120" />
          <el-table-column prop="periodNum" :title="t('merchant.billing.periodNum')" width="60" align="center" />
          <el-table-column prop="paidAmount" :title="t('merchant.billing.paidAmount')" width="100" align="right">
            <template #default="{ row }">
              {{ formatMoney(row.paidAmount) }}
            </template>
          </el-table-column>
          <el-table-column :title="t('common.operation')" width="60" align="center">
            <template #default="{ row }">
              <el-button link type="danger" size="small" @click="removeBill(row.id)">
                <Icon name="X" :size="14" />
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 开票金额汇总 -->
        <div class="total-summary" v-if="requestForm.billIds.length > 0">
          <span>{{ t('merchant.invoice.totalAmount') }}:</span>
          <span class="total-amount">{{ formatMoney(totalAmount) }}</span>
        </div>

        <!-- 发票抬头信息（只读，从商户信息获取） -->
        <el-divider />

        <el-form-item :label="t('merchant.invoice.titleType')">
          <el-tag>{{ merchantInfo.titleType === 1 ? t('merchant.invoice.titleTypePersonal') : t('merchant.invoice.titleTypeCompany') }}</el-tag>
        </el-form-item>

        <el-form-item :label="t('merchant.invoice.buyerName')" v-if="merchantInfo.buyerName">
          <span>{{ merchantInfo.buyerName }}</span>
        </el-form-item>

        <el-form-item :label="t('merchant.invoice.buyerTaxNo')" v-if="merchantInfo.buyerTaxNo">
          <span>{{ merchantInfo.buyerTaxNo }}</span>
        </el-form-item>

        <!-- 交付方式 -->
        <el-form-item :label="t('merchant.invoice.deliverType')" prop="deliverType" required>
          <el-radio-group v-model="requestForm.deliverType">
            <el-radio label="1">{{ t('merchant.invoice.deliverTypeWechat') }}</el-radio>
            <el-radio label="2">{{ t('merchant.invoice.deliverTypeEmail') }}</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 邮箱（选择邮箱交付时显示） -->
        <el-form-item
          v-if="requestForm.deliverType === '2'"
          :label="t('merchant.invoice.buyerEmail')"
          prop="buyerEmail"
          required
        >
          <el-input
            v-model="requestForm.buyerEmail"
            :placeholder="t('merchant.invoice.buyerEmailPlaceholder')"
            style="width: 300px"
          />
        </el-form-item>

        <!-- 备注 -->
        <el-form-item :label="t('merchant.invoice.remark')">
          <el-input
            v-model="requestForm.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('merchant.invoice.remarkPlaceholder')"
            style="width: 400px"
          />
        </el-form-item>

        <!-- 提交按钮 -->
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            <Icon name="Send" :size="14" />
            {{ t('common.confirm') }}
          </el-button>
          <el-button @click="handleReset">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 我的申请列表 -->
    <el-card class="my-requests-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ t('merchant.invoice.myRequests') }}</span>
        </div>
      </template>

      <!-- 状态筛选 -->
      <div class="filter-bar">
        <el-radio-group v-model="statusFilter" @change="loadMyRequests">
          <el-radio-button label="ALL">{{ t('common.all') }}</el-radio-button>
          <el-radio-button label="PENDING">{{ t('merchant.invoice.statusPending') }}</el-radio-button>
          <el-radio-button label="PROCESSING">{{ t('merchant.invoice.statusProcessing') }}</el-radio-button>
          <el-radio-button label="DONE">{{ t('merchant.invoice.statusDone') }}</el-radio-button>
        </el-radio-group>
      </div>

      <!-- 申请列表表格 -->
      <vxe-table
        ref="tableRef"
        :data="requestList"
        border
        stripe
        show-overflow="tooltip"
        :height="400"
        v-loading="loading"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="requestNo" :title="t('merchant.invoice.requestNo')" width="150" align="center" />
        <vxe-column field="totalAmount" :title="t('merchant.invoice.totalAmount')" width="120" align="right">
          <template #default="{ row }">
            {{ formatMoney(row.totalAmount) }}
          </template>
        </vxe-column>
        <vxe-column field="invoiceType" :title="t('merchant.invoice.invoiceType')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.invoiceType === '1'" size="small">{{ t('merchant.invoice.invoiceTypeSpecial') }}</el-tag>
            <el-tag v-else-if="row.invoiceType === '2'" size="small" type="info">{{ t('merchant.invoice.invoiceTypeOrdinary') }}</el-tag>
            <span v-else>-</span>
          </template>
        </vxe-column>
        <vxe-column field="status" :title="t('merchant.invoice.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="createTime" :title="t('merchant.invoice.requestTime')" width="160" align="center" />
        <vxe-column :title="t('common.operation')" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleViewDetail(row)">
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
        @page-change="loadMyRequests"
      />
    </el-card>

    <!-- 账单选择弹窗 -->
    <BillSelectorDialog
      v-model:visible="showBillSelector"
      :selected-ids="requestForm.billIds"
      @confirm="handleBillsSelected"
    />

    <!-- 申请详情弹窗 -->
    <RequestDetailDialog
      v-model:visible="showDetailDialog"
      :request-id="currentRequestId"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { invoiceApi } from '@/api/invoice'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import BillSelectorDialog from './components/BillSelectorDialog.vue'
import RequestDetailDialog from './components/RequestDetailDialog.vue'

const { t } = useI18n()

// 表单数据
const requestFormRef = ref()
const requestForm = reactive({
  billIds: [],
  deliverType: '1',
  buyerEmail: '',
  remark: ''
})

const requestRules = {
  billIds: [{ required: true, message: t('merchant.invoice.selectAtLeastOne'), trigger: 'change' }],
  deliverType: [{ required: true, message: t('common.pleaseSelect'), trigger: 'change' }],
  buyerEmail: [
    { required: true, message: t('merchant.invoice.emailRequired'), trigger: 'blur' },
    { type: 'email', message: t('merchant.invoice.invalidEmail'), trigger: 'blur' }
  ]
}

// 商户发票信息
const merchantInfo = reactive({
  titleType: 1,
  buyerName: '',
  buyerTaxNo: '',
  buyerPhone: ''
})

// 已选账单
const selectedBills = ref([])
const loadingBills = ref(false)

// 计算总金额
const totalAmount = computed(() => {
  return selectedBills.value.reduce((sum, bill) => sum + (bill.paidAmount || 0), 0)
})

// 状态筛选
const statusFilter = ref('ALL')

// 申请列表
const loading = ref(false)
const requestList = ref([])
const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

// 提交状态
const submitting = ref(false)

// 弹窗状态
const showBillSelector = ref(false)
const showDetailDialog = ref(false)
const currentRequestId = ref(null)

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

// 移除账单
const removeBill = (billId) => {
  const index = requestForm.billIds.indexOf(billId)
  if (index > -1) {
    requestForm.billIds.splice(index, 1)
    selectedBills.value = selectedBills.value.filter(b => b.id !== billId)
  }
}

// 账单选择确认
const handleBillsSelected = async (bills) => {
  requestForm.billIds = bills.map(b => b.id)
  selectedBills.value = bills

  // 如果是第一次选择，填充商户发票信息
  if (bills.length > 0 && !merchantInfo.buyerName) {
    await loadMerchantInfo(bills[0].contractId)
  }
}

// 加载商户发票信息
const loadMerchantInfo = async (contractId) => {
  try {
    // 这里应该调用获取商户发票信息的接口
    // 暂时使用模拟数据
    const res = await paymentPlanApi.getByContractId(contractId)
    if (res.code === 200 && res.data?.length > 0) {
      const plan = res.data[0]
      // TODO: 从商户信息接口获取实际发票信息
      merchantInfo.titleType = 1
      merchantInfo.buyerName = plan.merchantName || ''
      merchantInfo.buyerTaxNo = ''
      merchantInfo.buyerPhone = ''
    }
  } catch (error) {
    console.error('Load merchant info failed:', error)
  }
}

// 提交申请
const handleSubmit = async () => {
  try {
    await requestFormRef.value.validate()

    submitting.value = true
    const data = {
      billIds: requestForm.billIds,
      deliverType: requestForm.deliverType,
      remark: requestForm.remark
    }

    // 如果选择邮箱交付，添加邮箱
    if (requestForm.deliverType === '2') {
      data.buyerEmail = requestForm.buyerEmail
    }

    const res = await invoiceApi.createRequest(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.invoice.requestSuccess'))
      handleReset()
      loadMyRequests()
    } else {
      ElMessage.error(res.message || t('merchant.invoice.requestFailed'))
    }
  } catch (error) {
    console.error('Submit request failed:', error)
  } finally {
    submitting.value = false
  }
}

// 重置表单
const handleReset = () => {
  requestFormRef.value?.resetFields()
  requestForm.billIds = []
  requestForm.deliverType = '1'
  requestForm.buyerEmail = ''
  requestForm.remark = ''
  selectedBills.value = []
}

// 加载我的申请列表
const loadMyRequests = async () => {
  loading.value = true
  try {
    const params = {
      status: statusFilter.value,
      page: pagination.page,
      size: pagination.size
    }

    const res = await invoiceApi.getMyRequests(params)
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

// 查看详情
const handleViewDetail = (row) => {
  currentRequestId.value = row.id
  showDetailDialog.value = true
}

onMounted(() => {
  loadMyRequests()
})
</script>

<style lang="scss" scoped>
.invoice-request-page {
  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  .request-card,
  .my-requests-card {
    margin-bottom: 16px;

    .card-header {
      font-weight: 600;
      color: var(--text-primary);
    }
  }

  .bill-selection-area {
    display: flex;
    align-items: center;
    gap: 12px;

    .selected-count {
      font-size: 12px;
      color: var(--text-secondary);
    }
  }

  .total-summary {
    margin-top: 16px;
    padding: 12px 16px;
    background: var(--bg-info-light);
    border-radius: 4px;
    text-align: right;

    .total-amount {
      font-size: 18px;
      font-weight: 600;
      color: var(--primary);
      margin-left: 8px;
    }
  }

  .filter-bar {
    margin-bottom: 16px;
  }
}
</style>
