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
          <el-form-item label="楼层名称" prop="floorName">
            <el-input v-model="formData.floorName" placeholder="请输入楼层名称" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="楼层编码" prop="floorCode">
            <el-input v-model="formData.floorCode" placeholder="请输入楼层编码" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="楼层号" prop="floorNumber">
            <el-input-number v-model="formData.floorNumber" :min="-10" :max="200" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="显示排序" prop="sortOrder">
            <el-input-number v-model="formData.sortOrder" :min="0" controls-position="right" style="width: 100%" />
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
          <el-form-item label="可租面积(㎡)" prop="rentableArea">
            <el-input-number v-model="formData.rentableArea" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="主要业态" prop="mainBusinessType">
            <el-select v-model="formData.mainBusinessType" placeholder="请选择主要业态" style="width: 100%" :teleported="false">
              <el-option label="零售" value="RETAIL" />
              <el-option label="餐饮" value="FOOD" />
              <el-option label="娱乐" value="ENTERTAINMENT" />
              <el-option label="服务" value="SERVICE" />
              <el-option label="综合" value="MIXED" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio :label="1">启用</el-radio>
              <el-radio :label="0">停用</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item label="备注" prop="remark">
            <el-input v-model="formData.remark" type="textarea" :rows="3" placeholder="请输入备注" />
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

<script setup name="FloorForm">
import { ref, computed } from 'vue'
import { getFloorById, createFloor, updateFloor } from '@/api/asset/floor'

const emit = defineEmits(['success'])

const formRef = ref(null)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const floorId = ref(null)
const buildingId = ref(null)

const dialogTitle = computed(() => floorId.value ? '编辑楼层' : '新增楼层')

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
    { required: true, message: '楼层名称不能为空', trigger: 'blur' }
  ],
  floorCode: [
    { required: true, message: '楼层编码不能为空', trigger: 'blur' }
  ],
  floorNumber: [
    { required: true, message: '楼层号不能为空', trigger: 'blur' }
  ],
  totalArea: [
    { required: true, message: '总面积不能为空', trigger: 'blur' }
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
