<template>
  <div class="page-container">
    <!-- ========== 列表模式 ========== -->
    <div v-if="!showForm">
      <!-- 搜索区 -->
      <div class="filter-section">
        <el-form :inline="true" :model="queryParams" size="default">
          <el-form-item label="入库单号">
            <el-input v-model="queryParams.keyword" placeholder="入库单号/供应商" clearable style="width: 180px" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="订单类型">
            <el-select v-model="queryParams.orderType" placeholder="全部" clearable style="width: 130px" :teleported="false">
              <el-option label="普通订单" value="NORMAL" />
              <el-option label="紧急订单" value="URGENT" />
            </el-select>
          </el-form-item>
          <el-form-item label="供应商">
            <el-select v-model="queryParams.supplierId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
              <el-option v-for="p in partnerOptions" :key="p.id" :label="p.merchantName" :value="p.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="门店">
            <el-select v-model="queryParams.storeId" placeholder="全部" clearable filterable style="width: 160px" :teleported="false">
              <el-option v-for="o in orgOptions" :key="o.id" :label="o.orgName" :value="o.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="库位">
            <el-select v-model="queryParams.warehouseId" placeholder="全部" clearable filterable style="width: 140px" :teleported="false">
              <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="部门">
            <el-tree-select
              v-model="queryParams.deptId"
              :data="deptOptions"
              :props="{ value: 'id', label: 'label', children: 'children' }"
              placeholder="全部部门"
              clearable
              check-strictly
              filterable
              style="width: 160px"
              :teleported="false"
              :render-after-expand="false"
            />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 110px" :teleported="false">
              <el-option label="草稿" value="DRAFT" />
              <el-option label="已审核" value="APPROVED" />
              <el-option label="已确认" value="CONFIRMED" />
              <el-option label="已取消" value="CANCELLED" />
            </el-select>
          </el-form-item>
          <el-form-item label="入库日期">
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              range-separator="~"
              start-placeholder="起始"
              end-placeholder="截止"
              value-format="YYYY-MM-DD"
              style="width: 240px"
              :teleported="false"
              @change="handleDateChange"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery">
              <Search :size="14" /> 搜索
            </el-button>
            <el-button @click="resetQuery">
              <RefreshCcw :size="14" /> 重置
            </el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 工具栏 -->
      <div class="toolbar-section">
        <el-button type="primary" @click="handleAdd">
          <Plus :size="14" /> 新增
        </el-button>
        <el-button :disabled="!selectedIds.length" @click="handleBatchDelete">
          <Trash2 :size="14" /> 批量删除
        </el-button>
        <el-button @click="importVisible = true">
          <FileUp :size="14" /> 导入
        </el-button>
        <ImportExcelDialog
          v-model:visible="importVisible"
          title="导入入库单"
          upload-url="/api/self/inbound/import"
          template-url="/api/self/inbound/import-template"
          :before-import="validateImportForm"
          @success="onImportSuccess"
        >
          <template #extra-fields>
            <el-form :model="importForm" label-width="80px" size="default">
              <el-form-item label="合同" required>
                <el-select v-model="importForm.contractId" placeholder="请选择合同" filterable style="width: 100%" :teleported="false">
                  <el-option v-for="c in contractOptions" :key="c.id" :label="c.contractNo + (c.supplierName ? ' - ' + c.supplierName : '')" :value="c.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="采购部门" required>
                <el-tree-select
                  v-model="importForm.deptId"
                  :data="deptOptions"
                  :props="{ value: 'id', label: 'label', children: 'children' }"
                  placeholder="请选择部门"
                  check-strictly
                  filterable
                  style="width: 100%"
                  :teleported="false"
                  :render-after-expand="false"
                />
              </el-form-item>
              <el-form-item label="库位" required>
                <el-select v-model="importForm.warehouseId" placeholder="请选择库位" filterable style="width: 100%" :teleported="false">
                  <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
                </el-select>
              </el-form-item>
            </el-form>
          </template>
        </ImportExcelDialog>
      </div>

      <!-- 数据表格 -->
      <el-table
        v-loading="loading"
        :data="tableData"
        border
        stripe
        size="small"
        style="width: 100%"
        show-summary
        :summary-method="inboundSummary"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="40" align="center" />
        <el-table-column prop="inboundNo" label="入库单号" width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="code-col">{{ row.inboundNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="orderType" label="订单类型" width="100" align="center">
          <template #default="{ row }">{{ orderTypeLabel(row.orderType) }}</template>
        </el-table-column>
        <el-table-column prop="orderNo" label="采购订单号" width="170" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="code-col">{{ row.orderNo || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="supplierName" label="供应商" min-width="130" show-overflow-tooltip />
        <el-table-column prop="storeName" label="门店" width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ row.storeName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="deptName" label="采购部门" width="100" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="库位" width="100" show-overflow-tooltip />
        <el-table-column prop="totalQty" label="收货数量" width="90" align="right">
          <template #default="{ row }">{{ row.totalQty || 0 }}</template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="收货金额(含税)" width="120" align="right">
          <template #default="{ row }">
            <span v-if="row.totalAmount != null">{{ Number(row.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalTaxAmount" label="税额" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.totalTaxAmount != null">{{ Number(row.totalTaxAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalNetAmount" label="收货金额" width="110" align="right">
          <template #default="{ row }">
            <span v-if="row.totalNetAmount != null">{{ Number(row.totalNetAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalRetailAmount" label="零售金额" width="110" align="right">
          <template #default="{ row }">
            <span v-if="row.totalRetailAmount != null">{{ Number(row.totalRetailAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="plain">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="inboundDate" label="入库日期" width="110" align="center" />
        <el-table-column label="操作" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleView(row)">
              <Eye :size="13" /> 查看
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleRowCommand(cmd, row)">
              <el-button link size="small" style="margin-left: 4px;">
                <MoreVertical :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="edit">编辑</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="submit">提交审核</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'APPROVED'" command="confirm">收货</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'APPROVED'" command="cancel">取消</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="delete" divided>删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-section">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </div>

    <!-- ========== 详情/表单模式 ========== -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="form-header">
            <div class="header-left">
              <el-button @click="handleBack">
                <ArrowLeft :size="14" /> 返回列表
              </el-button>
              <span class="record-code">{{ formData.inboundNo || '新增入库单' }}</span>
              <span class="record-status">
                <span class="status-dot" :class="'status-' + (formData.status || 'DRAFT').toLowerCase()"></span>
                {{ statusLabel(formData.status) }}
              </span>
              <el-tag v-if="fromOrder && isEditing" type="warning" size="small" effect="plain">订单创建，仅可调数量</el-tag>
            </div>
            <div class="header-right">
              <span class="mode-tag">{{ isEditing ? '编辑模式' : (editingId ? '查看模式' : '新增模式') }}</span>
              <template v-if="!isEditing && editingId">
                <el-button @click="isEditing = true">
                  <Edit :size="14" /> 编辑
                </el-button>
              </template>
              <template v-if="isEditing">
                <el-button @click="handleCancelEdit">取消</el-button>
                <el-button type="primary" :loading="saving" @click="handleSave">
                  保存
                </el-button>
              </template>
              <template v-if="!isEditing">
                <el-button v-if="editingId && formData.status === 'DRAFT'" type="success" @click="handleSubmitAudit">
                  提交审核
                </el-button>
                <el-button v-if="formData.status === 'APPROVED'" type="success" @click="handleConfirmInbound">
                  确认收货
                </el-button>
                <el-button v-if="formData.status === 'APPROVED'" type="warning" @click="handleCancelInbound">
                  取消入库
                </el-button>
                <el-button v-if="editingId" @click="handleExportDetail">
                  <FileDown :size="14" /> 导出明细
                </el-button>
              </template>
            </div>
          </div>
        </template>

        <el-form
          ref="formRef"
          :model="formData"
          :rules="formRules"
          label-width="100px"
          :disabled="!isEditing"
          size="default"
        >
          <!-- 基本信息 -->
          <div class="form-section-title">基本信息</div>
          <div class="form-grid">
            <el-form-item label="合同号" prop="contractId">
              <el-select
                v-model="formData.contractId"
                placeholder="请选择合同"
                filterable
                style="width: 100%"
                :teleported="false"
                :loading="loadingContracts"
                :disabled="fromOrder"
                @change="handleContractChange"
              >
                <el-option v-for="c in contractOptions" :key="c.id" :label="c.contractNo" :value="c.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="供应商" prop="partnerId">
              <el-select
                v-model="formData.partnerId"
                placeholder="请选择供应商"
                filterable
                style="width: 100%"
                :teleported="false"
                disabled
              >
                <el-option
                  v-for="p in partnerOptions"
                  :key="p.id"
                  :label="p.merchantName"
                  :value="p.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="采购部门" prop="deptId">
              <el-select
                v-model="formData.deptId"
                placeholder="请选择采购部门"
                filterable
                style="width: 100%"
                :teleported="false"
                :disabled="fromOrder"
              >
                <el-option
                  v-for="d in contractDeptOptions"
                  :key="d.id"
                  :label="d.deptName"
                  :value="d.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="门店" prop="shopId">
              <el-select
                v-model="formData.shopId"
                placeholder="请选择门店"
                filterable
                style="width: 100%"
                :teleported="false"
                :disabled="fromOrder"
              >
                <el-option
                  v-for="o in orgOptions"
                  :key="o.id"
                  :label="o.orgName"
                  :value="o.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="库位" prop="warehouseId">
              <el-select
                v-model="formData.warehouseId"
                placeholder="请选择库位"
                filterable
                style="width: 100%"
                :teleported="false"
              >
                <el-option
                  v-for="w in locationOptions"
                  :key="w.id"
                  :label="(w.locationTypeLabel ? w.locationTypeLabel + ' - ' : '') + w.warehouseName"
                  :value="w.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="订单类型" prop="orderType">
              <el-select v-model="formData.orderType" placeholder="请选择" style="width: 100%" :teleported="false" :disabled="fromOrder">
                <el-option label="普通" value="NORMAL" />
                <el-option label="紧急" value="URGENT" />
              </el-select>
            </el-form-item>
            <el-form-item label="经营方式">
              <el-select v-model="formData.bizMode" placeholder="请选择" style="width: 100%" :teleported="false" :disabled="fromOrder">
                <el-option label="自营采购" value="PURCHASE" />
                <el-option label="代销" value="CONSIGN" />
              </el-select>
            </el-form-item>
            <el-form-item label="入库日期" prop="inboundDate">
              <el-date-picker
                v-model="formData.inboundDate"
                type="date"
                placeholder="请选择日期"
                style="width: 100%"
                value-format="YYYY-MM-DD"
                :teleported="false"
              />
            </el-form-item>
            <el-form-item label="采购订单号">
              <el-select
                v-model="formData.purchaseOrderId"
                placeholder="请选择(可选)"
                filterable
                clearable
                style="width: 100%"
                :teleported="false"
                :loading="loadingOrders"
                :disabled="fromOrder"
                @change="handleOrderChange"
              >
                <el-option v-for="o in orderOptions" :key="o.id" :label="o.orderNo" :value="o.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="订货有效期">
              <el-date-picker
                v-model="validityRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                style="width: 100%"
                value-format="YYYY-MM-DD"
                :teleported="false"
              />
            </el-form-item>
            <el-form-item label="买手">
              <el-input v-model="formData.buyer" placeholder="请输入买手" :disabled="fromOrder" />
            </el-form-item>
            <el-form-item label="原始单号">
              <el-input v-model="formData.sourceNo" placeholder="请输入原始单号" :disabled="fromOrder" />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="formData.remark" type="textarea" :rows="1" placeholder="请输入备注" />
            </el-form-item>
          </div>

          <!-- 商品明细 -->

          <!-- Items table -->
          <div class="items-toolbar">
            <span class="items-toolbar-title">商品明细</span>
            <div v-if="isEditing && !fromOrder">
              <el-button type="primary" size="small" @click="handleOpenContractProduct">
                <Package :size="14" /> 选择商品
              </el-button>
              <el-button size="small" @click="handleAddEmptyRow">
                <Plus :size="14" /> 增行
              </el-button>
            </div>
          </div>
          <el-table
            :data="filteredItems"
            border
            size="small"
            style="width: 100%"
            max-height="calc(100vh - 520px)"
            show-summary
            :summary-method="getSummary"
          >
            <el-table-column prop="skuCode" label="SKU编码" width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <el-input v-if="isEditing" v-model="row.skuCode" size="small" placeholder="输入SKU编码回车" @keyup.enter="handleSkuCodeLookup(row)" @blur="row.skuCode && !row.skuId && handleSkuCodeLookup(row)" />
                <span v-else class="code-col">{{ row.skuCode || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="skuBarcode" label="SKU条码" width="140" show-overflow-tooltip>
              <template #default="{ row }">
                <el-input v-if="isEditing" v-model="row.skuBarcode" size="small" placeholder="输入条码回车" @keyup.enter="handleBarcodeLookup(row)" @blur="row.skuBarcode && !row.skuId && handleBarcodeLookup(row)" />
                <span v-else>{{ row.skuBarcode || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="skuName" label="商品名称" min-width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <span>{{ row.skuName || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="specValues" label="规格" width="80" show-overflow-tooltip>
              <template #default="{ row }">
                <span>{{ row.specValues || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="单位" width="90" align="center">
              <template #default="{ row }">
                <el-select
                  v-if="isEditing && row.skuId"
                  v-model="row.purchaseUom"
                  size="small"
                  style="width: 70px"
                  popper-class="table-inner-popper"
                  @change="(val) => handleUomChange(row, val)"
                >
                  <el-option
                    v-for="u in getRowUomOptions(row)"
                    :key="u.uomName"
                    :label="u.uomName"
                    :value="u.uomName"
                  />
                </el-select>
                <span v-else>{{ row.purchaseUom || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="换算率" width="70" align="center">
              <template #default="{ row }">{{ row.conversionRate || 1 }}</template>
            </el-table-column>
            <el-table-column prop="orderQty" label="订货数量" width="90" align="right">
              <template #default="{ row }">
                <span>{{ row.orderQty || 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="qty" label="收货数量" width="100" align="right">
              <template #default="{ row }">
                <el-input-number
                  v-if="isEditing"
                  v-model="row.qty"
                  :min="0"
                  :controls="false"
                  size="small"
                  style="width: 70px"
                  @change="calcRowAmounts(row)"
                />
                <span v-else>{{ row.qty || 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="baseQty" label="基本数量" width="80" align="right">
              <template #default="{ row }">{{ row.baseQty || 0 }}</template>
            </el-table-column>
            <el-table-column label="赠品" width="50" align="center">
              <template #default="{ row }">
                <el-checkbox v-if="isEditing" v-model="row.isGift" :true-value="1" :false-value="0" size="small" @change="onGiftChange(row)" />
                <template v-else>
                  <el-tag v-if="row.isGift === 1" type="success" size="small">赠</el-tag>
                  <span v-else>-</span>
                </template>
              </template>
            </el-table-column>
            <el-table-column prop="taxInclusivePrice" label="采购价(含税)" width="110" align="right">
              <template #default="{ row }">
                <el-input-number
                  v-if="isEditing"
                  v-model="row.taxInclusivePrice"
                  :min="0"
                  :precision="4"
                  :controls="false"
                  size="small"
                  style="width: 90px"
                  @change="calcRowAmounts(row)"
                />
                <span v-else>{{ row.taxInclusivePrice != null ? Number(row.taxInclusivePrice).toFixed(2) : '0.00' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="taxExclusivePrice" label="采购价" width="100" align="right">
              <template #default="{ row }">
                <span>{{ row.taxExclusivePrice != null ? Number(row.taxExclusivePrice).toFixed(4) : '0.0000' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="taxRate" label="税率(%)" width="80" align="center">
              <template #default="{ row }">
                <el-input-number
                  v-if="isEditing"
                  v-model="row.taxRate"
                  :min="0"
                  :max="100"
                  :precision="2"
                  :controls="false"
                  size="small"
                  style="width: 60px"
                  @change="calcRowAmounts(row)"
                />
                <span v-else>{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="grossAmount" label="收货金额(含税)" width="120" align="right">
              <template #default="{ row }">{{ row.grossAmount != null ? Number(row.grossAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
            <el-table-column prop="taxAmount" label="税额" width="100" align="right">
              <template #default="{ row }">{{ row.taxAmount != null ? Number(row.taxAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
            <el-table-column prop="netAmount" label="收货金额" width="110" align="right">
              <template #default="{ row }">{{ row.netAmount != null ? Number(row.netAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
t            <el-table-column label="零售金额" width="110" align="right" prop="retailAmount">
	              <template #default="{ row }">{{ (row.retailPrice != null && row.conversionRate != null) ? Number(row.retailPrice * row.qty * row.conversionRate).toFixed(2) : '0.00' }}</template>
	            </el-table-column>
            <el-table-column v-if="isEditing" label="操作" width="50" align="center" fixed="right">
              <template #default="{ $index }">
                <el-button link type="danger" size="small" @click="formData.items.splice($index, 1)">
                  <Trash2 :size="13" />
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-form>

        <!-- 审计信息 -->
        <div v-if="editingId" class="audit-info">
          <span>录入人：{{ formData.createBy || '-' }}</span>
          <span>录入时间：{{ formData.createTime || '-' }}</span>
          <span v-if="formData.approveBy">审核人：{{ formData.approveBy }}</span>
          <span v-if="formData.approveTime">审核时间：{{ formData.approveTime }}</span>
        </div>
      </el-card>

      <!-- 合同商品选择弹窗 -->
      <el-dialog v-model="contractProductVisible" title="选择合同商品" width="1100px" append-to-body :close-on-click-modal="false">
        <el-form :inline="true" :model="contractProductQuery" size="default" @submit.prevent>
          <el-form-item>
            <el-input v-model="contractProductQuery.productCode" placeholder="商品编码" clearable style="width: 120px" @keyup.enter="contractProductQuery.pageNum = 1" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="contractProductQuery.skuCode" placeholder="SKU编码" clearable style="width: 120px" @keyup.enter="contractProductQuery.pageNum = 1" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="contractProductQuery.skuBarcode" placeholder="SKU条码" clearable style="width: 120px" @keyup.enter="contractProductQuery.pageNum = 1" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="contractProductQuery.keyword" placeholder="商品名称" clearable style="width: 140px" @keyup.enter="contractProductQuery.pageNum = 1">
              <template #prefix><Search :size="14" /></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-button @click="contractProductQuery.pageNum = 1"><RefreshCcw :size="14" /> 重置</el-button>
          </el-form-item>
        </el-form>
        <el-table
          ref="contractProductTableRef"
          :data="pagedContractItems"
          border
          size="small"
          max-height="350"
          @selection-change="handleContractProductSelect"
        >
          <el-table-column type="selection" width="45" />
          <el-table-column prop="productCode" label="商品编码" width="100" show-overflow-tooltip />
          <el-table-column prop="skuCode" label="SKU编码" width="110" show-overflow-tooltip />
          <el-table-column prop="skuBarcode" label="SKU条码" width="130" show-overflow-tooltip />
          <el-table-column prop="productName" label="商品名称" min-width="120" show-overflow-tooltip />
          <el-table-column prop="specification" label="规格" width="100" show-overflow-tooltip />
          <el-table-column prop="unitName" label="单位" width="60" />
          <el-table-column prop="retailPrice" label="零售价" width="90" align="right">
            <template #default="{ row }">{{ row.retailPrice != null ? Number(row.retailPrice).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="taxInclusivePrice" label="含税单价" width="90" align="right">
            <template #default="{ row }">{{ row.taxInclusivePrice != null ? Number(row.taxInclusivePrice).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="taxRate" label="税率%" width="70" align="right">
            <template #default="{ row }">{{ row.taxRate != null ? row.taxRate : '-' }}</template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 10px; display: flex; justify-content: space-between; align-items: center">
          <el-pagination
            v-model:current-page="contractProductQuery.pageNum"
            v-model:page-size="contractProductQuery.pageSize"
            :total="filteredContractItemTotal"
            :page-sizes="[20, 50, 100]"
            layout="total, sizes, prev, pager, next"
            size="small"
          />
          <div>
            <el-button type="primary" @click="confirmContractProduct">确认选择</el-button>
            <el-button @click="contractProductVisible = false">取消</el-button>
          </div>
        </div>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onActivated, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshCcw, Plus, Trash2, Eye, Edit, ArrowLeft, Package, MoreVertical, FileUp, FileDown } from 'lucide-vue-next'
import {
  getInboundPage,
  createInbound,
  updateInbound,
  deleteInbound,
  getInboundDetail,
  submitInbound,
  confirmInbound,
  cancelInbound,
  getLocationList,
  getPurchaseOrderPage,
  getPurchaseOrderDetail,
  getPurchaseContractPage
} from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'
import { getOrganizationList } from '@/api/organization'
import { getUomListByProduct, getPurchaseUnitByProduct } from '@/api/merchant/product'
import { getDeptTree } from '@/api/dept'
import { useDeptTree } from '@/composables/useDeptTree'
import { useContractSelection } from '../composables/useContractSelection'
import { useUserStore } from '@/stores/user'
import ImportExcelDialog from './components/ImportExcelDialog.vue'
import { exportToExcel } from '@/utils/excelExport'

const route = useRoute()
const { onContractChange, selectedContract, contractItems } = useContractSelection()

// ==================== 列表相关状态 ====================
const userStore = useUserStore()
const loading = ref(false)
const tableData = ref([])
const importVisible = ref(false)
const importForm = reactive({
  contractId: null,
  deptId: null,
  warehouseId: null
})
const total = ref(0)
const selectedIds = ref([])
const dateRange = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  keyword: '',
  supplierId: null,
  warehouseId: null,
  storeId: null,
  deptId: null,
  orderType: null,
  status: null,
  startDate: null,
  endDate: null
})

// ==================== 详情/表单相关状态 ====================
const showForm = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)
const contractProductVisible = ref(false)
const selectedContractProducts = ref([])
const contractProductQuery = reactive({
  pageNum: 1,
  pageSize: 20,
  keyword: '',
  productCode: '',
  skuCode: '',
  skuBarcode: ''
})
const allContractItems = ref([])
const filteredContractItems = computed(() => {
  let list = allContractItems.value
  const q = contractProductQuery
  if (q.keyword) {
    const kw = q.keyword.toLowerCase()
    list = list.filter(i => (i.productName || '').toLowerCase().includes(kw))
  }
  if (q.productCode) {
    list = list.filter(i => (i.productCode || '').includes(q.productCode))
  }
  if (q.skuCode) {
    list = list.filter(i => (i.skuCode || '').includes(q.skuCode))
  }
  if (q.skuBarcode) {
    list = list.filter(i => (i.skuBarcode || '').includes(q.skuBarcode))
  }
  return list
})
const filteredContractItemTotal = computed(() => filteredContractItems.value.length)
const pagedContractItems = computed(() => {
  const list = filteredContractItems.value
  const start = (contractProductQuery.pageNum - 1) * contractProductQuery.pageSize
  return list.slice(start, start + contractProductQuery.pageSize)
})
const fromOrder = ref(false)

// Dropdown loading states
const loadingPartners = ref(false)
const loadingOrders = ref(false)
const loadingContracts = ref(false)

// Dropdown options (shared between list & form)
const partnerOptions = ref([])
const skuSearchKeyword = ref('')
const warehouseOptions = ref([])
const orgOptions = ref([])
const orderOptions = ref([])
const contractOptions = ref([])
const { treeData: deptOptions, load: loadDepts } = useDeptTree()
const contractDeptOptions = ref([])

// ==================== 默认表单数据 ====================
const defaultFormData = () => ({
  id: null,
  inboundNo: '',
  orderType: 'NORMAL',
  bizMode: 'PURCHASE',
  sourceNo: '',
  partnerId: null,
  partnerName: '',
  deptId: null,
  purchaseOrderId: null,
  purchaseOrderNo: '',
  contractId: null,
  contractNo: '',
  buyer: '',
  shopId: userStore.orgId || null,
  warehouseId: null,
  inboundDate: '',
  orderDept: '',
  validStartDate: '',
  validEndDate: '',
  remark: '',
  status: 'DRAFT',
  createBy: '',
  createTime: '',
  approveBy: '',
  approveTime: '',
  items: []
})

const formData = reactive(defaultFormData())
const originalFormData = ref(null)

const formRules = {
  contractId: [{ required: true, message: '请选择合同', trigger: 'change' }],
  orderType: [{ required: true, message: '请选择订单类型', trigger: 'change' }],
  partnerId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  deptId: [{ required: true, message: '请选择采购部门', trigger: 'change' }],
  shopId: [{ required: true, message: '请选择门店', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择库位', trigger: 'change' }],
  inboundDate: [{ required: true, message: '请选择入库日期', trigger: 'change' }]
}

// ==================== 派生选项 ====================

const locationOptions = computed(() => {
  if (!formData.shopId) return warehouseOptions.value
  return warehouseOptions.value.filter(w => {
    const wOrgId = w.orgId || w.shopId
    return wOrgId && String(wOrgId) === String(formData.shopId)
  })
})

// ==================== 有效期范围绑定 ====================
const validityRange = computed({
  get() {
    if (formData.validStartDate && formData.validEndDate) {
      return [formData.validStartDate, formData.validEndDate]
    }
    return null
  },
  set(val) {
    if (val && val.length === 2) {
      formData.validStartDate = val[0]
      formData.validEndDate = val[1]
    } else {
      formData.validStartDate = ''
      formData.validEndDate = ''
    }
  }
})

// ==================== 表格合计行 ====================
const getSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = '合计'; return }
    if (col.property === 'orderQty') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.orderQty) || 0), 0)
    } else if (col.property === 'qty') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.qty) || 0), 0)
    } else if (col.property === 'baseQty') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.baseQty) || 0), 0)
    } else if (col.property === 'grossAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.grossAmount) || 0), 0).toFixed(2)
    } else if (col.property === 'taxAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.taxAmount) || 0), 0).toFixed(2)
    } else if (col.property === 'netAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.netAmount) || 0), 0).toFixed(2)
    } else if (col.property === 'retailAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.retailPrice || 0) * Number(row.qty || 0) * Number(row.conversionRate || 1)), 0).toFixed(2)
    } else { sums[index] = '' }
  })
  return sums
}

// SKU search filter
const filteredItems = computed(() => {
  if (!skuSearchKeyword.value) return formData.items
  const kw = skuSearchKeyword.value.toLowerCase()
  return formData.items.filter(row =>
    (row.skuCode || '').toLowerCase().includes(kw) ||
    (row.skuBarcode || '').toLowerCase().includes(kw) ||
    (row.skuName || '').toLowerCase().includes(kw)
  )
})

// ==================== 标签映射 ====================
const orderTypeLabel = (type) => {
  const map = { NORMAL: '普通订单', URGENT: '紧急订单', RETURN: '退货入库' }
  return map[type] || type || '-'
}

const statusTagType = (status) => {
  const map = { DRAFT: 'info', APPROVED: 'warning', CONFIRMED: 'success', CANCELLED: 'danger' }
  return map[status] || 'info'
}

const statusLabel = (status) => {
  const map = { DRAFT: '草稿', APPROVED: '已审核', CONFIRMED: '已确认', CANCELLED: '已取消' }
  return map[status] || status || '-'
}

// ==================== 包装单位选择 ====================
const uomMap = ref({})  // { productId: [{ uomName, conversionRate, isBase, ... }] }

const loadUomForProduct = async (productId) => {
  if (!productId || uomMap.value[productId]) return
  try {
    const res = await getUomListByProduct(productId)
    const list = (res.code === 200 ? res.data : res) || []
    uomMap.value[productId] = list
  } catch (e) {
    console.warn('加载包装单位失败', e)
    uomMap.value[productId] = []
  }
}

const getRowUomOptions = (row) => {
  if (!row.skuId) return [{ uomName: row.purchaseUom || '件', conversionRate: 1 }]
  return uomMap.value[row.skuId] || [{ uomName: row.purchaseUom || '件', conversionRate: 1 }]
}

const handleUomChange = (row, uomName) => {
  const options = getRowUomOptions(row)
  const selected = options.find(u => u.uomName === uomName)
  if (selected) {
    row.conversionRate = selected.conversionRate || 1
  }
  calcRowAmounts(row)
}

const onGiftChange = (row) => {
  if (row.isGift === 1) {
    row._savedPrice = row.taxInclusivePrice
    row.taxInclusivePrice = 0
  } else {
    if (row._savedPrice != null && row._savedPrice > 0) {
      row.taxInclusivePrice = row._savedPrice
    }
  }
  calcRowAmounts(row)
}

const inboundSummary = ({ columns, data }) => {
  const sums = []
  const numFields = ['totalQty', 'totalAmount', 'totalTaxAmount', 'totalNetAmount', 'totalRetailAmount']
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = ''; return }
    if (index === 1) { sums[index] = '合计'; return }
    if (numFields.includes(col.property)) {
      const val = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0)
      sums[index] = col.property === 'totalQty' ? val : val.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    } else { sums[index] = '' }
  })
  return sums
}

// ==================== 格式化 ====================
const formatMoney = (val) => {
  if (val == null || isNaN(val)) return '-'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// ==================== 行计算 ====================
const calcRowAmounts = (row) => {
  const price = Number(row.taxInclusivePrice) || 0
  const rate = Number(row.taxRate) || 0
  const qty = Number(row.qty) || 0
  const conversionRate = Number(row.conversionRate) || 1
  row.baseQty = qty * conversionRate

  const gross = +(row.baseQty * price).toFixed(2)
  const net = +(gross / (1 + rate / 100)).toFixed(2)
  const tax = +(gross - net).toFixed(2)

  row.taxExclusivePrice = rate > 0 ? +(price / (1 + rate / 100)).toFixed(4) : price
  row.grossAmount = row.isGift === 1 ? 0 : gross
  row.taxAmount = row.isGift === 1 ? 0 : tax
  row.netAmount = row.isGift === 1 ? 0 : net
}

// ==================== 数据加载 ====================
const loadData = async () => {
  loading.value = true
  try {
    const res = await getInboundPage(queryParams)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || []
      total.value = Number(res.data.total) || 0
    }
  } catch (e) {
    console.error('加载入库单失败', e)
  } finally {
    loading.value = false
  }
}

const loadPartners = async () => {
  loadingPartners.value = true
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 500 }).catch(() => ({ data: { records: [] } }))
    partnerOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) {
    console.error('加载供应商失败', e)
  } finally {
    loadingPartners.value = false
  }
}

const loadOrderOptions = async () => {
  if (!formData.contractId) { orderOptions.value = []; return }
  loadingOrders.value = true
  try {
    const res = await getPurchaseOrderPage({ pageNum: 1, pageSize: 500, contractId: formData.contractId, status: 'CONFIRMED' })
    orderOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) {
    console.error('加载采购订单失败', e)
  } finally {
    loadingOrders.value = false
  }
}

const loadContracts = async () => {
  loadingContracts.value = true
  try {
    const res = await getPurchaseContractPage({ pageNum: 1, pageSize: 500, status: 'ACTIVE' })
    contractOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) {
    console.error('加载采购合同失败', e)
  } finally {
    loadingContracts.value = false
  }
}

const loadWarehouses = async () => {
  try {
    const res = await getLocationList()
    warehouseOptions.value = (res.code === 200 ? res.data : res) || []
  } catch (e) {
    console.error('加载库位失败', e)
  }
}

const loadShops = async () => {
  try {
    const res = await getOrganizationList({ status: 1 })
    const data = res.code === 200 ? res.data : res
    orgOptions.value = (data || []).filter(o => o.orgLevel === 1 || o.orgLevel === 2)
  } catch (e) {
    console.error('加载组织/门店失败', e)
  }
}

const loadFormDropdowns = () => {
  loadPartners()
  loadContracts()
  loadWarehouses()
  loadShops()
}

// ==================== 列表事件 ====================
const handleQuery = () => {
  queryParams.pageNum = 1
  loadData()
}

const resetQuery = () => {
  queryParams.keyword = ''
  queryParams.supplierId = null
  queryParams.warehouseId = null
  queryParams.storeId = null
  queryParams.deptId = null
  queryParams.orderType = null
  queryParams.status = null
  queryParams.startDate = null
  queryParams.endDate = null
  dateRange.value = null
  queryParams.pageNum = 1
  loadData()
}

const handleDateChange = (val) => {
  if (val && val.length === 2) {
    queryParams.startDate = val[0]
    queryParams.endDate = val[1]
  } else {
    queryParams.startDate = null
    queryParams.endDate = null
  }
}

const handleSelectionChange = (rows) => {
  selectedIds.value = rows.filter(r => r.status === 'DRAFT').map(r => r.id)
}

// ==================== 导入校验 ====================
const validateImportForm = () => {
  if (!importForm.contractId) throw new Error('请选择合同')
  if (!importForm.deptId) throw new Error('请选择采购部门')
  if (!importForm.warehouseId) throw new Error('请选择库位')
  return {
    contractId: importForm.contractId,
    deptId: importForm.deptId,
    warehouseId: importForm.warehouseId
  }
}

const onImportSuccess = () => {
  loadData()
  importForm.contractId = null
  importForm.deptId = null
  importForm.warehouseId = null
}

// ==================== 导出 ====================
const handleExportDetail = () => {
  if (!formData.items || !formData.items.length) {
    ElMessage.warning('暂无明细数据可导出')
    return
  }
  const columns = [
    { key: 'skuCode', title: 'SKU编码' },
    { key: 'skuName', title: '商品名称' },
    { key: 'specValues', title: '规格' },
    { key: 'purchaseUom', title: '单位' },
    { key: 'orderQty', title: '订货数量' },
    { key: 'qty', title: '收货数量' },
    { key: 'taxInclusivePrice', title: '含税单价' },
    { key: 'taxExclusivePrice', title: '不含税单价' },
    { key: 'retailPrice', title: '零售价' },
    { key: 'taxRate', title: '税率(%)' },
    { key: 'grossAmount', title: '收货金额(含税)' },
    { key: 'taxAmount', title: '税额' },
    { key: 'netAmount', title: '收货金额' },
    { key: 'retailAmount', title: '零售金额' }
  ]
  const data = formData.items.map(r => ({
    ...r,
    retailAmount: r.retailPrice != null ? (r.retailPrice * (r.qty || 0)).toFixed(2) : '0.00'
  }))
  exportToExcel(data, columns, `入库单_${formData.inboundNo || '明细'}`, '商品明细')
}

// ==================== 列表操作 ====================
const handleRowCommand = (cmd, row) => {
  if (cmd === 'edit') handleEdit(row)
  else if (cmd === 'submit') handleSubmitFromList(row)
  else if (cmd === 'confirm') handleConfirmFromList(row)
  else if (cmd === 'cancel') handleCancelFromList(row)
  else if (cmd === 'delete') handleDeleteFromList(row)
}

const handleSubmitFromList = (row) => {
  ElMessageBox.confirm(`确定提交入库单 ${row.inboundNo} 审核？`, '提交审核', { type: 'warning' })
    .then(async () => {
      try {
        await submitInbound(row.id)
        ElMessage.success('提交审核成功')
        loadData()
      } catch (e) { console.error('提交审核失败', e) }
    }).catch(() => {})
}

const handleConfirmFromList = (row) => {
  ElMessageBox.confirm(`确定确认收货 ${row.inboundNo}？确认后将更新库存并生成应付。`, '确认收货', { type: 'warning' })
    .then(async () => {
      try {
        await confirmInbound(row.id)
        ElMessage.success('确认收货成功')
        loadData()
      } catch (e) { console.error('确认收货失败', e) }
    }).catch(() => {})
}

const handleCancelFromList = (row) => {
  ElMessageBox.confirm(`确定取消入库单 ${row.inboundNo}？`, '取消入库', { type: 'warning' })
    .then(async () => {
      try {
        await cancelInbound(row.id)
        ElMessage.success('取消成功')
        loadData()
      } catch (e) { console.error('取消失败', e) }
    }).catch(() => {})
}

const handleDeleteFromList = (row) => {
  ElMessageBox.confirm(`确定删除入库单 ${row.inboundNo}？`, '提示', { type: 'warning' })
    .then(async () => {
      try {
        await deleteInbound(row.id)
        ElMessage.success('删除成功')
        loadData()
      } catch (e) { console.error('删除失败', e) }
    }).catch(() => {})
}

const handleBatchDelete = () => {
  if (!selectedIds.value.length) return
  ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 条记录？`, '提示', { type: 'warning' })
    .then(async () => {
      try {
        for (const id of selectedIds.value) {
          await deleteInbound(id)
        }
        ElMessage.success('删除成功')
        loadData()
      } catch (e) { console.error('批量删除失败', e) }
    }).catch(() => {})
}

// ==================== 表单导航 ====================
const handleAdd = async () => {
  Object.assign(formData, defaultFormData())
  editingId.value = null
  isEditing.value = true
  fromOrder.value = false
  showForm.value = true
  skuSearchKeyword.value = ''
  originalFormData.value = null
  contractDeptOptions.value = []
  orderOptions.value = []
  await loadFormDropdowns()
}

const handleView = async (row) => {
  await loadFormDropdowns()
  await loadDetail(row.id)
  isEditing.value = false
  editingId.value = row.id
  fromOrder.value = false
  showForm.value = true
}

const handleEdit = async (row) => {
  await loadFormDropdowns()
  await loadDetail(row.id)
  isEditing.value = true
  editingId.value = row.id
  fromOrder.value = false
  showForm.value = true
}

const handleBack = () => {
  showForm.value = false
  isEditing.value = false
  editingId.value = null
  fromOrder.value = false
  Object.assign(formData, defaultFormData())
  originalFormData.value = null
  loadData()
}

const handleCancelEdit = () => {
  if (originalFormData.value) {
    Object.assign(formData, JSON.parse(JSON.stringify(originalFormData.value)))
  }
  isEditing.value = false
}

// ==================== 详情加载 ====================
const loadDetail = async (id) => {
  try {
    const res = await getInboundDetail(id)
    const data = res.code === 200 ? res.data : res
    if (!data) return

    Object.assign(formData, {
      id: data.id,
      inboundNo: data.inboundNo || '',
      orderType: data.orderType || 'NORMAL',
      bizMode: data.bizMode || 'PURCHASE',
      sourceNo: data.sourceNo || '',
      partnerId: data.partnerId,
      partnerName: data.partnerName || '',
      purchaseOrderId: data.orderId,
      purchaseOrderNo: data.orderNo || '',
      contractId: data.contractId,
      contractNo: data.contractNo || '',
      buyer: data.buyer || '',
      shopId: data.storeId,
      warehouseId: data.warehouseId,
      inboundDate: data.inboundDate || '',
      orderDept: data.orderDept || '',
      validStartDate: data.validStartDate || '',
      validEndDate: data.validEndDate || '',
      remark: data.remark || '',
      status: data.status || 'DRAFT',
      createBy: data.createBy || '',
      createTime: data.createTime || '',
      approveBy: data.approveBy || '',
      approveTime: data.approveTime || '',
      items: (data.items || []).map(item => ({
        id: item.id,
        skuId: item.skuId,
        skuCode: item.skuCode || '',
        skuBarcode: item.skuBarcode || '',
        skuName: item.skuName || '',
        specValues: item.specValues || '',
        purchaseUom: item.purchaseUom || '',
        conversionRate: item.conversionRate || 1,
        orderQty: item.orderQty || 0,
        qty: item.qty || 0,
        baseQty: item.baseQty || (Number(item.qty || 0) * Number(item.conversionRate || 1)),
        isGift: item.isGift || 0,
        taxInclusivePrice: item.taxInclusivePrice || 0,
        taxExclusivePrice: item.taxExclusivePrice || 0,
        taxRate: item.taxRate != null ? item.taxRate : 0,
        retailPrice: item.retailPrice || 0,
        grossAmount: item.grossAmount || 0,
        taxAmount: item.taxAmount || 0,
        netAmount: item.netAmount || 0
      }))
    })

    originalFormData.value = JSON.parse(JSON.stringify(formData))

    // 如果有合同ID，触发合同变更以加载关联选项
    if (data.contractId) {
      await handleContractChange(data.contractId)
      // 恢复表单中可能被覆盖的字段
      formData.deptId = data.deptId
      formData.shopId = data.storeId
      formData.warehouseId = data.warehouseId
    }
  } catch (e) {
    console.error('加载入库单详情失败', e)
    ElMessage.error('加载入库单详情失败')
  }
}

// ==================== 表单事件 ====================
const handleContractChange = async (val) => {
  const result = await onContractChange(val, {
    allDepts: deptOptions.value,
    allShops: orgOptions.value
  })
  if (result) {
    formData.contractNo = selectedContract.value?.contractNo || ''
    formData.partnerId = result.supplierId
    formData.partnerName = result.supplierName || ''
    contractDeptOptions.value = result.deptOptions
    if (result.deptId) formData.deptId = result.deptId
    // 合同变更后重新加载订单选项
    await loadOrderOptions()
  } else {
    formData.contractNo = ''
    formData.partnerId = null
    contractDeptOptions.value = []
    orderOptions.value = []
  }
}

const handleReceiveFromOrder = async (orderId) => {
  try {
    const res = await getPurchaseOrderDetail(orderId)
    const order = res.code === 200 ? res.data : res
    if (!order) { ElMessage.error('订单不存在'); return }

    showForm.value = true
    isEditing.value = true
    editingId.value = null
    fromOrder.value = true

    await loadFormDropdowns()

    // 先触发合同加载
    formData.contractId = order.contractId
    await handleContractChange(order.contractId)

    // 填充订单信息
    formData.orderType = order.orderType || 'NORMAL'
    formData.bizMode = order.bizMode || 'PURCHASE'
    formData.deptId = order.deptId
    formData.shopId = order.orgId
    formData.warehouseId = order.warehouseId
    formData.purchaseOrderId = order.id
    formData.purchaseOrderNo = order.orderNo
    formData.validStartDate = order.orderValidStart || ''
    formData.validEndDate = order.orderValidEnd || ''
    formData.remark = order.remark || ''

    // 填充商品明细（仅未完全收货的明细）
    if (order.items && order.items.length > 0) {
      const pendingItems = order.items.filter(item => {
        const received = item.receivedQty || 0
        return (item.qty || 0) - received > 0
      })
      if (pendingItems.length === 0) {
        ElMessage.warning('该订单已全部收货，无需再次收货')
        return
      }
      formData.items = pendingItems.map(item => {
        const received = item.receivedQty || 0
        const pending = (item.qty || 0) - received
        return {
          id: null,
          orderItemId: item.id,
          skuId: item.skuId,
          skuCode: item.skuCode || '',
          skuName: item.skuName || '',
          specValues: item.specValues || '',
          purchaseUom: item.purchaseUom || '',
          conversionRate: item.conversionRate || 1,
          orderQty: pending,
          qty: pending,
          baseQty: 0,
          isGift: item.isGift || 0,
          taxInclusivePrice: item.taxInclusivePrice || 0,
          taxExclusivePrice: item.taxExclusivePrice || 0,
          retailPrice: item.retailPrice || 0,
          taxRate: item.taxRate || 0,
          grossAmount: 0,
          taxAmount: 0,
          netAmount: 0
        }
      })
      // 计算每行金额
      formData.items.forEach(item => calcRowAmounts(item))
    }
  } catch (e) {
    console.error('加载订单信息失败', e)
    ElMessage.error('加载订单信息失败')
  }
}

const handlePartnerChange = (partnerId) => {
  const partner = partnerOptions.value.find(p => String(p.id) === String(partnerId))
  formData.partnerName = partner ? (partner.merchantName || '') : ''
}

const handleOrderChange = (orderId) => {
  const order = orderOptions.value.find(o => String(o.id) === String(orderId))
  formData.purchaseOrderNo = order ? (order.orderNo || '') : ''
  if (order) {
    formData.purchaseOrderId = order.id
  }
}

const handleOpenContractProduct = () => {
  if (!formData.contractId) {
    ElMessage.warning('请先选择合同')
    return
  }
  allContractItems.value = [...contractItems.value]
  contractProductQuery.keyword = ''
  contractProductQuery.productCode = ''
  contractProductQuery.skuCode = ''
  contractProductQuery.skuBarcode = ''
  contractProductQuery.pageNum = 1
  selectedContractProducts.value = []
  contractProductVisible.value = true
}

const handleContractProductSelect = (selection) => {
  selectedContractProducts.value = selection
}

const confirmContractProduct = async () => {
  if (selectedContractProducts.value.length === 0) {
    ElMessage.warning('请至少选择一项商品')
    return
  }
  for (const p of selectedContractProducts.value) {
    const exists = formData.items.some(item =>
      String(item.skuId) === String(p.productId) ||
      (item.skuCode && item.skuCode === (p.skuCode || ''))
    )
    if (exists) continue

    // 查询该商品的包装单位列表和默认采购单位
    let purchaseUom = p.unit || '件'
    let conversionRate = 1
    try {
      const [uomListRes, purchaseUomRes] = await Promise.all([
        getUomListByProduct(p.productId),
        getPurchaseUnitByProduct(p.productId)
      ])
      const list = (uomListRes.code === 200 ? uomListRes.data : uomListRes) || []
      uomMap.value[p.productId] = list
      const uom = purchaseUomRes.code === 200 ? purchaseUomRes.data : purchaseUomRes
      if (uom) {
        purchaseUom = uom.uomName || '件'
        conversionRate = uom.conversionRate || 1
      }
    } catch (e) {
      console.warn('查询包装单位失败, 使用默认值', e)
    }

    formData.items.push({
      id: null,
      skuId: p.productId,
      skuCode: p.skuCode || '',
      skuBarcode: p.skuBarcode || '',
      skuName: p.productName || '',
      specValues: p.specification || '',
      purchaseUom,
      conversionRate,
      orderQty: 0,
      qty: 0,
      baseQty: 0,
      isGift: 0,
      taxInclusivePrice: p.taxInclusivePrice || 0,
      taxExclusivePrice: 0,
      retailPrice: p.retailPrice || 0,
      taxRate: p.taxRate || 0,
      grossAmount: 0,
      taxAmount: 0,
      netAmount: 0,
      _savedPrice: p.taxInclusivePrice || 0
    })

    const lastItem = formData.items[formData.items.length - 1]
    calcRowAmounts(lastItem)
  }
  contractProductVisible.value = false
}

const handleAddEmptyRow = () => {
  formData.items.push({
    id: null,
    skuId: null,
    skuCode: '',
    skuBarcode: '',
    skuName: '',
    specValues: '',
    purchaseUom: '',
    conversionRate: 1,
    orderQty: 0,
    qty: 0,
    baseQty: 0,
    isGift: 0,
    taxInclusivePrice: 0,
    taxExclusivePrice: 0,
    retailPrice: 0,
    taxRate: 0,
    grossAmount: 0,
    taxAmount: 0,
    netAmount: 0
  })
}

const handleSkuCodeLookup = async (row) => {
  const code = row.skuCode?.trim()
  if (!code || row.skuId) return

  // 从合同商品列表中匹配 skuCode
  const matched = contractItems.value.find(
    c => c.skuCode === code || c.skuCode?.toLowerCase() === code.toLowerCase()
  )
  if (!matched) {
    ElMessage.warning(`SKU编码 "${code}" 不在当前合同商品中`)
    return
  }

  // 加载包装单位
  let purchaseUom = '件'
  let conversionRate = 1
  try {
    const [uomListRes, purchaseUomRes] = await Promise.all([
      getUomListByProduct(matched.productId),
      getPurchaseUnitByProduct(matched.productId)
    ])
    const list = (uomListRes.code === 200 ? uomListRes.data : uomListRes) || []
    uomMap.value[matched.productId] = list
    const uom = purchaseUomRes.code === 200 ? purchaseUomRes.data : purchaseUomRes
    if (uom) {
      purchaseUom = uom.uomName || '件'
      conversionRate = uom.conversionRate || 1
    }
  } catch (e) {
    console.warn('查询包装单位失败', e)
  }

  // 填充行数据
  row.skuId = matched.productId
  row.skuBarcode = matched.skuBarcode || ''
  row.skuName = matched.productName || ''
  row.specValues = matched.specification || ''
  row.retailPrice = matched.retailPrice || null
  row.purchaseUom = purchaseUom
  row.conversionRate = conversionRate
  row.taxInclusivePrice = matched.taxInclusivePrice || 0
  row.taxExclusivePrice = matched.taxExclusivePrice || 0
  row.taxRate = matched.taxRate || 0
  row._savedPrice = matched.taxInclusivePrice || 0
  calcRowAmounts(row)
}

const handleBarcodeLookup = async (row) => {
  const barcode = row.skuBarcode?.trim()
  if (!barcode || row.skuId) return

  // 从合同商品列表中匹配 skuBarcode
  const matched = contractItems.value.find(
    c => c.skuBarcode === barcode || c.skuBarcode?.toLowerCase() === barcode.toLowerCase()
  )
  if (!matched) {
    ElMessage.warning(`条码 "${barcode}" 不在当前合同商品中`)
    return
  }

  // 加载包装单位
  let purchaseUom = '件'
  let conversionRate = 1
  try {
    const [uomListRes, purchaseUomRes] = await Promise.all([
      getUomListByProduct(matched.productId),
      getPurchaseUnitByProduct(matched.productId)
    ])
    const list = (uomListRes.code === 200 ? uomListRes.data : uomListRes) || []
    uomMap.value[matched.productId] = list
    const uom = purchaseUomRes.code === 200 ? purchaseUomRes.data : purchaseUomRes
    if (uom) {
      purchaseUom = uom.uomName || '件'
      conversionRate = uom.conversionRate || 1
    }
  } catch (e) {
    console.warn('查询包装单位失败', e)
  }

  // 填充行数据
  row.skuId = matched.productId
  row.skuCode = matched.skuCode || ''
  row.skuName = matched.productName || ''
  row.specValues = matched.specification || ''
  row.retailPrice = matched.retailPrice || null
  row.purchaseUom = purchaseUom
  row.conversionRate = conversionRate
  row.taxInclusivePrice = matched.taxInclusivePrice || 0
  row.taxExclusivePrice = matched.taxExclusivePrice || 0
  row.taxRate = matched.taxRate || 0
  row._savedPrice = matched.taxInclusivePrice || 0
  calcRowAmounts(row)
}

// ==================== 保存/提交 ====================
const buildSubmitData = () => {
  return {
    id: formData.id,
    orgId: userStore.orgId,
    inboundNo: formData.inboundNo,
    orderType: formData.orderType,
    bizMode: formData.bizMode,
    sourceNo: formData.sourceNo,
    partnerId: formData.partnerId,
    partnerName: formData.partnerName,
    supplierId: formData.partnerId,
    supplierName: formData.partnerName,
    purchaseOrderId: formData.purchaseOrderId,
    purchaseOrderNo: formData.purchaseOrderNo,
    orderId: formData.purchaseOrderId,
    orderNo: formData.purchaseOrderNo,
    contractId: formData.contractId,
    contractNo: formData.contractNo,
    deptId: formData.deptId,
    buyer: formData.buyer,
    buyerName: formData.buyer,
    storeId: formData.shopId,
    storeName: orgOptions.value.find(o => String(o.id) === String(formData.shopId))?.orgName || '',
    warehouseId: formData.warehouseId,
    inboundDate: formData.inboundDate,
    orderDept: formData.orderDept,
    validDateStart: formData.validStartDate,
    validDateEnd: formData.validEndDate,
    remark: formData.remark,
    items: formData.items.map(item => ({
      id: item.id,
      orderItemId: item.orderItemId || null,
      skuId: item.skuId,
      skuCode: item.skuCode,
      skuBarcode: item.skuBarcode,
      skuName: item.skuName,
      specValues: item.specValues,
      purchaseUom: item.purchaseUom,
      conversionRate: item.conversionRate,
      orderQty: item.orderQty,
      qty: item.qty,
      isGift: item.isGift,
      taxInclusivePrice: item.taxInclusivePrice,
      taxExclusivePrice: item.taxExclusivePrice,
      retailPrice: item.retailPrice,
      taxRate: item.taxRate,
      grossAmount: item.grossAmount,
      taxAmount: item.taxAmount,
      netAmount: item.netAmount
    }))
  }
}

const handleSave = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    ElMessage.warning('请填写必填项')
    return
  }

  // 校验收货数量不超过订货数量（仅关联采购订单时校验，直接入库跳过）
  if (formData.orderId) {
    for (const item of formData.items) {
      if (item.qty != null && item.orderQty != null && Number(item.orderQty) > 0 && Number(item.qty) > Number(item.orderQty)) {
        ElMessage.warning(`商品【${item.skuName || item.skuCode}】收货数量(${item.qty})不能超过订货数量(${item.orderQty})`)
        return
      }
    }
  }

  saving.value = true
  try {
    const data = buildSubmitData()
    data.status = 'DRAFT'
    if (editingId.value && formData.id) {
      data.id = formData.id
      await updateInbound(data)
    } else {
      const res = await createInbound(data)
      const newId = (res.code === 200 ? res.data : (res.data?.id || res.data)) || null
      if (newId) {
        formData.id = newId
        editingId.value = newId
      }
    }
    ElMessage.success('保存成功')

    // Reload detail to get generated inboundNo etc.
    if (formData.id) {
      await loadDetail(formData.id)
    }

    isEditing.value = false
    originalFormData.value = JSON.parse(JSON.stringify(formData))
  } catch (e) {
    console.error('保存失败', e)
    ElMessage.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const handleSubmitAudit = async () => {
  if (!editingId.value && !formData.id) return
  try {
    await ElMessageBox.confirm('确定提交审核？提交后将无法修改。', '提交审核', { type: 'warning' })

    // Save first if there are pending changes
    saving.value = true
    try {
      const data = buildSubmitData()
      data.status = 'DRAFT'
      if (formData.id) {
        data.id = formData.id
        await updateInbound(data)
      } else {
        const res = await createInbound(data)
        const newId = (res.code === 200 ? res.data?.id : res?.id) || null
        if (newId) {
          formData.id = newId
          editingId.value = newId
        }
      }
    } catch (e) {
      ElMessage.error(e.message || '保存失败')
      return
    } finally {
      saving.value = false
    }

    // Then submit
    if (formData.id) {
      await submitInbound(formData.id)
      ElMessage.success('提交审核成功')
      await loadDetail(formData.id)
      isEditing.value = false
      originalFormData.value = JSON.parse(JSON.stringify(formData))
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('提交审核失败', e)
      ElMessage.error(e.message || '提交审核失败')
    }
  }
}

const handleConfirmInbound = async () => {
  if (!formData.id) return
  try {
    await ElMessageBox.confirm(
      `确定确认收货 ${formData.inboundNo}？确认后将更新库存并生成应付。`,
      '确认收货',
      { type: 'warning' }
    )
    await confirmInbound(formData.id)
    ElMessage.success('确认收货成功')
    await loadDetail(formData.id)
    originalFormData.value = JSON.parse(JSON.stringify(formData))
  } catch (e) {
    if (e !== 'cancel') {
      console.error('确认收货失败', e)
      ElMessage.error(e.message || '确认收货失败')
    }
  }
}

const handleCancelInbound = async () => {
  if (!formData.id) return
  try {
    await ElMessageBox.confirm(`确定取消入库单 ${formData.inboundNo}？`, '取消入库', { type: 'warning' })
    await cancelInbound(formData.id)
    ElMessage.success('取消成功')
    await loadDetail(formData.id)
    originalFormData.value = JSON.parse(JSON.stringify(formData))
  } catch (e) {
    if (e !== 'cancel') {
      console.error('取消失败', e)
      ElMessage.error(e.message || '取消失败')
    }
  }
}

// ==================== 初始化 ====================
const initPage = async () => {
  loadData()
  await loadPartners()
  await loadWarehouses()
  await loadShops()
  await loadDepts()
  await loadContracts()
}

onMounted(async () => {
  await initPage()
  if (route.query.orderId) {
    await handleReceiveFromOrder(route.query.orderId)
  }
})

onActivated(async () => {
  if (route.query.orderId) {
    await initPage()
    await handleReceiveFromOrder(route.query.orderId)
  }
})

</script>

<style lang="scss" scoped>
.page-container {
  padding: 0;
}

/* ========== 列表模式 ========== */
.filter-section {
  background: var(--bg-card, #fff);
  border-radius: 8px;
  border: 1px solid var(--border-light, #E2E8F0);
  padding: 16px 20px 4px;
  margin-bottom: 12px;
}

.toolbar-section {
  margin-bottom: 12px;
}

.pagination-section {
  display: flex;
  justify-content: flex-end;
  padding: 14px 0 4px;
}

.code-col {
  font-family: 'SF Mono', 'Menlo', 'Consolas', monospace;
  color: var(--text-secondary, #718096);
  font-size: 12px;
}

/* ========== 详情/表单模式 ========== */
.form-page {
  .form-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 12px;
    }

    .header-right {
      display: flex;
      align-items: center;
      gap: 8px;
    }
  }

  .record-code {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary, #303133);
  }

  .record-status {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    font-size: 13px;
    color: var(--text-secondary, #909399);
  }

  .status-dot {
    display: inline-block;
    width: 8px;
    height: 8px;
    border-radius: 50%;

    &.status-draft { background: #909399; }
    &.status-approved { background: #E6A23C; }
    &.status-confirmed { background: #67C23A; }
    &.status-cancelled { background: #F56C6C; }
  }

  .mode-tag {
    font-size: 12px;
    color: var(--text-secondary, #909399);
    background: var(--bg-muted, #f5f7fa);
    padding: 2px 8px;
    border-radius: 4px;
  }
}

.form-section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #303133);
  padding: 8px 0;
  margin: 12px 0 8px;
  border-bottom: 1px solid var(--border-light, #E2E8F0);
  overflow: hidden;

  &:first-child {
    margin-top: 0;
  }
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0 16px;
}

/* ========== 商品明细 ========== */
.items-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 12px 0 8px;

  .items-toolbar-title {
    font-size: 14px;
    font-weight: 600;
  }
}

/* ========== 审计信息 ========== */
.audit-info {
  display: flex;
  gap: 24px;
  padding: 12px 0 0;
  font-size: 12px;
  color: var(--text-secondary, #718096);
  border-top: 1px solid var(--border-light, #E2E8F0);
  margin-top: 12px;
}

/* ========== 明细表格紧凑行高（仅详情页） ========== */
.form-page {
  :deep(.el-table--small) {
    .el-table__cell {
      padding: 2px 0;
    }
    .el-input-number.el-input-number--small {
      .el-input__inner {
        height: 24px;
        line-height: 24px;
      }
    }
    .el-input.el-input--small {
      .el-input__inner {
        height: 24px;
        line-height: 24px;
      }
    }
  }

  :deep(.el-card) {
    min-height: calc(100vh - 120px);
  }
}
</style>
