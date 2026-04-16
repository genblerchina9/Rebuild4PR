<template>
  <el-dialog
    :title="isEdit ? t('asset.advertising.editTitle') : t('asset.advertising.addTitle')"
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

      <el-row :gutter="20">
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
          <el-form-item :label="t('asset.advertising.managementDept')" prop="deptId">
            <el-tree-select
              v-model="formData.deptId"
              :data="deptTreeOptions"
              :props="{ value: 'id', label: 'deptName', children: 'children' }"
              :placeholder="t('asset.advertising.managementDeptPlaceholder')"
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
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.area')" prop="area">
            <el-input v-model="formData.area" :placeholder="t('asset.advertising.areaPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.widthMeter')" prop="width">
            <el-input v-model="formData.width" :placeholder="t('asset.advertising.widthPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.heightMeter')" prop="height">
            <el-input v-model="formData.height" :placeholder="t('asset.advertising.heightPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.advertising.rentableArea')" prop="rentableArea">
            <el-input v-model="formData.rentableArea" :placeholder="t('asset.advertising.rentableAreaPlaceholder')" />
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

const advertisingTypes = Object.values(ADVERTISING_TYPES)
const displayTypes = Object.values(DISPLAY_TYPES)

const defaultFormData = {
  id: null,
  advertisingCode: '',
  advertisingName: '',
  buildingId: null,
  floorId: null,
  deptId: null,
  advertisingType: 'INDOOR',
  displayType: 'STATIC',
  width: null,
  height: null,
  area: null,
  rentableArea: null,
  monthlyFee: null,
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
  area: [
    { required: true, message: t('asset.advertising.areaRequired'), trigger: 'blur' }
  ],
  rentableArea: [
    { required: true, message: t('asset.advertising.rentableAreaRequired'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('asset.form.statusRequired'), trigger: 'change' }
  ],
  deptId: [
    { required: true, message: t('asset.advertising.managementDeptRequired'), trigger: 'change' }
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
