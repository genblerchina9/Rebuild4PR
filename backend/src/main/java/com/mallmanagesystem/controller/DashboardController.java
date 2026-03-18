package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IDashboardService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.DashboardOverviewVO;
import com.mallmanagesystem.vo.TodoSummaryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.List;

/**
 * 工作台Controller
 */
@Slf4j
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final IDashboardService dashboardService;

    /**
     * 获取工作台总览（KPI + 图表）
     */
    @GetMapping("/overview")
    public Result<DashboardOverviewVO> getOverview(
            @RequestParam(required = false) String userType,
            @RequestParam(required = false) Long merchantId) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            String role = detectPrimaryRole();
            return Result.success(dashboardService.getOverview(userId, role, userType, merchantId));
        } catch (Exception e) {
            log.error("获取工作台总览失败", e);
            return Result.error("获取工作台数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取待办事项汇总
     */
    @GetMapping("/todos")
    public Result<TodoSummaryVO> getTodoSummary(
            @RequestParam(required = false, defaultValue = "all") String category,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            @RequestParam(required = false) String userType,
            @RequestParam(required = false) Long merchantId) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            String role = detectPrimaryRole();
            return Result.success(dashboardService.getTodoSummary(userId, role, userType, merchantId, category, page, size));
        } catch (Exception e) {
            log.error("获取待办事项失败", e);
            return Result.error("获取待办事项失败: " + e.getMessage());
        }
    }

    /**
     * 手动刷新工作台数据
     */
    @PostMapping("/refresh")
    public Result<Void> refreshDashboard() {
        try {
            dashboardService.refreshDashboardCache();
            return Result.success(null);
        } catch (Exception e) {
            log.error("刷新工作台数据失败", e);
            return Result.error("刷新失败: " + e.getMessage());
        }
    }

    /**
     * 检测当前用户的主要角色
     * 从Spring Security的GrantedAuthority中读取（格式: ROLE_admin, ROLE_operation_manager等）
     * 优先级: admin > operation_manager > recruitment_manager > finance_manager > employee
     */
    private String detectPrimaryRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return "employee";

        Collection<? extends GrantedAuthority> authorities = auth.getAuthorities();
        if (authorities == null || authorities.isEmpty()) return "employee";

        for (GrantedAuthority ga : authorities) {
            String authority = ga.getAuthority();
            if ("ROLE_admin".equals(authority) || "admin".equals(authority)) return "admin";
        }
        for (GrantedAuthority ga : authorities) {
            String authority = ga.getAuthority();
            if ("ROLE_operation_manager".equals(authority)) return "operation_manager";
        }
        for (GrantedAuthority ga : authorities) {
            String authority = ga.getAuthority();
            if ("ROLE_recruitment_manager".equals(authority)) return "recruitment_manager";
        }
        for (GrantedAuthority ga : authorities) {
            String authority = ga.getAuthority();
            if ("ROLE_finance_manager".equals(authority)) return "finance_manager";
        }
        for (GrantedAuthority ga : authorities) {
            String authority = ga.getAuthority();
            if ("ROLE_property_supervisor".equals(authority)) return "property_supervisor";
        }
        return "employee";
    }
}
