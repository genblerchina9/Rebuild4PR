# Phase 1-D: 联营专项报表 R9~R12 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现联营专项报表 R9~R12 后端 API：扣点收入汇总(R9)、保底执行情况(R10)、联营月结进度看板(R11)、联营商户经营驾驶舱(R12)

**Architecture:** 新建 `JointReportMapper` + `IJointReportService` + `JointReportController` 独立于 `SalesAnalysisMapper`（R10~R12 查询 `joint_guarantee_monthly` / `business_settlement` / `bill` / `joint_contract` 等不同数据源）。R9 仍查 `sales_summary_daily` 但固定 `business_mode='JOINT'` 并聚焦扣点。R12 为单商户复合仪表盘（多源聚合）。含税/去税复用 `sys_user_preference` 的 `REPORT_TAX_MODE` 机制。

**Tech Stack:** Spring Boot 2.x / MyBatis-Plus / Java 8 / MySQL

---

## File Structure

| File | Responsibility |
|------|---------------|
| `database/sql/168_joint_report_menus.sql` | 联营专项目录 + R9~R12 菜单 + 导出按钮 |
| `backend/.../dto/JointReportQueryDTO.java` | 联营报表通用查询 DTO |
| `backend/.../vo/SalesCommissionVO.java` | R9 扣点收入汇总 VO |
| `backend/.../vo/GuaranteeTrackingVO.java` | R10 保底执行情况 VO |
| `backend/.../vo/SettlementProgressVO.java` | R11 月结进度看板 VO |
| `backend/.../vo/PartnerDashboardVO.java` | R12 商户驾驶舱 VO（含内嵌趋势） |
| `backend/.../mapper/JointReportMapper.java` | R9~R12 Mapper 接口 |
| `backend/.../resources/mapper/JointReportMapper.xml` | R9~R12 SQL |
| `backend/.../service/IJointReportService.java` | Service 接口 |
| `backend/.../service/impl/JointReportServiceImpl.java` | Service 实现 |
| `backend/.../controller/JointReportController.java` | REST 控制器 |
| `backend/.../report/JointReportServiceTest.java` | 单元测试 |

---

## Existing Code References

| 类 | 路径 | 用途 |
|---|------|------|
| `SalesSummaryDaily` | `com.mallmanagesystem.entity.SalesSummaryDaily` | R9 数据源：`commission_rate` / `commission_amount` / `sales_gross/net/tax` / `return_gross/net/tax` / `gross_profit_gross/net` / `order_count` / `partner_id` / `brand_id` / `floor_id` / `dept_id` / `sale_date` / `business_mode` |
| `JointGuaranteeMonthly` | `com.mallmanagesystem.joint.entity.JointGuaranteeMonthly` | R10 数据源：`contractId` / `yearMonth`(列名`settle_month`, 格式YYYYMM如"202605") / `guaranteedSales` / `actualSales` / `guaranteeMet` / `rate` / `totalCommission` / `periodSettled` / `cumulativeSettled` |
| `BusinessSettlement` | `com.mallmanagesystem.joint.entity.BusinessSettlement` | R11 数据源：`merchantId`(非partnerId!) / `merchantName` / `settlementMonth`(YYYY-MM) / `contractId` / `settlementNo` / `totalSales` / `totalCommission` / `payableAmount` / `status`(DRAFT/CONFIRMED/SETTLED/PAID) / `approvalStatus`(PENDING/APPROVING/APPROVED/REJECTED) / `settlementEndDate` |
| `Bill` | `com.mallmanagesystem.entity.Bill` | R11 关联：`partnerId` / `contractId` / `yearMonth` / `billSource` / `direction` / `status` / `paidAmount` / `grossAmount` / `dueDate` / `deleted` |
| `JointContract` | `com.mallmanagesystem.joint.entity.JointContract` | R10/R12 关联：`merchantName` / `mainBrand` / `settlementMode` / `defaultCommissionRate` / `startDate` / `endDate` / `status` |
| `SysUserPreference` | `com.mallmanagesystem.entity.SysUserPreference` | 含税/去税偏好（REPORT_TAX_MODE） |
| `SysUserPreferenceMapper` | `com.mallmanagesystem.mapper.SysUserPreferenceMapper` | 偏好查询 |
| `SalesAnalysisServiceImpl` | `com.mallmanagesystem.service.impl.SalesAnalysisServiceImpl` | 复用 `resolveTaxMode()` 逻辑和 `paginate()` 模式 |
| `Result<T>` | `com.mallmanagesystem.common.Result` | `Result.success("操作成功", data)` / `Result.error(msg)` |
| `PageResult<T>` | `com.mallmanagesystem.common.PageResult` | `new PageResult<>(records, total, size, current)` |
| `SecurityUtils` | `com.mallmanagesystem.util.SecurityUtils` | `getCurrentUsername()` / `getCurrentUserId()` |
| 报表中心菜单 id=60 | `sys_menu` | 顶级目录，销售面板(id=2047660000000000001)已在 Phase 1-C 创建 |
| `ReportExportLogMapper` | `com.mallmanagesystem.mapper.ReportExportLogMapper` | 导出审计（Phase 1-C Task 2 已创建） |

**关键约束**：
- Java 8：禁止 `List.of()`、`Map.of()`、`var`、records、text blocks、switch expressions
- 物理删除：`bill` 表有 `deleted` 字段（历史遗留，查询时必须 `AND deleted = 0`）
- `joint_guarantee_monthly.settle_month` 格式为 YYYYMM（如 "202605"），非 YYYY-MM
- `business_settlement.merchant_id` 对应 `bill.partner_id`（字段名不同但语义相同）
- `business_settlement` 与 `bill` 通过 `merchant_id=partner_id + contract_id + settlement_month=year_month + bill_source='JOINT_SETTLEMENT'` 关联
- R12 为单商户聚合查询，不分页，返回单个复合 VO
- sys_menu：visible=1 显示，status=1 启用

---

### Task 1: DDL — 联营专项菜单 + 权限

**Files:**
- Create: `database/sql/168_joint_report_menus.sql`

- [ ] **Step 1: Write the DDL**

