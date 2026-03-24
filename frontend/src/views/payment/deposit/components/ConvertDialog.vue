<template>
  <el-dialog
    v-model="visible"
    :title="$t('deposit.pageTitle.convert')"
    width="500px"
    append-to-body
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <!-- 意向金信息 -->
      <el-form-item label="意向金信息">
        <div class="deposit-info">
          <span>{{ depositInfo.depositNo }}</span>
          <span class="ml-4">{{ depositInfo.merchantName }}</span>
          <span class="ml-4 money">¥{{ formatMoney(depositInfo.balance) }}</span>
        </div>
      </el-form-item>

      <!-- 目标合同 -->
      <el-form-item label="目标合同" prop="contractId">
        <el-select
          v-model="form.contractId"
          :placeholder="$t('common.select')"
          filterable
          style="width: 100%"
          @change="handleContractChange"
        >
          <el-option
            v-for="contract in contractList"
            :key="contract.id"
            :label="`${contract.contractNo} - ${contract.merchantName}`"
            :value="contract.id"
          />
        </el-select>
      </el-form-item>

      <!-- 转换类型 -->
      <el-form-item :label="$t('deposit.form.targetDepositType')" prop="targetDepositType">
        <el-select v-model="form.targetDepositType" :placeholder="$t('common.select')" style="width: 100%">
          <el-option label="租赁押金" value="RENT_DEPOSIT" />
          <el-option label="物业押金" value="PROPERTY_DEPOSIT" />
        </el-select>
      </el-form-item>

      <!-- 转换金额（只读） -->
      <el-form-item :label="$t('deposit.form.amount')">
        <span class="money">¥{{ formatMoney(depositInfo.balance) }}</span>
        <span class="text-gray ml-2">（意向金全额转换）</span>
      </el-form-item>

      <!-- 备注 -->
      <el-form-item :label="$t('deposit.remark')">
        <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" show-word-limit />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">{{ $t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ $t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { depositApi } from '@/api/payment/deposit'
import { getContractPage } from '@/api/merchant/contract'
import { formatMoney } from '@/utils/format'

const { t } = useI18n()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const depositInfo = ref({})
const contractList = ref([])
const formRef = ref(null)

const form = reactive({
  contractId: null,
  targetDepositType: 'RENT_DEPOSIT',
  remark: ''
})

const rules = {
  contractId: [{ required: true, message: t('common.required'), trigger: 'change' }],
  targetDepositType: [{ required: true, message: t('common.required'), trigger: 'change' }]
}

const open = async (row) => {
  depositInfo.value = row
  form.contractId = null
  form.targetDepositType = 'RENT_DEPOSIT'
  form.remark = ''

  // 获取该商户的正式合同列表
  try {
    const res = await getContractPage({
      merchantId: row.merchantId,
      status: 'EFFECTIVE',
      pageNum: 1,
      pageSize: 100
    })
    contractList.value = res.data?.records || []
  } catch (error) {
    console.error('获取合同列表失败:', error)
    contractList.value = []
  }

  visible.value = true
}

const handleContractChange = (contractId) => {
  const contract = contractList.value.find(c => c.id === contractId)
  if (contract) {
    // 可以在这里做一些自动填充
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true
    await depositApi.convert(depositInfo.value.id, form)
    ElMessage.success(t('common.success'))
    visible.value = false
    emit('success')
  } catch (error) {
    console.error('意向金转换失败:', error)
  } finally {
    submitting.value = false
  }
}

defineExpose({ open })
</script>

<style lang="scss" scoped>
.deposit-info {
  color: var(--el-text-color-regular);

  .money {
    font-weight: bold;
    color: var(--el-color-success);
  }
}

.ml-2 {
  margin-left: 8px;
}

.ml-4 {
  margin-left: 16px;
}

.text-gray {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
