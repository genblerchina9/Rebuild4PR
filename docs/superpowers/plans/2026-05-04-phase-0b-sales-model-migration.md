# Phase 0-B: 销售模型迁移（X1） 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 Phase 0 第二批数据模型改造——把销售三表 (`merchant_sales_report` / `merchant_sales_item` / `merchant_sales_payment`) 重命名为统一域命名 (`sales_record` / `sales_item` / `sales_payment`)，把 `joint_settlement` 重命名为 `business_settlement` 并加 `business_mode` 字段，新建 `sales_summary_daily` 快照表与 T+1 跑批任务。

**Architecture:** 走与 Plan 0-A 一致的"DB rename → Java 实体跟进 → 全局引用替换 → 编译/测试 → 提交"渐进路径。每张表的重命名作为独立 task 处理；快照表与跑批任务在最后一组 task 完成。所有改动在 feature branch 上做，最终合并回 master。

**Tech Stack:**
- Backend: Spring Boot 2.x + MyBatis-Plus + Lombok（**Java 8 严格遵守**）
- Scheduler: Spring `@Scheduled`（沿用项目现有调度框架，参考 `DashboardScheduler`、`ScheduledNotificationService` 模式）
- Database: MySQL 8.0
- Test: JUnit 5
- Migration: 顺序号 SQL 文件，从 `140` 开始（0-A 用了 120-138）
- Build: `JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q`
- Working DB: **`mall_manage_system_dev`**（影子库；原库 `mall_manage_system_test` 不动）

**Spec 引用:** `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` §2.3③⑦, §4.2

**Pre-req:** Plan 0-A 已合并到 master（commits `dd00ab3`..`a5965bc`，merge `aba4d4e`）

---

## File Structure (改动范围)

### 数据库迁移（新建，140 ~ 149）

| 文件 | 用途 |
|------|------|
| `database/sql/140_rename_merchant_sales_report_to_sales_record.sql` | Task 1 |
| `database/sql/141_rename_merchant_sales_item_to_sales_item.sql` | Task 2 |
| `database/sql/142_rename_merchant_sales_payment_to_sales_payment.sql` | Task 3 |
| `database/sql/143_sales_record_add_store_id.sql` | Task 4 |
| `database/sql/144_rename_joint_settlement_to_business_settlement.sql` | Task 6 |
| `database/sql/145_business_settlement_add_business_mode.sql` | Task 8 |
| `database/sql/146_create_sales_summary_daily.sql` | Task 10 |

### Java 文件改动

#### Rename（git mv + 内容更新）
| 旧路径 | 新路径 |
|--------|--------|
| `entity/MerchantSalesReport.java` | `entity/SalesRecord.java` |
| `entity/MerchantSalesItem.java` | `entity/SalesItem.java` |
| `entity/MerchantSalesPayment.java` | `entity/SalesPayment.java` |
| `mapper/MerchantSalesReportMapper.java` | `mapper/SalesRecordMapper.java` |
| `resources/mapper/MerchantSalesReportMapper.xml` | `resources/mapper/SalesRecordMapper.xml` |
| `joint/entity/JointSettlement.java` | `joint/entity/BusinessSettlement.java` |
| `joint/mapper/JointSettlementMapper.java` | `joint/mapper/BusinessSettlementMapper.java` |
| `joint/service/IJointSettlementService.java` | `joint/service/IBusinessSettlementService.java` |
| `joint/service/impl/JointSettlementServiceImpl.java` | `joint/service/impl/BusinessSettlementServiceImpl.java` |
| `joint/controller/JointSettlementController.java` | `joint/controller/BusinessSettlementController.java` |

#### 全局引用替换（无文件 rename，仅内容修改）
- 19 个引用 `MerchantSalesReport`/`merchant_sales_report` 的文件
- 24 个引用 `JointSettlement`/`joint_settlement` 的文件（注意：`JointSettlementFee` / `JointSettlementItem` / `JointSettlementInvoice*` 等子类**保留 Joint 前缀**，仅外部类名被替换）

#### 新建文件
| 路径 | 用途 |
|------|------|
| `entity/SalesSummaryDaily.java` | 快照表实体 |
| `mapper/SalesSummaryDailyMapper.java` | 快照表 Mapper |
| `resources/mapper/SalesSummaryDailyMapper.xml` | XML（含聚合 INSERT 语句） |
| `service/ISalesSummaryService.java` | 快照服务接口 |
| `service/impl/SalesSummaryServiceImpl.java` | 快照服务实现 |
| `scheduler/SalesSummaryScheduler.java` | T+1 02:00 跑批任务 |
| `test/.../entity/SalesRecordFieldTest.java` | 字段反射验收测试 |
| `test/.../service/impl/SalesSummaryServiceImplTest.java` | 快照逻辑单元测试 |

---

## Conventions（每个任务都遵循）

1. **Java 8 严格**（同 0-A）
2. **不引入 @TableLogic**（同 0-A）
3. **每个 task 末尾必须 commit**，前缀：`refactor:`(rename)、`feat:`(新增)、`test:`、`chore:`
4. **每改完一个 task，必须 `mvn compile -q`**；编译失败立即停止
5. **DDL 用 `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=<path>`**（read-only 查询用 `query_executor.py`）
6. **同名子类保留**：`JointSettlementFee` / `JointSettlementItem` / `JointSettlementInvoiceVO` / `JointSettlementPayDTO` 等命名不动，仅父类 `JointSettlement` 替换为 `BusinessSettlement`

---

## Pre-Execution: 切换 feature 分支

- [ ] **Step 0.1: 确认在 master**

```bash
cd D:/Rebuild4PR && git status -s -b
```
Expected: `## master` 顶部，工作树状态干净（除预存在的 untracked 文件）

- [ ] **Step 0.2: 创建并切到 feature 分支**

```bash
cd D:/Rebuild4PR && git checkout -b feature/phase-0b-sales-model-migration
```
Expected: `Switched to a new branch 'feature/phase-0b-sales-model-migration'`

---

## Task 1: 重命名 merchant_sales_report → sales_record（DB）

**Files:**
- Create: `database/sql/140_rename_merchant_sales_report_to_sales_record.sql`

- [ ] **Step 1.1: 创建迁移 SQL**

Create `database/sql/140_rename_merchant_sales_report_to_sales_record.sql`:

```sql
-- =============================================================
-- Phase 0-B · Task 1
-- 重命名 merchant_sales_report → sales_record
-- spec §2.3.3：统一销售域命名（X1）
-- 索引、外键、触发器随表迁移
-- =============================================================
RENAME TABLE merchant_sales_report TO sales_record;
```

- [ ] **Step 1.2: 执行迁移**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/140_rename_merchant_sales_report_to_sales_record.sql
```
Expected: `{"success": true, "statements_executed": 1, "database": "mall_manage_system_dev"}`

- [ ] **Step 1.3: 验证表已重命名 + 数据完整**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT 'sales_record' AS t, COUNT(*) AS row_count FROM sales_record UNION ALL SELECT 'old_table_exists', COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'merchant_sales_report';"
```
Expected:
- `sales_record` row_count = 169（与重命名前数据一致）
- `old_table_exists` = 0

