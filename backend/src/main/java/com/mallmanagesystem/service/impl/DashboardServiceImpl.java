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
    public DashboardOverviewVO getOverview(Long userId, String role, String userType, Long merchantId) {
        DashboardOverviewVO vo = new DashboardOverviewVO();
        vo.setRole(role);

        // 如果是商户身份，返回商户 KPI 数据
        if ("MERCHANT".equals(userType)) {
            DashboardOverviewVO.KpiData kpi = buildMerchantKpiData(userId, merchantId);
            vo.setKpi(kpi);
            vo.setSalesToday(kpi.getSalesToday());
            vo.setSalesMonth(kpi.getSalesMonth());
            vo.setRenovationProgress(kpi.getRenovationProgress());
            vo.setPendingTask(kpi.getPendingTask());
            vo.setPendingPayment(kpi.getPendingPayment());
        } else {
            DashboardOverviewVO.KpiData kpi = buildKpiData(role);
            vo.setKpi(kpi);

            Map<String, Object> chartData = buildChartData(userId, role);
            vo.setChartData(chartData);
        }

        return vo;
    }

    @Override
    public TodoSummaryVO getTodoSummary(Long userId, String role, String userType, Long merchantId, String category, Integer page, Integer size) {
        // 商户身份：只显示商户自己的账单待办
        if ("MERCHANT".equals(userType) && merchantId != null) {
            return buildMerchantTodoSummary(merchantId, category, page, size);
        }

        TodoSummaryVO summary = new TodoSummaryVO();

        long overdueCount, expiringCount, approvalCount, rejectedCount, taskCount;

        // 工作流待办任务数（所有角色通用）
        long workflowTaskCount = dashboardMapper.countWorkflowPendingTasks(userId);

        if ("property_supervisor".equals(role)) {
            // 物业角色：只看指派给自己的工单 + 待审批（含工作流）
            overdueCount = 0;
            expiringCount = 0;
            approvalCount = dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount;
            rejectedCount = 0;
            taskCount = dashboardMapper.countAssignedWorkOrders(userId);
        } else if ("operation_manager".equals(role)) {
            // 运营角色：逾期装修 + 待审批（含工作流） + 任务
            overdueCount = dashboardMapper.countOverdueRenovations();
            expiringCount = 0;
            approvalCount = dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount;
            rejectedCount = 0;
            taskCount = dashboardMapper.countPendingTasks(null);
        } else if ("finance_manager".equals(role)) {
            // 财务角色：逾期账单+逾期合同 + 到期合同 + 待审批（含工作流） + 被驳回账单 + 任务
            overdueCount = dashboardMapper.countOverdueBills() + dashboardMapper.countOverdueContracts();
            expiringCount = dashboardMapper.countExpiringContracts(EXPIRING_DAYS);
            approvalCount = dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount;
            rejectedCount = dashboardMapper.countRejectedBills(userId);
            taskCount = dashboardMapper.countPendingTasks(null);
        } else if ("recruitment_manager".equals(role)) {
            // 招商角色：逾期合同 + 到期合同+意向 + 待审批（含工作流） + 被驳回 + 任务
            overdueCount = dashboardMapper.countOverdueContracts();
            expiringCount = countExpiringItems();
            approvalCount = dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount;
            rejectedCount = dashboardMapper.countRejectedContracts(userId);
            taskCount = dashboardMapper.countPendingTasks(null);
        } else if ("admin".equals(role)) {
            // 管理员：全量待办
            overdueCount = countOverdueItems();
            expiringCount = countExpiringItems();
            approvalCount = dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount;
            rejectedCount = dashboardMapper.countRejectedContracts(userId);
            taskCount = dashboardMapper.countPendingTasks(null);
        } else {
            // employee 及其他：只看分配给自己的审批（含工作流）和任务
            overdueCount = 0;
            expiringCount = 0;
            approvalCount = dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount;
            rejectedCount = 0;
            taskCount = dashboardMapper.countPendingTasks(null) + dashboardMapper.countAssignedWorkOrders(userId);
        }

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
            list = getAllTodoItems(userId, role, offset, size);
        } else {
            list = getTodoItemsByCategory(userId, role, category, offset, size);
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

        // 工单相关（物业角色）
        if ("property_supervisor".equals(role)) {
            kpi.setPendingWorkOrders(dashboardMapper.selectPendingWorkOrderCount());
            kpi.setUrgentWorkOrders(dashboardMapper.selectUrgentWorkOrderCount());
            kpi.setTodayWorkOrders(dashboardMapper.selectTodayWorkOrderCount());
            kpi.setOverdueWorkOrders(dashboardMapper.selectOverdueWorkOrderCount());
        }

        return kpi;
    }

    /**
     * 构建商户 KPI 数据（查询真实数据）
     */
    private DashboardOverviewVO.KpiData buildMerchantKpiData(Long userId, Long merchantId) {
        DashboardOverviewVO.KpiData kpi = new DashboardOverviewVO.KpiData();

        if (merchantId == null) {
            log.warn("商户身份用户缺少 merchantId 参数，userId={}", userId);
            return kpi;
        }

        // 本月销售额
        java.math.BigDecimal salesMonth = dashboardMapper.selectMerchantSalesMonth(merchantId);
        kpi.setSalesMonth(salesMonth != null ? salesMonth.stripTrailingZeros().toPlainString() : "0");

        // 今日销售额
        java.math.BigDecimal salesToday = dashboardMapper.selectMerchantSalesToday(merchantId);
        kpi.setSalesToday(salesToday != null ? salesToday.stripTrailingZeros().toPlainString() : "0");

        // 待缴/逾期账单数
        int pendingPayment = dashboardMapper.selectMerchantPendingPaymentCount(merchantId);
        kpi.setPendingPayment(String.valueOf(pendingPayment));
        kpi.setPendingTask(String.valueOf(pendingPayment));

        // 装修/开业状态
        String renovationStatus = dashboardMapper.selectMerchantRenovationStatus(merchantId);
        kpi.setRenovationProgress(renovationStatus != null ? renovationStatus : "-");

        log.info("商户KPI查询完成 merchantId={}, salesMonth={}, salesToday={}, pendingPayment={}, renovation={}",
                merchantId, kpi.getSalesMonth(), kpi.getSalesToday(), pendingPayment, kpi.getRenovationProgress());
        return kpi;
    }

    /**
     * 构建商户待办汇总（账单逾期 + 即将到期）
     */
    private TodoSummaryVO buildMerchantTodoSummary(Long merchantId, String category, Integer page, Integer size) {
        TodoSummaryVO summary = new TodoSummaryVO();

        long overdueCount = dashboardMapper.countMerchantOverdueBills(merchantId);
        long upcomingCount = dashboardMapper.countMerchantUpcomingBills(merchantId);

        summary.setOverdue((int) overdueCount);
        summary.setExpiring((int) upcomingCount);
        summary.setApproval(0);
        summary.setRejected(0);
        summary.setTask(0);
        summary.setTotal((int) (overdueCount + upcomingCount));

        long offset = (long) (page - 1) * size;
        List<TodoItemVO> list = new ArrayList<>();

        if (category == null || category.isEmpty() || "all".equals(category)) {
            list.addAll(dashboardMapper.selectMerchantOverdueBills(merchantId, 0, 50));
            list.addAll(dashboardMapper.selectMerchantUpcomingBills(merchantId, 0, 50));
            // 手动分页
            int start = (int) Math.min(offset, list.size());
            int end = (int) Math.min(offset + size, list.size());
            list = list.subList(start, end);
        } else if ("overdue".equals(category)) {
            list = dashboardMapper.selectMerchantOverdueBills(merchantId, offset, size);
        } else if ("expiring".equals(category)) {
            list = dashboardMapper.selectMerchantUpcomingBills(merchantId, offset, size);
        }

        summary.setList(list);
        summary.setPage(page);
        summary.setSize(size);
        return summary;
    }

    private Map<String, Object> buildChartData(Long userId, String role) {
        Map<String, Object> charts = new HashMap<>();

        // 工作流待办任务数
        long workflowTaskCount = dashboardMapper.countWorkflowPendingTasks(userId);

        // 待办分类分布（饼图数据，与 getTodoSummary 保持一致）
        Map<String, Integer> todoDistribution = new LinkedHashMap<>();
        if ("property_supervisor".equals(role)) {
            todoDistribution.put("task", (int) dashboardMapper.countAssignedWorkOrders(userId));
            todoDistribution.put("approval", (int) (dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount));
        } else if ("operation_manager".equals(role)) {
            todoDistribution.put("overdue", (int) dashboardMapper.countOverdueRenovations());
            todoDistribution.put("approval", (int) (dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount));
            todoDistribution.put("task", (int) dashboardMapper.countPendingTasks(null));
        } else if ("finance_manager".equals(role)) {
            todoDistribution.put("overdue", (int) (dashboardMapper.countOverdueBills() + dashboardMapper.countOverdueContracts()));
            todoDistribution.put("expiring", (int) dashboardMapper.countExpiringContracts(EXPIRING_DAYS));
            todoDistribution.put("approval", (int) (dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount));
            todoDistribution.put("task", (int) dashboardMapper.countPendingTasks(null));
        } else if ("recruitment_manager".equals(role)) {
            todoDistribution.put("overdue", (int) dashboardMapper.countOverdueContracts());
            todoDistribution.put("expiring", (int) countExpiringItems());
            todoDistribution.put("approval", (int) (dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount));
            todoDistribution.put("rejected", (int) dashboardMapper.countRejectedContracts(userId));
            todoDistribution.put("task", (int) dashboardMapper.countPendingTasks(null));
        } else {
            // admin 及其他角色
            todoDistribution.put("overdue", (int) countOverdueItems());
            todoDistribution.put("expiring", (int) countExpiringItems());
            todoDistribution.put("approval", (int) (dashboardMapper.countPendingApprovalContracts(userId) + workflowTaskCount));
            todoDistribution.put("rejected", (int) dashboardMapper.countRejectedContracts(userId));
            todoDistribution.put("task", (int) dashboardMapper.countPendingTasks(null));
        }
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
    private List<TodoItemVO> getAllTodoItems(Long userId, String role, long offset, long size) {
        List<TodoItemVO> all = new ArrayList<>();

        if ("property_supervisor".equals(role)) {
            all.addAll(dashboardMapper.selectAssignedWorkOrders(userId, 0, 50));
            all.addAll(dashboardMapper.selectPendingApprovalContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, 0, 50));
        } else if ("operation_manager".equals(role)) {
            all.addAll(dashboardMapper.selectOverdueRenovations(0, 50));
            all.addAll(dashboardMapper.selectPendingApprovalContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, 0, 50));
            all.addAll(dashboardMapper.selectPendingTasks(null, 0, 50));
        } else if ("finance_manager".equals(role)) {
            all.addAll(dashboardMapper.selectOverdueBills(0, 50));
            all.addAll(dashboardMapper.selectOverdueContracts(0, 50));
            all.addAll(dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, 0, 50));
            all.addAll(dashboardMapper.selectPendingApprovalContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, 0, 50));
            all.addAll(dashboardMapper.selectRejectedBills(userId, 0, 50));
            all.addAll(dashboardMapper.selectPendingTasks(null, 0, 50));
        } else if ("recruitment_manager".equals(role)) {
            all.addAll(dashboardMapper.selectOverdueContracts(0, 50));
            all.addAll(dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, 0, 50));
            all.addAll(dashboardMapper.selectExpiringIntentions(EXPIRING_DAYS, 0, 50));
            all.addAll(dashboardMapper.selectPendingApprovalContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, 0, 50));
            all.addAll(dashboardMapper.selectRejectedContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectPendingTasks(null, 0, 50));
        } else if ("admin".equals(role)) {
            all.addAll(dashboardMapper.selectOverdueContracts(0, 50));
            all.addAll(dashboardMapper.selectOverdueBills(0, 50));
            all.addAll(dashboardMapper.selectOverdueRenovations(0, 50));
            all.addAll(dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, 0, 50));
            all.addAll(dashboardMapper.selectExpiringIntentions(EXPIRING_DAYS, 0, 50));
            all.addAll(dashboardMapper.selectPendingApprovalContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, 0, 50));
            all.addAll(dashboardMapper.selectRejectedContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectRejectedBills(userId, 0, 50));
            all.addAll(dashboardMapper.selectPendingTasks(null, 0, 50));
        } else {
            // employee：只看分配给自己的审批和任务
            all.addAll(dashboardMapper.selectPendingApprovalContracts(userId, 0, 50));
            all.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, 0, 50));
            all.addAll(dashboardMapper.selectPendingTasks(null, 0, 50));
            all.addAll(dashboardMapper.selectAssignedWorkOrders(userId, 0, 50));
        }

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
    private List<TodoItemVO> getTodoItemsByCategory(Long userId, String role, String category, long offset, long size) {
        if ("property_supervisor".equals(role)) {
            switch (category) {
                case "task":
                    return dashboardMapper.selectAssignedWorkOrders(userId, offset, size);
                case "approval": {
                    List<TodoItemVO> list = new ArrayList<>();
                    list.addAll(dashboardMapper.selectPendingApprovalContracts(userId, offset, size));
                    list.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, offset, size));
                    return list;
                }
                default:
                    return new ArrayList<>();
            }
        }
        if ("operation_manager".equals(role)) {
            switch (category) {
                case "overdue":
                    return dashboardMapper.selectOverdueRenovations(offset, size);
                case "approval": {
                    List<TodoItemVO> list = new ArrayList<>();
                    list.addAll(dashboardMapper.selectPendingApprovalContracts(userId, offset, size));
                    list.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, offset, size));
                    return list;
                }
                case "task":
                    return dashboardMapper.selectPendingTasks(null, offset, size);
                default:
                    return new ArrayList<>();
            }
        }
        if ("finance_manager".equals(role)) {
            switch (category) {
                case "overdue": {
                    List<TodoItemVO> list = new ArrayList<>();
                    list.addAll(dashboardMapper.selectOverdueBills(offset, size));
                    list.addAll(dashboardMapper.selectOverdueContracts(offset, size));
                    return list;
                }
                case "expiring":
                    return dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, offset, size);
                case "approval": {
                    List<TodoItemVO> list = new ArrayList<>();
                    list.addAll(dashboardMapper.selectPendingApprovalContracts(userId, offset, size));
                    list.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, offset, size));
                    return list;
                }
                case "rejected":
                    return dashboardMapper.selectRejectedBills(userId, offset, size);
                case "task":
                    return dashboardMapper.selectPendingTasks(null, offset, size);
                default:
                    return new ArrayList<>();
            }
        }
        if ("recruitment_manager".equals(role)) {
            switch (category) {
                case "overdue":
                    return dashboardMapper.selectOverdueContracts(offset, size);
                case "expiring": {
                    List<TodoItemVO> list = new ArrayList<>();
                    list.addAll(dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, offset, size));
                    list.addAll(dashboardMapper.selectExpiringIntentions(EXPIRING_DAYS, offset, size));
                    return list;
                }
                case "approval": {
                    List<TodoItemVO> list = new ArrayList<>();
                    list.addAll(dashboardMapper.selectPendingApprovalContracts(userId, offset, size));
                    list.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, offset, size));
                    return list;
                }
                case "rejected":
                    return dashboardMapper.selectRejectedContracts(userId, offset, size);
                case "task":
                    return dashboardMapper.selectPendingTasks(null, offset, size);
                default:
                    return new ArrayList<>();
            }
        }
        // admin 及其他角色：全量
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
            case "approval": {
                List<TodoItemVO> list = new ArrayList<>();
                list.addAll(dashboardMapper.selectPendingApprovalContracts(userId, offset, size));
                list.addAll(dashboardMapper.selectWorkflowPendingTasks(userId, offset, size));
                return list;
            }
            case "rejected": {
                List<TodoItemVO> list = new ArrayList<>();
                list.addAll(dashboardMapper.selectRejectedContracts(userId, offset, size));
                list.addAll(dashboardMapper.selectRejectedBills(userId, offset, size));
                return list;
            }
            case "task": {
                List<TodoItemVO> list = new ArrayList<>();
                list.addAll(dashboardMapper.selectPendingTasks(null, offset, size));
                list.addAll(dashboardMapper.selectAssignedWorkOrders(userId, offset, size));
                return list;
            }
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
