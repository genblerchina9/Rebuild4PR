# Sprint 2 细化执行方案 — 多组织数据隔离

**最后更新**：2026-04-26（调研完成）
**状态**：等待审批 → 通过后逐步执行
**审计依据**：本次现场摸底（mysql-query + 代码扫描）

---

## 调研发现（vs 原 4 天前内存）

### 利好

**项目已存在完整的两层数据权限基础设施**，无需重新发明轮子：

| 组件 | 文件 | 作用 |
|------|------|------|
| `@DataPermission` 注解 | `annotation/DataPermission.java` | Service 方法标记，可配置 orgFieldName / deptFieldName / userFieldName |
| `DataPermissionAspect` AOP | `aspect/DataPermissionAspect.java` | 拦截带注解的方法，向 `AbstractWrapper`/`Map` 参数注入 WHERE 条件 |
| `DataScopeHelper` | `util/DataScopeHelper.java` | 解析用户上下文 + 生成过滤条件 |
| Tier1（组织）+ Tier2（部门/个人）双层过滤 | — | orgLevel ≠ 1（非总部）→ `WHERE org_id = 当前 orgId`；再按角色 dataScope 加 dept/user 过滤 |
| Admin 自动跳过 | `DataPermissionAspect:44` | 超管不受限 |
| `SecurityUtils.getCurrentOrgId/UserId/DeptId/OrgLevel` | `util/SecurityUtils.java` | 上下文齐备 |

### 挑战

| 问题 | 影响 |
|------|------|
| **现有 @DataPermission 只在 2 个 Service 使用**（AssetBuildingServiceImpl、SysSignCompanyServiceImpl）| 招商/合同/账单/销售/工单/装修 等核心业务**完全没有过滤** |
| **AOP 只对 `AbstractWrapper` 或 `Map` 参数生效** | 直接 `mapper.selectById()` / 无 QueryWrapper 的方法不被过滤 |
| **20+ 张业务表缺 org_id 字段** | DDL + 回填工作量超出原估计的 11 张 |
| **insert 时未自动填充 org_id** | 即使加了字段，新增数据 org_id 仍为 NULL |

---

## 表清单核对（vs 内存）

### 已有 org_id 的表（不动）
- ✅ sys_user, sys_dept, sys_organization, sys_user_login_org
- ✅ merchant_contract, merchant_intention, merchant_policy
- ✅ joint_contract（**内存说缺，实际已经有**）
- ✅ org_business_ratio, plan_annual, base_fee_item_company, sys_sign_company

### 缺 org_id 需要补的表（21 张，按数据量与重要度分组）

**🔴 P0 高数据量 / 资金相关（必做，5 张）**
| 表 | 行数 | 父表（用于回填）| 业务说明 |
|---|------|--------|------|
| `contract_monthly_fee` | 1643 | `merchant_contract.contract_id` | 合同月度费用 |
| `contract_payment_plan` | 691 | `merchant_contract.contract_id` | 收付计划 |
| `contract_fee_item` | 34 | `merchant_contract.contract_id` | 合同费用项 |
| `joint_settlement` | 11 | `joint_contract.contract_id` | 联营结算 |
| `merchant_sales_report` | 166 | `merchant_contract.contract_id` | 销售上报 |

**🟠 P1 业务核心（重要，10 张）**
| 表 | 行数 | 父表 | 业务 |
|---|------|------|------|
| `merchant_negotiation` | 31 | `merchant_intention` | 招商谈判 |
| `merchant_placement` | 36 | `merchant_intention` | 招商落位 |
| `merchant_product_contract` | 28 | `merchant_contract` | 商品合同 |
| `merchant_invoice_info` | 21 | `merchant_contract` | 商户发票信息 |
| `merchant_renovation` | 6 | `merchant_contract` | 装修记录 |
| `wo_work_order` | 10 | `merchant_contract`（如有）/手填 | 工单 |
| `bill_invoice_request` | 1 | `merchant_contract` | 发票申请 |
| `merchant_deposit` | 1 | `merchant_contract` | 押金 |
| `merchant_sales_item` | 1 | `merchant_sales_report` | 销售明细 |
| `merchant_sales_payment` | 1 | `merchant_sales_report` | 销售支付明细 |

