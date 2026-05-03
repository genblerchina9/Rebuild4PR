# KPI考核报表 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a KPI assessment report page showing personal KPI indicators + team ranking for 4 roles (招商经理, 运营经理, 财务经理, 物业主管), with admin overview.

**Architecture:** Backend adds 3 controller endpoints, a KpiCalculator strategy pattern (4 implementations), and new SQL in ReportMapper. Frontend adds a new report page with role-based tabs, KPI card grid, detail table, ranking table, and admin overview. Targets come from `plan_dept_target`/`plan_indicator` tables.

**Tech Stack:** Spring Boot + MyBatis (Java 8) | Vue 3 + Element Plus + i18n

**Spec:** `docs/superpowers/specs/2026-04-23-kpi-assessment-report-design.md`

**Key corrections from spec:**
- Property role key is `property_supervisor` (not `property`)
- Department in plan_dept_target: `INVESTMENT` (not `RECRUITMENT`), `OPERATION` (not `OPERATIONS`)
- `merchant_intention.create_by` holds the creating user's username (not userId) — need JOIN to sys_user
- `merchant_negotiation.negotiator` holds username (not userId) — need JOIN to sys_user
- `merchant_contract.sign_person_id` holds userId directly (Long)

---

## File Map

### Backend — New Files
| File | Responsibility |
|------|---------------|
| `vo/report/KpiIndicatorVO.java` | Single KPI indicator data |
| `vo/report/KpiPersonalVO.java` | Personal KPI response with indicator list |
| `vo/report/KpiRankingVO.java` | Ranking entry |
| `vo/report/KpiOverviewVO.java` | Admin overview response |
| `kpi/KpiCalculator.java` | Strategy interface |
| `kpi/RecruitmentKpiCalculator.java` | 招商经理 8 indicators |
| `kpi/OperationKpiCalculator.java` | 运营经理 6 indicators |
| `kpi/FinanceKpiCalculator.java` | 财务经理 6 indicators |
| `kpi/PropertyKpiCalculator.java` | 物业主管 6 indicators |
| `kpi/KpiCalculatorFactory.java` | Factory to get calculator by roleKey |

### Backend — Modified Files
| File | Change |
|------|--------|
| `mapper/ReportMapper.java` | Add 15+ KPI query methods |
| `resources/mapper/ReportMapper.xml` | Add 15+ SQL statements |
| `service/IReportService.java` | Add 4 methods |
| `service/impl/ReportServiceImpl.java` | Implement 4 methods |
| `controller/ReportController.java` | Add 3 endpoints |

### Frontend — New Files
| File | Responsibility |
|------|---------------|
| `views/report/kpi/index.vue` | Main page |
| `views/report/kpi/components/KpiCardGrid.vue` | KPI indicator card grid |
| `views/report/kpi/components/KpiCard.vue` | Single KPI card |
| `views/report/kpi/components/KpiDetailTable.vue` | Indicator detail table |
| `views/report/kpi/components/KpiRankingTable.vue` | Team ranking table |
| `views/report/kpi/components/KpiOverviewGrid.vue` | Admin overview cards |
| `views/report/kpi/components/KpiOverviewTable.vue` | Admin overview summary table |

### Frontend — Modified Files
| File | Change |
|------|--------|
| `api/report/index.js` | Add 3 API functions |
| `locales/zh-CN/report.js` | Add kpi section |
| `locales/en-US/report.js` | Add kpi section |

### SQL
| File | Change |
|------|--------|
| Menu INSERT | Add KPI考核报表 menu under 报表中心(id=60) |

---

## Task Dependency Graph

```
T1 (VO) ──→ T2 (Mapper Java) ──→ T3 (Mapper XML) ──→ T4 (Calculators) ──→ T5 (Service) ──→ T6 (Controller) ──→ T7 (Compile Check)
                                                                                                                      ↓
T8 (Frontend API + i18n) ─────────────────────────────────────────→ T9 (KpiCard) ──→ T10 (CardGrid) ──→ T11 (DetailTable) ──→ T12 (RankingTable) ──→ T13 (Overview) ──→ T14 (Main Page) ──→ T15 (Menu SQL)
```

---

## Task 1: Create KPI VO Classes

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/vo/report/KpiIndicatorVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/report/KpiPersonalVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/report/KpiRankingVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/report/KpiOverviewVO.java`

- [ ] **Step 1: Create KpiIndicatorVO**

```java
package com.mallmanagesystem.vo.report;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class KpiIndicatorVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String indicatorKey;
    private String indicatorName;
    private BigDecimal targetValue;
    private BigDecimal actualValue;
    private Double achievementRate;
    private String unit;
    private String status;       // GREEN / WARNING / RED
    private String dataSource;
}
```

- [ ] **Step 2: Create KpiPersonalVO**

```java
package com.mallmanagesystem.vo.report;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

@Data
public class KpiPersonalVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long userId;
    private String userName;
    private String roleName;
    private String period;
    private String periodType;
    private Double overallRate;
    private List<KpiIndicatorVO> indicators;
}
```

- [ ] **Step 3: Create KpiRankingVO**

```java
package com.mallmanagesystem.vo.report;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class KpiRankingVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer rank;
    private Long userId;
    private String userName;
    private Double overallRate;
    private BigDecimal coreIndicatorValue;
    private String coreIndicatorName;
}
```

- [ ] **Step 4: Create KpiOverviewVO**

```java
package com.mallmanagesystem.vo.report;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Data
public class KpiOverviewVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String period;
    private String periodType;
    private List<RoleSummary> roleSummaries;

    @Data
    public static class RoleSummary implements Serializable {
        private static final long serialVersionUID = 1L;

        private String roleKey;
        private String roleName;
        private Double overallRate;
        private List<CoreIndicator> coreIndicators;
        private Integer teamSize;
        private Integer teamPassed;
        private String bestPerformer;
        private Double bestRate;
    }

    @Data
    public static class CoreIndicator implements Serializable {
        private static final long serialVersionUID = 1L;

        private String name;
        private BigDecimal value;
        private String unit;
    }
}
```

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/vo/report/Kpi*.java
git commit -m "feat: add KPI assessment report VO classes"
```

---

## Task 2: Add ReportMapper Java Methods

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/mapper/ReportMapper.java`

- [ ] **Step 1: Add KPI query methods to ReportMapper**

Append these methods to the existing ReportMapper interface, before the closing `}`:

```java
    // ========== KPI考核报表 ==========

    // --- 招商经理 KPI ---
    Integer selectIntentionCountByUser(@Param("usernames") java.util.List<String> usernames,
                                       @Param("startDate") String startDate,
                                       @Param("endDate") String endDate);

    Integer selectNegotiationCountByUser(@Param("usernames") java.util.List<String> usernames,
                                          @Param("startDate") String startDate,
                                          @Param("endDate") String endDate);

    Integer selectContractCountByUser(@Param("userId") Long userId,
                                       @Param("startDate") String startDate,
                                       @Param("endDate") String endDate);

    java.math.BigDecimal selectContractAreaByUser(@Param("userId") Long userId,
                                                    @Param("startDate") String startDate,
                                                    @Param("endDate") String endDate);

    java.math.BigDecimal selectContractRentByUser(@Param("userId") Long userId,
                                                    @Param("startDate") String startDate,
                                                    @Param("endDate") String endDate);

    Integer selectBrandCountByUser(@Param("userId") Long userId,
                                    @Param("startDate") String startDate,
                                    @Param("endDate") String endDate);

    // --- 转化率 ---
    Integer selectConvertedIntentionByUser(@Param("usernames") java.util.List<String> usernames,
                                            @Param("startDate") String startDate,
                                            @Param("endDate") String endDate);

    Integer selectTotalFollowedIntentionByUser(@Param("usernames") java.util.List<String> usernames,
                                                @Param("startDate") String startDate,
                                                @Param("endDate") String endDate);

    // --- 运营经理 KPI ---
    java.util.Map<String, Object> selectSalesComplianceStats(@Param("startDate") String startDate,
                                                               @Param("endDate") String endDate);

    java.math.BigDecimal selectAvgEfficiency(@Param("startDate") String startDate,
                                               @Param("endDate") String endDate);

    java.math.BigDecimal selectSalesGrowthRate(@Param("currentStart") String currentStart,
                                                 @Param("currentEnd") String currentEnd,
                                                 @Param("prevStart") String prevStart,
                                                 @Param("prevEnd") String prevEnd);

    java.util.Map<String, Object> selectAnomalyHandlingStats(@Param("startDate") String startDate,
                                                               @Param("endDate") String endDate);

    java.util.Map<String, Object> selectOpeningCompletionStats(@Param("startDate") String startDate,
                                                                  @Param("endDate") String endDate);

    // --- 财务经理 KPI ---
    java.util.Map<String, Object> selectCollectionStats(@Param("startDate") String startDate,
                                                          @Param("endDate") String endDate);

    java.util.Map<String, Object> selectOverdueHandlingStats(@Param("startDate") String startDate,
                                                               @Param("endDate") String endDate);

    java.util.Map<String, Object> selectFeeGenerationStats(@Param("year") Integer year,
                                                              @Param("month") Integer month);

    java.util.Map<String, Object> selectRevenueAchievementStats(@Param("startDate") String startDate,
                                                                   @Param("endDate") String endDate);

    java.util.Map<String, Object> selectDepositCollectionStats(@Param("startDate") String startDate,
                                                                  @Param("endDate") String endDate);

    // --- 物业 KPI ---
    Integer selectWorkOrderCompletedByUser(@Param("userId") Long userId,
                                            @Param("startDate") String startDate,
                                            @Param("endDate") String endDate);

    java.util.Map<String, Object> selectWorkOrderCompletionStats(@Param("userId") Long userId,
                                                                    @Param("startDate") String startDate,
                                                                    @Param("endDate") String endDate);

    java.math.BigDecimal selectAvgResponseTime(@Param("userId") Long userId,
                                                 @Param("startDate") String startDate,
                                                 @Param("endDate") String endDate);

    java.math.BigDecimal selectAvgHandleTime(@Param("userId") Long userId,
                                               @Param("startDate") String startDate,
                                               @Param("endDate") String endDate);

    java.util.Map<String, Object> selectUrgentCompletionStats(@Param("userId") Long userId,
                                                                 @Param("startDate") String startDate,
                                                                 @Param("endDate") String endDate);

    // --- 排名用：按角色批量查用户级汇总 ---
    java.util.List<java.util.Map<String, Object>> selectRecruitmentUserSummary(
            @Param("usernames") java.util.List<String> usernames,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate);

    java.util.List<java.util.Map<String, Object>> selectPropertyUserSummary(
            @Param("startDate") String startDate,
            @Param("endDate") String endDate);
