<template>
  <div class="app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.businessPlan.title') }}</h3>
    </div>

    <!-- 顶部筛选区 -->
    <div class="filter-bar">
      <el-form :inline="true" size="default">
        <el-form-item :label="t('merchant.businessPlan.project')">
          <el-tree-select
            v-model="orgId"
            :data="orgTree"
            :props="{ label: 'orgName', value: 'id', children: 'children' }"
            :placeholder="t('merchant.businessPlan.projectPlaceholder')"
            check-strictly
            filterable
            style="width: 220px"
            @change="handleOrgChange"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.businessPlan.yearLabel')">
          <el-date-picker
            v-model="year"
            type="year"
            value-format="YYYY"
            :placeholder="t('merchant.businessPlan.yearPlaceholder')"
            style="width: 130px"
            @change="handleYearChange"
          />
        </el-form-item>
      </el-form>
    </div>

    <!-- 级别切换 Tabs -->
    <el-tabs v-model="activeTab" type="border-card" @tab-change="handleTabChange">
      <!-- ==================== Tab1: 项目业态规划 ==================== -->
      <el-tab-pane :label="t('merchant.businessPlan.tabProjectPlan')" name="org">
        <!-- 统计卡片行 -->
        <el-row :gutter="16" class="stat-cards" v-if="orgRatioList.length > 0">
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.totalShops') }}</div>
              <div class="stat-value">{{ orgStats.totalCount }}</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.totalArea') }}</div>
              <div class="stat-value">{{ formatNumber(orgStats.totalArea) }}</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.assignedBusinessType') }}</div>
              <div class="stat-value">{{ orgStats.assignedCount }} / {{ formatNumber(orgStats.assignedArea) }} m²</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.businessTypeCoverage') }}</div>
              <div class="stat-value" :class="{ 'text-success': orgStats.coverageRate >= 100, 'text-warning': orgStats.coverageRate > 0 && orgStats.coverageRate < 100 }">
                {{ orgStats.coverageRate.toFixed(1) }}%
              </div>
            </div>
          </el-col>
        </el-row>

        <!-- 比例可视化条 -->
        <div class="ratio-visual-bar" v-if="orgRatioList.length > 0">
          <div class="ratio-bar-container">
            <div
              v-for="item in orgRatioList"
              :key="item.id || item.businessTypeId"
              class="ratio-bar-segment"
              :style="{
                width: (item.targetRatio || 0) + '%',
                backgroundColor: item.businessTypeColor || '#909399'
              }"
              :title="`${item.businessTypeName}: ${item.targetRatio || 0}%`"
            >
              <span v-if="(item.targetRatio || 0) > 5" class="bar-label">
                {{ item.businessTypeName }}
              </span>
            </div>
          </div>
          <div class="ratio-legend">
            <span
              v-for="item in orgRatioList"
              :key="'legend-' + (item.id || item.businessTypeId)"
              class="legend-item"
            >
              <span class="legend-color" :style="{ backgroundColor: item.businessTypeColor || '#909399' }"></span>
              {{ item.businessTypeName }} {{ (item.targetRatio || 0).toFixed(1) }}%
            </span>
          </div>
        </div>

        <!-- 工具栏 -->
        <vxe-toolbar ref="orgToolbarRef" export print custom>
          <template #tools>
            <el-button circle :title="isFullscreen ? t('merchant.businessPlan.exitFullscreen') : t('merchant.businessPlan.fullscreen')" @click="toggleFullscreen('org')">
              <Minimize v-if="isFullscreen" :size="14" />
              <Maximize v-else :size="14" />
            </el-button>
          </template>
        </vxe-toolbar>

        <!-- 可编辑表格 -->
        <div class="table-container" v-loading="orgLoading">
          <vxe-table
            ref="orgTableRef"
            :data="orgRatioList"
            show-footer
            :footer-method="getOrgSummary"
            :export-config="{}"
            :print-config="{}"
          >
            <vxe-column field="businessTypeName" :title="t('merchant.businessPlan.colBusinessType')" min-width="140">
              <template #default="{ row }">
                <el-select
                  v-model="row.businessTypeId"
                  :placeholder="t('merchant.businessPlan.selectBusinessType')"
                  filterable
                  size="small"
                  class="type-select"
                  popper-class="table-inner-popper"
                  @change="(val) => handleOrgTypeChange(row, val)"
                >
                  <el-option
                    v-for="item in getAvailableOrgTypes(row)"
                    :key="item.id"
                    :label="item.typeName"
                    :value="item.id"
                  >
                    <span class="type-option">
                      <span class="type-color" :style="{ background: item.color || '#909399' }"></span>
                      {{ item.typeName }}
                    </span>
                  </el-option>
                </el-select>
              </template>
            </vxe-column>

            <vxe-column field="targetRatio" :title="t('merchant.businessPlan.colTargetPercent')" min-width="130">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.targetRatio"
                  :min="0"
                  :max="100"
                  :precision="1"
                  :controls="false"
                  size="small"
                  class="ratio-input"
                />
              </template>
            </vxe-column>

            <vxe-column field="minRatio" :title="t('merchant.businessPlan.colMinPercent')" min-width="110">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.minRatio"
                  :min="0"
                  :max="100"
                  :precision="1"
                  :controls="false"
                  size="small"
                  class="ratio-input"
                />
              </template>
            </vxe-column>

            <vxe-column field="maxRatio" :title="t('merchant.businessPlan.colMaxPercent')" min-width="110">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.maxRatio"
                  :min="0"
                  :max="100"
                  :precision="1"
                  :controls="false"
                  size="small"
                  class="ratio-input"
                />
              </template>
            </vxe-column>

            <vxe-column field="currentRatio" :title="t('merchant.businessPlan.colActualPercent')" min-width="110">
              <template #default="{ row }">
                <span class="actual-ratio">{{ row.currentRatio != null ? row.currentRatio.toFixed(1) : '0.0' }}</span>
              </template>
            </vxe-column>

            <vxe-column field="totalArea" :title="t('merchant.businessPlan.colAreaSqm')" min-width="110">
              <template #default="{ row }">
                <span>{{ formatNumber(row.totalArea) }}</span>
              </template>
            </vxe-column>

            <vxe-column field="totalCount" :title="t('merchant.businessPlan.colShopCount')" min-width="80">
              <template #default="{ row }">
                <span>{{ row.totalCount != null ? row.totalCount : '-' }}</span>
              </template>
            </vxe-column>

            <vxe-column field="deviation" :title="t('merchant.businessPlan.colDeviation')" min-width="80">
              <template #default="{ row }">
                <span class="deviation" :class="getDeviationClass(row)">
                  {{ formatDeviation(row) }}
                </span>
              </template>
            </vxe-column>
            <vxe-column :title="t('common.operation')" width="60" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" size="small" @click="handleOrgDelete(row)" v-hasPermi="['merchant:businessPlan:edit']">
                  <Trash2 :size="14" />
                </el-button>
              </template>
            </vxe-column>
          </vxe-table>

          <!-- 无面积警告 -->
          <el-alert
            v-if="orgId && !orgHasArea && orgRatioList.length > 0"
            :title="t('merchant.businessPlan.areaWarning')"
            type="warning"
            show-icon
            :closable="false"
            style="margin-top: 12px"
          />

          <!-- 空状态 -->
          <el-empty v-if="!orgLoading && orgRatioList.length === 0 && orgId" :description="t('merchant.businessPlan.noDataInit')">
            <el-button type="primary" @click="handleOrgInit" v-hasPermi="['merchant:businessPlan:edit']">
              <Plus class="el-icon--left" />{{ t('merchant.businessPlan.initRatio') }}
            </el-button>
          </el-empty>
          <el-empty v-if="!orgId" :description="t('merchant.businessPlan.selectProjectFirst')" />
        </div>

        <!-- 合计校验提示 -->
        <div class="summary-bar" v-if="orgRatioList.length > 0">
          <span class="summary-item">
            {{ t('merchant.businessPlan.targetTotal') }}
            <strong :class="{ 'text-danger': orgTotalTarget !== 100, 'text-success': orgTotalTarget === 100 }">
              {{ orgTotalTarget.toFixed(1) }}%
            </strong>
          </span>
          <span class="summary-item">
            {{ t('merchant.businessPlan.actualTotal') }} <strong>{{ orgTotalCurrent.toFixed(1) }}%</strong>
          </span>
          <span class="summary-item warning-count" v-if="orgWarningCount > 0">
            <AlertTriangle class="icon-warning" :size="14" />
            {{ t('merchant.businessPlan.overLimitShort', { count: orgWarningCount }) }}
          </span>
        </div>

        <!-- 操作按钮 -->
        <div class="action-bar" v-if="orgId">
          <div class="action-left">
            <el-button @click="handleOrgAdd" v-hasPermi="['merchant:businessPlan:edit']">
              <Plus class="el-icon--left" />{{ t('merchant.businessPlan.addRow') }}
            </el-button>
            <el-button @click="handleOrgInit" :loading="orgIniting" v-hasPermi="['merchant:businessPlan:edit']">
              <RotateCcw class="el-icon--left" />{{ t('merchant.businessPlan.initialize') }}
            </el-button>
            <el-button @click="handleOrgRefresh" :loading="orgRefreshing" v-hasPermi="['merchant:businessPlan:list']">
              <RefreshCw class="el-icon--left" />{{ t('merchant.businessPlan.refreshActual') }}
            </el-button>
          </div>
          <div class="action-right">
            <el-button type="primary" @click="handleOrgSave" :loading="orgSaving" v-hasPermi="['merchant:businessPlan:edit']">
              <Save class="el-icon--left" />{{ t('merchant.businessPlan.batchSave') }}
            </el-button>
          </div>
        </div>
      </el-tab-pane>

      <!-- ==================== Tab2: 楼层业态分配 ==================== -->
      <el-tab-pane :label="t('merchant.businessPlan.tabFloorPlan')" name="floor">
        <!-- 楼层筛选 -->
        <div class="floor-filter">
          <el-form :inline="true" size="default">
            <el-form-item :label="t('merchant.businessPlan.building')">
              <el-select
                v-model="buildingId"
                :placeholder="t('merchant.businessPlan.buildingPlaceholder')"
                clearable
                filterable
                style="width: 180px"
                @change="handleBuildingChange"
              >
                <el-option
                  v-for="item in buildingList"
                  :key="item.id"
                  :label="item.buildingName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('merchant.businessPlan.floor')">
              <el-select
                v-model="floorId"
                :placeholder="t('merchant.businessPlan.floorPlaceholder')"
                clearable
                filterable
                style="width: 180px"
                :disabled="!buildingId"
                @change="handleFloorChange"
              >
                <el-option
                  v-for="item in floorList"
                  :key="item.id"
                  :label="item.floorName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-form>
        </div>

        <!-- 统计卡片行 -->
        <el-row :gutter="16" class="stat-cards" v-if="floorRatioList.length > 0">
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.totalShops') }}</div>
              <div class="stat-value">{{ floorStats.shopCount }}</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.totalArea') }}</div>
              <div class="stat-value">{{ formatNumber(floorStats.totalArea) }}</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.assignedBusinessType') }}</div>
              <div class="stat-value">{{ floorStats.assignedCount }} / {{ formatNumber(floorStats.assignedArea) }} m²</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="stat-card">
              <div class="stat-label">{{ t('merchant.businessPlan.businessTypeCoverage') }}</div>
              <div class="stat-value" :class="{ 'text-success': floorStats.coverageRate >= 100, 'text-warning': floorStats.coverageRate > 0 && floorStats.coverageRate < 100 }">
                {{ floorStats.coverageRate.toFixed(1) }}%
              </div>
            </div>
          </el-col>
        </el-row>

        <!-- 比例可视化条 -->
        <div class="ratio-visual-bar" v-if="floorRatioList.length > 0">
          <div class="ratio-bar-container">
            <div
              v-for="item in floorRatioList"
              :key="item.id || item.businessTypeId"
              class="ratio-bar-segment"
              :style="{
                width: (item.targetRatio || 0) + '%',
                backgroundColor: item.businessTypeColor || '#909399'
              }"
              :title="`${item.businessTypeName}: ${item.targetRatio || 0}%`"
            >
              <span v-if="(item.targetRatio || 0) > 5" class="bar-label">
                {{ item.businessTypeName }}
              </span>
            </div>
          </div>
          <div class="ratio-legend">
            <span
              v-for="item in floorRatioList"
              :key="'flegend-' + (item.id || item.businessTypeId)"
              class="legend-item"
            >
              <span class="legend-color" :style="{ backgroundColor: item.businessTypeColor || '#909399' }"></span>
              {{ item.businessTypeName }} {{ (item.targetRatio || 0).toFixed(1) }}%
            </span>
          </div>
        </div>

        <!-- 工具栏 -->
        <vxe-toolbar ref="floorToolbarRef" export print custom>
          <template #tools>
            <el-button circle :title="isFullscreen ? t('merchant.businessPlan.exitFullscreen') : t('merchant.businessPlan.fullscreen')" @click="toggleFullscreen('floor')">
              <Minimize v-if="isFullscreen" :size="14" />
              <Maximize v-else :size="14" />
            </el-button>
          </template>
        </vxe-toolbar>

        <!-- 可编辑表格 -->
        <div class="table-container" v-loading="floorLoading">
          <vxe-table
            ref="floorTableRef"
            :data="floorRatioList"
            show-footer
            :footer-method="getFloorSummary"
            :export-config="{}"
            :print-config="{}"
          >
            <vxe-column field="businessTypeName" :title="t('merchant.businessPlan.colBusinessType')" min-width="140">
              <template #default="{ row }">
                <el-select
                  v-model="row.businessTypeId"
                  :placeholder="t('merchant.businessPlan.selectBusinessType')"
                  filterable
                  size="small"
                  class="type-select"
                  popper-class="table-inner-popper"
                  @change="(val) => handleFloorTypeChange(row, val)"
                >
                  <el-option
                    v-for="item in getAvailableFloorTypes(row)"
                    :key="item.id"
                    :label="item.typeName"
                    :value="item.id"
                  >
                    <span class="type-option">
                      <span class="type-color" :style="{ background: item.color || '#909399' }"></span>
                      {{ item.typeName }}
                    </span>
                  </el-option>
                </el-select>
              </template>
            </vxe-column>

            <vxe-column field="targetRatio" :title="t('merchant.businessPlan.colTargetPercent')" min-width="130">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.targetRatio"
                  :min="0"
                  :max="100"
                  :precision="1"
                  :controls="false"
                  size="small"
                  class="ratio-input"
                />
              </template>
            </vxe-column>

            <vxe-column field="minRatio" :title="t('merchant.businessPlan.colMinPercent')" min-width="110">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.minRatio"
                  :min="0"
                  :max="100"
                  :precision="1"
                  :controls="false"
                  size="small"
                  class="ratio-input"
                />
              </template>
            </vxe-column>

            <vxe-column field="maxRatio" :title="t('merchant.businessPlan.colMaxPercent')" min-width="110">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.maxRatio"
                  :min="0"
                  :max="100"
                  :precision="1"
                  :controls="false"
                  size="small"
                  class="ratio-input"
                />
              </template>
            </vxe-column>

            <vxe-column field="currentRatio" :title="t('merchant.businessPlan.colActualPercent')" min-width="110">
              <template #default="{ row }">
                <span class="actual-ratio">{{ row.currentRatio != null ? row.currentRatio.toFixed(1) : '0.0' }}</span>
              </template>
            </vxe-column>

            <vxe-column field="currentArea" :title="t('merchant.businessPlan.colAreaSqm')" min-width="110">
              <template #default="{ row }">
                <span>{{ formatNumber(row.currentArea) }}</span>
              </template>
            </vxe-column>

            <vxe-column field="currentCount" :title="t('merchant.businessPlan.colShopCount')" min-width="80">
              <template #default="{ row }">
                <span>{{ row.currentCount != null ? row.currentCount : '-' }}</span>
              </template>
            </vxe-column>

            <vxe-column field="deviation" :title="t('merchant.businessPlan.colDeviation')" min-width="80">
              <template #default="{ row }">
                <span class="deviation" :class="getDeviationClass(row)">
                  {{ formatDeviation(row) }}
                </span>
              </template>
            </vxe-column>
            <vxe-column :title="t('common.operation')" width="60" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" size="small" @click="handleFloorDelete(row)" v-hasPermi="['merchant:businessPlan:edit']">
                  <Trash2 :size="14" />
                </el-button>
              </template>
            </vxe-column>
          </vxe-table>

          <!-- 空状态 -->
          <el-empty v-if="!floorLoading && floorRatioList.length === 0 && floorId" :description="t('merchant.businessPlan.noDataCopy')">
            <el-button type="primary" @click="handleFloorCopyFromOrg" v-hasPermi="['merchant:businessPlan:edit']">
              <Copy class="el-icon--left" />{{ t('merchant.businessPlan.copyFromProject') }}
            </el-button>
          </el-empty>
          <el-empty v-if="!floorId" :description="t('merchant.businessPlan.selectBuildingFloor')" />
        </div>

        <!-- 合计校验提示 -->
        <div class="summary-bar" v-if="floorRatioList.length > 0">
          <span class="summary-item">
            {{ t('merchant.businessPlan.targetTotal') }}
            <strong :class="{ 'text-danger': floorTotalTarget !== 100, 'text-success': floorTotalTarget === 100 }">
              {{ floorTotalTarget.toFixed(1) }}%
            </strong>
          </span>
          <span class="summary-item">
            {{ t('merchant.businessPlan.actualTotal') }} <strong>{{ floorTotalCurrent.toFixed(1) }}%</strong>
          </span>
          <span class="summary-item warning-count" v-if="floorWarningCount > 0">
            <AlertTriangle class="icon-warning" :size="14" />
            {{ t('merchant.businessPlan.overLimitShort', { count: floorWarningCount }) }}
          </span>
        </div>

        <!-- 操作按钮 -->
        <div class="action-bar" v-if="floorId">
          <div class="action-left">
            <el-button @click="handleFloorAdd" v-hasPermi="['merchant:businessPlan:edit']">
              <Plus class="el-icon--left" />{{ t('merchant.businessPlan.addRow') }}
            </el-button>
            <el-button @click="handleFloorCopyFromOrg" :loading="floorIniting" v-hasPermi="['merchant:businessPlan:edit']">
              <Copy class="el-icon--left" />{{ t('merchant.businessPlan.copyFromProject') }}
            </el-button>
            <el-button @click="handleFloorRefresh" :loading="floorRefreshing" v-hasPermi="['merchant:businessPlan:list']">
              <RefreshCw class="el-icon--left" />{{ t('merchant.businessPlan.refreshActual') }}
            </el-button>
            <el-button @click="handleFloorReset" :loading="floorResetting" v-hasPermi="['merchant:businessPlan:edit']">
              <RotateCcw class="el-icon--left" />{{ t('merchant.businessPlan.resetToAverage') }}
            </el-button>
          </div>
          <div class="action-right">
            <el-button type="primary" @click="handleFloorSave" :loading="floorSaving" v-hasPermi="['merchant:businessPlan:edit']">
              <Save class="el-icon--left" />{{ t('merchant.businessPlan.batchSave') }}
            </el-button>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

  </div>
