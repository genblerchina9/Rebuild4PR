package com.mallmanagesystem.service;

import com.mallmanagesystem.vo.DashboardOverviewVO;
import com.mallmanagesystem.vo.TodoSummaryVO;

/**
 * 工作台服务接口
 */
public interface IDashboardService {

    /**
     * 获取工作台总览数据（KPI+图表）
     */
    DashboardOverviewVO getOverview(Long userId, String role, String userType, Long merchantId);

    /**
     * 获取待办事项汇总
     */
    TodoSummaryVO getTodoSummary(Long userId, String role, String userType, Long merchantId, String category, Integer page, Integer size);

    /**
     * 刷新缓存数据（手动触发 / 定时任务触发）
     */
    void refreshDashboardCache();
}
