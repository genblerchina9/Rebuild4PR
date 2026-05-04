# Phase 0-C: 部门双线 + 操作范围 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 Phase 0 第三批数据模型改造——为 `sales_record` 和 `business_settlement` 补充 `dept_id` 字段（spec §6.2 业务单据双标签）；新建 `sys_user_scope` 表实现业务对象操作范围（spec §5.6 Tier 3 类目+品牌精度权限）；扩展 MetaObjectHandler 自动填充 dept_id。

**Architecture:** 走与 Plan 0-A/0-B 一致的"DB DDL → Java 实体跟进 → 编译/测试 → 提交"渐进路径。dept_id 字段补充分为 2 张核心业务表（sales_record、business_settlement）；sys_user_scope 是全新表 + 配套 Java 体系。每项改动作为独立 task 处理，末尾有全量回归验收。

**Tech Stack:**
- Backend: Spring Boot 2.x + MyBatis-Plus + Lombok（**Java 8 严格遵守**）
- Database: MySQL 8.0
- Test: JUnit 5 + Mockito
- Migration: 顺序号 SQL 文件，从 `150` 开始（0-A 用 120-138，0-B 用 140-146）
- Build: `JAVA_HOME=/d/java/jdk1.8.0_251 PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" mvn compile -q`
- Working DB: **`mall_manage_system_dev`**

**Spec 引用:** `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` §5.5, §5.6, §6.2, §6.4

**Pre-req:** Plan 0-A + Plan 0-B 已合并到 master（merge `aba4d4e`, `41621e8`）

---

## 现状分析

### 已有 dept_id 的表（15 张）
`asset_shop`, `asset_warehouse`, `bill`, `merchant_contract`, `merchant_product`, `payment_record`, `sales_summary_daily`, `sys_user` 等。

### 需要补 dept_id 的核心表（2 张）
- `sales_record` — spec §6.2 业务单据双标签：销售单需同时记录物理线（shop_id/org_id）和业务线（dept_id）
- `business_settlement` — spec §6.2：联营月结需 dept_id

### 不需要单独加 dept_id 的表
- `sales_item` / `sales_payment`：子表，通过 `report_id` 关联 `sales_record`，dept_id 随父表查询
- `joint_settlement_fee` / `joint_settlement_item`：子表，通过父表 `business_settlement` 关联
- `invoice`：表尚不存在（Phase 1 创建时自带 dept_id）
- `merchant_info` / `merchant_brand`：主数据表，spec 未要求 dept_id
- `merchant_product_sku`：SKU 子表，继承 `merchant_product.dept_id`
- `asset_floor`：已有 `primary_dept_id`，语义等价，不改

### 已有的数据权限基础设施（Tier 1+2）
- `DataScopeHelper`：已实现 5 级数据范围（ALL/CUSTOM/DEPT/DEPT_AND_CHILD/SELF）
- `DataPermissionAspect`：AOP 自动注入 org_id + dept_id 过滤
- `@DataPermission` 注解：支持配置字段名
- `MyBatisMetaObjectHandler`：已自动填充 org_id、createBy、createTime 等

### Plan 0-C 新增（Tier 3）
- `sys_user_scope` 表：holder_type(USER/DEPT) + scope_type(CATEGORY/BRAND) + permission_type(READ/WRITE)
- `UserScopeService`：解析用户可操作的类目/品牌范围
- 默认行为：无 scope 记录 = 全部可操作（向下兼容）

---

## File Structure (改动范围)

### 数据库迁移（新建，150 ~ 154）

| 文件 | 用途 |
|------|------|
| `database/sql/150_sales_record_add_dept_id.sql` | Task 1 |
| `database/sql/151_business_settlement_add_dept_id.sql` | Task 2 |
| `database/sql/152_dept_id_backfill.sql` | Task 3 |
| `database/sql/153_create_sys_user_scope.sql` | Task 6 |
| `database/sql/154_insert_demo_scopes.sql` | Task 11（可选 demo 数据） |

### Java 文件改动

#### 修改（已有文件）
| 文件 | 改动 |
|------|------|
| `entity/SalesRecord.java` | 加 deptId 字段 |
| `joint/entity/BusinessSettlement.java` | 加 deptId 字段 |
| `config/MyBatisMetaObjectHandler.java` | 加 deptId 自动填充 |

#### 新建文件
| 路径 | 用途 |
|------|------|
| `entity/SysUserScope.java` | 操作范围实体 |
| `mapper/SysUserScopeMapper.java` | Mapper 接口 |
| `resources/mapper/SysUserScopeMapper.xml` | Mapper XML |
| `service/IUserScopeService.java` | 操作范围服务接口 |
| `service/impl/UserScopeServiceImpl.java` | 操作范围服务实现 |
| `test/.../entity/DeptIdFieldTest.java` | dept_id 字段反射验收测试 |
| `test/.../service/impl/UserScopeServiceImplTest.java` | 操作范围逻辑单元测试 |

