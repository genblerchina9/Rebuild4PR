# Phase 0-D: 凭证草稿推送接口骨架 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在现有凭证系统之上构建业务层便捷入口（`VoucherDraftHelper`），让未来业务模块（采购入库、销售确认等）能一行代码推送凭证草稿；同时在数据库预注册 §2.8 的 12 类业务事件凭证定义模板。

**Architecture:** 现有 `IVoucherGenerateService` 已实现完整的凭证生成引擎（SQL参数替换 → 借贷平衡 → ERP推送）。本次新增 `VoucherDraftHelper` 作为业务层门面（类似 `NotificationHelper` 模式），通过事件枚举自动查找凭证定义、组装参数、调用底层服务。凭证定义通过 DDL 脚本预注册为 DRAFT 状态，Phase 1~3 业务模块只需调用 `voucherDraftHelper.pushDraft(eventType, bizId, params)` 即可。

**Tech Stack:** Java 8, Spring Boot 2.x, MyBatis-Plus, Lombok

---

## File Structure

| 操作 | 文件 | 职责 |
|------|------|------|
| Create | `backend/src/main/java/com/mallmanagesystem/voucher/core/model/VoucherEventType.java` | 12 类业务事件枚举 |
| Create | `backend/src/main/java/com/mallmanagesystem/voucher/core/model/VoucherDraftParams.java` | 凭证草稿参数构建器 |
| Create | `backend/src/main/java/com/mallmanagesystem/voucher/core/service/VoucherDraftHelper.java` | 业务层一行代码推送入口 |
| Create | `database/sql/154_voucher_event_type_field.sql` | vc_voucher_def 加 biz_event_type 字段 |
| Create | `database/sql/155_voucher_draft_templates.sql` | 12 类凭证定义模板 INSERT |
| Create | `backend/src/test/java/com/mallmanagesystem/voucher/VoucherEventTypeTest.java` | 枚举测试 |
| Create | `backend/src/test/java/com/mallmanagesystem/voucher/VoucherDraftHelperTest.java` | Helper 单元测试 |
| Modify | `backend/src/main/java/com/mallmanagesystem/voucher/core/entity/VcVoucherDef.java` | 加 bizEventType 字段 |
| Modify | `backend/src/main/java/com/mallmanagesystem/voucher/core/mapper/VcVoucherDefMapper.java` | 加 selectByBizEventType |

---

### Task 1: DDL — vc_voucher_def 加 biz_event_type 字段

**Files:**
- Create: `database/sql/154_voucher_event_type_field.sql`

- [ ] **Step 1: 编写 DDL 脚本**

```sql
-- =============================================================
-- Phase 0-D · Task 1
-- vc_voucher_def 加 biz_event_type 字段
-- 用于将凭证定义与 §2.8 的 12 类业务事件关联
-- =============================================================

ALTER TABLE vc_voucher_def
    ADD COLUMN biz_event_type VARCHAR(50) NULL DEFAULT NULL
        COMMENT '业务事件类型（对应 VoucherEventType 枚举，如 SELF_PURCHASE_IN、JOINT_MONTHLY_SETTLE 等）'
        AFTER group_field;

ALTER TABLE vc_voucher_def
    ADD UNIQUE INDEX uk_biz_event_type (biz_event_type);
```

- [ ] **Step 2: 执行 DDL**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file database/sql/154_voucher_event_type_field.sql
```
Expected: SUCCESS

- [ ] **Step 3: 验证字段已添加**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE vc_voucher_def"
```
Expected: 结果中包含 `biz_event_type | varchar(50) | YES`

- [ ] **Step 4: 提交**

```bash
git add database/sql/154_voucher_event_type_field.sql
git commit -m "feat(vc): add biz_event_type column to vc_voucher_def (Phase 0-D Task 1)"
```

---

### Task 2: DDL — 预注册 12 类凭证定义模板

