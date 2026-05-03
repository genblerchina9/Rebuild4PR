# 资产调整管理页面设计文档

## 概述

将现有的拆分/合并功能统一为"资产调整"管理页面，作为独立功能入口出现在左侧菜单中。采用列表+表单切换模式（参照合同录入、商品录入）。

## 页面路由与菜单

- **路由**: `/asset/adjustment`
- **组件**: `frontend/src/views/asset/adjustment/index.vue`
- **菜单位置**: 资产管理目录下，"资产总览"之后
- **菜单名称**: 资产调整
- **权限**: `asset:adjustment:list`

## 页面结构

### 列表视图（默认）

当 `showForm === false` 时显示列表视图。

#### 筛选栏
| 字段 | 类型 | 说明 |
|------|------|------|
| 调整类型 | el-select | 全部/拆分/合并 |
| 状态 | el-select | DRAFT/PENDING/APPROVED/EFFECTIVE/CANCELLED |
| 楼栋 | el-select | 关联楼栋数据 |
| 楼层 | el-select | 联动楼栋 |
| 日期范围 | el-date-picker | 生效日期范围 |
| 搜索/重置 | el-button | 标准操作 |

#### 工具栏
| 按钮 | 权限 | 条件 |
|------|------|------|
| 新增拆分 | asset:split:add | 始终可用 |
| 新增合并 | asset:merge:add | 始终可用 |
| 批量删除 | asset:split:delete 或 asset:merge:delete | 选中 DRAFT 记录时启用 |

#### 表格列
| 列名 | 字段 | 宽度 | 说明 |
|------|------|------|------|
| 选择框 | selection | 40 | 多选 |
| 单号 | orderNo | 160 | |
| 调整类型 | adjustmentType | 90 | 拆分/合并 Tag |
| 源资产 | sourceInfo | 200 | 编码+名称 |
| 拆分/合并数量 | count | 100 | |
| 状态 | status | 90 | Tag 颜色 |
| 生效日期 | effectiveDate | 120 | |
| 原因 | reason | - | show-overflow-tooltip |
| 创建人 | createBy | 100 | |
| 创建时间 | createTime | 160 | sortable |
| 操作 | operations | 200 | 固定右侧 |

#### 操作列按钮（按状态）
- **DRAFT**: 编辑、提交、删除
- **PENDING**: 审批通过、驳回、取消
- **APPROVED**: 查看
- **EFFECTIVE**: 查看
- **CANCELLED**: 查看

### 表单视图

当 `showForm === true` 时显示表单视图，参照合同录入的全页表单模式。

#### 顶部操作栏
```
[← 返回列表]  单号: CF-20260411-001  [草稿]  [保存] [提交审核] [审批通过] [驳回] [取消]
```

按钮按当前表单状态和编辑模式显示/隐藏：
- 新建模式：显示保存、提交审核
- 查看 DRAFT：显示编辑、提交审核、删除
- 查看 PENDING：显示审批通过、驳回、取消
- 查看 APPROVED/EFFECTIVE/CANCELLED：无操作按钮

#### 主体内容

##### 拆分类型表单 (SplitFormContent.vue)
```
┌─ 基本信息 ──────────────────────────────────┐
│ 源资产类型: [SHOP ▼]  源资产ID: [手动输入/选择] │
│ 建筑ID: xxx          楼层ID: xxx               │
│ 拆分方式: ○ 表单  ○ 画布                        │
└──────────────────────────────────────────────┘

┌─ 拆分明细 ──────────────────────────────────┐
│ [新增行]                                      │
│ 新编码     | 新名称     | 新面积  | 操作       │
│ SP001-1   | 职场女装-1 | 50.00  | [删除]     │
│ SP001-2   | 职场女装-2 | 30.00  | [删除]     │
│ 面积合计: 80.00 / 80.00 ㎡                     │
└──────────────────────────────────────────────┘

┌─ 其他信息 ──────────────────────────────────┐
│ 生效日期: [2026-04-11]                         │
│ 原因: ____________________________________    │
└──────────────────────────────────────────────┘
```

