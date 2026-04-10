# 资产铺位拆分合并 — 设计规范

> 日期：2026-04-10
> 状态：已确认
> 适用资产类型：铺位（SHOP）、公共空间（SHARED_SPACE）、仓库（WAREHOUSE）

---

## 1. 需求概述

### 1.1 核心功能

在资产总览工作台中，支持对铺位、公共空间、仓库三种资产类型进行**拆分**和**合并**操作：

- **拆分**：将一个资产拆分为多个子资产（如一个大铺位拆成两个小铺位）
- **合并**：将多个资产合并为一个新资产（如两个相邻铺位合并为一个大铺位）

### 1.2 业务规则

- 拆分合并以**表单单据**形式记录，支持审批流程
- **可租（AVAILABLE）资产**：立即生效（生效日期为操作当日）
- **有租约（RENTED）资产**：生效日期必须晚于租约到期日
- 每日凌晨定时任务自动执行到期的已审核单据
- 旧资产执行后**逻辑归档**（标记为 SPLIT/MERGED 状态），不参与日常业务
- 支持**完整溯源链**，可追溯任意资产的变更历史

### 1.3 不包含的资产类型

广告位（ADVERTISING）和停车位（PARKING）**不支持**拆分合并。

---

## 2. 数据模型

### 2.1 新增表

#### asset_split_order（拆分单）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 雪花ID |
| order_no | varchar(30) UNIQUE | 单据编号（CF-yyyyMMdd-XXX） |
| source_asset_type | varchar(20) | SHOP / SHARED_SPACE / WAREHOUSE |
| source_asset_id | bigint | 被拆分的原资产ID |
| source_snapshot | text | 原资产快照JSON（编码、名称、面积、位置等） |
| split_count | int | 拆分数量 |
| split_method | varchar(20) | VISUAL（画线）/ FORM（表单指定） |
| effective_date | date | 生效日期 |
| status | varchar(20) | DRAFT / PENDING / APPROVED / EFFECTIVE / CANCELLED |
| reason | varchar(500) | 拆分原因 |
| building_id | bigint | 所属建筑 |
| floor_id | bigint | 所属楼层 |
| approved_by | varchar(64) | 审核人（简单审核模式） |
| approved_time | datetime | 审核时间 |
| create_by / create_time | — | 标准审计字段 |
| update_by / update_time | — | 标准审计字段 |
| primary_dept_id | bigint | 组织ID（数据权限） |

#### asset_split_order_item（拆分明细）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 雪花ID |
| order_id | bigint FK | 关联拆分单 |
| new_code | varchar(30) | 新资产编码 |
| new_name | varchar(100) | 新资产名称 |
| new_area | decimal(10,2) | 新面积 |
| new_rentable_area | decimal(10,2) | 新可租面积 |
| new_position | text | 新画布位置（JSON） |
| created_asset_id | bigint | 生效后创建的实际资产ID（生效前为null） |
| sort_order | int | 排序 |

#### asset_merge_order（合并单）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 雪花ID |
| order_no | varchar(30) UNIQUE | 单据编号（HB-yyyyMMdd-XXX） |
| source_asset_type | varchar(20) | SHOP / SHARED_SPACE / WAREHOUSE |
| source_count | int | 被合并的资产数量 |
| is_adjacent | tinyint | 是否相邻合并（1是/0否） |
| target_code | varchar(30) | 合并后新编码 |
| target_name | varchar(100) | 合并后新名称 |
| target_area | decimal(10,2) | 合并后总面积 |
| target_position | text | 合并后画布位置JSON（相邻→外接矩形；非相邻→多位置数组） |
| created_asset_id | bigint | 生效后创建的实际资产ID |
| effective_date | date | 生效日期 |
| status | varchar(20) | DRAFT / PENDING / APPROVED / EFFECTIVE / CANCELLED |
| reason | varchar(500) | 合并原因 |
| building_id | bigint | 所属建筑 |
| floor_id | bigint | 所属楼层 |
| approved_by | varchar(64) | 审核人 |
| approved_time | datetime | 审核时间 |
| create_by / create_time | — | 标准审计字段 |
| update_by / update_time | — | 标准审计字段 |
| primary_dept_id | bigint | 组织ID（数据权限） |

#### asset_merge_order_item（合并明细）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 雪花ID |
| order_id | bigint FK | 关联合并单 |
| source_asset_id | bigint | 被合并的资产ID |
| source_snapshot | text | 源资产快照JSON |
| sort_order | int | 排序 |

#### asset_lineage（资产溯源）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 雪花ID |
| asset_type | varchar(20) | 资产类型 |
| parent_asset_id | bigint | 父资产ID（拆分前/合并前） |
| child_asset_id | bigint | 子资产ID（拆分后/合并后） |
| change_type | varchar(10) | SPLIT / MERGE |
| order_id | bigint | 关联的拆分单/合并单ID |
| effective_date | date | 生效日期 |
| create_time | datetime | 记录时间 |

### 2.2 现有表扩展

**asset_shop / asset_shared_space / asset_warehouse** 的 `status` 字段新增两个值：

