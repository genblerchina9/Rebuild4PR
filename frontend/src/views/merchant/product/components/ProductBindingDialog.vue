<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.product.bindingTitle') + ' - ' + productName"
    width="900px"
    @close="handleClose"
  >
    <!-- 绑定列表 -->
    <div class="binding-toolbar">
      <el-button
        type="primary"
        size="small"
        v-hasPermi="['merchant:product:binding:edit']"
        @click="showAddForm = true"
      >
        <template #icon><Plus :size="14" /></template>
        {{ t('merchant.product.addBinding') }}
      </el-button>
    </div>

    <!-- 新增绑定表单（内嵌展开） -->
    <el-card v-if="showAddForm" shadow="never" class="add-binding-card">
      <el-form :model="addForm" :inline="true" label-width="80px" size="small">
        <el-form-item :label="t('merchant.product.selectContract')" required>
          <el-select
            v-model="addForm.contractId"
            :placeholder="t('merchant.product.selectContractPlaceholder')"
            filterable
            style="width: 280px"
            :teleported="false"
            @change="handleContractSelect"
          >
            <el-option-group label="联营合同">
              <el-option
                v-for="c in availableJointContracts"
                :key="'J-' + c.id"
                :label="c.contractNo + ' - ' + (c.merchantName || '')"
                :value="'JOINT_' + c.id"
              />
            </el-option-group>
            <el-option-group label="自营采购合同">
              <el-option
                v-for="c in availableSelfContracts"
                :key="'S-' + c.id"
                :label="(c.contractNo || c.manualNo || '') + ' - ' + (c.supplierName || '')"
                :value="'SELF_' + c.id"
              />
            </el-option-group>
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.product.commissionRate')">
          <el-input-number
            v-model="addForm.commissionRate"
            :min="0" :max="100" :precision="2"
            controls-position="right"
            style="width: 120px"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.product.retailPrice')">
          <el-input-number
            v-model="addForm.retailPrice"
            :min="0" :precision="2"
            controls-position="right"
            style="width: 120px"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.product.costPrice')">
          <el-input-number
            v-model="addForm.costPrice"
            :min="0" :precision="2"
            controls-position="right"
            style="width: 120px"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.product.wholesalePrice')">
          <el-input-number
            v-model="addForm.wholesalePrice"
            :min="0" :precision="2"
            controls-position="right"
            style="width: 120px"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.product.settlementMethod')">
          <el-select v-model="addForm.settlementMethod" style="width: 120px" :teleported="false">
            <el-option :label="t('merchant.product.settlementRent')" value="RENT" />
            <el-option :label="t('merchant.product.settlementCommission')" value="COMMISSION" />
            <el-option :label="t('merchant.product.settlementPurchase')" value="PURCHASE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="addLoading" @click="handleAddBinding">
            {{ t('common.confirm') }}
          </el-button>
          <el-button @click="showAddForm = false">{{ t('common.cancel') }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 已绑定列表 -->
    <el-table
      v-loading="loading"
      :data="bindingList"
      border
      size="small"
      style="width: 100%; margin-top: 12px"
    >
      <el-table-column :label="t('merchant.product.contractNo')" prop="contractNo" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.contractNo }}
          <el-tag v-if="row.contractType === 'SELF'" type="success" size="small" style="margin-left:4px">自营</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.merchantName')" prop="merchantName" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('merchant.product.commissionRate')" width="100" align="right">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-input-number v-model="row.commissionRate" :min="0" :max="100" :precision="2" :controls="false" size="small" style="width: 80px" />
          </template>
          <template v-else>{{ row.commissionRate != null ? row.commissionRate + '%' : '-' }}</template>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.retailPrice')" width="100" align="right">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-input-number v-model="row.retailPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 80px" />
          </template>
          <template v-else>{{ row.retailPrice != null ? '¥' + row.retailPrice : '-' }}</template>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.costPrice')" width="120" align="right">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-input-number v-model="row.costPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 90px" />
          </template>
          <template v-else>{{ row.costPrice != null ? '¥' + row.costPrice : '-' }}</template>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.wholesalePrice')" width="120" align="right">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-input-number v-model="row.wholesalePrice" :min="0" :precision="2" :controls="false" size="small" style="width: 90px" />
          </template>
          <template v-else>{{ row.wholesalePrice != null ? '¥' + row.wholesalePrice : '-' }}</template>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.settlementMethod')" width="100" align="center">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-select v-model="row.settlementMethod" size="small" style="width: 80px" popper-class="table-inner-popper">
              <el-option :label="t('merchant.product.settlementRent')" value="RENT" />
              <el-option :label="t('merchant.product.settlementCommission')" value="COMMISSION" />
              <el-option :label="t('merchant.product.settlementPurchase')" value="PURCHASE" />
            </el-select>
          </template>
          <template v-else>
            <el-tag v-if="row.settlementMethod === 'RENT'" size="small">{{ t('merchant.product.settlementRent') }}</el-tag>
            <el-tag v-else-if="row.settlementMethod === 'COMMISSION'" size="small" type="warning">{{ t('merchant.product.settlementCommission') }}</el-tag>
            <el-tag v-else-if="row.settlementMethod === 'PURCHASE'" size="small" type="success">{{ t('merchant.product.settlementPurchase') }}</el-tag>
            <span v-else>-</span>
          </template>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.isDefaultProduct')" width="80" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.isDefault === 1" type="success" size="small">{{ t('merchant.product.yes') }}</el-tag>
          <el-tag v-else size="small" type="info">{{ t('merchant.product.no') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="150" fixed="right" align="center">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-button type="primary" link size="small" @click="handleSaveBinding(row)">
              {{ t('merchant.product.saveRow') }}
            </el-button>
            <el-button type="info" link size="small" @click="handleCancelEditBinding(row)">
              {{ t('merchant.product.cancelRow') }}
            </el-button>
          </template>
          <template v-else>
            <el-button
              type="primary" link size="small"
              v-hasPermi="['merchant:product:binding:edit']"
              @click="handleEditBinding(row)"
            >
              {{ t('common.edit') }}
            </el-button>
            <el-button
              type="danger" link size="small"
              v-hasPermi="['merchant:product:binding:edit']"
              @click="handleUnbind(row)"
            >
              {{ t('merchant.product.unbind') }}
            </el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && bindingList.length === 0" :description="t('merchant.product.bindingEmpty')" />
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBindingsByProduct, bindProduct, updateBinding, unbindProduct } from '@/api/merchant/productContract'
import { getActiveContractList } from '@/api/merchant/contract'
import { getActivePurchaseContracts } from '@/api/self'

const { t } = useI18n()

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  productId: { type: [String, Number], default: null },
  productName: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue', 'refresh'])

const visible = ref(false)
const loading = ref(false)
const bindingList = ref([])

// 合同下拉选项（分两个源）
const jointContracts = ref([])
const selfContracts = ref([])
const availableJointContracts = ref([])
const availableSelfContracts = ref([])

// 新增绑定
const showAddForm = ref(false)
const addLoading = ref(false)
const addForm = ref({
  contractId: null,
  contractType: null,
  merchantId: null,
  commissionRate: 0,
  retailPrice: null,
  costPrice: null,
  wholesalePrice: null,
  settlementMethod: 'RENT'
})

// 过滤掉已绑定的合同
const availableContracts = ref([])

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val && props.productId) {
    loadBindings()
    loadContracts()
  }
})