**🟢 P2 暂无数据 / 可后置（6 张）**
- `bill_invoice_record`、`merchant_deposit_record`、`merchant_plan`、`merchant_prepayment`、`merchant_task`、`payment_record_bill`、`prepayment_offset_record`、`renovation_fee`、`renovation_progress`、`utility_meter`、`utility_meter_reading` — 0 行，可在功能模块上线前再补

---

## 分阶段执行方案

### Phase A — 表结构变更（1-2 天）

**对每张目标表执行**：
```sql
ALTER TABLE <table> ADD COLUMN org_id BIGINT NULL COMMENT '组织ID' AFTER id;
ALTER TABLE <table> ADD INDEX idx_org_id (org_id);
```

**注意**：
- 先添加为 `NULL`，便于过渡期回填
- 完成回填后单独再设 NOT NULL（可选，根据数据完整性）
- 索引必须加，否则 WHERE org_id 过滤性能崩

**风险**：
- 大表 ALTER 阻塞写（contract_monthly_fee 1643 行属小表，秒完）
- 测试库直接执行；生产环境需走 pt-osc / gh-ost（如果数据量大）

### Phase B — 历史数据回填（1 天）

**回填策略**：通过外键 JOIN 到已有 org_id 的父表。

**P0 表**：
```sql
-- contract_monthly_fee → merchant_contract
UPDATE contract_monthly_fee cmf
JOIN merchant_contract mc ON cmf.contract_id = mc.id
SET cmf.org_id = mc.org_id
WHERE cmf.org_id IS NULL;

-- contract_payment_plan → merchant_contract（需先确认外键名）
UPDATE contract_payment_plan cpp
JOIN merchant_contract mc ON cpp.contract_id = mc.id
SET cpp.org_id = mc.org_id
WHERE cpp.org_id IS NULL;

-- contract_fee_item → merchant_contract（同上）
-- joint_settlement → joint_contract
UPDATE joint_settlement js
JOIN joint_contract jc ON js.contract_id = jc.id
SET js.org_id = jc.org_id
WHERE js.org_id IS NULL;

-- merchant_sales_report → merchant_contract（如有 contract_id）
```

**P1 表**：类似上述，每张找到合适的父表/关联路径。

**回填完成后校验**：
```sql
SELECT 'contract_monthly_fee' AS t, COUNT(*) AS null_count
FROM contract_monthly_fee WHERE org_id IS NULL
UNION ALL
SELECT 'contract_payment_plan', COUNT(*) FROM contract_payment_plan WHERE org_id IS NULL
-- ... 其他表
;
-- 期望全部 0
```

**回填遇到无法关联的孤儿数据**：
- 选项 A：默认填总部 orgId（如 1）— 偏向保守
- 选项 B：填原创建人 user.org_id — 更准确但需多一次 JOIN
- 选项 C：标记 `org_id = NULL`，提示业务运营人员手工处理

### Phase C — 后端 Entity + 自动填充（1-2 天）

每张目标表对应的 Entity 类增加：
```java
@TableField(value = "org_id", fill = FieldFill.INSERT)
private Long orgId;
```

**自动填充**：通过 MyBatis Plus 的 `MetaObjectHandler`：
```java
@Component
public class CommonMetaObjectHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        Long currentOrgId = SecurityUtils.getCurrentOrgId();
        if (currentOrgId != null) {
            this.strictInsertFill(metaObject, "orgId", Long.class, currentOrgId);
        }
        // 其他自动填充字段：createBy / createTime（如尚未配置）
    }
}
```

如果项目已有 MetaObjectHandler，扩展它即可，不要重复。

### Phase D — Service 加 @DataPermission（2-3 天）

清点目标 Service 方法（按业务模块）：

**P0 模块**：
- `MerchantContractServiceImpl`（已有 @DataPermission 吗？需确认）
- `JointContractServiceImpl` / `JointSettlementServiceImpl`
- `ContractPaymentPlanServiceImpl`
- `ContractMonthlyFeeServiceImpl`
- `MerchantSalesReportServiceImpl`

**P1 模块**：
- `MerchantNegotiationServiceImpl`
- `MerchantPlacementServiceImpl`
- `MerchantProductContractServiceImpl`
- `MerchantInvoiceServiceImpl`
- `MerchantRenovationServiceImpl`
- `WorkOrderServiceImpl`

**给每个目标方法加注解**：
```java
@DataPermission(orgFieldName = "org_id")
public IPage<XxxVO> page(QueryWrapper<Xxx> wrapper, Page<Xxx> page) { ... }
```

