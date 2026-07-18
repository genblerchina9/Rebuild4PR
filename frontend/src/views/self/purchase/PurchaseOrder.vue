<template>
  <div class="page-container">
    <!-- ==================== 列表视图 ==================== -->
    <div v-if="!showForm">
      <!-- 搜索区 -->
      <div class="filter-section">
        <el-form :inline="true" :model="queryParams" size="default">
          <el-form-item label="订单编号">
            <el-input v-model="queryParams.orderNo" placeholder="请输入订单编号" clearable style="width: 180px" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="供应商">
            <el-select v-model="queryParams.supplierId" placeholder="全部" clearable filterable style="width: 180px" :teleported="false">
              <el-option v-for="p in partnerOptions" :key="p.id" :label="p.merchantName" :value="p.id" />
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
              style="width: 180px"
              :teleported="false"
              :render-after-expand="false"
            />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 130px" :teleported="false">
              <el-option label="草稿" value="DRAFT" />
              <el-option label="待审核" value="PENDING" />
              <el-option label="已审批" value="APPROVED" />
              <el-option label="已驳回" value="REJECTED" />
              <el-option label="部分收货" value="PARTIAL_RECEIVED" />
              <el-option label="全部收货" value="FULLY_RECEIVED" />
              <el-option label="已完成" value="COMPLETED" />
              <el-option label="已取消" value="CANCELLED" />
            </el-select>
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
        <el-button @click="importVisible = true">
          <FileUp :size="14" /> 导入
        </el-button>
        <ImportExcelDialog
          v-model:visible="importVisible"
          title="导入采购订单"
          upload-url="/api/self/purchase-order/import"
          template-url="/api/self/purchase-order/import-template"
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
      <el-table v-loading="loading" :data="tableData" border stripe size="small" style="width: 100%"
        show-summary
        :summary-method="listSummary"
      >
        <el-table-column prop="orderNo" label="订单编号" width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="code-col">{{ row.orderNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="supplierName" label="供应商" min-width="120" show-overflow-tooltip />
        <el-table-column prop="orgName" label="门店" width="100" show-overflow-tooltip />
        <el-table-column prop="contractNo" label="合同号" width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="code-col">{{ row.contractNo || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="deptName" label="采购部门" width="100" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="库位" width="100" show-overflow-tooltip />
        <el-table-column prop="totalQty" label="订货数量" width="90" align="right">
          <template #default="{ row }">{{ row.totalQty || 0 }}</template>
        </el-table-column>
        <el-table-column prop="totalReceivedQty" label="已收货数量" width="100" align="right">
          <template #default="{ row }">{{ row.totalReceivedQty || 0 }}</template>
        </el-table-column>
        <el-table-column label="待收货数量" width="100" align="right">
          <template #default="{ row }">{{ (row.totalQty || 0) - (row.totalReceivedQty || 0) }}</template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="订货金额(含税)" width="120" align="right">
          <template #default="{ row }">
            <span v-if="row.totalAmount != null">{{ Number(row.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalNetAmount" label="订货金额" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.totalNetAmount != null">{{ Number(row.totalNetAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalTaxAmount" label="税额" width="90" align="right">
          <template #default="{ row }">
            <span v-if="row.totalTaxAmount != null">{{ Number(row.totalTaxAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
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
        <el-table-column prop="createTime" label="创建时间" width="160" align="center" />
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
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="edit">
                    <Edit :size="14" style="margin-right: 6px;" /> 编辑
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="submit">
                    提交审批
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="delete" divided>
                    <Trash2 :size="14" style="margin-right: 6px;" /> 删除
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'PENDING'" command="approve">
                    审批通过
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'PENDING'" command="reject" divided>
                    驳回
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'APPROVED' || row.status === 'PARTIAL_RECEIVED'" command="receive">
                    <Truck :size="14" style="margin-right: 6px;" /> 收货
                  </el-dropdown-item>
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

    <!-- ==================== 详情/表单视图 ==================== -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="form-header">
            <div class="header-left">
              <el-button @click="handleBack">
                <ArrowLeft :size="14" /> 返回列表
              </el-button>
              <span class="record-code">{{ formData.orderNo || '新增采购订单' }}</span>
              <el-tag v-if="editingId && formData.status" :type="statusTagType(formData.status)" size="small" effect="plain">{{ statusLabel(formData.status) }}</el-tag>
            </div>
            <div class="header-right">
              <el-button v-if="!isEditing && editingId && formData.status === 'DRAFT'" type="primary" @click="isEditing = true">
                <Pencil :size="14" /> 编辑
              </el-button>
              <el-button v-if="!isEditing && editingId && formData.status === 'DRAFT'" type="success" @click="handleSubmitOrder">
                提交审批
              </el-button>
              <el-button v-if="!isEditing && editingId && formData.status === 'PENDING'" type="success" @click="handleApproveOrder">
                审批通过
              </el-button>
              <el-button v-if="!isEditing && editingId && formData.status === 'PENDING'" type="warning" @click="handleRejectOrder">
                驳回
              </el-button>
              <el-button v-if="!isEditing && editingId" @click="handlePrint">
                <Printer :size="14" /> 打印
              </el-button>
              <el-button v-if="!isEditing && editingId" @click="handleExportDetail">
                <FileDown :size="14" /> 导出明细
              </el-button>
              <el-button v-if="isEditing" @click="handleCancelEdit">取消</el-button>
              <el-button v-if="isEditing" type="primary" :loading="saving" @click="handleSave">
                <Save :size="14" /> 保存
              </el-button>
            </div>
          </div>
        </template>

        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px" :disabled="!isEditing">
          <div class="section-title">基本信息</div>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="合同号" prop="contractId">
                <el-select v-model="formData.contractId" placeholder="请选择合同" filterable style="width: 100%" :teleported="false" @change="handleContractChange">
                  <el-option v-for="c in contractOptions" :key="c.id" :label="c.contractNo" :value="c.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="供应商" prop="supplierId">
                <el-select v-model="formData.supplierId" placeholder="自动带出" filterable style="width: 100%" :teleported="false" disabled>
                  <el-option v-for="p in partnerOptions" :key="p.id" :label="p.merchantName" :value="p.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="采购部门" prop="deptId">
                <el-select v-model="formData.deptId" placeholder="请选择采购部门" filterable style="width: 100%" :teleported="false">
                  <el-option v-for="d in contractDeptOptions" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="门店" required>
                <el-input :model-value="userStore.orgName || ''" disabled placeholder="当前组织" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="库位" prop="warehouseId">
                <el-select v-model="formData.warehouseId" placeholder="请选择库位" filterable style="width: 100%" :teleported="false">
                  <el-option v-for="w in filteredWarehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="订单类型" prop="orderType">
                <el-select v-model="formData.orderType" placeholder="请选择" style="width: 100%" :teleported="false">
                  <el-option label="普通订单" value="NORMAL" />
                  <el-option label="紧急订单" value="URGENT" />
                </el-select>
              </el-form-item>
            </el-col>
	            <el-col :span="8">
	              <el-form-item label="经营方式" prop="bizMode">
	                <el-select v-model="formData.bizMode" placeholder="请选择" style="width: 100%" :teleported="false">
	                  <el-option label="自营采购" value="PURCHASE" />
	                  <el-option label="代销" value="CONSIGN" />
	                </el-select>
	              </el-form-item>
	            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="预计到货日期">
                <el-date-picker v-model="formData.expectedArrivalDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择" style="width: 100%" :teleported="false" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="订货有效期" prop="orderValidStart">
                <el-date-picker v-model="formData.orderValidRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 100%" :teleported="false" @change="onValidRangeChange" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="备注">
                <el-input v-model="formData.remark" placeholder="请输入备注" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 商品明细 -->
          <div class="section-title">
            <span>商品明细</span>
            <div v-if="isEditing" style="display:inline-flex;gap:8px;margin-left:12px;">
              <el-button size="small" @click="handleSelectProduct">
                <Search :size="12" /> 选择商品
              </el-button>
              <el-button size="small" @click="handleAddItem">
                <Plus :size="12" /> 增行
              </el-button>
            </div>
          </div>
          <el-table :data="formData.items" border size="small" show-summary :summary-method="getSummary">
            <el-table-column prop="skuCode" label="SKU编码" min-width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <el-input
                  v-if="isEditing && !row.skuId"
                  v-model="row.skuCode"
                  size="small"
                  placeholder="输入SKU编码回车"
                  @keyup.enter="handleSkuCodeLookup(row)"
                  @blur="row.skuCode && handleSkuCodeLookup(row)"
                />
                <span v-else class="code-col">{{ row.skuCode || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="skuBarcode" label="SKU条码" width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ row.skuBarcode || '-' }}</template>
            </el-table-column>
            <el-table-column prop="skuName" label="商品名称" min-width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <span>{{ row.skuName || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="specValues" label="规格" min-width="80" show-overflow-tooltip>
              <template #default="{ row }">
                <span>{{ row.specValues || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="零售价" width="90" align="right">
              <template #default="{ row }">
                <span>{{ row.retailPrice != null ? Number(row.retailPrice).toFixed(2) : '-' }}</span>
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
              <template #default="{ row }">
                <span>{{ row.conversionRate || 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="订货数量" width="90" align="right" prop="qty">
              <template #default="{ row }">
                <el-input-number v-if="isEditing" v-model="row.qty" :min="1" :controls="false" size="small" style="width: 70px" @change="calcItemAmount(row)" />
                <span v-else>{{ row.qty || 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="基本数量" width="80" align="right" prop="baseQty">
              <template #default="{ row }">{{ row.baseQty || 0 }}</template>
            </el-table-column>
            <el-table-column label="已收货数量" width="100" align="right">
              <template #default="{ row }">{{ row.receivedQty || 0 }}</template>
            </el-table-column>
            <el-table-column label="待收货数量" width="100" align="right">
              <template #default="{ row }">{{ (row.qty || 0) - (row.receivedQty || 0) }}</template>
            </el-table-column>
            <el-table-column label="赠品" width="55" align="center">
              <template #default="{ row }">
                <el-checkbox v-if="isEditing" v-model="row.isGift" :true-value="1" :false-value="0" size="small" @change="onGiftChange(row)" />
                <el-tag v-else-if="row.isGift === 1" type="success" size="small">赠</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="采购价(含税)" width="110" align="right">
              <template #default="{ row }">
                <el-input-number v-if="isEditing" v-model="row.taxInclusivePrice" :min="0" :precision="4" :controls="false" size="small" style="width: 90px" @change="calcItemAmount(row)" />
                <span v-else>{{ row.taxInclusivePrice != null ? Number(row.taxInclusivePrice).toFixed(2) : '0.00' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="采购价" width="100" align="right">
              <template #default="{ row }">
                <span>{{ row.taxExclusivePrice != null ? Number(row.taxExclusivePrice).toFixed(4) : '0.0000' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="税率(%)" width="80" align="center">
              <template #default="{ row }">
                <el-input-number v-if="isEditing" v-model="row.taxRate" :min="0" :max="100" :precision="2" :controls="false" size="small" style="width: 60px" @change="calcItemAmount(row)" />
                <span v-else>{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="订货金额(含税)" width="120" align="right" prop="grossAmount">
              <template #default="{ row }">{{ row.grossAmount != null ? Number(row.grossAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
            <el-table-column label="税额" width="100" align="right" prop="taxAmount">
              <template #default="{ row }">{{ row.taxAmount != null ? Number(row.taxAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
            <el-table-column label="订货金额" width="110" align="right" prop="netAmount">
              <template #default="{ row }">{{ row.netAmount != null ? Number(row.netAmount).toFixed(2) : '0.00' }}</template>
            </el-table-column>
            <el-table-column label="零售金额" width="110" align="right" prop="retailAmount">
              <template #default="{ row }">{{ row.retailPrice != null ? Number(row.retailPrice * (row.baseQty || row.qty || 0)).toFixed(2) : '0.00' }}</template>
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
        <div class="filter-section" style="margin-bottom: 12px;">
          <el-form :inline="true" :model="contractProductQuery" size="default" @submit.prevent>
            <el-form-item label="商品编码">
              <el-input v-model="contractProductQuery.productCode" placeholder="商品编码" clearable style="width: 120px" @keyup.enter="contractProductQuery.pageNum = 1" />
            </el-form-item>
            <el-form-item label="SKU编码">
              <el-input v-model="contractProductQuery.skuCode" placeholder="SKU编码" clearable style="width: 120px" @keyup.enter="contractProductQuery.pageNum = 1" />
            </el-form-item>
            <el-form-item label="条码">
              <el-input v-model="contractProductQuery.skuBarcode" placeholder="SKU条码" clearable style="width: 120px" @keyup.enter="contractProductQuery.pageNum = 1" />
            </el-form-item>
            <el-form-item label="名称">
              <el-input v-model="contractProductQuery.keyword" placeholder="商品名称" clearable style="width: 140px" @keyup.enter="contractProductQuery.pageNum = 1">
                <template #prefix><Search :size="14" /></template>
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-button @click="contractProductQuery.pageNum = 1"><RefreshCcw :size="14" /> 重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <el-table :data="pagedContractItems" border size="small" max-height="350" @selection-change="handleContractProductSelect">
          <el-table-column type="selection" width="40" />
          <el-table-column prop="productCode" label="商品编码" width="100" show-overflow-tooltip />
          <el-table-column prop="skuCode" label="SKU编码" width="100" show-overflow-tooltip />
          <el-table-column prop="skuBarcode" label="SKU条码" width="120" show-overflow-tooltip>
            <template #default="{ row }">{{ row.skuBarcode || '-' }}</template>
          </el-table-column>
          <el-table-column prop="productName" label="商品名称" min-width="120" show-overflow-tooltip />
          <el-table-column prop="specification" label="规格" width="80" show-overflow-tooltip />
          <el-table-column prop="retailPrice" label="零售价" width="90" align="right">
            <template #default="{ row }">{{ row.retailPrice != null ? Number(row.retailPrice).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="taxInclusivePrice" label="采购价(含税)" width="110" align="right">
            <template #default="{ row }">{{ row.taxInclusivePrice != null ? Number(row.taxInclusivePrice).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="taxExclusivePrice" label="采购价" width="100" align="right">
            <template #default="{ row }">{{ row.taxExclusivePrice != null ? Number(row.taxExclusivePrice).toFixed(4) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="taxRate" label="税率%" width="70" align="center" />
        </el-table>
        <div style="display:flex;justify-content:space-between;align-items:center;margin-top:12px;">
          <el-pagination
            v-model:current-page="contractProductQuery.pageNum"
            v-model:page-size="contractProductQuery.pageSize"
            :total="filteredContractItemTotal"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            size="small"
          />
          <div style="display:flex;gap:8px;align-items:center;">
            <span v-if="selectedContractProducts.length" style="font-size:13px;color:var(--text-secondary);">已选 <b>{{ selectedContractProducts.length }}</b> 项</span>
            <el-button @click="contractProductVisible = false">取消</el-button>
            <el-button type="primary" :disabled="selectedContractProducts.length === 0" @click="confirmProductSelect">确认添加</el-button>
          </div>
        </div>
      </el-dialog>

      <!-- 打印预览 -->
      <PrintPreviewDialog
        v-model:visible="printDialogVisible"
        title="采购订单打印"
      >
        <HiprintRenderer
          v-if="printDialogVisible && orderPrint.hasCustomTemplate.value"
          :template-json="orderPrint.customTemplate.value"
          :print-data="orderPrintData"
        />
        <PurchaseOrderPrintTemplate
          v-else-if="printDialogVisible"
          :order="formData"
          :items="formData.items"
        />
      </PrintPreviewDialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Pencil, Save, Truck, Search, RefreshCcw, Plus, Edit, Trash2, Eye, FileUp, FileDown, Printer, MoreVertical } from 'lucide-vue-next'
import {
  getPurchaseOrderPage,
  createPurchaseOrder,
  updatePurchaseOrder,
  deletePurchaseOrder,
  getPurchaseOrderDetail,
  submitPurchaseOrder,
  approvePurchaseOrder,
  rejectPurchaseOrder,
  getPurchaseContractPage,
  getLocationList
} from '@/api/self/index'
import { getMerchantPage } from '@/api/merchant/info'
import { getPurchaseUnit, getUomList, getUomListByProduct, getPurchaseUnitByProduct } from '@/api/merchant/product'
import { getDeptTree } from '@/api/dept'
import { useDeptTree } from '@/composables/useDeptTree'
import { useUserStore } from '@/stores/user'
import { useContractSelection } from '../composables/useContractSelection'
import ImportExcelDialog from './components/ImportExcelDialog.vue'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import PurchaseOrderPrintTemplate from '@/components/PrintPreview/templates/PurchaseOrderPrintTemplate.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'
import { exportToExcel } from '@/utils/excelExport'

// ==================== 列表状态 ====================
const importVisible = ref(false)
const importForm = reactive({
  contractId: null,
  deptId: null,
  warehouseId: null
})
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  orderNo: '',
  supplierId: null,
  deptId: null,
  status: null
})

// ==================== 打印 ====================
const printDialogVisible = ref(false)
const orderPrint = usePrintTemplate('PURCHASE_ORDER')
const orderPrintData = ref(null)

// ==================== 详情/表单状态 ====================
const showForm = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)
const router = useRouter()
const userStore = useUserStore()
const { contractItems, supplierLocked, deptOptions: contractDeptOptions, shopOptions: contractShopOptions, onContractChange, selectedContract, resetContractData } = useContractSelection()
const contractOptions = ref([])
const contractProductVisible = ref(false)
const selectedContractProducts = ref([])

// 合同商品筛选/分页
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

let savedFormData = null

const defaultFormData = () => ({
  orderNo: '',
  contractId: null,
  contractNo: '',
  orderType: 'NORMAL',
  bizMode: 'PURCHASE',
  expectedArrivalDate: '',
  orderValidStart: '',
  orderValidEnd: '',
  orderValidRange: null,
  remark: '',
  supplierId: null,
  deptId: null,
  shopId: null,
  warehouseId: null,
  status: 'DRAFT',
  createBy: '',
  createTime: '',
  approveBy: '',
  approveTime: '',
  supplierName: '',
  warehouseName: '',
  items: []
})

const formData = reactive(defaultFormData())

const formRules = {
  contractId: [{ required: true, message: '请选择合同', trigger: 'change' }],
  supplierId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  deptId: [{ required: true, message: '请选择采购部门', trigger: 'change' }],
  orderType: [{ required: true, message: '请选择订单类型', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择库位', trigger: 'change' }],
  orderValidStart: [{ required: true, message: '请选择订货有效期', trigger: 'change' }],
  orderValidEnd: [{ required: true, message: '请选择订货有效期', trigger: 'change' }]
}

// ==================== 下拉选项 ====================
const partnerOptions = ref([])
const warehouseOptions = ref([])
const { treeData: deptOptions, load: loadDepts } = useDeptTree()

const loadPartners = async () => {
  try {
    const res = await getMerchantPage({ pageNum: 1, pageSize: 500 }).catch(() => ({ data: { records: [] } }))
    partnerOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) { console.error('加载供应商失败', e) }
}

const loadWarehouses = async () => {
  try {
    const res = await getLocationList()
    warehouseOptions.value = (res.code === 200 ? res.data : res) || []
  } catch (e) { console.error('加载库位失败', e) }
}

// ==================== 状态映射 ====================
const statusTagType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger', CANCELLED: 'info', PARTIAL_RECEIVED: '', FULLY_RECEIVED: 'success', COMPLETED: 'success' }
  return map[status] || 'info'
}

const statusLabel = (status) => {
  const map = { DRAFT: '草稿', PENDING: '待审核', APPROVED: '已审批', REJECTED: '已驳回', CANCELLED: '已取消', PARTIAL_RECEIVED: '部分收货', FULLY_RECEIVED: '全部收货', COMPLETED: '已完成' }
  return map[status] || status || ''
}

// ==================== 列表操作 ====================
const listSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = '合计'; return }
    if (col.property === 'totalQty' || col.property === 'totalReceivedQty') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0)
    } else if (col.label === '待收货数量') {
      sums[index] = data.reduce((sum, row) => sum + ((Number(row.totalQty) || 0) - (Number(row.totalReceivedQty) || 0)), 0)
    } else if (col.property === 'totalAmount' || col.property === 'totalNetAmount' || col.property === 'totalTaxAmount' || col.property === 'totalRetailAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    } else { sums[index] = '' }
  })
  return sums
}
const loadData = async () => {
  loading.value = true
  try {
    const res = await getPurchaseOrderPage(queryParams)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || []
      total.value = Number(res.data.total) || 0
    }
  } catch (e) {
    console.error('加载采购订单失败', e)
  } finally {
    loading.value = false
  }
}

const loadContracts = async () => {
  try {
    const res = await getPurchaseContractPage({ pageNum: 1, pageSize: 500, status: 'ACTIVE' })
    contractOptions.value = (res.code === 200 ? res.data?.records : res?.records) || []
  } catch (e) { console.error('加载合同失败', e) }
}

const filteredWarehouseOptions = computed(() => {
  return warehouseOptions.value
})

const handleContractChange = async (val) => {
  const result = await onContractChange(val, {
    allDepts: deptOptions.value,
    allShops: []
  })
  if (result) {
    formData.contractNo = selectedContract.value?.contractNo || ''
    formData.supplierId = result.supplierId
    if (result.deptId) formData.deptId = result.deptId
  }
}

const handleReceive = (row) => {
  router.push({ path: '/self-management/purchase/inbound-list', query: { orderId: String(row.id) } })
}

const handleQuery = () => { queryParams.pageNum = 1; loadData() }

const resetQuery = () => {
  queryParams.orderNo = ''
  queryParams.supplierId = null
  queryParams.deptId = null
  queryParams.status = null
  queryParams.pageNum = 1
  loadData()
}

// ==================== 打开详情/表单 ====================
const handleAdd = () => {
  editingId.value = null
  isEditing.value = true
  Object.assign(formData, defaultFormData())
  resetContractData()
  savedFormData = null
  showForm.value = true
}

const handleEdit = async (row) => {
  editingId.value = row.id
  isEditing.value = true
  await loadDetail(row.id)
  savedFormData = JSON.parse(JSON.stringify(formData))
  showForm.value = true
}

const handleView = async (row) => {
  editingId.value = row.id
  isEditing.value = false
  await loadDetail(row.id)
  savedFormData = null
  showForm.value = true
}

const loadDetail = async (id) => {
  try {
    const res = await getPurchaseOrderDetail(id)
    const data = res.code === 200 ? res.data : res
    if (data) {
      Object.assign(formData, {
        orderNo: data.orderNo || '',
        contractId: data.contractId || null,
        contractNo: data.contractNo || '',
        orderType: data.orderType || 'NORMAL',
        expectedArrivalDate: data.expectedArrivalDate || '',
        remark: data.remark || '',
        supplierId: data.supplierId,
        deptId: data.deptId,
        shopId: data.shopId || null,
        warehouseId: data.warehouseId,
        status: data.status || 'DRAFT',
        orderValidStart: data.orderValidStart || '',
        orderValidEnd: data.orderValidEnd || '',
        orderValidRange: data.orderValidStart && data.orderValidEnd ? [data.orderValidStart, data.orderValidEnd] : null,
        createBy: data.createBy || '',
        createTime: data.createTime || '',
        approveBy: data.approveBy || '',
        approveTime: data.approveTime || '',
        supplierName: data.supplierName || '',
        warehouseName: data.warehouseName || '',
        items: (data.items || []).map(item => ({ ...item }))
      })
      // 触发合同变更以填充部门选项（解决部门显示ID而非名称的问题）
      if (data.contractId) {
        await onContractChange(data.contractId, {
          allDepts: deptOptions.value,
          allShops: []
        })
        // 恢复表单中的 deptId（onContractChange 可能改变它）
        if (data.deptId) formData.deptId = data.deptId
      }
      // 加载明细行中各 SKU 的包装单位列表（订单行 skuId 实际是商品主表ID）
      const productIds = [...new Set((data.items || []).map(i => i.skuId).filter(Boolean))]
      await Promise.all(productIds.map(id => loadUomForProduct(id)))
      // 记住每行的原始采购价（用于赠品恢复）
      formData.items.forEach(item => {
        if (!item._savedPrice) item._savedPrice = item.taxInclusivePrice
      })
    }
  } catch (e) {
    console.error('加载采购订单详情失败', e)
    ElMessage.error('加载详情失败')
  }
}

// ==================== 表单操作 ====================
const handleBack = () => { showForm.value = false; loadData() }

const handleCancelEdit = () => {
  if (savedFormData) Object.assign(formData, JSON.parse(JSON.stringify(savedFormData)))
  isEditing.value = false
}

const onValidRangeChange = (val) => {
  if (val && val.length === 2) {
    formData.orderValidStart = val[0]
    formData.orderValidEnd = val[1]
  } else {
    formData.orderValidStart = ''
    formData.orderValidEnd = ''
  }
}

const handleSave = async () => {
  try { await formRef.value.validate() } catch { return }
  if (formData.items.length === 0) { ElMessage.warning('请至少添加一条商品明细'); return }
  saving.value = true
  try {
    const data = {
      orderType: formData.orderType,
      bizMode: formData.bizMode,
      expectedArrivalDate: formData.expectedArrivalDate,
      orderValidStart: formData.orderValidStart,
      orderValidEnd: formData.orderValidEnd,
      remark: formData.remark,
      contractId: formData.contractId,
      contractNo: formData.contractNo,
      supplierId: formData.supplierId,
      deptId: formData.deptId,
      shopId: formData.shopId,
      orgId: userStore.orgId,
      warehouseId: formData.warehouseId,
      items: formData.items.map(item => ({
        skuId: item.skuId,
        productCode: item.productCode,
        skuCode: item.skuCode,
        skuName: item.skuName,
        specValues: item.specValues,
        purchaseUom: item.purchaseUom,
        conversionRate: item.conversionRate,
        baseQty: item.baseQty,
        isGift: item.isGift,
        qty: item.qty,
        taxInclusivePrice: item.taxInclusivePrice,
        taxRate: item.taxRate,
        retailPrice: item.retailPrice
      }))
    }
    if (editingId.value) {
      data.id = editingId.value
      await updatePurchaseOrder(data)
    } else {
      const createRes = await createPurchaseOrder(data)
      const newId = createRes.code === 200 ? createRes.data : (createRes.data?.id || createRes.data)
      if (newId) editingId.value = newId
    }
    ElMessage.success(editingId.value ? '修改成功' : '新增成功')
    // 重载详情，保留在详情页
    if (editingId.value) {
      try {
        await loadDetail(editingId.value)
      } catch (e) {
        console.error('重载详情失败', e)
        formData.status = 'DRAFT'
      }
    }
    savedFormData = JSON.parse(JSON.stringify(formData))
    isEditing.value = false
    await nextTick()
  } catch (e) { console.error('保存采购订单失败', e) }
  finally { saving.value = false }
}

// ==================== 明细操作 ====================
const calcItemAmount = (row) => {
  const qty = Number(row.qty) || 0
  const price = Number(row.taxInclusivePrice) || 0
  const rate = Number(row.taxRate) || 0
  const conversionRate = Number(row.conversionRate) || 1
  row.baseQty = qty * conversionRate
  // 金额 = 基本数量 × 单价（单价是基本单位的价格）
  const gross = +(row.baseQty * price).toFixed(2)
  const net = +(gross / (1 + rate / 100)).toFixed(2)
  const tax = +(gross - net).toFixed(2)
  row.grossAmount = row.isGift === 1 ? 0 : gross
  row.taxAmount = row.isGift === 1 ? 0 : tax
  row.netAmount = row.isGift === 1 ? 0 : net
  row.taxExclusivePrice = rate > 0 ? +(price / (1 + rate / 100)).toFixed(4) : price
}

const onGiftChange = (row) => {
  if (!row.skuId) return
  // 检查切换后是否与现有行重复
  if (isDuplicateItem(row.skuId, row.purchaseUom, row.isGift, row)) {
    const label = row.isGift === 1 ? '赠品' : '正常品'
    ElMessage.warning(`该商品作为${label}已存在`)
    row.isGift = row.isGift === 1 ? 0 : 1  // 恢复
    return
  }
  if (row.isGift === 1) {
    row._savedPrice = row.taxInclusivePrice
    row.taxInclusivePrice = 0
  } else {
    if (row._savedPrice != null && row._savedPrice > 0) {
      row.taxInclusivePrice = row._savedPrice
    }
  }
  calcItemAmount(row)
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
  calcItemAmount(row)
}

const handleAddItem = () => {
  formData.items.push({ skuId: null, productCode: '', skuCode: '', skuName: '', specValues: '', retailPrice: null, purchaseUom: '件', conversionRate: 1, baseQty: 0, isGift: 0, qty: 1, taxInclusivePrice: 0, taxExclusivePrice: 0, taxRate: 0, grossAmount: 0, taxAmount: 0, netAmount: 0 })
}

// 同一 SKU + 同一单位 + 同一赠品标识 不允许重复
const isDuplicateItem = (skuId, uom, isGift, excludeRow) => {
  return formData.items.some(
    i => i !== excludeRow && i.skuId && String(i.skuId) === String(skuId)
      && i.purchaseUom === uom && (i.isGift || 0) === (isGift || 0)
  )
}

// 通过 SKU 编码从当前合同商品中查找并填充行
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
  row.productCode = matched.productCode || ''
  row.skuName = matched.productName || ''
  row.specValues = matched.specification || ''
  row.retailPrice = matched.retailPrice || null
  row.purchaseUom = purchaseUom
  row.conversionRate = conversionRate
  row.taxInclusivePrice = matched.taxInclusivePrice || 0
  row.taxExclusivePrice = matched.taxExclusivePrice || 0
  row.taxRate = matched.taxRate || 0
  row._savedPrice = matched.taxInclusivePrice || 0
  calcItemAmount(row)
}

const handleSelectProduct = () => {
  if (!formData.contractId) { ElMessage.warning('请先选择合同'); return }
  allContractItems.value = [...contractItems.value]
  contractProductQuery.keyword = ''
  contractProductQuery.productCode = ''
  contractProductQuery.skuCode = ''
  contractProductQuery.skuBarcode = ''
  contractProductQuery.pageNum = 1
  selectedContractProducts.value = []
  contractProductVisible.value = true
}

const handleContractProductSelect = (rows) => {
  selectedContractProducts.value = rows
}

const confirmProductSelect = async () => {
  for (const p of selectedContractProducts.value) {
    // 合同明细的 productId 是商品主表ID，用 by-product 接口查 UOM
    let purchaseUom = '件'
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
    // 同一 SKU + 同一单位 + 正常品 不允许重复
    if (isDuplicateItem(p.productId, purchaseUom, 0, null)) continue
    formData.items.push({
      skuId: p.productId, productCode: p.productCode || '', skuCode: p.skuCode || '', skuName: p.productName,
      specValues: p.specification || '', retailPrice: p.retailPrice || null,
      purchaseUom, conversionRate, baseQty: 0, isGift: 0,
      qty: 1,
      taxInclusivePrice: p.taxInclusivePrice || 0,
      taxExclusivePrice: p.taxExclusivePrice || 0,
      taxRate: p.taxRate || 0,
      grossAmount: 0, taxAmount: 0, netAmount: 0,
      _savedPrice: p.taxInclusivePrice || 0
    })
    calcItemAmount(formData.items[formData.items.length - 1])
  }
  contractProductVisible.value = false
}

const getSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = '合计'; return }
    if (col.property === 'qty') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.qty) || 0), 0)
    } else if (col.property === 'baseQty') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.baseQty) || 0), 0)
    } else if (col.label === '已收货数量') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.receivedQty) || 0), 0)
    } else if (col.label === '待收货数量') {
      sums[index] = data.reduce((sum, row) => sum + ((Number(row.qty) || 0) - (Number(row.receivedQty) || 0)), 0)
    } else if (col.property === 'grossAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.grossAmount) || 0), 0).toFixed(2)
    } else if (col.property === 'taxAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.taxAmount) || 0), 0).toFixed(2)
    } else if (col.property === 'netAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.netAmount) || 0), 0).toFixed(2)
    } else if (col.property === 'retailAmount') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row.retailPrice || 0) * Number(row.baseQty || 0)), 0).toFixed(2)
    } else { sums[index] = '' }
  })
  return sums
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
    { key: 'retailPrice', title: '零售价' },
    { key: 'purchaseUom', title: '单位' },
    { key: 'conversionRate', title: '换算率' },
    { key: 'qty', title: '订货数量' },
    { key: 'baseQty', title: '基本数量' },
    { key: 'isGift', title: '赠品' },
    { key: 'taxInclusivePrice', title: '采购价(含税)' },
    { key: 'taxExclusivePrice', title: '采购价' },
    { key: 'taxRate', title: '税率(%)' },
    { key: 'grossAmount', title: '订货金额(含税)' },
    { key: 'taxAmount', title: '税额' },
    { key: 'netAmount', title: '订货金额' },
    { key: 'retailAmount', title: '零售金额' }
  ]
  const data = formData.items.map(r => ({
    ...r,
    isGift: r.isGift === 1 ? '是' : '否',
    retailAmount: r.retailPrice != null ? (r.retailPrice * (r.baseQty || r.qty || 0)).toFixed(2) : '0.00'
  }))
  exportToExcel(data, columns, `采购订单_${formData.orderNo || '明细'}`, '商品明细')
}