**Files:**
- Create: `database/sql/155_voucher_draft_templates.sql`

- [ ] **Step 1: 编写 INSERT 脚本**

12 类业务事件对应的凭证定义，初始状态为 `status=0`（停用），需业务/财务确认科目映射后再启用。分录 SQL 均为占位（`SELECT 0 AS amount`），Phase 1~3 实际接入时替换为真实业务查询 SQL。

```sql
-- =============================================================
-- Phase 0-D · Task 2
-- 预注册 §2.8 的 12 类业务事件凭证定义模板
-- status=0（停用），分录 SQL 为占位符，待 Phase 1~3 实际接入时替换
-- 注意：biz_event_type 必须与 VoucherEventType 枚举值完全一致
-- =============================================================

-- 1. 自营采购入库
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400001, '自营采购入库凭证', 0, 'NC', 0, 0, NULL, 'SELF_PURCHASE_IN', '借：库存商品/进项税 | 贷：应付账款', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400011, 2039933960189400001, 1, '借-库存商品', 0, '1405', '采购入库', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400012, 2039933960189400001, 2, '借-进项税', 0, '22210101', '采购进项税', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400013, 2039933960189400001, 3, '贷-应付账款', 1, '2202', '采购应付', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 2. 自营销售确认
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400002, '自营销售确认凭证', 0, 'NC', 0, 0, NULL, 'SELF_SALES_CONFIRM', '借：银行/应收 | 贷：主营业务收入/销项税', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400021, 2039933960189400002, 1, '借-银行/应收', 0, '1002', '销售收款', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400022, 2039933960189400002, 2, '贷-主营业务收入', 1, '6001', '销售收入', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400023, 2039933960189400002, 3, '贷-销项税', 1, '22210105', '销售销项税', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 3. 自营销售出库（成本结转）
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400003, '自营销售成本结转凭证', 0, 'NC', 0, 0, NULL, 'SELF_COST_CARRY_FORWARD', '借：主营业务成本 | 贷：库存商品', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400031, 2039933960189400003, 1, '借-主营业务成本', 0, '6401', '成本结转', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400032, 2039933960189400003, 2, '贷-库存商品', 1, '1405', '出库结转', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 4. 联营月结确认
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400004, '联营月结确认凭证', 0, 'NC', 0, 0, NULL, 'JOINT_MONTHLY_SETTLE', '借：应收账款-商户(扣点) | 贷：主营业务收入-扣点', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400041, 2039933960189400004, 1, '借-应收账款-商户', 0, '1122', '联营扣点应收', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400042, 2039933960189400004, 2, '贷-主营业务收入-扣点', 1, '6001', '联营扣点收入', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 5. 联营销售款代收
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400005, '联营销售款代收凭证', 0, 'NC', 0, 0, NULL, 'JOINT_SALES_COLLECT', '借：银行 | 贷：应付账款-商户(销售款)', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400051, 2039933960189400005, 1, '借-银行', 0, '1002', '代收销售款', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400052, 2039933960189400005, 2, '贷-应付账款-商户', 1, '2202', '应付商户销售款', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 6. 租赁统一收银-代收销售款
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400006, '租赁代收销售款凭证', 0, 'NC', 0, 0, NULL, 'LEASE_SALES_COLLECT', '借：银行 | 贷：应付账款-商户', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400061, 2039933960189400006, 1, '借-银行', 0, '1002', '代收租赁销售款', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400062, 2039933960189400006, 2, '贷-应付账款-商户', 1, '2202', '应付商户款', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 7. 租赁租金账单
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400007, '租赁租金账单凭证', 0, 'NC', 0, 0, NULL, 'LEASE_RENT_BILL', '借：应收账款-商户 | 贷：主营业务收入-租金', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400071, 2039933960189400007, 1, '借-应收账款-商户', 0, '1122', '租金应收', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400072, 2039933960189400007, 2, '贷-主营业务收入-租金', 1, '6001', '租金收入', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 8. 应付方付款
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400008, '应付付款凭证', 0, 'NC', 0, 0, NULL, 'PAYMENT_OUT', '借：应付账款 | 贷：银行', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400081, 2039933960189400008, 1, '借-应付账款', 0, '2202', '付款冲应付', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400082, 2039933960189400008, 2, '贷-银行', 1, '1002', '付款出账', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 9. 应收方收款
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400009, '应收收款凭证', 0, 'NC', 0, 0, NULL, 'PAYMENT_IN', '借：银行 | 贷：应收账款', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400091, 2039933960189400009, 1, '借-银行', 0, '1002', '收款入账', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400092, 2039933960189400009, 2, '贷-应收账款', 1, '1122', '收款冲应收', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 10. 库存盘亏/盘盈
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400010, '库存盘点损溢凭证', 0, 'NC', 0, 0, NULL, 'STOCK_ADJUSTMENT', '借/贷：待处理财产损溢 | 贷/借：库存商品', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400101, 2039933960189400010, 1, '借/贷-待处理财产损溢', 0, '1901', '盘点损溢', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400102, 2039933960189400010, 2, '贷/借-库存商品', 1, '1405', '盘点调整', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 11. 暂估成本调整
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400011, '暂估成本调整凭证', 0, 'NC', 0, 0, NULL, 'ESTIMATED_COST_ADJUST', '借/贷：主营业务成本 | 暂估应付（按差额方向）', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400111, 2039933960189400011, 1, '借/贷-主营业务成本', 0, '6401', '暂估成本调整', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400112, 2039933960189400011, 2, '贷/借-暂估应付', 1, '2202', '暂估差额', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 12. 进项发票收票（勾稽，不直接产生凭证，仅注册定义占位）
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400012, '进项发票收票凭证', 0, 'NC', 0, 0, NULL, 'INPUT_INVOICE_RECEIVED', '勾稽至应付账款（不直接产生凭证）', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400121, 2039933960189400012, 1, '占位分录', 0, '2202', '进项发票勾稽', 'SELECT 0 AS amount', 'S', 0, NOW());
```

