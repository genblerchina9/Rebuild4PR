<template>
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 标题 -->
    <div class="print-title">催缴通知单</div>

    <!-- 致函 -->
    <div class="print-letter-to">
      致：<span class="letter-merchant">{{ merchantName }}</span>
    </div>

    <!-- 基本信息网格 -->
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">商户名称</span>
        <span class="info-value">{{ merchantName }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">收费主体</span>
        <span class="info-value">{{ signCompanyName }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">合同编号</span>
        <span class="info-value">{{ contractNo }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">品牌</span>
        <span class="info-value">{{ brandName }}</span>
      </div>
    </div>

    <!-- 说明段落 -->
    <p class="print-paragraph">
      根据贵司与我方签订的上述租赁合同，截至本通知出具日，贵司尚有以下费用逾期未缴：
    </p>

    <!-- 欠费明细表 -->
    <table v-if="bills && bills.length > 0" class="print-table">
      <thead>
        <tr>
          <th style="width: 50px;">序号</th>
          <th>账单编号</th>
          <th>费用周期</th>
          <th style="width: 110px;">应收金额(元)</th>
          <th style="width: 100px;">应收日期</th>
          <th style="width: 70px;">逾期天数</th>
          <th style="width: 110px;">滞纳金(元)</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(bill, index) in bills" :key="index">
          <td>{{ index + 1 }}</td>
          <td>{{ safeText(bill.billNo) }}</td>
          <td>{{ formatDate(bill.periodStart) }} ~ {{ formatDate(bill.periodEnd) }}</td>
          <td class="col-amount">{{ formatMoney(bill.planAmount) }}</td>
          <td>{{ formatDate(bill.dueDate) }}</td>
          <td>{{ bill.overdueDays || 0 }}天</td>
          <td class="col-amount">{{ formatMoney(bill.lateFeeAmount) }}</td>
        </tr>
        <!-- 合计行 -->
        <tr class="row-total">
          <td colspan="3">合计</td>
          <td class="col-amount">{{ formatMoney(totalAmount) }}</td>
          <td></td>
          <td></td>
          <td class="col-amount">{{ formatMoney(totalLateFee) }}</td>
        </tr>
      </tbody>
    </table>

    <!-- 无欠费记录 -->
    <p v-else class="print-paragraph" style="text-align: center; color: #999;">
      无欠费记录
    </p>

    <!-- 大写金额 -->
    <div class="print-amount-cn">
      <div>
        <span class="amount-label">欠费总额（含滞纳金）：</span>
        <span class="amount-value">{{ formatMoney(totalOwed) }}</span> 元
      </div>
      <div>
        <span class="amount-label">大写金额：</span>
        <span class="amount-value">{{ chineseMoney(totalOwed) }}</span>
      </div>
    </div>

    <!-- 催缴要求 -->
    <p class="print-paragraph">
      请贵司收到本通知后 7 个工作日内，将上述欠款汇至我方指定账户。逾期仍未缴纳的，我方将依据合同约定采取相应措施，由此产生的一切法律后果由贵司承担。
    </p>

    <!-- 异议说明 -->
    <p class="print-paragraph">
      如贵司对上述费用有异议，请在收到本通知后 3 个工作日内与我方财务部门联系核实。
    </p>

    <!-- 签章区 -->
    <div class="signature-single">
      <div class="sig-unit">出具单位：____________商业管理有限公司</div>
      <div class="sig-date">日期：____年____月____日</div>
    </div>

    <!-- 回执 -->
    <div class="receipt-block">
      <div class="receipt-title">回  执</div>
      <div class="receipt-content">
        本单位已于____年____月____日收到贵公司出具的催缴通知单，欠费金额为 {{ formatMoney(totalOwed) }} 元。
      </div>
      <div class="receipt-signature">
        <div class="receipt-line">
          签收人：<span class="sig-placeholder"></span>
        </div>
        <div class="receipt-line">
          签收日期：____年____月____日
        </div>
      </div>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, chineseMoney, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  bills: {
    type: Array,
    required: true
  }
})

/** 商户名称（取第一条账单） */
const merchantName = computed(() => {
  if (!props.bills || props.bills.length === 0) return '-'
  return safeText(props.bills[0].merchantName)
})

/** 合同编号（取第一条账单） */
const contractNo = computed(() => {
  if (!props.bills || props.bills.length === 0) return '-'
  return safeText(props.bills[0].contractNo)
})

/** 收费主体（取第一条账单） */
const signCompanyName = computed(() => {
  if (!props.bills || props.bills.length === 0) return '-'
  return safeText(props.bills[0].signCompanyName)
})

/** 品牌（取第一条账单） */
const brandName = computed(() => {
  if (!props.bills || props.bills.length === 0) return '-'
  return safeText(props.bills[0].brandName)
})

/** 应收金额合计 */
const totalAmount = computed(() => {
  if (!props.bills || props.bills.length === 0) return 0
  return props.bills.reduce((sum, bill) => {
    const amount = Number(bill.planAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)
})

/** 滞纳金合计 */
const totalLateFee = computed(() => {
  if (!props.bills || props.bills.length === 0) return 0
  return props.bills.reduce((sum, bill) => {
    const amount = Number(bill.lateFeeAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)
})

/** 已收金额合计 */
const totalPaid = computed(() => {
  if (!props.bills || props.bills.length === 0) return 0
  return props.bills.reduce((sum, bill) => {
    const amount = Number(bill.paidAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)
})

/** 欠费总额 = 应收金额 + 滞纳金 - 已收金额 */
const totalOwed = computed(() => {
  return totalAmount.value + totalLateFee.value - totalPaid.value
})

/** 最大逾期天数 */
const maxOverdueDays = computed(() => {
  if (!props.bills || props.bills.length === 0) return 0
  return Math.max(...props.bills.map(bill => Number(bill.overdueDays) || 0))
})
</script>

<style lang="scss">
@import '../styles/print.scss';
</style>