</template>

<script setup name="BusinessPlan">
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { AlertTriangle, Maximize, Minimize, Plus, Trash2 } from 'lucide-vue-next'

const { t } = useI18n()

// API
import { getOrgRatioList, batchSaveOrgRatio, initOrgRatio, refreshOrgRatio, getShopSummary, deleteOrgRatio } from '@/api/merchant/orgRatio'
import {
  getFloorRatioList,
  batchSaveFloorRatio,
  initFloorRatio,
  refreshFloorRatio,
  resetFloorRatioToAverage,
  getFloorStats,
  deleteFloorRatio
} from '@/api/merchant/floorRatio'
import { getOrganizationTree, getOrganizationById } from '@/api/organization'
import { getActiveBusinessTypes } from '@/api/system/businessType'
import { getBuildingList } from '@/api/asset/building'
import { getFloorsByBuildingId } from '@/api/asset/floor'

// ===================== 公共状态 =====================
const activeTab = ref('org')
const orgId = ref(null)
const year = ref(String(new Date().getFullYear()))
const orgTree = ref([])

// ===================== 表格/工具栏 Refs =====================
const orgTableRef = ref()
const orgToolbarRef = ref()
const floorTableRef = ref()
const floorToolbarRef = ref()

// ===================== L1 项目级状态 =====================
const orgRatioList = ref([])
const orgRentableArea = ref(null)
const orgShopSummary = ref({ totalArea: 0, totalCount: 0 })
const orgLoading = ref(false)
const orgSaving = ref(false)
const orgIniting = ref(false)
const orgRefreshing = ref(false)