// ==================== 审批操作 ====================
const handleRowCommand = (cmd, row) => {
  const actions = {
    edit: handleEdit,
    submit: handleSubmit,
    delete: handleDelete,
    approve: handleApprove,
    reject: handleReject,
    receive: handleReceive
  }
  if (actions[cmd]) actions[cmd](row)
}

const handleSubmit = async (row) => {
  try {
    await ElMessageBox.confirm(`确定提交订单 ${row.orderNo} 进行审批？`, '提交审批', { type: 'info' })
    const res = await submitPurchaseOrder(row.id)
    if (res.code === 200) { ElMessage.success('提交成功'); loadData() }
    else { ElMessage.error(res.msg || '提交失败') }
  } catch {}
}

const handleApprove = async (row) => {
  try {
    await ElMessageBox.confirm(`确定审批通过订单 ${row.orderNo}？`, '审批确认', { type: 'success' })
    const res = await approvePurchaseOrder(row.id)
    if (res.code === 200) { ElMessage.success('审批通过'); loadData() }
    else { ElMessage.error(res.msg || '审批失败') }
  } catch {}
}

const handleReject = async (row) => {
  try {
    await ElMessageBox.confirm(`确定驳回订单 ${row.orderNo}？`, '驳回确认', { type: 'warning' })
    const res = await rejectPurchaseOrder(row.id)
    if (res.code === 200) { ElMessage.success('已驳回'); loadData() }
    else { ElMessage.error(res.msg || '驳回失败') }
  } catch {}
}

