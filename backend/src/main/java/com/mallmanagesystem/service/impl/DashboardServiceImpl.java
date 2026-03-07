package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.DashboardMapper;
import com.mallmanagesystem.service.IDashboardService;
import com.mallmanagesystem.vo.DashboardOverviewVO;
import com.mallmanagesystem.vo.TodoItemVO;
import com.mallmanagesystem.vo.TodoSummaryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * 工作台服务实现
 * 聚合各业务模块数据，按角色返回工作台概览
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements IDashboardService {

    private final DashboardMapper dashboardMapper;

    /** 即将到期预警天数 */
    private static final int EXPIRING_DAYS = 30;

    @Override
    public DashboardOverviewVO getOverview(Long userId, String role, String userType) {
        DashboardOverviewVO vo = new DashboardOverviewVO();
        vo.setRole(role);

        // 如果是商户身份，返回商户 KPI 数据
        if ("MERCHANT".equals(userType)) {
            DashboardOverviewVO.KpiData kpi = buildMerchantKpiData(userId);
            vo.setKpi(kpi);
            vo.setSalesToday(kpi.getSalesToday());
            vo.setSalesMonth(kpi.getSalesMonth());
            vo.setRenovationProgress(kpi.getRenovationProgress());
            vo.setPendingTask(kpi.getPendingTask());
        } else {
            DashboardOverviewVO.KpiData kpi = buildKpiData(role);
            vo.setKpi(kpi);
        }

        Map<String, Object> chartData = buildChartData(userId, role);
        vo.setChartData(chartData);

        return vo;
    }

    @Override
    public TodoSummaryVO getTodoSummary(Long userId, String role, String category, Integer page, Integer size) {
        TodoSummaryVO summary = new TodoSummaryVO();

        // 统计各分类数量
        long overdueCount = countOverdueItems();
        long expiringCount = countExpiringItems();
        long approvalCount = dashboardMapper.countPendingApprovalContracts(userId);
        long rejectedCount = dashboardMapper.countRejectedContracts(userId);
        long taskCount = dashboardMapper.countPendingTasks(null);

        summary.setOverdue((int) overdueCount);
        summary.setExpiring((int) expiringCount);
        summary.setApproval((int) approvalCount);
        summary.setRejected((int) rejectedCount);
        summary.setTask((int) taskCount);
        summary.setTotal((int) (overdueCount + expiringCount + approvalCount + rejectedCount + taskCount));

        // 分页查询对应分类的待办列表
        long offset = (long) (page - 1) * size;
        List<TodoItemVO> list;

        if (category == null || category.isEmpty() || "all".equals(category)) {
            list = getAllTodoItems(userId, offset, size);
        } else {
            list = getTodoItemsByCategory(userId, category, offset, size);
        }

        summary.setList(list);
        summary.setPage(page);
        summary.setSize(size);

        return summary;
    }

    @Override
    public void refreshDashboardCache() {
        // 预留缓存刷新逻辑，当前直接实时查询
        log.info("工作台缓存刷新触发");
    }

    // =============== 私有方法 ===============

    private DashboardOverviewVO.KpiData buildKpiData(String role) {
        DashboardOverviewVO.KpiData kpi = new DashboardOverviewVO.KpiData();

        // 所有角色共享的基础数据
        kpi.setTotalShops(dashboardMapper.selectTotalShopCount());
        kpi.setVacantShops(dashboardMapper.selectVacantShopCount());

        // 招商相关（admin、recruitment_manager）
        if (isRecruitmentRole(role)) {
            kpi.setSigningRate(dashboardMapper.selectSigningRate());
            kpi.setActiveIntentions(dashboardMapper.selectActiveIntentionCount());
            kpi.setNewContractsThisMonth(dashboardMapper.selectNewContractsThisMonth());
        }

        // 财务相关（admin、finance_manager）
        if (isFinanceRole(role)) {
            kpi.setMonthlyReceivable(dashboardMapper.selectMonthlyReceivable());
            kpi.setMonthlyReceived(dashboardMapper.selectMonthlyReceived());
            BigDecimal receivable = kpi.getMonthlyReceivable();
            BigDecimal received = kpi.getMonthlyReceived();
            if (receivable != null && receivable.compareTo(BigDecimal.ZERO) > 0) {
                kpi.setCollectionRate(received.multiply(BigDecimal.valueOf(100)).divide(receivable, 2, BigDecimal.ROUND_HALF_UP));
            } else {
                kpi.setCollectionRate(BigDecimal.ZERO);
            }
            kpi.setOverdueAmount(dashboardMapper.selectOverdueAmount());
        }

        // 运营相关（admin、operation_manager）
        if (isOperationRole(role)) {
            kpi.setOperatingMerchants(dashboardMapper.selectOperatingMerchantCount());
            kpi.setRenovatingCount(dashboardMapper.selectRenovatingCount());
            kpi.setOpeningRate(dashboardMapper.selectOpeningRate());
        }

        // 个人任务（所有角色）
        long myTotal = dashboardMapper.countPendingTasks(null);
        kpi.setMyTaskTotal((int) myTotal);
        kpi.setMyTaskDueThisWeek(0); // 可后续扩展

        return kpi;
    }

    /**
     * 构建商户 KPI 数据
     */
    private DashboardOverviewVO.KpiData buildMerchantKpiData(Long userId) {
        DashboardOverviewVO.KpiData kpi = new DashboardOverviewVO.KpiData();

        // TODO: 从数据库查询商户真实数据
        // 目前返回示例数据，后续需要关联 merchantId 查询
        kpi.setSalesToday("0");
        kpi.setSalesMonth("0");
        kpi.setRenovationProgress("0%");
        kpi.setPendingTask("0");

        return kpi;
    }

    private Map<String, Object> buildChartData(Long userId, String role) {
        Map<String, Object> charts = new HashMap<>();

        // 待办分类分布（饼图数据）
        Map<String, Integer> todoDistribution = new LinkedHashMap<>();
        todoDistribution.put("overdue", (int) countOverdueItems());
        todoDistribution.put("expiring", (int) countExpiringItems());
        todoDistribution.put("approval", (int) dashboardMapper.countPendingApprovalContracts(userId));
        todoDistribution.put("rejected", (int) dashboardMapper.countRejectedContracts(userId));
        todoDistribution.put("task", (int) dashboardMapper.countPendingTasks(null));
        charts.put("todoDistribution", todoDistribution);

        // 铺位概况（所有角色可见）
        Map<String, Integer> shopOverview = new LinkedHashMap<>();
        shopOverview.put("total", dashboardMapper.selectTotalShopCount());
        shopOverview.put("vacant", dashboardMapper.selectVacantShopCount());
        shopOverview.put("operating", dashboardMapper.selectOperatingMerchantCount());
        shopOverview.put("renovating", dashboardMapper.selectRenovatingCount());
        charts.put("shopOverview", shopOverview);

        return charts;
    }

    /**
     * 获取所有待办项（混合各分类，按优先级排序：逾期优先）
     */
    private List<TodoItemVO> getAllTodoItems(Long userId, long offset, long size) {
        List<TodoItemVO> all = new ArrayList<>();
        // 取所有分类的数据，合并后排序截取
        all.addAll(dashboardMapper.selectOverdueContracts(0, 50));
        all.addAll(dashboardMapper.selectOverdueBills(0, 50));
        all.addAll(dashboardMapper.selectOverdueRenovations(0, 50));
        all.addAll(dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, 0, 50));
        all.addAll(dashboardMapper.selectExpiringIntentions(EXPIRING_DAYS, 0, 50));
        all.addAll(dashboardMapper.selectPendingApprovalContracts(userId, 0, 50));
        all.addAll(dashboardMapper.selectRejectedContracts(userId, 0, 50));
        all.addAll(dashboardMapper.selectPendingTasks(null, 0, 50));

        // 排序：逾期优先，再按时间
        all.sort((a, b) -> {
            // isOverdue优先
            int cmp = Boolean.compare(b.getIsOverdue() != null && b.getIsOverdue(),
                    a.getIsOverdue() != null && a.getIsOverdue());
            if (cmp != 0) return cmp;
            // 然后按逾期天数倒序
            cmp = Integer.compare(
                    b.getOverdueDays() != null ? b.getOverdueDays() : 0,
                    a.getOverdueDays() != null ? a.getOverdueDays() : 0);
            if (cmp != 0) return cmp;
            // 再按dueDate正序
            if (a.getDueDate() != null && b.getDueDate() != null) {
                return a.getDueDate().compareTo(b.getDueDate());
            }
            return 0;
        });

        // 手动分页
        int start = (int) Math.min(offset, all.size());
        int end = (int) Math.min(offset + size, all.size());
        return all.subList(start, end);
    }

    /**
     * 按分类获取待办项
     */
    private List<TodoItemVO> getTodoItemsByCategory(Long userId, String category, long offset, long size) {
        switch (category) {
            case "overdue": {
                List<TodoItemVO> list = new ArrayList<>();
                list.addAll(dashboardMapper.selectOverdueContracts(offset, size));
                list.addAll(dashboardMapper.selectOverdueBills(offset, size));
                list.addAll(dashboardMapper.selectOverdueRenovations(offset, size));
                return list;
            }
            case "expiring": {
                List<TodoItemVO> list = new ArrayList<>();
                list.addAll(dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, offset, size));
                list.addAll(dashboardMapper.selectExpiringIntentions(EXPIRING_DAYS, offset, size));
                return list;
            }
            case "approval":
                return dashboardMapper.selectPendingApprovalContracts(userId, offset, size);
            case "rejected":
                return dashboardMapper.selectRejectedContracts(userId, offset, size);
            case "task":
                return dashboardMapper.selectPendingTasks(null, offset, size);
            default:
                return new ArrayList<>();
        }
    }

    private long countOverdueItems() {
        return dashboardMapper.countOverdueContracts()
                + dashboardMapper.countOverdueBills()
                + dashboardMapper.countOverdueRenovations();
    }

    private long countExpiringItems() {
        return dashboardMapper.countExpiringContracts(EXPIRING_DAYS)
                + dashboardMapper.countExpiringIntentions(EXPIRING_DAYS);
    }

    private boolean isRecruitmentRole(String role) {
        return "admin".equals(role) || "recruitment_manager".equals(role);
    }

    private boolean isFinanceRole(String role) {
        return "admin".equals(role) || "finance_manager".equals(role);
    }

    private boolean isOperationRole(String role) {
        return "admin".equals(role) || "operation_manager".equals(role);
    }
}
