<template>
  <div class="settlement-info">
    <!-- 结算信息子Tab -->
    <el-tabs v-model="activeSubTab" class="settlement-tabs">
      <el-tab-pane label="租金标准" name="rent" />
      <el-tab-pane label="服务管理费标准" name="service" />
      <el-tab-pane label="物业费标准" name="property" />
    </el-tabs>

    <!-- 公用时间段 -->
    <div class="info-block">
      <div class="block-header">
        <h3 class="block-title">时间段</h3>
        <div v-if="isEditing" class="block-actions">
          <el-button type="success" size="small" @click="generateTimeSegments">
            按年度生成
          </el-button>
          <el-button type="primary" size="small" @click="addTimeSegment">
            添加时间段
          </el-button>
        </div>
      </div>
      <div class="table-container">
        <el-table
          :data="timeSegments"
          size="small"
          border
          style="width: 100%"
          max-height="200"
        >
          <el-table-column v-if="isEditing" label="操作" width="80">
            <template #default="scope">
              <el-button
                type="danger"
                size="small"
                link
                @click="deleteTimeSegment(scope.$index)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
          <el-table-column prop="INX" label="序号" width="80" />
          <el-table-column prop="START_DATE" label="开始日期" width="300" />
          <el-table-column prop="END_DATE" label="结束日期" width="300">
            <template #default="scope">
              <el-date-picker
                v-if="isEditing"
                v-model="scope.row.END_DATE"
                type="date"
                placeholder="选择日期"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                size="small"
                @change="onTimeSegmentEndDateChange(scope.$index)"
              />
              <span v-else>{{ scope.row.END_DATE }}</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 租金标准页签 -->
    <div v-show="activeSubTab === 'rent'">
      <!-- 租金收费规则 -->
      <div class="info-block">
        <h3 class="block-title">租金收费规则</h3>
        <div class="form-grid-3col">
          <el-form-item label="租金收费规则">
            <el-select
              v-model="rentChargeRule"
              placeholder="请选择租金收费规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('RENT_CHARGE_RULE', $event)"
            >
              <el-option
                v-for="item in chargeRuleList"
                :key="item.ID"
                :label="item.NAME"
                :value="item.ID"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="租金分解规则">
            <el-select
              v-model="rentDecoRule"
              placeholder="请选择租金分解规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('RENT_DECO_RULE', $event)"
            >
              <el-option label="自然月分解" value="0" />
              <el-option label="业务月分解" value="1" />
            </el-select>
          </el-form-item>
          <el-form-item label="租金滞纳规则">
            <el-select
              v-model="rentLpRule"
              placeholder="请选择租金滞纳规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('RENT_LP_RULE', $event)"
            >
              <el-option
                v-for="item in lateRules"
                :key="item.ID"
                :label="item.Name"
                :value="item.ID"
              />
            </el-select>
          </el-form-item>
        </div>
        <div v-if="isEditing" class="form-actions">
          <el-button type="primary" @click="generateRentStandard">
            生成租金标准
          </el-button>
        </div>
      </div>

      <!-- 租金标准 -->
      <div class="info-block">
        <h3 class="block-title">租金标准</h3>
        <div class="table-container">
          <el-table
            :data="rentStandards"
            size="small"
            border
            style="width: 100%"
            max-height="300"
          >
            <el-table-column prop="INX" label="时间段" width="90" />
            <el-table-column prop="START_DATE" label="开始日期" width="130" />
            <el-table-column prop="END_DATE" label="结束日期" width="130" />
            <el-table-column label="租金标准" width="110">
              <template #default="scope">
                <el-select
                  v-if="isEditing"
                  v-model="scope.row.RENT_PAYMENT"
                  style="width: 100%"
                >
                  <el-option label="日租金" :value="0" />
                  <el-option label="月租金" :value="1" />
                </el-select>
                <span v-else>{{
                  scope.row.RENT_PAYMENT === 0 ? "日租金" : "月租金"
                }}</span>
              </template>
            </el-table-column>
            <el-table-column label="租金规则" min-width="180">
              <template #default="scope">
                <el-select
                  v-if="isEditing"
                  v-model="scope.row.RULE_CODE"
                  style="width: 100%"
                  placeholder="请选择租金规则"
                >
                  <el-option
                    v-for="rule in rentRules"
                    :key="rule.ID"
                    :label="rule.NAME"
                    :value="rule.ID"
                  />
                </el-select>
                <span v-else>{{ getRentRuleName(scope.row.RULE_CODE) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="RENTAL_UNIT_PRICE" label="单价" width="110">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.RENTAL_UNIT_PRICE"
                  type="number"
                />
                <span v-else>{{ scope.row.RENTAL_UNIT_PRICE }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="DAILY_RENT" label="租金" width="110">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.DAILY_RENT"
                  type="number"
                />
                <span v-else>{{ scope.row.DAILY_RENT }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="ANNUAL_RENT" label="总租金" width="130" />
            <el-table-column
              prop="SUM_DEDUCT_RENT"
              label="减免后总租金"
              width="140"
            />
          </el-table>
        </div>
      </div>

      <!-- 扣率组和扣率 -->
      <div class="info-block">
        <div class="block-header">
          <h3 class="block-title">扣率组</h3>
          <div v-if="isEditing" class="block-actions">
            <el-checkbox
              v-model="isStepRate"
              :disabled="!isEditing"
              style="margin-right: 10px"
            >
              阶梯式标记
            </el-checkbox>
            <el-button
              type="primary"
              size="small"
              style="margin-right: 10px"
              @click="generateSettlementRates"
            >
              生成扣率数据
            </el-button>
          </div>
        </div>

        <div class="rate-groups-container">
          <!-- 扣率组和扣率在同一行显示 -->
          <div class="rate-row">
            <div class="rate-group-section">
              <div class="section-header">
                <span>扣率组</span>
                <el-button
                  v-if="isEditing"
                  type="primary"
                  size="small"
                  @click="addRateGroup"
                >
                  添加扣率组
                </el-button>
              </div>
              <div class="table-container">
                <el-table
                  :data="rateGroups"
                  size="small"
                  border
                  style="width: 100%"
                  max-height="300"
                >
                  <el-table-column
                    v-if="isEditing"
                    label="操作"
                    width="80"
                    align="center"
                  >
                    <template #default="scope">
                      <el-button
                        type="danger"
                        size="small"
                        link
                        @click="deleteRateGroup(scope.$index)"
                      >
                        删除
                      </el-button>
                    </template>
                  </el-table-column>
                  <el-table-column prop="GROUP_NO" label="代码" width="80">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.GROUP_NO"
                        size="small"
                      />
                      <span v-else>{{ scope.row.GROUP_NO }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="REMARKS" label="名称">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.REMARKS"
                        size="small"
                      />
                      <span v-else>{{ scope.row.REMARKS }}</span>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>

            <div class="rate-section">
              <div class="section-header">
                <span>扣率</span>
                <el-button
                  v-if="isEditing"
                  type="primary"
                  size="small"
                  @click="addSettlementRate"
                >
                  添加扣率
                </el-button>
              </div>
              <div class="table-container">
                <el-table
                  :data="settlementRates"
                  size="small"
                  border
                  style="width: 100%"
                  max-height="300"
                >
                  <el-table-column
                    v-if="isEditing"
                    label="操作"
                    width="80"
                    align="center"
                  >
                    <template #default="scope">
                      <el-button
                        type="danger"
                        size="small"
                        link
                        @click="deleteSettlementRate(scope.$index)"
                      >
                        删除
                      </el-button>
                    </template>
                  </el-table-column>
                  <el-table-column prop="GROUP_NO" label="扣率组号" width="90">
                    <template #default="scope">
                      <el-select
                        v-if="isEditing"
                        v-model="scope.row.GROUP_NO"
                        size="small"
                        style="width: 100%"
                        @change="onRateGroupChange(scope.$index)"
                      >
                        <el-option
                          v-for="group in rateGroups"
                          :key="group.GROUP_NO"
                          :label="group.GROUP_NO"
                          :value="group.GROUP_NO"
                        />
                      </el-select>
                      <span v-else>{{ scope.row.GROUP_NO }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="REMARKS"
                    label="扣率名称"
                    min-width="140"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.REMARKS"
                        size="small"
                      />
                      <span v-else>{{ scope.row.REMARKS }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="INX" label="时间段" width="90">
                    <template #default="scope">
                      <el-select
                        v-if="isEditing"
                        v-model="scope.row.INX"
                        size="small"
                        style="width: 100%"
                      >
                        <el-option
                          v-for="segment in timeSegments"
                          :key="segment.INX"
                          :label="segment.INX"
                          :value="segment.INX"
                        />
                      </el-select>
                      <span v-else>{{ scope.row.INX }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="START_DATE"
                    label="开始日期"
                    width="130"
                  >
                    <template #default="scope">
                      <el-date-picker
                        v-if="isEditing"
                        v-model="scope.row.START_DATE"
                        type="date"
                        placeholder="选择日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        size="small"
                      />
                      <span v-else>{{ scope.row.START_DATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="END_DATE" label="结束日期" width="130">
                    <template #default="scope">
                      <el-date-picker
                        v-if="isEditing"
                        v-model="scope.row.END_DATE"
                        type="date"
                        placeholder="选择日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        size="small"
                      />
                      <span v-else>{{ scope.row.END_DATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SALES_AMOUNT1"
                    label="销售金额起"
                    width="110"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SALES_AMOUNT1"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SALES_AMOUNT1 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SALES_AMOUNT2"
                    label="销售金额止"
                    width="110"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SALES_AMOUNT2"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SALES_AMOUNT2 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SETTLEMENT_RATE"
                    label="扣率(%)"
                    width="90"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SETTLEMENT_RATE"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SETTLEMENT_RATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="FIXED_RENT" label="租金" width="90">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.SETTLEMENT_RATE"
                        v-model="scope.row.FIXED_RENT"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.FIXED_RENT }}</span>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 租金分解 -->
      <div class="info-block">
        <div class="block-header">
          <h3 class="block-title">租金分解</h3>
          <div v-if="isEditing" class="block-actions">
            <el-checkbox v-model="isManualRentInput" :disabled="!isEditing">
              手工输入
            </el-checkbox>
            <el-button type="primary" size="small" @click="decomposeRent">
              分解租金
            </el-button>
          </div>
        </div>
        <div class="table-container">
          <el-table
            :data="rentDecomposition"
            size="small"
            border
            style="width: 100%"
            max-height="400"
          >
            <el-table-column prop="INX" label="时间段" width="90" />
            <el-table-column prop="YEARMONTH" label="年月" width="110" />
            <el-table-column prop="START_DATE" label="开始日期" width="130" />
            <el-table-column prop="END_DATE" label="结束日期" width="130" />
            <el-table-column prop="RENT" label="租金" width="130">
              <template #default="scope">
                <el-input
                  v-if="isEditing && isManualRentInput"
                  v-model="scope.row.RENT"
                  size="small"
                  type="number"
                  @change="calculateDeductRent(scope.$index)"
                />
                <span v-else>{{ scope.row.RENT }}</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="DEDUCT_RENT"
              label="减免后租金"
              min-width="130"
            />
            <el-table-column prop="DEDUCT_AMT" label="减免金额" width="130">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.DEDUCT_AMT"
                  size="small"
                  type="number"
                  @change="calculateDeductRent(scope.$index)"
                />
                <span v-else>{{ scope.row.DEDUCT_AMT }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="BUILD_DATE" label="生成日期" width="130" />
            <el-table-column
              prop="MARK_LIQUIDATION"
              label="清算标记"
              width="110"
            >
              <template #default="scope">
                <el-checkbox
                  v-model="scope.row.MARK_LIQUIDATION"
                  :disabled="!isEditing"
                  @dblclick="toggleClearFlag(scope.$index)"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <!-- 服务管理费标准页签 -->
    <div v-show="activeSubTab === 'service'">
      <!-- 服务管理费收费规则 -->
      <div class="info-block">
        <h3 class="block-title">服务管理费收费规则</h3>
        <div class="form-grid-3col">
          <el-form-item label="服务管理费收费规则">
            <el-select
              v-model="serviceChargeRule"
              placeholder="请选择服务管理费收费规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('IMF_CHARGE_RULE', $event)"
            >
              <el-option
                v-for="item in chargeRuleList"
                :key="item.ID"
                :label="item.NAME"
                :value="item.ID"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="服务管理费分解规则">
            <el-select
              v-model="serviceDecoRule"
              placeholder="请选择服务管理费分解规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('IMF_DECO_RULE', $event)"
            >
              <el-option label="自然月分解" value="0" />
              <el-option label="业务月分解" value="1" />
            </el-select>
          </el-form-item>
          <el-form-item label="服务管理费滞纳规则">
            <el-select
              v-model="serviceLpRule"
              placeholder="请选择服务管理费滞纳规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('IMF_LP_RULE', $event)"
            >
              <el-option
                v-for="item in lateRules"
                :key="item.ID"
                :label="item.Name"
                :value="item.ID"
              />
            </el-select>
          </el-form-item>
        </div>
        <div v-if="isEditing" class="form-actions">
          <el-button type="primary" @click="generateServiceFee">
            生成服务管理费
          </el-button>
        </div>
      </div>

      <!-- 服务管理费标准 -->
      <div class="info-block">
        <h3 class="block-title">服务管理费标准</h3>
        <div class="table-container">
          <el-table
            :data="serviceStandards"
            size="small"
            border
            style="width: 100%"
            max-height="300"
          >
            <el-table-column prop="INX" label="时间段" width="80" />
            <el-table-column prop="START_DATE" label="开始日期" width="120" />
            <el-table-column prop="END_DATE" label="结束日期" width="120" />
            <el-table-column label="收费标准" width="100">
              <template #default="scope">
                <el-select
                  v-if="isEditing"
                  v-model="scope.row.IMF_PAYMENT"
                  style="width: 100%"
                >
                  <el-option label="日收费" :value="0" />
                  <el-option label="月收费" :value="1" />
                </el-select>
                <span v-else>{{
                  scope.row.IMF_PAYMENT === 0 ? "日收费" : "月收费"
                }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="IMF_UNIT_PRICE" label="单价" width="100">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.IMF_UNIT_PRICE"
                  type="number"
                />
                <span v-else>{{ scope.row.IMF_UNIT_PRICE }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="IMF_AREA" label="计费面积" width="100">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.IMF_AREA"
                  type="number"
                />
                <span v-else>{{ scope.row.IMF_AREA }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="IMF_AMOUNT" label="总费用" min-width="120" />
            <el-table-column
              prop="SUM_DEDUCT_IMF"
              label="减免后总费用"
              min-width="140"
            />
          </el-table>
        </div>
      </div>

      <!-- 服务管理费扣率组和扣率 -->
      <div class="info-block">
        <div class="block-header">
          <h3 class="block-title">扣率组</h3>
          <div v-if="isEditing" class="block-actions">
            <el-checkbox
              v-model="isStepRate"
              :disabled="!isEditing"
              style="margin-right: 10px"
            >
              阶梯式标记
            </el-checkbox>
            <el-button
              type="primary"
              size="small"
              style="margin-right: 10px"
              @click="generateServiceRates"
            >
              生成扣率数据
            </el-button>
          </div>
        </div>

        <div class="rate-groups-container">
          <!-- 扣率组和扣率在同一行显示 -->
          <div class="rate-row">
            <div class="rate-group-section">
              <div class="section-header">
                <span>扣率组</span>
                <el-button
                  v-if="isEditing"
                  type="primary"
                  size="small"
                  @click="addServiceRateGroup"
                >
                  添加扣率组
                </el-button>
              </div>
              <div class="table-container">
                <el-table
                  :data="serviceGroups"
                  size="small"
                  border
                  style="width: 100%"
                  max-height="300"
                >
                  <el-table-column
                    v-if="isEditing"
                    label="操作"
                    width="80"
                    align="center"
                  >
                    <template #default="scope">
                      <el-button
                        type="danger"
                        size="small"
                        link
                        @click="deleteServiceRateGroup(scope.$index)"
                      >
                        删除
                      </el-button>
                    </template>
                  </el-table-column>
                  <el-table-column prop="GROUP_NO" label="代码" width="80">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.GROUP_NO"
                        size="small"
                      />
                      <span v-else>{{ scope.row.GROUP_NO }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="REMARKS" label="名称">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.REMARKS"
                        size="small"
                      />
                      <span v-else>{{ scope.row.REMARKS }}</span>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>

            <div class="rate-section">
              <div class="section-header">
                <span>扣率</span>
                <el-button
                  v-if="isEditing"
                  type="primary"
                  size="small"
                  @click="addServiceRate"
                >
                  添加扣率
                </el-button>
              </div>
              <div class="table-container">
                <el-table
                  :data="serviceRates"
                  size="small"
                  border
                  style="width: 100%"
                  max-height="300"
                >
                  <el-table-column
                    v-if="isEditing"
                    label="操作"
                    width="80"
                    align="center"
                  >
                    <template #default="scope">
                      <el-button
                        type="danger"
                        size="small"
                        link
                        @click="deleteServiceRate(scope.$index)"
                      >
                        删除
                      </el-button>
                    </template>
                  </el-table-column>
                  <el-table-column prop="GROUP_NO" label="扣率组号" width="90">
                    <template #default="scope">
                      <el-select
                        v-if="isEditing"
                        v-model="scope.row.GROUP_NO"
                        size="small"
                        style="width: 100%"
                        @change="onServiceRateGroupChange(scope.$index)"
                      >
                        <el-option
                          v-for="group in serviceGroups"
                          :key="group.GROUP_NO"
                          :label="group.GROUP_NO"
                          :value="group.GROUP_NO"
                        />
                      </el-select>
                      <span v-else>{{ scope.row.GROUP_NO }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="REMARKS"
                    label="扣率名称"
                    min-width="140"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.REMARKS"
                        size="small"
                      />
                      <span v-else>{{ scope.row.REMARKS }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="INX" label="时间段" width="90">
                    <template #default="scope">
                      <el-select
                        v-if="isEditing"
                        v-model="scope.row.INX"
                        size="small"
                        style="width: 100%"
                      >
                        <el-option
                          v-for="segment in timeSegments"
                          :key="segment.INX"
                          :label="segment.INX"
                          :value="segment.INX"
                        />
                      </el-select>
                      <span v-else>{{ scope.row.INX }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="START_DATE"
                    label="开始日期"
                    width="130"
                  >
                    <template #default="scope">
                      <el-date-picker
                        v-if="isEditing"
                        v-model="scope.row.START_DATE"
                        type="date"
                        placeholder="选择日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        size="small"
                      />
                      <span v-else>{{ scope.row.START_DATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="END_DATE" label="结束日期" width="130">
                    <template #default="scope">
                      <el-date-picker
                        v-if="isEditing"
                        v-model="scope.row.END_DATE"
                        type="date"
                        placeholder="选择日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        size="small"
                      />
                      <span v-else>{{ scope.row.END_DATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SALES_AMOUNT1"
                    label="销售金额起"
                    width="110"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SALES_AMOUNT1"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SALES_AMOUNT1 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SALES_AMOUNT2"
                    label="销售金额止"
                    width="110"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SALES_AMOUNT2"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SALES_AMOUNT2 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SETTLEMENT_RATE"
                    label="扣率(%)"
                    width="90"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SETTLEMENT_RATE"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SETTLEMENT_RATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="FIXED_RENT" label="租金" width="90">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.SETTLEMENT_RATE"
                        v-model="scope.row.FIXED_RENT"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.FIXED_RENT }}</span>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 服务管理费分解 -->
      <div class="info-block">
        <div class="block-header">
          <h3 class="block-title">服务管理费分解</h3>
          <div v-if="isEditing" class="block-actions">
            <el-checkbox v-model="isManualServiceInput" :disabled="!isEditing">
              手工输入
            </el-checkbox>
            <el-button type="primary" size="small" @click="decomposeService">
              分解服务管理费
            </el-button>
          </div>
        </div>
        <div class="table-container">
          <el-table
            :data="serviceDecomposition"
            size="small"
            border
            style="width: 100%"
            max-height="400"
          >
            <el-table-column prop="INX" label="时间段" width="90" />
            <el-table-column prop="YEARMONTH" label="年月" width="110" />
            <el-table-column prop="START_DATE" label="开始日期" width="130" />
            <el-table-column prop="END_DATE" label="结束日期" width="130" />
            <el-table-column prop="IMF_AMOUNT" label="服务管理费" width="130">
              <template #default="scope">
                <el-input
                  v-if="isEditing && isManualServiceInput"
                  v-model="scope.row.IMF_AMOUNT"
                  size="small"
                  type="number"
                  @change="calculateDeductService(scope.$index)"
                />
                <span v-else>{{ scope.row.IMF_AMOUNT }}</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="DEDUCT_IMF"
              label="减免后服务管理费"
              min-width="130"
            />
            <el-table-column prop="DEDUCT_AMT" label="减免金额" width="130">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.DEDUCT_AMT"
                  size="small"
                  type="number"
                  @change="calculateDeductService(scope.$index)"
                />
                <span v-else>{{ scope.row.DEDUCT_AMT }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="BUILD_DATE" label="生成日期" width="130" />
            <el-table-column
              prop="MARK_LIQUIDATION"
              label="清算标记"
              width="110"
            >
              <template #default="scope">
                <el-checkbox
                  v-model="scope.row.MARK_LIQUIDATION"
                  :disabled="!isEditing"
                  @dblclick="toggleServiceClearFlag(scope.$index)"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <!-- 物业费标准页签 -->
    <div v-show="activeSubTab === 'property'">
      <!-- 物业费收费规则 -->
      <div class="info-block">
        <h3 class="block-title">物业费收费规则</h3>
        <div class="form-grid-3col">
          <el-form-item label="物业费收费规则">
            <el-select
              v-model="propertyChargeRule"
              placeholder="请选择物业费收费规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('PROPERTY_CHARGE_RULE', $event)"
            >
              <el-option
                v-for="item in chargeRuleList"
                :key="item.ID"
                :label="item.NAME"
                :value="item.ID"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="物业费分解规则">
            <el-select
              v-model="propertyDecoRule"
              placeholder="请选择物业费分解规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('PROPERTY_DECO_RULE', $event)"
            >
              <el-option label="自然月分解" value="0" />
              <el-option label="业务月分解" value="1" />
            </el-select>
          </el-form-item>
          <el-form-item label="物业费滞纳规则">
            <el-select
              v-model="propertyLpRule"
              placeholder="请选择物业费滞纳规则"
              :disabled="!isEditing"
              style="width: 100%"
              @change="updateField('PROPERTY_LP_RULE', $event)"
            >
              <el-option
                v-for="item in lateRules"
                :key="item.ID"
                :label="item.Name"
                :value="item.ID"
              />
            </el-select>
          </el-form-item>
        </div>
        <div v-if="isEditing" class="form-actions">
          <el-button type="primary" @click="generatePropertyFee">
            生成物业费
          </el-button>
        </div>
      </div>

      <!-- 物业费标准 -->
      <div class="info-block">
        <h3 class="block-title">物业费标准</h3>
        <div class="table-container">
          <el-table
            :data="propertyStandards"
            size="small"
            border
            style="width: 100%"
            max-height="300"
          >
            <el-table-column prop="INX" label="时间段" width="80" />
            <el-table-column prop="START_DATE" label="开始日期" width="120" />
            <el-table-column prop="END_DATE" label="结束日期" width="120" />
            <el-table-column label="收费标准" width="100">
              <template #default="scope">
                <el-select
                  v-if="isEditing"
                  v-model="scope.row.PROPERTY_PAYMENT"
                  style="width: 100%"
                >
                  <el-option label="日收费" :value="0" />
                  <el-option label="月收费" :value="1" />
                </el-select>
                <span v-else>{{
                  scope.row.PROPERTY_PAYMENT === 0 ? "日收费" : "月收费"
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="PROPERTY_UNIT_PRICE"
              label="单价"
              width="100"
            >
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.PROPERTY_UNIT_PRICE"
                  type="number"
                />
                <span v-else>{{ scope.row.PROPERTY_UNIT_PRICE }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="PROPERTY_AREA" label="计费面积" width="100">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.PROPERTY_AREA"
                  type="number"
                />
                <span v-else>{{ scope.row.PROPERTY_AREA }}</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="PROPERTY_AMOUNT"
              label="总费用"
              min-width="120"
            />
            <el-table-column
              prop="SUM_DEDUCT_PROPERTY"
              label="减免后总费用"
              min-width="140"
            />
          </el-table>
        </div>
      </div>

      <!-- 物业费扣率组和扣率 -->
      <div class="info-block">
        <div class="block-header">
          <h3 class="block-title">扣率组</h3>
          <div v-if="isEditing" class="block-actions">
            <el-checkbox
              v-model="isStepRate"
              :disabled="!isEditing"
              style="margin-right: 10px"
            >
              阶梯式标记
            </el-checkbox>
            <el-button
              type="primary"
              size="small"
              style="margin-right: 10px"
              @click="generatePropertyRates"
            >
              生成扣率数据
            </el-button>
          </div>
        </div>

        <div class="rate-groups-container">
          <!-- 扣率组和扣率在同一行显示 -->
          <div class="rate-row">
            <div class="rate-group-section">
              <div class="section-header">
                <span>扣率组</span>
                <el-button
                  v-if="isEditing"
                  type="primary"
                  size="small"
                  @click="addPropertyRateGroup"
                >
                  添加扣率组
                </el-button>
              </div>
              <div class="table-container">
                <el-table
                  :data="propertyGroups"
                  size="small"
                  border
                  style="width: 100%"
                  max-height="300"
                >
                  <el-table-column
                    v-if="isEditing"
                    label="操作"
                    width="80"
                    align="center"
                  >
                    <template #default="scope">
                      <el-button
                        type="danger"
                        size="small"
                        link
                        @click="deletePropertyRateGroup(scope.$index)"
                      >
                        删除
                      </el-button>
                    </template>
                  </el-table-column>
                  <el-table-column prop="GROUP_NO" label="代码" width="80">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.GROUP_NO"
                        size="small"
                      />
                      <span v-else>{{ scope.row.GROUP_NO }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="REMARKS" label="名称">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.REMARKS"
                        size="small"
                      />
                      <span v-else>{{ scope.row.REMARKS }}</span>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>

            <div class="rate-section">
              <div class="section-header">
                <span>扣率</span>
                <el-button
                  v-if="isEditing"
                  type="primary"
                  size="small"
                  @click="addPropertyRate"
                >
                  添加扣率
                </el-button>
              </div>
              <div class="table-container">
                <el-table
                  :data="propertyRates"
                  size="small"
                  border
                  style="width: 100%"
                  max-height="300"
                >
                  <el-table-column
                    v-if="isEditing"
                    label="操作"
                    width="80"
                    align="center"
                  >
                    <template #default="scope">
                      <el-button
                        type="danger"
                        size="small"
                        link
                        @click="deletePropertyRate(scope.$index)"
                      >
                        删除
                      </el-button>
                    </template>
                  </el-table-column>
                  <el-table-column prop="GROUP_NO" label="扣率组号" width="90">
                    <template #default="scope">
                      <el-select
                        v-if="isEditing"
                        v-model="scope.row.GROUP_NO"
                        size="small"
                        style="width: 100%"
                        @change="onPropertyRateGroupChange(scope.$index)"
                      >
                        <el-option
                          v-for="group in propertyGroups"
                          :key="group.GROUP_NO"
                          :label="group.GROUP_NO"
                          :value="group.GROUP_NO"
                        />
                      </el-select>
                      <span v-else>{{ scope.row.GROUP_NO }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="REMARKS"
                    label="扣率名称"
                    min-width="140"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing"
                        v-model="scope.row.REMARKS"
                        size="small"
                      />
                      <span v-else>{{ scope.row.REMARKS }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="INX" label="时间段" width="90">
                    <template #default="scope">
                      <el-select
                        v-if="isEditing"
                        v-model="scope.row.INX"
                        size="small"
                        style="width: 100%"
                      >
                        <el-option
                          v-for="segment in timeSegments"
                          :key="segment.INX"
                          :label="segment.INX"
                          :value="segment.INX"
                        />
                      </el-select>
                      <span v-else>{{ scope.row.INX }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="START_DATE"
                    label="开始日期"
                    width="130"
                  >
                    <template #default="scope">
                      <el-date-picker
                        v-if="isEditing"
                        v-model="scope.row.START_DATE"
                        type="date"
                        placeholder="选择日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        size="small"
                      />
                      <span v-else>{{ scope.row.START_DATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="END_DATE" label="结束日期" width="130">
                    <template #default="scope">
                      <el-date-picker
                        v-if="isEditing"
                        v-model="scope.row.END_DATE"
                        type="date"
                        placeholder="选择日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        size="small"
                      />
                      <span v-else>{{ scope.row.END_DATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SALES_AMOUNT1"
                    label="销售金额起"
                    width="110"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SALES_AMOUNT1"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SALES_AMOUNT1 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SALES_AMOUNT2"
                    label="销售金额止"
                    width="110"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SALES_AMOUNT2"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SALES_AMOUNT2 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="SETTLEMENT_RATE"
                    label="扣率(%)"
                    width="90"
                  >
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.FIXED_RENT"
                        v-model="scope.row.SETTLEMENT_RATE"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.SETTLEMENT_RATE }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="FIXED_RENT" label="租金" width="90">
                    <template #default="scope">
                      <el-input
                        v-if="isEditing && !scope.row.SETTLEMENT_RATE"
                        v-model="scope.row.FIXED_RENT"
                        size="small"
                        type="number"
                      />
                      <span v-else>{{ scope.row.FIXED_RENT }}</span>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 物业费分解 -->
      <div class="info-block">
        <div class="block-header">
          <h3 class="block-title">物业费分解</h3>
          <div v-if="isEditing" class="block-actions">
            <el-checkbox v-model="isManualPropertyInput" :disabled="!isEditing">
              手工输入
            </el-checkbox>
            <el-button type="primary" size="small" @click="decomposeProperty">
              分解物业费
            </el-button>
          </div>
        </div>
        <div class="table-container">
          <el-table
            :data="propertyDecomposition"
            size="small"
            border
            style="width: 100%"
            max-height="400"
          >
            <el-table-column prop="INX" label="时间段" width="90" />
            <el-table-column prop="YEARMONTH" label="年月" width="110" />
            <el-table-column prop="START_DATE" label="开始日期" width="130" />
            <el-table-column prop="END_DATE" label="结束日期" width="130" />
            <el-table-column prop="PROPERTY_AMOUNT" label="物业费" width="130">
              <template #default="scope">
                <el-input
                  v-if="isEditing && isManualPropertyInput"
                  v-model="scope.row.PROPERTY_AMOUNT"
                  size="small"
                  type="number"
                  @change="calculateDeductProperty(scope.$index)"
                />
                <span v-else>{{ scope.row.PROPERTY_AMOUNT }}</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="DEDUCT_PROPERTY"
              label="减免后物业费"
              min-width="130"
            />
            <el-table-column prop="DEDUCT_AMT" label="减免金额" width="130">
              <template #default="scope">
                <el-input
                  v-if="isEditing"
                  v-model="scope.row.DEDUCT_AMT"
                  size="small"
                  type="number"
                  @change="calculateDeductProperty(scope.$index)"
                />
                <span v-else>{{ scope.row.DEDUCT_AMT }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="BUILD_DATE" label="生成日期" width="130" />
            <el-table-column
              prop="MARK_LIQUIDATION"
              label="清算标记"
              width="110"
            >
              <template #default="scope">
                <el-checkbox
                  v-model="scope.row.MARK_LIQUIDATION"
                  :disabled="!isEditing"
                  @dblclick="togglePropertyClearFlag(scope.$index)"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from "vue";
import { ElMessage } from "element-plus";

const props = defineProps({
  timeSegments: {
    type: Array,
    default: () => []
  },
  rentStandards: {
    type: Array,
    default: () => []
  },
  serviceStandards: {
    type: Array,
    default: () => []
  },
  propertyStandards: {
    type: Array,
    default: () => []
  },
  chargeRuleList: {
    type: Array,
    default: () => []
  },
  lateRules: {
    type: Array,
    default: () => []
  },
  formData: {
    type: Object,
    default: () => ({})
  },
  isEditing: {
    type: Boolean,
    default: false
  },
  rateGroups: {
    type: Array,
    default: () => []
  },
  settlementRates: {
    type: Array,
    default: () => []
  },
  rentDecomposition: {
    type: Array,
    default: () => []
  },
  serviceGroups: {
    type: Array,
    default: () => []
  },
  serviceRates: {
    type: Array,
    default: () => []
  },
  propertyGroups: {
    type: Array,
    default: () => []
  },
  propertyRates: {
    type: Array,
    default: () => []
  },
  rentRules: {
    type: Array,
    default: () => []
  },
  serviceDecomposition: {
    type: Array,
    default: () => []
  },
  propertyDecomposition: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits([
  "update-field",
  "add-time-segment",
  "delete-time-segment",
  "generate-time-segments",
  "generate-rent-standard",
  "time-segment-end-date-change",
  "add-rate-group",
  "delete-rate-group",
  "add-settlement-rate",
  "delete-settlement-rate",
  "generate-settlement-rates",
  "rate-group-change",
  "decompose-rent",
  "calculate-deduct-rent",
  "toggle-clear-flag",
  "generate-service-fee",
  "generate-service-rates",
  "add-service-rate-group",
  "delete-service-rate-group",
  "add-service-rate",
  "delete-service-rate",
  "service-rate-group-change",
  "generate-property-fee",
  "generate-property-rates",
  "add-property-rate-group",
  "delete-property-rate-group",
  "add-property-rate",
  "delete-property-rate",
  "property-rate-group-change",
  "decompose-service",
  "calculate-deduct-service",
  "toggle-service-clear-flag",
  "decompose-property",
  "calculate-deduct-property",
  "toggle-property-clear-flag"
]);

// 本地状态
const activeSubTab = ref("rent");
const rentChargeRule = ref(props.formData?.RENT_CHARGE_RULE || "");
const rentDecoRule = ref(props.formData?.RENT_DECO_RULE || "");
const rentLpRule = ref(props.formData?.RENT_LP_RULE || "");
const serviceChargeRule = ref(props.formData?.IMF_CHARGE_RULE || "");
const serviceDecoRule = ref(props.formData?.IMF_DECO_RULE || "");
const serviceLpRule = ref(props.formData?.IMF_LP_RULE || "");
const propertyChargeRule = ref(props.formData?.PROPERTY_CHARGE_RULE || "");
const propertyDecoRule = ref(props.formData?.PROPERTY_DECO_RULE || "");
const propertyLpRule = ref(props.formData?.PROPERTY_LP_RULE || "");
const isStepRate = ref(false);
const isManualRentInput = ref(false);
const isManualServiceInput = ref(false);
const isManualPropertyInput = ref(false);

// 监听formData变化，同步更新本地状态
watch(
  () => props.formData,
  newFormData => {
    if (newFormData) {
      rentChargeRule.value = newFormData.RENT_CHARGE_RULE || "";
      rentDecoRule.value = newFormData.RENT_DECO_RULE || "";
      rentLpRule.value = newFormData.RENT_LP_RULE || "";
      serviceChargeRule.value = newFormData.IMF_CHARGE_RULE || "";
      serviceDecoRule.value = newFormData.IMF_DECO_RULE || "";
      serviceLpRule.value = newFormData.IMF_LP_RULE || "";
      propertyChargeRule.value = newFormData.PROPERTY_CHARGE_RULE || "";
      propertyDecoRule.value = newFormData.PROPERTY_DECO_RULE || "";
      propertyLpRule.value = newFormData.PROPERTY_LP_RULE || "";
    }
  },
  { immediate: true, deep: true }
);

// 方法
const updateField = (field, value) => {
  emit("update-field", field, value);
};

const addTimeSegment = () => {
  emit("add-time-segment");
};

const deleteTimeSegment = index => {
  emit("delete-time-segment", index);
};

const generateTimeSegments = () => {
  emit("generate-time-segments");
};

const generateRentStandard = () => {
  emit("generate-rent-standard");
};

const onTimeSegmentEndDateChange = index => {
  emit("time-segment-end-date-change", index);
};

// 扣率组管理
const addRateGroup = () => {
  emit("add-rate-group");
};

const deleteRateGroup = index => {
  emit("delete-rate-group", index);
};

// 扣率管理
const addSettlementRate = () => {
  emit("add-settlement-rate");
};

const deleteSettlementRate = index => {
  emit("delete-settlement-rate", index);
};

const generateSettlementRates = () => {
  emit("generate-settlement-rates");
};

const onRateGroupChange = index => {
  emit("rate-group-change", index);
};

// 租金分解
const decomposeRent = () => {
  emit("decompose-rent");
};

const calculateDeductRent = index => {
  emit("calculate-deduct-rent", index);
};

const toggleClearFlag = index => {
  emit("toggle-clear-flag", index);
};

// 服务管理费
const generateServiceFee = () => {
  emit("generate-service-fee");
};

const generateServiceRates = () => {
  emit("generate-service-rates");
};

const addServiceRateGroup = () => {
  emit("add-service-rate-group");
};

const deleteServiceRateGroup = index => {
  emit("delete-service-rate-group", index);
};

const addServiceRate = () => {
  emit("add-service-rate");
};

const deleteServiceRate = index => {
  emit("delete-service-rate", index);
};

const onServiceRateGroupChange = index => {
  emit("service-rate-group-change", index);
};

// 物业费
const generatePropertyFee = () => {
  emit("generate-property-fee");
};

const generatePropertyRates = () => {
  emit("generate-property-rates");
};

const addPropertyRateGroup = () => {
  emit("add-property-rate-group");
};

const deletePropertyRateGroup = index => {
  emit("delete-property-rate-group", index);
};

const addPropertyRate = () => {
  emit("add-property-rate");
};

const deletePropertyRate = index => {
  emit("delete-property-rate", index);
};

const onPropertyRateGroupChange = index => {
  emit("property-rate-group-change", index);
};

// 服务管理费分解
const decomposeService = () => {
  emit("decompose-service");
};

const calculateDeductService = index => {
  emit("calculate-deduct-service", index);
};

const toggleServiceClearFlag = index => {
  emit("toggle-service-clear-flag", index);
};

// 物业费分解
const decomposeProperty = () => {
  emit("decompose-property");
};

const calculateDeductProperty = index => {
  emit("calculate-deduct-property", index);
};

const togglePropertyClearFlag = index => {
  emit("toggle-property-clear-flag", index);
};

const getRentRuleName = ruleCode => {
  const rule = props.rentRules.find(r => r.ID === ruleCode);
  return rule ? rule.NAME : "";
};
</script>

<style lang="scss" scoped>

.settlement-info {
  padding: 8px;
}

.settlement-tabs {
  :deep(.el-tabs__nav-wrap)::after {
    height: 1px;
  }

  :deep(.el-tabs__item) {
    font-size: 14px;
    height: 36px;
    line-height: 36px;
    font-weight: 500;
  }

  :deep(.el-tab-pane) {
    padding: 8px 0;
  }
}

.info-block {
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  padding: 8px;
  margin-bottom: 8px;

  .block-title {
    margin: 0 0 6px 0;
    font-size: 13px;
    font-weight: 600;
    color: #333;
    border-bottom: 1px solid #f0f0f0;
    padding-bottom: 4px;
  }

  .block-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;

    .block-actions {
      display: flex;
      gap: 8px;
      align-items: center;
    }
  }
}

.form-grid-3col {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 8px;
  margin-bottom: 8px;

  .el-form-item {
    margin-bottom: 6px;

    :deep(.el-form-item__label) {
      font-size: 14px;
      color: #666;
      font-weight: 500;
      width: 140px; // 增加标签宽度避免换行
    }

    :deep(.el-form-item__content) {
      .el-select {
        width: 280px !important; // 缩短下拉框宽度
      }
    }
  }
}

.form-actions {
  display: flex;
  justify-content: flex-start;
  gap: 8px;
  margin-top: 8px;
}

.table-container {
  :deep(.el-table) {
    font-size: 14px;

    .el-table__header {
      th {
        background: #f8f9fa;
        font-size: 14px;
        font-weight: 500;
        color: #666;
        padding: 4px 8px;
      }
    }

    .el-table__body {
      td {
        padding: 4px 8px;
      }
    }
  }
}

// 扣率组和扣率布局
.rate-groups-container {
  width: 100%;

  .rate-row {
    display: flex;
    gap: 10px;

    .rate-group-section {
      flex: 0 0 350px; // 稍微增大扣率组宽度
      min-width: 0;

      .section-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 8px;
        font-weight: 500;
        font-size: 14px;
        color: #333;
      }
    }

    .rate-section {
      flex: 1; // 占据剩余空间，给扣率更多空间
      min-width: 0;

      .section-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 8px;
        font-weight: 500;
        font-size: 14px;
        color: #333;
      }
    }
  }
}

// 全局调整组件尺寸 - 强制覆盖包括small尺寸

// 强制覆盖所有尺寸的下拉框
:deep(.el-select),
:deep(.el-select.el-select--small) {
  .el-input__wrapper {
    min-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

// 强制覆盖所有尺寸的输入框
:deep(.el-input),
:deep(.el-input.el-input--small) {
  .el-input__wrapper {
    min-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

// 强制覆盖所有尺寸的日期选择器
:deep(.el-date-picker),
:deep(.el-date-picker.el-date-picker--small) {
  .el-input__wrapper {
    min-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-date-picker) {
  .el-input__wrapper {
    min-height: 28px;
  }

  .el-input__inner {
    font-size: 14px;
    height: 26px;
    line-height: 26px;
  }
}

:deep(.el-button) {
  font-size: 14px;
  padding: 4px 8px;
  height: 26px;
}
</style>
