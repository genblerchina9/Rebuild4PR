<template>
  <div class="product-binding-tab">
    <div class="binding-toolbar">
      <el-button
        v-if="isEditing"
        type="primary"
        size="small"
        @click="showProductSelect = true"
      >
        <template #icon><Plus :size="14" /></template>
        {{ t('joint.contract.addProductBinding') }}
      </el-button>
    </div>

    <el-table
      v-loading="loading"
      :data="bindingList"
      border
      size="small"
      style="width: 100%"
    >
      <el-table-column :label="t('merchant.product.productCode')" prop="productCode" min-width="110" show-overflow-tooltip />
      <el-table-column :label="t('merchant.product.productName')" prop="productName" min-width="140" show-overflow-tooltip />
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
      <el-table-column :label="t('merchant.product.wholesalePrice')" width="110" align="right">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-input-number v-model="row.wholesalePrice" :min="0" :precision="2" :controls="false" size="small" style="width: 90px" />
          </template>
          <template v-else>{{ row.wholesalePrice != null ? '¥' + row.wholesalePrice : '-' }}</template>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.purchasePrice')" width="110" align="right">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-input-number v-model="row.purchasePrice" :min="0" :precision="2" :controls="false" size="small" style="width: 90px" />
          </template>
          <template v-else>{{ row.purchasePrice != null ? '¥' + row.purchasePrice : '-' }}</template>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.settlementMethod')" width="100" align="center">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-select v-model="row.settlementMethod" size="small" style="width: 80px" popper-class="table-inner-popper">
              <el-option :label="t('merchant.product.settlementRent')" value="RENT" />
              <el-option :label="t('merchant.product.settlementCommission')" value="COMMISSION" />
              <el-option :label="t('merchant.product.settlementJoint')" value="JOINT" />
            </el-select>
          </template>
          <template v-else>
            <el-tag v-if="row.settlementMethod === 'RENT'" size="small">{{ t('merchant.product.settlementRent') }}</el-tag>
            <el-tag v-else-if="row.settlementMethod === 'COMMISSION'" size="small" type="warning">{{ t('merchant.product.settlementCommission') }}</el-tag>
            <el-tag v-else-if="row.settlementMethod === 'JOINT'" size="small" type="success">{{ t('merchant.product.settlementJoint') }}</el-tag>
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
      <el-table-column v-if="isEditing" :label="t('common.operation')" width="150" fixed="right" align="center">
        <template #default="{ row }">
          <template v-if="row._editing">
            <el-button type="primary" link size="small" @click="handleSaveBinding(row)">
              {{ t('merchant.product.saveRow') }}
            </el-button>
            <el-button type="info" link size="small" @click="handleCancelEdit(row)">
              {{ t('merchant.product.cancelRow') }}
            </el-button>
          </template>
          <template v-else>
            <el-button type="primary" link size="small" @click="handleEditBinding(row)">
              {{ t('common.edit') }}
            </el-button>
            <el-button type="danger" link size="small" @click="handleUnbind(row)">
              {{ t('merchant.product.unbind') }}
            </el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && bindingList.length === 0" :description="t('merchant.product.bindingEmpty')" />

    <ProductSelectDialog
      v-model="showProductSelect"
      business-mode="JOINT"
      :multiple="true"
      @confirm="handleProductSelected"
    />
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBindingsByContract, bindProduct, updateBinding, unbindProduct } from '@/api/merchant/productContract'
import ProductSelectDialog from '@/components/ProductSelectDialog.vue'

const { t } = useI18n()

const props = defineProps({
  contractId: { type: [String, Number], default: null },
  formData: { type: Object, default: () => ({}) },
  isEditing: { type: Boolean, default: false }
})

const loading = ref(false)
const bindingList = ref([])
const showProductSelect = ref(false)

const loadBindings = async () => {
  if (!props.contractId) return
  loading.value = true
  try {
    const res = await getBindingsByContract(props.contractId)
    const list = (res.code === 200 ? res.data : res) || []
    bindingList.value = list.map(item => ({
      ...item,
      _editing: false,
      _backup: null
    }))
  } catch (e) {
    console.error('加载商品绑定失败', e)
  } finally {
    loading.value = false
  }
}

const handleProductSelected = async (products) => {
  if (!products || products.length === 0) return
  const merchantId = props.formData.merchantId || props.formData.jointMerchantId
  for (const p of products) {
    try {
      await bindProduct({
        productId: p.id,
        contractId: props.contractId,
        merchantId: merchantId,
        commissionRate: props.formData.defaultCommissionRate || 0,
        retailPrice: p.retailPrice,
        wholesalePrice: p.wholesalePrice,
        purchasePrice: p.purchasePrice,
        settlementMethod: 'JOINT'
      })
    } catch (e) {
      console.error('绑定商品失败', e)
    }
  }
  ElMessage.success(`已绑定 ${products.length} 个商品`)
  loadBindings()
}

const handleEditBinding = (row) => {
  row._backup = {
    commissionRate: row.commissionRate,
    retailPrice: row.retailPrice,
    wholesalePrice: row.wholesalePrice,
    purchasePrice: row.purchasePrice,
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
      wholesalePrice: row.wholesalePrice,
      purchasePrice: row.purchasePrice,
      settlementMethod: row.settlementMethod
    })
    ElMessage.success(t('merchant.product.updateBindingSuccess'))
    row._editing = false
    row._backup = null
  } catch (e) {
    console.error('更新绑定失败', e)
  }
}

const handleCancelEdit = (row) => {
  if (row._backup) {
    Object.assign(row, row._backup)
  }
  row._editing = false
  row._backup = null
}

const handleUnbind = (row) => {
  ElMessageBox.confirm(t('merchant.product.unbindConfirm'), t('merchant.common.warning'), {
    type: 'warning'
  }).then(async () => {
    try {
      await unbindProduct(row.id)
      ElMessage.success(t('merchant.product.unbindSuccess'))
      loadBindings()
    } catch (e) {
      console.error('解绑失败', e)
    }
  }).catch(() => {})
}

defineExpose({ bindingList: bindingList, loadBindings })
</script>

<style scoped lang="scss">
.binding-toolbar {
  margin-bottom: 10px;
}
</style>