const handleSubmitOrder = async () => {
  try {
    await ElMessageBox.confirm('确定提交审批？提交后将无法修改。', '提交审批', { type: 'info' })
    const res = await submitPurchaseOrder(editingId.value)
    if (res.code === 200) {
      ElMessage.success('提交成功')
      await loadDetail(editingId.value)
    } else { ElMessage.error(res.msg || '提交失败') }
  } catch {}
}

const handleApproveOrder = async () => {
  try {
    await ElMessageBox.confirm('确定审批通过该采购订单？', '审批确认', { type: 'success' })
    const res = await approvePurchaseOrder(editingId.value)
    if (res.code === 200) {
      ElMessage.success('审批通过')
      await loadDetail(editingId.value)
    } else { ElMessage.error(res.msg || '审批失败') }
  } catch {}
}

const handleRejectOrder = async () => {
  try {
    await ElMessageBox.confirm('确定驳回该采购订单？驳回后可重新编辑提交。', '驳回确认', { type: 'warning' })
    const res = await rejectPurchaseOrder(editingId.value)
    if (res.code === 200) {
      ElMessage.success('已驳回')
      await loadDetail(editingId.value)
    } else { ElMessage.error(res.msg || '驳回失败') }
  } catch {}
}

// ==================== 打印 ====================
const handlePrint = async () => {
  await orderPrint.loadCustomTemplate()
  if (orderPrint.hasCustomTemplate.value) {
    orderPrintData.value = orderPrint.mapData(formData, formData.items)
  }
  printDialogVisible.value = true
}

