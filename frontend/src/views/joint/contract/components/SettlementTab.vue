<template>
  <div class="settlement-tab">
    <el-card shadow="never">
      <!-- 结算模式设置 -->
      <div class="section-title">{{ t('joint.contract.settlementModeLabel') }}</div>
      <el-row :gutter="20">
        <el-col :span="6">
          <el-form-item :label="t('joint.contract.settlementModeLabel')" label-width="80px">
            <el-select
              v-model="formData.settlementMode"
              :disabled="!isEditing"
              :placeholder="t('common.selectPlaceholder')"
              style="width: 100%"
              :teleported="false"
              @change="handleSettlementModeChange"
            >
              <el-option :label="t('joint.contract.modeCommission')" value="COMMISSION" />
              <el-option :label="t('joint.contract.modeSalesGuarantee')" value="SALES_GUARANTEE" />
              <el-option :label="t('joint.contract.modeGrossProfit')" value="GROSS_PROFIT_GUARANTEE" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item :label="t('joint.contract.defaultRate')" label-width="80px">
            <div style="display: flex; align-items: center; gap: 4px;">
              <el-input-number
                v-model="formData.defaultCommissionRate"
                :disabled="!isEditing"
                :min="0"
                :max="100"
                :precision="2"
                :controls="false"
                style="width: 100px"
              />
              <span style="color: var(--text-secondary)">%</span>
            </div>
          </el-form-item>
        </el-col>
        <el-col v-if="showTierCount" :span="4">
          <el-form-item :label="t('joint.contract.tierCount')" label-width="80px">
            <el-input-number
              v-model="tierCount"
              :disabled="!isEditing"
              :min="1"
              :max="10"
              :precision="0"
              :controls="false"
              style="width: 100px"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item :label="t('joint.contract.settlementDay')" label-width="100px">
            <el-select
              v-model="formData.settlementDay"
              :disabled="!isEditing"
              style="width: 100%"
              :teleported="false"
            >
              <el-option v-for="d in 30" :key="d" :label="t('joint.contract.dayUnit', { n: d })" :value="d" />
              <el-option :label="t('joint.contract.monthEnd')" :value="31" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item :label="t('joint.contract.advanceSettlementDay')" label-width="100px">
            <el-select
              v-model="formData.advanceSettlementDays"
              :disabled="!isEditing"
              multiple
              style="width: 100%"
              :teleported="false"
              :placeholder="t('joint.contract.advanceSettlementDayPlaceholder')"
            >
              <el-option v-for="d in 29" :key="d" :label="t('joint.contract.dayUnit', { n: d })" :value="d" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 结算区段表格（所有模式都显示） -->
      <div class="period-section mt-16">
        <div class="section-header">
          <h4 class="section-title" style="margin-bottom: 0;">{{ t('joint.contract.settlementPeriod') }}</h4>
          <div style="display: flex; gap: 8px;">
            <el-button
              v-if="isEditing"
              type="danger"
              size="small"
              @click="handleAutoSplitYearly"
            >
              {{ t('joint.contract.autoSplitYearly') }}
            </el-button>
          </div>
        </div>
        <el-table :data="periodData" border style="width: 100%" size="small">
          <el-table-column :label="t('joint.contract.periodLabel')" width="70" align="center" fixed>
            <template #default="{ $index }">
              {{ $index + 1 }}
            </template>
          </el-table-column>
          <el-table-column :label="t('common.startDate')" min-width="140">
            <template #default="{ row }">
              <el-date-picker
                v-if="isEditing"
                v-model="row.startDate"
                type="date"
                size="small"
                style="width: 100%"
                popper-class="table-inner-popper"
                @change="calcPeriodTotals(row)"
              />
              <span v-else>{{ row.startDate || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('common.endDate')" min-width="140">
            <template #default="{ row }">
              <el-date-picker
                v-if="isEditing"
                v-model="row.endDate"
                type="date"
                size="small"
                style="width: 100%"
                popper-class="table-inner-popper"
                @change="calcPeriodTotals(row)"
              />
              <span v-else>{{ row.endDate || '-' }}</span>
            </template>
          </el-table-column>

          <!-- 纯扣点：只显示主扣率 -->
          <template v-if="mode === 'COMMISSION'">
            <el-table-column :label="t('joint.contract.mainRate')" min-width="120" align="center">
              <template #default="{ row }">
                <div style="display: flex; align-items: center; gap: 4px; justify-content: center;">
                  <el-input-number
                    v-if="isEditing"
                    v-model="row.guaranteeRate"
                    size="small"
                    :precision="2"
                    :min="0"
                    :max="100"
                    :controls="false"
                    style="width: 100px"
                  />
                  <template v-else>{{ row.guaranteeRate != null ? row.guaranteeRate + '%' : '-' }}</template>
                </div>
              </template>
            </el-table-column>
          </template>

          <!-- 销售保底：N档保底销售+扣率 -->
          <template v-if="mode === 'SALES_GUARANTEE'">
            <template v-for="i in tierCount" :key="'ps' + i">
              <el-table-column :label="t('joint.contract.guaranteeTierSales', { n: i })" min-width="130" align="right">
                <template #default="{ row }">
                  <el-input-number
                    v-if="isEditing"
                    v-model="getTierItem(row, i - 1).sales"
                    size="small"
                    :precision="2"
                    :min="0"
                    :controls="false"
                    style="width: 120px"
                    @change="calcPeriodTotals(row)"
                  />
                  <span v-else>{{ formatMoney(getTierItem(row, i - 1).sales) }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="t('joint.contract.guaranteeTierRate', { n: i })" min-width="110" align="center">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center; gap: 4px; justify-content: center;">
                    <el-input-number
                      v-if="isEditing"
                      v-model="getTierItem(row, i - 1).rate"
                      size="small"
                      :precision="2"
                      :min="0"
                      :max="100"
                      :controls="false"
                      style="width: 90px"
                    />
                    <template v-else>{{ getTierItem(row, i - 1).rate != null ? getTierItem(row, i - 1).rate + '%' : '-' }}</template>
                  </div>
                </template>
              </el-table-column>
            </template>
            <el-table-column :label="t('joint.contract.totalGuarantee')" min-width="120" align="right">
              <template #default="{ row }">
                {{ formatMoney(row.totalGuarantee) }}
              </template>
            </el-table-column>
          </template>

          <!-- 毛利保底：N档保底毛利+扣率 -->
          <template v-if="mode === 'GROSS_PROFIT_GUARANTEE'">
            <template v-for="i in tierCount" :key="'pg' + i">
              <el-table-column :label="t('joint.contract.guaranteeTierGrossProfit', { n: i })" min-width="130" align="right">
                <template #default="{ row }">
                  <el-input-number
                    v-if="isEditing"
                    v-model="getTierItem(row, i - 1).grossProfit"
                    size="small"
                    :precision="2"
                    :min="0"
                    :controls="false"
                    style="width: 120px"
                    @change="calcPeriodTotals(row)"
                  />
                  <span v-else>{{ formatMoney(getTierItem(row, i - 1).grossProfit) }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="t('joint.contract.guaranteeTierRate', { n: i })" min-width="110" align="center">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center; gap: 4px; justify-content: center;">
                    <el-input-number
                      v-if="isEditing"
                      v-model="getTierItem(row, i - 1).rate"
                      size="small"
                      :precision="2"
                      :min="0"
                      :max="100"
                      :controls="false"
                      style="width: 90px"
                    />
                    <template v-else>{{ getTierItem(row, i - 1).rate != null ? getTierItem(row, i - 1).rate + '%' : '-' }}</template>
                  </div>
                </template>
              </el-table-column>
            </template>
            <el-table-column :label="t('joint.contract.totalGrossProfit')" min-width="120" align="right">
              <template #default="{ row }">
                {{ formatMoney(row.totalGrossProfit) }}
              </template>
            </el-table-column>
          </template>

          <el-table-column v-if="isEditing" :label="t('common.operation')" width="60" align="center" fixed="right">
            <template #default="{ $index }">
              <el-button link type="danger" size="small" @click="handleDeletePeriod($index)">
                <Icon name="X" :size="14" />
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="isEditing" style="padding: 8px 0;">
          <el-button type="primary" link size="small" @click="handleAddPeriod">
            <Icon name="Plus" :size="14" />
            {{ t('joint.contract.addPeriod') }}
          </el-button>
        </div>
      </div>

      <!-- 月度分解表格（所有模式都显示） -->
      <div class="monthly-section mt-16">
        <div class="section-header">
          <h4 class="section-title" style="margin-bottom: 0;">{{ t('joint.contract.monthlyBreakdown') }}</h4>
          <div style="display: flex; gap: 8px;">
            <el-button
              v-if="isEditing"
              type="danger"
              size="small"
              @click="handleSplitGuarantee"
            >
              {{ t('joint.contract.splitGuaranteeAmount') }}
            </el-button>
          </div>
        </div>
        <el-table :data="monthlyData" border style="width: 100%" size="small" max-height="400">
          <el-table-column :label="t('joint.contract.periodLabel')" prop="periodIndex" width="70" align="center" fixed />
          <el-table-column :label="t('joint.contract.yearMonthLabel')" prop="yearMonth" min-width="90" />

          <!-- 纯扣点：只显示扣率 -->
          <template v-if="mode === 'COMMISSION'">
            <el-table-column :label="t('joint.contract.rateColumn')" min-width="120" align="center">
              <template #default="{ row }">
                <div style="display: flex; align-items: center; gap: 4px; justify-content: center;">
                  <el-input-number
                    v-if="isEditing"
                    v-model="row.rate"
                    size="small"
                    :precision="2"
                    :min="0"
                    :max="100"
                    :controls="false"
                    style="width: 100px"
                  />
                  <template v-else>{{ row.rate != null ? row.rate + '%' : '-' }}</template>
                </div>
              </template>
            </el-table-column>
          </template>

          <!-- 销售保底：N档 -->
          <template v-if="mode === 'SALES_GUARANTEE'">
            <template v-for="i in tierCount" :key="'ms' + i">
              <el-table-column :label="t('joint.contract.guaranteeTierSales', { n: i })" min-width="120" align="right">
                <template #default="{ row }">
                  <el-input-number
                    v-if="isEditing"
                    v-model="getMonthlyTierItem(row, i - 1).sales"
                    size="small"
                    :precision="2"
                    :min="0"
                    :controls="false"
                    style="width: 110px"
                  />
                  <span v-else>{{ formatMoney(getMonthlyTierItem(row, i - 1).sales) }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="t('joint.contract.guaranteeTierRate', { n: i })" min-width="110" align="center">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center; gap: 4px; justify-content: center;">
                    <el-input-number
                      v-if="isEditing"
                      v-model="getMonthlyTierItem(row, i - 1).rate"
                      size="small"
                      :precision="2"
                      :min="0"
                      :max="100"
                      :controls="false"
                      style="width: 90px"
                    />
                    <template v-else>{{ getMonthlyTierItem(row, i - 1).rate != null ? getMonthlyTierItem(row, i - 1).rate + '%' : '-' }}</template>
                  </div>
                </template>
              </el-table-column>
            </template>
          </template>

          <!-- 毛利保底：N档 -->
          <template v-if="mode === 'GROSS_PROFIT_GUARANTEE'">
            <template v-for="i in tierCount" :key="'mg' + i">
              <el-table-column :label="t('joint.contract.guaranteeTierGrossProfit', { n: i })" min-width="120" align="right">
                <template #default="{ row }">
                  <el-input-number
                    v-if="isEditing"
                    v-model="getMonthlyTierItem(row, i - 1).grossProfit"
                    size="small"
                    :precision="2"
                    :min="0"
                    :controls="false"
                    style="width: 110px"
                  />
                  <span v-else>{{ formatMoney(getMonthlyTierItem(row, i - 1).grossProfit) }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="t('joint.contract.guaranteeTierRate', { n: i })" min-width="110" align="center">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center; gap: 4px; justify-content: center;">
                    <el-input-number
                      v-if="isEditing"
                      v-model="getMonthlyTierItem(row, i - 1).rate"
                      size="small"
                      :precision="2"
                      :min="0"
                      :max="100"
                      :controls="false"
                      style="width: 90px"
                    />
                    <template v-else>{{ getMonthlyTierItem(row, i - 1).rate != null ? getMonthlyTierItem(row, i - 1).rate + '%' : '-' }}</template>
                  </div>
                </template>
              </el-table-column>
            </template>
          </template>

          <el-table-column :label="t('joint.contract.periodSettled')" width="90" align="center">
            <template #default="{ row }">
              <el-checkbox v-model="row.periodSettled" :disabled="!isEditing" />
            </template>
          </el-table-column>
          <el-table-column :label="t('joint.contract.cumulativeSettled')" width="90" align="center">
            <template #default="{ row }">
              <el-checkbox v-model="row.cumulativeSettled" :disabled="!isEditing" />
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 扣率设置表格 -->
      <div class="rate-section mt-16">
        <div class="section-header">
          <h4 class="section-title" style="margin-bottom: 0;">{{ t('joint.contract.rateSettings') }}</h4>
          <div>
            <el-button v-if="isEditing" type="primary" link size="small" @click="handleAddRate">
              <Icon name="Plus" :size="14" />
              {{ t('joint.contract.addRate') }}
            </el-button>
          </div>
        </div>
        <el-table :data="rateData" border style="width: 100%" size="small">
          <el-table-column :label="t('joint.contract.rateNamePlaceholder')" prop="rateName" min-width="140">
            <template #default="{ row }">
              <el-input v-if="isEditing" v-model="row.rateName" size="small" :placeholder="t('joint.contract.rateNamePlaceholder')" />
              <strong v-else>{{ row.rateName || '-' }}</strong>
            </template>
          </el-table-column>
          <el-table-column :label="t('joint.contract.allStages')" prop="applicableStage" min-width="200">
            <template #default="{ row }">
              <el-select v-if="isEditing" v-model="row.applicableStage" size="small" :placeholder="t('common.selectPlaceholder')" popper-class="table-inner-popper" style="width: 100%">
                <el-option v-for="opt in periodOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
              <span v-else>{{ row.applicableStage || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('joint.contract.tierAmountStart')" min-width="140" align="right">
            <template #default="{ row }">
              <el-input-number
                v-if="isEditing"
                v-model="row.tierAmountStart"
                size="small"
                :precision="2"
                :min="0"
                :controls="false"
                style="width: 120px"
              />
              <span v-else>{{ formatMoney(row.tierAmountStart) }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('joint.contract.tierAmountEnd')" min-width="140" align="right">
            <template #default="{ row }">
              <el-input-number
                v-if="isEditing"
                v-model="row.tierAmountEnd"
                size="small"
                :precision="2"
                :min="0"
                :controls="false"
                style="width: 120px"
              />
              <span v-else>{{ row.tierAmountEnd ? formatMoney(row.tierAmountEnd) : '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('joint.contract.ratePercent')" prop="commissionRate" min-width="140" align="center">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 4px; justify-content: center;">
                <el-input-number v-if="isEditing" v-model="row.commissionRate" :min="0" :max="100" :precision="2" :controls="false" size="small" style="width: 120px" />
                <template v-else>{{ row.commissionRate != null ? row.commissionRate + '%' : '-' }}</template>
              </div>
            </template>
          </el-table-column>
          <el-table-column v-if="isEditing" :label="t('common.operation')" width="60" fixed="right" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" size="small" @click="handleDeleteRate($index)">
                <Icon name="X" :size="14" />
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getGuaranteePeriods,
  saveGuaranteePeriods,
  generateMonthlyBreakdown,
  getMonthlyBreakdown,
  getCommissionRates,
  saveCommissionRates
} from '@/api/joint/contract'

const { t } = useI18n()

const props = defineProps({
  contractId: {
    type: [String, Number],
    default: null
  },
  formData: {
    type: Object,
    required: true
  },
  isEditing: {
    type: Boolean,
    default: false
  }
})

const periodData = ref([])
const monthlyData = ref([])
const rateData = ref([])
const tierCount = ref(1)

const mode = computed(() => props.formData.settlementMode || 'COMMISSION')
const showTierCount = computed(() => mode.value === 'SALES_GUARANTEE' || mode.value === 'GROSS_PROFIT_GUARANTEE')

const periodOptions = computed(() => {
  const opts = [{ label: t('joint.contract.allStages'), value: t('joint.contract.allStages') }]
  periodData.value.forEach((p, index) => {
    if (p.startDate && p.endDate) {
      const label = t('joint.contract.yearStage', { n: index + 1, start: p.startDate, end: p.endDate })
      opts.push({ label, value: label })
    }
  })
  return opts
})

// ========== 多档数据辅助 ==========

/** 确保 period row 有 tiers 数组 */
const ensurePeriodTiers = (row) => {
  if (!row.tiers) row.tiers = []
  while (row.tiers.length < tierCount.value) {
    row.tiers.push({ sales: 0, grossProfit: 0, rate: props.formData.defaultCommissionRate || 0 })
  }
}

/** 获取 period row 的第 i 档数据 */
const getTierItem = (row, i) => {
  ensurePeriodTiers(row)
  return row.tiers[i]
}

/** 确保 monthly row 有 tiers 数组 */
const ensureMonthlyTiers = (row) => {
  if (!row.tiers) row.tiers = []
  while (row.tiers.length < tierCount.value) {
    row.tiers.push({ sales: 0, grossProfit: 0, rate: 0 })
  }
}

/** 获取 monthly row 的第 i 档数据 */
const getMonthlyTierItem = (row, i) => {
  ensureMonthlyTiers(row)
  return row.tiers[i]
}

// ========== 数据加载 ==========

const loadData = async () => {
  if (!props.contractId) return
  try {
    const [periodsRes, monthlyRes, ratesRes] = await Promise.all([
      getGuaranteePeriods(props.contractId).catch(() => ({ data: [] })),
      getMonthlyBreakdown(props.contractId).catch(() => ({ data: [] })),
      getCommissionRates(props.contractId).catch(() => ({ data: [] }))
    ])
    periodData.value = (periodsRes.data || []).map(p => {
      let tiers = p.tiers
      if (!tiers && p.tiersJson) {
        try { tiers = JSON.parse(p.tiersJson) } catch (e) { tiers = [] }
      }
      return { ...p, tiers: tiers || [] }
    })

    // Fix 1: tiers_json 为 NULL 时, 从 totalGuarantee/totalGrossProfit 反推月保底
    periodData.value.forEach(p => {
      const months = getMonthCount(p.startDate, p.endDate)
      const hasTiersWithData = (p.tiers || []).some(t => (t.sales || 0) > 0 || (t.grossProfit || 0) > 0)
      if (!hasTiersWithData && months > 0) {
        const totalG = Number(p.totalGuarantee || 0)
        const totalGP = Number(p.totalGrossProfit || 0)
        if (mode.value === 'SALES_GUARANTEE' && totalG > 0) {
          const monthlySales = Math.round((totalG / months) * 100) / 100
          p.tiers = [{ sales: monthlySales, grossProfit: 0, rate: Number(p.guaranteeRate || props.formData.defaultCommissionRate || 0) }]
        } else if (mode.value === 'GROSS_PROFIT_GUARANTEE' && totalGP > 0) {
          const monthlyGP = Math.round((totalGP / months) * 100) / 100
          p.tiers = [{ sales: 0, grossProfit: monthlyGP, rate: Number(p.guaranteeRate || props.formData.defaultCommissionRate || 0) }]
        }
        calcPeriodTotals(p)
      }
    })

    monthlyData.value = (monthlyRes.data || []).map(m => {
      let tiers = m.tiers
      if (!tiers && m.tiersJson) {
        try { tiers = JSON.parse(m.tiersJson) } catch (e) { tiers = [] }
      }
      return { ...m, tiers: tiers || [] }
    })

    // Fix 2: 补全月度分解缺失的月份, 并修复已有行的空 tiers
    periodData.value.forEach((period, idx) => {
      if (!period.startDate || !period.endDate) return
      const totalMonths = getMonthCount(period.startDate, period.endDate)
      const existingYMs = new Set()

      monthlyData.value.forEach(m => {
        if (Number(m.periodIndex) === idx + 1) {
          existingYMs.add(String(m.yearMonth).padStart(6, '0'))
          // 修复已有行中空 tiers: 从区段数据继承
          if ((!m.tiers || m.tiers.length === 0 || m.tiers.every(t => !(t.sales || 0) && !(t.grossProfit || 0))) && period.tiers && period.tiers.length > 0) {
            m.tiers = period.tiers.map(t => ({ ...t }))
          }
        }
      })

      if (existingYMs.size < totalMonths) {
        let current = new Date(period.startDate)
        for (let i = 0; i < totalMonths; i++) {
          const ym = String(current.getFullYear()) + String(current.getMonth() + 1).padStart(2, '0')
          if (!existingYMs.has(ym)) {
            const monthlyTiers = (period.tiers || []).map(t => ({ ...t }))
            monthlyData.value.push({
              periodIndex: idx + 1,
              yearMonth: ym,
              rate: Number(period.guaranteeRate || 0),
              tiers: monthlyTiers,
              periodSettled: false,
              cumulativeSettled: false
            })
          }
          current.setMonth(current.getMonth() + 1)
        }
      }
    })

    // 按 periodIndex + yearMonth 排序
    monthlyData.value.sort((a, b) => {
      if (Number(a.periodIndex) !== Number(b.periodIndex)) return Number(a.periodIndex) - Number(b.periodIndex)
      return String(a.yearMonth).localeCompare(String(b.yearMonth))
    })

    rateData.value = ratesRes.data || []
    // 从区段数据推断 tierCount
    if (periodData.value.length > 0 && periodData.value[0].tiers && periodData.value[0].tiers.length > 0) {
      tierCount.value = periodData.value[0].tiers.length
    }
  } catch (error) {
    console.error('加载结算数据失败:', error)
  }
}

// ========== 结算区段操作 ==========

const handleAddPeriod = () => {
  const tiers = []
  for (let i = 0; i < tierCount.value; i++) {
    tiers.push({ sales: 0, grossProfit: 0, rate: props.formData.defaultCommissionRate || 0 })
  }
  periodData.value.push({
    periodIndex: periodData.value.length + 1,
    startDate: '',
    endDate: '',
    guaranteeRate: props.formData.defaultCommissionRate || 0,
    totalGuarantee: 0,
    totalGrossProfit: 0,
    tiers
  })
}

const handleDeletePeriod = (index) => {
  periodData.value.splice(index, 1)
}

/** 计算总保底和总毛利 */
const calcPeriodTotals = (row) => {
  const months = getMonthCount(row.startDate, row.endDate)
  let totalGuarantee = 0
  let totalGrossProfit = 0
  if (row.tiers) {
    for (const tier of row.tiers) {
      totalGuarantee += (tier.sales || 0) * months
      totalGrossProfit += (tier.grossProfit || 0) * months
    }
  }
  row.totalGuarantee = totalGuarantee
  row.totalGrossProfit = totalGrossProfit
}

/** 计算两个日期之间的月数 */
const getMonthCount = (start, end) => {
  if (!start || !end) return 0
  const s = new Date(start)
  const e = new Date(end)
  if (isNaN(s.getTime()) || isNaN(e.getTime())) return 0
  return (e.getFullYear() - s.getFullYear()) * 12 + (e.getMonth() - s.getMonth()) + 1
}

/** 按年度自动分解 */
const handleAutoSplitYearly = () => {
  if (!props.formData.startDate || !props.formData.endDate) {
    ElMessage.warning(t('joint.contract.startDateRequired'))
    return
  }
  const start = new Date(props.formData.startDate)
  const end = new Date(props.formData.endDate)
  if (isNaN(start.getTime()) || isNaN(end.getTime())) {
    ElMessage.warning(t('joint.contract.startDateRequired'))
    return
  }

  periodData.value = []
  let current = new Date(start)
  let index = 1

  while (current <= end) {
    let periodEnd = new Date(current)
    periodEnd.setFullYear(periodEnd.getFullYear() + 1)
    periodEnd.setDate(periodEnd.getDate() - 1)
    if (periodEnd > end) periodEnd = new Date(end)

    const tiers = []
    for (let i = 0; i < tierCount.value; i++) {
      tiers.push({ sales: 0, grossProfit: 0, rate: props.formData.defaultCommissionRate || 0 })
    }

    const row = {
      periodIndex: index,
      startDate: formatDate(current),
      endDate: formatDate(periodEnd),
      guaranteeRate: props.formData.defaultCommissionRate || 0,
      totalGuarantee: 0,
      totalGrossProfit: 0,
      tiers
    }
    periodData.value.push(row)

    current = new Date(periodEnd)
    current.setDate(current.getDate() + 1)
    index++
  }
}

/** 分解保底金额到月度 */
const handleSplitGuarantee = async () => {
  if (periodData.value.length === 0) {
    ElMessage.warning('请先设置结算区段')
    return
  }
  if (props.contractId) {
    // 已保存合同，调后端API生成分解
    try {
      await saveGuaranteePeriods(props.contractId, periodData.value)
      await generateMonthlyBreakdown(props.contractId)
      ElMessage.success(t('joint.contract.saveSuccess'))
      loadData()
    } catch (error) {
      ElMessage.error(error?.message || t('joint.contract.generateFailed'))
    }
  } else {
    // 未保存合同，前端本地生成分解
    monthlyData.value = []
    periodData.value.forEach((period, idx) => {
      if (!period.startDate || !period.endDate) return
      const months = getMonthCount(period.startDate, period.endDate)
      let current = new Date(period.startDate)
      for (let i = 0; i < months; i++) {
        const ym = current.getFullYear() * 100 + (current.getMonth() + 1)
        // 复制区段的tiers到每月
        const monthlyTiers = (period.tiers || []).map(t => ({ ...t }))
        monthlyData.value.push({
          periodIndex: idx + 1,
          yearMonth: String(ym),
          rate: period.guaranteeRate || 0,
          tiers: monthlyTiers,
          periodSettled: false,
          cumulativeSettled: false
        })
        current.setMonth(current.getMonth() + 1)
      }
    })
  }
}

// ========== 扣率操作 ==========

const handleAddRate = () => {
  rateData.value.push({
    rateName: '',
    rateGroup: rateData.value.length > 0 ? rateData.value[rateData.value.length - 1].rateGroup || 1 : 1,
    applicableStage: t('joint.contract.allStages'),
    tierAmountStart: 0,
    tierAmountEnd: 0,
    tierIndex: 1,
    commissionRate: props.formData.defaultCommissionRate || null
  })
}

const handleDeleteRate = (index) => {
  rateData.value.splice(index, 1)
}

// ========== 辅助方法 ==========

const formatMoney = (val) => {
  if (val == null) return '-'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const formatDate = (date) => {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

const handleSettlementModeChange = (value) => {
  if (value === 'COMMISSION') {
    tierCount.value = 1
  }
}

const saveAll = async () => {
  if (!props.contractId) return
  await Promise.all([
    saveGuaranteePeriods(props.contractId, periodData.value),
    saveCommissionRates(props.contractId, rateData.value)
  ])
}

// ========== 生命周期 ==========

watch(() => props.contractId, (id) => {
  if (id) {
    loadData()
  } else {
    periodData.value = []
    monthlyData.value = []
    rateData.value = []
  }
}, { immediate: true })

defineExpose({ loadData, saveAll, periodData, rateData, monthlyData })
</script>

<style lang="scss" scoped>
.settlement-tab {
  :deep(.el-card__body) {
    padding: 16px 20px;
  }
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.mt-16 {
  margin-top: 16px;
}
</style>

<style lang="scss">
.table-inner-popper {
  z-index: 9999 !important;
}
</style>
