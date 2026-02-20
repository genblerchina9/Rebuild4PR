<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.intention.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.intention.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.intention.statusLabel')" prop="intentionStatus">
        <el-select v-model="queryParams.intentionStatus" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option
            v-for="item in intentionStatusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.intention.dateRange')" prop="dateRange">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          :range-separator="t('merchant.intention.dateRangeTo')"
          :start-placeholder="t('common.startDate')"
          :end-placeholder="t('common.endDate')"
          value-format="YYYY-MM-DD"
          style="width: 240px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <Search class="el-icon--left" />{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <RefreshCw class="el-icon--left" />{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          @click="handleAdd"
          v-hasPermi="['merchant:intention:add']"
        ><Plus class="el-icon--left" />{{ t('common.add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :disabled="multiple"
          @click="handleBatchDelete"
          v-hasPermi="['merchant:intention:remove']"
        ><Trash2 class="el-icon--left" />{{ t('common.delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="intentionList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="t('merchant.intention.intentionNo')" align="center" prop="intentionNo" min-width="140" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.intention.merchantName')" align="center" prop="merchantName" min-width="120" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.merchantName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.brandName')" align="center" prop="brandName" min-width="120" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.brandName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.shopName')" align="center" prop="assetName" min-width="120" sortable show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.assetName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.proposedRent')" align="center" prop="proposedRent" width="110" sortable>
        <template #default="scope">
          <span>{{ scope.row.proposedRent != null ? `${scope.row.proposedRent} ${t('common.yuan')}` : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.proposedArea')" align="center" prop="proposedArea" width="100" sortable>
        <template #default="scope">
          <span>{{ scope.row.proposedArea != null ? `${scope.row.proposedArea} m²` : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.leasePeriod')" align="center" min-width="180">
        <template #default="scope">
          <span v-if="scope.row.proposedStartDate && scope.row.proposedEndDate">
            {{ scope.row.proposedStartDate }} ~ {{ scope.row.proposedEndDate }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.freePeriodMonths')" align="center" prop="rentFreePeriod" width="100" sortable>
        <template #default="scope">
          <span>{{ scope.row.rentFreePeriod != null ? scope.row.rentFreePeriod : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.statusLabel')" align="center" prop="intentionStatus" width="100" sortable>
        <template #default="scope">
          <el-tag v-if="scope.row.intentionStatus" :type="getIntentionStatusType(scope.row.intentionStatus)" size="small">
            {{ getIntentionStatusLabel(scope.row.intentionStatus) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.intentionDate')" align="center" prop="intentionDate" width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.intention.expiryDate')" align="center" prop="expiryDate" width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['merchant:intention:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(command) => handleCommand(command, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="hasAnyPermission(['merchant:intention:edit'])">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    command="cancel"
                    v-if="scope.row.intentionStatus === 'ACTIVE'"
                  >
                    <Icon name="XCircle" :size="14" style="margin-right: 6px;" />
                    {{ t('common.cancel') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    command="convert"
                    v-if="scope.row.intentionStatus === 'ACTIVE'"
                    divided
                  >
                    <Icon name="ArrowRightCircle" :size="14" style="margin-right: 6px;" />
                    {{ t('merchant.intention.convertToContract') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 添加或修改意向对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogOpen" width="800px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-tabs v-model="activeTab">
          <!-- Tab1: 基本信息 -->
          <el-tab-pane :label="t('merchant.intention.tabBasic')" name="basic">
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.merchant')" prop="merchantId">
                  <el-select
                    v-model="form.merchantId"
                    :placeholder="t('merchant.intention.merchantPlaceholder')"
                    style="width: 100%"
                    :teleported="false"
                    filterable
                    clearable
                  >
                    <el-option
                      v-for="item in merchantOptions"
                      :key="item.id"
                      :label="item.merchantName"
                      :value="item.id"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.brand')" prop="brandId">
                  <el-select
                    v-model="form.brandId"
                    :placeholder="t('merchant.intention.brandPlaceholder')"
                    style="width: 100%"
                    :teleported="false"
                    filterable
                    clearable
                  >
                    <el-option
                      v-for="item in brandOptions"
                      :key="item.id"
                      :label="item.brandName"
                      :value="item.id"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.shop')" prop="assetId">
                  <el-select
                    v-model="form.assetId"
                    :placeholder="t('merchant.intention.shopPlaceholder')"
                    style="width: 100%"
                    :teleported="false"
                    filterable
                    clearable
                  >
                    <el-option
                      v-for="item in shopOptions"
                      :key="item.id"
                      :label="item.shopName"
                      :value="item.id"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.signCompany')" prop="signCompany">
                  <el-input v-model="form.signCompany" :placeholder="t('merchant.intention.signCompanyPlaceholder')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.intentionDate')" prop="intentionDate">
                  <el-date-picker
                    v-model="form.intentionDate"
                    type="date"
                    value-format="YYYY-MM-DD"
                    :placeholder="t('merchant.intention.intentionDatePlaceholder')"
                    style="width: 100%"
                    :teleported="false"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.expiryDate')" prop="expiryDate">
                  <el-date-picker
                    v-model="form.expiryDate"
                    type="date"
                    value-format="YYYY-MM-DD"
                    :placeholder="t('merchant.intention.expiryDatePlaceholder')"
                    style="width: 100%"
                    :teleported="false"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>

          <!-- Tab2: 租金条件 -->
          <el-tab-pane :label="t('merchant.intention.tabLeaseTerms')" name="rent">
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.proposedRent')" prop="proposedRent">
                  <el-input-number
                    v-model="form.proposedRent"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    :placeholder="t('common.yuan')"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.proposedArea')" prop="proposedArea">
                  <el-input-number
                    v-model="form.proposedArea"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    placeholder="m²"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.rentCalculation')" prop="rentCalculation">
                  <el-select
                    v-model="form.rentCalculation"
                    :placeholder="t('merchant.common.pleaseSelect')"
                    style="width: 100%"
                    :teleported="false"
                    clearable
                  >
                    <el-option :label="t('merchant.intention.rentFixed')" value="FIXED" />
                    <el-option :label="t('merchant.intention.rentCommission')" value="COMMISSION" />
                    <el-option :label="t('merchant.intention.rentGuaranteed')" value="GUARANTEED" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item
                  v-if="form.rentCalculation && form.rentCalculation !== 'FIXED'"
                  :label="t('merchant.intention.commissionRate')"
                  prop="commissionRate"
                >
                  <el-input-number
                    v-model="form.commissionRate"
                    :min="0"
                    :max="100"
                    :precision="2"
                    controls-position="right"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row v-if="form.rentCalculation === 'GUARANTEED'">
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.guaranteedAmount')" prop="guaranteedAmount">
                  <el-input-number
                    v-model="form.guaranteedAmount"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    :placeholder="t('common.yuan')"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.managementFee')" prop="managementFee">
                  <el-input-number
                    v-model="form.managementFee"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    :placeholder="t('common.yuan')"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.annualIncreaseRate')" prop="annualIncreaseRate">
                  <el-input-number
                    v-model="form.annualIncreaseRate"
                    :min="0"
                    :max="100"
                    :precision="2"
                    controls-position="right"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.rentFreePeriod')" prop="rentFreePeriod">
                  <el-input-number
                    v-model="form.rentFreePeriod"
                    :min="0"
                    controls-position="right"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.depositAmount')" prop="depositAmount">
                  <el-input-number
                    v-model="form.depositAmount"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    :placeholder="t('common.yuan')"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.paymentMethod')" prop="paymentMethod">
                  <el-select
                    v-model="form.paymentMethod"
                    :placeholder="t('merchant.common.pleaseSelect')"
                    style="width: 100%"
                    :teleported="false"
                    clearable
                  >
                    <el-option :label="t('merchant.intention.payMonthly')" value="MONTHLY" />
                    <el-option :label="t('merchant.intention.payQuarterly')" value="QUARTERLY" />
                    <el-option :label="t('merchant.intention.payYearly')" value="YEARLY" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label=" " :colon="false">&nbsp;</el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.proposedStartDate')" prop="proposedStartDate">
                  <el-date-picker
                    v-model="form.proposedStartDate"
                    type="date"
                    value-format="YYYY-MM-DD"
                    :placeholder="t('merchant.intention.startDatePlaceholder')"
                    style="width: 100%"
                    :teleported="false"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.intention.proposedEndDate')" prop="proposedEndDate">
                  <el-date-picker
                    v-model="form.proposedEndDate"
                    type="date"
                    value-format="YYYY-MM-DD"
                    :placeholder="t('merchant.intention.endDatePlaceholder')"
                    style="width: 100%"
                    :teleported="false"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.intention.businessPlan')" prop="businessPlan">
                  <el-input v-model="form.businessPlan" type="textarea" :rows="3" :placeholder="t('merchant.intention.businessPlanPlaceholder')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.intention.specialReqs')" prop="specialRequirements">
                  <el-input v-model="form.specialRequirements" type="textarea" :rows="3" :placeholder="t('merchant.intention.specialReqsPlaceholder')" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
        </el-tabs>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancelForm">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 意向详情对话框 -->
    <el-dialog :title="t('merchant.intention.intentionDetail')" v-model="detailOpen" width="800px" append-to-body>
      <el-tabs v-model="detailTab">
        <el-tab-pane :label="t('merchant.intention.tabBasic')" name="basic">
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.intention.intentionNo')">{{ detailData.intentionNo || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.statusLabel')">
              <el-tag v-if="detailData.intentionStatus" :type="getIntentionStatusType(detailData.intentionStatus)" size="small">
                {{ getIntentionStatusLabel(detailData.intentionStatus) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.merchantName')">{{ detailData.merchantName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.brandName')">{{ detailData.brandName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.shopName')">{{ detailData.assetName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.assetType')">{{ detailData.assetType || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.signCompany')" :span="2">{{ detailData.signCompany || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.intentionDate')">{{ detailData.intentionDate || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.expiryDate')">{{ detailData.expiryDate || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detailData.createTime) || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.updateTime')">{{ formatDateTime(detailData.updateTime) || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <el-tab-pane :label="t('merchant.intention.tabLeaseTerms')" name="rent">
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.intention.proposedRent')">{{ detailData.proposedRent != null ? `${detailData.proposedRent} ${t('common.yuan')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.proposedArea')">{{ detailData.proposedArea != null ? `${detailData.proposedArea} m²` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.rentCalculation')">{{ getRentCalcLabel(detailData.rentCalculation) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.commissionRate')">{{ detailData.commissionRate != null ? `${detailData.commissionRate}%` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.guaranteedAmount')">{{ detailData.guaranteedAmount != null ? `${detailData.guaranteedAmount} ${t('common.yuan')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.managementFee')">{{ detailData.managementFee != null ? `${detailData.managementFee} ${t('common.yuan')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.annualIncreaseRate')">{{ detailData.annualIncreaseRate != null ? `${detailData.annualIncreaseRate}%` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.rentFreePeriod')">{{ detailData.rentFreePeriod != null ? `${detailData.rentFreePeriod} ${t('common.month')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.depositAmount')">{{ detailData.depositAmount != null ? `${detailData.depositAmount} ${t('common.yuan')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.paymentMethod')">{{ getPaymentMethodLabel(detailData.paymentMethod) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.proposedStartDate')">{{ detailData.proposedStartDate || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.proposedEndDate')">{{ detailData.proposedEndDate || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.depositStatus')">
              <el-tag v-if="detailData.intentionDepositStatus" :type="getDepositStatusType(detailData.intentionDepositStatus)" size="small">
                {{ getDepositStatusLabel(detailData.intentionDepositStatus) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.depositPaid')">{{ detailData.depositPaidAmount != null ? `${detailData.depositPaidAmount} ${t('common.yuan')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.businessPlan')" :span="2">{{ detailData.businessPlan || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.intention.specialReqs')" :span="2">{{ detailData.specialRequirements || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantIntention">
import { ref, reactive, computed, toRefs, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import {
  getIntentionPage,
  getIntentionById,
  createIntention,
  updateIntention,
  deleteIntention,
  cancelIntention,
  convertToContract
} from '@/api/merchant/intention'
import { getMerchantList } from '@/api/merchant/info'
import { getBrandList } from '@/api/merchant/brand'
import { getShopList } from '@/api/asset/shop'
import { hasAnyPermission } from '@/utils/auth'

const { t } = useI18n()

// Refs
const formRef = ref(null)
const queryFormRef = ref(null)

// Data
const intentionList = ref([])
const dialogOpen = ref(false)
const detailOpen = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const dialogTitle = ref('')
const activeTab = ref('basic')
const detailTab = ref('basic')
const detailData = ref({})
const dateRange = ref(null)

// Dropdown options
const merchantOptions = ref([])
const brandOptions = ref([])
const shopOptions = ref([])

// Intention status options
const intentionStatusOptions = computed(() => [
  { label: t('merchant.intention.statusActive'), value: 'ACTIVE', type: 'success' },
  { label: t('merchant.intention.statusExpired'), value: 'EXPIRED', type: 'info' },
  { label: t('merchant.intention.statusCancelled'), value: 'CANCELLED', type: 'warning' },
  { label: t('merchant.intention.statusConverted'), value: 'CONVERTED', type: 'primary' }
])

// Initial form data
const initFormData = () => ({
  id: null,
  merchantId: null,
  brandId: null,
  assetId: null,
  signCompany: null,
  intentionDate: null,
  expiryDate: null,
  proposedRent: null,
  proposedArea: null,
  rentCalculation: null,
  commissionRate: null,
  guaranteedAmount: null,
  managementFee: null,
  annualIncreaseRate: null,
  rentFreePeriod: null,
  depositAmount: null,
  paymentMethod: null,
  proposedStartDate: null,
  proposedEndDate: null,
  businessPlan: null,
  specialRequirements: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    intentionStatus: null,
    intentionDateStart: null,
    intentionDateEnd: null
  },
  rules: {
    merchantId: [
      { required: true, message: () => t('merchant.intention.merchantRequired'), trigger: 'change' }
    ],
    brandId: [
      { required: true, message: () => t('merchant.intention.brandRequired'), trigger: 'change' }
    ],
    intentionDate: [
      { required: true, message: () => t('merchant.intention.intentionDateRequired'), trigger: 'change' }
    ],
    proposedRent: [
      { required: true, message: () => t('merchant.intention.proposedRentRequired'), trigger: 'blur' }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

// --- Helper functions ---

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

function getIntentionStatusLabel(status) {
  const opt = intentionStatusOptions.value.find(item => item.value === status)
  return opt ? opt.label : status || '-'
}

function getIntentionStatusType(status) {
  const opt = intentionStatusOptions.value.find(item => item.value === status)
  return opt ? opt.type : 'info'
}

function getRentCalcLabel(val) {
  const map = {
    FIXED: t('merchant.intention.rentFixed'),
    COMMISSION: t('merchant.intention.rentCommission'),
    GUARANTEED: t('merchant.intention.rentGuaranteed')
  }
  return map[val] || val || '-'
}

function getPaymentMethodLabel(val) {
  const map = {
    MONTHLY: t('merchant.intention.payMonthly'),
    QUARTERLY: t('merchant.intention.payQuarterly'),
    YEARLY: t('merchant.intention.payYearly')
  }
  return map[val] || val || '-'
}

function getDepositStatusLabel(val) {
  const map = {
    UNPAID: t('merchant.intention.depositUnpaid'),
    PAID: t('merchant.intention.depositPaid'),
    REFUNDED: t('merchant.intention.depositRefunded')
  }
  return map[val] || val || '-'
}

function getDepositStatusType(val) {
  const map = { UNPAID: 'info', PAID: 'success', REFUNDED: 'warning' }
  return map[val] || 'info'
}

// --- Load dropdown options ---

function loadMerchantOptions() {
  getMerchantList().then(res => {
    merchantOptions.value = res.data || []
  }).catch(() => {})
}

function loadBrandOptions() {
  getBrandList().then(res => {
    brandOptions.value = res.data || []
  }).catch(() => {})
}

function loadShopOptions() {
  getShopList().then(res => {
    shopOptions.value = res.data || []
  }).catch(() => {})
}

// --- CRUD operations ---

function getList() {
  loading.value = true
  // Map dateRange to query params
  if (dateRange.value && dateRange.value.length === 2) {
    queryParams.value.intentionDateStart = dateRange.value[0]
    queryParams.value.intentionDateEnd = dateRange.value[1]
  } else {
    queryParams.value.intentionDateStart = null
    queryParams.value.intentionDateEnd = null
  }
  getIntentionPage(queryParams.value).then(response => {
    intentionList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function cancelForm() {
  dialogOpen.value = false
  resetForm()
}

function resetForm() {
  form.value = initFormData()
  activeTab.value = 'basic'
  if (formRef.value) {
    formRef.value.resetFields()
  }
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.intentionStatus = null
  dateRange.value = null
  queryParams.value.intentionDateStart = null
  queryParams.value.intentionDateEnd = null
  queryParams.value.page = 1
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function handleAdd() {
  resetForm()
  dialogOpen.value = true
  dialogTitle.value = t('merchant.intention.addIntention')
}

function handleView(row) {
  const _id = row.id
  getIntentionById(_id).then(response => {
    detailData.value = response.data || {}
    detailTab.value = 'basic'
    detailOpen.value = true
  })
}

function handleUpdate(row) {
  resetForm()
  const _id = row.id
  getIntentionById(_id).then(response => {
    form.value = response.data || {}
    dialogOpen.value = true
    dialogTitle.value = t('merchant.intention.editIntention')
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateIntention(form.value).then(() => {
          ElMessage.success(t('merchant.common.editSuccess'))
          dialogOpen.value = false
          getList()
        })
      } else {
        createIntention(form.value).then(() => {
          ElMessage.success(t('merchant.common.addSuccess'))
          dialogOpen.value = false
          getList()
        })
      }
    }
  })
}

function handleDelete(row) {
  const _id = row.id
  ElMessageBox.confirm(t('merchant.intention.deleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return deleteIntention(_id)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning(t('merchant.common.selectDataFirst'))
    return
  }
  ElMessageBox.confirm(t('merchant.intention.batchDeleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    const promises = ids.value.map(id => deleteIntention(id))
    return Promise.all(promises)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

function handleCommand(command, row) {
  if (command === 'edit') {
    handleUpdate(row)
  } else if (command === 'cancel') {
    ElMessageBox.confirm(t('merchant.intention.cancelConfirm'), t('merchant.intention.cancelTitle'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }).then(() => {
      return cancelIntention(row.id)
    }).then(() => {
      ElMessage.success(t('merchant.common.cancelSuccess'))
      getList()
    }).catch(() => {})
  } else if (command === 'convert') {
    ElMessageBox.confirm(t('merchant.intention.convertConfirm'), t('merchant.intention.convertTitle'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'info'
    }).then(() => {
      return convertToContract(row.id)
    }).then(() => {
      ElMessage.success(t('merchant.intention.convertSuccess'))
      getList()
    }).catch(() => {})
  }
}

// --- Init ---

const route = useRoute()

onMounted(() => {
  getList()
  loadMerchantOptions()
  loadBrandOptions()
  loadShopOptions()

  // If URL has id param (jump from workbench), auto-open detail dialog
  const intentionId = route.query.id
  if (intentionId) {
    getIntentionById(intentionId).then(response => {
      detailData.value = response.data || {}
      detailTab.value = 'basic'
      detailOpen.value = true
    })
  }
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
.dialog-footer {
  text-align: right;
}
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
</style>
