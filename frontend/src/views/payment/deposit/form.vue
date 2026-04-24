<template>
  <div class="page-container">
    <el-card shadow="never">
      <!-- 头部 -->
      <template #header>
        <div class="card-header">
          <div class="left">
            <el-button link @click="goBack">
              <Icon name="ArrowLeft" :size="16" style="margin-right: 4px" />
              返回
            </el-button>
            <span class="title">{{ pageTitle }}</span>
          </div>
          <div class="right" v-if="!isViewMode">
            <el-button @click="goBack">{{ $t('common.cancel') }}</el-button>
            <el-button type="primary" :loading="submitting" @click="handleSubmit">
              {{ $t('common.save') }}
            </el-button>
          </div>
        </div>
      </template>

      <!-- 基本信息 -->
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" :disabled="isViewMode">
        <el-divider content-position="left">基本信息</el-divider>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="$t('deposit.depositNo')">
              <el-input v-model="form.depositNo" disabled placeholder="自动生成" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('deposit.status')">
              <el-tag :type="getStatusTagType(form.status)">{{ statusList[form.status] || form.status }}</el-tag>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="$t('deposit.merchantName')" prop="merchantId">
              <el-select
                v-model="form.merchantId"
                :placeholder="$t('common.select')"
                filterable
                :disabled="isEditMode || isViewMode"
                style="width: 100%"
                @change="handleMerchantChange"
              >
                <el-option v-for="item in merchantList" :key="item.id" :label="item.merchantName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('deposit.contractNo')">
              <el-input v-model="form.contractNo" disabled />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="$t('deposit.depositType')" prop="depositType">
              <el-select
                v-model="form.feeItemId"
                :placeholder="$t('common.select')"
                :disabled="isEditMode || isViewMode"
                style="width: 100%"
                @change="handleFeeItemChange"
              >
                <el-option
                  v-for="item in feeItemList"
                  :key="item.id"
                  :label="item.itemName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('deposit.sourceType')">
              <el-select v-model="form.sourceType" :placeholder="$t('common.select')" :disabled="isViewMode" style="width: 100%">
                <el-option v-for="(name, key) in sourceTypes" :key="key" :label="name" :value="key" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 金额信息 -->
        <el-divider content-position="left">金额信息</el-divider>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item :label="$t('deposit.totalAmount')" prop="totalAmount">
              <el-input-number
                v-model="form.totalAmount"
                :min="0"
                :precision="2"
                :controls="false"
                :disabled="isViewMode"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="$t('deposit.deductedAmount')">
              <span class="money">¥{{ formatMoney(form.deductedAmount || 0) }}</span>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="$t('deposit.balance')">
              <span class="money highlight">¥{{ formatMoney(form.balance || 0) }}</span>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 收款信息（已收状态显示） -->
        <template v-if="form.status !== 'PENDING'">
          <el-divider content-position="left">收款信息</el-divider>

          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item :label="$t('deposit.receiveDate')">
                <span>{{ form.receiveDate || '-' }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="$t('deposit.receiveMethod')">
                <span>{{ receiveMethods[form.receiveMethod] || form.receiveMethod }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="$t('deposit.receiptNo')">
                <span>{{ form.receiptNo || '-' }}</span>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20" v-if="form.receiveVoucher">
            <el-col :span="24">
              <el-form-item :label="$t('deposit.receiveVoucher')">
                <el-image
                  v-if="isImage(form.receiveVoucher)"
                  :src="resolveImageUrl(form.receiveVoucher)"
                  :preview-src-list="[resolveImageUrl(form.receiveVoucher)]"
                  fit="contain"
                  style="width: 100px; height: 100px"
                />
                <el-link v-else :href="resolveImageUrl(form.receiveVoucher)" target="_blank">
                  <Icon name="File" :size="14" style="margin-right: 4px" />
                  查看凭证
                </el-link>
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 操作按钮区 -->
        <el-divider content-position="left" v-if="showActionButtons">操作</el-divider>

        <div class="action-buttons" v-if="showActionButtons">
          <el-button v-if="form.status === 'PENDING'" type="success" @click="handleReceive">
            <Icon name="Check" :size="14" style="margin-right: 6px" />
            {{ $t('deposit.action.receive') }}
          </el-button>
          <el-button v-if="form.status === 'COLLECTED'" type="warning" @click="handleDeduct">
            <Icon name="Minus" :size="14" style="margin-right: 6px" />
            {{ $t('deposit.action.deduct') }}
          </el-button>
          <el-button v-if="form.status === 'COLLECTED'" type="info" @click="handleRefund">
            <Icon name="ArrowLeft" :size="14" style="margin-right: 6px" />
            {{ $t('deposit.action.refund') }}
          </el-button>
          <el-button v-if="form.isIntention === 1 && form.convertedToContract !== 1" type="primary" @click="handleConvert">
            <Icon name="ArrowRight" :size="14" style="margin-right: 6px" />
            {{ $t('deposit.action.convert') }}
          </el-button>
          <el-button @click="handlePrint">
            <Icon name="Printer" :size="14" style="margin-right: 6px" />
            {{ $t('deposit.action.printReceipt') }}
          </el-button>
        </div>

        <!-- 操作记录时间线 -->
        <template v-if="isEditMode || isViewMode">
          <el-divider content-position="left">{{ $t('deposit.pageTitle.timeline') }}</el-divider>

          <div class="timeline-container" v-loading="timelineLoading">
            <el-timeline v-if="timeline.length > 0">
              <el-timeline-item
                v-for="record in timeline"
                :key="record.id"
                :type="getTimelineType(record.recordType)"
                :timestamp="record.createTime"
                placement="top"
              >
                <el-card shadow="hover" class="timeline-card">
                  <div class="record-header">
                    <el-tag :type="getTimelineType(record.recordType)" size="small">
                      {{ recordTypes[record.recordType] || record.recordType }}
                    </el-tag>
                    <span class="record-amount" :class="getAmountClass(record.recordType)">
                      {{ record.recordType === 'REFUND' ? '-' : '+' }}¥{{ formatMoney(record.amount) }}
                    </span>
                  </div>
                  <div class="record-body">
                    <p v-if="record.reasonType">
                      <span class="label">原因：</span>
                      {{ reasonTypes[record.reasonType] || record.reasonType }}
                    </p>
                    <p v-if="record.reason">
                      <span class="label">说明：</span>{{ record.reason }}
                    </p>
                    <p v-if="record.relatedNo">
                      <span class="label">关联单号：</span>{{ record.relatedNo }}
                    </p>
                    <p v-if="record.approvalStatus">
                      <span class="label">审批状态：</span>
                      <el-tag :type="getApprovalTagType(record.approvalStatus)" size="small">
                        {{ approvalStatusList[record.approvalStatus] || record.approvalStatus }}
                      </el-tag>
                    </p>
                    <p v-if="record.executeStatus">
                      <span class="label">执行状态：</span>
                      <el-tag :type="getExecuteTagType(record.executeStatus)" size="small">
                        {{ executeStatusList[record.executeStatus] || record.executeStatus }}
                      </el-tag>
                    </p>
                    <!-- 凭证 -->
                    <div v-if="record.vouchers && record.vouchers.length > 0" class="voucher-list">
                      <span class="label">凭证：</span>
                      <el-image
                        v-for="voucher in record.vouchers"
                        :key="voucher.id"
                        v-if="isImage(voucher.fileUrl)"
                        :src="resolveImageUrl(voucher.fileUrl)"
                        :preview-src-list="[resolveImageUrl(voucher.fileUrl)]"
                        :initial-index="0"
                        fit="cover"
                        style="width: 60px; height: 60px; margin-right: 8px"
                      />
                    </div>
                  </div>
                  <div class="record-footer">
                    <span>操作人：{{ record.createBy }}</span>
                    <span v-if="record.approveBy">审批人：{{ record.approveBy }}</span>
                    <span v-if="record.executeBy">执行人：{{ record.executeBy }}</span>
                  </div>
                </el-card>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无操作记录" />
          </div>
        </template>

        <!-- 备注 -->
        <el-divider content-position="left" v-if="!isAddMode"></el-divider>

        <el-form-item :label="$t('deposit.remark')">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" show-word-limit :disabled="isViewMode" />
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 弹窗组件 -->
    <ReceiveDialog ref="receiveDialogRef" @success="loadDetail" />
    <DeductDialog ref="deductDialogRef" @success="loadDetail" />
    <RefundDialog ref="refundDialogRef" @success="loadDetail" />
    <ConvertDialog ref="convertDialogRef" @success="loadDetail" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { depositApi } from '@/api/payment/deposit'
import * as merchantApi from '@/api/merchant/info'
import { formatMoney, resolveImageUrl } from '@/utils/format'
import { useSettingsStore } from '@/stores/settings'
import ReceiveDialog from './components/ReceiveDialog.vue'
import DeductDialog from './components/DeductDialog.vue'
import RefundDialog from './components/RefundDialog.vue'
import ConvertDialog from './components/ConvertDialog.vue'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const settingsStore = useSettingsStore()

// 状态
const submitting = ref(false)
const loading = ref(false)
const timelineLoading = ref(false)
const merchantList = ref([])
const feeItemList = ref([])
const timeline = ref([])
const formRef = ref(null)

// 表单
const form = reactive({
  id: null,
  depositNo: '',
  merchantId: null,
  merchantName: '',
  contractId: null,
  contractNo: '',
  depositType: '',
  feeItemId: null,
  sourceType: 'MANUAL',
  totalAmount: null,
  deductedAmount: 0,
  refundedAmount: 0,
  balance: 0,
  status: 'PENDING',
  receiveDate: '',
  receiveMethod: '',
  receiveVoucher: '',
  receiptNo: '',
  isIntention: 0,
  remark: ''
})

// 页面模式 - 根据 URL 参数 mode=detail 区分查看详情和编辑
const isAddMode = computed(() => !form.id)
const isViewMode = computed(() => !!form.id && (route.query.mode === 'detail' || form.status !== 'PENDING'))
const isEditMode = computed(() => !!form.id && !isViewMode.value)
const pageTitle = computed(() => {
  if (isAddMode.value) return t('common.add') + '保证金'
  if (isViewMode.value) return '保证金详情'
  return t('common.edit') + '保证金'
})
const showActionButtons = computed(() => isViewMode.value && ['PENDING', 'COLLECTED'].includes(form.status))

// 下拉选项
const depositTypes = ref({})

const sourceTypes = computed(() => ({
  CONTRACT: t('deposit.source.CONTRACT'),
  RENOVATION: t('deposit.source.RENOVATION'),
  UTILITY: t('deposit.source.UTILITY'),
  INTENTION: t('deposit.source.INTENTION'),
  MANUAL: t('deposit.source.MANUAL')
}))

const statusList = computed(() => ({
  PENDING: t('deposit.statusName.PENDING'),
  COLLECTED: t('deposit.statusName.COLLECTED'),
  DEDUCTING: t('deposit.statusName.DEDUCTING'),
  REFUNDING: t('deposit.statusName.REFUNDING'),
  REFUNDED: t('deposit.statusName.REFUNDED'),
  CLOSED: t('deposit.statusName.CLOSED')
}))

const receiveMethods = computed(() => ({
  BANK_TRANSFER: t('deposit.paymentMethods.BANK_TRANSFER'),
  CASH: t('deposit.paymentMethods.CASH'),
  CHECK: t('deposit.paymentMethods.CHECK'),
  OTHER: t('deposit.paymentMethods.OTHER')
}))

const recordTypes = computed(() => ({
  RECEIVE: t('deposit.recordType.RECEIVE'),
  DEDUCT: t('deposit.recordType.DEDUCT'),
  REFUND: t('deposit.recordType.REFUND'),
  CONVERT: t('deposit.recordType.CONVERT'),
  OFFSET: t('deposit.recordType.OFFSET')
}))

const reasonTypes = computed(() => ({
  ARREARS: t('deposit.reasonType.ARREARS'),
  BREACH: t('deposit.reasonType.BREACH'),
  DAMAGE: t('deposit.reasonType.DAMAGE'),
  NORMAL: t('deposit.reasonType.NORMAL'),
  OTHER: t('deposit.reasonType.OTHER')
}))

const approvalStatusList = computed(() => ({
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已驳回'
}))

const executeStatusList = computed(() => ({
  PENDING: '待执行',
  EXECUTED: '已执行',
  CANCELLED: '已取消'
}))

// 校验规则
const rules = {
  merchantId: [{ required: true, message: t('common.required'), trigger: 'change' }],
  depositType: [{ required: true, message: t('common.required'), trigger: 'change' }],
  totalAmount: [{ required: true, message: t('common.required'), trigger: 'blur' }]
}

// 弹窗引用
const receiveDialogRef = ref(null)
const deductDialogRef = ref(null)
const refundDialogRef = ref(null)
const convertDialogRef = ref(null)

// 加载商户列表
const loadMerchantList = async () => {
  try {
    const res = await merchantApi.getMerchantPage({ pageNum: 1, pageSize: 1000 })
    merchantList.value = res.data?.records || []
  } catch (error) {
    console.error('获取商户列表失败:', error)
  }
}

// 重置表单
const resetForm = () => {
  Object.assign(form, {
    id: null,
    depositNo: '',
    merchantId: null,
    merchantName: '',
    contractId: null,
    contractNo: '',
    depositType: '',
    feeItemId: null,
    sourceType: 'MANUAL',
    totalAmount: null,
    deductedAmount: 0,
    refundedAmount: 0,
    balance: 0,
    status: 'PENDING',
    receiveDate: '',
    receiveMethod: '',
    receiveVoucher: '',
    receiptNo: '',
    isIntention: 0,
    remark: ''
  })
  timeline.value = []
  formRef.value?.resetFields()
}

// 加载费用项目列表（保证金类型）
const loadFeeItems = async () => {
  try {
    const [depRes, intRes] = await Promise.all([
      depositApi.getDepositTypes(),
      depositApi.getIntentionTypes()
    ])
    const allItems = [...(depRes.data || []), ...(intRes.data || [])]
    feeItemList.value = allItems
    const map = {}
    allItems.forEach(item => { map[item.id] = item.itemName })
    depositTypes.value = map
  } catch (error) {
    console.error('获取费用项目列表失败:', error)
  }
}

// 加载详情
const loadDetail = async () => {
  if (!form.id) return
  loading.value = true
  timelineLoading.value = true
  try {
    console.log('[form.vue] loadDetail called, form.id:', form.id, 'type:', typeof form.id)
    const res = await depositApi.getDetail(form.id)
    Object.assign(form, res.data)
    // 如果返回的 depositType 不在当前下拉列表中，也加载费用项目列表
    if (form.feeItemId && !depositTypes.value[form.feeItemId]) {
      await loadFeeItems()
    }
    timeline.value = res.data.records || []
  } catch (error) {
    console.error('获取详情失败:', error)
    ElMessage.error('获取详情失败')
  } finally {
    loading.value = false
    timelineLoading.value = false
  }
}

// 商户选择
const handleMerchantChange = (merchantId) => {
  const merchant = merchantList.value.find(m => m.id === merchantId)
  if (merchant) {
    form.merchantName = merchant.merchantName
  }
}

// 费用项目选择
const handleFeeItemChange = (feeItemId) => {
  const item = feeItemList.value.find(i => i.id === feeItemId)
  if (item) {
    form.depositType = item.itemCode || ''
    form.feeItemId = feeItemId
  }
}

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true
    // 构建提交数据（feeItemId 传给后端）
    const submitData = {
      merchantId: form.merchantId,
      contractId: form.contractId,
      depositType: form.depositType,
      feeItemId: form.feeItemId,
      sourceType: form.sourceType,
      totalAmount: form.totalAmount,
      isIntention: form.isIntention,
      remark: form.remark
    }

    if (form.id) {
      // 编辑模式
      await depositApi.update(form.id, submitData)
    } else {
      // 新增模式
      await depositApi.create(submitData)
    }
    ElMessage.success(t('common.success'))
    goBack(true) // 返回列表并刷新
  } catch (error) {
    console.error('保存失败:', error)
  } finally {
    submitting.value = false
  }
}