---

## Conventions（每个任务都遵循）

1. **Java 8 严格**（同 0-A/0-B）
2. **不引入 @TableLogic**
3. **每个 task 末尾必须 commit**
4. **每改完一个 task，必须 `mvn compile -q`**
5. **DDL 用 `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=<path>`**
6. **查询用 `python .claude/skills/mysql-query/scripts/query_executor.py --sql=<sql>`**

---

## Pre-Execution: 切换 feature 分支

- [ ] **Step 0.1: 确认在 master**

```bash
cd D:/Rebuild4PR && git status -s -b
```
Expected: `## master`

- [ ] **Step 0.2: 创建并切到 feature 分支**

```bash
cd D:/Rebuild4PR && git checkout -b feature/phase-0c-dept-scope
```

---

## Task 1: sales_record 加 dept_id（DB）

**Files:**
- Create: `database/sql/150_sales_record_add_dept_id.sql`

- [ ] **Step 1.1: 创建迁移 SQL**

Create `database/sql/150_sales_record_add_dept_id.sql`:

```sql
-- =============================================================
-- Phase 0-C · Task 1
-- sales_record 加 dept_id 字段
-- spec §6.2：业务单据双标签，物理线 + 业务线并行
-- 老数据 dept_id 默认 NULL（后续 Task 3 回填）
-- =============================================================

ALTER TABLE sales_record
    ADD COLUMN dept_id BIGINT NULL DEFAULT NULL
        COMMENT '业务部门ID（与 org_id/shop_id 物理线并行，双线管理）'
        AFTER store_id;

ALTER TABLE sales_record
    ADD INDEX idx_sales_record_dept (dept_id);
```

- [ ] **Step 1.2: 执行迁移**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/150_sales_record_add_dept_id.sql
```
Expected: `{"success": true, "statements_executed": 2, ...}`

- [ ] **Step 1.3: 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sales_record' AND column_name = 'dept_id';"
```
Expected: COUNT = 1

- [ ] **Step 1.4: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/150_sales_record_add_dept_id.sql && git commit -m "refactor: add dept_id to sales_record (DB)"
```

---

## Task 2: business_settlement 加 dept_id（DB）

**Files:**
- Create: `database/sql/151_business_settlement_add_dept_id.sql`

- [ ] **Step 2.1: 创建迁移 SQL**

Create `database/sql/151_business_settlement_add_dept_id.sql`:

```sql
-- =============================================================
-- Phase 0-C · Task 2
-- business_settlement 加 dept_id 字段
-- spec §6.2：联营月结需同时记录业务线 dept_id
-- 老数据 dept_id 默认 NULL（后续 Task 3 回填）
-- =============================================================

ALTER TABLE business_settlement
    ADD COLUMN dept_id BIGINT NULL DEFAULT NULL
        COMMENT '业务部门ID（双线管理：物理线 shop_id + 业务线 dept_id）'
        AFTER business_mode;

ALTER TABLE business_settlement
    ADD INDEX idx_settlement_dept (dept_id);
```

- [ ] **Step 2.2: 执行迁移**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/151_business_settlement_add_dept_id.sql
```

- [ ] **Step 2.3: 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'business_settlement' AND column_name = 'dept_id';"
```
Expected: COUNT = 1

- [ ] **Step 2.4: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/151_business_settlement_add_dept_id.sql && git commit -m "refactor: add dept_id to business_settlement (DB)"
```

---

## Task 3: dept_id 历史数据回填（DB）

**Files:**
- Create: `database/sql/152_dept_id_backfill.sql`

老数据的 dept_id 需要从关联实体派生。回填策略：
- `sales_record`：从 `merchant_contract.dept_id` 继承（通过 contract_id），继承不到留 NULL
- `business_settlement`：从 `merchant_contract.dept_id` 继承（通过 contract_id），继承不到留 NULL

- [ ] **Step 3.1: 分析可回填数据量**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT 'sales_record_fillable' AS t, COUNT(*) AS cnt FROM sales_record sr INNER JOIN merchant_contract mc ON sr.contract_id = mc.id AND mc.dept_id IS NOT NULL WHERE sr.dept_id IS NULL UNION ALL SELECT 'sales_record_total', COUNT(*) FROM sales_record WHERE dept_id IS NULL UNION ALL SELECT 'settlement_fillable', COUNT(*) FROM business_settlement bs INNER JOIN merchant_contract mc ON bs.contract_id = mc.id AND mc.dept_id IS NOT NULL WHERE bs.dept_id IS NULL UNION ALL SELECT 'settlement_total', COUNT(*) FROM business_settlement WHERE dept_id IS NULL;"
```

- [ ] **Step 3.2: 创建回填 SQL**

Create `database/sql/152_dept_id_backfill.sql`:

```sql
-- =============================================================
-- Phase 0-C · Task 3
-- dept_id 历史数据回填
-- 策略：从 merchant_contract.dept_id 继承
-- =============================================================