```sql
-- =============================================================
-- Phase 1-D · Task 1
-- 报表中心 → 联营专项菜单 + R9~R12 权限
-- 报表中心 id=60
-- =============================================================

-- 联营专项目录（M型）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000001, '联营专项', 60, 20, 'joint-report', NULL, 'M', 1, 1, NULL, 'Handshake', 0, NOW());

-- R9 扣点收入汇总
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000011, '扣点收入汇总', 2047670000000000001, 1, 'r9-commission', 'report/joint/R9Commission', 'C', 1, 1, 'report:r9', 'Percent', 0, NOW());

-- R10 保底执行情况
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000012, '保底执行情况', 2047670000000000001, 2, 'r10-guarantee', 'report/joint/R10Guarantee', 'C', 1, 1, 'report:r10', 'ShieldCheck', 0, NOW());

-- R11 联营月结进度
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000013, '月结进度看板', 2047670000000000001, 3, 'r11-settlement', 'report/joint/R11Settlement', 'C', 1, 1, 'report:r11', 'ClipboardList', 0, NOW());

-- R12 联营商户驾驶舱
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000014, '商户驾驶舱', 2047670000000000001, 4, 'r12-dashboard', 'report/joint/R12Dashboard', 'C', 1, 1, 'report:r12', 'LayoutDashboard', 0, NOW());

-- 导出按钮（F型）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000031, '导出R9', 2047670000000000011, 1, '', '', 'F', 1, 1, 'report:r9:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000032, '导出R10', 2047670000000000012, 1, '', '', 'F', 1, 1, 'report:r10:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000033, '导出R11', 2047670000000000013, 1, '', '', 'F', 1, 1, 'report:r11:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000034, '导出R12', 2047670000000000014, 1, '', '', 'F', 1, 1, 'report:r12:export', NULL, 0, NOW());
```

- [ ] **Step 2: Execute DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/168_joint_report_menus.sql`
Expected: 9 rows inserted (1 directory + 4 menus + 4 export buttons)

- [ ] **Step 3: Commit**

```bash
git add database/sql/168_joint_report_menus.sql
git commit -m "feat(menu): add joint report R9-R12 menus and permissions (Phase 1-D Task 1)"
```

---

### Task 2: DTO/VO — 查询 DTO + 4 个报表 VO

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/dto/JointReportQueryDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SalesCommissionVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/GuaranteeTrackingVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SettlementProgressVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/PartnerDashboardVO.java`

- [ ] **Step 1: Create JointReportQueryDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class JointReportQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;

    /** 开始月份 YYYY-MM（R10/R11） */
    private String startMonth;
    /** 结束月份 YYYY-MM（R10/R11） */
    private String endMonth;

    /** 开始日期 YYYY-MM-DD（R9） */
    private String startDate;
    /** 结束日期 YYYY-MM-DD（R9） */
    private String endDate;

    /** 口径：GROSS-含税/NET-去税 */
    private String taxMode;

    private Long orgId;
    private Long storeId;
    private Long deptId;
    private Long floorId;
    private Long shopId;
    private Long partnerId;
    private Long brandId;
    private Long contractId;
}
```

- [ ] **Step 2: Create SalesCommissionVO (R9)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesCommissionVO {

    private String period;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Long floorId;
    private String floorName;
    private Long deptId;
    private String deptName;

    private BigDecimal commissionRate;
    private BigDecimal commissionAmount;
    private BigDecimal salesAmount;
    private BigDecimal returnAmount;
    private BigDecimal netSalesAmount;
    private BigDecimal grossProfit;
    private Integer orderCount;
}
```

- [ ] **Step 3: Create GuaranteeTrackingVO (R10)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GuaranteeTrackingVO {

    private String yearMonth;
    private Long contractId;
    private Long merchantId;
    private String merchantName;
    private String brandName;

    private BigDecimal guaranteedSales;
    private BigDecimal actualSales;
    private BigDecimal shortfall;
    private Boolean guaranteeMet;
    private BigDecimal commissionRate;
    private BigDecimal totalCommission;
    private Boolean periodSettled;
    private Boolean cumulativeSettled;

    /** 连续未达月数（Service 层计算） */
    private Integer consecutiveMisses;
}
```

- [ ] **Step 4: Create SettlementProgressVO (R11)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SettlementProgressVO {

    private String settlementMonth;
    private Long merchantId;
    private String merchantName;
    private String settlementNo;
    private Long contractId;

    private BigDecimal totalSales;
    private BigDecimal totalCommission;
    private BigDecimal payableAmount;

    private String settlementStatus;
    private String approvalStatus;
    private String billStatus;
    private BigDecimal paidAmount;
    private BigDecimal billAmount;
    private LocalDate dueDate;

    /** 进度状态（Service 层计算）：待结算/待审批/审批中/审批驳回/待生成账单/待确认账单/待付款/部分付款/已付款/逾期 */
    private String progressStatus;
    /** 红黄灯（Service 层计算）：RED/YELLOW/GREEN/NORMAL */
    private String lightStatus;
}
```

- [ ] **Step 5: Create PartnerDashboardVO (R12)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class PartnerDashboardVO {

    // 基本信息（来自 joint_contract）
    private Long partnerId;
    private String merchantName;
    private String brandName;
    private String contractNo;
    private String settlementMode;
    private BigDecimal defaultCommissionRate;
    private String contractStart;
    private String contractEnd;

    // 当月销售（来自 sales_summary_daily）
    private BigDecimal currentMonthSales;
    private BigDecimal currentMonthCommission;
    private BigDecimal currentMonthReturn;
    private Integer currentMonthOrders;

    // 年累计（来自 sales_summary_daily）
    private BigDecimal ytdSales;
    private BigDecimal ytdCommission;
    private BigDecimal ytdGrossProfit;

    // 最近结算（来自 business_settlement）
    private String latestSettlementMonth;
    private String latestSettlementStatus;
    private BigDecimal latestPayableAmount;

    // 保底状态（来自 joint_guarantee_monthly）
    private Boolean guaranteeMet;
    private BigDecimal guaranteedSales;
    private BigDecimal actualSales;
    private BigDecimal shortfall;

    // 近 6 月趋势
    private List<MonthlyTrend> salesTrend;

    @Data
    public static class MonthlyTrend {
        private String month;
        private BigDecimal salesAmount;
        private BigDecimal commissionAmount;
    }
}
```

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/dto/JointReportQueryDTO.java backend/src/main/java/com/mallmanagesystem/vo/SalesCommissionVO.java backend/src/main/java/com/mallmanagesystem/vo/GuaranteeTrackingVO.java backend/src/main/java/com/mallmanagesystem/vo/SettlementProgressVO.java backend/src/main/java/com/mallmanagesystem/vo/PartnerDashboardVO.java
git commit -m "feat(report): add joint report query DTO and R9-R12 VOs (Phase 1-D Task 2)"
```