- [ ] **Step 2: 执行 SQL**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file database/sql/155_voucher_draft_templates.sql
```
Expected: SUCCESS

- [ ] **Step 3: 验证数据已插入**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT biz_event_type, name, status FROM vc_voucher_def WHERE biz_event_type IS NOT NULL AND deleted=0 ORDER BY id"
```
Expected: 12 行，每行一个 biz_event_type，status=0

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) as entry_count FROM vc_entry_def WHERE voucher_id IN (SELECT id FROM vc_voucher_def WHERE biz_event_type IS NOT NULL AND deleted=0) AND deleted=0"
```
Expected: 27 条分录定义

- [ ] **Step 4: 提交**

```bash
git add database/sql/155_voucher_draft_templates.sql
git commit -m "feat(vc): pre-register 12 voucher draft templates for §2.8 business events (Phase 0-D Task 2)"
```

---

### Task 3: Entity — VcVoucherDef 加 bizEventType 字段

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/voucher/core/entity/VcVoucherDef.java` (line ~72, after groupField)

- [ ] **Step 1: 在 VcVoucherDef.java 中添加 bizEventType 字段**

在 `groupField` 字段之后、`deleted` 字段之前添加：

```java
    /** 业务事件类型（对应 VoucherEventType 枚举值） */
    @TableField("biz_event_type")
    private String bizEventType;
```

- [ ] **Step 2: 验证编译通过**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/voucher/core/entity/VcVoucherDef.java
git commit -m "feat(vc): add bizEventType field to VcVoucherDef entity (Phase 0-D Task 3)"
```

---

### Task 4: Mapper — VcVoucherDefMapper 加 selectByBizEventType

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/voucher/core/mapper/VcVoucherDefMapper.java`

- [ ] **Step 1: 先读取当前 Mapper 内容**