// ===================== L2 楼层级状态 =====================
const buildingId = ref(null)
const floorId = ref(null)
const buildingList = ref([])
const floorList = ref([])
const floorRatioList = ref([])
const floorLoading = ref(false)
const floorSaving = ref(false)
const floorIniting = ref(false)
const floorRefreshing = ref(false)
const floorResetting = ref(false)
const floorStatsData = ref({ shopCount: 0, totalArea: 0 })

// ===================== 业态类型数据 =====================
const allBusinessTypes = ref([])

async function ensureBusinessTypes() {
  if (allBusinessTypes.value.length > 0) return
  try {
    const res = await getActiveBusinessTypes()
    if (res.code === 200) {
      allBusinessTypes.value = (res.data || []).filter(bt => bt.level === 1)
    }
  } catch (error) {
    console.error('加载业态类型失败:', error)
  }
}

function getAvailableOrgTypes(currentRow) {
  const addedIds = orgRatioList.value
    .filter(item => item !== currentRow && item.businessTypeId)
    .map(item => item.businessTypeId)
  return allBusinessTypes.value.filter(bt => !addedIds.includes(bt.id))
}

function getAvailableFloorTypes(currentRow) {
  const addedIds = floorRatioList.value
    .filter(item => item !== currentRow && item.businessTypeId)
    .map(item => item.businessTypeId)
  return allBusinessTypes.value.filter(bt => !addedIds.includes(bt.id))
}

