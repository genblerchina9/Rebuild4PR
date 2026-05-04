# Phase 1-C: 通用销售报表 R1~R8 + 报表基础设施 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 基于 `sales_summary_daily` 快照表实现 R1~R8 共 8 张通用销售报表的后端 API，含含税/去税口径切换、导出审计

**Architecture:** 新建 `SalesAnalysisMapper` + `SalesAnalysisService` + `SalesAnalysisController` 独立于现有 `ReportController`（已有 79 个端点不宜继续膨胀）。所有报表查询 `sales_summary_daily` 表，含税/去税切换通过 `sys_user_preference` 表的 `REPORT_TAX_MODE` 键实现，导出审计写入新建 `report_export_log` 表。

**Tech Stack:** Spring Boot 2.x / MyBatis-Plus / Java 8 / MySQL

---

## File Structure

| File | Responsibility |
|------|---------------|
| `database/sql/166_report_sales_menus.sql` | 报表中心→销售面板 菜单+权限 |
| `database/sql/167_report_export_log.sql` | 导出审计表 DDL |
| `backend/.../dto/SalesReportQueryDTO.java` | 通用报表查询 DTO |
| `backend/.../vo/SalesDailyReportVO.java` | R1 日报 + R2 月报 VO |
| `backend/.../vo/SalesRankingVO.java` | R4 排行 VO |
| `backend/.../vo/SalesStructureVO.java` | R5 楼层类目结构 VO |
| `backend/.../vo/SalesCustomerVO.java` | R6 客单分析 VO |
| `backend/.../vo/SalesReturnVO.java` | R7 退货分析 VO |
| `backend/.../vo/SalesTrendVO.java` | R8 趋势 VO |
| `backend/.../entity/ReportExportLog.java` | 导出审计实体 |
| `backend/.../mapper/ReportExportLogMapper.java` | 导出审计 Mapper |
| `backend/.../mapper/SalesAnalysisMapper.java` | R1~R8 报表 Mapper 接口 |
| `backend/.../resources/mapper/SalesAnalysisMapper.xml` | R1~R8 SQL |
| `backend/.../service/ISalesAnalysisService.java` | Service 接口 |
| `backend/.../service/impl/SalesAnalysisServiceImpl.java` | Service 实现 |
| `backend/.../controller/SalesAnalysisController.java` | REST 控制器 |
| `backend/.../report/SalesAnalysisServiceTest.java` | 单元测试 |

---

## Existing Code References

| 类 | 路径 | 用途 |
|---|------|------|
| `SalesSummaryDaily` | `com.mallmanagesystem.entity.SalesSummaryDaily` | 快照实体，字段：orgId/storeId/deptId/saleDate/businessMode/partnerId/brandId/categoryId/floorId/shopId/skuId + salesGross/Net/Tax + returnGross/Net/Tax + costGross/Net/Tax + commissionRate/Amount + grossProfitGross/Net + orderCount/customerCount/unitPerCustomer |
| `SalesSummaryDailyMapper` | `com.mallmanagesystem.mapper.SalesSummaryDailyMapper` | 已有 deleteBySaleDate + aggregateAndInsert |
| `SysUserPreference` | `com.mallmanagesystem.entity.SysUserPreference` | 偏好表，prefKey=`REPORT_TAX_MODE`，值 GROSS/NET |
| `SysUserPreferenceMapper` | `com.mallmanagesystem.mapper.SysUserPreferenceMapper` | BaseMapper<SysUserPreference> |
| 报表中心菜单 id=60 | `sys_menu` | 顶级目录，已有子目录：资产报表6010/经营报表6020/财务报表6030/运营报表6040 |
| `ReportMapper` | `com.mallmanagesystem.mapper.ReportMapper` | 现有92个SQL，不再扩展，另建 SalesAnalysisMapper |
| `Result<T>` | `com.mallmanagesystem.common.Result` | Result.success(data) / Result.error(msg) |
| `PageResult<T>` | `com.mallmanagesystem.common.PageResult` | PageResult.of(records, total, size, current) |
| `SecurityUtils` | `com.mallmanagesystem.util.SecurityUtils` | getCurrentUsername() / getCurrentUserId() |

**关键约束**：
- Java 8：禁止 `List.of()`、`Map.of()`、`var`、records、text blocks、switch expressions
- 物理删除：新表不使用 `@TableLogic` + `deleted` 字段
- sys_menu：visible=1 显示，status=1 启用，C=菜单，F=按钮
- `sales_summary_daily` 表的 `sale_date` 是 `DATE` 类型
- 现有报表使用 `merchant_id` 字段名，新报表统一用 `partner_id`（与 spec 对齐）

---

### Task 1: DDL — 报表中心→销售面板 菜单+权限

**Files:**
- Create: `database/sql/166_report_sales_menus.sql`

**Context:** 报表中心 (id=60) 已存在。创建销售面板目录 + R1~R8 菜单 + 导出按钮。

- [ ] **Step 1: Write the DDL**

```sql
-- =============================================================
-- Phase 1-C · Task 1
-- 报表中心 → 销售面板菜单 + R1~R8 权限
-- 报表中心 id=60
-- =============================================================

-- 销售面板目录（M型）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000001, '销售面板', 60, 10, 'sales-panel', NULL, 'M', 1, 1, NULL, 'BarChart3', 0, NOW());

-- R1 销售日报
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000011, '销售日报', 2047660000000000001, 1, 'r1-daily', 'report/sales/R1Daily', 'C', 1, 1, 'report:r1', 'CalendarDays', 0, NOW());

-- R2 销售月报
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000012, '销售月报', 2047660000000000001, 2, 'r2-monthly', 'report/sales/R2Monthly', 'C', 1, 1, 'report:r2', 'CalendarRange', 0, NOW());

-- R3 销售明细
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000013, '销售明细', 2047660000000000001, 3, 'r3-detail', 'report/sales/R3Detail', 'C', 1, 1, 'report:r3', 'FileSearch', 0, NOW());

-- R4 销售排行
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000014, '销售排行', 2047660000000000001, 4, 'r4-ranking', 'report/sales/R4Ranking', 'C', 1, 1, 'report:r4', 'Trophy', 0, NOW());

-- R5 销售结构
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000015, '销售结构', 2047660000000000001, 5, 'r5-structure', 'report/sales/R5Structure', 'C', 1, 1, 'report:r5', 'PieChart', 0, NOW());

-- R6 客单分析
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000016, '客单分析', 2047660000000000001, 6, 'r6-customer', 'report/sales/R6Customer', 'C', 1, 1, 'report:r6', 'Users', 0, NOW());

-- R7 退货分析
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000017, '退货分析', 2047660000000000001, 7, 'r7-return', 'report/sales/R7Return', 'C', 1, 1, 'report:r7', 'Undo2', 0, NOW());

-- R8 销售趋势
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000018, '销售趋势', 2047660000000000001, 8, 'r8-trend', 'report/sales/R8Trend', 'C', 1, 1, 'report:r8', 'TrendingUp', 0, NOW());

-- 导出按钮（F型，放在各报表下）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000031, '导出R1', 2047660000000000011, 1, '', '', 'F', 1, 1, 'report:r1:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000032, '导出R2', 2047660000000000012, 1, '', '', 'F', 1, 1, 'report:r2:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000033, '导出R3', 2047660000000000013, 1, '', '', 'F', 1, 1, 'report:r3:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000034, '导出R4', 2047660000000000014, 1, '', '', 'F', 1, 1, 'report:r4:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000035, '导出R5', 2047660000000000015, 1, '', '', 'F', 1, 1, 'report:r5:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000036, '导出R6', 2047660000000000016, 1, '', '', 'F', 1, 1, 'report:r6:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000037, '导出R7', 2047660000000000017, 1, '', '', 'F', 1, 1, 'report:r7:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000038, '导出R8', 2047660000000000018, 1, '', '', 'F', 1, 1, 'report:r8:export', NULL, 0, NOW());
```

