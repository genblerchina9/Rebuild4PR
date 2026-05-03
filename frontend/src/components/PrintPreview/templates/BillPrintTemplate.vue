<template>
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 标题 -->
    <div class="print-title">缴费通知单</div>

    <!-- 单据编号 -->
    <div class="print-doc-no">单据编号：{{ safeText(bill.billNo) }}</div>

    <!-- 致函 -->
    <div class="print-letter-to">
      致：<span class="letter-merchant">{{ safeText(bill.merchantName) }}</span>
    </div>

    <!-- 说明段落 -->
    <p class="print-paragraph">
      根据贵司与我方签订的租赁合同（合同编号：{{ safeText(bill.contractNo) }}），现将第
      {{ safeText(bill.periodNum) }} 期费用明细通知如下：
    </p>

    <!-- 基本信息网格 -->
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">商户名称</span>
        <span class="info-value">{{ safeText(bill.merchantName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">品牌</span>
        <span class="info-value">{{ safeText(bill.brandName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">租赁资产</span>
        <span class="info-value">{{ safeText(bill.assetName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">收费主体</span>
        <span class="info-value">{{ safeText(bill.signCompanyName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">计费周期</span>
        <span class="info-value">
          {{ formatDate(bill.periodStart) }} ~ {{ formatDate(bill.periodEnd) }}
        </span>
      </div>
      <div class="info-item">
        <span class="info-label">出单日期</span>
        <span class="info-value">{{ formatDate(bill.billDate) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">缴费期限</span>
        <span class="info-value">{{ formatDate(bill.dueDate) }}</span>
      </div>
    </div>

    <!-- 费用明细表 -->
    <table class="print-table">
      <thead>
        <tr>
          <th style="width: 50px;">序号</th>
          <th style="width: 70px;">编码</th>
          <th>费用项目</th>
          <th>计费周期</th>
          <th style="width: 100px;">计费标准</th>
          <th style="width: 100px;">应收金额(元)</th>
          <th style="width: 100px;">已收金额(元)</th>
          <th style="width: 100px;">未收金额(元)</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(fee, index) in fees" :key="index">
          <td>{{ index + 1 }}</td>
          <td>{{ safeText(fee.feeItemCode) || '-' }}</td>
          <td class="col-left">{{ safeText(fee.feeItemName) }}</td>
          <td>{{ safeText(fee.yearMonth) }}</td>
          <td class="col-left" style="font-size: 9pt;">{{ safeText(fee.calcDesc) || '-' }}</td>
          <td class="col-amount">
            <template v-if="fee.isFree === 1">0.00 (免租)</template>
            <template v-else>{{ formatMoney(fee.actualAmount) }}</template>
          </td>
          <td class="col-amount">{{ formatMoney(fee.paidAmount) }}</td>
          <td class="col-amount">{{ formatMoney((fee.actualAmount || 0) - (fee.paidAmount || 0)) }}</td>
        </tr>
        <!-- 合计行 -->
        <tr class="row-total">
          <td colspan="5">合计</td>
          <td class="col-amount">{{ formatMoney(totalActual) }}</td>
          <td class="col-amount">{{ formatMoney(totalPaid) }}</td>
          <td class="col-amount">{{ formatMoney(totalActual - totalPaid) }}</td>
        </tr>
      </tbody>
    </table>

    <!-- 大写金额 -->
    <div class="print-amount-cn">
      <div>
        <span class="amount-label">应收金额：</span>
        <span class="amount-value">{{ formatMoney(totalActual) }}</span> 元
      </div>
      <div>
        <span class="amount-label">大写金额：</span>
        <span class="amount-value">{{ chineseMoney(totalActual) }}</span>
      </div>
    </div>

    <!-- 缴费提示 -->
    <p class="print-paragraph">
      请贵司于 {{ formatDate(bill.dueDate, 'YYYY年MM月DD日') }}
      前完成缴纳。逾期未缴将按合同约定收取滞纳金。
    </p>

    <!-- 签章区 -->
    <div class="signature-single">
      <div class="sig-unit">出具单位：____________商业管理有限公司</div>
      <div class="sig-date">日期：____年____月____日</div>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, chineseMoney, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  bill: {
    type: Object,
    required: true
  },
  fees: {
    type: Array,
    default: () => []
  }
})

/** 费用类型标签映射 */
const FEE_TYPE_MAP = {
  NORMAL: '正常',
  ADJUST: '调整',
  REDUCE: '减免',
  SUPPLEMENT: '补充'
}

function feeTypeLabel(type) {
  return FEE_TYPE_MAP[type] || safeText(type)
}

/** 原金额合计 */
const totalOriginal = computed(() => {
  return props.fees.reduce((sum, fee) => sum + Number(fee.originalAmount || 0), 0)
})

/** 实际金额合计 */
const totalActual = computed(() => {
  return props.fees.reduce((sum, fee) => {
    if (fee.isFree === 1) return sum
    return sum + Number(fee.actualAmount || 0)
  }, 0)
})

/** 已收金额合计 */
const totalPaid = computed(() => {
  return props.fees.reduce((sum, fee) => {
    return sum + Number(fee.paidAmount || 0)
  }, 0)
})
</script>

<style lang="scss">
@import '../styles/print.scss';
</style>
