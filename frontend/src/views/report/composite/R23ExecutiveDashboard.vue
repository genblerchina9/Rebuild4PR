<template>
  <div class="r23-page" v-loading="loading">
    <!-- Simple filter: month selector only -->
    <div class="filter-bar">
      <el-date-picker
        v-model="currentMonth"
        type="month"
        placeholder="选择月份"
        value-format="YYYY-MM"
        style="width: 160px"
        :teleported="false"
        @change="loadData"
      />
      <el-button @click="handleExport">
        <Download :size="14" />
        导出
      </el-button>
    </div>

    <!-- KPI section -->
    <div class="kpi-section">
      <el-row :gutter="16">
        <el-col :span="6">
          <div class="kpi-card blue">
            <div class="kpi-icon">
              <DollarSign :size="22" />
            </div>
            <div class="kpi-content">
              <div class="kpi-label">总收入</div>
              <div class="kpi-value">{{ formatMoney(dashboard.totalRevenue) }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="kpi-card green">
            <div class="kpi-icon">
              <ShoppingCart :size="22" />
            </div>
            <div class="kpi-content">
              <div class="kpi-label">总销售额</div>
              <div class="kpi-value">{{ formatMoney(dashboard.totalSales) }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="kpi-card orange">
            <div class="kpi-icon">
              <Percent :size="22" />
            </div>
            <div class="kpi-content">
              <div class="kpi-label">出租率</div>
              <div class="kpi-value">{{ dashboard.occupancyRate != null ? Number(dashboard.occupancyRate).toFixed(1) + '%' : '--' }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="kpi-card gray">
            <div class="kpi-icon">
              <Store :size="22" />
            </div>
            <div class="kpi-content">
              <div class="kpi-label">在租/总铺位</div>
              <div class="kpi-value">{{ dashboard.activeShops ?? '--' }} / {{ dashboard.totalShops ?? '--' }}</div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- Mode shares table -->
    <div class="table-card">
      <div class="section-title">
        <PieChart :size="16" />
        经营模式结构
      </div>
      <el-table :data="dashboard.modeShares || []" size="small" stripe>
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="businessTypeName" label="经营模式" min-width="120" align="center" />
        <el-table-column prop="amount" label="金额" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="percentage" label="占比 (%)" min-width="100" align="center">
          <template #default="{ row }">{{ row.percentage != null ? Number(row.percentage).toFixed(1) + '%' : '--' }}</template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Monthly trends table -->
    <div class="table-card" style="margin-top: 16px;">
      <div class="section-title">
        <TrendingUp :size="16" />
        月度趋势
      </div>
      <el-table :data="dashboard.monthlyTrends" size="small" stripe max-height="350">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="month" label="月份" min-width="100" align="center" />
        <el-table-column label="联营" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.jointAmount) }}</template>
        </el-table-column>
        <el-table-column label="自营" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.selfAmount) }}</template>
        </el-table-column>
        <el-table-column label="租赁" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.leaseAmount) }}</template>
        </el-table-column>
        <el-table-column label="合计" min-width="130" align="right">
          <template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Alerts -->
    <div class="table-card" style="margin-top: 16px;" v-if="dashboard.alerts && dashboard.alerts.length">
      <div class="section-title alert-title">
        <AlertTriangle :size="16" />
        预警提醒
      </div>
      <el-table :data="dashboard.alerts" size="small" stripe max-height="300">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="type" label="类型" min-width="120" align="center" />
        <el-table-column prop="message" label="内容" min-width="240" show-overflow-tooltip />
        <el-table-column prop="severity" label="级别" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.severity === 'HIGH' ? 'danger' : row.severity === 'MEDIUM' ? 'warning' : 'info'" size="small">
              {{ row.severity }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getR23ExecutiveDashboard } from '@/api/report/index'

const loading = ref(false)
const currentMonth = ref(null)
const dashboard = ref({
  totalRevenue: null,
  totalSales: null,
  occupancyRate: null,
  activeShops: null,
  totalShops: null,
  modeShares: [],
  monthlyTrends: [],
  alerts: []
})

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadData() {
  loading.value = true
  try {
    const params = {}
    if (currentMonth.value) {
      params.currentMonth = currentMonth.value
    }
    const res = await getR23ExecutiveDashboard(params)
    if (res.code === 200 && res.data) {
      const d = res.data
      dashboard.value = {
        totalRevenue: d.totalRevenue ?? null,
        totalSales: d.totalSales ?? null,
        occupancyRate: d.occupancyRate ?? null,
        activeShops: d.activeShops ?? null,
        totalShops: d.totalShops ?? null,
        modeShares: d.modeShares || [],
        monthlyTrends: d.monthlyTrends || [],
        alerts: d.alerts || []
      }
    }
  } catch (e) {
    console.error('获取经营驾驶舱失败', e)
  } finally {
    loading.value = false
  }
}

function handleExport() {}

onMounted(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
.r23-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .filter-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 16px;
    padding: 12px 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
  }

  .kpi-section {
    margin-bottom: 16px;

    .kpi-card {
      display: flex;
      align-items: center;
      gap: 16px;
      padding: 24px 20px;
      min-height: 96px;
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;

      .kpi-icon {
        width: 52px;
        height: 52px;
        border-radius: 12px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;
      }

      .kpi-content {
        flex: 1;
        min-width: 0;
        .kpi-label { font-size: 13px; color: var(--text-secondary); margin-bottom: 6px; }
        .kpi-value { font-size: 22px; font-weight: 700; color: var(--text-primary); }
      }

      &.blue {
        border-left: 3px solid #409EFF;
        .kpi-icon { background: rgba(64,158,255,0.1); color: #409EFF; }
        .kpi-value { color: #409EFF; }
      }
      &.green {
        border-left: 3px solid #67C23A;
        .kpi-icon { background: rgba(103,194,58,0.1); color: #67C23A; }
        .kpi-value { color: #67C23A; }
      }
      &.orange {
        border-left: 3px solid #E6A23C;
        .kpi-icon { background: rgba(230,162,60,0.1); color: #E6A23C; }
        .kpi-value { color: #E6A23C; }
      }
      &.gray {
        border-left: 3px solid #909399;
        .kpi-icon { background: rgba(144,147,153,0.1); color: #909399; }
      }
    }
  }

  .table-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;

    .section-title {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 15px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 12px;
      padding-left: 8px;
      border-left: 3px solid var(--primary);
    }

    .alert-title {
      border-left-color: #E6A23C;
    }
  }
}
</style>