```

- [ ] **Step 2: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/mapper/ReportMapper.java
git commit -m "feat: add KPI report mapper methods"
```

---

## Task 3: Add ReportMapper XML SQL

**Files:**
- Modify: `backend/src/main/resources/mapper/ReportMapper.xml`

- [ ] **Step 1: Append KPI SQL statements to ReportMapper.xml**

Add all SQL implementations before the closing `</mapper>` tag. Key queries:

```xml
    <!-- ========== KPI考核报表 ========== -->

    <!-- 招商经理：新增意向数（按create_by即username） -->
    <select id="selectIntentionCountByUser" resultType="int">
        SELECT COUNT(*) FROM merchant_intention
        WHERE deleted = 0
        AND create_by IN
        <foreach collection="usernames" item="un" open="(" separator="," close=")">
            #{un}
        </foreach>
        AND intention_date BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 招商经理：洽谈带看次数 -->
    <select id="selectNegotiationCountByUser" resultType="int">
        SELECT COUNT(*) FROM merchant_negotiation
        WHERE deleted = 0
        AND negotiator IN
        <foreach collection="usernames" item="un" open="(" separator="," close=")">
            #{un}
        </foreach>
        AND negotiation_date BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 招商经理：签约数量 -->
    <select id="selectContractCountByUser" resultType="int">
        SELECT COUNT(*) FROM merchant_contract
        WHERE deleted = 0 AND approval_status = 'APPROVED'
        AND sign_person_id = #{userId}
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 招商经理：签约面积 -->
    <select id="selectContractAreaByUser" resultType="java.math.BigDecimal">
        SELECT COALESCE(SUM(a.rentable_area), 0)
        FROM merchant_contract c
        JOIN asset_shop a ON c.asset_id = a.id AND a.deleted = 0
        WHERE c.deleted = 0 AND c.approval_status = 'APPROVED'
        AND c.sign_person_id = #{userId}
        AND c.create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 招商经理：签约租金总额 -->
    <select id="selectContractRentByUser" resultType="java.math.BigDecimal">
        SELECT COALESCE(SUM(standard_rent), 0) FROM merchant_contract
        WHERE deleted = 0 AND approval_status = 'APPROVED'
        AND sign_person_id = #{userId}
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 招商经理：品牌引进数 -->
    <select id="selectBrandCountByUser" resultType="int">
        SELECT COUNT(DISTINCT brand_id) FROM merchant_contract
        WHERE deleted = 0 AND approval_status = 'APPROVED'
        AND sign_person_id = #{userId}
        AND create_time BETWEEN #{startDate} AND #{endDate}
        AND brand_id IS NOT NULL AND brand_id != ''
    </select>

    <!-- 招商经理：已签约意向数（用于转化率分子） -->
    <select id="selectConvertedIntentionByUser" resultType="int">
        SELECT COUNT(*) FROM merchant_intention i
        INNER JOIN merchant_contract c ON c.intention_id = i.id AND c.deleted = 0 AND c.approval_status = 'APPROVED'
        WHERE i.deleted = 0
        AND i.create_by IN
        <foreach collection="usernames" item="un" open="(" separator="," close=")">
            #{un}
        </foreach>
        AND i.intention_date BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 招商经理：总跟进意向数（用于转化率分母） -->
    <select id="selectTotalFollowedIntentionByUser" resultType="int">
        SELECT COUNT(*) FROM merchant_intention
        WHERE deleted = 0
        AND create_by IN
        <foreach collection="usernames" item="un" open="(" separator="," close=")">
            #{un}
        </foreach>
        AND intention_date BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 运营经理：销售达标率统计 -->
    <select id="selectSalesComplianceStats" resultType="java.util.Map">
        SELECT
            COUNT(*) AS totalMerchants,
            SUM(CASE WHEN ms.total_amount >= COALESCE(a.rentable_area, 0) * 50 THEN 1 ELSE 0 END) AS compliantMerchants
        FROM merchant_sales_report ms
        JOIN asset_shop a ON ms.asset_id = a.id AND a.deleted = 0
        WHERE ms.deleted = 0 AND ms.status = 'APPROVED'
        AND ms.report_month BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 运营经理：坪效均值 -->
    <select id="selectAvgEfficiency" resultType="java.math.BigDecimal">
        SELECT COALESCE(AVG(
            CASE WHEN a.rentable_area > 0 THEN ms.total_amount / a.rentable_area ELSE 0 END
        ), 0)
        FROM merchant_sales_report ms
        JOIN asset_shop a ON ms.asset_id = a.id AND a.deleted = 0
        WHERE ms.deleted = 0 AND ms.status = 'APPROVED'
        AND ms.report_month BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 运营经理：销售环比增长率 -->
    <select id="selectSalesGrowthRate" resultType="java.math.BigDecimal">
        SELECT
            CASE
                WHEN prev_total = 0 OR prev_total IS NULL THEN NULL
                ELSE ROUND((curr_total - prev_total) / prev_total * 100, 2)
            END
        FROM (
            SELECT
                (SELECT COALESCE(SUM(total_amount), 0) FROM merchant_sales_report
                 WHERE deleted = 0 AND status = 'APPROVED'
                 AND report_month BETWEEN #{currentStart} AND #{currentEnd}) AS curr_total,
                (SELECT COALESCE(SUM(total_amount), 0) FROM merchant_sales_report
                 WHERE deleted = 0 AND status = 'APPROVED'
                 AND report_month BETWEEN #{prevStart} AND #{prevEnd}) AS prev_total
        ) t
    </select>

    <!-- 运营经理：异动处理率 -->
    <select id="selectAnomalyHandlingStats" resultType="java.util.Map">
        SELECT
            COUNT(*) AS totalAnomalies,
            SUM(CASE WHEN status = 'RESOLVED' THEN 1 ELSE 0 END) AS handledAnomalies
        FROM merchant_anomaly
        WHERE deleted = 0
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 运营经理：开业完成率 -->
    <select id="selectOpeningCompletionStats" resultType="java.util.Map">
        SELECT
            COUNT(*) AS totalRenovations,
            SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completedRenovations
        FROM merchant_renovation
        WHERE deleted = 0
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 财务经理：收缴率 -->
    <select id="selectCollectionStats" resultType="java.util.Map">
        SELECT
            COALESCE(SUM(plan_amount), 0) AS totalPlan,
            COALESCE(SUM(paid_amount), 0) AS totalPaid
        FROM contract_payment_plan
        WHERE deleted = 0
        AND due_date BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 财务经理：欠租处理率 -->
    <select id="selectOverdueHandlingStats" resultType="java.util.Map">
        SELECT
            COUNT(*) AS totalOverdue,
            SUM(CASE WHEN status = 'PAID' THEN 1 ELSE 0 END) AS handledOverdue
        FROM contract_payment_plan
        WHERE deleted = 0 AND overdue_days > 0
        AND due_date BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 财务经理：费用生成及时率 -->
    <select id="selectFeeGenerationStats" resultType="java.util.Map">
        SELECT
            (SELECT COUNT(*) FROM merchant_contract
             WHERE deleted = 0 AND approval_status = 'APPROVED'
             AND contract_start &lt;= CONCAT(#{year}, '-', LPAD(#{month}, 2, '0'), '-01')
             AND contract_end >= CONCAT(#{year}, '-', LPAD(#{month}, 2, '0'), '-01')) AS expectedContracts,
            (SELECT COUNT(DISTINCT contract_id) FROM contract_monthly_fee
             WHERE deleted = 0 AND fee_month = CONCAT(#{year}, '-', LPAD(#{month}, 2, '0'))) AS generatedContracts
    </select>

    <!-- 财务经理：租金收入达成率 -->
    <select id="selectRevenueAchievementStats" resultType="java.util.Map">
        SELECT
            COALESCE(SUM(paid_amount), 0) AS actualRevenue,
            COALESCE(SUM(plan_amount), 0) AS targetRevenue
        FROM contract_payment_plan
        WHERE deleted = 0
        AND due_date BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 财务经理：保证金收缴率 -->
    <select id="selectDepositCollectionStats" resultType="java.util.Map">
        SELECT
            COALESCE(SUM(total_deposit_amount), 0) AS totalRequired,
            COALESCE(SUM(deposit_paid_amount), 0) AS totalReceived
        FROM merchant_intention
        WHERE deleted = 0
        AND intention_date BETWEEN #{startDate} AND #{endDate}
        AND total_deposit_amount > 0
    </select>

    <!-- 物业：工单完成数 -->
    <select id="selectWorkOrderCompletedByUser" resultType="int">
        SELECT COUNT(*) FROM wo_work_order
        WHERE deleted = 0 AND status = 'COMPLETED'
        AND assigned_to = #{userId}
        AND completed_at BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 物业：工单完成率 -->
    <select id="selectWorkOrderCompletionStats" resultType="java.util.Map">
        SELECT
            COUNT(*) AS totalAssigned,
            SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completedCount
        FROM wo_work_order
        WHERE deleted = 0
        AND assigned_to = #{userId}
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 物业：平均响应时长(分钟) -->
    <select id="selectAvgResponseTime" resultType="java.math.BigDecimal">
        SELECT COALESCE(AVG(TIMESTAMPDIFF(MINUTE, create_time, accepted_at)), 0)
        FROM wo_work_order
        WHERE deleted = 0
        AND assigned_to = #{userId}
        AND accepted_at IS NOT NULL
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 物业：平均处理时长(小时) -->
    <select id="selectAvgHandleTime" resultType="java.math.BigDecimal">
        SELECT COALESCE(AVG(TIMESTAMPDIFF(HOUR, accepted_at, completed_at)), 0)
        FROM wo_work_order
        WHERE deleted = 0
        AND assigned_to = #{userId}
        AND accepted_at IS NOT NULL AND completed_at IS NOT NULL
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 物业：急单处理率 -->
    <select id="selectUrgentCompletionStats" resultType="java.util.Map">
        SELECT
            COUNT(*) AS totalUrgent,
            SUM(CASE WHEN status = 'COMPLETED' AND completed_at &lt;= deadline THEN 1 ELSE 0 END) AS completedOnTime
        FROM wo_work_order
        WHERE deleted = 0
        AND assigned_to = #{userId}
        AND priority = 'URGENT'
        AND create_time BETWEEN #{startDate} AND #{endDate}
    </select>

    <!-- 排名：招商经理用户汇总 -->
    <select id="selectRecruitmentUserSummary" resultType="java.util.Map">
        SELECT u.id AS userId, u.realname AS userName,
            COALESCE(i_cnt.cnt, 0) AS intentionCount,
            COALESCE(n_cnt.cnt, 0) AS negotiationCount
        FROM sys_user u
        JOIN sys_user_role ur ON u.id = ur.user_id
        JOIN sys_role r ON ur.role_id = r.id AND r.role_key = 'recruitment_manager' AND r.deleted = 0
        LEFT JOIN (SELECT create_by, COUNT(*) AS cnt FROM merchant_intention WHERE deleted = 0 AND intention_date BETWEEN #{startDate} AND #{endDate} GROUP BY create_by) i_cnt ON u.username = i_cnt.create_by
        LEFT JOIN (SELECT negotiator, COUNT(*) AS cnt FROM merchant_negotiation WHERE deleted = 0 AND negotiation_date BETWEEN #{startDate} AND #{endDate} GROUP BY negotiator) n_cnt ON u.username = n_cnt.negotiator
        WHERE u.deleted = 0
    </select>

    <!-- 排名：物业用户汇总 -->
    <select id="selectPropertyUserSummary" resultType="java.util.Map">
        SELECT wo.assigned_to AS userId, u.realname AS userName,
            COUNT(*) AS totalAssigned,
            SUM(CASE WHEN wo.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completedCount
        FROM wo_work_order wo
        JOIN sys_user u ON wo.assigned_to = u.id AND u.deleted = 0
        WHERE wo.deleted = 0
        AND wo.create_time BETWEEN #{startDate} AND #{endDate}
        GROUP BY wo.assigned_to, u.realname
    </select>
```

