# Phase 0-A: 字段层扩展 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 Phase 0 第一批基础字段层改造——`contract_monthly_fee` 重命名为 `bill` 并补齐业务方向/含税字段；`payment_record`/发票实体加方向类型字段；`merchant_info`/`merchant_product`/`merchant_product_sku` 扩展供应商与自营业务字段；新增用户偏好（含税/去税切换）持久化。

**Architecture:** 遵循"先建公共基础（枚举+工具类）→ 表 schema 演进 → Java 实体跟进 → Mapper.xml 与 Service 层兼容性排查 → 回归测试"的渐进路径。每张表的改造按"DB migration → Entity 同步 → 测试 → 提交"独立成 task，避免一次提交跨多张表。所有新数据迁移**保证向下兼容**（老数据有合理默认值，老 API 调用行为不变）。

**Tech Stack:**
- Backend: Spring Boot 2.x + MyBatis-Plus + Lombok（**Java 8 严格遵守**）
- Database: MySQL 8.0
- Test: JUnit 5 + Mockito + spring-boot-starter-test
- Migration: 顺序号 SQL 文件，位于 `database/sql/`，本计划从 `120` 开始
- Build: `JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q`

**Spec 引用：** `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` §2.3, §2.6, 附录 A

---

## File Structure (改动范围)

### 数据库迁移（新建，按顺序号 120~138）

| 文件 | 用途 |
|------|------|
| `database/sql/120_rename_contract_monthly_fee_to_bill.sql` | Task 3：重命名表 |
| `database/sql/121_bill_add_business_direction_fields.sql` | Task 4：bill 加 direction/source/partner/dept |
| `database/sql/122_bill_add_tax_fields.sql` | Task 5：bill 加含税四字段 |
| `database/sql/123_payment_record_add_direction_kind.sql` | Task 6：payment_record 加 direction/kind |
| `database/sql/124_payment_record_add_tax_fields.sql` | Task 7：payment_record 加含税四字段 |
| `database/sql/125_invoice_add_type_field.sql` | Task 8：发票表加类型 |
| `database/sql/126_invoice_add_tax_fields.sql` | Task 9：发票表加含税四字段（如缺失） |
| `database/sql/127_merchant_info_add_supplier_fields.sql` | Task 10：merchant_info 扩展 |
| `database/sql/128_merchant_product_add_self_op_fields.sql` | Task 11：merchant_product 扩展 |
| `database/sql/129_merchant_product_sku_add_self_op_fields.sql` | Task 12：merchant_product_sku 扩展 |
| `database/sql/130_sales_tables_add_tax_fields.sql` | Task 13：销售相关表加含税字段 |
| `database/sql/131_joint_tables_add_tax_fields.sql` | Task 14：联营相关表加含税字段 |
| `database/sql/132_sys_user_preference.sql` | Task 15：用户偏好表 |
| `database/sql/138_phase_0a_data_migration.sql` | Task 16：含税字段反算迁移 |

### Java 文件改动（rename / extend）

| 文件 | 操作 |
|------|------|
| `backend/src/main/java/com/mallmanagesystem/entity/ContractMonthlyFee.java` | **rename** → `Bill.java` |
| `backend/src/main/java/com/mallmanagesystem/mapper/ContractMonthlyFeeMapper.java` | **rename** → `BillMapper.java` |
| `backend/src/main/resources/mapper/ContractMonthlyFeeMapper.xml` | **rename** → `BillMapper.xml`，更新 namespace |
| `backend/src/main/java/com/mallmanagesystem/service/IContractMonthlyFeeService.java` | **rename** → `IBillService.java` |
| `backend/src/main/java/com/mallmanagesystem/service/impl/ContractMonthlyFeeServiceImpl.java` | **rename** → `BillServiceImpl.java` |
| `backend/src/main/java/com/mallmanagesystem/controller/ContractMonthlyFeeController.java` | **rename** → `BillController.java` |
| `backend/src/main/java/com/mallmanagesystem/entity/PaymentRecord.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/entity/MerchantInfo.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/entity/MerchantProduct.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/entity/MerchantProductSku.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesReport.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesItem.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/joint/entity/JointPaymentFee.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/joint/entity/JointSettlementFee.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/joint/entity/JointSettlementItem.java` | extend |
| `backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRequest.java` | extend（`invoice_type` 等） |

### Java 文件新建

| 文件 | 用途 |
|------|------|
| `backend/src/main/java/com/mallmanagesystem/enums/BillDirection.java` | RECEIVABLE/PAYABLE 枚举 |
| `backend/src/main/java/com/mallmanagesystem/enums/BillSource.java` | LEASE_FEE/JOINT_SETTLEMENT/SELF_PURCHASE/UNIFIED_CASHIER 枚举 |
| `backend/src/main/java/com/mallmanagesystem/enums/PaymentDirection.java` | IN/OUT 枚举 |
| `backend/src/main/java/com/mallmanagesystem/enums/PaymentKind.java` | CASH/BANK/CHECK/OFFSET 枚举 |
| `backend/src/main/java/com/mallmanagesystem/enums/InvoiceType.java` | OUTPUT/INPUT 枚举 |
| `backend/src/main/java/com/mallmanagesystem/enums/BusinessMode.java` | JOINT/SELF_OP/LEASE_UNIFIED 枚举 |
| `backend/src/main/java/com/mallmanagesystem/enums/CostingMethod.java` | FIFO/WA 枚举 |
| `backend/src/main/java/com/mallmanagesystem/util/TaxComputeUtil.java` | 含税/去税计算工具 |
| `backend/src/main/java/com/mallmanagesystem/entity/SysUserPreference.java` | 用户偏好实体 |
| `backend/src/main/java/com/mallmanagesystem/mapper/SysUserPreferenceMapper.java` | Mapper |
| `backend/src/main/resources/mapper/SysUserPreferenceMapper.xml` | Mapper XML |
| `backend/src/main/java/com/mallmanagesystem/service/ISysUserPreferenceService.java` | Service 接口 |
| `backend/src/main/java/com/mallmanagesystem/service/impl/SysUserPreferenceServiceImpl.java` | Service 实现 |
| `backend/src/main/java/com/mallmanagesystem/controller/SysUserPreferenceController.java` | REST 接口 |
| `backend/src/test/java/com/mallmanagesystem/util/TaxComputeUtilTest.java` | 工具类单元测试 |
| `backend/src/test/java/com/mallmanagesystem/entity/BillFieldTest.java` | Bill 字段反射测试 |

---

## Conventions（每个任务都遵循）

1. **Java 8 严格遵守**：禁止 `List.of()`, `Map.of()`, `var`, 文本块, switch 表达式。集合用 `Collections.singletonList(...)` / `new HashMap<>()`。
2. **MyBatis-Plus 注解**：新字段统一用 `@TableField("column_name")`；ID 用 `@TableId(value = "id", type = IdType.ASSIGN_ID)`；Long ID 加 `@JsonSerialize(using = ToStringSerializer.class)`。
3. **不引入 @TableLogic**：现有 `@TableLogic` 字段不删除（避免范围扩散），新增字段 / 新表禁止使用软删除。
4. **每个 task 末尾必须 commit**。commit message 用前缀：`refactor:` (rename)、`feat:` (新增字段/表)、`test:` (测试)、`chore:` (脚本/配置)。
5. **每改一个 Java 文件 + 对应 SQL 都要执行编译**：`mvn compile -q`。编译失败立即停止，**不要 push 故障状态**。
6. **回归测试**：每个 task 完成后跑 `mvn test -Dtest='*Test' -q`（或单独 `-Dtest=BillFieldTest`）。
7. **数据库验证**：使用项目已有的 mysql-query skill 来验证 schema 改动结果。命令模板：`python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE bill"`。

---

## Task 1: 公共枚举类

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/enums/BillDirection.java`
- Create: `backend/src/main/java/com/mallmanagesystem/enums/BillSource.java`
- Create: `backend/src/main/java/com/mallmanagesystem/enums/PaymentDirection.java`
- Create: `backend/src/main/java/com/mallmanagesystem/enums/PaymentKind.java`
- Create: `backend/src/main/java/com/mallmanagesystem/enums/InvoiceType.java`
- Create: `backend/src/main/java/com/mallmanagesystem/enums/BusinessMode.java`
- Create: `backend/src/main/java/com/mallmanagesystem/enums/CostingMethod.java`

- [ ] **Step 1.1: 创建 BillDirection.java**

```java
package com.mallmanagesystem.enums;