function handleOrgTypeChange(row, val) {
  const bt = allBusinessTypes.value.find(t => t.id === val)
  if (bt) {
    row.businessTypeName = bt.typeName
    row.businessTypeColor = bt.color || '#909399'
  }
}

function handleFloorTypeChange(row, val) {
  const bt = allBusinessTypes.value.find(t => t.id === val)
  if (bt) {
    row.businessTypeName = bt.typeName
    row.businessTypeColor = bt.color || '#909399'
  }
}

// ===================== 计算属性 - 项目级 =====================
const orgTotalTarget = computed(() => {
  return orgRatioList.value.reduce((sum, item) => sum + (item.targetRatio || 0), 0)
})

const orgTotalCurrent = computed(() => {
  return orgRatioList.value.reduce((sum, item) => sum + (item.currentRatio || 0), 0)
})

const orgWarningCount = computed(() => {
  return orgRatioList.value.filter(item => {
    const current = item.currentRatio || 0
    const min = item.minRatio || 0
    const max = item.maxRatio || 100
    return current < min || current > max
  }).length
})

const orgHasArea = computed(() => {
  return orgRentableArea.value != null && orgRentableArea.value > 0
})

const orgStats = computed(() => {
  // 总面积和总铺位数使用汇总接口数据（含未分配业态的铺位）
  const totalArea = Number(orgShopSummary.value.totalArea) || 0
  const totalCount = Number(orgShopSummary.value.totalCount) || 0
  // 已分配业态的面积（各行累加）
  const assignedArea = orgRatioList.value.reduce((sum, item) => sum + (item.totalArea || 0), 0)
  const assignedCount = orgRatioList.value.reduce((sum, item) => sum + (item.totalCount || 0), 0)
  const coverageRate = totalArea > 0 ? (assignedArea / totalArea) * 100 : 0
  return { totalArea, totalCount, assignedArea, assignedCount, coverageRate }
})