- [ ] **Step 2: Commit**

```bash
git add backend/src/main/resources/mapper/ReportMapper.xml
git commit -m "feat: add KPI report SQL queries"
```

---

## Task 4: Create KpiCalculator Strategy Pattern

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/kpi/KpiCalculator.java`
- Create: `backend/src/main/java/com/mallmanagesystem/kpi/KpiCalculatorFactory.java`
- Create: `backend/src/main/java/com/mallmanagesystem/kpi/RecruitmentKpiCalculator.java`
- Create: `backend/src/main/java/com/mallmanagesystem/kpi/OperationKpiCalculator.java`
- Create: `backend/src/main/java/com/mallmanagesystem/kpi/FinanceKpiCalculator.java`
- Create: `backend/src/main/java/com/mallmanagesystem/kpi/PropertyKpiCalculator.java`

- [ ] **Step 1: Create KpiCalculator interface**

```java
package com.mallmanagesystem.kpi;

import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import java.util.List;

public interface KpiCalculator {
    String getRoleKey();
    List<KpiIndicatorVO> calculate(Long userId, String username, String periodType, Integer year, Integer month);
}
```

- [ ] **Step 2: Create KpiCalculatorFactory**

```java
package com.mallmanagesystem.kpi;

import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class KpiCalculatorFactory {
    private final Map<String, KpiCalculator> calculatorMap = new HashMap<>();

    public KpiCalculatorFactory(List<KpiCalculator> calculators) {
        for (KpiCalculator calc : calculators) {
            calculatorMap.put(calc.getRoleKey(), calc);
        }
    }

    public KpiCalculator getCalculator(String roleKey) {
        return calculatorMap.get(roleKey);
    }

    public boolean hasCalculator(String roleKey) {
        return calculatorMap.containsKey(roleKey);
    }
}
```

- [ ] **Step 3: Create RecruitmentKpiCalculator**

```java
package com.mallmanagesystem.kpi;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RecruitmentKpiCalculator implements KpiCalculator {
    private final ReportMapper reportMapper;

    @Override
    public String getRoleKey() { return "recruitment_manager"; }

    @Override
    public List<KpiIndicatorVO> calculate(Long userId, String username, String periodType, Integer year, Integer month) {
        String[] range = getDateRange(periodType, year, month);
        String startDate = range[0];
        String endDate = range[1];
        List<String> usernames = Collections.singletonList(username);

        List<KpiIndicatorVO> indicators = new ArrayList<>();

        // 1. 新增意向数
        Integer intentionCount = reportMapper.selectIntentionCountByUser(usernames, startDate, endDate);
        indicators.add(buildIndicator("new_intention_count", "新增意向数", "个",
                intentionCount != null ? intentionCount : 0, "merchant_intention"));

        // 2. 洽谈带看次数
        Integer negotiationCount = reportMapper.selectNegotiationCountByUser(usernames, startDate, endDate);
        indicators.add(buildIndicator("negotiation_count", "洽谈带看次数", "次",
                negotiationCount != null ? negotiationCount : 0, "merchant_negotiation"));

        // 3. 签约数量
        Integer contractCount = reportMapper.selectContractCountByUser(userId, startDate, endDate);
        indicators.add(buildIndicator("contract_count", "签约数量", "个",
                contractCount != null ? contractCount : 0, "merchant_contract"));

        // 4. 意向转化率
        Integer converted = reportMapper.selectConvertedIntentionByUser(usernames, startDate, endDate);
        Integer totalFollowed = reportMapper.selectTotalFollowedIntentionByUser(usernames, startDate, endDate);
        double conversionRate = (totalFollowed != null && totalFollowed > 0)
                ? ((converted != null ? converted : 0) * 100.0 / totalFollowed) : 0;
        indicators.add(buildRateIndicator("conversion_rate", "意向转化率", "%",
                conversionRate, "merchant_intention+merchant_contract"));

        // 5. 签约面积
        BigDecimal contractArea = reportMapper.selectContractAreaByUser(userId, startDate, endDate);
        indicators.add(buildIndicator("contract_area", "签约面积", "㎡",
                contractArea != null ? contractArea.doubleValue() : 0, "merchant_contract+asset_shop"));

        // 6. 签约租金总额
        BigDecimal contractRent = reportMapper.selectContractRentByUser(userId, startDate, endDate);
        indicators.add(buildIndicator("contract_rent", "签约租金总额", "元",
                contractRent != null ? contractRent.doubleValue() : 0, "merchant_contract"));

        // 7. 品牌引进数
        Integer brandCount = reportMapper.selectBrandCountByUser(userId, startDate, endDate);
        indicators.add(buildIndicator("brand_introduced", "品牌引进数", "个",
                brandCount != null ? brandCount : 0, "merchant_contract"));

        return indicators;
    }

    private KpiIndicatorVO buildIndicator(String key, String name, String unit, double actualValue, String dataSource) {
        KpiIndicatorVO vo = new KpiIndicatorVO();
        vo.setIndicatorKey(key);
        vo.setIndicatorName(name);
        vo.setActualValue(BigDecimal.valueOf(actualValue).setScale(2, RoundingMode.HALF_UP));
        vo.setUnit(unit);
        vo.setDataSource(dataSource);
        return vo;
    }

    private KpiIndicatorVO buildRateIndicator(String key, String name, String unit, double actualValue, String dataSource) {
        return buildIndicator(key, name, unit, actualValue, dataSource);
    }

    private String[] getDateRange(String periodType, Integer year, Integer month) {
        if ("QUARTER".equals(periodType)) {
            int qStart = ((month - 1) / 3) * 3 + 1;
            int qEnd = qStart + 2;
            return new String[]{
                String.format("%d-%02d-01", year, qStart),
                String.format("%d-%02d-31", year, qEnd)
            };
        }
        return new String[]{
            String.format("%d-%02d-01", year, month),
            String.format("%d-%02d-31", year, month)
        };
    }
}
```

- [ ] **Step 4: Create OperationKpiCalculator**

```java
package com.mallmanagesystem.kpi;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class OperationKpiCalculator implements KpiCalculator {
    private final ReportMapper reportMapper;

    @Override
    public String getRoleKey() { return "operation_manager"; }

    @Override
    public List<KpiIndicatorVO> calculate(Long userId, String username, String periodType, Integer year, Integer month) {
        String[] range = getDateRange(periodType, year, month);
        List<KpiIndicatorVO> indicators = new ArrayList<>();

        // 1. 销售达标率
        Map<String, Object> compliance = reportMapper.selectSalesComplianceStats(range[0], range[1]);
        int totalMerchants = toInt(compliance.get("totalMerchants"));
        int compliantMerchants = toInt(compliance.get("compliantMerchants"));
        double rate = totalMerchants > 0 ? compliantMerchants * 100.0 / totalMerchants : 0;
        indicators.add(buildIndicator("sales_compliance_rate", "销售达标率", "%", rate, "merchant_sales_report"));

        // 2. 坪效均值
        BigDecimal avgEff = reportMapper.selectAvgEfficiency(range[0], range[1]);
        indicators.add(buildIndicator("avg_efficiency", "坪效均值", "元/㎡",
                avgEff != null ? avgEff.doubleValue() : 0, "merchant_sales_report"));

        // 3. 销售环比增长率
        String[] prevRange = getPreviousPeriodRange(periodType, year, month);
        BigDecimal growthRate = reportMapper.selectSalesGrowthRate(range[0], range[1], prevRange[0], prevRange[1]);
        indicators.add(buildIndicator("sales_growth_rate", "销售环比增长率", "%",
                growthRate != null ? growthRate.doubleValue() : 0, "merchant_sales_report"));

        // 4. 异动处理率
        Map<String, Object> anomaly = reportMapper.selectAnomalyHandlingStats(range[0], range[1]);
        int totalAnomaly = toInt(anomaly.get("totalAnomalies"));
        int handledAnomaly = toInt(anomaly.get("handledAnomalies"));
        double anomalyRate = totalAnomaly > 0 ? handledAnomaly * 100.0 / totalAnomaly : 0;
        indicators.add(buildIndicator("anomaly_handling_rate", "异动处理率", "%", anomalyRate, "merchant_anomaly"));

        // 5. 开业完成率
        Map<String, Object> opening = reportMapper.selectOpeningCompletionStats(range[0], range[1]);
        int totalReno = toInt(opening.get("totalRenovations"));
        int completedReno = toInt(opening.get("completedRenovations"));
        double openingRate = totalReno > 0 ? completedReno * 100.0 / totalReno : 0;
        indicators.add(buildIndicator("opening_completion_rate", "开业完成率", "%", openingRate, "merchant_renovation"));

        return indicators;
    }

    private KpiIndicatorVO buildIndicator(String key, String name, String unit, double actualValue, String dataSource) {
        KpiIndicatorVO vo = new KpiIndicatorVO();
        vo.setIndicatorKey(key);
        vo.setIndicatorName(name);
        vo.setActualValue(BigDecimal.valueOf(actualValue).setScale(2, RoundingMode.HALF_UP));
        vo.setUnit(unit);
        vo.setDataSource(dataSource);
        return vo;
    }

    private int toInt(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number) return ((Number) obj).intValue();
        return 0;
    }

    private String[] getDateRange(String periodType, Integer year, Integer month) {
        if ("QUARTER".equals(periodType)) {
            int qStart = ((month - 1) / 3) * 3 + 1;
            int qEnd = qStart + 2;
            return new String[]{
                String.format("%d-%02d-01", year, qStart),
                String.format("%d-%02d-31", year, qEnd)
            };
        }
        return new String[]{
            String.format("%d-%02d-01", year, month),
            String.format("%d-%02d-31", year, month)
        };
    }

    private String[] getPreviousPeriodRange(String periodType, Integer year, Integer month) {
        if ("QUARTER".equals(periodType)) {
            int prevMonth = month - 3;
            int prevYear = year;
            if (prevMonth <= 0) { prevMonth += 12; prevYear--; }
            return getDateRange("QUARTER", prevYear, prevMonth);
        }
        int prevMonth = month - 1;
        int prevYear = year;
        if (prevMonth <= 0) { prevMonth = 12; prevYear--; }
        return new String[]{
            String.format("%d-%02d-01", prevYear, prevMonth),
            String.format("%d-%02d-31", prevYear, prevMonth)
        };
    }
}
```

- [ ] **Step 5: Create FinanceKpiCalculator**

```java
package com.mallmanagesystem.kpi;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class FinanceKpiCalculator implements KpiCalculator {
    private final ReportMapper reportMapper;

    @Override
    public String getRoleKey() { return "finance_manager"; }

    @Override
    public List<KpiIndicatorVO> calculate(Long userId, String username, String periodType, Integer year, Integer month) {
        String[] range = getDateRange(periodType, year, month);
        List<KpiIndicatorVO> indicators = new ArrayList<>();

        // 1. 收缴率
        Map<String, Object> collection = reportMapper.selectCollectionStats(range[0], range[1]);
        BigDecimal totalPlan = toBigDecimal(collection.get("totalPlan"));
        BigDecimal totalPaid = toBigDecimal(collection.get("totalPaid"));
        double collectionRate = totalPlan.compareTo(BigDecimal.ZERO) > 0
                ? totalPaid.multiply(new BigDecimal("100")).divide(totalPlan, 2, RoundingMode.HALF_UP).doubleValue() : 0;
        indicators.add(buildIndicator("collection_rate", "收缴率", "%", collectionRate, "contract_payment_plan"));

        // 2. 欠租处理率
        Map<String, Object> overdue = reportMapper.selectOverdueHandlingStats(range[0], range[1]);
        int totalOverdue = toInt(overdue.get("totalOverdue"));
        int handledOverdue = toInt(overdue.get("handledOverdue"));
        double overdueRate = totalOverdue > 0 ? handledOverdue * 100.0 / totalOverdue : 0;
        indicators.add(buildIndicator("overdue_handling_rate", "欠租处理率", "%", overdueRate, "contract_payment_plan"));

        // 3. 费用生成及时率
        Map<String, Object> feeGen = reportMapper.selectFeeGenerationStats(year, month);
        int expected = toInt(feeGen.get("expectedContracts"));
        int generated = toInt(feeGen.get("generatedContracts"));
        double feeRate = expected > 0 ? generated * 100.0 / expected : 0;
        indicators.add(buildIndicator("fee_generation_rate", "费用生成及时率", "%", feeRate, "contract_monthly_fee"));

        // 4. 租金收入达成率
        Map<String, Object> revenue = reportMapper.selectRevenueAchievementStats(range[0], range[1]);
        BigDecimal targetRev = toBigDecimal(revenue.get("targetRevenue"));
        BigDecimal actualRev = toBigDecimal(revenue.get("actualRevenue"));
        double revRate = targetRev.compareTo(BigDecimal.ZERO) > 0
                ? actualRev.multiply(new BigDecimal("100")).divide(targetRev, 2, RoundingMode.HALF_UP).doubleValue() : 0;
        indicators.add(buildIndicator("revenue_achievement", "租金收入达成率", "%", revRate, "contract_payment_plan"));

        // 5. 保证金收缴率
        Map<String, Object> deposit = reportMapper.selectDepositCollectionStats(range[0], range[1]);
        BigDecimal totalReq = toBigDecimal(deposit.get("totalRequired"));
        BigDecimal totalRecv = toBigDecimal(deposit.get("totalReceived"));
        double depositRate = totalReq.compareTo(BigDecimal.ZERO) > 0
                ? totalRecv.multiply(new BigDecimal("100")).divide(totalReq, 2, RoundingMode.HALF_UP).doubleValue() : 0;
        indicators.add(buildIndicator("deposit_collection_rate", "保证金收缴率", "%", depositRate, "merchant_intention"));

        return indicators;
    }

    private KpiIndicatorVO buildIndicator(String key, String name, String unit, double actualValue, String dataSource) {
        KpiIndicatorVO vo = new KpiIndicatorVO();
        vo.setIndicatorKey(key);
        vo.setIndicatorName(name);
        vo.setActualValue(BigDecimal.valueOf(actualValue).setScale(2, RoundingMode.HALF_UP));
        vo.setUnit(unit);
        vo.setDataSource(dataSource);
        return vo;
    }

    private BigDecimal toBigDecimal(Object obj) {
        if (obj == null) return BigDecimal.ZERO;
        if (obj instanceof BigDecimal) return (BigDecimal) obj;
        if (obj instanceof Number) return new BigDecimal(obj.toString());
        return BigDecimal.ZERO;
    }

    private int toInt(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number) return ((Number) obj).intValue();
        return 0;
    }

    private String[] getDateRange(String periodType, Integer year, Integer month) {
        if ("QUARTER".equals(periodType)) {
            int qStart = ((month - 1) / 3) * 3 + 1;
            int qEnd = qStart + 2;
            return new String[]{
                String.format("%d-%02d-01", year, qStart),
                String.format("%d-%02d-31", year, qEnd)
            };
        }
        return new String[]{
            String.format("%d-%02d-01", year, month),
            String.format("%d-%02d-31", year, month)
        };
    }
}
```

- [ ] **Step 6: Create PropertyKpiCalculator**

```java
package com.mallmanagesystem.kpi;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class PropertyKpiCalculator implements KpiCalculator {
    private final ReportMapper reportMapper;

    @Override
    public String getRoleKey() { return "property_supervisor"; }

    @Override
    public List<KpiIndicatorVO> calculate(Long userId, String username, String periodType, Integer year, Integer month) {
        String[] range = getDateRange(periodType, year, month);
        List<KpiIndicatorVO> indicators = new ArrayList<>();

        // 1. 工单完成数
        Integer completed = reportMapper.selectWorkOrderCompletedByUser(userId, range[0], range[1]);
        indicators.add(buildIndicator("workorder_completed", "工单完成数", "个",
                completed != null ? completed : 0, "wo_work_order"));

        // 2. 工单完成率
        Map<String, Object> completion = reportMapper.selectWorkOrderCompletionStats(userId, range[0], range[1]);
        int totalAssigned = toInt(completion.get("totalAssigned"));
        int completedCount = toInt(completion.get("completedCount"));
        double completionRate = totalAssigned > 0 ? completedCount * 100.0 / totalAssigned : 0;
        indicators.add(buildIndicator("workorder_completion_rate", "工单完成率", "%", completionRate, "wo_work_order"));

        // 3. 平均响应时长(分钟) — 反向指标
        BigDecimal avgResp = reportMapper.selectAvgResponseTime(userId, range[0], range[1]);
        indicators.add(buildIndicator("avg_response_time", "平均响应时长", "分钟",
                avgResp != null ? avgResp.doubleValue() : 0, "wo_work_order"));

        // 4. 平均处理时长(小时) — 反向指标
        BigDecimal avgHandle = reportMapper.selectAvgHandleTime(userId, range[0], range[1]);
        indicators.add(buildIndicator("avg_handle_time", "平均处理时长", "小时",
                avgHandle != null ? avgHandle.doubleValue() : 0, "wo_work_order"));

        // 5. 急单处理率
        Map<String, Object> urgent = reportMapper.selectUrgentCompletionStats(userId, range[0], range[1]);
        int totalUrgent = toInt(urgent.get("totalUrgent"));
        int completedOnTime = toInt(urgent.get("completedOnTime"));
        double urgentRate = totalUrgent > 0 ? completedOnTime * 100.0 / totalUrgent : 0;
        indicators.add(buildIndicator("urgent_completion_rate", "急单处理率", "%", urgentRate, "wo_work_order"));

        return indicators;
    }

    private KpiIndicatorVO buildIndicator(String key, String name, String unit, double actualValue, String dataSource) {
        KpiIndicatorVO vo = new KpiIndicatorVO();
        vo.setIndicatorKey(key);
        vo.setIndicatorName(name);
        vo.setActualValue(BigDecimal.valueOf(actualValue).setScale(2, RoundingMode.HALF_UP));
        vo.setUnit(unit);
        vo.setDataSource(dataSource);
        return vo;
    }

    private int toInt(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number) return ((Number) obj).intValue();
        return 0;
    }

    private String[] getDateRange(String periodType, Integer year, Integer month) {
        if ("QUARTER".equals(periodType)) {
            int qStart = ((month - 1) / 3) * 3 + 1;
            int qEnd = qStart + 2;
            return new String[]{
                String.format("%d-%02d-01", year, qStart),
                String.format("%d-%02d-31", year, qEnd)
            };
        }
        return new String[]{
            String.format("%d-%02d-01", year, month),
            String.format("%d-%02d-31", year, month)
        };
    }
}
```

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/kpi/
git commit -m "feat: add KPI calculator strategy pattern with 4 implementations"
```

