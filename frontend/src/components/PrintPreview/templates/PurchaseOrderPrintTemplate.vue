<template>
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 标题 -->
    <div class="print-title">采购订单</div>

    <!-- 单据编号 + 状态 -->
    <div class="print-doc-no">订单编号：{{ safeText(order.orderNo) }}</div>

    <!-- 基本信息网格 -->
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">供应商</span>
        <span class="info-value">{{ safeText(order.supplierName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">合同号</span>
        <span class="info-value">{{ safeText(order.contractNo) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">门店</span>
        <span class="info-value">{{ safeText(order.orgName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">采购部门</span>
        <span class="info-value">{{ safeText(order.deptName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">库位</span>
        <span class="info-value">{{ safeText(order.warehouseName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">订单类型</span>
        <span class="info-value">{{ order.orderType === 'URGENT' ? '紧急订单' : '普通订单' }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">预计到货</span>
        <span class="info-value">{{ formatDate(order.expectedArrivalDate) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">有效期</span>
        <span class="info-value">{{ formatDate(order.orderValidStart) }} ~ {{ formatDate(order.orderValidEnd) }}</span>
      </div>
    </div>

    <!-- 商品明细表 -->
    <table class="print-table">
      <thead>
        <tr>
          <th style="width: 35px;">序号</th>
          <th style="width: 90px;">SKU编码</th>
          <th>商品名称</th>
          <th style="width: 70px;">规格</th>
          <th style="width: 45px;">单位</th>
          <th style="width: 45px;">数量</th>
          <th style="width: 55px;">基本数量</th>
          <th style="width: 35px;">赠品</th>
          <th style="width: 65px;">含税单价</th>
          <th style="width: 45px;">税率</th>
          <th style="width: 75px;">含税金额</th>
          <th style="width: 65px;">税额</th>
          <th style="width: 75px;">金额</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(item, index) in items" :key="index">
          <td>{{ index + 1 }}</td>
          <td>{{ safeText(item.skuCode) }}</td>
          <td class="col-left">{{ safeText(item.skuName) }}</td>
          <td>{{ safeText(item.specValues) }}</td>
          <td>{{ safeText(item.purchaseUom) }}</td>
          <td class="col-amount">{{ item.qty || 0 }}</td>
          <td class="col-amount">{{ item.baseQty || 0 }}</td>
          <td>{{ item.isGift === 1 ? '赠' : '' }}</td>
          <td class="col-amount">{{ formatMoney(item.taxInclusivePrice) }}</td>
          <td>{{ item.taxRate != null ? item.taxRate + '%' : '' }}</td>
          <td class="col-amount">{{ formatMoney(item.grossAmount) }}</td>
          <td class="col-amount">{{ formatMoney(item.taxAmount) }}</td>
          <td class="col-amount">{{ formatMoney(item.netAmount) }}</td>
        </tr>
        <!-- 合计行 -->
        <tr class="row-total">
          <td colspan="5">合计</td>
          <td class="col-amount">{{ totalQty }}</td>
          <td class="col-amount">{{ totalBaseQty }}</td>
          <td></td>
          <td></td>
          <td></td>
          <td class="col-amount">{{ formatMoney(totalGross) }}</td>
          <td class="col-amount">{{ formatMoney(totalTax) }}</td>
          <td class="col-amount">{{ formatMoney(totalNet) }}</td>
        </tr>
      </tbody>
    </table>

    <!-- 大写金额 -->
    <div class="print-amount-cn">
      <div>
        <span class="amount-label">含税金额合计：</span>
        <span class="amount-value">{{ formatMoney(totalGross) }}</span> 元
      </div>
      <div>
        <span class="amount-label">大写金额：</span>
        <span class="amount-value">{{ chineseMoney(totalGross) }}</span>
      </div>
    </div>

    <!-- 备注 -->
    <p v-if="order.remark" class="print-paragraph">备注：{{ safeText(order.remark) }}</p>

    <!-- 签章区 -->
    <div class="signature-block">
      <div class="signature-party">
        <div class="party-title">采购方</div>
        <div class="signature-line">
          <span class="sig-label">经办人</span>
          <span class="sig-placeholder"></span>
        </div>
        <div class="signature-line">
          <span class="sig-label">日期</span>
          <span class="sig-placeholder"></span>
        </div>
      </div>
      <div class="signature-party">
        <div class="party-title">审批</div>
        <div class="signature-line">
          <span class="sig-label">审批人</span>
          <span class="sig-placeholder"></span>
        </div>
        <div class="signature-line">
          <span class="sig-label">日期</span>
          <span class="sig-placeholder"></span>
        </div>
      </div>
    </div>

    <!-- 审计信息 -->
    <div class="print-audit">
      <span>录入人：{{ safeText(order.createBy) }}</span>
      <span>录入时间：{{ safeText(order.createTime) }}</span>
      <span>审核人：{{ safeText(order.approveBy) }}</span>
      <span>审核时间：{{ safeText(order.approveTime) }}</span>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, chineseMoney, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  order: {
    type: Object,
    required: true
  },
  items: {
    type: Array,
    default: function () { return [] }
  }
})

var totalQty = computed(function () {
  return props.items.reduce(function (s, r) { return s + (Number(r.qty) || 0) }, 0)
})

var totalBaseQty = computed(function () {
  return props.items.reduce(function (s, r) { return s + (Number(r.baseQty) || 0) }, 0)
})

var totalGross = computed(function () {
  return props.items.reduce(function (s, r) { return s + (Number(r.grossAmount) || 0) }, 0)
})

var totalTax = computed(function () {
  return props.items.reduce(function (s, r) { return s + (Number(r.taxAmount) || 0) }, 0)
})

var totalNet = computed(function () {
  return props.items.reduce(function (s, r) { return s + (Number(r.netAmount) || 0) }, 0)
})
</script>

<style lang="scss">
@import '../styles/print.scss';

.print-audit {
  margin-top: 24px;
  padding-top: 8px;
  border-top: 1px solid #ccc;
  font-size: 9pt;
  color: #666;
  display: flex;
  gap: 24px;
}
</style>