- [ ] **Step 2: Execute DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/166_report_sales_menus.sql`
Expected: 17 rows inserted (1 directory + 8 menus + 8 export buttons)

- [ ] **Step 3: Commit**

```bash
git add database/sql/166_report_sales_menus.sql
git commit -m "feat(menu): add sales report R1-R8 menus and permissions (Phase 1-C Task 1)"
```

---

### Task 2: DDL — report_export_log 表 + Entity/Mapper

**Files:**
- Create: `database/sql/167_report_export_log.sql`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/ReportExportLog.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/ReportExportLogMapper.java`

- [ ] **Step 1: Write DDL**

```sql
-- =============================================================
-- Phase 1-C · Task 2
-- 报表导出审计日志表
-- =============================================================

CREATE TABLE IF NOT EXISTS report_export_log (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    report_id VARCHAR(20) NOT NULL COMMENT '报表编号：R1~R23',
    filter_json TEXT COMMENT '筛选条件JSON',
    export_format VARCHAR(10) NOT NULL DEFAULT 'XLSX' COMMENT '导出格式：XLSX/CSV/PDF',
    row_count INT DEFAULT 0 COMMENT '导出数据行数',
    exported_by VARCHAR(64) NOT NULL COMMENT '导出人',
    exported_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '导出时间',
    client_ip VARCHAR(50) DEFAULT NULL COMMENT '客户端IP',
    PRIMARY KEY (id),
    INDEX idx_report (report_id),
    INDEX idx_exported_by (exported_by),
    INDEX idx_exported_time (exported_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报表导出审计日志';
```

- [ ] **Step 2: Execute DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/167_report_export_log.sql`

- [ ] **Step 3: Create ReportExportLog entity**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("report_export_log")
public class ReportExportLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("report_id")
    private String reportId;

    @TableField("filter_json")
    private String filterJson;

    @TableField("export_format")
    private String exportFormat;

    @TableField("row_count")
    private Integer rowCount;

    @TableField("exported_by")
    private String exportedBy;

    @TableField("exported_time")
    private LocalDateTime exportedTime;

    @TableField("client_ip")
    private String clientIp;
}
```

- [ ] **Step 4: Create ReportExportLogMapper**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.ReportExportLog;

public interface ReportExportLogMapper extends BaseMapper<ReportExportLog> {
}
```

- [ ] **Step 5: Commit**

```bash
git add database/sql/167_report_export_log.sql backend/src/main/java/com/mallmanagesystem/entity/ReportExportLog.java backend/src/main/java/com/mallmanagesystem/mapper/ReportExportLogMapper.java
git commit -m "feat(report): add report_export_log table and entity (Phase 1-C Task 2)"
```

---

### Task 3: DTO/VO — 通用查询 + 6个报表VO

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/dto/SalesReportQueryDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SalesDailyReportVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SalesRankingVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SalesStructureVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SalesCustomerVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SalesReturnVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/SalesTrendVO.java`

- [ ] **Step 1: Create SalesReportQueryDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class SalesReportQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;

    /** 开始日期 yyyy-MM-dd */
    private String startDate;
    /** 结束日期 yyyy-MM-dd */
    private String endDate;

    /** 业务模式：JOINT/SELF_OP/null(全部) */
    private String businessMode;

    /** 口径：GROSS-含税/NET-去税（null时读用户偏好，默认GROSS） */
    private String taxMode;

    private Long orgId;
    private Long storeId;
    private Long deptId;
    private Long floorId;
    private Long shopId;
    private Long partnerId;
    private Long brandId;
    private Long categoryId;

    /** R3专用：自定义维度逗号分隔（saleDate,partnerId,brandId等） */
    private String dimensions;

    /** R4专用：排序字段 */
    private String sortBy;
    /** R4专用：排序方向 ASC/DESC */
    private String sortDir;
    /** R4专用：TOP N */
    private Integer topN;
}
```

- [ ] **Step 2: Create SalesDailyReportVO (R1+R2 共用)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesDailyReportVO {

    private String period;
    private String businessMode;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Long floorId;
    private String floorName;
    private Long deptId;
    private String deptName;
    private Long shopId;

    private BigDecimal salesAmount;
    private BigDecimal salesTax;
    private BigDecimal returnAmount;
    private BigDecimal returnTax;
    private BigDecimal netSalesAmount;
    private BigDecimal netQty;
    private Integer orderCount;
    private BigDecimal avgUnitPrice;
    private BigDecimal commissionAmount;
    private BigDecimal grossProfit;
    private BigDecimal grossProfitMargin;

    /** R2 专用：同比/环比 */
    private BigDecimal yoyAmount;
    private BigDecimal yoyRate;
    private BigDecimal momAmount;
    private BigDecimal momRate;
}
```

- [ ] **Step 3: Create SalesRankingVO (R4)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesRankingVO {

    private Integer rank;
    private String dimensionType;
    private Long dimensionId;
    private String dimensionName;
    private BigDecimal salesAmount;
    private BigDecimal netSalesAmount;
    private BigDecimal salesQty;
    private BigDecimal avgUnitPrice;
    private BigDecimal grossProfit;
    private BigDecimal grossProfitMargin;
    private BigDecimal contribution;
    private BigDecimal yoyRate;
    private BigDecimal sqmEfficiency;
    private BigDecimal area;
}
```

- [ ] **Step 4: Create SalesStructureVO (R5)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesStructureVO {

    private Long floorId;
    private String floorName;
    private Long categoryId;
    private String categoryName;
    private BigDecimal salesAmount;
    private BigDecimal salesProportion;
    private BigDecimal sqmEfficiency;
    private Integer merchantCount;
    private BigDecimal yoyRate;
}
```

