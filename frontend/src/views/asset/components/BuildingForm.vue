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
          <el-form-item label="所属组织" prop="orgId">
            <el-select
              v-if="isHQUser"
              v-model="formData.orgId"
              placeholder="请选择所属组织"
              style="width: 100%"
              :teleported="false"
            >
              <el-option
                v-for="org in orgOptions"
                :key="org.id"
                :label="org.orgName"
                :value="org.id"
              />
            </el-select>
            <el-input
              v-else
              :model-value="userStore.orgName"
              disabled
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.building.name')" prop="buildingName">
            <el-input v-model="formData.buildingName" :placeholder="t('asset.building.namePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.building.code')" prop="buildingCode">
            <el-input v-model="formData.buildingCode" :placeholder="t('asset.building.codePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.building.type')" prop="buildingType">
            <el-select v-model="formData.buildingType" :placeholder="t('asset.building.typePlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('asset.building.typeMall')" value="MALL" />
              <el-option :label="t('asset.building.typeOffice')" value="OFFICE" />
              <el-option :label="t('asset.building.typeResidential')" value="RESIDENTIAL" />
              <el-option :label="t('asset.building.typeHotel')" value="HOTEL" />
              <el-option :label="t('asset.building.typeOther')" value="OTHER" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.building.floorCount')" prop="floorCount">
            <el-input-number v-model="formData.floorCount" :min="0" :max="200" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.building.totalArea')" prop="totalArea">
            <el-input-number v-model="formData.totalArea" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.building.constructionYear')" prop="constructionYear">
            <el-date-picker
              v-model="formData.constructionYear"
              type="year"
              :placeholder="t('asset.building.yearPlaceholder')"
              value-format="YYYY"
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.building.structureType')" prop="structureType">
            <el-input v-model="formData.structureType" :placeholder="t('asset.building.structurePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.sort')" prop="sortOrder">
            <el-input-number v-model="formData.sortOrder" :min="0" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item :label="t('common.address')" prop="address">
            <el-input v-model="formData.address" type="textarea" :rows="2" :placeholder="t('asset.form.addressPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item :label="t('common.remark')" prop="remark">
            <el-input v-model="formData.remark" type="textarea" :rows="2" :placeholder="t('asset.form.remarkPlaceholder')" />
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

<script setup name="BuildingForm">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getBuildingById, createBuilding, updateBuilding } from '@/api/asset/building'
import { useUserStore } from '@/stores/user'
import { getOrgsForSelect } from '@/api/organization'

const { t } = useI18n()

const emit = defineEmits(['success'])

const formRef = ref(null)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const buildingId = ref(null)
const userStore = useUserStore()
const orgOptions = ref([])
const isHQUser = computed(() => userStore.orgLevel === 1 || userStore.orgLevel === '1')

const dialogTitle = computed(() => buildingId.value ? t('asset.building.editTitle') : t('asset.building.addTitle'))

const formData = ref({
  orgId: null,
  buildingName: '',
  buildingCode: '',
  buildingType: 'MALL',
  totalArea: null,
  floorCount: null,
  address: '',
  constructionYear: '',
  structureType: '',
  sortOrder: 0,
  status: 1,
  remark: ''
})

const formRules = {
  buildingName: [
    { required: true, message: t('asset.building.nameRequired'), trigger: 'blur' }
  ],
  buildingCode: [
    { required: true, message: t('asset.building.codeRequired'), trigger: 'blur' }
  ],
  buildingType: [
    { required: true, message: t('asset.building.typeRequired'), trigger: 'change' }
  ],
  floorCount: [
    { required: true, message: t('asset.building.floorCountRequired'), trigger: 'blur' }
  ],
  totalArea: [
    { required: true, message: t('asset.building.totalAreaRequired'), trigger: 'blur' }
  ]
}

// 打开对话框
function open(id) {
  buildingId.value = id
  dialogVisible.value = true

  // 总部用户加载组织列表
  if (isHQUser.value && orgOptions.value.length === 0) {
    getOrgsForSelect().then(res => {
      orgOptions.value = res.data || []
    })
  }

  if (id) {
    loadBuildingData(id)
  } else {
    resetForm()
  }
}

// 加载建筑物数据
function loadBuildingData(id) {
  getBuildingById(id).then(response => {
    formData.value = response.data
  })
}

// 重置表单
function resetForm() {
  formData.value = {
    orgId: isHQUser.value ? null : userStore.orgId,
    buildingName: '',
    buildingCode: '',
    buildingType: 'MALL',
    totalArea: null,
    floorCount: null,
    address: '',
    constructionYear: '',
    structureType: '',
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

      const apiCall = buildingId.value
        ? updateBuilding(formData.value)
        : createBuilding(formData.value)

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