- [ ] **Step 1.4: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/140_rename_merchant_sales_report_to_sales_record.sql && git commit -m "refactor: rename merchant_sales_report to sales_record (DB)"
```

---

## Task 2: 重命名 merchant_sales_item → sales_item（DB）

**Files:**
- Create: `database/sql/141_rename_merchant_sales_item_to_sales_item.sql`

- [ ] **Step 2.1: 创建迁移 SQL**

Create `database/sql/141_rename_merchant_sales_item_to_sales_item.sql`:

```sql
-- =============================================================
-- Phase 0-B · Task 2
-- 重命名 merchant_sales_item → sales_item
-- =============================================================
RENAME TABLE merchant_sales_item TO sales_item;
```

- [ ] **Step 2.2: 执行迁移**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/141_rename_merchant_sales_item_to_sales_item.sql
```
Expected: `{"success": true, "statements_executed": 1, ...}`

- [ ] **Step 2.3: 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS row_count FROM sales_item;"
```
Expected: row_count = 25

- [ ] **Step 2.4: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/141_rename_merchant_sales_item_to_sales_item.sql && git commit -m "refactor: rename merchant_sales_item to sales_item (DB)"
```

---

## Task 3: 重命名 merchant_sales_payment → sales_payment（DB）

**Files:**
- Create: `database/sql/142_rename_merchant_sales_payment_to_sales_payment.sql`

- [ ] **Step 3.1: 创建迁移 SQL**

Create `database/sql/142_rename_merchant_sales_payment_to_sales_payment.sql`:

```sql
-- =============================================================
-- Phase 0-B · Task 3
-- 重命名 merchant_sales_payment → sales_payment
-- =============================================================
RENAME TABLE merchant_sales_payment TO sales_payment;
```

- [ ] **Step 3.2: 执行迁移**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/142_rename_merchant_sales_payment_to_sales_payment.sql
```

- [ ] **Step 3.3: 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS row_count FROM sales_payment;"
```
Expected: row_count = 7

- [ ] **Step 3.4: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/142_rename_merchant_sales_payment_to_sales_payment.sql && git commit -m "refactor: rename merchant_sales_payment to sales_payment (DB)"
```

---

## Task 4: sales_record 加 store_id 字段 + Java 实体重命名

**Files:**
- Create: `database/sql/143_sales_record_add_store_id.sql`
- Rename: `entity/MerchantSalesReport.java` → `entity/SalesRecord.java`
- Rename: `entity/MerchantSalesItem.java` → `entity/SalesItem.java`
- Rename: `entity/MerchantSalesPayment.java` → `entity/SalesPayment.java`
- Rename: `mapper/MerchantSalesReportMapper.java` → `mapper/SalesRecordMapper.java`
- Rename: `resources/mapper/MerchantSalesReportMapper.xml` → `resources/mapper/SalesRecordMapper.xml`

- [ ] **Step 4.1: 创建 store_id 迁移 SQL**

Create `database/sql/143_sales_record_add_store_id.sql`:

```sql
-- =============================================================
-- Phase 0-B · Task 4
-- sales_record 加 store_id 字段（多门店管理）
-- 老数据：store_id 默认 NULL（未来由业务侧填写或从 org_id 派生）
-- 注：spec §2.3.3 同时要求 partner_id，已通过现有 merchant_id 满足，不重复加列
-- =============================================================

ALTER TABLE sales_record
    ADD COLUMN store_id BIGINT NULL DEFAULT NULL
        COMMENT '门店ID（与 org_id 配合使用，多门店报表聚合用）'
        AFTER org_id;

ALTER TABLE sales_record
    ADD INDEX idx_sales_record_store (store_id);
```

- [ ] **Step 4.2: 执行迁移并验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/143_sales_record_add_store_id.sql
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sales_record' AND column_name = 'store_id';"
```
Expected: COUNT = 1

- [ ] **Step 4.3: 重命名 Java 文件（git mv）**

```bash
cd D:/Rebuild4PR/backend/src/main/java/com/mallmanagesystem
git mv entity/MerchantSalesReport.java entity/SalesRecord.java
git mv entity/MerchantSalesItem.java entity/SalesItem.java
git mv entity/MerchantSalesPayment.java entity/SalesPayment.java
git mv mapper/MerchantSalesReportMapper.java mapper/SalesRecordMapper.java
cd D:/Rebuild4PR/backend/src/main/resources
git mv mapper/MerchantSalesReportMapper.xml mapper/SalesRecordMapper.xml
```

- [ ] **Step 4.4: 修改 SalesRecord.java 内部**

Read `D:/Rebuild4PR/backend/src/main/java/com/mallmanagesystem/entity/SalesRecord.java` and apply Edit:
- 替换 `@TableName("merchant_sales_report")` → `@TableName("sales_record")`
- 替换 `class MerchantSalesReport` → `class SalesRecord`
- 替换 `import com.mallmanagesystem.entity.MerchantSalesItem` → `import com.mallmanagesystem.entity.SalesItem`（List<MerchantSalesItem> → List<SalesItem>）
- 替换 `import com.mallmanagesystem.entity.MerchantSalesPayment` → `import com.mallmanagesystem.entity.SalesPayment`（List<MerchantSalesPayment> → List<SalesPayment>）
- 在 `org_id` 字段后追加 `store_id` 字段：

```java
    /** 门店ID（多门店报表聚合用） */
    @TableField("store_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long storeId;
```

- [ ] **Step 4.5: 修改 SalesItem.java 内部**

Read `D:/Rebuild4PR/backend/src/main/java/com/mallmanagesystem/entity/SalesItem.java` and apply Edit:
- `@TableName("merchant_sales_item")` → `@TableName("sales_item")`
- `class MerchantSalesItem` → `class SalesItem`

- [ ] **Step 4.6: 修改 SalesPayment.java 内部**

Read `D:/Rebuild4PR/backend/src/main/java/com/mallmanagesystem/entity/SalesPayment.java` and apply Edit:
- `@TableName("merchant_sales_payment")` → `@TableName("sales_payment")`
- `class MerchantSalesPayment` → `class SalesPayment`

- [ ] **Step 4.7: 修改 SalesRecordMapper.java**

Read and apply Edit:
- `class MerchantSalesReportMapper extends BaseMapper<MerchantSalesReport>` → `interface SalesRecordMapper extends BaseMapper<SalesRecord>`
- 更新 import：`MerchantSalesReport` → `SalesRecord`

- [ ] **Step 4.8: 修改 SalesRecordMapper.xml**

Read and apply Edit:
- namespace `...MerchantSalesReportMapper` → `...SalesRecordMapper`
- 所有 `resultType="...MerchantSalesReport"` → `resultType="...SalesRecord"`
- 所有 `from merchant_sales_report` / `INTO merchant_sales_report` → 对应 `sales_record`