// 操作按钮
const handleReceive = () => receiveDialogRef.value?.open(form)
const handleDeduct = () => deductDialogRef.value?.open(form)
const handleRefund = () => refundDialogRef.value?.open(form)
const handleConvert = () => convertDialogRef.value?.open(form)

const handlePrint = () => {
  if (form.receiptNo) {
    ElMessage.info('打印收据功能开发中')
  } else {
    ElMessage.warning('暂无收据可打印')
  }
}

// 返回
const goBack = (needRefresh = false) => {
  // 关闭当前表单标签页
  settingsStore.removeTagView({ path: route.path, name: route.name })
  router.push({ path: '/payment/deposit', query: needRefresh ? { t: Date.now() } : {} })
}

// 工具函数
const getStatusTagType = (status) => {
  const map = { PENDING: 'info', COLLECTED: 'success', DEDUCTING: 'warning', REFUNDING: 'warning', REFUNDED: 'danger', CLOSED: '' }
  return map[status] || ''
}

const getTimelineType = (type) => {
  const map = { RECEIVE: 'success', DEDUCT: 'warning', REFUND: 'danger', CONVERT: 'primary', OFFSET: 'info' }
  return map[type] || ''
}

const getAmountClass = (type) => {
  return type === 'REFUND' ? 'negative' : 'positive'
}

