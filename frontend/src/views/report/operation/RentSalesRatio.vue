<template>
  <div class="rent-sales-ratio-page">
    <ReportFilter ref="filterRef" @search="handleSearch" @export="handleExport" />
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #tools>
        <el-button circle @click="toggleFullscreen">
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>
    <div class="table-container" v-loading="loading">
      <vxe-table ref="tableRef" :data="pageData" :export-config="exportConfig" :print-config="{}" border stripe show-overflow="tooltip" :height="tableHeight">
        <vxe-column type="seq" :title="t('common.seq')" width="55" align="center" />
        <vxe-column field="yearMonth" :title="t('report.rentSalesRatio.yearMonth')" width="90" align="center" />
        <vxe-column field="merchantName" :title="t('report.rentSalesRatio.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.rentSalesRatio.brandName')" min-width="90" />
        <vxe-column field="shopName" :title="t('report.rentSalesRatio.shopName')" min-width="100" />
        <vxe-column field="salesAmount" :title="t('report.rentSalesRatio.salesAmount')" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.salesAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="rentAmount" :title="t('report.rentSalesRatio.rentAmount')" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.rentAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="rentSalesRatio" :title="t('report.rentSalesRatio.rentSalesRatio')" width="110" align="center">
          <template #default="{ row }">
            <span class="ratio-badge" :class="{ 'ratio-high': row.warningLevel === 'HIGH', 'ratio-normal': row.warningLevel !== 'HIGH' }">
              {{ row.rentSalesRatio != null ? row.rentSalesRatio + '%' : '-' }}
            </span>
          </template>
        </vxe-column>
        <vxe-column field="warningLevel" :title="t('report.rentSalesRatio.warningLevel')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.warningLevel === 'HIGH'" type="danger" size="small">预警</el-tag>
            <el-tag v-else type="success" size="small">正常</el-tag>
          </template>
        </vxe-column>
      </vxe-table>
    </div>
    <vxe-pager v-model:current-page="queryParams.page" v-model:page-size="queryParams.size" :total="allData.length" :page-sizes="[10, 20, 50, 100]" :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']" @page-change="handlePageChange" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getRentSalesRatio } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false), isFullscreen = ref(false), tableRef = ref(), toolbarRef = ref(), filterRef = ref(), tableHeight = ref(500)
const allData = ref([])
const queryParams = ref({ page: 1, size: 20 })
const pageData = computed(() => allData.value.slice((queryParams.value.page - 1) * queryParams.value.size, queryParams.value.page * queryParams.value.size))
const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const formatMoney = (a) => { if (a == null) return '-'; return Number(a).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) }

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.startMonth) req.startMonth = params.startMonth
    if (params.endMonth) req.endMonth = params.endMonth
    const res = await getRentSalesRatio(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = (params) => { queryParams.value.page = 1; loadData(params) }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'yearMonth', title: t('report.rentSalesRatio.yearMonth') },
    { key: 'merchantName', title: t('report.rentSalesRatio.merchantName') },
    { key: 'brandName', title: t('report.rentSalesRatio.brandName') },
    { key: 'shopName', title: t('report.rentSalesRatio.shopName') },
    { key: 'salesAmount', title: t('report.rentSalesRatio.salesAmount') },
    { key: 'rentAmount', title: t('report.rentSalesRatio.rentAmount') },
    { key: 'rentSalesRatio', title: t('report.rentSalesRatio.rentSalesRatio') },
    { key: 'warningLevel', title: t('report.rentSalesRatio.warningLevel') }
  ]
  exportToExcel(allData.value, columns, t('report.rentSalesRatio.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }
onMounted(() => { nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) }); loadData() })
</script>

<style lang="scss" scoped>
.rent-sales-ratio-page { padding: 16px; background: var(--bg-section);
  .table-container { background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px;
    .amount { font-weight: 500; }
    .ratio-badge { display: inline-block; padding: 2px 8px; border-radius: 4px; font-weight: 600; font-size: 13px; }
    .ratio-high { background: var(--bg-danger-light); color: var(--danger); }
    .ratio-normal { background: var(--bg-success-light); color: var(--success); }
  }
}
</style>
