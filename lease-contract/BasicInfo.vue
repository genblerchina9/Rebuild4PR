<template>
  <div class="basic-info-grid">
    <!-- 1. 基础信息区（左上） -->
    <div class="info-block basic-info">
      <h3 class="block-title">基础信息</h3>
      <div class="form-grid-2col">
        <el-form-item label="签订项目" required>
          <el-select
            :model-value="formData.CHANNEL_ID"
            placeholder="请选择项目"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('CHANNEL_ID', val)"
          >
            <el-option
              v-for="item in projectOptions"
              :key="item.ID"
              :label="item.NAME"
              :value="item.ID"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="签订部门" required>
          <el-select
            :model-value="formData.OU_ID_PUR"
            placeholder="请选择部门"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('OU_ID_PUR', val)"
          >
            <el-option
              v-for="item in deptOptions"
              :key="item.ID"
              :label="item.NAME"
              :value="item.ID"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="商户" required>
          <el-input
            :model-value="formData.SUPPLIER_NAME || ''"
            placeholder="请输入商户名称"
            :disabled="!isEditing"
            @update:model-value="val => updateField('SUPPLIER_NAME', val)"
          />
        </el-form-item>

        <el-form-item label="签约公司" required>
          <el-input
            :model-value="formData.SIGN_COMPANY_NAME || ''"
            placeholder="请输入签约公司"
            :disabled="!isEditing"
            @update:model-value="val => updateField('SIGN_COMPANY_NAME', val)"
          />
        </el-form-item>

        <el-form-item label="招商人员" required>
          <el-input
            :model-value="formData.PUR_PERN_NAME"
            placeholder="请输入招商人员"
            :disabled="!isEditing"
            readonly
            @update:model-value="val => updateField('PUR_PERN_NAME', val)"
          >
            <template #append>
              <el-button
                :disabled="!isEditing"
                @click="openPersonDialog('PUR_PERN', '招商人员')"
              >
                <el-icon><Search /></el-icon>
              </el-button>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="合同员">
          <el-input
            :model-value="formData.INPUT_PERN || ''"
            placeholder="请输入合同员"
            :disabled="!isEditing"
            readonly
            @update:model-value="val => updateField('INPUT_PERN', val)"
          >
            <template #append>
              <el-button
                :disabled="!isEditing"
                @click="openPersonDialog('INPUT_PERN', '合同员')"
              >
                <el-icon><Search /></el-icon>
              </el-button>
            </template>
          </el-input>
        </el-form-item>
      </div>
    </div>

    <!-- 2. 商铺信息区（右上） -->
    <div class="info-block shop-info">
      <h3 class="block-title">铺位商铺信息</h3>

      <!-- 基础信息行 -->
      <div class="shop-basic-info">
        <el-form-item label="商铺类型">
          <el-select
            :model-value="formData.SHOP_TYPE"
            placeholder="请选择商铺类型"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('SHOP_TYPE', val)"
          >
            <el-option
              v-for="item in shopTypeOptions"
              :key="item.ID"
              :label="item.NAME"
              :value="item.ID"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="租赁面积" required>
          <el-input
            :model-value="formData.LEASE_AREA || ''"
            placeholder="请输入租赁面积"
            :disabled="!isEditing"
            @update:model-value="val => updateField('LEASE_AREA', val)"
          >
            <template #suffix>㎡</template>
          </el-input>
        </el-form-item>
      </div>

      <!-- 基础信息行 -->
      <div class="shop-basic-info">
        <el-form-item label="物业面积" required>
          <el-input
            :model-value="formData.PM_AREA || ''"
            placeholder="请输入物业面积"
            :disabled="!isEditing"
            @update:model-value="val => updateField('PM_AREA', val)"
          >
            <template #suffix>㎡</template>
          </el-input>
        </el-form-item>
      </div>

      <!-- 铺位信息和商铺信息并排布局 -->
      <div class="position-shop-container">
        <!-- 左侧：铺位信息 -->
        <div class="position-section">
          <div class="table-section">
            <div class="table-header">
              <span class="required-field">铺位信息</span>
              <el-button
                v-if="isEditing"
                size="small"
                type="primary"
                @click="openUnitDialog"
                >选择铺位</el-button
              >
            </div>
            <el-table
              :data="props.unitInfos"
              size="small"
              border
              max-height="200"
            >
              <el-table-column prop="CODE" label="铺位代码" width="100" />
              <el-table-column
                prop="NAME"
                label="铺位名称"
                min-width="120"
                show-overflow-tooltip
              />
              <el-table-column prop="USE_AREA" label="使用面积" width="100" />
              <el-table-column
                v-if="isEditing"
                label="操作"
                width="80"
                align="center"
              >
                <template #default="scope">
                  <el-button
                    size="small"
                    type="danger"
                    link
                    @click="removeUnitInfo(scope.$index)"
                    >删除</el-button
                  >
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>

        <!-- 右侧：商铺信息 -->
        <div class="shop-section">
          <div class="table-section">
            <div class="table-header">
              <span class="required-field">商铺信息</span>
              <el-button
                v-if="isEditing"
                size="small"
                type="primary"
                @click="addShopInfo"
                >新增</el-button
              >
            </div>
            <el-table :data="shopInfoList" size="small" border max-height="200">
              <el-table-column label="商铺代码" min-width="120">
                <template #default="{ row }">
                  <el-input
                    v-if="isEditing"
                    v-model="row.SHOP_CODE"
                    size="small"
                    placeholder="商铺代码"
                  />
                  <span v-else>{{ row.SHOP_CODE }}</span>
                </template>
              </el-table-column>
              <el-table-column label="商铺名称" min-width="140">
                <template #default="{ row }">
                  <el-input
                    v-if="isEditing"
                    v-model="row.SHOP_NAME"
                    size="small"
                    placeholder="商铺名称"
                  />
                  <span v-else>{{ row.SHOP_NAME }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="SHOP_AREA" label="面积" width="80" />
              <el-table-column
                v-if="isEditing"
                label="操作"
                width="80"
                align="center"
              >
                <template #default="{ $index }">
                  <el-button
                    size="small"
                    type="danger"
                    link
                    @click="removeShopInfo($index)"
                    >删除</el-button
                  >
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
      </div>
    </div>

    <!-- 3. 租期信息区（左中） -->
    <div class="info-block lease-period">
      <h3 class="block-title">租期信息</h3>
      <div class="form-grid-2col">
        <el-form-item label="租赁期起" required>
          <el-date-picker
            :model-value="formData.CONT_START"
            type="date"
            placeholder="选择开始日期"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('CONT_START', val)"
          />
        </el-form-item>

        <el-form-item label="租赁期止" required>
          <el-date-picker
            :model-value="formData.CONT_END"
            type="date"
            placeholder="选择结束日期"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('CONT_END', val)"
          />
        </el-form-item>

        <el-form-item label="装修期起">
          <el-date-picker
            :model-value="formData.RENOVATION_PERIOD_START"
            type="date"
            placeholder="选择装修开始日期"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="
              val => updateField('RENOVATION_PERIOD_START', val)
            "
          />
        </el-form-item>

        <el-form-item label="装修期止">
          <el-date-picker
            :model-value="formData.RENOVATION_PERIOD_END"
            type="date"
            placeholder="选择装修结束日期"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="
              val => updateField('RENOVATION_PERIOD_END', val)
            "
          />
        </el-form-item>

        <el-form-item label="开业日期">
          <el-date-picker
            :model-value="formData.OPENING_DATE"
            type="date"
            placeholder="选择开业日期"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('OPENING_DATE', val)"
          />
        </el-form-item>

        <el-form-item label="交付日">
          <el-date-picker
            :model-value="formData.DELIVERY_DATE"
            type="date"
            placeholder="选择交付日期"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('DELIVERY_DATE', val)"
          />
        </el-form-item>
      </div>
    </div>

    <!-- 4. 免租信息区（右中） -->
    <div class="info-block free-rent">
      <h3 class="block-title">免租信息</h3>
      <div class="shop-basic-info">
        <el-form-item label="免租类型">
          <el-select
            :model-value="formData.FREE_RENT_TYPE"
            placeholder="请输入免租类型"
            :disabled="!isEditing"
            style="width: 100%"
            @update:model-value="val => updateField('FREE_RENT_TYPE', val)"
          >
            <el-option label="减免租金" value="0" />
            <el-option label="分摊租金" value="1" />
          </el-select>
        </el-form-item>
      </div>

      <!-- 免租时间段：占满整行 -->
      <div class="table-section full-width">
        <div class="table-header">
          <span>免租时间段</span>
          <el-button
            v-if="isEditing"
            size="small"
            type="primary"
            @click="addFreeRentPeriod"
            >新增</el-button
          >
        </div>
        <el-table
          :data="freeRentPeriods"
          size="small"
          border
          style="width: 100%"
        >
          <el-table-column prop="startDate" label="免租开始" min-width="140">
            <template #default="{ row }">
              <el-date-picker
                v-model="row.startDate"
                type="date"
                size="small"
                :disabled="!isEditing"
                style="width: 100%"
              />
            </template>
          </el-table-column>
          <el-table-column prop="endDate" label="免租结束" min-width="140">
            <template #default="{ row }">
              <el-date-picker
                v-model="row.endDate"
                type="date"
                size="small"
                :disabled="!isEditing"
                style="width: 100%"
              />
            </template>
          </el-table-column>
          <el-table-column
            v-if="isEditing"
            label="操作"
            width="60"
            align="center"
          >
            <template #default="{ $index }">
              <el-button
                size="small"
                type="danger"
                link
                @click="removeFreeRentPeriod($index)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 5. 品牌业态区（左下） -->
    <div class="info-block brand-business">
      <h3 class="block-title">品牌业态</h3>
      <div class="double-tables">
        <!-- 品牌表格 -->
        <div class="table-section">
          <div class="table-header">
            <el-button
              v-if="isEditing"
              size="small"
              type="primary"
              @click="openBrandDialog"
              >选择品牌</el-button
            >
          </div>
          <el-table :data="props.brands" size="small" border>
            <el-table-column prop="BRAND" label="品牌ID" width="80" />
            <el-table-column
              prop="BRAND_NAME"
              label="品牌名称"
              show-overflow-tooltip
            />
            <el-table-column
              prop="BJ_MAIN"
              label="主营"
              width="80"
              align="center"
            >
              <template #default="{ row }">
                <span>{{ row.BJ_MAIN === 1 ? "主营" : "" }}</span>
              </template>
            </el-table-column>
            <el-table-column
              v-if="isEditing"
              label="操作"
              width="80"
              align="center"
            >
              <template #default="{ $index }">
                <el-button
                  size="small"
                  type="danger"
                  link
                  @click="removeBrand($index)"
                  >删除</el-button
                >
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 业态表格 -->
        <div class="table-section">
          <div class="table-header">
            <el-button
              v-if="isEditing"
              size="small"
              type="primary"
              @click="openFormatDialog"
              >选择业态</el-button
            >
          </div>
          <el-table :data="props.businessTypes" size="small" border>
            <el-table-column prop="CATEGORY" label="业态编码" width="90" />
            <el-table-column
              prop="CATEGROY_NAME"
              label="业态名称"
              show-overflow-tooltip
            />
            <el-table-column
              v-if="isEditing"
              label="操作"
              width="80"
              align="center"
            >
              <template #default="{ $index }">
                <el-button
                  size="small"
                  type="danger"
                  link
                  @click="removeBusiness($index)"
                  >删除</el-button
                >
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <!-- 6. 其他信息区（右下） -->
    <div class="info-block finance-info">
      <h3 class="block-title">其他信息</h3>
      <div class="finance-controls">
        <!-- 税率和销售口径：按一行两个的布局 -->
        <div class="finance-top-row">
          <el-form-item label="税率">
            <el-input
              :model-value="formData.OUTPUT_TAX"
              placeholder="请输入税率"
              :disabled="!isEditing"
              @update:model-value="val => updateField('OUTPUT_TAX', val)"
            >
              <template #suffix>%</template>
            </el-input>
          </el-form-item>
          <el-form-item label="销售口径">
            <el-select
              :model-value="formData.SALE_CALIBER"
              placeholder="请选择销售口径"
              :disabled="!isEditing"
              style="width: 100%"
              @update:model-value="val => updateField('SALE_CALIBER', val)"
            >
              <el-option
                v-for="item in saleCaliberOptions"
                :key="item.ID"
                :label="item.NAME"
                :value="item.ID"
              />
            </el-select>
          </el-form-item>
        </div>

        <div class="switch-controls">
          <!-- <div class="shop-basic-info"> -->
          <el-form-item label="统一收银">
            <el-switch
              :model-value="formData.UNIFIED_CASHIER"
              :disabled="!isEditing"
              @update:model-value="val => updateField('UNIFIED_CASHIER', val)"
            />
          </el-form-item>

          <!-- <el-form-item label="返款日">
            <el-input
              :model-value="formData.REFUND_DAY"
              @update:model-value="(val) => updateField('REFUND_DAY', val)"
              placeholder="返款日"
              :disabled="!isEditing"
            />
          </el-form-item> -->
          <el-form-item label="返款日">
            <el-input
              :model-value="formData.REFUND_DAY"
              placeholder="返款日"
              :disabled="!isEditing"
              @update:model-value="val => updateField('REFUND_DAY', val)"
            />
          </el-form-item>

          <el-form-item label="月末">
            <el-switch
              :model-value="formData.MONTH_END_SWITCH"
              :disabled="!isEditing"
              @update:model-value="val => updateField('MONTH_END_SWITCH', val)"
            />
          </el-form-item>
        </div>

        <div class="action-buttons">
          <el-button size="small" type="primary" @click="showMerchantQrCode"
            >商户二维码</el-button
          >
          <el-button size="small" type="success" @click="showShopSalesCode"
            >商品销售码</el-button
          >
        </div>
      </div>
    </div>
  </div>

  <!-- 铺位选择对话框 -->
  <el-dialog
    v-model="shopDialogVisible"
    title="铺位信息管理"
    width="800px"
    :close-on-click-modal="false"
  >
    <div class="dialog-search">
      <el-form :inline="true" size="small">
        <el-form-item label="铺位代码">
          <el-input
            v-model="shopSearch.code"
            placeholder="请输入铺位代码"
            clearable
            style="width: 150px"
            @keyup.enter="searchShops"
          />
        </el-form-item>
        <el-form-item label="铺位名称">
          <el-input
            v-model="shopSearch.name"
            placeholder="请输入铺位名称"
            clearable
            style="width: 150px"
            @keyup.enter="searchShops"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchShops">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table
      :data="shopList"
      stripe
      highlight-current-row
      style="width: 100%"
      max-height="400"
      size="small"
      row-key="ID"
      @selection-change="handleShopSelection"
    >
      <el-table-column type="selection" width="55" />
      <el-table-column prop="CODE" label="铺位代码" width="100" />
      <el-table-column
        prop="NAME"
        label="铺位名称"
        min-width="120"
        show-overflow-tooltip
      />
      <el-table-column prop="LEVELS" label="楼层" width="80" />
      <el-table-column prop="RENTAL_AREA" label="租赁面积" width="100" />
      <el-table-column prop="USE_AREA" label="使用面积" width="100" />
      <el-table-column prop="STATUS" label="状态" width="80">
        <template #default="scope">
          <span>{{ getShopStatusText(scope.row.STATUS) }}</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="dialog-pagination">
      <el-pagination
        v-model:current-page="shopPagination.currentPage"
        v-model:page-size="shopPagination.pageSize"
        :page-sizes="[10, 20, 50]"
        :total="shopPagination.total"
        layout="total, sizes, prev, pager, next"
        size="small"
        @size-change="handleShopSizeChange"
        @current-change="handleShopCurrentChange"
      />
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="shopDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmShopSelect">确定</el-button>
      </span>
    </template>
  </el-dialog>

  <!-- 品牌选择对话框 -->
  <el-dialog
    v-model="brandDialogVisible"
    title="品牌管理"
    width="800px"
    :close-on-click-modal="false"
  >
    <div class="dialog-search">
      <el-form :inline="true" size="small">
        <el-form-item label="品牌名称">
          <el-input
            v-model="brandSearch.keyword"
            placeholder="请输入品牌名称"
            clearable
            style="width: 200px"
            @keyup.enter="searchBrands"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchBrands">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table
      :data="brandList"
      stripe
      highlight-current-row
      style="width: 100%"
      max-height="400"
      size="small"
      @current-change="handleBrandSelect"
    >
      <el-table-column prop="ID" label="品牌ID" width="100" />
      <el-table-column
        prop="NAME"
        label="品牌名称"
        min-width="150"
        show-overflow-tooltip
      />
      <el-table-column
        prop="ABBREVIATION"
        label="简称"
        width="100"
        show-overflow-tooltip
      />
      <el-table-column prop="CONTACT_NAME" label="联系人" width="100" />
      <el-table-column prop="PHONE_NUMBER" label="联系电话" width="120" />
    </el-table>

    <div class="dialog-pagination">
      <el-pagination
        v-model:current-page="brandPagination.currentPage"
        v-model:page-size="brandPagination.pageSize"
        :page-sizes="[10, 20, 50]"
        :total="brandPagination.total"
        layout="total, sizes, prev, pager, next"
        size="small"
        @size-change="handleBrandSizeChange"
        @current-change="handleBrandCurrentChange"
      />
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="brandDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :disabled="!selectedBrand"
          @click="confirmBrandSelect"
          >确定</el-button
        >
      </span>
    </template>
  </el-dialog>

  <!-- 业态选择对话框 -->
  <el-dialog
    v-model="formatDialogVisible"
    title="业态管理"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="dialog-search">
      <el-form :inline="true" size="small">
        <el-form-item label="业态名称">
          <el-input
            v-model="formatSearch.keyword"
            placeholder="请输入业态名称"
            clearable
            style="width: 200px"
            @keyup.enter="searchFormats"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchFormats">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 树形结构展示 -->
    <el-tree
      ref="formatTreeRef"
      :data="formatList"
      show-checkbox
      node-key="ID"
      :props="{ children: 'children', label: 'Name' }"
      :default-expand-all="false"
      style="max-height: 400px; overflow-y: auto"
    >
      <template #default="{ data }">
        <span class="tree-node-content">
          <span>{{ data.Name }}</span>
          <span style="margin-left: 8px; font-size: 14px; color: #999"
            >({{ data.Code }})</span
          >
        </span>
      </template>
    </el-tree>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="formatDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmFormatTreeSelect"
          >确定</el-button
        >
      </span>
    </template>
  </el-dialog>

  <!-- 商户二维码对话框 -->
  <el-dialog
    v-model="qrCodeDialogVisible"
    title="商户二维码"
    width="400px"
    :close-on-click-modal="false"
  >
    <div class="dialog-content" style="padding: 20px; text-align: center">
      <div v-if="qrCodeText">
        <ReQrcode :text="qrCodeText" :width="200" />
        <div style="margin-top: 16px; font-size: 14px; color: #666">
          商户二维码
        </div>
        <div
          style="
            margin-top: 8px;
            font-size: 12px;
            color: #999;
            word-break: break-all;
          "
        >
          {{ qrCodeText }}
        </div>
      </div>
      <div v-else style="padding: 40px; color: #999">
        暂无商铺信息，无法生成二维码
      </div>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="qrCodeDialogVisible = false">关闭</el-button>
      </span>
    </template>
  </el-dialog>

  <!-- 人员查询对话框 -->
  <el-dialog
    v-model="personDialogVisible"
    :title="personDialogTitle"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="dialog-search">
      <el-form :inline="true" size="small">
        <el-form-item label="人员代码">
          <el-input
            v-model="personSearch.code"
            placeholder="请输入人员代码"
            clearable
            style="width: 150px"
            @keyup.enter="searchPersons"
          />
        </el-form-item>
        <el-form-item label="人员名称">
          <el-input
            v-model="personSearch.name"
            placeholder="请输入人员名称"
            clearable
            style="width: 150px"
            @keyup.enter="searchPersons"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchPersons">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table
      :data="personList"
      stripe
      highlight-current-row
      style="width: 100%"
      max-height="400"
      size="small"
      @current-change="handlePersonSelect"
    >
      <el-table-column prop="CODE" label="人员代码" width="120" />
      <el-table-column
        prop="FULLNAME"
        label="人员名称"
        min-width="150"
        show-overflow-tooltip
      />
    </el-table>

    <div class="dialog-pagination">
      <el-pagination
        v-model:current-page="personPagination.currentPage"
        v-model:page-size="personPagination.pageSize"
        :page-sizes="[10, 20, 50]"
        :total="personPagination.total"
        layout="total, sizes, prev, pager, next"
        size="small"
        @size-change="handlePersonSizeChange"
        @current-change="handlePersonCurrentChange"
      />
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="personDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :disabled="!selectedPerson"
          @click="confirmPersonSelect"
          >确定</el-button
        >
      </span>
    </template>
  </el-dialog>

  <!-- 商品销售码对话框 -->
  <el-dialog
    v-model="salesCodeDialogVisible"
    title="商品销售码"
    width="800px"
    :close-on-click-modal="false"
  >
    <el-table
      :data="props.skuList"
      size="small"
      border
      style="width: 100%"
      max-height="400"
    >
      <el-table-column prop="SKU_CODE" label="销售码" width="120" />
      <el-table-column
        prop="SKU_NAME"
        label="销售码名称"
        min-width="200"
        show-overflow-tooltip
      />
      <el-table-column prop="RP" label="零售价" width="100">
        <template #default="{ row }">
          <span>{{ row.RP || "-" }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="SETTLEMENT_RATE" label="扣率" width="80">
        <template #default="{ row }">
          <span>{{ row.SETTLEMENT_RATE || "-" }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="STATUS_NAME" label="状态" width="80">
        <template #default="{ row }">
          <span>{{ row.STATUS_NAME || "-" }}</span>
        </template>
      </el-table-column>
    </el-table>

    <div
      v-if="!props.skuList || props.skuList.length === 0"
      style="padding: 40px; color: #999; text-align: center"
    >
      暂无商品销售码数据
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="salesCodeDialogVisible = false">关闭</el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { Search } from "@element-plus/icons-vue";
import axios from "axios";
import { appConfig } from "@/config/appConfig";
import {
  ASSET_API_BASE_URL,
  MAIN_API_BASE_URL,
  DEFAULT_AXIOS_CONFIG
} from "@/config/api";
import ReQrcode from "@/components/ReQrcode";

const props = defineProps({
  formData: {
    type: Object,
    default: () => ({})
  },
  projectOptions: {
    type: Array,
    default: () => []
  },
  deptOptions: {
    type: Array,
    default: () => []
  },
  shopTypeOptions: {
    type: Array,
    default: () => []
  },
  saleCaliberOptions: {
    type: Array,
    default: () => []
  },
  freeRentPeriods: {
    type: Array,
    default: () => []
  },
  shopInfoList: {
    type: Array,
    default: () => []
  },
  brands: {
    type: Array,
    default: () => []
  },
  businessTypes: {
    type: Array,
    default: () => []
  },
  unitInfos: {
    type: Array,
    default: () => []
  },
  skuList: {
    type: Array,
    default: () => []
  },
  isEditing: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits([
  "update-field",
  "project-change",
  "add-period",
  "remove-period",
  "update-periods",
  "add-brand",
  "remove-brand",
  "add-business",
  "remove-business",
  "remove-unit-info",
  "show-sales-code"
]);

// 本地数据
const shopPositions = ref([]);
const shopInfoList = ref(props.shopInfoList); // 使用props传入的商铺信息列表

// 铺位选择相关数据
const shopDialogVisible = ref(false);
const shopList = ref([]);
const selectedShops = ref([]);
const shopSearch = ref({
  code: "",
  name: ""
});
const shopPagination = ref({
  currentPage: 1,
  pageSize: 20,
  total: 0
});

// 品牌选择相关数据
const brandDialogVisible = ref(false);
const brandList = ref([]);
const selectedBrand = ref(null);
const brandSearch = ref({
  keyword: ""
});
const brandPagination = ref({
  currentPage: 1,
  pageSize: 20,
  total: 0
});

// 业态选择相关数据
const formatDialogVisible = ref(false);
const formatList = ref([]);
const selectedFormat = ref(null);
const formatSearch = ref({
  keyword: ""
});
const formatTreeRef = ref(null);

// 人员查询相关数据
const personDialogVisible = ref(false);
const personDialogTitle = ref("");
const personList = ref([]);
const selectedPerson = ref(null);
const currentPersonField = ref("");
const personSearch = ref({
  code: "",
  name: ""
});
const personPagination = ref({
  currentPage: 1,
  pageSize: 20,
  total: 0
});

// 商户二维码和商品销售码相关
const qrCodeDialogVisible = ref(false);
const salesCodeDialogVisible = ref(false);
const qrCodeText = ref("");
// 方法
const updateField = (field, value) => {
  emit("update-field", field, value);
};

const addFreeRentPeriod = () => {
  emit("add-period");
};

const removeFreeRentPeriod = index => {
  emit("remove-period", index);
};

const addShopPosition = () => {
  shopPositions.value.push({ position: "", area: "" });
};

const removeShopPosition = index => {
  shopPositions.value.splice(index, 1);

  // 删除铺位后更新商铺信息
  if (shopInfoList.value.length > 0) {
    const totalArea = shopPositions.value.reduce(
      (sum, unit) => sum + parseFloat(unit.USE_AREA || 0),
      0
    );
    shopInfoList.value[0].SHOP_AREA = totalArea;

    // 更新租赁面积和物业面积
    updateField("LEASE_AREA", totalArea.toFixed(2));
    updateField("PM_AREA", totalArea.toFixed(2));
  }
};

const removeUnitInfo = index => {
  emit("remove-unit-info", index);
};

// 商铺信息管理方法
const addShopInfo = () => {
  shopInfoList.value.push({
    SHOP_CODE: "",
    SHOP_NAME: "",
    SHOP_AREA: 0
  });
};

const removeShopInfo = index => {
  shopInfoList.value.splice(index, 1);
};

const removeBrand = index => {
  emit("remove-brand", index);
};

const removeBusiness = index => {
  emit("remove-business", index);
};

const showMerchantQrCode = () => {
  // 生成商户二维码
  if (props.shopInfoList && props.shopInfoList.length > 0) {
    const shopId =
      props.shopInfoList[0].SHOPID ||
      props.shopInfoList[0].SHOP_ID ||
      props.shopInfoList[0].SHOP_CODE;
    if (shopId) {
      qrCodeText.value = `/WorkChatEmployeeApply/Index?sid=${shopId}`;
      qrCodeDialogVisible.value = true;
    } else {
      ElMessage.warning("暂无商铺信息，无法生成二维码");
    }
  } else {
    ElMessage.warning("请先添加商铺信息");
  }
};

const showShopSalesCode = () => {
  // 显示商品销售码
  if (!props.formData.CONT_NO) {
    ElMessage.warning("请先选择合同记录");
    return;
  }

  // 从props中获取商品销售码数据或者发送事件给父组件
  emit("show-sales-code");
  salesCodeDialogVisible.value = true;
};

// 人员查询相关方法
const openPersonDialog = (field, title) => {
  currentPersonField.value = field;
  personDialogTitle.value = `选择${title}`;
  selectedPerson.value = null;
  personSearch.value = { code: "", name: "" };
  personPagination.value.currentPage = 1;
  personDialogVisible.value = true;
  searchPersons();
};

const searchPersons = async () => {
  try {
    // 构建查询条件 - 根据人员类型添加TYPE字段
    const condition = {
      CODE: personSearch.value.code || "",
      FULLNAME: personSearch.value.name || ""
    };

    // 根据不同人员类型添加TYPE条件
    if (currentPersonField.value === "PUR_PERN") {
      condition.TYPE = 5; // 招商人员类型为5
    } else if (currentPersonField.value === "INPUT_PERN") {
      condition.TYPE = 4; // 合同员类型为4
    }

    console.log("🔍 查询人员信息:", condition);

    // 使用正确的API地址：bh-security
    const response = await axios.get(
      `http://192.168.0.135:4555/bh-security/api/User/FindUserByCondition`,
      {
        headers: {
          accept: "*/*",
          "accept-language": "zh-CN,zh;q=0.9"
        },
        params: {
          page: personPagination.value.currentPage,
          rows: personPagination.value.pageSize,
          condition: JSON.stringify(condition)
        }
      }
    );

    console.log("👤 人员查询响应:", response.data);

    if (response.data && response.data.Success) {
      const userData = JSON.parse(response.data.Data1 || "[]");
      personList.value = userData;
      personPagination.value.total = parseInt(response.data.Data2 || "0");

      console.log(`✅ 获取到 ${personList.value.length} 条人员数据`);
    } else {
      console.error("❌ 人员查询失败:", response.data);
      ElMessage.error("人员查询失败");
      personList.value = [];
      personPagination.value.total = 0;
    }
  } catch (error) {
    console.error("❌ 人员查询异常:", error);

    // 检测是否为CORS错误并尝试重试
    if (error.message.includes("CORS") || error.name === "TypeError") {
      console.log("🔄 检测到CORS错误，尝试简化请求...");
      try {
        const condition = {
          CODE: personSearch.value.code || "",
          FULLNAME: personSearch.value.name || ""
        };

        console.log("🔄 重试简化请求: GET");
        const url = `http://192.168.0.135:4555/bh-security/api/User/FindUserByCondition?page=${personPagination.value.currentPage}&rows=${personPagination.value.pageSize}&condition=${encodeURIComponent(JSON.stringify(condition))}`;

        const retryResponse = await fetch(url, {
          method: "GET",
          mode: "cors"
        });

        if (!retryResponse.ok) {
          throw new Error(
            `HTTP ${retryResponse.status}: ${retryResponse.statusText}`
          );
        }

        const retryData = await retryResponse.json();
        console.log("👤 重试人员查询响应:", retryData);

        if (retryData && retryData.Success) {
          const userData = JSON.parse(retryData.Data1 || "[]");
          personList.value = userData;
          personPagination.value.total = parseInt(retryData.Data2 || "0");
          console.log(
            `✅ 重试成功，获取到 ${personList.value.length} 条人员数据`
          );
        } else {
          throw new Error("重试请求也失败了");
        }
      } catch (retryError) {
        console.error("❌ 重试也失败:", retryError);
        ElMessage.error("人员查询失败，请检查网络连接");
        personList.value = [];
        personPagination.value.total = 0;
      }
    } else {
      ElMessage.error("人员查询失败");
      personList.value = [];
      personPagination.value.total = 0;
    }
  }
};

const handlePersonSelect = row => {
  selectedPerson.value = row;
};

const handlePersonSizeChange = size => {
  personPagination.value.pageSize = size;
  personPagination.value.currentPage = 1;
  searchPersons();
};

const handlePersonCurrentChange = page => {
  personPagination.value.currentPage = page;
  searchPersons();
};

const confirmPersonSelect = () => {
  if (!selectedPerson.value) {
    ElMessage.warning("请选择一个人员");
    return;
  }

  // 根据字段类型更新不同的数据
  if (currentPersonField.value === "PUR_PERN") {
    // 招商人员
    updateField("PUR_PERN", selectedPerson.value.ID);
    updateField("PUR_PERN_NAME", selectedPerson.value.FULLNAME);
    console.log("✅ 选择招商人员:", selectedPerson.value);
  } else if (currentPersonField.value === "INPUT_PERN") {
    // 合同员
    updateField("INPUT_PERN", selectedPerson.value.FULLNAME);
    updateField("INPUT_PERN_ID", selectedPerson.value.ID); // 如果需要保存ID的话
    console.log("✅ 选择合同员:", selectedPerson.value);
  }

  personDialogVisible.value = false;
};

// 铺位选择相关方法
const openUnitDialog = () => {
  selectedShops.value = [];
  shopDialogVisible.value = true;
  searchShops();
};

const searchShops = async () => {
  try {
    // 使用导入的API配置

    // 构建查询条件
    const condition = {
      TYPE: "-3,-4",
      ACCOUNT_METH1: "4",
      ACCOUNT_METH2: "5",
      PROJECT_ID: props.formData.CHANNEL_ID || 1,
      SUPPLIER_CODE: props.formData.SUPPLIER_CODE || "",
      USER_ID: "2",
      CONT_NO: "",
      CONT_START: props.formData.CONT_START || "",
      CONT_END: props.formData.CONT_END || "",
      // 搜索条件
      CODE: shopSearch.value.code || "",
      NAME: shopSearch.value.name || ""
    };

    const response = await axios.get(
      `${ASSET_API_BASE_URL}/Unit/GetUnitByCondition`,
      {
        params: {
          page: shopPagination.value.currentPage,
          rows: shopPagination.value.pageSize,
          condition: JSON.stringify(condition)
        },
        headers: DEFAULT_AXIOS_CONFIG.headers
      }
    );

    // 处理响应数据
    let responseData;
    if (typeof response.data === "string") {
      try {
        responseData = JSON.parse(response.data);
      } catch (parseError) {
        responseData = null;
      }
    } else {
      responseData = response.data;
    }

    if (responseData && responseData.Success) {
      const shopData = JSON.parse(responseData.Data1);
      shopList.value = shopData.Lmain || [];
      shopPagination.value.total = parseInt(responseData.Data2) || 0;
    } else {
      shopList.value = [];
      shopPagination.value.total = 0;
      ElMessage.warning("未查询到铺位数据");
    }
  } catch (error) {
    console.error("查询铺位失败:", error);
    ElMessage.error("查询铺位失败: " + error.message);
    shopList.value = [];
    shopPagination.value.total = 0;
  }
};

const handleShopSelection = selection => {
  selectedShops.value = selection;
};

const handleShopSizeChange = val => {
  shopPagination.value.pageSize = val;
  shopPagination.value.currentPage = 1;
  searchShops();
};

const handleShopCurrentChange = val => {
  shopPagination.value.currentPage = val;
  searchShops();
};

const confirmShopSelect = () => {
  if (selectedShops.value.length === 0) {
    ElMessage.warning("请选择铺位");
    return;
  }

  // 添加选中的铺位到铺位列表中，避免重复添加
  selectedShops.value.forEach(shop => {
    const exists = shopPositions.value.some(item => item.CODE === shop.CODE);
    if (!exists) {
      shopPositions.value.push({
        CODE: shop.CODE,
        NAME: shop.NAME,
        USE_AREA: parseFloat(shop.USE_AREA || 0),
        UNIT_ID: shop.UNIT_ID || shop.ID || "1",
        BELONGARCH: shop.BELONGARCH || shop.BELONGS_TO || "1"
      });
    }
  });

  // 自动更新租赁面积
  if (shopPositions.value.length > 0) {
    const totalArea = shopPositions.value.reduce(
      (sum, unit) => sum + parseFloat(unit.USE_AREA || 0),
      0
    );
    updateField("LEASE_AREA", totalArea.toFixed(2));
    updateField("PM_AREA", totalArea.toFixed(2));
  }

  // 自动生成或更新商铺信息记录
  if (shopInfoList.value.length === 0) {
    // 如果没有商铺信息记录，创建一条
    shopInfoList.value.push({
      SHOP_CODE: selectedShops.value[0]?.CODE || "",
      SHOP_NAME: selectedShops.value[0]?.NAME || "",
      SHOP_AREA: shopPositions.value.reduce(
        (sum, unit) => sum + parseFloat(unit.USE_AREA || 0),
        0
      )
    });
  } else {
    // 如果已有商铺信息记录，更新第一条记录
    const totalArea = shopPositions.value.reduce(
      (sum, unit) => sum + parseFloat(unit.USE_AREA || 0),
      0
    );
    shopInfoList.value[0].SHOP_AREA = totalArea;

    // 如果商铺代码为空，使用第一个铺位的代码
    if (!shopInfoList.value[0].SHOP_CODE && selectedShops.value.length > 0) {
      shopInfoList.value[0].SHOP_CODE = selectedShops.value[0].CODE;
    }

    // 如果商铺名称为空，使用第一个铺位的名称
    if (!shopInfoList.value[0].SHOP_NAME && selectedShops.value.length > 0) {
      shopInfoList.value[0].SHOP_NAME = selectedShops.value[0].NAME;
    }
  }

  shopDialogVisible.value = false;
  ElMessage.success(
    `已添加 ${selectedShops.value.length} 个铺位，商铺信息已自动更新`
  );
};

const getShopStatusText = status => {
  const statusMap = {
    0: "未租",
    1: "已租",
    2: "停用"
  };
  return statusMap[status] || "未知";
};

// 品牌选择相关方法
const openBrandDialog = () => {
  selectedBrand.value = null;
  brandDialogVisible.value = true;
  searchBrands();
};

const searchBrands = async () => {
  try {
    const response = await axios.get(
      `${MAIN_API_BASE_URL}/Brand/FindWithPager`,
      {
        params: {
          page: brandPagination.value.currentPage,
          rows: brandPagination.value.pageSize,
          keyword: brandSearch.value.keyword || ""
        },
        headers: DEFAULT_AXIOS_CONFIG.headers
      }
    );

    // 处理响应数据
    let responseData;
    if (typeof response.data === "string") {
      try {
        responseData = JSON.parse(response.data);
      } catch (parseError) {
        responseData = null;
      }
    } else {
      responseData = response.data;
    }

    if (responseData && responseData.Success) {
      const brandData = JSON.parse(responseData.Data1 || responseData.Data);
      brandList.value = brandData.dt || brandData;
      brandPagination.value.total = brandData.total || brandList.value.length;
    } else if (
      responseData &&
      responseData.rows &&
      Array.isArray(responseData.rows)
    ) {
      brandList.value = responseData.rows;
      brandPagination.value.total = responseData.total || 0;
    } else {
      brandList.value = [];
      brandPagination.value.total = 0;
      ElMessage.warning("未查询到品牌数据");
    }
  } catch (error) {
    console.error("查询品牌失败:", error);
    ElMessage.error("查询品牌失败: " + error.message);
    brandList.value = [];
    brandPagination.value.total = 0;
  }
};

const handleBrandSelect = brand => {
  selectedBrand.value = brand;
};

const handleBrandSizeChange = val => {
  brandPagination.value.pageSize = val;
  brandPagination.value.currentPage = 1;
  searchBrands();
};

const handleBrandCurrentChange = val => {
  brandPagination.value.currentPage = val;
  searchBrands();
};

const confirmBrandSelect = () => {
  if (!selectedBrand.value) {
    ElMessage.warning("请选择品牌");
    return;
  }

  const exists = props.brands.some(
    item => item.BRAND === selectedBrand.value.ID
  );
  if (!exists) {
    emit("add-brand", {
      BRAND: selectedBrand.value.ID,
      BRAND_NAME: selectedBrand.value.NAME,
      BJ_MAIN: props.brands.length === 0 ? 1 : 0
    });
  } else {
    ElMessage.warning("该品牌已存在");
  }

  selectedBrand.value = null;
  brandDialogVisible.value = false;
};

// 业态选择相关方法
const openFormatDialog = () => {
  selectedFormat.value = null;
  formatDialogVisible.value = true;
  searchFormats();
};

const searchFormats = async () => {
  try {
    const response = await axios.get(`${ASSET_API_BASE_URL}/FormatDef/Get`, {
      headers: DEFAULT_AXIOS_CONFIG.headers
    });

    // 处理响应数据
    let responseData;
    if (typeof response.data === "string") {
      try {
        responseData = JSON.parse(response.data);
      } catch (parseError) {
        responseData = null;
      }
    } else {
      responseData = response.data;
    }

    if (Array.isArray(responseData)) {
      // 直接是数组格式，转换为树形结构
      formatList.value = buildTreeFromFlatData(responseData, "ID", "PID");
    } else if (responseData && responseData.Success) {
      const formatData = JSON.parse(responseData.Data1 || responseData.Data);
      const flatData = formatData.dt || formatData;
      formatList.value = buildTreeFromFlatData(flatData, "ID", "PID");
    } else {
      formatList.value = [];
      ElMessage.warning("未查询到业态数据");
    }
  } catch (error) {
    console.error("查询业态失败:", error);
    ElMessage.error("查询业态失败: " + error.message);
    formatList.value = [];
  }
};

const confirmFormatTreeSelect = () => {
  if (!formatTreeRef.value) {
    ElMessage.warning("请选择业态");
    return;
  }

  const selectedNodes = formatTreeRef.value.getCheckedNodes();
  if (selectedNodes.length === 0) {
    ElMessage.warning("请选择业态");
    return;
  }

  selectedNodes.forEach(format => {
    const exists = props.businessTypes.some(
      item => item.CATEGORY === format.Code
    );
    if (!exists) {
      emit("add-business", {
        CATEGORY: format.Code,
        CATEGROY_NAME: format.Name
      });
    }
  });

  formatDialogVisible.value = false;
  if (selectedNodes.length > 0) {
    ElMessage.success(`已添加 ${selectedNodes.length} 个业态`);
  }
};

// 构建树形结构的工具函数
const buildTreeFromFlatData = (flatData, idKey, pidKey) => {
  const tree = [];
  const map = {};

  // 首先建立映射关系
  flatData.forEach(item => {
    const mappedItem = {
      ...item,
      children: []
    };
    map[item[idKey]] = mappedItem;
  });

  // 构建树形结构
  flatData.forEach(item => {
    const mappedItem = map[item[idKey]];
    if (item[pidKey] && item[pidKey] !== -1 && map[item[pidKey]]) {
      map[item[pidKey]].children.push(mappedItem);
    } else {
      tree.push(mappedItem);
    }
  });

  return tree;
};

// 添加调试监听
watch(
  () => props.formData,
  newValue => {
    console.log("🔍 BasicInfo组件 formData变化:", {
      SUPPLIER_NAME: newValue.SUPPLIER_NAME,
      SIGN_COMPANY_NAME: newValue.SIGN_COMPANY_NAME,
      PUR_PERN: newValue.PUR_PERN,
      PUR_PERN_NAME: newValue.PUR_PERN_NAME,
      INPUT_PERN: newValue.INPUT_PERN,
      LEASE_AREA: newValue.LEASE_AREA,
      PM_AREA: newValue.PM_AREA
    });
  },
  { deep: true, immediate: true }
);
</script>

<style lang="scss" scoped>
.basic-info-grid {
  display: grid;
  grid-template-rows: auto auto auto;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  max-width: 100%;
  padding: 0;
  margin: 8px;
  overflow: hidden;
}

.info-block {
  box-sizing: border-box;
  max-width: 100%;
  padding: 8px;
  overflow: hidden;
  border: 1px solid #e0e0e0;
  border-radius: 4px;

  .block-title {
    padding-bottom: 4px;
    margin: 0 0 6px;
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: 13px;
    font-weight: 600;
    color: #333;
    white-space: nowrap;
    border-bottom: 1px solid #f0f0f0;
  }
}

.form-grid-2col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;

  .el-form-item {
    margin-bottom: 6px;

    :deep(.el-form-item__label) {
      width: 80px;
      font-size: 14px;
      font-weight: 500;
      color: #666;
    }
  }
}

// .shop-basic-info {
//   display: grid;
//   grid-template-columns: 1fr 1fr 1fr;
//   gap: 6px;
//   margin-bottom: 6px;

//   .el-form-item {
//     margin-bottom: 0;

//     :deep(.el-form-item__label) {
//       font-size: 14px;
//       color: #666;
//       font-weight: 500;
//     }
//   }
// }

.shop-basic-info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  max-width: 100%;
  margin-bottom: 6px;
  overflow: hidden;

  .el-form-item {
    min-width: 0;
    max-width: 100%;
    margin-bottom: 6px;

    :deep(.el-form-item__label) {
      flex-shrink: 0;
      width: 80px;
      min-width: 80px;
      font-size: 14px;
      font-weight: 500;
      color: #666;
    }

    :deep(.el-form-item__content) {
      flex: 1;
      min-width: 0;

      .el-input,
      .el-select,
      .el-date-editor {
        width: 100%;
        max-width: 100%;
      }
    }
  }
}

.shop-tables {
  .table-section {
    margin-bottom: 6px;
  }
}

.free-rent-type-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  margin-bottom: 6px;

  .el-form-item {
    margin-bottom: 0;

    :deep(.el-form-item__label) {
      width: 70px;
      font-size: 14px;
      font-weight: 500;
      color: #666;
    }
  }

  .placeholder-field {
    // 预留位置，暂时为空
  }
}

.full-width {
  width: 100%;

  :deep(.el-table) {
    width: 100% !important;
  }
}

.free-rent {
  .table-section.full-width {
    width: 100%;

    .el-table {
      width: 100% !important;
    }
  }
}

.double-tables {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  max-width: 100%;
  overflow: hidden;
}

.table-section {
  min-width: 0;
  overflow: hidden;

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 4px;

    span {
      font-size: 14px;
      font-weight: 500;
      color: #666;
    }
  }

  :deep(.el-table) {
    width: 100% !important;
    max-width: 100%;
    font-size: 14px;
    table-layout: fixed;

    .el-table__header {
      th {
        padding: 4px 8px;
        overflow: hidden;
        text-overflow: ellipsis;
        font-size: 14px;
        font-weight: 500;
        color: #666;
        white-space: nowrap;
        background: #f8f9fa;
      }
    }

    .el-table__body {
      td {
        padding: 4px 8px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}

.finance-controls {
  .el-form-item {
    margin-bottom: 6px;

    :deep(.el-form-item__label) {
      width: 70px;
      font-size: 14px;
      font-weight: 500;
      color: #666;
    }
  }

  .finance-top-row {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 6px;
    margin-bottom: 6px;

    .el-form-item {
      margin-bottom: 0;

      :deep(.el-form-item__label) {
        width: 70px;
        font-size: 14px;
        font-weight: 500;
        color: #666;
      }
    }
  }

  .switch-controls {
    display: grid;
    grid-template-columns: 1fr 1fr 1fr;
    gap: 6px;
    margin: 6px 0;
  }

  .action-buttons {
    display: flex;
    gap: 6px;
    margin-top: 8px;
  }
}

:deep(.el-checkbox-group) {
  .el-checkbox {
    margin-right: 8px;
    font-size: 14px;
  }
}

// 全局调整组件尺寸
:deep(.el-input) {
  .el-input__wrapper {
    min-height: 32px;
  }

  .el-input__inner {
    height: 26px;
    font-size: 14px;
    line-height: 26px;
  }
}

:deep(.el-select) {
  .el-input__wrapper {
    min-height: 28px;
  }

  .el-input__inner {
    height: 26px;
    font-size: 14px;
    line-height: 26px;
  }
}

:deep(.el-date-picker) {
  .el-input__wrapper {
    min-height: 28px;
  }

  .el-input__inner {
    height: 26px;
    font-size: 14px;
    line-height: 26px;
  }
}

:deep(.el-button) {
  height: 26px;
  padding: 4px 8px;
  font-size: 14px;
}

// 对话框样式
.dialog-search {
  padding: 16px;
  margin-bottom: 16px;
  background: #f8f9fa;
  border-radius: 4px;
}

.dialog-pagination {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}

.dialog-footer {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

// 树形结构相关样式
.tree-node-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

// 铺位商铺信息容器样式
.position-shop-container {
  display: flex;
  gap: 16px;
  max-width: 100%;
  margin-top: 16px;
  overflow: hidden;

  .position-section,
  .shop-section {
    flex: 1;
    min-width: 0; // 允许flex子项缩小
    max-width: 50%;

    .table-section {
      overflow: hidden;

      .table-header {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 8px;
        font-weight: 500;

        span {
          font-size: 14px;
          font-weight: 500;
          color: #666;
        }
      }
    }
  }
}

.required-field::before {
  margin-right: 4px;
  color: #f56c6c;
  content: "*";
}
</style>