- [ ] **Step 4.9: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/143_sales_record_add_store_id.sql backend/src/main/java/com/mallmanagesystem/entity/SalesRecord.java backend/src/main/java/com/mallmanagesystem/entity/SalesItem.java backend/src/main/java/com/mallmanagesystem/entity/SalesPayment.java backend/src/main/java/com/mallmanagesystem/mapper/SalesRecordMapper.java backend/src/main/resources/mapper/SalesRecordMapper.xml backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesReport.java backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesItem.java backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesPayment.java backend/src/main/java/com/mallmanagesystem/mapper/MerchantSalesReportMapper.java backend/src/main/resources/mapper/MerchantSalesReportMapper.xml
git commit -m "refactor: rename Sales entities + add store_id to sales_record"
```

> 编译先不跑 — Task 5 还没改完所有引用，必然会报错。

---

## Task 5: 全局引用替换（19 个文件）

**Files:** 全部以 Grep 列出，用 Python sed-style 批量替换

替换映射：
| 旧 | 新 |
|----|-----|
| `MerchantSalesReport` | `SalesRecord` |
| `merchantSalesReport` | `salesRecord` |
| `merchant_sales_report` | `sales_record` |
| `MerchantSalesItem` | `SalesItem` |
| `merchantSalesItem` | `salesItem` |
| `merchant_sales_item` | `sales_item` |
| `MerchantSalesPayment` | `SalesPayment` |
| `merchantSalesPayment` | `salesPayment` |
| `merchant_sales_payment` | `sales_payment` |
| `MerchantSalesReportMapper` | `SalesRecordMapper` |
| `merchantSalesReportMapper` | `salesRecordMapper` |

> 注意：替换顺序很重要——长字串先于短字串。`MerchantSalesReportMapper` 必须在 `MerchantSalesReport` 之前替换，否则会变成 `SalesRecordMapper`（重复替换）。

- [ ] **Step 5.1: 列出受影响文件**

```bash
cd D:/Rebuild4PR && grep -rln "MerchantSales\|merchant_sales_" backend/src --include="*.java" --include="*.xml" | grep -v "src/main/resources/sql/" | sort
```
Expected: 输出 ~16-19 个文件路径（不含 `src/main/resources/sql/26_*`、`31_*` 等历史 SQL 文件）

- [ ] **Step 5.2: 用 Python 批量替换**

执行：

```bash
cd D:/Rebuild4PR && python -c "
import os, re

# 替换映射，长字串优先
replacements = [
    # ('MerchantSalesReportMapper', 'SalesRecordMapper'),  # camelCase suffix
    # ('merchantSalesReportMapper', 'salesRecordMapper'),
    ('MerchantSalesReport', 'SalesRecord'),
    ('merchantSalesReport', 'salesRecord'),
    ('merchant_sales_report', 'sales_record'),
    ('MerchantSalesItem', 'SalesItem'),
    ('merchantSalesItem', 'salesItem'),
    ('merchant_sales_item', 'sales_item'),
    ('MerchantSalesPayment', 'SalesPayment'),
    ('merchantSalesPayment', 'salesPayment'),
    ('merchant_sales_payment', 'sales_payment'),
]

# 列出所有相关文件（排除 src/main/resources/sql/ 历史 SQL）
import subprocess
out = subprocess.check_output(['grep', '-rln', 'MerchantSales\\|merchant_sales_', 'backend/src', '--include=*.java', '--include=*.xml']).decode()
files = [l.strip() for l in out.splitlines() if l.strip() and 'src/main/resources/sql/' not in l]

for path in files:
    with open(path, 'r', encoding='utf-8') as f:
        content = f.read()
    original = content
    for old, new in replacements:
        content = content.replace(old, new)
    if content != original:
        with open(path, 'w', encoding='utf-8') as f:
            f.write(content)
        print(f'OK: {path}')
    else:
        print(f'NO CHANGE: {path}')
"
```
Expected: 16-19 行 OK 输出

- [ ] **Step 5.3: 验证残留**

```bash
cd D:/Rebuild4PR && grep -rln "MerchantSales\|merchant_sales_" backend/src --include="*.java" --include="*.xml" | grep -v "src/main/resources/sql/" 
```
Expected: 无输出（仅可能有 `src/main/resources/sql/` 中的历史 SQL，被 grep -v 排除）

- [ ] **Step 5.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -10
```
Expected: BUILD SUCCESS

如失败，逐文件用 grep 搜索遗漏的 `MerchantSales` 残留并 Edit 修复。

- [ ] **Step 5.5: 跑现有测试集**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -DfailIfNoTests=false 2>&1 | grep -E "Tests run|BUILD" | tail -5
```
Expected: 现有 41 个测试全过（0-A 落地状态）

- [ ] **Step 5.6: 提交**

```bash
cd D:/Rebuild4PR && git add -A backend/src && git commit -m "refactor: global replace MerchantSales* → Sales* (entity/service/mapper/controller refs in 16-19 files)"
```

---

## Task 6: 重命名 joint_settlement → business_settlement（DB）

**Files:**
- Create: `database/sql/144_rename_joint_settlement_to_business_settlement.sql`

- [ ] **Step 6.1: 创建迁移 SQL**

Create `database/sql/144_rename_joint_settlement_to_business_settlement.sql`:

```sql
-- =============================================================
-- Phase 0-B · Task 6
-- 重命名 joint_settlement → business_settlement
-- spec §2.3.7：统一结算域命名
-- 子表 joint_settlement_fee / joint_settlement_item 暂不重命名（spec 仅要求父表）
-- =============================================================
RENAME TABLE joint_settlement TO business_settlement;
```

- [ ] **Step 6.2: 执行迁移**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/144_rename_joint_settlement_to_business_settlement.sql
```

- [ ] **Step 6.3: 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS row_count FROM business_settlement;"
```
Expected: row_count = 6

- [ ] **Step 6.4: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/144_rename_joint_settlement_to_business_settlement.sql && git commit -m "refactor: rename joint_settlement to business_settlement (DB)"
```

---

## Task 7: 重命名 JointSettlement Java 实体 + Mapper + Service + Controller

**Files:** rename + content edit
- Rename: `joint/entity/JointSettlement.java` → `joint/entity/BusinessSettlement.java`
- Rename: `joint/mapper/JointSettlementMapper.java` → `joint/mapper/BusinessSettlementMapper.java`
- Rename: `joint/service/IJointSettlementService.java` → `joint/service/IBusinessSettlementService.java`
- Rename: `joint/service/impl/JointSettlementServiceImpl.java` → `joint/service/impl/BusinessSettlementServiceImpl.java`
- Rename: `joint/controller/JointSettlementController.java` → `joint/controller/BusinessSettlementController.java`

> 子类（`JointSettlementFee` / `JointSettlementItem` / `JointSettlementInvoiceVO` / `JointSettlementListVO` / `JointSettlementDetailVO` / `JointSettlementQueryDTO` / `JointSettlementPayDTO` / `JointSettlementSettleDTO` / `JointSettlementFeeVO` / `JointSettlementItemVO` / `JointSettlementFeeMapper` / `JointSettlementItemMapper` / `SettlementApprovalService`）**保留原命名**。

- [ ] **Step 7.1: git mv 重命名 5 个文件**

```bash
cd D:/Rebuild4PR/backend/src/main/java/com/mallmanagesystem/joint
git mv entity/JointSettlement.java entity/BusinessSettlement.java
git mv mapper/JointSettlementMapper.java mapper/BusinessSettlementMapper.java
git mv service/IJointSettlementService.java service/IBusinessSettlementService.java
git mv service/impl/JointSettlementServiceImpl.java service/impl/BusinessSettlementServiceImpl.java
git mv controller/JointSettlementController.java controller/BusinessSettlementController.java
```

- [ ] **Step 7.2: 检查并更新 BusinessSettlement.java 内部**

