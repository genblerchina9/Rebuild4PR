<template>
  <div class="app-container">
    <!-- 搜索栏 -->
    <el-form :model="queryParams" :inline="true" class="search-form">
      <el-form-item :label="t('merchant.product.productCode')">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('common.inputPlaceholder')"
          clearable
          style="width: 200px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.product.category')">
        <el-tree-select
          v-model="queryParams.categoryId"
          :data="categoryTree"
          :props="{ label: 'typeName', value: 'id', children: 'children' }"
          :placeholder="t('merchant.product.categoryPlaceholder')"
          clearable
          check-strictly
          style="width: 180px"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.product.productType')">
        <el-select v-model="queryParams.productType" :placeholder="t('common.selectPlaceholder')" clearable style="width: 120px">
          <el-option :label="t('merchant.product.typeLease')" value="LEASE" />
          <el-option :label="t('merchant.product.typeJoint')" value="JOINT" />
          <el-option :label="t('merchant.product.typeSelf')" value="SELF" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.product.productStatus')">
        <el-select v-model="queryParams.status" :placeholder="t('common.selectPlaceholder')" clearable style="width: 120px">
          <el-option :label="t('merchant.product.enable')" :value="1" />
          <el-option :label="t('merchant.product.disable')" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">
          <template #icon><Search :size="14" /></template>
          {{ t('common.search') }}
        </el-button>
        <el-button @click="handleReset">
          <template #icon><RotateCcw :size="14" /></template>
          {{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain v-hasPermi="['merchant:product:add']" @click="handleAdd">
          <template #icon><Plus :size="14" /></template>
          {{ t('merchant.product.addProduct') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain v-hasPermi="['merchant:product:import']" @click="importVisible = true">
          <template #icon><FileSpreadsheet :size="14" /></template>
          {{ t('merchant.product.excelImport') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain v-hasPermi="['merchant:product:remove']" :disabled="selectedIds.length === 0" @click="handleBatchDelete">
          <template #icon><Trash2 :size="14" /></template>
          {{ t('merchant.product.batchDelete') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table
      v-loading="loading"
      :data="tableData"
      border
      stripe
      style="width: 100%"
      :row-class-name="getRowClassName"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="40" />

      <!-- 商品图片 -->
      <el-table-column :label="t('merchant.product.imageUrl')" width="60" align="center">
        <template #default="{ row }">
          <el-image
            v-if="row.imageUrl"
            :src="resolveImageUrl(row.imageUrl)"
            :preview-src-list="[resolveImageUrl(row.imageUrl)]"
            fit="cover"
            style="width: 36px; height: 36px; border-radius: 4px;"
            preview-teleported
          />
          <span v-else style="color: var(--el-text-color-placeholder); font-size: 12px;">-</span>
        </template>
      </el-table-column>

      <!-- 编码 -->
      <el-table-column :label="t('merchant.product.productCode')" prop="productCode" width="120" show-overflow-tooltip />

      <!-- 名称 -->
      <el-table-column :label="t('merchant.product.productName')" prop="productName" min-width="140" show-overflow-tooltip />

      <!-- 品类 -->
      <el-table-column :label="t('merchant.product.category')" prop="categoryName" width="100" show-overflow-tooltip>
        <template #default="{ row }">{{ row.categoryName || '-' }}</template>
      </el-table-column>

      <!-- 品牌 -->
      <el-table-column :label="t('merchant.product.brand')" prop="brandName" width="100" show-overflow-tooltip>
        <template #default="{ row }">{{ row.brandName || '-' }}</template>
      </el-table-column>

      <!-- 规格 -->
      <el-table-column :label="t('merchant.product.specification')" prop="specification" width="90" show-overflow-tooltip>
        <template #default="{ row }">{{ row.specification || '-' }}</template>
      </el-table-column>

      <!-- 单位 -->
      <el-table-column :label="t('merchant.product.unit')" prop="unit" width="60" align="center" />

      <!-- 类型 -->
      <el-table-column :label="t('merchant.product.productType')" width="70" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.productType === 'JOINT'" type="warning" size="small">{{ t('merchant.product.typeJoint') }}</el-tag>
          <el-tag v-else-if="row.productType === 'SELF'" type="success" size="small">{{ t('merchant.product.typeSelf') }}</el-tag>
          <el-tag v-else size="small">{{ t('merchant.product.typeLease') }}</el-tag>
        </template>
      </el-table-column>

      <!-- 商品状态 -->
      <el-table-column :label="t('merchant.product.productStatus')" width="80" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.status === 1" type="success" size="small">{{ t('merchant.product.enable') }}</el-tag>
          <el-tag v-else type="danger" size="small">{{ t('merchant.product.disable') }}</el-tag>
        </template>
      </el-table-column>

      <!-- 业务状态 -->
      <el-table-column :label="t('merchant.product.businessStatus')" width="100" align="center">
        <template #default="{ row }">
          <span v-if="row.businessStatus === 'ACTIVE'" class="status-dot status-active" />
          <span v-else-if="row.businessStatus === 'PARTIAL'" class="status-dot status-partial" />
          <span v-else-if="row.businessStatus === 'EXPIRED'" class="status-dot status-expired" />
          <span v-else class="status-dot status-unbound" />
          <span>{{ getBusinessStatusLabel(row.businessStatus) }}</span>
        </template>
      </el-table-column>

      <!-- 绑定合同数 -->
      <el-table-column :label="t('merchant.product.bindingCount')" width="80" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.bindingCount > 0" type="primary" size="small">{{ row.bindingCount }}</el-tag>
          <span v-else style="color: var(--el-text-color-placeholder);">0</span>
        </template>
      </el-table-column>

      <!-- 操作 -->
      <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" v-hasPermi="['merchant:product:edit']" @click="handleEdit(row)">{{ t('common.edit') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleRowCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more" @click.stop>
                <MoreVertical :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="toggleStatus">
                      <component :is="row.status === 1 ? 'XCircle' : 'CheckCircle'" :size="14" style="margin-right: 6px;" />
                    {{ row.status === 1 ? t('merchant.product.disable') : t('merchant.product.enable') }}
                  </el-dropdown-item>
                  <div v-hasPermi="['merchant:product:remove']">
                    <el-dropdown-item command="delete" divided>
                      <Trash2 :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                      {{ t('common.delete') }}
                    </el-dropdown-item>
                  </div>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="queryParams.page" v-model:page-size="queryParams.size"
      :page-sizes="[10, 20, 50, 100]" :total="total"
      layout="total, sizes, prev, pager, next, jumper"
      class="mt-pagination"
      @size-change="loadData" @current-change="loadData"
    />

    <!-- ========== 商品弹窗（自然属性 + 多合同绑定） ========== -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="850px" @close="resetDialogForm" destroy-on-close>
      <el-form ref="dialogFormRef" :model="dialogForm" :rules="dialogRules" label-width="90px">
        <!-- 基本信息区：左表单 + 右图片 -->
        <el-divider content-position="left">{{ t('merchant.product.basicInfo') }}</el-divider>
        <div class="dialog-basic-layout">
          <div class="dialog-basic-form">
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.productName')" prop="productName">
                  <el-input v-model="dialogForm.productName" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.productType')" prop="productType">
                  <el-select v-model="dialogForm.productType" style="width: 100%" :teleported="false">
                    <el-option :label="t('merchant.product.typeLease')" value="LEASE" />
                    <el-option :label="t('merchant.product.typeJoint')" value="JOINT" />
                    <el-option :label="t('merchant.product.typeSelf')" value="SELF" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.category')">
                  <el-tree-select
                    v-model="dialogForm.categoryId"
                    :data="categoryTree"
                    :props="{ label: 'typeName', value: 'id', children: 'children' }"
                    clearable check-strictly style="width: 100%" :teleported="false"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.brand')">
                  <el-select v-model="dialogForm.brandId" filterable clearable style="width: 100%" :teleported="false">
                    <el-option v-for="b in brandOptions" :key="b.id" :label="b.brandName" :value="b.id" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.barcode')">
                  <el-input v-model="dialogForm.barcode" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.sku')">
                  <el-input v-model="dialogForm.sku" clearable />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.specification')">
                  <el-input v-model="dialogForm.specification" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.unit')">
                  <el-select v-model="dialogForm.unit" style="width: 100%" :teleported="false">
                    <el-option v-for="u in unitOptions" :key="u.value" :label="u.label" :value="u.value" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item :label="t('merchant.product.productStatus')">
                  <el-switch v-model="dialogForm.status" :active-value="1" :inactive-value="0"
                    :active-text="t('merchant.product.enable')" :inactive-text="t('merchant.product.disable')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item :label="t('merchant.product.remark')">
              <el-input v-model="dialogForm.remark" type="textarea" :rows="2" />
            </el-form-item>
          </div>
          <!-- 右侧图片上传 -->
          <div class="dialog-basic-image">
            <el-upload
              class="image-uploader"
              action="/api/file/upload"
              :headers="{ Authorization: 'Bearer ' + authToken }"
              :show-file-list="false"
              :on-success="handleImageUploadSuccess"
              accept="image/*"
            >
              <el-image
                v-if="dialogForm.imageUrl"
                :src="resolveImageUrl(dialogForm.imageUrl)"
                fit="cover"
                class="uploaded-image"
              />
              <div v-else class="image-placeholder">
                <Upload :size="32" />
                <span>{{ t('merchant.product.imagePlaceholder') }}</span>
              </div>
            </el-upload>
          </div>
        </div>

        <!-- 合同绑定区 -->
        <el-divider content-position="left">
          {{ t('merchant.product.contractBinding') }}
          <el-tag type="info" size="small" style="margin-left: 8px;">{{ dialogBindings.length }}</el-tag>
        </el-divider>

        <el-table :data="dialogBindings" border size="small" style="width: 100%; margin-bottom: 12px;">
          <!-- 合同选择 -->
          <el-table-column :label="t('merchant.product.contractNo')" min-width="180">
            <template #default="{ row }">
              <el-select
                v-model="row.contractId"
                filterable clearable size="small" style="width: 100%"
                popper-class="table-inner-popper"
                :placeholder="t('merchant.product.selectContractPlaceholder')"
                :disabled="isContractExpired(row)"
                @change="(val) => handleBindingContractChange(row, val)"
              >
                <el-option
                  v-for="c in contractOptions"
                  :key="c.id"
                  :label="c.contractNo + (c.merchantName ? ' - ' + c.merchantName : '')"
                  :value="c.id"
                />
              </el-select>
            </template>
          </el-table-column>

          <!-- 铺位 -->
          <el-table-column :label="t('merchant.product.assetName')" width="100">
            <template #default="{ row }">
              <span>{{ row.assetName || '-' }}</span>
            </template>
          </el-table-column>

          <!-- 合同状态 -->
          <el-table-column :label="t('merchant.product.contractStatus')" width="85" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.contractStatus === 'ACTIVE'" type="success" size="small">{{ t('merchant.product.contractStatusActive') }}</el-tag>
              <el-tag v-else-if="row.contractStatus === 'EXPIRED'" type="danger" size="small">{{ t('merchant.product.contractStatusExpired') }}</el-tag>
              <el-tag v-else-if="row.contractStatus === 'TERMINATED'" type="info" size="small">{{ t('merchant.product.contractStatusTerminated') }}</el-tag>
              <el-tag v-else-if="row.contractStatus === 'PENDING'" type="warning" size="small">{{ t('merchant.product.contractStatusPending') }}</el-tag>
              <el-tag v-else-if="row.contractStatus" size="small">{{ row.contractStatus }}</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>

          <!-- 扣率 -->
          <el-table-column :label="t('merchant.product.commissionRate')" width="80" align="right">
            <template #default="{ row }">
              <el-input-number
                v-model="row.commissionRate" :min="0" :max="100" :precision="2" :controls="false" size="small"
                style="width: 65px" :disabled="isContractExpired(row)"
              />
            </template>
          </el-table-column>

          <!-- 零售价 -->
          <el-table-column :label="t('merchant.product.retailPrice')" width="90" align="right">
            <template #default="{ row }">
              <el-input-number
                v-model="row.retailPrice" :min="0" :precision="2" :controls="false" size="small"
                style="width: 75px" :disabled="isContractExpired(row)"
              />
            </template>
          </el-table-column>

          <!-- 成本价 -->
          <el-table-column :label="t('merchant.product.costPrice')" width="90" align="right">
            <template #default="{ row }">
              <el-input-number
                v-model="row.costPrice" :min="0" :precision="2" :controls="false" size="small"
                style="width: 75px" :disabled="isContractExpired(row)"
              />
            </template>
          </el-table-column>

          <!-- 结算方式 -->
          <el-table-column :label="t('merchant.product.settlementMethod')" width="100">
            <template #default="{ row }">
              <el-select v-model="row.settlementMethod" size="small" style="width: 100%"
                popper-class="table-inner-popper" :disabled="isContractExpired(row)">
                <el-option :label="t('merchant.product.settlementRent')" value="RENT" />
                <el-option :label="t('merchant.product.settlementCommission')" value="COMMISSION" />
                <el-option :label="t('merchant.product.settlementPurchase')" value="PURCHASE" />
              </el-select>
            </template>
          </el-table-column>

          <!-- 操作 -->
          <el-table-column width="60" align="center">
            <template #default="{ $index }">
              <el-button type="danger" link size="small" @click="handleRemoveBinding($index)">
                <Trash2 :size="14" />
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-button type="primary" link @click="handleAddBinding" style="margin-bottom: 8px;">
          <Plus :size="14" /> {{ t('merchant.product.addBinding') }}
        </el-button>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="dialogSaving" @click="handleDialogSave">{{ t('common.save') }}</el-button>
      </template>
    </el-dialog>

    <!-- ========== Excel导入弹窗 ========== -->
    <el-dialog v-model="importVisible" :title="t('merchant.product.importTitle')" width="650px" @close="resetImport">
      <el-steps :active="importStep" finish-status="success" align-center class="import-steps">
        <el-step :title="t('merchant.product.importStep1')" />
        <el-step :title="t('merchant.product.importStep2')" />
        <el-step :title="t('merchant.product.importStep3')" />
      </el-steps>
      <div v-show="importStep === 0" class="step-content">
        <div class="download-section">
          <FileSpreadsheet :size="48" class="file-icon" />
          <p>{{ t('merchant.product.importTemplateDesc') }}</p>
          <p class="import-merge-hint">{{ t('merchant.product.importMergeHint') }}</p>
          <el-button type="primary" @click="handleDownloadTemplate">
            <FileSpreadsheet :size="14" /> {{ t('merchant.product.downloadTemplate') }}
          </el-button>
        </div>
      </div>
      <div v-show="importStep === 1" class="step-content">
        <el-upload ref="uploadRef" class="upload-section" drag action="#" :auto-upload="false" :limit="1" accept=".xlsx,.xls,.csv" :on-change="handleFileChange" :on-remove="handleFileRemove">
          <FileSpreadsheet :size="40" />
          <div class="el-upload__text">{{ t('merchant.product.importUploadTip') }}</div>
        </el-upload>
      </div>
      <div v-show="importStep === 2" class="step-content">
        <div v-if="importValidating" class="validating-section">
          <el-icon class="is-loading"><RefreshCw /></el-icon>
          <span>{{ t('merchant.product.importValidating') }}</span>
        </div>
        <div v-else-if="importResult" class="result-section">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item :label="t('merchant.product.importTotalRows')">{{ importResult.totalRows }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.product.importValidRows')">
              <el-tag type="success" size="small">{{ importResult.validRows }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.product.importInvalidRows')">
              <el-tag :type="importResult.invalidRows > 0 ? 'danger' : 'info'" size="small">{{ importResult.invalidRows }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
          <div v-if="importResult.errors && importResult.errors.length > 0" class="error-list">
            <p class="error-title">{{ t('merchant.product.importErrorDetail') }}:</p>
            <el-table :data="importResult.errors" max-height="200" size="small" border>
              <el-table-column prop="row" label="Row" width="60" />
              <el-table-column prop="message" label="Error" />
            </el-table>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button v-if="importStep > 0" @click="importStep--">{{ t('common.prev') || '上一步' }}</el-button>
        <el-button v-if="importStep === 0" type="primary" @click="importStep = 1">{{ t('common.next') || '下一步' }}</el-button>
        <el-button v-if="importStep === 1 && importFile" type="primary" :loading="importValidating" @click="handleImportValidate">{{ t('common.next') || '下一步' }}</el-button>
        <el-button v-if="importStep === 2 && importResult && importResult.validRows > 0" type="primary" :loading="importSubmitting" @click="handleImportConfirm">
          {{ t('merchant.product.importStep4') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getProductPage, editProduct, saveWithBinding, batchSaveWithBinding, removeProduct } from '@/api/merchant/product'
import { getBindingsByProduct } from '@/api/merchant/productContract'
import { getBusinessTypeTree } from '@/api/system/businessType'
import { getBrandList } from '@/api/merchant/brand'
import { getActiveContractList } from '@/api/merchant/contract'
import { getToken } from '@/utils/auth'

const { t } = useI18n()
const authToken = computed(() => getToken() || '')

// ==================== 查询 ====================
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const selectedIds = ref([])
const queryParams = reactive({ page: 1, size: 20, keyword: '', categoryId: null, productType: null, status: null })

const unitOptions = computed(() => [
  { value: '件', label: t('merchant.product.unitPiece') },
  { value: 'kg', label: t('merchant.product.unitKg') },
  { value: '套', label: t('merchant.product.unitSet') },
  { value: '杯', label: t('merchant.product.unitCup') },
  { value: '份', label: t('merchant.product.unitPortion') },
  { value: '盒', label: t('merchant.product.unitBox') },
  { value: '瓶', label: t('merchant.product.unitBottle') },
])

const loadData = async () => {
  loading.value = true
  try {
    const res = await getProductPage(queryParams)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || []
      total.value = Number(res.data.total) || 0
    }
  } catch (e) {
    console.error('加载商品列表失败', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { queryParams.page = 1; loadData() }
const handleReset = () => {
  queryParams.keyword = ''; queryParams.categoryId = null; queryParams.productType = null; queryParams.status = null
  queryParams.page = 1; loadData()
}

// ==================== 下拉数据 ====================
const categoryTree = ref([])
const brandOptions = ref([])
const contractOptions = ref([])

const loadCategoryTree = async () => {
  try {
    const res = await getBusinessTypeTree()
    categoryTree.value = (res.code === 200 ? res.data : res) || []
  } catch (e) { console.error('加载品类树失败', e) }
}
const loadBrandOptions = async () => {
  try {
    const res = await getBrandList()
    brandOptions.value = (res.code === 200 ? res.data : res) || []
  } catch (e) { console.error('加载品牌列表失败', e) }
}
const loadContractOptions = async () => {
  try {
    const res = await getActiveContractList()
    contractOptions.value = (res.code === 200 ? res.data : res) || []
  } catch (e) { console.error('加载合同列表失败', e) }
}

// ==================== 业务状态 ====================
const getBusinessStatusLabel = (status) => {
  const map = {
    ACTIVE: t('merchant.product.businessStatusActive'),
    PARTIAL: t('merchant.product.businessStatusPartial'),
    EXPIRED: t('merchant.product.businessStatusExpired'),
    UNBOUND: t('merchant.product.businessStatusUnbound'),
  }
  return map[status] || t('merchant.product.businessStatusUnbound')
}

const getRowClassName = ({ row }) => {
  if (row.status === 0) return 'row-disabled'
  return ''
}

// 图片URL补全 /api 前缀
const resolveImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http') || url.startsWith('/api')) return url
  return '/api' + url
}

const isContractExpired = (row) => {
  return row.contractStatus === 'EXPIRED' || row.contractStatus === 'TERMINATED'
}

// ==================== 弹窗（自然属性 + 多合同绑定） ====================
const dialogVisible = ref(false)
const dialogSaving = ref(false)
const dialogFormRef = ref()
const dialogEditingId = ref(null)
const dialogBindings = ref([])
const dialogTitle = computed(() => dialogEditingId.value ? t('merchant.product.editProduct') : t('merchant.product.addProduct'))

const dialogForm = reactive({
  productName: '', productType: 'LEASE', categoryId: null, brandId: null,
  barcode: '', sku: '', specification: '', unit: '件', imageUrl: '', status: 1, remark: '',
})

const dialogRules = computed(() => ({
  productName: [{ required: true, message: t('merchant.product.productNameRequired'), trigger: 'blur' }],
  productType: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
}))

const resetDialogForm = () => {
  dialogEditingId.value = null
  dialogBindings.value = []
  Object.assign(dialogForm, {
    productName: '', productType: 'LEASE', categoryId: null, brandId: null,
    barcode: '', sku: '', specification: '', unit: '件', imageUrl: '', status: 1, remark: '',
  })
  dialogFormRef.value?.resetFields()
}

const handleAdd = () => {
  resetDialogForm()
  dialogVisible.value = true
}

const handleEdit = async (row) => {
  resetDialogForm()
  dialogEditingId.value = row.id
  Object.assign(dialogForm, {
    productName: row.productName, productType: row.productType,
    categoryId: row.categoryId, brandId: row.brandId,
    barcode: row.barcode, sku: row.sku, specification: row.specification,
    unit: row.unit, imageUrl: row.imageUrl, status: row.status, remark: row.remark,
  })
  // 加载该商品的所有合同绑定
  try {
    const res = await getBindingsByProduct(row.id)
    const list = (res.code === 200 ? res.data : res) || []
    dialogBindings.value = list.map(b => ({
      bindingId: b.id,
      contractId: b.contractId,
      merchantId: b.merchantId,
      commissionRate: b.commissionRate != null ? Number(b.commissionRate) : 0,
      retailPrice: b.retailPrice != null ? Number(b.retailPrice) : null,
      costPrice: b.costPrice != null ? Number(b.costPrice) : null,
      settlementMethod: b.settlementMethod || 'RENT',
      isDefault: b.isDefault,
      // 展示字段
      contractNo: b.contractNo,
      contractStatus: b.contractStatus,
      assetName: b.assetName,
      assetId: b.assetId,
      contractEnd: b.contractEnd,
      merchantName: b.merchantName,
    }))
  } catch (e) {
    console.error('加载商品绑定失败', e)
    dialogBindings.value = []
  }
  dialogVisible.value = true
}

// 合同选择变更 - 自动带出商户、扣率、铺位、状态
const handleBindingContractChange = (row, contractId) => {
  if (!contractId) {
    row.merchantId = null; row.commissionRate = 0
    row.assetName = ''; row.contractStatus = ''; row.merchantName = ''
    return
  }
  const c = contractOptions.value.find(x => String(x.id) === String(contractId))
  if (c) {
    row.merchantId = c.merchantId
    row.commissionRate = Number(c.commissionRate) || 0
    row.assetName = c.assetName || ''
    row.contractStatus = c.contractStatus || ''
    row.merchantName = c.merchantName || ''
    row.contractEnd = c.contractEnd || ''
  }
}

// 新增绑定行
const handleAddBinding = () => {
  dialogBindings.value.push({
    bindingId: null, contractId: null, merchantId: null,
    commissionRate: 0, retailPrice: null, costPrice: null,
    settlementMethod: 'RENT', isDefault: 0,
    contractNo: '', contractStatus: '', assetName: '', assetId: null, contractEnd: '', merchantName: '',
  })
}

// 移除绑定行
const handleRemoveBinding = (index) => {
  dialogBindings.value.splice(index, 1)
}

// 图片上传成功 — 返回的 url 是 /uploads/... 需要加 /api 前缀走代理
const handleImageUploadSuccess = (response) => {
  let url = ''
  if (response && response.code === 200 && response.data) {
    url = response.data.url || ''
  } else if (response && response.url) {
    url = response.url
  }
  if (url && !url.startsWith('/api')) {
    url = '/api' + url
  }
  dialogForm.imageUrl = url
}

// 保存
const handleDialogSave = async () => {
  try { await dialogFormRef.value.validate() } catch { return }
  dialogSaving.value = true
  try {
    const data = { ...dialogForm }
    if (dialogEditingId.value) data.id = dialogEditingId.value
    // 构建绑定列表（过滤掉未选合同的空行）
    data.bindings = dialogBindings.value
      .filter(b => b.contractId)
      .map(b => ({
        bindingId: b.bindingId || null,
        contractId: b.contractId,
        merchantId: b.merchantId,
        commissionRate: b.commissionRate,
        retailPrice: b.retailPrice,
        costPrice: b.costPrice,
        settlementMethod: b.settlementMethod,
        isDefault: b.isDefault || 0,
      }))
    await saveWithBinding(data)
    ElMessage.success(dialogEditingId.value ? t('merchant.common.editSuccess') : t('merchant.common.addSuccess'))
    dialogVisible.value = false
    loadData()
  } catch (e) { console.error('保存商品失败', e) }
  finally { dialogSaving.value = false }
}

// ==================== 选择 & 删除 ====================
const handleSelectionChange = (rows) => { selectedIds.value = rows.map(r => r.id) }

const handleDelete = (row) => {
  ElMessageBox.confirm(t('merchant.product.deleteConfirm'), t('merchant.common.warning'), { type: 'warning' })
    .then(async () => {
      try { await removeProduct(row.id); ElMessage.success(t('common.deleteSuccess')); loadData() }
      catch (e) { console.error('删除商品失败', e) }
    }).catch(() => {})
}

// 操作列 command 处理
const handleRowCommand = (cmd, row) => {
  if (cmd === 'delete') handleDelete(row)
  else if (cmd === 'toggleStatus') handleToggleStatus(row)
}

const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const label = newStatus === 1 ? t('merchant.product.enable') : t('merchant.product.disable')
  try {
    await ElMessageBox.confirm(
      `${label} ${row.productName}?`,
      t('merchant.common.warning'),
      { type: 'warning' }
    )
    await editProduct({ id: row.id, status: newStatus })
    ElMessage.success(t('common.operationSuccess'))
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('切换状态失败', e)
  }
}

const handleBatchDelete = () => {
  if (selectedIds.value.length === 0) return
  ElMessageBox.confirm(t('merchant.product.deleteConfirm'), t('merchant.common.warning'), { type: 'warning' })
    .then(async () => {
      try { await removeProduct(selectedIds.value.join(',')); ElMessage.success(t('common.deleteSuccess')); selectedIds.value = []; loadData() }
      catch (e) { console.error('批量删除失败', e) }
    }).catch(() => {})
}

// ==================== Excel导入（14列模板，A-I商品 + J-N合同绑定） ====================
const importVisible = ref(false)
const importStep = ref(0)
const importFile = ref(null)
const importValidating = ref(false)
const importResult = ref(null)
const importSubmitting = ref(false)

const resetImport = () => { importStep.value = 0; importFile.value = null; importResult.value = null; importValidating.value = false; importSubmitting.value = false }

const handleDownloadTemplate = () => {
  const headers = [
    // A-I: 商品基本信息
    t('merchant.product.productName') + '*',
    t('merchant.product.category'),
    t('merchant.product.brand'),
    t('merchant.product.barcode'),
    t('merchant.product.sku'),
    t('merchant.product.specification'),
    t('merchant.product.unit'),
    t('merchant.product.productType'),
    t('merchant.product.remark'),
    // J-N: 合同绑定
    t('merchant.product.contractNo'),
    t('merchant.product.commissionRate'),
    t('merchant.product.retailPrice'),
    t('merchant.product.costPrice'),
    t('merchant.product.settlementMethod'),
  ]
  const blob = new Blob(['\uFEFF' + headers.join(',') + '\n'], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob); link.download = 'product_import_template.csv'; link.click()
  URL.revokeObjectURL(link.href)
}
const handleFileChange = (file) => { importFile.value = file.raw }
const handleFileRemove = () => { importFile.value = null }

const handleImportValidate = () => {
  if (!importFile.value) return
  importValidating.value = true; importStep.value = 2
  const reader = new FileReader()
  reader.onload = (e) => {
    try {
      const lines = e.target.result.split('\n').filter(l => l.trim())
      if (lines.length < 2) { importResult.value = { totalRows: 0, validRows: 0, invalidRows: 0, errors: [], dtos: [] }; return }
      // 同名商品合并：name → { product info, bindings: [] }
      const productMap = {}
      const errors = []
      for (let i = 1; i < lines.length; i++) {
        const cols = lines[i].split(',').map(c => c.trim())
        const name = cols[0]
        if (!name) { errors.push({ row: i + 1, message: t('merchant.product.productNameRequired') }); continue }
        if (!productMap[name]) {
          productMap[name] = {
            productName: name,
            categoryId: null,
            brandId: null,
            barcode: cols[3] || null,
            sku: cols[4] || null,
            specification: cols[5] || null,
            unit: cols[6] || '件',
            productType: cols[7] || 'LEASE',
            remark: cols[8] || null,
            bindings: [],
          }
        }
        // J-N 合同绑定（如果有合同编号）
        const contractNo = cols[9]
        if (contractNo) {
          // 根据合同编号查找合同ID
          const contract = contractOptions.value.find(c => c.contractNo === contractNo)
          if (contract) {
            productMap[name].bindings.push({
              contractId: contract.id,
              merchantId: contract.merchantId,
              commissionRate: cols[10] ? Number(cols[10]) : (Number(contract.commissionRate) || 0),
              retailPrice: cols[11] ? Number(cols[11]) : null,
              costPrice: cols[12] ? Number(cols[12]) : null,
              settlementMethod: cols[13] || 'RENT',
            })
          } else {
            errors.push({ row: i + 1, message: `${t('merchant.product.contractNo')} "${contractNo}" ${t('common.notFound') || '未找到'}` })
          }
        }
      }
      const dtos = Object.values(productMap)
      importResult.value = { totalRows: lines.length - 1, validRows: dtos.length, invalidRows: errors.length, errors, dtos }
    } catch (err) {
      importResult.value = { totalRows: 0, validRows: 0, invalidRows: 1, errors: [{ row: 0, message: err.message }], dtos: [] }
    } finally { importValidating.value = false }
  }
  reader.readAsText(importFile.value)
}

const handleImportConfirm = async () => {
  if (!importResult.value?.dtos?.length) return
  importSubmitting.value = true
  try {
    await batchSaveWithBinding(importResult.value.dtos)
    ElMessage.success(t('merchant.product.importSuccess'))
    importVisible.value = false; resetImport(); loadData()
  } catch (e) { console.error('导入失败', e) }
  finally { importSubmitting.value = false }
}

// ==================== 初始化 ====================
onMounted(() => { loadData(); loadCategoryTree(); loadBrandOptions(); loadContractOptions() })
</script>

<style scoped lang="scss">
.search-form { margin-bottom: 16px; }
.mb8 { margin-bottom: 8px; }
.mt-pagination { margin-top: 16px; display: flex; justify-content: flex-end; }

// 操作列
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.op-more {
  padding: 4px;
  border-radius: 4px;
  &:hover { background: var(--el-fill-color-light); }
}

// 业务状态圆点
.status-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 6px;
  vertical-align: middle;
}
.status-active { background: var(--el-color-success); }
.status-partial { background: var(--el-color-warning); }
.status-expired { background: var(--el-color-danger); }
.status-unbound { background: var(--el-color-info-light-5); }

// 弹窗：基本信息区左右布局
.dialog-basic-layout {
  display: flex;
  gap: 24px;
}
.dialog-basic-form {
  flex: 1;
  min-width: 0;
}
.dialog-basic-image {
  flex-shrink: 0;
  width: 140px;
}
.image-uploader {
  :deep(.el-upload) {
    width: 140px;
    height: 140px;
    border: 1px dashed var(--el-border-color);
    border-radius: 8px;
    overflow: hidden;
    cursor: pointer;
    transition: border-color 0.2s;
    &:hover { border-color: var(--el-color-primary); }
  }
}
.uploaded-image {
  width: 140px;
  height: 140px;
}
.image-placeholder {
  width: 140px;
  height: 140px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--el-text-color-placeholder);
  font-size: 12px;
  gap: 8px;
}

// 停用商品行样式
:deep(.row-disabled) {
  opacity: 0.5;
}

// 导入
.import-steps { margin-bottom: 24px; }
.step-content { min-height: 150px; display: flex; align-items: center; justify-content: center; }
.download-section, .validating-section {
  text-align: center;
  .file-icon { color: var(--el-color-primary); margin-bottom: 12px; }
  p { color: var(--el-text-color-secondary); margin-bottom: 16px; }
}
.import-merge-hint { font-size: 12px; color: var(--el-color-warning); }
.upload-section { width: 100%; }
.result-section { width: 100%; flex-direction: column; display: flex; gap: 16px; }
.error-list { .error-title { color: var(--el-color-danger); font-weight: bold; margin-bottom: 8px; } }
</style>

<style lang="scss">
.table-inner-popper { z-index: 9999 !important; }
</style>
