<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入任务名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="任务状态" prop="taskStatus">
        <el-select v-model="queryParams.taskStatus" placeholder="请选择任务状态" clearable>
          <el-option
            v-for="dict in taskStatusOptions"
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
          v-hasPermi="['merchant:task:create']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['merchant:task:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="taskList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="任务名称" align="center" prop="taskName" />
      <el-table-column label="任务类型" align="center" prop="taskType">
        <template #default="scope">
          <dict-tag :options="taskTypeOptions" :value="scope.row.taskType"/>
        </template>
      </el-table-column>
      <el-table-column label="指派人" align="center" prop="assignedTo" />
      <el-table-column label="截止日期" align="center" prop="deadline" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.deadline, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="任务状态" align="center" prop="taskStatus">
        <template #default="scope">
          <dict-tag :options="taskStatusOptions" :value="scope.row.taskStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="进度" align="center" prop="progress">
        <template #default="scope">
          <el-progress :percentage="scope.row.progress || 0" :color="getProgressColor(scope.row.progress)"></el-progress>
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
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="250">
        <template #default="scope">
          <el-button
            type="text"
            icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['merchant:task:query']"
          >详情</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:task:update']"
          >修改</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['merchant:task:delete']"
          >删除</el-button>
          <el-dropdown @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['merchant:task:update']">
            <span class="el-dropdown-link">
              更多<el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="start" v-if="scope.row.taskStatus === 'PENDING'">开始任务</el-dropdown-item>
                <el-dropdown-item command="complete" v-if="scope.row.taskStatus === 'IN_PROGRESS'">完成任务</el-dropdown-item>
                <el-dropdown-item command="cancel" v-if="['PENDING', 'IN_PROGRESS'].includes(scope.row.taskStatus)">取消任务</el-dropdown-item>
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

    <!-- 添加或修改任务对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="taskRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="任务名称" prop="taskName">
              <el-input v-model="form.taskName" placeholder="请输入任务名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="任务类型" prop="taskType">
              <el-select v-model="form.taskType" placeholder="请选择任务类型">
                <el-option
                  v-for="dict in taskTypeOptions"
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
            <el-form-item label="截止日期" prop="deadline">
              <el-date-picker
                v-model="form.deadline"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="指派人" prop="assignedTo">
              <el-input v-model="form.assignedTo" placeholder="请输入指派人" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="目标商户数" prop="targetMerchantCount">
              <el-input-number v-model="form.targetMerchantCount" :min="0" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="目标收入" prop="targetIncome">
              <el-input-number v-model="form.targetIncome" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="任务描述" prop="taskDescription">
              <el-input v-model="form.taskDescription" type="textarea" :rows="3" placeholder="请输入任务描述" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="任务要求" prop="taskRequirements">
              <el-input v-model="form.taskRequirements" type="textarea" :rows="3" placeholder="请输入任务要求" />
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

    <!-- 任务详情对话框 -->
    <el-dialog title="任务详情" v-model="detailOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="任务名称">{{ form.taskName }}</el-descriptions-item>
        <el-descriptions-item label="任务类型">
          <dict-tag :options="taskTypeOptions" :value="form.taskType"/>
        </el-descriptions-item>
        <el-descriptions-item label="指派人">{{ form.assignedTo }}</el-descriptions-item>
        <el-descriptions-item label="截止日期">{{ parseTime(form.deadline, '{y}-{m}-{d}') }}</el-descriptions-item>
        <el-descriptions-item label="目标商户数">{{ form.targetMerchantCount }}</el-descriptions-item>
        <el-descriptions-item label="目标收入">{{ form.targetIncome }} 元</el-descriptions-item>
        <el-descriptions-item label="任务状态">
          <dict-tag :options="taskStatusOptions" :value="form.taskStatus"/>
        </el-descriptions-item>
        <el-descriptions-item label="进度">{{ form.progress }}%</el-descriptions-item>
        <el-descriptions-item label="完成时间">{{ parseTime(form.completionDate) }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="statusOptions" :value="form.status"/>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="任务描述" :span="2">{{ form.taskDescription }}</el-descriptions-item>
        <el-descriptions-item label="任务要求" :span="2">{{ form.taskRequirements }}</el-descriptions-item>
        <el-descriptions-item label="实际完成情况" :span="2">{{ form.actualResults }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 完成任务对话框 -->
    <el-dialog title="完成任务" v-model="completeOpen" width="500px" append-to-body>
      <el-form ref="completeRef" :model="completeForm" :rules="completeRules" label-width="100px">
        <el-form-item label="进度(%)" prop="progress">
          <el-input-number v-model="completeForm.progress" :min="0" :max="100" controls-position="right" />
        </el-form-item>
        <el-form-item label="实际完成情况" prop="actualResults">
          <el-input v-model="completeForm.actualResults" type="textarea" :rows="4" placeholder="请输入实际完成情况" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitComplete">确 定</el-button>
          <el-button @click="completeOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantTask">
import { getTaskPage, getTaskList, getTaskById, createTask, updateTask, deleteTask, deleteTasks, updateTaskStatus, completeTask } from "@/api/merchant/task";

const { proxy } = getCurrentInstance();

const taskList = ref([]);
const open = ref(false);
const detailOpen = ref(false);
const completeOpen = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");
const currentTaskId = ref(null);

// 任务类型选项
const taskTypeOptions = ref([
  { label: "招商", value: "RECRUITMENT" },
  { label: "洽谈", value: "NEGOTIATION" },
  { label: "签约", value: "SIGNING" },
  { label: "其他", value: "OTHER" }
]);

// 任务状态选项
const taskStatusOptions = ref([
  { label: "待开始", value: "PENDING" },
  { label: "进行中", value: "IN_PROGRESS" },
  { label: "已完成", value: "COMPLETED" },
  { label: "已取消", value: "CANCELLED" },
  { label: "已逾期", value: "OVERDUE" }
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
    taskStatus: null
  },
  completeForm: {
    progress: 100,
    actualResults: null
  },
  rules: {
    taskName: [
      { required: true, message: "任务名称不能为空", trigger: "blur" }
    ],
    taskType: [
      { required: true, message: "任务类型不能为空", trigger: "change" }
    ],
    assignedTo: [
      { required: true, message: "指派人不能为空", trigger: "blur" }
    ],
    deadline: [
      { required: true, message: "截止日期不能为空", trigger: "change" }
    ]
  },
  completeRules: {
    progress: [
      { required: true, message: "进度不能为空", trigger: "blur" }
    ],
    actualResults: [
      { required: true, message: "实际完成情况不能为空", trigger: "blur" }
    ]
  }
});

const { queryParams, form, rules, completeForm, completeRules } = toRefs(data);

/** 查询任务列表 */
function getList() {
  loading.value = true;
  getTaskPage(queryParams.value).then(response => {
    taskList.value = response.data.records;
    total.value = response.data.total;
    loading.value = false;
  });
}

/** 获取进度颜色 */
function getProgressColor(progress) {
  if (progress < 30) return '#f56c6c';
  if (progress < 70) return '#e6a23c';
  return '#67c23a';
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
    planId: null,
    taskName: null,
    taskType: "RECRUITMENT",
    targetAssetType: null,
    targetAssetId: null,
    targetMerchantId: null,
    targetMerchantCount: 0,
    targetIncome: 0,
    deadline: null,
    assignedTo: null,
    taskDescription: null,
    taskRequirements: null,
    taskStatus: "PENDING",
    progress: 0,
    completionDate: null,
    actualResults: null,
    sortOrder: 0,
    status: 1,
    remark: null
  };
  proxy.resetForm("taskRef");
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
  title.value = "添加招商任务";
}

