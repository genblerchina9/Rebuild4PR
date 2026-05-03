<template>
  <el-dialog
    :title="isEdit ? t('merchant.feeEntry.editTitle') : t('merchant.feeEntry.addTitle')"
    :model-value="visible"
    width="600px"
    @update:model-value="$emit('update:visible', $event)"
    @close="handleClose"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item :label="t('merchant.feeEntry.selectContract')" prop="contractId">
        <el-select
          v-model="form.contractId"
          filterable
          remote
          :remote-method="searchContracts"
          :placeholder="t('merchant.feeEntry.searchContractPlaceholder')"
          :loading="searchingContract"
          style="width: 100%"
          :teleported="false"
          @change="handleContractChange"
        >
          <el-option
            v-for="item in contractOptions"
            :key="item.contractType + '-' + item.id"
            :label="`${item.contractNo} - ${item.merchantName}`"
            :value="item.id"
          >
            <span>{{ item.contractNo }} - {{ item.merchantName }}</span>
            <el-tag size="small" :type="item.contractType === 'JOINT' ? 'warning' : 'primary'" style="margin-left: 8px">
              {{ item.contractType === 'JOINT' ? '联营' : '租赁' }}
            </el-tag>
          </el-option>
        </el-select>
      </el-form-item>

      <el-form-item :label="t('merchant.feeEntry.chargeMonth')" prop="yearMonth">
        <el-date-picker
          v-model="form.yearMonth"
          type="month"
          :placeholder="t('merchant.feeEntry.chargeMonthPlaceholder')"
          value-format="YYYY-MM"
          style="width: 100%"
          :teleported="false"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.feeEntry.selectFeeItems')" prop="feeItemId">
        <el-select
          v-model="form.feeItemId"
          :placeholder="t('common.selectPlaceholder')"
          style="width: 100%"
          :teleported="false"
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

      <el-form-item :label="t('merchant.feeEntry.amount')" prop="amount">
        <el-input-number
          v-model="form.amount"
          :precision="2"
          :step="100"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.feeEntry.feeType')">
        <el-radio-group v-model="form.feeType">
          <el-radio value="NORMAL">正常</el-radio>
          <el-radio value="ADJUST">调整</el-radio>
          <el-radio value="REDUCE">减免</el-radio>
          <el-radio value="SUPPLEMENT">补录</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item :label="t('merchant.feeEntry.isRefundable')">
        <el-switch
          v-model="form.isRefundable"
          :active-value="1"
          :inactive-value="0"
          :active-text="t('merchant.feeEntry.refundable')"
          :inactive-text="t('merchant.feeEntry.nonRefundable')"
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
      <el-button @click="$emit('update:visible', false)">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.save') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { addManualFee } from '@/api/merchant/contractMonthlyFee'
import { getContractPage } from '@/api/merchant/contract'
import { getContractPage as getJointContractPage } from '@/api/joint/contract'
import { getActiveFeeItems } from '@/api/system/feeItem'

const props = defineProps({
  visible: { type: Boolean, default: false },
  feeData: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'success'])

const { t } = useI18n()

const formRef = ref()
const submitting = ref(false)
const searchingContract = ref(false)
const contractOptions = ref([])
const feeItemOptions = ref([])

const isEdit = computed(() => props.feeData && props.feeData.id)

const form = reactive({
  contractId: null,
  contractType: 'RENTAL',
  yearMonth: '',
  feeItemId: null,
  amount: 0,
  feeType: 'NORMAL',
  isRefundable: 0,
  remark: ''
})

const rules = computed(() => ({
  contractId: [{ required: true, message: t('merchant.feeEntry.selectContract'), trigger: 'change' }],
  yearMonth: [{ required: true, message: t('merchant.feeEntry.chargeMonthPlaceholder'), trigger: 'change' }],
  feeItemId: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
  amount: [{ required: true, message: t('common.inputPlaceholder'), trigger: 'blur' }]
}))

// 搜索合同（同时搜索租赁和联营合同）
const searchContracts = async (query) => {
  if (!query || query.length < 1) return
  searchingContract.value = true
  try {
    const [rentalRes, jointRes] = await Promise.allSettled([
      getContractPage({ page: 1, size: 20, keyword: query, contractStatus: 'ACTIVE' }),
      getJointContractPage({ pageNum: 1, pageSize: 20, contractNo: query, status: 'EFFECTIVE' })
    ])
    const results = []
    if (rentalRes.status === 'fulfilled' && rentalRes.value.code === 200) {
      const records = rentalRes.value.data?.records || []
      records.forEach(r => results.push({ ...r, contractType: 'RENTAL' }))
    }
    if (jointRes.status === 'fulfilled' && jointRes.value.code === 200) {
      const records = jointRes.value.data?.records || []
      records.forEach(r => results.push({ ...r, contractType: 'JOINT' }))
    }
    contractOptions.value = results
  } catch (error) {
    console.error('Search contracts failed:', error)
  } finally {
    searchingContract.value = false
  }
}

// 加载费用项目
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

const handleContractChange = (val) => {
  const selected = contractOptions.value.find(i => i.id === val)
  if (selected) {
    form.contractType = selected.contractType || 'RENTAL'
  }
}

const handleFeeItemChange = (feeItemId) => {
  // 选择费用项后，自动读取 is_refundable 默认值
  const item = feeItemOptions.value.find(i => i.id == feeItemId)
  if (item) {
    form.isRefundable = item.isRefundable === 1 ? 1 : 0
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const data = {
      contractId: form.contractId,
      contractType: form.contractType,
      feeItemId: form.feeItemId,
      feeType: form.feeType,
      yearMonth: form.yearMonth,
      amount: form.amount,
      isRefundable: form.isRefundable,
      remark: form.remark,
      generateBill: false
    }

    const res = await addManualFee(data)
    if (res.code === 200) {
      ElMessage.success(t('merchant.feeEntry.saveSuccess'))
      emit('update:visible', false)
      emit('success')
    } else {
      ElMessage.error(res.message || t('merchant.feeEntry.saveFailed'))
    }
  } catch (error) {
    console.error('Save fee failed:', error)
    ElMessage.error(t('merchant.feeEntry.saveFailed'))
  } finally {
    submitting.value = false
  }
}

const handleClose = () => {
  formRef.value?.resetFields()
  Object.assign(form, {
    contractId: null,
    contractType: 'RENTAL',
    yearMonth: '',
    feeItemId: null,
    amount: 0,
    feeType: 'NORMAL',
    isRefundable: 0,
    remark: ''
  })
}

// 编辑模式填充数据
watch(() => props.visible, (val) => {
  if (val) {
    loadFeeItems()
    if (props.feeData && props.feeData.id) {
      Object.assign(form, {
        contractId: props.feeData.contractId,
        contractType: props.feeData.contractType || 'RENTAL',
        yearMonth: props.feeData.yearMonth,
        feeItemId: props.feeData.feeItemId,
        amount: props.feeData.actualAmount,
        feeType: props.feeData.feeType || 'NORMAL',
        isRefundable: props.feeData.isRefundable || 0,
        remark: props.feeData.remark || ''
      })
      // 加载合同选项
      if (props.feeData.contractNo) {
        contractOptions.value = [{
          id: props.feeData.contractId,
          contractNo: props.feeData.contractNo,
          merchantName: props.feeData.merchantName || ''
        }]
      }
    }
  }
})
</script>
