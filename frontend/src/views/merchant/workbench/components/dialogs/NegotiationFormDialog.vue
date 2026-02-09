<template>
  <el-dialog
    v-model="visible"
    title="新增洽谈记录"
    width="650px"
    @close="handleClose"
  >
    <!-- 当前铺位信息 -->
    <div class="asset-info-bar" v-if="assetDetail">
      <span class="asset-info-label">当前铺位</span>
      <el-divider direction="vertical" />
      <span>{{ assetDetail.name || assetDetail.code || '-' }}</span>
      <template v-if="assetDetail.area">
        <el-divider direction="vertical" />
        <span>{{ assetDetail.area }}㎡</span>
      </template>
      <template v-if="assetDetail.floorName">
        <el-divider direction="vertical" />
        <span>{{ assetDetail.floorName }}</span>
      </template>
    </div>

    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item label="商户" prop="merchantId">
        <div style="display: flex; gap: 8px; width: 100%">
          <el-select
            v-model="formData.merchantId"
            placeholder="请选择商户"
            filterable
            :teleported="false"
            style="flex: 1"
            :loading="loadingMerchants"
          >
            <el-option
              v-for="merchant in merchantOptions"
              :key="merchant.id"
              :label="merchant.merchantName || merchant.name"
              :value="merchant.id"
            />
          </el-select>
          <el-button
            v-if="userStore.hasPermission('merchant:info:create')"
            type="primary"
            :icon="Plus"
            @click="quickMerchantVisible = true"
          />
        </div>
      </el-form-item>

      <el-form-item label="洽谈方式" prop="negotiationType">
        <el-select v-model="formData.negotiationType" placeholder="请选择" style="width: 100%" :teleported="false">
          <el-option label="电话" value="PHONE" />
          <el-option label="面谈" value="FACE_TO_FACE" />
          <el-option label="微信" value="WECHAT" />
          <el-option label="邮件" value="EMAIL" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>

      <el-form-item label="洽谈日期" prop="negotiationDate">
        <el-date-picker
          v-model="formData.negotiationDate"
          type="date"
          placeholder="选择日期"
          :teleported="false"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="洽谈内容" prop="negotiationContent">
        <el-input
          v-model="formData.negotiationContent"
          type="textarea"
          :rows="4"
          placeholder="请输入洽谈内容"
        />
      </el-form-item>

      <el-form-item label="洽谈结果">
        <el-select v-model="formData.negotiationResult" placeholder="请选择" style="width: 100%" :teleported="false">
          <el-option label="待跟进" value="PENDING" />
          <el-option label="有意向" value="INTERESTED" />
          <el-option label="无意向" value="NOT_INTERESTED" />
          <el-option label="已达成" value="REACHED" />
        </el-select>
      </el-form-item>

      <el-form-item label="下次跟进">
        <el-date-picker
          v-model="formData.nextFollowDate"
          type="date"
          placeholder="选择日期"
          :teleported="false"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="备注">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="2"
          placeholder="请输入备注"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        确定
      </el-button>
    </template>
  </el-dialog>

  <!-- 快速新建商户二级弹窗 -->
  <QuickMerchantDialog
    v-model="quickMerchantVisible"
    @success="handleMerchantCreated"
  />
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { createNegotiation } from '@/api/merchant/negotiation'
import { getMerchantList } from '@/api/merchant/info'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import QuickMerchantDialog from './QuickMerchantDialog.vue'

const userStore = useUserStore()

const props = defineProps({
  modelValue: Boolean,
  assetDetail: {
    type: Object,
    default: null
  }
})

const assetId = computed(() => props.assetDetail?.id)

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)
const loadingMerchants = ref(false)
const merchantOptions = ref([])
const quickMerchantVisible = ref(false)

const handleMerchantCreated = (merchant) => {
  if (merchant) {
    merchantOptions.value.unshift(merchant)
    formData.value.merchantId = merchant.id
  }
}

const formData = ref({
  merchantId: null,
  negotiationType: 'FACE_TO_FACE',
  negotiationDate: new Date(),
  negotiationContent: '',
  negotiationResult: 'PENDING',
  nextFollowDate: null,
  remark: ''
})

const rules = {
  merchantId: [{ required: true, message: '请选择商户', trigger: 'change' }],
  negotiationType: [{ required: true, message: '请选择洽谈方式', trigger: 'change' }],
  negotiationDate: [{ required: true, message: '请选择洽谈日期', trigger: 'change' }],
  negotiationContent: [{ required: true, message: '请输入洽谈内容', trigger: 'blur' }]
}

const loadMerchants = async () => {
  loadingMerchants.value = true
  try {
    const res = await getMerchantList()
    merchantOptions.value = res.data || []
  } catch (e) {
    console.error('加载商户列表失败:', e)
  } finally {
    loadingMerchants.value = false
  }
}

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    await createNegotiation({
      assetId: assetId.value,
      ...formData.value
    })

    ElMessage.success('新增洽谈记录成功')
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error('新增洽谈记录失败')
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    merchantId: null,
    negotiationType: 'FACE_TO_FACE',
    negotiationDate: new Date(),
    negotiationContent: '',
    negotiationResult: 'PENDING',
    nextFollowDate: null,
    remark: ''
  }
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
    loadMerchants()
  }
})
</script>

<style scoped lang="scss">
.asset-info-bar {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 10px 16px;
  background: #f0f9ff;
  border: 1px solid #b3d8ff;
  border-radius: 4px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #409eff;

  .asset-info-label {
    font-weight: 600;
  }
}
</style>
