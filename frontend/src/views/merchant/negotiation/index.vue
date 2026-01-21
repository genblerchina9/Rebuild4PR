<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入商户名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="洽谈方式" prop="negotiationType">
        <el-select v-model="queryParams.negotiationType" placeholder="请选择洽谈方式" clearable>
          <el-option
            v-for="dict in negotiationTypeOptions"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          ></el-option>
        </el-select>
      </el-form-item>
      <el-form-item label="洽谈结果" prop="result">
        <el-select v-model="queryParams.result" placeholder="请选择洽谈结果" clearable>
          <el-option
            v-for="dict in resultOptions"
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
          v-hasPermi="['merchant:negotiation:create']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['merchant:negotiation:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="negotiationList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="商户名称" align="center" prop="merchantName" />
      <el-table-column label="洽谈日期" align="center" prop="negotiationDate" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.negotiationDate, '{y}-{m}-{d} {h}:{i}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="洽谈方式" align="center" prop="negotiationType">
        <template #default="scope">
          <dict-tag :options="negotiationTypeOptions" :value="scope.row.negotiationType"/>
        </template>
      </el-table-column>
      <el-table-column label="洽谈地点" align="center" prop="location" show-overflow-tooltip />
      <el-table-column label="洽谈负责人" align="center" prop="negotiator" />
      <el-table-column label="洽谈结果" align="center" prop="result">
        <template #default="scope">
          <dict-tag :options="resultOptions" :value="scope.row.result"/>
        </template>
      </el-table-column>
      <el-table-column label="成功概率" align="center" prop="probability">
        <template #default="scope">
          <el-tag :type="getProbabilityType(scope.row.probability)">
            {{ scope.row.probability ? scope.row.probability + '%' : '-' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="跟进日期" align="center" prop="followUpDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.followUpDate, '{y}-{m}-{d}') }}</span>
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
            v-hasPermi="['merchant:negotiation:query']"
          >详情</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:negotiation:update']"
          >修改</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['merchant:negotiation:delete']"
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

    <!-- 添加或修改洽谈记录对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="negotiationRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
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
          <el-col :span="12">
            <el-form-item label="洽谈日期" prop="negotiationDate">
              <el-date-picker
                v-model="form.negotiationDate"
                type="datetime"
                placeholder="选择日期时间"
                value-format="YYYY-MM-DD HH:mm:ss"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="洽谈方式" prop="negotiationType">
              <el-select v-model="form.negotiationType" placeholder="请选择洽谈方式">
                <el-option
                  v-for="dict in negotiationTypeOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="洽谈地点" prop="location">
              <el-input v-model="form.location" placeholder="请输入洽谈地点" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="洽谈负责人" prop="negotiator">
              <el-input v-model="form.negotiator" placeholder="请输入洽谈负责人" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="跟进日期" prop="followUpDate">
              <el-date-picker
                v-model="form.followUpDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="洽谈结果" prop="result">
              <el-select v-model="form.result" placeholder="请选择洽谈结果">
                <el-option
                  v-for="dict in resultOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="成功概率(%)" prop="probability">
              <el-input-number v-model="form.probability" :min="0" :max="100" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="洽谈内容" prop="negotiationContent">
              <el-input v-model="form.negotiationContent" type="textarea" :rows="3" placeholder="请输入洽谈内容" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="商户需求" prop="merchantRequirements">
              <el-input v-model="form.merchantRequirements" type="textarea" :rows="3" placeholder="请输入商户需求" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="我方提议" prop="proposedSolution">
              <el-input v-model="form.proposedSolution" type="textarea" :rows="3" placeholder="请输入我方提议" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="下一步计划" prop="nextSteps">
              <el-input v-model="form.nextSteps" type="textarea" :rows="2" placeholder="请输入下一步计划" />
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

    <!-- 洽谈记录详情对话框 -->
    <el-dialog title="洽谈记录详情" v-model="detailOpen" width="800px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="商户名称">{{ form.merchantName }}</el-descriptions-item>
        <el-descriptions-item label="洽谈日期">{{ parseTime(form.negotiationDate, '{y}-{m}-{d} {h}:{i}') }}</el-descriptions-item>
        <el-descriptions-item label="洽谈方式">
          <dict-tag :options="negotiationTypeOptions" :value="form.negotiationType"/>
        </el-descriptions-item>
        <el-descriptions-item label="洽谈地点">{{ form.location }}</el-descriptions-item>
        <el-descriptions-item label="洽谈负责人">{{ form.negotiator }}</el-descriptions-item>
        <el-descriptions-item label="跟进日期">{{ parseTime(form.followUpDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="洽谈结果">
          <dict-tag :options="resultOptions" :value="form.result"/>
        </el-descriptions-item>
        <el-descriptions-item label="成功概率">{{ form.probability }}%</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="statusOptions" :value="form.status"/>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="洽谈内容" :span="2">{{ form.negotiationContent }}</el-descriptions-item>
        <el-descriptions-item label="商户需求" :span="2">{{ form.merchantRequirements }}</el-descriptions-item>
        <el-descriptions-item label="我方提议" :span="2">{{ form.proposedSolution }}</el-descriptions-item>
        <el-descriptions-item label="下一步计划" :span="2">{{ form.nextSteps }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantNegotiation">
import { getNegotiationPage, getNegotiationList, getNegotiationById, createNegotiation, updateNegotiation, deleteNegotiation, deleteNegotiations, updateNegotiationStatus } from "@/api/merchant/negotiation";
import { getMerchantList } from "@/api/merchant/info";

const { proxy } = getCurrentInstance();

const negotiationList = ref([]);
const open = ref(false);
const detailOpen = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

// 洽谈方式选项
const negotiationTypeOptions = ref([
  { label: "拜访", value: "VISIT" },
  { label: "电话", value: "PHONE" },
  { label: "线上", value: "ONLINE" }
]);

// 洽谈结果选项
const resultOptions = ref([
  { label: "继续", value: "CONTINUE" },
  { label: "洽谈", value: "NEGOTIATE" },
  { label: "签约", value: "SIGN" },
  { label: "终止", value: "TERMINATE" }
]);

// 状态选项
const statusOptions = ref([
  { label: "启用", value: 1 },
  { label: "禁用", value: 0 }
]);

// 商户选项
const merchantOptions = ref([]);

const data = reactive({
  form: {},
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    negotiationType: null,
    result: null
  },
  rules: {
    merchantId: [
      { required: true, message: "商户不能为空", trigger: "change" }
    ],
    negotiationDate: [
      { required: true, message: "洽谈日期不能为空", trigger: "change" }
    ],
    negotiationType: [
      { required: true, message: "洽谈方式不能为空", trigger: "change" }
    ],
    result: [
      { required: true, message: "洽谈结果不能为空", trigger: "change" }
    ]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询洽谈记录列表 */
function getList() {
  loading.value = true;
  getNegotiationPage(queryParams.value).then(response => {
    negotiationList.value = response.data.records;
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

/** 获取成功概率类型 */
function getProbabilityType(probability) {
  if (probability >= 70) return 'success';
  if (probability >= 40) return 'warning';
  return 'info';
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
    merchantId: null,
    taskId: null,
    negotiationDate: null,
    negotiationType: "VISIT",
    location: null,
    participants: null,
    negotiationContent: null,
    merchantRequirements: null,
    proposedSolution: null,
    nextSteps: null,
    result: "CONTINUE",
    probability: 50,
    negotiator: null,
    followUpDate: null,
    sortOrder: 0,
    status: 1,
    remark: null
  };
  proxy.resetForm("negotiationRef");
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
  title.value = "添加洽谈记录";
}

/** 详情按钮操作 */
function handleView(row) {
  reset();
  const _id = row.id || ids.value;
  getNegotiationById(_id).then(response => {
    form.value = response.data;
    // 获取商户名称
    const merchant = merchantOptions.value.find(item => item.id === form.value.merchantId);
    form.value.merchantName = merchant ? merchant.merchantName : '';
    detailOpen.value = true;
  });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const _id = row.id || ids.value;
  getNegotiationById(_id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改洽谈记录";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["negotiationRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateNegotiation(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        createNegotiation(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除洽谈记录编号为"' + _ids + '"的数据项？').then(function() {
    return deleteNegotiation(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

getMerchantOptions();
getList();
</script>
