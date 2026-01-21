<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入政策名称"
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
          v-hasPermi="['merchant:policy:create']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['merchant:policy:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="policyList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="政策名称" align="center" prop="policyName" />
      <el-table-column label="政策类型" align="center" prop="policyType">
        <template #default="scope">
          <dict-tag :options="policyTypeOptions" :value="scope.row.policyType"/>
        </template>
      </el-table-column>
      <el-table-column label="所属业态" align="center" prop="businessTypeName" />
      <el-table-column label="最低租金" align="center" prop="minRent">
        <template #default="scope">
          {{ scope.row.minRent ? scope.row.minRent + ' 元' : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="标准租金" align="center" prop="standardRent">
        <template #default="scope">
          {{ scope.row.standardRent ? scope.row.standardRent + ' 元' : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="免租期" align="center" prop="rentFreePeriod">
        <template #default="scope">
          {{ scope.row.rentFreePeriod ? scope.row.rentFreePeriod + ' 个月' : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="生效日期" align="center" prop="effectiveDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.effectiveDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="失效日期" align="center" prop="expiryDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.expiryDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="statusOptions" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template #default="scope">
          <el-button
            type="text"
            icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['merchant:policy:query']"
          >详情</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:policy:update']"
          >修改</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['merchant:policy:delete']"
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

    <!-- 添加或修改政策对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="policyRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="政策名称" prop="policyName">
              <el-input v-model="form.policyName" placeholder="请输入政策名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="政策类型" prop="policyType">
              <el-select v-model="form.policyType" placeholder="请选择政策类型">
                <el-option
                  v-for="dict in policyTypeOptions"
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
            <el-form-item label="所属业态" prop="businessTypeId">
              <el-select v-model="form.businessTypeId" placeholder="请选择所属业态">
                <el-option
                  v-for="item in businessTypeOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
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
          <el-col :span="8">
            <el-form-item label="最低租金" prop="minRent">
              <el-input-number v-model="form.minRent" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="标准租金" prop="standardRent">
              <el-input-number v-model="form.standardRent" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最高租金" prop="maxRent">
              <el-input-number v-model="form.maxRent" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="8">
            <el-form-item label="物业费" prop="managementFee">
              <el-input-number v-model="form.managementFee" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="免租期(月)" prop="rentFreePeriod">
              <el-input-number v-model="form.rentFreePeriod" :min="0" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="装修期(月)" prop="decorationPeriod">
              <el-input-number v-model="form.decorationPeriod" :min="0" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="8">
            <el-form-item label="保证金月数" prop="depositMonths">
              <el-input-number v-model="form.depositMonths" :min="0" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="生效日期" prop="effectiveDate">
              <el-date-picker
                v-model="form.effectiveDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="失效日期" prop="expiryDate">
              <el-date-picker
                v-model="form.expiryDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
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
            <el-form-item label="业态布局要求" prop="layoutRequirements">
              <el-input v-model="form.layoutRequirements" type="textarea" :rows="2" placeholder="请输入业态布局要求" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="其他条件" prop="otherConditions">
              <el-input v-model="form.otherConditions" type="textarea" :rows="2" placeholder="请输入其他条件" />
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
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 政策详情对话框 -->
    <el-dialog title="政策详情" v-model="detailOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="政策名称">{{ form.policyName }}</el-descriptions-item>
        <el-descriptions-item label="政策类型">
          <dict-tag :options="policyTypeOptions" :value="form.policyType"/>
        </el-descriptions-item>
        <el-descriptions-item label="所属业态">{{ form.businessTypeName }}</el-descriptions-item>
        <el-descriptions-item label="付款方式">
          <dict-tag :options="paymentMethodOptions" :value="form.paymentMethod"/>
        </el-descriptions-item>
        <el-descriptions-item label="最低租金">{{ form.minRent }} 元</el-descriptions-item>
        <el-descriptions-item label="标准租金">{{ form.standardRent }} 元</el-descriptions-item>
        <el-descriptions-item label="最高租金">{{ form.maxRent }} 元</el-descriptions-item>
        <el-descriptions-item label="物业费">{{ form.managementFee }} 元</el-descriptions-item>
        <el-descriptions-item label="免租期">{{ form.rentFreePeriod }} 个月</el-descriptions-item>
        <el-descriptions-item label="装修期">{{ form.decorationPeriod }} 个月</el-descriptions-item>
        <el-descriptions-item label="保证金月数">{{ form.depositMonths }} 个月</el-descriptions-item>
        <el-descriptions-item label="生效日期">{{ parseTime(form.effectiveDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="失效日期">{{ parseTime(form.expiryDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="statusOptions" :value="form.status"/>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="业态布局要求" :span="2">{{ form.layoutRequirements }}</el-descriptions-item>
        <el-descriptions-item label="其他条件" :span="2">{{ form.otherConditions }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantPolicy">
import { getPolicyPage, getPolicyList, getPolicyById, createPolicy, updatePolicy, deletePolicy, deletePolicies, updatePolicyStatus } from "@/api/merchant/policy";

const { proxy } = getCurrentInstance();

const policyList = ref([]);
const open = ref(false);
const detailOpen = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

// 政策类型选项
const policyTypeOptions = ref([
  { label: "租金政策", value: "RENT" },
  { label: "促销政策", value: "PROMOTION" },
  { label: "其他", value: "OTHER" }
]);

// 付款方式选项
const paymentMethodOptions = ref([
  { label: "月付", value: "MONTHLY" },
  { label: "季付", value: "QUARTERLY" },
  { label: "年付", value: "YEARLY" }
]);

// 状态选项
const statusOptions = ref([
  { label: "启用", value: 1 },
  { label: "禁用", value: 0 }
]);

// 业态选项（模拟数据，实际应从接口获取）
const businessTypeOptions = ref([
  { id: 1, name: "餐饮" },
  { id: 2, name: "零售" },
  { id: 3, name: "娱乐" },
  { id: 4, name: "服务" },
  { id: 5, name: "儿童" },
  { id: 6, name: "其他" }
]);

const data = reactive({
  form: {},
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
  },
  rules: {
    policyName: [
      { required: true, message: "政策名称不能为空", trigger: "blur" }
    ],
    policyType: [
      { required: true, message: "政策类型不能为空", trigger: "change" }
    ],
    businessTypeId: [
      { required: true, message: "所属业态不能为空", trigger: "change" }
    ]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询政策列表 */
function getList() {
  loading.value = true;
  getPolicyPage(queryParams.value).then(response => {
    policyList.value = response.data.records;
    total.value = response.data.total;
    loading.value = false;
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
    policyName: null,
    policyType: "RENT",
    businessTypeId: null,
    minRent: 0,
    standardRent: 0,
    maxRent: 0,
    managementFee: 0,
    rentFreePeriod: 0,
    decorationPeriod: 0,
    depositMonths: 3,
    paymentMethod: "MONTHLY",
    preferredBrands: null,
    alternativeBrands: null,
    layoutRequirements: null,
    otherConditions: null,
    effectiveDate: null,
    expiryDate: null,
    sortOrder: 0,
    status: 1,
    remark: null
  };
  proxy.resetForm("policyRef");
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
  title.value = "添加招商政策";
}

/** 详情按钮操作 */
function handleView(row) {
  reset();
  const _id = row.id || ids.value;
  getPolicyById(_id).then(response => {
    form.value = response.data;
    // 获取业态名称
    const businessType = businessTypeOptions.value.find(item => item.id === form.value.businessTypeId);
    form.value.businessTypeName = businessType ? businessType.name : '';
    detailOpen.value = true;
  });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const _id = row.id || ids.value;
  getPolicyById(_id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改招商政策";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["policyRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updatePolicy(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        createPolicy(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除政策编号为"' + _ids + '"的数据项？').then(function() {
    return deletePolicy(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

getList();
</script>