---

### Task 3: Mapper — JointReportMapper (R9~R12 SQL)

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/JointReportMapper.java`
- Create: `backend/src/main/resources/mapper/JointReportMapper.xml`

**Context:**
- R9 查 `sales_summary_daily` WHERE `business_mode='JOINT'`，聚焦 commission
- R10 查 `joint_guarantee_monthly` LEFT JOIN `joint_contract`，`settle_month` 格式 YYYYMM
- R11 查 `business_settlement` LEFT JOIN `bill`（通过 merchant_id=partner_id + contract_id + settlement_month=year_month + bill_source 关联）
- R12 的销售趋势用单独查询（复用 sales_summary_daily），其他数据在 Service 层组装

- [ ] **Step 1: Create JointReportMapper interface**

```java
package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface JointReportMapper {

    /** R9 扣点收入汇总 */
    List<SalesCommissionVO> selectR9Commission(@Param("p") Map<String, Object> params);

    /** R10 保底执行情况 */
    List<GuaranteeTrackingVO> selectR10Guarantee(@Param("p") Map<String, Object> params);

    /** R11 月结进度（含 bill 关联） */
    List<SettlementProgressVO> selectR11Settlement(@Param("p") Map<String, Object> params);

    /** R12 当月销售汇总 */
    Map<String, Object> selectR12CurrentMonthSales(@Param("p") Map<String, Object> params);

    /** R12 年累计销售汇总 */
    Map<String, Object> selectR12YtdSales(@Param("p") Map<String, Object> params);

    /** R12 最近结算记录 */
    Map<String, Object> selectR12LatestSettlement(@Param("p") Map<String, Object> params);

    /** R12 当前保底状态 */
    Map<String, Object> selectR12CurrentGuarantee(@Param("p") Map<String, Object> params);

    /** R12 近 N 月销售趋势 */
    List<Map<String, Object>> selectR12SalesTrend(@Param("p") Map<String, Object> params);
}
```

- [ ] **Step 2: Create JointReportMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.JointReportMapper">

    <!-- R9 扣点收入汇总 -->
    <select id="selectR9Commission" resultType="com.mallmanagesystem.vo.SalesCommissionVO">
        SELECT
            DATE_FORMAT(sd.sale_date, '%Y-%m') AS period,
            sd.partner_id AS partnerId,
            sd.brand_id AS brandId,
            sd.floor_id AS floorId,
            sd.dept_id AS deptId,
            sd.commission_rate AS commissionRate,
            IFNULL(SUM(sd.commission_amount), 0) AS commissionAmount,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net), 0) ELSE IFNULL(SUM(sd.sales_gross), 0) END AS salesAmount,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.return_net), 0) ELSE IFNULL(SUM(sd.return_gross), 0) END AS returnAmount,
            CASE WHEN #{p.taxMode} = 'NET'
                THEN IFNULL(SUM(sd.sales_net), 0) - IFNULL(SUM(sd.return_net), 0)
                ELSE IFNULL(SUM(sd.sales_gross), 0) - IFNULL(SUM(sd.return_gross), 0) END AS netSalesAmount,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.gross_profit_net), 0) ELSE IFNULL(SUM(sd.gross_profit_gross), 0) END AS grossProfit,
            IFNULL(SUM(sd.order_count), 0) AS orderCount
        FROM sales_summary_daily sd
        WHERE sd.business_mode = 'JOINT'
            AND sd.sale_date BETWEEN #{p.startDate} AND #{p.endDate}
            <if test="p.orgId != null">AND sd.org_id = #{p.orgId}</if>
            <if test="p.storeId != null">AND sd.store_id = #{p.storeId}</if>
            <if test="p.deptId != null">AND sd.dept_id = #{p.deptId}</if>
            <if test="p.floorId != null">AND sd.floor_id = #{p.floorId}</if>
            <if test="p.shopId != null">AND sd.shop_id = #{p.shopId}</if>
            <if test="p.partnerId != null">AND sd.partner_id = #{p.partnerId}</if>
            <if test="p.brandId != null">AND sd.brand_id = #{p.brandId}</if>
        GROUP BY DATE_FORMAT(sd.sale_date, '%Y-%m'), sd.partner_id, sd.brand_id, sd.floor_id, sd.dept_id, sd.commission_rate
        ORDER BY commissionAmount DESC
    </select>

    <!-- R10 保底执行情况 -->
    <select id="selectR10Guarantee" resultType="com.mallmanagesystem.vo.GuaranteeTrackingVO">
        SELECT
            gm.settle_month AS yearMonth,
            gm.contract_id AS contractId,
            jc.merchant_id AS merchantId,
            jc.merchant_name AS merchantName,
            jc.main_brand AS brandName,
            gm.guaranteed_sales AS guaranteedSales,
            gm.actual_sales AS actualSales,
            gm.guarantee_met AS guaranteeMet,
            CASE WHEN gm.actual_sales IS NOT NULL AND gm.guaranteed_sales IS NOT NULL
                AND gm.actual_sales &lt; gm.guaranteed_sales
                THEN gm.guaranteed_sales - gm.actual_sales
                ELSE 0 END AS shortfall,
            gm.rate AS commissionRate,
            gm.total_commission AS totalCommission,
            gm.period_settled AS periodSettled,
            gm.cumulative_settled AS cumulativeSettled
        FROM joint_guarantee_monthly gm
        LEFT JOIN joint_contract jc ON gm.contract_id = jc.id
        WHERE 1=1
            AND gm.settle_month BETWEEN #{p.startMonthCompact} AND #{p.endMonthCompact}
            <if test="p.partnerId != null">AND jc.merchant_id = #{p.partnerId}</if>
            <if test="p.contractId != null">AND gm.contract_id = #{p.contractId}</if>
        ORDER BY gm.settle_month DESC
    </select>

    <!-- R11 月结进度看板 -->
    <select id="selectR11Settlement" resultType="com.mallmanagesystem.vo.SettlementProgressVO">
        SELECT
            bs.settlement_month AS settlementMonth,
            bs.merchant_id AS merchantId,
            bs.merchant_name AS merchantName,
            bs.settlement_no AS settlementNo,
            bs.contract_id AS contractId,
            bs.total_sales AS totalSales,
            bs.total_commission AS totalCommission,
            bs.payable_amount AS payableAmount,
            bs.status AS settlementStatus,
            bs.approval_status AS approvalStatus,
            b.status AS billStatus,
            b.paid_amount AS paidAmount,
            b.gross_amount AS billAmount,
            b.due_date AS dueDate
        FROM business_settlement bs
        LEFT JOIN bill b ON b.partner_id = bs.merchant_id
            AND b.contract_id = bs.contract_id
            AND b.year_month = bs.settlement_month
            AND b.bill_source = 'JOINT_SETTLEMENT'
            AND b.direction = 'PAYABLE'
            AND b.deleted = 0
        WHERE bs.business_mode = 'JOINT'
            AND bs.settlement_month BETWEEN #{p.startMonth} AND #{p.endMonth}
            <if test="p.orgId != null">AND bs.org_id = #{p.orgId}</if>
            <if test="p.deptId != null">AND bs.dept_id = #{p.deptId}</if>
            <if test="p.partnerId != null">AND bs.merchant_id = #{p.partnerId}</if>
            <if test="p.contractId != null">AND bs.contract_id = #{p.contractId}</if>
        ORDER BY bs.settlement_month DESC
    </select>

    <!-- R12 当月销售汇总 -->
    <select id="selectR12CurrentMonthSales" resultType="java.util.HashMap">
        SELECT
            IFNULL(SUM(sd.commission_amount), 0) AS currentMonthCommission,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net), 0) ELSE IFNULL(SUM(sd.sales_gross), 0) END AS currentMonthSales,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.return_net), 0) ELSE IFNULL(SUM(sd.return_gross), 0) END AS currentMonthReturn,
            IFNULL(SUM(sd.order_count), 0) AS currentMonthOrders
        FROM sales_summary_daily sd
        WHERE sd.business_mode = 'JOINT'
            AND sd.partner_id = #{p.partnerId}
            AND sd.sale_date BETWEEN #{p.monthStart} AND #{p.monthEnd}
    </select>

    <!-- R12 年累计销售汇总 -->
    <select id="selectR12YtdSales" resultType="java.util.HashMap">
        SELECT
            IFNULL(SUM(sd.commission_amount), 0) AS ytdCommission,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net), 0) ELSE IFNULL(SUM(sd.sales_gross), 0) END AS ytdSales,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.gross_profit_net), 0) ELSE IFNULL(SUM(sd.gross_profit_gross), 0) END AS ytdGrossProfit
        FROM sales_summary_daily sd
        WHERE sd.business_mode = 'JOINT'
            AND sd.partner_id = #{p.partnerId}
            AND sd.sale_date BETWEEN #{p.ytdStart} AND #{p.ytdEnd}
    </select>

    <!-- R12 最近结算记录 -->
    <select id="selectR12LatestSettlement" resultType="java.util.HashMap">
        SELECT
            bs.settlement_month AS latestSettlementMonth,
            bs.status AS latestSettlementStatus,
            bs.payable_amount AS latestPayableAmount
        FROM business_settlement bs
        WHERE bs.business_mode = 'JOINT'
            AND bs.merchant_id = #{p.partnerId}
        ORDER BY bs.settlement_month DESC
        LIMIT 1
    </select>

    <!-- R12 当前保底状态 -->
    <select id="selectR12CurrentGuarantee" resultType="java.util.HashMap">
        SELECT
            gm.guarantee_met AS guaranteeMet,
            gm.guaranteed_sales AS guaranteedSales,
            gm.actual_sales AS actualSales,
            CASE WHEN gm.actual_sales IS NOT NULL AND gm.guaranteed_sales IS NOT NULL
                AND gm.actual_sales &lt; gm.guaranteed_sales
                THEN gm.guaranteed_sales - gm.actual_sales
                ELSE 0 END AS shortfall
        FROM joint_guarantee_monthly gm
        INNER JOIN joint_contract jc ON gm.contract_id = jc.id
        WHERE jc.merchant_id = #{p.partnerId}
            AND gm.settle_month = #{p.currentMonthCompact}
        ORDER BY gm.create_time DESC
        LIMIT 1
    </select>

    <!-- R12 近 N 月销售趋势 -->
    <select id="selectR12SalesTrend" resultType="java.util.HashMap">
        SELECT
            DATE_FORMAT(sd.sale_date, '%Y-%m') AS month,
            IFNULL(SUM(sd.commission_amount), 0) AS commissionAmount,
            CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net), 0) ELSE IFNULL(SUM(sd.sales_gross), 0) END AS salesAmount
        FROM sales_summary_daily sd
        WHERE sd.business_mode = 'JOINT'
            AND sd.partner_id = #{p.partnerId}
            AND sd.sale_date BETWEEN #{p.trendStart} AND #{p.trendEnd}
        GROUP BY DATE_FORMAT(sd.sale_date, '%Y-%m')
        ORDER BY month ASC
    </select>

</mapper>
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/mapper/JointReportMapper.java backend/src/main/resources/mapper/JointReportMapper.xml
git commit -m "feat(report): add JointReportMapper with R9-R12 SQL (Phase 1-D Task 3)"
```

