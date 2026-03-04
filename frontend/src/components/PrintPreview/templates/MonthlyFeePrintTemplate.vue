<template>
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 标题 -->
    <div class="print-title">月度费用明细表</div>

    <!-- 基本信息 -->
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">合同编号</span>
        <span class="info-value">{{ safeText(contractInfo.contractNo) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">商户名称</span>
        <span class="info-value">{{ safeText(contractInfo.merchantName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">品牌名称</span>
        <span class="info-value">{{ safeText(contractInfo.brandName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">租赁资产</span>
        <span class="info-value">{{ safeText(contractInfo.assetName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">租赁面积</span>
        <span class="info-value">{{ contractInfo.leaseArea ? safeText(contractInfo.leaseArea) + ' ㎡' : '-' }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">合同期限</span>
        <span class="info-value">{{ formatDateRange(contractInfo.contractStart, contractInfo.contractEnd) }}</span>
      </div>
    </div>

    <!-- 费用明细表 -->
    <table class="print-table">
      <thead>
        <tr>
          <th style="width: 45px">序号</th>
          <th style="width: 80px">年月</th>
          <th style="width: 50px">期数</th>
          <th>费用项目</th>
          <th style="width: 65px">费用类型</th>
          <th style="width: 55px">来源</th>
          <th style="width: 100px">原金额(元)</th>
          <th style="width: 65px">折扣率</th>
          <th style="width: 100px">实际金额(元)</th>
          <th style="width: 45px">免租</th>
          <th style="width: 45px">递增</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(fee, index) in fees" :key="index">
          <td>{{ index + 1 }}</td>
          <td>{{ safeText(fee.yearMonth) }}</td>
          <td>{{ safeText(fee.periodNum) }}</td>
          <td class="col-left">{{ safeText(fee.feeItemName) }}</td>
          <td>{{ feeTypeMap[fee.feeType] || safeText(fee.feeType) }}</td>
          <td>{{ feeSourceMap[fee.feeSource] || safeText(fee.feeSource) }}</td>
          <td class="col-amount">{{ formatMoney(fee.originalAmount) }}</td>
          <td>{{ formatDiscount(fee.discountRate) }}</td>
          <td class="col-amount">{{ formatMoney(fee.actualAmount) }}</td>
          <td>{{ fee.isFree === 1 ? '是' : '-' }}</td>
          <td>{{ fee.isIncreaseApplied === 1 ? '是' : '-' }}</td>
        </tr>
        <!-- 合计行 -->
        <tr class="row-total">
          <td colspan="6">合计</td>
          <td class="col-amount">{{ formatMoney(totalOriginal) }}</td>
          <td>-</td>
          <td class="col-amount">{{ formatMoney(totalActual) }}</td>
          <td>-</td>
          <td>-</td>
        </tr>
      </tbody>
    </table>

    <!-- 汇总信息 -->
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">原始总额</span>
        <span class="info-value">{{ formatMoney(totalOriginal) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">实际总额</span>
        <span class="info-value">{{ formatMoney(totalActual) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">免租总额</span>
        <span class="info-value">{{ formatMoney(totalFree) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">费用条目数</span>
        <span class="info-value">{{ fees.length }} 条</span>
      </div>
    </div>

    <!-- 签章区 -->
    <div class="signature-single">
      <div class="sig-unit">出具单位：____________商业管理有限公司</div>
      <div class="sig-date">日期：____年____月____日</div>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, formatDateRange, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  contractInfo: {
    type: Object,
    required: true
  },
  fees: {
    type: Array,
    default: function () { return [] }
  }
})

// 费用类型映射
const feeTypeMap = {
  NORMAL: '正常',
  ADJUST: '调整',
  REDUCE: '减免',
  SUPPLEMENT: '补充'
}

// 费用来源映射
const feeSourceMap = {
  CONTRACT: '合同',
  MANUAL: '手工',
  PLAN: '计划'
}

// 折扣率格式化
function formatDiscount(rate) {
  if (rate === null || rate === undefined || rate === '') return '-'
  var num = Number(rate)
  if (isNaN(num)) return '-'
  return (num * 100).toFixed(0) + '%'
}

// 计算合计
var totalOriginal = computed(function () {
  return props.fees.reduce(function (sum, fee) {
    return sum + Number(fee.originalAmount || 0)
  }, 0)
})

var totalActual = computed(function () {
  return props.fees.reduce(function (sum, fee) {
    return sum + Number(fee.actualAmount || 0)
  }, 0)
})

var totalFree = computed(function () {
  return props.fees
    .filter(function (fee) { return fee.isFree === 1 })
    .reduce(function (sum, fee) {
      return sum + Number(fee.actualAmount || 0)
    }, 0)
})
</script>

<style lang="scss">
@import '../styles/print.scss';
</style>