- [ ] **Step 5: Create SalesCustomerVO (R6)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesCustomerVO {

    private String period;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Integer orderCount;
    private BigDecimal avgUnitPrice;
    private BigDecimal unitPerCustomer;
    private BigDecimal salesAmount;
    private BigDecimal netQty;
}
```

- [ ] **Step 6: Create SalesReturnVO (R7)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesReturnVO {

    private String period;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Long skuId;
    private String productName;
    private BigDecimal returnQty;
    private BigDecimal returnAmount;
    private BigDecimal returnTax;
    private BigDecimal salesAmount;
    private BigDecimal returnRate;
    private String returnReason;
}
```

- [ ] **Step 7: Create SalesTrendVO (R8)**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesTrendVO {

    private String period;
    private BigDecimal salesAmount;
    private BigDecimal returnAmount;
    private BigDecimal netSalesAmount;
    private BigDecimal grossProfit;
    private Integer orderCount;
    private BigDecimal prevSalesAmount;
    private BigDecimal yoyRate;
    private BigDecimal momRate;
    private BigDecimal ytdAmount;
}
```

- [ ] **Step 8: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/dto/SalesReportQueryDTO.java backend/src/main/java/com/mallmanagesystem/vo/SalesDailyReportVO.java backend/src/main/java/com/mallmanagesystem/vo/SalesRankingVO.java backend/src/main/java/com/mallmanagesystem/vo/SalesStructureVO.java backend/src/main/java/com/mallmanagesystem/vo/SalesCustomerVO.java backend/src/main/java/com/mallmanagesystem/vo/SalesReturnVO.java backend/src/main/java/com/mallmanagesystem/vo/SalesTrendVO.java
git commit -m "feat(report): add sales report query DTO and R1-R8 VOs (Phase 1-C Task 3)"
```

---

