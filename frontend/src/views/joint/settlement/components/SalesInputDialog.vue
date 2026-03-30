<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('joint.settlement.inputSalesTitle')"
    width="600px"
    :close-on-click-modal="false"
    @closed="handleClosed"
  >
    <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
      <el-form-item :label="t('joint.contract.contractNo')" prop="contractId">
        <el-select
          v-model="formData.contractId"
          filterable
          :placeholder="t('joint.settlement.selectContract')"
          style="width: 100%"
          :loading="loadingContracts"
          :teleported="false"
          @change="handleContractChange"
        >
          <el-option
            v-for="item in contractOptions"
            :key="item.id"
            :label="`${item.contractNo} - ${item.merchantName || ''}`"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('joint.settlement.yearMonth')" prop="yearMonth">
        <el-date-picker
          v-model="formData.yearMonth"
          type="month"
          :placeholder="t('joint.settlement.selectMonth')"
          format="YYYY-MM"
          value-format="YYYY-MM"
          style="width: 100%"
          :teleported="false"
        />
      </el-form-item>

      <el-divider content-position="left">{{ t('joint.settlement.inputSalesTitle') }}</el-divider>

      <el-form-item :label="t('joint.settlement.cashSales')">
        <el-input-number
          v-model="formData.cashSales"
          :min="0"
          :precision="2"
          :controls="false"
          placeholder="0.00"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item :label="t('joint.settlement.wechatSales')">
        <el-input-number
          v-model="formData.wechatSales"
          :min="0"
          :precision="2"
          :controls="false"
          placeholder="0.00"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item :label="t('joint.settlement.alipaySales')">
        <el-input-number
          v-model="formData.alipaySales"
          :min="0"
          :precision="2"
          :controls="false"
          placeholder="0.00"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item :label="t('joint.settlement.bankSales')">
        <el-input-number
          v-model="formData.bankSales"
          :min="0"
          :precision="2"
          :controls="false"
          placeholder="0.00"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item :label="t('joint.settlement.otherSales')">
        <el-input-number
          v-model="formData.otherSales"
          :min="0"
          :precision="2"
          :controls="false"
          placeholder="0.00"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item :label="t('joint.settlement.totalSalesLabel')">
        <span class="total-sales-value">
          {{ formatMoney(computedTotal) }}
        </span>
      </el-form-item>
      <el-form-item :label="t('joint.settlement.remarkLabel')">
        <el-input v-model="formData.remark" type="textarea" :rows="2" :placeholder="t('joint.settlement.remarkPlaceholder')" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">{{ t('joint.contract.cancel') }}</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">{{ t('joint.settlement.submit') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { inputSalesData } from '@/api/joint/settlement'
import { getContractPage } from '@/api/joint/contract'

const { t } = useI18n()
const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const submitting = ref(false)
const loadingContracts = ref(false)
const contractOptions = ref([])
const formRef = ref(null)

const defaultFormData = () => ({
  contractId: null,
  yearMonth: '',
  cashSales: 0,
  wechatSales: 0,
  alipaySales: 0,
  bankSales: 0,
  otherSales: 0,
  totalSales: 0,
  remark: ''
})

const formData = reactive(defaultFormData())

const formRules = {
  contractId: [{ required: true, message: () => t('joint.settlement.contractRequired'), trigger: 'change' }],
  yearMonth: [{ required: true, message: () => t('joint.settlement.yearMonthRequired'), trigger: 'change' }]
}

const computedTotal = computed(() => {
  return (formData.cashSales || 0) +
    (formData.wechatSales || 0) +
    (formData.alipaySales || 0) +
    (formData.bankSales || 0) +
    (formData.otherSales || 0)
})

const open = async (preselectedContractId) => {
  Object.assign(formData, defaultFormData())
  if (preselectedContractId) {
    formData.contractId = preselectedContractId
  }
  dialogVisible.value = true
  await loadContractOptions()
}

const loadContractOptions = async () => {
  loadingContracts.value = true
  try {
    const res = await getContractPage({ pageNum: 1, pageSize: 200, status: 'EFFECTIVE' })
    contractOptions.value = res.data?.list || res.data?.records || []
  } catch (error) {
    console.error('Failed to load contract list:', error)
  } finally {
    loadingContracts.value = false
  }
}

const handleContractChange = () => {
  // Contract changed, nothing else needed
}

const handleSubmit = async () => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    formData.totalSales = computedTotal.value
    await inputSalesData({
      contractId: formData.contractId,
      yearMonth: formData.yearMonth,
      totalSales: computedTotal.value,
      cashSales: formData.cashSales || 0,
      wechatSales: formData.wechatSales || 0,
      alipaySales: formData.alipaySales || 0,
      bankSales: formData.bankSales || 0,
      otherSales: formData.otherSales || 0,
      remark: formData.remark
    })
    ElMessage.success(t('joint.settlement.inputSuccess'))
    dialogVisible.value = false
    emit('success')
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.inputFailed'))
  } finally {
    submitting.value = false
  }
}

const handleClosed = () => {
  Object.assign(formData, defaultFormData())
}

const formatMoney = (value) => {
  if (value === null || value === undefined) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

defineExpose({ open })
</script>

<style lang="scss" scoped>
.total-sales-value {
  font-size: 18px;
  font-weight: bold;
  color: var(--el-color-primary);
}
</style>
