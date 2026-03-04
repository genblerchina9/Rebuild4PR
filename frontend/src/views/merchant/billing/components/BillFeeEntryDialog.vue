<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.billing.addFeeTitle')"
    width="560px"
    :close-on-click-modal="false"
    destroy-on-close
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="100px"
      size="default"
    >
      <el-form-item :label="t('merchant.billing.targetBill')">
        <el-input :model-value="bill?.billNo || '-'" disabled />
      </el-form-item>

      <el-form-item :label="t('merchant.billing.feeItemLabel')" prop="feeItemId">
        <el-select
          v-model="form.feeItemId"
          :placeholder="t('common.selectPlaceholder')"
          :teleported="false"
          style="width: 100%"
          @change="handleFeeItemChange"
        >
          <el-option
            v-for="item in feeItemOptions"
            :key="item.id"
            :label="item.itemName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('merchant.billing.feeAmount')" prop="amount">
        <el-input-number
          v-model="form.amount"
          :precision="2"
          :min="0.01"
          :controls="false"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.billing.yearMonth')" prop="yearMonth">
        <el-date-picker
          v-model="form.yearMonth"
          type="month"
          :placeholder="t('common.selectPlaceholder')"
          value-format="YYYY-MM"
          style="width: 100%"
          :teleported="false"
        />
      </el-form-item>

      <el-form-item :label="t('common.remark')">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="2"
          :placeholder="t('common.inputPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ t('common.confirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { getActiveFeeItems } from '@/api/system/feeItem'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  bill: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'success'])

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

const formRef = ref()
const submitting = ref(false)
const feeItemOptions = ref([])
const selectedFeeItemName = ref('')

const form = ref({
  feeItemId: null,
  amount: null,
  yearMonth: '',
  remark: ''
})

const rules = computed(() => ({
  feeItemId: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ],
  amount: [
    { required: true, message: t('merchant.billing.adjustAmountMin'), trigger: 'blur' }
  ],
  yearMonth: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ]
}))

// 加载费用项
const loadFeeItems = async () => {
  try {
    const res = await getActiveFeeItems()
    if (res.code === 200) {
      feeItemOptions.value = res.data || []
    }
  } catch (error) {
    console.error('Load fee items failed:', error)
  }
}

const handleFeeItemChange = (val) => {
  const item = feeItemOptions.value.find(i => i.id === val)
  selectedFeeItemName.value = item ? item.itemName : ''
}

watch(() => props.visible, (val) => {
  if (val) {
    loadFeeItems()
    // 预填年月为当前月
    const now = new Date()
    form.value.yearMonth = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
  } else {
    form.value = { feeItemId: null, amount: null, yearMonth: '', remark: '' }
    selectedFeeItemName.value = ''
  }
})

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const res = await paymentPlanApi.addFeeToBill(props.bill.id, {
      feeItemId: form.value.feeItemId,
      feeItemName: selectedFeeItemName.value,
      amount: form.value.amount,
      yearMonth: form.value.yearMonth,
      remark: form.value.remark
    })
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.addFeeSuccess'))
      emit('success')
      dialogVisible.value = false
    } else {
      ElMessage.error(res.message || t('merchant.billing.addFeeFailed'))
    }
  } catch (error) {
    console.error('Add fee to bill failed:', error)
    ElMessage.error(t('merchant.billing.addFeeFailed'))
  } finally {
    submitting.value = false
  }
}
</script>
