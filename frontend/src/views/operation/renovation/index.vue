<template>
  <div class="app-container">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--warning">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statEntryAndReview') }}</div>
              <div class="stat-card__value">{{ (statistics.PENDING_ENTRY || 0) + (statistics.PENDING_REVIEW || 0) + (statistics.REVIEW_REJECTED || 0) + (statistics.REVIEW_APPROVED || 0) }}</div>
            </div>
            <div class="stat-card__icon">
              <Clock style="width: 32px; height: 32px;" />
            </div>
          </div>
          <div class="stat-card__sub">
            <span>{{ t('operation.renovation.statPendingEntry') }}: {{ statistics.PENDING_ENTRY || 0 }}</span>
            <span>{{ t('operation.renovation.statPendingReview') }}: {{ statistics.PENDING_REVIEW || 0 }}</span>
            <span>{{ t('operation.renovation.statReviewRejected') }}: {{ statistics.REVIEW_REJECTED || 0 }}</span>
            <span>{{ t('operation.renovation.statReviewApproved') }}: {{ statistics.REVIEW_APPROVED || 0 }}</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--primary">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statRenovating') }}</div>
              <div class="stat-card__value">{{ statistics.RENOVATING || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <Building2 style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--success">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statPendingOpening') }}</div>
              <div class="stat-card__value">{{ statistics.PENDING_OPENING || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <ClipboardCheck style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card--opened">
          <div class="stat-card__content">
            <div class="stat-card__info">
              <div class="stat-card__label">{{ t('operation.renovation.statOpened') }}</div>
              <div class="stat-card__value">{{ statistics.OPENED || 0 }}</div>
            </div>
            <div class="stat-card__icon">
              <CheckCircle style="width: 32px; height: 32px;" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('operation.renovation.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('operation.renovation.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('operation.renovation.renovationStatus')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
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
          v-hasPermi="['operation:renovation:add']"
        ><Plus class="el-icon--left" />{{ t('operation.renovation.newApplication') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('operation.renovation.hideSearch') : t('operation.renovation.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="renovationList" border stripe>
      <el-table-column :label="t('operation.renovation.shopName')" align="center" prop="shopName" min-width="120" sortable>
        <template #default="scope">
          <span>{{ scope.row.shopName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.merchantName')" align="center" prop="merchantName" min-width="120" sortable>
        <template #default="scope">
          <span>{{ scope.row.merchantName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.brandName')" align="center" prop="brandName" min-width="100" sortable>
        <template #default="scope">
          <span>{{ scope.row.brandName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.contractNo')" align="center" prop="contractNo" min-width="140" sortable>
        <template #default="scope">
          <span>{{ scope.row.contractNo || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.renovationType')" align="center" prop="renovationType" width="100">
        <template #default="scope">
          <el-tag v-if="scope.row.renovationType" :type="getRenovationTypeTagType(scope.row.renovationType)" size="small">
            {{ getRenovationTypeLabel(scope.row.renovationType) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.renovationManagerCol')" align="center" min-width="120">
        <template #default="scope">
          <template v-if="scope.row.renovationManager">
            <span>{{ scope.row.renovationManager }}</span>
          </template>
          <template v-else-if="scope.row.merchantContact">
            <span style="color: var(--el-text-color-secondary);">{{ scope.row.merchantContact }}</span>
            <el-tag size="small" type="info" style="margin-left: 4px;">{{ t('operation.renovation.merchantContactTag') }}</el-tag>
          </template>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.status')" align="center" prop="status" width="110" sortable>
        <template #default="scope">
          <el-tag
            v-if="scope.row.status"
            :type="getStatusTagType(scope.row.status)"
            :effect="scope.row.status === 'OPENED' ? 'dark' : 'light'"
            size="small"
          >
            {{ getStatusLabel(scope.row.status) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.renovation.applyDate')" align="center" prop="applyDate" width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['operation:renovation:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    v-if="(scope.row.status === 'PENDING_ENTRY' || scope.row.status === 'REVIEW_REJECTED') && checkPermi(['operation:renovation:edit'])"
                    command="edit"
                  >
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="(scope.row.status === 'PENDING_ENTRY' || scope.row.status === 'REVIEW_REJECTED') && checkPermi(['operation:renovation:blueprint:submit'])"
                    command="submitBlueprint"
                  >
                    <Icon name="FileUp" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ scope.row.status === 'REVIEW_REJECTED' ? t('operation.renovation.resubmitBlueprint') : t('operation.renovation.submitBlueprint') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'PENDING_REVIEW' && checkPermi(['operation:renovation:blueprint:review'])"
                    command="reviewBlueprint"
                  >
                    <Icon name="FileSearch" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('operation.renovation.reviewBlueprint') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'REVIEW_APPROVED' && checkPermi(['operation:renovation:entry'])"
                    command="approveEntry"
                  >
                    <Icon name="ShieldCheck" :size="14" style="margin-right: 6px; color: var(--el-color-warning);" />
                    {{ t('operation.renovation.approveEntry') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'RENOVATING' && checkPermi(['operation:renovation:edit'])"
                    command="updateProgress"
                  >
                    <Icon name="Activity" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('operation.renovation.progressUpdate') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'RENOVATING' && checkPermi(['operation:renovation:edit'])"
                    command="sendRectification"
                  >
                    <Icon name="AlertTriangle" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('operation.renovation.rectificationSend') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'RENOVATING' && checkPermi(['operation:renovation:accept'])"
                    command="completeAccept"
                  >
                    <Icon name="ClipboardCheck" :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                    {{ t('operation.renovation.completeAccept') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'PENDING_OPENING' && checkPermi(['operation:renovation:opening'])"
                    command="confirmOpening"
                  >
                    <Icon name="Store" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    {{ t('operation.renovation.confirmOpening') }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.status === 'PENDING_ENTRY' || scope.row.status === 'RENOVATING' || scope.row.status === 'REVIEW_APPROVED'"
                    command="printEntryNotice"
                  >
                    <Printer :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                    打印进场通知
                  </el-dropdown-item>
                  <el-dropdown-item
                    v-if="(scope.row.status === 'PENDING_ENTRY' || scope.row.status === 'REVIEW_REJECTED') && checkPermi(['operation:renovation:delete'])"
                    command="delete"
                    divided
                  >
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('common.delete') }}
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
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- ========== 新建/编辑申请对话框 ========== -->
    <el-dialog :title="dialogTitle" v-model="dialogOpen" width="620px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="110px">
        <el-form-item :label="t('operation.renovation.shop')" prop="shopId">
          <el-select
            v-model="form.shopId"
            :placeholder="t('operation.renovation.shopPlaceholder')"
            style="width: 100%"
            :teleported="false"
            filterable
            clearable
            @change="handleShopChange"
          >
            <el-option
              v-for="item in shopOptions"
              :key="item.id"
              :label="item.shopName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.relatedContract')" prop="contractId">
          <el-select
            v-if="shopContracts.length > 1"
            v-model="form.contractId"
            style="width: 100%"
            :teleported="false"
            @change="handleContractChange"
          >
            <el-option
              v-for="item in shopContracts"
              :key="item.id"
              :label="item.contractNo"
              :value="item.id"
            />
          </el-select>
          <el-input
            v-else
            :value="matchedContract.contractNo || ''"
            :placeholder="t('operation.renovation.contractAutoFill')"
            readonly
            :disabled="!form.shopId"
          />
          <div v-if="form.shopId && !matchedContract.id" class="form-hint form-hint--warning">
            {{ t('operation.renovation.noActiveContract') }}
          </div>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.merchant')">
          <el-input :value="matchedContract.merchantName || '-'" readonly disabled />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.brand')">
          <el-input :value="matchedBrandNames || '-'" readonly disabled />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.renovationType')" prop="renovationType">
          <el-select v-model="form.renovationType" :placeholder="t('operation.renovation.renovationTypePlaceholder')" style="width: 100%" :teleported="false">
            <el-option v-for="item in renovationTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.plannedDateRange')" prop="plannedDateRange">
          <el-date-picker
            v-model="plannedDateRange"
            type="daterange"
            :range-separator="t('operation.renovation.dateTo')"
            :start-placeholder="t('operation.renovation.plannedStartPlaceholder')"
            :end-placeholder="t('operation.renovation.plannedEndPlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :teleported="false"
            @change="handleDateRangeChange"
          />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.renovationBudget')">
          <el-input-number v-model="form.renovationBudget" :min="0" :precision="2" :placeholder="t('operation.renovation.renovationBudgetPlaceholder')" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.merchantContactLabel')" prop="merchantContact">
          <el-input v-model="form.merchantContact" :placeholder="t('operation.renovation.merchantContactPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.merchantContactPhone')" prop="merchantContactPhone">
          <el-input v-model="form.merchantContactPhone" :placeholder="t('operation.renovation.merchantContactPhonePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.renovationDescription')" prop="renovationDescription">
          <el-input
            v-model="form.renovationDescription"
            type="textarea"
            :rows="3"
            :placeholder="t('operation.renovation.renovationDescriptionPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancelForm">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 核准进场对话框 ========== -->
    <el-dialog :title="t('operation.renovation.entryTitle')" v-model="entryOpen" width="680px" append-to-body destroy-on-close>
      <el-form ref="entryFormRef" :model="entryForm" :rules="entryRules" label-width="110px">
        <el-form-item :label="t('operation.renovation.renovationManager')" prop="renovationManager">
          <el-input v-model="entryForm.renovationManager" :placeholder="t('operation.renovation.renovationManagerPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.renovationManagerPhone')" prop="renovationManagerPhone">
          <el-input v-model="entryForm.renovationManagerPhone" :placeholder="t('operation.renovation.renovationManagerPhonePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.renovationCompany')">
          <el-input v-model="entryForm.renovationCompany" :placeholder="t('operation.renovation.renovationCompanyPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.constructionPermit')">
          <el-input v-model="entryForm.constructionPermit" :placeholder="t('operation.renovation.constructionPermitPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.entryPlannedDateRange')">
          <el-date-picker
            v-model="entryPlannedRange"
            type="daterange"
            :range-separator="t('operation.renovation.dateTo')"
            :start-placeholder="t('operation.renovation.plannedStartPlaceholder')"
            :end-placeholder="t('operation.renovation.plannedEndPlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :teleported="false"
            @change="handleEntryDateChange"
          />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.entryNoticeConfirmed')" prop="entryNoticeConfirmed">
          <el-checkbox v-model="entryForm.entryNoticeConfirmed" :true-value="1" :false-value="0">
            {{ t('operation.renovation.entryNoticeLabel') }}
          </el-checkbox>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.entryRemark')">
          <el-input v-model="entryForm.entryRemark" type="textarea" :rows="2" :placeholder="t('operation.renovation.entryRemarkPlaceholder')" />
        </el-form-item>

        <!-- 装修费用表格 -->
        <el-divider content-position="left">{{ t('operation.renovation.feeTitle') }}</el-divider>
        <div class="fee-table-container">
          <el-table :data="entryFees" border size="small" style="width: 100%">
            <el-table-column :label="t('operation.renovation.feeItem')" min-width="180">
              <template #default="{ row }">
                <el-select
                  v-model="row.feeItemId"
                  :placeholder="t('operation.renovation.feeItemPlaceholder')"
                  filterable
                  allow-create
                  clearable
                  size="small"
                  popper-class="table-inner-popper"
                  @change="(val) => handleFeeItemChange(row, val)"
                >
                  <el-option v-for="fi in feeItemOptions" :key="fi.id" :label="fi.itemName" :value="fi.id" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column :label="t('operation.renovation.feeAmount')" width="140" align="right">
              <template #default="{ row }">
                <el-input-number v-model="row.amount" :min="0" :precision="2" size="small" style="width: 100%" />
              </template>
            </el-table-column>
            <el-table-column :label="t('operation.renovation.feeRefundable')" width="70" align="center">
              <template #default="{ row }">
                <el-checkbox v-model="row.isRefundable" :true-value="1" :false-value="0" />
              </template>
            </el-table-column>
            <el-table-column :label="t('operation.renovation.feeRemark')" min-width="120">
              <template #default="{ row }">
                <el-input v-model="row.remark" size="small" />
              </template>
            </el-table-column>
            <el-table-column :label="t('common.delete')" width="60" align="center">
              <template #default="{ $index }">
                <el-button link type="danger" size="small" @click="entryFees.splice($index, 1)">
                  <Icon name="Trash2" :size="14" />
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button type="primary" link size="small" style="margin-top: 8px" @click="addEntryFee">
            <Plus :size="14" style="margin-right: 4px" />{{ t('operation.renovation.feeAdd') }}
          </el-button>
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitEntry">{{ t('operation.renovation.approveEntry') }}</el-button>
          <el-button @click="entryOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 更新进度对话框 ========== -->
    <el-dialog :title="t('operation.renovation.progressUpdateTitle')" v-model="progressOpen" width="520px" append-to-body destroy-on-close>
      <el-form ref="progressFormRef" :model="progressForm" :rules="progressRules" label-width="100px">
        <el-form-item :label="t('operation.renovation.progressStage')" prop="progressStage">
          <el-select v-model="progressForm.progressStage" :placeholder="t('operation.renovation.progressStagePlaceholder')" style="width: 100%" :teleported="false">
            <el-option v-for="item in progressStageOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.progressDescription')">
          <el-input v-model="progressForm.description" type="textarea" :rows="3" :placeholder="t('operation.renovation.progressDescriptionPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitProgress">{{ t('common.confirm') }}</el-button>
          <el-button @click="progressOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 整改通知对话框 ========== -->
    <el-dialog :title="t('operation.renovation.rectificationTitle')" v-model="rectificationOpen" width="520px" append-to-body destroy-on-close>
      <el-form ref="rectificationFormRef" :model="rectificationForm" :rules="rectificationRules" label-width="100px">
        <el-form-item :label="t('operation.renovation.rectificationIssue')" prop="description">
          <el-input v-model="rectificationForm.description" type="textarea" :rows="4" :placeholder="t('operation.renovation.rectificationIssuePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.rectificationDeadline')" prop="rectificationDeadline">
          <el-date-picker
            v-model="rectificationForm.rectificationDeadline"
            type="date"
            :placeholder="t('operation.renovation.rectificationDeadlinePlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitRectification">{{ t('operation.renovation.rectificationSend') }}</el-button>
          <el-button @click="rectificationOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 完工验收对话框 ========== -->
    <el-dialog :title="t('operation.renovation.acceptTitle')" v-model="acceptOpen" width="600px" append-to-body destroy-on-close>
      <el-form ref="acceptFormRef" :model="acceptForm" :rules="acceptRules" label-width="100px">
        <!-- 验收检查项 -->
        <el-form-item :label="t('operation.renovation.acceptanceChecklist')">
          <div class="checklist-group">
            <el-checkbox v-model="acceptForm.checklist.appearance">
              <span class="checklist-label">{{ t('operation.renovation.checkAppearance') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.checkAppearanceDesc') }}</span>
            </el-checkbox>
            <el-checkbox v-model="acceptForm.checklist.utility">
              <span class="checklist-label">{{ t('operation.renovation.checkUtility') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.checkUtilityDesc') }}</span>
            </el-checkbox>
            <el-checkbox v-model="acceptForm.checklist.fireSafety">
              <span class="checklist-label">{{ t('operation.renovation.checkFireSafety') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.checkFireSafetyDesc') }}</span>
            </el-checkbox>
            <el-checkbox v-model="acceptForm.checklist.safetyEnv">
              <span class="checklist-label">{{ t('operation.renovation.checkSafetyEnv') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.checkSafetyEnvDesc') }}</span>
            </el-checkbox>
            <el-checkbox v-model="acceptForm.checklist.cleaning">
              <span class="checklist-label">{{ t('operation.renovation.checkCleaning') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.checkCleaningDesc') }}</span>
            </el-checkbox>
          </div>
        </el-form-item>

        <el-form-item :label="t('operation.renovation.acceptResult')" prop="result">
          <el-radio-group v-model="acceptForm.result">
            <el-radio value="PASSED" :disabled="!allChecklistPassed">{{ t('operation.renovation.acceptResultPassed') }}</el-radio>
            <el-radio value="FAILED">{{ t('operation.renovation.acceptResultFailed') }}</el-radio>
          </el-radio-group>
          <div v-if="acceptForm.result === 'PASSED' && !allChecklistPassed" class="form-hint form-hint--warning">
            {{ t('operation.renovation.checkAllRequired') }}
          </div>
        </el-form-item>

        <el-form-item v-if="acceptForm.result === 'FAILED'" :label="t('operation.renovation.rejectReason')" prop="rejectReason">
          <el-input
            v-model="acceptForm.rejectReason"
            type="textarea"
            :rows="3"
            :placeholder="t('operation.renovation.rejectReasonPlaceholder')"
          />
        </el-form-item>
        <el-form-item v-if="acceptForm.result === 'FAILED'" :label="t('operation.renovation.rectificationDeadline')">
          <el-date-picker
            v-model="acceptForm.rectificationDeadline"
            type="date"
            :placeholder="t('operation.renovation.rectificationDeadlinePlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.acceptRemarkLabel')">
          <el-input v-model="acceptForm.acceptanceRemark" type="textarea" :rows="2" :placeholder="t('operation.renovation.acceptRemarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitAccept">{{ t('common.confirm') }}</el-button>
          <el-button @click="acceptOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 确认开业对话框 ========== -->
    <el-dialog :title="t('operation.renovation.openingTitle')" v-model="openingOpen" width="520px" append-to-body destroy-on-close>
      <el-form ref="openingFormRef" :model="openingForm" :rules="openingRules" label-width="110px">
        <el-form-item :label="t('operation.renovation.openingDate')" prop="openingDate">
          <el-date-picker
            v-model="openingForm.openingDate"
            type="date"
            :placeholder="t('operation.renovation.openingDatePlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
        <!-- 证照核验 -->
        <el-form-item :label="t('operation.renovation.licenseChecklist')">
          <div class="checklist-group">
            <el-checkbox v-model="openingForm.license.business">
              <span class="checklist-label">{{ t('operation.renovation.licenseBusiness') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.licenseBusinessDesc') }}</span>
            </el-checkbox>
            <el-checkbox v-model="openingForm.license.fire">
              <span class="checklist-label">{{ t('operation.renovation.licenseFire') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.licenseFireDesc') }}</span>
            </el-checkbox>
            <el-checkbox v-model="openingForm.license.health">
              <span class="checklist-label">{{ t('operation.renovation.licenseHealth') }}</span>
              <span class="checklist-desc">{{ t('operation.renovation.licenseHealthDesc') }}</span>
            </el-checkbox>
          </div>
          <div v-if="!openingForm.license.business" class="form-hint form-hint--warning">
            {{ t('operation.renovation.licenseBusinessRequired') }}
          </div>
        </el-form-item>
        <el-form-item :label="t('operation.renovation.openingRemarkLabel')">
          <el-input v-model="openingForm.openingRemark" type="textarea" :rows="2" :placeholder="t('operation.renovation.openingRemarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <div class="opening-tip">
        {{ t('operation.renovation.openingConfirmMsg') }}
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitOpening" :disabled="!openingForm.license.business">{{ t('operation.renovation.confirmOpening') }}</el-button>
          <el-button @click="openingOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 提交审图对话框 ========== -->
    <el-dialog
      :title="blueprintIsResubmit ? t('operation.renovation.resubmitBlueprintTitle') : t('operation.renovation.submitBlueprintTitle')"
      v-model="blueprintOpen"
      width="580px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="blueprintFormRef" :model="blueprintForm" label-width="100px">
        <el-form-item :label="t('operation.renovation.blueprintAttachments')">
          <el-upload
            action="/api/file/upload"
            :headers="{ Authorization: 'Bearer ' + (localStorage.getItem('token') || '') }"
            :on-success="handleBlueprintUploadSuccess"
            :on-remove="handleBlueprintUploadRemove"
            :file-list="blueprintForm.blueprintAttachments.map(f => ({ name: f.name, url: f.url }))"
            :accept="'.pdf,.dwg,.jpg,.jpeg,.png'"
            :limit="10"
            :before-upload="(file) => { if (file.size > 50 * 1024 * 1024) { ElMessage.warning('文件不能超过50MB'); return false; } return true; }"
            multiple
          >
            <el-button type="primary" plain><Icon name="Upload" :size="14" style="margin-right: 4px;" />{{ t('common.upload') || '上传文件' }}</el-button>
            <template #tip>
              <div class="el-upload__tip">{{ t('operation.renovation.blueprintAttachmentsTip') }}</div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitBlueprintForm" :disabled="blueprintForm.blueprintAttachments.length === 0">
            {{ blueprintIsResubmit ? t('operation.renovation.resubmitBlueprint') : t('operation.renovation.submitBlueprint') }}
          </el-button>
          <el-button @click="blueprintOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 审图审批对话框 ========== -->
    <el-dialog :title="t('operation.renovation.reviewBlueprintTitle')" v-model="blueprintReviewOpen" width="620px" append-to-body destroy-on-close>
      <!-- 已上传图纸列表 -->
      <div v-if="blueprintReviewRow.blueprintAttachments" class="blueprint-files-section" style="margin-bottom: 16px;">
        <h4 style="margin: 0 0 8px 0; font-size: 14px;">{{ t('operation.renovation.blueprintViewFiles') }}</h4>
        <div v-for="(file, idx) in parseBlueprintFiles(blueprintReviewRow.blueprintAttachments)" :key="idx" class="blueprint-file-item">
          <Icon name="FileText" :size="14" style="margin-right: 6px;" />
          <a :href="'/api' + file.url" target="_blank" class="blueprint-file-link">{{ file.name }}</a>
          <span v-if="file.size" style="color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px;">{{ formatFileSize(file.size) }}</span>
        </div>
      </div>
      <el-form ref="blueprintReviewFormRef" :model="blueprintReviewForm" :rules="blueprintReviewRules" label-width="100px">
        <el-form-item :label="t('operation.renovation.blueprintReviewResult')" prop="result">
          <el-radio-group v-model="blueprintReviewForm.result">
            <el-radio value="APPROVED">{{ t('operation.renovation.blueprintApproved') }}</el-radio>
            <el-radio value="REJECTED">{{ t('operation.renovation.blueprintRejected') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="blueprintReviewForm.result === 'REJECTED'" :label="t('operation.renovation.blueprintRejectReason')" prop="rejectReason">
          <el-input v-model="blueprintReviewForm.rejectReason" type="textarea" :rows="3" :placeholder="t('operation.renovation.blueprintRejectReasonPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.renovation.blueprintReviewRemark')">
          <el-input v-model="blueprintReviewForm.reviewRemark" type="textarea" :rows="2" :placeholder="t('operation.renovation.blueprintReviewRemarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitBlueprintReview">{{ t('common.confirm') }}</el-button>
          <el-button @click="blueprintReviewOpen = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- ========== 详情对话框 ========== -->
    <el-dialog :title="t('operation.renovation.detailTitle')" v-model="detailOpen" width="750px" append-to-body top="5vh" class="detail-dialog">
      <!-- 流程时间线 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('operation.renovation.processProgress') }}</h4>
        <el-timeline>
          <el-timeline-item
            :type="getTimelineNodeType('PENDING_ENTRY', detailData.status)"
            :hollow="!isNodeReached('PENDING_ENTRY', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodePendingEntry') }}</div>
              <div class="timeline-node__info" v-if="detailData.applyDate">
                <span>{{ detailData.applyDate }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('PENDING_REVIEW', detailData.status)"
            :hollow="!isNodeReached('PENDING_REVIEW', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodePendingReview') }}</div>
              <div class="timeline-node__info" v-if="detailData.blueprintSubmitDate">
                <span>{{ detailData.blueprintSubmitDate }}</span>
                <span v-if="detailData.blueprintSubmitBy" class="timeline-node__user"> - {{ detailData.blueprintSubmitBy }}</span>
              </div>
              <div class="timeline-node__info" v-if="detailData.blueprintSubmissionCount">
                {{ t('operation.renovation.blueprintSubmissionCount') }}: {{ detailData.blueprintSubmissionCount }}{{ t('operation.renovation.blueprintTimesUnit') }}
              </div>
              <div class="timeline-node__info" v-if="detailData.status === 'REVIEW_REJECTED' && detailData.blueprintRejectReason">
                <el-tag type="danger" size="small">{{ t('operation.renovation.blueprintRejected') }}</el-tag>
                <span class="timeline-node__remark">{{ detailData.blueprintRejectReason }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('REVIEW_APPROVED', detailData.status)"
            :hollow="!isNodeReached('REVIEW_APPROVED', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodeReviewApproved') }}</div>
              <div class="timeline-node__info" v-if="detailData.blueprintReviewDate">
                <span>{{ detailData.blueprintReviewDate }}</span>
                <span v-if="detailData.blueprintReviewBy" class="timeline-node__user"> - {{ detailData.blueprintReviewBy }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('RENOVATING', detailData.status)"
            :hollow="!isNodeReached('RENOVATING', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodeRenovating') }}</div>
              <div class="timeline-node__info" v-if="detailData.permitDate">
                <span>{{ detailData.permitDate }}</span>
                <span v-if="detailData.permitBy" class="timeline-node__user"> - {{ detailData.permitBy }}</span>
              </div>
              <div class="timeline-node__info" v-if="detailData.renovationManager">
                {{ t('operation.renovation.renovationManager') }}: {{ detailData.renovationManager }}
                <span v-if="detailData.renovationManagerPhone"> ({{ detailData.renovationManagerPhone }})</span>
              </div>
              <div class="timeline-node__info" v-if="detailData.renovationCompany">
                {{ t('operation.renovation.renovationCompany') }}: {{ detailData.renovationCompany }}
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('PENDING_OPENING', detailData.status)"
            :hollow="!isNodeReached('PENDING_OPENING', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodePendingOpening') }}</div>
              <div class="timeline-node__info" v-if="detailData.acceptanceDate">
                <span>{{ detailData.acceptanceDate }}</span>
                <span v-if="detailData.acceptanceBy" class="timeline-node__user"> - {{ detailData.acceptanceBy }}</span>
              </div>
              <div class="timeline-node__info" v-if="detailData.rejectReason && detailData.status === 'RENOVATING'">
                <el-tag type="danger" size="small">{{ t('operation.renovation.acceptResultFailed') }}</el-tag>
                <span class="timeline-node__remark">{{ detailData.rejectReason }}</span>
              </div>
            </div>
          </el-timeline-item>
          <el-timeline-item
            :type="getTimelineNodeType('OPENED', detailData.status)"
            :hollow="!isNodeReached('OPENED', detailData.status)"
            timestamp=""
          >
            <div class="timeline-node">
              <div class="timeline-node__title">{{ t('operation.renovation.nodeOpened') }}</div>
              <div class="timeline-node__info" v-if="detailData.openingDate">
                <span>{{ detailData.openingDate }}</span>
                <span v-if="detailData.openingBy" class="timeline-node__user"> - {{ detailData.openingBy }}</span>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 基本信息 -->
      <div class="detail-section">
        <h4 class="detail-section__title">{{ t('operation.renovation.basicInfo') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('operation.renovation.shopName')">{{ detailData.shopName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.merchantName')">{{ detailData.merchantName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.brandName')">{{ detailData.brandName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.contractNo')">{{ detailData.contractNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.renovationType')">
            <el-tag v-if="detailData.renovationType" :type="getRenovationTypeTagType(detailData.renovationType)" size="small">
              {{ getRenovationTypeLabel(detailData.renovationType) }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.renovationBudget')">{{ detailData.renovationBudget != null ? detailData.renovationBudget + ' 万' : '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.merchantContactLabel')">{{ detailData.merchantContact || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.merchantContactPhone')">{{ detailData.merchantContactPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.applyDate')">{{ detailData.applyDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.status')">
            <el-tag
              v-if="detailData.status"
              :type="getStatusTagType(detailData.status)"
              :effect="detailData.status === 'OPENED' ? 'dark' : 'light'"
              size="small"
            >
              {{ getStatusLabel(detailData.status) }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.plannedStartDate')">{{ detailData.plannedStartDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.plannedEndDate')">{{ detailData.plannedEndDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.renovationDescription')" :span="2">{{ detailData.renovationDescription || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 审图信息 -->
      <div class="detail-section" v-if="detailData.blueprintSubmitDate || detailData.blueprintAttachments">
        <h4 class="detail-section__title">{{ t('operation.renovation.blueprintInfo') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('operation.renovation.blueprintSubmitDate')">{{ detailData.blueprintSubmitDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.blueprintSubmitBy')">{{ detailData.blueprintSubmitBy || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.blueprintSubmissionCount')">{{ detailData.blueprintSubmissionCount || 0 }}{{ t('operation.renovation.blueprintTimesUnit') }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.blueprintReviewResult')">
            <el-tag v-if="detailData.blueprintReviewResult === 'APPROVED'" type="success" size="small">{{ t('operation.renovation.blueprintApproved') }}</el-tag>
            <el-tag v-else-if="detailData.blueprintReviewResult === 'REJECTED'" type="danger" size="small">{{ t('operation.renovation.blueprintRejected') }}</el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.blueprintReviewDate')">{{ detailData.blueprintReviewDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.blueprintReviewBy')">{{ detailData.blueprintReviewBy || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="detailData.blueprintRejectReason" :label="t('operation.renovation.blueprintRejectReason')" :span="2">{{ detailData.blueprintRejectReason }}</el-descriptions-item>
          <el-descriptions-item v-if="detailData.blueprintReviewRemark" :label="t('operation.renovation.blueprintReviewRemark')" :span="2">{{ detailData.blueprintReviewRemark }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.blueprintAttachments')" :span="2">
            <template v-if="detailData.blueprintAttachments">
              <div v-for="(file, idx) in parseBlueprintFiles(detailData.blueprintAttachments)" :key="idx" class="blueprint-file-item">
                <Icon name="FileText" :size="14" style="margin-right: 4px;" />
                <a :href="'/api' + file.url" target="_blank" class="blueprint-file-link">{{ file.name }}</a>
              </div>
            </template>
            <span v-else>{{ t('operation.renovation.blueprintNoFiles') }}</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 装修信息 -->
      <div class="detail-section" v-if="detailData.renovationManager || detailData.renovationCompany || detailData.actualStartDate">
        <h4 class="detail-section__title">{{ t('operation.renovation.renovationInfo') }}</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('operation.renovation.renovationManager')">{{ detailData.renovationManager || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.renovationManagerPhone')">{{ detailData.renovationManagerPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.renovationCompany')">{{ detailData.renovationCompany || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.constructionPermit')">{{ detailData.constructionPermit || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.actualStartDate')">{{ detailData.actualStartDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.actualEndDate')">{{ detailData.actualEndDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('operation.renovation.openingDate')">{{ detailData.openingDate || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 施工进度记录 -->
      <div class="detail-section" v-if="detailProgressList.length > 0">
        <h4 class="detail-section__title">{{ t('operation.renovation.progressTitle') }}</h4>
        <el-timeline>
          <el-timeline-item
            v-for="p in detailProgressList"
            :key="p.id"
            :type="p.type === 'RECTIFICATION' ? 'danger' : 'primary'"
            :timestamp="p.createTime"
            placement="top"
          >
            <div>
              <el-tag v-if="p.type === 'RECTIFICATION'" type="danger" size="small">{{ t('operation.renovation.rectificationSend') }}</el-tag>
              <el-tag v-else size="small">{{ getProgressStageLabel(p.progressStage) }}</el-tag>
              <span v-if="p.createBy" style="margin-left: 8px; color: var(--text-secondary); font-size: 12px;">{{ p.createBy }}</span>
            </div>
            <div v-if="p.description" style="margin-top: 4px; color: var(--text-regular); font-size: 13px;">{{ p.description }}</div>
            <div v-if="p.rectificationDeadline" style="margin-top: 4px; color: var(--danger); font-size: 12px;">
              {{ t('operation.renovation.rectificationDeadline') }}: {{ p.rectificationDeadline }}
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 装修费用明细 -->
      <div class="detail-section" v-if="detailFeeList.length > 0">
        <h4 class="detail-section__title">{{ t('operation.renovation.feeTitle') }}</h4>
        <el-table :data="detailFeeList" border size="small">
          <el-table-column :label="t('operation.renovation.feeItem')" prop="feeName" min-width="140" />
          <el-table-column :label="t('operation.renovation.feeAmount')" prop="amount" width="120" align="right">
            <template #default="{ row }">{{ Number(row.amount || 0).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column :label="t('operation.renovation.feeRefundable')" width="70" align="center">
            <template #default="{ row }">
              <el-tag :type="row.isRefundable === 1 ? 'success' : 'info'" size="small">{{ row.isRefundable === 1 ? '✓' : '-' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('operation.renovation.feeRemark')" prop="remark" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('operation.renovation.feePaymentStatus')" width="100" align="center">
            <template #default="{ row }">
              <template v-if="row.paymentStatus">
                <el-tag :type="feePaymentStatusTag(row.paymentStatus)" size="small">{{ feePaymentStatusLabel(row.paymentStatus) }}</el-tag>
              </template>
              <span v-else class="text-muted">-</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('operation.renovation.feePaidAmount')" width="110" align="right">
            <template #default="{ row }">
              <span v-if="row.paidAmount != null">{{ Number(row.paidAmount || 0).toFixed(2) }}</span>
              <span v-else class="text-muted">-</span>
            </template>
          </el-table-column>
        </el-table>
        <div class="fee-summary">
          {{ t('operation.renovation.feeAmountTotal') }}: <b>¥ {{ detailFeeTotalAmount }}</b>
        </div>
      </div>

      <!-- 验收检查项结果 -->
      <div class="detail-section" v-if="detailData.acceptanceChecklist">
        <h4 class="detail-section__title">{{ t('operation.renovation.acceptanceChecklist') }}</h4>
        <div class="checklist-result">
          <div v-for="(item, idx) in parsedAcceptanceChecklist" :key="idx" class="checklist-result__item">
            <el-icon :style="{ color: item.checked ? 'var(--success)' : 'var(--text-placeholder)' }"><CheckCircle v-if="item.checked" /><XCircle v-else /></el-icon>
            <span>{{ item.label }}</span>
          </div>
        </div>
      </div>

      <!-- 证照核验结果 -->
      <div class="detail-section" v-if="detailData.licenseChecklist">
        <h4 class="detail-section__title">{{ t('operation.renovation.licenseChecklist') }}</h4>
        <div class="checklist-result">
          <div v-for="(item, idx) in parsedLicenseChecklist" :key="idx" class="checklist-result__item">
            <el-icon :style="{ color: item.checked ? 'var(--success)' : 'var(--text-placeholder)' }"><CheckCircle v-if="item.checked" /><XCircle v-else /></el-icon>
            <span>{{ item.label }}</span>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 装修进场通知单打印预览 -->
    <PrintPreviewDialog
      v-model:visible="printEntryNoticeVisible"
      title="装修进场通知单"
    >
      <HiprintRenderer
        v-if="printEntryNoticeVisible && printRenovationData && renovationPrint.hasCustomTemplate.value"
        :template-json="renovationPrint.customTemplate.value"
        :print-data="renovationPrintData"
      />
      <RenovationNoticePrintTemplate
        v-else-if="printEntryNoticeVisible && printRenovationData"
        :renovation="printRenovationData"
      />
    </PrintPreviewDialog>
  </div>
</template>

<script setup name="OperationRenovation">
import { ref, reactive, toRefs, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import RenovationNoticePrintTemplate from '@/components/PrintPreview/templates/RenovationNoticePrintTemplate.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'
import {
  getRenovationPage,
  getRenovationById,
  createRenovation,
  updateRenovation,
  submitBlueprint as submitBlueprintApi,
  reviewBlueprint as reviewBlueprintApi,
  approveEntry,
  completeAccept,
  confirmOpening,
  deleteRenovation,
  getRenovationStatistics,
  getRenovationFees,
  saveRenovationFees,
  getRenovationProgress,
  addRenovationProgress,
  addRectification,
  getExistingContractIds
} from '@/api/merchant/renovation'
import { getActiveContractList } from '@/api/merchant/contract'
import { getBrandList } from '@/api/merchant/brand'
import { getActiveFeeItems } from '@/api/system/feeItem'
import { checkPermi } from '@/directives/hasPermi'

const { t } = useI18n()

// Refs
const formRef = ref(null)
const queryFormRef = ref(null)
const blueprintFormRef = ref(null)
const blueprintReviewFormRef = ref(null)
const entryFormRef = ref(null)
const acceptFormRef = ref(null)
const openingFormRef = ref(null)
const progressFormRef = ref(null)
const rectificationFormRef = ref(null)

// Data
const renovationList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const dialogOpen = ref(false)
const dialogTitle = ref('')
const detailOpen = ref(false)
const detailData = ref({})
const plannedDateRange = ref(null)

// Blueprint submit dialog
const blueprintOpen = ref(false)
const blueprintId = ref(null)
const blueprintIsResubmit = ref(false)
const blueprintForm = ref({
  blueprintAttachments: []
})
const blueprintUploading = ref(false)

// Blueprint review dialog
const blueprintReviewOpen = ref(false)
const blueprintReviewId = ref(null)
const blueprintReviewRow = ref({})
const blueprintReviewForm = ref({
  result: 'APPROVED',
  rejectReason: '',
  reviewRemark: ''
})

// Entry dialog
const entryOpen = ref(false)
const entryId = ref(null)
const entryPlannedRange = ref(null)
const entryForm = ref({
  renovationManager: '',
  renovationManagerPhone: '',
  renovationCompany: '',
  constructionPermit: '',
  plannedStartDate: null,
  plannedEndDate: null,
  entryNoticeConfirmed: 0,
  entryRemark: ''
})
const entryFees = ref([])

// Accept dialog
const acceptOpen = ref(false)
const acceptingId = ref(null)
const acceptForm = ref({
  result: 'PASSED',
  rejectReason: '',
  acceptanceRemark: '',
  rectificationDeadline: null,
  checklist: {
    appearance: false,
    utility: false,
    fireSafety: false,
    safetyEnv: false,
    cleaning: false
  }
})

// Opening dialog
const openingOpen = ref(false)
const openingId = ref(null)
const openingForm = ref({
  openingDate: null,
  openingRemark: '',
  license: {
    business: false,
    fire: false,
    health: false
  }
})

// Progress dialog
const progressOpen = ref(false)
const progressRenovationId = ref(null)
const progressForm = ref({
  progressStage: null,
  description: ''
})

// Rectification dialog
const rectificationOpen = ref(false)
const rectificationRenovationId = ref(null)
const rectificationForm = ref({
  description: '',
  rectificationDeadline: null
})

// Statistics
const statistics = ref({
  PENDING_ENTRY: 0,
  PENDING_REVIEW: 0,
  REVIEW_REJECTED: 0,
  REVIEW_APPROVED: 0,
  RENOVATING: 0,
  PENDING_OPENING: 0,
  OPENED: 0
})

// Detail sub-data
const detailProgressList = ref([])
const detailFeeList = ref([])

// Dropdown options (derived from active contracts)
const activeContracts = ref([])
const existingContractIdSet = ref(new Set())
const brandMap = ref({})
const feeItemOptions = ref([])
// 过滤掉已有开业筹备记录的合同，仅展示尚无筹备记录的生效合同对应的铺位
const eligibleContracts = computed(() => {
  return activeContracts.value.filter(c => !existingContractIdSet.value.has(String(c.id)))
})
const shopOptions = computed(() => {
  const map = new Map()
  eligibleContracts.value.forEach(c => {
    if (c.assetId && !map.has(String(c.assetId))) {
      map.set(String(c.assetId), { id: c.assetId, shopName: c.assetName || c.assetId })
    }
  })
  return Array.from(map.values())
})
const shopContracts = computed(() => {
  if (!form.value.shopId) return []
  return eligibleContracts.value.filter(c => String(c.assetId) === String(form.value.shopId))
})
const matchedContract = ref({})
const matchedBrandNames = ref('')

// Status options
const statusOptions = computed(() => [
  { label: t('operation.renovation.statusPendingEntry'), value: 'PENDING_ENTRY', type: 'warning' },
  { label: t('operation.renovation.statusPendingReview'), value: 'PENDING_REVIEW', type: 'info' },
  { label: t('operation.renovation.statusReviewRejected'), value: 'REVIEW_REJECTED', type: 'danger' },
  { label: t('operation.renovation.statusReviewApproved'), value: 'REVIEW_APPROVED', type: '' },
  { label: t('operation.renovation.statusRenovating'), value: 'RENOVATING', type: 'primary' },
  { label: t('operation.renovation.statusPendingOpening'), value: 'PENDING_OPENING', type: 'success' },
  { label: t('operation.renovation.statusOpened'), value: 'OPENED', type: 'success' }
])

const renovationTypeOptions = computed(() => [
  { label: t('operation.renovation.typeStandard'), value: 'STANDARD' },
  { label: t('operation.renovation.typeSimple'), value: 'SIMPLE' },
  { label: t('operation.renovation.typeMajor'), value: 'MAJOR' }
])

const progressStageOptions = computed(() => [
  { label: t('operation.renovation.stagePreparation'), value: 'PREPARATION' },
  { label: t('operation.renovation.stageConstruction'), value: 'CONSTRUCTION' },
  { label: t('operation.renovation.stageFinishing'), value: 'FINISHING' },
  { label: t('operation.renovation.stageSelfCheck'), value: 'SELF_CHECK' }
])

const statusOrder = ['PENDING_ENTRY', 'PENDING_REVIEW', 'REVIEW_APPROVED', 'RENOVATING', 'PENDING_OPENING', 'OPENED']

const allChecklistPassed = computed(() => {
  const c = acceptForm.value.checklist
  return c.appearance && c.utility && c.fireSafety && c.safetyEnv && c.cleaning
})

const detailFeeTotalAmount = computed(() => {
  return detailFeeList.value.reduce((sum, f) => sum + Number(f.amount || 0), 0).toFixed(2)
})

// 装修费用收款状态标签
const feePaymentStatusTag = (status) => {
  const map = { DRAFT: 'warning', CONFIRMED: '', PENDING: 'info', PARTIAL: 'warning', PAID: 'success', OVERDUE: 'danger' }
  return map[status] || 'info'
}
const feePaymentStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.feeEntry.statusDraft'),
    CONFIRMED: t('merchant.feeEntry.statusConfirmed'),
    PENDING: t('merchant.feeEntry.statusPending'),
    PARTIAL: t('merchant.feeEntry.statusPartial'),
    PAID: t('merchant.feeEntry.statusPaid'),
    OVERDUE: t('merchant.feeEntry.statusOverdue')
  }
  return map[status] || status
}

const parsedAcceptanceChecklist = computed(() => {
  try {
    const data = JSON.parse(detailData.value.acceptanceChecklist || '{}')
    return [
      { label: t('operation.renovation.checkAppearance'), checked: !!data.appearance },
      { label: t('operation.renovation.checkUtility'), checked: !!data.utility },
      { label: t('operation.renovation.checkFireSafety'), checked: !!data.fireSafety },
      { label: t('operation.renovation.checkSafetyEnv'), checked: !!data.safetyEnv },
      { label: t('operation.renovation.checkCleaning'), checked: !!data.cleaning }
    ]
  } catch { return [] }
})

const parsedLicenseChecklist = computed(() => {
  try {
    const data = JSON.parse(detailData.value.licenseChecklist || '{}')
    return [
      { label: t('operation.renovation.licenseBusiness'), checked: !!data.business },
      { label: t('operation.renovation.licenseFire'), checked: !!data.fire },
      { label: t('operation.renovation.licenseHealth'), checked: !!data.health }
    ]
  } catch { return [] }
})

// Form
const initFormData = () => ({
  id: null,
  shopId: null,
  contractId: null,
  merchantId: null,
  brandId: null,
  plannedStartDate: null,
  plannedEndDate: null,
  renovationType: null,
  renovationBudget: null,
  merchantContact: null,
  merchantContactPhone: null,
  renovationDescription: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    keyword: null,
    status: null
  }
})

const formRules = computed(() => ({
  shopId: [{ required: true, message: t('operation.renovation.shopRequired'), trigger: 'change' }],
  contractId: [{ required: true, message: t('operation.renovation.contractRequired'), trigger: 'change' }],
  renovationType: [{ required: true, message: t('operation.renovation.renovationTypeRequired'), trigger: 'change' }],
  merchantContact: [{ required: true, message: t('operation.renovation.merchantContactRequired'), trigger: 'blur' }],
  merchantContactPhone: [{ required: true, message: t('operation.renovation.merchantContactPhoneRequired'), trigger: 'blur' }]
}))

const blueprintReviewRules = computed(() => ({
  result: [{ required: true, message: t('operation.renovation.blueprintResultRequired'), trigger: 'change' }],
  rejectReason: [{
    validator: (rule, value, callback) => {
      if (blueprintReviewForm.value.result === 'REJECTED' && (!value || !value.trim())) {
        callback(new Error(t('operation.renovation.blueprintRejectReasonRequired')))
      } else {
        callback()
      }
    },
    trigger: 'blur'
  }]
}))

const entryRules = computed(() => ({
  renovationManager: [{ required: true, message: t('operation.renovation.renovationManagerPlaceholder'), trigger: 'blur' }],
  renovationManagerPhone: [{ required: true, message: t('operation.renovation.renovationManagerPhonePlaceholder'), trigger: 'blur' }],
  entryNoticeConfirmed: [{
    validator: (rule, value, callback) => {
      if (value !== 1) {
        callback(new Error(t('operation.renovation.entryNoticeRequired')))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }]
}))

const acceptRules = computed(() => ({
  result: [{ required: true, message: t('operation.renovation.acceptResultRequired'), trigger: 'change' }],
  rejectReason: [{
    validator: (rule, value, callback) => {
      if (acceptForm.value.result === 'FAILED' && (!value || !value.trim())) {
        callback(new Error(t('operation.renovation.rejectReasonRequired')))
      } else {
        callback()
      }
    },
    trigger: 'blur'
  }]
}))

const openingRules = computed(() => ({
  openingDate: [{ required: true, message: t('operation.renovation.openingDateRequired'), trigger: 'change' }]
}))

const progressRules = computed(() => ({
  progressStage: [{ required: true, message: t('operation.renovation.progressStageRequired'), trigger: 'change' }]
}))

const rectificationRules = computed(() => ({
  description: [{ required: true, message: t('operation.renovation.rectificationIssueRequired'), trigger: 'blur' }],
  rectificationDeadline: [{ required: true, message: t('operation.renovation.rectificationDeadlineRequired'), trigger: 'change' }]
}))

const { queryParams, form } = toRefs(data)

// --- Helper functions ---

function getStatusLabel(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.label : status || '-'
}

function getStatusTagType(status) {
  const opt = statusOptions.value.find(item => item.value === status)
  return opt ? opt.type : 'info'
}

function getRenovationTypeLabel(type) {
  const opt = renovationTypeOptions.value.find(item => item.value === type)
  return opt ? opt.label : type || '-'
}

function getRenovationTypeTagType(type) {
  const map = { STANDARD: '', SIMPLE: 'success', MAJOR: 'danger' }
  return map[type] || 'info'
}

function parseBlueprintFiles(attachmentsJson) {
  try {
    return JSON.parse(attachmentsJson || '[]')
  } catch { return [] }
}

function formatFileSize(bytes) {
  if (!bytes) return ''
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

function getProgressStageLabel(stage) {
  const opt = progressStageOptions.value.find(item => item.value === stage)
  return opt ? opt.label : stage || '-'
}

function isNodeReached(nodeStatus, currentStatus) {
  if (!currentStatus) return false
  // REVIEW_REJECTED maps to PENDING_REVIEW position (same stage)
  const effectiveStatus = currentStatus === 'REVIEW_REJECTED' ? 'PENDING_REVIEW' : currentStatus
  return statusOrder.indexOf(nodeStatus) <= statusOrder.indexOf(effectiveStatus)
}

function getTimelineNodeType(nodeStatus, currentStatus) {
  if (!currentStatus) return 'info'
  if (currentStatus === 'REVIEW_REJECTED' && nodeStatus === 'PENDING_REVIEW') return 'danger'
  return isNodeReached(nodeStatus, currentStatus) ? 'success' : 'info'
}

// --- 操作列命令分发 ---

function handleCommand(cmd, row) {
  switch (cmd) {
    case 'edit': handleEdit(row); break
    case 'submitBlueprint': handleSubmitBlueprint(row); break
    case 'reviewBlueprint': handleReviewBlueprint(row); break
    case 'approveEntry': handleApproveEntry(row); break
    case 'updateProgress': handleUpdateProgress(row); break
    case 'sendRectification': handleSendRectification(row); break
    case 'completeAccept': handleCompleteAccept(row); break
    case 'confirmOpening': handleConfirmOpening(row); break
    case 'printEntryNotice': handlePrintEntryNotice(row); break
    case 'delete': handleDelete(row); break
  }
}

// --- 打印进场通知 ---
const printEntryNoticeVisible = ref(false)
const printRenovationData = ref(null)
const renovationPrint = usePrintTemplate('RENOVATION_NOTICE')
const renovationPrintData = ref({})

async function handlePrintEntryNotice(row) {
  try {
    const res = await getRenovationById(row.id)
    if (res.code === 200 && res.data) {
      printRenovationData.value = res.data
      await renovationPrint.loadCustomTemplate()
      if (renovationPrint.hasCustomTemplate.value) {
        renovationPrintData.value = renovationPrint.mapData(res.data)
      }
      printEntryNoticeVisible.value = true
    }
  } catch (e) {
    console.error('加载装修详情失败:', e)
  }
}

// --- Load dropdown options ---

function loadActiveContracts() {
  getActiveContractList().then(res => {
    activeContracts.value = res.data || []
  }).catch(() => {})
}

function loadExistingContractIds() {
  getExistingContractIds().then(res => {
    existingContractIdSet.value = new Set((res.data || []).map(String))
  }).catch(() => {})
}

function loadBrandMap() {
  getBrandList().then(res => {
    const map = {}
    ;(res.data || []).forEach(b => { map[String(b.id)] = b.brandName })
    brandMap.value = map
  }).catch(() => {})
}

function loadFeeItems() {
  getActiveFeeItems().then(res => {
    feeItemOptions.value = res.data || []
  }).catch(() => {})
}

function resolveBrandNames(contract) {
  if (!contract) return ''
  const idStr = contract.brandIdStr
  if (idStr) {
    const ids = idStr.split(',').filter(Boolean)
    const names = ids.map(id => brandMap.value[String(id)] || id)
    return names.join('、')
  }
  return contract.brandName || '-'
}

function loadStatistics() {
  getRenovationStatistics().then(res => {
    statistics.value = res.data || {}
  }).catch(() => {})
}

// --- Shop change auto-fill ---

function handleShopChange(shopId) {
  matchedContract.value = {}
  matchedBrandNames.value = ''
  form.value.contractId = null
  form.value.merchantId = null
  form.value.brandId = null
  plannedDateRange.value = null
  form.value.plannedStartDate = null
  form.value.plannedEndDate = null

  if (!shopId) return

  const contracts = shopContracts.value
  if (contracts.length >= 1) {
    selectContract(contracts[0])
  }
}

function handleContractChange(contractId) {
  if (!contractId) {
    matchedContract.value = {}
    matchedBrandNames.value = ''
    form.value.merchantId = null
    form.value.brandId = null
    plannedDateRange.value = null
    form.value.plannedStartDate = null
    form.value.plannedEndDate = null
    return
  }
  const contract = shopContracts.value.find(c => String(c.id) === String(contractId))
  if (contract) selectContract(contract)
}

function selectContract(contract) {
  matchedContract.value = contract
  form.value.contractId = contract.id
  form.value.merchantId = contract.merchantId
  form.value.brandId = contract.brandId
  matchedBrandNames.value = resolveBrandNames(contract)
  if (contract.renovationStart && contract.renovationEnd) {
    plannedDateRange.value = [contract.renovationStart, contract.renovationEnd]
    form.value.plannedStartDate = contract.renovationStart
    form.value.plannedEndDate = contract.renovationEnd
  }
}

function handleDateRangeChange(val) {
  if (val && val.length === 2) {
    form.value.plannedStartDate = val[0]
    form.value.plannedEndDate = val[1]
  } else {
    form.value.plannedStartDate = null
    form.value.plannedEndDate = null
  }
}

function handleEntryDateChange(val) {
  if (val && val.length === 2) {
    entryForm.value.plannedStartDate = val[0]
    entryForm.value.plannedEndDate = val[1]
  } else {
    entryForm.value.plannedStartDate = null
    entryForm.value.plannedEndDate = null
  }
}

// --- Fee helpers ---

function addEntryFee() {
  entryFees.value.push({ feeItemId: null, feeName: '', amount: 0, isRefundable: 0, remark: '' })
}

function handleFeeItemChange(row, val) {
  if (val == null) {
    // 清空选择
    row.feeItemId = null
    row.feeName = ''
    return
  }
  // 尝试匹配已有费用项（id 可能是 String 或 Number，统一用 == 比较）
  const item = feeItemOptions.value.find(fi => fi.id == val)
  if (item) {
    // 选中已有费用项
    row.feeItemId = item.id
    row.feeName = item.itemName
  } else {
    // allow-create: 用户手动输入了自定义费用名
    row.feeItemId = null
    row.feeName = val
  }
}

// --- CRUD operations ---

function getList() {
  loading.value = true
  getRenovationPage(queryParams.value).then(response => {
    renovationList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.status = null
  queryParams.value.pageNum = 1
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
}

function resetForm() {
  form.value = initFormData()
  plannedDateRange.value = null
  matchedContract.value = {}
  matchedBrandNames.value = ''
  if (formRef.value) formRef.value.resetFields()
}

function cancelForm() {
  dialogOpen.value = false
  resetForm()
}

function handleAdd() {
  resetForm()
  dialogOpen.value = true
  dialogTitle.value = t('operation.renovation.addTitle')
}

function handleEdit(row) {
  resetForm()
  const _id = row?.id
  if (!_id) return
  getRenovationById(_id).then(response => {
    const resData = response.data || {}
    form.value = {
      id: resData.id,
      shopId: resData.shopId,
      contractId: resData.contractId,
      merchantId: resData.merchantId,
      brandId: resData.brandId,
      plannedStartDate: resData.plannedStartDate,
      plannedEndDate: resData.plannedEndDate,
      renovationType: resData.renovationType,
      renovationBudget: resData.renovationBudget,
      merchantContact: resData.merchantContact,
      merchantContactPhone: resData.merchantContactPhone,
      renovationDescription: resData.renovationDescription
    }
    const fullContract = activeContracts.value.find(c => String(c.id) === String(resData.contractId))
    matchedContract.value = fullContract || {
      id: resData.contractId,
      contractNo: resData.contractNo || '',
      merchantId: resData.merchantId,
      merchantName: resData.merchantName || '',
      brandId: resData.brandId,
      brandName: resData.brandName || ''
    }
    matchedBrandNames.value = resolveBrandNames(matchedContract.value)
    if (resData.plannedStartDate && resData.plannedEndDate) {
      plannedDateRange.value = [resData.plannedStartDate, resData.plannedEndDate]
    }
    dialogOpen.value = true
    dialogTitle.value = t('operation.renovation.editTitle')
  })
}

function handleView(row) {
  const _id = row?.id
  if (!_id) return
  getRenovationById(_id).then(response => {
    detailData.value = response.data || {}
    detailOpen.value = true
  })
  // Load sub-data
  getRenovationProgress(_id).then(res => {
    detailProgressList.value = res.data || []
  }).catch(() => { detailProgressList.value = [] })
  getRenovationFees(_id).then(res => {
    detailFeeList.value = res.data || []
  }).catch(() => { detailFeeList.value = [] })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateRenovation(form.value).then(() => {
          ElMessage.success(t('operation.renovation.updateSuccess'))
          dialogOpen.value = false
          getList()
          loadStatistics()
        })
      } else {
        createRenovation(form.value).then(() => {
          ElMessage.success(t('operation.renovation.submitSuccess'))
          dialogOpen.value = false
          getList()
          loadStatistics()
          loadExistingContractIds()
        })
      }
    }
  })
}

function handleDelete(row) {
  const _id = row?.id
  if (!_id) return
  ElMessageBox.confirm(t('operation.renovation.deleteConfirm'), t('operation.renovation.deleteWarning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => deleteRenovation(_id)).then(() => {
    getList()
    loadStatistics()
    loadExistingContractIds()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

// --- 提交审图 ---

function handleSubmitBlueprint(row) {
  blueprintId.value = row?.id
  blueprintIsResubmit.value = row?.status === 'REVIEW_REJECTED'
  // 重新提交时预填已有附件
  if (blueprintIsResubmit.value && row?.blueprintAttachments) {
    try {
      blueprintForm.value.blueprintAttachments = JSON.parse(row.blueprintAttachments)
    } catch {
      blueprintForm.value.blueprintAttachments = []
    }
  } else {
    blueprintForm.value.blueprintAttachments = []
  }
  blueprintOpen.value = true
}

function handleBlueprintUploadSuccess(response, file, fileList) {
  if (response && response.code === 200 && response.data) {
    blueprintForm.value.blueprintAttachments.push({
      name: file.name,
      url: response.data,
      size: file.size
    })
  }
}

function handleBlueprintUploadRemove(file) {
  const idx = blueprintForm.value.blueprintAttachments.findIndex(f => f.name === file.name)
  if (idx > -1) {
    blueprintForm.value.blueprintAttachments.splice(idx, 1)
  }
}

function submitBlueprintForm() {
  if (blueprintForm.value.blueprintAttachments.length === 0) {
    ElMessage.warning(t('operation.renovation.blueprintAttachmentsRequired'))
    return
  }
  const payload = {
    blueprintAttachments: JSON.stringify(blueprintForm.value.blueprintAttachments)
  }
  submitBlueprintApi(blueprintId.value, payload).then(() => {
    ElMessage.success(t('operation.renovation.blueprintSubmitSuccess'))
    blueprintOpen.value = false
    getList()
    loadStatistics()
  })
}

// --- 审图审批 ---

function handleReviewBlueprint(row) {
  blueprintReviewId.value = row?.id
  blueprintReviewRow.value = row || {}
  blueprintReviewForm.value = {
    result: 'APPROVED',
    rejectReason: '',
    reviewRemark: ''
  }
  blueprintReviewOpen.value = true
}

function submitBlueprintReview() {
  blueprintReviewFormRef.value.validate(valid => {
    if (valid) {
      const payload = {
        result: blueprintReviewForm.value.result,
        rejectReason: blueprintReviewForm.value.rejectReason,
        reviewRemark: blueprintReviewForm.value.reviewRemark
      }
      reviewBlueprintApi(blueprintReviewId.value, payload).then(() => {
        if (payload.result === 'APPROVED') {
          ElMessage.success(t('operation.renovation.blueprintApproveSuccess'))
        } else {
          ElMessage.success(t('operation.renovation.blueprintRejectSuccess'))
        }
        blueprintReviewOpen.value = false
        getList()
        loadStatistics()
      })
    }
  })
}

// --- 核准进场 ---

function handleApproveEntry(row) {
  entryId.value = row?.id
  entryForm.value = {
    renovationManager: row?.renovationManager || '',
    renovationManagerPhone: row?.renovationManagerPhone || '',
    renovationCompany: row?.renovationCompany || '',
    constructionPermit: row?.constructionPermit || '',
    plannedStartDate: row?.plannedStartDate || null,
    plannedEndDate: row?.plannedEndDate || null,
    entryNoticeConfirmed: row?.entryNoticeConfirmed || 0,
    entryRemark: row?.entryRemark || ''
  }
  // 自动带入计划装修期
  if (row?.plannedStartDate && row?.plannedEndDate) {
    entryPlannedRange.value = [row.plannedStartDate, row.plannedEndDate]
  } else {
    entryPlannedRange.value = null
  }
  // 加载该记录已有的费用
  entryFees.value = []
  if (row?.id) {
    getRenovationFees(row.id).then(res => {
      entryFees.value = res.data || []
    }).catch(() => {})
  }
  entryOpen.value = true
}

function submitEntry() {
  entryFormRef.value.validate(valid => {
    if (valid) {
      approveEntry(entryId.value, entryForm.value).then(() => {
        // Save fees if any
        if (entryFees.value.length > 0) {
          saveRenovationFees(entryId.value, entryFees.value).catch(() => {})
        }
        ElMessage.success(t('operation.renovation.entrySuccess'))
        entryOpen.value = false
        getList()
        loadStatistics()
      })
    }
  })
}

// --- 更新进度 ---

function handleUpdateProgress(row) {
  progressRenovationId.value = row?.id
  progressForm.value = { progressStage: null, description: '' }
  progressOpen.value = true
}

function submitProgress() {
  progressFormRef.value.validate(valid => {
    if (valid) {
      addRenovationProgress(progressRenovationId.value, progressForm.value).then(() => {
        ElMessage.success(t('operation.renovation.progressSuccess'))
        progressOpen.value = false
      })
    }
  })
}

// --- 整改通知 ---

function handleSendRectification(row) {
  rectificationRenovationId.value = row?.id
  rectificationForm.value = { description: '', rectificationDeadline: null }
  rectificationOpen.value = true
}

function submitRectification() {
  rectificationFormRef.value.validate(valid => {
    if (valid) {
      addRectification(rectificationRenovationId.value, rectificationForm.value).then(() => {
        ElMessage.success(t('operation.renovation.rectificationSuccess'))
        rectificationOpen.value = false
      })
    }
  })
}

// --- 完工验收 ---

function handleCompleteAccept(row) {
  acceptingId.value = row?.id
  acceptForm.value = {
    result: 'PASSED',
    rejectReason: '',
    acceptanceRemark: '',
    rectificationDeadline: null,
    checklist: { appearance: false, utility: false, fireSafety: false, safetyEnv: false, cleaning: false }
  }
  acceptOpen.value = true
}

function submitAccept() {
  acceptFormRef.value.validate(valid => {
    if (valid) {
      if (acceptForm.value.result === 'PASSED' && !allChecklistPassed.value) {
        ElMessage.warning(t('operation.renovation.checkAllRequired'))
        return
      }
      const payload = {
        result: acceptForm.value.result,
        rejectReason: acceptForm.value.rejectReason,
        acceptanceRemark: acceptForm.value.acceptanceRemark,
        rectificationDeadline: acceptForm.value.rectificationDeadline,
        acceptanceChecklist: JSON.stringify(acceptForm.value.checklist)
      }
      completeAccept(acceptingId.value, payload).then(() => {
        ElMessage.success(t('operation.renovation.acceptSuccess'))
        acceptOpen.value = false
        getList()
        loadStatistics()
      })
    }
  })
}

// --- 确认开业 ---

function handleConfirmOpening(row) {
  openingId.value = row?.id
  openingForm.value = {
    openingDate: null,
    openingRemark: '',
    license: { business: false, fire: false, health: false }
  }
  openingOpen.value = true
}

function submitOpening() {
  openingFormRef.value.validate(valid => {
    if (valid) {
      if (!openingForm.value.license.business) {
        ElMessage.warning(t('operation.renovation.licenseBusinessRequired'))
        return
      }
      const payload = {
        openingDate: openingForm.value.openingDate,
        openingRemark: openingForm.value.openingRemark,
        licenseChecklist: JSON.stringify(openingForm.value.license)
      }
      confirmOpening(openingId.value, payload).then(() => {
        ElMessage.success(t('operation.renovation.openingSuccess'))
        openingOpen.value = false
        getList()
        loadStatistics()
      })
    }
  })
}

// --- Init ---

onMounted(() => {
  getList()
  loadStatistics()
  loadActiveContracts()
  loadExistingContractIds()
  loadBrandMap()
  loadFeeItems()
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

/* 统计卡片样式 */
.stat-cards {
  margin-bottom: 20px;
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
.stat-card--warning .stat-card__value { color: var(--warning); }
.stat-card--warning .stat-card__icon { color: var(--warning); }
.stat-card--primary .stat-card__value { color: var(--primary); }
.stat-card--primary .stat-card__icon { color: var(--primary); }
.stat-card--success .stat-card__value { color: var(--success); }
.stat-card--success .stat-card__icon { color: var(--success); }
.stat-card--opened .stat-card__value { color: var(--success); font-weight: 800; }
.stat-card--opened .stat-card__icon { color: var(--success); }
.stat-card__sub {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed var(--border-light);
  font-size: 12px;
  color: var(--text-secondary);
}

/* 详情对话框样式 */
.detail-section {
  margin-bottom: 24px;
}
.detail-section__title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}
.timeline-node__title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}
.timeline-node__info {
  font-size: 13px;
  color: var(--text-secondary);
  margin-top: 4px;
}
.timeline-node__user {
  color: var(--text-regular);
}
.timeline-node__remark {
  display: block;
  margin-top: 4px;
  color: var(--danger);
}
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
.form-hint {
  font-size: 12px;
  line-height: 1.4;
  margin-top: 4px;
}
.form-hint--warning {
  color: var(--warning);
}
.opening-tip {
  margin-top: 12px;
  padding: 10px 12px;
  background-color: var(--bg-warning-light);
  border-radius: 4px;
  color: var(--warning);
  font-size: 13px;
  line-height: 1.6;
}

/* 验收检查项 */
.checklist-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.checklist-group .el-checkbox {
  display: flex;
  align-items: flex-start;
}
.checklist-label {
  font-weight: 500;
  margin-right: 6px;
}
.checklist-desc {
  font-size: 12px;
  color: var(--text-secondary);
}
.checklist-result {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.checklist-result__item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

/* 审图文件列表 */
.blueprint-files-section {
  padding: 0 20px;
}
.blueprint-file-item {
  display: flex;
  align-items: center;
  padding: 4px 0;
  font-size: 13px;
}
.blueprint-file-link {
  color: var(--primary);
  text-decoration: none;
}
.blueprint-file-link:hover {
  text-decoration: underline;
}

/* 费用表格 */
.fee-table-container {
  padding: 0 0 0 110px;
}
.fee-summary {
  text-align: right;
  padding: 8px 0;
  font-size: 14px;
  color: var(--text-primary);
}
</style>

<style lang="scss">
.table-inner-popper {
  z-index: 9999 !important;
}
.detail-dialog {
  .el-dialog__body {
    max-height: calc(90vh - 110px);
    overflow-y: auto;
    padding-top: 12px;
  }
}
</style>