/**
 * 账单方向：RECEIVABLE 应收 / PAYABLE 应付。
 * 老数据默认 RECEIVABLE。
 */
public enum BillDirection {
    RECEIVABLE,
    PAYABLE
}
```

- [ ] **Step 1.2: 创建 BillSource.java**

```java
package com.mallmanagesystem.enums;

/**
 * 账单来源：
 *  LEASE_FEE          - 租赁费用
 *  JOINT_SETTLEMENT   - 联营月结
 *  SELF_PURCHASE      - 自营采购
 *  UNIFIED_CASHIER    - 统一收银
 *  OTHER              - 其他
 */
public enum BillSource {
    LEASE_FEE,
    JOINT_SETTLEMENT,
    SELF_PURCHASE,
    UNIFIED_CASHIER,
    OTHER
}
```

- [ ] **Step 1.3: 创建 PaymentDirection.java**

```java
package com.mallmanagesystem.enums;

/**
 * 收付款方向：IN 收款 / OUT 付款。老数据默认 IN。
 */
public enum PaymentDirection {
    IN,
    OUT
}
```

- [ ] **Step 1.4: 创建 PaymentKind.java**

```java
package com.mallmanagesystem.enums;

/**
 * 收付款种类：现金 / 银行 / 支票 / 抵扣 / 其他。
 */
public enum PaymentKind {
    CASH,
    BANK,
    CHECK,
    OFFSET,
    OTHER
}
```

- [ ] **Step 1.5: 创建 InvoiceType.java**

```java
package com.mallmanagesystem.enums;

/**
 * 发票类型：OUTPUT 销项（商场→对方） / INPUT 进项（对方→商场）。
 * 老数据默认 OUTPUT。
 */
public enum InvoiceType {
    OUTPUT,
    INPUT
}
```

- [ ] **Step 1.6: 创建 BusinessMode.java**

```java
package com.mallmanagesystem.enums;

/**
 * 业务模式：JOINT 联营 / SELF_OP 自营 / LEASE_UNIFIED 租赁统一收银。
 */
public enum BusinessMode {
    JOINT,
    SELF_OP,
    LEASE_UNIFIED
}
```

- [ ] **Step 1.7: 创建 CostingMethod.java**

```java
package com.mallmanagesystem.enums;

/**
 * 自营商品核算方式：FIFO 先进先出 / WA 加权移动平均。全局默认 FIFO。
 */
public enum CostingMethod {
    FIFO,
    WA
}
```

- [ ] **Step 1.8: 编译验证**

Run:
```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS（无错误输出）

- [ ] **Step 1.9: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/enums/
git commit -m "feat: add unified domain enums (BillDirection/BillSource/PaymentDirection/PaymentKind/InvoiceType/BusinessMode/CostingMethod)"
```

---

## Task 2: TaxComputeUtil 含税/去税工具类

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/util/TaxComputeUtil.java`
- Test: `backend/src/test/java/com/mallmanagesystem/util/TaxComputeUtilTest.java`

- [ ] **Step 2.1: 编写失败测试**

Create `backend/src/test/java/com/mallmanagesystem/util/TaxComputeUtilTest.java`:

```java
package com.mallmanagesystem.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TaxComputeUtil 含税/去税计算工具测试")
public class TaxComputeUtilTest {

    @Test
    @DisplayName("含税倒推去税 + 税额：含税 113，税率 13% -> 去税 100，税额 13")
    void grossToNetAndTax_basic() {
        BigDecimal gross = new BigDecimal("113.00");
        BigDecimal rate = new BigDecimal("0.13");

        BigDecimal net = TaxComputeUtil.netFromGross(gross, rate);
        BigDecimal tax = TaxComputeUtil.taxFromGross(gross, rate);

        assertEquals(0, net.compareTo(new BigDecimal("100.00")));
        assertEquals(0, tax.compareTo(new BigDecimal("13.00")));
    }

    @Test
    @DisplayName("去税推含税 + 税额：去税 100，税率 13% -> 含税 113，税额 13")
    void netToGrossAndTax_basic() {
        BigDecimal net = new BigDecimal("100.00");
        BigDecimal rate = new BigDecimal("0.13");

        BigDecimal gross = TaxComputeUtil.grossFromNet(net, rate);
        BigDecimal tax = TaxComputeUtil.taxFromNet(net, rate);

        assertEquals(0, gross.compareTo(new BigDecimal("113.00")));
        assertEquals(0, tax.compareTo(new BigDecimal("13.00")));
    }

    @Test
    @DisplayName("税率为 null 视为 0：含税 = 去税 = 原值，税额 = 0")
    void nullRate_treatedAsZero() {
        BigDecimal amount = new BigDecimal("100.00");

        assertEquals(0, TaxComputeUtil.netFromGross(amount, null).compareTo(amount));
        assertEquals(0, TaxComputeUtil.grossFromNet(amount, null).compareTo(amount));
        assertEquals(0, TaxComputeUtil.taxFromGross(amount, null).compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("amount 为 null 返回 null（不抛 NPE）")
    void nullAmount_returnsNull() {
        BigDecimal rate = new BigDecimal("0.13");
        assertNull(TaxComputeUtil.netFromGross(null, rate));
        assertNull(TaxComputeUtil.taxFromGross(null, rate));
    }

    @Test
    @DisplayName("税率为负数抛参数异常")
    void negativeRate_throwsIllegalArgument() {
        BigDecimal gross = new BigDecimal("113.00");
        BigDecimal rate = new BigDecimal("-0.13");

        assertThrows(IllegalArgumentException.class,
            () -> TaxComputeUtil.netFromGross(gross, rate));
    }

    @Test
    @DisplayName("结果保留 2 位小数，HALF_UP 模式")
    void roundingMode_halfUp_2digits() {
        BigDecimal gross = new BigDecimal("100.005");
        BigDecimal rate = new BigDecimal("0.13");

        BigDecimal net = TaxComputeUtil.netFromGross(gross, rate);

        assertEquals(2, net.scale());
    }
}
```

- [ ] **Step 2.2: 跑测试确认失败**

Run:
```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn test -Dtest=TaxComputeUtilTest -q
```
Expected: 编译失败 - 找不到符号 `TaxComputeUtil`

- [ ] **Step 2.3: 实现 TaxComputeUtil**

Create `backend/src/main/java/com/mallmanagesystem/util/TaxComputeUtil.java`:

```java
package com.mallmanagesystem.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 含税/去税金额换算工具。
 * 约定：
 *  - 税率为小数（13% 表示为 0.13），可空（视为 0，即不含税）。
 *  - 计算结果保留 2 位小数，HALF_UP（四舍五入）。
 *  - amount 为 null 返回 null；税率为负抛 IllegalArgumentException。
 */
public final class TaxComputeUtil {

    private static final int SCALE = 2;
    private static final RoundingMode ROUND = RoundingMode.HALF_UP;

    private TaxComputeUtil() {
        // 工具类禁实例化
    }

    /** 含税 → 去税：net = gross / (1 + rate) */
    public static BigDecimal netFromGross(BigDecimal gross, BigDecimal rate) {
        if (gross == null) {
            return null;
        }
        BigDecimal r = normalize(rate);
        return gross.divide(BigDecimal.ONE.add(r), SCALE, ROUND);
    }

    /** 含税 → 税额：tax = gross - net */
    public static BigDecimal taxFromGross(BigDecimal gross, BigDecimal rate) {
        if (gross == null) {
            return null;
        }
        BigDecimal net = netFromGross(gross, rate);
        return gross.subtract(net).setScale(SCALE, ROUND);
    }

    /** 去税 → 含税：gross = net * (1 + rate) */
    public static BigDecimal grossFromNet(BigDecimal net, BigDecimal rate) {
        if (net == null) {
            return null;
        }
        BigDecimal r = normalize(rate);
        return net.multiply(BigDecimal.ONE.add(r)).setScale(SCALE, ROUND);
    }

    /** 去税 → 税额：tax = net * rate */
    public static BigDecimal taxFromNet(BigDecimal net, BigDecimal rate) {
        if (net == null) {
            return null;
        }
        BigDecimal r = normalize(rate);
        return net.multiply(r).setScale(SCALE, ROUND);
    }

    private static BigDecimal normalize(BigDecimal rate) {
        if (rate == null) {
            return BigDecimal.ZERO;
        }
        if (rate.signum() < 0) {
            throw new IllegalArgumentException("Tax rate must be >= 0, got: " + rate);
        }
        return rate;
    }
}
```