### Task 4: Mapper — SalesAnalysisMapper (R1~R8 SQL)

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/SalesAnalysisMapper.java`
- Create: `backend/src/main/resources/mapper/SalesAnalysisMapper.xml`

**Context:** 所有查询基于 `sales_summary_daily` 表。SQL 中用 `GROSS/NET` 参数控制返回含税还是去税金额。`commonWhere` 是共用的 WHERE 片段。

- [ ] **Step 1: Create SalesAnalysisMapper interface**

```java
package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface SalesAnalysisMapper {

    List<SalesDailyReportVO> selectR1Daily(@Param("p") Map<String, Object> params);

    List<SalesDailyReportVO> selectR2Monthly(@Param("p") Map<String, Object> params);

    List<Map<String, Object>> selectR3Detail(@Param("p") Map<String, Object> params);

    List<SalesRankingVO> selectR4Ranking(@Param("p") Map<String, Object> params);

    List<SalesStructureVO> selectR5Structure(@Param("p") Map<String, Object> params);

    List<SalesCustomerVO> selectR6Customer(@Param("p") Map<String, Object> params);

    List<SalesReturnVO> selectR7Return(@Param("p") Map<String, Object> params);

    List<SalesTrendVO> selectR8Trend(@Param("p") Map<String, Object> params);

    /** R2 同比：查去年同期的汇总 */
    BigDecimal selectR2YoyAmount(@Param("p") Map<String, Object> params);

    /** R2 环比：查上月的汇总 */
    BigDecimal selectR2MomAmount(@Param("p") Map<String, Object> params);

    /** R4 排行贡献度：查总销售额 */
    BigDecimal selectR4TotalSales(@Param("p") Map<String, Object> params);
}
```

- [ ] **Step 2: Create SalesAnalysisMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.SalesAnalysisMapper">

    <!-- 公共 WHERE 片段 -->
    <sql id="commonWhere">
        WHERE sd.sale_date BETWEEN #{p.startDate} AND #{p.endDate}
            <if test="p.orgId != null">AND sd.org_id = #{p.orgId}</if>
            <if test="p.storeId != null">AND sd.store_id = #{p.storeId}</if>
            <if test="p.deptId != null">AND sd.dept_id = #{p.deptId}</if>
            <if test="p.floorId != null">AND sd.floor_id = #{p.floorId}</if>
            <if test="p.shopId != null">AND sd.shop_id = #{p.shopId}</if>
            <if test="p.partnerId != null">AND sd.partner_id = #{p.partnerId}</if>
            <if test="p.brandId != null">AND sd.brand_id = #{p.brandId}</if>
            <if test="p.categoryId != null">AND sd.category_id = #{p.categoryId}</if>
            <if test="p.businessMode != null and p.businessMode != ''">AND sd.business_mode = #{p.businessMode}</if>
    </sql>

    <!-- 含税/去税金额列：taxMode=GROSS 用 gross，否则用 net -->
    <sql id="salesCol">CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net), 0) ELSE IFNULL(SUM(sd.sales_gross), 0) END</sql>
    <sql id="salesTaxCol">IFNULL(SUM(sd.sales_tax), 0)</sql>
    <sql id="returnCol">CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.return_net), 0) ELSE IFNULL(SUM(sd.return_gross), 0) END</sql>
    <sql id="returnTaxCol">IFNULL(SUM(sd.return_tax), 0)</sql>
    <sql id="netQtyCol">IFNULL(SUM(sd.net_qty), 0)</sql>
    <sql id="orderCountCol">IFNULL(SUM(sd.order_count), 0)</sql>
    <sql id="commissionCol">IFNULL(SUM(sd.commission_amount), 0)</sql>
    <sql id="grossProfitCol">CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.gross_profit_net), 0) ELSE IFNULL(SUM(sd.gross_profit_gross), 0) END</sql>

    <!-- R1 销售日报 -->
    <select id="selectR1Daily" resultType="com.mallmanagesystem.vo.SalesDailyReportVO">
        SELECT
            DATE_FORMAT(sd.sale_date, '%Y-%m-%d') AS period,
            sd.business_mode AS businessMode,
            sd.partner_id AS partnerId,
            sd.brand_id AS brandId,
            sd.floor_id AS floorId,
            sd.dept_id AS deptId,
            sd.shop_id AS shopId,
            <include refid="salesCol"/> AS salesAmount,
            <include refid="salesTaxCol"/> AS salesTax,
            <include refid="returnCol"/> AS returnAmount,
            <include refid="returnTaxCol"/> AS returnTax,
            (<include refid="salesCol"/> - <include refid="returnCol"/>) AS netSalesAmount,
            <include refid="netQtyCol"/> AS netQty,
            <include refid="orderCountCol"/> AS orderCount,
            CASE WHEN <include refid="orderCountCol"/> > 0
                THEN (<include refid="salesCol"/> - <include refid="returnCol"/>) / <include refid="orderCountCol"/>
                ELSE 0 END AS avgUnitPrice,
            <include refid="commissionCol"/> AS commissionAmount,
            <include refid="grossProfitCol"/> AS grossProfit,
            CASE WHEN (<include refid="salesCol"/> - <include refid="returnCol"/>) > 0
                THEN <include refid="grossProfitCol"/> / (<include refid="salesCol"/> - <include refid="returnCol"/>) * 100
                ELSE 0 END AS grossProfitMargin
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
        GROUP BY sd.sale_date, sd.business_mode, sd.partner_id, sd.brand_id, sd.floor_id, sd.dept_id, sd.shop_id
        ORDER BY sd.sale_date DESC
    </select>

    <!-- R2 销售月报 -->
    <select id="selectR2Monthly" resultType="com.mallmanagesystem.vo.SalesDailyReportVO">
        SELECT
            DATE_FORMAT(sd.sale_date, '%Y-%m') AS period,
            sd.business_mode AS businessMode,
            sd.partner_id AS partnerId,
            sd.brand_id AS brandId,
            sd.dept_id AS deptId,
            <include refid="salesCol"/> AS salesAmount,
            <include refid="salesTaxCol"/> AS salesTax,
            <include refid="returnCol"/> AS returnAmount,
            <include refid="returnTaxCol"/> AS returnTax,
            (<include refid="salesCol"/> - <include refid="returnCol"/>) AS netSalesAmount,
            <include refid="netQtyCol"/> AS netQty,
            <include refid="orderCountCol"/> AS orderCount,
            CASE WHEN <include refid="orderCountCol"/> > 0
                THEN (<include refid="salesCol"/> - <include refid="returnCol"/>) / <include refid="orderCountCol"/>
                ELSE 0 END AS avgUnitPrice,
            <include refid="commissionCol"/> AS commissionAmount,
            <include refid="grossProfitCol"/> AS grossProfit,
            CASE WHEN (<include refid="salesCol"/> - <include refid="returnCol"/>) > 0
                THEN <include refid="grossProfitCol"/> / (<include refid="salesCol"/> - <include refid="returnCol"/>) * 100
                ELSE 0 END AS grossProfitMargin
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
        GROUP BY DATE_FORMAT(sd.sale_date, '%Y-%m'), sd.business_mode, sd.partner_id, sd.brand_id, sd.dept_id
        ORDER BY period DESC
    </select>

    <!-- R2 同比 -->
    <select id="selectR2YoyAmount" resultType="java.math.BigDecimal">
        SELECT CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net - sd.return_net), 0)
                    ELSE IFNULL(SUM(sd.sales_gross - sd.return_gross), 0) END
        FROM sales_summary_daily sd
        WHERE sd.sale_date BETWEEN #{p.yoyStart} AND #{p.yoyEnd}
            <if test="p.orgId != null">AND sd.org_id = #{p.orgId}</if>
            <if test="p.storeId != null">AND sd.store_id = #{p.storeId}</if>
            <if test="p.deptId != null">AND sd.dept_id = #{p.deptId}</if>
            <if test="p.partnerId != null">AND sd.partner_id = #{p.partnerId}</if>
            <if test="p.brandId != null">AND sd.brand_id = #{p.brandId}</if>
            <if test="p.businessMode != null and p.businessMode != ''">AND sd.business_mode = #{p.businessMode}</if>
    </select>

    <!-- R2 环比 -->
    <select id="selectR2MomAmount" resultType="java.math.BigDecimal">
        SELECT CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net - sd.return_net), 0)
                    ELSE IFNULL(SUM(sd.sales_gross - sd.return_gross), 0) END
        FROM sales_summary_daily sd
        WHERE sd.sale_date BETWEEN #{p.momStart} AND #{p.momEnd}
            <if test="p.orgId != null">AND sd.org_id = #{p.orgId}</if>
            <if test="p.storeId != null">AND sd.store_id = #{p.storeId}</if>
            <if test="p.deptId != null">AND sd.dept_id = #{p.deptId}</if>
            <if test="p.partnerId != null">AND sd.partner_id = #{p.partnerId}</if>
            <if test="p.brandId != null">AND sd.brand_id = #{p.brandId}</if>
            <if test="p.businessMode != null and p.businessMode != ''">AND sd.business_mode = #{p.businessMode}</if>
    </select>

    <!-- R3 销售明细（动态维度） -->
    <select id="selectR3Detail" resultType="java.util.HashMap">
        SELECT
            <if test="p.dimensions != null and p.dimensions.contains('saleDate')">sd.sale_date AS sale_date,</if>
            <if test="p.dimensions != null and p.dimensions.contains('businessMode')">sd.business_mode AS business_mode,</if>
            <if test="p.dimensions != null and p.dimensions.contains('partnerId')">sd.partner_id AS partner_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('brandId')">sd.brand_id AS brand_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('categoryId')">sd.category_id AS category_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('floorId')">sd.floor_id AS floor_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('shopId')">sd.shop_id AS shop_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('deptId')">sd.dept_id AS dept_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('skuId')">sd.sku_id AS sku_id,</if>
            <include refid="salesCol"/> AS sales_amount,
            <include refid="salesTaxCol"/> AS sales_tax,
            <include refid="returnCol"/> AS return_amount,
            <include refid="returnTaxCol"/> AS return_tax,
            (<include refid="salesCol"/> - <include refid="returnCol"/>) AS net_sales_amount,
            <include refid="netQtyCol"/> AS net_qty,
            <include refid="orderCountCol"/> AS order_count,
            <include refid="grossProfitCol"/> AS gross_profit
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
        GROUP BY
            <if test="p.dimensions != null and p.dimensions.contains('saleDate')">sd.sale_date,</if>
            <if test="p.dimensions != null and p.dimensions.contains('businessMode')">sd.business_mode,</if>
            <if test="p.dimensions != null and p.dimensions.contains('partnerId')">sd.partner_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('brandId')">sd.brand_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('categoryId')">sd.category_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('floorId')">sd.floor_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('shopId')">sd.shop_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('deptId')">sd.dept_id,</if>
            <if test="p.dimensions != null and p.dimensions.contains('skuId')">sd.sku_id,</if>
            sd.id
        ORDER BY sales_amount DESC
    </select>

    <!-- R4 销售排行 -->
    <select id="selectR4Ranking" resultType="com.mallmanagesystem.vo.SalesRankingVO">
        SELECT
            #{p.dimensionType} AS dimensionType,
            <choose>
                <when test="p.dimensionType == 'partner'">sd.partner_id</when>
                <when test="p.dimensionType == 'brand'">sd.brand_id</when>
                <when test="p.dimensionType == 'floor'">sd.floor_id</when>
                <when test="p.dimensionType == 'sku'">sd.sku_id</when>
                <otherwise>sd.dept_id</otherwise>
            </choose> AS dimensionId,
            <include refid="salesCol"/> AS salesAmount,
            (<include refid="salesCol"/> - <include refid="returnCol"/>) AS netSalesAmount,
            <include refid="netQtyCol"/> AS salesQty,
            CASE WHEN <include refid="orderCountCol"/> > 0
                THEN (<include refid="salesCol"/> - <include refid="returnCol"/>) / <include refid="orderCountCol"/>
                ELSE 0 END AS avgUnitPrice,
            <include refid="grossProfitCol"/> AS grossProfit,
            CASE WHEN (<include refid="salesCol"/> - <include refid="returnCol"/>) > 0
                THEN <include refid="grossProfitCol"/> / (<include refid="salesCol"/> - <include refid="returnCol"/>) * 100
                ELSE 0 END AS grossProfitMargin
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
        GROUP BY
            <choose>
                <when test="p.dimensionType == 'partner'">sd.partner_id</when>
                <when test="p.dimensionType == 'brand'">sd.brand_id</when>
                <when test="p.dimensionType == 'floor'">sd.floor_id</when>
                <when test="p.dimensionType == 'sku'">sd.sku_id</when>
                <otherwise>sd.dept_id</otherwise>
            </choose>
        ORDER BY
            <choose>
                <when test="p.sortBy == 'qty'">salesQty</when>
                <when test="p.sortBy == 'profit'">grossProfit</when>
                <otherwise>salesAmount</otherwise>
            </choose>
            <choose><when test="p.sortDir == 'ASC'">ASC</when><otherwise>DESC</otherwise></choose>
        LIMIT #{p.topN}
    </select>

    <!-- R4 总销售额（计算贡献度） -->
    <select id="selectR4TotalSales" resultType="java.math.BigDecimal">
        SELECT CASE WHEN #{p.taxMode} = 'NET' THEN IFNULL(SUM(sd.sales_net - sd.return_net), 0)
                    ELSE IFNULL(SUM(sd.sales_gross - sd.return_gross), 0) END
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
    </select>

    <!-- R5 楼层/类目销售结构 -->
    <select id="selectR5Structure" resultType="com.mallmanagesystem.vo.SalesStructureVO">
        SELECT
            sd.floor_id AS floorId,
            sd.category_id AS categoryId,
            <include refid="salesCol"/> AS salesAmount,
            <include refid="orderCountCol"/> AS merchantCount
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
        GROUP BY sd.floor_id, sd.category_id
        ORDER BY salesAmount DESC
    </select>

    <!-- R6 客单价/连带率 -->
    <select id="selectR6Customer" resultType="com.mallmanagesystem.vo.SalesCustomerVO">
        SELECT
            DATE_FORMAT(sd.sale_date, '%Y-%m-%d') AS period,
            sd.partner_id AS partnerId,
            sd.brand_id AS brandId,
            <include refid="orderCountCol"/> AS orderCount,
            CASE WHEN <include refid="orderCountCol"/> > 0
                THEN (<include refid="salesCol"/> - <include refid="returnCol"/>) / <include refid="orderCountCol"/>
                ELSE 0 END AS avgUnitPrice,
            CASE WHEN <include refid="orderCountCol"/> > 0
                THEN <include refid="netQtyCol"/> / <include refid="orderCountCol"/>
                ELSE 0 END AS unitPerCustomer,
            (<include refid="salesCol"/> - <include refid="returnCol"/>) AS salesAmount,
            <include refid="netQtyCol"/> AS netQty
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
        GROUP BY sd.sale_date, sd.partner_id, sd.brand_id
        ORDER BY sd.sale_date DESC
    </select>

    <!-- R7 退货分析 -->
    <select id="selectR7Return" resultType="com.mallmanagesystem.vo.SalesReturnVO">
        SELECT
            DATE_FORMAT(sd.sale_date, '%Y-%m-%d') AS period,
            sd.partner_id AS partnerId,
            sd.brand_id AS brandId,
            sd.sku_id AS skuId,
            <include refid="returnCol"/> AS returnAmount,
            <include refid="returnTaxCol"/> AS returnTax,
            <include refid="returnQty"/> AS returnQty,
            <include refid="salesCol"/> AS salesAmount,
            CASE WHEN <include refid="salesCol"/> > 0
                THEN <include refid="returnCol"/> / <include refid="salesCol"/> * 100
                ELSE 0 END AS returnRate
        FROM sales_summary_daily sd
        WHERE sd.return_qty > 0
            AND sd.sale_date BETWEEN #{p.startDate} AND #{p.endDate}
            <if test="p.orgId != null">AND sd.org_id = #{p.orgId}</if>
            <if test="p.storeId != null">AND sd.store_id = #{p.storeId}</if>
            <if test="p.partnerId != null">AND sd.partner_id = #{p.partnerId}</if>
            <if test="p.brandId != null">AND sd.brand_id = #{p.brandId}</if>
            <if test="p.businessMode != null and p.businessMode != ''">AND sd.business_mode = #{p.businessMode}</if>
        GROUP BY sd.sale_date, sd.partner_id, sd.brand_id, sd.sku_id
        ORDER BY returnAmount DESC
    </select>

    <!-- R8 销售趋势 -->
    <select id="selectR8Trend" resultType="com.mallmanagesystem.vo.SalesTrendVO">
        SELECT
            DATE_FORMAT(sd.sale_date, '%Y-%m-%d') AS period,
            <include refid="salesCol"/> AS salesAmount,
            <include refid="returnCol"/> AS returnAmount,
            (<include refid="salesCol"/> - <include refid="returnCol"/>) AS netSalesAmount,
            <include refid="grossProfitCol"/> AS grossProfit,
            <include refid="orderCountCol"/> AS orderCount
        FROM sales_summary_daily sd
        <include refid="commonWhere"/>
        GROUP BY sd.sale_date
        ORDER BY sd.sale_date ASC
    </select>

</mapper>
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/mapper/SalesAnalysisMapper.java backend/src/main/resources/mapper/SalesAnalysisMapper.xml
git commit -m "feat(report): add SalesAnalysisMapper with R1-R8 SQL (Phase 1-C Task 4)"
```

