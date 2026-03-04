<template>
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 标题 -->
    <div class="print-title">招商意向确认单</div>

    <!-- 单据编号 -->
    <div class="print-doc-no">意向编号：{{ safeText(intentionData.intentionNo) }}</div>

    <!-- 基本信息 -->
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">商户名称</span>
        <span class="info-value">{{ safeText(intentionData.merchantName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">品牌名称</span>
        <span class="info-value">{{ safeText(intentionData.brandName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">签约公司</span>
        <span class="info-value">{{ safeText(intentionData.signCompany) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">联系人</span>
        <span class="info-value">{{ safeText(intentionData.brandContact) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">联系电话</span>
        <span class="info-value">{{ safeText(intentionData.brandPhone) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">意向铺位</span>
        <span class="info-value">{{ safeText(intentionData.assetName) }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">拟租面积</span>
        <span class="info-value">{{ intentionData.proposedArea ? intentionData.proposedArea + ' m²' : '-' }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">意向日期</span>
        <span class="info-value">{{ formatDate(intentionData.intentionDate, 'YYYY年MM月DD日') }}</span>
      </div>
    </div>

    <!-- 租赁条件 -->
    <div class="print-section-title">租赁条件</div>
    <div class="print-info-grid">
      <div class="info-item">
        <span class="info-label">拟定租金</span>
        <span class="info-value">{{ formatMoney(intentionData.proposedRent) }} 元/月</span>
      </div>
      <div class="info-item">
        <span class="info-label">计租方式</span>
        <span class="info-value">{{ rentCalcLabel }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">管理费</span>
        <span class="info-value">{{ formatMoney(intentionData.managementFee) }} 元/月</span>
      </div>
      <div class="info-item">
        <span class="info-label">提成比例</span>
        <span class="info-value">{{ intentionData.commissionRate != null ? intentionData.commissionRate + '%' : '-' }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">拟定起租日</span>
        <span class="info-value">{{ formatDate(intentionData.proposedStartDate, 'YYYY年MM月DD日') }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">拟定终止日</span>
        <span class="info-value">{{ formatDate(intentionData.proposedEndDate, 'YYYY年MM月DD日') }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">免租期</span>
        <span class="info-value">{{ intentionData.rentFreePeriod != null ? intentionData.rentFreePeriod + ' 个月' : '-' }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">年递增率</span>
        <span class="info-value">{{ intentionData.annualIncreaseRate != null ? intentionData.annualIncreaseRate + '%' : '-' }}</span>
      </div>
    </div>

    <!-- 经营方案 -->
    <template v-if="intentionData.businessPlan">
      <div class="print-section-title">经营方案</div>
      <p class="print-paragraph">{{ safeText(intentionData.businessPlan) }}</p>
    </template>

    <!-- 特殊要求 -->
    <template v-if="intentionData.specialRequirements">
      <div class="print-section-title">特殊要求</div>
      <p class="print-paragraph">{{ safeText(intentionData.specialRequirements) }}</p>
    </template>

    <!-- 费用明细 -->
    <div class="print-section-title">意向费用明细</div>
    <table class="print-table" v-if="feeItems.length > 0">
      <thead>
        <tr>
          <th style="width: 50px;">序号</th>
          <th>费用项目</th>
          <th style="width: 120px;">金额(元)</th>
          <th style="width: 80px;">是否可退</th>
          <th>备注</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(fee, index) in feeItems" :key="index">
          <td>{{ index + 1 }}</td>
          <td class="col-left">{{ safeText(fee.feeItemName) }}</td>
          <td class="col-amount">{{ formatMoney(fee.amount) }}</td>
          <td>{{ fee.refundable === 1 || fee.refundable === true ? '是' : '否' }}</td>
          <td class="col-left">{{ safeText(fee.remark) }}</td>
        </tr>
        <tr class="row-total">
          <td colspan="2">合计</td>
          <td class="col-amount">{{ formatMoney(totalFeeAmount) }}</td>
          <td colspan="2"></td>
        </tr>
      </tbody>
    </table>
    <p v-else class="print-paragraph">暂无费用明细</p>

    <!-- 大写金额 -->
    <div v-if="feeItems.length > 0" class="print-amount-cn">
      <span class="amount-label">大写金额：</span>
      <span class="amount-value">{{ chineseMoney(totalFeeAmount) }}</span>
    </div>

    <!-- 备注 -->
    <template v-if="intentionData.remark">
      <div class="print-section-title">备注</div>
      <p class="print-paragraph">{{ safeText(intentionData.remark) }}</p>
    </template>

    <!-- 签章区 -->
    <div class="signature-double">
      <div class="sig-block">
        <div class="sig-party">甲方（出租方）：</div>
        <div class="sig-line">签章：____________________</div>
        <div class="sig-date">日期：____年____月____日</div>
      </div>
      <div class="sig-block">
        <div class="sig-party">乙方（承租方）：</div>
        <div class="sig-line">签章：____________________</div>
        <div class="sig-date">日期：____年____月____日</div>
      </div>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, chineseMoney, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  intentionData: {
    type: Object,
    required: true
  },
  feeItems: {
    type: Array,
    default: () => []
  }
})

/** 计租方式标签 */
const RENT_CALC_MAP = {
  FIXED: '固定租金',
  COMMISSION: '纯提成',
  GUARANTEED: '保底+提成'
}

const rentCalcLabel = computed(() => {
  return RENT_CALC_MAP[props.intentionData.rentCalculation] || safeText(props.intentionData.rentCalculation)
})

/** 费用合计 */
const totalFeeAmount = computed(() => {
  return props.feeItems.reduce(function (sum, fee) {
    var amount = Number(fee.amount || 0)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)
})
</script>

<style lang="scss">
@import '../styles/print.scss';

.print-section-title {
  font-size: 13px;
  font-weight: 600;
  margin: 16px 0 8px;
  padding-bottom: 4px;
  border-bottom: 1px solid #999;
}

.signature-double {
  display: flex;
  justify-content: space-between;
  margin-top: 40px;
  padding: 0 20px;

  .sig-block {
    width: 45%;
  }

  .sig-party {
    font-weight: 600;
    margin-bottom: 24px;
  }

  .sig-line {
    margin-bottom: 16px;
  }

  .sig-date {
    color: #666;
  }
}
</style>