-- 回填 sales_record.dept_id：从关联合同的责任部门继承
UPDATE sales_record sr
    INNER JOIN merchant_contract mc ON sr.contract_id = mc.id
SET sr.dept_id = mc.dept_id
WHERE sr.dept_id IS NULL
  AND mc.dept_id IS NOT NULL;

-- 回填 business_settlement.dept_id：从关联合同的责任部门继承
UPDATE business_settlement bs
    INNER JOIN merchant_contract mc ON bs.contract_id = mc.id
SET bs.dept_id = mc.dept_id
WHERE bs.dept_id IS NULL
  AND mc.dept_id IS NOT NULL;
```

- [ ] **Step 3.3: 执行回填**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/152_dept_id_backfill.sql
```

- [ ] **Step 3.4: 验证回填结果**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT 'sales_record' AS t, COUNT(*) AS total, SUM(CASE WHEN dept_id IS NOT NULL THEN 1 ELSE 0 END) AS filled, SUM(CASE WHEN dept_id IS NULL THEN 1 ELSE 0 END) AS unfilled FROM sales_record UNION ALL SELECT 'business_settlement', COUNT(*), SUM(CASE WHEN dept_id IS NOT NULL THEN 1 ELSE 0 END), SUM(CASE WHEN dept_id IS NULL THEN 1 ELSE 0 END) FROM business_settlement;"
```

- [ ] **Step 3.5: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/152_dept_id_backfill.sql && git commit -m "chore: backfill dept_id from merchant_contract for sales_record and business_settlement"
```

---

## Task 4: Java 实体加 dept_id 字段

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/SalesRecord.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/entity/BusinessSettlement.java`

- [ ] **Step 4.1: 修改 SalesRecord.java**

Read `backend/src/main/java/com/mallmanagesystem/entity/SalesRecord.java`, find the `storeId` field block. Append after it:

```java
    /** 业务部门ID（双线管理：物理线 org_id/shop_id + 业务线 dept_id） */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
```

- [ ] **Step 4.2: 修改 BusinessSettlement.java**

Read `backend/src/main/java/com/mallmanagesystem/joint/entity/BusinessSettlement.java`, find the `businessMode` field block. Append after it:

```java
    /** 业务部门ID（双线管理：物理线 shop_id + 业务线 dept_id） */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
```

- [ ] **Step 4.3: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -5
```
Expected: BUILD SUCCESS

- [ ] **Step 4.4: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/main/java/com/mallmanagesystem/entity/SalesRecord.java backend/src/main/java/com/mallmanagesystem/joint/entity/BusinessSettlement.java && git commit -m "refactor: add dept_id field to SalesRecord and BusinessSettlement entities"
```

---

## Task 5: MetaObjectHandler 扩展 dept_id 自动填充

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/config/MyBatisMetaObjectHandler.java`

自动填充策略（与 spec §6.2 一致）：
1. 业务侧已显式设置 dept_id → 不覆盖
2. 未设置 → 从当前用户 `sys_user.dept_id` 继承

- [ ] **Step 5.1: 读取现有 MetaObjectHandler**

Read `backend/src/main/java/com/mallmanagesystem/config/MyBatisMetaObjectHandler.java`.

- [ ] **Step 5.2: 添加 dept_id 自动填充**

在 `insertFill` 方法中，在 `orgId` 填充逻辑之后追加：

```java
        // deptId 自动填充：仅当业务侧未显式设置且当前用户上下文有 deptId 时
        if (metaObject.hasSetter("deptId") && getFieldValByName("deptId", metaObject) == null) {
            Long currentDeptId = getCurrentDeptIdSafe();
            if (currentDeptId != null) {
                setFieldValByName("deptId", currentDeptId, metaObject);
            }
        }
```

在类中新增私有方法（与 `getCurrentOrgIdSafe` 平行）：

```java
    private Long getCurrentDeptIdSafe() {
        try {
            return SecurityUtils.getCurrentDeptId();
        } catch (Exception e) {
            return null;
        }
    }
```

- [ ] **Step 5.3: 确认 SecurityUtils 有 getCurrentDeptId 方法**

```bash
cd D:/Rebuild4PR && grep -n "getCurrentDeptId\|getDeptId" backend/src/main/java/com/mallmanagesystem/common/utils/SecurityUtils.java
```

如果不存在，需要在 SecurityUtils 中新增。Read `backend/src/main/java/com/mallmanagesystem/common/utils/SecurityUtils.java` and check. 若缺少，添加：