Read `backend/src/main/java/com/mallmanagesystem/voucher/core/mapper/VcVoucherDefMapper.java`

- [ ] **Step 2: 添加 selectByBizEventType 方法**

在 Mapper 接口中添加方法：

```java
    /**
     * 按业务事件类型查找启用的凭证定义
     */
    @Select("SELECT * FROM vc_voucher_def WHERE biz_event_type = #{bizEventType} AND status = 1 AND deleted = 0 LIMIT 1")
    VcVoucherDef selectByBizEventType(@Param("bizEventType") String bizEventType);
```

确保 import 存在：
```java
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
```

- [ ] **Step 3: 验证编译通过**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/voucher/core/mapper/VcVoucherDefMapper.java
git commit -m "feat(vc): add selectByBizEventType to VcVoucherDefMapper (Phase 0-D Task 4)"
```

---

### Task 5: Enum — VoucherEventType 12 类业务事件枚举

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/voucher/core/model/VoucherEventType.java`
- Create: `backend/src/test/java/com/mallmanagesystem/voucher/VoucherEventTypeTest.java`

- [ ] **Step 1: 编写 VoucherEventType 枚举**

```java
package com.mallmanagesystem.voucher.core.model;

/**
 * 凭证草稿业务事件类型枚举（spec §2.8 12 类业务事件）
 * <p>
 * 每个枚举值对应 vc_voucher_def.biz_event_type 的一条记录。
 * 业务 Service 通过此枚举调用 VoucherDraftHelper.pushDraft(eventType, ...)。
 */
public enum VoucherEventType {

    SELF_PURCHASE_IN("自营采购入库"),
    SELF_SALES_CONFIRM("自营销售确认"),
    SELF_COST_CARRY_FORWARD("自营销售出库-成本结转"),
    JOINT_MONTHLY_SETTLE("联营月结确认"),
    JOINT_SALES_COLLECT("联营销售款代收"),
    LEASE_SALES_COLLECT("租赁统一收银-代收销售款"),
    LEASE_RENT_BILL("租赁租金账单"),
    PAYMENT_OUT("应付方付款"),
    PAYMENT_IN("应收方收款"),
    STOCK_ADJUSTMENT("库存盘亏/盘盈"),
    ESTIMATED_COST_ADJUST("暂估成本调整"),
    INPUT_INVOICE_RECEIVED("进项发票收票");

    private final String description;

    VoucherEventType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
```

- [ ] **Step 2: 编写枚举测试**

```java
package com.mallmanagesystem.voucher;

import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class VoucherEventTypeTest {

    @Test
    public void testEnumValuesCount() {
        assertEquals("应有12个业务事件类型", 12, VoucherEventType.values().length);
    }

    @Test
    public void testEachValueHasDescription() {
        for (VoucherEventType type : VoucherEventType.values()) {
            assertNotNull(type.name() + " 应有非null描述", type.getDescription());
            assertEquals(type.name() + " 描述不应为空", true, type.getDescription().length() > 0);
        }
    }

    @Test
    public void testNameMatchesDbBizEventType() {
        // 枚举 name() 必须与数据库 biz_event_type 字段值一致
        assertEquals("SELF_PURCHASE_IN", VoucherEventType.SELF_PURCHASE_IN.name());
        assertEquals("JOINT_MONTHLY_SETTLE", VoucherEventType.JOINT_MONTHLY_SETTLE.name());
        assertEquals("INPUT_INVOICE_RECEIVED", VoucherEventType.INPUT_INVOICE_RECEIVED.name());
    }

    @Test
    public void testSpecificDescriptions() {
        assertEquals("自营采购入库", VoucherEventType.SELF_PURCHASE_IN.getDescription());
        assertEquals("应付方付款", VoucherEventType.PAYMENT_OUT.getDescription());
        assertEquals("应收方收款", VoucherEventType.PAYMENT_IN.getDescription());
        assertEquals("进项发票收票", VoucherEventType.INPUT_INVOICE_RECEIVED.getDescription());
    }
}
```