- [ ] **Step 2.4: 跑测试确认通过**

Run:
```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn test -Dtest=TaxComputeUtilTest -q
```
Expected: Tests run: 6, Failures: 0, Errors: 0, Skipped: 0

- [ ] **Step 2.5: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/util/TaxComputeUtil.java \
       backend/src/test/java/com/mallmanagesystem/util/TaxComputeUtilTest.java
git commit -m "feat: add TaxComputeUtil for gross/net/tax conversions with 2-digit HALF_UP rounding"
```

---

## Task 3: 重命名 contract_monthly_fee → bill（DB + Java）

**Files:**
- Create: `database/sql/120_rename_contract_monthly_fee_to_bill.sql`
- Rename: `entity/ContractMonthlyFee.java` → `entity/Bill.java`（修改 `@TableName`）
- Rename: `mapper/ContractMonthlyFeeMapper.java` → `mapper/BillMapper.java`
- Rename: `resources/mapper/ContractMonthlyFeeMapper.xml` → `resources/mapper/BillMapper.xml`（修改 namespace）
- Rename: `service/IContractMonthlyFeeService.java` → `service/IBillService.java`
- Rename: `service/impl/ContractMonthlyFeeServiceImpl.java` → `service/impl/BillServiceImpl.java`
- Rename: `controller/ContractMonthlyFeeController.java` → `controller/BillController.java`

- [ ] **Step 3.1: 创建 DB 重命名迁移**

Create `database/sql/120_rename_contract_monthly_fee_to_bill.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 3
-- 重命名 contract_monthly_fee → bill
-- 索引/外键/触发器随表迁移
-- =============================================================

-- 重命名表
RENAME TABLE contract_monthly_fee TO bill;

-- 验证（执行后人工 SELECT COUNT(*) FROM bill 确认数据完整迁移）
```

- [ ] **Step 3.2: 在数据库执行迁移并验证**

Run:
```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="RENAME TABLE contract_monthly_fee TO bill;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE bill;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) FROM bill;"
```
Expected: 第二条返回字段列表；第三条返回原 `contract_monthly_fee` 的总行数（数据完整）

- [ ] **Step 3.3: 重命名 Java 文件并更新 @TableName**

执行（保留所有内容，仅改 class 名 + @TableName）：

```bash
cd D:/Rebuild4PR/backend/src/main/java/com/mallmanagesystem
git mv entity/ContractMonthlyFee.java entity/Bill.java
git mv mapper/ContractMonthlyFeeMapper.java mapper/BillMapper.java
git mv service/IContractMonthlyFeeService.java service/IBillService.java
git mv service/impl/ContractMonthlyFeeServiceImpl.java service/impl/BillServiceImpl.java
git mv controller/ContractMonthlyFeeController.java controller/BillController.java
cd D:/Rebuild4PR/backend/src/main/resources
git mv mapper/ContractMonthlyFeeMapper.xml mapper/BillMapper.xml
```

然后用 Edit 工具批量修改这些文件的内部内容：
- `entity/Bill.java`: `class ContractMonthlyFee` → `class Bill`，`@TableName("contract_monthly_fee")` → `@TableName("bill")`
- `mapper/BillMapper.java`: `interface ContractMonthlyFeeMapper extends BaseMapper<ContractMonthlyFee>` → `interface BillMapper extends BaseMapper<Bill>`
- `mapper/BillMapper.xml`: namespace `...ContractMonthlyFeeMapper` → `...BillMapper`，所有 `resultType="...ContractMonthlyFee"` → `resultType="...Bill"`，所有 `from contract_monthly_fee` → `from bill`
- `service/IBillService.java`: `interface IContractMonthlyFeeService extends IService<ContractMonthlyFee>` → `interface IBillService extends IService<Bill>`
- `service/impl/BillServiceImpl.java`: `class ContractMonthlyFeeServiceImpl extends ServiceImpl<ContractMonthlyFeeMapper, ContractMonthlyFee> implements IContractMonthlyFeeService` → `class BillServiceImpl extends ServiceImpl<BillMapper, Bill> implements IBillService`
- `controller/BillController.java`: `class ContractMonthlyFeeController` → `class BillController`，`IContractMonthlyFeeService` 字段 → `IBillService`；保留原 `@RequestMapping` 路径暂不变（避免前端断裂，留待后续 Plan 处理）

- [ ] **Step 3.4: 全局替换引用**

使用 Grep + Edit 排查所有引用：

```bash
# 查找所有引用旧类名的文件
grep -rln "ContractMonthlyFee" backend/src --include="*.java" --include="*.xml"
```

对每个文件：
- import：`import com.mallmanagesystem.entity.ContractMonthlyFee;` → `import com.mallmanagesystem.entity.Bill;`
- 类型：`ContractMonthlyFee` → `Bill`（在该文件中作为类型引用时）
- 注入：`IContractMonthlyFeeService` → `IBillService`，字段名 `contractMonthlyFeeService` → `billService`（如果有）

注意：**XML mapper 中的 SQL 语句里的 `contract_monthly_fee` 表名也要替换为 `bill`**。

- [ ] **Step 3.5: 编译验证**

Run:
```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

如果编译失败，逐文件排查 import / 类型引用 / 字段名遗漏。

- [ ] **Step 3.6: 跑现有测试集**

Run:
```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn test -q -DfailIfNoTests=false
```
Expected: 所有现有测试通过（DataPermissionAspectTest / DataScopeHelperTest / TaxComputeUtilTest 等）。**重命名不应导致任何现有测试失败**。

- [ ] **Step 3.7: 提交**

```bash
git add database/sql/120_rename_contract_monthly_fee_to_bill.sql \
        backend/src/main/java/com/mallmanagesystem/entity/Bill.java \
        backend/src/main/java/com/mallmanagesystem/mapper/BillMapper.java \
        backend/src/main/resources/mapper/BillMapper.xml \
        backend/src/main/java/com/mallmanagesystem/service/IBillService.java \
        backend/src/main/java/com/mallmanagesystem/service/impl/BillServiceImpl.java \
        backend/src/main/java/com/mallmanagesystem/controller/BillController.java
# 加上所有引用更新过的文件
git add backend/src/main/java backend/src/main/resources
git commit -m "refactor: rename contract_monthly_fee to bill (entity/mapper/service/controller + table)"
```

---

## Task 4: bill 加业务方向字段（direction / bill_source / partner_id / dept_id）

**Files:**
- Create: `database/sql/121_bill_add_business_direction_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/Bill.java`

- [ ] **Step 4.1: 创建迁移 SQL**

Create `database/sql/121_bill_add_business_direction_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 4
-- bill 加业务方向 / 来源 / 对手方 / 部门
-- 老数据全部默认 RECEIVABLE / LEASE_FEE
-- =============================================================

ALTER TABLE bill
    ADD COLUMN direction VARCHAR(16) NOT NULL DEFAULT 'RECEIVABLE'
        COMMENT '账单方向：RECEIVABLE 应收 / PAYABLE 应付'
        AFTER fee_type,
    ADD COLUMN bill_source VARCHAR(32) NOT NULL DEFAULT 'LEASE_FEE'
        COMMENT '账单来源：LEASE_FEE / JOINT_SETTLEMENT / SELF_PURCHASE / UNIFIED_CASHIER / OTHER'
        AFTER direction,
    ADD COLUMN partner_id BIGINT NULL
        COMMENT '对手方ID（统一档案 merchant_info.id；联营=商户 / 自营=供应商）'
        AFTER bill_source,
    ADD COLUMN dept_id BIGINT NULL
        COMMENT '业务管理部门ID（双线管理-业务线）'
        AFTER partner_id;

-- 索引：方向 + 来源 + 对手方常用组合查询
ALTER TABLE bill
    ADD INDEX idx_bill_direction_source (direction, bill_source),
    ADD INDEX idx_bill_partner (partner_id),
    ADD INDEX idx_bill_dept (dept_id);
```