---

### Task 5: Service — ISalesAnalysisService + Impl

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/ISalesAnalysisService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/SalesAnalysisServiceImpl.java`

**Context:**
- `SysUserPreferenceMapper` at `com.mallmanagesystem.mapper.SysUserPreferenceMapper` — 读取 `REPORT_TAX_MODE` 偏好
- `SecurityUtils.getCurrentUserId()` / `getCurrentUsername()`
- `ReportExportLogMapper` for audit logging
- Java 8: `new HashMap<>()`, `Collections.emptyList()`, not `Map.of()`

**含税/去税逻辑：** 如果 query.taxMode 为空 → 查 sys_user_preference WHERE user_id=当前用户 AND pref_key='REPORT_TAX_MODE' → 默认 GROSS

**R2 同比/环比逻辑：** 取当前月数据的去年同期（yoyStart/yoyEnd）和上月（momStart/momEnd），单独查询后填充到 VO。

**R4 贡献度逻辑：** 查询总销售额，每条记录的 salesAmount/totalSales * 100。

- [ ] **Step 1: Create ISalesAnalysisService interface**

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.vo.*;

import java.util.List;
import java.util.Map;

public interface ISalesAnalysisService {

    Result<PageResult<SalesDailyReportVO>> r1Daily(SalesReportQueryDTO dto);

    Result<PageResult<SalesDailyReportVO>> r2Monthly(SalesReportQueryDTO dto);

    Result<PageResult<Map<String, Object>>> r3Detail(SalesReportQueryDTO dto);

    Result<PageResult<SalesRankingVO>> r4Ranking(SalesReportQueryDTO dto);

    Result<PageResult<SalesStructureVO>> r5Structure(SalesReportQueryDTO dto);

    Result<PageResult<SalesCustomerVO>> r6Customer(SalesReportQueryDTO dto);

    Result<PageResult<SalesReturnVO>> r7Return(SalesReportQueryDTO dto);

    Result<PageResult<SalesTrendVO>> r8Trend(SalesReportQueryDTO dto);

    Result<String> getTaxMode();

    Result<Void> setTaxMode(String taxMode);
}
```

