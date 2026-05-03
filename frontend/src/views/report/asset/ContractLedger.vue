<template>
  <div class="contract-ledger-page">
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
      @export="handleExport"
    >
      <template #extra>
        <el-form-item :label="t('report.contractLedger.keyword')">
          <el-input v-model="keyword" :placeholder="t('common.selectPlaceholder')" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item :label="t('report.contractLedger.contractStatus')">
          <el-select v-model="contractStatus" :placeholder="t('common.selectPlaceholder')" clearable style="width: 140px" :teleported="false">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="待审批" value="PENDING" />
            <el-option label="已生效" value="ACTIVE" />
            <el-option label="已到期" value="EXPIRED" />
            <el-option label="已终止" value="TERMINATED" />
          </el-select>
        </el-form-item>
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
        <vxe-column field="contractNo" :title="t('report.contractLedger.contractNo')" min-width="140" align="center">
          <template #default="{ row }">
            <span class="contract-no">{{ row.contractNo }}</span>
          </template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.contractLedger.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.contractLedger.brandName')" min-width="90" />
        <vxe-column field="assetName" :title="t('report.contractLedger.assetName')" min-width="100" />
        <vxe-column field="assetTypeName" :title="t('report.contractLedger.assetTypeName')" width="90" align="center" />
        <vxe-column field="buildingName" :title="t('report.contractLedger.buildingName')" width="90" align="center" />
        <vxe-column field="floorName" :title="t('report.contractLedger.floorName')" width="80" align="center" />
        <vxe-column field="businessTypeName" :title="t('report.contractLedger.businessTypeName')" width="80" align="center">
          <template #default="{ row }">
            <span>{{ row.businessTypeName || '-' }}</span>
          </template>
        </vxe-column>
        <vxe-column field="leaseArea" :title="t('report.contractLedger.leaseArea')" width="100" align="right">
          <template #default="{ row }">
            {{ row.leaseArea != null ? Number(row.leaseArea).toFixed(2) : '-' }}
          </template>
        </vxe-column>
        <vxe-column field="standardRent" :title="t('report.contractLedger.standardRent')" width="110" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.standardRent) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="contractStart" :title="t('report.contractLedger.contractStart')" width="110" align="center" />
        <vxe-column field="contractEnd" :title="t('report.contractLedger.contractEnd')" width="110" align="center" />
        <vxe-column field="contractStatusName" :title="t('report.contractLedger.contractStatusName')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.contractStatus)" size="small">
              {{ row.contractStatusName }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column field="signCompanyName" :title="t('report.contractLedger.signCompanyName')" min-width="120" />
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
import { getContractLedger } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()

const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const allData = ref([])
const keyword = ref(null)
const contractStatus = ref(null)
const assetType = ref(null)

const queryParams = ref({ page: 1, size: 20 })

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return allData.value.slice(start, start + queryParams.value.size)
})

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }

const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const getStatusType = (status) => {
  const map = { ACTIVE: 'success', PENDING: 'warning', DRAFT: 'info', EXPIRED: 'danger', TERMINATED: 'info' }
  return map[status] || 'info'
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const requestParams = {}
    if (keyword.value) requestParams.keyword = keyword.value
    if (contractStatus.value) requestParams.contractStatus = contractStatus.value
    if (assetType.value) requestParams.assetType = assetType.value
    if (params.buildingId) requestParams.buildingId = params.buildingId

    const res = await getContractLedger(requestParams)
    if (res.code === 200) {
      allData.value = res.data || []
      queryParams.value.page = 1
    }
  } catch (error) {
    console.error('Load contract ledger failed:', error)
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
    { key: 'contractNo', title: t('report.contractLedger.contractNo') },
    { key: 'merchantName', title: t('report.contractLedger.merchantName') },
    { key: 'brandName', title: t('report.contractLedger.brandName') },
    { key: 'assetName', title: t('report.contractLedger.assetName') },
    { key: 'assetTypeName', title: t('report.contractLedger.assetTypeName') },
    { key: 'buildingName', title: t('report.contractLedger.buildingName') },
    { key: 'leaseArea', title: t('report.contractLedger.leaseArea') },
    { key: 'standardRent', title: t('report.contractLedger.standardRent') },
    { key: 'contractStart', title: t('report.contractLedger.contractStart') },
    { key: 'contractEnd', title: t('report.contractLedger.contractEnd') },
    { key: 'contractStatusName', title: t('report.contractLedger.contractStatusName') },
    { key: 'signCompanyName', title: t('report.contractLedger.signCompanyName') }
  ]
  exportToExcel(allData.value, columns, t('report.contractLedger.title'))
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
.contract-ledger-page {
  padding: 16px;
  background: var(--bg-section);

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .contract-no {
      font-family: monospace;
      font-size: 12px;
    }

    .amount {
      font-weight: 500;
    }
  }
}
</style>
