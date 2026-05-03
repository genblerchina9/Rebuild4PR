<template>
  <div class="page-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.info.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.info.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.info.merchantType')" prop="merchantType">
        <el-select v-model="queryParams.merchantType" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option
            v-for="item in merchantTypeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.info.merchantStatus')" prop="merchantStatus">
        <el-select v-model="queryParams.merchantStatus" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option
            v-for="item in merchantStatusOptions"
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
          v-hasPermi="['merchant:info:add']"
        ><Plus class="el-icon--left" />{{ t('common.add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :disabled="multiple"
          @click="handleBatchDelete"
          v-hasPermi="['merchant:info:remove']"
        ><Trash2 class="el-icon--left" />{{ t('common.delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="merchantList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="t('merchant.info.merchantName')" align="center" prop="merchantName" min-width="140" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.info.merchantCode')" align="center" prop="merchantCode" min-width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.info.merchantType')" align="center" prop="merchantType" width="100" sortable>
        <template #default="scope">
          <el-tag v-if="scope.row.merchantType" :type="getMerchantTypeTag(scope.row.merchantType)" size="small">
            {{ getMerchantTypeLabel(scope.row.merchantType) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.info.merchantLevel')" align="center" prop="merchantLevel" width="100" sortable>
        <template #default="scope">
          <el-tag v-if="scope.row.merchantLevel" :type="getMerchantLevelType(scope.row.merchantLevel)" size="small">
            {{ getMerchantLevelLabel(scope.row.merchantLevel) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.info.merchantStatus')" align="center" prop="merchantStatus" width="100" sortable>
        <template #default="scope">
          <el-tag v-if="scope.row.merchantStatus" :type="getMerchantStatusTag(scope.row.merchantStatus)" size="small">
            {{ getMerchantStatusLabel(scope.row.merchantStatus) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.info.contactPerson')" align="center" prop="contactPerson" width="100" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.info.contactPhone')" align="center" prop="contactPhone" width="130" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.info.isPreferred')" align="center" prop="isPreferred" width="70">
        <template #default="scope">
          <el-tag :type="scope.row.isPreferred === 1 ? 'success' : 'info'" size="small">
            {{ scope.row.isPreferred === 1 ? t('common.yes') : t('common.no') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.status')" align="center" prop="status" width="70" sortable>
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? t('common.enable') : t('common.disable') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" align="center" prop="createTime" width="170" sortable>
        <template #default="scope">
          <span>{{ formatDateTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['merchant:info:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(command) => handleCommand(command, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="hasAnyPermission(['merchant:info:edit'])">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="hasAnyPermission(['merchant:info:remove'])">
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="enable" v-if="scope.row.status === 0" divided>{{ t('common.enable') }}</el-dropdown-item>
                  <el-dropdown-item command="disable" v-if="scope.row.status === 1" divided>{{ t('common.disable') }}</el-dropdown-item>
                  <el-dropdown-item command="setPreferred" v-if="scope.row.isPreferred === 0">{{ t('merchant.info.setPreferred') }}</el-dropdown-item>
                  <el-dropdown-item command="cancelPreferred" v-if="scope.row.isPreferred === 1">{{ t('merchant.info.cancelPreferred') }}</el-dropdown-item>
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

    <!-- 添加或修改商户对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body destroy-on-close>
      <el-form ref="merchantRef" :model="form" :rules="rules" label-width="100px">
        <el-tabs v-model="activeTab">
          <!-- Tab1: 基本信息 -->
          <el-tab-pane :label="t('merchant.info.tabBasic')" name="basic">
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.merchantName')" prop="merchantName">
                  <el-input v-model="form.merchantName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.merchantName')" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.merchantCode')" :prop="merchantCodeConfig?.genMode === 'MANUAL' ? 'merchantCode' : undefined">
                  <el-input
                    v-if="form.id"
                    :model-value="form.merchantCode"
                    disabled
                  />
                  <el-input
                    v-else-if="merchantCodeConfig?.genMode === 'MANUAL'"
                    v-model="form.merchantCode"
                    :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.merchantCode')"
                  />
                  <el-input
                    v-else
                    :placeholder="t('merchant.info.autoGenerateCode')"
                    disabled
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.merchantLevel')" prop="merchantLevel">
                  <el-select v-model="form.merchantLevel" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.merchantLevel')" style="width: 100%" :teleported="false">
                    <el-option
                      v-for="dict in merchantLevelOptions"
                      :key="dict.value"
                      :label="dict.label"
                      :value="dict.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.industry')" prop="industryId">
                  <el-select v-model="form.industryId" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                    <el-option
                      v-for="item in industryOptions"
                      :key="item.id"
                      :label="item.name"
                      :value="item.id"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.contactPerson')" prop="contactPerson">
                  <el-input v-model="form.contactPerson" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.contactPerson')" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.contactPhone')" prop="contactPhone">
                  <el-input v-model="form.contactPhone" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.contactPhone')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.contactEmail')" prop="contactEmail">
                  <el-input v-model="form.contactEmail" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.contactEmail')" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.foundingYear')" prop="foundingYear">
                  <el-input-number v-model="form.foundingYear" :min="1900" :max="2100" controls-position="right" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.info.headquarters')" prop="headquarters">
                  <el-input v-model="form.headquarters" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.headquarters')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.info.website')" prop="website">
                  <el-input v-model="form.website" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.website')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.info.merchantDescription')" prop="merchantDescription">
                  <el-input v-model="form.merchantDescription" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.merchantDescription')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.preferredMerchant')" prop="isPreferred">
                  <el-switch v-model="form.isPreferred" :active-value="1" :inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.alternativeMerchant')" prop="isAlternative">
                  <el-switch v-model="form.isAlternative" :active-value="1" :inactive-value="0" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.sortOrder')" prop="sortOrder">
                  <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('common.status')" prop="status">
                  <el-radio-group v-model="form.status">
                    <el-radio :value="1">{{ t('common.enable') }}</el-radio>
                    <el-radio :value="0">{{ t('common.disable') }}</el-radio>
                  </el-radio-group>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('common.remark')" prop="remark">
                  <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('common.remark')" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>

          <!-- Tab2: 企业信息 -->
          <el-tab-pane :label="t('merchant.info.tabEnterprise')" name="enterprise">
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.merchantType')" prop="merchantType">
                  <el-select v-model="form.merchantType" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.merchantType')" style="width: 100%" :teleported="false">
                    <el-option
                      v-for="item in merchantTypeOptions"
                      :key="item.value"
                      :label="item.label"
                      :value="item.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.legalPerson')" prop="legalPerson">
                  <el-input v-model="form.legalPerson" :placeholder="t('merchant.info.legalPersonPlaceholder')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.businessLicense')" prop="businessLicense">
                  <el-input v-model="form.businessLicense" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.businessLicense')" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.registeredCapital')" prop="registeredCapital">
                  <el-input-number v-model="form.registeredCapital" :min="0" :precision="2" controls-position="right" :placeholder="t('merchant.info.registeredCapitalUnit')" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.establishedDate')" prop="establishedDate">
                  <el-date-picker
                    v-model="form.establishedDate"
                    type="date"
                    value-format="YYYY-MM-DD"
                    :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.establishedDate')"
                    style="width: 100%"
                    :teleported="false"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label=" " :colon="false">&nbsp;</el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.info.businessScope')" prop="businessScope">
                  <el-input v-model="form.businessScope" type="textarea" :rows="3" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.businessScope')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.info.registeredAddress')" prop="registeredAddress">
                  <el-input v-model="form.registeredAddress" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.registeredAddress')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.info.officeAddress')" prop="officeAddress">
                  <el-input v-model="form.officeAddress" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.officeAddress')" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>

          <!-- Tab3: 财务信息 -->
          <el-tab-pane :label="t('merchant.info.tabFinance')" name="finance">
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.bankName')" prop="bankName">
                  <el-input v-model="form.bankName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.bankName')" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.bankAccount')" prop="bankAccount">
                  <el-input v-model="form.bankAccount" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.bankAccount')" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.accountName')" prop="accountName">
                  <el-input v-model="form.accountName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.accountName')" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.taxNumber')" prop="taxNumber">
                  <el-input v-model="form.taxNumber" :placeholder="t('merchant.common.pleaseInput') + t('merchant.info.taxNumber')" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>

          <!-- Tab4: 业务信息 -->
          <el-tab-pane :label="t('merchant.info.tabBusiness')" name="business">
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.relatedBrand')">
                  <el-select
                    v-model="form.brandIds"
                    :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.relatedBrand')"
                    style="width: 100%"
                    popper-class="table-inner-popper"
                    filterable
                    clearable
                    multiple
                    collapse-tags
                    collapse-tags-tooltip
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
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.merchantStatus')" prop="merchantStatus">
                  <el-select v-model="form.merchantStatus" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.merchantStatus')" style="width: 100%" :teleported="false">
                    <el-option
                      v-for="item in merchantStatusOptions"
                      :key="item.value"
                      :label="item.label"
                      :value="item.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item :label="t('merchant.info.creditRating')" prop="creditRating">
                  <el-select v-model="form.creditRating" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.info.creditRating')" style="width: 100%" :teleported="false" clearable>
                    <el-option label="AAA" value="AAA" />
                    <el-option label="AA" value="AA" />
                    <el-option label="A" value="A" />
                    <el-option label="BBB" value="BBB" />
                    <el-option label="BB" value="BB" />
                    <el-option label="B" value="B" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label=" " :colon="false">&nbsp;</el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item :label="t('merchant.info.cooperationHistory')" prop="cooperationHistory">
                  <el-input v-model="form.cooperationHistory" type="textarea" :rows="3" :placeholder="t('merchant.info.cooperationHistoryPlaceholder')" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>

          <!-- 开票信息 Tab -->
          <el-tab-pane label="开票信息" name="invoice">
            <InvoiceInfoTab :merchant-id="form.id" />
          </el-tab-pane>
        </el-tabs>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancel">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 商户详情对话框 -->
    <el-dialog :title="t('merchant.info.merchantDetail')" v-model="detailOpen" width="800px" append-to-body>
      <el-tabs v-model="detailTab">
        <el-tab-pane :label="t('merchant.info.tabBasic')" name="basic">
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.info.merchantName')">{{ detailData.merchantName }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.merchantCode')">{{ detailData.merchantCode }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.merchantLevel')">
              <el-tag v-if="detailData.merchantLevel" :type="getMerchantLevelType(detailData.merchantLevel)" size="small">
                {{ getMerchantLevelLabel(detailData.merchantLevel) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.industry')">{{ getIndustryName(detailData.industryId) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.contactPerson')">{{ detailData.contactPerson }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.contactPhone')">{{ detailData.contactPhone }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.contactEmail')" :span="2">{{ detailData.contactEmail }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.foundingYear')">{{ detailData.foundingYear }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.headquarters')">{{ detailData.headquarters }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.website')" :span="2">{{ detailData.website }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.merchantDescription')" :span="2">{{ detailData.merchantDescription }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.preferredMerchant')">
              <el-tag :type="detailData.isPreferred === 1 ? 'success' : 'info'" size="small">
                {{ detailData.isPreferred === 1 ? t('common.yes') : t('common.no') }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.alternativeMerchant')">
              <el-tag :type="detailData.isAlternative === 1 ? 'warning' : 'info'" size="small">
                {{ detailData.isAlternative === 1 ? t('common.yes') : t('common.no') }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('common.status')">
              <el-tag :type="detailData.status === 1 ? 'success' : 'danger'" size="small">
                {{ detailData.status === 1 ? t('common.enable') : t('common.disable') }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(detailData.createTime) }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.remark')" :span="2">{{ detailData.remark }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <el-tab-pane :label="t('merchant.info.tabEnterprise')" name="enterprise">
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.info.merchantType')">
              <el-tag v-if="detailData.merchantType" :type="getMerchantTypeTag(detailData.merchantType)" size="small">
                {{ getMerchantTypeLabel(detailData.merchantType) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.legalPerson')">{{ detailData.legalPerson || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.businessLicense')">{{ detailData.businessLicense || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.registeredCapital')">{{ detailData.registeredCapital ? detailData.registeredCapital + ' ' + t('merchant.info.registeredCapitalUnit') : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.establishedDate')">{{ detailData.establishedDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label=" ">&nbsp;</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.businessScope')" :span="2">{{ detailData.businessScope || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.registeredAddress')" :span="2">{{ detailData.registeredAddress || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.officeAddress')" :span="2">{{ detailData.officeAddress || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <el-tab-pane :label="t('merchant.info.tabFinance')" name="finance">
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.info.bankName')">{{ detailData.bankName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.bankAccount')">{{ detailData.bankAccount || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.accountName')">{{ detailData.accountName || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.taxNumber')">{{ detailData.taxNumber || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <el-tab-pane :label="t('merchant.info.tabBusiness')" name="business">
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.info.relatedBrand')">
              <template v-if="detailData.brandIds && detailData.brandIds.length > 0">
                <el-tag v-for="brandId in detailData.brandIds" :key="brandId" size="small" style="margin-right: 4px;">
                  {{ getBrandName(brandId) }}
                </el-tag>
              </template>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.merchantStatus')">
              <el-tag v-if="detailData.merchantStatus" :type="getMerchantStatusTag(detailData.merchantStatus)" size="small">
                {{ getMerchantStatusLabel(detailData.merchantStatus) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.creditRating')">{{ detailData.creditRating || '-' }}</el-descriptions-item>
            <el-descriptions-item label=" ">&nbsp;</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.info.cooperationHistory')" :span="2">{{ detailData.cooperationHistory || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <!-- 开票信息 Tab -->
        <el-tab-pane label="开票信息" name="invoice">
          <InvoiceInfoTab :merchant-id="detailData.id" />
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantInfo">
import { ref, reactive, toRefs, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import InvoiceInfoTab from './components/InvoiceInfoTab.vue'
import { getMerchantPage, getMerchantById, createMerchant, updateMerchant, deleteMerchant, updateMerchantStatus, getMerchantBrands } from "@/api/merchant/info"
import { getBrandsByScene } from "@/api/merchant/brand"
import { getActiveBusinessTypes } from "@/api/system/businessType"
import { getCodeConfig } from '@/api/system/codeRule'
import { hasAnyPermission } from '@/utils/auth'

const { t } = useI18n()

// 表单引用
const merchantRef = ref(null)
const queryFormRef = ref(null)

const merchantList = ref([])
const open = ref(false)
const detailOpen = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const merchantCodeConfig = ref(null) // 编码规则配置
const activeTab = ref('basic')
const detailTab = ref('basic')
const detailData = ref({})
const brandOptions = ref([])
const industryOptions = ref([])
const industryNameMap = ref({})

// 商户等级选项
const merchantLevelOptions = computed(() => [
  { label: t('merchant.info.levelInternational'), value: "INTERNATIONAL", type: "danger" },
  { label: t('merchant.info.levelNational'), value: "NATIONAL", type: "warning" },
  { label: t('merchant.info.levelOrdinary'), value: "ORDINARY", type: "info" }
])

// 商户类型选项
const merchantTypeOptions = computed(() => [
  { label: t('merchant.info.typeCompany'), value: "COMPANY", type: "info" },
  { label: t('merchant.info.typeIndividual'), value: "INDIVIDUAL", type: "warning" },
  { label: t('merchant.info.typeFranchise'), value: "FRANCHISE", type: "success" }
])

// 商户状态选项
const merchantStatusOptions = computed(() => [
  { label: t('merchant.info.statusPotential'), value: "POTENTIAL", type: "info" },
  { label: t('merchant.info.statusIntention'), value: "INTENTION", type: "warning" },
  { label: t('merchant.info.statusSigned'), value: "SIGNED", type: "success" }
])

// 行业选项（动态加载）
function loadIndustryOptions() {
  getActiveBusinessTypes().then(response => {
    if (response.code === 200) {
      const list = response.data || []
      // 转换为 { id, name } 格式供下拉框使用
      industryOptions.value = list.map(item => ({ id: item.id, name: item.typeName }))
      // 建立 id -> name 的映射，供详情页使用
      const map = {}
      list.forEach(item => { map[item.id] = item.typeName })
      industryNameMap.value = map
    }
  }).catch(() => {})
}

// 初始表单数据
const initFormData = () => ({
  id: null,
  merchantName: null,
  merchantCode: null,
  merchantLevel: "ORDINARY",
  merchantType: null,
  legalPerson: null,
  businessLicense: null,
  industryId: null,
  brandIds: [],
  registeredCapital: null,
  establishedDate: null,
  businessScope: null,
  registeredAddress: null,
  officeAddress: null,
  contactPerson: null,
  contactPhone: null,
  contactEmail: null,
  foundingYear: null,
  headquarters: null,
  website: null,
  merchantDescription: null,
  bankName: null,
  bankAccount: null,
  accountName: null,
  taxNumber: null,
  merchantStatus: 'POTENTIAL',
  creditRating: null,
  cooperationHistory: null,
  isPreferred: 0,
  isAlternative: 0,
  sortOrder: 0,
  status: 1,
  remark: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 20,
    keyword: null,
    merchantType: null,
    merchantStatus: null
  },
  rules: {
    merchantName: [
      { required: true, whitespace: true, message: t('merchant.info.merchantNameRequired'), trigger: "blur" }
    ],
    merchantCode: [
      { required: true, message: t('merchant.info.merchantCodeRequired'), trigger: "blur" }
    ],
    merchantLevel: [
      { required: true, message: t('merchant.info.merchantLevelRequired'), trigger: "change" }
    ],
    industryId: [
      { required: true, message: t('merchant.info.industryRequired'), trigger: "change" }
    ],
    contactPhone: [
      { pattern: /^1[3-9]\d{9}$/, message: t('merchant.info.phoneInvalid'), trigger: "blur" }
    ],
    contactEmail: [
      { type: "email", message: t('merchant.info.emailInvalid'), trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

// 格式化日期时间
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

// 获取商户等级标签
function getMerchantLevelLabel(value) {
  const option = merchantLevelOptions.value.find(item => item.value === value)
  return option ? option.label : value || '-'
}

function getMerchantLevelType(value) {
  const option = merchantLevelOptions.value.find(item => item.value === value)
  return option ? option.type : 'info'
}

// 获取商户类型标签
function getMerchantTypeLabel(value) {
  const option = merchantTypeOptions.value.find(item => item.value === value)
  return option ? option.label : value || '-'
}

function getMerchantTypeTag(value) {
  const option = merchantTypeOptions.value.find(item => item.value === value)
  return option ? option.type : 'info'
}

// 获取商户状态标签
function getMerchantStatusLabel(value) {
  const option = merchantStatusOptions.value.find(item => item.value === value)
  return option ? option.label : value || '-'
}

function getMerchantStatusTag(value) {
  const option = merchantStatusOptions.value.find(item => item.value === value)
  return option ? option.type : 'info'
}

// 获取行业名称
function getIndustryName(industryId) {
  if (!industryId) return '-'
  return industryNameMap.value[industryId] || '-'
}

// 获取品牌名称
function getBrandName(brandId) {
  if (!brandId) return '-'
  const option = brandOptions.value.find(item => item.id == brandId)
  return option ? option.brandName : '-'
}

// 加载品牌列表
function loadBrandOptions() {
  getBrandsByScene('MERCHANT_INFO').then(response => {
    brandOptions.value = response.data || []
  }).catch(() => {})
}

/** 查询商户列表 */
function getList() {
  loading.value = true
  getMerchantPage(queryParams.value).then(response => {
    merchantList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = initFormData()
  activeTab.value = 'basic'
  if (merchantRef.value) {
    merchantRef.value.resetFields()
  }
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.page = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.merchantType = null
  queryParams.value.merchantStatus = null
  queryParams.value.page = 1
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
async function handleAdd() {
  reset()
  try {
    const res = await getCodeConfig('MERCHANT')
    merchantCodeConfig.value = res.data || null
  } catch (e) {
    merchantCodeConfig.value = null
  }
  open.value = true
  title.value = t('merchant.info.addMerchant')
}

/** 详情按钮操作 */
function handleView(row) {
  const _id = row.id
  getMerchantById(_id).then(response => {
    detailData.value = response.data || {}
    // 加载关联的品牌列表
    return getMerchantBrands(_id)
  }).then(res => {
    detailData.value.brandIds = res.data || []
    detailTab.value = 'basic'
    detailOpen.value = true
  }).catch(() => {
    detailData.value.brandIds = []
    detailTab.value = 'basic'
    detailOpen.value = true
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id
  getMerchantById(_id).then(response => {
    form.value = response.data
    // 加载关联的品牌列表
    return getMerchantBrands(_id)
  }).then(res => {
    form.value.brandIds = res.data || []
    open.value = true
    title.value = t('merchant.info.editMerchant')
  }).catch(() => {
    form.value.brandIds = []
    open.value = true
    title.value = t('merchant.info.editMerchant')
  })
}

/** 提交按钮 */
function submitForm() {
  merchantRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateMerchant(form.value).then(() => {
          ElMessage.success(t('merchant.common.editSuccess'))
          open.value = false
          getList()
        })
      } else {
        createMerchant(form.value).then(() => {
          ElMessage.success(t('merchant.common.addSuccess'))
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _id = row.id
  ElMessageBox.confirm(t('merchant.info.deleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return deleteMerchant(_id)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

/** 批量删除 */
function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning(t('merchant.common.selectDataFirst'))
    return
  }
  ElMessageBox.confirm(t('merchant.info.batchDeleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    const promises = ids.value.map(id => deleteMerchant(id))
    return Promise.all(promises)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id
  if (command === 'edit') {
    handleUpdate(row)
  } else if (command === 'delete') {
    handleDelete(row)
  } else if (command === 'enable') {
    updateMerchantStatus(_id, 1).then(() => {
      ElMessage.success(t('merchant.info.enabledSuccess'))
      getList()
    })
  } else if (command === 'disable') {
    updateMerchantStatus(_id, 0).then(() => {
      ElMessage.success(t('merchant.info.disabledSuccess'))
      getList()
    })
  } else if (command === 'setPreferred') {
    const merchant = { ...row, isPreferred: 1 }
    updateMerchant(merchant).then(() => {
      ElMessage.success(t('merchant.common.setSuccess'))
      getList()
    })
  } else if (command === 'cancelPreferred') {
    const merchant = { ...row, isPreferred: 0 }
    updateMerchant(merchant).then(() => {
      ElMessage.success(t('merchant.common.cancelSuccess'))
      getList()
    })
  }
}

onMounted(() => {
  getList()
  loadBrandOptions()
  loadIndustryOptions()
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