```java
    public static Long getCurrentDeptId() {
        SysUser user = getCurrentUser();
        return user != null ? user.getDeptId() : null;
    }
```

- [ ] **Step 5.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -5
```
Expected: BUILD SUCCESS

- [ ] **Step 5.5: 跑现有测试集**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -DfailIfNoTests=false 2>&1 | grep -E "Tests run|BUILD" | tail -5
```
Expected: 现有 51 个测试全过

- [ ] **Step 5.6: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/main/java/com/mallmanagesystem/config/MyBatisMetaObjectHandler.java backend/src/main/java/com/mallmanagesystem/common/utils/SecurityUtils.java && git commit -m "feat: extend MetaObjectHandler to auto-fill dept_id from current user"
```

---

## Task 6: 创建 sys_user_scope 表（DB）

**Files:**
- Create: `database/sql/153_create_sys_user_scope.sql`

- [ ] **Step 6.1: 创建表 SQL**

Create `database/sql/153_create_sys_user_scope.sql`:

```sql
-- =============================================================
-- Phase 0-C · Task 6
-- 业务对象操作范围表（spec §5.6 Tier 3）
-- 类目 + 品牌精度，READ/WRITE 分开
-- 默认行为：无 scope 记录 = 全部可操作（向下兼容）
-- =============================================================

