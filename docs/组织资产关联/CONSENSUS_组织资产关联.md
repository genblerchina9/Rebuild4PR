# CONSENSUS - 组织资产关联

## 明确的需求描述

将楼栋（asset_building）与组织体系（sys_organization）建立关联关系，实现基于用户登录组织的数据权限过滤。具体包括：

1. **楼栋组织归属**：每栋楼属于一个组织（门店/项目），通过 `primary_dept_id` 字段关联
2. **数据权限过滤**：查询楼栋时根据用户组织上下文自动过滤
3. **资产总览改造**：增加组织选择器（总公司用户）或自动锁定（门店用户）
4. **招商工作台改造**：替换硬编码楼层为真实楼栋→楼层选择链

## 选择链路

```
用户登录(orgId) → 组织选择(仅总公司) → 楼栋列表(按orgId过滤) → 楼层列表 → 资产
```

## 技术实现方案

### 后端改动

#### 1. AssetBuilding 实体增加 orgId
```java
@TableField("primary_dept_id")
private Long orgId;
```

#### 2. 楼栋查询增加 orgId 参数
- `getBuildingList(Long orgId)` — orgId 为 null 时不过滤（兼容）
- `getBuildingPage(params)` — params 中增加 orgId
- 新增：`getBuildingsByOrgId(Long orgId)` — 按组织查询

#### 3. 楼栋创建时自动赋值 orgId
- 从 SecurityUtils 获取当前用户 orgId，自动填充到 building.orgId

### 前端改动

#### 1. 资产总览（asset/index.vue）
- 在页面头部增加组织选择器组件
- 总公司用户：显示组织下拉选择器（level=2 门店列表）
- 门店用户：显示当前组织名称（只读）
- 选择组织后，BuildingPanel 按 orgId 过滤楼栋

#### 2. 招商工作台（merchant/workbench）
- LayerToolbar：替换硬编码楼层为楼栋+楼层两级选择
- 增加楼栋选择 el-select，选楼栋后加载真实楼层
- merchantWorkbenchStore：增加 buildingId 状态和楼栋/楼层加载逻辑

#### 3. API 改动
- `getBuildingList(params)` 增加 orgId 参数
- 新增 `getOrgBuildings(orgId)` 便捷方法

## 技术约束

- 复用已有 `primary_dept_id` 数据库字段，不做 DDL 变更
- 保持向后兼容：orgId 为 null 的楼栋对所有用户可见
- 组织 API 已有完整的 tree/list/children 接口可复用
- 用户 store 已有 orgId/orgLevel，无需额外获取

## 验收标准

1. **总公司用户**：进入资产总览，可通过下拉选择不同门店，楼栋列表随之切换
2. **门店用户**：进入资产总览，自动显示当前门店楼栋，无项目选择器
3. **楼栋创建**：新建楼栋自动关联当前用户组织
4. **招商工作台**：楼栋+楼层两级选择，加载真实数据替代硬编码
5. **数据隔离**：不同组织的用户看到各自组织的楼栋数据
6. **兼容性**：orgId 为 null 的历史楼栋仍然可见
