<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入意向书编号/商户名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="意向状态" prop="intentionStatus">
        <el-select v-model="queryParams.intentionStatus" placeholder="请选择意向状态" clearable>
          <el-option
            v-for="dict in intentionStatusOptions"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          ></el-option>
        </el-select>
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
          v-hasPermi="['merchant:intention:create']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['merchant:intention:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="intentionList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="意向书编号" align="center" prop="intentionNo" />
      <el-table-column label="商户名称" align="center" prop="merchantName" />
      <el-table-column label="资产类型" align="center" prop="assetType">
        <template #default="scope">
          <dict-tag :options="assetTypeOptions" :value="scope.row.assetType"/>
        </template>
      </el-table-column>
      <el-table-column label="意向日期" align="center" prop="intentionDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.intentionDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="拟议租金(元)" align="center" prop="proposedRent" />
      <el-table-column label="拟议面积(㎡)" align="center" prop="proposedArea" />
      <el-table-column label="免租期(月)" align="center" prop="rentFreePeriod" />
      <el-table-column label="保证金(元)" align="center" prop="depositAmount" />
      <el-table-column label="意向状态" align="center" prop="intentionStatus">
        <template #default="scope">
          <dict-tag :options="intentionStatusOptions" :value="scope.row.intentionStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="有效期至" align="center" prop="expiryDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.expiryDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="statusOptions" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="250">
        <template #default="scope">
          <el-button
            type="text"
            icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['merchant:intention:query']"
          >详情</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:intention:update']"
          >修改</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['merchant:intention:delete']"
          >删除</el-button>
          <el-dropdown @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['merchant:intention:update']">
            <span class="el-dropdown-link">
              更多<el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="convert" v-if="scope.row.intentionStatus === 'ACTIVE'">转合同</el-dropdown-item>
                <el-dropdown-item command="cancel" v-if="scope.row.intentionStatus === 'ACTIVE'">取消意向</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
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

    <!-- 添加或修改意向对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="intentionRef" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="意向书编号" prop="intentionNo">
              <el-input v-model="form.intentionNo" placeholder="请输入意向书编号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="商户" prop="merchantId">
              <el-select v-model="form.merchantId" placeholder="请选择商户" filterable>
                <el-option
                  v-for="item in merchantOptions"
                  :key="item.id"
                  :label="item.merchantName"
                  :value="item.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="资产类型" prop="assetType">
              <el-select v-model="form.assetType" placeholder="请选择资产类型">
                <el-option
                  v-for="dict in assetTypeOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="资产" prop="assetId">
              <el-select v-model="form.assetId" placeholder="请选择资产" filterable>
                <el-option
                  v-for="item in assetOptions"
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
            <el-form-item label="意向日期" prop="intentionDate">
              <el-date-picker
                v-model="form.intentionDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="有效期至" prop="expiryDate">
              <el-date-picker
                v-model="form.expiryDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="8">
            <el-form-item label="拟议租金(元)" prop="proposedRent">
              <el-input-number v-model="form.proposedRent" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="拟议面积(㎡)" prop="proposedArea">
              <el-input-number v-model="form.proposedArea" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="免租期(月)" prop="rentFreePeriod">
              <el-input-number v-model="form.rentFreePeriod" :min="0" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="8">
            <el-form-item label="保证金(元)" prop="depositAmount">
              <el-input-number v-model="form.depositAmount" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="付款方式" prop="paymentMethod">
              <el-select v-model="form.paymentMethod" placeholder="请选择付款方式">
                <el-option
                  v-for="dict in paymentMethodOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="拟议开始日期" prop="proposedStartDate">
              <el-date-picker
                v-model="form.proposedStartDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="拟议结束日期" prop="proposedEndDate">
              <el-date-picker
                v-model="form.proposedEndDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="经营计划" prop="businessPlan">
              <el-input v-model="form.businessPlan" type="textarea" :rows="3" placeholder="请输入经营计划" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="特殊要求" prop="specialRequirements">
              <el-input v-model="form.specialRequirements" type="textarea" :rows="2" placeholder="请输入特殊要求" />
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
            <el-form-item label="显示排序" prop="sortOrder">
              <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">启用</el-radio>
                <el-radio :value="0">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 意向详情对话框 -->
    <el-dialog title="意向详情" v-model="detailOpen" width="800px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="意向书编号">{{ form.intentionNo }}</el-descriptions-item>
        <el-descriptions-item label="商户名称">{{ form.merchantName }}</el-descriptions-item>
        <el-descriptions-item label="资产类型">
          <dict-tag :options="assetTypeOptions" :value="form.assetType"/>
        </el-descriptions-item>
        <el-descriptions-item label="资产名称">{{ form.assetName }}</el-descriptions-item>
        <el-descriptions-item label="意向日期">{{ parseTime(form.intentionDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="有效期至">{{ parseTime(form.expiryDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="拟议租金">{{ form.proposedRent }} 元</el-descriptions-item>
        <el-descriptions-item label="拟议面积">{{ form.proposedArea }} ㎡</el-descriptions-item>
        <el-descriptions-item label="免租期">{{ form.rentFreePeriod }} 个月</el-descriptions-item>
        <el-descriptions-item label="保证金">{{ form.depositAmount }} 元</el-descriptions-item>
        <el-descriptions-item label="付款方式">
          <dict-tag :options="paymentMethodOptions" :value="form.paymentMethod"/>
        </el-descriptions-item>
        <el-descriptions-item label="意向状态">
          <dict-tag :options="intentionStatusOptions" :value="form.intentionStatus"/>
        </el-descriptions-item>
        <el-descriptions-item label="拟议开始日期">{{ parseTime(form.proposedStartDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="拟议结束日期">{{ parseTime(form.proposedEndDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="statusOptions" :value="form.status"/>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="经营计划" :span="2">{{ form.businessPlan }}</el-descriptions-item>
        <el-descriptions-item label="特殊要求" :span="2">{{ form.specialRequirements }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 转合同对话框 -->
    <el-dialog title="意向转合同" v-model="convertOpen" width="500px" append-to-body>
      <el-form ref="convertRef" :model="convertForm" :rules="convertRules" label-width="100px">
        <el-form-item label="合同ID" prop="contractId">
          <el-input v-model="convertForm.contractId" placeholder="请输入合同ID" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitConvert">确 定</el-button>
          <el-button @click="convertOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantIntention">
import { getIntentionPage, getIntentionList, getIntentionById, createIntention, updateIntention, deleteIntention, deleteIntentions, updateIntentionStatus, updateIntentionBusinessStatus, convertToContract, cancelIntention } from "@/api/merchant/intention";
import { getMerchantList } from "@/api/merchant/info";

const { proxy } = getCurrentInstance();

const intentionList = ref([]);
const open = ref(false);
const detailOpen = ref(false);
const convertOpen = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");
const currentIntentionId = ref(null);

// 资产类型选项
const assetTypeOptions = ref([
  { label: "商铺", value: "SHOP" },
  { label: "楼层", value: "FLOOR" },
  { label: "建筑物", value: "BUILDING" }
]);

// 付款方式选项
const paymentMethodOptions = ref([
  { label: "月付", value: "MONTHLY" },
  { label: "季付", value: "QUARTERLY" },
  { label: "年付", value: "YEARLY" }
]);

// 意向状态选项
const intentionStatusOptions = ref([
  { label: "有效", value: "ACTIVE" },
  { label: "已过期", value: "EXPIRED" },
  { label: "已取消", value: "CANCELLED" },
  { label: "已转合同", value: "CONVERTED" }
]);

// 状态选项
const statusOptions = ref([
  { label: "启用", value: 1 },
  { label: "禁用", value: 0 }
]);

// 商户选项
const merchantOptions = ref([]);

// 资产选项（模拟数据，实际应从接口获取）
const assetOptions = ref([
  { id: 1, name: "1F-001" },
  { id: 2, name: "1F-002" },
  { id: 3, name: "2F-001" }
]);

const data = reactive({
  form: {},
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    intentionStatus: null
  },
  convertForm: {
    contractId: null
  },
  rules: {
    intentionNo: [
      { required: true, message: "意向书编号不能为空", trigger: "blur" }
    ],
    merchantId: [
      { required: true, message: "商户不能为空", trigger: "change" }
    ],
    assetType: [
      { required: true, message: "资产类型不能为空", trigger: "change" }
    ],
    assetId: [
      { required: true, message: "资产不能为空", trigger: "change" }
    ],
    intentionDate: [
      { required: true, message: "意向日期不能为空", trigger: "change" }
    ],
    proposedRent: [
      { required: true, message: "拟议租金不能为空", trigger: "blur" }
    ],
    proposedArea: [
      { required: true, message: "拟议面积不能为空", trigger: "blur" }
    ]
  },
  convertRules: {
    contractId: [
      { required: true, message: "合同ID不能为空", trigger: "blur" }
    ]
  }
});

const { queryParams, form, rules, convertForm, convertRules } = toRefs(data);

/** 查询意向列表 */
function getList() {
  loading.value = true;
  getIntentionPage(queryParams.value).then(response => {
    intentionList.value = response.data.records;
    total.value = response.data.total;
    loading.value = false;
  });
}

/** 获取商户列表 */
function getMerchantOptions() {
  getMerchantList().then(response => {
    merchantOptions.value = response.data;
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
    intentionNo: null,
    merchantId: null,
    assetId: null,
    assetType: "SHOP",
    intentionDate: null,
    proposedRent: null,
    proposedArea: null,
    proposedStartDate: null,
    proposedEndDate: null,
    rentFreePeriod: 0,
    depositAmount: null,
    paymentMethod: "MONTHLY",
    businessPlan: null,
    specialRequirements: null,
    intentionStatus: "ACTIVE",
    expiryDate: null,
    contractId: null,
    sortOrder: 0,
    status: 1,
    remark: null
  };
  proxy.resetForm("intentionRef");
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
  title.value = "添加意向";
}

/** 详情按钮操作 */
function handleView(row) {
  reset();
  const _id = row.id || ids.value;
  getIntentionById(_id).then(response => {
    form.value = response.data;
    // 获取商户名称
    const merchant = merchantOptions.value.find(item => item.id === form.value.merchantId);
    form.value.merchantName = merchant ? merchant.merchantName : '';
    // 获取资产名称
    const asset = assetOptions.value.find(item => item.id === form.value.assetId);
    form.value.assetName = asset ? asset.name : '';
    detailOpen.value = true;
  });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const _id = row.id || ids.value;
  getIntentionById(_id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改意向";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["intentionRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateIntention(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        createIntention(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除意向编号为"' + _ids + '"的数据项？').then(function() {
    return deleteIntention(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id;
  if (command === 'convert') {
    currentIntentionId.value = _id;
    convertForm.value = {
      contractId: null
    };
    convertOpen.value = true;
  } else if (command === 'cancel') {
    proxy.$modal.confirm('是否确认取消该意向？').then(function() {
      return cancelIntention(_id);
    }).then(() => {
      proxy.$modal.msgSuccess("取消成功");
      getList();
    }).catch(() => {});
  }
}

/** 提交转合同 */
function submitConvert() {
  proxy.$refs["convertRef"].validate(valid => {
    if (valid) {
      convertToContract(currentIntentionId.value, convertForm.value.contractId).then(response => {
        proxy.$modal.msgSuccess("转合同成功");
        convertOpen.value = false;
        getList();
      });
    }
  });
}

getMerchantOptions();
getList();
</script>