// ===================== 计算属性 - 楼层级 =====================
const floorTotalTarget = computed(() => {
  return floorRatioList.value.reduce((sum, item) => sum + (item.targetRatio || 0), 0)
})

const floorTotalCurrent = computed(() => {
  return floorRatioList.value.reduce((sum, item) => sum + (item.currentRatio || 0), 0)
})

const floorWarningCount = computed(() => {
  return floorRatioList.value.filter(item => {
    const current = item.currentRatio || 0
    const min = item.minRatio || 0
    const max = item.maxRatio || 100
    return current < min || current > max
  }).length
})

const floorStats = computed(() => {
  const totalArea = Number(floorStatsData.value.totalArea) || 0
  const shopCount = Number(floorStatsData.value.shopCount) || 0
  const assignedArea = floorRatioList.value.reduce((sum, item) => sum + (item.currentArea || 0), 0)
  const assignedCount = floorRatioList.value.reduce((sum, item) => sum + (item.currentCount || 0), 0)
  const coverageRate = totalArea > 0 ? (assignedArea / totalArea) * 100 : 0
  return { totalArea, shopCount, assignedArea, assignedCount, coverageRate }
})

// ===================== 工具函数 =====================
function formatNumber(val) {
  if (val == null || val === '') return '-'
  return Number(val).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatDeviation(row) {
  const current = row.currentRatio || 0
  const target = row.targetRatio || 0
  const deviation = current - target
  if (deviation === 0) return '0.0'
  return deviation > 0 ? `+${deviation.toFixed(1)}` : deviation.toFixed(1)
}

function getDeviationClass(row) {
  const current = row.currentRatio || 0
  const min = row.minRatio || 0
  const max = row.maxRatio || 100
  if (current < min || current > max) return 'is-danger'
  const target = row.targetRatio || 0
  if (Math.abs(current - target) > 5) return 'is-warning'
  return 'is-normal'
}

// 自定义合计行 - 项目级
function getOrgSummary({ columns, data }) {
  return [
    columns.map((column, columnIndex) => {
      if (columnIndex === 0) return t('merchant.businessPlan.footerTotal')
      if (column.field === 'targetRatio') return orgTotalTarget.value.toFixed(1) + '%'
      if (column.field === 'currentRatio') return orgTotalCurrent.value.toFixed(1) + '%'
      if (column.field === 'totalArea') {
        const total = orgRatioList.value.reduce((sum, item) => sum + (item.totalArea || 0), 0)
        return formatNumber(total)
      }
      if (column.field === 'totalCount') {
        const total = orgRatioList.value.reduce((sum, item) => sum + (item.totalCount || 0), 0)
        return total || '-'
      }
      return ''
    })
  ]
}

// 自定义合计行 - 楼层级
function getFloorSummary({ columns, data }) {
  return [
    columns.map((column, columnIndex) => {
      if (columnIndex === 0) return t('merchant.businessPlan.footerTotal')
      if (column.field === 'targetRatio') return floorTotalTarget.value.toFixed(1) + '%'
      if (column.field === 'currentRatio') return floorTotalCurrent.value.toFixed(1) + '%'
      if (column.field === 'currentArea') {
        const total = floorRatioList.value.reduce((sum, item) => sum + (item.currentArea || 0), 0)
        return formatNumber(total)
      }
      if (column.field === 'currentCount') {
        const total = floorRatioList.value.reduce((sum, item) => sum + (item.currentCount || 0), 0)
        return total || '-'
      }
      return ''
    })
  ]
}

// ===================== 数据加载 =====================
async function loadOrgTree() {
  try {
    const res = await getOrganizationTree()
    orgTree.value = res.data || []
  } catch (error) {
    console.error('加载组织树失败:', error)
  }
}

async function loadOrgRatioList() {
  if (!orgId.value || !year.value) return
  orgLoading.value = true
  try {
    // 先刷新实际占比（确保 currentRatio/totalArea/totalCount 反映最新落位数据）
    await refreshOrgRatio(orgId.value, year.value).catch(() => {})
    const [ratioRes, summaryRes] = await Promise.all([
      getOrgRatioList(orgId.value, year.value),
      getShopSummary(orgId.value)
    ])
    orgRatioList.value = ratioRes.data || []
    orgShopSummary.value = summaryRes.data || { totalArea: 0, totalCount: 0 }
  } catch (error) {
    console.error('加载项目业态配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.loadProjectFailed'))
    orgRatioList.value = []
  } finally {
    orgLoading.value = false
  }
}

