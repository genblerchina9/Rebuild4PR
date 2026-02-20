<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? t('asset.sharedSpace.editTitle') : t('asset.sharedSpace.addTitle')"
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
          <el-form-item :label="t('asset.sharedSpace.code')" prop="spaceCode">
            <el-input v-model="formData.spaceCode" :placeholder="t('asset.sharedSpace.codePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.sharedSpace.name')" prop="spaceName">
            <el-input v-model="formData.spaceName" :placeholder="t('asset.sharedSpace.namePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.sharedSpace.type')" prop="spaceType">
            <el-select v-model="formData.spaceType" :placeholder="t('asset.sharedSpace.typePlaceholder')" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in spaceTypes"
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
              <el-option :label="t('asset.sharedSpace.statusAvailable')" value="AVAILABLE" />
              <el-option :label="t('asset.sharedSpace.statusReserved')" value="RESERVED" />
              <el-option :label="t('asset.sharedSpace.statusMaintenance')" value="MAINTENANCE" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.sharedSpace.areaUnit')" prop="area">
            <el-input-number v-model="formData.area" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.sharedSpace.capacityUnit')" prop="capacity">
            <el-input-number v-model="formData.capacity" :min="0" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('asset.sharedSpace.dailyFee')" prop="dailyFee">
            <el-input-number v-model="formData.dailyFee" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.sharedSpace.availableTime')" prop="availableTime">
            <el-input v-model="formData.availableTime" :placeholder="t('asset.sharedSpace.availableTimePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('asset.sharedSpace.usageRestrictions')" prop="usageRestrictions">
        <el-input
          v-model="formData.usageRestrictions"
          type="textarea"
          :rows="2"
          :placeholder="t('asset.sharedSpace.usagePlaceholder')"
        />
      </el-form-item>

      <el-form-item :label="t('common.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="2"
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

<script setup name="SharedSpaceForm">
import { ref, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import {
  getSharedSpaceById,
  createSharedSpace,
  updateSharedSpace,
  checkSharedSpaceCodeExists
} from '@/api/asset/sharedSpace'
import { SHARED_SPACE_TYPES } from '@/config/assetTypes'

const { t } = useI18n()
const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)

let currentBuildingId = null
let currentFloorId = null
let initialPosition = null

const spaceTypes = Object.values(SHARED_SPACE_TYPES)

const defaultFormData = {
  id: null,
  spaceCode: '',
  spaceName: '',
  buildingId: null,
  floorId: null,
  spaceType: 'ACTIVITY',
  area: 0,
  capacity: 0,
  availableTime: '',
  usageRestrictions: '',
  dailyFee: 0,
  status: 'AVAILABLE',
  position: '',
  remark: ''
}

const formData = reactive({ ...defaultFormData })

// 编码重复校验
const validateCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error(t('asset.sharedSpace.codeRequired')))
    return
  }
  try {
    const res = await checkSharedSpaceCodeExists({
      spaceCode: value,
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
  spaceCode: [
    { required: true, message: t('asset.sharedSpace.codeRequired'), trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  spaceName: [
    { required: true, message: t('asset.sharedSpace.nameRequired'), trigger: 'blur' }
  ],
  spaceType: [
    { required: true, message: t('asset.sharedSpace.typeRequired'), trigger: 'change' }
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
    formData.spaceCode = `SS${Date.now()}`
  }

  dialogVisible.value = true
}

async function loadData(id) {
  try {
    const res = await getSharedSpaceById(id)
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
      res = await updateSharedSpace(submitData)
    } else {
      res = await createSharedSpace(submitData)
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
