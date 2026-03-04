<template>
  <!-- 第一页：合同主体条款 -->
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 合同标题 -->
    <div class="print-title">招商租赁合同</div>

    <!-- 合同编号 -->
    <div class="print-doc-no">
      合同编号：{{ safeText(contractData.contractNo) }}
    </div>

    <!-- 甲方信息 -->
    <div class="print-section">
      <div class="section-title">甲方信息</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">组织名称</span>
          <span class="info-value">{{ safeText(contractData.orgName) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">部门名称</span>
          <span class="info-value">{{ safeText(contractData.deptName) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">签约代表</span>
          <span class="info-value">{{ safeText(contractData.signPerson) }}</span>
        </div>
      </div>
    </div>

    <!-- 乙方信息 -->
    <div class="print-section">
      <div class="section-title">乙方信息</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">商户名称</span>
          <span class="info-value">{{ safeText(contractData.merchantName) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">品牌名称</span>
          <span class="info-value">{{ safeText(contractData.brandName) }}</span>
        </div>
        <div class="info-item full-width">
          <span class="info-label">签约公司</span>
          <span class="info-value">{{ safeText(contractData.signCompany) }}</span>
        </div>
      </div>
    </div>

    <!-- 一、租赁标的 -->
    <div class="print-section">
      <div class="section-title">一、租赁标的</div>
      <div class="section-content">
        甲方将位于 <b>{{ safeText(contractData.assetName) }}</b> 的商铺出租给乙方使用，
        租赁面积为 <b>{{ safeText(contractData.leaseArea) }}</b> 平方米。
      </div>
    </div>

    <!-- 二、租赁期限 -->
    <div class="print-section">
      <div class="section-title">二、租赁期限</div>
      <div class="print-info-grid">
        <div class="info-item full-width">
          <span class="info-label">合同期限</span>
          <span class="info-value">{{ formatDateRange(contractData.contractStart, contractData.contractEnd) }}</span>
        </div>
        <div class="info-item full-width">
          <span class="info-label">装修期限</span>
          <span class="info-value">{{ formatDateRange(contractData.renovationStart, contractData.renovationEnd) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">开业日期</span>
          <span class="info-value">{{ formatDate(contractData.openingDate, 'YYYY年MM月DD日') }}</span>
        </div>
      </div>
    </div>

    <!-- 三、租金条款 -->
    <div class="print-section">
      <div class="section-title">三、租金条款</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">计租方式</span>
          <span class="info-value">{{ safeText(contractData.rentCalculation) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">标准租金</span>
          <span class="info-value">{{ formatMoney(contractData.standardRent) }} 元</span>
        </div>
        <div class="info-item">
          <span class="info-label">物业管理费</span>
          <span class="info-value">{{ formatMoney(contractData.managementFee) }} 元</span>
        </div>
        <div class="info-item">
          <span class="info-label">推广基金</span>
          <span class="info-value">{{ formatMoney(contractData.promotionFund) }} 元</span>
        </div>
        <div class="info-item">
          <span class="info-label">提成比例</span>
          <span class="info-value">{{ safeText(contractData.commissionRate) }}%</span>
        </div>
        <div class="info-item">
          <span class="info-label">业态类型</span>
          <span class="info-value">{{ safeText(contractData.businessType) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">销售采集方式</span>
          <span class="info-value">{{ safeText(contractData.salesCollectionMethod) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">保底金额</span>
          <span class="info-value">{{ formatMoney(contractData.guaranteedAmount) }} 元</span>
        </div>
      </div>
    </div>

    <!-- 四、免租与递增 -->
    <div class="print-section">
      <div class="section-title">四、免租与递增</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">免租期</span>
          <span class="info-value">{{ safeText(contractData.rentFreePeriod) }} 个月</span>
        </div>
        <div class="info-item">
          <span class="info-label">运营免租期</span>
          <span class="info-value">{{ safeText(contractData.operationFreePeriod) }} 个月</span>
        </div>
        <div class="info-item">
          <span class="info-label">年递增率</span>
          <span class="info-value">{{ safeText(contractData.annualIncreaseRate) }}%</span>
        </div>
        <div class="info-item">
          <span class="info-label">递增周期</span>
          <span class="info-value">{{ safeText(contractData.increaseCycle) }} 年</span>
        </div>
      </div>
    </div>

    <!-- 五、押金与付款 -->
    <div class="print-section">
      <div class="section-title">五、押金与付款</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">押金金额</span>
          <span class="info-value">{{ formatMoney(contractData.depositAmount) }} 元</span>
        </div>
        <div class="info-item">
          <span class="info-label">押金月数</span>
          <span class="info-value">{{ safeText(contractData.depositMonths) }} 个月</span>
        </div>
        <div class="info-item full-width">
          <span class="info-label">大写金额</span>
          <span class="info-value">{{ chineseMoney(contractData.depositAmount) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">付款方式</span>
          <span class="info-value">{{ safeText(contractData.paymentMethod) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">收款方式</span>
          <span class="info-value">{{ safeText(contractData.paymentCollectionType) }}</span>
        </div>
      </div>
    </div>
  </PrintWrapper>

  <!-- 第二页：费用计划与签章 -->
  <PrintWrapper class="page-break">
    <!-- 六、费用计划表 -->
    <div class="print-section">
      <div class="section-title">六、费用计划表</div>
      <table class="print-table">
        <thead>
          <tr>
            <th style="width: 60px;">期数</th>
            <th>费用周期</th>
            <th style="width: 140px;">应付金额（元）</th>
            <th style="width: 120px;">应付日期</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="plan in paymentPlans" :key="plan.periodNum">
            <td>{{ safeText(plan.periodNum) }}</td>
            <td>{{ formatDateRange(plan.periodStart, plan.periodEnd) }}</td>
            <td class="col-amount">{{ formatMoney(plan.planAmount) }}</td>
            <td>{{ formatDate(plan.dueDate, 'YYYY年MM月DD日') }}</td>
          </tr>
          <tr v-if="paymentPlans.length === 0">
            <td colspan="4">暂无费用计划</td>
          </tr>
          <!-- 合计行 -->
          <tr class="row-total">
            <td colspan="2">合计</td>
            <td class="col-amount">{{ formatMoney(totalPlanAmount) }}</td>
            <td></td>
          </tr>
        </tbody>
      </table>

      <!-- 大写金额 -->
      <div class="print-amount-cn">
        <span class="amount-label">大写金额：</span>
        <span class="amount-value">{{ chineseMoney(totalPlanAmount) }}</span>
      </div>
    </div>

    <!-- 七、特殊约定 -->
    <div class="print-section">
      <div class="section-title">七、特殊约定</div>
      <div class="section-content">
        {{ safeText(contractData.specialTerms, '无') }}
      </div>
    </div>

    <!-- 八、签章 -->
    <div class="print-section">
      <div class="section-title">八、签章</div>
      <div class="signature-block">
        <!-- 甲方签章 -->
        <div class="signature-party">
          <div class="party-title">甲方（盖章）</div>
          <div class="signature-line">
            <span class="sig-label">签约代表</span>
            <span class="sig-placeholder"></span>
          </div>
          <div class="signature-line">
            <span class="sig-label">日期</span>
            <span class="sig-placeholder"></span>
          </div>
        </div>
        <!-- 乙方签章 -->
        <div class="signature-party">
          <div class="party-title">乙方（盖章）</div>
          <div class="signature-line">
            <span class="sig-label">签约代表</span>
            <span class="sig-placeholder"></span>
          </div>
          <div class="signature-line">
            <span class="sig-label">日期</span>
            <span class="sig-placeholder"></span>
          </div>
        </div>
      </div>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, formatDateRange, chineseMoney, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  contractData: {
    type: Object,
    required: true
  },
  paymentPlans: {
    type: Array,
    default: () => []
  }
})

/** 费用计划总金额 */
const totalPlanAmount = computed(() => {
  return props.paymentPlans.reduce((sum, plan) => {
    const amount = Number(plan.planAmount)
    return sum + (isNaN(amount) ? 0 : amount)
  }, 0)
})
</script>

<style lang="scss">
@import '../styles/print.scss';
</style>
