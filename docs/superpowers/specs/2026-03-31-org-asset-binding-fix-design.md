# 组织-资产绑定关系修复设计

> 日期: 2026-03-31
> 状态: 待实施

## 问题描述

登录不同门店（如北京朝阳店、上海申东店）后，看到完全相同的资产列表。根因是：

1. 子资产（楼层/铺位/广告位/共享空间）创建时**未设置 `primary_dept_id`**
2. 查询时数据权限过滤**未生效**（AOP 切面无法注入方法内部创建的 Wrapper）
3. 前端创建表单**无组织字段**，用户无法感知归属

## 设计决策

| 决策项 | 选择 | 理由 |
|--------|------|------|
| 组织绑定方式 | 每层冗余存储 `primary_dept_id` | 查询单表过滤，性能好，逻辑简单 |
| 子资产组织继承 | 创建时自动从建筑物继承，用户无感知 | 子资产必然属于某建筑物，无需额外操作 |
| 总部用户创建资产 | 可下拉选择下级组织 | 总部需要为各门店预置资产 |
| 门店用户创建资产 | 只读展示当前组织 | 门店只能创建自己组织的资产 |
| 查询过滤方式 | Controller 层显式过滤 | 与现有建筑物模式一致，可调试 |

## 修复范围

### 第1层：后端 — 子资产创建时自动继承组织

#### 影响文件

| Controller | 方法 | 修复内容 |
|---|---|---|
| `AssetBuildingController` | `createBuilding` | 已有兜底，需增加总部可选逻辑 |
| `AssetFloorController` | `createFloor` | 新增：通过 buildingId 查询 building.orgId 并设置 |
| `AssetShopController` | `createShop` | 新增：通过 floor → building 链查询 orgId 并设置 |
| `AssetAdvertisingController` | `createAdvertising` | 新增：同上 |
| `AssetSharedSpaceController` | `createSharedSpace` | 新增：同上 |

#### 实现方式

**建筑物（总部可选逻辑）**：
```java
// AssetBuildingController.createBuilding
if (building.getOrgId() == null) {
    building.setOrgId(SecurityUtils.getCurrentOrgId());
} else {
    // 总部用户指定了组织，需校验合法性
    Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
    if (orgLevel == null || orgLevel != 1) {
        // 非总部用户不允许指定组织
        building.setOrgId(SecurityUtils.getCurrentOrgId());
    }
}
```

**子资产（自动继承）**：
在 Service 层的 create 方法中，通过 buildingId 查询建筑物的 orgId：
```java
// AssetFloorServiceImpl.createFloor
AssetBuilding building = assetBuildingMapper.selectById(floor.getBuildingId());
if (building != null && building.getOrgId() != null) {
    floor.setOrgId(building.getOrgId());  // 对应数据库 primary_dept_id
}
```

```java
// AssetShopServiceImpl.createShop
AssetFloor floor = assetFloorMapper.selectById(shop.getFloorId());
if (floor != null && floor.getOrgId() != null) {
    shop.setOrgId(floor.getOrgId());
} else if (floor != null) {
    // floor 自身没有时，追溯到 building
    AssetBuilding building = assetBuildingMapper.selectById(floor.getBuildingId());
    if (building != null) {
        shop.setOrgId(building.getOrgId());
    }
}
```

### 第2层：后端 — 查询时显式组织过滤

采用 Controller 层 `effectiveOrgId` 模式（与现有 `AssetBuildingController` 一致）。

**已有（无需修改）**：`AssetBuildingController` 的 `getBuildingPage`、`getAllBuildings`

**需新增**：其余资产 Controller 的列表查询方法中加入同样的过滤逻辑：

```java
Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
Long effectiveOrgId = orgId;
if (orgLevel != null && orgLevel != 1) {
    effectiveOrgId = SecurityUtils.getCurrentOrgId();
}
```

并在 Service 的查询 Wrapper 中加入 `primary_dept_id = effectiveOrgId` 条件。

同时需要确保 Service 方法上的 `@DataPermission` 注解配置正确，或改为手动过滤（推荐后者，与已有模式一致）。

### 第3层：前端 — 建筑物创建表单组织字段

**文件**：`frontend/src/views/asset/components/BuildingForm.vue`

修改内容：
1. 引入 `useUserStore`，获取 `orgId`、`orgName`、`orgLevel`
2. 新增表单字段：
   - `orgLevel=1`（总部）：展示 `el-select` 组织下拉框，选项从组织列表 API 获取
   - `orgLevel!=1`（门店）：展示只读 `el-input`，显示当前组织名称，`formData` 中自动设 `orgId`
3. formData 新增 `orgId` 字段

**子资产表单（FloorForm、ShopForm 等）不修改** — 组织完全自动继承。

### 第4层：历史数据修复

SQL 脚本（需 DBA 执行或在迁移中运行）：

```sql
-- 楼层：通过 building_id 关联
UPDATE asset_floor f
  JOIN asset_building b ON f.building_id = b.id
  SET f.primary_dept_id = b.primary_dept_id
  WHERE f.primary_dept_id IS NULL AND b.primary_dept_id IS NOT NULL;

-- 铺位：通过 floor → building 关联
UPDATE asset_shop s
  JOIN asset_floor f ON s.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET s.primary_dept_id = b.primary_dept_id
  WHERE s.primary_dept_id IS NULL AND b.primary_dept_id IS NOT NULL;

-- 广告位
UPDATE asset_advertising a
  JOIN asset_floor f ON a.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET a.primary_dept_id = b.primary_dept_id
  WHERE a.primary_dept_id IS NULL AND b.primary_dept_id IS NOT NULL;

-- 共享空间
UPDATE asset_shared_space ss
  JOIN asset_floor f ON ss.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET ss.primary_dept_id = b.primary_dept_id
  WHERE ss.primary_dept_id IS NULL AND b.primary_dept_id IS NOT NULL;
```

## 不在本次范围

- `asset_parking`、`asset_warehouse`（无 `primary_dept_id` 列，需 ALTER TABLE，后续迭代）
- `resource_department_manager` 交叉表细粒度权限
- 子资产前端表单的组织展示
- 更新操作时的组织变更（资产归属不应随意变更）

## 数据库现状

| 表 | primary_dept_id 列 | 数据值 |
|---|---|---|
| asset_building | 存在 | 有值（1001北京/1002上海） |
| asset_floor | 存在 | 全部 NULL |
| asset_shop | 存在 | 全部 NULL |
| asset_advertising | 存在 | 全部 NULL |
| asset_shared_space | 存在 | 全部 NULL |
| asset_parking | **不存在** | - |
| asset_warehouse | **不存在** | - |

## 验收标准

1. 门店用户（如 bj_manager）登录后，只能看到所属组织的建筑物、楼层、铺位
2. 总部用户（admin）登录后可看到所有组织的资产
3. 总部用户创建建筑物时，可选择目标组织
4. 门店用户创建建筑物时，组织固定为当前组织（只读）
5. 创建楼层/铺位等子资产时，`primary_dept_id` 自动继承所属建筑物
6. 历史数据全部补填 `primary_dept_id`
