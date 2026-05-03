<template>
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 标题 -->
    <div class="print-title">联营结算单</div>

    <!-- 单据编号 -->
    <div class="print-doc-no">单据编号：{{ safeText(detail.settlementNo) }}</div>

    <!-- 基本信息网格 -->
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">结算月份</span>
        <span class="info-value">{{ safeText(detail.settlementMonth) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">合同编号</span>
        <span class="info-value">{{ safeText(detail.contractNo) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">商户名称</span>
        <span class="info-value">{{ safeText(detail.merchantName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">铺位</span>
        <span class="info-value">{{ safeText(detail.shopNames) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">结算周期</span>
        <span class="info-value">{{ formatDate(detail.settlementStartDate) }} ~ {{ formatDate(detail.settlementEndDate) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">创建时间</span>
        <span class="info-value">{{ formatDateTime(detail.createTime) }}</span>
      </div>
    </div>

    <!-- 商品销售明细表 -->
    <div class="section-title">商品销售明细</div>
    <table v-if="items.length > 0" class="print-table">
      <thead>
        <tr>
          <th style="width: 40px;">序号</th>
          <th style="width: 80px;">商品编码</th>
          <th>商品名称</th>
          <th style="width: 60px;">数量</th>
          <th style="width: 90px;">销售额</th>
          <th style="width: 60px;">扣率</th>
          <th style="width: 90px;">含税结算</th>
          <th style="width: 50px;">税率</th>
          <th style="width: 70px;">税金</th>
          <th style="width: 90px;">去税结算</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(item, index) in items" :key="index">
          <td>{{ index + 1 }}</td>
          <td>{{ safeText(item.productCode) }}</td>
          <td class="col-left">{{ safeText(item.productName) }}</td>
          <td>{{ item.salesQuantity || 0 }}</td>
          <td class="col-amount">{{ formatMoney(item.salesAmount) }}</td>
          <td>{{ item.commissionRate != null ? item.commissionRate + '%' : '-' }}</td>
          <td class="col-amount">{{ formatMoney(item.taxedSettlement) }}</td>
          <td>{{ item.taxRate != null ? item.taxRate + '%' : '-' }}</td>
          <td class="col-amount">{{ formatMoney(item.taxAmount) }}</td>
          <td class="col-amount">{{ formatMoney(item.untaxedSettlement) }}</td>
        </tr>
        <tr class="row-total">
          <td colspan="4">合计</td>
          <td class="col-amount">{{ formatMoney(totalSalesAmount) }}</td>
          <td></td>
          <td class="col-amount">{{ formatMoney(totalTaxedSettlement) }}</td>
          <td></td>
          <td class="col-amount">{{ formatMoney(totalTaxAmount) }}</td>
          <td class="col-amount">{{ formatMoney(totalUntaxedSettlement) }}</td>
        </tr>
      </tbody>
    </table>
    <p v-else class="print-paragraph" style="text-align:center;color:#999;">无商品明细</p>

    <!-- 费用明细表 -->
    <div class="section-title">费用明细</div>
    <table v-if="fees.length > 0" class="print-table">
      <thead>
        <tr>
          <th style="width: 40px;">序号</th>
          <th>费用名称</th>
          <th style="width: 70px;">属性</th>
          <th style="width: 70px;">收款方式</th>
          <th style="width: 90px;">费用金额</th>
          <th style="width: 60px;">影响应付</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(fee, index) in fees" :key="index">
          <td>{{ index + 1 }}</td>
          <td class="col-left">{{ safeText(fee.feeItemName) }}</td>
          <td>{{ fee.feeAttribute === 'COST' ? '记成本' : '记费用' }}</td>
          <td>{{ fee.collectionMethod === 'CASH' ? '现金' : '账扣' }}</td>
          <td class="col-amount">{{ formatMoney(fee.amount) }}</td>
          <td>{{ fee.affectsPayable ? '是' : '否' }}</td>
        </tr>
        <tr class="row-total">
          <td colspan="4">合计</td>
          <td class="col-amount">{{ formatMoney(totalFeeAmount) }}</td>
          <td></td>
        </tr>
      </tbody>
    </table>
    <p v-else class="print-paragraph" style="text-align:center;color:#999;">无费用明细</p>

    <!-- 金额汇总 -->
    <div class="section-title">金额汇总</div>
    <table class="print-table">
      <tbody>
        <tr>
          <td style="width: 150px;">总销售额</td>
          <td class="col-amount">{{ formatMoney(detail.totalSales) }}</td>
          <td style="width: 150px;">保底金额</td>
          <td class="col-amount">{{ formatMoney(detail.guaranteeAmount) }}</td>
        </tr>
        <tr>
          <td>总分成额</td>
          <td class="col-amount">{{ formatMoney(detail.totalCommission) }}</td>
          <td>总费用额</td>
          <td class="col-amount">{{ formatMoney(totalFeeAmount) }}</td>
        </tr>
        <tr class="row-total">
          <td colspan="2" style="font-weight: 600;">应付金额</td>
          <td class="col-amount" colspan="2" style="font-size: 14pt; font-weight: 700;">{{ formatMoney(detail.payableAmount) }}</td>
        </tr>
      </tbody>
    </table>

    <!-- 开票信息 -->
    <div v-if="invoice" class="section-title" style="margin-top: 12px;">开票信息</div>
    <table v-if="invoice" class="print-table">
      <tbody>
        <tr>
          <td style="width: 200px;">商户应开票金额</td>
          <td class="col-amount">{{ formatMoney(invoice.merchantInvoiceAmount) }}</td>
        </tr>
        <tr>
          <td>商场应开票金额</td>
          <td class="col-amount">{{ formatMoney(invoice.mallInvoiceAmount) }}</td>
        </tr>
        <tr>
          <td>现金缴纳合计</td>
          <td class="col-amount">{{ formatMoney(invoice.cashPaymentTotal) }}</td>
        </tr>
      </tbody>
    </table>

    <!-- 签章区 -->
    <div class="signature-area">
      <div class="sig-col">
        <div class="sig-unit">商场财务：____________商业管理有限公司</div>
        <div class="sig-date">日期：____年____月____日</div>
      </div>
      <div class="sig-col">
        <div class="sig-unit">商户确认：</div>
        <div class="sig-date">日期：____年____月____日</div>
      </div>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  detail: { type: Object, required: true },
  items: { type: Array, default: () => [] },
  fees: { type: Array, default: () => [] },
  invoice: { type: Object, default: null }
})

const totalSalesAmount = computed(() =>
  props.items.reduce((s, i) => s + (Number(i.salesAmount) || 0), 0))
const totalTaxedSettlement = computed(() =>
  props.items.reduce((s, i) => s + (Number(i.taxedSettlement) || 0), 0))
const totalTaxAmount = computed(() =>
  props.items.reduce((s, i) => s + (Number(i.taxAmount) || 0), 0))
const totalUntaxedSettlement = computed(() =>
  props.items.reduce((s, i) => s + (Number(i.untaxedSettlement) || 0), 0))
const totalFeeAmount = computed(() =>
  props.fees.reduce((s, f) => s + (Number(f.amount) || 0), 0))

function formatDateTime(val) {
  if (!val) return '-'
  const s = String(val)
  return s.substring(0, 19).replace('T', ' ')
}
</script>

<style lang="scss">
@import '../styles/print.scss';
</style>