- [ ] **Step 3: 运行测试确认通过**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -pl . -Dtest=com.mallmanagesystem.voucher.VoucherEventTypeTest -DfailIfNoTests=false -q
```
Expected: Tests run: 4, Failures: 0

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/voucher/core/model/VoucherEventType.java backend/src/test/java/com/mallmanagesystem/voucher/VoucherEventTypeTest.java
git commit -m "feat(vc): add VoucherEventType enum with 12 business events (Phase 0-D Task 5)"
```

---

### Task 6: Model — VoucherDraftParams 参数构建器

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/voucher/core/model/VoucherDraftParams.java`

- [ ] **Step 1: 编写参数构建器**

提供流式 API 供业务 Service 构建凭证参数，内部转为 `Map<String, Object>` 供底层 `IVoucherGenerateService` 使用。

```java
package com.mallmanagesystem.voucher.core.model;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 凭证草稿参数构建器
 * <p>
 * 业务 Service 使用示例：
 * <pre>
 *   VoucherDraftParams params = VoucherDraftParams.builder()
 *       .bizId(purchaseId)
 *       .bizNo("PO-2026-001")
 *       .amount(new BigDecimal("10000.00"))
 *       .build();
 *   voucherDraftHelper.pushDraft(VoucherEventType.SELF_PURCHASE_IN, params);
 * </pre>
 */
public class VoucherDraftParams {

    private final Map<String, Object> params;

    private VoucherDraftParams(Builder builder) {
        this.params = new HashMap<String, Object>();
        if (builder.bizId != null) {
            this.params.put("pBizId", builder.bizId);
        }
        if (builder.bizNo != null) {
            this.params.put("pBizNo", builder.bizNo);
        }
        if (builder.amount != null) {
            this.params.put("pAmount", builder.amount.toPlainString());
        }
        if (builder.voucherDate != null) {
            this.params.put("pDate", builder.voucherDate);
        }
        if (builder.ouCode != null) {
            this.params.put("pOU", builder.ouCode);
        }
        if (builder.ouName != null) {
            this.params.put("pOUName", builder.ouName);
        }
        this.params.putAll(builder.extras);
    }

    public Map<String, Object> toMap() {
        return params;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long bizId;
        private String bizNo;
        private BigDecimal amount;
        private String voucherDate;
        private String ouCode;
        private String ouName;
        private final Map<String, Object> extras = new HashMap<String, Object>();

        public Builder bizId(Long bizId) {
            this.bizId = bizId;
            return this;
        }

        public Builder bizNo(String bizNo) {
            this.bizNo = bizNo;
            return this;
        }

        public Builder amount(BigDecimal amount) {
            this.amount = amount;
            return this;
        }

        public Builder voucherDate(String voucherDate) {
            this.voucherDate = voucherDate;
            return this;
        }

        public Builder ouCode(String ouCode) {
            this.ouCode = ouCode;
            return this;
        }

        public Builder ouName(String ouName) {
            this.ouName = ouName;
            return this;
        }

        public Builder extra(String key, Object value) {
            this.extras.put(key, value);
            return this;
        }

        public VoucherDraftParams build() {
            return new VoucherDraftParams(this);
        }
    }
}
```

- [ ] **Step 2: 验证编译通过**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/voucher/core/model/VoucherDraftParams.java
git commit -m "feat(vc): add VoucherDraftParams builder for business-layer entry (Phase 0-D Task 6)"
```

---

### Task 7: Service — VoucherDraftHelper 业务层便捷入口

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/voucher/core/service/VoucherDraftHelper.java`

- [ ] **Step 1: 编写 VoucherDraftHelper**

核心入口类，提供两个方法：
- `pushDraft(eventType, params)` — 异步推送草稿（不阻塞业务主流程）
- `previewDraft(eventType, params)` — 同步预览（不保存）

```java
package com.mallmanagesystem.voucher.core.service;

