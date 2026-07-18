<template>
  <div class="r22-page" v-loading="loading">
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      date-type="monthrange"
      date-label="统计月份"
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI cards -->
    <el-row :gutter="12" class="kpi-row">
      <el-col :span="6" v-for="kpi in kpiCards" :key="kpi.label">
        <div class="kpi-card">
          <div class="kpi-icon" :style="{ background: kpi.iconBg, color: kpi.iconColor }">
            <Icon :name="kpi.icon" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ kpi.label }}</div>
            <div class="kpi-value">{{ kpi.value }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Data table -->
    <div class="table-card">
      <el-table :data="tableData" size="small" stripe max-height="500">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="shopCode" label="铺位编码" min-width="100" align="center" />
        <el-table-column prop="shopName" label="铺位名称" min-width="120" show-overflow-tooltip />
        <el-table-column prop="area" label="面积 (m²)" min-width="100" align="right">
          <template #default="{ row }">{{ formatNum(row.area) }}</template>
        </el-table-column>
        <el-table-column prop="businessTypeName" label="经营模式" min-width="90" align="center" />
        <el-table-column prop="merchantName" label="商户" min-width="120" show-overflow-tooltip />
        <el-table-column prop="monthlySales" label="月销售额" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.monthlySales) }}</template>
        </el-table-column>
        <el-table-column prop="monthlyRent" label="月租金" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.monthlyRent) }}</template>
        </el-table-column>
        <el-table-column prop="salesPerSqm" label="销售坪效" min-width="100" align="right">
          <template #default="{ row }">{{ formatNum(row.salesPerSqm) }}</template>
        </el-table-column>
        <el-table-column prop="rentPerSqm" label="租金坪效" min-width="100" align="right">
          <template #default="{ row }">{{ formatNum(row.rentPerSqm) }}</template>
        </el-table-column>
        <el-table-column prop="revenuePerSqm" label="综合坪效" min-width="100" align="right">
          <template #default="{ row }">{{ formatNum(row.revenuePerSqm) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'
import { getR22AreaEfficiency } from '@/api/report/index'

const loading = ref(false)
const tableData = ref([])
const summary = ref({ avgSalesEfficiency: 0, avgRentEfficiency: 0, avgRevenueEfficiency: 0, totalShops: 0 })
const filterRef = ref(null)

const kpiCards = computed(() => [
  { label: '铺位总数', value: summary.value.totalShops || '-', icon: 'Store', iconBg: 'rgba(64,158,255,0.1)', iconColor: '#409EFF' },
  { label: '平均销售坪效', value: formatNum(summary.value.avgSalesEfficiency), icon: 'TrendingUp', iconBg: 'rgba(103,194,58,0.1)', iconColor: '#67C23A' },
  { label: '平均租金坪效', value: formatNum(summary.value.avgRentEfficiency), icon: 'Banknote', iconBg: 'rgba(230,162,60,0.1)', iconColor: '#E6A23C' },
  { label: '平均综合坪效', value: formatNum(summary.value.avgRevenueEfficiency), icon: 'BarChart3', iconBg: 'rgba(144,147,153,0.1)', iconColor: '#909399' }
])

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatNum(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR22AreaEfficiency(params)
    if (res.code === 200 && res.data) {
      const records = res.data.records || res.data || []
      tableData.value = records
      // 从分页数据计算汇总
      const totalShops = res.data.total || records.length
      let avgSales = 0, avgRent = 0, avgRevenue = 0
      if (records.length > 0) {
        avgSales = records.reduce((s, r) => s + Number(r.salesPerSqm || 0), 0) / records.length
        avgRent = records.reduce((s, r) => s + Number(r.rentPerSqm || 0), 0) / records.length
        avgRevenue = records.reduce((s, r) => s + Number(r.revenuePerSqm || 0), 0) / records.length
      }
      summary.value = { totalShops, avgSalesEfficiency: avgSales, avgRentEfficiency: avgRent, avgRevenueEfficiency: avgRevenue }
    }
  } catch (e) {
    console.error('获取坪效综合分析失败', e)
  } finally {
    loading.value = false
  }
}

function handleExport() {}

onMounted(() => {
  handleSearch({})
})
</script>

<style lang="scss" scoped>
.r22-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .kpi-row {
    margin-bottom: 16px;

    .kpi-card {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 20px;
      min-height: 88px;
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;

      .kpi-icon {
        width: 48px;
        height: 48px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;
      }

      .kpi-content {
        flex: 1;
        min-width: 0;
        .kpi-label { font-size: 13px; color: var(--text-secondary); margin-bottom: 6px; }
        .kpi-value { font-size: 20px; font-weight: 700; color: var(--text-primary); }
      }
    }
  }

  .table-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;
  }
}
</style>
