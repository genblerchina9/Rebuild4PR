<template>
  <div class="vacant-asset-page">
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
      @export="handleExport"
    >
      <template #extra>
        <el-form-item :label="t('report.contractLedger.assetType')">
          <el-select v-model="assetType" :placeholder="t('common.selectPlaceholder')" clearable style="width: 130px" :teleported="false">
            <el-option label="铺位" value="SHOP" />
            <el-option label="写字间" value="OFFICE_SPACE" />
            <el-option label="广告位" value="ADVERTISING" />
            <el-option label="仓库" value="WAREHOUSE" />
            <el-option label="车位" value="PARKING" />
            <el-option label="共享空间" value="SHARED_SPACE" />
          </el-select>
        </el-form-item>
      </template>
    </ReportFilter>

    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #tools>
        <el-button circle :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleFullscreen">
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>

    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="pageData"
        :export-config="exportConfig"
        :print-config="{}"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="55" align="center" />
        <vxe-column field="assetTypeName" :title="t('report.vacantAssetDetail.assetTypeName')" width="90" align="center" />
        <vxe-column field="assetCode" :title="t('report.vacantAssetDetail.assetCode')" width="120" align="center">
          <template #default="{ row }">
            <span class="asset-code">{{ row.assetCode }}</span>
          </template>
        </vxe-column>
        <vxe-column field="assetName" :title="t('report.vacantAssetDetail.assetName')" min-width="140" />
        <vxe-column field="buildingName" :title="t('report.vacantAssetDetail.buildingName')" width="100" align="center">
          <template #default="{ row }">
            {{ row.buildingName || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="floorName" :title="t('report.vacantAssetDetail.floorName')" width="90" align="center">
          <template #default="{ row }">
            {{ row.floorName || '-' }}
          </template>
        </vxe-column>
        <vxe-column field="area" :title="t('report.vacantAssetDetail.area')" width="100" align="right">
          <template #default="{ row }">
            {{ row.area != null ? Number(row.area).toFixed(2) : '-' }}
          </template>
        </vxe-column>
        <vxe-column field="statusName" :title="t('report.vacantAssetDetail.statusName')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ row.statusName }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="vacantDays" :title="t('report.vacantAssetDetail.vacantDays')" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.vacantDays > 30" class="vacant-warning">{{ row.vacantDays }}</span>
            <span v-else>{{ row.vacantDays }}</span>
          </template>
        </vxe-column>
        <vxe-column field="businessTypeName" :title="t('report.vacantAssetDetail.businessTypeName')" width="100" align="center">
          <template #default="{ row }">
            {{ row.businessTypeName || '-' }}
          </template>
        </vxe-column>
      </vxe-table>
    </div>

    <vxe-pager
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="allData.length"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getVacantAssetDetail } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()

const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const allData = ref([])
const assetType = ref(null)

const queryParams = ref({ page: 1, size: 20 })

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return allData.value.slice(start, start + queryParams.value.size)
})

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }

const getStatusType = (status) => {
  const map = { AVAILABLE: 'danger', MAINTENANCE: 'warning', RESERVED: 'info' }
  return map[status] || 'info'
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const requestParams = {}
    if (assetType.value) requestParams.assetType = assetType.value
    if (params.buildingId) requestParams.buildingId = params.buildingId

    const res = await getVacantAssetDetail(requestParams)
    if (res.code === 200) {
      allData.value = res.data || []
      queryParams.value.page = 1
    }
  } catch (error) {
    console.error('Load vacant asset detail failed:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = (params) => {
  queryParams.value.page = 1
  loadData(params)
}

const handleExport = () => {
  if (!allData.value.length) {
    ElMessage.warning(t('common.noData') || '暂无数据可导出')
    return
  }
  const columns = [
    { key: 'assetTypeName', title: t('report.vacantAssetDetail.assetTypeName') },
    { key: 'assetCode', title: t('report.vacantAssetDetail.assetCode') },
    { key: 'assetName', title: t('report.vacantAssetDetail.assetName') },
    { key: 'buildingName', title: t('report.vacantAssetDetail.buildingName') },
    { key: 'floorName', title: t('report.vacantAssetDetail.floorName') },
    { key: 'area', title: t('report.vacantAssetDetail.area') },
    { key: 'statusName', title: t('report.vacantAssetDetail.statusName') },
    { key: 'vacantDays', title: t('report.vacantAssetDetail.vacantDays') },
    { key: 'businessTypeName', title: t('report.vacantAssetDetail.businessTypeName') }
  ]
  exportToExcel(allData.value, columns, t('report.vacantAssetDetail.title'))
}

const handlePageChange = () => {}

const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500
}

onMounted(() => {
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
  loadData()
})
</script>

<style lang="scss" scoped>
.vacant-asset-page {
  padding: 16px;
  background: var(--bg-section);

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .asset-code {
      font-family: monospace;
      font-size: 12px;
    }

    .vacant-warning {
      color: var(--danger);
      font-weight: 600;
    }
  }
}
</style>
