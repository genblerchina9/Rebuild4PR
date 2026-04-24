<template>
  <div class="page-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item :label="t('asset.buildingList.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('asset.buildingList.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
        <el-button icon="Refresh" @click="resetQuery">{{ t('common.reset') }}</el-button>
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
        >{{ t('common.add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['asset:building:delete']"
        >{{ t('common.delete') }}</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="buildingList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="t('asset.building.name')" align="center" prop="buildingName" sortable show-overflow-tooltip />
      <el-table-column :label="t('asset.building.code')" align="center" prop="buildingCode" sortable show-overflow-tooltip />
      <el-table-column :label="t('asset.building.type')" align="center" prop="buildingType">
        <template #default="scope">
          <dict-tag :options="buildingTypeOptions" :value="scope.row.buildingType"/>
        </template>
      </el-table-column>
      <el-table-column :label="t('asset.building.totalArea')" align="center" prop="totalArea" sortable />
      <el-table-column :label="t('asset.building.floorCount')" align="center" prop="floorCount" sortable />
      <el-table-column :label="t('asset.buildingList.address')" align="center" prop="address" show-overflow-tooltip />
      <el-table-column :label="t('asset.buildingList.statusLabel')" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="statusOptions" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column :label="t('asset.buildingList.createTime')" align="center" prop="createTime" width="180" sortable>
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            type="text"
            icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['asset:building:query']"
          >{{ t('common.detail') }}</el-button>
          <el-button
            type="text"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['asset:building:update']"
          >{{ t('common.edit') }}</el-button>
          <el-button
            type="text"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['asset:building:delete']"
          >{{ t('common.delete') }}</el-button>
          <el-dropdown @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['asset:building:update']">
            <span class="el-dropdown-link">
              {{ t('common.more') }}<el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="enable" v-if="scope.row.status === 0">{{ t('asset.buildingList.enable') }}</el-dropdown-item>
                <el-dropdown-item command="disable" v-if="scope.row.status === 1">{{ t('asset.buildingList.disable') }}</el-dropdown-item>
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
            <el-form-item :label="t('asset.building.name')" prop="buildingName">
              <el-input v-model="form.buildingName" :placeholder="t('asset.building.namePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.building.code')" prop="buildingCode">
              <el-input v-model="form.buildingCode" :placeholder="t('asset.building.codePlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('asset.building.type')" prop="buildingType">
              <el-select v-model="form.buildingType" :placeholder="t('asset.building.typePlaceholder')">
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
            <el-form-item :label="t('asset.building.floorCount')" prop="floorCount">
              <el-input-number v-model="form.floorCount" :min="0" :max="200" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('asset.building.totalArea')" prop="totalArea">
              <el-input-number v-model="form.totalArea" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.building.constructionYear')" prop="constructionYear">
              <el-date-picker
                v-model="form.constructionYear"
                type="year"
                :placeholder="t('asset.building.yearPlaceholder')"
                value-format="YYYY"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('asset.building.structureType')" prop="structureType">
              <el-input v-model="form.structureType" :placeholder="t('asset.building.structurePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.buildingList.sortOrder')" prop="sortOrder">
              <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('asset.buildingList.address')" prop="address">
              <el-input v-model="form.address" type="textarea" :placeholder="t('asset.form.addressPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('asset.buildingList.remarkLabel')" prop="remark">
              <el-input v-model="form.remark" type="textarea" :placeholder="t('asset.buildingList.remarkPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancel">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 建筑物详情对话框 -->
    <el-dialog :title="t('asset.buildingList.buildingDetail')" v-model="detailOpen" width="600px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('asset.building.name')">{{ form.buildingName }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.building.code')">{{ form.buildingCode }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.building.type')">
          <dict-tag :options="buildingTypeOptions" :value="form.buildingType"/>
        </el-descriptions-item>
        <el-descriptions-item :label="t('asset.building.totalArea')">{{ form.totalArea }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.building.floorCount')">{{ form.floorCount }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.building.constructionYear')">{{ form.constructionYear }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.building.structureType')">{{ form.structureType }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.buildingList.statusLabel')">
          <dict-tag :options="statusOptions" :value="form.status"/>
        </el-descriptions-item>
        <el-descriptions-item :label="t('asset.buildingList.address')" :span="2">{{ form.address }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.buildingList.createTime')">{{ parseTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.buildingList.updateTime')">{{ parseTime(form.updateTime) }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.buildingList.remarkLabel')" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="Building">
import { getBuildingPage, getBuildingList, getBuildingById, createBuilding, updateBuilding, deleteBuilding, deleteBuildings, updateBuildingStatus } from "@/api/asset/building";
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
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
const buildingTypeOptions = computed(() => [
  { label: t('asset.building.typeMall'), value: "MALL" },
  { label: t('asset.building.typeOffice'), value: "OFFICE" },
  { label: t('asset.building.typeResidential'), value: "RESIDENTIAL" },
  { label: t('asset.building.typeHotel'), value: "HOTEL" },
  { label: t('asset.building.typeOther'), value: "OTHER" }
])

// 状态选项
const statusOptions = computed(() => [
  { label: t('asset.floor.statusEnabled'), value: 1 },
  { label: t('asset.floor.statusDisabled'), value: 0 }
])

const data = reactive({
  form: {},
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
  },
});

const { queryParams, form } = toRefs(data);

const rules = computed(() => ({
  buildingName: [
    { required: true, message: t('asset.building.nameRequired'), trigger: "blur" }
  ],
  buildingCode: [
    { required: true, message: t('asset.building.codeRequired'), trigger: "blur" }
  ],
  buildingType: [
    { required: true, message: t('asset.building.typeRequired'), trigger: "change" }
  ],
  floorCount: [
    { required: true, message: t('asset.building.floorCountRequired'), trigger: "blur" }
  ],
  totalArea: [
    { required: true, message: t('asset.building.totalAreaRequired'), trigger: "blur" }
  ]
}))

/** 查询建筑物列表 */
function getList() {
  loading.value = true;
  getBuildingPage(queryParams.value).then(response => {
    buildingList.value = response.data.records;
    total.value = Number(response.data.total) || 0;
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
  title.value = t('asset.buildingList.addBuilding');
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
    title.value = t('asset.buildingList.editBuilding');
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["buildingRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateBuilding(form.value).then(response => {
          proxy.$modal.msgSuccess(t('asset.buildingList.editSuccess'));
          open.value = false;
          getList();
        });
      } else {
        createBuilding(form.value).then(response => {
          proxy.$modal.msgSuccess(t('asset.buildingList.addSuccess'));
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
  proxy.$modal.confirm(t('asset.buildingList.deleteConfirm', { ids: _ids })).then(function() {
    return deleteBuilding(_ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess(t('common.deleteSuccess'));
  }).catch(() => {});
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id;
  if (command === 'enable') {
    updateBuildingStatus(_id, 1).then(response => {
      proxy.$modal.msgSuccess(t('asset.buildingList.enableSuccess'));
      getList();
    });
  } else if (command === 'disable') {
    updateBuildingStatus(_id, 0).then(response => {
      proxy.$modal.msgSuccess(t('asset.buildingList.disableSuccess'));
      getList();
    });
  }
}

getList();
</script>