- [ ] **Step 2: Create SalesAnalysisServiceImpl**

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.entity.ReportExportLog;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.mapper.ReportExportLogMapper;
import com.mallmanagesystem.mapper.SalesAnalysisMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.ISalesAnalysisService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesAnalysisServiceImpl implements ISalesAnalysisService {

    private final SalesAnalysisMapper salesAnalysisMapper;
    private final SysUserPreferenceMapper preferenceMapper;
    private final ReportExportLogMapper exportLogMapper;

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public Result<PageResult<SalesDailyReportVO>> r1Daily(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesDailyReportVO> list = salesAnalysisMapper.selectR1Daily(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesDailyReportVO>> r2Monthly(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesDailyReportVO> list = salesAnalysisMapper.selectR2Monthly(params);

        // 填充同比/环比
        for (SalesDailyReportVO vo : list) {
            fillYoyMom(vo, params);
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<Map<String, Object>>> r3Detail(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<Map<String, Object>> list = salesAnalysisMapper.selectR3Detail(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesRankingVO>> r4Ranking(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        if (dto.getTopN() == null || dto.getTopN() <= 0) {
            dto.setTopN(20);
        }
        if (dto.getSortDir() == null) {
            dto.setSortDir("DESC");
        }
        params.put("dimensionType", dto.getDimensions() != null ? dto.getDimensions() : "partner");
        params.put("sortBy", dto.getSortBy() != null ? dto.getSortBy() : "sales");
        params.put("sortDir", dto.getSortDir());
        params.put("topN", dto.getTopN());

        List<SalesRankingVO> list = salesAnalysisMapper.selectR4Ranking(params);

        // 计算贡献度
        BigDecimal totalSales = salesAnalysisMapper.selectR4TotalSales(params);
        int rank = 1;
        for (SalesRankingVO vo : list) {
            vo.setRank(rank++);
            if (totalSales != null && totalSales.compareTo(BigDecimal.ZERO) > 0 && vo.getSalesAmount() != null) {
                vo.setContribution(vo.getSalesAmount().divide(totalSales, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesStructureVO>> r5Structure(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesStructureVO> list = salesAnalysisMapper.selectR5Structure(params);

        // 计算占比
        BigDecimal total = BigDecimal.ZERO;
        for (SalesStructureVO vo : list) {
            if (vo.getSalesAmount() != null) {
                total = total.add(vo.getSalesAmount());
            }
        }
        for (SalesStructureVO vo : list) {
            if (total.compareTo(BigDecimal.ZERO) > 0 && vo.getSalesAmount() != null) {
                vo.setSalesProportion(vo.getSalesAmount().divide(total, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesCustomerVO>> r6Customer(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesCustomerVO> list = salesAnalysisMapper.selectR6Customer(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesReturnVO>> r7Return(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesReturnVO> list = salesAnalysisMapper.selectR7Return(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesTrendVO>> r8Trend(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesTrendVO> list = salesAnalysisMapper.selectR8Trend(params);

        // 简单同比：取去年同期 total 对比
        if (!list.isEmpty() && dto.getStartDate() != null && dto.getEndDate() != null) {
            LocalDate start = LocalDate.parse(dto.getStartDate(), DF);
            LocalDate end = LocalDate.parse(dto.getEndDate(), DF);
            long days = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;

            Map<String, Object> prevParams = buildParams(dto);
            prevParams.put("startDate", start.minusYears(1).format(DF));
            prevParams.put("endDate", end.minusYears(1).format(DF));
            List<SalesTrendVO> prevList = salesAnalysisMapper.selectR8Trend(prevParams);

            BigDecimal prevTotal = BigDecimal.ZERO;
            for (SalesTrendVO pv : prevList) {
                prevTotal = prevTotal.add(pv.getNetSalesAmount() != null ? pv.getNetSalesAmount() : BigDecimal.ZERO);
            }
            BigDecimal currTotal = BigDecimal.ZERO;
            for (SalesTrendVO cv : list) {
                currTotal = currTotal.add(cv.getNetSalesAmount() != null ? cv.getNetSalesAmount() : BigDecimal.ZERO);
            }

            if (prevTotal.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal yoyRate = currTotal.subtract(prevTotal).divide(prevTotal, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
                for (SalesTrendVO vo : list) {
                    vo.setYoyRate(yoyRate);
                    vo.setPrevSalesAmount(prevTotal);
                }
            }

            // YTD
            Map<String, Object> ytdParams = buildParams(dto);
            ytdParams.put("startDate", start.withDayOfYear(1).format(DF));
            ytdParams.put("endDate", dto.getEndDate());
            List<SalesTrendVO> ytdList = salesAnalysisMapper.selectR8Trend(ytdParams);
            BigDecimal ytdTotal = BigDecimal.ZERO;
            for (SalesTrendVO yv : ytdList) {
                ytdTotal = ytdTotal.add(yv.getNetSalesAmount() != null ? yv.getNetSalesAmount() : BigDecimal.ZERO);
            }
            for (SalesTrendVO vo : list) {
                vo.setYtdAmount(ytdTotal);
            }
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<String> getTaxMode() {
        String taxMode = resolveTaxMode(null);
        return Result.success(taxMode);
    }

    @Override
    public Result<Void> setTaxMode(String taxMode) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<SysUserPreference> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserPreference::getUserId, userId)
                .eq(SysUserPreference::getPrefKey, "REPORT_TAX_MODE");
        SysUserPreference pref = preferenceMapper.selectOne(wrapper);

        if (pref == null) {
            pref = new SysUserPreference();
            pref.setUserId(userId);
            pref.setPrefKey("REPORT_TAX_MODE");
            pref.setPrefValue(taxMode);
            pref.setCreateBy(SecurityUtils.getCurrentUsername());
            preferenceMapper.insert(pref);
        } else {
            pref.setPrefValue(taxMode);
            pref.setUpdateBy(SecurityUtils.getCurrentUsername());
            preferenceMapper.updateById(pref);
        }

        return Result.success();
    }

    // ========== helpers ==========

    private Map<String, Object> buildParams(SalesReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startDate = dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now().minusMonths(1).format(DF);
        String endDate = dto.getEndDate() != null ? dto.getEndDate() : LocalDate.now().format(DF);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("businessMode", dto.getBusinessMode());
        params.put("taxMode", resolveTaxMode(dto.getTaxMode()));
        params.put("orgId", dto.getOrgId());
        params.put("storeId", dto.getStoreId());
        params.put("deptId", dto.getDeptId());
        params.put("floorId", dto.getFloorId());
        params.put("shopId", dto.getShopId());
        params.put("partnerId", dto.getPartnerId());
        params.put("brandId", dto.getBrandId());
        params.put("categoryId", dto.getCategoryId());
        params.put("dimensions", dto.getDimensions());
        return params;
    }

    private String resolveTaxMode(String requested) {
        if (requested != null && !requested.isEmpty()) {
            return requested;
        }
        try {
            Long userId = SecurityUtils.getCurrentUserId();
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

    private void fillYoyMom(SalesDailyReportVO vo, Map<String, Object> params) {
        try {
            String period = vo.getPeriod();
            if (period == null || period.length() < 7) return;

            int year = Integer.parseInt(period.substring(0, 4));
            int month = Integer.parseInt(period.substring(5, 7));
            LocalDate monthStart = LocalDate.of(year, month, 1);
            LocalDate monthEnd = monthStart.with(TemporalAdjusters.lastDayOfMonth());

            // 同比：去年同期
            Map<String, Object> yoyParams = new HashMap<>(params);
            yoyParams.put("startDate", monthStart.minusYears(1).format(DF));
            yoyParams.put("endDate", monthEnd.minusYears(1).format(DF));
            BigDecimal yoyAmount = salesAnalysisMapper.selectR2YoyAmount(yoyParams);
            vo.setYoyAmount(yoyAmount);
            if (yoyAmount != null && yoyAmount.compareTo(BigDecimal.ZERO) > 0 && vo.getNetSalesAmount() != null) {
                vo.setYoyRate(vo.getNetSalesAmount().subtract(yoyAmount).divide(yoyAmount, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }

            // 环比：上月
            Map<String, Object> momParams = new HashMap<>(params);
            LocalDate prevMonthStart = monthStart.minusMonths(1);
            LocalDate prevMonthEnd = prevMonthStart.with(TemporalAdjusters.lastDayOfMonth());
            momParams.put("startDate", prevMonthStart.format(DF));
            momParams.put("endDate", prevMonthEnd.format(DF));
            BigDecimal momAmount = salesAnalysisMapper.selectR2MomAmount(momParams);
            vo.setMomAmount(momAmount);
            if (momAmount != null && momAmount.compareTo(BigDecimal.ZERO) > 0 && vo.getNetSalesAmount() != null) {
                vo.setMomRate(vo.getNetSalesAmount().subtract(momAmount).divide(momAmount, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }
        } catch (Exception e) {
            log.debug("Failed to fill YoY/MoM for period={}", vo.getPeriod());
        }
    }

    private <T> PageResult<T> paginate(List<T> list, int pageNum, int pageSize) {
        int total = list.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<T> pageData = start < total ? list.subList(start, end) : new ArrayList<T>();
        return new PageResult<>(pageData, (long) total, (long) pageSize, (long) pageNum);
    }

    protected void logExport(String reportId, String filterJson, int rowCount) {
        try {
            ReportExportLog exportLog = new ReportExportLog();
            exportLog.setReportId(reportId);
            exportLog.setFilterJson(filterJson);
            exportLog.setExportFormat("XLSX");
            exportLog.setRowCount(rowCount);
            exportLog.setExportedBy(SecurityUtils.getCurrentUsername());
            exportLogMapper.insert(exportLog);
        } catch (Exception e) {
            log.warn("导出审计日志写入失败：{}", e.getMessage());
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/ISalesAnalysisService.java backend/src/main/java/com/mallmanagesystem/service/impl/SalesAnalysisServiceImpl.java
git commit -m "feat(report): add SalesAnalysisService with R1-R8 logic (Phase 1-C Task 5)"
```

---

### Task 6: Controller — SalesAnalysisController

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/SalesAnalysisController.java`

- [ ] **Step 1: Create controller**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.service.ISalesAnalysisService;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/report/sales-analysis")
@RequiredArgsConstructor
public class SalesAnalysisController {

    private final ISalesAnalysisService salesAnalysisService;

    @GetMapping("/r1-daily")
    @PreAuthorize("hasAuthority('report:r1')")
    public Result<PageResult<SalesDailyReportVO>> r1Daily(SalesReportQueryDTO dto) {
        return salesAnalysisService.r1Daily(dto);
    }

    @GetMapping("/r2-monthly")
    @PreAuthorize("hasAuthority('report:r2')")
    public Result<PageResult<SalesDailyReportVO>> r2Monthly(SalesReportQueryDTO dto) {
        return salesAnalysisService.r2Monthly(dto);
    }

    @GetMapping("/r3-detail")
    @PreAuthorize("hasAuthority('report:r3')")
    public Result<PageResult<Map<String, Object>>> r3Detail(SalesReportQueryDTO dto) {
        return salesAnalysisService.r3Detail(dto);
    }

    @GetMapping("/r4-ranking")
    @PreAuthorize("hasAuthority('report:r4')")
    public Result<PageResult<SalesRankingVO>> r4Ranking(SalesReportQueryDTO dto) {
        return salesAnalysisService.r4Ranking(dto);
    }

    @GetMapping("/r5-structure")
    @PreAuthorize("hasAuthority('report:r5')")
    public Result<PageResult<SalesStructureVO>> r5Structure(SalesReportQueryDTO dto) {
        return salesAnalysisService.r5Structure(dto);
    }

    @GetMapping("/r6-customer")
    @PreAuthorize("hasAuthority('report:r6')")
    public Result<PageResult<SalesCustomerVO>> r6Customer(SalesReportQueryDTO dto) {
        return salesAnalysisService.r6Customer(dto);
    }

    @GetMapping("/r7-return")
    @PreAuthorize("hasAuthority('report:r7')")
    public Result<PageResult<SalesReturnVO>> r7Return(SalesReportQueryDTO dto) {
        return salesAnalysisService.r7Return(dto);
    }

    @GetMapping("/r8-trend")
    @PreAuthorize("hasAuthority('report:r8')")
    public Result<PageResult<SalesTrendVO>> r8Trend(SalesReportQueryDTO dto) {
        return salesAnalysisService.r8Trend(dto);
    }

    @GetMapping("/tax-mode")
    public Result<String> getTaxMode() {
        return salesAnalysisService.getTaxMode();
    }

    @PutMapping("/tax-mode")
    @Log(module = "销售报表", function = "口径切换", description = "设置含税/去税口径",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> setTaxMode(@RequestParam String taxMode) {
        return salesAnalysisService.setTaxMode(taxMode);
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/SalesAnalysisController.java
git commit -m "feat(report): add SalesAnalysisController with R1-R8 endpoints (Phase 1-C Task 6)"
```

---

### Task 7: Test — 单元测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/report/SalesAnalysisServiceTest.java`

**Context:** Use Mockito mocks. For LambdaQueryWrapper tests, initialize MyBatis-Plus TableInfo cache for `SysUserPreference` entity (same pattern as InputInvoiceServiceTest).

**Test compile:**
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile test-compile -q
```

**Test run:**
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn dependency:build-classpath -Dmdep.outputFile=/tmp/cp.txt -q && java -cp "target/test-classes;target/classes;$(cat /tmp/cp.txt)" org.junit.runner.JUnitCore com.mallmanagesystem.report.SalesAnalysisServiceTest
```

- [ ] **Step 1: Write unit tests**

```java
package com.mallmanagesystem.report;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.mapper.ReportExportLogMapper;
import com.mallmanagesystem.mapper.SalesAnalysisMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.impl.SalesAnalysisServiceImpl;
import com.mallmanagesystem.vo.SalesDailyReportVO;
import com.mallmanagesystem.vo.SalesRankingVO;
import com.mallmanagesystem.vo.SalesTrendVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SalesAnalysisServiceTest {

    private SalesAnalysisServiceImpl service;
    private SalesAnalysisMapper salesAnalysisMapper;
    private SysUserPreferenceMapper preferenceMapper;
    private ReportExportLogMapper exportLogMapper;

    @Before
    public void setUp() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.mapper.SysUserPreferenceMapper");
        TableInfoHelper.initTableInfo(assistant, SysUserPreference.class);

        salesAnalysisMapper = mock(SalesAnalysisMapper.class);
        preferenceMapper = mock(SysUserPreferenceMapper.class);
        exportLogMapper = mock(ReportExportLogMapper.class);
        service = new SalesAnalysisServiceImpl(salesAnalysisMapper, preferenceMapper, exportLogMapper);
    }

    @Test
    public void testR1Daily_ReturnsPaginatedResults() {
        List<SalesDailyReportVO> mockData = new ArrayList<SalesDailyReportVO>();
        SalesDailyReportVO vo = new SalesDailyReportVO();
        vo.setPeriod("2026-05-01");
        vo.setSalesAmount(new BigDecimal("10000.00"));
        mockData.add(vo);

        when(salesAnalysisMapper.selectR1Daily(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-04");

        Result result = service.r1Daily(dto);
        assertTrue(result.isSuccess());
        assertNotNull(result.getData());
        assertEquals(1, result.getData().getRecords().size());
    }

    @Test
    public void testR4Ranking_CalculatesContribution() {
        SalesRankingVO vo = new SalesRankingVO();
        vo.setSalesAmount(new BigDecimal("5000.00"));
        List<SalesRankingVO> mockData = new ArrayList<SalesRankingVO>();
        mockData.add(vo);

        when(salesAnalysisMapper.selectR4Ranking(any())).thenReturn(mockData);
        when(salesAnalysisMapper.selectR4TotalSales(any())).thenReturn(new BigDecimal("10000.00"));
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        Result result = service.r4Ranking(dto);

        assertTrue(result.isSuccess());
        SalesRankingVO resultVo = (SalesRankingVO) result.getData().getRecords().get(0);
        assertEquals(Integer.valueOf(1), resultVo.getRank());
        assertEquals(new BigDecimal("50.0000"), resultVo.getContribution());
    }

    @Test
    public void testSetTaxMode_CreatesNewPreference() {
        when(preferenceMapper.selectOne(any())).thenReturn(null);
        when(preferenceMapper.insert(any(SysUserPreference.class))).thenReturn(1);

        Result<Void> result = service.setTaxMode("NET");
        assertTrue(result.isSuccess());
        verify(preferenceMapper).insert(any(SysUserPreference.class));
    }

    @Test
    public void testSetTaxMode_UpdatesExisting() {
        SysUserPreference existing = new SysUserPreference();
        existing.setId(1L);
        existing.setPrefValue("GROSS");

        when(preferenceMapper.selectOne(any())).thenReturn(existing);
        when(preferenceMapper.updateById(any())).thenReturn(1);

        Result<Void> result = service.setTaxMode("NET");
        assertTrue(result.isSuccess());
        verify(preferenceMapper).updateById(any());
        verify(preferenceMapper, never()).insert(any());
    }

    @Test
    public void testGetTaxMode_DefaultsToGross() {
        when(preferenceMapper.selectOne(any())).thenReturn(null);
        Result<String> result = service.getTaxMode();
        assertTrue(result.isSuccess());
        assertEquals("GROSS", result.getData());
    }

    @Test
    public void testGetTaxMode_ReadsPreference() {
        SysUserPreference pref = new SysUserPreference();
        pref.setPrefValue("NET");
        when(preferenceMapper.selectOne(any())).thenReturn(pref);

        Result<String> result = service.getTaxMode();
        assertTrue(result.isSuccess());
        assertEquals("NET", result.getData());
    }

    @Test
    public void testR8Trend_ReturnsResults() {
        List<SalesTrendVO> mockData = new ArrayList<SalesTrendVO>();
        SalesTrendVO vo = new SalesTrendVO();
        vo.setPeriod("2026-05-01");
        vo.setNetSalesAmount(new BigDecimal("8000.00"));
        mockData.add(vo);

        when(salesAnalysisMapper.selectR8Trend(any())).thenReturn(mockData);
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        SalesReportQueryDTO dto = new SalesReportQueryDTO();
        dto.setStartDate("2026-05-01");
        dto.setEndDate("2026-05-04");

        Result result = service.r8Trend(dto);
        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().getRecords().size());
    }

    @Test
    public void testLogExport_InsertsRecord() {
        when(exportLogMapper.insert(any())).thenReturn(1);
        service.logExport("R1", "{\"startDate\":\"2026-05-01\"}", 100);
        verify(exportLogMapper).insert(any());
    }
}
```

- [ ] **Step 2: Compile and run tests**

Run compile command, then run command above.
Expected: 8 tests pass

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/mallmanagesystem/report/SalesAnalysisServiceTest.java
git commit -m "test(report): add SalesAnalysisService unit tests (Phase 1-C Task 7)"
```

---

### Task 8: 文档更新

**Files:**
- Modify: `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` (附录 B)

- [ ] **Step 1: Update spec appendix B**

Update Plan 1-C line to completed:

```
   - ✅ **Plan 1-C 已完成（2026-05-04）**：通用销售报表 R1~R8 + 报表基础设施（7 tasks）— 报表中心菜单、导出审计表、R1~R8 DTO/VO/Mapper/Service/Controller、含税/去税切换、单元测试
```

- [ ] **Step 2: Commit**

```bash
git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md
git commit -m "docs: mark Phase 1-C complete in design spec"
```
