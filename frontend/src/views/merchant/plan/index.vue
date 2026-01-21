<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入计划名称"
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
          v-hasPermi="['merchant:plan:create']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['merchant:plan:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="planList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="计划名称" align="center" prop="planName" />
      <el-table-column label="计划类型" align="center" prop="planType">
        <template #default="scope">
          <dict-tag :options="planTypeOptions" :value="scope.row.planType"/>
        </template>
      </el-table-column>
      <el-table-column label="目标开始日期" align="center" prop="targetStartDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.targetStartDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="目标结束日期" align="center" prop="targetEndDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.targetEndDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="目标出租率" align="center" prop="targetRentRate">
        <template #default="scope">
          {{ scope.row.targetRentRate ? scope.row.targetRentRate + '%' : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="目标总收入" align="center" prop="targetTotalIncome">
        <template #default="scope">
          {{ scope.row.targetTotalIncome ? scope.row.targetTotalIncome + ' 元' : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="负责人" align="center" prop="responsiblePerson" />
      <el-table-column label="审批状态" align="center" prop="approvalStatus">
        <template #default="scope">
          <dict-tag :options="approvalStatusOptions" :value="scope.row.approvalStatus"/>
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
            v-hasPermi="['merchant:plan:query']"
          >详情</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:plan:update']"
          >修改</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['merchant:plan:delete']"
          >删除</el-button>
          <el-dropdown @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['merchant:plan:update']">
            <span class="el-dropdown-link">
              更多<el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="submit" v-if="scope.row.approvalStatus === 'DRAFT'">提交审批</el-dropdown-item>
                <el-dropdown-item command="approve" v-if="scope.row.approvalStatus === 'PENDING'">审批</el-dropdown-item>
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

    <!-- 添加或修改计划对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="planRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="计划名称" prop="planName">
              <el-input v-model="form.planName" placeholder="请输入计划名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计划类型" prop="planType">
              <el-select v-model="form.planType" placeholder="请选择计划类型">
                <el-option
                  v-for="dict in planTypeOptions"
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
            <el-form-item label="目标开始日期" prop="targetStartDate">
              <el-date-picker
                v-model="form.targetStartDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="目标结束日期" prop="targetEndDate">
              <el-date-picker
                v-model="form.targetEndDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="目标出租率(%)" prop="targetRentRate">
              <el-input-number v-model="form.targetRentRate" :min="0" :max="100" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="目标总收入" prop="targetTotalIncome">
              <el-input-number v-model="form.targetTotalIncome" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="负责人" prop="responsiblePerson">
              <el-input v-model="form.responsiblePerson" placeholder="请输入负责人" />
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
            <el-form-item label="计划描述" prop="planDescription">
              <el-input v-model="form.planDescription" type="textarea" :rows="3" placeholder="请输入计划描述" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="重点任务" prop="keyTasks">
              <el-input v-model="form.keyTasks" type="textarea" :rows="3" placeholder="请输入重点任务" />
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

    <!-- 计划详情对话框 -->
    <el-dialog title="计划详情" v-model="detailOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="计划名称">{{ form.planName }}</el-descriptions-item>
        <el-descriptions-item label="计划类型">
          <dict-tag :options="planTypeOptions" :value="form.planType"/>
        </el-descriptions-item>
        <el-descriptions-item label="目标开始日期">{{ parseTime(form.targetStartDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="目标结束日期">{{ parseTime(form.targetEndDate, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="目标出租率">{{ form.targetRentRate }}%</el-descriptions-item>
        <el-descriptions-item label="目标总收入">{{ form.targetTotalIncome }} 元</el-descriptions-item>
        <el-descriptions-item label="负责人">{{ form.responsiblePerson }}</el-descriptions-item>
        <el-descriptions-item label="审批状态">
          <dict-tag :options="approvalStatusOptions" :value="form.approvalStatus"/>
        </el-descriptions-item>
        <el-descriptions-item label="审批人">{{ form.approver }}</el-descriptions-item>
        <el-descriptions-item label="审批时间">{{ parseTime(form.approvalDate) }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="statusOptions" :value="form.status"/>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="计划描述" :span="2">{{ form.planDescription }}</el-descriptions-item>
        <el-descriptions-item label="重点任务" :span="2">{{ form.keyTasks }}</el-descriptions-item>
        <el-descriptions-item label="审批意见" :span="2">{{ form.approvalComments }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 审批对话框 -->
    <el-dialog title="审批计划" v-model="approvalOpen" width="500px" append-to-body>
      <el-form ref="approvalRef" :model="approvalForm" :rules="approvalRules" label-width="100px">
        <el-form-item label="审批结果" prop="approved">
          <el-radio-group v-model="approvalForm.approved">
            <el-radio :value="true">通过</el-radio>
            <el-radio :value="false">拒绝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批意见" prop="comments">
          <el-input v-model="approvalForm.comments" type="textarea" :rows="3" placeholder="请输入审批意见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitApproval">确 定</el-button>
          <el-button @click="approvalOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantPlan">
import { getPlanPage, getPlanList, getPlanById, createPlan, updatePlan, deletePlan, deletePlans, updatePlanStatus, submitForApproval, approvePlan } from "@/api/merchant/plan";

const { proxy } = getCurrentInstance();

const planList = ref([]);
const open = ref(false);
const detailOpen = ref(false);
const approvalOpen = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");
const currentPlanId = ref(null);

// 计划类型选项
const planTypeOptions = ref([
  { label: "年度计划", value: "ANNUAL" },
  { label: "季度计划", value: "QUARTERLY" },
  { label: "月度计划", value: "MONTHLY" }
]);

// 审批状态选项
const approvalStatusOptions = ref([
  { label: "草稿", value: "DRAFT" },
  { label: "待审批", value: "PENDING" },
  { label: "已批准", value: "APPROVED" },
  { label: "已拒绝", value: "REJECTED" }
]);

// 状态选项
const statusOptions = ref([
  { label: "启用", value: 1 },
  { label: "禁用", value: 0 }
]);

const data = reactive({
  form: {},
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
  },
  approvalForm: {
    approved: true,
    comments: null
  },
  rules: {
    planName: [
      { required: true, message: "计划名称不能为空", trigger: "blur" }
    ],
    planType: [
      { required: true, message: "计划类型不能为空", trigger: "change" }
    ],
    targetStartDate: [
      { required: true, message: "目标开始日期不能为空", trigger: "change" }
    ],
    targetEndDate: [
      { required: true, message: "目标结束日期不能为空", trigger: "change" }
    ]
  },
  approvalRules: {
    approved: [
      { required: true, message: "请选择审批结果", trigger: "change" }
    ]
  }
});

const { queryParams, form, rules, approvalForm, approvalRules } = toRefs(data);

/** 查询计划列表 */
function getList() {
  loading.value = true;
  getPlanPage(queryParams.value).then(response => {
    planList.value = response.data.records;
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
    planName: null,
    planType: "ANNUAL",
    targetStartDate: null,
    targetEndDate: null,
    targetRentRate: null,
    targetTotalIncome: null,
    businessTypeTargets: null,
    keyTasks: null,
    planDescription: null,
    responsiblePerson: null,
    participants: null,
    approvalStatus: "DRAFT",
    approver: null,
    approvalDate: null,
    approvalComments: null,
    sortOrder: 0,
    status: 1,
    remark: null
  };
  proxy.resetForm("planRef");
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
  title.value = "添加招商计划";
}

/** 详情按钮操作 */
function handleView(row) {
  reset();
  const _id = row.id || ids.value;
  getPlanById(_id).then(response => {
    form.value = response.data;
    detailOpen.value = true;
  });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const _id = row.id || ids.value;
  getPlanById(_id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改招商计划";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["planRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updatePlan(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        createPlan(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除计划编号为"' + _ids + '"的数据项？').then(function() {
    return deletePlan(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id;
  if (command === 'submit') {
    submitForApproval(_id).then(response => {
      proxy.$modal.msgSuccess("提交成功");
      getList();
    });
  } else if (command === 'approve') {
    currentPlanId.value = _id;
    approvalForm.value = {
      approved: true,
      comments: null
    };
    approvalOpen.value = true;
  }
}

/** 提交审批 */
function submitApproval() {
  proxy.$refs["approvalRef"].validate(valid => {
    if (valid) {
      const data = {
        approved: approvalForm.value.approved,
        comments: approvalForm.value.comments
      };
      approvePlan(currentPlanId.value, data).then(response => {
        proxy.$modal.msgSuccess("审批成功");
        approvalOpen.value = false;
        getList();
      });
    }
  });
}

getList();
</script>
