# 表格组件设计规范

> 本项目表格组件使用标准，所有新增页面**必须**按此规范选型和开发。

## 一、组件选型原则

### 1.1 el-table（简单列表）

**适用场景**：
- 纯展示型列表（品牌管理、合同列表、商户列表等）
- 数据量 < 500 行
- 不需要单元格编辑、导出、打印等高级功能
- CRUD 操作通过弹窗表单完成

**特点**：轻量、与 Element Plus 生态无缝集成、项目中已有大量存量页面。

### 1.2 vxe-table（高级数据表格）

**适用场景**：
- 数据量大（> 500 行，需虚拟滚动）
- 需要行内编辑（单元格点击直接编辑）
- 需要导出 Excel / CSV
- 需要打印功能
- 需要树形表格、行分组、合计行
- 需要列拖拽、冻结列、右键菜单
- 复杂数据展示页（业态规划、落位总览、财务报表、租金台账等）

**特点**：功能全面、内置导出/打印、支持百万行虚拟滚动、官方 Element Plus 渲染插件。

### 1.3 选型决策流程

```
是否需要行内编辑？ ──→ 是 ──→ vxe-table
        │
        否
        │
是否需要导出/打印？ ──→ 是 ──→ vxe-table
        │
        否
        │
数据量 > 500 行？ ──→ 是 ──→ vxe-table
        │
        否
        │
是否需要树形/分组/合计？ ──→ 是 ──→ vxe-table
        │
        否
        │
使用 el-table
```

---

## 二、vxe-table 使用规范

### 2.1 基础用法模板

```vue
<template>
  <div class="page-container">
    <!-- 工具栏 -->
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #buttons>
        <el-button type="primary" @click="handleAdd">
          <template #icon><Plus :size="14" /></template>
          新增
        </el-button>
      </template>
      <template #tools>
        <!-- 全屏按钮（zoom 仅在 vxe-grid 中生效，standalone 需自行实现） -->
        <el-button circle :title="isFullscreen ? '退出全屏' : '全屏'" @click="toggleFullscreen">
          <Minimize v-if="isFullscreen" :size="14" />
          <Maximize v-else :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>

    <!-- 表格 -->
    <vxe-table
      ref="tableRef"
      :data="tableData"
      :export-config="{}"
      :print-config="{}"
      border
      stripe
      show-overflow="tooltip"
      highlight-hover-row
      highlight-current-row
      resizable
      :height="tableHeight"
    >
      <vxe-column type="checkbox" width="50" />
      <vxe-column type="seq" title="序号" width="60" />
      <vxe-column field="name" title="名称" sortable />
      <vxe-column field="status" title="状态" sortable>
        <template #default="{ row }">
          <el-tag :type="getStatusTagType(row.status)">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </vxe-column>
      <vxe-column title="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
        </template>
      </vxe-column>
    </vxe-table>

    <!-- 分页 -->
    <vxe-pager
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'

const tableRef = ref()
const toolbarRef = ref()

// 绑定工具栏到表格（组件挂载后）
nextTick(() => {
  if (tableRef.value && toolbarRef.value) {
    tableRef.value.connect(toolbarRef.value)
  }
})
</script>
```

### 2.2 行内编辑模板

```vue
<vxe-table
  :data="tableData"
  :edit-config="{ trigger: 'click', mode: 'cell', showStatus: true }"
>
  <vxe-column field="name" title="名称" :edit-render="{}">
    <template #edit="{ row }">
      <el-input v-model="row.name" />
    </template>
  </vxe-column>
  <vxe-column field="amount" title="金额" :edit-render="{}">
    <template #edit="{ row }">
      <el-input-number v-model="row.amount" :precision="2" :min="0" />
    </template>
  </vxe-column>
</vxe-table>
```

### 2.3 导出配置

```vue
<vxe-table
  :export-config="{
    types: ['xlsx', 'csv', 'html'],
    modes: ['current', 'all']
  }"
>
```

- `types`：支持的导出格式，默认 `['xlsx', 'csv', 'html']`
- `modes`：`current` 当前页 / `all` 全部数据

### 2.4 打印配置

```vue
<vxe-table :print-config="{}">
```

打印通过工具栏按钮触发，自动生成打印预览窗口。

### 2.5 合计行

```vue
<vxe-table
  show-footer
  :footer-method="footerMethod"
>

<script setup>
const footerMethod = ({ columns, data }) => {
  return [
    columns.map((column, index) => {
      if (index === 0) return '合计'
      if (['amount', 'area'].includes(column.field)) {
        return data.reduce((sum, row) => sum + Number(row[column.field] || 0), 0).toFixed(2)
      }
      return ''
    })
  ]
}
</script>
```

