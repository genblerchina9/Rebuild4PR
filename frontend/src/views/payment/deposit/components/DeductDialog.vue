<template>
  <el-dialog
    v-model="visible"
    :title="$t('deposit.pageTitle.deduct')"
    width="600px"
    append-to-body
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <!-- 保证金信息 -->
      <el-form-item label="保证金信息">
        <div class="deposit-info">
          <span>商户：{{ depositInfo.merchantName }}</span>
          <span class="ml-4">类型：{{ getTypeName(depositInfo.depositType) }}</span>
          <span class="ml-4">可用余额：<span class="money">¥{{ formatMoney(depositInfo.balance) }}</span></span>
        </div>
      </el-form-item>

      <!-- 扣款金额 -->
      <el-form-item :label="$t('deposit.form.amount')" prop="amount">
        <el-input-number
          v-model="form.amount"
          :min="0.01"
          :max="depositInfo.balance"
          :precision="2"
          :controls="false"
          style="width: 200px"
        />
        <span class="ml-2 text-gray">（最多 ¥{{ formatMoney(depositInfo.balance) }}）</span>
      </el-form-item>

      <!-- 扣款原因 -->
      <el-form-item :label="$t('deposit.form.reasonType')" prop="reasonType">
        <el-radio-group v-model="form.reasonType">
          <el-radio value="ARREARS">{{ $t('deposit.reasonType.ARREARS') }}</el-radio>
          <el-radio value="BREACH">{{ $t('deposit.reasonType.BREACH') }}</el-radio>
          <el-radio value="DAMAGE">{{ $t('deposit.reasonType.DAMAGE') }}</el-radio>
          <el-radio value="OTHER">{{ $t('deposit.reasonType.OTHER') }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <!-- 关联账单 -->
      <el-form-item v-if="form.reasonType === 'ARREARS'" :label="$t('deposit.form.relatedBill')" prop="relatedBillId">
        <el-select
          v-model="form.relatedBillId"
          :placeholder="$t('common.select')"
          filterable
          style="width: 100%"
          @change="handleBillChange"
        >
          <el-option
            v-for="bill in arrearsBills"
            :key="bill.billId"
            :label="`${bill.billNo} - ${bill.periodName} (欠费 ¥${formatMoney(bill.arrearsAmount)})`"
            :value="bill.billId"
          />
        </el-select>
      </el-form-item>

      <!-- 扣款说明 -->
      <el-form-item :label="$t('deposit.form.reason')">
        <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="500" show-word-limit />
      </el-form-item>

      <!-- 凭证上传 -->
      <el-form-item :label="$t('deposit.form.voucher')" prop="vouchers">
        <div class="voucher-upload">
          <el-upload
            :action="uploadUrl"
            :headers="uploadHeaders"
            :file-list="fileList"
            :on-success="handleUploadSuccess"
            :on-remove="handleRemove"
            :before-upload="beforeUpload"
            accept=".jpg,.jpeg,.png,.pdf"
            multiple
          >
            <el-button type="primary" plain>
              <Icon name="Upload" :size="14" style="margin-right: 6px" />
              上传凭证
            </el-button>
          </el-upload>
          <div class="voucher-tip">
            <Icon name="Info" :size="14" />
            扣款凭证：合同条款截图、欠费记录、违约照片、赔付凭证等
          </div>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">{{ $t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ $t('common.submit') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { depositApi } from '@/api/payment/deposit'
import { formatMoney } from '@/utils/format'
import { getToken } from '@/utils/auth'

const { t } = useI18n()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const depositInfo = ref({})
const arrearsBills = ref([])
const fileList = ref([])
const formRef = ref(null)

const form = reactive({
  amount: null,
  reasonType: 'ARREARS',
  reason: '',
  relatedBillId: null,
  relatedBillNo: '',
  vouchers: []
})

const rules = {
  amount: [{ required: true, message: t('common.required'), trigger: 'blur' }],
  reasonType: [{ required: true, message: t('common.required'), trigger: 'change' }],
  relatedBillId: [
    {
      validator: (rule, value, callback) => {
        if (form.reasonType === 'ARREARS' && !value) {
          callback(new Error(t('common.required')))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  vouchers: [
    {
      validator: (rule, value, callback) => {
        if (!value || value.length === 0) {
          callback(new Error(t('deposit.tip.uploadVoucher')))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

const uploadUrl = computed(() => import.meta.env.VITE_API_BASE_URL + '/file/upload')
const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + getToken() }))

// 监听原因类型变化
watch(() => form.reasonType, (val) => {
  if (val !== 'ARREARS') {
    form.relatedBillId = null
    form.relatedBillNo = ''
  }
})

const open = async (row) => {
  depositInfo.value = row
  form.amount = null
  form.reasonType = 'ARREARS'
  form.reason = ''
  form.relatedBillId = null
  form.relatedBillNo = ''
  form.vouchers = []
  fileList.value = []

  // 获取欠费账单
  if (row.merchantId) {
    try {
      const res = await depositApi.checkArrears(row.merchantId)
      arrearsBills.value = res.data?.bills || []
    } catch (error) {
      console.error('获取欠费账单失败:', error)
      arrearsBills.value = []
    }
  }

  visible.value = true
}

const getTypeName = (type) => {
  const types = {
    RENT_DEPOSIT: t('deposit.type.RENT_DEPOSIT'),
    PROPERTY_DEPOSIT: t('deposit.type.PROPERTY_DEPOSIT'),
    RENOVATION_DEPOSIT: t('deposit.type.RENOVATION_DEPOSIT'),
    UTILITY_DEPOSIT: t('deposit.type.UTILITY_DEPOSIT'),
    INTENTION_DEPOSIT: t('deposit.type.INTENTION_DEPOSIT')
  }
  return types[type] || type
}

const handleBillChange = (billId) => {
  const bill = arrearsBills.value.find(b => b.billId === billId)
  if (bill) {
    form.relatedBillNo = bill.billNo
    if (!form.amount) {
      form.amount = bill.arrearsAmount
    }
  }
}

const beforeUpload = (file) => {
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isLt5M) {
    ElMessage.error('文件大小不能超过 5MB')
  }
  return isLt5M
}

const handleUploadSuccess = (response, file) => {
  if (response.code === 200) {
    form.vouchers.push({
      voucherType: 'OTHER',
      fileName: file.name,
      fileUrl: response.data.url,
      fileSize: file.size
    })
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

const handleRemove = (file) => {
  const index = form.vouchers.findIndex(v => v.fileName === file.name)
  if (index > -1) {
    form.vouchers.splice(index, 1)
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true
    await depositApi.deduct(depositInfo.value.id, form)
    ElMessage.success(t('common.success'))
    visible.value = false
    emit('success')
  } catch (error) {
    console.error('发起扣款失败:', error)
  } finally {
    submitting.value = false
  }
}

defineExpose({ open })
</script>

<style lang="scss" scoped>
.deposit-info {
  color: var(--el-text-color-regular);
  font-size: 14px;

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

.voucher-upload {
  .voucher-tip {
    margin-top: 8px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    display: flex;
    align-items: center;
    gap: 4px;
  }
}
</style>
