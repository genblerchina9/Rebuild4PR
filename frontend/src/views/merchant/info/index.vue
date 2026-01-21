<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入商户名称/编码/联系人"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['merchant:info:create']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['merchant:info:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="merchantList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="商户名称" align="center" prop="merchantName" />
      <el-table-column label="商户编码" align="center" prop="merchantCode" />
      <el-table-column label="商户类型" align="center" prop="merchantType">
        <template #default="scope">
          <dict-tag :options="merchantTypeOptions" :value="scope.row.merchantType"/>
        </template>
      </el-table-column>
      <el-table-column label="法定代表人" align="center" prop="legalPerson" />
      <el-table-column label="联系人" align="center" prop="contactPerson" />
      <el-table-column label="联系电话" align="center" prop="contactPhone" />
      <el-table-column label="商户状态" align="center" prop="merchantStatus">
        <template #default="scope">
          <dict-tag :options="merchantStatusOptions" :value="scope.row.merchantStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="statusOptions" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template #default="scope">
          <el-button
            type="text"
            icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['merchant:info:query']"
          >详情</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:info:update']"
          >修改</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['merchant:info:delete']"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.page"
      v-model:limit="queryParams.size"
      @pagination="getList"
    />

    <!-- 添加或修改商户对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="merchantRef" :model="form" :rules="rules" label-width="100px">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="基本信息" name="basic">
            <el-row>
              <el-col :span="12">
                <el-form-item label="商户名称" prop="merchantName">
                  <el-input v-model="form.merchantName" placeholder="请输入商户名称" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="商户编码" prop="merchantCode">
                  <el-input v-model="form.merchantCode" placeholder="请输入商户编码" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item label="商户类型" prop="merchantType">
                  <el-select v-model="form.merchantType" placeholder="请选择商户类型">
                    <el-option
                      v-for="dict in merchantTypeOptions"
                      :key="dict.value"
                      :label="dict.label"
                      :value="dict.value"
                    ></el-option>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="法定代表人" prop="legalPerson">
                  <el-input v-model="form.legalPerson" placeholder="请输入法定代表人" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item label="营业执照号" prop="businessLicense">
                  <el-input v-model="form.businessLicense" placeholder="请输入营业执照号" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="所属行业" prop="industryId">
                  <el-select v-model="form.industryId" placeholder="请选择所属行业">
                    <el-option
                      v-for="item in industryOptions"
                      :key="item.id"
                      :label="item.name"
                      :value="item.id"
                    ></el-option>
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item label="经营品牌" prop="brandId">
                  <el-select v-model="form.brandId" placeholder="请选择经营品牌" clearable>
                    <el-option
                      v-for="item in brandOptions"
                      :key="item.id"
                      :label="item.brandName"
                      :value="item.id"
                    ></el-option>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="注册资本" prop="registeredCapital">
                  <el-input-number v-model="form.registeredCapital" :min="0" :precision="2" controls-position="right" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item label="成立日期" prop="establishedDate">
                  <el-date-picker
                    v-model="form.establishedDate"
                    type="date"
                    placeholder="选择日期"
                    value-format="YYYY-MM-DD"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="信用等级" prop="creditRating">
                  <el-select v-model="form.creditRating" placeholder="请选择信用等级">
                    <el-option label="AAA" value="AAA"></el-option>
                    <el-option label="AA" value="AA"></el-option>
                    <el-option label="A" value="A"></el-option>
                    <el-option label="BBB" value="BBB"></el-option>
                    <el-option label="BB" value="BB"></el-option>
                    <el-option label="B" value="B"></el-option>
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item label="经营范围" prop="businessScope">
                  <el-input v-model="form.businessScope" type="textarea" :rows="2" placeholder="请输入经营范围" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
          <el-tab-pane label="联系信息" name="contact">
            <el-row>
              <el-col :span="12">
                <el-form-item label="联系人" prop="contactPerson">
                  <el-input v-model="form.contactPerson" placeholder="请输入联系人" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="联系电话" prop="contactPhone">
                  <el-input v-model="form.contactPhone" placeholder="请输入联系电话" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item label="联系邮箱" prop="contactEmail">
                  <el-input v-model="form.contactEmail" placeholder="请输入联系邮箱" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item label="注册地址" prop="registeredAddress">
                  <el-input v-model="form.registeredAddress" placeholder="请输入注册地址" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item label="办公地址" prop="officeAddress">
                  <el-input v-model="form.officeAddress" placeholder="请输入办公地址" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
          <el-tab-pane label="银行信息" name="bank">
            <el-row>
              <el-col :span="12">
                <el-form-item label="开户银行" prop="bankName">
                  <el-input v-model="form.bankName" placeholder="请输入开户银行" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="银行账号" prop="bankAccount">
                  <el-input v-model="form.bankAccount" placeholder="请输入银行账号" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item label="账户名称" prop="accountName">
                  <el-input v-model="form.accountName" placeholder="请输入账户名称" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="税号" prop="taxNumber">
                  <el-input v-model="form.taxNumber" placeholder="请输入税号" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
          <el-tab-pane label="其他信息" name="other">
            <el-row>
              <el-col :span="12">
                <el-form-item label="商户状态" prop="merchantStatus">
                  <el-select v-model="form.merchantStatus" placeholder="请选择商户状态">
                    <el-option
                      v-for="dict in merchantStatusOptions"
                      :key="dict.value"
                      :label="dict.label"
                      :value="dict.value"
                    ></el-option>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="显示排序" prop="sortOrder">
                  <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item label="合作历史" prop="cooperationHistory">
                  <el-input v-model="form.cooperationHistory" type="textarea" :rows="3" placeholder="请输入合作历史" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item label="备注" prop="remark">
                  <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="12">
                <el-form-item label="状态" prop="status">
                  <el-radio-group v-model="form.status">
                    <el-radio :value="1">启用</el-radio>
                    <el-radio :value="0">禁用</el-radio>
                  </el-radio-group>
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
        </el-tabs>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 商户详情对话框 -->
    <el-dialog title="商户详情" v-model="detailOpen" width="900px" append-to-body>
      <el-tabs v-model="detailActiveTab">
        <el-tab-pane label="基本信息" name="basic">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="商户名称">{{ form.merchantName }}</el-descriptions-item>
            <el-descriptions-item label="商户编码">{{ form.merchantCode }}</el-descriptions-item>
            <el-descriptions-item label="商户类型">
              <dict-tag :options="merchantTypeOptions" :value="form.merchantType"/>
            </el-descriptions-item>
            <el-descriptions-item label="法定代表人">{{ form.legalPerson }}</el-descriptions-item>
            <el-descriptions-item label="营业执照号">{{ form.businessLicense }}</el-descriptions-item>
            <el-descriptions-item label="所属行业">{{ form.industryName }}</el-descriptions-item>
            <el-descriptions-item label="经营品牌">{{ form.brandName }}</el-descriptions-item>
            <el-descriptions-item label="注册资本">{{ form.registeredCapital }}</el-descriptions-item>
            <el-descriptions-item label="成立日期">{{ form.establishedDate }}</el-descriptions-item>
            <el-descriptions-item label="信用等级">{{ form.creditRating }}</el-descriptions-item>
            <el-descriptions-item label="经营范围" :span="2">{{ form.businessScope }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane label="联系信息" name="contact">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="联系人">{{ form.contactPerson }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ form.contactPhone }}</el-descriptions-item>
            <el-descriptions-item label="联系邮箱" :span="2">{{ form.contactEmail }}</el-descriptions-item>
            <el-descriptions-item label="注册地址" :span="2">{{ form.registeredAddress }}</el-descriptions-item>
            <el-descriptions-item label="办公地址" :span="2">{{ form.officeAddress }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane label="银行信息" name="bank">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="开户银行">{{ form.bankName }}</el-descriptions-item>
            <el-descriptions-item label="银行账号">{{ form.bankAccount }}</el-descriptions-item>
            <el-descriptions-item label="账户名称">{{ form.accountName }}</el-descriptions-item>
            <el-descriptions-item label="税号">{{ form.taxNumber }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane label="其他信息" name="other">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="商户状态">
              <dict-tag :options="merchantStatusOptions" :value="form.merchantStatus"/>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <dict-tag :options="statusOptions" :value="form.status"/>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ parseTime(form.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ parseTime(form.updateTime) }}</el-descriptions-item>
            <el-descriptions-item label="合作历史" :span="2">{{ form.cooperationHistory }}</el-descriptions-item>
            <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantInfo">
import { getMerchantPage, getMerchantList, getMerchantById, createMerchant, updateMerchant, deleteMerchant, deleteMerchants, updateMerchantStatus, updateMerchantBusinessStatus } from "@/api/merchant/info";
import { getBrandList } from "@/api/merchant/brand";

const { proxy } = getCurrentInstance();

const merchantList = ref([]);
const open = ref(false);
const detailOpen = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");
const activeTab = ref("basic");
const detailActiveTab = ref("basic");

// 商户类型选项
const merchantTypeOptions = ref([
  { label: "公司", value: "COMPANY" },
  { label: "个人", value: "INDIVIDUAL" },
  { label: "加盟", value: "FRANCHISE" }
]);

// 商户状态选项
const merchantStatusOptions = ref([
  { label: "潜在", value: "POTENTIAL" },
  { label: "意向", value: "INTENTION" },
  { label: "签约", value: "SIGNED" }
]);

// 状态选项
const statusOptions = ref([
  { label: "启用", value: 1 },
  { label: "禁用", value: 0 }
]);

// 行业选项（模拟数据，实际应从接口获取）
const industryOptions = ref([
  { id: 1, name: "餐饮" },
  { id: 2, name: "零售" },
  { id: 3, name: "娱乐" },
  { id: 4, name: "服务" },
  { id: 5, name: "儿童" },
  { id: 6, name: "其他" }
]);

// 品牌选项
const brandOptions = ref([]);

const data = reactive({
  form: {},
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
  },
  rules: {
    merchantName: [
      { required: true, message: "商户名称不能为空", trigger: "blur" }
    ],
    merchantCode: [
      { required: true, message: "商户编码不能为空", trigger: "blur" }
    ],
    merchantType: [
      { required: true, message: "商户类型不能为空", trigger: "change" }
    ],
    industryId: [
      { required: true, message: "所属行业不能为空", trigger: "change" }
    ],
    contactPhone: [
      { pattern: /^1[3-9]\d{9}$/, message: "请输入正确的手机号码", trigger: "blur" }
    ],
    contactEmail: [
      { type: "email", message: "请输入正确的邮箱地址", trigger: "blur" }
    ]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询商户列表 */
function getList() {
  loading.value = true;
  getMerchantPage(queryParams.value).then(response => {
    merchantList.value = response.data.records;
    total.value = response.data.total;
    loading.value = false;
  });
}

/** 获取品牌列表 */
function getBrandOptions() {
  getBrandList().then(response => {
    brandOptions.value = response.data;
  });
}

/** 取消按钮 */
function cancel() {
  open.value = false;
  reset();
}

/** 表单重置 */
function reset() {
  form.value = {
    id: null,
    merchantName: null,
    merchantCode: null,
    merchantType: "COMPANY",
    legalPerson: null,
    businessLicense: null,
    industryId: null,
    brandId: null,
    registeredCapital: null,
    establishedDate: null,
    businessScope: null,
    registeredAddress: null,
    officeAddress: null,
    contactPerson: null,
    contactPhone: null,
    contactEmail: null,
    bankName: null,
    bankAccount: null,
    accountName: null,
    taxNumber: null,
    merchantStatus: "POTENTIAL",
    creditRating: "A",
    cooperationHistory: null,
    sortOrder: 0,
    status: 1,
    remark: null
  };
  activeTab.value = "basic";
  proxy.resetForm("merchantRef");
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.page = 1;
  getList();
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryForm");
  handleQuery();
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
}

/** 新增按钮操作 */
function handleAdd() {
  reset();
  open.value = true;
  title.value = "添加商户";
}

/** 详情按钮操作 */
function handleView(row) {
  reset();
  const _id = row.id || ids.value;
  getMerchantById(_id).then(response => {
    form.value = response.data;
    // 获取行业名称
    const industry = industryOptions.value.find(item => item.id === form.value.industryId);
    form.value.industryName = industry ? industry.name : '';
    // 获取品牌名称
    const brand = brandOptions.value.find(item => item.id === form.value.brandId);
    form.value.brandName = brand ? brand.brandName : '';
    detailActiveTab.value = "basic";
    detailOpen.value = true;
  });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const _id = row.id || ids.value;
  getMerchantById(_id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改商户";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["merchantRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateMerchant(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        createMerchant(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功");
          open.value = false;
          getList();
        });
      }
    }
  });
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _ids = row.id || ids.value;
  proxy.$modal.confirm('是否确认删除商户编号为"' + _ids + '"的数据项？').then(function() {
    return deleteMerchant(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

getBrandOptions();
getList();
</script>
