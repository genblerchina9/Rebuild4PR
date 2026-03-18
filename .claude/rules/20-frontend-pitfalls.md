# 前端开发常见问题规避清单

> 本项目反复出现的前端问题总结，开发新功能页面时**必须**逐条检查。

## 1. Dialog 内弹出层被遮挡（z-index 问题）

**现象**：`el-dialog` 内的 `el-select`、`el-date-picker`、`el-cascader`、`el-tree-select` 等组件的下拉弹出层不可见或被 dialog 遮罩层挡住。

**原因**：Element Plus 的弹出层默认 `teleported=true`，会将 popper 挂载到 `<body>`。当 dialog 遮罩层的 z-index 高于 popper 时，下拉框被挡在后面。

**规则**：在 `el-dialog` 内使用以下组件时，**必须**添加 `:teleported="false"`：

```vue
<!-- el-select -->
<el-select v-model="xxx" :teleported="false">

<!-- el-date-picker / el-time-picker -->
<el-date-picker v-model="xxx" :teleported="false" />

<!-- el-cascader -->
<el-cascader v-model="xxx" :teleported="false" />

<!-- el-tree-select -->
<el-tree-select v-model="xxx" :teleported="false" />

<!-- el-popover / el-tooltip（如果在 dialog 内使用） -->
<el-popover :teleported="false">
```

**适用范围**：所有嵌套在 `el-dialog`、`el-drawer` 内的带弹出层的组件。

---

## 1.5 el-table 内下拉框被裁剪（overflow 问题）

**现象**：`el-table` 单元格内的 `el-select` 下拉选项不可见，点击下拉箭头后箭头翻转但无选项显示。

**原因**：全局样式 `element-plus-override.scss` 中 `.el-table` 设置了 `overflow: hidden`（用于实现圆角边框）。如果使用 `:teleported="false"`，下拉 popper 会被渲染在 table 内部而被裁剪。

**解决方案**：在 `el-table` 内使用下拉组件时，**必须**使用 `popper-class` 设置高 z-index，**不要**使用 `:teleported="false"`：

```vue
<!-- ✅ 正确：使用 popper-class -->
<el-select v-model="xxx" popper-class="table-inner-popper">
  <el-option ... />
</el-select>

<!-- ❌ 错误：teleported="false" 会被 overflow:hidden 裁剪 -->
<el-select v-model="xxx" :teleported="false">
```

**全局样式**（已在组件中添加）：
```scss
<style lang="scss">
.table-inner-popper {
  z-index: 9999 !important;
}
</style>
```

**适用范围**：所有嵌套在 `el-table`、`vxe-table` 内的带弹出层的组件。

---

## 2. 图标库使用错误

**现象**：控制台报 `Failed to resolve component: OfficeBuilding` 等图标组件警告。

**原因**：本项目**统一使用 Lucide Icons**（`lucide-vue-next`），不使用 Element Plus Icons（`@element-plus/icons-vue`）。图标在 `main.js` 中全局注册。

**规则**：
- 使用图标时，查阅 `main.js` 中 `commonLucideIcons` 列表确认图标名称
- **不要**使用 Element Plus 的图标名（如 `OfficeBuilding`、`MoreFilled`、`ArrowDown`）
- 对应关系示例：
  | Element Plus 图标 | Lucide 图标 |
  |-------------------|-------------|
  | OfficeBuilding | Building2 |
  | MoreFilled | MoreVertical |
  | Search | Search |
  | Plus | Plus |
- 如需在局部使用未全局注册的 Element Plus 图标（如部分存量代码），**必须**在 `<script>` 中手动 import：
  ```js
  import { ArrowDown } from '@element-plus/icons-vue'
  ```

---

## 3. 事件处理中的空值保护

**现象**：`Cannot read properties of null (reading 'id')` 等空指针错误。

**原因**：组件 emit 事件时传递 `null`（如新增场景），父组件未做空值判断直接访问属性。

**规则**：
- 事件处理函数中，如果参数可能为 `null`（新增 vs 编辑场景），**必须**使用可选链：
  ```js
  // 正确
  function handleEdit(item) {
    formRef.value?.open(item?.id || null)
  }

  // 错误
  function handleEdit(item) {
    formRef.value?.open(item.id)  // item 为 null 时崩溃
  }
  ```

---

## 4. 雪花 ID 精度丢失（Long → String）

**现象**：后端使用雪花算法（`IdType.ASSIGN_ID`）生成的 ID 是 19 位 Long 值（如 `2021140761199144962`），前端接收后变成错误数值（如 `2021140761199145000`），导致后续 API 请求找不到对应数据。

**原因**：JavaScript 的 `Number.MAX_SAFE_INTEGER` 为 `9007199254740991`（16位），超过此范围的整数会丢失精度。

**已有全局修复**（勿删除）：
- **后端**：`JacksonConfig.java` 中已配置 `Long/long` 全局序列化为 String
- **前端**：所有接收 ID 的 prop 类型应声明为 `[String, Number]`

**规则**：
- 新建实体类使用 `IdType.ASSIGN_ID` 时，无需额外处理（全局配置已覆盖）
- 新建前端组件接收 ID 类型的 prop 时，**必须**使用 `[String, Number]`：
  ```js
  // 正确
  props: {
    buildingId: { type: [String, Number], default: null },
    floorId: { type: [String, Number], default: null }
  }

  // 错误
  props: {
    buildingId: { type: Number, default: null }  // 收到字符串会报 warning
  }
  ```
- ID 比较时使用 `==` 或先转换类型，不要用 `===` 比较 String 和 Number

---

## 5. Dialog 使用 append-to-body 后 scoped 样式失效

**现象**：el-dialog 设置 `append-to-body` 后，scoped 样式中对 `.el-dialog`、`.el-dialog__body` 等的样式不生效。

**原因**：`append-to-body` 会把 dialog 移动到 `<body>` 下，脱离了组件的 DOM 树，导致 scoped 样式的选择器无法匹配。

**错误示例**：
```vue
<el-dialog class="my-dialog" append-to-body>
  ...
</el-dialog>

<style lang="scss" scoped>
.my-dialog {
  :deep(.el-dialog) {
    max-height: 80vh;  /* 不生效！ */
  }
}
</style>
```

**正确做法**：使用非 scoped 的全局样式块：
```vue
<el-dialog class="my-dialog" append-to-body>
  ...
</el-dialog>

<!-- 组件内部样式用 scoped -->
<style lang="scss" scoped>
.content { ... }
</style>

<!-- dialog 样式用全局样式（不带 scoped） -->
<style lang="scss">
.my-dialog {
  .el-dialog {
    max-height: 80vh !important;
    margin-top: 10vh !important;
    display: flex;
    flex-direction: column;
  }
  .el-dialog__body {
    max-height: calc(80vh - 120px) !important;
    overflow-y: auto !important;
    flex: 1;
  }
}
</style>
```

**适用范围**：所有使用 `append-to-body` 的 el-dialog、el-drawer 组件。

---

## 6. 新建页面自查清单

每次创建新的功能页面时，提交前逐项检查：

- [ ] Dialog/Drawer 内的 select、date-picker、cascader 等是否加了 `:teleported="false"`
- [ ] 图标是否使用 Lucide Icons（查 `main.js` 注册列表）
- [ ] 事件处理函数是否处理了 `null` 参数场景
- [ ] 接收 ID 的 prop 类型是否为 `[String, Number]`（不能只写 `Number`）
- [ ] 权限指令 `v-hasPermi` 是否配置正确
- [ ] API 调用的错误处理是否完整（`.catch` 或 `try/catch`）