async function loadBuildingList() {
  if (!orgId.value) return
  try {
    const res = await getBuildingList({ orgId: orgId.value })
    buildingList.value = res.data || res.rows || []
  } catch (error) {
    console.error('加载楼栋列表失败:', error)
    buildingList.value = []
  }
}

async function loadFloorList() {
  if (!buildingId.value) {
    floorList.value = []
    return
  }
  try {
    const res = await getFloorsByBuildingId(buildingId.value)
    floorList.value = res.data || []
  } catch (error) {
    console.error('加载楼层列表失败:', error)
    floorList.value = []
  }
}

async function loadFloorRatioList() {
  if (!floorId.value || !year.value) return
  floorLoading.value = true
  try {
    // 先刷新实际占比（确保 currentRatio/currentArea/currentCount 反映最新落位数据）
    await refreshFloorRatio(floorId.value).catch(() => {})
    const [ratioRes, statsRes] = await Promise.all([
      getFloorRatioList(floorId.value, year.value),
      getFloorStats(floorId.value)
    ])
    floorRatioList.value = ratioRes.data || []
    floorStatsData.value = statsRes.data || { shopCount: 0, totalArea: 0 }
  } catch (error) {
    console.error('加载楼层业态配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.loadFloorFailed'))
    floorRatioList.value = []
  } finally {
    floorLoading.value = false
  }
}

// ===================== 事件处理 - 公共 =====================
async function handleOrgChange() {
  // 项目变更时清空下级选择
  buildingId.value = null
  floorId.value = null
  floorList.value = []
  floorRatioList.value = []
  orgRentableArea.value = null

  if (orgId.value) {
    // 获取项目详情以检查可租赁面积
    try {
      const res = await getOrganizationById(orgId.value)
      if (res.code === 200 && res.data) {
        orgRentableArea.value = res.data.rentableArea
      }
    } catch (error) {
      console.error('获取项目详情失败:', error)
    }
  }

  if (activeTab.value === 'org') {
    loadOrgRatioList()
  }
  // 同时加载楼栋列表，以便切换到楼层tab时使用
  loadBuildingList()
}

function handleYearChange() {
  if (activeTab.value === 'org') {
    loadOrgRatioList()
  } else if (activeTab.value === 'floor' && floorId.value) {
    loadFloorRatioList()
  }
}

function handleTabChange(tab) {
  if (tab === 'org') {
    loadOrgRatioList()
  } else if (tab === 'floor') {
    if (buildingList.value.length === 0 && orgId.value) {
      loadBuildingList()
    }
    if (floorId.value) {
      loadFloorRatioList()
    }
  }
}

// ===================== 事件处理 - 项目级 =====================
async function handleOrgInit() {
  if (!orgId.value) {
    ElMessage.warning(t('merchant.businessPlan.selectProjectMsg'))
    return
  }
  try {
    await ElMessageBox.confirm(
      t('merchant.businessPlan.initConfirm'),
      t('merchant.businessPlan.initTitle'),
      { type: 'info' }
    )
  } catch {
    return
  }

  orgIniting.value = true
  try {
    await initOrgRatio(orgId.value, year.value)
    await loadOrgRatioList()
    ElMessage.success(t('merchant.businessPlan.initSuccess'))
  } catch (error) {
    console.error('初始化配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.initFailed'))
  } finally {
    orgIniting.value = false
  }
}

