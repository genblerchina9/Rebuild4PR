<template>
  <div class="merchant-anomaly-page">
    <!-- 筛选栏 -->
    <ReportFilter
      ref="filterRef"
      date-type="month"
      date-label="统计月份"
      month-placeholder="选择月份"
      :show-export="true"
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- 健康度分布卡片 -->
    <el-row :gutter="16" class="health-cards">
      <el-col v-for="item in healthData" :key="item.status" :span="6">
        <div class="health-card" :class="item.status.toLowerCase()">
          <div class="health-count">{{ item.count }}</div>
          <div class="health-label">{{ statusLabel(item.status) }}</div>
          <div class="health-bar">
            <div class="health-fill" :style="{ width: (item.count / totalCount * 100) + '%' }"></div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 异动列表 -->
    <el-row :gutter="16">
      <el-col :span="12">
        <div class="anomaly-card">
          <div class="anomaly-title">
            <span class="anomaly-icon decline-icon">
              <Icon name="TrendingDown" :size="16" />
            </span>
            销售下滑预警（环比下降≥20%）
            <el-tag size="small" type="danger">{{ reportData.decliningMerchants?.length || 0 }}</el-tag>
          </div>
          <el-table :data="reportData.decliningMerchants" size="small" stripe max-height="400"
                    empty-text="暂无下滑预警">
            <el-table-column type="index" label="#" width="40" />
            <el-table-column prop="merchantName" label="商户" min-width="100" show-overflow-tooltip />
            <el-table-column prop="shopName" label="铺位" width="90" show-overflow-tooltip />
            <el-table-column prop="currentSales" label="本期销售" width="100" align="right">
              <template #default="{ row }">{{ formatMoney(row.currentSales) }}</template>
            </el-table-column>
            <el-table-column prop="previousSales" label="上期销售" width="100" align="right">
              <template #default="{ row }">{{ formatMoney(row.previousSales) }}</template>
            </el-table-column>
            <el-table-column prop="changeRate" label="变化率" width="90" align="center">
              <template #default="{ row }">
                <span :class="row.changeRate < 0 ? 'text-danger' : 'text-success'">
                  {{ Number(row.changeRate).toFixed(1) }}%
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="anomaly-card">
          <div class="anomaly-title">
            <span class="anomaly-icon warning-icon">
              <Icon name="AlertTriangle" :size="16" />
            </span>
            坪效预警（＜500元/m²/月）
            <el-tag size="small" type="warning">{{ reportData.lowEfficiencyWarnings?.length || 0 }}</el-tag>
          </div>
          <el-table :data="reportData.lowEfficiencyWarnings" size="small" stripe max-height="400"
                    empty-text="暂无坪效预警">
            <el-table-column type="index" label="#" width="40" />
            <el-table-column prop="merchantName" label="商户" min-width="100" show-overflow-tooltip />
            <el-table-column prop="shopName" label="铺位" width="90" show-overflow-tooltip />
            <el-table-column prop="currentSales" label="销售额" width="100" align="right">
              <template #default="{ row }">{{ formatMoney(row.currentSales) }}</template>
            </el-table-column>
            <el-table-column prop="efficiency" label="坪效" width="90" align="right">
              <template #default="{ row }">
                <span class="text-warning">{{ formatNum(row.efficiency) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="businessType" label="业态" width="80" show-overflow-tooltip />
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getMerchantAnomaly } from '@/api/report/index'
import { exportMultiSheetExcel } from '@/utils/excelExport'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const filterRef = ref(null)
const reportData = ref({
  healthDistribution: [],
  decliningMerchants: [],
  lowEfficiencyWarnings: []
})

const healthData = computed(() => reportData.value.healthDistribution || [])
const totalCount = computed(() => healthData.value.reduce((sum, item) => sum + (item.count || 0), 0))

const statusLabel = (status) => {
  const map = { HEALTHY: '健康', WARNING: '关注', CRITICAL: '预警', NEW: '新增', INACTIVE: '无数据' }
  return map[status] || status
}

const formatMoney = (val) => {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const formatNum = (val) => {
  if (val == null) return '--'
  return Number(val).toFixed(2)
}

const loadData = async (params = {}) => {
  try {
    const res = await getMerchantAnomaly(params)
    const data = res.data || res
    if (data) {
      reportData.value = {
        healthDistribution: data.healthDistribution || [],
        decliningMerchants: data.decliningMerchants || [],
        lowEfficiencyWarnings: data.lowEfficiencyWarnings || []
      }
    }
  } catch (error) {
    console.error('Load merchant anomaly failed:', error)
  }
}

const handleSearch = (params) => { loadData(params) }

const handleExport = () => {
  const declineColumns = [
    { key: 'merchantName', title: '商户' },
    { key: 'shopName', title: '铺位' },
    { key: 'currentSales', title: '本期销售' },
    { key: 'previousSales', title: '上期销售' },
    { key: 'changeRate', title: '变化率(%)' }
  ]
  const efficiencyColumns = [
    { key: 'merchantName', title: '商户' },
    { key: 'shopName', title: '铺位' },
    { key: 'currentSales', title: '销售额' },
    { key: 'efficiency', title: '坪效' },
    { key: 'businessType', title: '业态' }
  ]
  const healthColumns = [
    { key: 'status', title: '状态' },
    { key: 'count', title: '数量' }
  ]

  exportMultiSheetExcel([
    { data: reportData.value.healthDistribution.map(d => ({ ...d, status: statusLabel(d.status) })), columns: healthColumns, sheetName: '健康度分布' },
    { data: reportData.value.decliningMerchants, columns: declineColumns, sheetName: '销售下滑预警' },
    { data: reportData.value.lowEfficiencyWarnings, columns: efficiencyColumns, sheetName: '坪效预警' }
  ], '租户经营异动监控')

  ElMessage.success('导出成功')
}

onMounted(() => { loadData() })
</script>

<style lang="scss" scoped>
.merchant-anomaly-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .health-cards {
    margin-bottom: 16px;

    .health-card {
      padding: 20px;
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;
      text-align: center;

      .health-count {
        font-size: 28px;
        font-weight: 700;
        margin-bottom: 4px;
      }

      .health-label {
        font-size: 13px;
        color: var(--text-secondary);
        margin-bottom: 10px;
      }

      .health-bar {
        height: 4px;
        background: var(--border-base);
        border-radius: 2px;
        overflow: hidden;

        .health-fill {
          height: 100%;
          border-radius: 2px;
          transition: width 0.3s;
        }
      }

      &.healthy {
        .health-count { color: var(--success); }
        .health-fill { background: var(--success); }
      }
      &.warning {
        .health-count { color: var(--warning); }
        .health-fill { background: var(--warning); }
      }
      &.critical {
        .health-count { color: var(--danger); }
        .health-fill { background: var(--danger); }
      }
      &.new, &.inactive {
        .health-count { color: var(--text-secondary); }
        .health-fill { background: var(--text-secondary); }
      }
    }
  }

  .anomaly-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;

    .anomaly-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 15px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 12px;
      padding-left: 8px;
      border-left: 3px solid var(--primary);
    }

    .anomaly-icon {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 28px;
      height: 28px;
      border-radius: 6px;

      &.decline-icon { background: rgba(245,108,108,0.1); color: var(--danger); }
      &.warning-icon { background: rgba(230,162,60,0.1); color: var(--warning); }
    }
  }

  .text-danger { color: var(--danger); font-weight: 600; }
  .text-success { color: var(--success); font-weight: 600; }
  .text-warning { color: var(--warning); font-weight: 600; }
}
</style>
