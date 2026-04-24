<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.quickMerchantTitle')"
    width="800px"
    append-to-body
    destroy-on-close
    top="5vh"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-tabs v-model="activeTab">
        <!-- 基本信息 -->
        <el-tab-pane :label="t('merchant.info.tabBasic')" name="basic">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.merchantName')" prop="merchantName">
                <el-input v-model="formData.merchantName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.merchantName')" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.merchantCode')">
                <el-input :placeholder="t('merchant.info.autoGenerateCode')" disabled />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.merchantLevel')" prop="merchantLevel">
                <el-select v-model="formData.merchantLevel" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.merchantLevel')" style="width: 100%" :teleported="false">
                  <el-option
                    v-for="dict in merchantLevelOptions"
                    :key="dict.value"
                    :label="dict.label"
                    :value="dict.value"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.industry')" prop="industryId">
                <el-select v-model="formData.industryId" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                  <el-option
                    v-for="item in industryOptions"
                    :key="item.id"
                    :label="item.name"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.contactPerson')" prop="contactPerson">
                <el-input v-model="formData.contactPerson" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.contactPerson')" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.contactPhone')" prop="contactPhone">
                <el-input v-model="formData.contactPhone" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.contactPhone')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.contactEmail')" prop="contactEmail">
                <el-input v-model="formData.contactEmail" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.contactEmail')" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.foundingYear')" prop="foundingYear">
                <el-input-number v-model="formData.foundingYear" :min="1900" :max="2100" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('merchant.info.headquarters')" prop="headquarters">
                <el-input v-model="formData.headquarters" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.headquarters')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('merchant.info.website')" prop="website">
                <el-input v-model="formData.website" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.website')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('merchant.info.merchantDescription')" prop="merchantDescription">
                <el-input v-model="formData.merchantDescription" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.merchantDescription')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.preferredMerchant')" prop="isPreferred">
                <el-switch v-model="formData.isPreferred" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.alternativeMerchant')" prop="isAlternative">
                <el-switch v-model="formData.isAlternative" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.sortOrder')" prop="sortOrder">
                <el-input-number v-model="formData.sortOrder" :min="0" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('common.status')" prop="status">
                <el-radio-group v-model="formData.status">
                  <el-radio :value="1">{{ t('common.enable') }}</el-radio>
                  <el-radio :value="0">{{ t('common.disable') }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('common.remark')" prop="remark">
                <el-input v-model="formData.remark" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('common.remark')" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- 企业信息 -->
        <el-tab-pane :label="t('merchant.info.tabEnterprise')" name="enterprise">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.merchantType')" prop="merchantType">
                <el-select v-model="formData.merchantType" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.merchantType')" style="width: 100%" :teleported="false">
                  <el-option
                    v-for="item in merchantTypeOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.legalPerson')" prop="legalPerson">
                <el-input v-model="formData.legalPerson" :placeholder="t('merchant.info.legalPersonPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.businessLicense')" prop="businessLicense">
                <el-input v-model="formData.businessLicense" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.businessLicense')" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.registeredCapital')" prop="registeredCapital">
                <el-input-number v-model="formData.registeredCapital" :min="0" :precision="2" controls-position="right" :placeholder="t('merchant.info.registeredCapitalUnit')" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.establishedDate')" prop="establishedDate">
                <el-date-picker
                  v-model="formData.establishedDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.establishedDate')"
                  style="width: 100%"
                  :teleported="false"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('merchant.info.businessScope')" prop="businessScope">
                <el-input v-model="formData.businessScope" type="textarea" :rows="3" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.businessScope')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('merchant.info.registeredAddress')" prop="registeredAddress">
                <el-input v-model="formData.registeredAddress" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.registeredAddress')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('merchant.info.officeAddress')" prop="officeAddress">
                <el-input v-model="formData.officeAddress" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.officeAddress')" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- 财务信息 -->
        <el-tab-pane :label="t('merchant.info.tabFinance')" name="finance">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.bankName')" prop="bankName">
                <el-input v-model="formData.bankName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.bankName')" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.bankAccount')" prop="bankAccount">
                <el-input v-model="formData.bankAccount" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.bankAccount')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.accountName')" prop="accountName">
                <el-input v-model="formData.accountName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.accountName')" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.taxNumber')" prop="taxNumber">
                <el-input v-model="formData.taxNumber" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.taxNumber')" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- 业务信息 -->
        <el-tab-pane :label="t('merchant.info.tabBusiness')" name="business">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.merchantStatus')" prop="merchantStatus">
                <el-select v-model="formData.merchantStatus" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.merchantStatus')" style="width: 100%" :teleported="false">
                  <el-option
                    v-for="item in merchantStatusOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.info.creditRating')" prop="creditRating">
                <el-select v-model="formData.creditRating" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.creditRating')" style="width: 100%" :teleported="false" clearable>
                  <el-option label="AAA" value="AAA" />
                  <el-option label="AA" value="AA" />
                  <el-option label="A" value="A" />
                  <el-option label="BBB" value="BBB" />
                  <el-option label="BB" value="BB" />
                  <el-option label="B" value="B" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item :label="t('merchant.info.cooperationHistory')" prop="cooperationHistory">
                <el-input v-model="formData.cooperationHistory" type="textarea" :rows="3" :placeholder="t('merchant.info.cooperationHistoryPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- 开票信息 -->
        <el-tab-pane label="开票信息" name="invoice">
          <InvoiceInfoTab :merchant-id="null" />
        </el-tab-pane>
      </el-tabs>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { createMerchant } from '@/api/merchant/info'
