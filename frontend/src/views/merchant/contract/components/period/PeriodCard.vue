<template>
  <div class="period-card" :class="{ expanded: isExpanded }">
    <!-- 卡片头部 -->
    <div class="period-header" @click="toggleExpand">
      <div class="period-info">
        <span class="period-index">{{ index }}</span>
        <div>
          <div class="period-name">{{ period.periodName }}</div>
          <div class="period-date">
            {{ period.startDate }} ~ {{ period.endDate }}
            <span v-if="period.months">（{{ period.months }}{{ t('merchant.contract.period.months') }}）</span>
          </div>
        </div>
      </div>
      <div class="period-badges">
        <el-tag size="small" type="primary">{{ getRentCalcTypeLabel }}</el-tag>
        <el-tag size="small" type="success">{{ getPaymentCycleLabel }}</el-tag>
        <el-tag v-if="period.increaseType && period.increaseType !== 'NONE'" size="small" type="warning">
          {{ t('merchant.contract.period.increaseTag') }}{{ period.increaseValue }}{{ period.increaseType === 'PERCENT' ? '%' : t('common.yuan') }}
        </el-tag>
        <el-tag v-if="period.freeRents && period.freeRents.length > 0" size="small" type="info">
          {{ t('merchant.contract.period.freeRentTag', { count: period.freeRents.length }) }}
        </el-tag>
      </div>
      <div class="period-actions" @click.stop>
        <el-button link type="primary" @click="handleCopy" :disabled="!isEditing">
          <Icon name="Copy" :size="14" />
        </el-button>
        <el-button link type="danger" @click="handleDelete" :disabled="!isEditing">
          <Icon name="Trash2" :size="14" />
        </el-button>
        <span class="expand-icon">
          <Icon :name="isExpanded ? 'ChevronUp' : 'ChevronDown'" :size="16" />
        </span>
      </div>
    </div>

    <!-- 卡片内容 -->
    <el-collapse-transition>
      <div class="period-body" v-show="isExpanded">
        <!-- 时间段设置 -->
        <div class="config-block">
          <div class="config-block-title">{{ t('merchant.contract.period.timeSetting') }}</div>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item :label="t('merchant.contract.period.periodName')">
                <el-input
                  v-model="localPeriod.periodName"
                  :disabled="!isEditing"
                  :placeholder="t('merchant.contract.period.periodNamePlaceholder')"
                  @change="emitUpdate"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.contract.period.startDate')">
                <el-date-picker
                  v-model="localPeriod.startDate"
                  :disabled="!isEditing"
                  type="date"
                  value-format="YYYY-MM-DD"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.contract.period.endDate')">
                <el-date-picker
                  v-model="localPeriod.endDate"
                  :disabled="!isEditing"
                  type="date"
                  value-format="YYYY-MM-DD"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 租金设置 -->
        <div class="config-block">
          <div class="config-block-title">{{ t('merchant.contract.period.rentSetting') }}</div>
          <el-row :gutter="16">
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.rentCalcType')">
                <el-select
                  v-model="localPeriod.rentCalcType"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option value="FIXED" :label="t('merchant.contract.period.rentFixed')" />
                  <el-option value="COMMISSION" :label="t('merchant.contract.period.rentCommission')" />
                  <el-option value="FIXED_OR_COMMISSION" :label="t('merchant.contract.period.rentOrCommission')" />
                  <el-option value="FIXED_PLUS_COMMISSION" :label="t('merchant.contract.period.rentPlusCommission')" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.rentCalcDimension')">
                <el-select
                  v-model="localPeriod.rentCalcDimension"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option value="SQM_MONTHLY" :label="t('merchant.contract.period.dimensionSqMonthly')" />
                  <el-option value="SQM_DAILY" :label="t('merchant.contract.period.dimensionSqDaily')" />
                  <el-option value="YEARLY" :label="t('merchant.contract.period.dimensionYearly')" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.standardRent')">
                <el-input-number
                  v-model="localPeriod.standardRent"
                  :disabled="!isEditing"
                  :min="0"
                  :precision="2"
                  controls-position="right"
                  style="width: 100%"
                  @change="emitUpdate"
                />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.monthlyRent')">
                <el-input-number
                  :model-value="calculatedMonthlyRent"
                  disabled
                  :precision="2"
                  controls-position="right"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 扣点相关设置：扣点租、固定与扣点取高、固定+扣点时显示 -->
          <template v-if="showCommissionConfig">
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item :label="t('merchant.contract.period.commissionCalcType')">
                  <el-radio-group
                    v-model="localPeriod.commissionCalcType"
                    :disabled="!isEditing"
                    @change="emitUpdate"
                  >
                    <el-radio value="FLAT">{{ t('merchant.contract.period.commissionFlat') }}</el-radio>
                    <el-radio value="TIERED">{{ t('merchant.contract.period.commissionTiered') }}</el-radio>
                  </el-radio-group>
                  <div class="calc-type-hint">
                    <span v-if="localPeriod.commissionCalcType === 'FLAT'">{{ t('merchant.contract.period.commissionFlatHint') }}</span>
                    <span v-else>{{ t('merchant.contract.period.commissionTieredHint') }}</span>
                  </div>
                </el-form-item>
              </el-col>
            </el-row>
            <!-- 阶梯扣率配置（两种计算方式都需要） -->
            <div class="tiered-commission-wrapper">
              <div class="tiered-title">{{ t('merchant.contract.period.commissionTiers') }}</div>
              <el-table :data="localPeriod.commissionTiers || []" border size="small" class="tiered-table">
                <el-table-column :label="t('merchant.contract.period.tierIndex')" width="70" align="center">
                  <template #default="{ $index }">{{ $index + 1 }}</template>
                </el-table-column>
                <el-table-column :label="t('merchant.contract.period.salesStart')" min-width="140">
                  <template #default="{ row }">
                    <el-input-number
                      v-model="row.salesStart"
                      :disabled="!isEditing"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                      size="small"
                      style="width: 100%"
                      @change="emitUpdate"
                    />
                  </template>
                </el-table-column>
                <el-table-column :label="t('merchant.contract.period.salesEnd')" min-width="140">
                  <template #default="{ row }">
                    <el-input-number
                      v-model="row.salesEnd"
                      :disabled="!isEditing"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                      size="small"
                      style="width: 100%"
                      :placeholder="t('common.unlimited')"
                      @change="emitUpdate"
                    />
                  </template>
                </el-table-column>
                <el-table-column :label="t('merchant.contract.period.commissionRate')" min-width="120">
                  <template #default="{ row }">
                    <el-input-number
                      v-model="row.commissionRate"
                      :disabled="!isEditing"
                      :min="0"
                      :max="100"
                      :precision="2"
                      controls-position="right"
                      size="small"
                      style="width: 100%"
                      @change="emitUpdate"
                    />
                    <span class="input-suffix">%</span>
                  </template>
                </el-table-column>
                <el-table-column :label="t('common.operation')" width="60" align="center" v-if="isEditing">
                  <template #default="{ $index }">
                    <el-button
                      link
                      type="danger"
                      size="small"
                      :disabled="!isEditing"
                      @click="removeCommissionTier($index)"
                    >
                      <Icon name="X" :size="14" />
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
              <el-button
                type="primary"
                link
                size="small"
                :disabled="!isEditing"
                @click="addCommissionTier"
                style="margin-top: 8px"
              >
                <Icon name="Plus" :size="14" />
                {{ t('merchant.contract.period.addCommissionTier') }}
              </el-button>
            </div>
          </template>
          <el-row :gutter="16">
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.increaseSetting')">
                <el-select v-model="localPeriod.increaseType" :disabled="!isEditing || isLast" @change="onIncreaseTypeChange" style="width: 100%">
                  <el-option value="NONE" :label="t('merchant.contract.period.noIncrease')" />
                  <el-option value="PERCENT" :label="t('merchant.contract.period.increasePercent')" />
                  <el-option value="FIXED" :label="t('merchant.contract.period.increaseFixed')" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6" v-if="localPeriod.increaseType && localPeriod.increaseType !== 'NONE' && !isLast">
              <el-form-item :label="localPeriod.increaseType === 'PERCENT' ? t('merchant.contract.period.increaseRate') : t('merchant.contract.period.increaseAmount')">
                <el-input-number
                  v-model="localPeriod.increaseValue"
                  :disabled="!isEditing"
                  :min="0"
                  :max="localPeriod.increaseType === 'PERCENT' ? 100 : undefined"
                  :precision="2"
                  controls-position="right"
                  style="width: 100%"
                  @change="emitUpdate"
                >
                  <template #suffix v-if="localPeriod.increaseType === 'PERCENT'">%</template>
                  <template #suffix v-else>元</template>
                </el-input-number>
              </el-form-item>
            </el-col>
            <el-col :span="12" v-if="isLast">
              <div class="increase-disabled-hint">
                <Icon name="Info" :size="14" />
                {{ t('merchant.contract.period.increaseLastHint') }}
              </div>
            </el-col>
            <el-col :span="12" v-else-if="localPeriod.increaseType && localPeriod.increaseType !== 'NONE'">
              <div class="increase-hint">
                <Icon name="Info" :size="14" />
                {{ t('merchant.contract.period.increaseHint') }}
              </div>
            </el-col>
          </el-row>
          <div class="calc-hint">
            <strong>{{ t('merchant.contract.period.calcHint') }}</strong>
            {{ t('merchant.contract.period.calcHintContent', { area: leaseArea, rent: localPeriod.standardRent }) }}
          </div>
        </div>

        <!-- 其他费用 -->
        <div class="config-block">
          <div class="config-block-title">{{ t('merchant.contract.period.otherFees') }}</div>
          <el-table :data="localPeriod.fees" border size="small">
            <el-table-column :label="t('merchant.contract.period.feeCode')" width="110">
              <template #default="{ row }">
                {{ getFeeItemCode(row.feeItemId) }}
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.period.feeName')" min-width="120">
              <template #default="{ row }">
                <el-select
                  v-model="row.feeItemId"
                  :disabled="!isEditing"
                  size="small"
                  filterable
                  :placeholder="t('common.selectPlaceholder')"
                  style="width: 100%"
                  popper-class="table-inner-popper"
                  @change="(val) => onFeeItemChange(val, row)"
                >
                  <el-option
                    v-for="item in feeItemOptions"
                    :key="item.id"
                    :label="item.itemCode ? item.itemCode + ' - ' + item.itemName : item.itemName"
                    :value="item.id"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.period.feeCalcType')" width="140">
              <template #default="{ row }">
                <el-select v-model="row.calcType" :disabled="!isEditing" size="small" popper-class="table-inner-popper" @change="emitUpdate">
                  <el-option value="SQM_MONTHLY" :label="t('merchant.contract.period.unitSqMonthly')" />
                  <el-option value="FIXED_MONTHLY" :label="t('merchant.contract.period.unitMonthly')" />
                  <el-option value="FIXED_ONCE" :label="t('merchant.contract.period.unitOnce')" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.period.feeAmount')" min-width="160">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.amount"
                  :disabled="!isEditing"
                  :min="0"
                  :precision="2"
                  controls-position="right"
                  size="small"
                  style="width: 100%"
                  @change="emitUpdate"
                />
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.period.feeHasIncrease')" width="80" align="center">
              <template #default="{ row }">
                <el-checkbox v-model="row.hasIncrease" :true-value="1" :false-value="0" :disabled="!isEditing" @change="emitUpdate" />
              </template>
            </el-table-column>
            <el-table-column :label="t('common.operation')" width="60" align="center">
              <template #default="{ $index }">
                <el-button
                  link
                  type="danger"
                  size="small"
                  :disabled="!isEditing"
                  @click="removeFee($index)"
                >
                  <Icon name="X" :size="14" />
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-if="isEditing" style="margin-top: 8px">
            <el-select
              v-model="pendingFeeItemIds"
              multiple
              filterable
              :placeholder="t('merchant.contract.period.selectFeeItems')"
              size="small"
              style="width: 260px; margin-right: 8px"
              popper-class="table-inner-popper"
            >
              <el-option
                v-for="item in availableFeeItemOptions"
                :key="item.id"
                :label="item.itemCode ? item.itemCode + ' - ' + item.itemName : item.itemName"
                :value="item.id"
              />
            </el-select>
            <el-button
              type="primary"
              size="small"
              :disabled="pendingFeeItemIds.length === 0"
              @click="addSelectedFees"
            >
              <Icon name="Plus" :size="14" />
              {{ t('merchant.contract.period.addFee') }}
            </el-button>
          </div>
        </div>

        <!-- 免租期设置 -->
        <div class="config-block">
          <div class="config-block-title">{{ t('merchant.contract.period.freeRentSetting') }}</div>
          <template v-if="localPeriod.freeRents && localPeriod.freeRents.length > 0">
            <div
              v-for="(freeRent, idx) in localPeriod.freeRents"
              :key="idx"
              class="free-period-item"
            >
              <el-date-picker
                v-model="freeRent.startDate"
                :disabled="!isEditing"
                type="date"
                value-format="YYYY-MM-DD"
                style="width: 130px"
                :teleported="false"
                size="small"
                @change="emitUpdate"
              />
              <span>{{ t('merchant.contract.period.to') }}</span>
              <el-date-picker
                v-model="freeRent.endDate"
                :disabled="!isEditing"
                type="date"
                value-format="YYYY-MM-DD"
                style="width: 130px"
                :teleported="false"
                size="small"
                @change="emitUpdate"
              />
              <span class="separator">|</span>
              <span class="fee-label">{{ t('merchant.contract.period.waiveFees') }}</span>
              <div class="fee-checkbox-group">
                <el-checkbox v-model="freeRent.waiveRent" :disabled="!isEditing" @change="emitUpdate">
                  {{ t('merchant.contract.period.rent') }}
                </el-checkbox>
                <el-checkbox v-model="freeRent.waiveManagement" :disabled="!isEditing" @change="emitUpdate">
                  {{ t('merchant.contract.period.managementFee') }}
                </el-checkbox>
                <el-checkbox v-model="freeRent.waivePromotion" :disabled="!isEditing" @change="emitUpdate">
                  {{ t('merchant.contract.period.promotionFund') }}
                </el-checkbox>
              </div>
              <el-button link type="danger" :disabled="!isEditing" @click="removeFreeRent(idx)">
                <Icon name="X" :size="14" />
              </el-button>
            </div>
          </template>
          <el-button
            type="primary"
            link
            size="small"
            :disabled="!isEditing"
            @click="addFreeRent"
            style="margin-top: 8px"
          >
            <Icon name="Plus" :size="14" />
            {{ t('merchant.contract.period.addFreeRent') }}
          </el-button>
        </div>

        <!-- 付款方式设置 -->
        <div class="config-block">
          <div class="config-block-title">{{ t('merchant.contract.period.paymentSetting') }}</div>
          <el-row :gutter="16">
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.paymentCycle')">
                <el-select
                  v-model="localPeriod.paymentCycle"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option value="MONTHLY" :label="t('merchant.contract.period.cycleMonthly')" />
                  <el-option value="QUARTERLY" :label="t('merchant.contract.period.cycleQuarterly')" />
                  <el-option value="SEMI_ANNUAL" :label="t('merchant.contract.period.cycleSemiAnnual')" />
                  <el-option value="YEARLY" :label="t('merchant.contract.period.cycleYearly')" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.billTiming')">
                <el-select
                  v-model="localPeriod.billTiming"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option value="CURRENT" :label="t('merchant.contract.period.timingCurrent')" />
                  <el-option value="ADVANCE_1" :label="t('merchant.contract.period.timingAdvance1')" />
                  <el-option value="ADVANCE_2" :label="t('merchant.contract.period.timingAdvance2')" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.billDay')">
                <el-select
                  v-model="localPeriod.billMonthType"
                  :disabled="!isEditing"
                  style="width: 80px"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option value="FIRST" :label="t('merchant.contract.period.firstMonth')" />
                  <el-option value="SECOND" :label="t('merchant.contract.period.secondMonth')" />
                </el-select>
                <el-input-number
                  v-model="localPeriod.billDay"
                  :disabled="!isEditing"
                  :min="1"
                  :max="28"
                  controls-position="right"
                  style="width: 80px; margin-left: 4px"
                  @change="emitUpdate"
                />
                <span class="input-suffix">{{ t('merchant.contract.period.day') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.paymentDays')">
                <el-input-number
                  v-model="localPeriod.paymentDays"
                  :disabled="!isEditing"
                  :min="1"
                  :max="90"
                  controls-position="right"
                  style="width: 100%"
                  @change="emitUpdate"
                />
                <span class="input-suffix">{{ t('merchant.contract.period.daysWithin') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="6">
              <el-form-item :label="t('merchant.contract.period.lateFeeEnabled')">
                <el-select
                  v-model="localPeriod.lateFeeEnabled"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option :value="1" :label="t('merchant.contract.period.enabled')" />
                  <el-option :value="0" :label="t('merchant.contract.period.disabled')" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6" v-if="localPeriod.lateFeeEnabled">
              <el-form-item :label="t('merchant.contract.period.lateFeeRate')">
                <el-input-number
                  v-model="localPeriod.lateFeeRate"
                  :disabled="!isEditing"
                  :min="0"
                  :max="1"
                  :precision="3"
                  :step="0.001"
                  controls-position="right"
                  style="width: 100%"
                  @change="emitUpdate"
                />
                <span class="input-suffix">%/{{ t('merchant.contract.period.day') }}</span>
              </el-form-item>
            </el-col>
            <el-col :span="6" v-if="localPeriod.lateFeeEnabled">
              <el-form-item :label="t('merchant.contract.period.lateFeeCap')">
                <el-input-number
                  v-model="localPeriod.lateFeeCap"
                  :disabled="!isEditing"
                  :min="0"
                  :precision="2"
                  controls-position="right"
                  style="width: 100%"
                  :placeholder="t('merchant.contract.period.optional')"
                  @change="emitUpdate"
                />
              </el-form-item>
            </el-col>
            <el-col :span="6" v-if="localPeriod.lateFeeEnabled">
              <el-form-item :label="t('merchant.contract.period.graceDays')">
                <el-input-number
                  v-model="localPeriod.graceDays"
                  :disabled="!isEditing"
                  :min="0"
                  :max="30"
                  controls-position="right"
                  style="width: 100%"
                  @change="emitUpdate"
                />
                <span class="input-suffix">{{ t('merchant.contract.period.day') }}</span>
              </el-form-item>
            </el-col>
          </el-row>
          <div class="calc-hint">
            <strong>{{ t('merchant.contract.period.billDayHint') }}</strong>
            {{ t('merchant.contract.period.billDayHintContent') }}
          </div>
        </div>
      </div>
    </el-collapse-transition>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { getActiveFeeItems } from '@/api/system/feeItem'

const { t } = useI18n()

const props = defineProps({
  period: { type: Object, required: true },
  index: { type: Number, required: true },
  isLast: { type: Boolean, default: false },
  isEditing: { type: Boolean, default: false },
  leaseArea: { type: Number, default: 0 },
  contractStartDate: { type: String, default: '' },
  contractEndDate: { type: String, default: '' }
})

const emit = defineEmits(['update', 'delete', 'copy'])

// 预设费用项列表
const feeItemOptions = ref([])
const loadingFeeItems = ref(false)

// 加载预设费用项
const loadFeeItems = async () => {
  loadingFeeItems.value = true
  try {
    const res = await getActiveFeeItems()
    console.log('费用项API响应:', res)
    console.log('费用项数据:', res.data)
    feeItemOptions.value = res.data || []
    console.log('feeItemOptions已设置:', feeItemOptions.value.length, '条')
  } catch (e) {
    console.error('加载费用项列表失败:', e)
    feeItemOptions.value = []
  } finally {
    loadingFeeItems.value = false
  }
}

// 获取费用项编码
const getFeeItemCode = (feeItemId) => {
  if (!feeItemId) return '-'
  const item = feeItemOptions.value.find(i => i.id === feeItemId)
  return item ? (item.itemCode || '-') : '-'
}

onMounted(() => {
  loadFeeItems()
})

// 本地数据
const isExpanded = ref(props.index === 1)
const localPeriod = ref({ ...props.period })

// 监听外部数据变化
watch(
  () => props.period,
  (newVal) => {
    localPeriod.value = { ...newVal }
  },
  { deep: true }
)

// 切换展开
const toggleExpand = () => {
  isExpanded.value = !isExpanded.value
}

// 计算月租金
const calculatedMonthlyRent = computed(() => {
  const area = props.leaseArea
  const rent = localPeriod.value.standardRent || 0

  switch (localPeriod.value.rentCalcDimension) {
    case 'SQM_MONTHLY':
      return rent * area
    case 'SQM_DAILY':
      return rent * area * 30
    case 'YEARLY':
      return (rent * area) / 12
    default:
      return 0
  }
})

// 获取计租方式标签
const getRentCalcTypeLabel = computed(() => {
  const labels = {
    FIXED: t('merchant.contract.period.rentFixed'),
    COMMISSION: t('merchant.contract.period.rentCommission'),
    FIXED_OR_COMMISSION: t('merchant.contract.period.rentOrCommission'),
    FIXED_PLUS_COMMISSION: t('merchant.contract.period.rentPlusCommission')
  }
  return labels[localPeriod.value.rentCalcType] || localPeriod.value.rentCalcType
})

// 是否显示扣点配置（扣点租、固定与扣点取高、固定+扣点时显示）
const showCommissionConfig = computed(() => {
  return ['COMMISSION', 'FIXED_OR_COMMISSION', 'FIXED_PLUS_COMMISSION'].includes(localPeriod.value.rentCalcType)
})

// 添加阶梯扣率档位
const addCommissionTier = () => {
  if (!localPeriod.value.commissionTiers) {
    localPeriod.value.commissionTiers = []
  }
  const lastIndex = localPeriod.value.commissionTiers.length
  const lastTier = localPeriod.value.commissionTiers[lastIndex - 1]
  localPeriod.value.commissionTiers.push({
    tierIndex: lastIndex + 1,
    salesStart: lastTier?.salesEnd || 0,
    salesEnd: null,
    commissionRate: lastTier?.commissionRate || localPeriod.value.commissionRate || 0
  })
  emitUpdate()
}

// 移除阶梯扣率档位
const removeCommissionTier = (index) => {
  localPeriod.value.commissionTiers.splice(index, 1)
  // 重新排序档位序号
  localPeriod.value.commissionTiers.forEach((tier, idx) => {
    tier.tierIndex = idx + 1
  })
  emitUpdate()
}

// 获取付款周期标签
const getPaymentCycleLabel = computed(() => {
  const labels = {
    MONTHLY: t('merchant.contract.period.cycleMonthly'),
    QUARTERLY: t('merchant.contract.period.cycleQuarterly'),
    SEMI_ANNUAL: t('merchant.contract.period.cycleSemiAnnual'),
    YEARLY: t('merchant.contract.period.cycleYearly')
  }
  return labels[localPeriod.value.paymentCycle] || localPeriod.value.paymentCycle
})

// 发送更新
const emitUpdate = () => {
  emit('update', { ...localPeriod.value })
}

// 递增方式变更
const onIncreaseTypeChange = (val) => {
  if (val === 'NONE') {
    localPeriod.value.increaseValue = null
    localPeriod.value.increaseMethod = null
  } else {
    // 设置默认递增值
    localPeriod.value.increaseMethod = val
    if (!localPeriod.value.increaseValue) {
      localPeriod.value.increaseValue = val === 'PERCENT' ? 5 : 100
    }
  }
  emitUpdate()
}

// 多选待添加的费用项ID
const pendingFeeItemIds = ref([])

// 可选费用项：过滤掉已在列表中的
const availableFeeItemOptions = computed(() => {
  const existingIds = new Set((localPeriod.value.fees || []).map(f => f.feeItemId).filter(Boolean))
  return feeItemOptions.value.filter(item => !existingIds.has(item.id))
})

// 批量添加选中的费用项
const addSelectedFees = () => {
  if (!localPeriod.value.fees) {
    localPeriod.value.fees = []
  }
  for (const feeItemId of pendingFeeItemIds.value) {
    const selectedItem = feeItemOptions.value.find(item => item.id === feeItemId)
    if (selectedItem) {
      localPeriod.value.fees.push({
        feeItemId: selectedItem.id,
        feeItemName: selectedItem.itemName,
        calcType: selectedItem.calcType || 'SQM_MONTHLY',
        amount: selectedItem.defaultValue || 0,
        hasIncrease: 0
      })
    }
  }
  pendingFeeItemIds.value = []
  emitUpdate()
}

// 费用项选择变更
const onFeeItemChange = (feeItemId, row) => {
  const selectedItem = feeItemOptions.value.find(item => item.id === feeItemId)
  if (selectedItem) {
    row.feeItemId = feeItemId
    row.feeItemName = selectedItem.itemName
    row.calcType = selectedItem.calcType || 'SQM_MONTHLY'
    row.amount = selectedItem.defaultValue || 0
  }
  emitUpdate()
}

// 移除费用项
const removeFee = (index) => {
  localPeriod.value.fees.splice(index, 1)
  emitUpdate()
}

// 添加免租期
const addFreeRent = () => {
  if (!localPeriod.value.freeRents) {
    localPeriod.value.freeRents = []
  }
  localPeriod.value.freeRents.push({
    startDate: localPeriod.value.startDate || '',
    endDate: '',
    waiveRent: true,
    waiveManagement: true,
    waivePromotion: false
  })
  emitUpdate()
}

// 移除免租期
const removeFreeRent = (index) => {
  localPeriod.value.freeRents.splice(index, 1)
  emitUpdate()
}

// 复制
const handleCopy = () => {
  emit('copy')
}

// 删除
const handleDelete = () => {
  emit('delete')
}
</script>

<style lang="scss" scoped>
.period-card {
  border: 1px solid var(--border-light);
  border-radius: 8px;
  background: var(--bg-card);

  &.expanded {
    .period-header {
      border-bottom: 1px solid var(--border-base);
    }
  }

  .period-header {
    display: flex;
    align-items: center;
    padding: 12px 16px;
    cursor: pointer;
    transition: background 0.2s;

    &:hover {
      background: var(--bg-section);
    }

    .period-info {
      display: flex;
      align-items: center;
      gap: 12px;
      flex: 1;

      .period-index {
        display: flex;
        align-items: center;
        justify-content: center;
        width: 28px;
        height: 28px;
        background: var(--primary-light);
        color: var(--text-inverse);
        border-radius: 50%;
        font-weight: 600;
        font-size: 14px;
      }

      .period-name {
        font-weight: 500;
        color: var(--text-primary);
        font-size: 14px;
      }

      .period-date {
        font-size: 12px;
        color: var(--text-secondary);
        margin-top: 2px;
      }
    }

    .period-badges {
      display: flex;
      gap: 6px;
      margin-right: 16px;
    }

    .period-actions {
      display: flex;
      align-items: center;
      gap: 4px;

      .expand-icon {
        margin-left: 8px;
        color: var(--text-secondary);
      }
    }
  }

  .period-body {
    padding: 16px;
  }
}

.config-block {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px dashed var(--border-light);

  &:last-child {
    margin-bottom: 0;
    padding-bottom: 0;
    border-bottom: none;
  }

  .config-block-title {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 12px;
    padding-left: 8px;
    border-left: 3px solid var(--primary-light);
  }
}

.calc-hint {
  font-size: 12px;
  color: var(--text-secondary);
  background: var(--bg-section);
  padding: 8px 12px;
  border-radius: 4px;
  margin-top: 8px;
  line-height: 1.6;

  strong {
    color: var(--text-regular);
  }
}

.increase-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
  padding: 8px 12px;
  background: var(--warning-alpha);
  border: 1px solid var(--warning);
  border-radius: 4px;
  margin-top: 8px;
}

.increase-disabled-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
  padding: 8px 12px;
  background: var(--bg-section);
  border: 1px solid var(--border-light);
  border-radius: 4px;
  margin-top: 8px;
}

.input-suffix {
  margin-left: 4px;
  font-size: 12px;
  color: var(--text-secondary);
}

.tiered-commission-wrapper {
  margin-top: 12px;
  padding: 12px;
  background: var(--bg-section);
  border-radius: 6px;
  border: 1px solid var(--border-light);

  .tiered-title {
    font-size: 13px;
    font-weight: 500;
    color: var(--text-regular);
    margin-bottom: 12px;
  }

  .tiered-table {
    margin-bottom: 8px;

    :deep(.el-input-number) {
      width: 100%;
    }
  }
}

.calc-type-hint {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
}

.free-period-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: var(--bg-section);
  border-radius: 6px;
  margin-bottom: 8px;

  .separator {
    color: var(--text-placeholder);
  }

  .fee-label {
    font-size: 13px;
    color: var(--text-secondary);
  }

  .fee-checkbox-group {
    display: flex;
    gap: 12px;
  }
}
</style>

<!-- 全局样式：el-table 内下拉框 popper 需要高 z-index -->
<style lang="scss">
.table-inner-popper {
  z-index: 9999 !important;
}
</style>