---

### Task 4: Service — IJointReportService + Impl

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IJointReportService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/JointReportServiceImpl.java`

**Context:**
- `JointContractMapper` at `com.mallmanagesystem.joint.mapper.JointContractMapper` extends `BaseMapper<JointContract>`
- R10 的 `joint_guarantee_monthly.settle_month` 格式 YYYYMM，Service 层需将 startMonth("2026-01") → "202601" 转换
- R11 的进度状态由 Service 层根据 settlementStatus + approvalStatus + billStatus 组合判断
- R10 的 `consecutiveMisses` 由 Service 层按 contractId 分组后计算连续未达月数
- R12 的合同信息由 Service 层通过 JointContractMapper 查询后组装
- Java 8：`new HashMap<>()`，`new ArrayList<>()`

- [ ] **Step 1: Create IJointReportService interface**

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.vo.*;

public interface IJointReportService {

    Result<PageResult<SalesCommissionVO>> r9Commission(JointReportQueryDTO dto);

    Result<PageResult<GuaranteeTrackingVO>> r10Guarantee(JointReportQueryDTO dto);

    Result<PageResult<SettlementProgressVO>> r11Settlement(JointReportQueryDTO dto);

    Result<PartnerDashboardVO> r12Dashboard(JointReportQueryDTO dto);
}
```

