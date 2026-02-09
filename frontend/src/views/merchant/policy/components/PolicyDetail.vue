<template>
  <el-dialog
    title="政策详情"
    v-model="visible"
    width="900px"
    top="4vh"
    append-to-body
    destroy-on-close
    class="policy-detail-dialog"
  >
    <el-scrollbar max-height="80vh">
    <div v-loading="loading">
      <!-- 基本信息 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">基本信息</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="政策名称">{{ detail.policyName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="政策类型">{{ getPolicyTypeLabel(detail.policyType) }}</el-descriptions-item>
          <el-descriptions-item label="生效日期">{{ detail.effectiveDate || '-' }}</el-descriptions-item>
          <el-descriptions-item label="失效日期">{{ detail.expiryDate || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="detail.status === 1 ? 'success' : 'danger'" size="small" v-if="detail.status != null">
              {{ detail.status === 1 ? '启用' : '停用' }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="年度">{{ detail.year || '-' }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.remark || '-' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 关联铺位 -->
      <el-card shadow="never" class="detail-card" v-if="detail.assetInfo">
        <template #header>
          <span class="group-title">关联铺位</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="铺位">{{ detail.assetInfo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="面积">
            <span v-if="detail.assetArea">{{ detail.assetArea }} ㎡</span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="楼栋">{{ detail.assetBuildingName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="楼层">{{ detail.assetFloorName || '-' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 租金策略 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">租金策略</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="计租方式">{{ getRentCalcLabel(detail.rentCalculation) }}</el-descriptions-item>
          <el-descriptions-item label="标准租金">
            <span v-if="detail.standardRent != null">{{ detail.standardRent }} <span class="field-unit">元/㎡/月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="最低租金">
            <span v-if="detail.minRent != null">{{ detail.minRent }} <span class="field-unit">元/㎡/月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="最高租金">
            <span v-if="detail.maxRent != null">{{ detail.maxRent }} <span class="field-unit">元/㎡/月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="物业管理费">
            <span v-if="detail.managementFee != null">{{ detail.managementFee }} <span class="field-unit">元/㎡/月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="推广基金">
            <span v-if="detail.promotionFund != null">{{ detail.promotionFund }} <span class="field-unit">元/月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="扣点比例">
            <span v-if="detail.commissionRate != null">{{ detail.commissionRate }} <span class="field-unit">%</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="保底金额">
            <span v-if="detail.guaranteedAmount != null">{{ detail.guaranteedAmount }} <span class="field-unit">元/月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 合同与优惠 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">合同与优惠</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="最短合同年限">
            <span v-if="detail.minLeaseYears != null">{{ detail.minLeaseYears }} <span class="field-unit">年</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="最长合同年限">
            <span v-if="detail.maxLeaseYears != null">{{ detail.maxLeaseYears }} <span class="field-unit">年</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="付款方式">{{ getPaymentLabel(detail.paymentMethod) }}</el-descriptions-item>
          <el-descriptions-item label="保证金月数">
            <span v-if="detail.depositMonths != null">{{ detail.depositMonths }} <span class="field-unit">月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="装修免租期">
            <span v-if="detail.rentFreePeriod != null">{{ detail.rentFreePeriod }} <span class="field-unit">月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="经营免租期">
            <span v-if="detail.operationFreePeriod != null">{{ detail.operationFreePeriod }} <span class="field-unit">月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="装修期">
            <span v-if="detail.decorationPeriod != null">{{ detail.decorationPeriod }} <span class="field-unit">月</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="装修补贴">
            <span v-if="detail.decorationSubsidy != null">{{ detail.decorationSubsidy }} <span class="field-unit">元</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="年递增率">
            <span v-if="detail.annualIncreaseRate != null">{{ detail.annualIncreaseRate }} <span class="field-unit">%</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="递增周期">
            <span v-if="detail.increaseCycle != null">{{ detail.increaseCycle }} <span class="field-unit">年</span></span>
            <span v-else>-</span>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 系统信息 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="group-title">系统信息</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="创建人">{{ detail.createBy || '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="更新人">{{ detail.updateBy || '-' }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ formatDateTime(detail.updateTime) }}</el-descriptions-item>
        </el-descriptions>
      </el-card>
    </div>
    </el-scrollbar>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getPolicyById } from '@/api/merchant/policy'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  policyId: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const detail = ref({})

watch(() => props.modelValue, async (val) => {
  if (val && props.policyId) {
    await loadDetail(props.policyId)
  }
}, { immediate: true })

async function loadDetail(id) {
  loading.value = true
  try {
    const res = await getPolicyById(id)
    detail.value = res.data || {}
  } catch (e) {
    ElMessage.error('加载政策详情失败')
    console.error(e)
  } finally {
    loading.value = false
  }
}

function getPolicyTypeLabel(val) {
  const map = { RENT: '租金策略', PROMOTION: '促销策略', OTHER: '其他' }
  return map[val] || val || '-'
}

function getRentCalcLabel(val) {
  const map = { FIXED: '固定租金', COMMISSION: '扣点', GUARANTEED_HIGHER: '保底取高', FIXED_PLUS_EXCESS: '固定+超额' }
  return map[val] || val || '-'
}

function getPaymentLabel(val) {
  const map = { MONTHLY: '月付', QUARTERLY: '季付', SEMI_ANNUAL: '半年付', YEARLY: '年付' }
  return map[val] || val || '-'
}

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}
</script>

<style scoped>
.policy-detail-dialog :deep(.el-dialog__body) {
  padding: 12px 20px;
}
.detail-card {
  margin-bottom: 12px;
}
.detail-card:last-child {
  margin-bottom: 0;
}
.detail-card :deep(.el-card__header) {
  padding: 8px 16px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
}
.detail-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.group-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.field-unit {
  color: #909399;
  font-size: 13px;
}
</style>
