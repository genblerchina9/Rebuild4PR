<template>
  <el-dialog
    v-model="visible"
    :title="t('common.selectProduct')"
    width="750px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="product-select-toolbar">
      <el-input
        v-model="keyword"
        :placeholder="t('common.searchPlaceholder')"
        clearable
        style="width: 240px"
        size="small"
        @keyup.enter="handleSearch"
      >
        <template #prefix><Search :size="14" /></template>
      </el-input>
    </div>

    <el-table
      v-loading="loading"
      :data="productList"
      border
      size="small"
      max-height="400"
      @selection-change="handleSelectionChange"
    >
      <el-table-column v-if="multiple" type="selection" width="40" align="center" />
      <el-table-column v-else width="50" align="center">
        <template #default="{ row }">
          <el-radio v-model="selectedId" :value="row.id" @change="handleRadioChange(row)">&nbsp;</el-radio>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.productCode')" prop="productCode" min-width="110" show-overflow-tooltip />
      <el-table-column :label="t('merchant.product.productName')" prop="productName" min-width="140" show-overflow-tooltip />
      <el-table-column :label="t('merchant.product.specification')" prop="specification" min-width="80" show-overflow-tooltip />
      <el-table-column :label="t('merchant.product.unit')" prop="unit" width="60" align="center" />
      <el-table-column :label="t('merchant.product.categoryName')" prop="categoryName" min-width="80" show-overflow-tooltip />
      <el-table-column :label="t('merchant.product.retailPrice')" prop="retailPrice" width="90" align="right">
        <template #default="{ row }">{{ row.retailPrice != null ? '¥' + row.retailPrice : '-' }}</template>
      </el-table-column>
      <el-table-column :label="t('merchant.product.purchasePrice')" prop="purchasePrice" width="100" align="right">
        <template #default="{ row }">{{ row.purchasePrice != null ? '¥' + row.purchasePrice : '-' }}</template>
      </el-table-column>
    </el-table>

    <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 10px;">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        size="small"
        @current-change="handleSearch"
        @size-change="handleSearch"
      />
      <div>
        <el-button size="small" @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" size="small" @click="handleConfirm">{{ t('common.confirm') }}</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { getProductPage } from '@/api/merchant/product'

const { t } = useI18n()

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  businessMode: { type: String, default: '' },
  productType: { type: String, default: '' },
  multiple: { type: Boolean, default: true }
})

const emit = defineEmits(['update:modelValue', 'confirm'])

const visible = ref(false)
const loading = ref(false)
const keyword = ref('')
const productList = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const selectedRows = ref([])
const selectedId = ref(null)
const selectedSingle = ref(null)

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val) {
    keyword.value = ''
    currentPage.value = 1
    selectedRows.value = []
    selectedId.value = null
    selectedSingle.value = null
    handleSearch()
  }
})

watch(visible, (val) => {
  emit('update:modelValue', val)
})

const handleSearch = async () => {
  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      size: pageSize.value,
      keyword: keyword.value || undefined
    }
    if (props.businessMode) {
      params.businessMode = props.businessMode
    }
    if (props.productType) {
      params.productType = props.productType
    }
    const res = await getProductPage(params)
    const data = res.code === 200 ? res.data : res
    productList.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    console.error('搜索商品失败', e)
  } finally {
    loading.value = false
  }
}

const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

const handleRadioChange = (row) => {
  selectedSingle.value = row
}

const handleConfirm = () => {
  if (props.multiple) {
    if (selectedRows.value.length === 0) return
    emit('confirm', selectedRows.value)
  } else {
    if (!selectedSingle.value) return
    emit('confirm', [selectedSingle.value])
  }
  visible.value = false
}

const handleClose = () => {
  visible.value = false
}
</script>

<style scoped lang="scss">
.product-select-toolbar {
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