watch(visible, (val) => {
  emit('update:modelValue', val)
})

const loadBindings = async () => {
  if (!props.productId) return
  loading.value = true
  try {
    const res = await getBindingsByProduct(props.productId)
    const list = (res.code === 200 ? res.data : res) || []
    bindingList.value = list.map(item => ({
      ...item,
      _editing: false,
      _backup: null
    }))
    updateAvailableContracts()
  } catch (e) {
    console.error('加载绑定列表失败', e)
  } finally {
    loading.value = false
  }
}

const loadContracts = async () => {
  try {
    const [jointRes, selfRes] = await Promise.all([
      getActiveContractList(),
      getActivePurchaseContracts()
    ])
    jointContracts.value = (jointRes.code === 200 ? jointRes.data : jointRes) || []
    selfContracts.value = (selfRes.code === 200 ? selfRes.data : selfRes) || []
    updateAvailableContracts()
  } catch (e) {
    console.error('加载合同列表失败', e)
  }
}

const updateAvailableContracts = () => {
  const boundIds = new Set(bindingList.value.map(b => String(b.contractId)))
  availableJointContracts.value = jointContracts.value.filter(c => !boundIds.has(String(c.id)))
  availableSelfContracts.value = selfContracts.value.filter(c => !boundIds.has(String(c.id)))
}