| 状态 | 说明 |
|------|------|
| SPLIT | 已拆分归档——不参与日常业务，画布默认不显示 |
| MERGED | 已合并归档——不参与日常业务，画布默认不显示 |

---

## 3. UI集成设计

### 3.1 页面布局

在资产总览页面右侧主区域新增 **Tab 切换**（不新建独立菜单）：

| Tab | 内容 | 变化 |
|-----|------|------|
| **可视化** | Fabric.js 画布 | 新增右键菜单：拆分/合并 |
| **资产列表** | 表格列表 | 行操作加拆分，多选加合并 |
| **拆分合并单** | 单据管理（新增） | 单据列表、状态流转、新建入口 |

### 3.2 操作入口

| 入口位置 | 触发方式 | 弹出内容 |
|---------|---------|---------|
| 画布 - 单选右键 | 选中1个资产 → 右键 → 拆分 | 拆分表单弹窗（可选画线或表单模式） |
| 画布 - 多选右键 | Ctrl/框选多个 → 右键 → 合并 | 合并表单弹窗 |
| 资产列表 - 行操作 | 某行操作列点击「拆分」 | 拆分表单弹窗 |
| 资产列表 - 多选 | 勾选多行 → 顶部「合并」按钮 | 合并表单弹窗 |
| 拆分合并单Tab | 点击「新建拆分单」或「新建合并单」 | 完整表单（需手动选择资产） |

所有入口共用同一套 `SplitFormDialog` / `MergeFormDialog` 组件。

### 3.3 右键菜单规则

| 条件 | 显示的菜单项 |
|------|------------|
| 选中1个可拆分资产（SHOP/SHARED_SPACE/WAREHOUSE） | 查看详情、编辑属性、**拆分**、复制、删除 |
| 选中1个不可拆分资产（ADVERTISING/PARKING） | 查看详情、编辑属性、复制、删除 |
| 多选同类型可拆分资产 | **合并**、批量删除 |
| 多选不同类型资产 | 批量删除（不可合并） |

---

## 4. 画布可视化交互

### 4.1 拆分 — 画线模式

**交互流程：**

1. 选中资产 → 右键「拆分」→ 选择「画线拆分」→ 进入画线模式
2. 鼠标在资产矩形内部从一边拖动到另一边，生成分割线
3. 虚线预览拆分后的子资产位置和面积
4. 确认后弹出表单填写子资产编码/名称/面积

**画线规则：**

- 按住 Shift 键吸附为水平线或垂直线
- 可画多条分割线（一分三、一分四等）
- 分割线画完后可拖动调整位置，实时更新预览面积
- 面积按分割线位置比例自动分配
- 画布上方浮动提示栏显示「确认拆分」和「取消」按钮
- **仅矩形资产支持画线**，非矩形（圆/椭圆等）只能通过表单模式拆分

### 4.2 合并 — 多选模式

**交互流程：**

1. Ctrl+点击多选同类型资产 → 右键「合并」
2. 相邻资产：显示外接矩形预览
3. 非相邻资产：弹出提示"所选资产不相邻，合并后将保持各自位置，共用同一编号"
4. 确认后弹出表单填写合并后新编码/名称

### 4.3 相邻检测算法

基于画布 position 坐标，两个矩形 A 和 B 相邻的条件：
- 任一边的间距 ≤ 阈值（10px），且在另一维度有重叠
- 非矩形取其外接矩形做判断

### 4.4 合并后画布呈现

- **相邻合并**：取所有源资产的最小外接矩形作为新资产形状
- **非相邻合并**：各自保持原位置和形状，使用相同编号和颜色标识，虚线连接表示关联关系

---

## 5. 状态流转 & 审批

### 5.1 单据状态机

```
DRAFT(草稿) --提交审核--> PENDING(待审核) --审核通过--> APPROVED(已审核/待生效) --到期执行--> EFFECTIVE(已生效)
                          PENDING --驳回--> DRAFT(可修改重新提交)
DRAFT/PENDING/APPROVED --取消--> CANCELLED(已取消)
```

### 5.2 审批模式

**有工作流配置时：**
1. 用户提交审核 → DRAFT→PENDING
2. 自动创建工作流实例 → 进入工作流审批
3. 审批通过 → PENDING→APPROVED
4. 定时任务到期执行 → APPROVED→EFFECTIVE

**无工作流（简单两级）：**
1. 用户提交审核 → DRAFT→PENDING
2. 有权限的审核人点击通过/驳回
3. 通过 → PENDING→APPROVED
4. 定时任务到期执行 → APPROVED→EFFECTIVE

### 5.3 定时生效机制

- **触发时机**：复用现有 `DashboardScheduler`，每日 00:00 扫描
- **扫描条件**：`status = APPROVED AND effective_date <= today`
- **立即生效优化**：审核通过时若 `effective_date <= 当天`，直接同步执行，无需等定时任务

**拆分单执行逻辑（事务内）：**
1. 原资产 status → SPLIT
2. 根据明细行创建N个新资产
3. 写入 asset_lineage 溯源记录（1个parent → N个children）
4. 回填明细行的 created_asset_id
5. 单据 status → EFFECTIVE
6. 发送通知

