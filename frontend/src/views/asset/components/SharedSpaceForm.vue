<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑共享空间' : '新增共享空间'"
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
          <el-form-item label="空间编码" prop="spaceCode">
            <el-input v-model="formData.spaceCode" placeholder="请输入空间编码" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="空间名称" prop="spaceName">
            <el-input v-model="formData.spaceName" placeholder="请输入空间名称" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="空间类型" prop="spaceType">
            <el-select v-model="formData.spaceType" placeholder="请选择空间类型" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in spaceTypes"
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
              <el-option label="已预留" value="RESERVED" />
              <el-option label="维护中" value="MAINTENANCE" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="面积(㎡)" prop="area">
            <el-input-number v-model="formData.area" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="容量(人)" prop="capacity">
            <el-input-number v-model="formData.capacity" :min="0" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="日费用" prop="dailyFee">
            <el-input-number v-model="formData.dailyFee" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="可用时段" prop="availableTime">
            <el-input v-model="formData.availableTime" placeholder="如: 9:00-22:00" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="使用限制" prop="usageRestrictions">
        <el-input
          v-model="formData.usageRestrictions"
          type="textarea"
          :rows="2"
          placeholder="请输入使用限制说明"
        />
      </el-form-item>

      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="2"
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

<script setup name="SharedSpaceForm">
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getSharedSpaceById,
  createSharedSpace,
  updateSharedSpace,
  checkSharedSpaceCodeExists
} from '@/api/asset/sharedSpace'
import { SHARED_SPACE_TYPES } from '@/config/assetTypes'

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
    callback(new Error('请输入空间编码'))
    return
  }
  try {
    const res = await checkSharedSpaceCodeExists({
      spaceCode: value,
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
  spaceCode: [
    { required: true, message: '请输入空间编码', trigger: 'blur' },
    { validator: validateCode, trigger: 'blur' }
  ],
  spaceName: [
    { required: true, message: '请输入空间名称', trigger: 'blur' }
  ],
  spaceType: [
    { required: true, message: '请选择空间类型', trigger: 'change' }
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
      res = await updateSharedSpace(submitData)
    } else {
      res = await createSharedSpace(submitData)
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
