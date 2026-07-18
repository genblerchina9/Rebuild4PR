<template>
  <div class="page-container">
    <!-- ========== 列表模式 ========== -->
    <div v-if="!showForm">
      <!-- 页面标题 -->
      <div class="page-header">
        <span class="page-title">{{ t('merchant.product.pageTitle') }}</span>
        <span class="page-subtitle">{{ t('merchant.product.totalCount', { count: total }) }}</span>
      </div>

      <!-- 搜索栏 -->
      <div class="search-card">
        <el-form :model="queryParams" :inline="true" class="search-form">
          <el-form-item :label="t('merchant.product.keywordSearch')">
            <el-input
              v-model="queryParams.keyword"
              :placeholder="t('merchant.product.keywordPlaceholder')"
              clearable
              style="width: 220px"
              @keyup.enter="handleSearch"
            />
          </el-form-item>
          <el-form-item :label="t('merchant.product.category')">
            <el-tree-select
              v-model="queryParams.categoryId"
              :data="categoryTree"
              :props="{ label: 'typeName', value: 'id', children: 'children' }"
              :placeholder="t('merchant.product.categoryPlaceholder')"
              clearable
              check-strictly
              style="width: 180px"
            />
          </el-form-item>
          <el-form-item :label="t('merchant.product.productType')">
            <el-select v-model="queryParams.productType" :placeholder="t('common.selectPlaceholder')" clearable style="width: 120px">
              <el-option :label="t('merchant.product.typeSingle')" value="SINGLE" />
              <el-option :label="t('merchant.product.typeCategory')" value="CATEGORY" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('merchant.product.productStatus')">
            <el-select v-model="queryParams.status" :placeholder="t('common.selectPlaceholder')" clearable style="width: 100px">
              <el-option :label="t('merchant.product.enable')" :value="1" />
              <el-option :label="t('merchant.product.disable')" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">{{ t('common.search') }}</el-button>
            <el-button @click="handleReset">{{ t('common.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 工具栏 -->
      <div class="toolbar-card">
        <div class="toolbar">
          <div class="toolbar-left">
            <el-button type="primary" v-hasPermi="['merchant:product:add']" @click="handleAdd">
              <Plus :size="14" /> {{ t('merchant.product.addProduct') }}
            </el-button>
            <el-button plain v-hasPermi="['merchant:product:import']" @click="importVisible = true">
              <Upload :size="14" /> {{ t('merchant.product.excelImport') }}
            </el-button>
            <el-button type="danger" plain v-hasPermi="['merchant:product:remove']" :disabled="selectedIds.length === 0" @click="handleBatchDelete">
              <Trash2 :size="14" /> {{ t('merchant.product.batchDelete') }}
            </el-button>
          </div>
          <div class="toolbar-right">
            <el-button plain @click="handleExport">
              <Download :size="14" /> {{ t('common.export') }}
            </el-button>
          </div>
        </div>

        <!-- 数据表格 -->
        <div class="table-wrap">
          <el-table
            v-loading="loading"
            :data="tableData"
            border
            stripe
            style="width: 100%"
            :row-class-name="getRowClassName"
            @selection-change="handleSelectionChange"
          >
            <el-table-column type="selection" width="40" />

            <!-- 商品编码 -->
            <el-table-column :label="t('merchant.product.productCode')" prop="productCode" width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <span class="code-col">{{ row.productCode }}</span>
              </template>
            </el-table-column>

            <!-- 商品图片 -->
            <el-table-column :label="t('merchant.product.imageUrl')" width="56" align="center">
              <template #default="{ row }">
                <el-image
                  v-if="row.imageUrl"
                  :src="resolveImageUrl(row.imageUrl)"
                  :preview-src-list="[resolveImageUrl(row.imageUrl)]"
                  fit="cover"
                  style="width: 38px; height: 38px; border-radius: 4px;"
                  preview-teleported
                />
                <span v-else style="color: var(--el-text-color-placeholder); font-size: 12px;">-</span>
              </template>
            </el-table-column>

            <!-- 商品名称 -->
            <el-table-column :label="t('merchant.product.productName')" prop="productName" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">
                <span style="font-weight: 500;">{{ row.productName }}</span>
              </template>
            </el-table-column>

            <!-- 品类分类 -->
            <el-table-column :label="t('merchant.product.category')" prop="categoryName" width="140" show-overflow-tooltip>
              <template #default="{ row }">
                <span style="color: var(--text-secondary);">{{ row.categoryName || '-' }}</span>
              </template>
            </el-table-column>

            <!-- 品牌 -->
            <el-table-column :label="t('merchant.product.brand')" prop="brandName" width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ row.brandName || '-' }}</template>
            </el-table-column>

            <!-- 规格型号 -->
            <el-table-column :label="t('merchant.product.specification')" prop="specification" width="100" show-overflow-tooltip>
              <template #default="{ row }">
                <span style="color: var(--text-secondary);">{{ row.specification || '-' }}</span>
              </template>
            </el-table-column>

            <!-- 单位 -->
            <el-table-column :label="t('merchant.product.unit')" prop="unit" width="56" align="center" />

            <!-- 类型 -->
            <el-table-column :label="t('merchant.product.productType')" width="70" align="center">
              <template #default="{ row }">
                <span v-if="row.productType === 'CATEGORY'" class="type-tag category">{{ t('merchant.product.typeCategory') }}</span>
                <span v-else class="type-tag single">{{ t('merchant.product.typeSingle') }}</span>
              </template>
            </el-table-column>

            <!-- SKU数 -->
            <el-table-column :label="t('merchant.product.skuCount')" width="80" align="center">
              <template #default="{ row }">
                <span v-if="row.skuCount > 0" class="sku-link" @click="handleEditSku(row)">{{ row.skuCount }}{{ t('merchant.product.skuCountUnit') }}</span>
                <span v-else style="color: var(--el-text-color-placeholder);">0</span>
              </template>
            </el-table-column>

            <!-- 状态 -->
            <el-table-column :label="t('merchant.product.productStatus')" width="80" align="center">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.status === 1"
                  @change="(val) => handleToggleStatus(row, val)"
                  :disabled="!checkPermi(['merchant:product:edit'])"
                  inline-prompt
                  style="--el-switch-on-color: var(--success);"
                />
              </template>
            </el-table-column>

            <!-- 审核状态 -->
            <el-table-column :label="t('merchant.product.approvalStatus')" width="90" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.approvalStatus === 'APPROVED'" type="success" size="small">{{ t('merchant.product.approvalApproved') }}</el-tag>
                <el-tag v-else type="info" size="small">{{ t('merchant.product.approvalDraft') }}</el-tag>
              </template>
            </el-table-column>

            <!-- 操作 -->
            <el-table-column :label="t('common.operation')" width="140" fixed="right" align="center">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="handleEdit(row)">{{ t('common.view') }}</el-button>
                <el-dropdown trigger="click" @command="(cmd) => {
                  if (cmd === 'edit') handleEditDirect(row)
                  else if (cmd === 'delete') handleDelete(row)
                  else if (cmd === 'approve') handleApprove(row)
                }">
                  <el-button link type="primary" size="small"><MoreVertical :size="14" /></el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item v-if="checkPermi(['merchant:product:edit']) && row.approvalStatus !== 'APPROVED'" command="edit">
                        {{ t('common.edit') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="checkPermi(['merchant:product:approve']) && row.approvalStatus !== 'APPROVED'" command="approve">
                        {{ t('merchant.product.approve') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="checkPermi(['merchant:product:remove']) && row.approvalStatus !== 'APPROVED'" command="delete">
                        <span style="color: var(--el-color-danger)">{{ t('common.delete') }}</span>
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="queryParams.page" v-model:page-size="queryParams.size"
              :page-sizes="[20, 50, 100]" :total="total"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="loadData" @current-change="loadData"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 表单模式（3个Tab全页面） ========== -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="form-header">
            <div class="header-left">
              <el-button @click="handleBack">
                <ArrowLeft :size="14" />
                {{ t('merchant.product.backToList') }}
              </el-button>
              <div class="record-info">
                <span class="record-code" v-if="editingId">{{ formData.productCode }}</span>
                <el-tag v-if="editingId && formData.approvalStatus === 'APPROVED'" type="success" size="small" style="margin-left: 8px;">{{ t('merchant.product.approvalApproved') }}</el-tag>
                <el-tag v-else-if="editingId" type="info" size="small" style="margin-left: 8px;">{{ t('merchant.product.approvalDraft') }}</el-tag>
                <span v-if="isEditing && editingId" class="record-status editing">● {{ t('merchant.product.statusEditing') }}</span>
                <span v-else-if="editingId && formData.status === 1" class="record-status active">● {{ t('merchant.product.enable') }}</span>
                <span v-else-if="editingId" class="record-status draft">● {{ t('merchant.product.statusDraft') }}</span>
                <span v-else-if="!editingId" class="record-status draft">● {{ t('merchant.product.statusDraft') }}</span>
              </div>
            </div>
            <div class="header-actions">
              <span class="header-mode-tag">{{ isEditing ? t('merchant.product.editMode') : (editingId ? t('merchant.product.viewMode') : t('merchant.product.addMode')) }}</span>
              <template v-if="isEditing">
                <el-button @click="handleCancelEdit">{{ t('common.cancel') }}</el-button>
                <el-button type="primary" @click="handleSave" :loading="saving">
                  <Save :size="14" />
                  {{ t('common.save') }}
                </el-button>
              </template>
              <template v-else>
                <el-button v-if="editingId" @click="handleCopyProduct" v-hasPermi="['merchant:product:add']">
                  <Copy :size="14" />
                  {{ t('merchant.product.copyProduct') }}
                </el-button>
                <el-button v-if="editingId && formData.approvalStatus !== 'APPROVED'" type="success" v-hasPermi="['merchant:product:approve']" @click="handleApproveFromForm">
                  {{ t('merchant.product.approve') }}
                </el-button>
                <el-button type="primary" @click="isEditing = true; editingBindingIndex = -1" v-hasPermi="['merchant:product:edit']" :disabled="formData.approvalStatus === 'APPROVED'">
                  <Pencil :size="14" />
                  {{ t('common.edit') }}
                </el-button>
              </template>
            </div>
          </div>
        </template>

        <el-form ref="formRef" :model="formData" :rules="formRules" label-width="110px">
          <el-tabs v-model="activeTab">
            <!-- Tab1: 基本信息 -->
            <el-tab-pane name="basic">
              <template #label>
                <span>{{ t('merchant.product.tabBasic') }}</span>
              </template>
              <div class="tab-content">
                <!-- Section: 基本信息 -->
                <div class="section-title">{{ t('merchant.product.basicInfo') }}</div>
                <div class="form-basic-grid">
                  <!-- Row 1: A编码 B名称 C全称 | 图片(跨3行) -->
                  <el-form-item :label="t('merchant.product.productCode')" prop="productCode" :required="!editingId">
                    <el-input v-model="formData.productCode" :placeholder="editingId ? t('merchant.product.codeAutoGenerate') : t('merchant.product.codeManualInput')" clearable :disabled="!isEditing || !!editingId" style="font-family: 'SF Mono', 'Menlo', monospace;" />
                  </el-form-item>
                  <el-form-item :label="t('merchant.product.productName')" prop="productName" required>
                    <el-input v-model="formData.productName" :placeholder="t('merchant.product.productNamePlaceholder')" clearable :disabled="!isEditing" />
                  </el-form-item>
                  <el-form-item :label="t('merchant.product.fullName')">
                    <el-input v-model="formData.fullName" :placeholder="t('merchant.product.fullNamePlaceholder')" clearable :disabled="!isEditing" />
                  </el-form-item>
                  <!-- 图片区: 模拟el-form-item结构(110px label + content), 上传区宽度=input宽度 -->
                  <div class="grid-image">
                    <span class="grid-image-label">{{ t('merchant.product.productImage') }}</span>
                    <div class="grid-image-body">
                      <el-upload
                        class="image-uploader"
                        action="/api/file/upload"
                        :headers="{ Authorization: 'Bearer ' + authToken }"
                        :show-file-list="false"
                        :on-success="handleImageUploadSuccess"
                        accept="image/*"
                        :disabled="!isEditing"
                      >
                        <el-image
                          v-if="formData.imageUrl"
                          :src="resolveImageUrl(formData.imageUrl)"
                          fit="cover"
                          class="uploaded-image"
                        />
                        <div v-else class="image-placeholder">
                          <Upload :size="28" />
                          <span>{{ t('merchant.product.clickUpload') }}</span>
                        </div>
                      </el-upload>
                      <span class="side-img-hint">{{ t('merchant.product.imageHint') }}</span>
                    </div>
                  </div>
                  <!-- Row 2: D拼音 E品类 F品牌 | 图片(继续) -->
                  <el-form-item :label="t('merchant.product.pinyinCode')">
                    <el-input v-model="formData.pinyinCode" :placeholder="t('merchant.product.pinyinCodePlaceholder')" clearable :disabled="!isEditing" style="font-family: 'SF Mono', 'Menlo', monospace;" />
                  </el-form-item>
                  <el-form-item :label="t('merchant.product.category')">
                    <el-tree-select
                      v-model="formData.categoryId"
                      :data="categoryTree"
                      :props="{ label: 'typeName', value: 'id', children: 'children' }"
                      :placeholder="t('merchant.product.categoryPlaceholder')"
                      clearable check-strictly style="width: 100%" :teleported="false" :disabled="!isEditing"
                    />
                  </el-form-item>
                  <el-form-item :label="t('merchant.product.brand')">
                    <el-select v-model="formData.brandId" filterable clearable style="width: 100%" :teleported="false" :disabled="!isEditing" :placeholder="t('merchant.product.brandPlaceholder')">
                      <el-option v-for="b in brandOptions" :key="b.id" :label="b.brandName" :value="b.id" />
                    </el-select>
                  </el-form-item>
                  <!-- Row 3: 类型+标记(span 3 cols) | 图片(继续) -->
                  <div class="type-flags-bar">
                    <div style="display: flex; align-items: center; gap: 8px;">
                      <label style="font-size: 12px; color: var(--el-text-color-secondary); font-weight: 500; white-space: nowrap;">
                        <span style="color: var(--el-color-primary);">*</span> {{ t('merchant.product.productType') }}
                      </label>
                      <el-radio-group v-model="formData.productType" :disabled="!isEditing">
                        <el-radio value="SINGLE">{{ t('merchant.product.typeSingle') }}</el-radio>
                        <el-radio value="CATEGORY">{{ t('merchant.product.typeCategory') }}</el-radio>
                      </el-radio-group>
                    </div>
                    <div class="bar-divider" />
                    <div class="flags-group">
                      <label style="font-size: 12px; color: var(--el-text-color-secondary); font-weight: 500; white-space: nowrap;">{{ t('merchant.product.flags') }}</label>
                      <el-checkbox v-model="formData.isBulk" :disabled="!isEditing">{{ t('merchant.product.isBulk') }}</el-checkbox>
                      <el-checkbox v-model="formData.isSpecialSale" :disabled="!isEditing">{{ t('merchant.product.isSpecialSale') }}</el-checkbox>
                      <el-checkbox v-model="formData.allowDecimalQty" :disabled="!isEditing">{{ t('merchant.product.allowDecimalQty') }}</el-checkbox>
                      <el-checkbox v-model="formData.isFresh" :disabled="!isEditing">{{ t('merchant.product.isFresh') }}</el-checkbox>
                    </div>
                  </div>
                </div>

                <!-- Section: 标识与规格 -->
                <div class="section-title" style="margin-top: 32px;">{{ t('merchant.product.identityAndSpec') }}</div>
                <el-row :gutter="16">
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.barcode')" prop="barcode">
                      <el-input v-model="formData.barcode" :placeholder="t('merchant.product.barcodePlaceholder')" clearable :disabled="!isEditing" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.barcodeType')">
                      <el-select v-model="formData.barcodeType" style="width: 100%" :teleported="false" :disabled="!isEditing">
                        <el-option label="EAN-13" value="EAN13" />
                        <el-option label="CODE-128" value="CODE128" />
                        <el-option label="UPC-A" value="UPCA" />
                        <el-option :label="t('merchant.product.barcodeTypeCustom')" value="CUSTOM" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.specification')">
                      <el-input v-model="formData.specification" :placeholder="t('merchant.product.specPlaceholder')" clearable :disabled="!isEditing" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.unit')">
                      <el-select v-model="formData.unit" style="width: 100%" :teleported="false" :disabled="!isEditing">
                        <el-option v-for="u in unitOptions" :key="u.value" :label="u.label" :value="u.value" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                </el-row>

                <!-- Section: 物理属性 -->
                <div class="section-title" style="margin-top: 32px;">{{ t('merchant.product.physicalAttr') }}</div>
                <el-row :gutter="16">
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.origin')">
                      <el-input v-model="formData.origin" :placeholder="t('merchant.product.originPlaceholder')" clearable :disabled="!isEditing" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.season')">
                      <el-select v-model="formData.season" style="width: 100%" :teleported="false" clearable :disabled="!isEditing">
                        <el-option :label="t('merchant.product.seasonSpring')" value="SPRING" />
                        <el-option :label="t('merchant.product.seasonSummer')" value="SUMMER" />
                        <el-option :label="t('merchant.product.seasonAutumn')" value="AUTUMN" />
                        <el-option :label="t('merchant.product.seasonWinter')" value="WINTER" />
                        <el-option :label="t('merchant.product.seasonAll')" value="ALL" />
                        <el-option :label="t('merchant.product.seasonNone')" value="NONE" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.shelfLifeDays')">
                      <el-input-number v-model="formData.shelfLifeDays" :min="0" :controls="false" :placeholder="t('merchant.product.daysPlaceholder')" style="width: 100%" :disabled="!isEditing" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.weight')">
                      <el-input-number v-model="formData.weight" :min="0" :precision="3" :controls="false" :placeholder="t('merchant.product.kgPlaceholder')" style="width: 100%" :disabled="!isEditing" />
                    </el-form-item>
                  </el-col>
                </el-row>
                <el-row :gutter="16">
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.colorPattern')">
                      <el-input v-model="formData.colorPattern" :placeholder="t('merchant.product.colorPatternPlaceholder')" clearable :disabled="!isEditing" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.qualityGrade')">
                      <el-select v-model="formData.qualityGrade" style="width: 100%" :teleported="false" clearable :disabled="!isEditing">
                        <el-option :label="t('merchant.product.qualityGradeQualified')" value="QUALIFIED" />
                        <el-option :label="t('merchant.product.qualityGradeFirst')" value="FIRST" />
                        <el-option :label="t('merchant.product.qualityGradeTop')" value="TOP" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item :label="t('merchant.product.materialContent')">
                      <el-input v-model="formData.materialContent" :placeholder="t('merchant.product.materialContentPlaceholder')" clearable :disabled="!isEditing" />
                    </el-form-item>
                  </el-col>
                </el-row>

                <!-- Section: 税务信息（可折叠） -->
                <div class="section-title" style="margin-top: 32px;">
                  <span class="collapse-toggle" :class="{ open: taxExpanded }" @click="taxExpanded = !taxExpanded">
                    <span class="arrow">▶</span>
                  </span>
                  {{ t('merchant.product.taxInfo') }}
                  <span class="section-hint">{{ t('merchant.product.clickToToggle') }}</span>
                </div>
                <div v-show="taxExpanded">
                  <el-row :gutter="16">
                    <el-col :span="6">
                      <el-form-item :label="t('merchant.product.customsTaxRate')">
                        <el-input-number v-model="formData.customsTaxRate" :min="0" :max="100" :precision="2" :controls="false" style="width: 100%" :disabled="!isEditing" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="6">
                      <el-form-item :label="t('merchant.product.consumptionTaxRate')">
                        <el-input-number v-model="formData.consumptionTaxRate" :min="0" :max="100" :precision="2" :controls="false" style="width: 100%" :disabled="!isEditing" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="6">
                      <el-form-item :label="t('merchant.product.inputTaxRate')" prop="inputTaxRate" required>
                        <el-select v-model="formData.inputTaxRate" style="width: 100%" :teleported="false" :disabled="!isEditing">
                          <el-option :label="'13%'" :value="13" />
                          <el-option :label="'9%'" :value="9" />
                          <el-option :label="'6%'" :value="6" />
                          <el-option :label="'3%'" :value="3" />
                          <el-option :label="'0%'" :value="0" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                    <el-col :span="6">
                      <el-form-item :label="t('merchant.product.outputTaxRate')" prop="outputTaxRate" required>
                        <el-select v-model="formData.outputTaxRate" style="width: 100%" :teleported="false" :disabled="!isEditing">
                          <el-option :label="'13%'" :value="13" />
                          <el-option :label="'9%'" :value="9" />
                          <el-option :label="'6%'" :value="6" />
                          <el-option :label="'3%'" :value="3" />
                          <el-option :label="'0%'" :value="0" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                  </el-row>
                  <el-row :gutter="16">
                    <el-col :span="12">
                      <el-form-item :label="t('merchant.product.taxCategory')">
                        <el-input v-model="formData.taxCategory" :placeholder="t('merchant.product.taxCategoryPlaceholder')" clearable :disabled="!isEditing" />
                      </el-form-item>
                    </el-col>
                  </el-row>
                </div>

                <!-- Section: 备注 -->
                <div class="section-title" style="margin-top: 32px;">{{ t('merchant.product.remark') }}</div>
                <el-form-item :label-width="0">
                  <el-input v-model="formData.remark" type="textarea" :rows="3" :placeholder="t('merchant.product.remarkPlaceholder')" :disabled="!isEditing" />
                </el-form-item>
              </div>
            </el-tab-pane>

            <!-- Tab2: 合同绑定 -->
            <el-tab-pane name="binding">
              <template #label>
                <span>{{ t('merchant.product.tabBinding') }}</span>
                <el-badge v-if="formBindings.length > 0" :value="formBindings.length" class="tab-badge" />
              </template>
              <div class="tab-content">
                <!-- 绑定头部 -->
                <div class="binding-header">
                  <div class="binding-info">
                    {{ t('merchant.product.boundCount', { count: formBindings.length }) }}
                  </div>
                  <el-button type="primary" size="small" v-hasPermi="['merchant:product:edit']" :disabled="!isEditing" @click="handleAddBinding">
                    <Plus :size="14" /> {{ t('merchant.product.addBinding') }}
                  </el-button>
                </div>

                <div class="binding-table-wrap">
                  <el-table :data="formBindings" border size="small" style="width: 100%;">
                    <el-table-column :label="t('merchant.product.contractNo')" min-width="180">
                      <template #default="{ row, $index }">
                        <span v-if="!isRowEditing($index) || isContractExpired(row)" class="code-col">{{ row.contractNo || '-' }}</span>
                        <el-select
                          v-else
                          v-model="row.contractId"
                          filterable clearable size="small" style="width: 100%"
                          popper-class="table-inner-popper"
                          :placeholder="t('merchant.product.selectContractPlaceholder')"
                          @change="(val) => handleBindingContractChange(row, val)"
                        >
                          <el-option
                            v-for="c in contractOptions"
                            :key="(c.contractTypeLabel || '租赁') + '-' + c.id"
                            :label="`[${c.contractTypeLabel || '租赁'}] ${c.contractNo}`"
                            :value="c.id"
                          />
                        </el-select>
                      </template>
                    </el-table-column>

                    <el-table-column :label="t('merchant.product.merchantName')" width="120" show-overflow-tooltip>
                      <template #default="{ row }">{{ row.merchantName || '-' }}</template>
                    </el-table-column>

                    <el-table-column label="门店" width="100" show-overflow-tooltip>
                      <template #default="{ row }">{{ row.orgName || '-' }}</template>
                    </el-table-column>

                    <el-table-column :label="t('merchant.product.assetName')" width="120" show-overflow-tooltip>
                      <template #default="{ row, $index }">
                        <template v-if="!isRowEditing($index) || isContractExpired(row)">{{ formatAssetName(row.assetName) }}</template>
                        <el-select v-else v-model="row.assetName" size="small" style="width: 100%" popper-class="table-inner-popper" :placeholder="t('common.selectPlaceholder')">
                          <el-option v-for="a in getAssetOptions(row)" :key="a" :label="formatAssetName(a)" :value="a" />
                        </el-select>
                      </template>
                    </el-table-column>

                    <el-table-column :label="t('merchant.product.salesDeptName')" width="110" show-overflow-tooltip>
                      <template #default="{ row, $index }">
                        <template v-if="!isRowEditing($index) || isContractExpired(row)">{{ row.salesDeptName || '-' }}</template>
                        <el-select v-else v-model="row.salesDeptName" size="small" style="width: 100%" popper-class="table-inner-popper" :placeholder="t('common.selectPlaceholder')">
                          <el-option v-for="d in getDeptOptions(row)" :key="d" :label="d" :value="d" />
                        </el-select>
                      </template>
                    </el-table-column>

                    <el-table-column label="经营方式" width="80" align="center">
                      <template #default="{ row }">
                        <span v-if="row.contractTypeLabel === '联营'" class="settlement-tag joint">联营</span>
                        <span v-else-if="row.contractTypeLabel === '自营采购'" class="settlement-tag self">自营</span>
                        <span v-else class="settlement-tag rent">租赁</span>
                      </template>
                    </el-table-column>

                    <el-table-column label="扣率" width="80" align="right">
                      <template #default="{ row }">
                        <template v-if="row.contractTypeLabel === '自营采购' || row.contractTypeLabel === '租赁'">—</template>
                        <template v-else>{{ row.commissionRate != null ? row.commissionRate + '%' : '—' }}</template>
                      </template>
                    </el-table-column>

                    <el-table-column width="90" align="right">
                      <template #header>
                        <span :class="{ 'required-header': formData.productType === 'SINGLE' }">{{ t('merchant.product.retailPrice') }}</span>
                      </template>
                      <template #default="{ row, $index }">
                        <template v-if="!isRowEditing($index)">
                          <span class="price">{{ row.retailPrice != null ? '¥' + row.retailPrice : '-' }}</span>
                        </template>
                        <el-input-number v-else v-model="row.retailPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 75px" :disabled="isContractExpired(row) || formData.productType !== 'SINGLE'" />
                      </template>
                    </el-table-column>

                    <el-table-column :label="t('merchant.product.purchasePrice')" width="90" align="right">
                      <template #default="{ row, $index }">
                        <template v-if="!isRowEditing($index)">{{ row.costPrice != null ? '¥' + row.costPrice : '-' }}</template>
                        <template v-else-if="formData.productType === 'SINGLE' && row.contractTypeLabel === '自营采购'">
                          <el-input-number v-model="row.costPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 75px" :disabled="isContractExpired(row)" />
                        </template>
                        <template v-else>{{ row.costPrice != null ? '¥' + row.costPrice : '-' }}</template>
                      </template>
                    </el-table-column>

                    <el-table-column :label="t('merchant.product.wholesalePrice')" width="90" align="right">
                      <template #default="{ row, $index }">
                        <template v-if="!isRowEditing($index)">{{ row.wholesalePrice != null ? '¥' + row.wholesalePrice : '-' }}</template>
                        <el-input-number v-else v-model="row.wholesalePrice" :min="0" :precision="2" :controls="false" size="small" style="width: 75px" :disabled="isContractExpired(row) || formData.productType !== 'SINGLE'" />
                      </template>
                    </el-table-column>

                    <el-table-column :label="t('merchant.product.memberPrice')" width="90" align="right">
                      <template #default="{ row, $index }">
                        <template v-if="!isRowEditing($index)">{{ row.memberPrice != null ? '¥' + row.memberPrice : '-' }}</template>
                        <el-input-number v-else v-model="row.memberPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 75px" :disabled="isContractExpired(row) || formData.productType !== 'SINGLE'" />
                      </template>
                    </el-table-column>

                    <el-table-column :label="t('merchant.product.contractStatus')" width="85" align="center">
                      <template #default="{ row }">
                        <span v-if="row.contractStatus === 'ACTIVE'" class="status-dot-label active">● {{ t('merchant.product.contractStatusActive') }}</span>
                        <span v-else-if="row.contractStatus === 'EXPIRED'" class="status-dot-label expired">● {{ t('merchant.product.contractStatusExpired') }}</span>
                        <span v-else-if="row.contractStatus === 'DRAFT'" class="status-dot-label draft">● {{ t('merchant.product.contractStatusDraft') }}</span>
                        <span v-else-if="row.contractStatus === 'PENDING'" class="status-dot-label pending">● {{ t('merchant.product.contractStatusPending') }}</span>
                        <span v-else-if="row.contractStatus === 'TERMINATED'" class="status-dot-label expired">● {{ t('merchant.product.contractStatusTerminated') }}</span>
                        <span v-else>{{ row.contractStatus || '-' }}</span>
                      </template>
                    </el-table-column>

                    <el-table-column :label="t('common.operation')" width="120" align="center">
                      <template #default="{ $index, row }">
                        <el-button link type="primary" size="small" :disabled="!isEditing || isContractExpired(row)" @click="handleEditBinding($index)">
                          {{ editingBindingIndex === $index ? '完成' : '编辑' }}
                        </el-button>
                        <el-button link type="danger" size="small" :disabled="!isEditing" @click="handleRemoveBinding($index)">删除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>

                <!-- 说明 -->
                <div class="note-box">
                  <div class="note-box-title">{{ t('merchant.product.bindingNoteTitle') }}</div>
                  <div class="note-box-body">{{ t('merchant.product.bindingNoteContent') }}</div>
                </div>
              </div>
            </el-tab-pane>

            <!-- Tab3: SKU拆码管理 -->
            <el-tab-pane name="sku">
              <template #label>
                <span>{{ t('merchant.product.tabSku') }}</span>
                <el-badge v-if="skuList.length > 0" :value="skuList.length" class="tab-badge" />
              </template>
              <div class="tab-content">
                <!-- Section: 拆码配置 -->
                <div class="section-title">{{ t('merchant.product.skuConfig') }}</div>
                <div class="sku-config-card" v-if="isEditing">
                  <el-row :gutter="16">
                    <el-col :span="10">
                      <div class="sku-dim">
                        <label>{{ t('merchant.product.dim1NameLabel') }}</label>
                        <el-input v-model="skuConfig.dim1Name" :placeholder="t('merchant.product.dimNamePlaceholder')" clearable />
                      </div>
                    </el-col>
                    <el-col :span="10">
                      <div class="sku-dim">
                        <label>{{ t('merchant.product.dim2NameLabel') }}</label>
                        <el-input v-model="skuConfig.dim2Name" :placeholder="t('merchant.product.dim2NamePlaceholder')" clearable />
                      </div>
                    </el-col>
                  </el-row>

                  <!-- 维度1 Tag输入 -->
                  <div style="margin: 12px 0;">
                    <label style="font-size: 12px; color: var(--el-text-color-secondary); display: block; margin-bottom: 6px;">{{ t('merchant.product.dim1ValuesLabel') }}</label>
                    <div class="tag-input-wrap" @click="$refs.dim1Input?.focus()">
                      <span v-for="(v, i) in skuConfig.dim1Values" :key="'d1-'+i" class="tag">
                        {{ v }} <span class="remove-tag" @click.stop="skuConfig.dim1Values.splice(i, 1)">✕</span>
                      </span>
                      <input ref="dim1Input" class="tag-input" :placeholder="t('merchant.product.tagInputPlaceholder')"
                        @keydown.enter.prevent="addDimTag($event, 'dim1Values')" />
                    </div>
                  </div>

                  <!-- 维度2 Tag输入 -->
                  <div style="margin-bottom: 14px;">
                    <label style="font-size: 12px; color: var(--el-text-color-secondary); display: block; margin-bottom: 6px;">{{ t('merchant.product.dim2ValuesLabel') }}</label>
                    <div class="tag-input-wrap" @click="$refs.dim2Input?.focus()">
                      <span v-for="(v, i) in skuConfig.dim2Values" :key="'d2-'+i" class="tag">
                        {{ v }} <span class="remove-tag" @click.stop="skuConfig.dim2Values.splice(i, 1)">✕</span>
                      </span>
                      <input ref="dim2Input" class="tag-input" :placeholder="t('merchant.product.tagInputPlaceholder')"
                        @keydown.enter.prevent="addDimTag($event, 'dim2Values')" />
                    </div>
                  </div>

                  <!-- 预览行 -->
                  <div class="sku-preview-row">
                    <div class="preview-info">
                      <span class="preview-label">{{ t('merchant.product.skuPreview') }}</span>
                      <span class="preview-value" v-if="skuPreviewCount > 0">
                        {{ skuConfig.dim1Values.length || 0 }} × {{ skuConfig.dim2Values.length || 0 }} = {{ skuPreviewCount }}
                      </span>
                      <span class="preview-value" v-else>—</span>
                      <span style="font-size: 12px; color: var(--el-text-color-secondary); margin-left: 4px;">{{ t('merchant.product.skuBasedOnConfig') }}</span>
                    </div>
                    <div class="preview-actions">
                      <el-button type="primary" size="small" @click="handleGenerateSkus" :loading="generatingSkus">
                        {{ t('merchant.product.confirmSplit') }}
                      </el-button>
                      <el-button size="small" @click="handleAddManualSku">
                        {{ t('merchant.product.addManualSku') }}
                      </el-button>
                    </div>
                  </div>
                </div>

                <!-- 非编辑模式只显示SKU列表 -->
                <div v-if="!isEditing && skuList.length === 0" class="sku-empty">
                  <span style="font-size: 36px; display: block; margin-bottom: 8px;">📦</span>
                  <p>{{ t('merchant.product.skuEmpty') }}</p>
                </div>

                <!-- SKU Toolbar -->
                <div class="sku-toolbar" v-if="skuList.length > 0">
                  <div class="sku-toolbar-info">
                    {{ t('merchant.product.skuList') }}（<strong>{{ skuList.length }}</strong> {{ t('merchant.product.skuCountUnit') }}）
                  </div>
                  <div class="sku-toolbar-actions">
                    <el-button size="small" plain :disabled="true">{{ t('merchant.product.importSku') }}</el-button>
                  </div>
                </div>

                <!-- SKU Table -->
                <div class="binding-table-wrap" v-if="skuList.length > 0">
                  <el-table v-loading="loadingSkus" :data="skuList" border size="small" style="width: 100%;">
                    <el-table-column :label="t('merchant.product.skuCode')" prop="skuCode" width="140">
                      <template #default="{ row }">
                        <span class="code-col">{{ row.skuCode }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.skuName')" prop="skuName" min-width="160" show-overflow-tooltip>
                      <template #default="{ row }">
                        <el-input v-if="isEditing" v-model="row.skuName" size="small" />
                        <span v-else>{{ row.skuName }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.skuBarcode')" prop="skuBarcode" width="140">
                      <template #default="{ row }">
                        <el-input v-if="isEditing" v-model="row.skuBarcode" size="small" />
                        <span v-else class="code-col">{{ row.skuBarcode }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.pluCode')" prop="pluCode" width="80">
                      <template #default="{ row }">{{ row.pluCode || '—' }}</template>
                    </el-table-column>
                    <el-table-column :label="skuConfig.dim1Name || t('merchant.product.dim1Value')" width="100" align="center">
                      <template #default="{ row }">
                        <span class="attr-tag color">{{ row.dim1Value }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="skuConfig.dim2Name || t('merchant.product.dim2Value')" width="100" align="center">
                      <template #default="{ row }">
                        <span v-if="row.dim2Value" class="attr-tag size">{{ row.dim2Value }}</span>
                        <span v-else>—</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.isDefault')" width="65" align="center">
                      <template #default="{ row }">
                        <span v-if="row.isDefault" class="default-badge yes">✓</span>
                        <span v-else class="default-badge no">—</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.retailPrice')" width="90" align="right">
                      <template #default="{ row }">
                        <el-input-number v-if="isEditing" v-model="row.retailPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 70px" :disabled="formData.productType !== 'SINGLE'" />
                        <span v-else>{{ row.retailPrice != null ? row.retailPrice : '-' }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.costPrice')" width="120" align="right">
                      <template #default="{ row }">
                        <el-input-number v-if="isEditing" v-model="row.costPrice" :min="0" :precision="2" :controls="false" size="small" style="width: 90px" :disabled="formData.productType !== 'SINGLE'" />
                        <span v-else>{{ row.costPrice != null ? row.costPrice : '-' }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.wholesalePrice')" width="120" align="right">
                      <template #default="{ row }">
                        <el-input-number v-if="isEditing" v-model="row.wholesalePrice" :min="0" :precision="2" :controls="false" size="small" style="width: 90px" :disabled="formData.productType !== 'SINGLE'" />
                        <span v-else>{{ row.wholesalePrice != null ? row.wholesalePrice : '-' }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.isSalesReport')" width="80" align="center">
                      <template #default="{ row }">
                        <span v-if="row.isSalesReport" class="flag on">✓</span>
                        <span v-else class="flag off">—</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.isInventoryManage')" width="80" align="center">
                      <template #default="{ row }">
                        <span v-if="row.isInventoryManage" class="flag on">✓</span>
                        <span v-else class="flag off">—</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="t('merchant.product.sort')" prop="sort" width="60" align="center" />
                    <el-table-column :label="t('common.operation')" width="120" align="center">
                      <template #default="{ row, $index }">
                        <div class="row-actions">
                          <el-button link type="primary" size="small" @click="handleOpenUom(row)">
                            包装
                          </el-button>
                          <el-button link type="danger" size="small" @click="handleDeleteSku($index)" v-if="isEditing">
                            {{ t('common.delete') }}
                          </el-button>
                        </div>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>

                <el-empty v-if="isEditing && !loadingSkus && skuList.length === 0" :description="t('merchant.product.skuEmptyTip')" />
              </div>
            </el-tab-pane>
          </el-tabs>
        </el-form>
      </el-card>
    </div>

    <!-- ========== Excel导入弹窗 ========== -->
    <el-dialog v-model="importVisible" :title="t('merchant.product.importTitle')" width="650px" @close="resetImport">
      <el-steps :active="importStep" finish-status="success" align-center class="import-steps">
        <el-step :title="t('merchant.product.importStep1')" />
        <el-step :title="t('merchant.product.importStep2')" />
        <el-step :title="t('merchant.product.importStep3')" />
      </el-steps>
      <div v-show="importStep === 0" class="step-content">
        <div class="download-section">
          <FileSpreadsheet :size="48" class="file-icon" />
          <p>{{ t('merchant.product.importTemplateDesc') }}</p>
          <p class="import-merge-hint">{{ t('merchant.product.importMergeHint') }}</p>
          <el-button type="primary" @click="handleDownloadTemplate">
            <FileSpreadsheet :size="14" /> {{ t('merchant.product.downloadTemplate') }}
          </el-button>
        </div>
      </div>
      <div v-show="importStep === 1" class="step-content">
        <el-upload ref="uploadRef" class="upload-section" drag action="#" :auto-upload="false" :limit="1" accept=".xlsx,.xls,.csv" :on-change="handleFileChange" :on-remove="handleFileRemove">
          <FileSpreadsheet :size="40" />
          <div class="el-upload__text">{{ t('merchant.product.importUploadTip') }}</div>
        </el-upload>
      </div>
      <div v-show="importStep === 2" class="step-content">
        <div v-if="importValidating" class="validating-section">
          <el-icon class="is-loading"><RefreshCw /></el-icon>
          <span>{{ t('merchant.product.importValidating') }}</span>
        </div>
        <div v-else-if="importResult" class="result-section">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item :label="t('merchant.product.importTotalRows')">{{ importResult.totalRows }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.product.importValidRows')">
              <el-tag type="success" size="small">{{ importResult.validRows }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.product.importInvalidRows')">
              <el-tag :type="importResult.invalidRows > 0 ? 'danger' : 'info'" size="small">{{ importResult.invalidRows }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
          <div v-if="importResult.errors && importResult.errors.length > 0" class="error-list">
            <p class="error-title">{{ t('merchant.product.importErrorDetail') }}:</p>
            <el-table :data="importResult.errors" max-height="200" size="small" border>
              <el-table-column prop="row" label="Row" width="60" />
              <el-table-column prop="message" label="Error" />
            </el-table>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button v-if="importStep > 0" @click="importStep--">{{ t('common.prev') }}</el-button>
        <el-button v-if="importStep === 0" type="primary" @click="importStep = 1">{{ t('common.next') }}</el-button>
        <el-button v-if="importStep === 1 && importFile" type="primary" :loading="importValidating" @click="handleImportValidate">{{ t('common.next') }}</el-button>
        <el-button v-if="importStep === 2 && importResult && importResult.validRows > 0" type="primary" :loading="importSubmitting" @click="handleImportConfirm">
          {{ t('merchant.product.importStep4') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- ========== 包装单位管理弹窗 ========== -->
    <el-dialog v-model="uomVisible" title="包装单位管理" width="720px" destroy-on-close>
      <div v-if="uomSkuInfo" style="margin-bottom: 12px; font-size: 13px; color: var(--el-text-color-secondary);">
        SKU: <span style="font-weight: 600; color: var(--el-text-color-primary);">{{ uomSkuInfo.skuCode || '-' }}</span>
        &nbsp;{{ uomSkuInfo.skuName || '' }}
      </div>
      <div class="uom-toolbar">
        <el-button type="primary" size="small" @click="handleAddUomRow">
          <Plus :size="14" /> 添加包装单位
        </el-button>
      </div>
      <el-table :data="uomList" border size="small" style="width: 100%;">
        <el-table-column label="单位名称" width="120">
          <template #default="{ row }">
            <el-input v-model="row.uomName" size="small" placeholder="如：箱、瓶" />
          </template>
        </el-table-column>
        <el-table-column label="单位编码" width="100">
          <template #default="{ row }">
            <el-input v-model="row.uomCode" size="small" placeholder="如：CTN" />
          </template>
        </el-table-column>
        <el-table-column label="换算率" width="110" align="right">
          <template #header>
            <span style="color: var(--el-color-danger);">*</span> 换算率
          </template>
          <template #default="{ row }">
            <el-input-number v-model="row.conversionRate" :min="1" :precision="0" :controls="false" size="small" style="width: 80px" />
          </template>
        </el-table-column>
        <el-table-column label="基本单位" width="70" align="center">
          <template #default="{ row }">
            <el-checkbox v-model="row.isBase" :true-value="1" :false-value="0" @change="handleUomBaseChange(row)" />
          </template>
        </el-table-column>
        <el-table-column label="采购单位" width="70" align="center">
          <template #default="{ row }">
            <el-checkbox v-model="row.isPurchase" :true-value="1" :false-value="0" />
          </template>
        </el-table-column>
        <el-table-column label="零售单位" width="70" align="center">
          <template #default="{ row }">
            <el-checkbox v-model="row.isRetail" :true-value="1" :false-value="0" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="60" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="uomList.splice($index, 1)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top: 8px; font-size: 12px; color: var(--el-text-color-placeholder);">
        换算率 = 1个该包装单位包含多少个基本单位。如：1箱=24瓶，则箱的换算率为24，瓶为基本单位(换算率=1)
      </div>
      <template #footer>
        <el-button @click="uomVisible = false">取消</el-button>
        <el-button type="primary" :loading="uomSaving" @click="handleSaveUom">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { checkPermi } from '@/directives/hasPermi'
import {
  getProductPage, editProduct, saveWithBinding, batchSaveWithBinding, removeProduct, getProductDetail,
  getSkuList, generateSkus, saveSkuList, deleteSku, approveProduct,
  getUomList, saveUomList
} from '@/api/merchant/product'
import { getBindingsByProduct } from '@/api/merchant/productContract'
import { getItemsByProduct } from '@/api/self/index'
import { getBusinessTypeTree } from '@/api/system/businessType'
import { getBrandList } from '@/api/merchant/brand'
import { getActiveContractList } from '@/api/merchant/contract'
import { getContractPage as getJointContractPage } from '@/api/joint/contract'
import { getActivePurchaseContracts } from '@/api/self/index'
import { getToken } from '@/utils/auth'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()
const authToken = computed(() => getToken() || '')

// ==================== 列表相关 ====================
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const selectedIds = ref([])
const queryParams = reactive({ page: 1, size: 20, keyword: '', categoryId: null, productType: null, status: null })

const unitOptions = computed(() => [
  { value: '件', label: t('merchant.product.unitPiece') },
  { value: 'kg', label: t('merchant.product.unitKg') },
  { value: '套', label: t('merchant.product.unitSet') },
  { value: '杯', label: t('merchant.product.unitCup') },
  { value: '份', label: t('merchant.product.unitPortion') },
  { value: '盒', label: t('merchant.product.unitBox') },
  { value: '瓶', label: t('merchant.product.unitBottle') },
])

const loadData = async () => {
  loading.value = true
  try {
    const res = await getProductPage(queryParams)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || []
      total.value = Number(res.data.total) || 0
    }
  } catch (e) {
    console.error('加载商品列表失败', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { queryParams.page = 1; loadData() }
const handleReset = () => {
  queryParams.keyword = ''; queryParams.categoryId = null; queryParams.productType = null; queryParams.status = null
  queryParams.page = 1; loadData()
}

// ==================== 下拉数据 ====================
const categoryTree = ref([])
const brandOptions = ref([])
const contractOptions = ref([])

const loadCategoryTree = async () => {
  try {
    const res = await getBusinessTypeTree()
    categoryTree.value = (res.code === 200 ? res.data : res) || []
  } catch (e) { console.error('加载品类树失败', e) }
}
const loadBrandOptions = async () => {
  try {
    const res = await getBrandList()
    brandOptions.value = (res.code === 200 ? res.data : res) || []
  } catch (e) { console.error('加载品牌列表失败', e) }
}
const loadContractOptions = async () => {
  try {
    const [rentalRes, jointRes, selfPurchaseRes] = await Promise.all([
      getActiveContractList().catch(() => ({ data: [] })),
      getJointContractPage({ pageNum: 1, pageSize: 500, status: 'EFFECTIVE' }).catch(() => ({ data: { records: [] } })),
      getActivePurchaseContracts().catch(() => ({ data: [] }))
    ])
    const rentalList = (rentalRes.code === 200 ? rentalRes.data : rentalRes) || []
    rentalList.forEach(c => { c.contractTypeLabel = '租赁' })
    const jointList = (jointRes.code === 200 ? (jointRes.data?.records || []) : (jointRes.data?.records || [])) || []
    jointList.forEach(c => { c.contractTypeLabel = '联营'; c.id = c.id || c.contractId })
    const selfPurchaseList = (selfPurchaseRes.code === 200 ? selfPurchaseRes.data : selfPurchaseRes) || []
    selfPurchaseList.forEach(c => {
      c.contractTypeLabel = '自营采购'
      c.merchantId = c.supplierId
      c.merchantName = c.supplierName
    })
    contractOptions.value = [...rentalList, ...jointList, ...selfPurchaseList]
  } catch (e) { console.error('加载合同列表失败', e) }
}

// ==================== 业务状态 ====================
const getBusinessStatusLabel = (status) => {
  const map = {
    ACTIVE: t('merchant.product.businessStatusActive'),
    PARTIAL: t('merchant.product.businessStatusPartial'),
    EXPIRED: t('merchant.product.businessStatusExpired'),
    UNBOUND: t('merchant.product.businessStatusUnbound'),
  }
  return map[status] || t('merchant.product.businessStatusUnbound')
}

const getRowClassName = ({ row }) => {
  if (row.status === 0) return 'row-disabled'
  return ''
}

// 图片URL补全
const resolveImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http') || url.startsWith('/api')) return url
  return '/api' + url
}

const isContractExpired = (row) => {
  return row.contractStatus === 'EXPIRED' || row.contractStatus === 'TERMINATED'
}

// ==================== 表单模式 ====================
const showForm = ref(false)
const isEditing = ref(false)
const saving = ref(false)
const editingBindingIndex = ref(-1)  // 当前正在编辑的绑定行索引，-1=无
const activeTab = ref('basic')
const editingId = ref(null)

const defaultFormData = () => ({
  productName: '', productType: 'SINGLE', categoryId: null, brandId: null,
  barcode: '', barcodeType: 'EAN13', sku: '', specification: '', unit: '件', imageUrl: '', status: 1, approvalStatus: 'DRAFT', remark: '',
  fullName: '', pinyinCode: '', origin: '', season: null,
  shelfLifeDays: null, weight: null, colorPattern: '', qualityGrade: null, materialContent: '',
  isBulk: false, isSpecialSale: false, allowDecimalQty: false, isFresh: false,
  customsTaxRate: null, consumptionTaxRate: null, inputTaxRate: null, outputTaxRate: null, taxCategory: '',
})

const formData = ref(defaultFormData())
const formRef = ref(null)
const formBindings = ref([])
const selfPurchaseBindings = ref([])

// ==================== 表单校验规则 ====================
const formRules = computed(() => ({
  productName: [{ required: true, message: t('merchant.product.productNameRequired') || '请输入商品名称', trigger: 'blur' }],
  productCode: [{ required: true, message: t('merchant.product.productCodeRequired') || '请输入商品编码', trigger: 'blur' }],
  inputTaxRate: [{ required: true, message: t('merchant.product.inputTaxRateRequired') || '请选择进项税率', trigger: 'change' }],
  outputTaxRate: [{ required: true, message: t('merchant.product.outputTaxRateRequired') || '请选择销项税率', trigger: 'change' }],
}))

// 税务信息折叠
const taxExpanded = ref(true)

const skuConfig = reactive({
  dim1Name: '',
  dim2Name: '',
  dim1Values: [],
  dim2Values: [],
})

const skuList = ref([])
const loadingSkus = ref(false)
const generatingSkus = ref(false)

const skuPreviewCount = computed(() => {
  const n1 = skuConfig.dim1Values.length || 0
  const n2 = skuConfig.dim2Values.length || 0
  if (n1 === 0 && n2 === 0) return 0
  if (n1 === 0) return n2
  if (n2 === 0) return n1
  return n1 * n2
})

const handleBack = () => {
  showForm.value = false
  isEditing.value = false
  editingId.value = null
  formData.value = defaultFormData()
  formBindings.value = []
  skuList.value = []
  skuConfig.dim1Name = ''
  skuConfig.dim2Name = ''
  skuConfig.dim1Values = []
  skuConfig.dim2Values = []
  loadData()
}

const handleCancelEdit = () => {
  isEditing.value = false
  editingBindingIndex.value = -1
  // Reload original data
  if (editingId.value) {
    handleEdit(tableData.value.find(r => r.id === editingId.value) || { id: editingId.value })
  }
}

const handleAdd = async () => {
  formData.value = defaultFormData()
  formBindings.value = []
  skuList.value = []
  skuConfig.dim1Name = ''
  skuConfig.dim2Name = ''
  skuConfig.dim1Values = []
  skuConfig.dim2Values = []
  editingId.value = null
  isEditing.value = true
  editingBindingIndex.value = -1
  activeTab.value = 'basic'
  showForm.value = true
  await loadDropdowns()
}

const handleEdit = async (row) => {
  editingId.value = row.id
  Object.assign(formData.value, {
    productCode: row.productCode || '', productName: row.productName, productType: row.productType || 'SINGLE',
    categoryId: row.categoryId, brandId: row.brandId,
    barcode: row.barcode, barcodeType: row.barcodeType || 'EAN13', sku: row.sku, specification: row.specification,
    unit: row.unit, imageUrl: row.imageUrl, status: row.status, approvalStatus: row.approvalStatus || 'DRAFT', remark: row.remark || '',
    fullName: row.fullName || '', pinyinCode: row.pinyinCode || '',
    origin: row.origin || '', season: row.season || null,
    shelfLifeDays: row.shelfLifeDays || null, weight: row.weight || null,
    colorPattern: row.colorPattern || '', qualityGrade: row.qualityGrade || null, materialContent: row.materialContent || '',
    isBulk: row.isBulk === 1, isSpecialSale: row.isSpecialSale === 1,
    allowDecimalQty: row.allowDecimalQty === 1, isFresh: row.isFresh === 1,
    customsTaxRate: row.customsTaxRate || null,
    consumptionTaxRate: row.consumptionTaxRate || null,
    inputTaxRate: row.inputTaxRate || null,
    outputTaxRate: row.outputTaxRate || null,
    taxCategory: row.taxCategory || '',
  })
  isEditing.value = false
  editingBindingIndex.value = -1
  activeTab.value = 'basic'
  showForm.value = true
  await loadDropdowns()
  // Load bindings
  try {
    const res = await getBindingsByProduct(row.id)
    const list = (res.code === 200 ? res.data : res) || []
    formBindings.value = list.map(b => ({
      bindingId: b.id,
      contractId: b.contractId,
      merchantId: b.merchantId,
      commissionRate: b.commissionRate != null ? Number(b.commissionRate) : 0,
      retailPrice: b.retailPrice != null ? Number(b.retailPrice) : null,
      costPrice: b.purchasePrice != null ? Number(b.purchasePrice) : null,
      wholesalePrice: b.wholesalePrice != null ? Number(b.wholesalePrice) : null,
      memberPrice: b.memberPrice != null ? Number(b.memberPrice) : null,
      settlementMethod: b.settlementMethod || 'RENT',
      isDefault: b.isDefault,
      contractNo: b.contractNo,
      contractStatus: b.contractStatus,
      assetName: parseAssetOptions(b.assetName)[0] || b.assetName || '',
      assetId: b.assetId,
      contractEnd: b.contractEnd,
      merchantName: b.merchantName,
      salesDeptName: b.salesDeptName,
      contractTypeLabel: b.contractType === 'SELF' ? '自营采购' : (b.contractType === 'JOINT' ? '联营' : '租赁'),
      orgName: b.orgName || '',
    }))
    formData.value._bindings = [...formBindings.value]
  } catch (e) {
    console.error('加载商品绑定失败', e)
    formBindings.value = []
  }
  // Load self-purchase contract bindings (via binding table)
  try {
    await getItemsByProduct(row.id)
  } catch (e) {
    console.error('加载采购合同关联失败', e)
  }
  // Load SKUs
  loadSkus(row.id)
}

// 列表页"编辑"按钮：加载详情后直接进入编辑模式
const handleEditDirect = async (row) => {
  await handleEdit(row)
  isEditing.value = true
}

const loadDropdowns = async () => {
  await Promise.all([loadCategoryTree(), loadBrandOptions(), loadContractOptions()])
}

const loadSkus = async (productId) => {
  if (!productId) return
  loadingSkus.value = true
  try {
    const res = await getSkuList(productId)
    skuList.value = (res.code === 200 ? res.data : res) || []
  } catch (e) {
    console.error('加载SKU列表失败', e)
    skuList.value = []
  } finally {
    loadingSkus.value = false
  }
}

const handleSave = async () => {
  // 表单校验
  if (formRef.value) {
    try { await formRef.value.validate() } catch { ElMessage.warning(t('merchant.product.pleaseFillRequired') || '请填写必填项'); return }
  }
  // 冲突控制：绑定行正在编辑时不允许保存
  if (editingBindingIndex.value >= 0) {
    ElMessage.warning('请先完成第' + (editingBindingIndex.value + 1) + '行合同绑定的编辑')
    return
  }
  // SKU为空时自动生成一条默认SKU
  if (skuList.value.length === 0) {
    const firstBinding = formBindings.value.find(b => b.contractId)
    skuList.value.push({
      skuCode: '',
      skuName: formData.value.productName || '',
      skuBarcode: formData.value.barcode || '',
      pluCode: '',
      dim1Value: '',
      dim2Value: '',
      retailPrice: firstBinding?.retailPrice ?? null,
      costPrice: firstBinding?.costPrice ?? null,
      wholesalePrice: firstBinding?.wholesalePrice ?? null,
      isSalesReport: 1,
      isInventoryManage: 1,
      isDefault: 1,
      sort: 1,
    })
  }
  // 合同绑定校验
  const isSingle = formData.value.productType === 'SINGLE'
  for (let i = 0; i < formBindings.value.length; i++) {
    const b = formBindings.value[i]
    if (!b.contractId) { ElMessage.warning(`第${i + 1}行绑定未选择合同`); return }
    // 单品必填零售价
    if (isSingle && b.retailPrice == null) { ElMessage.warning(`第${i + 1}行绑定未填写零售价`); return }
    // 单品+自营必填采购价
    if (isSingle && b.contractTypeLabel === '自营采购' && b.costPrice == null) { ElMessage.warning(`第${i + 1}行绑定未填写采购价`); return }
    // 联营必填扣率
    if (b.contractTypeLabel === '联营' && (b.commissionRate == null || b.commissionRate === 0)) { ElMessage.warning(`第${i + 1}行绑定未填写扣率`); return }
    // 品类+联营/租赁 必填扣率
    if (!isSingle && b.contractTypeLabel !== '自营采购' && (b.commissionRate == null || b.commissionRate === 0)) { ElMessage.warning(`第${i + 1}行绑定未填写扣率`); return }
  }
  saving.value = true
  try {
    const data = { ...formData.value }
    if (editingId.value) data.id = editingId.value
    // 条码为空时自动生成
    if (!data.barcode || !data.barcode.trim()) {
      data.barcode = 'BC' + Date.now().toString(36).toUpperCase() + Math.random().toString(36).substring(2, 5).toUpperCase()
    }
    // Convert booleans to integers
    data.isBulk = data.isBulk ? 1 : 0
    data.isSpecialSale = data.isSpecialSale ? 1 : 0
    data.allowDecimalQty = data.allowDecimalQty ? 1 : 0
    data.isFresh = data.isFresh ? 1 : 0
    // Build bindings
    data.bindings = formBindings.value
      .filter(b => b.contractId)
      .map(b => ({
        bindingId: b.bindingId || null,
        contractId: b.contractId,
        merchantId: b.merchantId,
        commissionRate: b.commissionRate,
        retailPrice: b.retailPrice,
        purchasePrice: b.costPrice,
        wholesalePrice: b.wholesalePrice,
        memberPrice: b.memberPrice,
        settlementMethod: b.settlementMethod,
        isDefault: b.isDefault || 0,
      }))
    const res = await saveWithBinding(data)
    const newId = editingId.value || (res && (res.code === 200 ? res.data : res))
    // Save SKUs if product is saved
    const savedId = newId || data.id
    if (savedId && skuList.value.length > 0) {
      await saveSkuList(savedId, skuList.value)
    }
    ElMessage.success(t('merchant.product.saveSuccess'))
    isEditing.value = false
    editingId.value = savedId
    // 重新加载当前商品数据，留在详情页
    if (savedId) {
      try {
        const detailRes = await getProductDetail(savedId)
        const detail = (detailRes.code === 200 ? detailRes.data : detailRes)
        if (detail) {
          await handleEdit(detail)
        }
      } catch (e) {
        console.error('重新加载商品详情失败', e)
      }
    }
  } catch (e) {
    console.error('保存商品失败', e)
  } finally {
    saving.value = false
  }
}

// 图片上传成功
const handleImageUploadSuccess = (response) => {
  let url = ''
  if (response && response.code === 200 && response.data) {
    url = response.data.url || ''
  } else if (response && response.url) {
    url = response.url
  }
  if (url && !url.startsWith('/api')) {
    url = '/api' + url
  }
  formData.value.imageUrl = url
}

// ==================== 合同绑定 ====================
const handleAddBinding = () => {
  const newIndex = formBindings.value.length
  formBindings.value.push({
    bindingId: null, contractId: null, merchantId: null,
    commissionRate: 0, retailPrice: null, costPrice: null,
    wholesalePrice: null, memberPrice: null,
    settlementMethod: 'RENT', isDefault: 0,
    contractNo: '', contractStatus: '', assetName: '', assetId: null, contractEnd: '', merchantName: '',
    salesDeptName: '', contractTypeLabel: '', orgName: '',
  })
  editingBindingIndex.value = newIndex
}

const handleRemoveBinding = (index) => {
  formBindings.value.splice(index, 1)
}

// 编辑绑定行
const handleEditBinding = (index) => {
  editingBindingIndex.value = editingBindingIndex.value === index ? -1 : index
}

// 判断绑定行是否处于可编辑状态
const isRowEditing = (index) => isEditing.value && editingBindingIndex.value === index

// 清洗铺位名：去掉"铺位"前缀和方括号
const formatAssetName = (name) => {
  if (!name) return '-'
  return name.replace(/[\[\]【】"]/g, '').replace(/^铺位/, '').trim() || name
}

// 解析逗号分隔的铺位字符串为数组
const parseAssetOptions = (raw) => {
  if (!raw) return []
  const cleaned = raw.replace(/[\[\]"]/g, '')
  return cleaned.split(/[,，]/).map(s => s.trim()).filter(Boolean)
}

// 根据绑定行的 contractId 从 contractOptions 中查找铺位选项
const getAssetOptions = (row) => {
  if (!row.contractId) return []
  const c = contractOptions.value.find(x => String(x.id) === String(row.contractId))
  if (!c) return []
  return parseAssetOptions(c.assetName || c.shopNames || '')
}

// 根据绑定行的 contractId 从 contractOptions 中查找销售部门选项
const getDeptOptions = (row) => {
  if (!row.contractId) return []
  const c = contractOptions.value.find(x => String(x.id) === String(row.contractId))
  if (!c) return []
  const deptRaw = c.salesDeptName || c.saleDeptName || ''
  return deptRaw ? [deptRaw] : []
}

const handleBindingContractChange = (row, contractId) => {
  if (!contractId) {
    row.merchantId = null; row.commissionRate = 0
    row.assetName = ''; row.contractStatus = ''; row.merchantName = ''; row.salesDeptName = ''
    return
  }
  const c = contractOptions.value.find(x => String(x.id) === String(contractId))
  if (c) {
    row.merchantId = c.merchantId
    row.commissionRate = Number(c.commissionRate) || 0
    row.contractStatus = c.contractStatus || c.status || ''
    row.merchantName = c.merchantName || ''
    row.contractEnd = c.contractEnd || c.endDate || ''
    row.contractTypeLabel = c.contractTypeLabel || '租赁'
    row.orgName = c.orgName || ''
    // 铺位：自动选第一个
    const assetOpts = parseAssetOptions(c.assetName || c.shopNames || '')
    row.assetName = assetOpts.length > 0 ? assetOpts[0] : ''
    // 销售部门：自动填入
    const deptName = c.salesDeptName || c.saleDeptName || ''
    row.salesDeptName = deptName
    // 经营方式由合同类型自动决定
    if (c.contractTypeLabel === '联营') row.settlementMethod = 'JOINT'
    else if (c.contractTypeLabel === '自营采购') row.settlementMethod = 'SELF'
    else row.settlementMethod = 'RENT'
  }
}

// ==================== SKU管理 ====================
const handleGenerateSkus = async () => {
  if (!editingId.value) {
    ElMessage.warning(t('merchant.product.pleaseSaveProductFirst') || '请先保存商品基本信息')
    return
  }
  if (skuConfig.dim1Values.length === 0 && skuConfig.dim2Values.length === 0) {
    ElMessage.warning(t('merchant.product.pleaseConfigDimValues') || '请配置维度选项值')
    return
  }
  generatingSkus.value = true
  try {
    const res = await generateSkus(editingId.value, {
      dim1Name: skuConfig.dim1Name,
      dim2Name: skuConfig.dim2Name,
      dim1Values: skuConfig.dim1Values,
      dim2Values: skuConfig.dim2Values,
    })
    skuList.value = (res.code === 200 ? res.data : res) || []
    ElMessage.success(t('merchant.product.generateSkuSuccess') || 'SKU生成成功')
  } catch (e) {
    console.error('生成SKU失败', e)
  } finally {
    generatingSkus.value = false
  }
}

const handleClearSkus = () => {
  skuList.value = []
}

const handleDeleteSku = (index) => {
  skuList.value.splice(index, 1)
}

// 添加Tag维度值
const addDimTag = (event, field) => {
  const val = event.target.value.trim()
  if (val && !skuConfig[field].includes(val)) {
    skuConfig[field].push(val)
  }
  event.target.value = ''
}

// 手动添加SKU（从合同绑定带入条码、价格等信息）
const handleAddManualSku = () => {
  const code = formData.value.productCode ? formData.value.productCode + String(skuList.value.length + 1).padStart(3, '0') : ''
  // 取第一个有效绑定作为默认值来源
  const firstBinding = formBindings.value.find(b => b.contractId)
  skuList.value.push({
    skuCode: code,
    skuName: formData.value.productName || '',
    skuBarcode: formData.value.barcode || '',
    pluCode: '',
    dim1Value: '',
    dim2Value: '',
    retailPrice: firstBinding?.retailPrice ?? null,
    costPrice: firstBinding?.costPrice ?? null,
    wholesalePrice: firstBinding?.wholesalePrice ?? null,
    isSalesReport: 1,
    isInventoryManage: 1,
    isDefault: skuList.value.length === 0 ? 1 : 0,
    sort: skuList.value.length + 1,
  })
}

// ==================== 选择 & 删除 ====================
const handleSelectionChange = (rows) => { selectedIds.value = rows.map(r => r.id) }

// 复制商品：复制除编码/条码/ID外的所有信息到新商品编辑态
const handleCopyProduct = () => {
  const src = formData.value
  formData.value = {
    ...defaultFormData(),
    productName: src.productName,
    fullName: src.fullName || '',
    productType: src.productType || 'SINGLE',
    categoryId: src.categoryId,
    brandId: src.brandId,
    specification: src.specification || '',
    unit: src.unit || '件',
    origin: src.origin || '',
    season: src.season || null,
    pinyinCode: src.pinyinCode || '',
    textureContent: src.textureContent || '',
    weight: src.weight || null,
    colorPattern: src.colorPattern || '',
    qualityGrade: src.qualityGrade || '',
    shelfLifeDays: src.shelfLifeDays || null,
    customsTaxRate: src.customsTaxRate || null,
    consumptionTaxRate: src.consumptionTaxRate || null,
    inputTaxRate: src.inputTaxRate || null,
    outputTaxRate: src.outputTaxRate || null,
    taxCategory: src.taxCategory || '',
    isBulk: src.isBulk || 0,
    isSpecialSale: src.isSpecialSale || 0,
    allowDecimalQty: src.allowDecimalQty || 0,
    isFresh: src.isFresh || 0,
    remark: src.remark || '',
    imageUrl: src.imageUrl || '',
  }
  // 复制合同绑定
  formBindings.value = src._bindings ? src._bindings.map(b => ({
    ...b,
    bindingId: null,
  })) : []
  // 复制SKU列表（编码重新生成）
  skuList.value = []
  editingId.value = null
  isEditing.value = true
  editingBindingIndex.value = -1
  activeTab.value = 'basic'
  ElMessage.success(t('merchant.product.copySuccess'))
}

// 审核（列表下拉菜单）
const handleApprove = (row) => {
  ElMessageBox.confirm(t('merchant.product.approveConfirm'), t('merchant.common.warning'), { type: 'warning' })
    .then(async () => {
      try {
        await approveProduct(row.id)
        ElMessage.success(t('merchant.product.approveSuccess'))
        loadData()
      } catch (e) { console.error('审核商品失败', e) }
    }).catch(() => {})
}

// 审核（详情页按钮）
const handleApproveFromForm = () => {
  if (!editingId.value) return
  ElMessageBox.confirm(t('merchant.product.approveConfirm'), t('merchant.common.warning'), { type: 'warning' })
    .then(async () => {
      try {
        await approveProduct(editingId.value)
        ElMessage.success(t('merchant.product.approveSuccess'))
        const detailRes = await getProductDetail(editingId.value)
        const detail = (detailRes.code === 200 ? detailRes.data : detailRes)
        if (detail) { await handleEdit(detail) }
      } catch (e) { console.error('审核商品失败', e) }
    }).catch(() => {})
}

const handleDelete = (row) => {
  ElMessageBox.confirm(t('merchant.product.deleteConfirm'), t('merchant.common.warning'), { type: 'warning' })
    .then(async () => {
      try { await removeProduct(row.id); ElMessage.success(t('common.deleteSuccess')); loadData() }
      catch (e) { console.error('删除商品失败', e) }
    }).catch(() => {})
}

const handleRowCommand = (cmd, row) => {
  if (cmd === 'delete') handleDelete(row)
  else if (cmd === 'toggleStatus') handleToggleStatus(row)
}

const handleToggleStatus = async (row, val) => {
  const newStatus = val ? 1 : 0
  try {
    await editProduct({ id: row.id, status: newStatus })
    ElMessage.success(t('common.operationSuccess'))
    loadData()
  } catch (e) {
    console.error('切换状态失败', e)
  }
}

// 点击SKU数跳转编辑SKU Tab
const handleEditSku = async (row) => {
  await handleEdit(row)
  activeTab.value = 'sku'
}

// 导出
const handleExport = () => {
  ElMessage.info(t('merchant.product.exportTip') || '导出功能开发中')
}

const handleBatchDelete = () => {
  if (selectedIds.value.length === 0) return
  ElMessageBox.confirm(t('merchant.product.deleteConfirm'), t('merchant.common.warning'), { type: 'warning' })
    .then(async () => {
      try { await removeProduct(selectedIds.value.join(',')); ElMessage.success(t('common.deleteSuccess')); selectedIds.value = []; loadData() }
      catch (e) { console.error('批量删除失败', e) }
    }).catch(() => {})
}

// ==================== Excel导入 ====================
const importVisible = ref(false)
const importStep = ref(0)
const importFile = ref(null)
const importValidating = ref(false)
const importResult = ref(null)
const importSubmitting = ref(false)

const resetImport = () => { importStep.value = 0; importFile.value = null; importResult.value = null; importValidating.value = false; importSubmitting.value = false }

const handleDownloadTemplate = () => {
  const headers = [
    t('merchant.product.productName') + '*',
    t('merchant.product.category'),
    t('merchant.product.brand'),
    t('merchant.product.barcode'),
    t('merchant.product.sku'),
    t('merchant.product.specification'),
    t('merchant.product.unit'),
    t('merchant.product.productType'),
    t('merchant.product.remark'),
    t('merchant.product.contractNo'),
    t('merchant.product.commissionRate'),
    t('merchant.product.retailPrice'),
    t('merchant.product.costPrice'),
    t('merchant.product.settlementMethod'),
  ]
  const blob = new Blob(['\uFEFF' + headers.join(',') + '\n'], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob); link.download = 'product_import_template.csv'; link.click()
  URL.revokeObjectURL(link.href)
}
const handleFileChange = (file) => { importFile.value = file.raw }
const handleFileRemove = () => { importFile.value = null }

const handleImportValidate = () => {
  if (!importFile.value) return
  importValidating.value = true; importStep.value = 2
  const reader = new FileReader()
  reader.onload = (e) => {
    try {
      const lines = e.target.result.split('\n').filter(l => l.trim())
      if (lines.length < 2) { importResult.value = { totalRows: 0, validRows: 0, invalidRows: 0, errors: [], dtos: [] }; return }
      const productMap = {}
      const errors = []
      for (let i = 1; i < lines.length; i++) {
        const cols = lines[i].split(',').map(c => c.trim())
        const name = cols[0]
        if (!name) { errors.push({ row: i + 1, message: t('merchant.product.productNameRequired') }); continue }
        if (!productMap[name]) {
          productMap[name] = {
            productName: name,
            categoryId: null,
            brandId: null,
            barcode: cols[3] || null,
            sku: cols[4] || null,
            specification: cols[5] || null,
            unit: cols[6] || '件',
            productType: cols[7] || 'LEASE',
            remark: cols[8] || null,
            bindings: [],
          }
        }
        const contractNo = cols[9]
        if (contractNo) {
          const contract = contractOptions.value.find(c => c.contractNo === contractNo)
          if (contract) {
            productMap[name].bindings.push({
              contractId: contract.id,
              merchantId: contract.merchantId,
              commissionRate: cols[10] ? Number(cols[10]) : (Number(contract.commissionRate) || 0),
              retailPrice: cols[11] ? Number(cols[11]) : null,
              costPrice: cols[12] ? Number(cols[12]) : null,
              settlementMethod: cols[13] || 'RENT',
            })
          } else {
            errors.push({ row: i + 1, message: `${t('merchant.product.contractNo')} "${contractNo}" ${t('common.notFound') || '未找到'}` })
          }
        }
      }
      const dtos = Object.values(productMap)
      importResult.value = { totalRows: lines.length - 1, validRows: dtos.length, invalidRows: errors.length, errors, dtos }
    } catch (err) {
      importResult.value = { totalRows: 0, validRows: 0, invalidRows: 1, errors: [{ row: 0, message: err.message }], dtos: [] }
    } finally { importValidating.value = false }
  }
  reader.readAsText(importFile.value)
}

const handleImportConfirm = async () => {
  if (!importResult.value?.dtos?.length) return
  importSubmitting.value = true
  try {
    await batchSaveWithBinding(importResult.value.dtos)
    ElMessage.success(t('merchant.product.importSuccess'))
    importVisible.value = false; resetImport(); loadData()
  } catch (e) { console.error('导入失败', e) }
  finally { importSubmitting.value = false }
}

// ==================== 包装单位(UOM)管理 ====================
const uomVisible = ref(false)
const uomSaving = ref(false)
const uomSkuInfo = ref(null)
const uomList = ref([])

const handleOpenUom = async (skuRow) => {
  uomSkuInfo.value = { skuId: skuRow.id, skuCode: skuRow.skuCode, skuName: skuRow.skuName }
  uomList.value = []
  uomVisible.value = true
  try {
    const res = await getUomList(skuRow.id)
    const list = (res.code === 200 ? res.data : res) || []
    if (list.length > 0) {
      uomList.value = list
    }
  } catch (e) {
    console.error('加载包装单位失败', e)
  }
}

const handleAddUomRow = () => {
  uomList.value.push({
    id: null,
    skuId: uomSkuInfo.value.skuId,
    uomName: '',
    uomCode: '',
    conversionRate: 1,
    isBase: uomList.value.length === 0 ? 1 : 0,
    isPurchase: 0,
    isRetail: 0,
    status: 1,
  })
}

const handleUomBaseChange = (row) => {
  if (row.isBase === 1) {
    uomList.value.forEach(u => {
      if (u !== row) u.isBase = 0
    })
    row.conversionRate = 1
  }
}

const handleSaveUom = async () => {
  if (uomList.value.length === 0) {
    ElMessage.warning('请至少添加一个包装单位')
    return
  }
  const hasEmpty = uomList.value.some(u => !u.uomName)
  if (hasEmpty) {
    ElMessage.warning('单位名称不能为空')
    return
  }
  const hasBase = uomList.value.some(u => u.isBase === 1)
  if (!hasBase) {
    ElMessage.warning('必须设置一个基本单位')
    return
  }
  uomSaving.value = true
  try {
    const data = uomList.value.map(u => ({
      ...u,
      skuId: uomSkuInfo.value.skuId,
    }))
    await saveUomList(data)
    ElMessage.success('包装单位保存成功')
    uomVisible.value = false
  } catch (e) {
    console.error('保存包装单位失败', e)
  } finally {
    uomSaving.value = false
  }
}

// ==================== 初始化 ====================
onMounted(() => { loadData(); loadCategoryTree(); loadBrandOptions(); loadContractOptions() })
</script>

<style scoped lang="scss">
// ==================== 列表页 ====================
.page-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
}
.page-title {
  font-size: 17px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
  &::before {
    content: '';
    width: 4px;
    height: 16px;
    background: var(--el-color-primary);
    border-radius: 2px;
  }
}
.page-subtitle {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.search-card {
  background: var(--bg-card);
  border-radius: 8px;
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-sm);
  padding: 18px 20px 4px;
  margin-bottom: 12px;
  :deep(.el-form-item) { margin-bottom: 14px; }
}

.toolbar-card {
  background: var(--bg-card);
  border-radius: 8px;
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-sm);
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid var(--border-light);
}
.toolbar-left, .toolbar-right {
  display: flex;
  gap: 10px;
}
.table-wrap {
  padding: 0 20px 16px;
}
.pagination-wrap {
  padding: 14px 0 4px;
  display: flex;
  justify-content: flex-end;
}

// 编码列样式
.code-col {
  font-family: 'SF Mono', 'Menlo', 'Consolas', monospace;
  color: var(--text-secondary);
  font-size: 12px;
}

// 类型标签
.type-tag {
  display: inline-flex;
  align-items: center;
  padding: 1px 8px;
  border-radius: 3px;
  font-size: 12px;
  font-weight: 500;
  line-height: 18px;
  &.single { background: var(--primary-alpha); color: var(--primary); }
  &.category { background: var(--success-alpha); color: var(--success); }
}

// SKU链接
.sku-link {
  color: var(--el-color-primary);
  cursor: pointer;
  font-weight: 500;
  text-decoration: none;
  font-size: 13px;
  &:hover { text-decoration: underline; }
}

// 行操作
.row-actions {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: center;
}

.row-disabled {
  opacity: 0.5;
}

// ==================== 表单页 ====================
.form-page {
  .form-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
    .record-info {
      display: flex;
      align-items: center;
      gap: 10px;
    }
    .record-code {
      font-family: 'SF Mono', 'Menlo', monospace;
      font-size: 14px;
      font-weight: 600;
    }
    .record-status {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 2px 10px;
      border-radius: 3px;
      font-size: 12px;
      font-weight: 500;
      &.draft { background: var(--bg-muted); color: var(--text-secondary); }
      &.active { background: var(--success-alpha); color: var(--success); }
      &.editing { background: var(--warning-alpha); color: var(--warning); }
    }
    .product-name {
      font-weight: bold;
      font-size: 16px;
    }
  }
  .header-actions {
    display: flex;
    gap: 8px;
    align-items: center;
  }
  .header-mode-tag {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    padding: 3px 10px;
    background: var(--bg-muted);
    border-radius: 3px;
  }
}

// Tab badge
.tab-badge {
  margin-left: 4px;
  :deep(.el-badge__content) {
    font-size: 11px;
    height: 18px;
    line-height: 18px;
    padding: 0 5px;
  }
}

.tab-content {
  padding: 16px 0;
}

// 分区标题
.section-title {
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 16px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  gap: 6px;
  &::before {
    content: '';
    width: 3px;
    height: 14px;
    background: var(--el-color-primary);
    border-radius: 2px;
    flex-shrink: 0;
  }
}

// 表单布局
// 基本信息 4列网格（3表单列 + 1图片列，与下方span=6对齐）
.form-basic-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  grid-template-rows: auto auto auto; // 3行
  gap: 0 16px;

  // 图片区: 模拟el-form-item结构(110px label + flex:1 content)
  // 这样上传区域宽度 = input宽度, 而非 label+input 总宽度
  .grid-image {
    grid-column: 4;
    grid-row: 1 / span 3;
    display: flex;
    gap: 0;
    .grid-image-label {
      width: 110px;
      flex-shrink: 0;
      text-align: right;
      padding-right: 12px;
      font-size: 14px;
      color: var(--el-text-color-regular);
      font-weight: 500;
      line-height: 32px;
      box-sizing: border-box;
    }
    .grid-image-body {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
      gap: 6px;
    }
    .side-img-hint {
      font-size: 11px;
      color: var(--el-text-color-placeholder);
      text-align: center;
      line-height: 1.4;
    }
  }

  // type-flags-bar 只跨3列(第4列是图片)
  .type-flags-bar {
    grid-column: span 3;
  }
}

// 上传区填充整个grid-image-body(宽度=input宽度)
.image-uploader {
  flex: 1;
  min-height: 0;
  :deep(.el-upload) {
    width: 100%;
    height: 100%;
    min-height: 120px;
    border: 2px dashed var(--el-border-color);
    border-radius: 8px;
    overflow: hidden;
    cursor: pointer;
    transition: border-color 0.2s;
    display: flex;
    align-items: center;
    justify-content: center;
    &:hover { border-color: var(--el-color-primary); }
  }
}
.uploaded-image {
  width: 100%;
  height: 100%;
}
.image-placeholder {
  width: 100%;
  height: 100%;
  min-height: 120px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--el-text-color-placeholder);
  font-size: 12px;
  gap: 4px;
}

// 类型+标记内联栏
.type-flags-bar {
  display: flex;
  align-items: center;
  gap: 40px;
  padding: 10px 14px;
  background: var(--bg-section);
  border: 1px solid var(--border-light);
  border-radius: 6px;
  .bar-divider {
    width: 1px;
    height: 20px;
    background: var(--border-light);
  }
  .flags-group {
    display: flex;
    align-items: center;
    gap: 20px;
  }
}

// 折叠控制
.collapse-toggle {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  cursor: pointer;
  user-select: none;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 0;
  &:hover { color: var(--el-color-primary); }
  .arrow {
    transition: transform 0.2s;
    display: inline-block;
    font-size: 10px;
  }
  &.open .arrow { transform: rotate(90deg); }
}
.section-hint {
  font-size: 12px;
  font-weight: 400;
  color: var(--el-text-color-placeholder);
  margin-left: 6px;
}

// 合同绑定
.binding-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  .binding-info {
    font-size: 13px;
    color: var(--el-text-color-secondary);
    strong { color: var(--el-text-color-primary); }
  }
}
.binding-table-wrap {
  border: 1px solid var(--border-light);
  border-radius: 6px;
  overflow: hidden;
  margin-bottom: 14px;
}
.settlement-tag {
  display: inline-flex;
  padding: 2px 8px;
  border-radius: 3px;
  font-size: 12px;
  font-weight: 500;
  &.rate { background: var(--warning-alpha); color: var(--warning); }
  &.rent { background: var(--primary-alpha); color: var(--primary); }
  &.joint { background: var(--success-alpha); color: var(--success); }
  &.self { background: var(--warning-alpha); color: var(--warning); }
}
.status-dot-label {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  border-radius: 3px;
  font-size: 12px;
  font-weight: 500;
  &.active { background: var(--success-alpha); color: var(--success); }
  &.expired { background: var(--warning-alpha); color: var(--warning); }
  &.draft { background: var(--info-alpha, rgba(144,147,153,0.1)); color: var(--info, #909399); }
  &.pending { background: var(--warning-alpha); color: var(--warning); }
}
.note-box {
  padding: 12px 16px;
  background: var(--bg-section);
  border: 1px dashed var(--border-base);
  border-radius: 6px;
  margin-top: 16px;
  .note-title {
    font-size: 12px;
    font-weight: 600;
    margin-bottom: 4px;
  }
  .note-body {
    font-size: 13px;
    color: var(--el-text-color-secondary);
    line-height: 1.7;
  }
}

// SKU配置
.sku-config-card {
  background: var(--bg-section);
  border: 1px solid var(--border-light);
  border-radius: 6px;
  padding: 16px 18px;
  margin-bottom: 16px;
}
.sku-dim {
  label {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-bottom: 4px;
    display: block;
    font-weight: 500;
  }
}
// Tag input
.tag-input-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 6px 10px;
  border: 1px solid var(--border-base);
  border-radius: 4px;
  min-height: 36px;
  background: var(--bg-card);
  cursor: text;
  transition: border-color 0.15s;
  align-items: center;
  &:focus-within { border-color: var(--el-color-primary); box-shadow: 0 0 0 2px var(--primary-alpha); }
}
.tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  background: var(--danger-alpha);
  color: var(--el-color-primary);
  border: 1px solid var(--primary-alpha);
  border-radius: 3px;
  font-size: 12px;
  line-height: 18px;
  font-weight: 500;
  .remove-tag { cursor: pointer; opacity: 0.6; font-size: 10px; &:hover { opacity: 1; } }
}
.tag-input {
  border: none;
  outline: none;
  flex: 1;
  min-width: 80px;
  font-size: 13px;
  background: transparent;
  color: var(--el-text-color-primary);
  height: 22px;
  &::placeholder { color: var(--el-text-color-placeholder); }
}
// Flag badges
.flag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 3px;
  font-size: 11px;
  &.on { background: var(--success-alpha); color: var(--success); }
  &.off { background: var(--bg-muted); color: var(--text-placeholder); border: 1px solid var(--border-light); }
}
.sku-empty {
  text-align: center;
  padding: 40px 20px;
  color: var(--el-text-color-placeholder);
  p { font-size: 13px; }
}
.code-col {
  font-family: 'SF Mono', 'Menlo', monospace;
  color: var(--text-secondary);
  font-size: 12px;
}
.sku-preview-row {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: 6px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  .preview-info {
    display: flex;
    align-items: center;
    gap: 10px;
    .preview-label { font-size: 13px; color: var(--el-text-color-secondary); }
    .preview-value { font-size: 15px; font-weight: 700; color: var(--el-color-primary); }
  }
  .preview-actions { display: flex; gap: 8px; }
}
.sku-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  .sku-toolbar-info {
    font-size: 13px;
    color: var(--el-text-color-secondary);
    strong { color: var(--el-text-color-primary); }
  }
  .sku-toolbar-actions { display: flex; gap: 8px; }
}

// attr tag
.attr-tag {
  display: inline-flex;
  padding: 1px 6px;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 500;
  &.color { background: var(--danger-alpha); color: var(--danger); }
  &.size { background: var(--primary-alpha); color: var(--primary); }
}

// 默认标记
.default-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 7px;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 600;
  &.yes { background: var(--warning-alpha); color: var(--warning); }
  &.no { background: var(--bg-muted); color: var(--text-placeholder); }
}

// 导入
.import-steps { margin-bottom: 24px; }
.step-content { min-height: 150px; display: flex; align-items: center; justify-content: center; }
.download-section, .validating-section {
  text-align: center;
  .file-icon { color: var(--el-color-primary); margin-bottom: 12px; }
  p { color: var(--el-text-color-secondary); margin-bottom: 16px; }
}
.import-merge-hint { font-size: 12px; color: var(--el-color-warning); }
.upload-section { width: 100%; }
.result-section { width: 100%; flex-direction: column; display: flex; gap: 16px; }
.error-list { .error-title { color: var(--el-color-danger); font-weight: bold; margin-bottom: 8px; } }

// UOM包装单位
.uom-toolbar {
  margin-bottom: 10px;
  display: flex;
  justify-content: flex-start;
}
</style>

<style lang="scss">
.table-inner-popper { z-index: 9999 !important; }
.required-header::before { content: '*'; color: var(--el-color-danger); margin-right: 2px; }
</style>