**注意**：注解只在传入 QueryWrapper / Map 的方法上生效。如果 Service 用 `lambdaQuery()` 链式构造 QueryWrapper 后内部使用，需要把 wrapper 提到方法参数才行。

### Phase E — 验证（1 天）

**测试矩阵**：
- A 组织用户登录 → 创建合同 X → 验证 X.org_id = A
- B 组织用户登录 → 看不到 X
- A 组织用户登录 → 看到 X
- Admin 登录 → 看到所有

**性能回归**：
- 主要列表接口 RT 增加 < 10%
- EXPLAIN 主要 SQL 看是否命中 idx_org_id

---

## 风险与回滚

| 风险 | 等级 | 缓解 |
|------|------|------|
| DDL 阻塞写库 | 中 | 测试库可直接做；生产用 pt-osc |
| 回填漏数据导致部分记录 org_id=NULL | 高 | 校验脚本运行后强制 0 NULL；如有遗漏选项 A 默认值 |
| @DataPermission 加错位置导致接口超时或返回空 | 中 | 每个模块改完立即冒烟；保留旧逻辑作回滚 |
| MetaObjectHandler 改错影响所有插入 | 高 | 看是否已有 handler，扩展而非新建；新增前先单测 |
| AOP 不覆盖直接 mapper.xxx 的方法 | 中 | Phase D 中识别非 QueryWrapper 调用，改为统一走 Service+QueryWrapper |

**全局回滚预案**：
- DDL 回滚：`ALTER TABLE xxx DROP COLUMN org_id, DROP INDEX idx_org_id`
- 代码回滚：每个 Phase 完成单独 commit，可用 `git revert <commit>`
- 数据回滚：操作前 dump 备份所有目标表

---

## 工作量与节奏

| Phase | 估时 | 交付物 | 阻塞 Phase E |
|-------|------|--------|-----|
| A 表结构 | 1-2d | DDL 脚本 + 校验报告 | ✅ 必须 |
| B 数据回填 | 1d | 回填 SQL + 校验报告 | ✅ 必须 |
| C Entity + 自动填充 | 1-2d | Java 代码 + 单测 | ✅ 必须 |
| D Service 加注解 | 2-3d | 各模块 Service 改造 | ✅ 必须 |
| E 测试验证 | 1d | 测试报告 | — |
| **合计** | **6-9 天** | | |

原 plan 估 15-20 人日，因发现已有基础设施，**实际缩到 6-9 人日**。

---

## 我的执行建议

**只做 P0（5 张表）作为 Sprint 2.1**，**P1（10 张表）作为 Sprint 2.2**。原因：
1. P0 是钱相关 + 数据量大，价值最高
2. 一次改 21 张表很难收口
3. P0 跑通验证 AOP 真正拦截后，P1 就是机械式重复

**P0 按表逐个推进**：
- 单表：DDL → 回填 → Entity → 注解 → 测试验证 → 提交
- 完成 5 张后整体验收
- 暂停一次，确认无误再开 P1

---

## 待你确认的问题（开干前）

### 1. 范围
- 选项 A：先做 P0（5 张表），Sprint 2.1 范围
- 选项 B：P0 + P1 一次到位（15 张表），Sprint 2 完整
- 选项 C：自定义清单（比如先做合同账单系列）

### 2. 孤儿数据处理
回填时找不到合适父表关联（如某些表的 contract_id 已经无效）：
- 选项 A：默认填 `1001`（北京朝阳店——开发环境主组织）
- 选项 B：填 NULL，让 admin 后续手工处理（业务无感）
- 选项 C：报错停止，要求先清理孤儿数据

### 3. NOT NULL 时机
- 选项 A：保持 NULL 永久，避免 insert 时偶发空值阻断
- 选项 B：回填后立即 NOT NULL（强约束）

### 4. 备份要求
- 选项 A：操作前 mysqldump 全库（最稳）
- 选项 B：仅 dump 目标表
- 选项 C：信任测试环境，不备份直接干

### 5. 灰度
- 选项 A：单表逐个上（每张表完成 ABCD 四阶段后才下一张）
- 选项 B：批量 ABCD（A 全部 → B 全部 → C 全部 → D 全部）

我个人推荐：**1.A、2.A、3.A、4.B、5.A**（保守稳健 + 单表闭环）。

请你回复每个问题选项即可，我立即按顺序执行。