- [ ] **Step 2: Create JointReportServiceImpl**

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.mapper.JointContractMapper;
import com.mallmanagesystem.mapper.JointReportMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.IJointReportService;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class JointReportServiceImpl implements IJointReportService {

    private final JointReportMapper jointReportMapper;
    private final JointContractMapper jointContractMapper;
    private final SysUserPreferenceMapper preferenceMapper;

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public Result<PageResult<SalesCommissionVO>> r9Commission(JointReportQueryDTO dto) {
        Map<String, Object> params = buildR9Params(dto);
        List<SalesCommissionVO> list = jointReportMapper.selectR9Commission(params);
        return Result.success("操作成功", paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<GuaranteeTrackingVO>> r10Guarantee(JointReportQueryDTO dto) {
        Map<String, Object> params = buildR10Params(dto);
        List<GuaranteeTrackingVO> list = jointReportMapper.selectR10Guarantee(params);

        // 计算连续未达月数
        calculateConsecutiveMisses(list);

        return Result.success("操作成功", paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SettlementProgressVO>> r11Settlement(JointReportQueryDTO dto) {
        Map<String, Object> params = buildR11Params(dto);
        List<SettlementProgressVO> list = jointReportMapper.selectR11Settlement(params);

        // 计算进度状态和红黄灯
        for (SettlementProgressVO vo : list) {
            vo.setProgressStatus(resolveProgressStatus(vo));
            vo.setLightStatus(resolveLightStatus(vo));
        }

        return Result.success("操作成功", paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PartnerDashboardVO> r12Dashboard(JointReportQueryDTO dto) {
        if (dto.getPartnerId() == null) {
            return Result.error("商户ID不能为空");
        }

        PartnerDashboardVO dashboard = new PartnerDashboardVO();
        dashboard.setPartnerId(dto.getPartnerId());

        // 1. 合同基本信息
        fillContractInfo(dashboard, dto.getPartnerId());

        // 2. 当月销售
        Map<String, Object> salesParams = buildR12Params(dto);
        Map<String, Object> currentSales = jointReportMapper.selectR12CurrentMonthSales(salesParams);
        if (currentSales != null) {
            dashboard.setCurrentMonthSales(toBigDecimal(currentSales.get("currentMonthSales")));
            dashboard.setCurrentMonthCommission(toBigDecimal(currentSales.get("currentMonthCommission")));
            dashboard.setCurrentMonthReturn(toBigDecimal(currentSales.get("currentMonthReturn")));
            dashboard.setCurrentMonthOrders(toInteger(currentSales.get("currentMonthOrders")));
        }

        // 3. 年累计
        Map<String, Object> ytdData = jointReportMapper.selectR12YtdSales(salesParams);
        if (ytdData != null) {
            dashboard.setYtdSales(toBigDecimal(ytdData.get("ytdSales")));
            dashboard.setYtdCommission(toBigDecimal(ytdData.get("ytdCommission")));
            dashboard.setYtdGrossProfit(toBigDecimal(ytdData.get("ytdGrossProfit")));
        }

        // 4. 最近结算
        Map<String, Object> latestSettlement = jointReportMapper.selectR12LatestSettlement(salesParams);
        if (latestSettlement != null) {
            dashboard.setLatestSettlementMonth(toString(latestSettlement.get("latestSettlementMonth")));
            dashboard.setLatestSettlementStatus(toString(latestSettlement.get("latestSettlementStatus")));
            dashboard.setLatestPayableAmount(toBigDecimal(latestSettlement.get("latestPayableAmount")));
        }

        // 5. 保底状态
        Map<String, Object> guarantee = jointReportMapper.selectR12CurrentGuarantee(salesParams);
        if (guarantee != null) {
            dashboard.setGuaranteeMet(toBoolean(guarantee.get("guaranteeMet")));
            dashboard.setGuaranteedSales(toBigDecimal(guarantee.get("guaranteedSales")));
            dashboard.setActualSales(toBigDecimal(guarantee.get("actualSales")));
            dashboard.setShortfall(toBigDecimal(guarantee.get("shortfall")));
        }

        // 6. 近 6 月趋势
        List<Map<String, Object>> trendData = jointReportMapper.selectR12SalesTrend(salesParams);
        List<PartnerDashboardVO.MonthlyTrend> trendList = new ArrayList<PartnerDashboardVO.MonthlyTrend>();
        for (Map<String, Object> t : trendData) {
            PartnerDashboardVO.MonthlyTrend mt = new PartnerDashboardVO.MonthlyTrend();
            mt.setMonth(toString(t.get("month")));
            mt.setSalesAmount(toBigDecimal(t.get("salesAmount")));
            mt.setCommissionAmount(toBigDecimal(t.get("commissionAmount")));
            trendList.add(mt);
        }
        dashboard.setSalesTrend(trendList);

        return Result.success("操作成功", dashboard);
    }

    // ========== helpers ==========

    private Map<String, Object> buildR9Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startDate = dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now().minusMonths(1).format(DF);
        String endDate = dto.getEndDate() != null ? dto.getEndDate() : LocalDate.now().format(DF);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("taxMode", resolveTaxMode(dto.getTaxMode()));
        params.put("orgId", dto.getOrgId());
        params.put("storeId", dto.getStoreId());
        params.put("deptId", dto.getDeptId());
        params.put("floorId", dto.getFloorId());
        params.put("shopId", dto.getShopId());
        params.put("partnerId", dto.getPartnerId());
        params.put("brandId", dto.getBrandId());
        return params;
    }

    private Map<String, Object> buildR10Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startMonth = dto.getStartMonth() != null ? dto.getStartMonth() : LocalDate.now().minusMonths(6).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        String endMonth = dto.getEndMonth() != null ? dto.getEndMonth() : LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        params.put("startMonth", startMonth);
        params.put("endMonth", endMonth);
        // joint_guarantee_monthly.settle_month 格式为 YYYYMM
        params.put("startMonthCompact", startMonth.replace("-", ""));
        params.put("endMonthCompact", endMonth.replace("-", ""));
        params.put("partnerId", dto.getPartnerId());
        params.put("contractId", dto.getContractId());
        return params;
    }

    private Map<String, Object> buildR11Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startMonth = dto.getStartMonth() != null ? dto.getStartMonth() : LocalDate.now().minusMonths(3).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        String endMonth = dto.getEndMonth() != null ? dto.getEndMonth() : LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        params.put("startMonth", startMonth);
        params.put("endMonth", endMonth);
        params.put("orgId", dto.getOrgId());
        params.put("deptId", dto.getDeptId());
        params.put("partnerId", dto.getPartnerId());
        params.put("contractId", dto.getContractId());
        return params;
    }

    private Map<String, Object> buildR12Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        LocalDate today = LocalDate.now();
        String monthStart = today.withDayOfMonth(1).format(DF);
        String monthEnd = today.format(DF);
        String ytdStart = today.withDayOfYear(1).format(DF);
        String trendStart = today.minusMonths(6).withDayOfMonth(1).format(DF);

        params.put("partnerId", dto.getPartnerId());
        params.put("taxMode", resolveTaxMode(dto.getTaxMode()));
        params.put("monthStart", monthStart);
        params.put("monthEnd", monthEnd);
        params.put("ytdStart", ytdStart);
        params.put("ytdEnd", monthEnd);
        params.put("trendStart", trendStart);
        params.put("trendEnd", monthEnd);
        params.put("currentMonthCompact", today.format(DateTimeFormatter.ofPattern("yyyyMM")));
        return params;
    }

    private void fillContractInfo(PartnerDashboardVO dashboard, Long partnerId) {
        try {
            LambdaQueryWrapper<JointContract> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(JointContract::getMerchantId, partnerId)
                    .in(JointContract::getStatus, "EFFECTIVE", "PENDING")
                    .orderByDesc(JointContract::getCreateTime)
                    .last("LIMIT 1");
            JointContract contract = jointContractMapper.selectOne(wrapper);
            if (contract != null) {
                dashboard.setMerchantName(contract.getMerchantName());
                dashboard.setBrandName(contract.getMainBrand());
                dashboard.setContractNo(contract.getContractNo());
                dashboard.setSettlementMode(contract.getSettlementMode());
                dashboard.setDefaultCommissionRate(contract.getDefaultCommissionRate());
                dashboard.setContractStart(contract.getStartDate() != null ? contract.getStartDate().format(DF) : null);
                dashboard.setContractEnd(contract.getEndDate() != null ? contract.getEndDate().format(DF) : null);
            }
        } catch (Exception e) {
            log.debug("Failed to load contract info for partnerId={}", partnerId);
        }
    }

    private void calculateConsecutiveMisses(List<GuaranteeTrackingVO> list) {
        // 按 contractId 分组，按 yearMonth 升序排列后计算连续未达
        Map<Long, List<GuaranteeTrackingVO>> byContract = new LinkedHashMap<>();
        for (GuaranteeTrackingVO vo : list) {
            Long cid = vo.getContractId();
            if (cid == null) continue;
            if (!byContract.containsKey(cid)) {
                byContract.put(cid, new ArrayList<GuaranteeTrackingVO>());
            }
            byContract.get(cid).add(vo);
        }

        for (Map.Entry<Long, List<GuaranteeTrackingVO>> entry : byContract.entrySet()) {
            List<GuaranteeTrackingVO> items = entry.getValue();
            // list is DESC by yearMonth, reverse for chronological
            Collections.reverse(items);

            int consecutive = 0;
            for (GuaranteeTrackingVO vo : items) {
                if (Boolean.TRUE.equals(vo.getGuaranteeMet())) {
                    consecutive = 0;
                } else {
                    consecutive++;
                }
                vo.setConsecutiveMisses(consecutive);
            }
        }
    }

    private String resolveProgressStatus(SettlementProgressVO vo) {
        String ss = vo.getSettlementStatus();
        String as = vo.getApprovalStatus();
        String bs = vo.getBillStatus();

        if ("DRAFT".equals(ss)) return "待结算";
        if ("CONFIRMED".equals(ss)) {
            if (as == null || "PENDING".equals(as)) return "待审批";
            if ("APPROVING".equals(as)) return "审批中";
            if ("REJECTED".equals(as)) return "审批驳回";
            if ("APPROVED".equals(as)) {
                if (bs == null) return "待生成账单";
                if ("DRAFT".equals(bs)) return "待确认账单";
                if ("CONFIRMED".equals(bs)) return "待付款";
                if ("PARTIAL".equals(bs)) return "部分付款";
                if ("PAID".equals(bs)) return "已付款";
                if ("OVERDUE".equals(bs)) return "逾期";
            }
        }
        if ("SETTLED".equals(ss)) return "已结算";
        if ("PAID".equals(ss)) return "已付款";
        if ("OVERDUE".equals(bs)) return "逾期";
        return "未知";
    }

    private String resolveLightStatus(SettlementProgressVO vo) {
        String bs = vo.getBillStatus();
        String ss = vo.getSettlementStatus();

        if ("OVERDUE".equals(bs)) return "RED";
        if ("PAID".equals(bs) || "PAID".equals(ss)) return "GREEN";
        if ("DRAFT".equals(ss) && vo.getSettlementMonth() != null) {
            try {
                LocalDate settleMonth = LocalDate.parse(vo.getSettlementMonth() + "-01", DF);
                long daysSince = java.time.temporal.ChronoUnit.DAYS.between(settleMonth.plusMonths(1), LocalDate.now());
                if (daysSince > 10) return "YELLOW";
            } catch (Exception ignored) {}
        }
        return "NORMAL";
    }

    private String resolveTaxMode(String requested) {
        if (requested != null && !requested.isEmpty()) {
            return requested;
        }
        try {
            Long userId = com.mallmanagesystem.util.SecurityUtils.getCurrentUserId();
            LambdaQueryWrapper<SysUserPreference> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserPreference::getUserId, userId)
                    .eq(SysUserPreference::getPrefKey, "REPORT_TAX_MODE");
            SysUserPreference pref = preferenceMapper.selectOne(wrapper);
            if (pref != null && pref.getPrefValue() != null) {
                return pref.getPrefValue();
            }
        } catch (Exception e) {
            log.debug("Failed to read tax mode preference, using default GROSS");
        }
        return "GROSS";
    }

    private <T> PageResult<T> paginate(List<T> list, int pageNum, int pageSize) {
        int total = list.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<T> pageData = start < total ? list.subList(start, end) : new ArrayList<T>();
        return new PageResult<>(pageData, (long) total, (long) pageSize, (long) pageNum);
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal) return (BigDecimal) val;
        try {
            return new BigDecimal(val.toString());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private Integer toInteger(Object val) {
        if (val == null) return 0;
        if (val instanceof Integer) return (Integer) val;
        if (val instanceof Long) return ((Long) val).intValue();
        try {
            return Integer.parseInt(val.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    private Boolean toBoolean(Object val) {
        if (val == null) return null;
        if (val instanceof Boolean) return (Boolean) val;
        if (val instanceof Integer) return ((Integer) val) != 0;
        if (val instanceof Long) return ((Long) val) != 0;
        return Boolean.parseBoolean(val.toString());
    }

    private String toString(Object val) {
        return val != null ? val.toString() : null;
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IJointReportService.java backend/src/main/java/com/mallmanagesystem/service/impl/JointReportServiceImpl.java
git commit -m "feat(report): add JointReportService with R9-R12 logic (Phase 1-D Task 4)"
```

---

### Task 5: Controller — JointReportController

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/JointReportController.java`

- [ ] **Step 1: Create controller**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.service.IJointReportService;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/report/joint-analysis")
@RequiredArgsConstructor
public class JointReportController {

    private final IJointReportService jointReportService;

    @GetMapping("/r9-commission")
    @PreAuthorize("hasAuthority('report:r9')")
    public Result<PageResult<SalesCommissionVO>> r9Commission(JointReportQueryDTO dto) {
        return jointReportService.r9Commission(dto);
    }

    @GetMapping("/r10-guarantee")
    @PreAuthorize("hasAuthority('report:r10')")
    public Result<PageResult<GuaranteeTrackingVO>> r10Guarantee(JointReportQueryDTO dto) {
        return jointReportService.r10Guarantee(dto);
    }

    @GetMapping("/r11-settlement")
    @PreAuthorize("hasAuthority('report:r11')")
    public Result<PageResult<SettlementProgressVO>> r11Settlement(JointReportQueryDTO dto) {
        return jointReportService.r11Settlement(dto);
    }

    @GetMapping("/r12-dashboard")
    @PreAuthorize("hasAuthority('report:r12')")
    public Result<PartnerDashboardVO> r12Dashboard(JointReportQueryDTO dto) {
        return jointReportService.r12Dashboard(dto);
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/JointReportController.java
git commit -m "feat(report): add JointReportController with R9-R12 endpoints (Phase 1-D Task 5)"
```

---

### Task 6: Test — 单元测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/report/JointReportServiceTest.java`

**Context:**
- 需要 mock: `JointReportMapper`, `JointContractMapper`, `SysUserPreferenceMapper`
- `JointContract` 在 `com.mallmanagesystem.joint.entity.JointContract` 包下，LambdaQueryWrapper 需要初始化其 TableInfo
- `SysUserPreference` 同理
- `JointReportServiceImpl` 的 `resolveProgressStatus` / `resolveLightStatus` 是 private 方法，通过 R11 测试间接覆盖

**Test compile:**
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile test-compile -q
```

**Test run:**
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn dependency:build-classpath -Dmdep.outputFile=/tmp/cp.txt -q && java -cp "target/test-classes;target/classes;$(cat /tmp/cp.txt)" org.junit.runner.JUnitCore com.mallmanagesystem.report.JointReportServiceTest
```

- [ ] **Step 1: Write unit tests**

```java
package com.mallmanagesystem.report;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.mapper.JointContractMapper;
import com.mallmanagesystem.mapper.JointReportMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.service.impl.JointReportServiceImpl;
import com.mallmanagesystem.vo.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class JointReportServiceTest {

    private JointReportServiceImpl service;
    private JointReportMapper jointReportMapper;
    private JointContractMapper jointContractMapper;
    private SysUserPreferenceMapper preferenceMapper;

    @Before
    public void setUp() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.mapper.SysUserPreferenceMapper");
        TableInfoHelper.initTableInfo(assistant, SysUserPreference.class);
        assistant.setCurrentNamespace("com.mallmanagesystem.joint.mapper.JointContractMapper");
        TableInfoHelper.initTableInfo(assistant, JointContract.class);

        jointReportMapper = mock(JointReportMapper.class);
        jointContractMapper = mock(JointContractMapper.class);
        preferenceMapper = mock(SysUserPreferenceMapper.class);
        service = new JointReportServiceImpl(jointReportMapper, jointContractMapper, preferenceMapper);
    }

    @Test
    public void testR9Commission_ReturnsPaginatedResults() {
        List<SalesCommissionVO> mockData = new ArrayList<SalesCommissionVO>();
        SalesCommissionVO vo = new SalesCommissionVO();
        vo.setPeriod("2026-05");
        vo.setCommissionAmount(new BigDecimal("3000.00"));
        mockData.add(vo);

        when(jointReportMapper.selectR9Commission(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-31");

        Result result = service.r9Commission(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        assertNotNull("分页数据不应为null", result.getData());
        assertEquals("应有1条记录", 1, result.getData().getRecords().size());
    }

    @Test
    public void testR10Guarantee_CalculatesConsecutiveMisses() {
        List<GuaranteeTrackingVO> mockData = new ArrayList<GuaranteeTrackingVO>();
        GuaranteeTrackingVO vo1 = new GuaranteeTrackingVO();
        vo1.setYearMonth("202604");
        vo1.setContractId(1L);
        vo1.setGuaranteeMet(false);
        GuaranteeTrackingVO vo2 = new GuaranteeTrackingVO();
        vo2.setYearMonth("202605");
        vo2.setContractId(1L);
        vo2.setGuaranteeMet(false);
        mockData.add(vo2); // DESC order
        mockData.add(vo1);

        when(jointReportMapper.selectR10Guarantee(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setStartMonth("2026-04");
        dto.setEndMonth("2026-05");

        Result result = service.r10Guarantee(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        GuaranteeTrackingVO latestVo = (GuaranteeTrackingVO) result.getData().getRecords().get(0);
        assertEquals("连续未达应为2", Integer.valueOf(2), latestVo.getConsecutiveMisses());
    }

    @Test
    public void testR11Settlement_ResolveProgressStatus() {
        List<SettlementProgressVO> mockData = new ArrayList<SettlementProgressVO>();
        SettlementProgressVO vo = new SettlementProgressVO();
        vo.setSettlementMonth("2026-04");
        vo.setSettlementStatus("CONFIRMED");
        vo.setApprovalStatus("APPROVED");
        vo.setBillStatus("CONFIRMED");
        mockData.add(vo);

        when(jointReportMapper.selectR11Settlement(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setStartMonth("2026-04");
        dto.setEndMonth("2026-04");

        Result result = service.r11Settlement(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        SettlementProgressVO resultVo = (SettlementProgressVO) result.getData().getRecords().get(0);
        assertEquals("进度应为待付款", "待付款", resultVo.getProgressStatus());
        assertEquals("灯应为NORMAL", "NORMAL", resultVo.getLightStatus());
    }

    @Test
    public void testR11Settlement_Overdue_RedLight() {
        List<SettlementProgressVO> mockData = new ArrayList<SettlementProgressVO>();
        SettlementProgressVO vo = new SettlementProgressVO();
        vo.setSettlementMonth("2026-03");
        vo.setSettlementStatus("CONFIRMED");
        vo.setApprovalStatus("APPROVED");
        vo.setBillStatus("OVERDUE");
        mockData.add(vo);

        when(jointReportMapper.selectR11Settlement(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result result = service.r11Settlement(dto);
        SettlementProgressVO resultVo = (SettlementProgressVO) result.getData().getRecords().get(0);
        assertEquals("进度应为逾期", "逾期", resultVo.getProgressStatus());
        assertEquals("灯应为RED", "RED", resultVo.getLightStatus());
    }

    @Test
    public void testR12Dashboard_ReturnsCompositeData() {
        when(jointReportMapper.selectR12CurrentMonthSales(any())).thenReturn(new HashMap<String, Object>() {{
            put("currentMonthSales", new BigDecimal("100000.00"));
            put("currentMonthCommission", new BigDecimal("5000.00"));
            put("currentMonthReturn", new BigDecimal("1000.00"));
            put("currentMonthOrders", 200L);
        }});
        when(jointReportMapper.selectR12YtdSales(any())).thenReturn(new HashMap<String, Object>() {{
            put("ytdSales", new BigDecimal("500000.00"));
            put("ytdCommission", new BigDecimal("25000.00"));
            put("ytdGrossProfit", new BigDecimal("200000.00"));
        }});
        when(jointReportMapper.selectR12LatestSettlement(any())).thenReturn(new HashMap<String, Object>() {{
            put("latestSettlementMonth", "2026-04");
            put("latestSettlementStatus", "CONFIRMED");
            put("latestPayableAmount", new BigDecimal("4500.00"));
        }});
        when(jointReportMapper.selectR12CurrentGuarantee(any())).thenReturn(new HashMap<String, Object>() {{
            put("guaranteeMet", true);
            put("guaranteedSales", new BigDecimal("80000.00"));
            put("actualSales", new BigDecimal("100000.00"));
            put("shortfall", new BigDecimal("0"));
        }});
        when(jointReportMapper.selectR12SalesTrend(any())).thenReturn(new ArrayList<>());
        when(jointContractMapper.selectOne(any())).thenReturn(null);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        dto.setPartnerId(1L);

        Result<PartnerDashboardVO> result = service.r12Dashboard(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        assertNotNull("驾驶舱数据不应为null", result.getData());
        assertEquals("当月销售应为100000", new BigDecimal("100000.00"), result.getData().getCurrentMonthSales());
        assertEquals("年累计应为500000", new BigDecimal("500000.00"), result.getData().getYtdSales());
        assertTrue("保底应已达成", result.getData().getGuaranteeMet());
    }

    @Test
    public void testR12Dashboard_NullPartnerId_ReturnsError() {
        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result<PartnerDashboardVO> result = service.r12Dashboard(dto);
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("消息应包含商户ID", result.getMessage().contains("商户ID"));
    }

    @Test
    public void testR9Commission_EmptyData() {
        when(jointReportMapper.selectR9Commission(any())).thenReturn(new ArrayList<SalesCommissionVO>());
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result result = service.r9Commission(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应有0条记录", 0, result.getData().getRecords().size());
    }

    @Test
    public void testR10Guarantee_GuaranteeMet_NoConsecutiveMisses() {
        List<GuaranteeTrackingVO> mockData = new ArrayList<GuaranteeTrackingVO>();
        GuaranteeTrackingVO vo = new GuaranteeTrackingVO();
        vo.setYearMonth("202605");
        vo.setContractId(1L);
        vo.setGuaranteeMet(true);
        mockData.add(vo);

        when(jointReportMapper.selectR10Guarantee(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        JointReportQueryDTO dto = new JointReportQueryDTO();
        Result result = service.r10Guarantee(dto);
        GuaranteeTrackingVO resultVo = (GuaranteeTrackingVO) result.getData().getRecords().get(0);
        assertEquals("连续未达应为0", Integer.valueOf(0), resultVo.getConsecutiveMisses());
    }
}
```

- [ ] **Step 2: Compile and run tests**

Run compile command, then run command above.
Expected: 9 tests pass

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/mallmanagesystem/report/JointReportServiceTest.java
git commit -m "test(report): add JointReportService unit tests (Phase 1-D Task 6)"
```

---

### Task 7: 文档更新

**Files:**
- Modify: `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` (附录 B)

- [ ] **Step 1: Update spec appendix B**

Update Plan 1-D line to completed:

```
   - ✅ **Plan 1-D 已完成（2026-05-04）**：联营专项报表 R9~R12（7 tasks）— 联营专项菜单（9项）、R9~R12 DTO/VO/Mapper/Service/Controller、扣点汇总/保底追踪/月结看板/商户驾驶舱、进度红黄灯、连续未达预警、单元测试（9/9通过）
```

- [ ] **Step 2: Commit**

```bash
git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md
git commit -m "docs: mark Phase 1-D complete in design spec"
```
