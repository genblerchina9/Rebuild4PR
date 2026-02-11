<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑仓库' : '新增仓库'"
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
          <el-form-item label="仓库编码" prop="warehouseCode">
            <el-input v-model="formData.warehouseCode" placeholder="请输入仓库编码" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="仓库名称" prop="warehouseName">
            <el-input v-model="formData.warehouseName" placeholder="请输入仓库名称" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="存储类型" prop="storageType">
            <el-select v-model="formData.storageType" placeholder="请选择存储类型" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in storageTypes"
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
          <el-form-item label="总面积(㎡)" prop="totalArea">
            <el-input-number v-model="formData.totalArea" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="可租面积(㎡)" prop="rentableArea">
            <el-input-number v-model="formData.rentableArea" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="层高(米)" prop="height">
            <el-input-number v-model="formData.height" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="载重(吨)" prop="loadCapacity">
            <el-input-number v-model="formData.loadCapacity" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="月租金(元/㎡)" prop="monthlyFeePerSqm">
            <el-input-number v-model="formData.monthlyFeePerSqm" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="设施配置">
            <el-checkbox v-model="hasVentilation">通风</el-checkbox>
            <el-checkbox v-model="hasFireProtection">消防</el-checkbox>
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

<script setup name="WarehouseForm">
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getWarehouseById,
  createWarehouse,
  updateWarehouse,
  checkWarehouseCodeExists
} from '@/api/asset/warehouse'
import { STORAGE_TYPES } from '@/config/assetTypes'

const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)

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
  storageType: 'NORMAL',
  totalArea: 0,
  rentableArea: 0,
  height: 0,
  loadCapacity: 0,
  hasVentilation: 0,
  hasFireProtection: 1,
  monthlyFeePerSqm: 0,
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
    callback(new Error('请输入仓库编码'))
    return
  }
  try {
    const res = await checkWarehouseCodeExists({
      warehouseCode: value,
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
  warehouseCode: [
    { required: true, message: '请输入仓库编码', trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  warehouseName: [
    { required: true, message: '请输入仓库名称', trigger: 'blur' }
  ],
  storageType: [
    { required: true, message: '请选择存储类型', trigger: 'change' }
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
      res = await updateWarehouse(submitData)
    } else {
      res = await createWarehouse(submitData)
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
