<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入建筑物名称/编码/地址"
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
          v-hasPermi="['asset:building:create']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['asset:building:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="buildingList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="建筑物名称" align="center" prop="buildingName" />
      <el-table-column label="建筑物编码" align="center" prop="buildingCode" />
      <el-table-column label="建筑物类型" align="center" prop="buildingType">
        <template #default="scope">
          <dict-tag :options="buildingTypeOptions" :value="scope.row.buildingType"/>
        </template>
      </el-table-column>
      <el-table-column label="总面积(㎡)" align="center" prop="totalArea" />
      <el-table-column label="楼层数" align="center" prop="floorCount" />
      <el-table-column label="地址" align="center" prop="address" show-overflow-tooltip />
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
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            type="text"
            icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['asset:building:query']"
          >详情</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['asset:building:update']"
          >修改</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['asset:building:delete']"
          >删除</el-button>
          <el-dropdown @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['asset:building:update']">
            <span class="el-dropdown-link">
              更多<el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="enable" v-if="scope.row.status === 0">启用</el-dropdown-item>
                <el-dropdown-item command="disable" v-if="scope.row.status === 1">禁用</el-dropdown-item>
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

    <!-- 添加或修改建筑物对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="buildingRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="建筑物名称" prop="buildingName">
              <el-input v-model="form.buildingName" placeholder="请输入建筑物名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="建筑物编码" prop="buildingCode">
              <el-input v-model="form.buildingCode" placeholder="请输入建筑物编码" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="建筑物类型" prop="buildingType">
              <el-select v-model="form.buildingType" placeholder="请选择建筑物类型">
                <el-option
                  v-for="dict in buildingTypeOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼层数" prop="floorCount">
              <el-input-number v-model="form.floorCount" :min="0" :max="200" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="总面积(㎡)" prop="totalArea">
              <el-input-number v-model="form.totalArea" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="建造年份" prop="constructionYear">
              <el-date-picker
                v-model="form.constructionYear"
                type="year"
                placeholder="选择年份"
                value-format="YYYY"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="结构类型" prop="structureType">
              <el-input v-model="form.structureType" placeholder="请输入结构类型" />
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
            <el-form-item label="地址" prop="address">
              <el-input v-model="form.address" type="textarea" placeholder="请输入地址" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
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

    <!-- 建筑物详情对话框 -->
    <el-dialog title="建筑物详情" v-model="detailOpen" width="600px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="建筑物名称">{{ form.buildingName }}</el-descriptions-item>
        <el-descriptions-item label="建筑物编码">{{ form.buildingCode }}</el-descriptions-item>
        <el-descriptions-item label="建筑物类型">
          <dict-tag :options="buildingTypeOptions" :value="form.buildingType"/>
        </el-descriptions-item>
        <el-descriptions-item label="总面积(㎡)">{{ form.totalArea }}</el-descriptions-item>
        <el-descriptions-item label="楼层数">{{ form.floorCount }}</el-descriptions-item>
        <el-descriptions-item label="建造年份">{{ form.constructionYear }}</el-descriptions-item>
        <el-descriptions-item label="结构类型">{{ form.structureType }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="statusOptions" :value="form.status"/>
        </el-descriptions-item>
        <el-descriptions-item label="地址" :span="2">{{ form.address }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ parseTime(form.updateTime) }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="Building">
import { getBuildingPage, getBuildingList, getBuildingById, createBuilding, updateBuilding, deleteBuilding, deleteBuildings, updateBuildingStatus } from "@/api/asset/building";

const { proxy } = getCurrentInstance();

const buildingList = ref([]);
const open = ref(false);
const detailOpen = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

// 建筑物类型选项
const buildingTypeOptions = ref([
  { label: "商场", value: "MALL" },
  { label: "写字楼", value: "OFFICE" },
  { label: "住宅", value: "RESIDENTIAL" },
  { label: "酒店", value: "HOTEL" },
  { label: "其他", value: "OTHER" }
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
  rules: {
    buildingName: [
      { required: true, message: "建筑物名称不能为空", trigger: "blur" }
    ],
    buildingCode: [
      { required: true, message: "建筑物编码不能为空", trigger: "blur" }
    ],
    buildingType: [
      { required: true, message: "建筑物类型不能为空", trigger: "change" }
    ],
    floorCount: [
      { required: true, message: "楼层数不能为空", trigger: "blur" }
    ],
    totalArea: [
      { required: true, message: "总面积不能为空", trigger: "blur" }
    ]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询建筑物列表 */
function getList() {
  loading.value = true;
  getBuildingPage(queryParams.value).then(response => {
    buildingList.value = response.data.records;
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
    buildingName: null,
    buildingCode: null,
    buildingType: null,
    totalArea: null,
    floorCount: null,
    address: null,
    constructionYear: null,
    structureType: null,
    sortOrder: null,
    status: 1,
    remark: null
  };
  proxy.resetForm("buildingRef");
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
  title.value = "添加建筑物";
}

/** 详情按钮操作 */
function handleView(row) {
  reset();
  const _id = row.id || ids.value;
  getBuildingById(_id).then(response => {
    form.value = response.data;
    detailOpen.value = true;
  });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const _id = row.id || ids.value;
  getBuildingById(_id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改建筑物";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["buildingRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateBuilding(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        createBuilding(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除建筑物编号为"' + _ids + '"的数据项？').then(function() {
    return deleteBuilding(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id;
  if (command === 'enable') {
    updateBuildingStatus(_id, 1).then(response => {
      proxy.$modal.msgSuccess("启用成功");
      getList();
    });
  } else if (command === 'disable') {
    updateBuildingStatus(_id, 0).then(response => {
      proxy.$modal.msgSuccess("禁用成功");
      getList();
    });
  }
}

getList();
</script>