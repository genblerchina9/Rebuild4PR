<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑广告位' : '新增广告位'"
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
          <el-form-item label="广告位编码" prop="advertisingCode">
            <el-input v-model="formData.advertisingCode" placeholder="请输入广告位编码" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="广告位名称" prop="advertisingName">
            <el-input v-model="formData.advertisingName" placeholder="请输入广告位名称" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="广告位类型" prop="advertisingType">
            <el-select v-model="formData.advertisingType" placeholder="请选择广告位类型" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in advertisingTypes"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="展示形式" prop="displayType">
            <el-select v-model="formData.displayType" placeholder="请选择展示形式" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in displayTypes"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="宽度(米)" prop="width">
            <el-input-number v-model="formData.width" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="高度(米)" prop="height">
            <el-input-number v-model="formData.height" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="面积" prop="area">
            <el-input-number v-model="formData.area" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="月费用" prop="monthlyFee">
            <el-input-number v-model="formData.monthlyFee" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-select v-model="formData.status" placeholder="请选择状态" style="width: 100%" :teleported="false">
              <el-option label="可租" value="AVAILABLE" />
              <el-option label="已租" value="RENTED" />
              <el-option label="维修中" value="MAINTENANCE" />
              <el-option label="预留" value="RESERVED" />
            </el-select>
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

<script setup name="AdvertisingForm">
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getAdvertisingById,
  createAdvertising,
  updateAdvertising,
  checkAdvertisingCodeExists
} from '@/api/asset/advertising'
import { ADVERTISING_TYPES, DISPLAY_TYPES } from '@/config/assetTypes'

const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)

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
  advertisingType: 'INDOOR',
  displayType: 'STATIC',
  width: 0,
  height: 0,
  area: 0,
  monthlyFee: 0,
  status: 'AVAILABLE',
  position: '',
  remark: ''
}

const formData = reactive({ ...defaultFormData })

// 编码重复校验
const validateCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入广告位编码'))
    return
  }
  try {
    const res = await checkAdvertisingCodeExists({
      advertisingCode: value,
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
  advertisingCode: [
    { required: true, message: '请输入广告位编码', trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  advertisingName: [
    { required: true, message: '请输入广告位名称', trigger: 'blur' }
  ],
  advertisingType: [
    { required: true, message: '请选择广告位类型', trigger: 'change' }
  ],
  displayType: [
    { required: true, message: '请选择展示形式', trigger: 'change' }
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
    // 生成默认编码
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
      res = await updateAdvertising(submitData)
    } else {
      res = await createAdvertising(submitData)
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