import { getActiveBusinessTypes } from '@/api/system/businessType'
import { ElMessage } from 'element-plus'
import InvoiceInfoTab from '@/views/merchant/info/components/InvoiceInfoTab.vue'

const { t } = useI18n()

const props = defineProps({
  modelValue: Boolean
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)
const activeTab = ref('basic')

const merchantLevelOptions = computed(() => [
  { value: 'INTERNATIONAL', label: t('merchant.info.levelInternational') },
  { value: 'NATIONAL', label: t('merchant.info.levelNational') },
  { value: 'ORDINARY', label: t('merchant.info.levelOrdinary') }
])

const merchantTypeOptions = computed(() => [
  { value: 'COMPANY', label: t('merchant.info.typeCompany') },
  { value: 'INDIVIDUAL', label: t('merchant.info.typeIndividual') },
  { value: 'FRANCHISE', label: t('merchant.info.typeFranchise') }
])

const merchantStatusOptions = computed(() => [
  { label: t('merchant.info.statusPotential'), value: 'POTENTIAL' },
  { label: t('merchant.info.statusIntention'), value: 'INTENTION' },
  { label: t('merchant.info.statusSigned'), value: 'SIGNED' }
])

const industryOptions = ref([])
const loadIndustries = async () => {
  try {
    const res = await getActiveBusinessTypes()
    industryOptions.value = (res.data || []).map(item => ({ id: item.id, name: item.typeName }))
  } catch (e) {
    industryOptions.value = []
  }
}
loadIndustries()

const initForm = () => ({
  merchantName: '',
  merchantLevel: 'ORDINARY',
  industryId: null,
  contactPerson: '',
  contactPhone: '',
  contactEmail: '',
  foundingYear: null,
  headquarters: '',
  merchantDescription: '',
  website: '',
  isPreferred: 0,
  isAlternative: 0,
  sortOrder: 0,
  status: 1,
  remark: '',
  merchantType: 'COMPANY',
  legalPerson: '',
  businessLicense: '',
  registeredCapital: null,
  establishedDate: null,
  businessScope: '',
  registeredAddress: '',
  officeAddress: '',
  bankName: '',
  bankAccount: '',
  taxNumber: '',
  accountName: '',
  merchantStatus: 'POTENTIAL',
  creditRating: 'A',
  cooperationHistory: ''
})

const formData = ref(initForm())

const rules = {
  merchantName: [
    { required: true, whitespace: true, message: () => t('merchant.info.merchantNameRequired'), trigger: 'blur' }
  ],
  merchantLevel: [{ required: true, message: () => t('merchant.info.merchantLevelRequired'), trigger: 'change' }],
  industryId: [{ required: true, message: () => t('merchant.info.industryRequired'), trigger: 'change' }],
  contactPhone: [{ pattern: /^1[3-9]\d{9}$/, message: () => t('merchant.info.phoneInvalid'), trigger: 'blur' }],
  contactEmail: [{ type: 'email', message: () => t('merchant.info.emailInvalid'), trigger: 'blur' }]
}

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    const res = await createMerchant(formData.value)
    ElMessage({ type: 'success', message: t('merchant.dialogs.merchantCreated'), zIndex: 10000 })
    emit('success', res.data)
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage({ type: 'error', message: t('merchant.dialogs.merchantCreateFailed'), zIndex: 10000 })
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = initForm()
  formRef.value?.clearValidate()
  activeTab.value = 'basic'
}

watch(visible, (val) => {
  if (val) {
    resetForm()
  }
})
</script>
