<template>
  <el-dialog
    :model-value="visible"
    :title="dialogTitle"
    width="1100px"
    top="3vh"
    :close-on-click-modal="false"
    :close-on-press-escape="!submitting"
    class="inbound-form-dialog"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
      :disabled="isView"
      size="default"
    >
      <!-- Section 1: 单据信息 -->
      <div class="form-section-title">单据信息</div>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="入库单号">
            <el-input v-model="formData.inboundNo" disabled placeholder="自动生成" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="订单类型" prop="orderType">
            <el-select v-model="formData.orderType" placeholder="请选择" style="width: 100%" :teleported="false">
              <el-option label="普通" value="NORMAL" />
              <el-option label="紧急" value="URGENT" />
              <el-option label="退货" value="RETURN" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="经营方式" prop="businessMode">
            <el-select v-model="formData.businessMode" placeholder="请选择" style="width: 100%" :teleported="false">
              <el-option label="购销" value="PURCHASE" />
              <el-option label="代销" value="CONSIGNMENT" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="原始单号">
            <el-input v-model="formData.sourceNo" placeholder="请输入原始单号" />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- Section 2: 供应商与关联 -->
      <div class="form-section-title">供应商与关联</div>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="供应商" prop="partnerId">
            <el-select
              v-model="formData.partnerId"
              placeholder="请选择供应商"
              filterable
              style="width: 100%"
              :teleported="false"
              :loading="loadingPartners"
              @change="handlePartnerChange"
            >
              <el-option
                v-for="p in partnerOptions"
                :key="p.id"
                :label="p.merchantName"
                :value="p.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="采购订单号">
            <el-select
              v-model="formData.purchaseOrderId"
              placeholder="请选择(可选)"
              filterable
              clearable
              style="width: 100%"
              :teleported="false"
              :loading="loadingOrders"
              @change="handleOrderChange"
            >
              <el-option
                v-for="o in orderOptions"
                :key="o.id"
                :label="o.orderNo"
                :value="o.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="合同号">
            <el-select
              v-model="formData.contractId"
              placeholder="请选择(可选)"
              filterable
              clearable
              style="width: 100%"
              :teleported="false"
              :loading="loadingContracts"
            >
              <el-option
                v-for="c in contractOptions"
                :key="c.id"
                :label="c.contractNo"
                :value="c.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="买手">
            <el-input v-model="formData.buyer" placeholder="请输入买手" />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- Section 3: 入库信息 -->
      <div class="form-section-title">入库信息</div>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="门店" prop="shopId">
            <el-select
              v-model="formData.shopId"
              placeholder="请选择门店"
              filterable
              style="width: 100%"
              :teleported="false"
              @change="handleShopChange"
            >
              <el-option
                v-for="s in shopOptions"
                :key="s.id"
                :label="s.warehouseName"
                :value="s.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="库位" prop="warehouseId">
            <el-select
              v-model="formData.warehouseId"
              placeholder="请选择库位"
              filterable
              style="width: 100%"
              :teleported="false"
            >
              <el-option
                v-for="w in locationOptions"
                :key="w.id"
                :label="(w.locationTypeLabel ? w.locationTypeLabel + ' - ' : '') + w.warehouseName"
                :value="w.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="入库日期" prop="inboundDate">
            <el-date-picker
              v-model="formData.inboundDate"
              type="date"
              placeholder="请选择日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="订货部门">
            <el-input v-model="formData.orderDept" disabled placeholder="自动带出" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="有效期">
            <el-date-picker
              v-model="validityRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="备注">
            <el-input v-model="formData.remark" type="textarea" :rows="1" placeholder="请输入备注" />
          </el-form-item>
        </el-col>
      </el-row>

      <!-- Summary bar -->
      <div class="summary-bar">
        <div class="summary-item">
          <span class="summary-label">入货总数量</span>
          <span class="summary-value">{{ summaryTotalQty }}</span>
        </div>
        <div class="summary-item highlight">
          <span class="summary-label">价税合计</span>
          <span class="summary-value">{{ formatMoney(summaryTotalGross) }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-label">零售合计</span>
          <span class="summary-value">{{ formatMoney(summaryTotalRetail) }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-label">税额合计</span>
          <span class="summary-value">{{ formatMoney(summaryTotalTax) }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-label">SKU定位</span>
          <el-input
            v-model="skuSearchKeyword"
            placeholder="输入SKU代码搜索"
            clearable
            size="small"
            style="width: 140px"
            :prefix-icon="SearchIcon"
          />
        </div>
      </div>

      <!-- Items table -->
      <div class="items-toolbar">
        <span class="items-toolbar-title">商品明细</span>
        <div v-if="!isView">
          <el-button type="primary" size="small" @click="showProductSelect = true">
            <Package :size="14" /> 选择商品
          </el-button>
          <el-button size="small" @click="handleAddEmptyRow">
            <Plus :size="14" /> 添加行
          </el-button>
        </div>
      </div>
      <el-table
        :data="filteredItems"
        border
        size="small"
        style="width: 100%"
        max-height="320"
      >
        <el-table-column prop="skuCode" label="SKU代码" width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <el-input v-if="!isView" v-model="row.skuCode" size="small" placeholder="SKU代码" />
            <span v-else class="code-col">{{ row.skuCode || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="skuBarcode" label="SKU条码" width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <el-input v-if="!isView" v-model="row.skuBarcode" size="small" placeholder="SKU条码" />
            <span v-else class="code-col">{{ row.skuBarcode || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="productName" label="SKU名称" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.productName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="orderQty" label="订货件数" width="90" align="right">
          <template #default="{ row }">
            <span>{{ row.orderQty || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="receiveQty" label="收货件数" width="100" align="center">
          <template #default="{ row }">
            <el-input-number
              v-if="!isView"
              v-model="row.receiveQty"
              :min="0"
              :controls="false"
              size="small"
              style="width: 80px"
              @change="calcRowAmounts(row)"
            />
            <span v-else>{{ row.receiveQty || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="taxInPrice" label="含税进价" width="110" align="right">
          <template #default="{ row }">
            <el-input-number
              v-if="!isView"
              v-model="row.taxInPrice"
              :min="0"
              :precision="2"
              :controls="false"
              size="small"
              style="width: 90px"
              @change="calcRowAmounts(row)"
            />
            <span v-else>{{ formatMoney(row.taxInPrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="taxExPrice" label="不含税进价" width="110" align="right">
          <template #default="{ row }">
            <span>{{ formatMoney(row.taxExPrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="retailPrice" label="零售价" width="100" align="right">
          <template #default="{ row }">
            <el-input-number
              v-if="!isView"
              v-model="row.retailPrice"
              :min="0"
              :precision="2"
              :controls="false"
              size="small"
              style="width: 80px"
              @change="calcRowAmounts(row)"
            />
            <span v-else>{{ formatMoney(row.retailPrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="taxRate" label="税率%" width="80" align="center">
          <template #default="{ row }">
            <el-input-number
              v-if="!isView"
              v-model="row.taxRate"
              :min="0"
              :max="100"
              :precision="2"
              :controls="false"
              size="small"
              style="width: 70px"
              @change="calcRowAmounts(row)"
            />
            <span v-else>{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="grossAmount" label="价税合计" width="110" align="right">
          <template #default="{ row }">
            <span style="font-weight: 600;">{{ formatMoney(row.grossAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="productionDate" label="生产日期" width="120" align="center">
          <template #default="{ row }">
            <el-date-picker v-if="!isView" v-model="row.productionDate" type="date" value-format="YYYY-MM-DD" size="small" style="width: 110px" :teleported="false" placeholder="生产日期" />
            <span v-else>{{ row.productionDate || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="expiryDate" label="到期日期" width="120" align="center">
          <template #default="{ row }">
            <el-date-picker v-if="!isView" v-model="row.expiryDate" type="date" value-format="YYYY-MM-DD" size="small" style="width: 110px" :teleported="false" placeholder="到期日期" />
            <span v-else>{{ row.expiryDate || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="isGift" label="赠品" width="55" align="center">
          <template #default="{ row }">
            <el-checkbox v-if="!isView" v-model="row.isGift" :true-value="1" :false-value="0" size="small" />
            <el-tag v-else-if="row.isGift === 1" type="success" size="small">赠</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column v-if="!isView" label="操作" width="80" align="center" fixed="right">
          <template #default="{ $index }">
            <el-button link type="primary" size="small" @click="handleSplitBatch($index)" title="拆批次">
              <Copy :size="13" />
            </el-button>
            <el-button link type="danger" size="small" @click="formData.items.splice($index, 1)">
              <Trash2 :size="13" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-form>

    <template #footer>
      <template v-if="isView">
        <el-button @click="handleClose">关闭</el-button>
      </template>
      <template v-else>
        <el-button @click="handleClose">取消</el-button>
        <el-button :loading="submitting" @click="handleSaveDraft">保存草稿</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">提交审核</el-button>
      </template>
    </template>

    <!-- 商品选择弹窗 -->
    <ProductSelectDialog
      v-model="showProductSelect"
      business-mode="SELF_OP"
      :multiple="true"
      @confirm="handleProductSelected"
    />
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Search as SearchIcon, Package, Plus, Trash2, Copy } from 'lucide-vue-next'
import {
  createInbound,
  updateInbound,
  getInboundDetail,
  submitInbound,
  getPurchaseOrderPage,
  getPurchaseContractPage,
  getLocationList
} from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'
import ProductSelectDialog from './ProductSelectDialog.vue'

// ==================== Props & Emits ====================
const props = defineProps({
  visible: { type: Boolean, default: false },
  mode: { type: String, default: 'create' },   // 'create' | 'edit' | 'view'
  inboundId: { type: [String, Number], default: null }
})

const emit = defineEmits(['update:visible', 'success'])

// ==================== Computed ====================
const isView = computed(() => props.mode === 'view')
const isEdit = computed(() => props.mode === 'edit')
const dialogTitle = computed(() => {
  const map = { create: '新增入库单', edit: '编辑入库单', view: '查看入库单' }
  return map[props.mode] || '入库单'
})

// ==================== Reactive State ====================
const formRef = ref(null)
const submitting = ref(false)
const skuSearchKeyword = ref('')
const showProductSelect = ref(false)

// Loading states for dropdowns
const loadingPartners = ref(false)
const loadingOrders = ref(false)
const loadingContracts = ref(false)

// Dropdown options
const partnerOptions = ref([])
const orderOptions = ref([])
const contractOptions = ref([])
const warehouseAllOptions = ref([])

// Derived options
const shopOptions = computed(() => {
  return warehouseAllOptions.value.filter(w => w.shopId)
})

const locationOptions = computed(() => {
  if (!formData.shopId) return warehouseAllOptions.value
  return warehouseAllOptions.value.filter(w => String(w.shopId) === String(formData.shopId))
})

// Validity date range binding
const validityRange = computed({
  get() {
    if (formData.validStartDate && formData.validEndDate) {
      return [formData.validStartDate, formData.validEndDate]
    }
    return null
  },
  set(val) {
    if (val && val.length === 2) {
      formData.validStartDate = val[0]
      formData.validEndDate = val[1]
    } else {
      formData.validStartDate = ''
      formData.validEndDate = ''
    }
  }
})

// ==================== Form Data ====================
const createDefaultForm = () => ({
  id: null,
  inboundNo: '',
  orderType: 'NORMAL',
  businessMode: 'PURCHASE',
  sourceNo: '',
  partnerId: null,
  partnerName: '',
  purchaseOrderId: null,
  purchaseOrderNo: '',
  contractId: null,
  contractNo: '',
  buyer: '',
  shopId: null,
  warehouseId: null,
  inboundDate: '',
  orderDept: '',
  validStartDate: '',
  validEndDate: '',
  remark: '',
  status: 'DRAFT',
  items: []
})

const formData = reactive(createDefaultForm())

const formRules = {
  orderType: [{ required: true, message: '请选择订单类型', trigger: 'change' }],
  businessMode: [{ required: true, message: '请选择经营方式', trigger: 'change' }],
  partnerId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  shopId: [{ required: true, message: '请选择门店', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择库位', trigger: 'change' }],
  inboundDate: [{ required: true, message: '请选择入库日期', trigger: 'change' }]
}

// ==================== Summary Computed ====================
const summaryTotalQty = computed(() => {
  return formData.items.reduce((sum, row) => sum + (Number(row.receiveQty) || 0), 0)
})

const summaryTotalGross = computed(() => {
  return formData.items.reduce((sum, row) => sum + (Number(row.grossAmount) || 0), 0)
})

const summaryTotalRetail = computed(() => {
  return formData.items.reduce((sum, row) => {
    const qty = Number(row.receiveQty) || 0
    const price = Number(row.retailPrice) || 0
    return sum + qty * price
  }, 0)
})

const summaryTotalTax = computed(() => {
  return formData.items.reduce((sum, row) => {
    const gross = Number(row.grossAmount) || 0
    const taxEx = Number(row.taxExPrice) || 0
    const qty = Number(row.receiveQty) || 0
    return sum + (gross - taxEx * qty)
  }, 0)
})

// SKU search filter
const filteredItems = computed(() => {
  if (!skuSearchKeyword.value) return formData.items
  const kw = skuSearchKeyword.value.toLowerCase()
  return formData.items.filter(row =>
    (row.skuCode || '').toLowerCase().includes(kw) ||
    (row.skuBarcode || '').toLowerCase().includes(kw) ||
    (row.productName || '').toLowerCase().includes(kw)
  )
})

// ==================== Row Calculations ====================
const calcRowAmounts = (row) => {
  const taxInPrice = Number(row.taxInPrice) || 0
  const taxRate = Number(row.taxRate) || 0
  const receiveQty = Number(row.receiveQty) || 0

  // 不含税进价 = 含税进价 / (1 + 税率/100)
  if (taxRate > 0) {
    row.taxExPrice = Number((taxInPrice / (1 + taxRate / 100)).toFixed(4))
  } else {
    row.taxExPrice = taxInPrice
  }

  // 价税合计 = 含税进价 * 收货件数
  row.grossAmount = Number((taxInPrice * receiveQty).toFixed(2))
}

// ==================== Formatters ====================
const formatMoney = (val) => {
  if (val == null || isNaN(val)) return '-'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// ==================== Data Loaders ====================
const loadPartners = async () => {
  loadingPartners.value = true
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 500 }).catch(() => ({ data: { records: [] } }))
    partnerOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) {
    console.error('加载供应商失败', e)
  } finally {
    loadingPartners.value = false
  }
}

const loadOrders = async () => {
  loadingOrders.value = true
  try {
    const res = await getPurchaseOrderPage({ pageNum: 1, pageSize: 200 }).catch(() => ({ data: { records: [] } }))
    orderOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) {
    console.error('加载采购订单失败', e)
  } finally {
    loadingOrders.value = false
  }
}

const loadContracts = async () => {
  loadingContracts.value = true
  try {
    const res = await getPurchaseContractPage({ pageNum: 1, pageSize: 200 }).catch(() => ({ data: { records: [] } }))
    contractOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) {
    console.error('加载采购合同失败', e)
  } finally {
    loadingContracts.value = false
  }
}

const loadWarehouses = async () => {
  try {
    const res = await getLocationList()
    warehouseAllOptions.value = (res.code === 200 ? res.data : res) || []
  } catch (e) {
    console.error('加载库位失败', e)
  }
}

// ==================== Event Handlers ====================
const handlePartnerChange = (partnerId) => {
  const partner = partnerOptions.value.find(p => String(p.id) === String(partnerId))
  formData.partnerName = partner ? (partner.merchantName || '') : ''
}

const handleOrderChange = (orderId) => {
  const order = orderOptions.value.find(o => String(o.id) === String(orderId))
  formData.purchaseOrderNo = order ? (order.orderNo || '') : ''
}

const handleShopChange = () => {
  // Clear warehouse selection when shop changes
  formData.warehouseId = null
  const shop = shopOptions.value.find(s => String(s.id) === String(formData.shopId))
  formData.orderDept = shop ? (shop.deptName || '') : ''
}

const handleProductSelected = (products) => {
  if (!products || products.length === 0) return
  for (const p of products) {
    const exists = formData.items.some(item =>
      String(item.productId) === String(p.id) ||
      (item.skuCode && item.skuCode === (p.productCode || ''))
    )
    if (exists) continue

    formData.items.push({
      id: null,
      productId: p.id,
      skuCode: p.productCode || '',
      skuBarcode: p.barcode || '',
      productName: p.productName || '',
      orderQty: 0,
      receiveQty: 0,
      taxInPrice: p.purchasePrice || 0,
      taxExPrice: 0,
      retailPrice: p.retailPrice || 0,
      taxRate: p.inputTaxRate || 13,
      grossAmount: 0,
      isGift: 0,
      productionDate: '',
      expiryDate: ''
    })

    const lastItem = formData.items[formData.items.length - 1]
    calcRowAmounts(lastItem)
  }
}

const handleAddEmptyRow = () => {
  formData.items.push({
    id: null,
    productId: null,
    skuCode: '',
    skuBarcode: '',
    productName: '',
    orderQty: 0,
    receiveQty: 0,
    taxInPrice: 0,
    taxExPrice: 0,
    retailPrice: 0,
    taxRate: 13,
    grossAmount: 0,
    isGift: 0,
    productionDate: '',
    expiryDate: ''
  })
}

/** 拆批次：将当前行的数量清零，插入一个相同商品的新行 */
const handleSplitBatch = (index) => {
  const row = formData.items[index]
  if (!row.skuCode && !row.productName) {
    ElMessage.warning('请先选择商品再拆批次')
    return
  }
  const newRow = {
    ...JSON.parse(JSON.stringify(row)),
    id: null,
    receiveQty: 0,
    grossAmount: 0,
    productionDate: '',
    expiryDate: ''
  }
  formData.items.splice(index + 1, 0, newRow)
  ElMessage.success('已拆行，请分别填写数量和保质期')
}

// ==================== Load Detail ====================
const loadDetail = async (id) => {
  try {
    const res = await getInboundDetail(id)
    const data = res.code === 200 ? res.data : res
    if (!data) return

    Object.assign(formData, {
      id: data.id,
      inboundNo: data.inboundNo || '',
      orderType: data.orderType || 'NORMAL',
      businessMode: data.businessMode || 'PURCHASE',
      sourceNo: data.sourceNo || '',
      partnerId: data.partnerId,
      partnerName: data.partnerName || '',
      purchaseOrderId: data.purchaseOrderId,
      purchaseOrderNo: data.purchaseOrderNo || '',
      contractId: data.contractId,
      contractNo: data.contractNo || '',
      buyer: data.buyer || '',
      shopId: data.shopId,
      warehouseId: data.warehouseId,
      inboundDate: data.inboundDate || '',
      orderDept: data.orderDept || '',
      validStartDate: data.validStartDate || '',
      validEndDate: data.validEndDate || '',
      remark: data.remark || '',
      status: data.status || 'DRAFT',
      items: (data.items || []).map(item => ({
        id: item.id,
        productId: item.productId,
        skuCode: item.skuCode || '',
        skuBarcode: item.skuBarcode || '',
        productName: item.productName || '',
        orderQty: item.orderQty || 0,
        receiveQty: item.receiveQty || item.qty || 0,
        taxInPrice: item.taxInPrice || 0,
        taxExPrice: item.taxExPrice || 0,
        retailPrice: item.retailPrice || 0,
        taxRate: item.taxRate != null ? item.taxRate : 13,
        grossAmount: item.grossAmount || 0
      }))
    })
  } catch (e) {
    console.error('加载入库单详情失败', e)
    ElMessage.error('加载入库单详情失败')
  }
}

// ==================== Form Actions ====================
const buildSubmitData = () => {
  return {
    id: formData.id,
    inboundNo: formData.inboundNo,
    orderType: formData.orderType,
    businessMode: formData.businessMode,
    sourceNo: formData.sourceNo,
    partnerId: formData.partnerId,
    partnerName: formData.partnerName,
    purchaseOrderId: formData.purchaseOrderId,
    purchaseOrderNo: formData.purchaseOrderNo,
    contractId: formData.contractId,
    contractNo: formData.contractNo,
    buyer: formData.buyer,
    shopId: formData.shopId,
    warehouseId: formData.warehouseId,
    inboundDate: formData.inboundDate,
    orderDept: formData.orderDept,
    validStartDate: formData.validStartDate,
    validEndDate: formData.validEndDate,
    remark: formData.remark,
    items: formData.items.map(item => ({
      id: item.id,
      productId: item.productId,
      skuCode: item.skuCode,
      skuBarcode: item.skuBarcode,
      productName: item.productName,
      orderQty: item.orderQty,
      receiveQty: item.receiveQty,
      taxInPrice: item.taxInPrice,
      taxExPrice: item.taxExPrice,
      retailPrice: item.retailPrice,
      taxRate: item.taxRate,
      grossAmount: item.grossAmount,
      isGift: item.isGift || 0,
      productionDate: item.productionDate || null,
      expiryDate: item.expiryDate || null
    }))
  }
}

const handleSaveDraft = async () => {
  try {
    await formRef.value?.validate().catch(() => null)
  } catch { /* draft allows partial form */ }
  submitting.value = true
  try {
    const data = buildSubmitData()
    data.status = 'DRAFT'
    if (isEdit.value && formData.id) {
      data.id = formData.id
      await updateInbound(data)
    } else {
      await createInbound(data)
    }
    ElMessage.success('草稿保存成功')
    emit('success')
    handleClose()
  } catch (e) {
    console.error('保存草稿失败', e)
    ElMessage.error(e.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    ElMessage.warning('请填写必填项')
    return
  }
  if (formData.items.length === 0) {
    ElMessage.warning('请至少添加一条商品明细')
    return
  }
  submitting.value = true
  try {
    const data = buildSubmitData()
    let savedId = formData.id

    // Step 1: save or update
    if (isEdit.value && formData.id) {
      data.id = formData.id
      data.status = 'DRAFT'
      await updateInbound(data)
      savedId = formData.id
    } else {
      data.status = 'DRAFT'
      const res = await createInbound(data)
      savedId = (res.code === 200 ? res.data?.id : res?.id) || savedId
    }

    // Step 2: submit for review
    if (savedId) {
      await submitInbound(savedId)
    }

    ElMessage.success('提交审核成功')
    emit('success')
    handleClose()
  } catch (e) {
    console.error('提交审核失败', e)
    ElMessage.error(e.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

const handleClose = () => {
  emit('update:visible', false)
  nextTick(() => {
    Object.assign(formData, createDefaultForm())
    skuSearchKeyword.value = ''
    if (formRef.value) {
      formRef.value.resetFields()
    }
  })
}

// ==================== Watchers ====================
watch(() => props.visible, async (val) => {
  if (!val) return

  // Load dropdown data
  loadPartners()
  loadOrders()
  loadContracts()
  loadWarehouses()

  // Load detail for edit/view mode
  if ((isEdit.value || isView.value) && props.inboundId) {
    await loadDetail(props.inboundId)
  }
})
</script>

<style lang="scss" scoped>
.inbound-form-dialog {
  :deep(.el-dialog__body) {
    padding: 16px 20px;
    max-height: calc(90vh - 140px);
    overflow-y: auto;
  }
}

.form-section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 8px 0;
  margin: 12px 0 8px;
  border-bottom: 1px solid var(--border-light);
  overflow: hidden;

  &:first-child {
    margin-top: 0;
  }
}

.summary-bar {
  display: flex;
  gap: 0;
  background: var(--bg-muted, #f5f7fa);
  border-radius: 8px;
  overflow: hidden;
  margin: 12px 0;
  align-items: center;

  .summary-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 10px 8px;
    border-right: 1px solid var(--border-light);
    min-width: 0;

    &:last-child {
      border-right: none;
      flex: 1.2;
      flex-direction: row;
      gap: 8px;
      justify-content: center;
    }

    &.highlight {
      background: var(--el-color-primary-light-9);
      .summary-value {
        color: var(--el-color-primary);
        font-size: 18px;
      }
    }
  }

  .summary-label {
    font-size: 12px;
    color: var(--text-secondary);
    margin-bottom: 4px;
    white-space: nowrap;
  }

  .summary-value {
    font-size: 16px;
    font-weight: 600;
    color: var(--text-primary);
  }
}

.items-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 12px 0 8px;

  .items-toolbar-title {
    font-size: 14px;
    font-weight: 600;
  }
}

.code-col {
  font-family: 'SF Mono', 'Menlo', 'Consolas', monospace;
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