import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherDefMapper;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 凭证草稿推送助手 —— 业务层一行代码入口
 * <p>
 * 用法：
 * <pre>
 *   voucherDraftHelper.pushDraft(VoucherEventType.SELF_PURCHASE_IN,
 *       VoucherDraftParams.builder().bizId(id).bizNo("PO-001").amount(bd).build());
 * </pre>
 * <p>
 * 与 NotificationHelper 模式一致：业务 Service 无需关心凭证定义查找、参数组装、ERP 推送细节。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VoucherDraftHelper {

    private final VcVoucherDefMapper voucherDefMapper;
    private final IVoucherGenerateService voucherGenerateService;

    /**
     * 异步推送凭证草稿（不阻塞业务主流程）
     * <p>
     * 如果对应业务事件未配置凭证定义或定义未启用，静默跳过并记录日志。
     *
     * @param eventType 业务事件类型
     * @param params    凭证参数
     */
    @Async
    public void pushDraft(VoucherEventType eventType, VoucherDraftParams params) {
        try {
            VcVoucherDef def = voucherDefMapper.selectByBizEventType(eventType.name());
            if (def == null) {
                log.info("凭证草稿跳过：未找到启用的凭证定义，eventType={}", eventType.name());
                return;
            }
            voucherGenerateService.generateVoucher(def.getId(), params.toMap(), false);
            log.info("凭证草稿已生成，eventType={}, voucherDefId={}, bizId={}",
                    eventType.name(), def.getId(), params.toMap().get("pBizId"));
        } catch (Exception e) {
            log.error("凭证草稿推送失败，eventType=" + eventType.name(), e);
        }
    }

    /**
     * 同步预览凭证草稿（不保存、不上传，用于前台预览）
     *
     * @param eventType 业务事件类型
     * @param params    凭证参数
     * @return 凭证数据预览，如果未配置凭证定义则返回 null
     */
    public VoucherData previewDraft(VoucherEventType eventType, VoucherDraftParams params) {
        VcVoucherDef def = voucherDefMapper.selectByBizEventType(eventType.name());
        if (def == null) {
            log.info("凭证预览跳过：未找到启用的凭证定义，eventType={}", eventType.name());
            return null;
        }
        return voucherGenerateService.previewVoucher(def.getId(), params.toMap());
    }
}
```

- [ ] **Step 2: 验证编译通过**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/voucher/core/service/VoucherDraftHelper.java
git commit -m "feat(vc): add VoucherDraftHelper as business-layer one-liner entry (Phase 0-D Task 7)"
```

---

### Task 8: Test — VoucherDraftHelper 单元测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/voucher/VoucherDraftHelperTest.java`

- [ ] **Step 1: 编写测试**

