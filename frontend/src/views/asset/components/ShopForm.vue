<template>
  <el-dialog
    :title="dialogTitle"
    v-model="dialogVisible"
    width="700px"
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
          <el-form-item label="铺位名称" prop="shopName">
            <el-input v-model="formData.shopName" placeholder="请输入铺位名称" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="铺位编码" prop="shopCode">
            <el-input v-model="formData.shopCode" placeholder="请输入铺位编码" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="铺位类型" prop="shopType">
            <el-select v-model="formData.shopType" placeholder="请选择铺位类型" style="width: 100%" :teleported="false">
              <el-option label="零售" value="RETAIL" />
              <el-option label="餐饮" value="FOOD" />
              <el-option label="娱乐" value="ENTERTAINMENT" />
              <el-option label="服务" value="SERVICE" />
            </el-select>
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
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="面积(㎡)" prop="area">
            <el-input-number v-model="formData.area" :min="0" :precision="2" controls-position="right" style="width: 100%" />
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
          <el-form-item label="最低租金" prop="minRent">
            <el-input-number v-model="formData.minRent" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="标准租金" prop="standardRent">
            <el-input-number v-model="formData.standardRent" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="物业费" prop="managementFee">
            <el-input-number v-model="formData.managementFee" :min="0" :precision="2" controls-position="right" style="width: 100%" />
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
          <el-form-item label="位置描述" prop="position">
            <el-input v-model="formData.position" type="textarea" :rows="2" placeholder="请输入位置描述或坐标JSON" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item label="规划业态" prop="plannedBusiness">
            <el-input v-model="formData.plannedBusiness" placeholder="请输入规划业态" />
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

<script setup name="ShopForm">
import { ref, computed } from 'vue'
import { getShopById, createShop, updateShop, checkShopCodeExists } from '@/api/asset/shop'

const emit = defineEmits(['success'])

const formRef = ref(null)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const shopId = ref(null)
const buildingId = ref(null)
const floorId = ref(null)

const dialogTitle = computed(() => shopId.value ? '编辑铺位' : '新增铺位')

const formData = ref({
  buildingId: null,
  floorId: null,
  shopName: '',
  shopCode: '',
  shopType: 'RETAIL',
  area: null,
  rentableArea: null,
  minRent: null,
  standardRent: null,
  managementFee: null,
  status: 'AVAILABLE',
  position: '',
  plannedBusiness: '',
  sortOrder: 0,
  remark: ''
})

// 自定义编码重复校验
const validateShopCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error('铺位编码不能为空'))
    return
  }
  try {
    const res = await checkShopCodeExists({
      code: value,
      floorId: floorId.value,
      excludeId: shopId.value // 编辑时排除自身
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

const formRules = {
  shopName: [
    { required: true, message: '铺位名称不能为空', trigger: 'blur' }
  ],
  shopCode: [
    { required: true, message: '铺位编码不能为空', trigger: 'blur' },
    { validator: validateShopCode, trigger: 'blur' }
  ],
  shopType: [
    { required: true, message: '铺位类型不能为空', trigger: 'change' }
  ],
  area: [
    { required: true, message: '面积不能为空', trigger: 'blur' }
  ],
  status: [
    { required: true, message: '状态不能为空', trigger: 'change' }
  ]
}

// 打开对话框
function open(id, buildId, flId, position) {
  shopId.value = id
  buildingId.value = buildId
  floorId.value = flId
  dialogVisible.value = true

  if (id) {
    loadShopData(id)
  } else {
    resetForm()
    formData.value.buildingId = buildId
    formData.value.floorId = flId
    // 如果传入了位置信息（从画布绘制），则设置position字段
    if (position) {
      formData.value.position = JSON.stringify(position)
    }
    formData.value.shopCode = `SP${Date.now()}`
  }
}

// 加载铺位数据
function loadShopData(id) {
  getShopById(id).then(response => {
    formData.value = response.data
    buildingId.value = response.data.buildingId
    floorId.value = response.data.floorId
  })
}

// 重置表单
function resetForm() {
  formData.value = {
    buildingId: buildingId.value,
    floorId: floorId.value,
    shopName: '',
    shopCode: '',
    shopType: 'RETAIL',
    area: null,
    rentableArea: null,
    minRent: null,
    standardRent: null,
    managementFee: null,
    status: 'AVAILABLE',
    position: '',
    plannedBusiness: '',
    sortOrder: 0,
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

      const apiCall = shopId.value
        ? updateShop(formData.value)
        : createShop(formData.value)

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