---

## Task 5: Implement Service Layer

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/IReportService.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/ReportServiceImpl.java`

- [ ] **Step 1: Add methods to IReportService**

Append before the closing `}`:

```java
    /**
     * 个人KPI
     */
    KpiPersonalVO getKpiPersonal(String roleKey, Long userId, String periodType, Integer year, Integer month);

    /**
     * 团队排名
     */
    java.util.List<KpiRankingVO> getKpiRanking(String roleKey, String periodType, Integer year, Integer month);

    /**
     * 管理层总览
     */
    KpiOverviewVO getKpiOverview(String periodType, Integer year, Integer month);
```

- [ ] **Step 2: Implement in ReportServiceImpl**

Add these imports and fields to ReportServiceImpl:

```java
import com.mallmanagesystem.kpi.KpiCalculator;
import com.mallmanagesystem.kpi.KpiCalculatorFactory;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import com.mallmanagesystem.vo.report.KpiPersonalVO;
import com.mallmanagesystem.vo.report.KpiRankingVO;
import com.mallmanagesystem.vo.report.KpiOverviewVO;
```

Add to constructor injection (the class uses `@RequiredArgsConstructor`):

```java
private final KpiCalculatorFactory kpiCalculatorFactory;
private final SysRoleMapper sysRoleMapper;
private final SysUserMapper sysUserMapper;
```

Add the implementation methods:

```java
    @Override
    public KpiPersonalVO getKpiPersonal(String roleKey, Long userId, String periodType, Integer year, Integer month) {
        KpiCalculator calculator = kpiCalculatorFactory.getCalculator(roleKey);
        if (calculator == null) {
            throw new RuntimeException("不支持的角色类型: " + roleKey);
        }

        // If userId not provided, use current user (handled in controller)
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在: " + userId);
        }

        SysRole role = sysRoleMapper.selectRoleByKey(roleKey);

        List<KpiIndicatorVO> indicators = calculator.calculate(userId, user.getUsername(), periodType, year, month);

        // Calculate overall achievement rate
        double overallRate = calculateOverallRate(indicators);

        // Build period display string
        String period;
        if ("QUARTER".equals(periodType)) {
            int q = ((month - 1) / 3) + 1;
            period = year + "-Q" + q;
        } else {
            period = String.format("%d-%02d", year, month);
        }

        KpiPersonalVO vo = new KpiPersonalVO();
        vo.setUserId(userId);
        vo.setUserName(user.getRealname());
        vo.setRoleName(role != null ? role.getRoleName() : roleKey);
        vo.setPeriod(period);
        vo.setPeriodType(periodType);
        vo.setOverallRate(overallRate);
        vo.setIndicators(indicators);
        return vo;
    }

    @Override
    public List<KpiRankingVO> getKpiRanking(String roleKey, String periodType, Integer year, Integer month) {
        SysRole role = sysRoleMapper.selectRoleByKey(roleKey);
        if (role == null) {
            throw new RuntimeException("角色不存在: " + roleKey);
        }
        List<SysUser> users = sysUserMapper.selectUsersByRoleId(role.getId());
        if (users == null || users.isEmpty()) {
            return new ArrayList<>();
        }

        List<KpiRankingVO> rankingList = new ArrayList<>();
        for (SysUser user : users) {
            try {
                KpiCalculator calculator = kpiCalculatorFactory.getCalculator(roleKey);
                List<KpiIndicatorVO> indicators = calculator.calculate(user.getId(), user.getUsername(), periodType, year, month);
                double overallRate = calculateOverallRate(indicators);

                KpiRankingVO rankVO = new KpiRankingVO();
                rankVO.setUserId(user.getId());
                rankVO.setUserName(user.getRealname());
                rankVO.setOverallRate(overallRate);

                // Set core indicator (first non-rate indicator)
                for (KpiIndicatorVO ind : indicators) {
                    if (!"%".equals(ind.getUnit())) {
                        rankVO.setCoreIndicatorName(ind.getIndicatorName());
                        rankVO.setCoreIndicatorValue(ind.getActualValue());
                        break;
                    }
                }
                rankingList.add(rankVO);
            } catch (Exception e) {
                log.warn("计算用户 {} KPI排名失败: {}", user.getRealname(), e.getMessage());
            }
        }

        // Sort by overallRate desc and assign ranks
        rankingList.sort((a, b) -> Double.compare(
                b.getOverallRate() != null ? b.getOverallRate() : 0,
                a.getOverallRate() != null ? a.getOverallRate() : 0));
        for (int i = 0; i < rankingList.size(); i++) {
            rankingList.get(i).setRank(i + 1);
        }
        return rankingList;
    }

    @Override
    public KpiOverviewVO getKpiOverview(String periodType, Integer year, Integer month) {
        KpiOverviewVO vo = new KpiOverviewVO();
        String period;
        if ("QUARTER".equals(periodType)) {
            int q = ((month - 1) / 3) + 1;
            period = year + "-Q" + q;
        } else {
            period = String.format("%d-%02d", year, month);
        }
        vo.setPeriod(period);
        vo.setPeriodType(periodType);

        String[] roleKeys = {"recruitment_manager", "operation_manager", "finance_manager", "property_supervisor"};
        List<KpiOverviewVO.RoleSummary> summaries = new ArrayList<>();

        for (String roleKey : roleKeys) {
            if (!kpiCalculatorFactory.hasCalculator(roleKey)) continue;
            SysRole role = sysRoleMapper.selectRoleByKey(roleKey);
            List<SysUser> users = sysUserMapper.selectUsersByRoleId(role.getId());

            KpiOverviewVO.RoleSummary summary = new KpiOverviewVO.RoleSummary();
            summary.setRoleKey(roleKey);
            summary.setRoleName(role != null ? role.getRoleName() : roleKey);
            summary.setTeamSize(users != null ? users.size() : 0);

            if (users != null && !users.isEmpty()) {
                double totalRate = 0;
                int passed = 0;
                String bestName = "";
                double bestRateVal = -1;
                List<KpiOverviewVO.CoreIndicator> coreIndicators = new ArrayList<>();

                for (SysUser user : users) {
                    try {
                        KpiCalculator calc = kpiCalculatorFactory.getCalculator(roleKey);
                        List<KpiIndicatorVO> indicators = calc.calculate(user.getId(), user.getUsername(), periodType, year, month);
                        double rate = calculateOverallRate(indicators);
                        totalRate += rate;
                        if (rate >= 80) passed++;
                        if (rate > bestRateVal) {
                            bestRateVal = rate;
                            bestName = user.getRealname();
                        }
                        // Collect core indicators from first user
                        if (coreIndicators.isEmpty()) {
                            for (KpiIndicatorVO ind : indicators) {
                                KpiOverviewVO.CoreIndicator ci = new KpiOverviewVO.CoreIndicator();
                                ci.setName(ind.getIndicatorName());
                                ci.setValue(ind.getActualValue());
                                ci.setUnit(ind.getUnit());
                                coreIndicators.add(ci);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("计算角色 {} 用户 {} 总览KPI失败: {}", roleKey, user.getRealname(), e.getMessage());
                    }
                }
                summary.setOverallRate(users.isEmpty() ? 0 : Math.round(totalRate / users.size() * 10.0) / 10.0);
                summary.setTeamPassed(passed);
                summary.setBestPerformer(bestName);
                summary.setBestRate(bestRateVal > 0 ? Math.round(bestRateVal * 10.0) / 10.0 : 0);
                summary.setCoreIndicators(coreIndicators);
            }
            summaries.add(summary);
        }
        vo.setRoleSummaries(summaries);
        return vo;
    }

    private double calculateOverallRate(List<KpiIndicatorVO> indicators) {
        double totalRate = 0;
        int count = 0;
        for (KpiIndicatorVO ind : indicators) {
            if ("overall_achievement".equals(ind.getIndicatorKey())) continue;
            if (ind.getAchievementRate() != null) {
                totalRate += ind.getAchievementRate();
                count++;
            }
        }
        return count > 0 ? Math.round(totalRate / count * 10.0) / 10.0 : 0;
    }
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IReportService.java backend/src/main/java/com/mallmanagesystem/service/impl/ReportServiceImpl.java
git commit -m "feat: add KPI personal, ranking, overview service methods"
```

---

## Task 6: Add Controller Endpoints

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/ReportController.java`

- [ ] **Step 1: Add imports and endpoints**

Add imports:

```java
import com.mallmanagesystem.vo.report.KpiPersonalVO;
import com.mallmanagesystem.vo.report.KpiRankingVO;
import com.mallmanagesystem.vo.report.KpiOverviewVO;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.mallmanagesystem.entity.SysUser;
```

Add 3 endpoints after the existing advertising endpoints:

```java
    // ==================== KPI考核报表 ====================

    /**
     * 个人KPI
     */
    @GetMapping("/kpi/personal")
    @PreAuthorize("hasAuthority('report:kpi:list')")
    public Result<KpiPersonalVO> getKpiPersonal(
            @RequestParam String roleKey,
            @RequestParam(required = false) Long userId,
            @RequestParam String periodType,
            @RequestParam Integer year,
            @RequestParam Integer month) {
        try {
            // Non-admin: force to their own role
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            // TODO: check if admin, otherwise override roleKey from user's actual role
            if (userId == null) {
                // Use current user's ID
                Object principal = auth.getPrincipal();
                if (principal instanceof SysUser) {
                    userId = ((SysUser) principal).getId();
                }
            }
            return Result.success(reportService.getKpiPersonal(roleKey, userId, periodType, year, month));
        } catch (Exception e) {
            log.error("查询个人KPI失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 团队排名
     */
    @GetMapping("/kpi/ranking")
    @PreAuthorize("hasAuthority('report:kpi:list')")
    public Result<List<KpiRankingVO>> getKpiRanking(
            @RequestParam String roleKey,
            @RequestParam String periodType,
            @RequestParam Integer year,
            @RequestParam Integer month) {
        try {
            return Result.success(reportService.getKpiRanking(roleKey, periodType, year, month));
        } catch (Exception e) {
            log.error("查询KPI团队排名失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 管理层总览
     */
    @GetMapping("/kpi/overview")
    @PreAuthorize("hasAuthority('report:kpi:list')")
    public Result<KpiOverviewVO> getKpiOverview(
            @RequestParam String periodType,
            @RequestParam Integer year,
            @RequestParam Integer month) {
        try {
            return Result.success(reportService.getKpiOverview(periodType, year, month));
        } catch (Exception e) {
            log.error("查询KPI管理层总览失败", e);
            return Result.error(e.getMessage());
        }
    }
```

- [ ] **Step 2: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/ReportController.java
git commit -m "feat: add KPI assessment report controller endpoints"
```

---

## Task 7: Backend Compile Check

- [ ] **Step 1: Kill existing Java processes**

```bash
powershell -Command "Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force"
```

- [ ] **Step 2: Clean and compile**

```bash
cd backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && rm -rf target && mvn compile -q 2>&1 | tail -30
```

- [ ] **Step 3: Fix any compilation errors** — check missing imports, type mismatches, Java 8 compatibility. Common issues:
  - `List.of()` not available in Java 8, use `new ArrayList<>()` or `Collections.singletonList()`
  - `var` not available, use explicit types
  - Ensure all method signatures match between interface and implementation

- [ ] **Step 4: Commit any fixes**

```bash
git add -A && git commit -m "fix: resolve KPI report compilation errors"
```

---

## Task 8: Frontend API Functions + i18n

**Files:**
- Modify: `frontend/src/api/report/index.js`
- Modify: `frontend/src/locales/zh-CN/report.js`
- Modify: `frontend/src/locales/en-US/report.js`

- [ ] **Step 1: Add API functions to report/index.js**

Append before the end of file:

```javascript
// ==================== KPI考核报表 ====================

/**
 * 个人KPI
 */
export function getKpiPersonal(params) {
  return request({
    url: '/report/kpi/personal',
    method: 'get',
    params
  })
}

/**
 * 团队排名
 */
export function getKpiRanking(params) {
  return request({
    url: '/report/kpi/ranking',
    method: 'get',
    params
  })
}

/**
 * 管理层总览
 */
export function getKpiOverview(params) {
  return request({
    url: '/report/kpi/overview',
    method: 'get',
    params
  })
}
```

- [ ] **Step 2: Add i18n keys to zh-CN/report.js**

Append a new `kpi` section inside the `report` object:

```javascript
    // KPI考核报表
    kpi: {
      title: 'KPI考核报表',
      personalTitle: '个人KPI',
      rankingTitle: '团队排名',
      overviewTitle: '管理层总览',
      periodType: '考核周期',
      monthly: '月度',
      quarterly: '季度',
      year: '年份',
      month: '月份',
      quarter: '季度',
      selectUser: '选择人员',
      allUsers: '全部',
      targetValue: '目标值',
      actualValue: '实际值',
      achievementRate: '达成率',
      status: '状态',
      overallAchievement: '综合达成率',
      rank: '排名',
      userName: '姓名',
      coreIndicator: '核心指标',
      export: '导出报表',
      noData: '暂无数据',
      roleTabs: {
        overview: '总览',
        recruitment: '招商经理',
        operation: '运营经理',
        finance: '财务经理',
        property: '物业主管'
      },
      statusGreen: '达标',
      statusWarning: '预警',
      statusRed: '未达标',
      overviewCard: {
        teamSize: '团队人数',
        passed: '达标人数',
        bestPerformer: '最佳员工',
        bestRate: '最高达成率'
      }
    }
```

- [ ] **Step 3: Add i18n keys to en-US/report.js**

Append the same structure with English translations:

```javascript
    kpi: {
      title: 'KPI Assessment',
      personalTitle: 'Personal KPI',
      rankingTitle: 'Team Ranking',
      overviewTitle: 'Management Overview',
      periodType: 'Period',
      monthly: 'Monthly',
      quarterly: 'Quarterly',
      year: 'Year',
      month: 'Month',
      quarter: 'Quarter',
      selectUser: 'Select User',
      allUsers: 'All',
      targetValue: 'Target',
      actualValue: 'Actual',
      achievementRate: 'Achievement',
      status: 'Status',
      overallAchievement: 'Overall Achievement',
      rank: 'Rank',
      userName: 'Name',
      coreIndicator: 'Core Indicator',
      export: 'Export',
      noData: 'No Data',
      roleTabs: {
        overview: 'Overview',
        recruitment: 'Recruitment',
        operation: 'Operations',
        finance: 'Finance',
        property: 'Property'
      },
      statusGreen: 'On Track',
      statusWarning: 'Warning',
      statusRed: 'At Risk',
      overviewCard: {
        teamSize: 'Team Size',
        passed: 'Passed',
        bestPerformer: 'Best Performer',
        bestRate: 'Best Rate'
      }
    }
```

- [ ] **Step 4: Commit**

```bash
git add frontend/src/api/report/index.js frontend/src/locales/zh-CN/report.js frontend/src/locales/en-US/report.js
git commit -m "feat: add KPI report API functions and i18n"
```

---

## Task 9: Create KpiCard Component

**Files:**
- Create: `frontend/src/views/report/kpi/components/KpiCard.vue`

- [ ] **Step 1: Create KpiCard.vue**

```vue
<template>
  <div class="kpi-card" :class="statusClass">
    <div class="kpi-card__header">
      <span class="kpi-card__name">{{ indicator.indicatorName }}</span>
    </div>
    <div class="kpi-card__value">
      {{ formatValue(indicator.actualValue) }}
    </div>
    <div class="kpi-card__target">
      {{ t('report.kpi.targetValue') }}: {{ indicator.targetValue != null ? formatValue(indicator.targetValue) : '—' }}
    </div>
    <div class="kpi-card__progress">
      <div class="kpi-card__progress-bar">
        <div
          class="kpi-card__progress-fill"
          :style="{ width: progressWidth + '%', backgroundColor: progressColor }"
        />
      </div>
    </div>
    <div class="kpi-card__rate" :style="{ color: progressColor }">
      {{ indicator.achievementRate != null ? indicator.achievementRate.toFixed(1) + '%' : '—' }}
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  indicator: {
    type: Object,
    required: true
  }
})

