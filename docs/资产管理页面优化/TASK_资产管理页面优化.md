# TASK - 资产管理页面优化

## 任务依赖图

```mermaid
graph TD
    T1[T1: 创建FloorTabSelector组件]
    T2[T2: 创建AssetTable组件]
    T3[T3: 增强AssetVisual画布功能]
    T4[T4: 创建AssetManagePanel组件]
    T5[T5: 重构index.vue布局]
    T6[T6: 集成测试和修复]

    T1 --> T4
    T2 --> T4
    T3 --> T4
    T4 --> T5
    T5 --> T6
```

## 任务列表

---

### T1: 创建 FloorTabSelector 组件

**复杂度**: 中等

**输入契约**:
- 现有 `FloorPanel.vue` 作为参考
- `@/api/asset/floor.js` API 接口

**输出契约**:
- 新文件 `components/FloorTabSelector.vue`
- 支持 v-model 绑定楼层ID
- emit: `update:modelValue`, `add-floor`, `edit-floor`, `delete-floor`
- expose: `refresh()`

**实现约束**:
- 使用 `el-tabs` 组件，type="card"
- Tab 显示楼层号 (如 "1F", "B1")
- 右键或下拉菜单支持编辑/删除
- 超过8个楼层支持滚动

**验收标准**:
- [ ] 组件正确渲染楼层Tab
- [ ] 点击Tab切换选中状态并emit事件
- [ ] 新增楼层按钮可用
- [ ] 编辑/删除功能可用

---

### T2: 创建 AssetTable 组件

**复杂度**: 中等

**输入契约**:
- 现有 `AssetVisual.vue` 中的资产数据结构
- `@/config/assetTypes.js` 类型配置

**输出契约**:
- 新文件 `components/AssetTable.vue`
- Props: `assets`, `loading`
- emit: `edit`, `delete`, `row-click`

**实现约束**:
- 使用 `el-table` 组件
- 列: 类型、编码、名称、面积、可租面积、状态、操作
- 类型和状态列使用彩色标签
- 操作列: 编辑、删除按钮
- 空数据时显示 `el-empty`

**验收标准**:
- [ ] 表格正确渲染资产数据
- [ ] 类型和状态显示彩色标签
- [ ] 编辑按钮点击触发edit事件
- [ ] 删除按钮点击触发delete事件
- [ ] 空数据显示友好提示

---

### T3: 增强 AssetVisual 画布功能

**复杂度**: 中等

**输入契约**:
- 现有 `AssetVisual.vue` 代码
- Fabric.js Canvas API

**输出契约**:
- 修改 `AssetVisual.vue`
- 新增滚轮缩放功能
- 新增 Alt+拖拽平移功能
- 新增中键拖拽平移功能

**实现约束**:
- 缩放范围: 0.5 - 3.0
- 滚轮缩放以鼠标位置为中心点
- Alt+拖拽与对象选择不冲突
- 平移时鼠标样式变为 grab

**验收标准**:
- [ ] 滚轮缩放正常工作
- [ ] Alt+拖拽可以平移画布
- [ ] 中键拖拽可以平移画布
- [ ] 不影响现有的对象拖拽功能
- [ ] 不影响现有的绘制功能

---

### T4: 创建 AssetManagePanel 组件

**复杂度**: 高

**输入契约**:
- T1 完成的 `FloorTabSelector.vue`
- T2 完成的 `AssetTable.vue`
- T3 修改的 `AssetVisual.vue`
- 现有 `AssetVisualPanel.vue` 作为参考

**输出契约**:
- 新文件 `components/AssetManagePanel.vue`
- Props: `buildingId`
- emit: `floor-add`, `floor-edit`, `floor-delete`
- expose: `refresh()`

**实现约束**:
- 整合 FloorTabSelector + 视图切换 + 内容区
- 视图切换使用 `el-button-group`
- 列表视图工具栏有"新增资产"下拉按钮
- 统计栏显示各类型资产数量
- 复用现有表单组件

**验收标准**:
- [ ] 楼层Tab选择正常工作
- [ ] 视图切换正常工作
- [ ] 可视化视图正常显示
- [ ] 列表视图正常显示
- [ ] 统计数据正确
- [ ] 新增资产功能可用
- [ ] 编辑/删除功能可用

---

### T5: 重构 index.vue 布局

**复杂度**: 低

**输入契约**:
- T4 完成的 `AssetManagePanel.vue`
- 现有 `index.vue` 代码

**输出契约**:
- 修改 `index.vue`
- 移除 FloorPanel 引用
- 替换 AssetVisualPanel 为 AssetManagePanel
- 调整布局为两栏

**实现约束**:
- 保留 BuildingPanel
- 移除中间的 FloorPanel 栏
- AssetManagePanel 占据剩余空间
- 保留顶部页面头部
- 保持表单对话框引用

**验收标准**:
- [ ] 页面正确渲染两栏布局
- [ ] 建筑物选择正常工作
- [ ] 楼层选择通过Tab实现
- [ ] 资产管理功能完整
- [ ] 无控制台错误

---

### T6: 集成测试和修复

**复杂度**: 低

**输入契约**:
- T1-T5 完成的所有改动

**输出契约**:
- 功能完整性验证
- Bug修复
- 更新 ACCEPTANCE 文档

**实现约束**:
- 遍历所有验收标准
- 测试不同屏幕尺寸
- 测试各种操作流程

**验收标准**:
- [ ] 所有T1-T5验收标准通过
- [ ] 无JavaScript错误
- [ ] 无明显UI问题
- [ ] 响应式布局正常

---

## 任务执行顺序

```
Phase 1 (并行):
  ├─ T1: FloorTabSelector
  ├─ T2: AssetTable
  └─ T3: AssetVisual增强

Phase 2:
  └─ T4: AssetManagePanel (依赖 T1, T2, T3)

Phase 3:
  └─ T5: index.vue重构 (依赖 T4)

Phase 4:
  └─ T6: 集成测试 (依赖 T5)
```

## 预估工作量

| 任务 | 估计代码行数 | 依赖 |
|------|-------------|------|
| T1 | ~150 行 | 无 |
| T2 | ~200 行 | 无 |
| T3 | ~50 行(修改) | 无 |
| T4 | ~400 行 | T1,T2,T3 |
| T5 | ~50 行(修改) | T4 |
| T6 | - | T5 |
