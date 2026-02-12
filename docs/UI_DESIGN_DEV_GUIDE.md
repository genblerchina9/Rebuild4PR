# UI设计规范 - 新功能开发指南

> 小函购物中心运营管理系统 - 按设计规范开发新功能的完整指南

**适用场景**：新功能页面/组件开发
**规范版本**：v1.1.0
**更新日期**：2026-02-09

**版本历史**：
- v1.1.0: 添加Link按钮组件使用规范，完善图标系统说明
- v1.0.0: 初始版本

---

## 目录

1. [开发前准备](#1-开发前准备)
2. [页面结构模板](#2-页面结构模板)
3. [常用组件代码](#3-常用组件代码)
4. [样式编写规范](#4-样式编写规范)
5. [完整示例](#5-完整示例)
6. [检查清单](#6-检查清单)

---

## 1. 开发前准备

### 1.1 阅读设计规范

在开始开发前，请确保已阅读：
- 📄 `docs/UI_DESIGN_STANDARD.md` - 官方设计规范
- 📋 `docs/UI_DESIGN_QUICK_REFERENCE.md` - 快速参考

### 1.2 确认页面类型

确定你要开发的页面类型：

| 类型 | 示例 | 特点 |
|------|------|------|
| 列表页 | 用户管理、商户列表 | 表格 + 搜索 + 操作 |
| 表单页 | 新增用户、编辑商户 | 表单 + 验证 + 提交 |
| 详情页 | 用户详情、合同详情 | 信息展示 + 操作 |
| 统计页 | Dashboard、数据报表 | 图表 + 统计卡片 |

### 1.3 准备开发环境

```bash
# 确保在正确的目录
cd D:\Rebuild4PR\frontend

# 安装依赖（如有新增）
npm install

# 启动开发服务器
npm run dev
```

---

## 2. 页面结构模板

### 2.1 标准列表页结构

```vue
<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <h1 class="page-title">页面标题</h1>
      <el-button type="primary" @click="handleAdd">
        <Icon name="Plus" :size="16" />
        新增
      </el-button>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :model="searchForm" :inline="true">
        <el-form-item label="名称">
          <el-input v-model="searchForm.name" placeholder="请输入" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="请选择" clearable>
            <el-option label="全部" :value="null" />
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="16" />
            搜索
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card">
      <el-table :data="tableData" border v-loading="loading">
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="code" label="编码" />
        <el-table-column label="状态">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">
              <Icon name="Edit" :size="14" />
              编辑
            </el-button>
            <el-button link type="danger" @click="handleDelete(row)">
              <Icon name="Trash2" :size="14" />
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
        />
      </div>
    </el-card>

    <!-- 弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="520px"
      @close="handleDialogClose"
    >
      <el-form :model="formData" :rules="formRules" ref="formRef" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="编码" prop="code">
          <el-input v-model="formData.code" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="formData.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'

// ===== 响应式数据 =====
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('新增')
const formRef = ref()

// 搜索表单
const searchForm = reactive({
  name: '',
  status: null
})

// 分页
const pagination = reactive({
  page: 1,
  size: 20,
  total: 0
})

// 表格数据
const tableData = ref([])

// 表单数据
const formData = reactive({
  id: null,
  name: '',
  code: '',
  status: 1
})

// 表单验证规则
const formRules = {
  name: [
    { required: true, message: '请输入名称', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入编码', trigger: 'blur' }
  ]
}

// ===== 方法 =====
// 获取列表数据
const getList = async () => {
  loading.value = true
  try {
    // TODO: 调用接口获取数据
    const params = {
      ...searchForm,
      page: pagination.page,
      size: pagination.size
    }
    // const res = await api.getList(params)
    // tableData.value = res.data.list
    // pagination.total = res.data.total

    // 模拟数据
    tableData.value = [
      { id: 1, name: '测试数据', code: 'TEST001', status: 1, createTime: '2026-02-09 12:00:00' }
    ]
    pagination.total = 1
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  getList()
}

// 重置
const handleReset = () => {
  Object.assign(searchForm, {
    name: '',
    status: null
  })
  handleSearch()
}

// 新增
const handleAdd = () => {
  dialogTitle.value = '新增'
  dialogVisible.value = true
  Object.assign(formData, {
    id: null,
    name: '',
    code: '',
    status: 1
  })
}

// 编辑
const handleEdit = (row) => {
  dialogTitle.value = '编辑'
  dialogVisible.value = true
  Object.assign(formData, row)
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm('确定要删除吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    // TODO: 调用删除接口
    ElMessage.success('删除成功')
    getList()
  })
}

// 提交表单
const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    // TODO: 调用保存接口
    ElMessage.success(formData.id ? '编辑成功' : '新增成功')
    dialogVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}

// 关闭弹窗
const handleDialogClose = () => {
  formRef.value?.resetFields()
}

// 分页变化
const handlePageChange = (page) => {
  pagination.page = page
  getList()
}

const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
  getList()
}

// ===== 生命周期 =====
onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: var(--content-padding);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-lg);
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin: 0;
}

.search-card {
  margin-bottom: var(--space-md);
}

.table-card {
  :deep(.el-card__body) {
    padding: 0;
  }
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: var(--space-md) var(--space-lg);
}
</style>
```

### 2.2 标准表单页结构

```vue
<template>
  <div class="page-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/list' }">返回列表</el-breadcrumb-item>
        <el-breadcrumb-item>{{ isEdit ? '编辑' : '新增' }}</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 表单卡片 -->
    <el-card class="form-card">
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        class="form-content"
      >
        <!-- 基本信息 -->
        <div class="form-section">
          <h3 class="section-title">基本信息</h3>
          <el-form-item label="名称" prop="name">
            <el-input v-model="formData.name" placeholder="请输入" />
          </el-form-item>
          <el-form-item label="编码" prop="code">
            <el-input v-model="formData.code" placeholder="请输入" />
          </el-form-item>
        </div>

        <!-- 详细信息 -->
        <div class="form-section">
          <h3 class="section-title">详细信息</h3>
          <el-form-item label="描述" prop="description">
            <el-input
              v-model="formData.description"
              type="textarea"
              :rows="4"
              placeholder="请输入"
            />
          </el-form-item>
        </div>

        <!-- 操作按钮 -->
        <div class="form-actions">
          <el-button @click="handleBack">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            保存
          </el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => !!route.params.id)
const formRef = ref()
const submitting = ref(false)

const formData = reactive({
  id: null,
  name: '',
  code: '',
  description: ''
})

const formRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入编码', trigger: 'blur' }]
}

// 获取详情
const getDetail = async () => {
  if (!isEdit.value) return
  // TODO: 调用接口获取详情
}

// 提交
const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    // TODO: 调用保存接口
    ElMessage.success('保存成功')
    handleBack()
  } finally {
    submitting.value = false
  }
}

// 返回
const handleBack = () => {
  router.back()
}

onMounted(() => {
  getDetail()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: var(--content-padding);
  max-width: 800px;
}

.page-header {
  margin-bottom: var(--space-lg);
}

.form-card {
  :deep(.el-card__body) {
    padding: var(--space-xl);
  }
}

.form-section {
  margin-bottom: var(--space-xl);

  &:last-child {
    margin-bottom: 0;
  }
}

.section-title {
  font-size: var(--font-size-card-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin: 0 0 var(--space-md) 0;
  padding-bottom: var(--space-sm);
  border-bottom: 1px solid var(--border-light);
}

.form-actions {
  display: flex;
  gap: var(--space-sm);
  padding-top: var(--space-lg);
  border-top: 1px solid var(--border-light);
}
</style>
```

---

## 3. 常用组件代码

### 3.1 按钮组件

#### 3.1.1 常规按钮

用于页面主要操作，如新增、保存、提交等。

```vue
<!-- 主按钮（主要操作） -->
<el-button type="primary" @click="handleAdd">
  <Icon name="Plus" :size="16" />
  新增
</el-button>

<!-- 默认按钮（次要操作） -->
<el-button @click="handleCancel">取消</el-button>

<!-- 成功按钮 -->
<el-button type="success" @click="handleApprove">
  <Icon name="Check" :size="16" />
  通过
</el-button>

<!-- 警告按钮 -->
<el-button type="warning" @click="handleReset">
  <Icon name="RotateCcw" :size="16" />
  重置
</el-button>

<!-- 危险按钮 -->
<el-button type="danger" @click="handleDelete">
  <Icon name="Trash2" :size="16" />
  删除
</el-button>
```

#### 3.1.2 Link 按钮（表格操作列）

**专门用于表格操作列中的编辑、删除等操作。**

```vue
<!-- 表格操作列 - 标准用法 -->
<el-table-column label="操作" width="200" fixed="right">
  <template #default="{ row }">
    <!-- 主要操作（编辑） -->
    <el-button link type="primary" @click="handleEdit(row)">
      <Icon name="Edit" :size="14" />
      编辑
    </el-button>

    <!-- 次要操作 -->
    <el-button link @click="handleView(row)">
      <Icon name="Eye" :size="14" />
      查看
    </el-button>

    <!-- 危险操作（删除） -->
    <el-button link type="danger" @click="handleDelete(row)">
      <Icon name="Trash2" :size="14" />
      删除
    </el-button>
  </template>
</el-table-column>
```

**Link 按钮样式规范：**

| 属性 | 值 | 说明 |
|------|-----|------|
| `link` | 必须添加 | 标识为link按钮 |
| `type="primary"` | 主要操作 | 编辑、详情等 |
| `type="danger"` | 危险操作 | 删除、禁用等 |
| `type="success"` | 成功操作 | 启用、通过等 |
| `type="warning"` | 警告操作 | 重置、撤回等 |
| `type="info"` | 信息操作 | 查看、日志等 |
| 无 `type` | 默认操作 | 次要操作 |

**图标和文字规范：**

```vue
<!-- ✅ 正确 - 图标和文字都放在按钮内 -->
<el-button link type="primary" @click="handleEdit(row)">
  <Icon name="Edit" :size="14" />
  编辑
</el-button>

<!-- ❌ 错误 - 不要单独使用图标按钮 -->
<el-button link type="primary" @click="handleEdit(row)">
  <Icon name="Edit" :size="14" />
</el-button>

<!-- ❌ 错误 - 图标不要放在外面 -->
<Icon name="Edit" :size="14" />
<el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
```

**小尺寸 Link 按钮：**

```vue
<!-- 小尺寸 link 按钮 -->
<el-button link type="primary" size="small" @click="handleEdit(row)">
  <Icon name="Edit" :size="12" />
  编辑
</el-button>
```

#### 3.1.3 按钮组

```vue
<div class="action-buttons">
  <el-button type="primary" @click="handleSave">
    <Icon name="Save" :size="16" />
    保存
  </el-button>
  <el-button @click="handleCancel">取消</el-button>
</div>
```

---

### 3.2 统计卡片

```vue
<template>
  <el-card class="stat-card">
    <div class="stat-content">
      <div class="stat-icon" :class="`stat-icon-${type}`">
        <Icon :name="icon" :size="24" />
      </div>
      <div class="stat-info">
        <div class="stat-label">{{ label }}</div>
        <div class="stat-value">{{ value }}</div>
        <div v-if="trend" class="stat-trend" :class="`trend-${trendType}`">
          <Icon :name="trendType === 'up' ? 'TrendingUp' : 'TrendingDown'" :size="14" />
          <span>{{ trend }}</span>
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { defineProps } from 'vue'
import Icon from '@/components/Icon/index.vue'

defineProps({
  type: {
    type: String,
    default: 'primary',
    validator: (v) => ['primary', 'success', 'warning', 'danger'].includes(v)
  },
  icon: String,
  label: String,
  value: [String, Number],
  trend: String,
  trendType: {
    type: String,
    default: 'up',
    validator: (v) => ['up', 'down'].includes(v)
  }
})
</script>

<style lang="scss" scoped>
.stat-card {
  :deep(.el-card__body) {
    padding: var(--space-lg);
  }
}

.stat-content {
  display: flex;
  align-items: center;
  gap: var(--space-md);
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: var(--radius-base);
  display: flex;
  align-items: center;
  justify-content: center;

  &.stat-icon-primary {
    background: var(--primary-lightest);
    color: var(--primary);
  }

  &.stat-icon-success {
    background: var(--success-alpha);
    color: var(--success);
  }

  &.stat-icon-warning {
    background: var(--warning-alpha);
    color: var(--warning);
  }

  &.stat-icon-danger {
    background: var(--danger-alpha);
    color: var(--danger);
  }
}

.stat-info {
  flex: 1;
}

.stat-label {
  font-size: var(--font-size-secondary);
  color: var(--text-secondary);
  margin-bottom: var(--space-xs);
}

.stat-value {
  font-size: var(--font-size-stat);
  font-weight: var(--font-weight-bold);
  font-family: var(--font-family-number);
  color: var(--text-primary);
  line-height: 1.2;
}

.stat-trend {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: var(--font-size-secondary);
  margin-top: var(--space-xs);

  &.trend-up {
    color: var(--success);
  }

  &.trend-down {
    color: var(--danger);
  }
}
</style>
```

### 3.2 操作按钮组

```vue
<template>
  <div class="action-buttons">
    <el-button
      v-for="btn in buttons"
      :key="btn.key"
      :type="btn.type || 'default'"
      :link="btn.link"
      :icon="btn.icon"
      :disabled="btn.disabled"
      @click="handleClick(btn)"
    >
      <Icon v-if="btn.iconName" :name="btn.iconName" :size="14" />
      {{ btn.label }}
    </el-button>
  </div>
</template>

<script setup>
import { defineProps, defineEmits } from 'vue'
import Icon from '@/components/Icon/index.vue'

defineProps({
  buttons: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['click'])

const handleClick = (btn) => {
  emit('click', btn.key, btn)
}
</script>

<style lang="scss" scoped>
.action-buttons {
  display: flex;
  gap: var(--space-xs);
}
</style>
```

---

## 4. 样式编写规范

### 4.1 使用 CSS 变量

```scss
// ✅ 正确 - 使用 CSS 变量
.component {
  color: var(--text-primary);
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: var(--space-md);
  box-shadow: var(--shadow-sm);
}

// ❌ 错误 - 硬编码
.component {
  color: #333333;
  background: #ffffff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}
```

### 4.2 覆盖 Element Plus 样式

```vue
<style lang="scss" scoped>
// ✅ 正确 - 使用 :deep()
:deep(.el-button) {
  border-radius: var(--radius-sm);
}

// ❌ 错误 - 全局修改
.el-button {
  border-radius: 2px;
}
</style>
```

### 4.3 使用工具类

```vue
<template>
  <!-- ✅ 推荐 - 使用工具类 -->
  <div class="flex justify-between items-center p-4 bg-card rounded-lg gap-4">
    <span class="text-lg font-semibold text-primary">标题</span>
    <span class="text-sm text-secondary">说明</span>
  </div>

  <!-- ❌ 不推荐 - 重复写样式 -->
  <div style="display: flex; justify-content: space-between; padding: 16px;">
</template>
```

---

## 5. 完整示例

参考以下完整示例页面：

- 列表页：`src/views/user/index.vue`
- 表单页：`src/views/user/form.vue`
- 详情页：`src/views/user/detail.vue`

---

## 6. 检查清单

开发完成后，使用以下清单自查：

### 6.1 功能检查

- [ ] 页面功能完整可用
- [ ] 表单验证正确
- [ ] 加载状态显示
- [ ] 错误处理完整
- [ ] 空状态提示

### 6.2 样式检查

- [ ] 使用 CSS 变量（无硬编码颜色）
- [ ] 使用 Element Plus 组件
- [ ] 图标使用 Icon 组件（Lucide）
- [ ] 响应式适配
- [ ] 交互状态（hover/active/disabled）

### 6.3 代码检查

- [ ] 代码格式正确
- [ ] 注释完整
- [ ] 无 console.log
- [ ] 无未使用的变量/导入
- [ ] 符合项目代码规范

---

**相关文档**：
- 📄 `docs/UI_DESIGN_STANDARD.md` - 官方设计规范
- 📋 `docs/UI_DESIGN_QUICK_REFERENCE.md` - 快速参考
- ✅ `docs/UI_DESIGN_CODE_REVIEW_CHECKLIST.md` - Code Review 检查清单
