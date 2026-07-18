<template>
  <div class="page-container">
    <!-- ========== 列表模式 ========== -->
    <div v-if="!showForm">
      <div class="filter-section">
        <el-form :inline="true" :model="queryParams" size="default">
          <el-form-item label="退货单号">
            <el-input v-model="queryParams.returnNo" placeholder="请输入退货单号" clearable style="width: 180px" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="供应商">
            <el-select v-model="queryParams.partnerId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
              <el-option v-for="p in partnerOptions" :key="p.id" :label="p.merchantName" :value="p.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px" :teleported="false">
              <el-option label="草稿" value="DRAFT" />
              <el-option label="已审核" value="APPROVED" />
              <el-option label="已确认" value="CONFIRMED" />
              <el-option label="已取消" value="CANCELLED" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery"><Search :size="14" /> 搜索</el-button>
            <el-button @click="resetQuery"><RefreshCcw :size="14" /> 重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="toolbar-section">
        <el-button type="primary" @click="handleAdd"><Plus :size="14" /> 新增退货</el-button>
        <el-button @click="importVisible = true">
          <FileUp :size="14" /> 导入
        </el-button>
        <ImportExcelDialog
          v-model:visible="importVisible"
          title="导入采购退货"
          upload-url="/api/self/purchase-return/import"
          template-url="/api/self/purchase-return/import-template"
          @success="loadData"
        />
      </div>

      <el-table v-loading="loading" :data="tableData" border stripe size="small" style="width: 100%" show-summary :summary-method="listSummary">
        <el-table-column prop="returnNo" label="退货单号" width="180" show-overflow-tooltip>
          <template #default="{ row }"><span class="code-col">{{ row.returnNo }}</span></template>
        </el-table-column>
        <el-table-column prop="contractNo" label="合同号" width="170" show-overflow-tooltip>
          <template #default="{ row }"><span class="code-col">{{ row.contractNo || '-' }}</span></template>
        </el-table-column>
        <el-table-column prop="supplierName" label="供应商" min-width="130" show-overflow-tooltip />
        <el-table-column prop="storeName" label="门店" width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ row.storeName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="deptName" label="部门" width="100" show-overflow-tooltip>
          <template #default="{ row }">{{ row.deptName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="totalQty" label="退货数量" width="90" align="right">
          <template #default="{ row }">{{ row.totalQty || 0 }}</template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="退货金额(含税)" width="120" align="right">
          <template #default="{ row }">
            <span v-if="row.totalAmount != null">{{ Number(row.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalTaxAmount" label="税额" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.totalTaxAmount != null">{{ Number(row.totalTaxAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalNetAmount" label="退货金额" width="110" align="right">
          <template #default="{ row }">
            <span v-if="row.totalNetAmount != null">{{ Number(row.totalNetAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="plain">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="returnDate" label="退货日期" width="110" align="center" />
        <el-table-column label="操作" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleView(row)">
              <Eye :size="13" /> 查看
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleRowCommand(cmd, row)">
              <el-button link size="small" style="margin-left: 4px;">
                <MoreVertical :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="edit">编辑</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="submit">提交审核</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'APPROVED'" command="confirm">确认退货</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'APPROVED'" command="cancel">取消</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="delete" divided>删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-section">
        <el-pagination v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize" :page-sizes="[10,20,50,100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="loadData" @current-change="loadData" />
      </div>
    </div>

    <!-- ========== 详情/表单模式 ========== -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="form-header">
            <div class="header-left">
              <el-button @click="handleBack"><ArrowLeft :size="14" /> 返回列表</el-button>
              <span class="record-code">{{ formData.returnNo || '新增采购退货' }}</span>
              <el-tag v-if="formData.status" :type="statusTagType(formData.status)" size="small" effect="plain">{{ statusLabel(formData.status) }}</el-tag>
            </div>
            <div class="header-right">
              <el-button v-if="!isEditing && editingId && formData.status === 'DRAFT'" type="primary" @click="isEditing = true"><Pencil :size="14" /> 编辑</el-button>
              <el-button v-if="!isEditing && editingId && formData.status === 'DRAFT'" type="warning" @click="handleSubmitFromDetail">提交审核</el-button>
              <el-button v-if="!isEditing && editingId && formData.status === 'APPROVED'" type="success" @click="handleConfirmFromDetail">确认退货</el-button>
              <el-button v-if="!isEditing && editingId && formData.status === 'APPROVED'" @click="handleCancelFromDetail">取消</el-button>
              <el-button v-if="isEditing" @click="handleCancelEdit">取消</el-button>
              <el-button v-if="isEditing" type="primary" :loading="saving" @click="handleSave"><Save :size="14" /> 保存</el-button>
            </div>
          </div>
        </template>

        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px" :disabled="!isEditing">
          <!-- 基本信息 -->
          <div class="section-title">基本信息</div>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="合同号" prop="contractId">
                <el-select v-model="formData.contractId" placeholder="请选择合同" filterable style="width: 100%" :teleported="false" :loading="loadingContracts" @change="handleContractChange">
                  <el-option v-for="c in contractOptions" :key="c.id" :label="c.contractNo" :value="c.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="供应商" prop="supplierName">
                <el-input v-model="formData.supplierName" disabled placeholder="自动带出" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="退货日期" prop="returnDate">
                <el-date-picker v-model="formData.returnDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择退货日期" style="width: 100%" :teleported="false" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="门店" prop="orgName">
                <el-input v-model="formData.orgName" disabled placeholder="合同带出" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="经营方式" prop="bizMode">
                <el-input :value="formData.bizMode === 'CONSIGN' ? '代销' : '自营采购'" disabled />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="退货原因" prop="returnReason">
                <el-input v-model="formData.returnReason" placeholder="请输入退货原因" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="16">
              <el-form-item label="备注">
                <el-input v-model="formData.remark" placeholder="请输入备注" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 选择退货商品按钮（合同选完后、编辑模式显示） -->
          <template v-if="contractProducts.length > 0">
            <div class="section-title">
              <span>退货商品</span>
              <el-button v-if="isEditing" type="primary" size="small" style="margin-left: 12px" @click="openProductSelect">
                <Plus :size="14" /> 选择退货商品
              </el-button>
            </div>

            <!-- 已选退货商品主表 -->
            <template v-if="selectedProducts.length > 0">
              <el-table
                ref="selectedProductTableRef"
                :data="selectedProducts"
                border
                size="small"
                style="width: 100%; margin-bottom: 12px"
                highlight-current-row
                show-summary
                :summary-method="productSummary"
                @row-click="handleProductRowClick"
              >
                <el-table-column prop="skuCode" label="SKU编码" min-width="120" show-overflow-tooltip>
                  <template #default="{ row }">{{ row.skuCode || row.productCode || '-' }}</template>
                </el-table-column>
                <el-table-column label="SKU条码" width="140" show-overflow-tooltip>
                  <template #default="{ row }">{{ getProductBarcode(row) }}</template>
                </el-table-column>
                <el-table-column prop="productName" label="商品名称" min-width="140" show-overflow-tooltip>
                  <template #default="{ row }">{{ row.skuName || row.productName || '-' }}</template>
                </el-table-column>
                <el-table-column label="零售价" width="100" align="right">
                  <template #default="{ row }">{{ fmtMoney(lookupStock(row)?.retailPrice) }}</template>
                </el-table-column>
                <el-table-column label="库存数量" width="100" align="right">
                  <template #default="{ row }">{{ lookupStock(row)?.stockQty ?? '-' }}</template>
                </el-table-column>
                <el-table-column label="退货数量" width="100" align="right">
                  <template #default="{ row }">
                    <span :class="{ 'text-danger': isOverQty(row) }">{{ productReturnQty(row) }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="退货金额" width="110" align="right">
                  <template #default="{ row }">{{ productReturnAmount(row) }}</template>
                </el-table-column>
                <el-table-column label="税额" width="100" align="right">
                  <template #default="{ row }">{{ productTaxAmount(row) }}</template>
                </el-table-column>
                <el-table-column label="退货金额(含税)" width="130" align="right">
                  <template #default="{ row }">{{ productTaxInclusiveAmount(row) }}</template>
                </el-table-column>
                <el-table-column v-if="isEditing" label="操作" width="70" align="center">
                  <template #default="{ row }">
                    <el-button link type="danger" size="small" @click.stop="removeProduct(row)">移除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </template>
            <div v-else style="color: var(--text-secondary); font-size: 13px; padding: 8px 0;">
              请点击"选择退货商品"按钮添加要退货的商品
            </div>
          </template>

          <!-- 批次明细区（点击某商品后显示） -->
          <template v-if="activeProduct">
            <div class="section-title">
              <span>{{ activeProduct.skuName || activeProduct.productName }} — 退货批次明细</span>
              <el-button v-if="isEditing" type="primary" size="small" style="margin-left: 12px" @click="fillAllBatchQty">全部填充</el-button>
            </div>
            <el-table :data="activeProductBatches" border size="small" style="width: 100%" show-summary :summary-method="batchSummary">
              <el-table-column prop="batchNo" label="批次号" width="130" show-overflow-tooltip>
                <template #default="{ row }"><span class="code-col">{{ row.batchNo || '-' }}</span></template>
              </el-table-column>
              <el-table-column prop="skuBarcode" label="SKU条码" width="130" show-overflow-tooltip>
                <template #default="{ row }">{{ row.skuBarcode || '-' }}</template>
              </el-table-column>
              <el-table-column prop="inboundNo" label="入库单单号" width="150" show-overflow-tooltip>
                <template #default="{ row }"><span class="code-col">{{ row.inboundNo || '-' }}</span></template>
              </el-table-column>
              <el-table-column prop="inboundDate" label="入库日期" width="110" align="center" />
              <el-table-column prop="deptName" label="部门" width="100" show-overflow-tooltip>
                <template #default="{ row }">{{ row.deptName || '-' }}</template>
              </el-table-column>
              <el-table-column prop="warehouseName" label="库位" min-width="120" show-overflow-tooltip>
                <template #default="{ row }">{{ row.warehouseName || '-' }}</template>
              </el-table-column>
              <el-table-column prop="remainingQty" label="库存数量" width="100" align="right">
                <template #default="{ row }">{{ row.remainingQty || 0 }}</template>
              </el-table-column>
              <el-table-column prop="returnQty" label="退货数量" width="150" align="center">
                <template #default="{ row }">
                  <div style="display:flex;align-items:center;gap:4px;justify-content:center">
                    <el-input-number v-if="isEditing" v-model="row.returnQty" :min="0" :max="row.remainingQty || 0" :controls="false" size="small" style="width: 80px" @change="handleQtyChange(row)" />
                    <span v-else>{{ row.returnQty || 0 }}</span>
                    <el-button v-if="isEditing" type="primary" link size="small" @click="fillBatchQty(row)" title="填充本行">填充</el-button>
                  </div>
                </template>
              </el-table-column>
              <el-table-column prop="unitCost" label="批次成本" width="100" align="right">
                <template #default="{ row }">{{ row.unitCost != null ? Number(row.unitCost).toFixed(2) : '-' }}</template>
              </el-table-column>
              <el-table-column prop="taxRate" label="税率" width="80" align="center">
                <template #default="{ row }">{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</template>
              </el-table-column>
              <el-table-column property="netAmount" label="退货金额" width="110" align="right">
                <template #default="{ row }">{{ row.netAmount != null ? Number(row.netAmount).toFixed(2) : '0.00' }}</template>
              </el-table-column>
              <el-table-column property="taxAmount" label="税额" width="100" align="right">
                <template #default="{ row }">{{ row.taxAmount != null ? Number(row.taxAmount).toFixed(2) : '0.00' }}</template>
              </el-table-column>
              <el-table-column property="grossAmount" label="退货金额(含税)" width="130" align="right">
                <template #default="{ row }">{{ row.grossAmount != null ? Number(row.grossAmount).toFixed(2) : '0.00' }}</template>
              </el-table-column>
            </el-table>
          </template>
        </el-form>
      </el-card>

      <!-- 合同商品选择弹窗 -->
      <el-dialog v-model="productSelectVisible" title="选择退货商品" width="1000px" append-to-body :close-on-click-modal="false">
        <div class="filter-section" style="margin-bottom: 12px; border: 1px solid var(--border-light); border-radius: 8px;">
          <el-form :inline="true" :model="dialogQuery" size="default" @submit.prevent>
            <el-form-item label="商品编码">
              <el-input v-model="dialogQuery.productCode" placeholder="商品编码" clearable style="width: 120px" @keyup.enter="dialogQuery.pageNum = 1" />
            </el-form-item>
            <el-form-item label="SKU编码">
              <el-input v-model="dialogQuery.skuCode" placeholder="SKU编码" clearable style="width: 120px" @keyup.enter="dialogQuery.pageNum = 1" />
            </el-form-item>
            <el-form-item label="SKU条码">
              <el-input v-model="dialogQuery.skuBarcode" placeholder="SKU条码" clearable style="width: 120px" @keyup.enter="dialogQuery.pageNum = 1" />
            </el-form-item>
            <el-form-item label="名称">
              <el-input v-model="dialogQuery.keyword" placeholder="商品名称" clearable style="width: 140px" @keyup.enter="dialogQuery.pageNum = 1">
                <template #prefix><Search :size="14" /></template>
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-button @click="dialogQuery.pageNum = 1"><RefreshCcw :size="14" /> 重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <el-table ref="dialogTableRef" :data="pagedDialogItems" border size="small" max-height="350" @selection-change="handleDialogSelect">
          <el-table-column type="selection" width="40" />
          <el-table-column prop="productCode" label="商品编码" width="100" show-overflow-tooltip />
          <el-table-column prop="skuCode" label="SKU编码" width="100" show-overflow-tooltip />
          <el-table-column label="SKU条码" width="120" show-overflow-tooltip>
            <template #default="{ row }">{{ row.skuBarcode || '-' }}</template>
          </el-table-column>
          <el-table-column prop="productName" label="商品名称" min-width="120" show-overflow-tooltip />
          <el-table-column prop="specification" label="规格" width="80" show-overflow-tooltip>
            <template #default="{ row }">{{ row.specification || row.specValues || '-' }}</template>
          </el-table-column>
          <el-table-column label="零售价" width="90" align="right">
            <template #default="{ row }">{{ fmtMoney(lookupStock(row)?.retailPrice) }}</template>
          </el-table-column>
          <el-table-column label="库存数量" width="90" align="right">
            <template #default="{ row }">{{ lookupStock(row)?.stockQty ?? '-' }}</template>
          </el-table-column>
          <el-table-column label="库存金额" width="100" align="right">
            <template #default="{ row }">{{ fmtMoney(lookupStock(row)?.stockAmount) }}</template>
          </el-table-column>
        </el-table>
        <div style="display:flex;justify-content:space-between;align-items:center;margin-top:12px;">
          <el-pagination
            v-model:current-page="dialogQuery.pageNum"
            v-model:page-size="dialogQuery.pageSize"
            :total="filteredDialogTotal"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            size="small"
          />
          <div style="display:flex;gap:8px;align-items:center;">
            <span v-if="dialogSelectedRows.length" style="font-size:13px;color:var(--text-secondary);">已选 <b>{{ dialogSelectedRows.length }}</b> 项</span>
            <el-button @click="productSelectVisible = false">取消</el-button>
            <el-button type="primary" :disabled="dialogSelectedRows.length === 0" @click="confirmProductSelect">确定</el-button>
          </div>
        </div>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Pencil, Save } from 'lucide-vue-next'
import {
  getPurchaseReturnPage, createPurchaseReturn, getPurchaseReturnDetail,
  submitPurchaseReturn, confirmPurchaseReturn, cancelPurchaseReturn, deletePurchaseReturn,
  getPurchaseContractPage, getAvailableBatches
} from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'
import { getOrganizationList } from '@/api/organization'
import { useContractSelection } from '../composables/useContractSelection'
import { useUserStore } from '@/stores/user'
import ImportExcelDialog from './components/ImportExcelDialog.vue'

// ==================== 合同选择 composable ====================
const { contractItems, supplierLocked, onContractChange, selectedContract, resetContractData } = useContractSelection()

// ==================== 列表相关状态 ====================
const showForm = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const saving = ref(false)
const loading = ref(false)
const loadingContracts = ref(false)
const importVisible = ref(false)
const tableData = ref([])
const total = ref(0)
const queryParams = reactive({ pageNum: 1, pageSize: 20, returnNo: '', partnerId: null, status: null })

const partnerOptions = ref([])
const contractOptions = ref([])
const orgList = ref([])

// ==================== 表单相关状态 ====================
const formRef = ref(null)
const selectedProductTableRef = ref(null)
const dialogTableRef = ref(null)
const contractProducts = ref([])   // 合同下全部商品（不直接展示）
const batchData = ref([])           // 所有已选商品的批次数据
const stockLookup = ref({})         // 选合同后立即加载的商品库存/价格 key=skuId

// 新增：弹窗 + 主从联动
const productSelectVisible = ref(false)
const selectedProducts = ref([])    // 已确认选中的商品
const activeProduct = ref(null)     // 当前点击选中的商品（用于联动批次）
const dialogSelectedRows = ref([])  // 弹窗内临时勾选

// 弹窗筛选
const dialogQuery = reactive({
  pageNum: 1,
  pageSize: 20,
  keyword: '',
  productCode: '',
  skuCode: '',
  skuBarcode: ''
})

// 弹窗筛选后列表
const filteredDialogItems = computed(() => {
  let list = contractProducts.value
  const q = dialogQuery
  if (q.keyword) {
    const kw = q.keyword.toLowerCase()
    list = list.filter(i => (i.productName || '').toLowerCase().includes(kw) || (i.skuName || '').toLowerCase().includes(kw))
  }
  if (q.productCode) {
    list = list.filter(i => (i.productCode || '').includes(q.productCode))
  }
  if (q.skuCode) {
    list = list.filter(i => (i.skuCode || '').includes(q.skuCode))
  }
  if (q.skuBarcode) {
    list = list.filter(i => (i.skuBarcode || '').includes(q.skuBarcode))
  }
  return list
})

const filteredDialogTotal = computed(() => filteredDialogItems.value.length)

const pagedDialogItems = computed(() => {
  const list = filteredDialogItems.value
  const start = (dialogQuery.pageNum - 1) * dialogQuery.pageSize
  return list.slice(start, start + dialogQuery.pageSize)
})

// 当前选中商品的批次（从 batchData 中过滤）
const activeProductBatches = computed(() => {
  if (!activeProduct.value) return []
  const pid = activeProduct.value.productId || activeProduct.value.skuId
  return batchData.value.filter(b => String(b.skuId) === String(pid))
})

const defaultFormData = () => ({
  returnNo: '', contractId: null, supplierId: null, supplierName: '',
  orgId: null, orgName: '', deptId: null, bizMode: 'PURCHASE',
  warehouseId: null, returnDate: '', returnReason: '', remark: '',
  status: 'DRAFT', items: []
})
const formData = reactive(defaultFormData())
const originalFormData = ref(null)

const formRules = {
  contractId: [{ required: true, message: '请选择合同', trigger: 'change' }],
  returnDate: [{ required: true, message: '请选择退货日期', trigger: 'change' }],
  returnReason: [{ required: true, message: '请输入退货原因', trigger: 'blur' }],
  supplierName: [{ required: true, message: '供应商不能为空', trigger: 'change' }],
  orgName: [{ required: true, message: '门店不能为空', trigger: 'change' }],
  bizMode: [{ required: true, message: '经营方式不能为空', trigger: 'change' }]
}

// ==================== 下拉加载 ====================
const loadPartners = async () => {
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 500 })
    partnerOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) { console.error(e) }
}

const loadContracts = async () => {
  loadingContracts.value = true
  try {
    const res = await getPurchaseContractPage({ pageNum: 1, pageSize: 500, status: 'ACTIVE' })
    contractOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) { console.error(e) } finally { loadingContracts.value = false }
}

const loadOrgs = async () => {
  try {
    const res = await getOrganizationList({ status: 1, pageNum: 1, pageSize: 500 })
    const raw = res.code === 200 ? res.data : res
    orgList.value = Array.isArray(raw) ? raw : (raw?.records || [])
  } catch (e) { console.error(e) }
}

// ==================== 列表相关 ====================
const statusTagType = (s) => ({ DRAFT: 'info', APPROVED: 'warning', CONFIRMED: 'success', CANCELLED: 'danger' }[s] || 'info')
const statusLabel = (s) => ({ DRAFT: '草稿', APPROVED: '已审核', CONFIRMED: '已确认', CANCELLED: '已取消' }[s] || s || '-')

const loadData = async () => {
  loading.value = true
  try {
    const res = await getPurchaseReturnPage(queryParams)
    if (res.code === 200 && res.data) { tableData.value = res.data.records || []; total.value = Number(res.data.total) || 0 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleQuery = () => { queryParams.pageNum = 1; loadData() }
const resetQuery = () => { queryParams.returnNo = ''; queryParams.partnerId = null; queryParams.status = null; queryParams.pageNum = 1; loadData() }

// ==================== 商品表动态查找函数 ====================
const fmtMoney = (val) => {
  if (val === null || val === undefined) return '-'
  return Number(val).toFixed(2)
}

const lookupStock = (productRow) => {
  const pid = productRow.productId || productRow.skuId
  return stockLookup.value[String(pid)] || null
}

const getProductBarcode = (row) => {
  const pid = String(row.productId || row.skuId)
  const batch = batchData.value.find(b => String(b.skuId) === pid && b.skuBarcode)
  return batch?.skuBarcode || '-'
}

const productReturnQty = (productRow) => {
  const pid = productRow.productId || productRow.skuId
  return batchData.value.filter(b => String(b.skuId) === String(pid)).reduce((s, b) => s + (Number(b.returnQty) || 0), 0)
}

const productReturnAmount = (productRow) => {
  const pid = productRow.productId || productRow.skuId
  const val = batchData.value.filter(b => String(b.skuId) === String(pid)).reduce((s, b) => s + (Number(b.netAmount) || 0), 0)
  return val ? val.toFixed(2) : '0.00'
}

const productTaxAmount = (productRow) => {
  const pid = productRow.productId || productRow.skuId
  const val = batchData.value.filter(b => String(b.skuId) === String(pid)).reduce((s, b) => s + (Number(b.taxAmount) || 0), 0)
  return val ? val.toFixed(2) : '0.00'
}

const productTaxInclusiveAmount = (productRow) => {
  const pid = productRow.productId || productRow.skuId
  const val = batchData.value.filter(b => String(b.skuId) === String(pid)).reduce((s, b) => s + (Number(b.grossAmount) || 0), 0)
  return val ? val.toFixed(2) : '0.00'
}

const isOverQty = (productRow) => {
  const stock = lookupStock(productRow)
  if (!stock || stock.stockQty == null) return false
  return productReturnQty(productRow) > Number(stock.stockQty)
}

// ==================== 合同变更 ====================
const handleContractChange = async (val) => {
  contractProducts.value = []
  batchData.value = []
  stockLookup.value = {}
  selectedProducts.value = []
  activeProduct.value = null

  if (!val) {
    formData.supplierId = null
    formData.supplierName = ''
    resetContractData()
    return
  }

  const result = await onContractChange(val, { allDepts: [], allShops: [] })
  if (result) {
    formData.supplierId = result.supplierId
    formData.supplierName = result.supplierName
    contractProducts.value = result.contractItems || []

    // 立即加载所有商品的库存/价格数据
    const allSkuIds = contractProducts.value.map(p => p.productId || p.skuId).filter(Boolean)
    if (allSkuIds.length && formData.contractId) {
      try {
        const res = await getAvailableBatches(formData.contractId, allSkuIds)
        const data = (res.code === 200 ? res.data : res) || []
        const map = {}
        data.forEach(b => {
          const key = String(b.skuId)
          if (!map[key]) map[key] = b
        })
        stockLookup.value = map

        // 从批次数据自动填充仓库和部门
        const firstBatch = data[0]
        if (firstBatch) {
          if (!formData.warehouseId && firstBatch.warehouseId) formData.warehouseId = firstBatch.warehouseId
          if (!formData.deptId && firstBatch.deptId) formData.deptId = firstBatch.deptId
        }
      } catch (e) {
        console.error('Load stock data failed:', e)
      }
    }

    // 合同带出门店和经营方式
    const contract = selectedContract.value
    if (contract) {
      formData.orgId = contract.orgId || result.orgId || null
      const org = orgList.value.find(o => String(o.id) === String(formData.orgId))
      formData.orgName = org ? org.orgName : ''
      formData.bizMode = 'PURCHASE'
    }
  }
}

// ==================== 弹窗：选择退货商品 ====================
const openProductSelect = () => {
  if (!contractProducts.value.length) {
    ElMessage.warning('请先选择合同')
    return
  }
  dialogQuery.keyword = ''
  dialogQuery.productCode = ''
  dialogQuery.skuCode = ''
  dialogQuery.skuBarcode = ''
  dialogQuery.pageNum = 1
  dialogSelectedRows.value = []
  productSelectVisible.value = true

  // 回显已选商品的勾选状态
  nextTick(() => {
    if (dialogTableRef.value) {
      dialogTableRef.value.clearSelection()
      contractProducts.value.forEach(row => {
        const pid = row.productId || row.skuId
        const exists = selectedProducts.value.some(p => String(p.productId || p.skuId) === String(pid))
        if (exists) {
          dialogTableRef.value.toggleRowSelection(row, true)
        }
      })
    }
  })
}

const handleDialogSelect = (rows) => {
  dialogSelectedRows.value = rows
}

const confirmProductSelect = async () => {
  if (!dialogSelectedRows.value.length) return

  // 计算新增的商品
  const existingIds = new Set(selectedProducts.value.map(p => String(p.productId || p.skuId)))
  const newProducts = dialogSelectedRows.value.filter(r => !existingIds.has(String(r.productId || r.skuId)))

  // 更新 selectedProducts：以弹窗勾选为准
  selectedProducts.value = [...dialogSelectedRows.value]

  // 移除不再选中的商品的批次
  const selectedIds = new Set(selectedProducts.value.map(p => String(p.productId || p.skuId)))
  batchData.value = batchData.value.filter(b => selectedIds.has(String(b.skuId)))

  // 为新增商品加载批次
  if (newProducts.length) {
    const newSkuIds = newProducts.map(p => p.productId || p.skuId).filter(Boolean)
    if (newSkuIds.length && formData.contractId) {
      try {
        const res = await getAvailableBatches(formData.contractId, newSkuIds)
        const data = (res.code === 200 ? res.data : res) || []
        // 按 inboundDate DESC 排序
        const newBatches = data.map(b => ({
          ...b,
          returnQty: 0,
          netAmount: 0,
          taxAmount: 0,
          grossAmount: 0
        })).sort((a, b) => {
          if (a.inboundDate && b.inboundDate) return b.inboundDate.localeCompare(a.inboundDate)
          return 0
        })
        batchData.value = [...batchData.value, ...newBatches]

        // 从批次数据自动填充仓库和部门
        const firstBatch = newBatches[0]
        if (firstBatch) {
          if (!formData.warehouseId && firstBatch.warehouseId) {
            formData.warehouseId = firstBatch.warehouseId
          }
          if (!formData.deptId && firstBatch.deptId) {
            formData.deptId = firstBatch.deptId
          }
        }
      } catch (e) {
        console.error('Load batch data failed:', e)
        ElMessage.error('加载批次失败')
      }
    }
  }

  activeProduct.value = null
  productSelectVisible.value = false

  // 如果只选了一个商品，自动选中
  if (selectedProducts.value.length === 1) {
    activeProduct.value = selectedProducts.value[0]
  }
}

// ==================== 已选商品主从联动 ====================
const handleProductRowClick = (row) => {
  activeProduct.value = row
}

const removeProduct = (row) => {
  const pid = String(row.productId || row.skuId)
  selectedProducts.value = selectedProducts.value.filter(p => String(p.productId || p.skuId) !== pid)
  batchData.value = batchData.value.filter(b => String(b.skuId) !== pid)
  if (activeProduct.value && String(activeProduct.value.productId || activeProduct.value.skuId) === pid) {
    activeProduct.value = null
  }
}

// ==================== 数量变更 → 计算金额 ====================
const handleQtyChange = (row) => {
  const max = Number(row.remainingQty) || 0
  if (Number(row.returnQty) > max) {
    ElMessage.warning(`退货数量不能超过库存数量 ${max}`)
    row.returnQty = max
  }
  // 校验同 SKU 总退货量
  const pid = row.skuId
  const totalReturnQty = batchData.value
    .filter(b => String(b.skuId) === String(pid))
    .reduce((s, b) => s + (Number(b.returnQty) || 0), 0)
  const stock = stockLookup.value[String(pid)]
  if (stock && stock.stockQty != null && totalReturnQty > Number(stock.stockQty)) {
    ElMessage.warning(`商品总退货数量 ${totalReturnQty} 超过库存数量 ${stock.stockQty}`)
  }
  const qty = Number(row.returnQty) || 0
  const cost = Number(row.unitCost) || 0
  const taxRate = Number(row.taxRate) || 0
  // unitCost 是不含税成本，grossAmount = 含税退货金额
  const netAmount = +(qty * cost).toFixed(2)
  const taxAmount = +(netAmount * taxRate / 100).toFixed(2)
  const grossAmount = +(netAmount + taxAmount).toFixed(2)
  row.netAmount = netAmount
  row.taxAmount = taxAmount
  row.grossAmount = grossAmount
}

const fillBatchQty = (row) => {
  row.returnQty = row.remainingQty || 0
  handleQtyChange(row)
}

const fillAllBatchQty = () => {
  if (!activeProduct.value) return
  const pid = String(activeProduct.value.productId || activeProduct.value.skuId)
  // 按 inboundDate DESC 填充（批次已经是倒序）
  let remainNeed = Infinity
  const stock = stockLookup.value[pid]
  if (stock && stock.stockQty != null) {
    remainNeed = Number(stock.stockQty)
  }
  activeProductBatches.value.forEach(b => {
    const fill = Math.min(Number(b.remainingQty) || 0, remainNeed)
    b.returnQty = fill
    const qty = Number(b.returnQty) || 0
    const cost = Number(b.unitCost) || 0
    const taxRate = Number(b.taxRate) || 0
    const netAmount = +(qty * cost).toFixed(2)
    const taxAmount = +(netAmount * taxRate / 100).toFixed(2)
    const grossAmount = +(netAmount + taxAmount).toFixed(2)
    b.netAmount = netAmount
    b.taxAmount = taxAmount
    b.grossAmount = grossAmount
    remainNeed -= fill
  })
}

const productSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = ''; return }
    if (index === 1) { sums[index] = '合计'; return }
    if (col.label === '退货数量') {
      sums[index] = data.reduce((s, r) => s + productReturnQty(r), 0)
    } else if (col.label === '退货金额') {
      const val = data.reduce((s, r) => s + parseMoney(productReturnAmount(r)), 0)
      sums[index] = val.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    } else if (col.label === '税额') {
      const val = data.reduce((s, r) => s + parseMoney(productTaxAmount(r)), 0)
      sums[index] = val.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    } else if (col.label === '退货金额(含税)') {
      const val = data.reduce((s, r) => s + parseMoney(productTaxInclusiveAmount(r)), 0)
      sums[index] = val.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    } else { sums[index] = '' }
  })
  return sums
}

const parseMoney = (val) => {
  if (val === null || val === undefined || val === '-') return 0
  return Number(String(val).replace(/[¥,]/g, '')) || 0
}

const batchSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = '合计'; return }
    if (col.property === 'returnQty') {
      const val = data.reduce((s, r) => s + (Number(r.returnQty) || 0), 0)
      sums[index] = val
    } else if (col.property === 'netAmount') {
      const val = data.reduce((s, r) => s + (Number(r.netAmount) || 0), 0)
      sums[index] = val.toFixed(2)
    } else if (col.property === 'taxAmount') {
      const val = data.reduce((s, r) => s + (Number(r.taxAmount) || 0), 0)
      sums[index] = val.toFixed(2)
    } else if (col.property === 'grossAmount') {
      const val = data.reduce((s, r) => s + (Number(r.grossAmount) || 0), 0)
      sums[index] = val.toFixed(2)
    } else {
      sums[index] = ''
    }
  })
  return sums
}

// ==================== 表单导航 ====================
const handleAdd = async () => {
  Object.assign(formData, defaultFormData())
  editingId.value = null
  isEditing.value = true
  originalFormData.value = null
  contractProducts.value = []
  batchData.value = []
  stockLookup.value = {}
  selectedProducts.value = []
  activeProduct.value = null
  showForm.value = true
  await loadContracts()
}

const handleView = async (row) => {
  try {
    const res = await getPurchaseReturnDetail(row.id)
    const data = (res.code === 200 ? res.data : res) || row
    Object.assign(formData, defaultFormData(), data)
    if (!Array.isArray(formData.items)) formData.items = []
    originalFormData.value = JSON.parse(JSON.stringify(formData))
    editingId.value = row.id
    isEditing.value = false
    showForm.value = true

    await loadContracts()

    // 如果有关联合同，加载合同商品
    if (data.contractId) {
      const result = await onContractChange(data.contractId, { allDepts: [], allShops: [] })
      if (result) {
        formData.supplierId = result.supplierId
        formData.supplierName = result.supplierName
        contractProducts.value = result.contractItems || []

        const contract = selectedContract.value
        if (contract) {
          formData.orgId = contract.orgId || result.orgId || null
          const org = orgList.value.find(o => String(o.id) === String(formData.orgId))
          formData.orgName = org ? org.orgName : data.orgName || ''
          formData.bizMode = 'PURCHASE'
        }

        // 加载库存价格数据
        const allSkuIds = contractProducts.value.map(p => p.productId || p.skuId).filter(Boolean)
        if (allSkuIds.length && data.contractId) {
          try {
            const res2 = await getAvailableBatches(data.contractId, allSkuIds)
            const batchRes = (res2.code === 200 ? res2.data : res2) || []
            const map = {}
            batchRes.forEach(b => {
              const key = String(b.skuId)
              if (!map[key]) map[key] = b
            })
            stockLookup.value = map
          } catch (e) { console.error(e) }
        }
      }

      // 用详情中的 items 构建已选商品 + 批次
      if (data.items && data.items.length) {
        // 去重得到已选商品列表
        const productMap = {}
        data.items.forEach(item => {
          const pid = item.skuId
          if (!productMap[pid]) {
            // 从 contractProducts 找到商品信息
            const cp = contractProducts.value.find(p => String(p.productId || p.skuId) === String(pid))
            productMap[pid] = cp || {
              productId: pid,
              productCode: item.skuCode || '',
              skuCode: item.skuCode || '',
              productName: item.skuName || item.productName || '',
              skuName: item.skuName || item.productName || ''
            }
          }
        })
        selectedProducts.value = Object.values(productMap)

        batchData.value = data.items.map(item => ({
          skuId: item.skuId,
          skuCode: item.skuCode || '',
          skuBarcode: item.skuBarcode || '',
          skuName: item.skuName || item.productName || '',
          specValues: item.specValues || '',
          batchNo: item.batchNo || '',
          inboundItemId: item.inboundItemId || null,
          inboundNo: item.inboundNo || '',
          inboundDate: item.inboundDate || '',
          deptName: item.deptName || '',
          warehouseName: item.warehouseName || '',
          remainingQty: item.remainingQty || item.qty || 0,
          returnQty: item.qty || 0,
          unitCost: item.unitCost || item.taxInclusivePrice || 0,
          taxInclusivePrice: item.taxInclusivePrice || 0,
          taxRate: item.taxRate || 0,
          netAmount: item.netAmount || 0,
          taxAmount: item.taxAmount || 0,
          grossAmount: item.grossAmount || 0
        }))

        // 如果只有一个商品，自动选中
        if (selectedProducts.value.length === 1) {
          activeProduct.value = selectedProducts.value[0]
        }
      }
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('加载退货详情失败')
  }
}

const handleEdit = async (row) => {
  await handleView(row)
  isEditing.value = true
}

const handleBack = () => {
  showForm.value = false
  Object.assign(formData, defaultFormData())
  editingId.value = null
  isEditing.value = false
  originalFormData.value = null
  contractProducts.value = []
  batchData.value = []
  stockLookup.value = {}
  selectedProducts.value = []
  activeProduct.value = null
  resetContractData()
  loadData()
}

const handleCancelEdit = () => {
  if (originalFormData.value) {
    Object.assign(formData, JSON.parse(JSON.stringify(originalFormData.value)))
  }
  isEditing.value = false
}

// ==================== 保存 ====================
const handleSave = async () => {
  try { await formRef.value.validate() } catch { return }

  // 过滤有退货数量的批次
  const returnItems = batchData.value.filter(b => Number(b.returnQty) > 0)
  if (!returnItems.length) {
    ElMessage.warning('请至少填写一条退货数量')
    return
  }

  // 校验：每个商品总退货量 ≤ stockQty
  for (const product of selectedProducts.value) {
    const pid = String(product.productId || product.skuId)
    const totalQty = batchData.value
      .filter(b => String(b.skuId) === pid)
      .reduce((s, b) => s + (Number(b.returnQty) || 0), 0)
    const stock = stockLookup.value[pid]
    if (stock && stock.stockQty != null && totalQty > Number(stock.stockQty)) {
      ElMessage.warning(`${product.skuName || product.productName} 退货总数量 ${totalQty} 超过库存数量 ${stock.stockQty}`)
      return
    }
  }

  saving.value = true
  try {
    const userStore = useUserStore()
    const submitData = {
      orgId: userStore.orgId,
      deptId: formData.deptId,
      contractId: formData.contractId,
      supplierId: formData.supplierId,
      supplierName: formData.supplierName,
      warehouseId: formData.warehouseId,
      returnDate: formData.returnDate,
      returnReason: formData.returnReason,
      remark: formData.remark,
      items: returnItems.map(b => ({
        batchNo: b.batchNo || '',
        skuId: b.skuId || b.productId || null,
        skuCode: b.skuCode || '',
        skuBarcode: b.skuBarcode || '',
        skuName: b.skuName || b.productName || '',
        specValues: b.specValues || '',
        inboundItemId: b.inboundItemId || null,
        qty: b.returnQty,
        taxInclusivePrice: b.taxInclusivePrice,
        taxRate: b.taxRate,
        netAmount: b.netAmount,
        taxAmount: b.taxAmount,
        grossAmount: b.grossAmount,
        inboundDate: b.inboundDate || '',
        deptName: b.deptName || '',
        warehouseName: b.warehouseName || ''
      }))
    }
    if (editingId.value) submitData.id = editingId.value

    await createPurchaseReturn(submitData)
    ElMessage.success('保存成功')
    handleBack()
  } catch (e) {
    console.error(e)
  } finally {
    saving.value = false
  }
}

// ==================== 删除 ====================
const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除退货单 ${row.returnNo}？`, '确认删除', { type: 'warning' })
    .then(async () => {
      await deletePurchaseReturn(row.id)
      ElMessage.success('删除成功')
      loadData()
    })
    .catch(() => {})
}

const handleRowCommand = async (cmd, row) => {
  try {
    if (cmd === 'edit') { handleEdit(row) }
    else if (cmd === 'submit') {
      await ElMessageBox.confirm('确定提交审核？', '提交审核', { type: 'warning' })
      await submitPurchaseReturn(row.id)
      ElMessage.success('提交成功')
      if (showForm.value) { handleView({ id: row.id }) } else { loadData() }
    } else if (cmd === 'confirm') {
      await ElMessageBox.confirm('确认退货将扣减库存并生成红字应付账单，确定？', '确认退货', { type: 'warning' })
      await confirmPurchaseReturn(row.id)
      ElMessage.success('退货确认成功')
      if (showForm.value) { handleView({ id: row.id }) } else { loadData() }
    } else if (cmd === 'cancel') {
      await ElMessageBox.confirm('确定取消该退货单？', '取消退货', { type: 'warning' })
      await cancelPurchaseReturn(row.id)
      ElMessage.success('已取消')
      if (showForm.value) { handleView({ id: row.id }) } else { loadData() }
    } else if (cmd === 'delete') { handleDelete(row) }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '操作失败')
  }
}

const handleSubmitFromDetail = () => {
  handleRowCommand('submit', { id: editingId.value, returnNo: formData.returnNo, status: formData.status })
}
const handleConfirmFromDetail = () => {
  handleRowCommand('confirm', { id: editingId.value, returnNo: formData.returnNo, status: formData.status })
}
const handleCancelFromDetail = () => {
  handleRowCommand('cancel', { id: editingId.value, returnNo: formData.returnNo, status: formData.status })
}

const listSummary = ({ columns, data }) => {
  const sums = []
  const numFields = ['totalQty', 'totalAmount', 'totalTaxAmount', 'totalNetAmount']
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = ''; return }
    if (index === 1) { sums[index] = '合计'; return }
    if (numFields.includes(col.property)) {
      const val = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0)
      sums[index] = col.property === 'totalQty' ? val : val.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    } else { sums[index] = '' }
  })
  return sums
}

// ==================== 初始化 ====================
onMounted(() => { loadData(); loadPartners(); loadOrgs() })
</script>

<style lang="scss" scoped>
.page-container { padding: 0; }
.filter-section { background: var(--bg-card); border-radius: 8px; border: 1px solid var(--border-light); padding: 16px 20px 4px; margin-bottom: 12px; }
.toolbar-section { margin-bottom: 12px; }
.pagination-section { display: flex; justify-content: flex-end; padding: 14px 0 4px; }
.code-col { font-family: 'SF Mono', 'Menlo', 'Consolas', monospace; color: var(--text-secondary); font-size: 12px; }

.form-page {
  .form-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; align-items: center; gap: 12px; } .header-right { display: flex; align-items: center; gap: 8px; } }
  .record-code { font-size: 16px; font-weight: 600; color: var(--text-primary); }
}

.section-title {
  display: flex; align-items: center; font-size: 14px; font-weight: 600; color: var(--text-primary);
  padding: 12px 0 8px; margin-bottom: 8px; border-bottom: 1px solid var(--border-light);
}

.text-danger {
  color: var(--danger);
  font-weight: 500;
}
</style>