const getApprovalTagType = (status) => {
  const map = { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return map[status] || ''
}

const getExecuteTagType = (status) => {
  const map = { PENDING: 'warning', EXECUTED: 'success', CANCELLED: 'info' }
  return map[status] || ''
}

const isImage = (url) => {
  if (!url) return false
  const ext = url.toLowerCase().split('.').pop()
  return ['jpg', 'jpeg', 'png', 'gif', 'webp'].includes(ext)
}

onMounted(() => {
  loadMerchantList()
  loadFeeItems()
  // 从 URL 获取 ID，保持为字符串避免大数字精度丢失
  const id = route.query.id
  console.log('[form.vue] onMounted, route.query.id:', id, 'type:', typeof id)
  if (id) {
    // 直接使用字符串 ID，不转换为数字
    form.id = String(id)
    console.log('[form.vue] form.id set to:', form.id)
    loadDetail()
  }
})

// 监听路由变化，当 ID 变化时重新加载或重置表单
watch(
  () => route.query.id,
  (newId, oldId) => {
    // 当 ID 变化时（包括从有 ID 变为无 ID，或从无 ID 变为有 ID）
    if (newId !== oldId) {
      resetForm()
      if (newId) {
        form.id = String(newId)
        loadDetail()
      }
    }
  }
)
</script>

<style lang="scss" scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .left {
    display: flex;
    align-items: center;
    gap: 8px;

    .title {
      font-size: 16px;
      font-weight: 500;
      color: var(--el-text-color-primary);
    }
  }
}

.money {
  font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;

  &.highlight {
    font-weight: bold;
    font-size: 18px;
    color: var(--el-color-success);
  }
}

.action-buttons {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  padding: 16px;
  background: var(--el-fill-color-lighter);
  border-radius: 4px;
}

.timeline-container {
  max-height: 500px;
  overflow-y: auto;
  padding-right: 10px;
}

.timeline-card {
  .record-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;

    .record-amount {
      font-weight: bold;
      font-size: 16px;

      &.positive {
        color: var(--el-color-success);
      }

      &.negative {
        color: var(--el-color-danger);
      }
    }
  }

  .record-body {
    font-size: 13px;
    color: var(--el-text-color-regular);

    p {
      margin: 4px 0;
    }

    .label {
      color: var(--el-text-color-secondary);
      margin-right: 8px;
    }

    .voucher-list {
      margin-top: 8px;
      display: flex;
      align-items: center;
      flex-wrap: wrap;
    }
  }

  .record-footer {
    margin-top: 12px;
    padding-top: 8px;
    border-top: 1px solid var(--el-border-color-lighter);
    font-size: 12px;
    color: var(--el-text-color-secondary);
    display: flex;
    gap: 16px;
  }
}
</style>