const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除订单 ${row.orderNo} 吗？`, '提示', { type: 'warning' })
    .then(async () => { await deletePurchaseOrder(row.id); ElMessage.success('删除成功'); loadData() })
    .catch(() => {})
}

// ==================== 初始化 ====================
onMounted(() => { loadData(); loadPartners(); loadWarehouses(); loadDepts(); loadContracts() })
</script>

<style lang="scss" scoped>
.page-container { padding: 0; }

.filter-section {
  background: var(--bg-card);
  border-radius: 8px;
  border: 1px solid var(--border-light);
  padding: 16px 20px 4px;
  margin-bottom: 12px;
}

.toolbar-section { margin-bottom: 12px; }

.pagination-section {
  display: flex;
  justify-content: flex-end;
  padding: 14px 0 4px;
}

.code-col {
  font-family: 'SF Mono', 'Menlo', 'Consolas', monospace;
  color: var(--text-secondary);
  font-size: 12px;
}

.form-page {
  .form-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    .header-left { display: flex; align-items: center; gap: 12px; }
    .header-right { display: flex; align-items: center; gap: 8px; }
  }
  .record-code { font-size: 16px; font-weight: 600; color: var(--text-primary); }
}

.section-title {
  display: flex;
  align-items: center;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

.audit-info {
  display: flex;
  gap: 24px;
  padding: 12px 0 0;
  font-size: 12px;
  color: var(--text-secondary);
  border-top: 1px solid var(--border-light);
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
