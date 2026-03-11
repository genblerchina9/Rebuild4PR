<template>
  <el-dialog
    :title="dialogTitle"
    v-model="dialogVisible"
    width="600px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.floor.name')" prop="floorName">
            <el-input v-model="formData.floorName" :placeholder="t('asset.floor.namePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.floor.code')" prop="floorCode">
            <el-input v-model="formData.floorCode" :placeholder="t('asset.floor.codePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.floor.floorNumber')" prop="floorNumber">
            <el-input-number v-model="formData.floorNumber" :min="-10" :max="200" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.sort')" prop="sortOrder">
            <el-input-number v-model="formData.sortOrder" :min="0" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.floor.totalArea')" prop="totalArea">
            <el-input-number v-model="formData.totalArea" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.floor.rentableArea')" prop="rentableArea">
            <el-input-number v-model="formData.rentableArea" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.floor.mainBusinessType')" prop="mainBusinessType">
            <el-select v-model="formData.mainBusinessType" :placeholder="t('asset.floor.businessTypePlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('asset.floor.businessRetail')" value="RETAIL" />
              <el-option :label="t('asset.floor.businessFood')" value="FOOD" />
              <el-option :label="t('asset.floor.businessEntertainment')" value="ENTERTAINMENT" />
              <el-option :label="t('asset.floor.businessService')" value="SERVICE" />
              <el-option :label="t('asset.floor.businessMixed')" value="MIXED" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio :value="1">{{ t('asset.floor.statusEnabled') }}</el-radio>
              <el-radio :value="0">{{ t('asset.floor.statusDisabled') }}</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item :label="t('common.remark')" prop="remark">
            <el-input v-model="formData.remark" type="textarea" :rows="3" :placeholder="t('asset.form.remarkPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitLoading" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup name="FloorForm">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getFloorById, createFloor, updateFloor } from '@/api/asset/floor'

const { t } = useI18n()

const emit = defineEmits(['success'])

const formRef = ref(null)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const floorId = ref(null)
const buildingId = ref(null)

const dialogTitle = computed(() => floorId.value ? t('asset.floor.editTitle') : t('asset.floor.addTitle'))

const formData = ref({
  buildingId: null,
  floorName: '',
  floorCode: '',
  floorNumber: 1,
  totalArea: null,
  rentableArea: null,
  mainBusinessType: '',
  sortOrder: 0,
  status: 1,
  remark: ''
})

const formRules = {
  floorName: [
    { required: true, message: t('asset.floor.nameRequired'), trigger: 'blur' }
  ],
  floorCode: [
    { required: true, message: t('asset.floor.codeRequired'), trigger: 'blur' }
  ],
  floorNumber: [
    { required: true, message: t('asset.floor.floorNumberRequired'), trigger: 'blur' }
  ],
  totalArea: [
    { required: true, message: t('asset.floor.totalAreaRequired'), trigger: 'blur' }
  ]
}

// 打开对话框
function open(id, buildId) {
  floorId.value = id
  buildingId.value = buildId
  dialogVisible.value = true

  if (id) {
    loadFloorData(id)
  } else {
    resetForm()
    formData.value.buildingId = buildId
  }
}

// 加载楼层数据
function loadFloorData(id) {
  getFloorById(id).then(response => {
    formData.value = response.data
    buildingId.value = response.data.buildingId
  })
}

// 重置表单
function resetForm() {
  formData.value = {
    buildingId: buildingId.value,
    floorName: '',
    floorCode: '',
    floorNumber: 1,
    totalArea: null,
    rentableArea: null,
    mainBusinessType: '',
    sortOrder: 0,
    status: 1,
    remark: ''
  }
  formRef.value?.clearValidate()
}

// 关闭对话框
function handleClose() {
  dialogVisible.value = false
  resetForm()
}

// 提交表单
function handleSubmit() {
  formRef.value?.validate(valid => {
    if (valid) {
      submitLoading.value = true

      const apiCall = floorId.value
        ? updateFloor(formData.value)
        : createFloor(formData.value)

      apiCall.then(() => {
        emit('success')
        handleClose()
      }).finally(() => {
        submitLoading.value = false
      })
    }
  })
}

// 暴露方法
defineExpose({
  open
})
</script>
