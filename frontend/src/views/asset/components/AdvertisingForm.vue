<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? t('asset.advertising.editTitle') : t('asset.advertising.addTitle')"
    width="600px"
    destroy-on-close
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
      @submit.prevent
    >
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.code')" prop="advertisingCode">
            <el-input v-model="formData.advertisingCode" :placeholder="t('asset.advertising.codePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.name')" prop="advertisingName">
            <el-input v-model="formData.advertisingName" :placeholder="t('asset.advertising.namePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.type')" prop="advertisingType">
            <el-select v-model="formData.advertisingType" :placeholder="t('asset.advertising.typePlaceholder')" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in advertisingTypes"
                :key="item.value"
                :label="t(item.label)"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.displayType')" prop="displayType">
            <el-select v-model="formData.displayType" :placeholder="t('asset.advertising.displayTypePlaceholder')" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in displayTypes"
                :key="item.value"
                :label="t(item.label)"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item :label="t('asset.advertising.widthMeter')" prop="width">
            <el-input-number v-model="formData.width" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('asset.advertising.heightMeter')" prop="height">
            <el-input-number v-model="formData.height" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('common.area')" prop="area">
            <el-input-number v-model="formData.area" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.monthlyFee')" prop="monthlyFee">
            <el-input-number v-model="formData.monthlyFee" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-select v-model="formData.status" :placeholder="t('asset.form.statusPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('config.assetStatus.available')" value="AVAILABLE" />
              <el-option :label="t('config.assetStatus.rented')" value="RENTED" />
              <el-option :label="t('config.assetStatus.maintenance')" value="MAINTENANCE" />
              <el-option :label="t('config.assetStatus.reserved')" value="RESERVED" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('common.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('asset.form.remarkPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup name="AdvertisingForm">
import { ref, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import {
  getAdvertisingById,
  createAdvertising,
  updateAdvertising,
  checkAdvertisingCodeExists
} from '@/api/asset/advertising'
import { ADVERTISING_TYPES, DISPLAY_TYPES } from '@/config/assetTypes'

const { t } = useI18n()
const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)

let currentBuildingId = null
let currentFloorId = null
let initialPosition = null

const advertisingTypes = Object.values(ADVERTISING_TYPES)
const displayTypes = Object.values(DISPLAY_TYPES)

const defaultFormData = {
  id: null,
  advertisingCode: '',
  advertisingName: '',
  buildingId: null,
  floorId: null,
  advertisingType: 'INDOOR',
  displayType: 'STATIC',
  width: 0,
  height: 0,
  area: 0,
  monthlyFee: 0,
  status: 'AVAILABLE',
  position: '',
  remark: ''
}

const formData = reactive({ ...defaultFormData })

// 编码重复校验
const validateCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error(t('asset.advertising.codeRequired')))
    return
  }
  try {
    const res = await checkAdvertisingCodeExists({
      advertisingCode: value,
      excludeId: formData.id
    })
    if (res.code === 200 && res.data === false) {
      callback(new Error(t('asset.form.codeExists')))
    } else {
      callback()
    }
  } catch (error) {
    callback()
  }
}

const rules = {
  advertisingCode: [
    { required: true, message: t('asset.advertising.codeRequired'), trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  advertisingName: [
    { required: true, message: t('asset.advertising.nameRequired'), trigger: 'blur' }
  ],
  advertisingType: [
    { required: true, message: t('asset.advertising.typeRequired'), trigger: 'change' }
  ],
  displayType: [
    { required: true, message: t('asset.advertising.displayTypeRequired'), trigger: 'change' }
  ],
  status: [
    { required: true, message: t('asset.form.statusRequired'), trigger: 'change' }
  ]
}

async function open(id, buildingId, floorId, position) {
  currentBuildingId = buildingId
  currentFloorId = floorId
  initialPosition = position

  resetForm()

  if (id) {
    isEdit.value = true
    await loadData(id)
  } else {
    isEdit.value = false
    formData.buildingId = buildingId
    formData.floorId = floorId
    if (position) {
      formData.position = JSON.stringify(position)
    }
    // 生成默认编码
    formData.advertisingCode = `AD${Date.now()}`
  }

  dialogVisible.value = true
}

async function loadData(id) {
  try {
    const res = await getAdvertisingById(id)
    if (res.code === 200 && res.data) {
      Object.assign(formData, res.data)
    } else {
      throw new Error(res.message || t('asset.form.loadFailed'))
    }
  } catch (error) {
    ElMessage.error(error.message || t('asset.form.loadFailed'))
    dialogVisible.value = false
  }
}

function resetForm() {
  Object.assign(formData, defaultFormData)
  formRef.value?.resetFields()
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const submitData = {
      ...formData,
      buildingId: currentBuildingId,
      floorId: currentFloorId
    }

    let res
    if (isEdit.value) {
      res = await updateAdvertising(submitData)
    } else {
      res = await createAdvertising(submitData)
    }

    if (res.code === 200) {
      ElMessage.success(isEdit.value ? t('asset.form.updateSuccess') : t('asset.form.createSuccess'))
      dialogVisible.value = false
      emit('success')
    } else {
      throw new Error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    ElMessage.error(error.message || t('common.operationFailed'))
  } finally {
    submitting.value = false
  }
}

function handleClose() {
  resetForm()
}

defineExpose({ open })
</script>
