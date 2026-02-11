<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑车位' : '新增车位'"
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
          <el-form-item label="车位编码" prop="parkingCode">
            <el-input v-model="formData.parkingCode" placeholder="请输入车位编码" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="车位名称" prop="parkingName">
            <el-input v-model="formData.parkingName" placeholder="请输入车位名称" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="车位类型" prop="parkingType">
            <el-select v-model="formData.parkingType" placeholder="请选择车位类型" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in parkingTypes"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-select v-model="formData.status" placeholder="请选择状态" style="width: 100%" :teleported="false">
              <el-option label="可用" value="AVAILABLE" />
              <el-option label="已租" value="RENTED" />
              <el-option label="维护中" value="MAINTENANCE" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="停车区域" prop="parkingArea">
            <el-input v-model="formData.parkingArea" placeholder="请输入停车区域" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="区域编号" prop="section">
            <el-input v-model="formData.section" placeholder="请输入区域编号" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="月租金(元)" prop="monthlyFee">
            <el-input-number v-model="formData.monthlyFee" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          placeholder="请输入备注"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        确定
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup name="ParkingForm">
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getParkingById,
  createParking,
  updateParking,
  checkParkingCodeExists
} from '@/api/asset/parking'
import { PARKING_TYPES } from '@/config/assetTypes'

const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)

let currentBuildingId = null
let currentFloorId = null
let initialPosition = null

const parkingTypes = Object.values(PARKING_TYPES)

const defaultFormData = {
  id: null,
  parkingCode: '',
  parkingName: '',
  buildingId: null,
  floorId: null,
  parkingType: 'NORMAL',
  parkingArea: '',
  section: '',
  monthlyFee: 0,
  status: 'AVAILABLE',
  position: '',
  remark: ''
}

const formData = reactive({ ...defaultFormData })

// 编码重复校验
const validateCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入车位编码'))
    return
  }
  try {
    const res = await checkParkingCodeExists({
      parkingCode: value,
      excludeId: formData.id
    })
    if (res.code === 200 && res.data === false) {
      callback(new Error('该编码已存在，请使用其他编码'))
    } else {
      callback()
    }
  } catch (error) {
    callback()
  }
}

const rules = {
  parkingCode: [
    { required: true, message: '请输入车位编码', trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  parkingType: [
    { required: true, message: '请选择车位类型', trigger: 'change' }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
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
    formData.parkingCode = `PK${Date.now()}`
  }

  dialogVisible.value = true
}

async function loadData(id) {
  try {
    const res = await getParkingById(id)
    if (res.code === 200 && res.data) {
      Object.assign(formData, res.data)
    } else {
      throw new Error(res.message || '加载数据失败')
    }
  } catch (error) {
    ElMessage.error(error.message || '加载数据失败')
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
      res = await updateParking(submitData)
    } else {
      res = await createParking(submitData)
    }

    if (res.code === 200) {
      ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
      dialogVisible.value = false
      emit('success')
    } else {
      throw new Error(res.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

function handleClose() {
  resetForm()
}

defineExpose({ open })
</script>