**合并单执行逻辑（事务内）：**
1. 所有源资产 status → MERGED
2. 创建1个新资产（相邻→外接矩形位置；非相邻→多位置JSON）
3. 写入 asset_lineage 溯源记录（N个parents → 1个child）
4. 回填 created_asset_id
5. 单据 status → EFFECTIVE
6. 发送通知

### 5.4 生效日期校验

| 资产状态 | 日期规则 |
|---------|---------|
| AVAILABLE | 默认当天，可选当天或未来日期 |
| RENTED | 必须 ≥ 租约到期日 |
| RESERVED | 必须 ≥ 预留到期日 |
| MAINTENANCE | 允许当天或未来日期 |

---

## 6. 后端 API

### 6.1 拆分单 — AssetSplitOrderController

`/asset/split-order`

| 方法 | 路径 | 说明 | @Log |
|------|------|------|------|
| POST | /create | 创建拆分单（草稿） | ✅ |
| PUT | /update | 修改（仅DRAFT） | ✅ |
| POST | /{id}/submit | 提交审核 | ✅ |
| POST | /{id}/approve | 审核通过 | ✅ |
| POST | /{id}/reject | 审核驳回 | ✅ |
| POST | /{id}/cancel | 取消 | ✅ |
| GET | /page | 分页查询 | |
| GET | /{id} | 详情 | |
| DELETE | /{id} | 删除（仅DRAFT） | ✅ |

### 6.2 合并单 — AssetMergeOrderController

`/asset/merge-order`

接口结构同拆分单，共9个端点。

### 6.3 溯源 — 集成到 AssetVisualizationController

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /asset/lineage/{assetType}/{assetId} | 查询单个资产溯源链 |
| GET | /asset/lineage/{assetType}/{assetId}/tree | 返回完整溯源树结构 |

---

## 7. 通知模板

新增8个通知模板，插入 `sys_notification_template`：

| template_key | type | 标题 | 收件角色 | 通知创建人 |
|-------------|------|------|---------|-----------|
| ASSET_SPLIT_SUBMITTED | APPROVAL | 资产拆分单待审核 - {bizNo} | admin,operation_manager | 否 |
| ASSET_SPLIT_APPROVED | BUSINESS | 资产拆分单已通过 - {bizNo} | operation_manager | 是 |
| ASSET_SPLIT_REJECTED | APPROVAL | 资产拆分单已驳回 - {bizNo} | — | 是 |
| ASSET_SPLIT_EFFECTIVE | SYSTEM | 资产拆分单已生效 - {bizNo} | operation_manager | 是 |
| ASSET_MERGE_SUBMITTED | APPROVAL | 资产合并单待审核 - {bizNo} | admin,operation_manager | 否 |
| ASSET_MERGE_APPROVED | BUSINESS | 资产合并单已通过 - {bizNo} | operation_manager | 是 |
| ASSET_MERGE_REJECTED | APPROVAL | 资产合并单已驳回 - {bizNo} | — | 是 |
| ASSET_MERGE_EFFECTIVE | SYSTEM | 资产合并单已生效 - {bizNo} | operation_manager | 是 |

---

## 8. 权限设计

按钮级权限标识（挂在资产管理菜单下）：

| 权限标识 | 说明 |
|---------|------|
| asset:split:add | 创建拆分单 |
| asset:split:edit | 编辑拆分单 |
| asset:split:delete | 删除拆分单 |
| asset:split:approve | 审核拆分单 |
| asset:merge:add | 创建合并单 |
| asset:merge:edit | 编辑合并单 |
| asset:merge:delete | 删除合并单 |
| asset:merge:approve | 审核合并单 |
| asset:lineage:view | 查看资产溯源 |

---

## 9. 防冲突校验

创建单据时的业务校验规则：

1. **重复操作检查**：同一资产不能同时存在多个未完成的拆分单或合并单（状态为DRAFT/PENDING/APPROVED）
2. **交叉冲突检查**：已在某个合并单中的资产不能再创建拆分单，反之亦然
3. **状态归档检查**：已归档（SPLIT/MERGED）的资产不能再操作
4. **面积校验**：拆分后所有子资产面积之和 ≤ 原资产面积
5. **编码唯一性**：新编码不能与现有资产编码重复
6. **合并类型一致性**：只能合并相同 asset_type 的资产

---

## 10. 前端组件清单

| 组件 | 职责 |
|------|------|
| SplitFormDialog.vue | 拆分单表单弹窗（画布/列表/Tab共用） |
| MergeFormDialog.vue | 合并单表单弹窗（画布/列表/Tab共用） |
| SplitMergeOrderList.vue | 拆分合并单Tab页（单据列表 + 筛选） |
| SplitMergeOrderDetail.vue | 单据详情弹窗（含原资产→新资产对比） |
| AssetLineageTree.vue | 资产溯源树可视化组件 |
| ContextMenu.vue | 画布右键菜单组件 |

画布相关逻辑（画线拆分、多选合并预览、相邻检测）集成到现有 `AssetVisual.vue` 中。
