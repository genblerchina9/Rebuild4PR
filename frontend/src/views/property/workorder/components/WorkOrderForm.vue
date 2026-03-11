<template>
  <el-dialog :title="isEdit ? t('common.edit') : t('property.workorder.createOrder')" v-model="visible" width="640px" append-to-body destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item :label="t('property.workorder.formTitle')" prop="title">
        <el-input v-model="form.title" :placeholder="t('property.workorder.formTitlePlaceholder')" maxlength="100" />
      </el-form-item>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('property.workorder.formType')" prop="orderType">
            <el-select v-model="form.orderType" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option v-for="item in orderTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('property.workorder.formPriority')" prop="priority">
            <el-select v-model="form.priority" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option v-for="item in priorityOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('property.workorder.formDescription')" prop="description">
        <el-input v-model="form.description" type="textarea" :rows="3" :placeholder="t('property.workorder.formDescriptionPlaceholder')" maxlength="500" show-word-limit />
      </el-form-item>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('property.workorder.formShop')">
            <el-select
              v-model="form.shopId"
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              filterable
              remote
              clearable
              :remote-method="handleShopSearch"
              :loading="loadingShops"
              :teleported="false"
              @change="handleShopChange"
            >
              <el-option
                v-for="item in shopOptions"
                :key="item.assetId"
                :label="item.label"
                :value="item.assetId"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('property.workorder.formDeadline')" prop="deadline">
            <el-date-picker
              v-model="form.deadline"
              type="datetime"
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              value-format="YYYY-MM-DD HH:mm:ss"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 报修扩展字段 -->
      <template v-if="form.orderType === 'REPAIR'">
        <el-divider>{{ t('property.workorder.repairInfo') }}</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="t('property.workorder.repairType')" prop="repairType">
              <el-select v-model="form.repairType" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
                <el-option v-for="item in repairTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('property.workorder.faultLocation')" prop="faultLocation">
              <el-input v-model="form.faultLocation" :placeholder="t('property.workorder.faultLocationPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('property.workorder.faultDescription')" prop="faultDescription">
          <el-input v-model="form.faultDescription" type="textarea" :rows="2" :placeholder="t('property.workorder.faultDescriptionPlaceholder')" maxlength="500" />
        </el-form-item>
      </template>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { createWorkOrder, updateWorkOrder, getWorkOrderDetail, getActiveShops } from '@/api/property/workorder'

const { t } = useI18n()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const formRef = ref()

const loadingShops = ref(false)
const shopOptions = ref([])

const defaultForm = () => ({
  title: '',
  orderType: 'REPAIR',
  priority: 'NORMAL',
  description: '',
  shopId: null,
  shopName: '',
  merchantId: null,
  deadline: null,
  source: 'SYSTEM',
  repairType: null,
  faultLocation: '',
  faultDescription: '',
})

const form = ref(defaultForm())

const rules = computed(() => ({
  title: [{ required: true, message: t('property.workorder.formTitleRequired'), trigger: 'blur' }],
  orderType: [{ required: true, message: t('property.workorder.formTypeRequired'), trigger: 'change' }],
}))

const orderTypeOptions = computed(() => [
  { label: t('property.workorder.typeRepair'), value: 'REPAIR' },
  { label: t('property.workorder.typeComplaint'), value: 'COMPLAINT' },
  { label: t('property.workorder.typeConsult'), value: 'CONSULT' },
  { label: t('property.workorder.typeInspection'), value: 'INSPECTION' },
  { label: t('property.workorder.typeOther'), value: 'OTHER' },
])

const priorityOptions = computed(() => [
  { label: t('property.workorder.priorityUrgent'), value: 'URGENT' },
  { label: t('property.workorder.priorityHigh'), value: 'HIGH' },
  { label: t('property.workorder.priorityNormal'), value: 'NORMAL' },
  { label: t('property.workorder.priorityLow'), value: 'LOW' },
])

const repairTypeOptions = computed(() => [
  { label: t('property.workorder.repairTypeElectric'), value: 'ELECTRIC' },
  { label: t('property.workorder.repairTypePlumbing'), value: 'PLUMBING' },
  { label: t('property.workorder.repairTypeHvac'), value: 'HVAC' },
  { label: t('property.workorder.repairTypeElevator'), value: 'ELEVATOR' },
  { label: t('property.workorder.repairTypeFire'), value: 'FIRE' },
  { label: t('property.workorder.repairTypeSecurity'), value: 'SECURITY' },
  { label: t('property.workorder.repairTypeCleaning'), value: 'CLEANING' },
  { label: t('property.workorder.repairTypeOther'), value: 'OTHER' },
])

// 搜索铺位
async function handleShopSearch(keyword) {
  if (!keyword || keyword.length < 1) {
    // 输入为空时，加载初始数据
    loadInitialShops()
    return
  }
  loadingShops.value = true
  try {
    const res = await getActiveShops(keyword)
    shopOptions.value = res.data || []
  } catch (e) {
    console.error('搜索铺位失败:', e)
  } finally {
    loadingShops.value = false
  }
}

// 加载初始铺位列表
async function loadInitialShops() {
  loadingShops.value = true
  try {
    const res = await getActiveShops('')
    shopOptions.value = res.data || []
  } catch (e) {
    console.error('加载铺位列表失败:', e)
  } finally {
    loadingShops.value = false
  }
}

// 选择铺位变化
function handleShopChange(assetId) {
  if (!assetId) {
    form.value.shopName = ''
    form.value.merchantId = null
    return
  }
  const selected = shopOptions.value.find(item => item.assetId === assetId)
  if (selected) {
    form.value.shopName = selected.shopName
    form.value.merchantId = selected.merchantId
  }
}

async function open(id) {
  form.value = defaultForm()
  shopOptions.value = []
  isEdit.value = !!id
  editId.value = id || null
  visible.value = true

  // 加载初始铺位列表
  loadInitialShops()

  if (id) {
    try {
      const res = await getWorkOrderDetail(id)
      const data = res.data
      form.value = {
        title: data.title || '',
        orderType: data.orderType || 'REPAIR',
        priority: data.priority || 'NORMAL',
        description: data.description || '',
        shopId: data.shopId,
        shopName: data.shopName || '',
        merchantId: data.merchantId,
        deadline: data.deadline,
        source: data.source || 'SYSTEM',
        repairType: data.repairDetail?.repairType || null,
        faultLocation: data.repairDetail?.faultLocation || '',
        faultDescription: data.repairDetail?.faultDescription || '',
      }
      // 编辑模式：将当前铺位加入选项
      if (data.shopId && data.shopName) {
        const exists = shopOptions.value.some(item => item.assetId === data.shopId)
        if (!exists) {
          shopOptions.value.unshift({
            assetId: data.shopId,
            shopName: data.shopName,
            merchantName: '',
            contractNo: '',
            label: data.shopName
          })
        }
      }
    } catch (e) {
      ElMessage.error(e.message || t('common.operationFailed'))
    }
  }
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
  } catch { return }

  submitting.value = true
  try {
    if (isEdit.value) {
      await updateWorkOrder(editId.value, form.value)
    } else {
      await createWorkOrder(form.value)
    }
    ElMessage.success(t('common.saveSuccess'))
    visible.value = false
    emit('success')
  } catch (e) {
    ElMessage.error(e.message || t('common.saveFailed'))
  } finally {
    submitting.value = false
  }
}

defineExpose({ open })
</script>
