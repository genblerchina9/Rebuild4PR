<template>
  <div class="intention-workbench">
    <!-- 统计卡片区域 -->
    <div class="statistics-cards">
      <div class="stat-card" @click="handleStatCardClick('pending')">
        <div class="stat-icon stat-icon-warning">
          <Clock :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.pendingFollowUp || 0 }}</div>
          <div class="stat-label">{{ t('merchant.intention.statsPendingFollow') }}</div>
        </div>
      </div>
      <div class="stat-card" @click="handleStatCardClick('confirming')">
        <div class="stat-icon stat-icon-info">
          <HelpCircle :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.confirming || 0 }}</div>
          <div class="stat-label">{{ t('merchant.intention.statsConfirming') }}</div>
        </div>
      </div>
      <div class="stat-card" @click="handleStatCardClick('paid')">
        <div class="stat-icon stat-icon-success">
          <DollarSign :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.depositPaid || 0 }}</div>
          <div class="stat-label">{{ t('merchant.intention.statsDepositPaid') }}</div>
        </div>
      </div>
      <div class="stat-card" @click="handleStatCardClick('ready')">
        <div class="stat-icon stat-icon-primary">
          <CheckCircle :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.readyToLand || 0 }}</div>
          <div class="stat-label">{{ t('merchant.intention.statsReadyToLand') }}</div>
        </div>
      </div>
    </div>

    <!-- 筛选条件区域 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" label-width="80px" class="filter-form">
      <el-form-item :label="t('merchant.intention.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.intention.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
          style="width: 200px"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.intention.filterShop')" prop="assetId">
        <el-select v-model="queryParams.assetId" :placeholder="t('merchant.intention.shopAll')" clearable style="width: 150px" :teleported="false">
          <el-option
            v-for="item in shopOptions"
            :key="item.id"
            :label="item.shopName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.intention.filterBusinessType')" prop="businessTypeId">
        <el-cascader
          v-model="queryParams.businessTypeId"
          :options="businessTypeOptions"
          :props="cascaderProps"
          :placeholder="t('merchant.intention.businessTypeAll')"
          clearable
          style="width: 150px"
          :teleported="false"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.intention.filterBrand')" prop="brandId">
        <el-select v-model="queryParams.brandId" :placeholder="t('merchant.intention.brandAll')" clearable style="width: 150px" :teleported="false">
          <el-option
            v-for="item in brandOptions"
            :key="item.id"
            :label="item.brandName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.intention.statusLabel')" prop="intentionStatus">
        <el-select v-model="queryParams.intentionStatus" :placeholder="t('merchant.intention.filterAllStatus')" clearable style="width: 140px" :teleported="false">
          <el-option
            v-for="item in intentionStatusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <Search class="el-icon--left" :size="16" />{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <RefreshCw class="el-icon--left" :size="16" />{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <div class="toolbar">
      <el-button type="primary" @click="handleAdd" v-hasPermi="['merchant:intention:add']">
        <Plus class="el-icon--left" :size="16" />{{ t('common.add') }}
      </el-button>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="intentionList" border stripe class="intention-table">
      <el-table-column :label="t('merchant.intention.intentionNo')" align="center" prop="intentionNo" min-width="140" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.intention.merchantName')" align="center" prop="merchantName" min-width="120" sortable show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.merchantName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.brandName')" align="center" prop="brandName" min-width="120" sortable show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.brandName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.shopName')" align="center" prop="assetName" min-width="120" sortable show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.assetName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.proposedRent')" align="center" prop="proposedRent" width="110" sortable>
        <template #default="{ row }">
          <span>{{ row.proposedRent != null ? `${row.proposedRent} ${t('common.yuan')}` : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.proposedArea')" align="center" prop="proposedArea" width="100" sortable>
        <template #default="{ row }">
          <span>{{ row.proposedArea != null ? `${row.proposedArea} m²` : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.statusLabel')" align="center" prop="intentionStatus" width="100" sortable>
        <template #default="{ row }">
          <el-tag v-if="row.intentionStatus" :type="getIntentionStatusType(row.intentionStatus)" size="small">
            {{ getIntentionStatusLabel(row.intentionStatus) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.confirmationStatus')" align="center" prop="confirmationStatus" width="110" sortable>
        <template #default="{ row }">
          <el-tag v-if="row.confirmationStatus" :type="getConfirmStatusType(row.confirmationStatus)" size="small">
            {{ getConfirmStatusLabel(row.confirmationStatus) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.intentionDate')" align="center" prop="intentionDate" width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(row)">
              {{ t('common.detail') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleRowCommand(cmd, row)">
              <el-button link type="primary" size="small">
                <MoreVertical :size="16" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="row.intentionStatus === 'ACTIVE'">
                    <Pencil :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="submitConfirm" v-if="row.intentionStatus === 'ACTIVE' && (!row.confirmationStatus || row.confirmationStatus === 'DRAFT' || row.confirmationStatus === 'REJECTED')">
                    <Send :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('merchant.intention.submitConfirm') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="approveConfirm" v-if="row.intentionStatus === 'ACTIVE' && row.confirmationStatus === 'PENDING'">
                    <ThumbsUp :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                    {{ t('merchant.intention.approveConfirm') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="rejectConfirm" v-if="row.intentionStatus === 'ACTIVE' && row.confirmationStatus === 'PENDING'">
                    <ThumbsDown :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('merchant.intention.rejectConfirm') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="createPlacement" v-if="row.confirmationStatus === 'CONFIRMED'">
                    {{ t('merchant.intention.createFormalPlacement') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="cancel" divided v-if="row.intentionStatus === 'ACTIVE'">
                    {{ t('merchant.intention.cancelIntention') }}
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

    <!-- 意向详情抽屉 -->
    <el-drawer
      v-model="detailDrawerVisible"
      :title="t('merchant.intention.detailDrawer')"
      size="60%"
      direction="rtl"
      destroy-on-close
    >
      <template #header>
        <div class="drawer-header">
          <span class="drawer-title">{{ t('merchant.intention.detailDrawer') }}</span>
          <el-button size="small" @click="handlePrintIntention">
            <Printer :size="14" style="margin-right: 4px" />
            {{ t('merchant.intention.printIntention') }}
          </el-button>
        </div>
      </template>
      <div v-loading="detailLoading">
        <!-- 详情 Tab -->
        <el-tabs v-model="detailActiveTab">
          <!-- 基本信息 Tab -->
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

            <!-- 租金条款 -->
            <div class="section-title">{{ t('merchant.intention.tabLeaseTerms') }}</div>
            <el-descriptions :column="2" border>
              <el-descriptions-item :label="t('merchant.intention.proposedRent')">
                {{ detailData.proposedRent != null ? `${detailData.proposedRent} ${t('common.yuan')}` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.proposedArea')">
                {{ detailData.proposedArea != null ? `${detailData.proposedArea} m²` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.rentCalculation')">
                {{ getRentCalcLabel(detailData.rentCalculation) }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.commissionRate')">
                {{ detailData.commissionRate != null ? `${detailData.commissionRate}%` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.managementFee')">
                {{ detailData.managementFee != null ? `${detailData.managementFee} ${t('common.yuan')}` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.annualIncreaseRate')">
                {{ detailData.annualIncreaseRate != null ? `${detailData.annualIncreaseRate}%` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.rentFreePeriod')">
                {{ detailData.rentFreePeriod != null ? `${detailData.rentFreePeriod} ${t('common.month')}` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.depositAmount')">
                {{ detailData.depositAmount != null ? `${detailData.depositAmount} ${t('common.yuan')}` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.proposedStartDate')">{{ detailData.proposedStartDate || '-' }}</el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.proposedEndDate')">{{ detailData.proposedEndDate || '-' }}</el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.businessPlan')" :span="2">{{ detailData.businessPlan || '-' }}</el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.specialReqs')" :span="2">{{ detailData.specialRequirements || '-' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>

          <!-- 洽谈记录 Tab -->
          <el-tab-pane :label="t('merchant.intention.tabNegotiation')" name="negotiation">
            <div class="negotiation-header">
              <h4>{{ t('merchant.intention.negotiationTimeline') }}</h4>
              <el-button type="primary" size="small" @click="handleAddNegotiation">
                <Plus :size="14" style="margin-right: 4px" />{{ t('merchant.intention.addNegotiationRecord') }}
              </el-button>
            </div>
            <el-timeline v-if="negotiationRecords.length > 0" class="negotiation-timeline">
              <el-timeline-item
                v-for="record in negotiationRecords"
                :key="record.id"
                :timestamp="formatDateTime(record.negotiationDate)"
                placement="top"
              >
                <el-card>
                  <div class="negotiation-record">
                    <div class="record-header">
                      <span class="record-method">
                        <el-tag size="small" :type="getNegotiationMethodType(record.negotiationType)">
                          {{ getNegotiationMethodLabel(record.negotiationType) }}
                        </el-tag>
                      </span>
                      <span class="record-negotiator">{{ record.negotiator || '-' }}</span>
                    </div>
                    <div class="record-content">{{ record.negotiationContent || '-' }}</div>
                    <div v-if="record.result" class="record-result">
                      <el-tag size="small" :type="getNegotiationResultType(record.result)">
                        {{ getNegotiationResultLabel(record.result) }}
                      </el-tag>
                    </div>
                  </div>
                </el-card>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else :description="t('merchant.intention.noNegotiationRecord')" />
          </el-tab-pane>

          <!-- 意向确认 Tab -->
          <el-tab-pane :label="t('merchant.intention.tabConfirmation')" name="confirmation">
            <el-descriptions :column="2" border>
              <el-descriptions-item :label="t('merchant.intention.confirmationStatus')">
                <el-tag v-if="detailData.confirmationStatus" :type="getConfirmStatusType(detailData.confirmationStatus)" size="small">
                  {{ getConfirmStatusLabel(detailData.confirmationStatus) }}
                </el-tag>
                <el-tag v-else type="info" size="small">{{ t('merchant.intention.confirmStatusDraft') }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.confirmationDate')">
                {{ detailData.confirmationDate || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.intentionDepositStatus')" :span="2">
                <el-tag v-if="detailData.intentionDepositStatus" :type="getDepositStatusType(detailData.intentionDepositStatus)" size="small">
                  {{ getDepositStatusLabel(detailData.intentionDepositStatus) }}
                </el-tag>
                <span v-else>-</span>
              </el-descriptions-item>
            </el-descriptions>
            <!-- 确认操作按钮 -->
            <div v-if="detailData.intentionStatus === 'ACTIVE'" class="confirm-actions">
              <el-button
                v-if="!detailData.confirmationStatus || detailData.confirmationStatus === 'DRAFT' || detailData.confirmationStatus === 'REJECTED'"
                type="primary"
                @click="handleSubmitConfirm(detailData)"
              >
                <Send :size="14" style="margin-right: 4px" />{{ t('merchant.intention.submitConfirm') }}
              </el-button>
              <el-button
                v-if="detailData.confirmationStatus === 'PENDING'"
                type="success"
                @click="handleApproveConfirm(detailData)"
              >
                <ThumbsUp :size="14" style="margin-right: 4px" />{{ t('merchant.intention.approveConfirm') }}
              </el-button>
              <el-button
                v-if="detailData.confirmationStatus === 'PENDING'"
                type="danger"
                @click="handleRejectConfirm(detailData)"
              >
                <ThumbsDown :size="14" style="margin-right: 4px" />{{ t('merchant.intention.rejectConfirm') }}
              </el-button>
            </div>
          </el-tab-pane>

          <!-- 意向金 Tab -->
          <el-tab-pane :label="t('merchant.intention.tabDeposit')" name="deposit">
            <IntentionDepositPanel v-if="detailData.id" :intention-id="detailData.id" />
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-drawer>

    <!-- 添加洽谈记录弹窗 -->
    <el-dialog
      :title="t('merchant.negotiation.addRecord')"
      v-model="negotiationDialogVisible"
      width="600px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="negotiationFormRef" :model="negotiationForm" :rules="negotiationFormRules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.method')" prop="negotiationType">
              <el-select v-model="negotiationForm.negotiationType" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                <el-option v-for="item in negotiationTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.date')" prop="negotiationDate">
              <el-date-picker
                v-model="negotiationForm.negotiationDate"
                type="datetime"
                :placeholder="t('merchant.negotiation.selectDate')"
                style="width: 100%"
                value-format="YYYY-MM-DDTHH:mm:ss"
                :teleported="false"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.responsible')" prop="negotiator">
              <el-input v-model="negotiationForm.negotiator" :placeholder="t('merchant.negotiation.responsiblePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.result')" prop="result">
              <el-select v-model="negotiationForm.result" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" clearable :teleported="false">
                <el-option v-for="item in negotiationResultOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.successRate')" prop="probability">
              <el-input-number v-model="negotiationForm.probability" :min="0" :max="100" :precision="0" style="width: 100%" /> %
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.negotiation.nextFollowUp')" prop="nextFollowUp">
              <el-date-picker
                v-model="negotiationForm.nextFollowUp"
                type="date"
                :placeholder="t('merchant.negotiation.selectDate')"
                style="width: 100%"
                value-format="YYYY-MM-DD"
                :teleported="false"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.negotiation.content')" prop="negotiationContent">
              <el-input v-model="negotiationForm.negotiationContent" type="textarea" :rows="3" :placeholder="t('merchant.negotiation.contentPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('common.remark')" prop="remark">
              <el-input v-model="negotiationForm.remark" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.remarkPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="negotiationFormLoading" @click="submitNegotiationForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="negotiationDialogVisible = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 添加/编辑意向对话框（统一组件） -->
    <IntentionFormDialog
      v-model="intentionDialogVisible"
      :intention-id="editingIntentionId"
      :shop-list="shopOptions"
      @success="handleIntentionSuccess"
    />

    <!-- 意向打印预览 -->
    <PrintPreviewDialog
      v-model:visible="printPreviewVisible"
      :title="t('merchant.intention.printIntention')"
    >
      <HiprintRenderer
        v-if="printPreviewVisible && intentionPrint.hasCustomTemplate.value"
        :template-json="intentionPrint.customTemplate.value"
        :print-data="intentionPrintData"
      />
      <div v-else-if="printPreviewVisible" style="padding: 20px; color: #e6a23c;">
        {{ t('merchant.intention.noCustomTemplate') }}
      </div>
    </PrintPreviewDialog>
  </div>
</template>

<script setup name="MerchantIntentionWorkbench">
import { ref, reactive, computed, toRefs, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Clock, HelpCircle, DollarSign, CheckCircle, Search, RefreshCw, Plus, MoreVertical, Send, ThumbsUp, ThumbsDown, Printer, Pencil } from 'lucide-vue-next'
import {
  getIntentionPage,
  getIntentionById,
  getIntentionStatistics,
  cancelIntention,
  submitConfirm,
  approveConfirm,
  rejectConfirm
} from '@/api/merchant/intention'
import { getNegotiationsByIntention, createNegotiation } from '@/api/merchant/negotiation'
import { getBrandList } from '@/api/merchant/brand'
import { getShopsWithPolicy } from '@/api/asset/shop'
import { getActiveBusinessTypes } from '@/api/system/businessType'
import IntentionDepositPanel from './components/IntentionDepositPanel.vue'
import IntentionFormDialog from './components/IntentionFormDialog.vue'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'
import { getConfiguredFees } from '@/api/merchant/intentionDeposit'

const { t } = useI18n()

// Refs
const queryFormRef = ref(null)

// Data
const intentionList = ref([])
const intentionDialogVisible = ref(false)
const editingIntentionId = ref(null)
const detailDrawerVisible = ref(false)
const printPreviewVisible = ref(false)
const printFeeItems = ref([])
const intentionPrint = usePrintTemplate('INTENTION')
const intentionPrintData = ref({})
const loading = ref(true)
const detailLoading = ref(false)
const total = ref(0)
const detailActiveTab = ref('basic')
const detailData = ref({})
const negotiationRecords = ref([])
const negotiationDialogVisible = ref(false)
const negotiationFormRef = ref(null)
const negotiationFormLoading = ref(false)
const statistics = ref({
  pendingFollowUp: 0,
  confirming: 0,
  depositPaid: 0,
  readyToLand: 0
})

// Dropdown options (用于筛选和传递给 IntentionFormDialog)
const brandOptions = ref([])
const shopOptions = ref([])
const businessTypeOptions = ref([])

// Intention status options
const intentionStatusOptions = computed(() => [
  { label: t('merchant.intention.statusActive'), value: 'ACTIVE', type: 'success' },
  { label: t('merchant.intention.statusExpired'), value: 'EXPIRED', type: 'info' },
  { label: t('merchant.intention.statusCancelled'), value: 'CANCELLED', type: 'warning' },
  { label: t('merchant.intention.statusConverted'), value: 'CONVERTED', type: 'primary' }
])

// Negotiation type options
const negotiationTypeOptions = computed(() => [
  { label: t('merchant.negotiation.methodVisit'), value: 'VISIT' },
  { label: t('merchant.negotiation.methodPhone'), value: 'PHONE' },
  { label: t('merchant.negotiation.methodOnline'), value: 'ONLINE' }
])

// Negotiation result options
const negotiationResultOptions = computed(() => [
  { label: t('merchant.negotiation.resultContinue'), value: 'CONTINUE' },
  { label: t('merchant.negotiation.resultNegotiating'), value: 'NEGOTIATE' },
  { label: t('merchant.negotiation.resultSigned'), value: 'SIGN' },
  { label: t('merchant.negotiation.resultTerminated'), value: 'TERMINATE' }
])

// Negotiation form data
const negotiationForm = ref({
  intentionId: null,
  merchantId: null,
  negotiationType: null,
  negotiationDate: null,
  negotiator: null,
  negotiationContent: null,
  result: null,
  probability: null,
  nextFollowUp: null,
  remark: null
})

// Negotiation form rules
const negotiationFormRules = computed(() => ({
  negotiationType: [
    { required: true, message: t('merchant.negotiation.methodRequired'), trigger: 'change' }
  ],
  negotiationDate: [
    { required: true, message: t('merchant.negotiation.dateRequired'), trigger: 'change' }
  ],
  negotiationContent: [
    { required: true, message: t('merchant.negotiation.contentRequired'), trigger: 'blur' }
  ]
}))

// Cascader props for business type
const cascaderProps = {
  value: 'id',
  label: 'typeName',
  children: 'children',
  emitPath: false,
  checkStrictly: true
}

const data = reactive({
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    intentionStatus: null,
    confirmationStatus: null,
    assetId: null,
    brandId: null,
    businessTypeId: null
  }
})

const { queryParams } = toRefs(data)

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

function getConfirmStatusLabel(val) {
  const map = {
    DRAFT: t('merchant.intention.confirmStatusDraft'),
    PENDING: t('merchant.intention.confirmStatusPending'),
    CONFIRMED: t('merchant.intention.confirmStatusConfirmed'),
    REJECTED: t('merchant.intention.confirmStatusRejected'),
    VOIDED: t('merchant.intention.confirmStatusVoided')
  }
  return map[val] || val || '-'
}

function getConfirmStatusType(val) {
  const map = { DRAFT: 'info', PENDING: 'warning', CONFIRMED: 'success', REJECTED: 'danger', VOIDED: 'info' }
  return map[val] || 'info'
}

function getDepositStatusLabel(val) {
  const map = {
    UNPAID: t('merchant.intention.feeNotPaid'),
    PAID: t('merchant.intention.feePaid'),
    REFUNDED: t('merchant.intention.feeRefunded')
  }
  return map[val] || val || '-'
}

function getDepositStatusType(val) {
  const map = { UNPAID: 'info', PAID: 'success', REFUNDED: 'warning' }
  return map[val] || 'info'
}

// Negotiation helper functions
function getNegotiationMethodLabel(val) {
  const map = {
    VISIT: t('merchant.negotiation.methodVisit'),
    PHONE: t('merchant.negotiation.methodPhone'),
    ONLINE: t('merchant.negotiation.methodOnline')
  }
  return map[val] || val || '-'
}

function getNegotiationMethodType(val) {
  const map = { VISIT: 'success', PHONE: 'warning', ONLINE: 'info' }
  return map[val] || 'info'
}

function getNegotiationResultLabel(val) {
  const map = {
    CONTINUE: t('merchant.negotiation.resultContinue'),
    NEGOTIATE: t('merchant.negotiation.resultNegotiating'),
    SIGN: t('merchant.negotiation.resultSigned'),
    TERMINATE: t('merchant.negotiation.resultTerminated')
  }
  return map[val] || val || '-'
}

function getNegotiationResultType(val) {
  const map = { CONTINUE: 'warning', NEGOTIATE: '', SIGN: 'success', TERMINATE: 'danger' }
  return map[val] || 'info'
}

// --- Load dropdown options ---

function loadBrandOptions() {
  getBrandList().then(res => {
    brandOptions.value = res.data || []
  }).catch(() => {})
}

function loadShopOptions() {
  getShopsWithPolicy().then(res => {
    shopOptions.value = res.data || []
  }).catch(() => {
    // 如果获取有政策的铺位失败，回退到获取所有铺位
    shopOptions.value = []
  })
}

function loadBusinessTypeOptions() {
  getActiveBusinessTypes().then(res => {
    // Convert flat list to tree structure
    const list = res.data || []
    const buildTree = (items, parentId = null) => {
      return items
        .filter(item => item.parentId === parentId)
        .map(item => ({
          ...item,
          children: buildTree(items, item.id)
        }))
    }
    businessTypeOptions.value = buildTree(list)
  }).catch(() => {})
}

// --- Load statistics ---

function loadStatistics() {
  getIntentionStatistics().then(res => {
    statistics.value = res.data || {
      pendingFollowUp: 0,
      confirming: 0,
      depositPaid: 0,
      readyToLand: 0
    }
  }).catch(() => {})
}

// --- CRUD operations ---

function getList() {
  loading.value = true
  getIntentionPage(queryParams.value).then(response => {
    intentionList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value = {
    page: 1,
    size: 10,
    keyword: null,
    intentionStatus: null,
    assetId: null,
    brandId: null,
    businessTypeId: null
  }
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
}

function handleAdd() {
  editingIntentionId.value = null
  intentionDialogVisible.value = true
}

function handleEdit(row) {
  editingIntentionId.value = row.id
  intentionDialogVisible.value = true
}

function handleIntentionSuccess() {
  getList()
  loadStatistics()
}

function handleView(row) {
  const _id = row.id
  detailLoading.value = true
  detailDrawerVisible.value = true
  detailActiveTab.value = 'basic'

  getIntentionById(_id).then(response => {
    detailData.value = response.data || {}
    // Load negotiation records for this intention
    loadNegotiationRecords(_id)
  }).finally(() => {
    detailLoading.value = false
  })
}

function loadNegotiationRecords(intentionId) {
  getNegotiationsByIntention(intentionId).then(res => {
    negotiationRecords.value = res.data || []
  }).catch(() => {
    negotiationRecords.value = []
  })
}

// ==================== 打印 ====================
async function handlePrintIntention() {
  if (!detailData.value.id) return
  // 加载费用明细
  try {
    var res = await getConfiguredFees(detailData.value.id)
    if (res.code === 200) {
      printFeeItems.value = res.data || []
    }
  } catch (e) {
    console.error('加载意向费用失败:', e)
    printFeeItems.value = []
  }
  // 加载自定义模板
  await intentionPrint.loadCustomTemplate()
  intentionPrintData.value = intentionPrint.mapData(detailData.value, printFeeItems.value)
  printPreviewVisible.value = true
}

function handleAddNegotiation() {
  // Reset form
  negotiationForm.value = {
    intentionId: detailData.value.id,
    merchantId: detailData.value.merchantId,
    negotiationType: null,
    negotiationDate: new Date().toISOString().slice(0, 19),
    negotiator: null,
    negotiationContent: null,
    result: null,
    probability: null,
    nextFollowUp: null,
    remark: null
  }
  negotiationDialogVisible.value = true
}

function submitNegotiationForm() {
  negotiationFormRef.value?.validate(valid => {
    if (valid) {
      negotiationFormLoading.value = true
      createNegotiation(negotiationForm.value).then(() => {
        ElMessage.success(t('merchant.negotiation.addSuccess'))
        negotiationDialogVisible.value = false
        // Reload negotiation records
        loadNegotiationRecords(detailData.value.id)
      }).catch(() => {
        ElMessage.error(t('merchant.negotiation.addFailed'))
      }).finally(() => {
        negotiationFormLoading.value = false
      })
    }
  })
}

function handleRowCommand(command, row) {
  if (command === 'view') {
    handleView(row)
  } else if (command === 'edit') {
    handleEdit(row)
  } else if (command === 'cancel') {
    handleCancelIntention(row)
  } else if (command === 'createPlacement') {
    router.push({ path: '/merchant/formalPlacement', query: { intentionId: row.id } })
  } else if (command === 'submitConfirm') {
    handleSubmitConfirm(row)
  } else if (command === 'approveConfirm') {
    handleApproveConfirm(row)
  } else if (command === 'rejectConfirm') {
    handleRejectConfirm(row)
  }
}

async function handleCancelIntention(row) {
  if (!row?.id) return
  try {
    await ElMessageBox.confirm(
      t('merchant.intention.cancelIntentionConfirm'),
      t('merchant.intention.cancelIntentionTitle'),
      {
        type: 'warning',
        confirmButtonText: t('merchant.intention.confirmCancel'),
        cancelButtonText: t('common.back')
      }
    )
    await cancelIntention(row.id)
    ElMessage.success(t('merchant.intention.cancelSuccess'))
    getList()
    loadStatistics()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(t('merchant.intention.cancelFailed'))
    }
  }
}

async function handleSubmitConfirm(row) {
  if (!row?.id) return
  try {
    await ElMessageBox.confirm(
      t('merchant.intention.submitConfirmMsg'),
      t('merchant.intention.submitConfirm'),
      { type: 'info', confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel') }
    )
    await submitConfirm(row.id)
    ElMessage.success(t('merchant.intention.submitConfirmSuccess'))
    getList()
    loadStatistics()
    refreshDetailIfOpen(row.id)
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || e?.message || t('common.operationFailed'))
    }
  }
}

async function handleApproveConfirm(row) {
  if (!row?.id) return
  try {
    await ElMessageBox.confirm(
      t('merchant.intention.approveConfirmMsg'),
      t('merchant.intention.approveConfirm'),
      { type: 'success', confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel') }
    )
    await approveConfirm(row.id)
    ElMessage.success(t('merchant.intention.approveConfirmSuccess'))
    getList()
    loadStatistics()
    refreshDetailIfOpen(row.id)
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || e?.message || t('common.operationFailed'))
    }
  }
}

async function handleRejectConfirm(row) {
  if (!row?.id) return
  try {
    const { value: reason } = await ElMessageBox.prompt(
      t('merchant.intention.rejectConfirmMsg'),
      t('merchant.intention.rejectConfirmTitle'),
      {
        type: 'warning',
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        inputType: 'textarea',
        inputPlaceholder: t('merchant.intention.rejectConfirmMsg'),
        inputValidator: (val) => !!val?.trim() || t('merchant.intention.rejectConfirmMsg')
      }
    )
    await rejectConfirm(row.id, reason)
    ElMessage.success(t('merchant.intention.rejectConfirmSuccess'))
    getList()
    loadStatistics()
    refreshDetailIfOpen(row.id)
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || e?.message || t('common.operationFailed'))
    }
  }
}

function refreshDetailIfOpen(id) {
  if (detailDrawerVisible.value && detailData.value?.id == id) {
    getIntentionById(id).then(response => {
      detailData.value = response.data || {}
    })
  }
}

function handleStatCardClick(type) {
  // 先清空筛选条件
  queryParams.value.intentionStatus = ''
  queryParams.value.confirmationStatus = ''

  if (type === 'pending') {
    queryParams.value.intentionStatus = 'ACTIVE'
    queryParams.value.confirmationStatus = 'DRAFT'
  } else if (type === 'confirming') {
    queryParams.value.confirmationStatus = 'PENDING'
  } else if (type === 'paid') {
    queryParams.value.intentionStatus = 'ACTIVE'
  } else if (type === 'ready') {
    queryParams.value.confirmationStatus = 'CONFIRMED'
  }
  handleQuery()
}

// --- Init ---

const route = useRoute()
const router = useRouter()

onMounted(() => {
  // 从工作台跳转时，先预设铺位过滤条件再加载数据
  const routeAssetId = route.query.assetId
  if (routeAssetId) {
    queryParams.value.assetId = routeAssetId
  }

  getList()
  loadStatistics()
  loadBrandOptions()
  loadShopOptions()
  loadBusinessTypeOptions()

  // If URL has id param, auto-open detail drawer
  const intentionId = route.query.id
  if (intentionId) {
    handleView({ id: intentionId })
  }
})
</script>

<style scoped>
.intention-workbench {
  padding: 20px;
  background: var(--bg-section);
  min-height: calc(100vh - 120px);
}

/* Statistics Cards */
.statistics-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.stat-card {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-icon-warning {
  background: var(--bg-card)7e6;
  color: #faad14;
}

.stat-icon-info {
  background: var(--bg-info-light);
  color: #1890ff;
}

.stat-icon-success {
  background: var(--bg-success-light);
  color: #52c41a;
}

.stat-icon-primary {
  background: var(--bg-info-light);
  color: #597ef7;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  color: var(--text-secondary);
}

/* Filter Form */
.filter-form {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 16px 20px;
  margin-bottom: 16px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

/* Toolbar */
.toolbar {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 12px 20px;
  margin-bottom: 16px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

/* Table */
.intention-table {
  background: var(--bg-card);
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

/* Pagination */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

/* Detail Drawer */
.section-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 24px 0 16px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-base);
}

/* Negotiation Timeline */
.negotiation-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.negotiation-header h4 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.negotiation-timeline {
  padding-left: 10px;
}

.negotiation-record {
  padding: 8px 0;
}

.record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.record-negotiator {
  font-size: 14px;
  color: var(--text-secondary);
}

.record-content {
  font-size: 14px;
  color: var(--text-primary);
  line-height: 1.6;
  margin-bottom: 8px;
}

.record-result {
  margin-top: 8px;
}

/* Confirm Actions */
.confirm-actions {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--border-base);
  display: flex;
  gap: 12px;
}

/* Dialog */
.dialog-footer {
  text-align: right;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.drawer-title {
  font-size: 16px;
  font-weight: 600;
}
</style>
