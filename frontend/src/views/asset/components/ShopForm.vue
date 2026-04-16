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
          <el-form-item :label="t('asset.shop.name')" prop="shopName">
            <el-input v-model="formData.shopName" :placeholder="t('asset.shop.namePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.shop.code')" prop="shopCode">
            <el-input v-model="formData.shopCode" :placeholder="t('asset.shop.codePlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.shop.type')" prop="shopType">
            <el-select v-model="formData.shopType" :placeholder="t('asset.shop.typePlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('asset.shop.typeRetail')" value="RETAIL" />
              <el-option :label="t('asset.shop.typeFood')" value="FOOD" />
              <el-option :label="t('asset.shop.typeEntertainment')" value="ENTERTAINMENT" />
              <el-option :label="t('asset.shop.typeService')" value="SERVICE" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.shop.managementDept')" prop="deptId">
            <el-tree-select
              v-model="formData.deptId"
              :data="deptTreeOptions"
              :props="{ value: 'id', label: 'deptName', children: 'children' }"
              :placeholder="t('asset.shop.managementDeptPlaceholder')"
              check-strictly
              clearable
              filterable
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('asset.shop.area')" prop="area">
            <el-input v-model="formData.area" :placeholder="t('asset.shop.areaPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('asset.shop.rentableArea')" prop="rentableArea">
            <el-input v-model="formData.rentableArea" :placeholder="t('asset.shop.rentableAreaPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-select v-model="formData.status" :placeholder="t('asset.form.statusPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('asset.shop.statusAvailable')" value="AVAILABLE" />
              <el-option :label="t('asset.shop.statusRented')" value="RENTED" />
              <el-option :label="t('asset.shop.statusMaintenance')" value="MAINTENANCE" />
              <el-option :label="t('asset.shop.statusReserved')" value="RESERVED" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.sort')" prop="sortOrder">
            <el-input v-model="formData.sortOrder" :placeholder="t('asset.shop.sortOrderPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item :label="t('asset.shop.position')" prop="position">
            <el-input v-model="formData.position" type="textarea" :rows="2" :placeholder="t('asset.shop.positionPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="24">
          <el-form-item :label="t('asset.shop.plannedBusiness')" prop="plannedBusiness">
            <el-input v-model="formData.plannedBusiness" :placeholder="t('asset.shop.plannedBusinessPlaceholder')" />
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

<script setup name="ShopForm">
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { getShopById, createShop, updateShop, checkShopCodeExists } from '@/api/asset/shop'
import { getDeptTree } from '@/api/dept'
import { getBuildingById } from '@/api/asset/building'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const emit = defineEmits(['success'])

const formRef = ref(null)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const shopId = ref(null)
const buildingId = ref(null)
const floorId = ref(null)

const dialogTitle = computed(() => shopId.value ? t('asset.shop.editTitle') : t('asset.shop.addTitle'))

// 部门树选项
const deptTreeOptions = ref([])

// 当前组织的部门ID（用于过滤）
const currentOrgId = ref(null)

async function loadDeptOptions(orgId) {
  try {
    const res = await getDeptTree(orgId)
    deptTreeOptions.value = res.data || []
  } catch (e) {
    console.error('Failed to load departments:', e)
  }
}

// 根据建筑物ID加载部门树（按组织过滤）
async function loadDeptOptionsByBuilding(buildId) {
  if (!buildId) {
    loadDeptOptions(null)
    return
  }
  try {
    const res = await getBuildingById(buildId)
    const building = res.data
    // 使用建筑物的所属组织ID（primaryDeptId）来过滤部门
    const orgId = building?.primaryDeptId || building?.orgId || null
    currentOrgId.value = orgId
    loadDeptOptions(orgId)
  } catch (e) {
    console.error('Failed to load building for dept filter:', e)
    loadDeptOptions(null)
  }
}

onMounted(() => {
  // 初始不加载，等open时再按building过滤加载
})

const formData = ref({
  buildingId: null,
  floorId: null,
  deptId: null,
  shopName: '',
  shopCode: '',
  shopType: 'RETAIL',
  area: null,
  rentableArea: null,
  status: 'AVAILABLE',
  position: '',
  plannedBusiness: '',
  sortOrder: 0,
  remark: ''
})

// 自定义编码重复校验
const validateShopCode = async (rule, value, callback) => {
  if (!value) {
    callback(new Error(t('asset.shop.codeRequired')))
    return
  }
  try {
    const res = await checkShopCodeExists({
      code: value,
      floorId: floorId.value,
      excludeId: shopId.value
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

const formRules = {
  shopName: [
    { required: true, message: t('asset.shop.nameRequired'), trigger: 'blur' }
  ],
  shopCode: [
    { required: true, message: t('asset.shop.codeRequired'), trigger: 'blur' },
    { validator: validateShopCode, trigger: 'blur' }
  ],
  shopType: [
    { required: true, message: t('asset.shop.typeRequired'), trigger: 'change' }
  ],
  area: [
    { required: true, message: t('asset.shop.areaRequired'), trigger: 'blur' }
  ],
  rentableArea: [
    { required: true, message: t('asset.shop.rentableAreaRequired'), trigger: 'blur' }
  ],
  status: [
    { required: true, message: t('asset.form.statusRequired'), trigger: 'change' }
  ],
  deptId: [
    { required: true, message: t('asset.shop.managementDeptRequired'), trigger: 'change' }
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
  // 按建筑物的组织ID过滤部门选项
  loadDeptOptionsByBuilding(buildId)
}

// 加载铺位数据
function loadShopData(id) {
  getShopById(id).then(response => {
    formData.value = response.data
    buildingId.value = response.data.buildingId
    floorId.value = response.data.floorId
    // 编辑时也按建筑物的组织ID过滤部门选项
    loadDeptOptionsByBuilding(response.data.buildingId)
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
