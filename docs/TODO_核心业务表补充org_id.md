# TODO：核心业务表补充 org_id 字段

> 创建时间：2026-04-22
> 状态：待办

## 背景

当前系统支持多组织架构，数据权限 Tier1 按组织维度隔离数据。但大量核心业务表缺少 `org_id` 字段，导致多组织场景下无法按组织隔离数据。

**设计原则**：
- 组织维度（Tier1）始终独立于数据范围（Tier2）
- "全部数据权限" = 当前组织下的全部数据，不是整个系统的全部数据
- 数据的 `org_id` 应按**登录组织**划分，而非按用户身份划分

## 现状

### 已有 org_id 的业务表（5张）

| 表名 | 说明 | 状态 |
|------|------|------|
| merchant_contract | 租赁合同 | ✅ 数据已修正 |
| merchant_intention | 招商意向 | ✅ 正常 |
| merchant_policy | 招商政策 | ✅ 正常 |
| org_business_ratio | 组织业务比例 | ✅ 正常 |
| plan_annual | 年度计划 | ✅ 正常 |

### 缺少 org_id 的核心业务表（11张）

| 序号 | 表名 | 说明 | 优先级 |
|------|------|------|--------|
| 1 | joint_contract | 联营合同 | 高 |
| 2 | joint_settlement | 联营结算 | 高 |
| 3 | joint_brand_settlement | 联营品牌结算 | 高 |
| 4 | merchant_bill | 账单 | 高 |
| 5 | merchant_fee_item | 费用项 | 高 |
| 6 | merchant_payment_plan | 收付计划 | 高 |
| 7 | merchant_sales_report | 销售上报 | 中 |
| 8 | merchant_product_contract | 商品合同 | 中 |
| 9 | renovation_record | 装修记录 | 中 |
| 10 | renovation_acceptance | 装修验收 | 中 |
| 11 | opening_preparation | 开业筹备 | 中 |

## 实施步骤（每张表）

### 1. DDL 变更
```sql
ALTER TABLE xxx ADD COLUMN org_id BIGINT DEFAULT NULL COMMENT '所属组织ID' AFTER id;
CREATE INDEX idx_xxx_org_id ON xxx(org_id);
```

### 2. 后端变更
- Entity 类添加 `orgId` 字段
- 创建数据时自动填入 `SecurityUtils.getCurrentOrgId()`（登录组织，非用户组织）
- Service/Controller 查询时补充组织过滤条件
- 数据权限 Tier1 过滤覆盖到该表

### 3. 历史数据回填
- 根据关联关系（如合同→org_id）回填历史数据的 org_id

### 4. 验证
- 不同组织用户登录验证数据隔离

## 已完成

- [x] 2026-04-22：修正 merchant_contract 中 21 条数据 org_id 从 1 改为 1001

## 注意事项

- `org_id` 的赋值时机是**创建数据时**，取当前登录用户的组织 ID（JWT claims 中的 orgId）
- 历史数据如果由 admin（总部）创建，需要根据业务归属手动修正
- 资产类表（asset_*）目前也没有 org_id，但资产可能跨组织共享，需要单独评估