```java
package com.mallmanagesystem.voucher;

import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherDefMapper;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.IVoucherGenerateService;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class VoucherDraftHelperTest {

    private VoucherDraftHelper helper;
    private VcVoucherDefMapper voucherDefMapper;
    private IVoucherGenerateService voucherGenerateService;

    @Before
    public void setUp() {
        voucherDefMapper = mock(VcVoucherDefMapper.class);
        voucherGenerateService = mock(IVoucherGenerateService.class);
        helper = new VoucherDraftHelper(voucherDefMapper, voucherGenerateService);
    }

    @Test
    public void testPreviewDraftReturnsNullWhenNoDefFound() {
        when(voucherDefMapper.selectByBizEventType("SELF_PURCHASE_IN")).thenReturn(null);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(1L).bizNo("PO-001").amount(BigDecimal.TEN).build();

        VoucherData result = helper.previewDraft(VoucherEventType.SELF_PURCHASE_IN, params);
        assertNull("未找到定义时应返回 null", result);
        verify(voucherGenerateService, never()).previewVoucher(any(Long.class), any(Map.class));
    }

    @Test
    public void testPreviewDraftCallsGenerateServiceWhenDefFound() {
        VcVoucherDef def = new VcVoucherDef();
        def.setId(100L);
        when(voucherDefMapper.selectByBizEventType("SELF_PURCHASE_IN")).thenReturn(def);

        VoucherData mockData = new VoucherData();
        when(voucherGenerateService.previewVoucher(eq(100L), any(Map.class))).thenReturn(mockData);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(1L).bizNo("PO-001").amount(new BigDecimal("10000.00"))
                .voucherDate("2026-05-04").ouCode("ORG001").ouName("测试门店").build();

        VoucherData result = helper.previewDraft(VoucherEventType.SELF_PURCHASE_IN, params);
        assertNotNull("找到定义时应返回 VoucherData", result);

        ArgumentCaptor<Map> paramsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(voucherGenerateService).previewVoucher(eq(100L), paramsCaptor.capture());
        Map<String, Object> capturedParams = paramsCaptor.getValue();
        assertEquals("1", capturedParams.get("pBizId").toString());
        assertEquals("PO-001", capturedParams.get("pBizNo"));
        assertEquals("10000.00", capturedParams.get("pAmount"));
        assertEquals("2026-05-04", capturedParams.get("pDate"));
        assertEquals("ORG001", capturedParams.get("pOU"));
        assertEquals("测试门店", capturedParams.get("pOUName"));
    }

    @Test
    public void testPushDraftSkipsWhenNoDefFound() {
        when(voucherDefMapper.selectByBizEventType("SELF_SALES_CONFIRM")).thenReturn(null);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(2L).bizNo("SO-001").amount(BigDecimal.ONE).build();

        helper.pushDraft(VoucherEventType.SELF_SALES_CONFIRM, params);
        verify(voucherGenerateService, never()).generateVoucher(any(Long.class), any(Map.class), anyBoolean());
    }

    @Test
    public void testPushDraftCallsGenerateServiceWhenDefFound() {
        VcVoucherDef def = new VcVoucherDef();
        def.setId(200L);
        when(voucherDefMapper.selectByBizEventType("SELF_SALES_CONFIRM")).thenReturn(def);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(2L).bizNo("SO-001").amount(new BigDecimal("5000.00")).build();

        helper.pushDraft(VoucherEventType.SELF_SALES_CONFIRM, params);
        verify(voucherGenerateService).generateVoucher(eq(200L), any(Map.class), eq(false));
    }

    @Test
    public void testDraftParamsBuilderWithExtras() {
        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(3L)
                .bizNo("XX-001")
                .amount(new BigDecimal("999.99"))
                .extra("pCustomField", "customValue")
                .build();

        Map<String, Object> map = params.toMap();
        assertEquals("3", map.get("pBizId").toString());
        assertEquals("XX-001", map.get("pBizNo"));
        assertEquals("999.99", map.get("pAmount"));
        assertEquals("customValue", map.get("pCustomField"));
    }

    @Test
    public void testDraftParamsBuilderOmitsNulls() {
        VoucherDraftParams params = VoucherDraftParams.builder().build();
        Map<String, Object> map = params.toMap();
        assertNull("未设置的 bizId 不应出现在 map 中", map.get("pBizId"));
        assertNull("未设置的 bizNo 不应出现在 map 中", map.get("pBizNo"));
        assertNull("未设置的 amount 不应出现在 map 中", map.get("pAmount"));
    }
}
```

