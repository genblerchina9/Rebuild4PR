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
                  <el-option value="MONTHLY" :label="t('merchant.contract.period.dimensionMonthly')" />
                  <el-option value="DAILY" :label="t('merchant.contract.period.dimensionDaily')" />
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
                <el-table-column :label="t('merchant.contract.period.commissionRate')" min-width="130">
                  <template #default="{ row }">
                    <div class="inline-input-suffix">
                      <el-input-number
                        v-model="row.commissionRate"
                        :disabled="!isEditing"
                        :min="0"
                        :max="100"
                        :precision="2"
                        controls-position="right"
                        size="small"
                        style="flex: 1; min-width: 0"
                        @change="emitUpdate"
                      />
                      <span class="input-suffix">%</span>
                    </div>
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
                <el-select v-if="isEditing" v-model="row.calcType" size="small" popper-class="table-inner-popper" @change="(val) => onCalcTypeChange(val, row)">
                  <el-option value="SQM_MONTHLY" :label="t('merchant.contract.period.unitSqMonthly')" />
                  <el-option value="FIXED_MONTHLY" :label="t('merchant.contract.period.unitMonthly')" />
                  <el-option value="FIXED_ONCE" :label="t('merchant.contract.period.unitOnce')" />
                </el-select>
                <span v-else>{{ getCalcTypeLabel(row.calcType) }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.period.feeStartDate')" width="150">
              <template #default="{ row }">
                <el-date-picker
                  v-if="isEditing"
                  v-model="row.startDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  :disabled="!isEditing"
                  placeholder="开始日期"
                  style="width: 100%"
                  popper-class="table-inner-popper"
                  size="small"
                  :disabled-date="(d) => isFeeDateOutOfRange(d, 'start')"
                  @change="(val) => onFeeStartDateChange(val, row)"
                />
                <span v-else>{{ row.startDate || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.period.feeEndDate')" width="150">
              <template #default="{ row }">
                <el-date-picker
                  v-if="isEditing"
                  v-model="row.endDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  :disabled="!isEditing"
                  placeholder="结束日期"
                  style="width: 100%"
                  popper-class="table-inner-popper"
                  size="small"
                  :disabled-date="(d) => isFeeDateOutOfRange(d, 'end')"
                  @change="(val) => onFeeEndDateChange(val, row)"
                />
                <span v-else>{{ row.endDate || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="收费主体" width="150">
              <template #default="{ row }">
                <el-select
                  v-model="row.signCompanyId"
                  :disabled="!isEditing"
                  size="small"
                  filterable
                  placeholder="请选择"
                  style="width: 100%"
                  popper-class="table-inner-popper"
                  @change="(val) => onSignCompanyChange(val, row)"
                >
                  <el-option
                    v-for="company in props.signCompanyOptions"
                    :key="company.id"
                    :label="company.companyName || company.orgName"
                    :value="company.id"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column :label="t('merchant.contract.period.feeAmount')" min-width="150">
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
              <el-form-item label="付款方式">
                <el-select
                  v-model="selectedMethodId"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  clearable
                  @change="onPaymentMethodChange"
                >
                  <el-option
                    v-for="method in paymentMethodOptions"
                    :key="method.id"
                    :label="method.methodName"
                    :value="method.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="出单时机">
                <el-select
                  v-model="localPeriod.billTiming"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option value="CURRENT" label="当期出单" />
                  <el-option value="ADVANCE" label="提前出单" />
                  <el-option value="NEXT" label="次期出单" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="出单日期">
                <el-select
                  v-model="localPeriod.billDay"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option v-for="day in 31" :key="day" :label="day + '日'" :value="day" />
                  <el-option label="月末" :value="-1" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="付款截止类型">
                <el-select
                  v-model="localPeriod.dueDateType"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option value="DAYS_AFTER" label="指定天数" />
                  <el-option value="SPECIFIC_DAY" label="指定日期" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="6">
              <el-form-item :label="localPeriod.dueDateType === 'SPECIFIC_DAY' ? '付款截止日' : '付款期限'">
                <div class="input-with-unit">
                  <el-input-number
                    v-if="localPeriod.dueDateType === 'SPECIFIC_DAY'"
                    v-model="localPeriod.dueDate"
                    :disabled="!isEditing"
                    :min="1"
                    :max="31"
                    controls-position="right"
                    style="width: 100%"
                    @change="emitUpdate"
                  />
                  <el-input-number
                    v-else
                    v-model="localPeriod.paymentDays"
                    :disabled="!isEditing"
                    :min="1"
                    :max="365"
                    controls-position="right"
                    style="width: 100%"
                    @change="emitUpdate"
                  />
                  <span class="input-suffix">{{ localPeriod.dueDateType === 'SPECIFIC_DAY' ? '日' : '天内' }}</span>
                </div>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="滞纳金">
                <el-select
                  v-model="localPeriod.lateFeeEnabled"
                  :disabled="!isEditing"
                  style="width: 100%"
                  :teleported="false"
                  @change="emitUpdate"
                >
                  <el-option :value="1" label="启用" />
                  <el-option :value="0" label="禁用" />
                </el-select>
              </el-form-item>
            </el-col>
            <template v-if="localPeriod.lateFeeEnabled">
              <el-col :span="6">
                <el-form-item label="滞纳金类型">
                  <el-select
                    v-model="localPeriod.lateFeeType"
                    :disabled="!isEditing"
                    style="width: 100%"
                    :teleported="false"
                    @change="emitUpdate"
                  >
                    <el-option value="FIXED" label="固定金额" />
                    <el-option value="PERCENT_DAILY" label="按日比例" />
                    <el-option value="PERCENT_ONCE" label="一次性比例" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="滞纳金数值">
                  <div class="input-with-unit">
                    <el-input-number
                      v-model="localPeriod.lateFeeValue"
                      :disabled="!isEditing"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                      style="width: 100%"
                      @change="emitUpdate"
                    />
                    <span class="input-suffix">{{ localPeriod.lateFeeType === 'FIXED' ? '元' : '%' }}</span>
                  </div>
                </el-form-item>
              </el-col>
            </template>
          </el-row>
          <el-row :gutter="16" v-if="localPeriod.lateFeeEnabled">
            <el-col :span="6">
              <el-form-item label="滞纳金上限">
                <el-input-number
                  v-model="localPeriod.lateFeeCap"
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
              <el-form-item label="宽限天数">
                <div class="input-with-unit">
                  <el-input-number
                    v-model="localPeriod.graceDays"
                    :disabled="!isEditing"
                    :min="0"
                    :max="30"
                    controls-position="right"
                    style="width: 100%"
                    @change="emitUpdate"
                  />
                  <span class="input-suffix">天</span>
                </div>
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
import { getActiveFeeItems, getDefaultCompanyMap } from '@/api/system/feeItem'
import { paymentMethodApi } from '@/api/system/paymentMethod'

const { t } = useI18n()

const props = defineProps({
  period: { type: Object, required: true },
  index: { type: Number, required: true },
  isLast: { type: Boolean, default: false },
  isEditing: { type: Boolean, default: false },
  leaseArea: { type: Number, default: 0 },
  contractStartDate: { type: String, default: '' },
  contractEndDate: { type: String, default: '' },
  signCompanyOptions: { type: Array, default: () => [] },
  orgId: { type: [String, Number], default: null }
})

const emit = defineEmits(['update', 'delete', 'copy'])

// 预设费用项列表
const feeItemOptions = ref([])
const defaultCompanyMap = ref({})
// 付款方式选项
const paymentMethodOptions = ref([])
const selectedMethodId = ref(null)

// 加载默认收费主体绑定
const loadDefaultCompanyMap = async () => {
  if (!props.orgId) return
  try {
    const res = await getDefaultCompanyMap(props.orgId)
    defaultCompanyMap.value = res.data || {}
    syncFeeSignCompanies()
  } catch (e) {
    console.error('加载默认收费主体失败:', e)
  }
}

// 加载付款方式
const loadPaymentMethods = async () => {
  try {
    const res = await paymentMethodApi.getList()
    paymentMethodOptions.value = (res.data || []).filter(m => m.status === 1)
    initSelectedMethod()
  } catch (e) {
    console.error('加载付款方式失败:', e)
  }
}

// 初始化已选付款方式（根据 paymentCycle 匹配）
const initSelectedMethod = () => {
  if (!paymentMethodOptions.value.length || !localPeriod.value.paymentCycle) {
    selectedMethodId.value = null
    return
  }
  const match = paymentMethodOptions.value.find(m => m.cycleType === localPeriod.value.paymentCycle)
  selectedMethodId.value = match ? match.id : null
}

// 付款方式变更 - 自动带出相关信息
const onPaymentMethodChange = (methodId) => {
  if (!methodId) {
    selectedMethodId.value = null
    emitUpdate()
    return
  }
  const method = paymentMethodOptions.value.find(m => String(m.id) === String(methodId))
  if (method) {
    localPeriod.value.paymentMethodId = method.id
    localPeriod.value.paymentCycle = method.cycleType
    // 出单时机：与付款方式定义一致（CURRENT/ADVANCE/NEXT）
    if (method.defaultBillType) {
      localPeriod.value.billTiming = method.defaultBillType
    }
    // 出单日期（1-31, -1=月末）
    if (method.defaultBillDay != null) {
      localPeriod.value.billDay = method.defaultBillDay
    }
    // 付款截止类型
    if (method.dueDateType) {
      localPeriod.value.dueDateType = method.dueDateType
    }
    // 付款截止值
    if (method.dueDateType === 'SPECIFIC_DAY' && method.dueDate != null) {
      localPeriod.value.dueDate = method.dueDate
    } else if (method.defaultDueDays != null) {
      localPeriod.value.paymentDays = method.defaultDueDays
    }
    // 滞纳金 - 直接取付款方式的实际设置
    localPeriod.value.lateFeeEnabled = method.lateFeeEnabled ? 1 : 0
    if (method.lateFeeEnabled) {
      if (method.lateFeeType) {
        localPeriod.value.lateFeeType = method.lateFeeType
      }
      if (method.lateFeeValue != null) {
        localPeriod.value.lateFeeValue = method.lateFeeValue
      }
      if (method.graceDays != null) {
        localPeriod.value.graceDays = method.graceDays
      }
    } else {
      localPeriod.value.lateFeeType = 'PERCENT_DAILY'
      localPeriod.value.lateFeeValue = null
      localPeriod.value.lateFeeCap = null
      localPeriod.value.graceDays = 0
    }
  }
  emitUpdate()
}

// 费用计费方式标签
const getCalcTypeLabel = (calcType) => {
  const map = {
    SQM_MONTHLY: t('merchant.contract.period.unitSqMonthly'),
    FIXED_MONTHLY: t('merchant.contract.period.unitMonthly'),
    FIXED_ONCE: t('merchant.contract.period.unitOnce')
  }
  return map[calcType] || calcType || '-'
}

// 同步费用项的收费主体（根据默认绑定配置）
const syncFeeSignCompanies = () => {
  if (!localPeriod.value.fees) return
  for (const fee of localPeriod.value.fees) {
    if (fee.feeItemId && !fee.signCompanyId) {
      const companyId = getDefaultSignCompanyId(fee.feeItemId)
      if (companyId) {
        fee.signCompanyId = companyId
        fee.signCompanyName = getSignCompanyName(companyId)
      }
    }
  }
}

// 获取费用项的默认收费主体ID
const getDefaultSignCompanyId = (feeItemId) => {
  const map = defaultCompanyMap.value
  if (map && map[feeItemId]) return map[feeItemId]
  // 如果没有配置默认值，取合同第一个收费主体
  if (props.signCompanyOptions.length > 0) return props.signCompanyOptions[0].id
  return null
}

// 获取收费主体名称
const getSignCompanyName = (signCompanyId) => {
  if (!signCompanyId) return ''
  const company = props.signCompanyOptions.find(c => String(c.id) === String(signCompanyId))
  return company ? (company.companyName || company.orgName) : ''
}
const loadingFeeItems = ref(false)

// 加载预设费用项
const loadFeeItems = async () => {
  loadingFeeItems.value = true
  try {
    const res = await getActiveFeeItems()
    // 过滤掉租金类（RENTAL）费用项，避免与分段主租金重复
    feeItemOptions.value = (res.data || []).filter(item => item.itemCategory !== 'RENTAL')
  } catch (e) {
    console.error('加载费用项列表失败:', e)
    feeItemOptions.value = []
  } finally {
    loadingFeeItems.value = false
  }
}

onMounted(async () => {
  await loadFeeItems()
  await loadDefaultCompanyMap()
  await loadPaymentMethods()
})

// 监听 orgId 变化（选部门后触发），重新加载收费主体映射
watch(() => props.orgId, (newVal) => {
  if (newVal) {
    defaultCompanyMap.value = {}
    loadDefaultCompanyMap()
  }
})

// 本地数据
const isExpanded = ref(props.index === 1)
const localPeriod = ref({ ...props.period })

// 监听外部数据变化
watch(
  () => props.period,
  (newVal) => {
    localPeriod.value = { ...newVal }
    initSelectedMethod()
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
    case 'MONTHLY':
      return rent
    case 'DAILY':
      return rent * 30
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
  if (selectedMethodId.value && paymentMethodOptions.value.length) {
    const method = paymentMethodOptions.value.find(m => String(m.id) === String(selectedMethodId.value))
    if (method) return method.methodName
  }
  const labels = {
    MONTHLY: t('merchant.contract.period.cycleMonthly'),
    QUARTERLY: t('merchant.contract.period.cycleQuarterly'),
    SEMI_ANNUAL: t('merchant.contract.period.cycleSemiAnnual'),
    HALF_YEARLY: t('merchant.contract.period.cycleSemiAnnual'),
    YEARLY: t('merchant.contract.period.cycleYearly'),
    ONE_TIME: '一次性'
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

// 可选费用项：过滤掉已在列表中的和租金类
const availableFeeItemOptions = computed(() => {
  const existingIds = new Set((localPeriod.value.fees || []).map(f => f.feeItemId).filter(Boolean))
  return feeItemOptions.value.filter(item => !existingIds.has(item.id) && item.itemCategory !== 'RENTAL')
})

// 根据计费方式生成分段的开始/结束日期
const getFeeDateDefaults = (calcType) => {
  const periodStart = localPeriod.value.startDate // YYYY-MM-DD
  const periodEnd = localPeriod.value.endDate     // YYYY-MM-DD
  if (calcType === 'FIXED_ONCE') {
    // 一次性费用：默认分段第一天（同一天开始和结束）
    return { startDate: periodStart || '', endDate: periodStart || '' }
  }
  // 其他费用：默认分段完整起止日期
  return {
    startDate: periodStart || '',
    endDate: periodEnd || ''
  }
}

// 费用日期不可超出分段范围
const isFeeDateOutOfRange = (date, type) => {
  const pStart = localPeriod.value.startDate
  const pEnd = localPeriod.value.endDate
  if (!pStart && !pEnd) return false
  if (pStart && date < new Date(pStart)) return true
  if (pEnd && date > new Date(pEnd)) return true
  return false
}

// 费用开始日期变更：钳制到分段范围内
const onFeeStartDateChange = (val, row) => {
  if (!val) { emitUpdate(); return }
  const pStart = localPeriod.value.startDate
  const pEnd = localPeriod.value.endDate
  if (pStart && val < pStart) row.startDate = pStart
  if (pEnd && val > pEnd) row.startDate = pEnd
  emitUpdate()
}

const onFeeEndDateChange = (val, row) => {
  if (!val) { emitUpdate(); return }
  const pStart = localPeriod.value.startDate
  const pEnd = localPeriod.value.endDate
  if (pStart && val < pStart) row.endDate = pStart
  if (pEnd && val > pEnd) row.endDate = pEnd
  emitUpdate()
}

// 计费方式变更时更新默认起止年月
const onCalcTypeChange = (calcType, row) => {
  const defaults = getFeeDateDefaults(calcType)
  row.startDate = defaults.startDate
  row.endDate = defaults.endDate
  emitUpdate()
}

// 批量添加选中的费用项
const addSelectedFees = () => {
  if (!localPeriod.value.fees) {
    localPeriod.value.fees = []
  }
  for (const feeItemId of pendingFeeItemIds.value) {
    const selectedItem = feeItemOptions.value.find(item => item.id === feeItemId)
    if (selectedItem) {
      const signCompanyId = getDefaultSignCompanyId(selectedItem.id)
      const calcType = selectedItem.calcType || 'SQM_MONTHLY'
      const dateDefaults = getFeeDateDefaults(calcType)
      localPeriod.value.fees.push({
        feeItemId: selectedItem.id,
        feeItemName: selectedItem.itemName,
        signCompanyId: signCompanyId,
        signCompanyName: getSignCompanyName(signCompanyId),
        calcType,
        amount: selectedItem.defaultValue || 0,
        hasIncrease: 0,
        startDate: dateDefaults.startDate,
        endDate: dateDefaults.endDate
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
    // 根据计费方式设置默认起止年月
    const dateDefaults = getFeeDateDefaults(row.calcType)
    row.startDate = dateDefaults.startDate
    row.endDate = dateDefaults.endDate
    // 自动填入默认收费主体
    if (!row.signCompanyId) {
      const signCompanyId = getDefaultSignCompanyId(feeItemId)
      row.signCompanyId = signCompanyId
      row.signCompanyName = getSignCompanyName(signCompanyId)
    }
  }
  emitUpdate()
}

// 收费主体变更
const onSignCompanyChange = (signCompanyId, row) => {
  row.signCompanyId = signCompanyId
  row.signCompanyName = getSignCompanyName(signCompanyId)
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
  white-space: nowrap;
}

.input-with-unit {
  display: flex;
  align-items: center;
  gap: 4px;
}

.inline-input-suffix {
  display: flex;
  align-items: center;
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