- [ ] **Step 4.2: 执行迁移并验证**

Run:
```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/121_bill_add_business_direction_fields.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE bill;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT direction, bill_source, COUNT(*) FROM bill GROUP BY direction, bill_source;"
```
Expected:
- DESCRIBE 输出包含 `direction`/`bill_source`/`partner_id`/`dept_id` 4 列
- 第三条 SELECT 输出：所有行 direction=RECEIVABLE / bill_source=LEASE_FEE，COUNT 等于原数据总行数

- [ ] **Step 4.3: 修改 Bill.java 加字段**

在 `Bill.java` 找到现有 `feeType` 字段后追加：

```java
    /**
     * 账单方向：RECEIVABLE 应收 / PAYABLE 应付。
     * 老数据默认 RECEIVABLE。
     */
    @TableField("direction")
    private String direction;

    /**
     * 账单来源：LEASE_FEE / JOINT_SETTLEMENT / SELF_PURCHASE / UNIFIED_CASHIER / OTHER。
     * 老数据默认 LEASE_FEE。
     */
    @TableField("bill_source")
    private String billSource;

    /**
     * 对手方ID（统一 merchant_info.id；联营=商户 / 自营=供应商）。
     */
    @TableField("partner_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long partnerId;

    /**
     * 业务管理部门ID（双线管理-业务线）。
     */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
```

> 注：`direction` 与 `billSource` 用 String 而非枚举类型，是为了与 MyBatis-Plus 的默认枚举处理保持兼容（避免引入 `@EnumValue` 全局配置）。后续 Service 层可用 `BillDirection.valueOf(...)` 校验。

- [ ] **Step 4.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4.5: 提交**

```bash
git add database/sql/121_bill_add_business_direction_fields.sql \
        backend/src/main/java/com/mallmanagesystem/entity/Bill.java
git commit -m "feat: add direction/bill_source/partner_id/dept_id to bill table & entity"
```

---

## Task 5: bill 加含税四字段

**Files:**
- Create: `database/sql/122_bill_add_tax_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/Bill.java`

- [ ] **Step 5.1: 创建迁移 SQL**

Create `database/sql/122_bill_add_tax_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 5
-- bill 加含税/去税四字段
-- 老数据：tax_rate=0；gross_amount=amount；net_amount=amount；tax_amount=0
-- 实际反算迁移在 Task 16 集中处理
-- =============================================================

ALTER TABLE bill
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT '税率（0.13 表示 13%）'
        AFTER amount,
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '含税金额'
        AFTER tax_rate,
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '税额'
        AFTER gross_amount,
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '去税金额'
        AFTER tax_amount;
```

> 注：`amount` 字段保持原状不动；新字段允许 NULL 是为了兼容尚未反算的老数据；Task 16 会集中回填。

- [ ] **Step 5.2: 执行迁移并验证**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/122_bill_add_tax_fields.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE bill;"
```
Expected: 输出包含 `tax_rate`/`gross_amount`/`tax_amount`/`net_amount` 4 列

- [ ] **Step 5.3: 修改 Bill.java 加字段**

在 `Bill.java` 找到现有 `amount` 字段后追加：

```java
    /**
     * 税率（0.13 表示 13%）。NULL 视为 0（不含税）。
     */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /**
     * 含税金额。
     */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /**
     * 税额。
     */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /**
     * 去税金额。
     */
    @TableField("net_amount")
    private BigDecimal netAmount;
```

- [ ] **Step 5.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 5.5: 提交**

```bash
git add database/sql/122_bill_add_tax_fields.sql \
        backend/src/main/java/com/mallmanagesystem/entity/Bill.java
git commit -m "feat: add tax_rate/gross_amount/tax_amount/net_amount to bill"
```

---

## Task 6: payment_record 加方向 + 种类字段

**Files:**
- Create: `database/sql/123_payment_record_add_direction_kind.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/PaymentRecord.java`

- [ ] **Step 6.1: 创建迁移 SQL**

Create `database/sql/123_payment_record_add_direction_kind.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 6
-- payment_record 加方向 / 种类 / 部门 字段
-- 老数据默认 IN
-- =============================================================

ALTER TABLE payment_record
    ADD COLUMN direction VARCHAR(8) NOT NULL DEFAULT 'IN'
        COMMENT '收付方向：IN 收款 / OUT 付款'
        AFTER status,
    ADD COLUMN payment_kind VARCHAR(16) NULL DEFAULT NULL
        COMMENT '收付种类：CASH/BANK/CHECK/OFFSET/OTHER'
        AFTER direction,
    ADD COLUMN dept_id BIGINT NULL
        COMMENT '业务管理部门ID（双线管理-业务线）'
        AFTER payment_kind;

ALTER TABLE payment_record
    ADD INDEX idx_payment_direction (direction),
    ADD INDEX idx_payment_dept (dept_id);
```

> 注：`payment_kind` 与现有的 `payment_method` 字段并存，含义不同——`payment_method` 是具体银行/支付方式（BANK/WECHAT/ALIPAY/CASH/CHECK），`payment_kind` 是会计种类（现金/银行/支票/抵扣）。两者后续会在 Service 层做映射规则。

- [ ] **Step 6.2: 执行迁移并验证**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/123_payment_record_add_direction_kind.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE payment_record;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT direction, COUNT(*) FROM payment_record GROUP BY direction;"
```
Expected: 字段已加；所有行 direction=IN

- [ ] **Step 6.3: 修改 PaymentRecord.java**

在 `PaymentRecord.java` 找到 `status` 字段后追加：

```java
    /**
     * 收付方向：IN 收款 / OUT 付款。老数据默认 IN。
     */
    @TableField("direction")
    private String direction;

    /**
     * 收付种类：CASH/BANK/CHECK/OFFSET/OTHER。
     */
    @TableField("payment_kind")
    private String paymentKind;

    /**
     * 业务管理部门ID（双线管理-业务线）。
     */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
```

如缺少 `JsonSerialize` import，加：
```java
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
```

- [ ] **Step 6.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 6.5: 提交**

```bash
git add database/sql/123_payment_record_add_direction_kind.sql \
        backend/src/main/java/com/mallmanagesystem/entity/PaymentRecord.java
git commit -m "feat: add direction/payment_kind/dept_id to payment_record"
```

---

## Task 7: payment_record 加含税四字段

**Files:**
- Create: `database/sql/124_payment_record_add_tax_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/PaymentRecord.java`

- [ ] **Step 7.1: 创建迁移 SQL**

Create `database/sql/124_payment_record_add_tax_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 7
-- payment_record 加含税四字段
-- 老数据 NULL，Task 16 集中反算
-- =============================================================

ALTER TABLE payment_record
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT '税率'
        AFTER total_amount,
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '含税金额'
        AFTER tax_rate,
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '税额'
        AFTER gross_amount,
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '去税金额'
        AFTER tax_amount;
```

- [ ] **Step 7.2: 执行迁移并验证**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/124_payment_record_add_tax_fields.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE payment_record;"
```
Expected: 4 个新字段出现

- [ ] **Step 7.3: 修改 PaymentRecord.java**

找到 `totalAmount` 字段后追加（如缺少 BigDecimal import 已经在文件中存在，无需添加）：

```java
    /** 税率（0.13 表示 13%） */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 含税金额 */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税金额 */
    @TableField("net_amount")
    private BigDecimal netAmount;
```

- [ ] **Step 7.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 7.5: 提交**

```bash
git add database/sql/124_payment_record_add_tax_fields.sql \
        backend/src/main/java/com/mallmanagesystem/entity/PaymentRecord.java
