<template>
  <el-dialog
    v-model="visible"
    :title="$t('deposit.pageTitle.receive')"
    width="500px"
    append-to-body
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="保证金信息">
        <div class="deposit-info">
          <span>{{ depositInfo.depositNo }}</span>
          <span class="ml-4">{{ depositInfo.merchantName }}</span>
          <span class="ml-4 money">¥{{ formatMoney(depositInfo.totalAmount) }}</span>
        </div>
      </el-form-item>

      <el-form-item :label="$t('deposit.form.amount')" prop="amount">
        <el-input-number
          v-model="form.amount"
          :min="0"
          :max="depositInfo.totalAmount"
          :precision="2"
          :controls="false"
          style="width: 200px"
        />
        <span class="ml-2 text-gray">（最大 ¥{{ formatMoney(depositInfo.totalAmount) }}）</span>
      </el-form-item>

      <el-form-item :label="$t('deposit.receiveDate')" prop="receiveDate">
        <el-date-picker
          v-model="form.receiveDate"
          type="date"
          :placeholder="$t('common.select')"
          value-format="YYYY-MM-DD"
          style="width: 200px"
        />
      </el-form-item>

      <el-form-item :label="$t('deposit.receiveMethod')" prop="receiveMethod">
        <el-select v-model="form.receiveMethod" :placeholder="$t('common.select')" style="width: 200px">
          <el-option :label="$t('deposit.paymentMethods.BANK_TRANSFER')" value="BANK_TRANSFER" />
          <el-option :label="$t('deposit.paymentMethods.CASH')" value="CASH" />
          <el-option :label="$t('deposit.paymentMethods.CHECK')" value="CHECK" />
          <el-option :label="$t('deposit.paymentMethods.OTHER')" value="OTHER" />
        </el-select>
      </el-form-item>

      <el-form-item :label="$t('deposit.receiveVoucher')">
        <el-upload
          :action="uploadUrl"
          :headers="uploadHeaders"
          :show-file-list="false"
          :on-success="handleUploadSuccess"
          :before-upload="beforeUpload"
          accept=".jpg,.jpeg,.png,.pdf"
        >
          <el-button type="primary" plain>
            <Icon name="Upload" :size="14" style="margin-right: 6px" />
            上传凭证
          </el-button>
          <template #tip>
            <div class="el-upload__tip" v-if="form.receiveVoucher">
              <Icon name="File" :size="14" style="margin-right: 4px" />
              已上传
            </div>
          </template>
        </el-upload>
      </el-form-item>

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
import { ElMessage, ElMessageBox } from 'element-plus'
import { depositApi } from '@/api/payment/deposit'
import { formatMoney } from '@/utils/format'
import { getToken } from '@/utils/auth'

const { t } = useI18n()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const depositInfo = ref({})
const formRef = ref(null)

const form = reactive({
  amount: null,
  receiveDate: '',
  receiveMethod: 'BANK_TRANSFER',
  receiveVoucher: '',
  remark: ''
})

const rules = {
  amount: [{ required: true, message: t('common.required'), trigger: 'blur' }],
  receiveDate: [{ required: true, message: t('common.required'), trigger: 'change' }],
  receiveMethod: [{ required: true, message: t('common.required'), trigger: 'change' }]
}

const uploadUrl = computed(() => import.meta.env.VITE_API_BASE_URL + '/file/upload')
const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + getToken() }))

const open = (row) => {
  depositInfo.value = row
  form.amount = row.totalAmount
  form.receiveDate = new Date().toISOString().split('T')[0]
  form.receiveMethod = 'BANK_TRANSFER'
  form.receiveVoucher = ''
  form.remark = ''
  visible.value = true
}

const beforeUpload = (file) => {
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isLt5M) {
    ElMessage.error('文件大小不能超过 5MB')
  }
  return isLt5M
}

const handleUploadSuccess = (response) => {
  if (response.code === 200) {
    form.receiveVoucher = response.data.url
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    await ElMessageBox.confirm(t('deposit.tip.confirmReceive'), t('common.tip'), {
      type: 'warning'
    })

    submitting.value = true
    await depositApi.receive(depositInfo.value.id, form)
    ElMessage.success(t('common.success'))
    visible.value = false
    emit('success')
  } catch (error) {
    if (error !== 'cancel') {
      console.error('收款确认失败:', error)
    }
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
