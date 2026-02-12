# ALIGNMENT - 组织资产关联

## 原始需求

招商工作台和资产总览页面均缺少项目/楼栋选择功能。楼栋数据应当与组织（项目/门店）关联，不同组织的用户只能看到自己组织下的楼栋和资产。后续所有业务活动都围绕组织体系和资产体系展开。

## 现状分析

### 数据库层面
- `asset_building` 表已有 `primary_dept_id` 字段（bigint, nullable），当前所有记录值为 NULL
- `sys_organization` 表完整，包含 HQ(level=1) → 门店/项目(level=2) → 部门(level=3) → 团队(level=4) 层级
- 现有数据：5个level=2门店（BJ001/SH001/SZ001/GZ001/CD001），3栋楼（WANDA_A/B/C）均无组织归属
- 其他实体已有 orgId 模式：MerchantContract、MerchantPolicy、SysDept、SysUser

### 后端层面
- `AssetBuilding.java` 实体类无 orgId 字段（尽管DB有 primary_dept_id）
- `AssetBuildingController` 和 `AssetBuildingServiceImpl` 的 list/page 方法无组织过滤
- 用户登录后 JWT 中包含 orgId/orgLevel/orgPath，SecurityUtils 可获取当前用户组织信息

### 前端层面
- **资产总览**：`BuildingPanel.vue` 调用 `getBuildingList()` 无任何参数，加载全量楼栋
- **招商工作台**：`LayerToolbar.vue` 楼层选项为硬编码 mock 数据 `[{id:1,name:'1楼'},{id:2,name:'2楼'},{id:3,name:'3楼'}]`
- 用户 store 已有完整组织信息：orgId, orgCode, orgName, orgLevel, orgPath

### 认证体系
- 登录时需选择 orgId，登录后 userStore 保存组织上下文
- 总公司(level=1)用户需要项目选择器（可切换查看不同门店）
- 门店(level=2)用户自动锁定到当前组织，无需选择器

## 边界确认

### 在范围内
1. `asset_building` 实体增加 orgId 字段，对应已有的 `primary_dept_id` 列
2. 后端楼栋查询增加 orgId 过滤（基于当前登录用户组织）
3. 前端资产总览页面增加组织/项目选择联动
4. 前端招商工作台替换硬编码为真实的楼栋→楼层选择链
5. 楼栋创建/编辑时自动关联当前用户组织

### 不在范围内
- 组织管理CRUD（已完成）
- 用户登录流程改造（已完成）
- 其他业务模块的组织关联（后续任务）

## 疑问澄清

| 问题 | 决策 |
|------|------|
| 使用 `primary_dept_id` 还是新增 `org_id` 列？ | 复用已有的 `primary_dept_id` 字段，映射到实体的 orgId |
| 总公司用户是否可以看到所有组织的楼栋？ | 是，总公司用户可切换查看不同门店 |
| 楼栋创建时组织ID如何赋值？ | 自动取当前登录用户的 orgId |
| 现有3栋楼（无组织归属）如何处理？ | 保持兼容，orgId 为 null 时所有用户可见 |
