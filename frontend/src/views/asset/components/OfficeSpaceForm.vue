<template>
  <el-dialog
    :title="isEdit ? t('asset.officeSpace.editTitle') : t('asset.officeSpace.addTitle')"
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
          <el-form-item :label="t('asset.officeSpace.code')" prop="officeCode">
            <el-input v-model="formData.officeCode" :placeholder="t('asset.officeSpace.codePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.officeSpace.name')" prop="officeName">
            <el-input v-model="formData.officeName" :placeholder="t('asset.officeSpace.namePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.officeSpace.type')" prop="officeType">
            <el-select v-model="formData.officeType" :placeholder="t('asset.officeSpace.typePlaceholder')" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in officeSpaceTypes"
                :key="item.value"
                :label="t(item.label)"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.officeSpace.managementDept')" prop="deptId">
            <el-tree-select
              v-model="formData.deptId"
              :data="deptTreeOptions"
              :props="{ value: 'id', label: 'deptName', children: 'children' }"
              :placeholder="t('asset.officeSpace.managementDeptPlaceholder')"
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
          <el-form-item :label="t('asset.officeSpace.area')" prop="area">
            <el-input v-model="formData.area" :placeholder="t('asset.officeSpace.areaPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.officeSpace.rentableArea')" prop="rentableArea">
            <el-input v-model="formData.rentableArea" :placeholder="t('asset.officeSpace.rentableAreaPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item :label="t('asset.officeSpace.standardRent')" prop="standardRent">
            <el-input v-model="formData.standardRent" :placeholder="t('asset.officeSpace.rentPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('asset.officeSpace.minRent')" prop="minRent">
            <el-input v-model="formData.minRent" :placeholder="t('asset.officeSpace.rentPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item :label="t('asset.officeSpace.managementFee')" prop="managementFee">
            <el-input v-model="formData.managementFee" :placeholder="t('asset.officeSpace.feePlaceholder')" />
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

<script setup name="OfficeSpaceForm">
import { ref, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import {
  getOfficeSpaceById,
  createOfficeSpace,
  updateOfficeSpace,
  checkOfficeSpaceCodeExists
} from '@/api/asset/officeSpace'
import { OFFICE_SPACE_TYPES } from '@/config/assetTypes'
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

const officeSpaceTypes = Object.values(OFFICE_SPACE_TYPES)

const defaultFormData = {
  id: null,
  officeCode: '',
  officeName: '',
  buildingId: null,
  floorId: null,
  deptId: null,
  officeType: 'STANDARD',
  area: null,
  rentableArea: null,
  standardRent: null,
  minRent: null,
  managementFee: null,
  status: 'AVAILABLE',
  position: '',
  remark: ''
}

const formData = reactive({ ...defaultFormData })

const validateCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error(t('asset.officeSpace.codeRequired')))
    return
  }
  try {
    const res = await checkOfficeSpaceCodeExists({
      officeCode: value,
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
  officeCode: [
    { required: true, message: t('asset.officeSpace.codeRequired'), trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  officeName: [
    { required: true, message: t('asset.officeSpace.nameRequired'), trigger: 'blur' }
  ],
  officeType: [
    { required: true, message: t('asset.officeSpace.typeRequired'), trigger: 'change' }
  ],
  area: [
    { required: true, message: t('asset.officeSpace.areaRequired'), trigger: 'blur' }
  ],
  rentableArea: [
    { required: true, message: t('asset.officeSpace.rentableAreaRequired'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('asset.form.statusRequired'), trigger: 'change' }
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
    formData.officeCode = `OF${Date.now()}`
  }

  dialogVisible.value = true
}

async function loadData(id) {
  try {
    const res = await getOfficeSpaceById(id)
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
      res = await updateOfficeSpace(submitData)
    } else {
      res = await createOfficeSpace(submitData)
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