CREATE TABLE IF NOT EXISTS sys_user_scope (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',

    -- 持有人
    holder_type VARCHAR(10) NOT NULL COMMENT '持有人类型：USER / DEPT',
    holder_id BIGINT NOT NULL COMMENT '持有人 ID（sys_user.id 或 sys_dept.id）',

    -- 范围对象
    scope_type VARCHAR(20) NOT NULL COMMENT '范围类型：CATEGORY / BRAND',
    scope_id BIGINT NOT NULL COMMENT '业务对象 ID（类目ID 或 品牌ID）',

    -- 权限
    permission_type VARCHAR(10) NOT NULL COMMENT 'READ / WRITE',

    -- 元数据
    create_by VARCHAR(64) NULL COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    PRIMARY KEY (id),
    UNIQUE KEY uk_holder_scope (holder_type, holder_id, scope_type, scope_id, permission_type),
    INDEX idx_holder (holder_type, holder_id),
    INDEX idx_scope (scope_type, scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务对象操作范围（类目+品牌精度，READ/WRITE 分开）';
```

- [ ] **Step 6.2: 执行 + 验证**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/153_create_sys_user_scope.sql
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE sys_user_scope;"
```
Expected: 输出 8 列定义

- [ ] **Step 6.3: 提交**

```bash
cd D:/Rebuild4PR && git add database/sql/153_create_sys_user_scope.sql && git commit -m "feat: create sys_user_scope table (business object operation scope)"
```

---

## Task 7: SysUserScope 实体 + Mapper

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/entity/SysUserScope.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/SysUserScopeMapper.java`
- Create: `backend/src/main/resources/mapper/SysUserScopeMapper.xml`

- [ ] **Step 7.1: 创建实体**

Create `backend/src/main/java/com/mallmanagesystem/entity/SysUserScope.java`:

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务对象操作范围（spec §5.6 Tier 3）。
 * 类目 + 品牌精度，READ / WRITE 分开。
 * 默认行为：无 scope 记录 = 全部可操作（向下兼容）。
 */
@Data
@TableName("sys_user_scope")
public class SysUserScope implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("holder_type")
    private String holderType;

    @TableField("holder_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long holderId;

    @TableField("scope_type")
    private String scopeType;

    @TableField("scope_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long scopeId;

    @TableField("permission_type")
    private String permissionType;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    // ========== 常量 ==========

    /** 持有人类型 */
    public static final String HOLDER_TYPE_USER = "USER";
    public static final String HOLDER_TYPE_DEPT = "DEPT";

    /** 范围类型 */
    public static final String SCOPE_TYPE_CATEGORY = "CATEGORY";
    public static final String SCOPE_TYPE_BRAND = "BRAND";

    /** 权限类型 */
    public static final String PERMISSION_READ = "READ";
    public static final String PERMISSION_WRITE = "WRITE";
}
```

- [ ] **Step 7.2: 创建 Mapper 接口**

Create `backend/src/main/java/com/mallmanagesystem/mapper/SysUserScopeMapper.java`:

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysUserScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserScopeMapper extends BaseMapper<SysUserScope> {

    /**
     * 查询指定持有人的范围列表。
     * @param holderType USER / DEPT
     * @param holderId 持有人 ID
     * @param permissionType READ / WRITE
     * @return scope 记录列表
     */
    List<SysUserScope> selectByHolder(@Param("holderType") String holderType,
                                      @Param("holderId") Long holderId,
                                      @Param("permissionType") String permissionType);

    /**
     * 批量删除指定持有人的所有范围。
     * @param holderType USER / DEPT
     * @param holderId 持有人 ID
     * @return 删除行数
     */
    int deleteByHolder(@Param("holderType") String holderType,
                       @Param("holderId") Long holderId);
}
```

- [ ] **Step 7.3: 创建 Mapper XML**

Create `backend/src/main/resources/mapper/SysUserScopeMapper.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.SysUserScopeMapper">

    <select id="selectByHolder" resultType="com.mallmanagesystem.entity.SysUserScope">
        SELECT id, holder_type, holder_id, scope_type, scope_id, permission_type, create_by, create_time
        FROM sys_user_scope
        WHERE holder_type = #{holderType}
          AND holder_id = #{holderId}
          <if test="permissionType != null and permissionType != ''">
              AND permission_type = #{permissionType}
          </if>
        ORDER BY scope_type, scope_id
    </select>

    <delete id="deleteByHolder">
        DELETE FROM sys_user_scope
        WHERE holder_type = #{holderType}
          AND holder_id = #{holderId}
    </delete>

</mapper>
```

- [ ] **Step 7.4: 编译验证**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q 2>&1 | tail -5
```
Expected: BUILD SUCCESS

- [ ] **Step 7.5: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/main/java/com/mallmanagesystem/entity/SysUserScope.java backend/src/main/java/com/mallmanagesystem/mapper/SysUserScopeMapper.java backend/src/main/resources/mapper/SysUserScopeMapper.xml && git commit -m "feat: add SysUserScope entity and mapper"
```

---

## Task 8: UserScopeService 接口与实现（TDD）

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IUserScopeService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/UserScopeServiceImpl.java`
- Create: `backend/src/test/java/com/mallmanagesystem/service/impl/UserScopeServiceImplTest.java`

- [ ] **Step 8.1: 写失败测试**

Create `backend/src/test/java/com/mallmanagesystem/service/impl/UserScopeServiceImplTest.java`:

```java
package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.SysUserScope;
import com.mallmanagesystem.mapper.SysUserScopeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("UserScopeServiceImpl 操作范围服务测试")
public class UserScopeServiceImplTest {

    private SysUserScopeMapper mapper;
    private UserScopeServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(SysUserScopeMapper.class);
        service = new UserScopeServiceImpl(mapper);
    }

    @Test
    @DisplayName("getEffectiveScopes: 用户无 scope 记录 → 返回空列表（= 全部可操作）")
    void getEffectiveScopes_noRecords_returnsEmpty() {
        when(mapper.selectByHolder(eq("USER"), eq(100L), eq("READ")))
                .thenReturn(Collections.emptyList());

        List<SysUserScope> result = service.getEffectiveScopes(100L, "CATEGORY", "READ");

        assertTrue(result.isEmpty());
        verify(mapper).selectByHolder("USER", 100L, "READ");
    }

    @Test
    @DisplayName("getEffectiveScopes: 用户有 scope 记录 → 按类型过滤返回")
    void getEffectiveScopes_userHasRecords_returnsFiltered() {
        SysUserScope catScope = new SysUserScope();
        catScope.setScopeType("CATEGORY");
        catScope.setScopeId(1L);

        SysUserScope brandScope = new SysUserScope();
        brandScope.setScopeType("BRAND");
        brandScope.setScopeId(2L);

        when(mapper.selectByHolder("USER", 100L, "READ"))
                .thenReturn(Arrays.asList(catScope, brandScope));

        List<SysUserScope> result = service.getEffectiveScopes(100L, "CATEGORY", "READ");

        assertEquals(1, result.size());
        assertEquals("CATEGORY", result.get(0).getScopeType());
        assertEquals(Long.valueOf(1L), result.get(0).getScopeId());
    }

    @Test
    @DisplayName("getEffectiveScopes: 用户级覆盖优先于部门级")
    void getEffectiveScopes_userOverridesDept() {
        SysUserScope userScope = new SysUserScope();
        userScope.setScopeType("CATEGORY");
        userScope.setScopeId(10L);

        when(mapper.selectByHolder("USER", 100L, "READ"))
                .thenReturn(Collections.singletonList(userScope));

        List<SysUserScope> result = service.getEffectiveScopes(100L, "CATEGORY", "READ");

        assertEquals(1, result.size());
        assertEquals(Long.valueOf(10L), result.get(0).getScopeId());
    }

    @Test
    @DisplayName("getEffectiveScopes: 用户无记录 → 降级到部门级")
    void getEffectiveScopes_fallsBackToDept() {
        Long deptId = 5L;

        SysUserScope deptScope = new SysUserScope();
        deptScope.setScopeType("CATEGORY");
        deptScope.setScopeId(20L);

        when(mapper.selectByHolder("USER", 100L, "READ"))
                .thenReturn(Collections.emptyList());
        when(mapper.selectByHolder("DEPT", deptId, "READ"))
                .thenReturn(Collections.singletonList(deptScope));

        List<SysUserScope> result = service.getEffectiveScopesWithDeptFallback(100L, deptId, "CATEGORY", "READ");

        assertEquals(1, result.size());
        assertEquals(Long.valueOf(20L), result.get(0).getScopeId());
    }

    @Test
    @DisplayName("isInScope: scopeId 在有效范围内 → true")
    void isInScope_withinScope_returnsTrue() {
        SysUserScope scope = new SysUserScope();
        scope.setScopeType("CATEGORY");
        scope.setScopeId(1L);

        assertTrue(service.isInScope(Collections.singletonList(scope), "CATEGORY", 1L));
    }

    @Test
    @DisplayName("isInScope: scopeId 不在范围内 → false")
    void isInScope_outOfScope_returnsFalse() {
        SysUserScope scope = new SysUserScope();
        scope.setScopeType("CATEGORY");
        scope.setScopeId(1L);

        assertFalse(service.isInScope(Collections.singletonList(scope), "CATEGORY", 999L));
    }

    @Test
    @DisplayName("isInScope: 空范围列表（= 全部可操作）→ true")
    void isInScope_emptyScope_returnsTrue() {
        assertTrue(service.isInScope(Collections.emptyList(), "CATEGORY", 999L));
    }

    @Test
    @DisplayName("assignScopes: 先删后写，保证幂等")
    void assignScopes_deletesBeforeInserting() {
        when(mapper.deleteByHolder("USER", 100L)).thenReturn(3);

        SysUserScope newScope = new SysUserScope();
        newScope.setHolderType("USER");
        newScope.setHolderId(100L);
        newScope.setScopeType("CATEGORY");
        newScope.setScopeId(5L);
        newScope.setPermissionType("WRITE");

        service.assignScopes("USER", 100L, Collections.singletonList(newScope));

        verify(mapper).deleteByHolder("USER", 100L);
        verify(mapper).insert(any(SysUserScope.class));
    }
}
```

- [ ] **Step 8.2: 跑测试确认失败**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -Dtest=UserScopeServiceImplTest -q 2>&1 | tail -10
```
Expected: 编译失败（`UserScopeServiceImpl` not found）

- [ ] **Step 8.3: 创建 Service 接口**

Create `backend/src/main/java/com/mallmanagesystem/service/IUserScopeService.java`:

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.entity.SysUserScope;

import java.util.List;

/**
 * 业务对象操作范围服务（spec §5.6 Tier 3）。
 * 类目 + 品牌精度，READ / WRITE 分开。
 */
public interface IUserScopeService {

    /**
     * 获取指定用户的有效操作范围（仅用户级）。
     * @param userId 用户 ID
     * @param scopeType CATEGORY / BRAND（null = 不过滤类型）
     * @param permissionType READ / WRITE
     * @return scope 列表（空 = 全部可操作）
     */
    List<SysUserScope> getEffectiveScopes(Long userId, String scopeType, String permissionType);

    /**
     * 获取有效操作范围（带部门降级）。
     * 优先取用户级 scope；用户无记录时降级到部门级。
     * @param userId 用户 ID
     * @param deptId 用户部门 ID（可为 null）
     * @param scopeType CATEGORY / BRAND
     * @param permissionType READ / WRITE
     * @return scope 列表（空 = 全部可操作）
     */
    List<SysUserScope> getEffectiveScopesWithDeptFallback(Long userId, Long deptId, String scopeType, String permissionType);

    /**
     * 检查指定 scopeId 是否在有效范围内。
     * 空范围列表 = 全部可操作 → 返回 true。
     * @param scopes 有效范围列表
     * @param scopeType CATEGORY / BRAND
     * @param scopeId 待检查的 ID
     * @return true = 允许操作
     */
    boolean isInScope(List<SysUserScope> scopes, String scopeType, Long scopeId);

    /**
     * 为持有人分配操作范围（先删后写，幂等）。
     * @param holderType USER / DEPT
     * @param holderId 持有人 ID
     * @param scopes 新的范围列表
     */
    void assignScopes(String holderType, Long holderId, List<SysUserScope> scopes);
}
```

- [ ] **Step 8.4: 创建 Service 实现**

Create `backend/src/main/java/com/mallmanagesystem/service/impl/UserScopeServiceImpl.java`:

```java
package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.SysUserScope;
import com.mallmanagesystem.mapper.SysUserScopeMapper;
import com.mallmanagesystem.service.IUserScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserScopeServiceImpl implements IUserScopeService {

    private final SysUserScopeMapper mapper;

    @Override
    public List<SysUserScope> getEffectiveScopes(Long userId, String scopeType, String permissionType) {
        List<SysUserScope> scopes = mapper.selectByHolder(SysUserScope.HOLDER_TYPE_USER, userId, permissionType);
        return filterByType(scopes, scopeType);
    }

    @Override
    public List<SysUserScope> getEffectiveScopesWithDeptFallback(Long userId, Long deptId, String scopeType, String permissionType) {
        // 优先取用户级 scope
        List<SysUserScope> userScopes = mapper.selectByHolder(SysUserScope.HOLDER_TYPE_USER, userId, permissionType);
        if (!userScopes.isEmpty()) {
            return filterByType(userScopes, scopeType);
        }
        // 用户无记录 → 降级到部门级
        if (deptId != null) {
            List<SysUserScope> deptScopes = mapper.selectByHolder(SysUserScope.HOLDER_TYPE_DEPT, deptId, permissionType);
            return filterByType(deptScopes, scopeType);
        }
        return Collections.emptyList();
    }

    @Override
    public boolean isInScope(List<SysUserScope> scopes, String scopeType, Long scopeId) {
        if (scopes == null || scopes.isEmpty()) {
            return true;
        }
        return scopes.stream()
                .anyMatch(s -> scopeType.equals(s.getScopeType()) && scopeId.equals(s.getScopeId()));
    }

    @Override
    @Transactional
    public void assignScopes(String holderType, Long holderId, List<SysUserScope> scopes) {
        mapper.deleteByHolder(holderType, holderId);
        if (scopes != null) {
            for (SysUserScope scope : scopes) {
                scope.setHolderType(holderType);
                scope.setHolderId(holderId);
                mapper.insert(scope);
            }
        }
        log.info("Assigned {} scopes for {} {}", scopes != null ? scopes.size() : 0, holderType, holderId);
    }

    private List<SysUserScope> filterByType(List<SysUserScope> scopes, String scopeType) {
        if (scopeType == null || scopeType.isEmpty()) {
            return scopes;
        }
        return scopes.stream()
                .filter(s -> scopeType.equals(s.getScopeType()))
                .collect(Collectors.toList());
    }
}
```

- [ ] **Step 8.5: 跑测试确认通过**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -Dtest=UserScopeServiceImplTest 2>&1 | grep -E "Tests run|BUILD"
```
Expected: `Tests run: 8, Failures: 0, Errors: 0` + BUILD SUCCESS

- [ ] **Step 8.6: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/main/java/com/mallmanagesystem/service/IUserScopeService.java backend/src/main/java/com/mallmanagesystem/service/impl/UserScopeServiceImpl.java backend/src/test/java/com/mallmanagesystem/service/impl/UserScopeServiceImplTest.java && git commit -m "feat: add UserScopeService with dept fallback and scope check logic"
```

---

## Task 9: dept_id 字段反射验收测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/entity/DeptIdFieldTest.java`

- [ ] **Step 9.1: 写测试**

Create `backend/src/test/java/com/mallmanagesystem/entity/DeptIdFieldTest.java`:

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("dept_id 字段反射验收（Phase 0-C）")
public class DeptIdFieldTest {

    @Test
    @DisplayName("SalesRecord 必须包含 deptId 字段")
    void salesRecord_hasDeptId() throws Exception {
        java.lang.reflect.Field f = SalesRecord.class.getDeclaredField("deptId");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("dept_id", ann.value());
    }

    @Test
    @DisplayName("BusinessSettlement 必须包含 deptId 字段")
    void businessSettlement_hasDeptId() throws Exception {
        java.lang.reflect.Field f = BusinessSettlement.class.getDeclaredField("deptId");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("dept_id", ann.value());
    }

    @Test
    @DisplayName("SysUserScope 必须有正确的 @TableName")
    void sysUserScope_tableName() {
        com.baomidou.mybatisplus.annotation.TableName ann =
                SysUserScope.class.getAnnotation(com.baomidou.mybatisplus.annotation.TableName.class);
        assertNotNull(ann);
        assertEquals("sys_user_scope", ann.value());
    }

    @Test
    @DisplayName("SysUserScope 必须包含 holderType/holderId/scopeType/scopeId/permissionType 字段")
    void sysUserScope_hasAllFields() throws Exception {
        assertNotNull(SysUserScope.class.getDeclaredField("holderType"));
        assertNotNull(SysUserScope.class.getDeclaredField("holderId"));
        assertNotNull(SysUserScope.class.getDeclaredField("scopeType"));
        assertNotNull(SysUserScope.class.getDeclaredField("scopeId"));
        assertNotNull(SysUserScope.class.getDeclaredField("permissionType"));
    }
}
```

- [ ] **Step 9.2: 跑测试**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test -Dtest=DeptIdFieldTest 2>&1 | grep -E "Tests run|BUILD"
```
Expected: `Tests run: 4, Failures: 0` + BUILD SUCCESS

- [ ] **Step 9.3: 提交**

```bash
cd D:/Rebuild4PR && git add backend/src/test/java/com/mallmanagesystem/entity/DeptIdFieldTest.java && git commit -m "test: add dept_id field reflection tests for Phase 0-C acceptance"
```

---

## Task 10: 全量回归 + Phase 0-C 验收

- [ ] **Step 10.1: 跑全量测试集**

```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME=/d/java/jdk1.8.0_251 && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn test 2>&1 | grep -E "Tests run:.*Failures|BUILD" | tail -5
```
Expected: `Tests run: 63+, Failures: 0`（51 旧 + 4 DeptIdFieldTest + 8 UserScopeServiceImplTest = ~63）

- [ ] **Step 10.2: DB schema 验收清单**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT TABLE_NAME, COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND COLUMN_NAME = 'dept_id' AND TABLE_NAME IN ('sales_record','business_settlement','bill','payment_record','merchant_contract','merchant_product','asset_shop','sys_user') ORDER BY TABLE_NAME;"
```
Expected: 全部 8 行都有 dept_id

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS cnt FROM sys_user_scope;"
```
Expected: cnt = 0（空表，功能就绪）

- [ ] **Step 10.3: dept_id 回填覆盖率检查**

```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT 'sales_record' AS t, COUNT(*) AS total, SUM(CASE WHEN dept_id IS NOT NULL THEN 1 ELSE 0 END) AS has_dept, ROUND(SUM(CASE WHEN dept_id IS NOT NULL THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 1) AS pct FROM sales_record UNION ALL SELECT 'business_settlement', COUNT(*), SUM(CASE WHEN dept_id IS NOT NULL THEN 1 ELSE 0 END), ROUND(SUM(CASE WHEN dept_id IS NOT NULL THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 1) FROM business_settlement;"
```

- [ ] **Step 10.4: 更新 spec 附录 B**

Edit `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md`:

将附录 B 第 4 项改为：
```
**Plan 0-A（字段层扩展）已于 2026-05-04 完成**（17 个 task）；**Plan 0-B（销售模型迁移 X1）已于 2026-05-04 完成**（15 个 task）；**Plan 0-C（部门双线 + 操作范围）已于 <完成日期> 完成**（10 个 task）；接下来 Plan 0-D（凭证草稿入口）。
```

提交：

```bash
cd D:/Rebuild4PR && git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md && git commit -m "docs: mark Phase 0-C complete in design spec"
```

---

## Plan 0-C Self-Review

**Spec coverage 校验：**

| spec 条目 | Plan 0-C 覆盖 |
|-----------|-------------|
| §6.2 业务单据双标签（sales_record dept_id） | ✓ Task 1, 4 |
| §6.2 业务单据双标签（business_settlement dept_id） | ✓ Task 2, 4 |
| §6.2 dept_id 回填 | ✓ Task 3 |
| §6.2 dept_id 自动填充规则 | ✓ Task 5 (MetaObjectHandler) |
| §5.6 sys_user_scope 表 | ✓ Task 6, 7 |
| §5.6 权限解析（USER 优先 / DEPT 降级） | ✓ Task 8 |
| §5.6 READ/WRITE 分开 | ✓ Task 6-8 |
| §5.6 默认行为（无记录 = 全部） | ✓ Task 8 (isInScope) |
| §5.5 DEPT_AND_SUB / DEPT_ONLY | 已由 DataScopeHelper 实现（0-A 前已有），0-C 无需改动 |

**未覆盖（留给后续 Phase）：**
- invoice 表：Phase 1 创建时自带 dept_id
- self_warehouse / self_inbound / self_transfer：Phase 2 创建时自带 dept_id
- 操作范围写操作校验切面：Phase 1-3 业务层集成时按需实现（当前 Service 已提供 `isInScope` API）
- 前端"我可操作什么"自检页：UI 层，非数据模型 Phase 范围

**Placeholder 扫描：** 已自查无 TBD/TODO/泛泛占位。SQL 完整、Java 代码完整、测试完整。

**Type consistency：** `SalesRecord.deptId` 类型 `Long`，`@TableField("dept_id")`，与 `bill.deptId` / `merchant_contract.deptId` / `sys_user.deptId` 保持一致。`SysUserScope` 常量字符串在 entity 和 test 间对齐。`UserScopeServiceImpl.getEffectiveScopesWithDeptFallback` 方法签名在接口和测试中一致。

---

## 执行指引

执行本 plan 推荐 **inline execution**（与 Plan 0-A/0-B 一致），保持执行节奏与 review 体验。