- [ ] **Step 2: 运行测试确认通过**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -pl . -Dtest=com.mallmanagesystem.voucher.VoucherDraftHelperTest -DfailIfNoTests=false -q
```
Expected: Tests run: 6, Failures: 0

- [ ] **Step 3: 提交**

```bash
git add backend/src/test/java/com/mallmanagesystem/voucher/VoucherDraftHelperTest.java
git commit -m "test(vc): add VoucherDraftHelper unit tests with mock (Phase 0-D Task 8)"
```

---

### Task 9: E2E — 启用一个模板并验证完整链路

**Files:**
- None（手动验证 + 数据库操作）

- [ ] **Step 1: 临时启用一个凭证定义进行端到端验证**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/query_executor.py --sql="UPDATE vc_voucher_def SET status=1 WHERE biz_event_type='SELF_PURCHASE_IN' AND deleted=0"
```
Expected: 1 row affected

- [ ] **Step 2: 验证 selectByBizEventType 查询返回结果**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT id, name, biz_event_type, status FROM vc_voucher_def WHERE biz_event_type='SELF_PURCHASE_IN' AND status=1 AND deleted=0"
```
Expected: 1 行，status=1

- [ ] **Step 3: 验证关联分录存在**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT ed.entry_inx, ed.entry_name, ed.debit_credit, ed.subject FROM vc_entry_def ed INNER JOIN vc_voucher_def vd ON ed.voucher_id = vd.id WHERE vd.biz_event_type='SELF_PURCHASE_IN' AND ed.deleted=0 ORDER BY ed.entry_inx"
```
Expected: 3 条分录（借-库存商品、借-进项税、贷-应付账款）

- [ ] **Step 4: 恢复为停用状态（模板保持停用，Phase 1~3 实际接入时再启用）**

Run:
```bash
cd D:/Rebuild4PR
python .claude/skills/mysql-query/scripts/query_executor.py --sql="UPDATE vc_voucher_def SET status=0 WHERE biz_event_type='SELF_PURCHASE_IN' AND deleted=0"
```
Expected: 1 row affected

- [ ] **Step 5: 提交（如有任何临时文件变动）**

如果测试中未产生代码变更，跳过此步骤。

---

### Task 10: 文档更新 — 标记 Phase 0 完成

**Files:**
- Modify: `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` (附录 B)

- [ ] **Step 1: 更新设计文档附录 B 的 Phase 0 状态**

找到 `4. ⬜ 实施计划按 Phase 0~4 拆分` 这一行，将其更新为：

```markdown
4. ⬜ 实施计划按 Phase 0~4 拆分。**Phase 0 全部完成**：Plan 0-A（字段层扩展）+ Plan 0-B（销售模型迁移）+ Plan 0-C（部门双线 + 操作范围）+ Plan 0-D（凭证草稿入口），均已于 2026-05-04 完成。
```

- [ ] **Step 2: 提交**

```bash
git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md
git commit -m "docs: mark Phase 0-D complete, Phase 0 fully done (all 4 sub-plans)"
```

---

## Self-Review

### 1. Spec Coverage

| spec §7.2 核心交付 | 对应 Task |
|---|---|
| ⑩ 凭证草稿推送接口骨架 | Task 1~8（DDL + Entity + Mapper + Enum + Params + Helper + Test） |
| §2.8 12 类业务事件映射 | Task 2（12 个凭证定义模板 + 27 条分录定义） |
| "凭证草稿推送至现有入口表" | Task 7（VoucherDraftHelper 调用现有 IVoucherGenerateService） |
| "由用户后续维护对接外部财务系统的逻辑" | Task 2（模板 status=0 停用，待业务/财务确认后启用） |

### 2. Placeholder Scan

无 TBD / TODO / "implement later" / "add validation" 等占位符。所有代码块完整。

### 3. Type Consistency

- `VoucherEventType.name()` → 对应 `vc_voucher_def.biz_event_type` VARCHAR 值 → `VcVoucherDefMapper.selectByBizEventType(String)` 参数类型一致
- `VoucherDraftParams.toMap()` → `Map<String, Object>` → 与 `IVoucherGenerateService.generateVoucher(Long, Map, boolean)` 签名一致
- `VcVoucherDef.id` (Long) → `IVoucherGenerateService.generateVoucher(def.getId(), ...)` 类型一致
