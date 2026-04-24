<template>
  <div class="page-container">

    <!-- ==================== 列表视图 ==================== -->
    <div v-if="!showForm">
      <!-- 统计卡片 -->
      <el-row :gutter="16" class="stat-cards">
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card stat-card--warning">
            <div class="stat-card__content">
              <div class="stat-card__info">
                <div class="stat-card__label">{{ t('operation.sales.statPending') }}</div>
                <div class="stat-card__value">{{ statistics.PENDING || 0 }}</div>
              </div>
              <div class="stat-card__icon">
                <Clock style="width: 32px; height: 32px;" />
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card stat-card--success">
            <div class="stat-card__content">
              <div class="stat-card__info">
                <div class="stat-card__label">{{ t('operation.sales.statApproved') }}</div>
                <div class="stat-card__value">{{ statistics.APPROVED || 0 }}</div>
              </div>
              <div class="stat-card__icon">
                <CheckCircle style="width: 32px; height: 32px;" />
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card stat-card--danger">
            <div class="stat-card__content">
              <div class="stat-card__info">
                <div class="stat-card__label">{{ t('operation.sales.statRejected') }}</div>
                <div class="stat-card__value">{{ statistics.REJECTED || 0 }}</div>
              </div>
              <div class="stat-card__icon">
                <XCircle style="width: 32px; height: 32px;" />
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card stat-card--info">
            <div class="stat-card__content">
              <div class="stat-card__info">
                <div class="stat-card__label">{{ t('operation.sales.statUnreported') }}</div>
                <div class="stat-card__value">{{ statistics.unreported || 0 }}</div>
              </div>
              <div class="stat-card__icon">
                <AlertCircle style="width: 32px; height: 32px;" />
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 业务类型Tab -->
      <el-tabs v-model="activeTab" class="biz-tabs" @tab-change="handleTabChange">
        <el-tab-pane :label="t('operation.sales.tabAll')" name="" />
        <el-tab-pane :label="t('operation.sales.tabRental')" name="RENTAL" />
        <el-tab-pane :label="t('operation.sales.tabJoint')" name="JOINT" />
        <el-tab-pane :label="t('operation.sales.tabSelfOperated')" name="SELF_OPERATED" />
      </el-tabs>

      <!-- 搜索条件 -->
      <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
        <el-form-item :label="queryParams.periodType === 'DAILY' ? t('operation.sales.reportDate') : t('operation.sales.reportMonth')" prop="reportMonth">
          <el-date-picker
            v-model="queryParams.reportMonth"
            :type="queryParams.periodType === 'DAILY' ? 'date' : 'month'"
            :placeholder="queryParams.periodType === 'DAILY' ? (t('common.selectDate') || '请选择日期') : t('operation.sales.reportMonthPlaceholder')"
            :value-format="queryParams.periodType === 'DAILY' ? 'YYYY-MM-DD' : 'YYYY-MM'"
            style="width: 160px"
            @change="handleQuery"
          />
        </el-form-item>
        <el-form-item :label="t('operation.sales.auditStatus')" prop="status">
          <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 130px">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.sales.keyword')" prop="keyword">
          <el-input v-model="queryParams.keyword" :placeholder="t('operation.sales.keywordPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery"><Search class="el-icon--left" />{{ t('common.search') }}</el-button>
          <el-button @click="resetQuery"><RefreshCw class="el-icon--left" />{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>

      <!-- 操作按钮 -->
      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button type="primary" plain @click="handleAdd" v-hasPermi="['operation:sales:add']"><Plus class="el-icon--left" />{{ t('operation.sales.addReport') }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button type="success" plain @click="openImportDialog" v-hasPermi="['operation:sales:import']"><Upload class="el-icon--left" />{{ t('operation.sales.importSales') }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button type="success" plain :disabled="selectedIds.length === 0" @click="handleBatchApprove" v-hasPermi="['operation:sales:audit']"><CheckCircle class="el-icon--left" />{{ t('operation.sales.batchApprove') }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button @click="showSearch = !showSearch">{{ showSearch ? t('operation.renovation.hideSearch') : t('operation.renovation.showSearch') }}</el-button>
        </el-col>
      </el-row>

      <!-- 数据表格 -->
      <el-table v-loading="loading" :data="reportList" border stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" :selectable="row => row.status === 'PENDING'" />
        <el-table-column :label="t('operation.sales.transactionNo')" align="center" prop="transactionNo" min-width="160" />
        <el-table-column :label="t('operation.sales.terminalNo')" align="center" prop="terminalNo" width="100">
          <template #default="scope"><span>{{ scope.row.terminalNo || '-' }}</span></template>
        </el-table-column>
        <el-table-column :label="t('operation.sales.contractNo')" align="center" prop="contractNo" min-width="130" />
        <el-table-column :label="t('operation.sales.merchantName')" align="center" prop="merchantName" min-width="120" />
        <el-table-column :label="t('operation.sales.shopName')" align="center" prop="shopName" min-width="120" />
        <el-table-column :label="t('operation.sales.businessType')" align="center" prop="businessType" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.businessType" :type="getBusinessTypeTagType(scope.row.businessType)" size="small">{{ getBusinessTypeLabel(scope.row.businessType) }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('operation.sales.transactionTime')" align="center" prop="transactionTime" width="170" sortable>
          <template #default="scope">
            <span>{{ formatDateTime(scope.row.transactionTime) || (scope.row.reportDate || scope.row.reportMonth) || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('operation.sales.totalAmount')" align="right" prop="totalAmount" width="140" sortable>
          <template #default="scope">
            <span>{{ formatAmount(scope.row.totalAmount || scope.row.salesAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.status')" align="center" prop="status" width="100" sortable>
          <template #default="scope">
            <el-tag v-if="scope.row.status" :type="getStatusTagType(scope.row.status)" size="small">{{ getStatusLabel(scope.row.status) }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('operation.sales.reportedBy')" align="center" prop="reportedBy" width="100" />
        <el-table-column :label="t('operation.sales.attachments')" align="center" width="90">
          <template #default="scope">
            <el-button v-if="getAttachmentCount(scope.row.attachments) > 0" link type="primary" size="small" @click="viewAttachments(scope.row)">
              <Paperclip :size="14" style="margin-right: 4px;" />{{ getAttachmentCount(scope.row.attachments) }}
            </el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
          <template #default="scope">
            <div class="op-cell">
              <template v-if="scope.row.status === 'PENDING'">
                <el-button link type="primary" size="small" @click="handleEdit(scope.row)" v-hasPermi="['operation:sales:edit']">{{ t('common.edit') }}</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleSalesCommand(cmd, scope.row)">
                  <el-button link type="info" size="small" class="op-more"><Icon name="MoreVertical" :size="14" /></el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item v-if="hasBtnPermission('operation:sales:audit')" command="approve">
                        <Icon name="CheckCircle" :size="14" style="margin-right: 6px; color: var(--el-color-success);" />{{ t('operation.sales.approve') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="hasBtnPermission('operation:sales:audit')" command="reject">
                        <Icon name="XCircle" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />{{ t('operation.sales.reject') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="hasBtnPermission('operation:sales:edit')" command="withdraw">
                        <Icon name="Undo2" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />{{ t('operation.sales.withdraw') }}
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </template>
              <template v-else>
                <el-button link type="primary" size="small" @click="handleViewDetail(scope.row)">{{ t('common.detail') }}</el-button>
              </template>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination v-show="total > 0" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize" :page-sizes="[20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="getList" @current-change="getList" />
      </div>

      <!-- 导入弹窗 -->
      <ImportSalesDialog v-model:visible="importDialogVisible" @success="getList" />
    </div>

    <!-- ==================== 录入/查看页 ==================== -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <div class="header-left">
              <el-button @click="handleBackToList"><ArrowLeft :size="14" style="margin-right: 4px" />{{ t('common.back') }}</el-button>
              <span v-if="form.transactionNo" class="form-page-title">{{ form.transactionNo }}</span>
              <el-tag v-if="form.businessType" :type="getBusinessTypeTagType(form.businessType)" size="small">{{ getBusinessTypeLabel(form.businessType) }}</el-tag>
              <el-tag v-if="viewStatusTag" :type="viewStatusTag.type" size="small">{{ viewStatusTag.label }}</el-tag>
            </div>
            <div class="header-actions" v-if="entryMode !== 'view'">
              <el-button @click="handleBackToList">{{ t('common.cancel') }}</el-button>
              <el-button type="primary" @click="submitForm" :disabled="currentPaymentMismatch">{{ t('common.confirm') }}</el-button>
            </div>
          </div>
        </template>

        <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px" :disabled="entryMode === 'view'" class="sales-entry-form">

          <!-- ===== 3列Grid：表单字段 ===== -->
          <div class="form-top-grid">
            <!-- 行1：合同 / 业务类型 / 商户 -->
            <el-form-item :label="t('operation.sales.contract')" prop="contractId">
              <el-select v-model="form.contractId" :placeholder="t('operation.sales.contractPlaceholder')" style="width: 100%" filterable remote :remote-method="searchContracts" :loading="contractLoading" clearable @change="handleContractChange">
                <el-option v-for="item in contractOptions" :key="item.id" :label="`${item.contractNo} - ${item.merchantName}`" :value="item.id">
                  <div style="display: flex; justify-content: space-between;">
                    <span>{{ item.contractNo }}</span>
                    <span style="color: var(--text-secondary); font-size: 12px;">{{ item.merchantName }}</span>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>
            <el-form-item :label="t('operation.sales.businessType')">
              <el-tag v-if="form.businessType" :type="getBusinessTypeTagType(form.businessType)" size="small">{{ getBusinessTypeLabel(form.businessType) }}</el-tag>
              <span v-else>-</span>
            </el-form-item>
            <el-form-item :label="t('operation.sales.merchant')">
              <span>{{ selectedContract?.merchantName || '-' }}</span>
            </el-form-item>

            <!-- 行2：铺位 / 上报日期 / 金额或交易时间 -->
            <el-form-item :label="t('operation.sales.shop')">
              <span>{{ selectedContract?.assetName || '-' }}</span>
            </el-form-item>
            <el-form-item :label="form.periodType === 'DAILY' ? t('operation.sales.reportDate') : t('operation.sales.reportMonth')" prop="reportDate" v-if="formMode === 'simple'">
              <el-date-picker v-model="form.reportDate" :type="form.periodType === 'DAILY' ? 'date' : 'month'" :placeholder="form.periodType === 'DAILY' ? (t('common.selectDate') || '请选择日期') : t('operation.sales.reportMonthPlaceholder')" :value-format="form.periodType === 'DAILY' ? 'YYYY-MM-DD' : 'YYYY-MM'" style="width: 100%" />
            </el-form-item>
            <el-form-item :label="t('operation.sales.reportDate')" prop="reportDate" v-else>
              <el-date-picker v-model="form.reportDate" type="date" :placeholder="t('common.selectDate') || '请选择日期'" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
            <el-form-item :label="t('operation.sales.salesAmountLabel')" prop="salesAmount" v-if="formMode === 'simple'">
              <el-input-number v-model="form.salesAmount" :precision="2" :min="0" :placeholder="t('operation.sales.salesAmountPlaceholder')" style="width: 100%" controls-position="right" />
            </el-form-item>
            <el-form-item :label="t('operation.sales.transactionTime')" prop="transactionTime" v-else>
              <el-date-picker v-model="form.transactionTime" type="datetime" :placeholder="t('operation.sales.transactionTime')" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>

            <!-- 行3：终端号 / 录入方式 / 切换按钮 -->
            <el-form-item :label="t('operation.sales.terminalNo')">
              <el-input v-model="form.terminalNo" :placeholder="t('operation.sales.terminalNoPlaceholder')" />
            </el-form-item>
            <el-form-item :label="t('operation.sales.periodType')" v-if="formMode === 'simple'">
              <el-radio-group v-model="form.periodType">
                <el-radio-button value="MONTHLY">{{ t('operation.sales.periodTypeMonthly') }}</el-radio-button>
                <el-radio-button value="DAILY">{{ t('operation.sales.periodTypeDaily') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label=" " v-else-if="form.businessType === 'RENTAL'">
              <el-button link type="primary" @click="switchToSimpleMode"><ArrowUp :size="14" style="margin-right: 4px;" />{{ t('operation.sales.backToSimple') }}</el-button>
            </el-form-item>
            <el-form-item v-if="formMode === 'simple' && form.businessType === 'RENTAL'">
              <el-button link type="primary" @click="switchToDetailMode"><ArrowDown :size="14" style="margin-right: 4px;" />{{ t('operation.sales.switchToDetail') }}</el-button>
            </el-form-item>

          </div>

          <!-- ===== 详细模式：商品明细 ===== -->
          <template v-if="formMode === 'detail'">
            <el-divider content-position="left">{{ t('operation.sales.itemSection') }}</el-divider>
            <el-table :data="form.items" border size="small" style="margin-bottom: 12px;">
              <el-table-column :label="t('operation.sales.productName')" min-width="160">
                <template #default="{ row, $index }">
                  <el-select v-model="row.productId" :placeholder="t('operation.sales.itemProductRequired')" filterable @change="(val) => onItemProductChange(val, $index)">
                    <el-option v-for="p in contractProducts" :key="p.id" :label="p.productName" :value="p.id" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column :label="t('operation.sales.skuCode')" width="120">
                <template #default="{ row }"><span>{{ row.skuCode || '-' }}</span></template>
              </el-table-column>
              <el-table-column :label="t('operation.sales.unitPrice')" min-width="140">
                <template #default="{ row }"><el-input v-model="row.unitPrice" type="number" size="small" style="width: 100%;" @input="calcItemSubtotal(row)" /></template>
              </el-table-column>
              <el-table-column :label="t('operation.sales.quantity')" width="100">
                <template #default="{ row }"><el-input-number v-model="row.quantity" :min="1" size="small" controls-position="right" style="width: 100%;" /></template>
              </el-table-column>
              <el-table-column :label="t('operation.sales.discountRate')" min-width="120">
                <template #default="{ row }"><el-input v-model="row.discountRate" type="number" size="small" style="width: 100%;" @input="calcItemSubtotal(row)" /></template>
              </el-table-column>
              <el-table-column :label="t('operation.sales.discountAmountCol')" min-width="130">
                <template #default="{ row }"><el-input v-model="row.discountAmount" type="number" size="small" style="width: 100%;" @input="calcItemSubtotal(row)" /></template>
              </el-table-column>
              <el-table-column :label="t('operation.sales.subtotal')" min-width="130" align="right">
                <template #default="{ row }"><span style="font-weight: 600;">{{ formatAmount(row.subtotal) }}</span></template>
              </el-table-column>
              <el-table-column width="50" align="center">
                <template #default="{ $index }">
                  <el-button link type="danger" size="small" @click="removeItemRow($index)" :disabled="form.items.length <= 1"><Icon name="Trash2" :size="14" /></el-button>
                </template>
              </el-table-column>
            </el-table>
            <div class="item-summary">
              <el-button type="primary" plain size="small" @click="addItemRow"><Plus :size="14" style="margin-right: 4px;" />{{ t('operation.sales.addProductRow') }}</el-button>
              <span class="item-summary-amounts">
                {{ t('operation.sales.originalAmount') }}: {{ formatAmount(itemsOriginalTotal) }} /
                {{ t('operation.sales.discountAmount') }}: {{ formatAmount(itemsDiscountTotal) }} /
                {{ t('operation.sales.totalAmount') }}: <b>{{ formatAmount(itemsSubtotal) }}</b>
              </span>
            </div>
          </template>

          <!-- ===== 支付方式（简化+详细共用） ===== -->
          <template v-if="entryMode !== 'view'">
            <el-divider content-position="left">{{ t('operation.sales.paymentSection') }}</el-divider>
            <el-row :gutter="16">
              <el-col :span="8" v-for="pm in paymentMethods" :key="pm.instrumentCode">
                <el-form-item :label="pm.instrumentName">
                  <el-input-number v-model="paymentMap[pm.instrumentCode]" :precision="2" :min="0" placeholder="0.00" controls-position="right" style="width: 100%;" />
                </el-form-item>
              </el-col>
            </el-row>
            <div class="payment-summary">
              <span :style="{ color: currentPaymentMismatch ? 'var(--el-color-danger)' : 'var(--el-color-success)', fontWeight: 600 }">
                {{ t('operation.sales.paymentTotal') }}: {{ formatAmount(paymentTotal) }}
              </span>
              <span v-if="currentPaymentMismatch" style="color: var(--el-color-danger); margin-left: 12px;">
                ⚠ {{ t('operation.sales.paymentMismatch') }}
              </span>
            </div>

            <!-- 销售小票上传 -->
            <el-divider content-position="left">{{ t('operation.sales.receiptLabel') }}</el-divider>
            <el-upload :action="uploadUrl" :headers="{ Authorization: 'Bearer ' + authToken }" :file-list="form.attachments" list-type="picture-card" :limit="5" :on-success="handleFileUploadSuccess" :on-remove="handleFileRemove" :on-preview="handlePreviewFile">
              <div class="image-placeholder-inner"><Icon name="Upload" :size="24" /><span>{{ t('operation.sales.uploadReceipt') }}</span></div>
            </el-upload>

            <!-- 备注 -->
            <el-divider content-position="left">{{ t('operation.sales.remarkLabel') }}</el-divider>
            <el-form-item :label="t('operation.sales.remarkLabel')" label-width="100px">
              <el-input v-model="form.remark" type="textarea" :rows="3" :placeholder="t('operation.sales.remarkPlaceholder')" />
            </el-form-item>
          </template>

          <!-- ===== 查看模式：商品明细+支付明细 ===== -->
          <template v-if="entryMode === 'view'">
            <template v-if="viewItems.length > 0">
              <el-divider content-position="left">{{ t('operation.sales.itemSection') }}</el-divider>
              <el-table :data="viewItems" border size="small" style="margin-bottom: 12px;">
                <el-table-column :label="t('operation.sales.productName')" prop="productName" min-width="140" />
                <el-table-column :label="t('operation.sales.skuCode')" prop="skuCode" width="110" />
                <el-table-column :label="t('operation.sales.unitPrice')" prop="unitPrice" width="100" align="right">
                  <template #default="{ row }">{{ formatAmount(row.unitPrice) }}</template>
                </el-table-column>
                <el-table-column :label="t('operation.sales.quantity')" prop="quantity" width="70" align="center" />
                <el-table-column :label="t('operation.sales.discountRate')" width="90" align="center">
                  <template #default="{ row }">{{ row.discountRate }}%</template>
                </el-table-column>
                <el-table-column :label="t('operation.sales.discountAmountCol')" prop="discountAmount" width="100" align="right">
                  <template #default="{ row }">{{ formatAmount(row.discountAmount) }}</template>
                </el-table-column>
                <el-table-column :label="t('operation.sales.subtotal')" prop="subtotal" width="110" align="right">
                  <template #default="{ row }"><b>{{ formatAmount(row.subtotal) }}</b></template>
                </el-table-column>
              </el-table>
            </template>

            <template v-if="viewPayments.length > 0">
              <el-divider content-position="left">{{ t('operation.sales.paymentSection') }}</el-divider>
              <el-table :data="viewPayments" border size="small" style="margin-bottom: 12px;">
                <el-table-column :label="t('operation.sales.paymentSection')" prop="paymentMethodName" min-width="150" />
                <el-table-column :label="t('operation.sales.totalAmount')" prop="amount" align="right">
                  <template #default="{ row }">{{ formatAmount(row.amount) }}</template>
                </el-table-column>
              </el-table>
            </template>

            <template v-if="viewData.rejectReason">
              <el-divider content-position="left">驳回原因</el-divider>
              <div style="color: #f56c6c; padding: 8px 0;">{{ viewData.rejectReason }}</div>
            </template>

            <template v-if="viewData.remark">
              <el-divider content-position="left">{{ t('operation.sales.remarkLabel') }}</el-divider>
              <div style="padding: 8px 0; color: var(--text-secondary);">{{ viewData.remark }}</div>
            </template>
          </template>
        </el-form>
      </el-card>
    </div>

    <!-- ==================== 驳回对话框 ==================== -->
    <el-dialog :title="t('operation.sales.rejectTitle')" v-model="rejectOpen" width="460px" append-to-body destroy-on-close>
      <el-form ref="rejectFormRef" :model="rejectForm" :rules="rejectRules" label-width="90px">
        <el-form-item :label="t('operation.sales.rejectReasonLabel')" prop="rejectReason">
          <el-input v-model="rejectForm.rejectReason" type="textarea" :rows="4" :placeholder="t('operation.sales.rejectReasonPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="danger" @click="submitReject">{{ t('operation.sales.reject') }}</el-button>
        <el-button @click="rejectOpen = false">{{ t('common.cancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="OperationSales">
import { ref, reactive, toRefs, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ImportSalesDialog from './components/ImportSalesDialog.vue'
import {
  getSalesReportPage,
  getSalesReportById,
  submitSalesReport,
  updateSalesReport,
  withdrawSalesReport,
  approveSalesReport,
  rejectSalesReport,
  batchApproveSalesReport,
  getSalesReportStatistics,
  getContractProducts,
  getPaymentMethods
} from '@/api/operation/salesReport'
import { getActiveContractList } from '@/api/merchant/contract'
import { getToken } from '@/utils/auth'
import { usePermissionStore } from '@/stores/permission'

const permissionStore = usePermissionStore()
const { hasBtnPermission } = permissionStore

const uploadUrl = '/api/file/upload'
const authToken = computed(() => getToken() || '')

const { t } = useI18n()

// Refs
const formRef = ref(null)
const queryFormRef = ref(null)
const rejectFormRef = ref(null)

// ==================== 列表状态 ====================
const reportList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const selectedIds = ref([])
const activeTab = ref('')
const importDialogVisible = ref(false)

const statistics = ref({ PENDING: 0, APPROVED: 0, REJECTED: 0, unreported: 0 })

// ==================== 表单页状态 ====================
const showForm = ref(false)
const isEditing = ref(false)
const entryMode = ref('')  // 'add' | 'edit' | 'view'
const formMode = ref('simple')  // 'simple' | 'detail'

// ==================== 表单数据 ====================
const contractOptions = ref([])
const contractLoading = ref(false)
const selectedContract = ref(null)
const contractProducts = ref([])
const paymentMethods = ref([])
const paymentMap = ref({})

// 查看模式的数据
const viewData = ref({})
const viewItems = ref([])
const viewPayments = ref([])
const viewAttachmentsList = ref([])

// 驳回
const rejectOpen = ref(false)
const rejectingId = ref(null)
const rejectForm = ref({ rejectReason: '' })

// Status options
const statusOptions = computed(() => [
  { label: t('operation.sales.statusPending'), value: 'PENDING', type: 'warning' },
  { label: t('operation.sales.statusApproved'), value: 'APPROVED', type: 'success' },
  { label: t('operation.sales.statusRejected'), value: 'REJECTED', type: 'danger' }
])

// Form
const initFormData = () => ({
  id: null,
  merchantId: null,
  shopId: null,
  contractId: null,
  businessType: null,
  source: 'MANUAL',
  terminalNo: null,
  periodType: 'DAILY',
  reportDate: null,
  reportMonth: null,
  transactionTime: null,
  salesAmount: null,
  remark: null,
  attachments: [],
  items: [createEmptyItem(1)],
  payments: []
})

function createEmptyItem(rowNo) {
  return {
    productId: null, skuId: null, productName: '', skuCode: '',
    unitPrice: 0, quantity: 1, discountRate: 100,
    discountAmount: 0, subtotal: 0, rowNo: rowNo || 1
  }
}

const data = reactive({
  form: initFormData(),
  queryParams: {
    pageNum: 1, pageSize: 20,
    keyword: null, status: null,
    reportMonth: null, businessType: null
  }
})

const formRules = computed(() => {
  const rules = {
    contractId: [{ required: true, message: t('operation.sales.contractRequired'), trigger: 'change' }]
  }
  if (formMode.value === 'simple') {
    rules.reportDate = [{ required: true, message: t('operation.sales.reportMonthRequired'), trigger: 'change' }]
    rules.salesAmount = [{ required: true, message: t('operation.sales.salesAmountRequired'), trigger: 'blur' }]
  }
  if (formMode.value === 'detail') {
    rules.transactionTime = [{ required: true, message: t('operation.sales.transactionTime'), trigger: 'change' }]
  }
  return rules
})

const rejectRules = computed(() => ({
  rejectReason: [{ required: true, message: t('operation.sales.rejectReasonRequired'), trigger: 'blur' }]
}))

const { queryParams, form } = toRefs(data)

// ==================== Computed ====================

const itemsSubtotal = computed(() => (form.value.items || []).reduce((sum, row) => sum + (row.subtotal || 0), 0))
const itemsOriginalTotal = computed(() => (form.value.items || []).reduce((sum, row) => sum + (row.unitPrice || 0) * (row.quantity || 0), 0))
const itemsDiscountTotal = computed(() => (form.value.items || []).reduce((sum, row) => sum + (row.discountAmount || 0), 0))

const paymentTotal = computed(() => Object.values(paymentMap.value).reduce((sum, v) => sum + (v || 0), 0))
const paymentMismatch = computed(() => {
  if (formMode.value !== 'detail') return false
  if (paymentTotal.value === 0 && itemsSubtotal.value === 0) return false
  return Math.abs(paymentTotal.value - itemsSubtotal.value) > 0.01
})

// 统一支付校验：简化模式比较 salesAmount，详细模式比较 itemsSubtotal
const currentPaymentMismatch = computed(() => {
  if (entryMode.value === 'view') return false
  if (paymentTotal.value === 0) return false  // 没填支付=不校验
  const target = formMode.value === 'detail' ? itemsSubtotal.value : (form.value.salesAmount || 0)
  if (target === 0 && paymentTotal.value === 0) return false
  return Math.abs(paymentTotal.value - target) > 0.01
})

// 查看模式 header 状态 tag
const viewStatusTag = computed(() => {
  if (entryMode.value !== 'view' || !viewData.value.status) return null
  const opt = statusOptions.value.find(item => item.value === viewData.value.status)
  return opt ? { type: opt.type, label: opt.label } : null
})

// ==================== Helpers ====================

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const pad = n => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function formatAmount(amount) {
  if (amount == null) return '-'
  return Number(amount).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function resolveImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return '/api' + url
}

function getStatusLabel(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.label : status || '-'
}

function getStatusTagType(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.type : 'info'
}

function getBusinessTypeLabel(type) {
  const map = {
    RENTAL: t('operation.sales.businessTypeRental'),
    JOINT: t('operation.sales.businessTypeJoint'),
    SELF_OPERATED: t('operation.sales.businessTypeSelfOperated')
  }
  return map[type] || type || '-'
}

function getBusinessTypeTagType(type) {
  const map = { RENTAL: '', JOINT: 'success', SELF_OPERATED: 'warning' }
  return map[type] || 'info'
}

function getAttachmentCount(attachments) {
  if (!attachments) return 0
  try { return JSON.parse(attachments).length } catch { return 0 }
}

function viewAttachments(row) {
  let attachments = []
  try { attachments = JSON.parse(row.attachments || '[]') } catch { attachments = [] }
  if (attachments.length > 0) {
    attachments.forEach((file, index) => {
      setTimeout(() => window.open(file.url, '_blank'), index * 200)
    })
  } else {
    ElMessage.info(t('operation.sales.attachments') || '暂无附件')
  }
}

// ==================== Contract / Product / Payment loading ====================

function searchContracts(keyword) {
  contractLoading.value = true
  getActiveContractList(keyword).then(res => {
    contractOptions.value = res.data || []
  }).catch(() => { contractOptions.value = [] }).finally(() => { contractLoading.value = false })
}

function handleContractChange(contractId) {
  if (!contractId) {
    selectedContract.value = null
    form.value.merchantId = null
    form.value.shopId = null
    form.value.businessType = null
    form.value.terminalNo = null
    formMode.value = 'simple'
    contractProducts.value = []
    return
  }
  const contract = contractOptions.value.find(c => c.id === contractId)
  if (contract) {
    selectedContract.value = contract
    form.value.merchantId = contract.merchantId
    form.value.shopId = contract.assetId

    const cType = contract.contractType
    if (cType === 'JOINT' || cType === 'SELF_OPERATED') {
      form.value.businessType = cType
      form.value.terminalNo = generateDefaultTerminalNo(cType)
      formMode.value = 'detail'
    } else {
      form.value.businessType = 'RENTAL'
      form.value.terminalNo = generateDefaultTerminalNo('RENTAL')
      formMode.value = 'simple'
    }
    loadContractProducts(contractId)
  }
}

function loadContractProducts(contractId) {
  getContractProducts(contractId).then(res => { contractProducts.value = res.data || [] }).catch(() => { contractProducts.value = [] })
}

function loadPaymentMethods() {
  getPaymentMethods().then(res => {
    paymentMethods.value = res.data || []
    const map = {}
    paymentMethods.value.forEach(pm => { map[pm.instrumentCode] = 0 })
    paymentMap.value = map
  }).catch(() => { paymentMethods.value = [] })
}

/** 根据业务类型生成默认终端号 */
function generateDefaultTerminalNo(businessType) {
  const prefixMap = {
    RENTAL: '999',
    JOINT: '888',
    SELF_OPERATED: '777'
  }
  const prefix = prefixMap[businessType] || '000'
  const ts = Date.now().toString().slice(-6)
  return prefix + ts
}

function onItemProductChange(productId, index) {
  const product = contractProducts.value.find(p => p.id === productId)
  if (product) {
    const row = form.value.items[index]
    row.productName = product.productName
    row.skuCode = product.productCode || ''
    row.unitPrice = product.defaultPrice || 0
    calcItemSubtotal(row)
  }
}

function calcItemSubtotal(row) {
  const price = parseFloat(row.unitPrice) || 0
  const qty = parseInt(row.quantity) || 0
  const original = price * qty
  const rate = parseFloat(row.discountRate)
  if (rate != null && !isNaN(rate) && rate < 100) {
    row.discountAmount = Math.round(original * (1 - rate / 100) * 100) / 100
  }
  const disc = parseFloat(row.discountAmount) || 0
  row.subtotal = Math.max(0, original - disc)
}

function addItemRow() {
  form.value.items.push(createEmptyItem(form.value.items.length + 1))
}

function removeItemRow(index) {
  form.value.items.splice(index, 1)
  form.value.items.forEach((row, i) => { row.rowNo = i + 1 })
}

function switchToDetailMode() {
  formMode.value = 'detail'
  if (form.value.salesAmount && form.value.items.length > 0) {
    form.value.items[0].unitPrice = form.value.salesAmount
    form.value.items[0].quantity = 1
    form.value.items[0].discountAmount = 0
    form.value.items[0].discountRate = 100
    form.value.items[0].subtotal = form.value.salesAmount
    if (paymentMethods.value.length > 0) {
      paymentMap.value[paymentMethods.value[0].instrumentCode] = form.value.salesAmount
    }
  }
  if (!form.value.transactionTime) {
    const now = new Date()
    const pad = n => String(n).padStart(2, '0')
    form.value.transactionTime = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
  }
}

function switchToSimpleMode() {
  formMode.value = 'simple'
}

// ==================== File upload ====================

function handleFileUploadSuccess(response, file) {
  if (response.code === 200) {
    form.value.attachments.push({ name: file.name, url: response.data.url })
  }
}

function handleFileRemove(file) {
  const index = form.value.attachments.findIndex(item => item.url === file.response?.data?.url || item.url === file.url)
  if (index > -1) form.value.attachments.splice(index, 1)
}

function handlePreviewFile(file) {
  if (file.url) window.open(file.url, '_blank')
}

// ==================== CRUD ====================

function getList() {
  loading.value = true
  getSalesReportPage(queryParams.value).then(response => {
    reportList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => { loading.value = false })
}

function loadStatistics() {
  getSalesReportStatistics({ reportMonth: queryParams.value.reportMonth }).then(res => { statistics.value = res.data || {} }).catch(() => {})
}

function handleTabChange(name) {
  queryParams.value.businessType = name || null
  queryParams.value.pageNum = 1
  getList()
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
  loadStatistics()
}

function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.status = null
  queryParams.value.reportMonth = null
  queryParams.value.businessType = null
  queryParams.value.pageNum = 1
  activeTab.value = ''
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
  loadStatistics()
}

function handleSelectionChange(selection) {
  selectedIds.value = selection.map(item => item.id)
}

function handleAdd() {
  form.value = initFormData()
  selectedContract.value = null
  contractOptions.value = []
  contractProducts.value = []
  formMode.value = 'simple'
  isEditing.value = true
  entryMode.value = 'add'
  viewItems.value = []
  viewPayments.value = []
  viewAttachmentsList.value = []
  viewData.value = {}
  searchContracts('')
  loadPaymentMethods()
  showForm.value = true
}

function handleEdit(row) {
  const _id = row?.id
  if (!_id) return
  getSalesReportById(_id).then(response => {
    const resData = response.data || {}
    const hasItems = resData.items && resData.items.length > 0
    formMode.value = hasItems ? 'detail' : 'simple'

    form.value = {
      id: resData.id,
      merchantId: resData.merchantId,
      shopId: resData.shopId,
      contractId: resData.contractId,
      businessType: resData.businessType || 'RENTAL',
      source: resData.source || 'MANUAL',
      terminalNo: resData.terminalNo || null,
      periodType: resData.periodType || 'DAILY',
      reportDate: resData.reportDate || resData.reportMonth,
      reportMonth: resData.reportMonth,
      transactionTime: resData.transactionTime,
      salesAmount: resData.totalAmount || resData.salesAmount,
      remark: resData.remark,
      attachments: [],
      items: hasItems ? resData.items.map((item, i) => ({ ...item, rowNo: i + 1 })) : [createEmptyItem(1)],
      payments: []
    }

    selectedContract.value = {
      merchantName: resData.merchantName,
      brandName: resData.brandName,
      assetName: resData.shopName,
      contractType: resData.businessType
    }

    if (resData.contractId) {
      contractOptions.value = [{
        id: resData.contractId, contractNo: resData.contractNo,
        merchantName: resData.merchantName, brandName: resData.brandName,
        assetName: resData.shopName, merchantId: resData.merchantId,
        assetId: resData.shopId, contractType: resData.businessType
      }]
    }

    loadPaymentMethods()
    if (hasItems && resData.payments && resData.payments.length > 0) {
      setTimeout(() => {
        resData.payments.forEach(p => {
          if (p.paymentMethodCode) paymentMap.value[p.paymentMethodCode] = p.amount
        })
      }, 300)
    }
    if (hasItems) loadContractProducts(resData.contractId)

    if (resData.attachments) {
      try { form.value.attachments = JSON.parse(resData.attachments) } catch { form.value.attachments = [] }
    }

    viewItems.value = []
    viewPayments.value = []
    viewAttachmentsList.value = []
    viewData.value = {}
    isEditing.value = true
    entryMode.value = 'edit'
    showForm.value = true
  })
}

function handleViewDetail(row) {
  const _id = row?.id
  if (!_id) return
  getSalesReportById(_id).then(response => {
    const resData = response.data || {}
    viewData.value = resData
    viewItems.value = resData.items || []
    viewPayments.value = resData.payments || []
    try { viewAttachmentsList.value = JSON.parse(resData.attachments || '[]') } catch { viewAttachmentsList.value = [] }

    form.value = {
      id: resData.id, contractId: resData.contractId,
      businessType: resData.businessType,
      transactionNo: resData.transactionNo,
      terminalNo: resData.terminalNo || null,
      periodType: resData.periodType || 'DAILY',
      reportDate: resData.reportDate || resData.reportMonth,
      merchantId: resData.merchantId, shopId: resData.shopId,
      salesAmount: resData.totalAmount || resData.salesAmount,
      remark: resData.remark, attachments: [],
      items: [], payments: []
    }

    selectedContract.value = {
      merchantName: resData.merchantName,
      assetName: resData.shopName,
      contractType: resData.businessType
    }
    contractOptions.value = resData.contractId ? [{
      id: resData.contractId, contractNo: resData.contractNo,
      merchantName: resData.merchantName,
      assetName: resData.shopName, contractType: resData.businessType
    }] : []

    isEditing.value = false
    entryMode.value = 'view'
    formMode.value = 'simple'
    showForm.value = true
  })
}

function handleBackToList() {
  showForm.value = false
  isEditing.value = false
  entryMode.value = ''
  selectedContract.value = null
  viewItems.value = []
  viewPayments.value = []
  viewAttachmentsList.value = []
  viewData.value = {}
  getList()
  loadStatistics()
}

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return

    if (formMode.value === 'detail' && currentPaymentMismatch.value) {
      ElMessage.warning(t('operation.sales.paymentMismatch'))
      return
    }

    const submitData = {
      contractId: form.value.contractId,
      merchantId: form.value.merchantId,
      shopId: form.value.shopId,
      businessType: form.value.businessType || 'RENTAL',
      source: 'MANUAL',
      terminalNo: form.value.terminalNo,
      periodType: form.value.periodType,
      remark: form.value.remark,
      attachments: form.value.attachments && form.value.attachments.length > 0 ? JSON.stringify(form.value.attachments) : null
    }

    if (formMode.value === 'simple') {
      submitData.totalAmount = form.value.salesAmount
      submitData.reportMonth = form.value.periodType === 'DAILY' && form.value.reportDate ? form.value.reportDate.substring(0, 7) : form.value.reportDate
      submitData.reportDate = form.value.periodType === 'DAILY' ? form.value.reportDate : null

      // 组装 payments
      const payments = []
      Object.entries(paymentMap.value).forEach(([code, amount]) => {
        if (amount && amount > 0) {
          const pm = paymentMethods.value.find(p => p.instrumentCode === code)
          payments.push({ paymentMethodCode: code, paymentMethodName: pm ? pm.instrumentName : code, amount })
        }
      })
      // 如果没有手动拆分支付，自动将总金额放入第一个支付方式
      if (payments.length === 0 && form.value.salesAmount > 0 && paymentMethods.value.length > 0) {
        payments.push({
          paymentMethodCode: paymentMethods.value[0].instrumentCode,
          paymentMethodName: paymentMethods.value[0].instrumentName,
          amount: form.value.salesAmount
        })
      }
      submitData.items = []
      submitData.payments = payments
    } else {
      submitData.transactionTime = form.value.transactionTime
      submitData.reportMonth = form.value.transactionTime ? form.value.transactionTime.substring(0, 7) : null
      submitData.reportDate = form.value.transactionTime ? form.value.transactionTime.substring(0, 10) : null

      submitData.items = form.value.items.map((row, i) => ({
        productId: row.productId, skuId: row.skuId,
        productName: row.productName, skuCode: row.skuCode,
        unitPrice: row.unitPrice, quantity: row.quantity,
        discountRate: row.discountRate, discountAmount: row.discountAmount || 0,
        subtotal: row.subtotal, rowNo: i + 1
      }))

      const payments = []
      Object.entries(paymentMap.value).forEach(([code, amount]) => {
        if (amount && amount > 0) {
          const pm = paymentMethods.value.find(p => p.instrumentCode === code)
          payments.push({ paymentMethodCode: code, paymentMethodName: pm ? pm.instrumentName : code, amount })
        }
      })
      submitData.payments = payments
    }

    if (form.value.id != null) {
      submitData.id = form.value.id
      updateSalesReport(submitData).then(() => {
        ElMessage.success(t('operation.sales.updateSuccess'))
        handleBackToList()
      })
    } else {
      submitSalesReport(submitData).then(() => {
        ElMessage.success(t('operation.sales.submitSuccess'))
        handleBackToList()
      })
    }
  })
}

// ==================== Audit ====================

function handleApprove(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.sales.approveConfirm'), t('operation.sales.approveConfirmTitle'), {
    confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'info'
  }).then(() => approveSalesReport(_id)).then(() => {
    ElMessage.success(t('operation.sales.approveSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function handleSalesCommand(cmd, row) {
  if (cmd === 'approve') handleApprove(row)
  else if (cmd === 'reject') handleReject(row)
  else if (cmd === 'withdraw') handleWithdraw(row)
}

function handleReject(row) {
  rejectingId.value = row?.id
  rejectForm.value = { rejectReason: '' }
  rejectOpen.value = true
}

function submitReject() {
  rejectFormRef.value.validate(valid => {
    if (valid) {
      rejectSalesReport(rejectingId.value, rejectForm.value).then(() => {
        ElMessage.success(t('operation.sales.rejectSuccess'))
        rejectOpen.value = false
        getList()
        loadStatistics()
      })
    }
  })
}

function handleWithdraw(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.sales.withdrawConfirm'), t('operation.sales.withdrawConfirmTitle'), {
    confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning'
  }).then(() => withdrawSalesReport(_id)).then(() => {
    ElMessage.success(t('operation.sales.withdrawSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function handleBatchApprove() {
  if (selectedIds.value.length === 0) { ElMessage.warning(t('operation.sales.selectRecords')); return }
  ElMessageBox.confirm(t('operation.sales.batchApproveConfirm', { count: selectedIds.value.length }), t('operation.sales.batchApproveConfirmTitle'), {
    confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'info'
  }).then(() => batchApproveSalesReport({ ids: selectedIds.value })).then(() => {
    ElMessage.success(t('operation.sales.batchApproveSuccess'))
    getList()
    loadStatistics()
  }).catch(() => {})
}

function openImportDialog() { importDialogVisible.value = true }

// ==================== Init ====================

onMounted(() => {
  getList()
  loadStatistics()
})
</script>

<style scoped>
.page-container {
  padding: 0;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

/* 统计卡片 */
.stat-cards {
  margin-bottom: 12px;
}
.stat-card {
  border-radius: 8px;
}
.stat-card__content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-card__info {
  display: flex;
  flex-direction: column;
}
.stat-card__label {
  font-size: 14px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
.stat-card__value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1;
}
.stat-card__icon {
  color: var(--text-placeholder);
}
.stat-card--warning .stat-card__value { color: #e6a23c; }
.stat-card--warning .stat-card__icon { color: #e6a23c; }
.stat-card--success .stat-card__value { color: #67c23a; }
.stat-card--success .stat-card__icon { color: #67c23a; }
.stat-card--danger .stat-card__value { color: #f56c6c; }
.stat-card--danger .stat-card__icon { color: #f56c6c; }
.stat-card--info .stat-card__value { color: var(--text-secondary); }
.stat-card--info .stat-card__icon { color: var(--text-secondary); }

/* 操作列 */
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}

/* Tab */
.biz-tabs {
  margin-bottom: 4px;
}
.biz-tabs :deep(.el-tabs__header) {
  margin-bottom: 8px;
}

/* 录入页 */
.form-page .card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.form-page .header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.form-page .form-page-title {
  font-size: 16px;
  font-weight: 600;
}
.form-page .header-actions {
  display: flex;
  gap: 8px;
}

/* 3列Grid布局 */
.form-top-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0 16px;
  margin-bottom: 8px;
}
/* grid内form-item间距 */
.form-top-grid :deep(.el-form-item) {
  margin-bottom: 12px;
}
.image-placeholder-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--el-text-color-placeholder);
  font-size: 12px;
  gap: 4px;
}

/* 表单grid区域：去掉el-form-item默认margin-bottom */
.form-top-grid :deep(.el-form-item) {
  margin-bottom: 12px;
}
.payment-summary {
  text-align: right;
  margin-bottom: 16px;
  padding: 0 8px;
}
.item-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.item-summary-amounts {
  color: var(--text-secondary);
  font-size: 13px;
}
.form-bottom-row {
  margin-top: 16px;
}

/* 附件预览 */
.attachment-preview-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px 0;
}
</style>