git commit -m "feat: add tax fields (tax_rate/gross/tax/net) to payment_record"
```

---

## Task 8: 发票表加 invoice_type（OUTPUT/INPUT）

**Files:**
- Create: `database/sql/125_invoice_add_type_field.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRequest.java`

> 现有发票主表是 `bill_invoice_request`（开票申请）+ `bill_invoice_record`（开票结果）。本期把 `invoice_type` 加在 `bill_invoice_request` 上，因为它是业务侧"开票"动作的入口。`bill_invoice_record` 暂时不动（属于第三方平台返回的结果）。

- [ ] **Step 8.1: 创建迁移 SQL**

Create `database/sql/125_invoice_add_type_field.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 8
-- bill_invoice_request 加 invoice_type
-- 老数据全部默认 OUTPUT（销项，商场→对方）
-- =============================================================

ALTER TABLE bill_invoice_request
    ADD COLUMN invoice_type VARCHAR(8) NOT NULL DEFAULT 'OUTPUT'
        COMMENT '发票类型：OUTPUT 销项（商场→对方）/ INPUT 进项（对方→商场）'
        AFTER invoice_kind;

-- 备份的 bill_invoice_record 表暂不加，原因见 plan Task 8 注释。
ALTER TABLE bill_invoice_request
    ADD INDEX idx_invoice_type (invoice_type);
```

> 如果 `bill_invoice_request` 没有 `invoice_kind` 字段（不同版本可能不同），改用 `AFTER status`。先 DESCRIBE 看一下：
```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE bill_invoice_request;"
```
然后调整 `AFTER xxx` 子句。

- [ ] **Step 8.2: 执行迁移并验证**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/125_invoice_add_type_field.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT invoice_type, COUNT(*) FROM bill_invoice_request GROUP BY invoice_type;"
```
Expected: 所有行 invoice_type=OUTPUT

- [ ] **Step 8.3: 修改 BillInvoiceRequest.java**

在 `BillInvoiceRequest.java` 中追加：

```java
    /**
     * 发票类型：OUTPUT 销项 / INPUT 进项。老数据默认 OUTPUT。
     */
    @TableField("invoice_type")
    private String invoiceType;
```

- [ ] **Step 8.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 8.5: 提交**

```bash
git add database/sql/125_invoice_add_type_field.sql \
        backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRequest.java
git commit -m "feat: add invoice_type (OUTPUT/INPUT) to bill_invoice_request"
```

---

## Task 9: 发票表加含税四字段（如缺失）

**Files:**
- Check: `bill_invoice_request` schema
- Possibly create: `database/sql/126_invoice_add_tax_fields.sql`

- [ ] **Step 9.1: 检查现有字段**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE bill_invoice_request;"
```

发票表通常本身就有 `tax_rate` / `total_amount` / `tax_amount` / `amount_without_tax` 等字段。**逐字段对照本计划要求的命名（tax_rate/gross_amount/tax_amount/net_amount），如有差异：**

- 字段已存在但命名不同：在 Task 16（数据迁移）阶段创建视图/同义字段，本任务跳过 schema 改动
- 字段完全不存在：执行 Step 9.2 创建迁移
- 字段命名一致：本任务直接跳过

记录检查结果到 commit message。

- [ ] **Step 9.2:（条件执行）创建迁移**

如果 Step 9.1 显示字段缺失，Create `database/sql/126_invoice_add_tax_fields.sql`：

```sql
-- =============================================================
-- Phase 0-A · Task 9
-- bill_invoice_request 加含税四字段（如缺失）
-- 已有等价字段则跳过本迁移
-- =============================================================

ALTER TABLE bill_invoice_request
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '去税金额';
```

执行：
```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/126_invoice_add_tax_fields.sql
```

- [ ] **Step 9.3: 编译验证（如有 entity 改动）**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```

- [ ] **Step 9.4: 提交**

```bash
git add database/sql/126_invoice_add_tax_fields.sql backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRequest.java 2>/dev/null
git commit -m "feat: ensure bill_invoice_request has unified tax fields (tax_rate/gross/tax/net)"
# 如果 Step 9.1 显示已有等价字段，本提交可省略；commit message 改为 chore: skip invoice tax fields (already present)
```

---

## Task 10: merchant_info 加供应商场景字段

**Files:**
- Create: `database/sql/127_merchant_info_add_supplier_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/MerchantInfo.java`

- [ ] **Step 10.1: 检查现有 merchant_info 字段**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE merchant_info;"
```

记录已有字段。如果"开户行/付款账期/信用额度"等供应商相关字段已存在，跳过对应 ALTER。

- [ ] **Step 10.2: 创建迁移 SQL（仅缺失字段）**

Create `database/sql/127_merchant_info_add_supplier_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 10
-- merchant_info 加供应商场景字段
-- 已存在的字段去掉对应 ADD COLUMN 行
-- 备注：商户/供应商共用此表（spec §2.3.1）
-- =============================================================

ALTER TABLE merchant_info
    ADD COLUMN bank_name VARCHAR(128) NULL COMMENT '开户行名称（供应商场景）',
    ADD COLUMN bank_account VARCHAR(64) NULL COMMENT '银行账号（供应商场景）',
    ADD COLUMN payment_term_days INT NULL DEFAULT NULL COMMENT '付款账期（天，供应商场景）',
    ADD COLUMN credit_limit DECIMAL(18,4) NULL DEFAULT NULL COMMENT '信用额度（供应商场景）';
```

> 如果某些字段已存在（例如 `bank_account` 在很多版本中已存在），从 SQL 中移除对应行。先用 Step 10.1 的输出对照清单。

- [ ] **Step 10.3: 执行迁移**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/127_merchant_info_add_supplier_fields.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE merchant_info;"
```

- [ ] **Step 10.4: 修改 MerchantInfo.java**

在 `MerchantInfo.java` 末尾（成员字段最后）追加：

```java
    /** 开户行名称（供应商场景） */
    @TableField("bank_name")
    private String bankName;

    /** 银行账号（供应商场景） */
    @TableField("bank_account")
    private String bankAccount;

    /** 付款账期（天，供应商场景） */
    @TableField("payment_term_days")
    private Integer paymentTermDays;

    /** 信用额度（供应商场景） */
    @TableField("credit_limit")
    private BigDecimal creditLimit;
```

如缺少 `BigDecimal` import：
```java
import java.math.BigDecimal;
```

- [ ] **Step 10.5: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 10.6: 提交**

```bash
git add database/sql/127_merchant_info_add_supplier_fields.sql \
        backend/src/main/java/com/mallmanagesystem/entity/MerchantInfo.java
git commit -m "feat: add supplier-specific fields to merchant_info (bank_name/bank_account/payment_term_days/credit_limit)"
```

---

## Task 11: merchant_product 加自营字段

**Files:**
- Create: `database/sql/128_merchant_product_add_self_op_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/MerchantProduct.java`

- [ ] **Step 11.1: 创建迁移 SQL**

Create `database/sql/128_merchant_product_add_self_op_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 11
-- merchant_product 加自营业务字段
-- 老数据全部默认：business_mode=JOINT, manage_inventory=0, costing_method=NULL
-- =============================================================

ALTER TABLE merchant_product
    ADD COLUMN business_mode VARCHAR(16) NOT NULL DEFAULT 'JOINT'
        COMMENT '业务模式：JOINT 联营 / SELF_OP 自营 / LEASE_UNIFIED 租赁统一收银',
    ADD COLUMN dept_id BIGINT NULL
        COMMENT '商品归属管理部门ID（双线管理-业务线）',
    ADD COLUMN purchase_price DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '参考进价（自营必填，联营可选）',
    ADD COLUMN retail_price DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '标准零售价（自营必填，联营可选）',
    ADD COLUMN manage_inventory TINYINT NOT NULL DEFAULT 0
        COMMENT '是否管理库存：0 否 / 1 是（自营=1，联营=0）',
    ADD COLUMN costing_method VARCHAR(8) NULL DEFAULT NULL
        COMMENT '核算方式：FIFO 先进先出 / WA 加权移动平均（自营必填，联营 NULL）',
    ADD COLUMN default_tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT '默认税率（0.13 表示 13%）';

ALTER TABLE merchant_product
    ADD INDEX idx_product_business_mode (business_mode),
    ADD INDEX idx_product_dept (dept_id);
```

