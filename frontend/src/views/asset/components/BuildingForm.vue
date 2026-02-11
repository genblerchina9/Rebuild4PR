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
          <el-form-item label="建筑物名称" prop="buildingName">
            <el-input v-model="formData.buildingName" placeholder="请输入建筑物名称" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="建筑物编码" prop="buildingCode">
            <el-input v-model="formData.buildingCode" placeholder="请输入建筑物编码" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="建筑物类型" prop="buildingType">
            <el-select v-model="formData.buildingType" placeholder="请选择建筑物类型" style="width: 100%" :teleported="false">
              <el-option label="商场" value="MALL" />
              <el-option label="写字楼" value="OFFICE" />
              <el-option label="住宅" value="RESIDENTIAL" />
              <el-option label="酒店" value="HOTEL" />
              <el-option label="其他" value="OTHER" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="楼层数" prop="floorCount">
            <el-input-number v-model="formData.floorCount" :min="0" :max="200" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="总面积(㎡)" prop="totalArea">
            <el-input-number v-model="formData.totalArea" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="建造年份" prop="constructionYear">
            <el-date-picker
              v-model="formData.constructionYear"
              type="year"
              placeholder="选择年份"
              value-format="YYYY"
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="结构类型" prop="structureType">
            <el-input v-model="formData.structureType" placeholder="请输入结构类型" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="显示排序" prop="sortOrder">
            <el-input-number v-model="formData.sortOrder" :min="0" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item label="地址" prop="address">
            <el-input v-model="formData.address" type="textarea" :rows="2" placeholder="请输入地址" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item label="备注" prop="remark">
            <el-input v-model="formData.remark" type="textarea" :rows="2" placeholder="请输入备注" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup name="BuildingForm">
import { ref, computed } from 'vue'
import { getBuildingById, createBuilding, updateBuilding } from '@/api/asset/building'

const emit = defineEmits(['success'])

const formRef = ref(null)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const buildingId = ref(null)

const dialogTitle = computed(() => buildingId.value ? '编辑建筑物' : '新增建筑物')

const formData = ref({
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
    { required: true, message: '建筑物名称不能为空', trigger: 'blur' }
  ],
  buildingCode: [
    { required: true, message: '建筑物编码不能为空', trigger: 'blur' }
  ],
  buildingType: [
    { required: true, message: '建筑物类型不能为空', trigger: 'change' }
  ],
  floorCount: [
    { required: true, message: '楼层数不能为空', trigger: 'blur' }
  ],
  totalArea: [
    { required: true, message: '总面积不能为空', trigger: 'blur' }
  ]
}

// 打开对话框
function open(id) {
  buildingId.value = id
  dialogVisible.value = true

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
