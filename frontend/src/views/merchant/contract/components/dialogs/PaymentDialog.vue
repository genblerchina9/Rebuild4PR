<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.paymentPlan.registerPayTitle')"
    width="600px"
    :close-on-click-modal="false"
  >
    <div v-if="plan" class="payment-dialog-content">
      <!-- 账单信息 -->
      <div class="plan-info">
        <div class="info-row">
          <span class="label">{{ t('merchant.billing.billNo') }}:</span>
          <span class="value bill-no">{{ plan.billNo || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="label">{{ t('merchant.paymentPlan.periodNum') }}:</span>
          <span class="value">{{ plan.periodNum }}</span>
        </div>
        <div class="info-row">
          <span class="label">{{ t('merchant.paymentPlan.dueDate') }}:</span>
          <span class="value" :class="{ 'text-danger': isOverdue }">{{ plan.dueDate }}</span>
        </div>
      </div>

      <el-divider />

      <!-- 金额信息 -->
      <div class="amount-info">
        <div class="amount-row">
          <span class="label">{{ t('merchant.paymentPlan.planAmount') }}:</span>
          <span class="value">{{ formatMoney(plan.planAmount) }}</span>
        </div>
        <div class="amount-row">
          <span class="label">{{ t('merchant.paymentPlan.paidAmountLabel') }}:</span>
          <span class="value text-success">{{ formatMoney(plan.paidAmount || 0) }}</span>
        </div>
        <div class="amount-row highlight">
          <span class="label">{{ t('merchant.paymentPlan.unpaidAmount') }}:</span>
          <span class="value text-danger">{{ formatMoney(unpaidAmount) }}</span>
        </div>
        <div class="amount-row" v-if="plan.lateFeeAmount > 0">
          <span class="label">{{ t('merchant.paymentPlan.lateFee') }}:</span>
          <span class="value text-warning">{{ formatMoney(plan.lateFeeAmount) }}</span>
        </div>
      </div>

      <el-divider />

      <!-- 付款凭证区域 -->
      <div v-if="voucherList.length > 0" class="voucher-section">
        <div class="section-title">
          <Icon name="FileImage" :size="16" />
          <span>商户提交的付款凭证</span>
        </div>

        <div class="voucher-list">
          <div
            v-for="voucher in voucherList"
            :key="voucher.id"
            class="voucher-card"
            :class="{ 'voucher-selected': selectedVoucherId === voucher.id, 'voucher-disabled': voucher.status !== 'PENDING' }"
            @click="selectVoucher(voucher)"
          >
            <!-- 凭证缩略图 -->
            <el-image
              :src="resolveImageUrl(voucher.fileUrl)"
              fit="cover"
              class="voucher-thumb"
              :preview-src-list="[resolveImageUrl(voucher.fileUrl)]"
              :preview-teleported="true"
            >
              <template #error>
                <div class="image-error">
                  <Icon name="ImageOff" :size="24" />
                </div>
              </template>
            </el-image>

            <!-- 凭证信息 -->
            <div class="voucher-info">
              <div class="voucher-amount">¥{{ formatMoney(voucher.paidAmount) }}</div>
              <div class="voucher-date">{{ voucher.paidDate }}</div>
              <div class="voucher-method">{{ voucher.paymentMethod }}</div>
              <el-tag
                :type="getVoucherStatusType(voucher.status)"
                size="small"
              >
                {{ getVoucherStatusLabel(voucher.status) }}
              </el-tag>
            </div>

            <!-- 选中标记 -->
            <div v-if="selectedVoucherId === voucher.id" class="voucher-check">
              <Icon name="CheckCircle" :size="20" />
            </div>
          </div>
        </div>

        <!-- 快速填充按钮 -->
        <el-button
          v-if="selectedVoucherId"
          type="primary"
          size="small"
          @click="fillFromVoucher"
          style="margin-top: 12px"
        >
          <Icon name="Download" :size="14" />
          使用此凭证信息
        </el-button>
      </div>

      <el-divider v-if="voucherList.length > 0" />

      <!-- 收款表单 -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        size="default"
      >
        <el-form-item :label="t('merchant.paymentPlan.inputPayAmount')" prop="paidAmount">
          <el-input-number
            v-model="form.paidAmount"
            :min="0"
            :max="maxPayAmount"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
          <div class="form-hint">
            {{ t('merchant.paymentPlan.unpaidAmount') }}: {{ formatMoney(unpaidAmount) }}
          </div>
        </el-form-item>

        <el-form-item :label="t('merchant.paymentPlan.inputLateFee')">
          <el-input-number
            v-model="form.lateFeeAmount"
            :min="0"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
          <div class="form-hint" v-if="plan.lateFeeAmount > 0">
            {{ t('merchant.paymentPlan.lateFee') }}: {{ formatMoney(plan.lateFeeAmount) }}
          </div>
        </el-form-item>

        <el-form-item :label="t('merchant.paymentPlan.payRemark')">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('merchant.paymentPlan.payRemarkPlaceholder')"
          />
        </el-form-item>
      </el-form>

      <!-- 预收提示 -->
      <el-alert
        v-if="isPrepayment"
        :title="t('merchant.paymentPlan.payAmountExceed')"
        type="warning"
        :closable="false"
        show-icon
        style="margin-top: 12px"
      />
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ t('merchant.paymentPlan.payConfirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { getVouchersByPlan } from '@/api/merchant/paymentVoucher'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  plan: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'success'])

// 弹窗控制
const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

// 表单
const formRef = ref()
const form = ref({
  paidAmount: 0,
  lateFeeAmount: 0,
  remark: ''
})

const submitting = ref(false)

// 凭证相关
const voucherList = ref([])
const selectedVoucherId = ref(null)

// 计算属性
const unpaidAmount = computed(() => {
  if (!props.plan) return 0
  return Number(props.plan.planAmount || 0) - Number(props.plan.paidAmount || 0)
})

const maxPayAmount = computed(() => {
  // 允许预收，所以不设上限
  return undefined
})

const isOverdue = computed(() => {
  if (!props.plan) return false
  return props.plan.status === 'OVERDUE' ||
    (props.plan.dueDate && new Date(props.plan.dueDate) < new Date() && props.plan.status !== 'PAID')
})

const isPrepayment = computed(() => {
  return form.value.paidAmount > unpaidAmount.value
})

// 验证规则
const rules = computed(() => ({
  paidAmount: [
    { required: true, message: t('common.inputPlaceholder'), trigger: 'blur' },
    { type: 'number', min: 0.01, message: '金额必须大于0', trigger: 'blur' }
  ]
}))

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 解析图片URL
const resolveImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return '/api' + url  // 走 Vite 代理
}

// 加载凭证列表
const loadVouchers = async (planId) => {
  if (!planId) return
  try {
    const res = await getVouchersByPlan(planId)
    if (res.code === 200) {
      voucherList.value = res.data || []
    }
  } catch (error) {
    console.error('Load vouchers failed:', error)
  }
}

// 选择凭证
const selectVoucher = (voucher) => {
  if (voucher.status === 'PENDING') {
    selectedVoucherId.value = voucher.id
  }
}

// 使用凭证信息填充表单
const fillFromVoucher = () => {
  const voucher = voucherList.value.find(v => v.id === selectedVoucherId.value)
  if (voucher) {
    form.value.paidAmount = Number(voucher.paidAmount)
    form.value.remark = voucher.remark || ''
  }
}

// 获取凭证状态类型
const getVoucherStatusType = (status) => {
  const map = {
    PENDING: 'warning',
    PROCESSED: 'success',
    REJECTED: 'danger'
  }
  return map[status] || 'info'
}

// 获取凭证状态标签
const getVoucherStatusLabel = (status) => {
  const map = {
    PENDING: '待处理',
    PROCESSED: '已处理',
    REJECTED: '已驳回'
  }
  return map[status] || status
}

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    // 构建提交数据
    const submitData = {
      planId: props.plan.id,
      paidAmount: form.value.paidAmount,
      lateFeeAmount: form.value.lateFeeAmount,
      remark: form.value.remark,
      voucherId: selectedVoucherId.value,
      paymentChannel: 'MANUAL',
      processRemark: selectedVoucherId.value ? '基于凭证登记收款' : ''
    }

    const res = await paymentPlanApi.registerPaymentWithDTO(submitData)
    if (res.code === 200) {
      ElMessage.success(t('merchant.paymentPlan.paySuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Register payment failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    submitting.value = false
  }
}

// 关闭
const handleClose = () => {
  formRef.value?.resetFields()
  form.value = {
    paidAmount: 0,
    lateFeeAmount: 0,
    remark: ''
  }
  voucherList.value = []
  selectedVoucherId.value = null
  dialogVisible.value = false
}

// 监听弹窗打开
watch(() => props.visible, async (val) => {
  if (val && props.plan) {
    // 初始化表单
    form.value = {
      paidAmount: unpaidAmount.value,
      lateFeeAmount: props.plan.lateFeeAmount || 0,
      remark: ''
    }
    // 加载凭证列表
    await loadVouchers(props.plan.id)
  }
})
</script>

<style lang="scss" scoped>
.payment-dialog-content {
  .plan-info {
    .info-row {
      display: flex;
      justify-content: space-between;
      padding: 8px 0;
      border-bottom: 1px dashed #e2e8f0;

      &:last-child {
        border-bottom: none;
      }

      .label {
        color: var(--text-secondary);
        font-size: 13px;
      }

      .value {
        font-weight: 500;
        color: #1e293b;

        &.bill-no {
          font-family: monospace;
          font-size: 12px;
        }
      }
    }
  }

  .amount-info {
    .amount-row {
      display: flex;
      justify-content: space-between;
      padding: 10px 0;

      .label {
        color: var(--text-secondary);
        font-size: 14px;
      }

      .value {
        font-size: 16px;
        font-weight: 600;
        color: #1e293b;

        &.text-success {
          color: #16a34a;
        }

        &.text-danger {
          color: #dc2626;
        }

        &.text-warning {
          color: #d97706;
        }
      }

      &.highlight {
        background: var(--bg-danger-light);
        margin: 0 -16px;
        padding: 10px 16px;
        border-radius: 4px;
      }
    }
  }

  .form-hint {
    font-size: 12px;
    color: var(--text-secondary);
    margin-top: 4px;
  }

  .text-danger {
    color: #dc2626;
  }

  // 凭证区域样式
  .voucher-section {
    .section-title {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 12px;
    }

    .voucher-list {
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    .voucher-card {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px;
      background: var(--bg-card);
      border: 2px solid var(--border-light);
      border-radius: 8px;
      cursor: pointer;
      transition: all 0.2s;
      position: relative;

      &:hover:not(.voucher-disabled) {
        border-color: var(--primary);
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
      }

      &.voucher-selected {
        border-color: var(--primary);
        background: var(--bg-primary-light);
      }

      &.voucher-disabled {
        opacity: 0.6;
        cursor: not-allowed;
      }

      .voucher-thumb {
        width: 80px;
        height: 80px;
        border-radius: 4px;
        flex-shrink: 0;
        overflow: hidden;

        .image-error {
          width: 100%;
          height: 100%;
          display: flex;
          align-items: center;
          justify-content: center;
          background: var(--bg-page);
          color: var(--text-muted);
        }
      }

      .voucher-info {
        flex: 1;
        min-width: 0;

        .voucher-amount {
          font-size: 18px;
          font-weight: 600;
          color: var(--text-primary);
          margin-bottom: 4px;
        }

        .voucher-date,
        .voucher-method {
          font-size: 12px;
          color: var(--text-secondary);
          margin-bottom: 2px;
        }
      }

      .voucher-check {
        position: absolute;
        top: 8px;
        right: 8px;
        color: var(--primary);
      }
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