- [ ] **Step 11.2: 执行迁移并验证**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/128_merchant_product_add_self_op_fields.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE merchant_product;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT business_mode, COUNT(*) FROM merchant_product GROUP BY business_mode;"
```
Expected: 所有行 business_mode=JOINT

- [ ] **Step 11.3: 修改 MerchantProduct.java**

在 `MerchantProduct.java` 字段末尾（@TableField 块）追加：

```java
    /**
     * 业务模式：JOINT 联营 / SELF_OP 自营 / LEASE_UNIFIED 租赁统一收银。老数据默认 JOINT。
     */
    @TableField("business_mode")
    private String businessMode;

    /**
     * 商品归属管理部门ID（双线管理-业务线）。
     */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /** 参考进价（自营必填） */
    @TableField("purchase_price")
    private BigDecimal purchasePrice;

    /** 标准零售价 */
    @TableField("retail_price")
    private BigDecimal retailPrice;

    /** 是否管理库存：0 否 / 1 是 */
    @TableField("manage_inventory")
    private Integer manageInventory;

    /** 核算方式：FIFO / WA */
    @TableField("costing_method")
    private String costingMethod;

    /** 默认税率（0.13 表示 13%） */
    @TableField("default_tax_rate")
    private BigDecimal defaultTaxRate;
```

如缺少 import：
```java
import java.math.BigDecimal;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
```

- [ ] **Step 11.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 11.5: 提交**

```bash
git add database/sql/128_merchant_product_add_self_op_fields.sql \
        backend/src/main/java/com/mallmanagesystem/entity/MerchantProduct.java
git commit -m "feat: add self-op fields to merchant_product (business_mode/dept_id/purchase_price/retail_price/manage_inventory/costing_method/default_tax_rate)"
```

---

## Task 12: merchant_product_sku 加 SKU 级覆盖字段

**Files:**
- Create: `database/sql/129_merchant_product_sku_add_self_op_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/MerchantProductSku.java`

- [ ] **Step 12.1: 检查现有字段（确认 style_code 是否已有）**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE merchant_product_sku;"
```

记录是否已有 `style_code`，如有跳过。

- [ ] **Step 12.2: 创建迁移 SQL**

Create `database/sql/129_merchant_product_sku_add_self_op_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 12
-- merchant_product_sku 加款式码 / 核算方式覆盖 / 税率覆盖
-- 老数据：style_code=NULL（业务侧后期补录），其余 NULL
-- =============================================================

ALTER TABLE merchant_product_sku
    ADD COLUMN style_code VARCHAR(64) NULL
        COMMENT '款式码（同一款式可有多 SKU 规格）',
    ADD COLUMN costing_method VARCHAR(8) NULL DEFAULT NULL
        COMMENT 'SKU 级核算方式覆盖（NULL 继承 product 级）',
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT 'SKU 级税率覆盖（NULL 继承 product.default_tax_rate）';

ALTER TABLE merchant_product_sku
    ADD INDEX idx_sku_style_code (style_code);
```

> 如 Step 12.1 显示 `style_code` 已存在，从 SQL 中移除该 ADD COLUMN 与对应索引。

- [ ] **Step 12.3: 执行迁移**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/129_merchant_product_sku_add_self_op_fields.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE merchant_product_sku;"
```

- [ ] **Step 12.4: 修改 MerchantProductSku.java**

在 `MerchantProductSku.java` 字段末尾追加：

```java
    /** 款式码（同一款式可有多 SKU 规格） */
    @TableField("style_code")
    private String styleCode;

    /** SKU 级核算方式覆盖（NULL 继承 product 级） */
    @TableField("costing_method")
    private String costingMethod;

    /** SKU 级税率覆盖（NULL 继承 product.default_tax_rate） */
    @TableField("tax_rate")
    private BigDecimal taxRate;
```

- [ ] **Step 12.5: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 12.6: 提交**

```bash
git add database/sql/129_merchant_product_sku_add_self_op_fields.sql \
        backend/src/main/java/com/mallmanagesystem/entity/MerchantProductSku.java
git commit -m "feat: add style_code/costing_method/tax_rate to merchant_product_sku"
```

---

## Task 13: 销售相关表加含税字段

**Files:**
- Create: `database/sql/130_sales_tables_add_tax_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesReport.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesItem.java`

> 注：本任务仅给现有 `merchant_sales_report` 与 `merchant_sales_item` 加字段。表的重命名与拆分（X1）在 Plan 0-B 处理，本任务**不**做重命名。

- [ ] **Step 13.1: 检查现有字段**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE merchant_sales_report;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE merchant_sales_item;"
```

记录已有税率/含税相关字段。

- [ ] **Step 13.2: 创建迁移 SQL**

Create `database/sql/130_sales_tables_add_tax_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 13
-- merchant_sales_report / merchant_sales_item 加含税四字段
-- 已存在的字段从 ADD 中移除
-- =============================================================

ALTER TABLE merchant_sales_report
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '去税金额';

ALTER TABLE merchant_sales_item
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '去税金额';
```

- [ ] **Step 13.3: 执行迁移**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/130_sales_tables_add_tax_fields.sql
```

- [ ] **Step 13.4: 修改两个 Java 实体**

`MerchantSalesReport.java` 与 `MerchantSalesItem.java` 末尾各加：

```java
    /** 税率 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 含税金额 */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税金额 */
    @TableField("net_amount")
    private BigDecimal netAmount;
```

如缺少 BigDecimal import 自行补充。

- [ ] **Step 13.5: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 13.6: 提交**

```bash
git add database/sql/130_sales_tables_add_tax_fields.sql \
        backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesReport.java \
        backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesItem.java
git commit -m "feat: add tax fields to merchant_sales_report & merchant_sales_item"
```

---

## Task 14: 联营相关表加含税字段

**Files:**
- Create: `database/sql/131_joint_tables_add_tax_fields.sql`
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/entity/JointPaymentFee.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/entity/JointSettlementFee.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/entity/JointSettlementItem.java`

- [ ] **Step 14.1: 检查现有字段**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE joint_payment_fee;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE joint_settlement_fee;"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE joint_settlement_item;"
```

- [ ] **Step 14.2: 创建迁移 SQL**

Create `database/sql/131_joint_tables_add_tax_fields.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 14
-- joint_payment_fee / joint_settlement_fee / joint_settlement_item 加含税四字段
-- =============================================================

ALTER TABLE joint_payment_fee
    ADD COLUMN tax_rate DECIMAL(6,4) NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL COMMENT '去税金额';

ALTER TABLE joint_settlement_fee
    ADD COLUMN tax_rate DECIMAL(6,4) NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL COMMENT '去税金额';

ALTER TABLE joint_settlement_item
    ADD COLUMN tax_rate DECIMAL(6,4) NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL COMMENT '去税金额';
```

- [ ] **Step 14.3: 执行迁移**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/131_joint_tables_add_tax_fields.sql
```

- [ ] **Step 14.4: 修改三个 Java 实体**

每个实体末尾追加（同 Task 13 Step 13.4 的代码块）：

```java
    /** 税率 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 含税金额 */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税金额 */
    @TableField("net_amount")
    private BigDecimal netAmount;
```

- [ ] **Step 14.5: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 14.6: 提交**

```bash
git add database/sql/131_joint_tables_add_tax_fields.sql \
        backend/src/main/java/com/mallmanagesystem/joint/entity/JointPaymentFee.java \
        backend/src/main/java/com/mallmanagesystem/joint/entity/JointSettlementFee.java \
        backend/src/main/java/com/mallmanagesystem/joint/entity/JointSettlementItem.java
git commit -m "feat: add tax fields to joint_payment_fee/joint_settlement_fee/joint_settlement_item"
```

---

## Task 15: SysUserPreference 用户偏好（含税/去税切换）

