<template>
  <el-dialog
    :title="isEdit ? t('asset.warehouse.editTitle') : t('asset.warehouse.addTitle')"
    v-model="dialogVisible"
    width="700px"
    :close-on-click-modal="false"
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
      <el-row :gutter="20">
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

      <el-row :gutter="20">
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
          <el-form-item :label="t('asset.warehouse.managementDept')" prop="deptId">
            <el-tree-select
              v-model="formData.deptId"
              :data="deptTreeOptions"
              :props="{ value: 'id', label: 'deptName', children: 'children' }"
              :placeholder="t('asset.warehouse.managementDeptPlaceholder')"
              check-strictly
              clearable
              filterable
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.totalArea')" prop="totalArea">
            <el-input v-model="formData.totalArea" :placeholder="t('asset.warehouse.totalAreaPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.rentableArea')" prop="rentableArea">
            <el-input v-model="formData.rentableArea" :placeholder="t('asset.warehouse.rentableAreaPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.heightMeter')" prop="height">
            <el-input v-model="formData.height" :placeholder="t('asset.warehouse.heightPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.loadCapacity')" prop="loadCapacity">
            <el-input v-model="formData.loadCapacity" :placeholder="t('asset.warehouse.loadCapacityPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.monthlyFeePerSqm')" prop="monthlyFeePerSqm">
            <el-input v-model="formData.monthlyFeePerSqm" :placeholder="t('asset.warehouse.monthlyFeePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.warehouse.facilities')">
            <el-checkbox v-model="hasVentilation">{{ t('asset.warehouse.ventilation') }}</el-checkbox>
            <el-checkbox v-model="hasFireProtection">{{ t('asset.warehouse.fireProtection') }}</el-checkbox>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row>
        <el-col :span="24">
          <el-form-item :label="t('common.remark')" prop="remark">
            <el-input
              v-model="formData.remark"
              type="textarea"
              :rows="2"
              :placeholder="t('asset.form.remarkPlaceholder')"
            />
          </el-form-item>
        </el-col>
      </el-row>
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
import { getDeptTree } from '@/api/dept'
import { getBuildingById } from '@/api/asset/building'

const { t } = useI18n()
const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const deptTreeOptions = ref([])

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
  deptId: null,
  storageType: 'NORMAL',
  totalArea: null,
  rentableArea: null,
  height: null,
  loadCapacity: null,
  hasVentilation: 0,
  hasFireProtection: 1,
  monthlyFeePerSqm: null,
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
  totalArea: [
    { required: true, message: t('asset.warehouse.totalAreaRequired'), trigger: 'blur' }
  ],
  rentableArea: [
    { required: true, message: t('asset.warehouse.rentableAreaRequired'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('asset.form.statusRequired'), trigger: 'change' }
  ],
  deptId: [
    { required: true, message: t('asset.warehouse.managementDeptRequired'), trigger: 'change' }
  ]
}

async function loadDeptOptionsByBuilding(buildingId) {
  try {
    let orgId = null
    if (buildingId) {
      try {
        const bRes = await getBuildingById(buildingId)
        orgId = bRes.data?.primaryDeptId || bRes.data?.orgId || null
      } catch (e) {
        console.error('Failed to load building for dept filter:', e)
      }
    }
    const res = await getDeptTree(orgId)
    deptTreeOptions.value = res.data || []
  } catch (e) {
    console.error('Failed to load departments:', e)
  }
}

async function open(id, buildingId, floorId, position) {
  currentBuildingId = buildingId
  currentFloorId = floorId
  initialPosition = position

  resetForm()
  await loadDeptOptionsByBuilding(buildingId)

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
