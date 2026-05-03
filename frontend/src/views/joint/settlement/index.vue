<template>
  <div class="settlement-page page-container">
    <!-- ============ 列表视图 ============ -->
    <template v-if="!showDetail">
      <!-- 搜索筛选区 -->
      <div class="filter-section">
        <el-form :inline="true" :model="queryParams" size="default">
          <el-form-item :label="t('joint.settlement.settlementMonth')">
            <el-date-picker
              v-model="queryParams.settlementMonth"
              type="month"
              :placeholder="t('joint.settlement.selectMonth')"
              format="YYYY-MM"
              value-format="YYYY-MM"
              style="width: 150px"
              :teleported="false"
              @change="handleQuery"
            />
          </el-form-item>
          <el-form-item :label="t('joint.settlement.contractNo')">
            <el-input v-model="queryParams.contractNo" :placeholder="t('joint.settlement.contractNo')" clearable style="width: 180px" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item :label="t('joint.settlement.merchantName')">
            <el-input v-model="queryParams.merchantName" :placeholder="t('joint.settlement.merchantName')" clearable style="width: 200px" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item :label="t('joint.settlement.status')">
            <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable :teleported="false" style="width: 150px" @change="handleQuery">
              <el-option :label="t('joint.settlement.statusDraft')" value="DRAFT" />
              <el-option :label="t('joint.settlement.statusConfirmed')" value="CONFIRMED" />
              <el-option :label="t('joint.settlement.statusSettled')" value="SETTLED" />
              <el-option :label="t('joint.settlement.statusPaid')" value="PAID" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery">
              <Icon name="Search" :size="14" />
              {{ t('common.search') }}
            </el-button>
            <el-button @click="resetQuery">
              <Icon name="RefreshCcw" :size="14" />
              {{ t('common.reset') }}
            </el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 工具栏 -->
      <vxe-toolbar ref="toolbarRef" export print custom>
        <template #buttons>
          <el-button type="primary" @click="handleGenerate" v-hasPermi="['joint:settlement:generate']">
            <Icon name="Plus" :size="14" />
            {{ t('joint.settlement.generateMonthly') }}
          </el-button>
        </template>
      </vxe-toolbar>

      <!-- 数据表格 -->
      <div class="table-container" v-loading="loading">
        <vxe-table
          ref="tableRef"
          :data="tableData"
          border
          stripe
          show-overflow="tooltip"
          :height="tableHeight"
        >
          <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
          <vxe-column field="settlementNo" :title="t('joint.settlement.settlementNo')" min-width="160" align="center" />
          <vxe-column field="contractNo" :title="t('joint.settlement.contractNo')" min-width="160" align="center" />
          <vxe-column field="merchantName" :title="t('joint.settlement.merchantName')" min-width="150" />
          <vxe-column field="shopNames" :title="t('joint.settlement.shopNames')" min-width="120">
            <template #default="{ row }">
              {{ row.shopNames || '-' }}
            </template>
          </vxe-column>
          <vxe-column field="salesDeptName" :title="t('joint.contract.salesDept')" min-width="120">
            <template #default="{ row }">
              {{ row.salesDeptName || '-' }}
            </template>
          </vxe-column>
          <vxe-column field="settlementMonth" :title="t('joint.settlement.settlementMonth')" width="100" align="center" />
          <vxe-column field="totalSales" :title="t('joint.settlement.totalSales')" width="120" align="right">
            <template #default="{ row }">
              <span class="amount">{{ formatMoney(row.totalSales) }}</span>
            </template>
          </vxe-column>
          <vxe-column field="appliedRate" :title="t('joint.settlement.appliedRate')" width="100" align="right">
            <template #default="{ row }">
              {{ row.appliedRate ? `${row.appliedRate}%` : '-' }}
            </template>
          </vxe-column>
          <vxe-column field="guaranteeAmount" :title="t('joint.settlement.guaranteeAmount')" width="120" align="right">
            <template #default="{ row }">
              <span class="amount">{{ formatMoney(row.guaranteeAmount) }}</span>
            </template>
          </vxe-column>
          <vxe-column :title="t('joint.settlement.guaranteeMet')" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.guaranteeMet ? 'success' : 'danger'" size="small">
                {{ row.guaranteeMet ? t('joint.settlement.guaranteeMetYes') : t('joint.settlement.guaranteeMetNo') }}
              </el-tag>
            </template>
          </vxe-column>
          <vxe-column field="totalCommission" :title="t('joint.settlement.totalCommission')" width="120" align="right">
            <template #default="{ row }">
              <span class="amount">{{ formatMoney(row.totalCommission) }}</span>
            </template>
          </vxe-column>
          <vxe-column field="payableAmount" :title="t('joint.settlement.payableAmount')" width="120" align="right">
            <template #default="{ row }">
              <span class="amount text-primary">{{ formatMoney(row.payableAmount) }}</span>
            </template>
          </vxe-column>
          <vxe-column field="status" :title="t('joint.settlement.status')" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="getStatusType(row.status).type" size="small">
                {{ getStatusType(row.status).label }}
              </el-tag>
            </template>
          </vxe-column>
          <vxe-column :title="t('common.operation')" width="120" align="center" fixed="right">
            <template #default="{ row }">
              <div class="op-cell">
                <el-button link type="primary" size="small" @click="handleDetail(row)">{{ t('joint.settlement.detail') }}</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleMoreCommand(cmd, row)">
                  <el-button link type="info" size="small" class="op-more">
                    <Icon name="MoreVertical" :size="14" />
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item v-if="row.status === 'DRAFT' && checkPermi(['joint:settlement:confirm'])" command="submitApproval">
                        <Icon name="Send" :size="14" style="margin-right: 6px;" />
                        提交审批
                      </el-dropdown-item>
                      <el-dropdown-item v-if="row.status === 'CONFIRMED' && checkPermi(['joint:settlement:settle'])" command="settle">
                        <Icon name="Calculator" :size="14" style="margin-right: 6px;" />
                        {{ t('joint.settlement.settle') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="row.status === 'SETTLED' && checkPermi(['joint:settlement:pay'])" command="pay">
                        <Icon name="DollarSign" :size="14" style="margin-right: 6px;" />
                        {{ t('joint.settlement.pay') }}
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </vxe-column>
        </vxe-table>
      </div>

      <!-- 分页器 -->
      <vxe-pager
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
        @page-change="getList"
      />

      <!-- 生成结算单对话框 -->
      <el-dialog v-model="generateDialogVisible" :title="t('joint.settlement.generateMonthly')" width="480px">
        <el-form :model="generateForm" label-width="100px">
          <el-form-item :label="t('joint.settlement.settlementMonth')" required>
            <el-date-picker
              v-model="generateForm.yearMonth"
              type="month"
              :placeholder="t('joint.settlement.selectMonth')"
              format="YYYY-MM"
              value-format="YYYY-MM"
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
          <el-form-item :label="t('joint.settlement.selectContract')">
            <el-select
              v-model="generateForm.contractIds"
              multiple
              collapse-tags
              collapse-tags-tooltip
              :placeholder="t('joint.settlement.allContracts')"
              style="width: 100%"
              :teleported="false"
            >
              <el-option
                v-for="c in effectiveContracts"
                :key="c.id"
                :label="c.label"
                :value="c.id"
              />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="generateDialogVisible = false">{{ t('common.cancel') }}</el-button>
          <el-button type="primary" @click="submitGenerate" :loading="generating">{{ t('common.confirm') }}</el-button>
        </template>
      </el-dialog>

      <!-- 支付对话框 -->
      <el-dialog v-model="payDialogVisible" :title="t('joint.settlement.confirmPay')" width="500px">
        <el-form :model="payForm" label-width="100px">
          <el-form-item :label="t('joint.settlement.payableAmount')">
            <span class="amount-highlight-lg">{{ formatMoney(payForm.payableAmount) }}</span>
          </el-form-item>
          <el-form-item :label="t('joint.settlement.paymentVoucher')" required>
            <el-input v-model="payForm.paymentVoucher" type="textarea" :rows="3" :placeholder="t('joint.settlement.paymentVoucherPlaceholder')" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="payDialogVisible = false">{{ t('common.cancel') }}</el-button>
          <el-button type="primary" @click="submitPay" :loading="paying">{{ t('joint.settlement.confirmPay') }}</el-button>
        </template>
      </el-dialog>
    </template>

    <!-- ============ 详情视图 ============ -->
    <div v-else class="detail-view" v-loading="detailLoading">
      <!-- 页面头部 -->
      <div class="detail-page-header">
        <div class="header-left">
          <el-button link @click="handleBack" class="back-btn">
            <Icon name="ArrowLeft" :size="16" />
            {{ t('common.back') }}
          </el-button>
          <span class="bill-no">{{ detailData.settlementNo || '' }}</span>
          <el-tag :type="getStatusType(detailData.status).type" size="small">{{ getStatusType(detailData.status).label }}</el-tag>
        </div>
        <div class="header-actions">
          <el-button @click="handlePrint">
            <Icon name="Printer" :size="14" />
            {{ t('joint.settlement.print') || '打印' }}
          </el-button>
          <el-button v-if="showSubmitApprovalBtn" type="primary" @click="handleSubmitApproval" v-hasPermi="['joint:settlement:confirm']">
            <Icon name="Send" :size="14" />
            提交审批
          </el-button>
          <el-button v-if="showApprovalBtn" type="primary" @click="approvalDialogVisible = true">
            <Icon name="CheckCircle" :size="14" />
            审批
          </el-button>
          <el-button v-if="detailData.status === 'CONFIRMED'" type="success" @click="handleSettleDetail" v-hasPermi="['joint:settlement:settle']">{{ t('joint.settlement.executeSettle') }}</el-button>
          <el-button v-if="detailData.status === 'SETTLED'" type="warning" @click="handlePayDetail" v-hasPermi="['joint:settlement:pay']">{{ t('joint.settlement.confirmPay') }}</el-button>
        </div>
      </div>

      <!-- 基本信息 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="card-title"><Icon name="FileText" :size="16" /> {{ t('joint.settlement.basicInfo') || '基本信息' }}</span>
        </template>
        <div class="info-grid">
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.settlementNo') }}</span>
              <span class="info-value highlight">{{ detailData.settlementNo || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.contractNo') }}</span>
              <span class="info-value">{{ detailData.contractNo || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.merchantName') }}</span>
              <span class="info-value">{{ detailData.merchantName || '-' }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.shopNames') }}</span>
              <span class="info-value">{{ detailData.shopNames || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.contract.salesDept') }}</span>
              <span class="info-value">{{ detailData.salesDeptName || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.contract.brandName') }}</span>
              <span class="info-value">{{ detailData.mainBrand || '-' }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.settlementMonth') }}</span>
              <span class="info-value">{{ detailData.settlementMonth || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.settlementPeriod') }}</span>
              <span class="info-value">{{ detailData.settlementStartDate || '-' }} ~ {{ detailData.settlementEndDate || '' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.contract.settlementModeLabel') }}</span>
              <span class="info-value"><el-tag size="small">{{ getSettlementModeLabel(detailData.settlementMode) }}</el-tag></span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.status') }}</span>
              <span class="info-value"><el-tag :type="getStatusType(detailData.status).type" size="small">{{ getStatusType(detailData.status).label }}</el-tag></span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.createTime') }}</span>
              <span class="info-value">{{ detailData.createTime || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.payTime') }}</span>
              <span class="info-value">{{ detailData.paymentTime || '-' }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 金额汇总 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="card-title"><Icon name="Calculator" :size="16" /> {{ t('joint.settlement.amountSummary') }}</span>
        </template>
        <div class="info-grid">
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.totalSales') }}</span>
              <span class="info-value amount">{{ formatMoney(detailData.totalSales) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.totalGuarantee') }}</span>
              <span class="info-value amount">{{ formatMoney(detailData.guaranteeAmount) }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.totalCommissionAmount') }}</span>
              <span class="info-value amount">{{ formatMoney(detailData.totalCommission) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.deductFeeAmount') }}</span>
              <span class="info-value amount">{{ formatMoney(totalDeductFeeAmount) }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.cashFeeAmount') }}</span>
              <span class="info-value amount">{{ formatMoney(totalCashFeeAmount) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.totalPayable') }}</span>
              <span class="info-value amount highlight">{{ formatMoney(detailData.payableAmount) }}</span>
            </div>
          </div>
          <div class="info-col">
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.merchantInvoiceAmount') }}</span>
              <span class="info-value amount">{{ formatMoney(detailData.invoiceSummary?.merchantInvoiceAmount) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">{{ t('joint.settlement.mallInvoiceAmount') }}</span>
              <span class="info-value amount">{{ formatMoney(detailData.invoiceSummary?.mallInvoiceAmount) }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 商品销售明细 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="card-title"><Icon name="ShoppingCart" :size="16" /> {{ t('joint.settlement.productSalesDetail') }}</span>
        </template>
        <el-table
          v-if="(detailData.items || []).length > 0"
          :data="detailData.items || []"
          border
          size="small"
          show-summary
          :summary-method="getItemSummary"
          max-height="320"
        >
          <el-table-column :label="t('joint.settlement.productCode')" prop="productCode" width="120" show-overflow-tooltip>
            <template #default="{ row }">
              <span :style="row.productCode === '-' ? 'color: var(--text-secondary)' : ''">{{ row.productCode || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.productName')" prop="productName" min-width="140" show-overflow-tooltip />
          <el-table-column :label="t('joint.settlement.salesDept')" prop="salesDept" width="100" show-overflow-tooltip />
          <el-table-column :label="t('joint.settlement.salesQuantity')" prop="salesQuantity" width="70" align="right" />
          <el-table-column :label="t('joint.settlement.salesAmountLabel')" prop="salesAmount" width="110" align="right">
            <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.discountAmount')" prop="discountAmount" width="100" align="right">
            <template #default="{ row }">{{ formatMoney(row.discountAmount) }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.couponAmount')" prop="couponAmount" width="90" align="right">
            <template #default="{ row }">{{ formatMoney(row.couponAmount) }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.commissionRate')" prop="commissionRate" width="80" align="center">
            <template #default="{ row }">{{ row.commissionRate != null ? row.commissionRate + '%' : '-' }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.taxedSettlement')" prop="taxedSettlement" width="120" align="right">
            <template #default="{ row }">{{ formatMoney(row.taxedSettlement) }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.taxRate')" prop="taxRate" width="70" align="center">
            <template #default="{ row }">{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.taxAmount')" prop="taxAmount" width="90" align="right">
            <template #default="{ row }">{{ formatMoney(row.taxAmount) }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.untaxedSettlement')" prop="untaxedSettlement" width="120" align="right">
            <template #default="{ row }">{{ formatMoney(row.untaxedSettlement) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-else :description="t('joint.settlement.noProductData')" :image-size="40" />
      </el-card>

      <!-- 费用明细 -->
      <el-card shadow="never" class="detail-card">
        <template #header>
          <span class="card-title"><Icon name="List" :size="16" /> {{ t('joint.settlement.feeDetail') }}</span>
        </template>
        <el-table
          v-if="(detailData.fees || []).length > 0"
          :data="detailData.fees || []"
          border
          size="small"
          show-summary
          :summary-method="getFeeSummary"
        >
          <el-table-column :label="t('joint.settlement.feeItemName')" prop="feeItemName" min-width="140" show-overflow-tooltip />
          <el-table-column :label="t('joint.settlement.feeAttribute')" prop="feeAttribute" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.feeAttribute === 'COST' ? 'warning' : 'success'" size="small">
                {{ row.feeAttribute === 'COST' ? t('joint.settlement.feeAttributeCost') : t('joint.settlement.feeAttributeFee') }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.collectionMethod')" prop="collectionMethod" width="110" align="center">
            <template #default="{ row }">
              <el-select
                v-model="row.collectionMethod"
                size="small"
                style="width: 80px"
                popper-class="table-inner-popper"
                @change="handleFeeMethodChange(row)"
              >
                <el-option label="账扣" value="DEDUCT" />
                <el-option label="现金" value="CASH" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column prop="feeDescription" :label="t('joint.settlement.adjustRemark')" min-width="140" show-overflow-tooltip>
            <template #default="{ row }">{{ row.feeDescription || '-' }}</template>
          </el-table-column>
          <el-table-column :label="t('joint.settlement.feeAmountLabel')" prop="amount" width="120" align="right">
            <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-else :description="t('joint.settlement.noFeeData')" :image-size="40" />
      </el-card>

      <!-- 清算操作表单 (仅CONFIRMED状态显示) -->
      <el-card v-if="detailData.status === 'CONFIRMED'" shadow="never" class="detail-card">
        <template #header>
          <span class="card-title"><Icon name="Settings" :size="16" /> {{ t('joint.settlement.settleAction') }}</span>
        </template>
        <el-form :model="settleForm" label-width="100px" size="default">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item :label="t('joint.settlement.adjustAmountLabel')">
                <el-input-number v-model="settleForm.adjustmentAmount" :precision="2" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item :label="t('joint.settlement.adjustRemarkLabel')">
                <el-input v-model="settleForm.remark" :placeholder="t('joint.settlement.adjustRemarkPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </el-card>

      <!-- 底部信息栏 -->
      <div class="detail-footer">
        <div class="footer-info">
          <span><Icon name="Clock" :size="14" /> {{ t('common.createTime') }}：{{ detailData.createTime || '-' }}</span>
          <span><Icon name="User" :size="14" /> {{ t('common.creator') }}：{{ detailData.createBy || '-' }}</span>
          <span><Icon name="Edit3" :size="14" /> {{ t('common.lastUpdate') }}：{{ detailData.updateTime || '-' }}</span>
        </div>
      </div>

      <!-- 打印预览 -->
      <PrintPreviewDialog
        v-model:visible="printDialogVisible"
        title="联营结算单"
      >
        <JointSettlementPrintTemplate
          :detail="detailData"
          :items="detailData.items || []"
          :fees="detailData.fees || []"
          :invoice="detailData.invoiceSummary"
        />
      </PrintPreviewDialog>

      <!-- 审批弹窗 -->
      <ApprovalForm
        v-model="approvalDialogVisible"
        :task-id="detailTaskId"
        task-name="联营结算审批"
        @success="handleApprovalSuccess"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import Icon from '@/components/Icon/index.vue'
import {
  getSettlementPage,
  getSettlementDetail,
  generateMonthlySettlement,
  executeSettlement,
  markAsPaid,
  updateFeeCollectionMethod,
  submitSettlementApproval,
  getSettlementApprovalProgress
} from '@/api/joint/settlement'
import { getContractPage } from '@/api/joint/contract'
import { checkPermi } from '@/directives/hasPermi'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import JointSettlementPrintTemplate from '@/components/PrintPreview/templates/JointSettlementPrintTemplate.vue'
import ApprovalForm from '@/components/workflow/ApprovalForm.vue'

const { t } = useI18n()
const userStore = useUserStore()

// ========== 列表相关 ==========
const loading = ref(false)
const total = ref(0)
const tableData = ref([])
const generateDialogVisible = ref(false)
const generating = ref(false)
const payDialogVisible = ref(false)
const paying = ref(false)

const tableRef = ref()
const toolbarRef = ref()
const tableHeight = ref(500)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  settlementMonth: '',
  contractNo: '',
  merchantName: '',
  status: ''
})

const generateForm = reactive({ yearMonth: '', contractIds: [] })
const payForm = reactive({ id: null, payableAmount: 0, paymentVoucher: '' })
const effectiveContracts = ref([])

const loadEffectiveContracts = async () => {
  try {
    const res = await getContractPage({ status: 'EFFECTIVE', pageNum: 1, pageSize: 200 })
    const list = res.data?.list || res.data?.records || []
    effectiveContracts.value = list.map(c => ({
      id: String(c.id),
      label: `${c.contractNo} - ${c.merchantName || ''}`,
      contractNo: c.contractNo,
      merchantName: c.merchantName
    }))
  } catch (e) {
    console.error('Failed to load effective contracts:', e)
  }
}

const getList = async () => {
  loading.value = true
  try {
    const res = await getSettlementPage(queryParams)
    tableData.value = res.data?.list || res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error('获取结算单列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

const resetQuery = () => {
  queryParams.settlementMonth = ''
  queryParams.contractNo = ''
  queryParams.merchantName = ''
  queryParams.status = ''
  handleQuery()
}

const handleGenerate = () => {
  generateForm.yearMonth = ''
  generateForm.contractIds = []
  if (effectiveContracts.value.length === 0) {
    loadEffectiveContracts()
  }
  generateDialogVisible.value = true
}

const submitGenerate = async () => {
  if (!generateForm.yearMonth) {
    ElMessage.warning(t('joint.settlement.monthRequired'))
    return
  }
  generating.value = true
  try {
    const ids = generateForm.contractIds.length > 0 ? generateForm.contractIds : undefined
    await generateMonthlySettlement(generateForm.yearMonth, ids)
    ElMessage.success(t('joint.settlement.generateSuccess') || 'Success')
    generateDialogVisible.value = false
    getList()
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.generateFailed'))
  } finally {
    generating.value = false
  }
}

const handleMoreCommand = (command, row) => {
  switch (command) {
    case 'submitApproval': handleSubmitApprovalFromList(row); break
    case 'settle': handleSettle(row); break
    case 'pay': handlePay(row); break
  }
}

const handleSubmitApprovalFromList = async (row) => {
  try {
    await ElMessageBox.confirm('确定要提交审批吗？', '提交审批', { type: 'info' })
  } catch { return }
  try {
    await submitSettlementApproval(row.id)
    ElMessage.success('提交审批成功')
    getList()
  } catch (error) {
    ElMessage.error(error?.message || '提交审批失败')
  }
}

const handleSettle = async (row) => {
  try {
    await ElMessageBox.confirm(t('joint.settlement.settleHint'), t('joint.settlement.settleTitle'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    })
    await executeSettlement(row.id, { adjustmentAmount: 0, remark: '' })
    ElMessage.success(t('joint.settlement.settleSuccess'))
    getList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || t('joint.settlement.settleFailed'))
    }
  }
}

const handlePay = (row) => {
  payForm.id = row.id
  payForm.payableAmount = row.payableAmount
  payForm.paymentVoucher = ''
  payDialogVisible.value = true
}

const submitPay = async () => {
  if (!payForm.paymentVoucher) {
    ElMessage.warning(t('joint.settlement.paymentVoucherRequired'))
    return
  }
  paying.value = true
  try {
    await markAsPaid(payForm.id, { paymentVoucher: payForm.paymentVoucher })
    ElMessage.success(t('joint.settlement.confirmPaySuccess'))
    payDialogVisible.value = false
    getList()
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.payFailed'))
  } finally {
    paying.value = false
  }
}

// ========== 详情视图相关 ==========
const showDetail = ref(false)
const detailLoading = ref(false)
const detailData = ref({})
const settleForm = reactive({ adjustmentAmount: 0, remark: '' })
const printDialogVisible = ref(false)
const approvalDialogVisible = ref(false)
const detailTaskId = ref(null)
const approvalSteps = ref([])
const approvalPopoverVisible = ref(false)

const totalFeeAmount = computed(() => {
  const fees = detailData.value.fees || []
  return fees.filter(f => f.collectionMethod === 'DEDUCT').reduce((sum, f) => sum + (Number(f.amount) || 0), 0)
})
const totalDeductFeeAmount = totalFeeAmount
const totalCashFeeAmount = computed(() => {
  const fees = detailData.value.fees || []
  return fees.filter(f => f.collectionMethod === 'CASH').reduce((sum, f) => sum + (Number(f.amount) || 0), 0)
})

const handleDetail = async (row) => {
  showDetail.value = true
  detailLoading.value = true
  try {
    const res = await getSettlementDetail(row.id)
    console.log('[SettlementDetail] API response:', res)
    detailData.value = res.data || {}
    settleForm.adjustmentAmount = 0
    settleForm.remark = ''
    loadApprovalProgress()
  } catch (error) {
    console.error('[SettlementDetail] API error:', error)
    ElMessage.error(t('joint.settlement.loadDetailFailed'))
    showDetail.value = false
  } finally {
    detailLoading.value = false
  }
}

const handleBack = () => {
  showDetail.value = false
  getList()
}

// ========== 审批相关 ==========
const showSubmitApprovalBtn = computed(() => {
  const s = detailData.value?.status
  const as = detailData.value?.approvalStatus
  if (s !== 'DRAFT') return false
  return !as || as === 'PENDING' || as === 'REJECTED'
})

const showApprovalBtn = computed(() => {
  return detailData.value?.approvalStatus === 'APPROVING' && detailTaskId.value
})

const loadApprovalProgress = async () => {
  if (!detailData.value?.id) return
  try {
    const res = await getSettlementApprovalProgress(detailData.value.id)
    if (res.data) {
      approvalSteps.value = (res.data.steps || []).map((step, idx) => ({
        ...step,
        status: step.completed ? 'completed' : (idx === (res.data.steps || []).findIndex(s => !s.completed) ? 'current' : 'pending')
      }))
      detailTaskId.value = res.data.currentTaskId || null
    }
  } catch (e) {
    console.warn('加载审批进度失败:', e)
  }
}

const handleSubmitApproval = async () => {
  try {
    await ElMessageBox.confirm('确定要提交审批吗？提交后将进入营运-财务两级审批流程。', '提交审批', { type: 'info' })
  } catch { return }
  try {
    await submitSettlementApproval(detailData.value.id)
    ElMessage.success('提交审批成功')
    if (detailData.value?.id) {
      const res = await getSettlementDetail(detailData.value.id)
      detailData.value = res.data || {}
      loadApprovalProgress()
    }
  } catch (error) {
    ElMessage.error(error?.message || '提交审批失败')
  }
}

const handleApprovalSuccess = () => {
  approvalDialogVisible.value = false
  if (detailData.value?.id) {
    handleDetail({ id: detailData.value.id })
  }
}

const handlePrint = () => {
  printDialogVisible.value = true
}

const handleSettleDetail = async () => {
  try {
    await executeSettlement(detailData.value.id, {
      adjustmentAmount: settleForm.adjustmentAmount,
      remark: settleForm.remark
    })
    ElMessage.success(t('joint.settlement.settleSuccess'))
    const res = await getSettlementDetail(detailData.value.id)
    detailData.value = res.data || {}
    getList()
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.settleFailed'))
  }
}

const handlePayDetail = async () => {
  try {
    await markAsPaid(detailData.value.id, { paymentVoucher: '线下支付' })
    ElMessage.success(t('joint.settlement.confirmPaySuccess'))
    detailData.value.status = 'PAID'
    getList()
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.payFailed'))
  }
}

const handleFeeMethodChange = async (row) => {
  try {
    await updateFeeCollectionMethod(row.id, row.collectionMethod)
    row.affectsPayable = row.collectionMethod === 'DEDUCT'
    // Reload detail to refresh payable amount and invoice summary
    const res = await getSettlementDetail(detailData.value.id)
    detailData.value = res.data || {}
  } catch (error) {
    ElMessage.error(error?.message || '修改失败')
    // Revert on error
    row.collectionMethod = row.collectionMethod === 'DEDUCT' ? 'CASH' : 'DEDUCT'
  }
}

// 合计行
const getItemSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) { sums[index] = t('joint.settlement.total'); return }
    const prop = column.property
    if (['salesAmount', 'discountAmount', 'couponAmount', 'taxedSettlement', 'taxAmount', 'untaxedSettlement'].includes(prop)) {
      const total = data.reduce((prev, item) => { const v = Number(item[prop]); return isNaN(v) ? prev : prev + v }, 0)
      sums[index] = formatMoney(total)
    } else if (prop === 'salesQuantity') {
      const total = data.reduce((prev, item) => { const v = Number(item[prop]); return isNaN(v) ? prev : prev + v }, 0)
      sums[index] = total
    } else {
      sums[index] = ''
    }
  })
  return sums
}

const getFeeSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) { sums[index] = t('joint.settlement.total'); return }
    if (column.property === 'amount') {
      const total = data.reduce((prev, item) => { const v = Number(item.amount); return isNaN(v) ? prev : prev + v }, 0)
      sums[index] = formatMoney(total)
    } else {
      sums[index] = ''
    }
  })
  return sums
}

// ========== 通用工具 ==========
const formatMoney = (value) => {
  if (value === null || value === undefined) return '-'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
}

const getStatusType = (status) => {
  const map = {
    DRAFT: { type: 'info', label: t('joint.settlement.statusDraft') },
    REVIEWING: { type: 'warning', label: '审批中' },
    CONFIRMED: { type: 'warning', label: t('joint.settlement.statusConfirmed') },
    SETTLED: { type: 'success', label: t('joint.settlement.statusSettled') },
    PAID: { type: 'success', label: t('joint.settlement.statusPaid') }
  }
  return map[status] || { type: 'info', label: status || '-' }
}

const getSettlementModeLabel = (mode) => {
  const map = {
    COMMISSION: t('joint.contract.modeCommission'),
    SALES_GUARANTEE: t('joint.contract.modeSalesGuarantee'),
    GROSS_PROFIT_GUARANTEE: t('joint.contract.modeGrossProfit')
  }
  return map[mode] || mode || '-'
}

onMounted(() => {
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
  getList()
})
</script>

<style lang="scss" scoped>
.settlement-page {
  .filter-section {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;
  }

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;

    .amount { font-weight: 500; }
  }

  .text-primary { color: var(--primary); font-weight: 600; }

  .op-cell { display: inline-flex; align-items: center; gap: 2px; }
  .op-more { padding: 2px 4px !important; }
}

// 调整5: CSS变量统一为项目变量
.amount-highlight-lg {
  font-size: 20px;
  color: var(--primary);
  font-weight: bold;
}

// ========== 详情视图样式 ==========
.detail-view {
  min-height: 400px;
}

// 调整1: 详情头部对齐账单的 .detail-header
.detail-page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding: 16px 24px;
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: 8px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 16px;
  }

  .back-btn {
    font-size: 14px;
    font-weight: 500;
    display: flex;
    align-items: center;
    gap: 4px;
  }

  .bill-no {
    font-size: 18px;
    font-weight: 600;
    color: var(--text-primary);
  }

  .header-actions {
    display: flex;
    gap: 10px;
  }
}

// 卡片头部对齐账单的 .card-header
.detail-card {
  margin-bottom: 16px;
  border: 1px solid var(--border-base);
  border-radius: 8px;
  overflow: hidden;

  .card-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  :deep(.el-card__header) {
    padding: 12px 20px;
    background: var(--bg-section);
    border-bottom: 1px solid var(--border-base);
  }

  :deep(.el-card__body) {
    padding: 0;
  }

  // 表头底色对齐
  :deep(.el-table__header th) {
    background: var(--bg-section);
  }
}

// info-grid 对齐账单的基本信息布局
.info-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
}

.info-col {
  padding: 16px 20px;
  border-right: 1px solid var(--border-light);
  &:last-child { border-right: none; }
}

.info-item {
  display: flex;
  align-items: flex-start;
  padding: 6px 0;

  .info-label {
    width: 80px;
    flex-shrink: 0;
    font-size: 12px;
    color: var(--text-secondary);
  }

  .info-value {
    flex: 1;
    font-size: 13px;
    color: var(--text-primary);
    &.highlight { font-weight: 600; color: var(--primary); }
  }
}

// 响应式：窄屏下 info-grid 从4列变2列
@media (max-width: 1200px) {
  .info-grid { grid-template-columns: repeat(2, 1fr); }
  .info-col:nth-child(2) { border-right: none; }
  .info-col:nth-child(1), .info-col:nth-child(2) { border-bottom: 1px solid var(--border-light); }
}

// 底部信息栏（对齐账单的 .detail-footer）
.detail-footer {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: 8px;
  padding: 12px 24px;
  margin-bottom: 16px;

  .footer-info {
    display: flex;
    align-items: center;
    gap: 24px;
    font-size: 12px;
    color: var(--text-secondary);

    span {
      display: flex;
      align-items: center;
      gap: 6px;
    }
  }
}
</style>