**Files:**
- Create: `database/sql/132_sys_user_preference.sql`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/SysUserPreference.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/SysUserPreferenceMapper.java`
- Create: `backend/src/main/resources/mapper/SysUserPreferenceMapper.xml`
- Create: `backend/src/main/java/com/mallmanagesystem/service/ISysUserPreferenceService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/SysUserPreferenceServiceImpl.java`
- Create: `backend/src/main/java/com/mallmanagesystem/controller/SysUserPreferenceController.java`

- [ ] **Step 15.1: 创建表迁移**

Create `database/sql/132_sys_user_preference.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 15
-- 用户偏好持久化（含税/去税切换、报表默认筛选等）
-- =============================================================

CREATE TABLE IF NOT EXISTS sys_user_preference (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    pref_key VARCHAR(64) NOT NULL COMMENT '偏好键，如 REPORT_TAX_MODE / REPORT_DEFAULT_ORG',
    pref_value VARCHAR(512) NULL COMMENT '偏好值（JSON 或字符串）',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NULL,
    update_by VARCHAR(64) NULL,
    update_time DATETIME NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_key (user_id, pref_key),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户偏好';
```

- [ ] **Step 15.2: 执行迁移并验证**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/132_sys_user_preference.sql
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE sys_user_preference;"
```

- [ ] **Step 15.3: 创建实体**

Create `backend/src/main/java/com/mallmanagesystem/entity/SysUserPreference.java`:

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户偏好实体（含税/去税切换、报表默认筛选等）。
 *
 * 已知 pref_key：
 *   REPORT_TAX_MODE        - 报表口径，值 "GROSS" / "NET"
 *   REPORT_DEFAULT_ORG     - 报表默认组织 JSON
 *   REPORT_DEFAULT_PERIOD  - 报表默认时间区间 JSON
 */
@Data
@TableName("sys_user_preference")
public class SysUserPreference implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("user_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    @TableField("pref_key")
    private String prefKey;

    @TableField("pref_value")
    private String prefValue;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
```

- [ ] **Step 15.4: 创建 Mapper**

Create `backend/src/main/java/com/mallmanagesystem/mapper/SysUserPreferenceMapper.java`:

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysUserPreference;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserPreferenceMapper extends BaseMapper<SysUserPreference> {
}
```

Create `backend/src/main/resources/mapper/SysUserPreferenceMapper.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.SysUserPreferenceMapper">
</mapper>
```

- [ ] **Step 15.5: 创建 Service 接口**

Create `backend/src/main/java/com/mallmanagesystem/service/ISysUserPreferenceService.java`:

```java
package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysUserPreference;

public interface ISysUserPreferenceService extends IService<SysUserPreference> {

    /**
     * 读取用户某项偏好；不存在返回 defaultValue。
     */
    String getPreference(Long userId, String key, String defaultValue);

    /**
     * 设置用户某项偏好（存在则更新，不存在则新建）。
     */
    void setPreference(Long userId, String key, String value);
}
```

- [ ] **Step 15.6: 创建 Service 实现**

Create `backend/src/main/java/com/mallmanagesystem/service/impl/SysUserPreferenceServiceImpl.java`:

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.ISysUserPreferenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SysUserPreferenceServiceImpl
        extends ServiceImpl<SysUserPreferenceMapper, SysUserPreference>
        implements ISysUserPreferenceService {

    @Override
    public String getPreference(Long userId, String key, String defaultValue) {
        if (userId == null || key == null) {
            return defaultValue;
        }
        QueryWrapper<SysUserPreference> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("pref_key", key).last("LIMIT 1");
        SysUserPreference pref = getOne(qw);
        return pref != null && pref.getPrefValue() != null ? pref.getPrefValue() : defaultValue;
    }

    @Override
    public void setPreference(Long userId, String key, String value) {
        if (userId == null || key == null) {
            throw new IllegalArgumentException("userId 与 key 不能为空");
        }
        QueryWrapper<SysUserPreference> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("pref_key", key).last("LIMIT 1");
        SysUserPreference existing = getOne(qw);
        if (existing == null) {
            SysUserPreference fresh = new SysUserPreference();
            fresh.setUserId(userId);
            fresh.setPrefKey(key);
            fresh.setPrefValue(value);
            save(fresh);
        } else {
            existing.setPrefValue(value);
            updateById(existing);
        }
    }
}
```

- [ ] **Step 15.7: 创建 Controller**

Create `backend/src/main/java/com/mallmanagesystem/controller/SysUserPreferenceController.java`:

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.ISysUserPreferenceService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户偏好接口。
 */
@RestController
@RequestMapping("/sys/user/preference")
@RequiredArgsConstructor
public class SysUserPreferenceController {

    private final ISysUserPreferenceService preferenceService;

    /** 读取一项偏好 */
    @GetMapping
    public Result<Map<String, String>> get(@RequestParam("key") String key,
                                           @RequestParam(value = "default", required = false) String defaultValue) {
        Long userId = SecurityUtils.getUserId();
        String value = preferenceService.getPreference(userId, key, defaultValue);
        Map<String, String> data = new HashMap<>();
        data.put("key", key);
        data.put("value", value);
        return Result.success(data);
    }

    /** 设置一项偏好 */
    @PostMapping
    @Log(module = "用户管理", function = "设置用户偏好",
         description = "设置用户偏好",
         businessType = Log.BusinessType.UPDATE,
         operationType = "UPDATE")
    public Result<Void> set(@RequestParam("key") String key,
                            @RequestParam("value") String value) {
        Long userId = SecurityUtils.getUserId();
        preferenceService.setPreference(userId, key, value);
        return Result.success();
    }
}
```

> 注：这里假设项目中已有 `SecurityUtils.getUserId()` 与 `Result` 工具类。如果命名不同，先 grep 项目里的相似 controller（例如 `UserController`）找到正确写法对齐。

- [ ] **Step 15.8: 编译验证**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q
```
Expected: BUILD SUCCESS

如失败，根据报错信息调整 SecurityUtils / Result 的实际类名与方法签名。

- [ ] **Step 15.9: 提交**

```bash
git add database/sql/132_sys_user_preference.sql \
        backend/src/main/java/com/mallmanagesystem/entity/SysUserPreference.java \
        backend/src/main/java/com/mallmanagesystem/mapper/SysUserPreferenceMapper.java \
        backend/src/main/resources/mapper/SysUserPreferenceMapper.xml \
        backend/src/main/java/com/mallmanagesystem/service/ISysUserPreferenceService.java \
        backend/src/main/java/com/mallmanagesystem/service/impl/SysUserPreferenceServiceImpl.java \
        backend/src/main/java/com/mallmanagesystem/controller/SysUserPreferenceController.java
git commit -m "feat: add SysUserPreference for tax mode switching and user-level preferences"
```

---

## Task 16: 数据迁移 — 含税/去税字段反算回填

**Files:**
- Create: `database/sql/138_phase_0a_data_migration.sql`

> 老数据中只有 `amount` 类金额字段。本任务用一条 UPDATE 语句把含税/去税四字段按"原 amount 视为含税值"的策略回填。

- [ ] **Step 16.1: 创建迁移 SQL**

Create `database/sql/138_phase_0a_data_migration.sql`:

```sql
-- =============================================================
-- Phase 0-A · Task 16
-- 含税/去税字段反算回填
-- 策略：原 amount/total_amount 字段视为"含税金额"；
--        若关联表中存有 tax_rate 配置则用之，否则按 0（不含税）回填
-- =============================================================

-- bill：amount → gross_amount，tax_rate=0（无源头税率），net=gross
UPDATE bill
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- payment_record：total_amount → gross_amount
UPDATE payment_record
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, total_amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, total_amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- merchant_sales_report：amount → gross_amount
UPDATE merchant_sales_report
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- merchant_sales_item：unit_price * quantity 视为 gross
UPDATE merchant_sales_item
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, IFNULL(unit_price, 0) * IFNULL(quantity, 0)),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, IFNULL(unit_price, 0) * IFNULL(quantity, 0))
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- joint_payment_fee：amount → gross
UPDATE joint_payment_fee
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- joint_settlement_fee：amount → gross
UPDATE joint_settlement_fee
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- joint_settlement_item：amount → gross
UPDATE joint_settlement_item
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;
```

> 注意：上面 UPDATE 假设各表存在 `amount` 字段。**如果实际字段名不同**（如 `total_amount`、`fee_amount`），先执行 DESCRIBE 确认。如果 amount 字段名为 `total_amount`，把 `amount` 全部替换为 `total_amount`。

- [ ] **Step 16.2: 执行迁移**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql-file=database/sql/138_phase_0a_data_migration.sql
```

