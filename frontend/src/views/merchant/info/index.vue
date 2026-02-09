<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="请输入商户名称/编码/联系人"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="handleQuery">搜索</el-button>
        <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          :icon="Plus"
          @click="handleAdd"
          v-hasPermi="['merchant:info:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          :disabled="multiple"
          @click="handleBatchDelete"
          v-hasPermi="['merchant:info:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          :icon="showSearch ? 'View' : 'Hide'"
          @click="showSearch = !showSearch"
        >{{ showSearch ? '隐藏搜索' : '显示搜索' }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="merchantList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="商户名称" align="center" prop="merchantName" />
      <el-table-column label="商户编码" align="center" prop="merchantCode" />
      <el-table-column label="商户等级" align="center" prop="merchantLevel">
        <template #default="scope">
          <el-tag :type="getMerchantLevelType(scope.row.merchantLevel)">
            {{ getMerchantLevelLabel(scope.row.merchantLevel) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="联系人" align="center" prop="contactPerson" />
      <el-table-column label="联系电话" align="center" prop="contactPhone" />
      <el-table-column label="首选" align="center" prop="isPreferred" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.isPreferred === 1 ? 'success' : 'info'" size="small">
            {{ scope.row.isPreferred === 1 ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备选" align="center" prop="isAlternative" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.isAlternative === 1 ? 'warning' : 'info'" size="small">
            {{ scope.row.isAlternative === 1 ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ formatDateTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="280" fixed="right">
        <template #default="scope">
          <el-button
            link
            type="primary"
            :icon="View"
            @click="handleView(scope.row)"
            v-hasPermi="['merchant:info:query']"
          >详情</el-button>
          <el-button
            link
            type="primary"
            :icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['merchant:info:edit']"
          >修改</el-button>
          <el-button
            link
            type="danger"
            :icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['merchant:info:remove']"
          >删除</el-button>
          <el-dropdown @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['merchant:info:edit']">
            <el-button link type="primary">
              更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="enable" v-if="scope.row.status === 0">启用</el-dropdown-item>
                <el-dropdown-item command="disable" v-if="scope.row.status === 1">禁用</el-dropdown-item>
                <el-dropdown-item command="setPreferred" v-if="scope.row.isPreferred === 0">设为首选</el-dropdown-item>
                <el-dropdown-item command="cancelPreferred" v-if="scope.row.isPreferred === 1">取消首选</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 添加或修改商户对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body destroy-on-close>
      <el-form ref="merchantRef" :model="form" :rules="rules" label-width="100px">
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
            <el-form-item label="商户等级" prop="merchantLevel">
              <el-select v-model="form.merchantLevel" placeholder="请选择商户等级" style="width: 100%" :teleported="false">
                <el-option
                  v-for="dict in merchantLevelOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属行业" prop="industryId">
              <el-select v-model="form.industryId" placeholder="请选择所属行业" style="width: 100%" :teleported="false">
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
          <el-col :span="12">
            <el-form-item label="创立年份" prop="foundingYear">
              <el-input-number v-model="form.foundingYear" :min="1900" :max="2100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="总部地址" prop="headquarters">
              <el-input v-model="form.headquarters" placeholder="请输入总部地址" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="商户介绍" prop="merchantDescription">
              <el-input v-model="form.merchantDescription" type="textarea" :rows="2" placeholder="请输入商户介绍" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="官网地址" prop="website">
              <el-input v-model="form.website" placeholder="请输入官网地址" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="首选商户" prop="isPreferred">
              <el-switch v-model="form.isPreferred" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="备选商户" prop="isAlternative">
              <el-switch v-model="form.isAlternative" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="显示排序" prop="sortOrder">
              <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" style="width: 100%" />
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
        <el-row>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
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

    <!-- 商户详情对话框 -->
    <el-dialog title="商户详情" v-model="detailOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="商户名称">{{ form.merchantName }}</el-descriptions-item>
        <el-descriptions-item label="商户编码">{{ form.merchantCode }}</el-descriptions-item>
        <el-descriptions-item label="商户等级">
          <el-tag :type="getMerchantLevelType(form.merchantLevel)">
            {{ getMerchantLevelLabel(form.merchantLevel) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="所属行业">{{ form.industryName }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ form.contactPerson }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ form.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="联系邮箱" :span="2">{{ form.contactEmail }}</el-descriptions-item>
        <el-descriptions-item label="创立年份">{{ form.foundingYear }}</el-descriptions-item>
        <el-descriptions-item label="总部地址" :span="2">{{ form.headquarters }}</el-descriptions-item>
        <el-descriptions-item label="官网地址" :span="2">{{ form.website }}</el-descriptions-item>
        <el-descriptions-item label="商户介绍" :span="2">{{ form.merchantDescription }}</el-descriptions-item>
        <el-descriptions-item label="首选商户">
          <el-tag :type="form.isPreferred === 1 ? 'success' : 'info'">
            {{ form.isPreferred === 1 ? '是' : '否' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="备选商户">
          <el-tag :type="form.isAlternative === 1 ? 'warning' : 'info'">
            {{ form.isAlternative === 1 ? '是' : '否' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="form.status === 1 ? 'success' : 'danger'">
            {{ form.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDateTime(form.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ form.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantInfo">
import { ref, reactive, toRefs } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Delete, Edit, View, ArrowDown } from '@element-plus/icons-vue'
import { getMerchantPage, getMerchantById, createMerchant, updateMerchant, deleteMerchant, updateMerchantStatus } from "@/api/merchant/info"

// 表单引用
const merchantRef = ref(null)
const queryFormRef = ref(null)

const merchantList = ref([])
const open = ref(false)
const detailOpen = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")

// 商户等级选项
const merchantLevelOptions = ref([
  { label: "国际商户", value: "INTERNATIONAL", type: "danger" },
  { label: "国内商户", value: "NATIONAL", type: "warning" },
  { label: "普通商户", value: "ORDINARY", type: "info" }
])

// 行业选项
const industryOptions = ref([
  { id: 1, name: "餐饮" },
  { id: 2, name: "零售" },
  { id: 3, name: "娱乐" },
  { id: 4, name: "服务" },
  { id: 5, name: "儿童" },
  { id: 6, name: "其他" }
])

// 初始表单数据
const initFormData = () => ({
  id: null,
  merchantName: null,
  merchantCode: null,
  merchantLevel: "ORDINARY",
  merchantLogo: null,
  industryId: null,
  merchantDescription: null,
  headquarters: null,
  foundingYear: null,
  contactPerson: null,
  contactPhone: null,
  contactEmail: null,
  website: null,
  cooperationCases: null,
  isPreferred: 0,
  isAlternative: 0,
  sortOrder: 0,
  status: 1,
  remark: null,
  industryName: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null
  },
  rules: {
    merchantName: [
      { required: true, message: "商户名称不能为空", trigger: "blur" }
    ],
    merchantCode: [
      { required: true, message: "商户编码不能为空", trigger: "blur" }
    ],
    merchantLevel: [
      { required: true, message: "商户等级不能为空", trigger: "change" }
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
})

const { queryParams, form, rules } = toRefs(data)

// 格式化日期时间
function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

// 获取商户等级标签
function getMerchantLevelLabel(value) {
  const option = merchantLevelOptions.value.find(item => item.value === value)
  return option ? option.label : value
}

// 获取商户等级标签类型
function getMerchantLevelType(value) {
  const option = merchantLevelOptions.value.find(item => item.value === value)
  return option ? option.type : 'info'
}

/** 查询商户列表 */
function getList() {
  loading.value = true
  getMerchantPage(queryParams.value).then(response => {
    merchantList.value = response.data?.records || []
    total.value = response.data?.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = initFormData()
  if (merchantRef.value) {
    merchantRef.value.resetFields()
  }
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.page = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.page = 1
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加商户"
}

/** 详情按钮操作 */
function handleView(row) {
  reset()
  const _id = row.id
  getMerchantById(_id).then(response => {
    form.value = response.data
    const industry = industryOptions.value.find(item => item.id === form.value.industryId)
    form.value.industryName = industry ? industry.name : ''
    detailOpen.value = true
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id
  getMerchantById(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改商户"
  })
}

/** 提交按钮 */
function submitForm() {
  merchantRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateMerchant(form.value).then(() => {
          ElMessage.success("修改成功")
          open.value = false
          getList()
        })
      } else {
        createMerchant(form.value).then(() => {
          ElMessage.success("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _id = row.id
  ElMessageBox.confirm('是否确认删除该商户？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return deleteMerchant(_id)
  }).then(() => {
    getList()
    ElMessage.success("删除成功")
  }).catch(() => {})
}

/** 批量删除 */
function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning("请选择要删除的数据")
    return
  }
  ElMessageBox.confirm('是否确认删除选中的商户？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    // 逐个删除
    const promises = ids.value.map(id => deleteMerchant(id))
    return Promise.all(promises)
  }).then(() => {
    getList()
    ElMessage.success("删除成功")
  }).catch(() => {})
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id
  if (command === 'enable') {
    updateMerchantStatus(_id, 1).then(() => {
      ElMessage.success("启用成功")
      getList()
    })
  } else if (command === 'disable') {
    updateMerchantStatus(_id, 0).then(() => {
      ElMessage.success("禁用成功")
      getList()
    })
  } else if (command === 'setPreferred') {
    const merchant = { ...row, isPreferred: 1 }
    updateMerchant(merchant).then(() => {
      ElMessage.success("设置成功")
      getList()
    })
  } else if (command === 'cancelPreferred') {
    const merchant = { ...row, isPreferred: 0 }
    updateMerchant(merchant).then(() => {
      ElMessage.success("取消成功")
      getList()
    })
  }
}

// 初始化加载数据
getList()
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
.dialog-footer {
  text-align: right;
}
</style>
