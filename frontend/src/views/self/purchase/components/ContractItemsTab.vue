<template>
  <div class="contract-items-tab">
    <el-card shadow="never">
      <div class="section-title">商品报价清单</div>
      <el-table :data="itemsData" border style="width: 100%" size="small">
        <el-table-column label="商品编码" min-width="110">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.productCode" size="small" placeholder="商品编码" />
            <span v-else class="code-col">{{ row.productCode || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="SKU编码" min-width="110">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.skuCode" size="small" placeholder="SKU编码" />
            <span v-else class="code-col">{{ row.skuCode || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="SKU条码" min-width="110">
          <template #default="{ row }">
            <span class="code-col">{{ row.skuBarcode || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="商品名称" min-width="140">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.productName" size="small" placeholder="请输入商品名称" />
            <span v-else>{{ row.productName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="规格" min-width="100">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.specification" size="small" placeholder="规格" />
            <span v-else>{{ row.specification || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="单位" width="70" align="center">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.unit" size="small" placeholder="单位" style="width: 100%" />
            <span v-else>{{ row.unit || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="零售价" width="110" align="right">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.retailPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 100%" />
            <span v-else>{{ formatMoney(row.retailPrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="批发价" width="120" align="right">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.wholesalePrice" :min="0" :precision="2" :controls="false" size="small" style="width: 100%" />
            <span v-else>{{ formatMoney(row.wholesalePrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="采购价(含税)" width="120" align="right">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.taxInclusivePrice" :min="0" :precision="4" :controls="false" size="small" style="width: 100%" />
            <span v-else>{{ formatMoney(row.taxInclusivePrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="采购价" width="110" align="right">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.taxExclusivePrice" :min="0" :precision="4" :controls="false" size="small" style="width: 100%" />
            <span v-else>{{ formatMoney(row.taxExclusivePrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="税率(%)" width="90" align="center">
          <template #default="{ row }">
            <el-input-number v-if="isEditing" v-model="row.taxRate" :min="0" :max="100" :precision="2" :controls="false" size="small" style="width: 100%" />
            <span v-else>{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="100">
          <template #default="{ row }">
            <el-input v-if="isEditing" v-model="row.remark" size="small" placeholder="备注" />
            <span v-else>{{ row.remark || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isEditing" label="操作" width="60" align="center" fixed="right">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="itemsData.splice($index, 1)">
              <X :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="isEditing" style="padding: 8px 0; display: flex; align-items: center; gap: 16px;">
        <el-button type="primary" link size="small" @click="handleAddItem">
          <Plus :size="14" />
          添加明细行
        </el-button>
        <el-button type="primary" link size="small" @click="showProductSelect = true">
          <Package :size="14" />
          选择商品
        </el-button>
        <el-button type="success" link size="small" @click="handleImportExcel">
          <FileUp :size="14" />
          Excel导入
        </el-button>
        <input
          ref="fileInputRef"
          type="file"
          accept=".xlsx,.xls"
          style="display: none"
          @change="handleFileChange"
        />
        <span style="font-size: 13px; color: var(--text-secondary);">
          共 <b>{{ itemsData.length }}</b> 项
        </span>
      </div>

    <ProductSelectDialog
      v-model="showProductSelect"
      business-mode="SELF_OP"
      product-type="SINGLE"
      :multiple="true"
      @confirm="handleProductSelected"
    />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as XLSX from 'xlsx'
import ProductSelectDialog from '@/components/ProductSelectDialog.vue'
import { getSkuList } from '@/api/merchant/product'

const props = defineProps({
  formData: { type: Object, default: () => ({}) },
  isEditing: { type: Boolean, default: false }
})

const itemsData = ref([])
const fileInputRef = ref(null)
const showProductSelect = ref(false)

watch(() => props.formData, (data) => {
  if (data && Array.isArray(data.items) && data.items.length > 0) {
    itemsData.value = data.items.map(item => ({ ...item }))
  }
}, { immediate: true, deep: false })

const totalAmount = computed(() => {
  return itemsData.value.reduce((sum, row) => sum + (Number(row.amount) || 0), 0)
})

const handleProductSelected = async (products) => {
  if (!products || products.length === 0) return
  for (const p of products) {
    const exists = itemsData.value.some(item => String(item.productId) === String(p.id))
    if (exists) continue

    // 查询商品默认 SKU 获取真实 skuCode 和 skuBarcode
    let skuCode = ''
    let skuBarcode = ''
    try {
      const skuRes = await getSkuList(p.id)
      const skuList = skuRes.code === 200 ? skuRes.data : skuRes
      if (skuList && skuList.length > 0) {
        const defaultSku = skuList.find(s => s.isDefault === 1) || skuList[0]
        skuCode = defaultSku.skuCode || ''
        skuBarcode = defaultSku.skuBarcode || ''
      }
    } catch (e) { /* ignore */ }

    itemsData.value.push({
      id: null,
      productId: p.id,
      productCode: p.productCode || '',
      skuCode: skuCode,
      skuBarcode: skuBarcode,
      productName: p.productName || '',
      specification: p.specification || '',
      unit: p.unit || '',
      retailPrice: p.retailPrice || 0,
      wholesalePrice: p.wholesalePrice || null,
      taxInclusivePrice: p.purchasePrice || 0,
      taxExclusivePrice: p.inputTaxRate && p.purchasePrice
        ? Number((p.purchasePrice / (1 + Number(p.inputTaxRate) / 100)).toFixed(2))
        : 0,
      taxRate: p.inputTaxRate || null,
      amount: 0,
      remark: ''
    })
  }
  ElMessage.success(`已添加 ${products.length} 个商品`)
}

const handleAddItem = () => {
  itemsData.value.push({
    id: null,
    productId: null,
    productCode: '',
    skuCode: '',
    skuBarcode: '',
    productName: '',
    specification: '',
    unit: '',
    retailPrice: 0,
    wholesalePrice: null,
    taxInclusivePrice: 0,
    taxExclusivePrice: 0,
    taxRate: null,
    amount: 0,
    remark: ''
  })
}

const handleImportExcel = () => {
  fileInputRef.value?.click()
}

const COLUMN_MAP = {
  '商品编码': 'productCode',
  'SKU编码': 'skuCode',
  'SKU条码': 'skuBarcode',
  '商品名称': 'productName',
  '规格': 'specification',
  '单位': 'unit',
  '零售价': 'retailPrice',
  '批发价': 'wholesalePrice',
  '批发价(不含税)': 'wholesalePrice',
  '采购价(含税)': 'taxInclusivePrice',
  '含税单价': 'taxInclusivePrice',
  '采购价': 'taxExclusivePrice',
  '去税单价': 'taxExclusivePrice',
  '税率': 'taxRate',
  '税率(%)': 'taxRate',
  '金额': 'amount',
  '金额(含税)': 'amount',
  '备注': 'remark'
}

const handleFileChange = (e) => {
  const file = e.target.files?.[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = (evt) => {
    try {
      const data = new Uint8Array(evt.target.result)
      const workbook = XLSX.read(data, { type: 'array' })
      const sheet = workbook.Sheets[workbook.SheetNames[0]]
      const jsonData = XLSX.utils.sheet_to_json(sheet, { defval: '' })

      if (jsonData.length === 0) {
        ElMessage.warning('Excel文件为空')
        return
      }

      // Map headers to fields
      const headers = Object.keys(jsonData[0])
      const fieldMap = {}
      for (const header of headers) {
        const trimmed = header.trim()
        if (COLUMN_MAP[trimmed]) {
          fieldMap[trimmed] = COLUMN_MAP[trimmed]
        }
      }

      const imported = jsonData.map(row => {
        const item = {
          id: null,
          productId: null,
          productCode: '',
          skuCode: '',
          skuBarcode: '',
          productName: '',
          specification: '',
          unit: '',
          retailPrice: 0,
          wholesalePrice: null,
          taxInclusivePrice: 0,
          taxExclusivePrice: 0,
          taxRate: null,
          amount: 0,
          remark: ''
        }
        for (const [header, field] of Object.entries(fieldMap)) {
          let val = row[header]
          if (val === '' || val === null || val === undefined) continue
          if (['retailPrice', 'wholesalePrice', 'taxInclusivePrice', 'taxExclusivePrice', 'taxRate', 'amount'].includes(field)) {
            val = Number(val) || 0
          }
          item[field] = val
        }
        return item
      }).filter(item => item.productName || item.productCode)

      if (imported.length === 0) {
        ElMessage.warning('未识别到有效数据行，请检查Excel列头是否匹配')
        return
      }

      itemsData.value.push(...imported)
      ElMessage.success(`成功导入 ${imported.length} 条明细`)
    } catch (err) {
      console.error('Excel解析失败:', err)
      ElMessage.error('Excel解析失败，请检查文件格式')
    }
  }
  reader.readAsArrayBuffer(file)
  e.target.value = ''
}

const formatMoney = (value) => {
  if (value === null || value === undefined) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

defineExpose({ itemsData, totalAmount })
</script>

<style lang="scss" scoped>
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}
.code-col {
  font-family: 'SF Mono', 'Menlo', 'Consolas', monospace;
  color: var(--text-secondary);
  font-size: 12px;
}
</style>

<style lang="scss">
.table-inner-popper { z-index: 9999 !important; }
</style>