Read `joint/entity/BusinessSettlement.java`, then Edit:
- `@TableName("joint_settlement")` → `@TableName("business_settlement")`
- `class JointSettlement` → `class BusinessSettlement`

- [ ] **Step 7.3: 用 Python 批量更新 5 个 rename 后的文件 + 全局引用**

执行：

```bash
cd D:/Rebuild4PR && python -c "
import os, subprocess

# 替换 JointSettlement 父类引用 — 但保留所有子类（JointSettlement* + 后缀）的命名
# 因此用 word boundary 思路：JointSettlement 单独出现时替换；JointSettlementFee/Item/etc. 不变
import re

# 找所有需要改的文件（在 backend/src 内 + DTO/VO/service 等）
out = subprocess.check_output(['grep', '-rln', 'JointSettlement\\|joint_settlement', 'backend/src', '--include=*.java', '--include=*.xml']).decode()
files = [l.strip() for l in out.splitlines() if l.strip() and 'src/main/resources/sql/' not in l]

# 替换规则：
# 1. 'class JointSettlement '  -> 'class BusinessSettlement '
# 2. 'class IJointSettlementService' -> 'class IBusinessSettlementService'
# 3. 'class JointSettlementServiceImpl' -> 'class BusinessSettlementServiceImpl'
# 4. 'class JointSettlementController' -> 'class BusinessSettlementController'
# 5. 'class JointSettlementMapper extends BaseMapper<JointSettlement>' 这种 → BusinessSettlement
# 6. 'JointSettlement ' 单独单词 → 'BusinessSettlement '（不能匹配 JointSettlementFee 等）
# 7. 'JointSettlement>' 泛型场景 → 'BusinessSettlement>'
# 8. 'JointSettlement.class' → 'BusinessSettlement.class'
# 9. 'import .JointSettlement;' 单独 import → BusinessSettlement
# 10. 'IJointSettlementService' → 'IBusinessSettlementService'
# 11. 'JointSettlementMapper' (when not followed by 'Fee' or 'Item') → 'BusinessSettlementMapper'
# 12. 'JointSettlementServiceImpl' → 'BusinessSettlementServiceImpl'
# 13. 'JointSettlementController' → 'BusinessSettlementController'
# 14. 表名 'joint_settlement ' → 'business_settlement '（不能匹配 joint_settlement_fee/item）

# 用正则 \\bJointSettlement\\b（精确字边界）保护子类
pattern_word = re.compile(r'\\bJointSettlement\\b')
pattern_table = re.compile(r'\\bjoint_settlement\\b')
pattern_iface = re.compile(r'\\bIJointSettlementService\\b')
pattern_impl = re.compile(r'\\bJointSettlementServiceImpl\\b')
pattern_ctrl = re.compile(r'\\bJointSettlementController\\b')
pattern_mapper = re.compile(r'\\bJointSettlementMapper\\b')
pattern_field = re.compile(r'\\bjointSettlementService\\b')

for path in files:
    with open(path, 'r', encoding='utf-8') as f:
        content = f.read()
    original = content
    content = pattern_iface.sub('IBusinessSettlementService', content)
    content = pattern_impl.sub('BusinessSettlementServiceImpl', content)
    content = pattern_ctrl.sub('BusinessSettlementController', content)
    content = pattern_mapper.sub('BusinessSettlementMapper', content)
    content = pattern_field.sub('businessSettlementService', content)
    content = pattern_word.sub('BusinessSettlement', content)
    content = pattern_table.sub('business_settlement', content)
    if content != original:
        with open(path, 'w', encoding='utf-8') as f:
            f.write(content)
        print(f'OK: {path}')
    else:
        print(f'NO CHANGE: {path}')
"
```
Expected: 24 行左右 OK 输出

- [ ] **Step 7.4: 验证残留**

```bash
cd D:/Rebuild4PR && grep -rln "\\bJointSettlement\\b\\|\\bjoint_settlement\\b\\|\\bIJointSettlementService\\b\\|\\bJointSettlementMapper\\b\\|\\bjointSettlementService\\b" backend/src --include="*.java" --include="*.xml" | grep -v "src/main/resources/sql/"
```
Expected: 无输出（除历史 SQL 注释外）

- [ ] **Step 7.5: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -10
```
Expected: BUILD SUCCESS。如失败则逐文件检查残留 + 修复。

- [ ] **Step 7.6: 提交**

```bash
cd D:/Rebuild4PR && git add -A backend/src && git commit -m "refactor: rename JointSettlement entity/mapper/service/controller to BusinessSettlement (Joint* child classes preserved)"
```

---

## Task 8: business_settlement 加 business_mode 字段

**Files:**
- Create: `database/sql/145_business_settlement_add_business_mode.sql`
- Modify: `joint/entity/BusinessSettlement.java`

- [ ] **Step 8.1: 创建迁移 SQL**

Create `database/sql/145_business_settlement_add_business_mode.sql`:

```sql
-- =============================================================
-- Phase 0-B · Task 8
-- business_settlement 加 business_mode 字段
-- 老数据全部默认 JOINT（迄今所有结算单都是联营月结）
-- spec §2.3.7：覆盖联营月结、代销月结、统一收银月结
-- =============================================================

ALTER TABLE business_settlement
    ADD COLUMN business_mode VARCHAR(16) NOT NULL DEFAULT 'JOINT'
        COMMENT '业务模式：JOINT 联营 / CONSIGNMENT 代销 / LEASE_UNIFIED 租赁统一收银'
        AFTER org_id;

ALTER TABLE business_settlement
    ADD INDEX idx_settlement_business_mode (business_mode);
```

- [ ] **Step 8.2: 执行 + 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/145_business_settlement_add_business_mode.sql
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT business_mode, COUNT(*) AS cnt FROM business_settlement GROUP BY business_mode;"
```
Expected: 6 行 business_mode=JOINT

- [ ] **Step 8.3: 修改 BusinessSettlement.java**

Read `joint/entity/BusinessSettlement.java`, find `org_id` field, append after it:

```java
    /**
     * 业务模式：JOINT 联营 / CONSIGNMENT 代销 / LEASE_UNIFIED 租赁统一收银。
     * 老数据默认 JOINT。
     */
    @TableField("business_mode")
    private String businessMode;
```

如缺少 `@TableField` 的 import 已经在文件中存在，无需新增。

- [ ] **Step 8.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -5
```
Expected: BUILD SUCCESS

- [ ] **Step 8.5: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/145_business_settlement_add_business_mode.sql backend/src/main/java/com/mallmanagesystem/joint/entity/BusinessSettlement.java && git commit -m "feat: add business_mode field to business_settlement"
```

---

## Task 9: 创建 sales_summary_daily 快照表（DB）

**Files:**
- Create: `database/sql/146_create_sales_summary_daily.sql`

- [ ] **Step 9.1: 创建表迁移 SQL**

Create `database/sql/146_create_sales_summary_daily.sql`:

