<template>
  <div class="page-container" :class="{ 'canvas-mode': viewMode === 'canvas' }">
    <!-- 概览卡片 -->
    <el-row :gutter="16" class="overview-row">
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="overview-card-body">
            <div class="overview-icon" style="background: var(--bg-info-light); color: var(--primary);">
              <Building2 :size="28" />
            </div>
            <div class="overview-info">
              <div class="overview-value">{{ overview.totalShops || 0 }}</div>
              <div class="overview-label">{{ t('merchant.placement.totalShops') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="overview-card-body">
            <div class="overview-icon" style="background: var(--bg-success-light); color: var(--success);">
              <CheckCircle :size="28" />
            </div>
            <div class="overview-info">
              <div class="overview-value">{{ overview.placedShops || 0 }}</div>
              <div class="overview-label">{{ t('merchant.placement.placedCount') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="overview-card-body">
            <div class="overview-icon" style="background: var(--bg-section); color: var(--text-secondary);">
              <Tag :size="28" />
            </div>
            <div class="overview-info">
              <div class="overview-value">{{ overview.placedBrands || 0 }}</div>
              <div class="overview-label">{{ t('merchant.placement.placedBrandCount') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="overview-card-body">
            <div class="overview-icon" style="background: var(--bg-warning-light); color: var(--warning);">
              <Target :size="28" />
            </div>
            <div class="overview-info">
              <div class="overview-value">{{ formatRate(overview.placementRate) }}</div>
              <div class="overview-label">{{ t('merchant.placement.placedRate') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 业态落位进度条 -->
    <el-card shadow="never" class="ratio-bar-card" v-if="overview.byBusinessType && overview.byBusinessType.length > 0">
      <template #header>
        <span class="ratio-bar-title">{{ t('merchant.placement.businessTypeProgress') }}</span>
      </template>
      <div class="ratio-bar-container">
        <div
          v-for="item in overview.byBusinessType"
          :key="item.businessTypeName"
          class="ratio-bar-item"
        >
          <div class="ratio-bar-label">
            <span class="ratio-bar-name">{{ item.businessTypeName }}</span>
            <span class="ratio-bar-nums">{{ item.placed }}/{{ item.total }}</span>
          </div>
          <el-progress
            :percentage="item.total > 0 ? Math.round((item.placed / item.total) * 100) : 0"
            :stroke-width="16"
            :text-inside="true"
            :color="getProgressColor(item.total > 0 ? (item.placed / item.total) * 100 : 0)"
          />
        </div>
      </div>
    </el-card>

    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px" class="search-form">
      <el-form-item :label="t('merchant.placement.building')" prop="buildingId">
        <el-select
          v-model="queryParams.buildingId"
          :placeholder="t('merchant.placement.selectBuilding')"
          clearable
          style="width: 160px"
          @change="handleBuildingChange"
        >
          <el-option
            v-for="item in buildingOptions"
            :key="item.id"
            :label="item.buildingName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.placement.floor')" prop="floorId">
        <el-select
          v-model="queryParams.floorId"
          :placeholder="t('merchant.placement.selectFloor')"
          clearable
          style="width: 160px"
          @change="handleFloorChange"
        >
          <el-option
            v-for="item in floorOptions"
            :key="item.id"
            :label="item.floorName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.placement.businessType')" prop="businessTypeId">
        <el-select
          v-model="queryParams.businessTypeId"
          :placeholder="t('merchant.placement.selectBusinessType')"
          clearable
          filterable
          style="width: 150px"
          :teleported="false"
        >
          <el-option
            v-for="item in businessTypeOptions"
            :key="item.id"
            :label="item.typeName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.placement.placementStatus')" prop="placementStatus">
        <el-select v-model="queryParams.placementStatus" :placeholder="t('merchant.placement.all')" clearable style="width: 120px" :teleported="false">
          <el-option :label="t('merchant.placement.statusPlaced')" value="PLACED" />
          <el-option :label="t('merchant.placement.statusUnplaced')" value="UNPLACED" />
          <el-option :label="t('merchant.placement.statusConverted')" value="CONVERTED" />
          <el-option :label="t('merchant.placement.statusCancelled')" value="CANCELLED" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.placement.brandLevel')" prop="brandLevel">
        <el-select
          v-model="queryParams.brandLevel"
          :placeholder="t('merchant.placement.brandLevelPlaceholder')"
          clearable
          style="width: 120px"
          :teleported="false"
        >
          <el-option :label="t('merchant.placement.brandInternational')" value="INTERNATIONAL" />
          <el-option :label="t('merchant.placement.brandNational')" value="NATIONAL" />
          <el-option :label="t('merchant.placement.brandRegional')" value="REGIONAL" />
          <el-option :label="t('merchant.placement.brandLocal')" value="LOCAL" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.placement.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.placement.keywordPlaceholder')"
          clearable
          style="width: 180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <Search class="el-icon--left" />{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <RefreshCw class="el-icon--left" />{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button-group>
          <el-button
            :type="viewMode === 'list' ? 'primary' : ''"
            @click="viewMode = 'list'"
          >
            <List class="el-icon--left" />{{ t('merchant.placement.listView') }}
          </el-button>
          <el-button
            :type="viewMode === 'canvas' ? 'primary' : ''"
            @click="viewMode = 'canvas'"
          >
            <Grid3x3 class="el-icon--left" />{{ t('merchant.placement.canvasView') }}
          </el-button>
        </el-button-group>
      </el-col>
    </el-row>

    <!-- 数据表格 - 列表模式 -->
    <template v-if="viewMode === 'list'">
    <el-table v-loading="loading" :data="placementList" border stripe>
      <el-table-column :label="t('merchant.placement.shopCode')" align="center" prop="shopCode" width="120" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.shopCode || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.shopName')" align="center" prop="shopName" min-width="120" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.shopName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.buildingName')" align="center" prop="buildingName" width="120" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.buildingName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.floorName')" align="center" prop="floorName" width="100" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.floorName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.area')" align="center" prop="shopArea" width="100" sortable>
        <template #default="scope">
          <span>{{ scope.row.shopArea != null ? `${scope.row.shopArea} m²` : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.shopType')" align="center" prop="shopType" min-width="90" sortable>
        <template #default="scope">
          <el-tag v-if="scope.row.shopType" :type="getShopTypeTagType(scope.row.shopType)" size="small">{{ getShopTypeLabel(scope.row.shopType) }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.businessTypeName')" align="center" prop="businessTypeName" min-width="100" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.businessTypeName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.brand')" align="left" prop="brandName" min-width="200">
        <template #default="scope">
          <template v-if="scope.row.allPlacements && scope.row.allPlacements.length > 0">
            <div v-for="(p, idx) in scope.row.allPlacements" :key="p.id" :style="idx > 0 ? 'margin-top: 4px;' : ''">
              <el-tag size="small" :type="p.priority === 1 ? 'success' : (p.priority === 2 ? 'primary' : 'info')" style="margin-right: 4px;">{{ p.priority === 1 ? t('merchant.placement.preferred') : p.priority === 2 ? t('merchant.placement.secondary') : t('merchant.placement.alternative') }}</el-tag>
              <span>{{ p.brandName || '-' }}</span>
              <el-tag v-if="p.brandLevel" size="small" type="warning" style="margin-left: 4px;">{{ getBrandLevelLabel(p.brandLevel) }}</el-tag>
              <el-tag v-if="p.brandType" size="small" style="margin-left: 4px;">{{ getBrandTypeLabel(p.brandType) }}</el-tag>
            </div>
          </template>
          <span v-else-if="scope.row.brandName">
            {{ scope.row.brandName }}
            <el-tag v-if="scope.row.brandLevel" size="small" type="warning" style="margin-left: 4px;">{{ getBrandLevelLabel(scope.row.brandLevel) }}</el-tag>
            <el-tag v-if="scope.row.brandType" size="small" style="margin-left: 4px;">{{ getBrandTypeLabel(scope.row.brandType) }}</el-tag>
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.merchant')" align="center" prop="merchantName" min-width="120" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.merchantName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.placement.placementStatus')" align="center" prop="placed" width="100" sortable>
        <template #default="scope">
          <el-tag v-if="scope.row.placed" type="success" size="small">{{ t('merchant.placement.statusPlaced') }}</el-tag>
          <el-tag v-else type="info" size="small">{{ t('merchant.placement.statusUnplaced') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.remark')" align="center" prop="remark" min-width="120" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.remark || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="130" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <template v-if="!scope.row.placed">
              <el-button
                link
                type="primary"
                size="small"
                @click="handleAssign(scope.row)"
                v-hasPermi="['merchant:placement:add']"
              >{{ t('merchant.placement.assign') }}</el-button>
            </template>
            <template v-else>
              <el-button
                link
                type="primary"
                size="small"
                @click="handleAssign(scope.row)"
                v-hasPermi="['merchant:placement:add']"
              >{{ t('merchant.placement.adjustBrand') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handlePlacementCommand(cmd, scope.row)">
                <el-button link type="info" size="small" class="op-more">
                  <MoreVertical :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="cancelPlacement" v-if="hasAnyPermission(['merchant:placement:delete'])">
                      <XCircle :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                      {{ t('merchant.placement.cancelPlacement') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </div>
        </template>
      </el-table-column>
    </el-table>
    </template>

    <!-- 画布模式 -->
    <div v-else class="canvas-mode-container">
      <!-- 提示：需要先选择楼层 -->
      <div v-if="!queryParams.floorId" class="canvas-empty">
        <el-empty :description="t('merchant.placement.selectFloorFirst')">
          <el-button type="primary" @click="showSearch = true">
            {{ t('merchant.placement.selectFloor') }}
          </el-button>
        </el-empty>
      </div>
      <!-- 可视化画布 -->
      <template v-else>
        <div class="canvas-wrapper">
          <AssetVisual
            ref="assetVisualRef"
            :floor-id="queryParams.floorId"
            :assets="canvasAssets"
            :read-only="true"
            :show-legend="false"
            :show-type-filter="false"
            :show-refresh="true"
            @asset-select="handleCanvasAssetSelect"
            @refresh="refreshCanvas"
          />
        </div>
      </template>
    </div>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0 && viewMode === 'list' && !singleShopMode"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handlePageChange"
        @current-change="handlePageChange"
      />
    </div>

    <!-- 分配落位对话框 -->
    <el-dialog :title="t('merchant.placement.assignTitle')" v-model="assignDialogOpen" width="600px" append-to-body destroy-on-close>
      <el-form ref="assignFormRef" :model="assignForm" :rules="assignRules" label-width="100px">
        <el-form-item :label="t('merchant.placement.shop')">
          <el-input :model-value="assignForm.shopName" disabled />
        </el-form-item>
        <el-form-item :label="t('merchant.placement.brand')" prop="brandId">
          <el-select
            v-model="assignForm.brandId"
            :placeholder="t('merchant.placement.selectBrand')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
            :loading="candidateLoading"
          >
            <el-option
              v-for="item in candidateBrands"
              :key="item.id"
              :label="`${item.brandName}${item.brandLevel ? ' [' + item.brandLevel + ']' : ''}${item.brandType ? ' (' + item.brandType + ')' : ''}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.placement.businessType')" prop="businessTypeId">
          <el-select
            v-model="assignForm.businessTypeId"
            :placeholder="t('merchant.placement.selectBusinessType')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
          >
            <el-option
              v-for="item in businessTypeOptions"
              :key="item.id"
              :label="item.typeName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.placement.merchant')" prop="merchantId">
          <el-select
            v-model="assignForm.merchantId"
            :placeholder="t('merchant.placement.selectMerchant')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
          >
            <el-option
              v-for="item in merchantOptions"
              :key="item.id"
              :label="item.merchantName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.placement.proposedRent')" prop="proposedRent">
          <el-input-number
            v-model="assignForm.proposedRent"
            :min="0"
            :precision="2"
            controls-position="right"
            :placeholder="t('merchant.placement.proposedRentUnit')"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitAssign" :loading="submitLoading">{{ t('common.confirm') }}</el-button>
          <el-button @click="assignDialogOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 替换品牌对话框 -->
    <el-dialog :title="t('merchant.placement.replaceTitle')" v-model="replaceDialogOpen" width="600px" append-to-body destroy-on-close>
      <el-form ref="replaceFormRef" :model="replaceForm" :rules="replaceRules" label-width="100px">
        <el-form-item :label="t('merchant.placement.shop')">
          <el-input :model-value="replaceForm.shopName" disabled />
        </el-form-item>
        <el-form-item :label="t('merchant.placement.currentBrand')">
          <el-input :model-value="replaceForm.currentBrandName" disabled />
        </el-form-item>
        <el-form-item :label="t('merchant.placement.newBrand')" prop="brandId">
          <el-select
            v-model="replaceForm.brandId"
            :placeholder="t('merchant.placement.selectNewBrand')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
            :loading="candidateLoading"
          >
            <el-option
              v-for="item in candidateBrands"
              :key="item.id"
              :label="`${item.brandName}${item.brandLevel ? ' [' + item.brandLevel + ']' : ''}${item.brandType ? ' (' + item.brandType + ')' : ''}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.placement.newBusinessType')" prop="businessTypeId">
          <el-select
            v-model="replaceForm.businessTypeId"
            :placeholder="t('merchant.placement.selectBusinessType')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
          >
            <el-option
              v-for="item in businessTypeOptions"
              :key="item.id"
              :label="item.typeName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.placement.newMerchant')" prop="merchantId">
          <el-select
            v-model="replaceForm.merchantId"
            :placeholder="t('merchant.placement.selectMerchant')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
          >
            <el-option
              v-for="item in merchantOptions"
              :key="item.id"
              :label="item.merchantName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.placement.proposedRent')" prop="proposedRent">
          <el-input-number
            v-model="replaceForm.proposedRent"
            :min="0"
            :precision="2"
            controls-position="right"
            :placeholder="t('merchant.placement.proposedRentUnit')"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitReplace" :loading="submitLoading">{{ t('common.confirm') }}</el-button>
          <el-button @click="replaceDialogOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 多品牌落位对话框 -->
    <MultiPlacementDialog
      ref="multiPlacementRef"
      v-model="multiPlacementOpen"
      :shop-info="currentShopInfo"
      @submit="handleMultiSubmit"
      @error="handleMultiError"
    />
  </div>
</template>

<script setup name="MerchantPlacement">
import { ref, reactive, toRefs, onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
import {
  getPlacementOverview,
  getPlacementPage,
  assignPlacement,
  replacePlacement,
  clearPlacement,
  getCandidateBrands,
  getShopPlacements,
  batchPlacement
} from '@/api/merchant/placement'
import { getMerchantList } from '@/api/merchant/info'
import { getBuildingList } from '@/api/asset/building'
import { getFloorsByBuildingId } from '@/api/asset/floor'
import { getBusinessTypeTree } from '@/api/system/businessType'
import { getFloorAssets } from '@/api/asset/visualization'
import MultiPlacementDialog from './components/MultiPlacementDialog.vue'
import AssetVisual from '@/views/asset/components/AssetVisual.vue'
import { hasAnyPermission } from '@/utils/auth'

// Refs
const queryFormRef = ref(null)
const assignFormRef = ref(null)
const replaceFormRef = ref(null)
const multiPlacementRef = ref(null)
const assetVisualRef = ref(null)

// State
const placementList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const viewMode = ref('list') // list | canvas
const total = ref(0)
const submitLoading = ref(false)
const candidateLoading = ref(false)
const canvasAssets = ref([])
const canvasLoading = ref(false)
// 独立存储铺位原始信息，避免依赖 asset 对象上的自定义属性（可能在画布重渲染时丢失）
const shopOriginalInfoMap = new Map()

// 单铺位详情模式（从工作台进度链点击"详情"进入）
const singleShopMode = ref(false)
const singleShopId = ref(null)

// Overview
const overview = ref({
  totalShops: 0,
  placedShops: 0,
  placedBrands: 0,
  placementRate: 0,
  byBusinessType: []
})

// Dialog state
const assignDialogOpen = ref(false)
const replaceDialogOpen = ref(false)
const multiPlacementOpen = ref(false)
const currentShopInfo = ref(null)

// Dropdown options
const buildingOptions = ref([])
const floorOptions = ref([])
const merchantOptions = ref([])
const businessTypeOptions = ref([])
const candidateBrands = ref([])

// Query params
const data = reactive({
  queryParams: {
    page: 1,
    size: 10,
    buildingId: null,
    floorId: null,
    businessTypeId: null,
    placementStatus: null,
    brandLevel: null,
    keyword: null
  }
})

const { queryParams } = toRefs(data)

// Assign form
const assignForm = ref({
  shopId: null,
  shopName: '',
  brandId: null,
  businessTypeId: null,
  merchantId: null,
  proposedRent: null
})

const assignRules = {
  brandId: [{ required: true, message: () => t('merchant.placement.assignBrandRequired'), trigger: 'change' }],
  businessTypeId: [{ required: true, message: () => t('merchant.placement.businessTypeRequired'), trigger: 'change' }]
}

// Replace form
const replaceForm = ref({
  shopId: null,
  shopName: '',
  currentBrandName: '',
  brandId: null,
  businessTypeId: null,
  merchantId: null,
  proposedRent: null
})

const replaceRules = {
  brandId: [{ required: true, message: () => t('merchant.placement.replaceBrandRequired'), trigger: 'change' }],
  businessTypeId: [{ required: true, message: () => t('merchant.placement.businessTypeRequired'), trigger: 'change' }]
}

// --- Helper functions ---

function getShopTypeLabel(type) {
  const map = { RETAIL: t('merchant.placement.shopTypeRetail'), FOOD: t('merchant.placement.shopTypeFood'), ENTERTAINMENT: t('merchant.placement.shopTypeEntertainment'), SERVICE: t('merchant.placement.shopTypeService') }
  return map[type] || type || '-'
}
function getShopTypeTagType(type) {
  const map = { RETAIL: 'primary', FOOD: 'warning', ENTERTAINMENT: 'danger', SERVICE: 'success' }
  return map[type] || 'info'
}
function getBrandLevelLabel(level) {
  const map = { INTERNATIONAL: t('merchant.brand.levelInternational'), NATIONAL: t('merchant.brand.levelNational'), ORDINARY: t('merchant.brand.levelOrdinary') }
  return map[level] || level || ''
}
function getBrandTypeLabel(type) {
  const map = { ANCHOR: t('merchant.brand.typeAnchor'), SUB_ANCHOR: t('merchant.brand.typeSubAnchor'), STANDARD: t('merchant.brand.typeStandard') }
  return map[type] || type || ''
}

function formatRate(rate) {
  if (rate == null) return '0%'
  return `${(Number(rate)).toFixed(1)}%`
}

function getProgressColor(percentage) {
  const style = getComputedStyle(document.documentElement)
  if (percentage >= 80) return style.getPropertyValue('--success').trim() || '#67c23a'
  if (percentage >= 50) return style.getPropertyValue('--primary').trim() || '#409eff'
  if (percentage >= 20) return style.getPropertyValue('--warning').trim() || '#e6a23c'
  return style.getPropertyValue('--info').trim() || '#909399'
}

// --- Load dropdown options ---

function loadBuildingOptions() {
  getBuildingList().then(res => {
    buildingOptions.value = res.data || []
  }).catch(() => {})
}

function handleBuildingChange(buildingId) {
  queryParams.value.floorId = null
  floorOptions.value = []
  if (buildingId) {
    getFloorsByBuildingId(buildingId).then(res => {
      floorOptions.value = res.data || []
    }).catch(() => {})
  }
}

function handleFloorChange() {
  handleQuery()
}

function loadMerchantOptions() {
  getMerchantList().then(res => {
    merchantOptions.value = res.data || []
  }).catch(() => {})
}

function loadBusinessTypeOptions() {
  getBusinessTypeTree().then(res => {
    // 将树形数据扁平化，并添加父级前缀显示层级关系
    const flatList = []
    const flattenTree = (nodes, parentName = '') => {
      if (!nodes || !Array.isArray(nodes)) return
      nodes.forEach(node => {
        const displayName = parentName ? `${parentName} > ${node.typeName}` : node.typeName
        flatList.push({
          id: node.id,
          typeName: displayName,
          originalName: node.typeName,
          parentId: node.parentId
        })
        if (node.children && node.children.length > 0) {
          flattenTree(node.children, node.typeName)
        }
      })
    }
    flattenTree(res.data || [])
    businessTypeOptions.value = flatList
  }).catch(() => {
    businessTypeOptions.value = []
  })
}

function loadCandidateBrands(shopId) {
  if (!shopId) {
    candidateBrands.value = []
    return
  }
  candidateLoading.value = true
  getCandidateBrands(shopId).then(res => {
    candidateBrands.value = res.data || []
  }).catch(() => {
    candidateBrands.value = []
  }).finally(() => {
    candidateLoading.value = false
  })
}

// --- Data loading ---

function loadOverview() {
  getPlacementOverview(queryParams.value.floorId).then(res => {
    overview.value = res.data || {
      totalShops: 0,
      placedShops: 0,
      placedBrands: 0,
      placementRate: 0,
      byBusinessType: []
    }
  }).catch(() => {})
}

function getList() {
  loading.value = true
  getPlacementPage(queryParams.value).then(response => {
    placementList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.page = 1
  if (singleShopMode.value && singleShopId.value) {
    loadShopPlacements(singleShopId.value)
  } else {
    getList()
    loadOverview()
  }
}

function resetQuery() {
  queryParams.value.buildingId = null
  queryParams.value.floorId = null
  queryParams.value.businessTypeId = null
  queryParams.value.placementStatus = null
  queryParams.value.brandLevel = null
  queryParams.value.keyword = null
  queryParams.value.page = 1
  floorOptions.value = []
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  if (singleShopMode.value && singleShopId.value) {
    loadShopPlacements(singleShopId.value)
  } else {
    getList()
    loadOverview()
  }
}

// --- 操作列命令分发 ---

function handlePlacementCommand(cmd, row) {
  switch (cmd) {
    case 'cancelPlacement':
      handleCancelPlacement(row)
      break
  }
}

// --- Assign (使用多品牌落位对话框) ---

function handleAssign(row) {
  // 设置当前铺位信息，供多品牌落位组件使用
  currentShopInfo.value = {
    shopId: row?.shopId || null,
    shopCode: row?.shopCode || '',
    shopName: row?.shopName || '',
    area: row?.shopArea || null,
    shopType: row?.shopType || null,
    plannedBusinessTypeId: row?.businessTypeId || null,
    plannedBusinessTypeName: row?.businessTypeName || ''
  }
  multiPlacementOpen.value = true
}

// --- 多品牌落位提交 ---

function handleMultiSubmit(placements) {
  if (!placements || placements.length === 0) return

  submitLoading.value = true
  batchPlacement(placements).then(res => {
    if (res.code === 200) {
      ElMessage.success(t('merchant.placement.assignSuccess'))
      multiPlacementOpen.value = false
      currentShopInfo.value = null
      getList()
      loadOverview()
      // 画布模式下同步刷新可视化
      if (viewMode.value === 'canvas') {
        refreshCanvas()
      }
    } else {
      ElMessage.error(res.message || t('merchant.placement.assignFailed'))
      // 重置弹窗loading状态
      multiPlacementRef.value?.setLoading(false)
    }
  }).catch(err => {
    ElMessage.error(err.message || t('merchant.placement.assignFailed'))
    // 重置弹窗loading状态
    multiPlacementRef.value?.setLoading(false)
  }).finally(() => {
    submitLoading.value = false
  })
}

function handleMultiError(message) {
  ElMessage.error(message)
}

function submitAssign() {
  assignFormRef.value.validate(valid => {
    if (valid) {
      submitLoading.value = true
      const payload = {
        shopId: assignForm.value.shopId,
        brandId: assignForm.value.brandId,
        businessTypeId: assignForm.value.businessTypeId,
        merchantId: assignForm.value.merchantId,
        proposedRent: assignForm.value.proposedRent
      }
      assignPlacement(payload).then(() => {
        ElMessage.success(t('merchant.placement.assignSuccess'))
        assignDialogOpen.value = false
        getList()
        loadOverview()
      }).catch(() => {}).finally(() => {
        submitLoading.value = false
      })
    }
  })
}

// --- Replace ---

function handleReplace(row) {
  replaceForm.value = {
    shopId: row?.shopId || null,
    shopName: row?.shopName || '',
    currentBrandName: row?.brandName || '',
    brandId: null,
    businessTypeId: null,
    merchantId: null,
    proposedRent: row?.proposedRent || null
  }
  candidateBrands.value = []
  loadCandidateBrands(row?.shopId)
  replaceDialogOpen.value = true
}

function submitReplace() {
  replaceFormRef.value.validate(valid => {
    if (valid) {
      submitLoading.value = true
      const payload = {
        shopId: replaceForm.value.shopId,
        newBrandId: replaceForm.value.brandId,
        newBusinessTypeId: replaceForm.value.businessTypeId,
        newMerchantId: replaceForm.value.merchantId,
        proposedRent: replaceForm.value.proposedRent
      }
      replacePlacement(payload).then(() => {
        ElMessage.success(t('merchant.placement.replaceSuccess'))
        replaceDialogOpen.value = false
        getList()
        loadOverview()
      }).catch(() => {}).finally(() => {
        submitLoading.value = false
      })
    }
  })
}

// --- Clear ---

function handleCancelPlacement(row) {
  const shopId = row?.shopId
  if (!shopId) return
  ElMessageBox.confirm(
    t('merchant.placement.cancelPlacementConfirm', { shopName: row?.shopName || '' }),
    t('merchant.placement.cancelPlacementTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(() => {
    return clearPlacement(shopId)
  }).then(() => {
    ElMessage.success(t('merchant.placement.cancelPlacementSuccess'))
    getList()
    loadOverview()
    if (viewMode.value === 'canvas') {
      refreshCanvas()
    }
  }).catch(() => {})
}

function handleClear(row) {
  const shopId = row?.shopId
  if (!shopId) return
  ElMessageBox.confirm(
    t('merchant.placement.clearConfirmMsg', { shopName: row?.shopName || '' }),
    t('merchant.placement.clearConfirmTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(() => {
    return clearPlacement(shopId)
  }).then(() => {
    ElMessage.success(t('merchant.placement.clearSuccess'))
    getList()
    loadOverview()
    // 画布模式下同步刷新可视化
    if (viewMode.value === 'canvas') {
      refreshCanvas()
    }
  }).catch(() => {})
}

// --- Canvas Mode ---

function loadCanvasAssets() {
  if (!queryParams.value.floorId) {
    canvasAssets.value = []
    shopOriginalInfoMap.clear()
    return
  }
  canvasLoading.value = true
  // 传入 enrichPlacement=true 获取落位丰富信息（品牌、业态、落位颜色）
  getFloorAssets(queryParams.value.floorId, null, true).then(res => {
    const assets = res.data || []
    shopOriginalInfoMap.clear()
    // 将后端返回的落位颜色设置为 fill，覆盖默认的状态颜色
    assets.forEach(asset => {
      if (asset.assetType === 'SHOP') {
        // 使用后端返回的 displayColor 作为 fill
        asset.fill = asset.displayColor
        // 将原始铺位信息存入独立 Map（不依赖 asset 对象属性，避免画布重渲染丢失）
        shopOriginalInfoMap.set(String(asset.id), {
          code: asset.code || '',
          name: asset.name || '',
          shopType: asset.extraData?.shopType || asset.shopType || null,
          businessTypeId: asset.extraData?.businessTypeId || null,
          businessTypeName: asset.businessTypeName || ''
        })
        // 如果有品牌信息，追加到铺位名称显示（仅影响画布文字）
        const brandName = asset.extraData?.brandName
        if (brandName) {
          asset.name = (asset.name || asset.code || '') + '\n' + brandName
        }
      }
    })
    canvasAssets.value = assets
  }).catch(() => {
    canvasAssets.value = []
  }).finally(() => {
    canvasLoading.value = false
  })
}

function refreshCanvas() {
  canvasAssets.value = []
  loadCanvasAssets()
}

async function handleCanvasAssetSelect(asset) {
  if (!asset || asset.assetType !== 'SHOP') return
  // 全屏模式下先退出全屏，否则 el-dialog 会被遮挡
  if (document.fullscreenElement) {
    await document.exitFullscreen().catch(() => {})
  }
  // 从独立 Map 获取原始铺位信息（不受画布文字修改影响，不受重渲染影响）
  const original = shopOriginalInfoMap.get(String(asset.id))
  currentShopInfo.value = {
    shopId: asset.id,
    shopCode: original?.code || asset.code || '',
    shopName: original?.name || asset.name || '',
    area: asset.area || null,
    shopType: original?.shopType || asset.extraData?.shopType || null,
    plannedBusinessTypeId: original?.businessTypeId || asset.extraData?.businessTypeId || null,
    plannedBusinessTypeName: original?.businessTypeName || asset.businessTypeName || ''
  }
  multiPlacementOpen.value = true
}

// Watch floor change to reload canvas
watch(() => queryParams.value.floorId, (newFloorId) => {
  if (viewMode.value === 'canvas' && newFloorId) {
    loadCanvasAssets()
  }
})

// Watch view mode change
watch(viewMode, (newMode) => {
  if (newMode === 'canvas' && queryParams.value.floorId) {
    loadCanvasAssets()
  }
})

// --- Init ---

onMounted(() => {
  const assetId = route.query.assetId
  // 加载下拉选项
  loadBuildingOptions()
  loadMerchantOptions()
  loadBusinessTypeOptions()
  // 加载概览统计
  loadOverview()

  if (assetId) {
    // 从工作台点击详情进入：用 getShopPlacements 获取该铺位的落位记录
    singleShopMode.value = true
    singleShopId.value = assetId
    loadShopPlacements(assetId)
  } else {
    // 正常列表模式
    getList()
  }
})

function loadShopPlacements(shopId) {
  loading.value = true
  getShopPlacements(shopId).then(response => {
    const placements = response.data?.data ?? response.data ?? []
    // 将落位记录转换为正常列表页格式（每铺位一行，allPlacements 嵌套多品牌）
    const shopMap = new Map()
    for (const p of placements) {
      if (!shopMap.has(p.shopId)) {
        shopMap.set(p.shopId, {
          shopId: p.shopId,
          shopCode: p.shopCode,
          shopName: p.shopName,
          shopArea: p.shopArea,
          shopType: p.shopType,
          buildingId: p.buildingId,
          buildingName: p.buildingName,
          floorId: p.floorId,
          floorName: p.floorName,
          businessTypeId: p.businessTypeId,
          businessTypeName: p.businessTypeName,
          merchantId: p.merchantId,
          merchantName: p.merchantName,
          brandId: p.brandId,
          brandName: p.brandName,
          brandLevel: p.brandLevel,
          brandType: p.brandType,
          placed: p.placed,
          placementStatus: p.placementStatus,
          allPlacements: []
        })
      }
      // 同一个铺位的多个品牌都加入 allPlacements
      if (p.brandId) {
        shopMap.get(p.shopId).allPlacements.push({
          id: p.id,
          brandId: p.brandId,
          brandName: p.brandName,
          brandLevel: p.brandLevel,
          brandType: p.brandType,
          businessTypeId: p.businessTypeId,
          businessTypeName: p.businessTypeName,
          priority: p.priority,
          proposedRent: p.proposedRent,
          status: p.placementStatus
        })
      }
    }
    placementList.value = Array.from(shopMap.values())
    total.value = placementList.value.length
    loading.value = false
  }).catch(() => {
    placementList.value = []
    total.value = 0
    loading.value = false
  })
}

function handlePageChange() {
  if (singleShopMode.value && singleShopId.value) {
    loadShopPlacements(singleShopId.value)
  } else {
    getList()
  }
}

function handleBackToWorkbench() {
  router.push('/merchant/workbench')
}
</script>

<style scoped>
.page-container {
  padding: 0;
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 84px);
}

/* 画布模式：固定高度以支持 flex: 1 子元素填满剩余空间 */
.page-container.canvas-mode {
  height: calc(100vh - 84px);
  overflow: hidden;
}

.overview-row {
  margin-bottom: 16px;
}

.single-shop-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.single-shop-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.overview-card {
  border-radius: 8px;
}

.overview-card :deep(.el-card__body) {
  padding: 20px;
}

.overview-card-body {
  display: flex;
  align-items: center;
  gap: 16px;
}

.overview-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.overview-info {
  flex: 1;
}

.overview-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary);
  line-height: 1.2;
}

.overview-label {
  font-size: 14px;
  color: var(--text-secondary);
  margin-top: 4px;
}

.ratio-bar-card {
  margin-bottom: 16px;
}

.ratio-bar-title {
  font-weight: 600;
  font-size: 15px;
  color: var(--text-primary);
}

.ratio-bar-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ratio-bar-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.ratio-bar-label {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
}

.ratio-bar-name {
  color: var(--text-regular);
  font-weight: 500;
}

.ratio-bar-nums {
  color: var(--text-secondary);
  font-size: 12px;
}

.search-form {
  margin-bottom: 12px;
}

.mb8 {
  margin-bottom: 8px;
}

.ml4 {
  margin-left: 4px;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}

.pagination-container {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

.dialog-footer {
  text-align: right;
}

.canvas-mode-container {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 400px;
  border: 1px solid var(--border-base);
  border-radius: 4px;
  background: var(--bg-card);
  overflow: hidden;
}

.canvas-empty {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.canvas-wrapper {
  flex: 1;
  min-height: 0;
}

.canvas-wrapper :deep(.asset-visual-container) {
  height: 100%;
}
</style>
