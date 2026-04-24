<template>
  <div class="page-container">
    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain v-hasPermi="['utility:price:edit']" @click="handleAdd">
          <Plus class="el-icon--left" />{{ t('operation.utility.price.addPrice') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="priceList" border stripe>
      <el-table-column :label="t('operation.utility.price.priceName')" prop="priceName" min-width="150" />
      <el-table-column :label="t('operation.utility.price.meterType')" prop="meterType" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="meterTypeTag(row.meterType)" size="small">{{ meterTypeLabel(row.meterType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.price.unitPrice')" prop="unitPrice" width="120" align="right">
        <template #default="{ row }">
          <span class="font-bold">{{ row.unitPrice }}</span>
          <span class="text-muted"> / {{ row.unit }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.price.effectiveDate')" prop="effectiveDate" width="120" align="center" />
      <el-table-column :label="t('operation.utility.price.expireDate')" prop="expireDate" width="120" align="center">
        <template #default="{ row }">{{ row.expireDate || '-' }}</template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.price.isDefault')" prop="isDefault" width="80" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.isDefault === 1" type="success" size="small">{{ t('operation.utility.price.isDefaultYes') }}</el-tag>
          <span v-else>{{ t('operation.utility.price.isDefaultNo') }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="160" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" v-hasPermi="['utility:price:edit']" @click="handleEdit(row)">{{ t('common.edit') }}</el-button>
          <el-button link type="danger" v-hasPermi="['utility:price:remove']" @click="handleDelete(row)">{{ t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="formVisible"
      :title="formMode === 'add' ? t('operation.utility.price.addPrice') : t('operation.utility.price.editPrice')"
      width="500px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-form-item :label="t('operation.utility.price.priceName')" prop="priceName">
          <el-input v-model="formData.priceName" :placeholder="t('operation.utility.price.priceNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.utility.price.meterType')" prop="meterType">
          <el-select v-model="formData.meterType" :placeholder="t('operation.utility.meter.meterTypePlaceholder')" :teleported="false" style="width: 100%">
            <el-option :label="t('operation.utility.meter.typeWater')" value="WATER" />
            <el-option :label="t('operation.utility.meter.typeElectric')" value="ELECTRIC" />
            <el-option :label="t('operation.utility.meter.typeGas')" value="GAS" />
          </el-select>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="14">
            <el-form-item :label="t('operation.utility.price.unitPrice')" prop="unitPrice">
              <el-input-number v-model="formData.unitPrice" :min="0" :precision="4" controls-position="right" style="width: 100%" :placeholder="t('operation.utility.price.unitPricePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item :label="t('operation.utility.price.unit')" prop="unit">
              <el-input v-model="formData.unit" :placeholder="t('operation.utility.price.unitPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.price.effectiveDate')" prop="effectiveDate">
              <el-date-picker v-model="formData.effectiveDate" type="date" value-format="YYYY-MM-DD" :placeholder="t('operation.utility.price.effectiveDatePlaceholder')" :teleported="false" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.price.expireDate')">
              <el-date-picker v-model="formData.expireDate" type="date" value-format="YYYY-MM-DD" :placeholder="t('operation.utility.price.expireDatePlaceholder')" :teleported="false" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('operation.utility.price.isDefault')">
          <el-switch v-model="formData.isDefault" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmitForm">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPriceConfigList, savePriceConfig, deletePriceConfig } from '@/api/operation/utilityMeter'

const { t } = useI18n()

const loading = ref(false)
const priceList = ref([])
const formVisible = ref(false)
const formMode = ref('add')
const formRef = ref(null)
const submitLoading = ref(false)
const formData = reactive({
  id: null,
  priceName: '',
  meterType: '',
  unitPrice: null,
  unit: '',
  effectiveDate: '',
  expireDate: '',
  isDefault: 0,
})
const formRules = {
  priceName: [{ required: true, message: () => t('operation.utility.price.priceNameRequired'), trigger: 'blur' }],
  meterType: [{ required: true, message: () => t('operation.utility.price.meterTypeRequired'), trigger: 'change' }],
  unitPrice: [{ required: true, message: () => t('operation.utility.price.unitPriceRequired'), trigger: 'blur' }],
  effectiveDate: [{ required: true, message: () => t('operation.utility.price.effectiveDateRequired'), trigger: 'change' }],
}

function meterTypeLabel(type) {
  return { WATER: t('operation.utility.meter.typeWater'), ELECTRIC: t('operation.utility.meter.typeElectric'), GAS: t('operation.utility.meter.typeGas') }[type] || type
}
function meterTypeTag(type) {
  return { WATER: 'primary', ELECTRIC: 'warning', GAS: 'danger' }[type] || 'info'
}

async function loadData() {
  loading.value = true
  try {
    const res = await getPriceConfigList()
    priceList.value = res.data || []
  } finally {
    loading.value = false
  }
}

function handleAdd() {
  formMode.value = 'add'
  Object.assign(formData, { id: null, priceName: '', meterType: '', unitPrice: null, unit: '', effectiveDate: '', expireDate: '', isDefault: 0 })
  formVisible.value = true
}
function handleEdit(row) {
  formMode.value = 'edit'
  Object.assign(formData, { id: row.id, priceName: row.priceName, meterType: row.meterType, unitPrice: row.unitPrice, unit: row.unit, effectiveDate: row.effectiveDate, expireDate: row.expireDate || '', isDefault: row.isDefault || 0 })
  formVisible.value = true
}
async function handleSubmitForm() {
  await formRef.value?.validate()
  submitLoading.value = true
  try {
    await savePriceConfig(formData)
    ElMessage.success(t('operation.utility.price.saveSuccess'))
    formVisible.value = false
    loadData()
  } finally {
    submitLoading.value = false
  }
}
function handleDelete(row) {
  ElMessageBox.confirm(t('operation.utility.price.deleteConfirm'), t('common.warning'), { type: 'warning' })
    .then(() => deletePriceConfig(row.id))
    .then(() => { ElMessage.success(t('operation.utility.price.deleteSuccess')); loadData() })
    .catch(() => {})
}

onMounted(() => { loadData() })
</script>

<style lang="scss" scoped>
.font-bold { font-weight: 600; }
.text-muted { color: var(--el-text-color-secondary); font-size: 12px; }
</style>