```sql
-- =============================================================
-- Phase 0-B · Task 9
-- 销售日级快照表（spec §4.2）
-- 每日凌晨从 sales_record + sales_item + sales_payment 聚合产生
-- 支持报表层"实时（今日）+ 快照（历史）"双轨查询
-- =============================================================

CREATE TABLE IF NOT EXISTS sales_summary_daily (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',

    -- 维度
    org_id BIGINT NOT NULL COMMENT '组织ID（多门店）',
    store_id BIGINT NULL COMMENT '门店ID',
    sale_date DATE NOT NULL COMMENT '业务日期',
    business_mode VARCHAR(16) NOT NULL COMMENT 'JOINT / SELF_OP / LEASE_UNIFIED',
    partner_id BIGINT NULL COMMENT '对手方ID（商户/供应商）',
    brand_id BIGINT NULL COMMENT '品牌ID',
    category_id BIGINT NULL COMMENT '类目ID',
    floor_id BIGINT NULL COMMENT '楼层ID',
    shop_id BIGINT NULL COMMENT '铺位ID',
    sku_id BIGINT NULL COMMENT 'SKU ID',
    dept_id BIGINT NULL COMMENT '业务部门ID',

    -- 数量
    sales_qty DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销售数量',
    return_qty DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货数量',
    net_qty DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '净数量 = sales - return',

    -- 金额（含税/去税/税）
    sales_gross DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销售含税',
    sales_net DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销售去税',
    sales_tax DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销项税',
    return_gross DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货含税',
    return_net DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货去税',
    return_tax DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货税额',

    -- 成本（自营场景；联营 NULL）
    cost_gross DECIMAL(18,4) NULL COMMENT '成本含税',
    cost_net DECIMAL(18,4) NULL COMMENT '成本去税',
    cost_tax DECIMAL(18,4) NULL COMMENT '成本税额',

    -- 扣点（联营场景）
    commission_rate DECIMAL(6,4) NULL COMMENT '加权平均扣点率',
    commission_amount DECIMAL(18,4) NULL COMMENT '扣点金额',

    -- 毛利双口径
    gross_profit_gross DECIMAL(18,4) NULL COMMENT '毛利含税口径',
    gross_profit_net DECIMAL(18,4) NULL COMMENT '毛利去税口径',

    -- 客单/连带
    order_count INT NOT NULL DEFAULT 0 COMMENT '订单数',
    customer_count INT NOT NULL DEFAULT 0 COMMENT '客户数（去重）',
    unit_per_customer DECIMAL(8,4) NULL COMMENT '连带率 = qty / order_count',

    -- 元数据
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '快照生成时间',

    PRIMARY KEY (id),
    UNIQUE KEY uk_dim (org_id, sale_date, business_mode, partner_id, brand_id, category_id, floor_id, shop_id, sku_id, dept_id),
    INDEX idx_sale_date (sale_date),
    INDEX idx_org_date (org_id, sale_date),
    INDEX idx_org_date_mode (org_id, sale_date, business_mode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售日级快照（T+1 跑批）';
```

- [ ] **Step 9.2: 执行 + 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/146_create_sales_summary_daily.sql
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE sales_summary_daily;"
```
Expected: 输出 ~30 列定义

- [ ] **Step 9.3: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/146_create_sales_summary_daily.sql && git commit -m "feat: create sales_summary_daily snapshot table"
```

---

## Task 10: SalesSummaryDaily entity + mapper

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/entity/SalesSummaryDaily.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/SalesSummaryDailyMapper.java`
- Create: `backend/src/main/resources/mapper/SalesSummaryDailyMapper.xml`

- [ ] **Step 10.1: 创建实体**

Create `backend/src/main/java/com/mallmanagesystem/entity/SalesSummaryDaily.java`:

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 销售日级快照（每日 T+1 02:00 跑批生成）。
 * 支撑报表层"实时（今日）+ 快照（历史）"双轨查询。
 */
@Data
@TableName("sales_summary_daily")
public class SalesSummaryDaily implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    // ===== 维度 =====
    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("store_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long storeId;

    @TableField("sale_date")
    private LocalDate saleDate;

    @TableField("business_mode")
    private String businessMode;

    @TableField("partner_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long partnerId;

    @TableField("brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    @TableField("category_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    @TableField("floor_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long floorId;

    @TableField("shop_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    // ===== 数量 =====
    @TableField("sales_qty")
    private BigDecimal salesQty;

    @TableField("return_qty")
    private BigDecimal returnQty;

    @TableField("net_qty")
    private BigDecimal netQty;

    // ===== 销售金额（含税/去税/税）=====
    @TableField("sales_gross")
    private BigDecimal salesGross;

    @TableField("sales_net")
    private BigDecimal salesNet;

    @TableField("sales_tax")
    private BigDecimal salesTax;

    @TableField("return_gross")
    private BigDecimal returnGross;

    @TableField("return_net")
    private BigDecimal returnNet;

    @TableField("return_tax")
    private BigDecimal returnTax;

    // ===== 成本（自营有，联营 NULL）=====
    @TableField("cost_gross")
    private BigDecimal costGross;

    @TableField("cost_net")
    private BigDecimal costNet;

    @TableField("cost_tax")
    private BigDecimal costTax;

    // ===== 扣点（联营有，自营 NULL）=====
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    @TableField("commission_amount")
    private BigDecimal commissionAmount;

    // ===== 毛利双口径 =====
    @TableField("gross_profit_gross")
    private BigDecimal grossProfitGross;

    @TableField("gross_profit_net")
    private BigDecimal grossProfitNet;

    // ===== 客单/连带 =====
    @TableField("order_count")
    private Integer orderCount;

    @TableField("customer_count")
    private Integer customerCount;

    @TableField("unit_per_customer")
    private BigDecimal unitPerCustomer;

    // ===== 元数据 =====
    @TableField("created_at")
    private LocalDateTime createdAt;
}
```

- [ ] **Step 10.2: 创建 Mapper 接口**

Create `backend/src/main/java/com/mallmanagesystem/mapper/SalesSummaryDailyMapper.java`:

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SalesSummaryDaily;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

@Mapper
public interface SalesSummaryDailyMapper extends BaseMapper<SalesSummaryDaily> {

    /**
     * 删除某日的所有快照（用于跑批前清理，保证幂等）。
     */
    int deleteBySaleDate(@Param("saleDate") LocalDate saleDate);

