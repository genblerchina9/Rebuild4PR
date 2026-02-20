<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? t('asset.warehouse.editTitle') : t('asset.warehouse.addTitle')"
    width="650px"
    destroy-on-close
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="120px"
      @submit.prevent
    >
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.code')" prop="warehouseCode">
            <el-input v-model="formData.warehouseCode" :placeholder="t('asset.warehouse.codePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.name')" prop="warehouseName">
            <el-input v-model="formData.warehouseName" :placeholder="t('asset.warehouse.namePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.storageType')" prop="storageType">
            <el-select v-model="formData.storageType" :placeholder="t('asset.warehouse.typePlaceholder')" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in storageTypes"
                :key="item.value"
                :label="t(item.label)"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-select v-model="formData.status" :placeholder="t('asset.form.statusPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('asset.warehouse.statusAvailable')" value="AVAILABLE" />
              <el-option :label="t('asset.warehouse.statusRented')" value="RENTED" />
              <el-option :label="t('asset.warehouse.statusMaintenance')" value="MAINTENANCE" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.totalArea')" prop="totalArea">
            <el-input-number v-model="formData.totalArea" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.rentableArea')" prop="rentableArea">
            <el-input-number v-model="formData.rentableArea" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.heightMeter')" prop="height">
            <el-input-number v-model="formData.height" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.loadCapacity')" prop="loadCapacity">
            <el-input-number v-model="formData.loadCapacity" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.monthlyFeePerSqm')" prop="monthlyFeePerSqm">
            <el-input-number v-model="formData.monthlyFeePerSqm" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.facilities')">
            <el-checkbox v-model="hasVentilation">{{ t('asset.warehouse.ventilation') }}</el-checkbox>
            <el-checkbox v-model="hasFireProtection">{{ t('asset.warehouse.fireProtection') }}</el-checkbox>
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

<script setup name="WarehouseForm">
import { ref, reactive, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import {
  getWarehouseById,
  createWarehouse,
  updateWarehouse,
  checkWarehouseCodeExists
} from '@/api/asset/warehouse'
import { STORAGE_TYPES } from '@/config/assetTypes'

const { t } = useI18n()
const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)

let currentBuildingId = null
let currentFloorId = null
let initialPosition = null

const storageTypes = Object.values(STORAGE_TYPES)

const defaultFormData = {
  id: null,
  warehouseCode: '',
  warehouseName: '',
  buildingId: null,
  floorId: null,
  storageType: 'NORMAL',
  totalArea: 0,
  rentableArea: 0,
  height: 0,
  loadCapacity: 0,
  hasVentilation: 0,
  hasFireProtection: 1,
  monthlyFeePerSqm: 0,
  status: 'AVAILABLE',
  position: '',
  remark: ''
}

const formData = reactive({ ...defaultFormData })

// 设施复选框
const hasVentilation = computed({
  get: () => formData.hasVentilation === 1,
  set: (val) => { formData.hasVentilation = val ? 1 : 0 }
})

const hasFireProtection = computed({
  get: () => formData.hasFireProtection === 1,
  set: (val) => { formData.hasFireProtection = val ? 1 : 0 }
})

// 编码重复校验
const validateCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error(t('asset.warehouse.codeRequired')))
    return
  }
  try {
    const res = await checkWarehouseCodeExists({
      warehouseCode: value,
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
  warehouseCode: [
    { required: true, message: t('asset.warehouse.codeRequired'), trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  warehouseName: [
    { required: true, message: t('asset.warehouse.nameRequired'), trigger: 'blur' }
  ],
  storageType: [
    { required: true, message: t('asset.warehouse.typeRequired'), trigger: 'change' }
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
    formData.warehouseCode = `WH${Date.now()}`
  }

  dialogVisible.value = true
}

async function loadData(id) {
  try {
    const res = await getWarehouseById(id)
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
      res = await updateWarehouse(submitData)
    } else {
      res = await createWarehouse(submitData)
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
