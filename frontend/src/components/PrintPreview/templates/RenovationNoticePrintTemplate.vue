<template>
  <PrintWrapper>
    <!-- 公司抬头 -->
    <div class="print-header">
      <div class="company-name">____________商业管理有限公司</div>
    </div>

    <!-- 标题 -->
    <div class="print-title">装修进场通知单</div>

    <!-- 致函 -->
    <div class="print-letter-to">
      致：<span class="letter-merchant">{{ safeText(renovation.merchantName) }}</span>
    </div>

    <!-- 说明段落 -->
    <p class="print-paragraph">
      根据贵司与我方签订的租赁合同（合同编号：{{ safeText(renovation.contractNo) }}），经审批同意，现通知贵司按以下要求进场装修：
    </p>

    <!-- 一、装修信息 -->
    <div class="print-section">
      <div class="section-title">一、装修信息</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">品牌名称</span>
          <span class="info-value">{{ safeText(renovation.brandName) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">商铺位置</span>
          <span class="info-value">{{ safeText(renovation.shopName) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">装修类型</span>
          <span class="info-value">{{ renovationTypeLabel }}</span>
        </div>
        <div class="info-item full-width">
          <span class="info-label">装修方案</span>
          <span class="info-value">{{ safeText(renovation.renovationDescription) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">装修预算</span>
          <span class="info-value">{{ formatMoney(renovation.renovationBudget) }} 元</span>
        </div>
        <div class="info-item">
          <span class="info-label">施工单位</span>
          <span class="info-value">{{ safeText(renovation.renovationCompany) }}</span>
        </div>
        <div class="info-item full-width">
          <span class="info-label">施工许可证</span>
          <span class="info-value">{{ safeText(renovation.constructionPermit) }}</span>
        </div>
      </div>
    </div>

    <!-- 二、时间安排 -->
    <div class="print-section">
      <div class="section-title">二、时间安排</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">计划开始</span>
          <span class="info-value">{{ formatDate(renovation.plannedStartDate, 'YYYY年MM月DD日') }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">计划结束</span>
          <span class="info-value">{{ formatDate(renovation.plannedEndDate, 'YYYY年MM月DD日') }}</span>
        </div>
        <div class="info-item full-width">
          <span class="info-label">装修周期</span>
          <span class="info-value">{{ formatDateRange(renovation.plannedStartDate, renovation.plannedEndDate) }}</span>
        </div>
      </div>
    </div>

    <!-- 三、联系方式 -->
    <div class="print-section">
      <div class="section-title">三、联系方式</div>
      <div class="print-info-grid">
        <div class="info-item">
          <span class="info-label">商户联系人</span>
          <span class="info-value">{{ safeText(renovation.merchantContact) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">联系电话</span>
          <span class="info-value">{{ safeText(renovation.merchantContactPhone) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">装修负责人</span>
          <span class="info-value">{{ safeText(renovation.renovationManager) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">负责人电话</span>
          <span class="info-value">{{ safeText(renovation.renovationManagerPhone) }}</span>
        </div>
      </div>
    </div>

    <!-- 四、装修须知 -->
    <div class="print-section">
      <div class="section-title">四、装修须知</div>
      <ol class="print-terms">
        <li>装修施工时间为每日 08:00-18:00，超时施工须提前申请。</li>
        <li>施工期间必须做好安全防护措施，严禁违规操作。</li>
        <li>装修垃圾须当日清运，不得堆放在公共区域。</li>
        <li>严禁擅自改动建筑结构、消防设施及公共管线。</li>
        <li>装修材料须符合国家环保标准，禁止使用有毒有害材料。</li>
        <li>施工人员须佩戴工作证，服从物业管理人员的管理。</li>
        <li>装修完成后须经物业验收合格方可营业。</li>
        <li>因装修施工造成的损失由装修方承担。</li>
      </ol>
    </div>

    <!-- 五、备注 -->
    <div class="print-section">
      <div class="section-title">五、备注</div>
      <div class="section-content">{{ renovation.remark || '无' }}</div>
    </div>

    <!-- 签章区 -->
    <div class="signature-block">
      <div class="signature-party">
        <div class="party-title">甲方（管理方）</div>
        <div class="signature-line">
          <span class="sig-label">负责人</span>
          <span class="sig-placeholder"></span>
        </div>
        <div class="signature-line">
          <span class="sig-label">日期</span>
          <span class="sig-placeholder"></span>
        </div>
      </div>
      <div class="signature-party">
        <div class="party-title">乙方（商户）</div>
        <div class="signature-line">
          <span class="sig-label">负责人</span>
          <span class="sig-placeholder"></span>
        </div>
        <div class="signature-line">
          <span class="sig-label">日期</span>
          <span class="sig-placeholder"></span>
        </div>
      </div>
    </div>
  </PrintWrapper>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney, formatDate, formatDateRange, safeText } from '../composables/usePrint'
import PrintWrapper from '../PrintWrapper.vue'

const props = defineProps({
  renovation: {
    type: Object,
    required: true
  }
})

/** 装修类型标签映射 */
const RENOVATION_TYPE_MAP = {
  STANDARD: '标准装修',
  SIMPLE: '简易装修',
  MAJOR: '重大改造'
}

const renovationTypeLabel = computed(() => {
  return RENOVATION_TYPE_MAP[props.renovation.renovationType] || safeText(props.renovation.renovationType)
})
</script>

<style lang="scss">
@import '../styles/print.scss';
</style>