    /**
     * 从 sales_record + sales_item 聚合插入指定日期的快照。
     * 实现于 SalesSummaryDailyMapper.xml。
     * @return 写入的行数
     */
    int aggregateAndInsert(@Param("saleDate") LocalDate saleDate);
}
```

- [ ] **Step 10.3: 创建 Mapper XML（含聚合 INSERT）**

Create `backend/src/main/resources/mapper/SalesSummaryDailyMapper.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.SalesSummaryDailyMapper">

    <delete id="deleteBySaleDate">
        DELETE FROM sales_summary_daily WHERE sale_date = #{saleDate}
    </delete>

    <!--
      从 sales_record + sales_item 聚合写入快照。
      维度：org/store/business_mode/partner/brand/category/shop/sku/dept
      指标：销售/退货数量与金额、订单数
      联营场景下成本/毛利字段保持 NULL（仅自营有）；本聚合不计算扣点（留待业务层补全 Phase 1）
    -->
    <insert id="aggregateAndInsert">
        INSERT INTO sales_summary_daily (
            org_id, store_id, sale_date, business_mode,
            partner_id, brand_id, category_id, floor_id, shop_id, sku_id, dept_id,
            sales_qty, return_qty, net_qty,
            sales_gross, sales_net, sales_tax,
            return_gross, return_net, return_tax,
            order_count, customer_count, unit_per_customer,
            created_at
        )
        SELECT
            r.org_id,
            r.store_id,
            #{saleDate} AS sale_date,
            COALESCE(r.business_type, 'JOINT') AS business_mode,
            r.merchant_id AS partner_id,
            mp.brand_id,
            mp.category_id,
            NULL AS floor_id,
            r.shop_id,
            i.product_id AS sku_id,
            NULL AS dept_id,
            SUM(CASE WHEN i.quantity &gt; 0 THEN IFNULL(i.quantity, 0) ELSE 0 END) AS sales_qty,
            SUM(CASE WHEN i.quantity &lt; 0 THEN -IFNULL(i.quantity, 0) ELSE 0 END) AS return_qty,
            SUM(IFNULL(i.quantity, 0)) AS net_qty,
            SUM(CASE WHEN i.quantity &gt; 0 THEN IFNULL(i.gross_amount, 0) ELSE 0 END) AS sales_gross,
            SUM(CASE WHEN i.quantity &gt; 0 THEN IFNULL(i.net_amount, 0) ELSE 0 END) AS sales_net,
            SUM(CASE WHEN i.quantity &gt; 0 THEN IFNULL(i.tax_amount, 0) ELSE 0 END) AS sales_tax,
            SUM(CASE WHEN i.quantity &lt; 0 THEN -IFNULL(i.gross_amount, 0) ELSE 0 END) AS return_gross,
            SUM(CASE WHEN i.quantity &lt; 0 THEN -IFNULL(i.net_amount, 0) ELSE 0 END) AS return_net,
            SUM(CASE WHEN i.quantity &lt; 0 THEN -IFNULL(i.tax_amount, 0) ELSE 0 END) AS return_tax,
            COUNT(DISTINCT r.id) AS order_count,
            COUNT(DISTINCT r.id) AS customer_count,
            CASE WHEN COUNT(DISTINCT r.id) = 0 THEN NULL
                 ELSE SUM(IFNULL(i.quantity, 0)) / COUNT(DISTINCT r.id)
            END AS unit_per_customer,
            NOW() AS created_at
        FROM sales_record r
        LEFT JOIN sales_item i ON i.report_id = r.id
        LEFT JOIN merchant_product mp ON mp.id = i.product_id
        WHERE DATE(r.transaction_time) = #{saleDate}
        GROUP BY r.org_id, r.store_id, r.business_type,
                 r.merchant_id, mp.brand_id, mp.category_id,
                 r.shop_id, i.product_id
    </insert>
</mapper>
```

> 注意：sales_item 关联到 sales_record 的字段名是 `report_id`（旧 schema 沿用）；如果 X1 改名后字段被改成 `record_id` 需要在 XML 中相应更新。Step 10.4 会校验。

- [ ] **Step 10.4: 校验 sales_item 的外键字段名**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sales_item' AND COLUMN_NAME LIKE '%report%' OR COLUMN_NAME LIKE '%record%';"
```
Expected: 显示 `report_id`（沿用旧字段名）。如果显示 `record_id`，则把 XML 中 `i.report_id = r.id` 改为 `i.record_id = r.id`。

- [ ] **Step 10.5: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -5
```
Expected: BUILD SUCCESS

- [ ] **Step 10.6: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/main/java/com/mallmanagesystem/entity/SalesSummaryDaily.java backend/src/main/java/com/mallmanagesystem/mapper/SalesSummaryDailyMapper.java backend/src/main/resources/mapper/SalesSummaryDailyMapper.xml && git commit -m "feat: add SalesSummaryDaily entity, mapper and aggregation INSERT XML"
```

---

## Task 11: SalesSummaryService 快照服务

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/ISalesSummaryService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/SalesSummaryServiceImpl.java`
- Test: `backend/src/test/java/com/mallmanagesystem/service/impl/SalesSummaryServiceImplTest.java`

- [ ] **Step 11.1: 写失败测试**

Create `backend/src/test/java/com/mallmanagesystem/service/impl/SalesSummaryServiceImplTest.java`:

```java
package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.SalesSummaryDailyMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("SalesSummaryServiceImpl 快照服务测试")
public class SalesSummaryServiceImplTest {

    private SalesSummaryDailyMapper mapper;
    private SalesSummaryServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(SalesSummaryDailyMapper.class);
        service = new SalesSummaryServiceImpl(mapper);
    }

    @Test
    @DisplayName("snapshotForDate: 先删后写，保证幂等")
    void snapshotForDate_deletesBeforeInserting() {
        LocalDate date = LocalDate.of(2026, 5, 1);
        when(mapper.deleteBySaleDate(date)).thenReturn(3);
        when(mapper.aggregateAndInsert(date)).thenReturn(5);

        int rowsWritten = service.snapshotForDate(date);

        verify(mapper, times(1)).deleteBySaleDate(date);
        verify(mapper, times(1)).aggregateAndInsert(date);
        assertEquals(5, rowsWritten);
    }

    @Test
    @DisplayName("snapshotForDate: 接受空日期抛 IllegalArgumentException")
    void snapshotForDate_nullDate_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> service.snapshotForDate(null));
    }

    @Test
    @DisplayName("snapshotYesterday: 调用 snapshotForDate(yesterday)")
    void snapshotYesterday_passesYesterday() {
        when(mapper.deleteBySaleDate(any())).thenReturn(0);
        when(mapper.aggregateAndInsert(any())).thenReturn(2);

        int rowsWritten = service.snapshotYesterday();

        LocalDate expectedDate = LocalDate.now().minusDays(1);
        verify(mapper).deleteBySaleDate(expectedDate);
        verify(mapper).aggregateAndInsert(expectedDate);
        assertEquals(2, rowsWritten);
    }
}
```

- [ ] **Step 11.2: 跑测试确认失败**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -Dtest=SalesSummaryServiceImplTest -q 2>&1 | tail -10
```
Expected: 编译失败（`SalesSummaryServiceImpl` not found）

- [ ] **Step 11.3: 创建 Service 接口**

Create `backend/src/main/java/com/mallmanagesystem/service/ISalesSummaryService.java`:

```java
package com.mallmanagesystem.service;

import java.time.LocalDate;

/**
 * 销售日级快照服务（spec §4.2）。
 */
public interface ISalesSummaryService {

    /**
     * 为指定日期生成快照。先删除该日期既有快照，再从 sales_record/sales_item 聚合写入。
     * @return 写入行数
     */
    int snapshotForDate(LocalDate saleDate);

    /**
     * 为昨天生成快照（T+1 跑批入口）。
     * @return 写入行数
     */
    int snapshotYesterday();
}
```

- [ ] **Step 11.4: 创建 Service 实现**

Create `backend/src/main/java/com/mallmanagesystem/service/impl/SalesSummaryServiceImpl.java`:

```java
package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.SalesSummaryDailyMapper;
import com.mallmanagesystem.service.ISalesSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesSummaryServiceImpl implements ISalesSummaryService {

    private final SalesSummaryDailyMapper mapper;

    @Override
    @Transactional
    public int snapshotForDate(LocalDate saleDate) {
        if (saleDate == null) {
            throw new IllegalArgumentException("saleDate 不能为空");
        }
        long start = System.currentTimeMillis();
        int deleted = mapper.deleteBySaleDate(saleDate);
        int inserted = mapper.aggregateAndInsert(saleDate);
        log.info("Snapshot {} done: deleted={}, inserted={}, took={}ms",
                saleDate, deleted, inserted, System.currentTimeMillis() - start);
        return inserted;
    }

    @Override
    public int snapshotYesterday() {
        return snapshotForDate(LocalDate.now().minusDays(1));
    }
}
```

