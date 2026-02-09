<template>
  <el-dialog
    v-model="visible"
    title="快速新建商户"
    width="700px"
    append-to-body
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="商户名称" prop="merchantName">
            <el-input v-model="formData.merchantName" placeholder="请输入商户名称" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="商户编码" prop="merchantCode">
            <el-input v-model="formData.merchantCode" placeholder="请输入商户编码" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="商户等级" prop="merchantLevel">
            <el-select v-model="formData.merchantLevel" placeholder="请选择" style="width: 100%" :teleported="false">
              <el-option label="国际品牌" value="INTERNATIONAL" />
              <el-option label="全国品牌" value="NATIONAL" />
              <el-option label="普通商户" value="ORDINARY" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="所属行业" prop="industryId">
            <el-select v-model="formData.industryId" placeholder="请选择" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in industryOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="联系人">
            <el-input v-model="formData.contactPerson" placeholder="请输入联系人" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="formData.contactPhone" placeholder="请输入联系电话" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="联系邮箱" prop="contactEmail">
            <el-input v-model="formData.contactEmail" placeholder="请输入邮箱" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="成立年份">
            <el-input-number
              v-model="formData.foundingYear"
              :min="1900"
              :max="2100"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="总部地址">
            <el-input v-model="formData.headquarters" placeholder="请输入总部地址" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="商户简介">
            <el-input
              v-model="formData.merchantDescription"
              type="textarea"
              :rows="2"
              placeholder="请输入商户简介"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="官方网站">
            <el-input v-model="formData.website" placeholder="请输入官方网站" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="优选商户">
            <el-switch v-model="formData.isPreferred" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="备选商户">
            <el-switch v-model="formData.isAlternative" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="备注">
            <el-input
              v-model="formData.remark"
              type="textarea"
              :rows="2"
              placeholder="请输入备注"
            />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        确定
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { createMerchant } from '@/api/merchant/info'
import { ElMessage } from 'element-plus'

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

const industryOptions = ref([
  { id: 1, name: '餐饮' },
  { id: 2, name: '零售' },
  { id: 3, name: '娱乐' },
  { id: 4, name: '服务' },
  { id: 5, name: '儿童' },
  { id: 6, name: '其他' }
])

const formData = ref({
  merchantName: '',
  merchantCode: '',
  merchantLevel: null,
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
  remark: ''
})

const rules = {
  merchantName: [{ required: true, message: '商户名称不能为空', trigger: 'blur' }],
  merchantCode: [{ required: true, message: '商户编码不能为空', trigger: 'blur' }],
  merchantLevel: [{ required: true, message: '商户等级不能为空', trigger: 'change' }],
  industryId: [{ required: true, message: '所属行业不能为空', trigger: 'change' }],
  contactPhone: [{ pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号码', trigger: 'blur' }],
  contactEmail: [{ type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }]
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
    ElMessage.success('商户创建成功')
    emit('success', res.data)
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error('创建商户失败')
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    merchantName: '',
    merchantCode: '',
    merchantLevel: null,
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
    remark: ''
  }
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
  }
})
</script>