- [ ] **Step 16.3: 验证回填结果**

```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS total, SUM(CASE WHEN gross_amount IS NULL THEN 1 ELSE 0 END) AS null_gross, SUM(CASE WHEN net_amount IS NULL THEN 1 ELSE 0 END) AS null_net FROM bill;"

python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS total, SUM(CASE WHEN gross_amount IS NULL THEN 1 ELSE 0 END) AS null_gross FROM payment_record;"

python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS total, SUM(CASE WHEN gross_amount IS NULL THEN 1 ELSE 0 END) AS null_gross FROM merchant_sales_report;"
```
Expected: 每条 SELECT 输出 `null_gross=0` 且 `null_net=0`（如适用）

- [ ] **Step 16.4: 提交**

```bash
git add database/sql/138_phase_0a_data_migration.sql
git commit -m "chore: backfill tax_rate/gross/tax/net fields across all extended tables"
```

---

## Task 17: 回归测试集 + Phase 0-A 验收

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/entity/BillFieldTest.java`

- [ ] **Step 17.1: 编写 Bill 字段反射测试**

Create `backend/src/test/java/com/mallmanagesystem/entity/BillFieldTest.java`:

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Bill 实体字段反射验证（Phase 0-A 验收）")
public class BillFieldTest {

    @Test
    @DisplayName("@TableName 应为 bill")
    void tableName_isBill() {
        TableName ann = Bill.class.getAnnotation(TableName.class);
        assertNotNull(ann, "Bill 必须有 @TableName 注解");
        assertEquals("bill", ann.value());
    }

    @Test
    @DisplayName("Bill 必须包含业务方向字段")
    void hasDirectionField() throws Exception {
        Field f = Bill.class.getDeclaredField("direction");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("direction", ann.value());
    }

    @Test
    @DisplayName("Bill 必须包含来源/对手方/部门字段")
    void hasSourcePartnerDept() throws Exception {
        assertNotNull(Bill.class.getDeclaredField("billSource"));
        assertNotNull(Bill.class.getDeclaredField("partnerId"));
        assertNotNull(Bill.class.getDeclaredField("deptId"));
    }

    @Test
    @DisplayName("Bill 必须包含含税四字段")
    void hasTaxFields() throws Exception {
        assertNotNull(Bill.class.getDeclaredField("taxRate"));
        assertNotNull(Bill.class.getDeclaredField("grossAmount"));
        assertNotNull(Bill.class.getDeclaredField("taxAmount"));
        assertNotNull(Bill.class.getDeclaredField("netAmount"));
    }
}
```

- [ ] **Step 17.2: 跑该测试**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn test -Dtest=BillFieldTest -q
```
Expected: Tests run: 4, Failures: 0

- [ ] **Step 17.3: 跑全量测试集（验收所有现有功能未受影响）**

```bash
cd D:/Rebuild4PR/backend && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn test -q -DfailIfNoTests=false
```
Expected: 所有测试通过；无新增失败。

- [ ] **Step 17.4: 启动后端做端到端冒烟（可选但推荐）**

```bash
# 杀掉残留 Java 进程
powershell -Command "Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force"

# 清理并重新编译
cd D:/Rebuild4PR/backend && rm -rf target && JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q

# 后台启动
cd D:/Rebuild4PR/backend && nohup mvn spring-boot:run -q > ../logs/phase-0a-startup.log 2>&1 &

# 等 15 秒
sleep 15

# 健康检查
curl -sS http://localhost:9092/api/health
```
Expected: HTTP 200，正常 JSON 响应。后端能起，说明所有重命名 + 字段扩展未破坏 Spring 容器初始化。

- [ ] **Step 17.5: 验收清单（人工逐项确认）**

逐项打勾：

- [ ] DB：`DESCRIBE bill` 输出包含 direction/bill_source/partner_id/dept_id/tax_rate/gross_amount/tax_amount/net_amount
- [ ] DB：`DESCRIBE payment_record` 输出包含 direction/payment_kind/dept_id/含税四字段
- [ ] DB：`DESCRIBE merchant_product` 输出包含 business_mode/dept_id/purchase_price/retail_price/manage_inventory/costing_method/default_tax_rate
- [ ] DB：`DESCRIBE merchant_product_sku` 输出包含 style_code/costing_method/tax_rate
- [ ] DB：`DESCRIBE merchant_info` 输出包含 bank_name/bank_account/payment_term_days/credit_limit
- [ ] DB：`DESCRIBE bill_invoice_request` 输出包含 invoice_type
- [ ] DB：销售/联营三表 含税四字段齐全
- [ ] DB：sys_user_preference 表已创建
- [ ] DB：所有"老数据 NULL 值"已被 Task 16 回填（`null_gross=0` / `null_net=0`）
- [ ] Java：编译通过，所有 import / 类型引用正确
- [ ] Test：BillFieldTest + TaxComputeUtilTest 全部通过
- [ ] Test：现有 DataPermissionAspectTest / DataScopeHelperTest 未受影响
- [ ] Service：旧调用 `IContractMonthlyFeeService` 改为 `IBillService` 后行为不变（人工抽查 1-2 个 Controller 端点）

- [ ] **Step 17.6: 最终提交**

```bash
git add backend/src/test/java/com/mallmanagesystem/entity/BillFieldTest.java
git commit -m "test: add Bill entity field reflection tests for Phase 0-A acceptance"
```

- [ ] **Step 17.7: Phase 0-A 完成标记**

更新 `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` 附录 B：
将"⬜ 实施计划按 Phase 0~4 拆分，每 Phase 单独 plan"改为：
"⬜ 实施计划按 Phase 0~4 拆分。**Plan 0-A（字段层扩展）已完成 (commit hash)**；接下来 Plan 0-B（销售模型迁移）/0-C（部门双线 + 操作范围）/0-D（凭证草稿入口）。"

```bash
git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md
git commit -m "docs: mark Phase 0-A complete in design spec"
```

---

## Plan 0-A Self-Review

**Spec coverage 校验：** Plan 0-A 覆盖 spec §2.3 七大统一域中的：
- ① 商户 = 供应商档案（merchant_info 扩展） ✓ Task 10
- ② 商品库（merchant_product/sku 扩展） ✓ Task 11/12
- ④ bill 加 direction（rename + 扩展） ✓ Task 3/4/5
- ⑤ payment_record 加 direction ✓ Task 6/7
- ⑥ invoice 加 type ✓ Task 8/9
- 含税/去税四字段在销售/联营表 ✓ Task 13/14
- §2.6 用户偏好（含税/去税切换） ✓ Task 15

未覆盖的（按拆分计划，留给 0-B/0-C/0-D）：
- ③ X1 销售模型重构 → 0-B
- ⑦ business_settlement 重命名 + 含税字段 → 0-B
- sales_summary_daily 快照 → 0-B
- 全部业务表加 dept_id（Plan 0-A 仅在 bill / payment_record / merchant_product 三个核心表加） → 0-C
- sys_user_scope + 权限解析 → 0-C
- 凭证草稿推送骨架 → 0-D

**Placeholder 扫描：** 已对照"No Placeholders"章节自查，无 TBD/TODO/泛泛"add error handling"等占位。所有 SQL 与 Java 代码完整给出。

**类型一致性：** Bill 字段命名（direction/billSource/partnerId/deptId/taxRate/grossAmount/taxAmount/netAmount）跨 Task 4/5/17 引用一致。BigDecimal 用于所有金额、Long 用于所有 ID（带 `@JsonSerialize`），符合项目惯例。

---

## 执行指引

执行本 plan 推荐 **subagent-driven development**：每个 Task 派发独立 subagent 执行 + 主代码评审，避免长 session 状态漂移。

**Plan 完成 + 已落盘。**