- [ ] **Step 11.5: 跑测试确认通过**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -Dtest=SalesSummaryServiceImplTest 2>&1 | grep -E "Tests run|BUILD"
```
Expected: `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0` + `BUILD SUCCESS`

- [ ] **Step 11.6: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/main/java/com/mallmanagesystem/service/ISalesSummaryService.java backend/src/main/java/com/mallmanagesystem/service/impl/SalesSummaryServiceImpl.java backend/src/test/java/com/mallmanagesystem/service/impl/SalesSummaryServiceImplTest.java && git commit -m "feat: add SalesSummaryService with idempotent daily snapshot logic"
```

---

## Task 12: 注册 T+1 02:00 定时任务

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/scheduler/SalesSummaryScheduler.java`

> 注：项目已有 `@EnableScheduling` 配置（参考 `DashboardScheduler.java`）。直接添加 `@Scheduled` 类即可。

- [ ] **Step 12.1: 验证项目已启用调度**

```bash
cd D:/Rebuild4PR && grep -rln "@EnableScheduling" backend/src/main/java | head -3
```
Expected: 至少一处（如 `MallManageSystemApplication.java` 或某个 config 类）。如未找到则需要在 plan 外补充 @EnableScheduling 配置。

- [ ] **Step 12.2: 创建 Scheduler**

Create `backend/src/main/java/com/mallmanagesystem/scheduler/SalesSummaryScheduler.java`:

```java
package com.mallmanagesystem.scheduler;

