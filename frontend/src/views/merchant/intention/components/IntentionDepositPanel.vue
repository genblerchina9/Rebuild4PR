<template>
  <div class="deposit-panel">
    <!-- 意向费用配置（可编辑） -->
    <div class="section-header">
      <span class="section-title">{{ t('merchant.intention.deposit.feeConfig') }}</span>
      <div style="display: flex; gap: 8px;">
        <el-button type="primary" size="small" @click="handleAddConfigFee">
          <Plus :size="14" style="margin-right: 4px" />
          {{ t('merchant.dialogs.addFeeItem') }}
        </el-button>
        <el-button type="success" size="small" :loading="feeSaving" @click="handleSaveFeeConfig" v-if="configuredFees.length > 0">
          {{ t('common.save') }}
        </el-button>
      </div>
    </div>

    <!-- 已配置费用表格（可编辑） -->
    <el-table
      :data="configuredFees"
      border
      stripe
      size="small"
      v-loading="feeLoading"
      :empty-text="t('merchant.dialogs.feeItemEmpty')"
    >
      <el-table-column :label="t('merchant.dialogs.feeItemName')" min-width="180">
        <template #default="{ row, $index }">
          <el-select
            v-model="row.feeItemId"
            :placeholder="t('merchant.dialogs.feeItemSelectPlaceholder')"
            popper-class="table-inner-popper"
            style="width: 100%"
            @change="(val) => handleConfigFeeItemChange(val, $index)"
          >
            <el-option
              v-for="item in feeItemOptions"
              :key="item.id"
              :label="item.itemName"
              :value="item.id"
              :disabled="isConfigFeeItemSelected(item.id, $index)"
            />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.dialogs.feeItemAmount')" width="140" align="right">
        <template #default="{ row }">
          <el-input-number v-model="row.amount" :min="0" :precision="2" controls-position="right" style="width: 100%" size="small" />
        </template>
      </el-table-column>
      <el-table-column :label="t('common.remark')" min-width="120">
        <template #default="{ row }">
          <el-input v-model="row.remark" size="small" :placeholder="t('common.inputPlaceholder')" />
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="60" align="center">
        <template #default="{ $index }">
          <el-button type="danger" link size="small" @click="handleRemoveConfigFee($index)">
            <Trash2 :size="14" />
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 费用合计 -->
    <div class="fee-total-row" v-if="configuredFees.length > 0">
      {{ t('merchant.dialogs.feeItemTotal') }}：<span class="fee-total-amount">¥ {{ configFeeTotal }}</span>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { Plus, Trash2 } from 'lucide-vue-next'
import { ElMessage } from 'element-plus'
import { getActiveFeeItems } from '@/api/system/feeItem'
import { getConfiguredFees, saveFees } from '@/api/merchant/intentionDeposit'

const props = defineProps({
  intentionId: {
    type: [String, Number],
    required: true
  }
})

const { t } = useI18n()

// 费用项目相关
const feeLoading = ref(false)
const feeItemOptions = ref([])
const configuredFees = ref([])
const feeSaving = ref(false)

const configFeeTotal = computed(() => {
  return configuredFees.value
    .reduce((sum, item) => sum + (Number(item.amount) || 0), 0)
    .toFixed(2)
})

// 加载系统费用项列表（供下拉选择）
async function loadFeeItemOptions() {
  try {
    var res = await getActiveFeeItems()
    feeItemOptions.value = res.data || []
  } catch (error) {
    console.error('Load fee item options error:', error)
  }
}

// 加载已配置费用明细
async function loadFeeConfig() {
  feeLoading.value = true
  try {
    var res = await getConfiguredFees(props.intentionId)
    configuredFees.value = (res.data || []).map(function(fee) {
      return {
        feeItemId: fee.feeItemId,
        feeItemName: fee.feeItemName,
        amount: fee.amount,
        remark: fee.remark || '',
        sortOrder: fee.sortOrder || 0
      }
    })
  } catch (error) {
    console.error('Load fee config error:', error)
  } finally {
    feeLoading.value = false
  }
}

// 添加费用项
function handleAddConfigFee() {
  configuredFees.value.push({
    feeItemId: null,
    feeItemName: '',
    amount: null,
    remark: '',
    sortOrder: configuredFees.value.length
  })
}

// 移除费用项
function handleRemoveConfigFee(index) {
  configuredFees.value.splice(index, 1)
}

// 费用项选择变更
function handleConfigFeeItemChange(feeItemId, index) {
  var selected = feeItemOptions.value.find(function(item) { return item.id === feeItemId })
  if (selected) {
    var row = configuredFees.value[index]
    row.feeItemName = selected.itemName
    if (selected.defaultValue && !row.amount) {
      row.amount = Number(selected.defaultValue)
    }
  }
}

// 检查费用项是否已选
function isConfigFeeItemSelected(feeItemId, currentIndex) {
  return configuredFees.value.some(function(item, idx) {
    return idx !== currentIndex && item.feeItemId === feeItemId
  })
}

// 保存费用配置
async function handleSaveFeeConfig() {
  var validFees = configuredFees.value.filter(function(fee) {
    return fee.feeItemId && fee.amount > 0
  })
  if (validFees.length === 0) {
    ElMessage.warning(t('merchant.dialogs.feeItemEmpty'))
    return
  }
  feeSaving.value = true
  try {
    await saveFees(props.intentionId, validFees.map(function(fee, idx) {
      return {
        feeItemId: fee.feeItemId,
        feeItemName: fee.feeItemName,
        amount: fee.amount,
        remark: fee.remark,
        sortOrder: idx
      }
    }))
    ElMessage.success(t('common.saveSuccess'))
    loadFeeConfig()
  } catch (error) {
    console.error('Save fee config error:', error)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    feeSaving.value = false
  }
}

// 监听 intentionId 变化
watch(() => props.intentionId, (newVal) => {
  if (newVal) {
    loadFeeItemOptions()
    loadFeeConfig()
  }
}, { immediate: true })

onMounted(() => {
  loadFeeItemOptions()
  if (props.intentionId) {
    loadFeeConfig()
  }
})
</script>

<style scoped>
.deposit-panel {
  padding: 16px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.fee-total-row {
  text-align: right;
  padding: 8px 12px;
  font-size: 13px;
  color: var(--el-text-color-regular);
}

.fee-total-amount {
  font-weight: 600;
  color: var(--el-color-primary);
  font-size: 15px;
}
</style>

<style>
.table-inner-popper {
  z-index: 9999 !important;
}
</style>
