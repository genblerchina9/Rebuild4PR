<template>
  <div class="page-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.policy.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.negotiation.contentPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.intention.merchant')" prop="merchantId">
        <el-select v-model="queryParams.merchantId" :placeholder="t('common.all')" clearable filterable style="width: 150px">
          <el-option v-for="m in merchantOptions" :key="m.id" :label="m.merchantName" :value="m.id" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.negotiation.brand')" prop="brandId">
        <el-select v-model="queryParams.brandId" :placeholder="t('common.all')" clearable filterable style="width: 150px">
          <el-option v-for="b in brandOptions" :key="b.id" :label="b.brandName" :value="b.id" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.negotiation.method')" prop="negotiationType">
        <el-select v-model="queryParams.negotiationType" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.negotiation.result')" prop="result">
        <el-select v-model="queryParams.result" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
        <el-button :icon="Refresh" @click="resetQuery">{{ t('common.reset') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain :icon="Plus" @click="handleAdd" v-hasPermi="['merchant:negotiation:add']">{{ t('common.add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain :icon="Delete" :disabled="multiple" @click="handleBatchDelete" v-hasPermi="['merchant:negotiation:remove']">{{ t('common.delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button :icon="showSearch ? 'View' : 'Hide'" @click="showSearch = !showSearch">{{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="negotiationList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="t('merchant.intention.merchant')" align="center" prop="merchantName" min-width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.brand')" align="center" prop="brandName" min-width="100" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.shop')" align="center" prop="assetName" min-width="100" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.round')" align="center" width="90">
        <template #default="{ row }">
          <el-tag v-if="row.negotiationRound" size="small" :type="roundTagType(row.negotiationRound)">{{ getRoundLabel(row.negotiationRound) }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.method')" align="center" prop="negotiationType" width="100" sortable>
        <template #default="scope">
          <el-tag size="small">{{ getTypeLabel(scope.row.negotiationType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.date')" align="center" width="170">
        <template #default="scope">
          {{ formatDateTime(scope.row.negotiationDate) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.content')" align="left" prop="negotiationContent" min-width="200" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.negotiation.agreementStatus')" align="center" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.agreementStatus" size="small" :type="agreementTagType(row.agreementStatus)">{{ getAgreementLabel(row.agreementStatus) }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.result')" align="center" width="100" sortable>
        <template #default="scope">
          <el-tag :type="getResultTagType(scope.row.result)" size="small">{{ getResultLabel(scope.row.result) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.successRate')" align="center" width="80" sortable>
        <template #default="scope">
          {{ scope.row.probability != null ? scope.row.probability + '%' : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.negotiation.responsible')" align="center" prop="negotiator" width="100" sortable show-overflow-tooltip />
      <el-table-column :label="t('common.status')" align="center" width="80" sortable>
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? t('common.enable') : t('common.disable') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['merchant:negotiation:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="hasAnyPermission(['merchant:negotiation:edit'])">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="createIntention" v-if="!scope.row.intentionId && hasAnyPermission(['merchant:intention:add'])">
                    <Icon name="FileText" :size="14" style="margin-right: 6px; color: var(--success);" />
                    {{ t('merchant.negotiation.createIntention') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="hasAnyPermission(['merchant:negotiation:remove'])">
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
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
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 添加或修改洽谈对话框（分区布局） -->
    <el-dialog
      :title="dialogTitle"
      v-model="dialogOpen"
      width="900px"
      append-to-body
      destroy-on-close
      :close-on-click-modal="false"
      class="negotiation-form-dialog"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <!-- Section 1: 基本信息 -->
        <div class="form-section">
          <div class="section-title">{{ t('merchant.negotiation.sectionBasic') }}</div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('merchant.intention.merchant')" prop="merchantId">
                <el-select v-model="form.merchantId" :placeholder="t('merchant.negotiation.selectMerchant')" filterable clearable style="width: 100%" :loading="loadingMerchants" :teleported="false">
                  <el-option v-for="m in merchantOptions" :key="m.id" :label="m.merchantName" :value="m.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.brand')">
                <el-select v-model="form.brandIds" :placeholder="t('common.selectPlaceholder')" filterable clearable multiple collapse-tags collapse-tags-tooltip style="width: 100%" :loading="loadingBrands" :teleported="false">
                  <el-option v-for="brand in brandOptions" :key="brand.id" :label="brand.brandName" :value="brand.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.shop')">
                <el-select v-model="form.assetIds" :placeholder="t('merchant.negotiation.shopPlaceholder')" filterable clearable multiple collapse-tags collapse-tags-tooltip style="width: 100%" :loading="loadingShops" :teleported="false">
                  <el-option v-for="shop in shopOptions" :key="shop.id" :label="shop.shopName" :value="shop.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.method')" prop="negotiationType">
                <el-select v-model="form.negotiationType" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false" @change="handleTypeChange">
                  <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.date')" prop="negotiationDate">
                <el-date-picker v-model="form.negotiationDate" type="datetime" :placeholder="t('merchant.negotiation.selectDate')" style="width: 100%" value-format="YYYY-MM-DDTHH:mm:ss" :teleported="false" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.round')">
                <el-select v-model="form.negotiationRound" :placeholder="t('merchant.negotiation.roundPlaceholder')" clearable style="width: 100%" :teleported="false">
                  <el-option v-for="item in roundOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.locationType')">
                <el-select v-model="form.locationType" :placeholder="t('merchant.negotiation.locationTypePlaceholder')" clearable style="width: 100%" :teleported="false">
                  <el-option v-for="item in locationTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.location')">
                <el-input v-model="form.location" :placeholder="t('merchant.negotiation.locationPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.responsible')">
                <el-input v-model="form.negotiator" :placeholder="t('merchant.negotiation.responsiblePlaceholder')" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.participants')">
                <el-input v-model="form.participants" :placeholder="t('merchant.negotiation.participantsPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- Section 2: 带看信息 -->
        <div class="form-section" v-if="showViewingSection">
          <div class="section-title">
            {{ t('merchant.negotiation.sectionViewing') }}
            <el-switch v-if="form.negotiationType !== 'VISIT'" v-model="viewingEnabled" size="small" style="margin-left: 12px;" />
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.viewingShops')">
                <el-select v-model="form.viewingAssetIds" :placeholder="t('merchant.negotiation.viewingShopsPlaceholder')" filterable clearable multiple collapse-tags collapse-tags-tooltip style="width: 100%" :loading="loadingShops" :teleported="false">
                  <el-option v-for="shop in shopOptions" :key="shop.id" :label="shop.shopName" :value="shop.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.viewingResult')">
                <el-select v-model="form.viewingResult" :placeholder="t('merchant.negotiation.viewingResultPlaceholder')" clearable style="width: 100%" :teleported="false">
                  <el-option v-for="item in viewingResultOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('merchant.negotiation.siteEvaluation')">
                <el-input v-model="form.siteEvaluation" type="textarea" :rows="3" :placeholder="t('merchant.negotiation.siteEvaluationPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('merchant.negotiation.viewingRemark')">
                <el-input v-model="form.viewingRemark" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.viewingRemarkPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- Section 3: 洽谈核心内容 -->
        <div class="form-section">
          <div class="section-title">{{ t('merchant.negotiation.sectionCore') }}</div>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('merchant.negotiation.content')" prop="negotiationContent">
                <el-input v-model="form.negotiationContent" type="textarea" :rows="3" :placeholder="t('merchant.negotiation.contentPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('merchant.negotiation.ourOffer')">
                <el-input v-model="form.ourOffer" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.ourOfferPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('merchant.negotiation.merchantDemand')">
                <el-input v-model="form.merchantRequirements" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.merchantDemandPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('merchant.negotiation.disputes')">
                <el-input v-model="form.disputes" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.disputesPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('merchant.negotiation.agreementStatus')">
                <el-select v-model="form.agreementStatus" :placeholder="t('merchant.negotiation.agreementStatusPlaceholder')" clearable style="width: 100%" :teleported="false">
                  <el-option v-for="item in agreementOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- Section 4: 结果与后续 -->
        <div class="form-section">
          <div class="section-title">{{ t('merchant.negotiation.sectionFollowUp') }}</div>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item :label="t('merchant.negotiation.result')" prop="result">
                <el-select v-model="form.result" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                  <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.negotiation.successRate')">
                <el-input-number v-model="form.probability" :min="0" :max="100" controls-position="right" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item :label="t('merchant.negotiation.followUpDate')">
                <el-date-picker v-model="form.followUpDate" type="date" :placeholder="t('merchant.negotiation.selectDate')" style="width: 100%" value-format="YYYY-MM-DD" :teleported="false" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('merchant.negotiation.nextPlan')">
                <el-input v-model="form.nextSteps" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.nextPlanPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item :label="t('common.remark')">
                <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('merchant.negotiation.remarkPlaceholder')" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitLoading">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>

    <!-- 从洽谈创建意向弹窗 -->
    <IntentionFormDialog
      v-model="intentionDialogVisible"
      :shop-list="currentNegotiationShopList"
      :negotiation-data="currentNegotiationData"
      @success="handleIntentionCreated"
    />

    <!-- 洽谈详情对话框 -->
    <el-dialog :title="t('merchant.negotiation.negotiationDetail')" v-model="detailOpen" width="800px" append-to-body class="negotiation-detail-dialog">
      <div v-loading="detailLoading" class="detail-content">
        <!-- 基本信息 -->
        <div class="detail-section">
          <div class="detail-section-title">{{ t('merchant.negotiation.sectionBasic') }}</div>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.intention.merchant')">{{ detailData.merchantName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.brand')">{{ detailData.brandName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.shop')">{{ detailData.assetName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.round')">
              <el-tag v-if="detailData.negotiationRound" size="small" :type="roundTagType(detailData.negotiationRound)">{{ getRoundLabel(detailData.negotiationRound) }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.method')">{{ getTypeLabel(detailData.negotiationType) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.date')">{{ formatDateTime(detailData.negotiationDate) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.locationType')">
              <span v-if="detailData.locationType">{{ getLocationTypeLabel(detailData.locationType) }}</span>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.location')">{{ detailData.location || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.responsible')">{{ detailData.negotiator || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.participants')">{{ detailData.participants || '-' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 带看信息 -->
        <div class="detail-section" v-if="hasViewingData">
          <div class="detail-section-title">{{ t('merchant.negotiation.sectionViewing') }}</div>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.negotiation.viewingShops')" :span="2">
              <span v-if="detailData.viewingAssetNames && detailData.viewingAssetNames.length">{{ detailData.viewingAssetNames.join('、') }}</span>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.viewingResult')">
              <el-tag v-if="detailData.viewingResult" size="small" :type="viewingResultTagType(detailData.viewingResult)">{{ getViewingResultLabel(detailData.viewingResult) }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.siteEvaluation')">
              <div class="text-content">{{ detailData.siteEvaluation || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.viewingRemark')" :span="2">
              <div class="text-content">{{ detailData.viewingRemark || '-' }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 洽谈核心内容 -->
        <div class="detail-section">
          <div class="detail-section-title">{{ t('merchant.negotiation.sectionCore') }}</div>
          <el-descriptions :column="1" border>
            <el-descriptions-item :label="t('merchant.negotiation.content')">
              <div class="text-content">{{ detailData.negotiationContent || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.ourOffer')" v-if="detailData.ourOffer">
              <div class="text-content">{{ detailData.ourOffer }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.merchantDemand')" v-if="detailData.merchantRequirements">
              <div class="text-content">{{ detailData.merchantRequirements }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.disputes')" v-if="detailData.disputes">
              <div class="text-content">{{ detailData.disputes }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.agreementStatus')">
              <el-tag v-if="detailData.agreementStatus" size="small" :type="agreementTagType(detailData.agreementStatus)">{{ getAgreementLabel(detailData.agreementStatus) }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 结果与后续 -->
        <div class="detail-section">
          <div class="detail-section-title">{{ t('merchant.negotiation.sectionFollowUp') }}</div>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.negotiation.result')">
              <el-tag :type="getResultTagType(detailData.result)" size="small">{{ getResultLabel(detailData.result) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.successRate')">{{ detailData.probability != null ? detailData.probability + '%' : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.followUpDate')">{{ detailData.followUpDate || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.status')">
              <el-tag :type="detailData.status === 1 ? 'success' : 'danger'" size="small">{{ detailData.status === 1 ? t('common.enable') : t('common.disable') }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.negotiation.nextPlan')" :span="2" v-if="detailData.nextSteps">
              <div class="text-content">{{ detailData.nextSteps }}</div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('common.remark')" :span="2" v-if="detailData.remark">{{ detailData.remark }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detailData.createTime) }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.updateTime')">{{ formatDateTime(detailData.updateTime) }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantNegotiation">
import { ref, reactive, computed, toRefs } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Delete } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
import { hasAnyPermission } from '@/utils/auth'
import {
  getNegotiationPage, getNegotiationById,
  createNegotiation, updateNegotiation,
  deleteNegotiation, updateNegotiationStatus
} from '@/api/merchant/negotiation'
import { getMerchantList } from '@/api/merchant/info'
import { getShopsWithPolicy } from '@/api/asset/shop'
import IntentionFormDialog from '@/views/merchant/intention/components/IntentionFormDialog.vue'

const { t } = useI18n()
const route = useRoute()
const formRef = ref(null)
const queryFormRef = ref(null)

const negotiationList = ref([])
const dialogOpen = ref(false)
const detailOpen = ref(false)
const detailLoading = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const loadingBrands = ref(false)
const brandOptions = ref([])
const loadingMerchants = ref(false)
const merchantOptions = ref([])
const loadingShops = ref(false)
const shopOptions = ref([])
const intentionDialogVisible = ref(false)
const currentNegotiationData = ref(null)
const currentNegotiationShopList = ref([])
const submitLoading = ref(false)
const viewingEnabled = ref(false)

const loadBrands = async () => {
  loadingBrands.value = true
  try {
    const { default: request } = await import('@/utils/request')
    const res = await request({ url: '/merchant/brand/scene/NEGOTIATION', method: 'get' })
    brandOptions.value = res.data || []
  } catch (e) {
    brandOptions.value = []
  } finally {
    loadingBrands.value = false
  }
}

const loadMerchants = async () => {
  loadingMerchants.value = true
  try {
    const res = await getMerchantList()
    merchantOptions.value = res.data || []
  } catch (e) {
    merchantOptions.value = []
  } finally {
    loadingMerchants.value = false
  }
}

const loadShops = async () => {
  loadingShops.value = true
  try {
    const res = await getShopsWithPolicy()
    shopOptions.value = res.data || []
  } catch (e) {
    shopOptions.value = []
  } finally {
    loadingShops.value = false
  }
}
const total = ref(0)
const dialogTitle = ref('')
const detailData = ref({})

// 洽谈方式选项
const typeOptions = computed(() => [
  { label: t('merchant.negotiation.methodVisit'), value: 'VISIT' },
  { label: t('merchant.negotiation.methodPhone'), value: 'PHONE' },
  { label: t('merchant.negotiation.methodOnline'), value: 'ONLINE' },
  { label: t('merchant.negotiation.methodFace'), value: 'FACE_TO_FACE' },
  { label: t('merchant.negotiation.methodWechat'), value: 'WECHAT' },
  { label: t('merchant.negotiation.methodEmail'), value: 'EMAIL' },
  { label: t('merchant.negotiation.methodOther'), value: 'OTHER' }
])

// 洽谈结果选项
const resultOptions = computed(() => [
  { label: t('merchant.negotiation.resultContinue'), value: 'CONTINUE' },
  { label: t('merchant.negotiation.resultNegotiating'), value: 'NEGOTIATE' },
  { label: t('merchant.negotiation.resultSigned'), value: 'SIGN' },
  { label: t('merchant.negotiation.resultTerminated'), value: 'TERMINATE' },
  { label: t('merchant.negotiation.resultVisited'), value: 'VISITED' },
  { label: t('merchant.negotiation.resultInterested'), value: 'INTERESTED' },
  { label: t('merchant.negotiation.resultNegotiating'), value: 'NEGOTIATING' },
  { label: t('merchant.negotiation.resultNoInterest'), value: 'NO_INTEREST' }
])

// 洽谈轮次选项
const roundOptions = computed(() => [
  { label: t('merchant.negotiation.roundFirst'), value: 'FIRST' },
  { label: t('merchant.negotiation.roundSecond'), value: 'SECOND' },
  { label: t('merchant.negotiation.roundFinal'), value: 'FINAL' }
])

// 地点类型选项
const locationTypeOptions = computed(() => [
  { label: t('merchant.negotiation.locationTypeOnSite'), value: 'ON_SITE' },
  { label: t('merchant.negotiation.locationTypeMeetingRoom'), value: 'MEETING_ROOM' },
  { label: t('merchant.negotiation.locationTypeOther'), value: 'OTHER' },
  { label: t('merchant.negotiation.locationTypeMeetingRoom'), value: 'OFFICE' }
])

// 带看结果选项
const viewingResultOptions = computed(() => [
  { label: t('merchant.negotiation.viewingResultVeryInterested'), value: 'VERY_INTERESTED' },
  { label: t('merchant.negotiation.viewingResultGeneral'), value: 'GENERAL' },
  { label: t('merchant.negotiation.viewingResultNotInterested'), value: 'NOT_INTERESTED' }
])

// 达成情况选项
const agreementOptions = computed(() => [
  { label: t('merchant.negotiation.agreementNone'), value: 'NONE' },
  { label: t('merchant.negotiation.agreementPreliminary'), value: 'PRELIMINARY' },
  { label: t('merchant.negotiation.agreementFull'), value: 'FULL' },
  { label: t('merchant.negotiation.agreementPending'), value: 'PENDING' },
  { label: t('merchant.negotiation.agreementAgreed'), value: 'AGREED' }
])

// 带看区域是否显示
const showViewingSection = computed(() => {
  return form.value.negotiationType === 'VISIT' || viewingEnabled.value
})

// 详情是否有带看数据
const hasViewingData = computed(() => {
  return detailData.value.viewingAssetIds || detailData.value.viewingResult || detailData.value.siteEvaluation || detailData.value.viewingRemark
})

const getTypeLabel = (val) => {
  const item = typeOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getResultLabel = (val) => {
  const item = resultOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getRoundLabel = (val) => {
  const item = roundOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getLocationTypeLabel = (val) => {
  const item = locationTypeOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getViewingResultLabel = (val) => {
  const item = viewingResultOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const getAgreementLabel = (val) => {
  const item = agreementOptions.value.find(i => i.value === val)
  return item ? item.label : val || '-'
}

const roundTagType = (val) => {
  const map = { FIRST: 'primary', SECOND: 'warning', FINAL: 'danger' }
  return map[val] || 'info'
}

const getResultTagType = (val) => {
  const map = { CONTINUE: 'warning', NEGOTIATE: '', SIGN: 'success', TERMINATE: 'danger', VISITED: 'primary', INTERESTED: 'success', NEGOTIATING: '', NO_INTEREST: 'danger' }
  return map[val] || 'info'
}

const viewingResultTagType = (val) => {
  const map = { VERY_INTERESTED: 'success', GENERAL: 'warning', NOT_INTERESTED: 'danger' }
  return map[val] || 'info'
}

const agreementTagType = (val) => {
  const map = { NONE: 'danger', PRELIMINARY: 'warning', FULL: 'success', PENDING: 'info', AGREED: 'success' }
  return map[val] || 'info'
}

const handleTypeChange = (val) => {
  if (val !== 'VISIT') {
    viewingEnabled.value = false
  }
}

const initFormData = () => ({
  id: null,
  merchantId: null,
  brandIds: [],
  assetIds: [],
  negotiationType: 'VISIT',
  negotiationDate: null,
  negotiationRound: null,
  locationType: null,
  location: null,
  participants: null,
  viewingAssetIds: [],
  viewingResult: null,
  siteEvaluation: null,
  viewingRemark: null,
  negotiationContent: null,
  merchantRequirements: null,
  proposedSolution: null,
  ourOffer: null,
  disputes: null,
  agreementStatus: null,
  nextSteps: null,
  result: 'CONTINUE',
  probability: 0,
  negotiator: null,
  followUpDate: null,
  sortOrder: 0,
  status: 1,
  remark: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    merchantId: null,
    brandId: null,
    negotiationType: null,
    result: null,
    assetId: null
  },
  rules: {
    merchantId: [{ required: true, message: () => t('merchant.negotiation.merchantRequired'), trigger: 'change' }],
    negotiationType: [{ required: true, message: () => t('merchant.negotiation.methodRequired'), trigger: 'change' }]
  }
})

const { queryParams, form, rules } = toRefs(data)

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const mi = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${mi}`
}

function getList() {
  loading.value = true
  getNegotiationPage(queryParams.value).then(response => {
    negotiationList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
  }).catch(() => {}).finally(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.page = 1
  getList()
}

function resetQuery() {
  queryParams.value = { page: 1, size: 10, keyword: null, merchantId: null, brandId: null, negotiationType: null, result: null }
  if (queryFormRef.value) queryFormRef.value.resetFields()
  getList()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function handleAdd() {
  form.value = initFormData()
  viewingEnabled.value = false
  dialogOpen.value = true
  dialogTitle.value = t('merchant.negotiation.addNegotiation')
}

function handleView(row) {
  detailLoading.value = true
  detailOpen.value = true
  getNegotiationById(row.id).then(response => {
    detailData.value = response.data || {}
  }).catch(() => {
    detailData.value = {}
  }).finally(() => {
    detailLoading.value = false
  })
}

function handleUpdate(row) {
  getNegotiationById(row.id).then(response => {
    const data = response.data || {}
    // 编辑时把 assetId 转为 assetIds 数组供多选组件使用
    data.assetIds = data.assetId ? [data.assetId] : []
    // 编辑时把 brandId 逗号分隔字符串转为 brandIds 数组
    data.brandIds = data.brandId ? String(data.brandId).split(',').filter(id => id) : []
    // 解析 viewingAssetIds JSON 为数组
    if (data.viewingAssetIds) {
      try {
        data.viewingAssetIds = JSON.parse(data.viewingAssetIds)
      } catch (e) {
        data.viewingAssetIds = []
      }
    } else {
      data.viewingAssetIds = []
    }
    form.value = data
    viewingEnabled.value = !!(data.viewingAssetIds?.length || data.viewingResult)
    dialogOpen.value = true
    dialogTitle.value = t('merchant.negotiation.editNegotiation')
  })
}

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitLoading.value = true

    const prepareData = (baseData) => {
      const submitData = { ...baseData }
      // viewingAssetIds 数组转 JSON
      if (Array.isArray(submitData.viewingAssetIds)) {
        submitData.viewingAssetIds = submitData.viewingAssetIds.length > 0
          ? JSON.stringify(submitData.viewingAssetIds)
          : null
      }
      // brandIds 数组转逗号分隔字符串
      if (Array.isArray(submitData.brandIds)) {
        submitData.brandId = submitData.brandIds.length > 0 ? submitData.brandIds.join(',') : null
        delete submitData.brandIds
      }
      return submitData
    }

    if (form.value.id != null) {
      // 编辑模式
      const editData = prepareData(form.value)
      editData.assetId = editData.assetIds?.[0] || null
      delete editData.assetIds
      delete editData.viewingAssetNames
      updateNegotiation(editData).then(() => {
        ElMessage.success(t('merchant.common.editSuccess'))
        dialogOpen.value = false
        getList()
      }).finally(() => {
        submitLoading.value = false
      })
    } else {
      // 新增模式：为每个铺位创建一条洽谈记录
      const assetIds = form.value.assetIds || []
      const baseData = prepareData(form.value)
      delete baseData.assetIds
      delete baseData.viewingAssetNames

      if (assetIds.length === 0) {
        createNegotiation({ ...baseData, assetId: null }).then(() => {
          ElMessage.success(t('merchant.common.addSuccess'))
          dialogOpen.value = false
          getList()
        }).finally(() => {
          submitLoading.value = false
        })
      } else {
        Promise.all(assetIds.map(assetId => createNegotiation({ ...baseData, assetId }))).then(() => {
          ElMessage.success(assetIds.length > 1
            ? t('merchant.negotiation.batchCreateSuccess', { count: assetIds.length })
            : t('merchant.common.addSuccess'))
          dialogOpen.value = false
          getList()
        }).catch(() => {
          ElMessage.error(t('merchant.negotiation.addFailed'))
        }).finally(() => {
          submitLoading.value = false
        })
      }
    }
  })
}

function handleCommand(command, row) {
  if (command === 'edit') {
    handleUpdate(row)
  } else if (command === 'delete') {
    handleDelete(row)
  } else if (command === 'createIntention') {
    handleCreateIntentionFromNeg(row)
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(t('merchant.negotiation.deleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return deleteNegotiation(row.id)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch((err) => {
    if (err !== 'cancel' && err !== 'close') {
      console.error('Delete failed:', err)
    }
  })
}

function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning(t('merchant.common.selectDataFirst'))
    return
  }
  ElMessageBox.confirm(t('merchant.negotiation.batchDeleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return Promise.all(ids.value.map(id => deleteNegotiation(id)))
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch((err) => {
    if (err !== 'cancel' && err !== 'close') {
      console.error('Batch delete failed:', err)
    }
  })
}

function handleCreateIntentionFromNeg(row) {
  currentNegotiationData.value = {
    id: row.id,
    merchantId: row.merchantId,
    merchantName: row.merchantName,
    brandId: row.brandId,
    brandName: row.brandName,
    assetId: row.assetId
  }
  if (row.assetId) {
    currentNegotiationShopList.value = [{ id: row.assetId, shopName: row.assetName || row.assetId }]
  } else {
    currentNegotiationShopList.value = []
  }
  intentionDialogVisible.value = true
}

function handleIntentionCreated() {
  currentNegotiationData.value = null
  intentionDialogVisible.value = false
  getList()
}

// 从工作台跳转时，预设铺位过滤条件
if (route.query.assetId) {
  queryParams.value.assetId = route.query.assetId
}

// 初始化
getList()
loadBrands()
loadMerchants()
loadShops()
</script>

<style lang="scss" scoped>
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
.text-content {
  white-space: pre-wrap;
  line-height: 1.6;
}
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
.form-section {
  margin-bottom: 12px;
  &:last-child {
    margin-bottom: 0;
  }
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 8px 0;
  margin-bottom: 12px;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
}
.detail-content {
  max-height: 70vh;
  overflow-y: auto;
}
.detail-section {
  margin-bottom: 20px;
  &:last-child {
    margin-bottom: 0;
  }
}
.detail-section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 8px 0;
  margin-bottom: 12px;
  border-bottom: 1px solid var(--border-light);
}
</style>

<style lang="scss">
.negotiation-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
.negotiation-detail-dialog {
  .el-dialog__body {
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