import com.mallmanagesystem.service.ISalesSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 销售日级快照定时任务（spec §4.2）。
 * 每日 T+1 02:00 跑批，把昨日的 sales_record + sales_item 聚合写入 sales_summary_daily。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SalesSummaryScheduler {

    private final ISalesSummaryService salesSummaryService;

    /**
     * Cron: 每日 02:00:00 触发。
     * 失败时 Spring 调度器会记录异常但不会重试；如需重试，调用 /admin/sales-summary/replay?date=YYYY-MM-DD（未来 admin API）。
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void runDailySnapshot() {
        try {
            int rows = salesSummaryService.snapshotYesterday();
            log.info("Daily sales snapshot completed: {} rows", rows);
        } catch (Exception e) {
            log.error("Daily sales snapshot failed", e);
        }
    }
}
```

- [ ] **Step 12.3: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -5
```
Expected: BUILD SUCCESS

- [ ] **Step 12.4: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/main/java/com/mallmanagesystem/scheduler/SalesSummaryScheduler.java && git commit -m "feat: register T+1 02:00 sales snapshot scheduled job"
```

---

## Task 13: SalesRecord 字段反射验收测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/entity/SalesRecordFieldTest.java`

- [ ] **Step 13.1: 写测试**

Create `backend/src/test/java/com/mallmanagesystem/entity/SalesRecordFieldTest.java`:

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SalesRecord 实体字段反射验证（Phase 0-B 验收）")
public class SalesRecordFieldTest {

    @Test
    @DisplayName("@TableName 应为 sales_record")
    void tableName_isSalesRecord() {
        TableName ann = SalesRecord.class.getAnnotation(TableName.class);
        assertNotNull(ann, "SalesRecord 必须有 @TableName 注解");
        assertEquals("sales_record", ann.value());
    }

    @Test
    @DisplayName("SalesRecord 必须包含 storeId 字段（Task 4 新增）")
    void hasStoreIdField() throws Exception {
        java.lang.reflect.Field f = SalesRecord.class.getDeclaredField("storeId");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("store_id", ann.value());
    }

    @Test
    @DisplayName("SalesRecord 必须保留含税四字段（Plan 0-A 引入）")
    void hasTaxFields() throws Exception {
        assertNotNull(SalesRecord.class.getDeclaredField("taxRate"));
        assertNotNull(SalesRecord.class.getDeclaredField("grossAmount"));
        assertNotNull(SalesRecord.class.getDeclaredField("taxAmount"));
        assertNotNull(SalesRecord.class.getDeclaredField("netAmount"));
    }

    @Test
    @DisplayName("SalesItem.@TableName = sales_item")
    void salesItemTableName() {
        TableName ann = SalesItem.class.getAnnotation(TableName.class);
        assertNotNull(ann);
        assertEquals("sales_item", ann.value());
    }

    @Test
    @DisplayName("SalesPayment.@TableName = sales_payment")
    void salesPaymentTableName() {
        TableName ann = SalesPayment.class.getAnnotation(TableName.class);
        assertNotNull(ann);
        assertEquals("sales_payment", ann.value());
    }
}
```

- [ ] **Step 13.2: 跑测试**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -Dtest=SalesRecordFieldTest 2>&1 | grep -E "Tests run|BUILD"
```
Expected: `Tests run: 5, Failures: 0, Errors: 0` + `BUILD SUCCESS`

- [ ] **Step 13.3: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/test/java/com/mallmanagesystem/entity/SalesRecordFieldTest.java && git commit -m "test: add SalesRecord field reflection tests for Phase 0-B acceptance"
```

---

## Task 14: BusinessSettlement 字段反射验收测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/joint/entity/BusinessSettlementFieldTest.java`

- [ ] **Step 14.1: 写测试**

Create `backend/src/test/java/com/mallmanagesystem/joint/entity/BusinessSettlementFieldTest.java`:

```java
package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BusinessSettlement 实体字段反射验证")
public class BusinessSettlementFieldTest {

    @Test
    @DisplayName("@TableName 应为 business_settlement")
    void tableName() {
        TableName ann = BusinessSettlement.class.getAnnotation(TableName.class);
        assertNotNull(ann);
        assertEquals("business_settlement", ann.value());
    }

    @Test
    @DisplayName("BusinessSettlement 必须包含 businessMode 字段")
    void hasBusinessModeField() throws Exception {
        java.lang.reflect.Field f = BusinessSettlement.class.getDeclaredField("businessMode");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("business_mode", ann.value());
    }
}
```

- [ ] **Step 14.2: 跑测试**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -Dtest=BusinessSettlementFieldTest 2>&1 | grep -E "Tests run|BUILD"
```
Expected: `Tests run: 2, Failures: 0` + `BUILD SUCCESS`

- [ ] **Step 14.3: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/test/java/com/mallmanagesystem/joint/entity/BusinessSettlementFieldTest.java && git commit -m "test: add BusinessSettlement field reflection tests"
```

---

## Task 15: 全量回归 + Phase 0-B 验收

- [ ] **Step 15.1: 跑全量测试集**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test 2>&1 | grep -E "Tests run:.*Failures|BUILD" | tail -5
```
Expected: `Tests run: 48+, Failures: 0, Errors: 0`（41 个 0-A 后 + 5 SalesRecordFieldTest + 2 BusinessSettlementFieldTest + 3 SalesSummaryServiceImplTest = ~51）

- [ ] **Step 15.2: DB schema 验收清单**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT TABLE_NAME, TABLE_ROWS FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN ('sales_record','sales_item','sales_payment','business_settlement','sales_summary_daily','merchant_sales_report','merchant_sales_item','merchant_sales_payment','joint_settlement') ORDER BY TABLE_NAME;"
```
Expected:
- `sales_record` (≈169) / `sales_item` (≈25) / `sales_payment` (≈7) / `business_settlement` (≈6) ✅ 存在
- `sales_summary_daily` (0) ✅ 存在
- `merchant_sales_*` 与 `joint_settlement` ❌ 不应出现（已重命名）

- [ ] **Step 15.3: 实跑一次快照（端到端验证）**

> 由于 dev 库 sales_record 中的 transaction_time 是历史数据，挑一个有数据的日期跑：

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT DATE(transaction_time) AS d, COUNT(*) AS cnt FROM sales_record WHERE transaction_time IS NOT NULL GROUP BY DATE(transaction_time) ORDER BY cnt DESC LIMIT 1;"
```

记录返回的日期 `<test_date>`。

> 然后用 SQL 直接调用聚合 INSERT（绕过 Service）来验证 XML 语法正确：

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql="DELETE FROM sales_summary_daily WHERE sale_date = '<test_date>'; INSERT INTO sales_summary_daily (org_id, store_id, sale_date, business_mode, partner_id, brand_id, category_id, floor_id, shop_id, sku_id, dept_id, sales_qty, return_qty, net_qty, sales_gross, sales_net, sales_tax, return_gross, return_net, return_tax, order_count, customer_count, unit_per_customer, created_at) SELECT r.org_id, r.store_id, '<test_date>', COALESCE(r.business_type, 'JOINT'), r.merchant_id, mp.brand_id, mp.category_id, NULL, r.shop_id, i.product_id, NULL, SUM(CASE WHEN i.quantity > 0 THEN IFNULL(i.quantity, 0) ELSE 0 END), SUM(CASE WHEN i.quantity < 0 THEN -IFNULL(i.quantity, 0) ELSE 0 END), SUM(IFNULL(i.quantity, 0)), SUM(CASE WHEN i.quantity > 0 THEN IFNULL(i.gross_amount, 0) ELSE 0 END), SUM(CASE WHEN i.quantity > 0 THEN IFNULL(i.net_amount, 0) ELSE 0 END), SUM(CASE WHEN i.quantity > 0 THEN IFNULL(i.tax_amount, 0) ELSE 0 END), SUM(CASE WHEN i.quantity < 0 THEN -IFNULL(i.gross_amount, 0) ELSE 0 END), SUM(CASE WHEN i.quantity < 0 THEN -IFNULL(i.net_amount, 0) ELSE 0 END), SUM(CASE WHEN i.quantity < 0 THEN -IFNULL(i.tax_amount, 0) ELSE 0 END), COUNT(DISTINCT r.id), COUNT(DISTINCT r.id), CASE WHEN COUNT(DISTINCT r.id) = 0 THEN NULL ELSE SUM(IFNULL(i.quantity, 0)) / COUNT(DISTINCT r.id) END, NOW() FROM sales_record r LEFT JOIN sales_item i ON i.report_id = r.id LEFT JOIN merchant_product mp ON mp.id = i.product_id WHERE DATE(r.transaction_time) = '<test_date>' GROUP BY r.org_id, r.store_id, r.business_type, r.merchant_id, mp.brand_id, mp.category_id, r.shop_id, i.product_id;"
```

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS rows_written, SUM(sales_gross) AS total_gross FROM sales_summary_daily WHERE sale_date = '<test_date>';"
```
Expected: `rows_written > 0`、`total_gross > 0`

- [ ] **Step 15.4: 验收清单（人工逐项确认）**

- [ ] DB: 4 张销售/结算表已重命名（sales_record/sales_item/sales_payment/business_settlement）
- [ ] DB: sales_summary_daily 表已创建
- [ ] DB: business_settlement 加 business_mode 字段，老数据全部 JOINT
- [ ] DB: sales_record 加 store_id 字段
- [ ] DB: 所有原表名（merchant_sales_*, joint_settlement）已不存在
- [ ] Java: 5 个 Java 类已重命名（SalesRecord/SalesItem/SalesPayment/BusinessSettlement + 4 配套 mapper/service/controller）
- [ ] Java: 19 个 sales 引用文件 + 24 个 settlement 引用文件已全部替换为新名（子类 JointSettlementFee/Item 等保留）
- [ ] Java: 编译通过，BUILD SUCCESS
- [ ] Test: SalesRecordFieldTest (5) + BusinessSettlementFieldTest (2) + SalesSummaryServiceImplTest (3) 全部通过
- [ ] Test: 0-A 既有的 BillFieldTest / TaxComputeUtilTest / DataPermissionAspectTest / DataScopeHelperTest 全部通过
- [ ] 端到端：sales_summary_daily 表能从真实数据成功聚合写入

- [ ] **Step 15.5: 更新 spec 附录 B**

Edit `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md`:

将附录 B 第 4 项的进度从：
```
**Plan 0-A（字段层扩展）已于 2026-05-04 完成**（feature/phase-0a-field-extensions 分支，17 个 task）；接下来 Plan 0-B（销售模型迁移 X1）/ 0-C（部门双线 + 操作范围）/ 0-D（凭证草稿入口）。
```

改为：
```
**Plan 0-A（字段层扩展）已于 2026-05-04 完成**（17 个 task）；**Plan 0-B（销售模型迁移 X1）已于 <完成日期> 完成**（15 个 task）；接下来 Plan 0-C（部门双线 + 操作范围）/ 0-D（凭证草稿入口）。
```

提交：

```bash
cd D:/Rebuild4PR && git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md && git commit -m "docs: mark Phase 0-B complete in design spec"
```

---

## Plan 0-B Self-Review

**Spec coverage 校验：** Plan 0-B 覆盖 spec 中的：
- §2.3.3 X1 销售模型重命名 ✓ Task 1-5
- §2.3.7 business_settlement 重命名 + business_mode ✓ Task 6-8
- §4.2 sales_summary_daily 快照 + T+1 跑批 ✓ Task 9-12

未覆盖（按拆分计划，留给 0-C/0-D）：
- 全部业务表加 dept_id（仅 sales_record 在 Plan 0-A 已加；其他表在 0-C 处理）
- sys_user_scope + 权限解析 → 0-C
- 凭证草稿推送骨架 → 0-D

**Placeholder 扫描：** 已自查无 TBD/TODO/泛泛"add validation"占位。SQL 完整、Java 代码完整、测试完整。Step 15.3 中 `<test_date>` 是占位符，但 Step 15.3 显式指出"记录返回的日期"，由执行人填入。

**Type consistency：** SalesRecord/SalesItem/SalesPayment/BusinessSettlement 命名跨 Task 4/5/7/13/14 引用一致。`@TableName` 与 `@TableField` 字符串值与 SQL 表/列名一致。`SalesSummaryDailyMapper` 接口方法 `deleteBySaleDate(LocalDate)` 与 `aggregateAndInsert(LocalDate)` 在 Task 10 定义后被 Task 11/12 严格调用。

---

## 执行指引

执行本 plan 推荐 **inline execution**（与 Plan 0-A 一致），保持执行节奏与 review 体验。
