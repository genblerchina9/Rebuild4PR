<template>
  <el-dialog
    :title="t('merchant.feeEntry.linkTitle')"
    :model-value="visible"
    width="700px"
    @update:model-value="$emit('update:visible', $event)"
    @open="handleOpen"
    destroy-on-close
  >
    <div class="link-tip">
      {{ t('merchant.feeEntry.linkTip', { count: selectedFees.length }) }}
    </div>

    <!-- 已有待付账单列表 -->
    <div v-if="billOptions.length > 0" class="bill-list">
      <el-radio-group v-model="selectedBillId" style="width: 100%">
        <el-table :data="billOptions" border stripe size="small" style="width: 100%">
          <el-table-column width="60" align="center">
            <template #default="{ row }">
              <el-radio :value="row.id">&nbsp;</el-radio>
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.billing.billNo')" prop="billNo" min-width="140" />
          <el-table-column label="收费主体" prop="signCompanyName" min-width="130" />
          <el-table-column label="账单周期" min-width="140" align="center">
            <template #default="{ row }">
              {{ row.periodStart || '-' }} ~ {{ row.periodEnd || '-' }}
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.billing.periodNum')" prop="periodNum" width="70" align="center" />
          <el-table-column :label="t('merchant.billing.planAmount')" prop="planAmount" width="120" align="right">
            <template #default="{ row }">
              {{ formatMoney(row.planAmount) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.billing.dueDate')" prop="dueDate" width="110" align="center" />
        </el-table>

        <div class="new-bill-option">
          <el-radio value="NEW">
            {{ t('merchant.feeEntry.createNewBill') }}
          </el-radio>
        </div>
      </el-radio-group>
    </div>

    <!-- 没有可用账单 -->
    <div v-else class="no-bill-tip">
      <el-alert :title="t('merchant.feeEntry.noAvailableBill')" type="info" :closable="false" />
      <div class="new-bill-option" style="margin-top: 12px">
        <el-radio-group v-model="selectedBillId">
          <el-radio value="NEW">
            {{ t('merchant.feeEntry.createNewBill') }}
          </el-radio>
        </el-radio-group>
      </div>
    </div>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" :disabled="!selectedBillId" @click="handleConfirm">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { getPendingSettlements } from '@/api/joint/settlement'
import { linkFeesToBill, generateBillFromFees } from '@/api/merchant/contractMonthlyFee'
import request from '@/utils/request'

const props = defineProps({
  visible: { type: Boolean, default: false },
  selectedFees: { type: Array, default: () => [] }
})

const emit = defineEmits(['update:visible', 'success'])

const { t } = useI18n()

const submitting = ref(false)
const billOptions = ref([])
const selectedBillId = ref(null)

const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 获取合同的 PENDING 账单
const isJointContract = computed(() => {
  return props.selectedFees.length > 0 && props.selectedFees[0].contractType === 'JOINT'
})

const loadBills = async () => {
  if (!props.selectedFees.length) return

  const contractId = props.selectedFees[0].contractId
  try {
    if (isJointContract.value) {
      // 联营合同：搜索联营结算单
      const res = await getPendingSettlements(contractId)
      if (res.code === 200) {
        billOptions.value = (res.data || []).map(s => ({
          id: s.id,
          billNo: s.settlementNo,
          signCompanyName: '',
          periodStart: s.settlementStartDate || s.settlementMonth,
          periodEnd: s.settlementEndDate || s.settlementMonth,
          periodNum: s.segmentIndex || 1,
          planAmount: s.totalPayable,
          dueDate: s.settlementEndDate,
          _isJointSettlement: true
        }))
      }
    } else {
      // 租赁合同：搜索收付计划
      const res = await paymentPlanApi.getByContractId(contractId)
      if (res.code === 200) {
        billOptions.value = (res.data || []).filter(
          b => b.billNo && b.status === 'PENDING'
        )
      }
    }
  } catch (error) {
    console.error('Load bills failed:', error)
  }

  if (billOptions.value.length === 0) {
    selectedBillId.value = 'NEW'
  }
}

const handleOpen = () => {
  selectedBillId.value = null
  billOptions.value = []
  loadBills()
}

const handleConfirm = async () => {
  const feeIds = props.selectedFees.map(f => f.id)

  // 关联已有账单时，检查每条费用的收费主体是否与账单一致
  if (selectedBillId.value !== 'NEW') {
    const targetBill = billOptions.value.find(b => b.id === selectedBillId.value)
    if (targetBill) {
      const billCompanyId = targetBill.signCompanyId ? String(targetBill.signCompanyId) : null
      // 找出不匹配的费用：有signCompanyId但与账单不一致，或没有signCompanyId
      const mismatchFees = props.selectedFees.filter(f => {
        if (!f.signCompanyId) return true
        if (billCompanyId && String(f.signCompanyId) !== billCompanyId) return true
        return false
      })
      if (mismatchFees.length > 0) {
        const billCompany = targetBill.signCompanyName || '未知'
        const mismatchItems = mismatchFees.map(f =>
          `"${f.feeItemName || ''}"(${f.signCompanyName || '未指定收费主体'})`
        ).join('\n')
        try {
          await ElMessageBox.confirm(
            `以下 ${mismatchFees.length} 项费用的收费主体与目标账单（${billCompany}）不一致或未指定：\n${mismatchItems}\n\n是否仍要导入？`,
            '收费主体不匹配',
            { confirmButtonText: '确认导入', cancelButtonText: '取消', type: 'warning' }
          )
        } catch {
          return
        }
      }
    }
  }

  submitting.value = true
  try {
    if (selectedBillId.value === 'NEW') {
      // 生成新账单
      if (isJointContract.value) {
        ElMessage.warning('联营合同请选择已有结算单导入，或先在联营结算模块生成结算单')
        return
      }
      const res = await generateBillFromFees({ feeIds })
      if (res.code === 200) {
        ElMessage.success(t('merchant.feeEntry.generateSuccess'))
        emit('update:visible', false)
        emit('success')
      } else {
        ElMessage.error(res.message || t('merchant.feeEntry.generateFailed'))
      }
    } else {
      // 关联到已有账单/结算单
      const targetBill = billOptions.value.find(b => b.id === selectedBillId.value)
      let res
      if (targetBill?._isJointSettlement) {
        // 联营结算单
        res = await request({
          url: '/joint-settlement/link-fees',
          method: 'post',
          data: { feeIds, settlementId: selectedBillId.value }
        })
      } else {
        // 租赁合同账单
        res = await linkFeesToBill({ feeIds, billId: selectedBillId.value })
      }
      if (res.code === 200) {
        ElMessage.success(t('merchant.feeEntry.linkSuccess'))
        emit('update:visible', false)
        emit('success')
      } else {
        ElMessage.error(res.message || t('merchant.feeEntry.linkFailed'))
      }
    }
  } catch (error) {
    console.error('Link/generate failed:', error)
    ElMessage.error(t('merchant.feeEntry.linkFailed'))
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.link-tip {
  margin-bottom: 16px;
  color: var(--text-secondary);
  font-size: 14px;
}

.bill-list {
  margin-bottom: 8px;
}

.new-bill-option {
  padding: 12px 0 4px;
}

.no-bill-tip {
  margin-bottom: 8px;
}
</style>
