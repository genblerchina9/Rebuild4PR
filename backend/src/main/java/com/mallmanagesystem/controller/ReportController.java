package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IReportService;
import com.mallmanagesystem.vo.report.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.mallmanagesystem.entity.SysUser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import java.time.LocalDate;
import javax.servlet.http.HttpServletResponse;

/**
 * 报表中心Controller
 */
@Slf4j
@RestController
@RequestMapping("/report")
@RequiredArgsConstructor
public class ReportController {

    private final IReportService reportService;

    /**
     * 铺位台账总览
     */
    @GetMapping("/asset/shop-ledger")
    @PreAuthorize("hasAuthority('report:asset:ledger')")
    public Result<Map<String, Object>> getShopLedger(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String businessType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String progressStatus,
            @RequestParam(required = false) String keyword) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            if (businessType != null && !businessType.isEmpty()) params.put("businessType", businessType);
            if (status != null && !status.isEmpty()) params.put("status", status);
            if (progressStatus != null && !progressStatus.isEmpty()) params.put("progressStatus", progressStatus);
            if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
            return Result.success(reportService.getShopLedger(params));
        } catch (Exception e) {
            log.error("查询铺位台账失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 出租率分析
     */
    @GetMapping("/asset/lease-rate")
    @PreAuthorize("hasAuthority('report:asset:leaseRate')")
    public Result<Map<String, Object>> getLeaseRateAnalysis(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String businessType) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            if (businessType != null && !businessType.isEmpty()) params.put("businessType", businessType);
            return Result.success(reportService.getLeaseRateAnalysis(params));
        } catch (Exception e) {
            log.error("查询出租率分析失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 空置铺位明细
     */
    @GetMapping("/asset/vacant-shops")
    @PreAuthorize("hasAuthority('report:asset:leaseRate')")
    public Result<List<Map<String, Object>>> getVacantShops(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String businessType) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            if (businessType != null && !businessType.isEmpty()) params.put("businessType", businessType);
            return Result.success(reportService.getVacantShops(params));
        } catch (Exception e) {
            log.error("查询空置铺位明细失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 合同到期预警
     */
    @GetMapping("/asset/contract-expiry")
    @PreAuthorize("hasAuthority('report:asset:expiry')")
    public Result<Map<String, Object>> getContractExpiry(
            @RequestParam(required = false) Integer withinDays,
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String businessType) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (withinDays != null) params.put("withinDays", withinDays);
            if (buildingId != null) params.put("buildingId", buildingId);
            if (businessType != null && !businessType.isEmpty()) params.put("businessType", businessType);
            return Result.success(reportService.getContractExpiry(params));
        } catch (Exception e) {
            log.error("查询合同到期预警失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 招商进度总览
     */
    @GetMapping("/leasing/progress")
    @PreAuthorize("hasAuthority('report:leasing:progress')")
    public Result<LeasingProgressVO> getLeasingProgress(
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getLeasingProgress(params));
        } catch (Exception e) {
            log.error("查询招商进度总览失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 租金收入月报
     */
    @GetMapping("/finance/revenue-monthly")
    @PreAuthorize("hasAuthority('report:finance:revenue')")
    public Result<RevenueMonthlyVO> getRevenueMonthly(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth,
            @RequestParam(required = false) Long buildingId) {
        try {
            return Result.success(reportService.getRevenueMonthly(startMonth, endMonth, buildingId));
        } catch (Exception e) {
            log.error("查询租金收入月报失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 收缴率与欠租预警
     */
    @GetMapping("/finance/collection-alert")
    @PreAuthorize("hasAuthority('report:finance:collection')")
    public Result<CollectionAlertVO> getCollectionAlert(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String currentMonth) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getCollectionAlert(params));
        } catch (Exception e) {
            log.error("查询收缴预警失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 营运报表 ====================

    /**
     * 总经理驾驶舱 - 综合KPI
     */
    @GetMapping("/dashboard/kpi")
    @PreAuthorize("hasAuthority('report:dashboard:view')")
    public Result<Map<String, Object>> getDashboardKPI(
            @RequestParam(required = false) String currentMonth) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (currentMonth != null && !currentMonth.isEmpty()) params.put("currentMonth", currentMonth);
            return Result.success(reportService.getDashboardKPI(params));
        } catch (Exception e) {
            log.error("查询总经理驾驶舱KPI失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 销售坪效分析
     */
    @GetMapping("/operation/sales-efficiency")
    @PreAuthorize("hasAuthority('report:operation:salesEfficiency')")
    public Result<SalesEfficiencyVO> getSalesEfficiency(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth) {
        try {
            return Result.success(reportService.getSalesEfficiency(startMonth, endMonth));
        } catch (Exception e) {
            log.error("查询销售坪效分析失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 租户经营异动监控
     */
    @GetMapping("/operation/merchant-anomaly")
    @PreAuthorize("hasAuthority('report:operation:merchantAnomaly')")
    public Result<MerchantAnomalyVO> getMerchantAnomaly(
            @RequestParam(required = false) String currentMonth) {
        try {
            return Result.success(reportService.getMerchantAnomaly(currentMonth));
        } catch (Exception e) {
            log.error("查询租户异动监控失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 意向转化漏斗
     */
    @GetMapping("/leasing/conversion-funnel")
    @PreAuthorize("hasAuthority('report:leasing:funnel')")
    public Result<ConversionFunnelVO> getConversionFunnel(
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getConversionFunnel(params));
        } catch (Exception e) {
            log.error("查询意向转化漏斗失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 品牌与业态结构
     */
    @GetMapping("/leasing/brand-structure")
    @PreAuthorize("hasAuthority('report:leasing:brand')")
    public Result<BrandStructureVO> getBrandStructure(
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getBrandStructure(params));
        } catch (Exception e) {
            log.error("查询品牌与业态结构失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 业态规划及落位分析
     */
    @GetMapping("/leasing/planning-analysis")
    @PreAuthorize("hasAuthority('report:leasing:planning')")
    public Result<PlanningAnalysisVO> getPlanningAnalysis(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Integer year) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            params.put("year", year != null ? year : LocalDate.now().getYear());
            return Result.success(reportService.getPlanningAnalysis(params));
        } catch (Exception e) {
            log.error("查询业态规划与落位分析失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 销售额统计
     */
    @GetMapping("/operation/sales-statistics")
    @PreAuthorize("hasAuthority('report:operation:sales')")
    public Result<SalesStatisticsVO> getSalesStatistics(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth) {
        try {
            return Result.success(reportService.getSalesStatistics(startMonth, endMonth));
        } catch (Exception e) {
            log.error("查询销售额统计失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 开业筹备进度
     */
    @GetMapping("/operation/opening-progress")
    @PreAuthorize("hasAuthority('report:operation:opening')")
    public Result<OpeningProgressVO> getOpeningProgress(
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getOpeningProgress(params));
        } catch (Exception e) {
            log.error("查询开业筹备进度失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 物业工单报表 ==========

    /**
     * 物业工单统计
     */
    @GetMapping("/property/work-order-statistics")
    @PreAuthorize("hasAuthority('report:property:workOrder')")
    public Result<WorkOrderStatisticsVO> getWorkOrderStatistics(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            if (startDate != null && !startDate.isEmpty()) params.put("startDate", startDate);
            if (endDate != null && !endDate.isEmpty()) params.put("endDate", endDate);
            return Result.success(reportService.getWorkOrderStatistics(params));
        } catch (Exception e) {
            log.error("查询物业工单统计失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 物业工单分布分析
     */
    @GetMapping("/property/work-order-distribution")
    @PreAuthorize("hasAuthority('report:property:workOrder')")
    public Result<WorkOrderDistributionVO> getWorkOrderDistribution(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            if (startDate != null && !startDate.isEmpty()) params.put("startDate", startDate);
            if (endDate != null && !endDate.isEmpty()) params.put("endDate", endDate);
            return Result.success(reportService.getWorkOrderDistribution(params));
        } catch (Exception e) {
            log.error("查询物业工单分布失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 物业工单效率分析
     */
    @GetMapping("/property/work-order-efficiency")
    @PreAuthorize("hasAuthority('report:property:workOrder')")
    public Result<WorkOrderEfficiencyVO> getWorkOrderEfficiency(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            if (startDate != null && !startDate.isEmpty()) params.put("startDate", startDate);
            if (endDate != null && !endDate.isEmpty()) params.put("endDate", endDate);
            return Result.success(reportService.getWorkOrderEfficiency(params));
        } catch (Exception e) {
            log.error("查询物业工单效率失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 广告位经营概览
     */
    @GetMapping("/property/advertising-overview")
    @PreAuthorize("hasAuthority('report:property:advertising')")
    public Result<AdvertisingOverviewVO> getAdvertisingOverview(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            return Result.success(reportService.getAdvertisingOverview(params));
        } catch (Exception e) {
            log.error("查询广告位经营概览失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 广告位经营分析
     */
    @GetMapping("/property/advertising-analysis")
    @PreAuthorize("hasAuthority('report:property:advertising')")
    public Result<AdvertisingAnalysisVO> getAdvertisingAnalysis(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (floorId != null) params.put("floorId", floorId);
            return Result.success(reportService.getAdvertisingAnalysis(params));
        } catch (Exception e) {
            log.error("查询广告位经营分析失败", e);
            return Result.error(e.getMessage());
        }
    }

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
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (userId == null) {
                Object principal = auth.getPrincipal();
                if (principal instanceof com.mallmanagesystem.security.LoginUser) {
                    userId = ((com.mallmanagesystem.security.LoginUser) principal).getUserId();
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

    // ==================== P0: 新增报表 ====================

    /**
     * 应收明细台账
     */
    @GetMapping("/finance/receivable-detail")
    @PreAuthorize("hasAuthority('report:finance:receivable')")
    public Result<List<Map<String, Object>>> getReceivableDetail(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String contractStatus,
            @RequestParam(required = false) String feeStatus) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (startMonth != null && !startMonth.isEmpty()) params.put("startMonth", startMonth);
            if (endMonth != null && !endMonth.isEmpty()) params.put("endMonth", endMonth);
            if (merchantId != null) params.put("merchantId", merchantId);
            if (contractStatus != null && !contractStatus.isEmpty()) params.put("contractStatus", contractStatus);
            if (feeStatus != null && !feeStatus.isEmpty()) params.put("feeStatus", feeStatus);
            return Result.success(reportService.getReceivableDetail(params));
        } catch (Exception e) {
            log.error("查询应收明细台账失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 合同台账
     */
    @GetMapping("/asset/contract-ledger")
    @PreAuthorize("hasAuthority('report:asset:contractLedger')")
    public Result<List<Map<String, Object>>> getContractLedger(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String contractStatus,
            @RequestParam(required = false) String assetType,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
            if (contractStatus != null && !contractStatus.isEmpty()) params.put("contractStatus", contractStatus);
            if (assetType != null && !assetType.isEmpty()) params.put("assetType", assetType);
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getContractLedger(params));
        } catch (Exception e) {
            log.error("查询合同台账失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 空置资产明细表
     */
    @GetMapping("/asset/vacant-asset-detail")
    @PreAuthorize("hasAuthority('report:asset:vacantAsset')")
    public Result<List<Map<String, Object>>> getVacantAssetDetail(
            @RequestParam(required = false) String assetType,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (assetType != null && !assetType.isEmpty()) params.put("assetType", assetType);
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getVacantAssetDetail(params));
        } catch (Exception e) {
            log.error("查询空置资产明细失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 账龄分析表
     */
    @GetMapping("/finance/aging-analysis")
    @PreAuthorize("hasAuthority('report:finance:aging')")
    public Result<List<Map<String, Object>>> getAgingAnalysis(
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getAgingAnalysis(params));
        } catch (Exception e) {
            log.error("查询账龄分析表失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== P1: 新增报表 ====================

    /**
     * 收款对账表
     */
    @GetMapping("/finance/payment-reconciliation")
    @PreAuthorize("hasAuthority('report:finance:reconciliation')")
    public Result<List<Map<String, Object>>> getPaymentReconciliation(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth,
            @RequestParam(required = false) Long merchantId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (startMonth != null && !startMonth.isEmpty()) params.put("startMonth", startMonth);
            if (endMonth != null && !endMonth.isEmpty()) params.put("endMonth", endMonth);
            if (merchantId != null) params.put("merchantId", merchantId);
            return Result.success(reportService.getPaymentReconciliation(params));
        } catch (Exception e) {
            log.error("查询收款对账表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 续签预警表
     */
    @GetMapping("/asset/renewal-warning")
    @PreAuthorize("hasAuthority('report:asset:renewalWarning')")
    public Result<List<Map<String, Object>>> getRenewalWarning(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String warningLevel) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (warningLevel != null && !warningLevel.isEmpty()) params.put("warningLevel", warningLevel);
            return Result.success(reportService.getRenewalWarning(params));
        } catch (Exception e) {
            log.error("查询续签预警表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 洽谈跟进明细表
     */
    @GetMapping("/leasing/negotiation-detail")
    @PreAuthorize("hasAuthority('report:leasing:negotiationDetail')")
    public Result<List<Map<String, Object>>> getNegotiationDetail(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String keyword) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (startDate != null && !startDate.isEmpty()) params.put("startDate", startDate);
            if (endDate != null && !endDate.isEmpty()) params.put("endDate", endDate);
            if (status != null && !status.isEmpty()) params.put("status", status);
            if (result != null && !result.isEmpty()) params.put("result", result);
            if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
            return Result.success(reportService.getNegotiationDetail(params));
        } catch (Exception e) {
            log.error("查询洽谈跟进明细失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 销售上报汇总表
     */
    @GetMapping("/operation/sales-summary")
    @PreAuthorize("hasAuthority('report:operation:salesSummary')")
    public Result<List<Map<String, Object>>> getSalesSummary(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth,
            @RequestParam(required = false) Long merchantId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (startMonth != null && !startMonth.isEmpty()) params.put("startMonth", startMonth);
            if (endMonth != null && !endMonth.isEmpty()) params.put("endMonth", endMonth);
            if (merchantId != null) params.put("merchantId", merchantId);
            return Result.success(reportService.getSalesSummary(params));
        } catch (Exception e) {
            log.error("查询销售上报汇总失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 工单处理明细表
     */
    @GetMapping("/property/work-order-detail")
    @PreAuthorize("hasAuthority('report:property:workOrderDetail')")
    public Result<List<Map<String, Object>>> getWorkOrderDetail(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (status != null && !status.isEmpty()) params.put("status", status);
            if (orderType != null && !orderType.isEmpty()) params.put("orderType", orderType);
            if (startDate != null && !startDate.isEmpty()) params.put("startDate", startDate);
            if (endDate != null && !endDate.isEmpty()) params.put("endDate", endDate);
            return Result.success(reportService.getWorkOrderDetail(params));
        } catch (Exception e) {
            log.error("查询工单处理明细失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== P2: 新增报表 ====================

    /**
     * 保证金台账
     */
    @GetMapping("/finance/deposit-ledger")
    @PreAuthorize("hasAuthority('report:finance:depositLedger')")
    public Result<List<Map<String, Object>>> getDepositLedger(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String depositType,
            @RequestParam(required = false) Long merchantId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
            if (status != null && !status.isEmpty()) params.put("status", status);
            if (depositType != null && !depositType.isEmpty()) params.put("depositType", depositType);
            if (merchantId != null) params.put("merchantId", merchantId);
            return Result.success(reportService.getDepositLedger(params));
        } catch (Exception e) {
            log.error("查询保证金台账失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 意向转化明细表
     */
    @GetMapping("/leasing/intention-conversion")
    @PreAuthorize("hasAuthority('report:leasing:intentionConversion')")
    public Result<List<Map<String, Object>>> getIntentionConversion(
            @RequestParam(required = false) String intentionStatus,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (intentionStatus != null && !intentionStatus.isEmpty()) params.put("intentionStatus", intentionStatus);
            if (startDate != null && !startDate.isEmpty()) params.put("startDate", startDate);
            if (endDate != null && !endDate.isEmpty()) params.put("endDate", endDate);
            if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
            return Result.success(reportService.getIntentionConversion(params));
        } catch (Exception e) {
            log.error("查询意向转化明细失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 租售比明细表
     */
    @GetMapping("/operation/rent-sales-ratio")
    @PreAuthorize("hasAuthority('report:operation:rentSalesRatio')")
    public Result<List<Map<String, Object>>> getRentSalesRatio(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (startMonth != null && !startMonth.isEmpty()) params.put("startMonth", startMonth);
            if (endMonth != null && !endMonth.isEmpty()) params.put("endMonth", endMonth);
            return Result.success(reportService.getRentSalesRatio(params));
        } catch (Exception e) {
            log.error("查询租售比明细失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 能耗公摊分摊表
     */
    @GetMapping("/property/energy-allocation")
    @PreAuthorize("hasAuthority('report:property:energyAllocation')")
    public Result<List<Map<String, Object>>> getEnergyAllocation(
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth,
            @RequestParam(required = false) String meterType,
            @RequestParam(required = false) Long buildingId) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (startMonth != null && !startMonth.isEmpty()) params.put("startMonth", startMonth);
            if (endMonth != null && !endMonth.isEmpty()) params.put("endMonth", endMonth);
            if (meterType != null && !meterType.isEmpty()) params.put("meterType", meterType);
            if (buildingId != null) params.put("buildingId", buildingId);
            return Result.success(reportService.getEnergyAllocation(params));
        } catch (Exception e) {
            log.error("查询能耗分摊表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 逾期账款明细表
     */
    @GetMapping("/finance/overdue-detail")
    @PreAuthorize("hasAuthority('report:finance:overdueDetail')")
    public Result<List<Map<String, Object>>> getOverdueDetail(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String overdueRange) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (buildingId != null) params.put("buildingId", buildingId);
            if (overdueRange != null && !overdueRange.isEmpty()) params.put("overdueRange", overdueRange);
            return Result.success(reportService.getOverdueDetail(params));
        } catch (Exception e) {
            log.error("查询逾期账款明细失败", e);
            return Result.error(e.getMessage());
        }
    }
}