/** 详情按钮操作 */
function handleView(row) {
  reset();
  const _id = row.id || ids.value;
  getTaskById(_id).then(response => {
    form.value = response.data;
    detailOpen.value = true;
  });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const _id = row.id || ids.value;
  getTaskById(_id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改招商任务";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["taskRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateTask(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        createTask(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除任务编号为"' + _ids + '"的数据项？').then(function() {
    return deleteTask(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id;
  if (command === 'start') {
    updateTaskStatus(_id, 'IN_PROGRESS').then(response => {
      proxy.$modal.msgSuccess("任务已开始");
      getList();
    });
  } else if (command === 'complete') {
    currentTaskId.value = _id;
    completeForm.value = {
      progress: 100,
      actualResults: null
    };
    completeOpen.value = true;
  } else if (command === 'cancel') {
    updateTaskStatus(_id, 'CANCELLED').then(response => {
      proxy.$modal.msgSuccess("任务已取消");
      getList();
    });
  }
}

/** 提交完成 */
function submitComplete() {
  proxy.$refs["completeRef"].validate(valid => {
    if (valid) {
      completeTask(currentTaskId.value, completeForm.value).then(response => {
        proxy.$modal.msgSuccess("任务已完成");
        completeOpen.value = false;
        getList();
      });
    }
  });
}

getList();
</script>
