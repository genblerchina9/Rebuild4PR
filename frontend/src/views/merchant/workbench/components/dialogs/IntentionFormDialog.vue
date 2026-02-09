<template>
  <el-dialog
    v-model="visible"
    title="创建招商意向"
    width="800px"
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
      <!-- 分组1: 商户信息 -->
      <div class="form-section-title">商户信息</div>
      <el-row :gutter="16">
        <el-col :span="12">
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
        </el-col>
        <el-col :span="12">
          <el-form-item label="品牌">
            <el-select
              v-model="formData.brandId"
              placeholder="请选择品牌"
              filterable
              clearable
              :teleported="false"
              style="width: 100%"
              :loading="loadingBrands"
            >
              <el-option
                v-for="brand in brandOptions"
                :key="brand.id"
                :label="brand.brandName"
                :value="brand.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="签约公司">
            <el-input v-model="formData.signCompany" placeholder="请输入签约公司名称" />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组2: 租赁条款 -->
      <div class="form-section-title">租赁条款</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="拟议租金" prop="proposedRent">
            <el-input-number
              v-model="formData.proposedRent"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="元/㎡/月"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="计租方式">
            <el-select v-model="formData.rentCalculation" placeholder="请选择" style="width: 100%" :teleported="false">
              <el-option label="固定租金" value="FIXED" />
              <el-option label="扣点" value="COMMISSION" />
              <el-option label="保底取高" value="GUARANTEED_HIGHER" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="拟议面积">
            <el-input-number
              v-model="formData.proposedArea"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="㎡"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="物业管理费">
            <el-input-number
              v-model="formData.managementFee"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="元/㎡/月"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12" v-if="formData.rentCalculation === 'COMMISSION' || formData.rentCalculation === 'GUARANTEED_HIGHER'">
          <el-form-item label="扣点比例">
            <el-input-number
              v-model="formData.commissionRate"
              :min="0"
              :max="100"
              :precision="2"
              controls-position="right"
              placeholder="%"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12" v-if="formData.rentCalculation === 'GUARANTEED_HIGHER'">
          <el-form-item label="保底金额">
            <el-input-number
              v-model="formData.guaranteedAmount"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="元/月"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组3: 合同期限 -->
      <div class="form-section-title">合同期限</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="开始日期" prop="proposedStartDate">
            <el-date-picker
              v-model="formData.proposedStartDate"
              type="date"
              placeholder="选择日期"
              :teleported="false"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="结束日期" prop="proposedEndDate">
            <el-date-picker
              v-model="formData.proposedEndDate"
              type="date"
              placeholder="选择日期"
              :teleported="false"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="免租期">
            <el-input-number
              v-model="formData.rentFreePeriod"
              :min="0"
              :max="36"
              controls-position="right"
              placeholder="月"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="年递增率">
            <el-input-number
              v-model="formData.annualIncreaseRate"
              :min="0"
              :max="100"
              :precision="2"
              controls-position="right"
              placeholder="%"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组4: 费用信息 -->
      <div class="form-section-title">费用信息</div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="保证金">
            <el-input-number
              v-model="formData.depositAmount"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="元"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="付款方式">
            <el-select v-model="formData.paymentMethod" placeholder="请选择" style="width: 100%" :teleported="false">
              <el-option label="月付" value="MONTHLY" />
              <el-option label="季付" value="QUARTERLY" />
              <el-option label="年付" value="YEARLY" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="意向金状态">
            <el-select v-model="formData.intentionDepositStatus" style="width: 100%" :teleported="false">
              <el-option label="未缴纳" value="UNPAID" />
              <el-option label="已缴纳" value="PAID" />
              <el-option label="已退还" value="REFUNDED" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="已缴意向金">
            <el-input-number
              v-model="formData.depositPaidAmount"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="元"
              style="width: 100%"
              :disabled="formData.intentionDepositStatus === 'UNPAID'"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 分组5: 其他 -->
      <div class="form-section-title">其他</div>
      <el-form-item label="经营计划">
        <el-input
          v-model="formData.businessPlan"
          type="textarea"
          :rows="2"
          placeholder="请输入经营计划"
        />
      </el-form-item>
      <el-form-item label="特殊要求">
        <el-input
          v-model="formData.specialRequirements"
          type="textarea"
          :rows="2"
          placeholder="请输入特殊要求"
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
import { quickCreateIntention } from '@/api/merchant/workbench'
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
const loadingBrands = ref(false)
const merchantOptions = ref([])
const brandOptions = ref([])
const quickMerchantVisible = ref(false)

const handleMerchantCreated = (merchant) => {
  if (merchant) {
    merchantOptions.value.unshift(merchant)
    formData.value.merchantId = merchant.id
  }
}

const formData = ref({
  merchantId: null,
  brandId: null,
  signCompany: '',
  proposedRent: null,
  proposedArea: null,
  rentCalculation: 'FIXED',
  managementFee: null,
  commissionRate: null,
  guaranteedAmount: null,
  proposedStartDate: null,
  proposedEndDate: null,
  rentFreePeriod: 0,
  annualIncreaseRate: null,
  depositAmount: null,
  paymentMethod: 'MONTHLY',
  intentionDepositStatus: 'UNPAID',
  depositPaidAmount: null,
  businessPlan: '',
  specialRequirements: '',
  remark: ''
})

const rules = {
  merchantId: [{ required: true, message: '请选择商户', trigger: 'change' }],
  proposedRent: [{ required: true, message: '请输入拟议租金', trigger: 'blur' }],
  proposedStartDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  proposedEndDate: [{ required: true, message: '请选择结束日期', trigger: 'change' }]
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

const loadBrands = async () => {
  loadingBrands.value = true
  try {
    const { default: request } = await import('@/utils/request')
    const res = await request({ url: '/merchant/brand/list', method: 'get' })
    brandOptions.value = res.data || []
  } catch (e) {
    console.error('加载品牌列表失败:', e)
    brandOptions.value = []
  } finally {
    loadingBrands.value = false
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

    await quickCreateIntention({
      assetId: assetId.value,
      ...formData.value
    })

    ElMessage.success('创建意向成功')
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error('创建意向失败')
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    merchantId: null,
    brandId: null,
    signCompany: '',
    proposedRent: null,
    proposedArea: null,
    rentCalculation: 'FIXED',
    managementFee: null,
    commissionRate: null,
    guaranteedAmount: null,
    proposedStartDate: null,
    proposedEndDate: null,
    rentFreePeriod: 0,
    annualIncreaseRate: null,
    depositAmount: null,
    paymentMethod: 'MONTHLY',
    intentionDepositStatus: 'UNPAID',
    depositPaidAmount: null,
    businessPlan: '',
    specialRequirements: '',
    remark: ''
  }
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
    loadMerchants()
    loadBrands()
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

.form-section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding: 8px 0;
  margin: 12px 0 8px;
  border-bottom: 1px solid #ebeef5;

  &:first-child {
    margin-top: 0;
  }
}
</style>