const statusClass = computed(() => {
  if (!props.indicator.achievementRate) return ''
  const rate = props.indicator.achievementRate
  if (rate >= 100) return 'status--green'
  if (rate >= 80) return 'status--yellow'
  return 'status--red'
})

const progressWidth = computed(() => {
  if (!props.indicator.achievementRate) return 0
  return Math.min(props.indicator.achievementRate, 150)
})

const progressColor = computed(() => {
  if (!props.indicator.achievementRate) return '#c0c4cc'
  const rate = props.indicator.achievementRate
  if (rate >= 100) return 'var(--el-color-success)'
  if (rate >= 80) return 'var(--el-color-warning)'
  return 'var(--el-color-danger)'
})

function formatValue(val) {
  if (val == null) return '—'
  const num = Number(val)
  if (Number.isInteger(num)) return num.toLocaleString()
  return num.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
</script>

<style lang="scss" scoped>
.kpi-card {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  border: 1px solid var(--el-border-color-lighter);
  transition: box-shadow 0.2s;

  &:hover {
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  }
}

.kpi-card__header {
  margin-bottom: 8px;
}

.kpi-card__name {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.kpi-card__value {
  font-size: 28px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  margin-bottom: 4px;
}

.kpi-card__target {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  margin-bottom: 8px;
}

.kpi-card__progress-bar {
  height: 6px;
  background: var(--el-fill-color-light);
  border-radius: 3px;
  overflow: hidden;
}

.kpi-card__progress-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s ease;
}

.kpi-card__rate {
  font-size: 12px;
  margin-top: 4px;
  font-weight: 600;
}
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/report/kpi/components/KpiCard.vue
git commit -m "feat: add KpiCard component"
```

---

## Task 10: Create KpiCardGrid Component

**Files:**
- Create: `frontend/src/views/report/kpi/components/KpiCardGrid.vue`

- [ ] **Step 1: Create KpiCardGrid.vue**

```vue
<template>
  <el-row :gutter="16" class="kpi-card-grid">
    <el-col
      v-for="indicator in indicators"
      :key="indicator.indicatorKey"
      :xs="12" :sm="8" :md="6"
    >
      <KpiCard :indicator="indicator" />
    </el-col>
  </el-row>
</template>

<script setup>
import KpiCard from './KpiCard.vue'

defineProps({
  indicators: {
    type: Array,
    default: () => []
  }
})
</script>

<style lang="scss" scoped>
.kpi-card-grid {
  margin-bottom: 16px;
}
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/report/kpi/components/KpiCardGrid.vue
git commit -m "feat: add KpiCardGrid component"
```

---

## Task 11: Create KpiDetailTable Component

**Files:**
- Create: `frontend/src/views/report/kpi/components/KpiDetailTable.vue`

- [ ] **Step 1: Create KpiDetailTable.vue**

```vue
<template>
  <div class="kpi-detail-table">
    <div class="section-title">{{ t('report.kpi.personalTitle') }}</div>
    <el-table :data="indicators" size="small" stripe border max-height="400">
      <el-table-column prop="indicatorName" :label="t('report.kpi.status')" min-width="120">
        <template #default="{ row }">
          <span>{{ row.indicatorName }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="targetValue" :label="t('report.kpi.targetValue')" width="100" align="right">
        <template #default="{ row }">
          {{ row.targetValue != null ? row.targetValue : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="actualValue" :label="t('report.kpi.actualValue')" width="100" align="right">
        <template #default="{ row }">
          {{ row.actualValue != null ? row.actualValue : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="unit" :label="'单位'" width="70" align="center" />
      <el-table-column :label="t('report.kpi.achievementRate')" width="100" align="right">
        <template #default="{ row }">
          <span :class="getStatusClass(row.achievementRate)">
            {{ row.achievementRate != null ? row.achievementRate.toFixed(1) + '%' : '—' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column :label="t('report.kpi.status')" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.achievementRate)" size="small">
            {{ getStatusLabel(row.achievementRate) }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  indicators: {
    type: Array,
    default: () => []
  }
})

function getStatusClass(rate) {
  if (rate == null) return ''
  if (rate >= 100) return 'status-green'
  if (rate >= 80) return 'status-yellow'
  return 'status-red'
}

function getStatusType(rate) {
  if (rate == null) return 'info'
  if (rate >= 100) return 'success'
  if (rate >= 80) return 'warning'
  return 'danger'
}

function getStatusLabel(rate) {
  if (rate == null) return '—'
  if (rate >= 100) return t('report.kpi.statusGreen')
  if (rate >= 80) return t('report.kpi.statusWarning')
  return t('report.kpi.statusRed')
}
</script>

<style lang="scss" scoped>
.section-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--el-text-color-primary);
}

.status-green { color: var(--el-color-success); font-weight: 600; }
.status-yellow { color: var(--el-color-warning); font-weight: 600; }
.status-red { color: var(--el-color-danger); font-weight: 600; }
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/report/kpi/components/KpiDetailTable.vue
git commit -m "feat: add KpiDetailTable component"
```

---

## Task 12: Create KpiRankingTable Component

**Files:**
- Create: `frontend/src/views/report/kpi/components/KpiRankingTable.vue`

- [ ] **Step 1: Create KpiRankingTable.vue**

```vue
<template>
  <div class="kpi-ranking-table">
    <div class="section-title">{{ t('report.kpi.rankingTitle') }}</div>
    <el-table :data="rankingList" size="small" stripe border max-height="400">
      <el-table-column prop="rank" :label="t('report.kpi.rank')" width="60" align="center">
        <template #default="{ row }">
          <span :class="getRankClass(row.rank)">{{ row.rank }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="userName" :label="t('report.kpi.userName')" min-width="80" />
      <el-table-column prop="coreIndicatorValue" :label="t('report.kpi.coreIndicator')" width="100" align="right">
        <template #default="{ row }">
          {{ row.coreIndicatorValue != null ? row.coreIndicatorValue : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="overallRate" :label="t('report.kpi.overallAchievement')" width="120" align="right">
        <template #default="{ row }">
          <span :class="getStatusClass(row.overallRate)">
            {{ row.overallRate != null ? row.overallRate.toFixed(1) + '%' : '—' }}
          </span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  rankingList: {
    type: Array,
    default: () => []
  }
})

function getRankClass(rank) {
  if (rank === 1) return 'rank-gold'
  if (rank === 2) return 'rank-silver'
  if (rank === 3) return 'rank-bronze'
  return ''
}

function getStatusClass(rate) {
  if (rate == null) return ''
  if (rate >= 100) return 'status-green'
  if (rate >= 80) return 'status-yellow'
  return 'status-red'
}
</script>

<style lang="scss" scoped>
.section-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--el-text-color-primary);
}

.rank-gold { color: #f59e0b; font-weight: 700; }
.rank-silver { color: #94a3b8; font-weight: 700; }
.rank-bronze { color: #c2884e; font-weight: 700; }

.status-green { color: var(--el-color-success); font-weight: 600; }
.status-yellow { color: var(--el-color-warning); font-weight: 600; }
.status-red { color: var(--el-color-danger); font-weight: 600; }
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/report/kpi/components/KpiRankingTable.vue
git commit -m "feat: add KpiRankingTable component"
```

---

## Task 13: Create KpiOverview Components

**Files:**
- Create: `frontend/src/views/report/kpi/components/KpiOverviewGrid.vue`
- Create: `frontend/src/views/report/kpi/components/KpiOverviewTable.vue`

- [ ] **Step 1: Create KpiOverviewGrid.vue**

```vue
<template>
  <el-row :gutter="16" class="kpi-overview-grid">
    <el-col
      v-for="summary in roleSummaries"
      :key="summary.roleKey"
      :xs="24" :sm="12"
    >
      <div class="overview-card">
        <div class="overview-card__header">
          <span class="overview-card__role">{{ summary.roleName }}</span>
          <span class="overview-card__rate" :class="getRateClass(summary.overallRate)">
            {{ summary.overallRate != null ? summary.overallRate.toFixed(1) + '%' : '—' }}
          </span>
        </div>
        <div class="overview-card__stats">
          <div class="stat-item">
            <span class="stat-label">{{ t('report.kpi.overviewCard.teamSize') }}</span>
            <span class="stat-value">{{ summary.teamSize || 0 }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">{{ t('report.kpi.overviewCard.passed') }}</span>
            <span class="stat-value">{{ summary.teamPassed || 0 }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">{{ t('report.kpi.overviewCard.bestPerformer') }}</span>
            <span class="stat-value">{{ summary.bestPerformer || '—' }}</span>
          </div>
        </div>
      </div>
    </el-col>
  </el-row>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  roleSummaries: {
    type: Array,
    default: () => []
  }
})

function getRateClass(rate) {
  if (rate == null) return ''
  if (rate >= 100) return 'rate-green'
  if (rate >= 80) return 'rate-yellow'
  return 'rate-red'
}
</script>

<style lang="scss" scoped>
.overview-card {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  border: 1px solid var(--el-border-color-lighter);
  margin-bottom: 16px;
}

.overview-card__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.overview-card__role {
  font-size: 15px;
  font-weight: 600;
}

.overview-card__rate {
  font-size: 20px;
  font-weight: 700;
}

.rate-green { color: var(--el-color-success); }
.rate-yellow { color: var(--el-color-warning); }
.rate-red { color: var(--el-color-danger); }

.overview-card__stats {
  display: flex;
  gap: 24px;
}

.stat-item {
  display: flex;
  flex-direction: column;
}

.stat-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.stat-value {
  font-size: 14px;
  font-weight: 600;
}
</style>
```

- [ ] **Step 2: Create KpiOverviewTable.vue**

```vue
<template>
  <div class="kpi-overview-table">
    <div class="section-title">{{ t('report.kpi.overviewTitle') }}</div>
    <el-table :data="roleSummaries" size="small" stripe border>
      <el-table-column prop="roleName" :label="t('report.kpi.roleTabs.overview')" min-width="100" />
      <el-table-column prop="teamSize" :label="t('report.kpi.overviewCard.teamSize')" width="90" align="center" />
      <el-table-column prop="teamPassed" :label="t('report.kpi.overviewCard.passed')" width="90" align="center" />
      <el-table-column prop="overallRate" :label="t('report.kpi.overallAchievement')" width="120" align="right">
        <template #default="{ row }">
          <span :class="getRateClass(row.overallRate)">
            {{ row.overallRate != null ? row.overallRate.toFixed(1) + '%' : '—' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="bestPerformer" :label="t('report.kpi.overviewCard.bestPerformer')" width="100" />
      <el-table-column prop="bestRate" :label="t('report.kpi.overviewCard.bestRate')" width="100" align="right">
        <template #default="{ row }">
          {{ row.bestRate != null ? row.bestRate.toFixed(1) + '%' : '—' }}
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  roleSummaries: {
    type: Array,
    default: () => []
  }
})

function getRateClass(rate) {
  if (rate == null) return ''
  if (rate >= 100) return 'rate-green'
  if (rate >= 80) return 'rate-yellow'
  return 'rate-red'
}
</script>

<style lang="scss" scoped>
.section-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--el-text-color-primary);
}

.rate-green { color: var(--el-color-success); font-weight: 600; }
.rate-yellow { color: var(--el-color-warning); font-weight: 600; }
.rate-red { color: var(--el-color-danger); font-weight: 600; }
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/report/kpi/components/KpiOverviewGrid.vue frontend/src/views/report/kpi/components/KpiOverviewTable.vue
git commit -m "feat: add KpiOverview grid and table components"
```

---

## Task 14: Create Main KPI Page (index.vue)

**Files:**
- Create: `frontend/src/views/report/kpi/index.vue`

- [ ] **Step 1: Create index.vue**

```vue
<template>
  <div class="kpi-assessment-page" v-loading="loading">
    <!-- 筛选条件 -->
    <div class="filter-section">
      <!-- 角色 Tab -->
      <el-tabs v-model="activeRole" @tab-change="handleRoleChange">
        <el-tab-pane v-if="isAdmin" :label="t('report.kpi.roleTabs.overview')" name="overview" />
        <el-tab-pane :label="t('report.kpi.roleTabs.recruitment')" name="recruitment_manager" />
        <el-tab-pane :label="t('report.kpi.roleTabs.operation')" name="operation_manager" />
        <el-tab-pane :label="t('report.kpi.roleTabs.finance')" name="finance_manager" />
        <el-tab-pane :label="t('report.kpi.roleTabs.property')" name="property_supervisor" />
      </el-tabs>

      <div class="filter-controls">
        <!-- 周期类型 -->
        <el-radio-group v-model="periodType" size="small" @change="handlePeriodTypeChange">
          <el-radio-button label="MONTH">{{ t('report.kpi.monthly') }}</el-radio-button>
          <el-radio-button label="QUARTER">{{ t('report.kpi.quarterly') }}</el-radio-button>
        </el-radio-group>

        <!-- 年份 -->
        <el-date-picker
          v-model="selectedYear"
          type="year"
          :placeholder="t('report.kpi.year')"
          size="small"
          style="width: 120px"
          @change="handleDateChange"
        />

        <!-- 月份/季度 -->
        <el-select
          v-if="periodType === 'MONTH'"
          v-model="selectedMonth"
          :placeholder="t('report.kpi.month')"
          size="small"
          style="width: 90px"
          @change="handleDateChange"
        >
          <el-option v-for="m in 12" :key="m" :label="m + '月'" :value="m" />
        </el-select>

        <el-select
          v-else
          v-model="selectedQuarter"
          :placeholder="t('report.kpi.quarter')"
          size="small"
          style="width: 100px"
          @change="handleQuarterChange"
        >
          <el-option label="Q1 (1-3月)" :value="1" />
          <el-option label="Q2 (4-6月)" :value="4" />
          <el-option label="Q3 (7-9月)" :value="7" />
          <el-option label="Q4 (10-12月)" :value="10" />
        </el-select>

        <!-- 人员下拉 (非总览) -->
        <el-select
          v-if="activeRole !== 'overview'"
          v-model="selectedUserId"
          :placeholder="t('report.kpi.selectUser')"
          size="small"
          style="width: 140px"
          clearable
          @change="loadPersonalData"
        >
          <el-option :label="t('report.kpi.allUsers')" :value="null" />
          <el-option
            v-for="user in teamUsers"
            :key="user.userId"
            :label="user.userName"
            :value="user.userId"
          />
        </el-select>

        <!-- 导出 -->
        <el-button size="small" @click="handleExport">
          <Icon name="Download" :size="14" style="margin-right: 4px" />
          {{ t('report.kpi.export') }}
        </el-button>
      </div>
    </div>

    <!-- 管理层总览 -->
    <template v-if="activeRole === 'overview'">
      <KpiOverviewGrid :role-summaries="overviewData.roleSummaries || []" />
      <KpiOverviewTable :role-summaries="overviewData.roleSummaries || []" />
    </template>

    <!-- 个人KPI视图 -->
    <template v-else>
      <!-- KPI卡片 -->
      <KpiCardGrid :indicators="personalData.indicators || []" />

      <!-- 双栏：明细 + 排名 -->
      <el-row :gutter="16">
        <el-col :xs="24" :lg="14">
          <KpiDetailTable :indicators="personalData.indicators || []" />
        </el-col>
        <el-col :xs="24" :lg="10">
          <KpiRankingTable :ranking-list="rankingList" />
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getKpiPersonal, getKpiRanking, getKpiOverview } from '@/api/report'
import KpiCardGrid from './components/KpiCardGrid.vue'
import KpiDetailTable from './components/KpiDetailTable.vue'
import KpiRankingTable from './components/KpiRankingTable.vue'
import KpiOverviewGrid from './components/KpiOverviewGrid.vue'
import KpiOverviewTable from './components/KpiOverviewTable.vue'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()

const loading = ref(false)
const activeRole = ref('recruitment_manager')
const periodType = ref('MONTH')
const selectedYear = ref(new Date())
const selectedMonth = ref(new Date().getMonth() + 1)
const selectedQuarter = ref(Math.floor(new Date().getMonth() / 3) * 3 + 1)
const selectedUserId = ref(null)

const personalData = ref({})
const rankingList = ref([])
const overviewData = ref({})
const teamUsers = ref([])

const isAdmin = computed(() => {
  return userStore.roles && userStore.roles.includes('admin')
})

const year = computed(() => selectedYear.value ? new Date(selectedYear.value).getFullYear() : new Date().getFullYear())

const month = computed(() => {
  if (periodType.value === 'QUARTER') return selectedQuarter.value
  return selectedMonth.value
})

onMounted(() => {
  if (isAdmin.value) {
    activeRole.value = 'overview'
  } else {
    // Set activeRole based on user's actual role
    const roleMap = {
      recruitment_manager: 'recruitment_manager',
      operation_manager: 'operation_manager',
      finance_manager: 'finance_manager',
      property_supervisor: 'property_supervisor'
    }
    const userRole = userStore.roles && userStore.roles.find(r => roleMap[r])
    activeRole.value = userRole || 'recruitment_manager'
  }
  loadData()
})

function handleRoleChange() {
  selectedUserId.value = null
  loadData()
}

function handlePeriodTypeChange() {
  loadData()
}

function handleDateChange() {
  loadData()
}

function handleQuarterChange() {
  loadData()
}

async function loadData() {
  if (activeRole.value === 'overview') {
    loadOverviewData()
  } else {
    loadRankingData()
    loadPersonalData()
  }
}

async function loadPersonalData() {
  if (activeRole.value === 'overview') return
  loading.value = true
  try {
    const res = await getKpiPersonal({
      roleKey: activeRole.value,
      userId: selectedUserId.value || undefined,
      periodType: periodType.value,
      year: year.value,
      month: month.value
    })
    if (res.code === 200) {
      personalData.value = res.data || {}
    }
  } catch (e) {
    console.error('Load personal KPI failed:', e)
  } finally {
    loading.value = false
  }
}

async function loadRankingData() {
  if (activeRole.value === 'overview') return
  try {
    const res = await getKpiRanking({
      roleKey: activeRole.value,
      periodType: periodType.value,
      year: year.value,
      month: month.value
    })
    if (res.code === 200) {
      rankingList.value = res.data || []
      teamUsers.value = rankingList.value.map(r => ({
        userId: r.userId,
        userName: r.userName
      }))
    }
  } catch (e) {
    console.error('Load ranking failed:', e)
  }
}

async function loadOverviewData() {
  loading.value = true
  try {
    const res = await getKpiOverview({
      periodType: periodType.value,
      year: year.value,
      month: month.value
    })
    if (res.code === 200) {
      overviewData.value = res.data || {}
    }
  } catch (e) {
    console.error('Load overview failed:', e)
  } finally {
    loading.value = false
  }
}

function handleExport() {
  ElMessage.info('导出功能开发中')
}
</script>

<style lang="scss" scoped>
.kpi-assessment-page {
  padding: 16px;
}

.filter-section {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 16px;
  border: 1px solid var(--el-border-color-lighter);
}

.filter-controls {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
  flex-wrap: wrap;
}
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/report/kpi/index.vue
git commit -m "feat: add KPI assessment report main page"
```

---

## Task 15: Add Menu SQL + Final Verification

**Files:**
- SQL script for menu registration

- [ ] **Step 1: Verify menu insertion**

The menu should be added under 报表中心 (parent_id=60). Execute this SQL via the database admin:

```sql
-- KPI考核报表菜单（在报表中心目录下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, visible, status, sort, icon, deleted, create_time)
VALUES (6060, 60, 'KPI考核报表', 'kpi-assessment', 'report/kpi/index', 'C', 'report:kpi:list', 1, 1, 60, NULL, 0, NOW());
```

Also add the button permission for export:

```sql
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, visible, status, sort, icon, deleted, create_time)
VALUES (6061, 6060, '导出KPI', '', '', 'F', 'report:kpi:export', 1, 1, 1, NULL, 0, NOW());
```

- [ ] **Step 2: Assign permissions to admin role**

```sql
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 6060);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 6061);
```

- [ ] **Step 3: Verify backend compiles**

```bash
cd backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```

- [ ] **Step 4: Verify frontend builds**

```bash
cd frontend && npx vite build --mode development 2>&1 | tail -20
```

- [ ] **Step 5: Final commit**

```bash
git add -A
git commit -m "feat: complete KPI assessment report module"
```

---

## Self-Review Checklist

- [ ] **Spec coverage:** Each KPI indicator from the spec (招商8项, 运营6项, 财务6项, 物业6项) has a corresponding SQL query and calculator method
- [ ] **Placeholder scan:** No TBD/TODO/fill-in-later in any step
- [ ] **Type consistency:** All VO field names match between frontend components and backend responses; `roleKey` values consistent (`property_supervisor` not `property`)
- [ ] **Java 8 compat:** No `List.of()`, `var`, text blocks, switch expressions
- [ ] **Database field names:** Verified `create_by` (username) vs `sign_person_id` (userId) vs `assigned_to` (userId) vs `negotiator` (username)
- [ ] **plan_dept_target department values:** `INVESTMENT`, `OPERATION`, `FINANCE` match what's in the database