async function handleOrgRefresh() {
  if (!orgId.value) return
  orgRefreshing.value = true
  try {
    await loadOrgRatioList()
    ElMessage.success(t('merchant.businessPlan.refreshSuccess'))
  } catch (error) {
    console.error('刷新实际占比失败:', error)
    ElMessage.error(t('merchant.businessPlan.refreshFailed'))
  } finally {
    orgRefreshing.value = false
  }
}

async function handleOrgSave() {
  if (orgTotalTarget.value !== 100) {
    try {
      await ElMessageBox.confirm(
        t('merchant.businessPlan.totalNotHundred', { total: orgTotalTarget.value.toFixed(1) }),
        t('merchant.businessPlan.totalCheckTitle'),
        { type: 'warning' }
      )
    } catch {
      return
    }
  }

  orgSaving.value = true
  try {
    await batchSaveOrgRatio(orgId.value, year.value, orgRatioList.value)
    ElMessage.success(t('merchant.businessPlan.saveSuccess'))
  } catch (error) {
    console.error('保存配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.saveFailed'))
  } finally {
    orgSaving.value = false
  }
}

async function handleOrgAdd() {
  await ensureBusinessTypes()
  orgRatioList.value.push({
    id: null,
    orgId: orgId.value,
    businessTypeId: null,
    businessTypeName: null,
    businessTypeColor: '#909399',
    year: Number(year.value),
    targetRatio: 0,
    minRatio: 0,
    maxRatio: 100,
    currentRatio: 0,
    totalArea: 0,
    totalCount: 0,
    status: 1
  })
}