---

## 三、vxe-table 与 el-table 共存规则

1. **不要混用**：同一个页面内只使用一种表格组件，不要在同一页面同时出现 el-table 和 vxe-table。
2. **存量页面不强制迁移**：已有的 el-table 页面继续保留，除非该页面需要新增导出/打印/行内编辑等高级功能。
3. **新建页面**：按选型决策流程判断使用哪种组件。
4. **样式统一**：两种表格组件通过各自的主题覆盖文件（`element-plus-override.scss` 和 `vxe-table-theme.scss`）保持视觉风格一致。

---

## 四、打印功能规范

### 4.1 表格数据打印

使用 **vxe-table 内置打印**，通过工具栏按钮或编程式调用：

```javascript
// 编程式打印
tableRef.value.print({})
```

### 4.2 非表格内容打印（合同、报告、表单等）

使用 **vue-print-next**，两种调用方式：

#### 指令方式

```vue
<template>
  <el-button v-print="printConfig">打印</el-button>
  <div id="printArea">
    <!-- 需要打印的内容 -->
  </div>
</template>

<script setup>
const printConfig = {
  id: 'printArea',
  popTitle: '打印预览',
  noPrintSelector: ['.no-print'],
}
</script>
```

#### 编程式调用

```javascript
import { VuePrintNext } from 'vue-print-next'

function handlePrint() {
  new VuePrintNext({
    el: '#printArea',
    popTitle: '合同打印',
    noPrintSelector: '.no-print, .el-pagination',
  })
}
```

### 4.3 打印样式约定

- 需要在打印时隐藏的元素加 class `no-print`
- 打印时工具栏、分页器自动隐藏（已在 `vxe-table-theme.scss` 中配置 `@media print`）
- 合同等正式文档打印需提供独立的打印模板组件

---

## 五、表格通用属性清单

以下属性在 vxe-table 中**默认开启**（已在 `plugins/vxe-table.js` 全局配置）：

| 属性 | 默认值 | 说明 |
|------|--------|------|
| border | true | 显示边框 |
| stripe | true | 斑马纹 |
| show-overflow | tooltip | 内容溢出显示 tooltip |
| highlight-hover-row | true | 行悬停高亮 |
| highlight-current-row | true | 当前行高亮 |
| resizable | true | 列宽可拖拽 |
| auto-resize | true | 自适应容器尺寸 |
| size | medium | 尺寸 |
| align | center | 对齐方式 |

以下属性**按需开启**：

| 属性 | 说明 | 使用方式 |
|------|------|---------|
| sortable | 列排序 | 在 `<vxe-column>` 上加 `sortable` |
| :filters | 列筛选 | 在 `<vxe-column>` 上配置 `:filters` |
| :edit-render | 行内编辑 | 在 `<vxe-column>` 上配置 `:edit-render` |
| show-footer | 合计行 | 在 `<vxe-table>` 上加 `show-footer` + `:footer-method` |
| tree-config | 树形结构 | 在 `<vxe-table>` 上配置 `:tree-config` |
| :export-config | 导出 | 在 `<vxe-table>` 上加 `:export-config="{}"` |
| :print-config | 打印 | 在 `<vxe-table>` 上加 `:print-config="{}"` |

---

## 六、el-table 增强属性

存量 el-table 页面可按需添加以下属性提升体验：

| 属性 | 说明 | 使用方式 |
|------|------|---------|
| sortable | 列排序 | `<el-table-column sortable>` |
| :sortable="'custom'" | 远程排序 | 配合 `@sort-change` 事件 |
| resizable | 列宽拖拽 | `<el-table-column resizable>` |
| show-summary | 合计行 | `<el-table show-summary :summary-method="...">` |
| stripe | 斑马纹 | `<el-table stripe>` |
| :default-sort | 默认排序 | `<el-table :default-sort="{ prop: 'date', order: 'descending' }">` |

---

## 七、自查清单

新建包含表格的页面时，逐项检查：

- [ ] 是否按选型决策流程选择了正确的表格组件
- [ ] vxe-table 是否正确绑定了工具栏（`connect(toolbarRef)`）
- [ ] 需要导出/打印的表格是否配置了 `:export-config` / `:print-config`
- [ ] 表格高度是否设置（避免全表格渲染导致性能问题）
- [ ] 行内编辑场景是否配置了 `:edit-config`
- [ ] 金额/面积等数值列是否右对齐（`align="right"`）
- [ ] 操作列是否 `fixed="right"`
- [ ] 分页组件参数是否正确绑定
- [ ] Dialog 内的 vxe-table 是否设置了合适的高度