const handleContractSelect = (val) => {
  if (!val) return
  const [type, idStr] = val.split('_')
  const id = Number(idStr)
  if (type === 'JOINT') {
    addForm.value.contractType = 'JOINT'
    addForm.value.contractId = id
    const contract = jointContracts.value.find(c => String(c.id) === String(id))
    if (contract) {
      addForm.value.merchantId = contract.merchantId
      if (contract.commissionRate != null) {
        addForm.value.commissionRate = Number(contract.commissionRate) || 0
      }
    }
  } else {
    addForm.value.contractType = 'SELF'
    addForm.value.contractId = id
    addForm.value.merchantId = null
    addForm.value.settlementMethod = 'PURCHASE'
  }
}

const handleAddBinding = async () => {
  if (!addForm.value.contractId) {
    ElMessage.warning(t('merchant.product.selectContractPlaceholder'))
    return
  }
  addLoading.value = true
  try {
    await bindProduct({
      productId: props.productId,
      contractId: addForm.value.contractId,
      contractType: addForm.value.contractType,
      merchantId: addForm.value.merchantId,
      commissionRate: addForm.value.commissionRate,
      retailPrice: addForm.value.retailPrice,
      purchasePrice: addForm.value.costPrice,
      wholesalePrice: addForm.value.wholesalePrice,
      settlementMethod: addForm.value.settlementMethod
    })
    ElMessage.success(t('merchant.product.bindSuccess'))
    showAddForm.value = false
    resetAddForm()
    loadBindings()
    emit('refresh')
  } catch (e) {
    console.error('绑定失败', e)
  } finally {
    addLoading.value = false
  }
}

const resetAddForm = () => {
  addForm.value = {
    contractId: null,
    merchantId: null,
    commissionRate: 0,
    retailPrice: null,
    costPrice: null,
    wholesalePrice: null,
    settlementMethod: 'RENT'
  }
}

// 编辑绑定
const handleEditBinding = (row) => {
  row._backup = {
    commissionRate: row.commissionRate,
    retailPrice: row.retailPrice,
    costPrice: row.costPrice,
    settlementMethod: row.settlementMethod
  }
  row._editing = true
}

const handleSaveBinding = async (row) => {
  try {
    await updateBinding({
      id: row.id,
      commissionRate: row.commissionRate,
      retailPrice: row.retailPrice,
      costPrice: row.costPrice,
      settlementMethod: row.settlementMethod
    })
    ElMessage.success(t('merchant.product.updateBindingSuccess'))
    row._editing = false
    row._backup = null
    emit('refresh')
  } catch (e) {
    console.error('更新绑定失败', e)
  }
}

const handleCancelEditBinding = (row) => {
  if (row._backup) {
    Object.assign(row, row._backup)
  }
  row._editing = false
  row._backup = null
}

// 解绑
const handleUnbind = (row) => {
  ElMessageBox.confirm(t('merchant.product.unbindConfirm'), t('merchant.common.warning'), {
    type: 'warning'
  }).then(async () => {
    try {
      await unbindProduct(row.id)
      ElMessage.success(t('merchant.product.unbindSuccess'))
      loadBindings()
      emit('refresh')
    } catch (e) {
      console.error('解绑失败', e)
    }
  }).catch(() => {})
}

const handleClose = () => {
  showAddForm.value = false
  resetAddForm()
  bindingList.value = []
}
</script>

<style scoped lang="scss">
.binding-toolbar {
  margin-bottom: 8px;
}
.add-binding-card {
  margin-bottom: 8px;
  :deep(.el-card__body) {
    padding: 12px;
  }
}
</style>

<style lang="scss">
.table-inner-popper {
  z-index: 9999 !important;
}
</style>