async function handleOrgDelete(row) {
  // 未保存的行直接从列表移除
  if (!row.id) {
    const index = orgRatioList.value.indexOf(row)
    if (index > -1) orgRatioList.value.splice(index, 1)
    return
  }
  try {
    await ElMessageBox.confirm(
      t('merchant.businessPlan.deleteConfirm', { name: row.businessTypeName || t('merchant.businessPlan.selectBusinessType') }),
      t('common.deleteConfirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await deleteOrgRatio(row.id)
    ElMessage.success(t('common.deleteSuccess'))
    await loadOrgRatioList()
  } catch (error) {
    console.error('删除业态配比失败:', error)
    ElMessage.error(error?.message || t('merchant.businessPlan.deleteFailed'))
  }
}

// ===================== 事件处理 - 楼层级 =====================
function handleBuildingChange() {
  floorId.value = null
  floorRatioList.value = []
  loadFloorList()
}

function handleFloorChange() {
  if (floorId.value) {
    loadFloorRatioList()
  } else {
    floorRatioList.value = []
    floorStatsData.value = { shopCount: 0, totalArea: 0 }
  }
}

async function handleFloorCopyFromOrg() {
  if (!floorId.value) {
    ElMessage.warning(t('merchant.businessPlan.selectFloorMsg'))
    return
  }
  if (!orgId.value) {
    ElMessage.warning(t('merchant.businessPlan.selectProjectMsg'))
    return
  }

  try {
    await ElMessageBox.confirm(
      t('merchant.businessPlan.copyConfirm'),
      t('merchant.businessPlan.copyTitle'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  floorIniting.value = true
  try {
    const res = await initFloorRatio(floorId.value, orgId.value, true)
    floorRatioList.value = res.data || []
    ElMessage.success(t('merchant.businessPlan.copySuccess'))
  } catch (error) {
    console.error('从项目级复制失败:', error)
    ElMessage.error(t('merchant.businessPlan.copyFailed'))
  } finally {
    floorIniting.value = false
  }
}

async function handleFloorRefresh() {
  if (!floorId.value) return
  floorRefreshing.value = true
  try {
    await loadFloorRatioList()
    ElMessage.success(t('merchant.businessPlan.refreshSuccess'))
  } catch (error) {
    console.error('刷新实际占比失败:', error)
    ElMessage.error(t('merchant.businessPlan.refreshFailed'))
  } finally {
    floorRefreshing.value = false
  }
}

async function handleFloorReset() {
  if (!floorId.value) return
  try {
    await ElMessageBox.confirm(
      t('merchant.businessPlan.resetConfirm'),
      t('merchant.businessPlan.resetTitle'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  floorResetting.value = true
  try {
    const res = await resetFloorRatioToAverage(floorId.value)
    floorRatioList.value = res.data || []
    ElMessage.success(t('merchant.businessPlan.resetSuccess'))
  } catch (error) {
    console.error('重置配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.resetFailed'))
  } finally {
    floorResetting.value = false
  }
}

async function handleFloorSave() {
  if (floorTotalTarget.value !== 100) {
    try {
      await ElMessageBox.confirm(
        t('merchant.businessPlan.totalNotHundred', { total: floorTotalTarget.value.toFixed(1) }),
        t('merchant.businessPlan.totalCheckTitle'),
        { type: 'warning' }
      )
    } catch {
      return
    }
  }

  floorSaving.value = true
  try {
    await batchSaveFloorRatio(floorRatioList.value)
    ElMessage.success(t('merchant.businessPlan.saveSuccess'))
  } catch (error) {
    console.error('保存配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.saveFailed'))
  } finally {
    floorSaving.value = false
  }
}

async function handleFloorAdd() {
  await ensureBusinessTypes()
  floorRatioList.value.push({
    id: null,
    floorId: floorId.value,
    businessTypeId: null,
    businessTypeName: null,
    businessTypeColor: '#909399',
    year: Number(year.value),
    targetRatio: 0,
    minRatio: 0,
    maxRatio: 100,
    currentRatio: 0,
    currentArea: 0,
    currentCount: 0,
    status: 1
  })
}

async function handleFloorDelete(row) {
  // 未保存的行直接从列表移除
  if (!row.id) {
    const index = floorRatioList.value.indexOf(row)
    if (index > -1) floorRatioList.value.splice(index, 1)
    return
  }
  try {
    await ElMessageBox.confirm(
      t('merchant.businessPlan.deleteConfirm', { name: row.businessTypeName || t('merchant.businessPlan.selectBusinessType') }),
      t('common.deleteConfirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await deleteFloorRatio(row.id)
    ElMessage.success(t('common.deleteSuccess'))
    await loadFloorRatioList()
  } catch (error) {
    console.error('删除楼层业态配比失败:', error)
    ElMessage.error(error?.message || t('merchant.businessPlan.deleteFailed'))
  }
}

// ===================== 全屏切换 =====================
const isFullscreen = ref(false)

function toggleFullscreen(tab) {
  const tableRef = tab === 'org' ? orgTableRef : floorTableRef
  const el = tableRef.value?.$el?.closest('.el-tab-pane') || tableRef.value?.$el?.parentElement
  if (!el) return

  if (!document.fullscreenElement) {
    el.requestFullscreen().then(() => {
      isFullscreen.value = true
      el.style.background = getComputedStyle(document.documentElement).getPropertyValue('--bg-card').trim()
      el.style.padding = '16px'
      el.style.overflow = 'auto'
    }).catch(() => {})
  } else {
    document.exitFullscreen().then(() => {
      isFullscreen.value = false
    }).catch(() => {})
  }
}

// 监听 ESC 退出全屏
document.addEventListener('fullscreenchange', () => {
  if (!document.fullscreenElement) {
    isFullscreen.value = false
  }
})

// ===================== 初始化 =====================
onMounted(async () => {
  loadOrgTree()
  // 预加载业态类型，确保下拉框能显示名称而非ID
  await ensureBusinessTypes()
  // 绑定工具栏到表格
  nextTick(() => {
    orgTableRef.value?.connect(orgToolbarRef.value)
    floorTableRef.value?.connect(floorToolbarRef.value)
  })
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}

.page-header {
  margin-bottom: 16px;
}

.page-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.filter-bar {
  margin-bottom: 12px;
  padding: 12px 16px;
  background: var(--bg-card);
  border-radius: 4px;
  border: 1px solid var(--border-light);
}

.filter-bar .el-form-item {
  margin-bottom: 0;
}

/* 统计卡片 */
.stat-cards {
  margin-bottom: 16px;
}

.stat-card {
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: 6px;
  padding: 16px 20px;
  text-align: center;
}

.stat-label {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary);
}

/* 比例可视化条 */
.ratio-visual-bar {
  margin-bottom: 16px;
}

.ratio-bar-container {
  display: flex;
  height: 28px;
  border-radius: 4px;
  overflow: hidden;
  background: var(--bg-section);
}

.ratio-bar-segment {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 2px;
  transition: width 0.3s ease;
}

.bar-label {
  font-size: 11px;
  color: #fff;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  padding: 0 4px;
}

.ratio-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-regular);
}

.legend-color {
  width: 10px;
  height: 10px;
  border-radius: 2px;
  flex-shrink: 0;
}

/* 楼层筛选 */
.floor-filter {
  margin-bottom: 12px;
}

.floor-filter .el-form-item {
  margin-bottom: 0;
}

/* 表格容器 */
.table-container {
  min-height: 200px;
}

/* 业态类型单元格 */
.type-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.type-color {
  width: 12px;
  height: 12px;
  border-radius: 2px;
  flex-shrink: 0;
}

/* 业态类型选项 */
.type-option {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 可编辑输入 */
.ratio-input {
  width: 100%;
}

.ratio-input :deep(.el-input__inner) {
  text-align: center;
  padding: 0 8px;
}

.ratio-input :deep(.el-input) {
  width: 100%;
}

/* 业态类型下拉选择 */
.type-select {
  width: 100%;
}

.type-select :deep(.el-input) {
  width: 100%;
}

/* 实际比例 */
.actual-ratio {
  font-weight: 500;
  color: var(--text-regular);
}

/* 偏差 */
.deviation {
  font-weight: 600;
}

.deviation.is-normal {
  color: #67c23a;
}

.deviation.is-warning {
  color: #e6a23c;
}

.deviation.is-danger {
  color: #f56c6c;
}

/* 合计栏 */
.summary-bar {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 10px 16px;
  margin-top: 12px;
  background: var(--bg-section);
  border-radius: 4px;
  font-size: 13px;
}

.summary-item {
  color: var(--text-regular);
}

.summary-item strong {
  color: var(--text-primary);
}

.text-danger {
  color: #f56c6c !important;
}

.text-success {
  color: #67c23a !important;
}

.text-warning {
  color: #e6a23c !important;
}

.warning-count {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #e6a23c;
}

.icon-warning {
  color: #e6a23c;
}

/* 操作按钮栏 */
.action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  margin-top: 8px;
  border-top: 1px solid var(--border-light);
}

.action-left {
  display: flex;
  gap: 8px;
}

.action-right {
  display: flex;
  gap: 8px;
}

/* Element Plus 图标兼容 */
.el-icon--left {
  margin-right: 4px;
  width: 14px;
  height: 14px;
}
</style>
