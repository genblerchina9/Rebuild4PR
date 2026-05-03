<template>
  <div class="billing-page page-container">
    <!-- 列表模式 -->
    <div v-if="!showDetail">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.billing.title') }}</h3>
    </div>

    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item :label="t('merchant.billing.contractNo')">
          <el-input
            v-model="queryParams.contractNo"
            :placeholder="t('merchant.billing.searchPlaceholder')"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.billing.merchantName')">
          <el-input
            v-model="queryParams.merchantName"
            :placeholder="t('merchant.billing.searchPlaceholder')"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            :teleported="false"
            style="width: 120px"
          >
            <el-option
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.billing.dateRangeLabel')">
          <el-date-picker
            v-model="queryParams.dateRange"
            type="daterange"
            :start-placeholder="t('common.startDate')"
            :end-placeholder="t('common.endDate')"
            value-format="YYYY-MM-DD"
            style="width: 240px"
            :teleported="false"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="14" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.reset') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 全局汇总卡片 -->
    <el-row :gutter="16" class="summary-cards">
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon total">
            <Icon name="Receipt" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.totalPlan') }}</div>
            <div class="summary-value">{{ formatMoney(summary.totalPlanAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon paid">
            <Icon name="CheckCircle" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.totalPaid') }}</div>
            <div class="summary-value text-success">{{ formatMoney(summary.totalPaidAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon remaining">
            <Icon name="Clock" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.remaining') }}</div>
            <div class="summary-value text-primary">{{ formatMoney(summary.remainingAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon overdue">
            <Icon name="AlertCircle" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.totalOverdue') }}</div>
            <div class="summary-value text-danger">{{ formatMoney(summary.totalOverdueAmount) }}</div>
            <div class="summary-sub" v-if="summary.overdueCount > 0">
              {{ summary.overdueCount }} {{ t('merchant.billing.overdueCount') }}
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 工具栏 -->
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #buttons>
        <el-button type="success" @click="manualGenerateVisible = true">
          <Icon name="FilePlus" :size="14" />
          {{ t('merchant.billing.manualGenerate') }}
        </el-button>
        <el-button type="primary" :loading="refreshingOverdue" @click="handleRefreshOverdue">
          <Icon name="RefreshCcw" :size="14" />
          {{ t('merchant.paymentPlan.refreshOverdue') }}
        </el-button>
      </template>
      <template #tools>
        <el-button circle :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleFullscreen">
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>

    <!-- 账单表格 -->
    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="tableData"
        :export-config="exportConfig"
        :print-config="{}"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
        :row-class-name="getRowClassName"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="billNo" :title="t('merchant.billing.billNo')" min-width="150" align="center">
          <template #default="{ row }">
            <span v-if="row.billNo" class="bill-no">{{ row.billNo }}</span>
            <el-tag v-else type="info" size="small">{{ t('merchant.billing.planTag') }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="contractNo" :title="t('merchant.billing.contractNo')" min-width="140" align="center" />
        <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="120" />
        <vxe-column field="assetName" :title="t('merchant.billing.assetName')" min-width="100" />
        <vxe-column field="periodNum" :title="t('merchant.billing.periodNum')" width="70" align="center" />
        <vxe-column :title="t('merchant.billing.periodRange')" min-width="160">
          <template #default="{ row }">
            <span>{{ row.periodStart }} ~ {{ row.periodEnd }}</span>
          </template>
        </vxe-column>
        <vxe-column field="billDate" :title="t('merchant.paymentPlan.billDate')" width="110" align="center" />
        <vxe-column field="dueDate" :title="t('merchant.billing.dueDate')" width="110" align="center">
          <template #default="{ row }">
            <span :class="{ 'text-danger': isOverdue(row) }">{{ row.dueDate }}</span>
          </template>
        </vxe-column>
        <vxe-column field="planAmount" :title="t('merchant.billing.planAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.planAmount) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="paidAmount" :title="t('merchant.billing.paidAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount text-success">{{ formatMoney(row.paidAmount || 0) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="lateFeeAmount" :title="t('merchant.billing.lateFee')" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.lateFeeAmount > 0" class="amount text-warning">
              {{ formatMoney(row.lateFeeAmount) }}
            </span>
            <span v-else class="amount">-</span>
          </template>
        </vxe-column>
        <vxe-column field="overdueDays" :title="t('merchant.billing.overdueDays')" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.overdueDays > 0" type="danger" size="small">
              {{ row.overdueDays }}{{ t('merchant.paymentPlan.days') }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </vxe-column>
        <vxe-column field="status" :title="t('merchant.billing.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column :title="t('merchant.billing.operation')" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleViewDetail(row)">
                {{ t('merchant.billing.viewDetail') }}
              </el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleMoreCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <!-- 计划记录：生成账单 -->
                    <el-dropdown-item v-if="!row.billNo" command="generateBill">
                      <Icon name="FileText" :size="14" style="margin-right: 6px;" />
                      {{ t('merchant.billing.generateBill') }}
                    </el-dropdown-item>
                    <!-- 正式账单操作 -->
                    <template v-if="row.billNo">
                      <el-dropdown-item v-if="row.status === 'CONFIRMED' || row.status === 'PARTIAL'" command="pay">
                        <Icon name="DollarSign" :size="14" style="margin-right: 6px;" />
                        {{ t('merchant.paymentPlan.registerPay') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="row.status === 'PENDING' || row.status === 'OVERDUE'" command="regenerate">
                        <Icon name="RefreshCw" :size="14" style="margin-right: 6px;" />
                        {{ t('merchant.billing.regenerateBill') }}
                      </el-dropdown-item>
                      <!-- 提交审批按钮：PENDING/OVERDUE 状态可用 -->
                      <el-dropdown-item v-if="row.status === 'PENDING' || row.status === 'OVERDUE'" command="submitApproval">
                        <Icon name="Send" :size="14" style="margin-right: 6px; color: var(--primary);" />
                        {{ t('merchant.billing.submitApproval') }}
                      </el-dropdown-item>
                      <!-- 查看审批进度：REVIEWING 状态可用 -->
                      <el-dropdown-item v-if="row.status === 'REVIEWING'" command="viewApproval">
                        <Icon name="GitBranch" :size="14" style="margin-right: 6px; color: var(--warning);" />
                        {{ t('merchant.billing.viewApprovalProgress') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="row.status === 'OVERDUE'" command="collection" divided>
                        <Icon name="Bell" :size="14" style="margin-right: 6px; color: var(--danger);" />
                        催缴通知
                      </el-dropdown-item>
                    </template>
                    <el-dropdown-item command="print" :divided="!!row.billNo">
                      <Icon name="Printer" :size="14" style="margin-right: 6px;" />
                      {{ t('merchant.billing.printSingle') }}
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
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="handlePageChange"
    />
    </div>

    <!-- 详情模式 -->
    <div v-else class="detail-page">
      <!-- 页面头部 -->
      <div class="detail-header">
        <div class="header-left">
          <el-button @click="handleBackToList">
            <Icon name="ArrowLeft" :size="14" />
            {{ t('common.back') }}
          </el-button>
          <span class="bill-no">{{ detailBill?.billNo || '加载中...' }}</span>
          <el-tag v-if="detailBill?.status" :type="getStatusType(detailBill.status)" size="small">
            {{ getStatusLabel(detailBill.status) }}
          </el-tag>
        </div>
        <div class="header-actions">
          <el-button @click="handleDetailPrint">
            <Icon name="Printer" :size="14" />
            {{ t('merchant.billing.printSingle') }}
          </el-button>
          <el-button v-if="detailShowApprovalBtn" type="primary" @click="detailApprovalDialogVisible = true">
            <Icon name="CheckCircle" :size="14" />
            审批
          </el-button>
          <el-button v-if="detailShowResubmitBtn" type="primary" @click="handleDetailResubmitApproval">
            <Icon name="RefreshCw" :size="14" />
            提交审批
          </el-button>
        </div>
      </div>

      <!-- 基本信息卡片 -->
      <div class="info-card card">
        <div class="card-header">
          <span class="card-title">
            <Icon name="FileText" :size="16" />
            基本信息
          </span>
          <!-- 审批状态 -->
          <div v-if="detailBill?.approvalStatus" class="approval-status-wrapper" v-click-outside="() => detailApprovalPopoverVisible = false">
            <button class="approval-status-btn" :class="{ expanded: detailApprovalPopoverVisible }" @click="detailApprovalPopoverVisible = !detailApprovalPopoverVisible">
              <span class="dot" :class="{ pending: detailBill?.approvalStatus === 'APPROVING' }"></span>
              <span>{{ detailApprovalStatusText }}</span>
              <Icon name="ChevronDown" :size="14" class="arrow" />
            </button>
            <div v-show="detailApprovalPopoverVisible" class="approval-detail-popover">
              <div class="popover-header">审批进度</div>
              <div class="popover-body">
                <div class="progress-steps">
                  <div
                    v-for="(step, index) in detailApprovalSteps"
                    :key="index"
                    class="progress-step"
                    :class="{ completed: step.completed, rejected: step.status === 'REJECTED' }"
                  >
                    <div class="step-icon" :class="step.status">
                      <Icon v-if="step.completed" name="Check" :size="12" />
                      <Icon v-else-if="step.status === 'REJECTED'" name="X" :size="12" />
                      <span v-else>{{ index + 1 }}</span>
                    </div>
                    <div class="step-content">
                      <div class="step-title">{{ step.nodeName }}</div>
                      <div v-if="step.completed && step.approverName" class="step-info">
                        {{ step.approverName }} · {{ step.approveTime }}
                      </div>
                      <div v-if="step.status === 'current'" class="step-info">等待审批...</div>
                      <div v-if="step.comment" class="step-comment">{{ step.comment }}</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="card-body">
          <div class="info-grid">
            <div class="info-col">
              <div class="info-item">
                <span class="info-label">账单编号</span>
                <span class="info-value highlight">{{ detailBill?.billNo || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">合同编号</span>
                <span class="info-value">{{ detailBill?.contractNo || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">商户名称</span>
                <span class="info-value">{{ detailBill?.merchantName || '-' }}</span>
              </div>
            </div>
            <div class="info-col">
              <div class="info-item">
                <span class="info-label">品牌名称</span>
                <span class="info-value">{{ detailBill?.brandName || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">资产位置</span>
                <span class="info-value">{{ detailBill?.assetName || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">期数</span>
                <span class="info-value">{{ detailBill?.periodNum ? `第 ${detailBill.periodNum} 期` : '-' }}</span>
              </div>
            </div>
            <div class="info-col">
              <div class="info-item">
                <span class="info-label">账单日期</span>
                <span class="info-value">{{ detailBill?.billDate || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">到期日期</span>
                <span class="info-value" :class="{ warning: detailIsExpiring || detailIsOverdue }">
                  {{ detailBill?.dueDate || '-' }}
                  <span v-if="detailIsOverdue" class="tag-danger">逾期{{ detailBill.overdueDays }}天</span>
                  <span v-else-if="detailIsExpiring" class="tag-warning">即将到期</span>
                </span>
              </div>
              <div class="info-item">
                <span class="info-label">账单周期</span>
                <span class="info-value">{{ detailBill?.periodStart }} ~ {{ detailBill?.periodEnd }}</span>
              </div>
            </div>
            <div class="info-col">
              <div class="info-item">
                <span class="info-label">费用来源</span>
                <span class="info-value">{{ getFeeSourceLabel(detailBill?.feeSource) }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">账单状态</span>
                <span class="info-value">
                  <el-tag :type="getStatusType(detailBill?.status)" size="small">
                    {{ getStatusLabel(detailBill?.status) }}
                  </el-tag>
                </span>
              </div>
              <div class="info-item">
                <span class="info-label">收费主体</span>
                <span class="info-value">{{ detailBill?.signCompanyName || '-' }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 费用明细 -->
      <div class="fee-section card">
        <div class="card-header">
          <span class="card-title">
            <Icon name="List" :size="16" />
            费用明细
          </span>
          <span class="fee-count">共 {{ detailFeeList.length }} 项 · 滚动查看 ↓</span>
        </div>
        <div class="card-body">
          <div class="fee-table-wrapper">
            <table class="fee-table">
              <thead>
                <tr class="summary-header">
                  <th colspan="7">
                    <div class="summary-row">
                      <div class="summary-main">
                        <span class="summary-label">应收金额</span>
                        <span class="summary-amount">¥ {{ formatMoney(detailBill?.planAmount || 0) }}</span>
                      </div>
                      <div class="summary-sub">
                        <span>已收 <strong class="success">¥ {{ formatMoney(detailBill?.paidAmount || 0) }}</strong></span>
                        <span>滞纳金 <strong>¥ {{ formatMoney(detailBill?.lateFeeAmount || 0) }}</strong></span>
                        <span>欠款 <strong class="danger">¥ {{ formatMoney(detailOutstandingAmount) }}</strong></span>
                      </div>
                    </div>
                  </th>
                </tr>
                <tr>
                  <th class="text-center">编码</th>
                  <th>费用项目</th>
                  <th class="text-center">月份</th>
                  <th class="text-right">应收金额</th>
                  <th class="text-right">已收金额</th>
                  <th class="text-right">未收金额</th>
                  <th>计费标准</th>
                </tr>
              </thead>
              <tbody>
                <template v-for="group in detailFeeGroups" :key="group.name">
                  <tr class="fee-group-header">
                    <td colspan="7">
                      <div class="group-name">
                        <Icon :name="getGroupIcon(group.name)" :size="14" />
                        {{ group.name }}
                        <span class="group-badge">{{ group.items.length }} 项</span>
                      </div>
                    </td>
                  </tr>
                  <tr v-for="fee in group.items" :key="fee.id">
                    <td class="text-center fee-code-cell">{{ fee.feeItemCode || '-' }}</td>
                    <td>{{ fee.feeItemName }}</td>
                    <td class="text-center">{{ fee.yearMonth }}</td>
                    <td class="text-right amount-cell">¥ {{ formatMoney(fee.actualAmount) }}</td>
                    <td class="text-right amount-cell success">¥ {{ formatMoney(fee.paidAmount) }}</td>
                    <td class="text-right amount-cell" :class="{ danger: (fee.actualAmount || 0) - (fee.paidAmount || 0) > 0 }">¥ {{ formatMoney((fee.actualAmount || 0) - (fee.paidAmount || 0)) }}</td>
                    <td class="calc-desc-cell">{{ fee.calcDesc || '-' }}</td>
                  </tr>
                  <tr class="total-row">
                    <td colspan="3"><strong>{{ group.name }}小计</strong></td>
                    <td class="text-right amount-cell"><strong>¥ {{ formatMoney(group.total) }}</strong></td>
                    <td class="text-right amount-cell"><strong>¥ {{ formatMoney(group.paidTotal) }}</strong></td>
                    <td class="text-right amount-cell"><strong>¥ {{ formatMoney(group.total - group.paidTotal) }}</strong></td>
                    <td></td>
                  </tr>
                </template>
                <el-empty v-if="detailFeeList.length === 0" description="暂无费用数据" :image-size="60" />
              </tbody>
            </table>
          </div>

          <div class="remark-section">
            <div class="remark-label">备注信息</div>
            <div class="remark-content" :class="{ empty: !detailBill?.remark }">
              {{ detailBill?.remark || '暂无备注信息' }}
            </div>
          </div>
        </div>
      </div>

      <!-- 底部信息栏 -->
      <div class="detail-footer">
        <div class="footer-info">
          <span><Icon name="Clock" :size="14" /> 创建于 {{ detailBill?.createTime || '-' }}</span>
          <span><Icon name="User" :size="14" /> 创建人：{{ detailBill?.createBy || '-' }}</span>
          <span><Icon name="Edit3" :size="14" /> 最后更新：{{ detailBill?.updateTime || '-' }}</span>
        </div>
      </div>

      <!-- 详情-审批弹窗 -->
      <ApprovalForm
        v-model="detailApprovalDialogVisible"
        :task-id="detailTaskId"
        task-name="账单审批"
        @success="handleDetailApprovalSuccess"
      />

      <!-- 详情-打印预览 -->
      <PrintPreviewDialog
        v-model:visible="detailPrintDialogVisible"
        title="缴费通知单"
      >
        <HiprintRenderer
          v-if="detailPrintDialogVisible && detailBillPrint.hasCustomTemplate.value"
          :template-json="detailBillPrint.customTemplate.value"
          :print-data="detailBillPrintData"
        />
        <BillPrintTemplate
          v-else-if="detailPrintDialogVisible && detailBill"
          :bill="detailBill"
          :fees="detailFeeList"
        />
      </PrintPreviewDialog>
    </div>

    <!-- 收款弹窗 -->
    <PaymentDialog
      v-model:visible="payDialogVisible"
      :plan="currentPlan"
      @success="handlePaySuccess"
    />

    <!-- 手动生成账单对话框 -->
    <ManualBillGenerateDialog
      v-model:visible="manualGenerateVisible"
      @success="handleManualGenerateSuccess"
    />

    <!-- 催缴通知单打印预览 -->
    <PrintPreviewDialog
      v-model:visible="collectionPrintVisible"
      title="催缴通知单"
    >
      <HiprintRenderer
        v-if="collectionPrintVisible && collectionBills.length > 0 && collectionPrint.hasCustomTemplate.value"
        :template-json="collectionPrint.customTemplate.value"
        :print-data="collectionPrintData"
      />
      <CollectionNoticePrintTemplate
        v-else-if="collectionPrintVisible && collectionBills.length > 0"
        :bills="collectionBills"
      />
    </PrintPreviewDialog>

    <!-- 审批进度弹窗 -->
    <el-dialog
      v-model="approvalProgressVisible"
      :title="t('merchant.billing.approvalProgress')"
      width="600px"
      destroy-on-close
    >
      <div v-if="approvalProgressData" class="approval-progress">
        <!-- 流程状态 -->
        <el-steps :active="getApprovalStepActive(approvalProgressData)" finish-status="success" align-center>
          <el-step :title="t('merchant.billing.stepSubmit')" />
          <el-step :title="t('merchant.billing.stepOperationApproval')" />
          <el-step :title="t('merchant.billing.stepFinanceApproval')" />
          <el-step :title="t('merchant.billing.stepComplete')" />
        </el-steps>
        <!-- 审批记录 -->
        <div class="approval-records" v-if="approvalProgressData.approvalRecords?.length">
          <h4>{{ t('merchant.billing.approvalRecords') }}</h4>
          <el-timeline>
            <el-timeline-item
              v-for="record in approvalProgressData.approvalRecords"
              :key="record.id"
              :type="record.action === 'APPROVE' ? 'success' : record.action === 'REJECT' ? 'danger' : 'primary'"
              :timestamp="record.operateTime"
              placement="top"
            >
              <div class="record-item">
                <div class="record-header">
                  <span class="node-name">{{ record.nodeName }}</span>
                  <el-tag :type="record.action === 'APPROVE' ? 'success' : record.action === 'REJECT' ? 'danger' : 'info'" size="small">
                    {{ record.actionName }}
                  </el-tag>
                </div>
                <div class="record-operator">{{ t('merchant.billing.operator') }}: {{ record.operatorName }}</div>
                <div v-if="record.comment" class="record-comment">{{ t('merchant.billing.comment') }}: {{ record.comment }}</div>
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>
        <el-empty v-else :description="t('merchant.billing.noApprovalRecords')" />
      </div>
      <template #footer>
        <el-button @click="approvalProgressVisible = false">{{ t('common.close') }}</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { getFeesByBillId } from '@/api/merchant/contractMonthlyFee'
import { getProcessProgress, getApprovalRecordsByBusiness } from '@/api/workflow/instance'
import { getMyTodoByBusiness } from '@/api/workflow/task'
import ApprovalForm from '@/components/workflow/ApprovalForm.vue'
import PaymentDialog from '../contract/components/dialogs/PaymentDialog.vue'
import ManualBillGenerateDialog from './components/ManualBillGenerateDialog.vue'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import BillPrintTemplate from '@/components/PrintPreview/templates/BillPrintTemplate.vue'
import CollectionNoticePrintTemplate from '@/components/PrintPreview/templates/CollectionNoticePrintTemplate.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 状态
const loading = ref(false)
const refreshingOverdue = ref(false)
const isFullscreen = ref(false)
const showDetail = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const tableHeight = ref(500)

// 查询参数
const queryParams = reactive({
  page: 1,
  size: 20,
  contractNo: '',
  merchantName: '',
  status: '',
  dateRange: null
})

const total = ref(0)
const tableData = ref([])

// 汇总数据
const summary = ref({
  totalPlanAmount: 0,
  totalPaidAmount: 0,
  remainingAmount: 0,
  totalOverdueAmount: 0,
  overdueCount: 0,
  totalLateFee: 0
})

// 收款弹窗
const payDialogVisible = ref(false)
const currentPlan = ref(null)

// 当前操作的账单
const currentBill = ref(null)

// 手动生成对话框
const manualGenerateVisible = ref(false)

// 生成账单 loading
const generatingBillId = ref(null)

// 重新生成/确认 loading
const regeneratingId = ref(null)
const confirmingId = ref(null)

// 状态选项
const statusOptions = computed(() => [
  { label: t('merchant.billing.statusPlan'), value: 'PLAN' },
  { label: t('merchant.billing.statusPending'), value: 'PENDING' },
  { label: t('merchant.billing.statusReviewing'), value: 'REVIEWING' },
  { label: t('merchant.billing.statusConfirmed'), value: 'CONFIRMED' },
  { label: t('merchant.billing.statusPaid'), value: 'PAID' },
  { label: t('merchant.billing.statusPartial'), value: 'PARTIAL' },
  { label: t('merchant.billing.statusOverdue'), value: 'OVERDUE' }
])

// 导出配置
const exportConfig = {
  types: ['csv', 'html'],
  modes: ['current', 'all']
}

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 判断是否逾期
const isOverdue = (row) => {
  return row.status === 'OVERDUE' || (row.dueDate && new Date(row.dueDate) < new Date() && row.status !== 'PAID')
}

// 行样式
const getRowClassName = ({ row }) => {
  const classes = []
  if (row.status === 'OVERDUE') {
    classes.push('overdue-row')
  }
  if (row.status === 'PAID') {
    classes.push('paid-row')
  }
  return classes.join(' ')
}

// 获取状态标签类型
const getStatusType = (status) => {
  const types = {
    PLAN: '',
    PENDING: 'info',
    REVIEWING: 'warning',
    CONFIRMED: 'primary',
    PAID: 'success',
    PARTIAL: 'warning',
    OVERDUE: 'danger'
  }
  return types[status] ?? 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const keyMap = {
    PLAN: 'merchant.billing.statusPlan',
    PENDING: 'merchant.billing.statusPending',
    REVIEWING: 'merchant.billing.statusReviewing',
    CONFIRMED: 'merchant.billing.statusConfirmed',
    PAID: 'merchant.billing.statusPaid',
    PARTIAL: 'merchant.billing.statusPartial',
    OVERDUE: 'merchant.billing.statusOverdue'
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: queryParams.page,
      size: queryParams.size,
      contractNo: queryParams.contractNo || undefined,
      merchantName: queryParams.merchantName || undefined,
      status: queryParams.status || undefined,
      dueDateStart: queryParams.dateRange?.[0] || undefined,
      dueDateEnd: queryParams.dateRange?.[1] || undefined
    }

    const res = await paymentPlanApi.getPlanPage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (error) {
    console.error('Load billing data failed:', error)
  } finally {
    loading.value = false
  }
}

// 加载汇总
const loadSummary = async () => {
  try {
    const res = await paymentPlanApi.getOverdueSummary()
    if (res.code === 200 && res.data) {
      summary.value = {
        totalPlanAmount: res.data.totalPlanAmount || 0,
        totalPaidAmount: res.data.totalPaidAmount || 0,
        remainingAmount: res.data.remainingAmount || 0,
        totalOverdueAmount: res.data.totalOverdueAmount || 0,
        overdueCount: res.data.overdueCount || 0,
        totalLateFee: res.data.totalLateFee || 0
      }
    }
  } catch (error) {
    console.error('Load summary failed:', error)
  }
}

// 搜索
const handleSearch = () => {
  queryParams.page = 1
  loadData()
}

// 重置
const handleReset = () => {
  queryParams.page = 1
  queryParams.size = 20
  queryParams.contractNo = ''
  queryParams.merchantName = ''
  queryParams.status = ''
  queryParams.dateRange = null
  loadData()
}

// 分页
const handlePageChange = () => {
  loadData()
}

// 刷新逾期
const handleRefreshOverdue = async () => {
  refreshingOverdue.value = true
  try {
    const res = await paymentPlanApi.updateOverdueStatus()
    if (res.code === 200) {
      ElMessage.success(t('merchant.paymentPlan.overdueUpdated'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Refresh overdue failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    refreshingOverdue.value = false
  }
}

// 全屏切换
const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500
}

// 收款 - 跳转到收款登记页面
const handlePay = (row) => {
  router.push({
    path: '/payment/register/add',
    query: { billId: String(row.id) }
  })
}

// 收款成功
const handlePaySuccess = () => {
  loadData()
  loadSummary()
}

// 手动生成账单成功
const handleManualGenerateSuccess = () => {
  loadData()
  loadSummary()
}

// 生成账单（从计划记录）
const handleGenerateBill = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.billing.generateBillConfirm'),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  generatingBillId.value = row.id
  try {
    const res = await paymentPlanApi.generateBillFromPlan(row.id)
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.generateBillSuccess'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.billing.generateBillFailed'))
    }
  } catch (error) {
    console.error('Generate bill failed:', error)
    ElMessage.error(t('merchant.billing.generateBillFailed'))
  } finally {
    generatingBillId.value = null
  }
}

// 更多操作分发
const handleMoreCommand = (command, row) => {
  currentBill.value = row
  switch (command) {
    case 'generateBill':
      handleGenerateBill(row)
      break
    case 'pay':
      handlePay(row)
      break
    case 'regenerate':
      handleRegenerateBill(row)
      break
    case 'confirm':
      handleConfirmBill(row)
      break
    case 'submitApproval':
      handleSubmitApproval(row)
      break
    case 'viewApproval':
      handleViewApprovalProgress(row)
      break
    case 'collection':
      handleCollectionNotice(row)
      break
    case 'print':
      handleViewDetail(row)
      nextTick(() => handleDetailPrint())
      break
  }
}

// 重新生成账单
const handleRegenerateBill = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.billing.regenerateConfirm'),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  regeneratingId.value = row.id
  try {
    const res = await paymentPlanApi.regenerateBill(row.id)
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.regenerateSuccess'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.billing.regenerateFailed'))
    }
  } catch (error) {
    console.error('Regenerate bill failed:', error)
    ElMessage.error(t('merchant.billing.regenerateFailed'))
  } finally {
    regeneratingId.value = null
  }
}

// 确认账单
const handleConfirmBill = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.billing.confirmBillTip'),
      t('merchant.billing.confirmBill'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  confirmingId.value = row.id
  try {
    const res = await paymentPlanApi.confirmBill(row.id)
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.confirmBillSuccess'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.billing.confirmBillFailed'))
    }
  } catch (error) {
    console.error('Confirm bill failed:', error)
    ElMessage.error(t('merchant.billing.confirmBillFailed'))
  } finally {
    confirmingId.value = null
  }
}

// ==================== 审批流程 ====================
const submittingApprovalId = ref(null)
const approvalProgressVisible = ref(false)
const approvalProgressData = ref(null)

// 提交账单审批 - 打开详情后操作
const handleSubmitApproval = (row) => {
  handleViewDetail(row)
}

// 查看审批进度
const handleViewApprovalProgress = async (row) => {
  currentBill.value = row
  try {
    const res = await paymentPlanApi.getApprovalProgress(row.id)
    if (res.code === 200 && res.data) {
      approvalProgressData.value = res.data
      approvalProgressVisible.value = true
    } else {
      ElMessage.warning(t('merchant.billing.noApprovalProgress'))
    }
  } catch (error) {
    console.error('Get approval progress failed:', error)
    ElMessage.error(t('common.operationFailed'))
  }
}

// 计算审批步骤激活状态
const getApprovalStepActive = (progressData) => {
  if (!progressData || !progressData.nodeList) return 0
  const nodeList = progressData.nodeList
  for (let i = 0; i < nodeList.length; i++) {
    if (nodeList[i].status === 'CURRENT') {
      // 当前节点：营运审批=1，财务审批=2
      if (nodeList[i].nodeId === 'operation_approve') return 1
      if (nodeList[i].nodeId === 'finance_approve') return 2
    }
  }
  // 检查是否全部完成
  const instance = progressData.processInstance
  if (instance && instance.status === 'COMPLETED') {
    return instance.result === 'APPROVED' ? 4 : 0
  }
  return 0
}

// ==================== 催缴通知 ====================
const collectionPrintVisible = ref(false)
const collectionBills = ref([])
const collectionPrint = usePrintTemplate('COLLECTION_NOTICE')
const collectionPrintData = ref({})

const handleCollectionNotice = async (row) => {
  // 将当前逾期账单作为催缴对象
  collectionBills.value = [row]
  await collectionPrint.loadCustomTemplate()
  if (collectionPrint.hasCustomTemplate.value) {
    collectionPrintData.value = collectionPrint.mapData([row])
  }
  collectionPrintVisible.value = true
}

// ==================== 详情模式 ====================
const detailBill = ref(null)
const detailFeeList = ref([])
const detailTaskId = ref(null)
const detailApprovalSteps = ref([])
const detailApprovalPopoverVisible = ref(false)
const detailApprovalDialogVisible = ref(false)
const detailPrintDialogVisible = ref(false)
const detailBillPrint = usePrintTemplate('BILL')
const detailBillPrintData = ref({})

const detailOutstandingAmount = computed(() => {
  return (detailBill.value?.planAmount || 0) - (detailBill.value?.paidAmount || 0)
})

const detailIsExpiring = computed(() => {
  if (!detailBill.value?.dueDate) return false
  const dueDate = new Date(detailBill.value.dueDate)
  const now = new Date()
  const diffDays = Math.ceil((dueDate - now) / (1000 * 60 * 60 * 24))
  return diffDays > 0 && diffDays <= 3 && detailBill.value?.status !== 'PAID'
})

const detailIsOverdue = computed(() => detailBill.value?.overdueDays > 0)

const detailShowApprovalBtn = computed(() => {
  return detailTaskId.value && detailBill.value?.approvalStatus === 'APPROVING'
})

const detailShowResubmitBtn = computed(() => {
  const isBillStatusValid = detailBill.value?.status === 'PENDING' || detailBill.value?.status === 'OVERDUE'
  const approvalStatus = detailBill.value?.approvalStatus
  const canSubmit = !approvalStatus || approvalStatus === 'REJECTED' || approvalStatus === 'PENDING'
  const isCreator = detailBill.value?.createBy === userStore.username
  const isAdmin = userStore.roles.includes('admin')
  return isBillStatusValid && canSubmit && (isCreator || isAdmin)
})

const detailApprovalStatusText = computed(() => {
  if (!detailBill.value?.approvalStatus) return ''
  const completedCount = detailApprovalSteps.value.filter(s => s.completed).length
  const totalCount = detailApprovalSteps.value.length
  if (detailBill.value.approvalStatus === 'APPROVED') return '审批已通过'
  if (detailBill.value.approvalStatus === 'REJECTED') return '审批已驳回'
  return `${completedCount}/${totalCount} 步骤完成`
})

const categoryMap = {
  '租金': '租金',
  '物业': '物业管理',
  '管理费': '物业管理',
  '水电': '水电空调',
  '空调': '水电空调',
  '取暖': '水电空调',
  '推广': '推广费',
  '广告': '推广费',
  'POS': '其他费用',
  '押金': '保证金',
  '停车': '其他费用',
  '仓库': '其他费用'
}

const getFeeCategory = (name) => {
  for (const [keyword, group] of Object.entries(categoryMap)) {
    if (name.includes(keyword)) return group
  }
  return '其他费用'
}

const detailFeeGroups = computed(() => {
  const groups = {}
  detailFeeList.value.forEach(fee => {
    const groupName = getFeeCategory(fee.feeItemName || '')
    if (!groups[groupName]) {
      groups[groupName] = { name: groupName, items: [], total: 0, paidTotal: 0 }
    }
    groups[groupName].items.push(fee)
    groups[groupName].total += Number(fee.actualAmount || 0)
    groups[groupName].paidTotal += Number(fee.paidAmount || 0)
  })
  return Object.values(groups)
})

const getFeeSourceLabel = (source) => {
  const labels = { CONTRACT: '合同生成', MANUAL: '手工录入', PLAN: '计划生成' }
  return labels[source] || source || '-'
}

const getGroupIcon = (name) => {
  const icons = { '租金': 'Home', '物业管理': 'Building', '推广费': 'Star', '水电空调': 'Zap', '保证金': 'Shield', '其他费用': 'MoreHorizontal' }
  return icons[name] || 'FileText'
}

const handleBackToList = () => {
  showDetail.value = false
  detailBill.value = null
  detailFeeList.value = []
  detailTaskId.value = null
  detailApprovalSteps.value = []
  loadData()
  loadSummary()
}

const handleViewDetail = async (row) => {
  showDetail.value = true
  detailBill.value = null
  detailFeeList.value = []
  detailTaskId.value = null
  detailApprovalSteps.value = []

  try {
    const res = await paymentPlanApi.getById(row.id)
    if (res.code === 200 && res.data) {
      detailBill.value = res.data
      await loadDetailFees(row.id)
      await checkDetailTodoTask(row.id)
      if (res.data.approvalStatus === 'APPROVING' || res.data.approvalStatus === 'APPROVED' || res.data.approvalStatus === 'REJECTED') {
        await loadDetailApprovalProgress()
      }
    } else {
      ElMessage.error('加载账单详情失败')
    }
  } catch (error) {
    console.error('Load bill detail failed:', error)
    ElMessage.error('加载账单详情失败')
  }
}

const loadDetailFees = async (billId) => {
  try {
    const res = await getFeesByBillId(billId)
    if (res.code === 200) {
      detailFeeList.value = res.data || []
    }
  } catch (error) {
    console.error('Load fees failed:', error)
  }
}

const checkDetailTodoTask = async (billId) => {
  try {
    const res = await getMyTodoByBusiness({ businessType: 'BILL', businessId: billId })
    if (res.data) {
      detailTaskId.value = res.data
    }
  } catch (error) {
    console.error('checkTodoTask error:', error)
  }
}

const loadDetailApprovalProgress = async () => {
  try {
    let steps = []
    if (detailBill.value?.approvalInstanceId) {
      const res = await getProcessProgress(detailBill.value.approvalInstanceId)
      if (res.code === 200 && res.data) {
        const nodeList = res.data.nodeList || []
        if (nodeList.length > 0) {
          steps = nodeList.map(node => ({
            nodeId: node.nodeId,
            nodeName: node.nodeName,
            approverName: node.assigneeName || '',
            approveTime: node.completeTime || '',
            comment: node.comment || '',
            status: node.status,
            completed: node.status === 'COMPLETED'
          }))
        }
      }
    } else if (detailBill.value?.id) {
      const res = await getApprovalRecordsByBusiness({ businessType: 'BILL', businessId: detailBill.value.id })
      if (res.code === 200 && res.data && res.data.length > 0) {
        steps = res.data
          .filter(r => r.action && r.action !== 'START')
          .map(record => ({
            nodeId: record.nodeId,
            nodeName: record.nodeName,
            approverName: record.operatorName || '',
            approveTime: record.operateTime || '',
            comment: record.comment || '',
            status: record.action === 'APPROVE' ? 'COMPLETED' : (record.action === 'REJECT' ? 'REJECTED' : 'PENDING'),
            completed: record.action === 'APPROVE'
          }))
      }
    }
    if (steps.length > 0) {
      detailApprovalSteps.value = steps
    }
  } catch (error) {
    console.error('Load approval progress failed:', error)
  }
}

const handleDetailApprovalSuccess = () => {
  if (detailBill.value?.id) {
    handleViewDetail({ id: detailBill.value.id })
  }
}

const handleDetailResubmitApproval = async () => {
  try {
    await ElMessageBox.confirm('确定要提交审批吗？', '提交审批', { type: 'info' })
  } catch { return }

  try {
    const res = await paymentPlanApi.submitBillApproval(detailBill.value.id)
    if (res.code === 200) {
      ElMessage.success('提交审批成功')
      if (detailBill.value?.id) {
        handleViewDetail({ id: detailBill.value.id })
      }
    } else {
      ElMessage.error(res.message || '提交审批失败')
    }
  } catch (error) {
    console.error('Submit approval failed:', error)
    ElMessage.error('提交审批失败')
  }
}

const handleDetailPrint = async () => {
  await detailBillPrint.loadCustomTemplate()
  if (detailBillPrint.hasCustomTemplate.value) {
    detailBillPrintData.value = detailBillPrint.mapData(detailBill.value, detailFeeList.value)
  }
  detailPrintDialogVisible.value = true
}

// v-click-outside directive
const vClickOutside = {
  mounted(el, binding) {
    el._clickOutside = (event) => {
      if (!(el === event.target || el.contains(event.target))) {
        binding.value()
      }
    }
    document.addEventListener('click', el._clickOutside)
  },
  unmounted(el) {
    document.removeEventListener('click', el._clickOutside)
  }
}

// 绑定工具栏
onMounted(async () => {
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })

  // 支持通过 query.id 直接打开详情
  const billId = route.query.id
  if (billId) {
    await handleViewDetail({ id: billId })
  } else {
    loadData()
    loadSummary()
  }
})
</script>

<style lang="scss" scoped>
.billing-page {
  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  .filter-section {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;
  }

  // 汇总卡片
  .summary-cards {
    margin-bottom: 16px;

    .summary-card {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 16px;
      background: var(--bg-card);
      border: 1px solid var(--border-light);
      border-radius: 8px;
      transition: box-shadow 0.2s;

      &:hover {
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      }

      .summary-icon {
        width: 44px;
        height: 44px;
        border-radius: 8px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        &.total {
          background: var(--bg-info-light);
          color: var(--primary);
        }

        &.paid {
          background: var(--bg-success-light);
          color: var(--success);
        }

        &.remaining {
          background: var(--bg-warning-light);
          color: var(--warning);
        }

        &.overdue {
          background: var(--bg-danger-light);
          color: var(--danger);
        }
      }

      .summary-content {
        flex: 1;
        min-width: 0;

        .summary-label {
          font-size: 12px;
          color: var(--text-secondary);
          margin-bottom: 4px;
        }

        .summary-value {
          font-size: 18px;
          font-weight: 600;
          color: var(--text-primary);

          &.text-success {
            color: var(--success);
          }

          &.text-primary {
            color: var(--primary);
          }

          &.text-danger {
            color: var(--danger);
          }
        }

        .summary-sub {
          font-size: 11px;
          color: var(--text-secondary);
          margin-top: 2px;
        }
      }
    }
  }

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;

    .bill-no {
      font-family: monospace;
      font-size: 12px;
    }

    .amount {
      font-weight: 500;
    }

    :deep(.overdue-row) {
      background-color: var(--bg-danger-light) !important;

      td {
        border-color: var(--danger-alpha, rgba(220, 38, 38, 0.2));
      }
    }

    :deep(.paid-row) {
      background-color: var(--bg-success-light) !important;
    }
  }

  .text-danger {
    color: var(--danger);
    font-weight: 500;
  }

  .text-warning {
    color: var(--warning);
    font-weight: 500;
  }

  .text-success {
    color: var(--success);
  }

  .text-muted {
    color: var(--text-secondary);
  }

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }

  .op-more {
    padding: 2px 4px !important;
  }
}

// 审批进度弹窗样式
.approval-progress {
  .el-steps {
    margin-bottom: 24px;
  }

  .approval-records {
    h4 {
      font-size: 14px;
      font-weight: 600;
      margin-bottom: 16px;
      color: var(--text-primary);
    }

    .record-item {
      .record-header {
        display: flex;
        align-items: center;
        gap: 8px;
        margin-bottom: 4px;

        .node-name {
          font-weight: 500;
        }
      }

      .record-operator {
        font-size: 12px;
        color: var(--text-secondary);
      }

      .record-comment {
        font-size: 12px;
        color: var(--text-secondary);
        margin-top: 4px;
        padding: 4px 8px;
        background: var(--bg-card);
        border-radius: 4px;
      }
    }
  }
}
</style>

<!-- 详情视图样式（非 scoped，与 detail.vue 保持一致） -->
<style lang="scss">
.detail-page {
  padding: 0;

  .detail-header {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px 24px;
    margin-bottom: 16px;
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 16px;

      .bill-no {
        font-size: 18px;
        font-weight: 600;
        color: var(--text-primary);
      }
    }

    .header-actions {
      display: flex;
      gap: 10px;
    }
  }

  .card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    overflow: hidden;
    margin-bottom: 16px;
  }

  .info-card {
    overflow: visible;
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 20px;
    background: var(--bg-section);
    border-bottom: 1px solid var(--border-base);

    .card-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 14px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }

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
      width: 64px;
      flex-shrink: 0;
      font-size: 12px;
      color: var(--text-secondary);
    }

    .info-value {
      flex: 1;
      font-size: 13px;
      color: var(--text-primary);
      &.highlight { font-weight: 600; color: var(--primary); }
      &.warning { color: var(--warning); }
    }
  }

  .tag-danger {
    display: inline-block;
    margin-left: 4px;
    padding: 1px 6px;
    font-size: 10px;
    background: rgba(197, 48, 48, 0.1);
    color: var(--danger);
    border-radius: 3px;
  }

  .tag-warning {
    display: inline-block;
    margin-left: 4px;
    padding: 1px 6px;
    font-size: 10px;
    background: rgba(212, 132, 10, 0.1);
    color: var(--warning);
    border-radius: 3px;
  }

  .fee-count {
    font-size: 12px;
    color: var(--text-secondary);
  }

  .fee-table-wrapper {
    max-height: calc(100vh - 380px);
    overflow-y: auto;
  }

  .fee-table {
    width: 100%;
    border-collapse: collapse;
    font-size: 13px;
    border: 1px solid var(--border-light);

    th, td {
      padding: 12px 16px;
      text-align: left;
      border-bottom: 1px solid var(--border-light);
      border-right: 1px solid var(--border-light);
    }

    th:last-child, td:last-child {
      border-right: none;
    }

    th {
      background: var(--bg-section);
      font-weight: 500;
      color: var(--text-secondary);
      font-size: 12px;
      position: sticky;
      top: 0;
      z-index: 1;
    }

    .text-right { text-align: right; }
    .text-center { text-align: center; }
    .amount-cell { font-weight: 500; font-family: var(--font-family-number); &.success { color: var(--success); } &.danger { color: var(--danger); } }
    .calc-desc-cell { font-size: 12px; color: var(--text-secondary); }
    .fee-code-cell { font-size: 11px; color: var(--text-secondary); font-family: var(--font-family-number); }
  }

  .summary-header {
    background: linear-gradient(135deg, var(--primary) 0%, var(--primary-light) 100%);
    th { background: transparent; color: white; font-weight: 600; border-bottom: none; padding: 14px 16px; }
  }

  .summary-row { display: flex; align-items: center; justify-content: space-between; }
  .summary-main { display: flex; align-items: baseline; gap: 8px; }
  .summary-label { font-size: 13px; opacity: 0.85; }
  .summary-amount { font-size: 22px; font-weight: 700; }
  .summary-sub {
    display: flex; align-items: center; gap: 20px; font-size: 12px; font-weight: 400;
    strong { opacity: 1; &.success { color: #7DD3B5; } &.danger { color: #FFB4AB; } }
  }

  .fee-group-header {
    background: var(--bg-section);
    td { font-weight: 600; color: var(--text-primary); font-size: 12px; padding: 8px 16px; }
  }

  .group-name { display: flex; align-items: center; gap: 8px; }
  .group-badge { display: inline-flex; align-items: center; padding: 2px 8px; background: var(--accent); color: white; border-radius: 10px; font-size: 11px; }

  .total-row {
    background: rgba(196, 154, 108, 0.08);
    td { font-weight: 600; color: var(--primary); border-bottom: none; }
  }

  .remark-section { padding: 16px 20px; border-top: 1px solid var(--border-base); }
  .remark-label { font-size: 12px; color: var(--text-secondary); margin-bottom: 8px; }
  .remark-content {
    font-size: 13px; color: var(--text-primary); line-height: 1.6;
    padding: 12px 14px; background: var(--bg-section); border-radius: 6px; min-height: 50px;
    &.empty { color: var(--text-placeholder); font-style: italic; }
  }

  .detail-footer {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 12px 24px;

    .footer-info {
      display: flex;
      align-items: center;
      gap: 24px;
      font-size: 12px;
      color: var(--text-secondary);
      span { display: flex; align-items: center; gap: 6px; }
    }
  }

  /* 审批状态 */
  .approval-status-wrapper { position: relative; }
  .approval-status-btn {
    display: inline-flex; align-items: center; gap: 8px; padding: 6px 14px;
    background: rgba(45, 138, 86, 0.08); border: 1px solid rgba(45, 138, 86, 0.2);
    border-radius: 6px; color: var(--success); cursor: pointer; font-size: 13px; transition: all 0.2s;
    &:hover { background: rgba(45, 138, 86, 0.12); }
    .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--success); }
    .dot.pending { background: var(--warning); animation: blink 1.5s infinite; }
    .arrow { transition: transform 0.3s; }
    &.expanded .arrow { transform: rotate(180deg); }
  }

  @keyframes blink { 0%, 100% { opacity: 1; } 50% { opacity: 0.4; } }

  .approval-detail-popover {
    position: absolute; top: 100%; right: 0; margin-top: 8px;
    width: 360px; max-height: 400px; overflow-y: auto;
    background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px;
    box-shadow: 0 10px 40px rgba(0, 0, 0, 0.15); z-index: 1000;
  }

  .popover-header { padding: 12px 16px; border-bottom: 1px solid var(--border-light); font-size: 13px; font-weight: 600; color: var(--text-primary); }
  .popover-body { padding: 16px; }

  .progress-steps { display: flex; flex-direction: column; }
  .progress-step {
    display: flex; gap: 12px; position: relative;
    &:not(:last-child)::after { content: ''; position: absolute; left: 14px; top: 32px; bottom: 0; width: 2px; background: var(--border-light); }
    &.completed:not(:last-child)::after { background: var(--success); }
    &.rejected:not(:last-child)::after { background: var(--danger); }
  }

  .step-icon {
    width: 30px; height: 30px; border-radius: 50%; display: flex; align-items: center; justify-content: center;
    flex-shrink: 0; font-size: 12px; font-weight: 600;
    &.completed { background: var(--success); color: white; }
    &.current { background: var(--primary); color: white; }
    &.pending { background: var(--border-light); color: var(--text-secondary); }
    &.REJECTED { background: var(--danger); color: white; }
  }

  .step-content { flex: 1; padding-bottom: 16px; }
  .step-title { font-size: 13px; font-weight: 500; color: var(--text-primary); margin-bottom: 2px; }
  .step-info { font-size: 12px; color: var(--text-secondary); }
  .step-comment {
    margin-top: 6px; padding: 8px 10px; background: var(--bg-section); border-radius: 4px;
    font-size: 12px; color: var(--text-primary); border-left: 3px solid var(--success);
  }
  .progress-step.rejected .step-comment { border-left-color: var(--danger); }

  @media (max-width: 1200px) {
    .info-grid { grid-template-columns: repeat(2, 1fr); }
    .info-col:nth-child(2) { border-right: none; }
    .info-col:nth-child(1), .info-col:nth-child(2) { border-bottom: 1px solid var(--border-light); }
  }
}
</style>