##### 合并类型表单 (MergeFormContent.vue)
```
┌─ 源资产列表 ─────────────────────────────────┐
│ [添加资产]                                     │
│ 编码     | 名称     | 面积   | 操作            │
│ SP001    | 职场女装 | 40.00 | [删除]           │
│ SP002    | 男装店   | 40.00 | [删除]           │
│ 是否相邻: [是]                                 │
└──────────────────────────────────────────────┘

┌─ 合并后目标 ─────────────────────────────────┐
│ 合并后编码: [________]                         │
│ 合并后名称: [________]                         │
│ 合并后面积: 80.00 ㎡ (自动计算)                 │
└──────────────────────────────────────────────┘

┌─ 其他信息 ──────────────────────────────────┐
│ 生效日期: [2026-04-11]                         │
│ 原因: ____________________________________    │
└──────────────────────────────────────────────┘
```

## 文件结构

```
frontend/src/views/asset/adjustment/
├── index.vue                    # 主页面（列表/表单双状态切换）
├── components/
│   ├── AdjustmentFilter.vue     # 筛选栏组件
│   ├── AdjustmentTable.vue      # 列表表格组件
│   ├── SplitFormContent.vue     # 拆分表单内容区
│   └── MergeFormContent.vue     # 合并表单内容区
```

## 后端接口

不修改后端，复用现有 API：

| 功能 | 拆分 API | 合并 API |
|------|----------|----------|
| 分页列表 | `GET /asset/split-order/page` | `GET /asset/merge-order/page` |
| 详情 | `GET /asset/split-order/{id}` | `GET /asset/merge-order/{id}` |
| 创建 | `POST /asset/split-order/create` | `POST /asset/merge-order/create` |
| 更新 | `PUT /asset/split-order/update` | `PUT /asset/merge-order/update` |
| 提交 | `POST /asset/split-order/{id}/submit` | `POST /asset/merge-order/{id}/submit` |
| 审批 | `POST /asset/split-order/{id}/approve` | `POST /asset/merge-order/{id}/approve` |
| 驳回 | `POST /asset/split-order/{id}/reject` | `POST /asset/merge-order/{id}/reject` |
| 取消 | `POST /asset/split-order/{id}/cancel` | `POST /asset/merge-order/{id}/cancel` |
| 删除 | `DELETE /asset/split-order/{id}` | `DELETE /asset/merge-order/{id}` |

前端根据调整类型（adjustmentType）选择调用哪组 API。

## 溯源联动

在 `AssetLineageTree.vue` 的树节点中：
- 每个节点显示关联单号（orderId → orderNo）
- 点击单号跳转到 `/asset/adjustment?id={orderId}&type={split|merge}`，自动进入表单查看模式

## 菜单 SQL

需在 `sys_menu` 中插入新菜单记录：

```sql
-- 在资产管理目录下新增"资产调整"菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, status, visible, perms, icon)
VALUES ('资产调整', {资产管理的parent_id}, {排序}, 'adjustment', 'asset/adjustment/index', 'C', 1, 1, 'asset:adjustment:list', 'GitBranch');
```

具体 parent_id 和 order_num 需查询现有菜单结构后确定。

## 与现有入口的关系

- **资产总览画布右键菜单**：保留"拆分""合并"入口，操作后弹出提示引导用户到"资产调整"页面查看工单
- **资产总览列表页操作**：同上
- **新增的"资产调整"页面**：独立管理入口，完整的列表+表单 CRUD

## 注意事项

- 遵循项目现有代码规范（Java 8、Lucide Icons、CSS 变量适配深色模式）
- 表单内下拉组件在 el-dialog 中使用 `:teleported="false"`
- ID 类型 prop 使用 `[String, Number]`
- 写操作方法加 `@Log` 注解（后端已有）
- `append-to-body` 的 dialog 样式用全局 style block
