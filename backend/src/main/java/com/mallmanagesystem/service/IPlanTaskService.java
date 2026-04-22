package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanTask;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface IPlanTaskService extends IService<PlanTask> {

    PageResult<PlanTask> getTaskPage(Integer page, Integer size, String department, String taskStatus,
                                     Long quarterlyPlanId, Long annualPlanId, String assignedTo);

    PlanTask getTaskById(Long id);

    boolean createTask(PlanTask task);

    boolean updateTask(PlanTask task);

    boolean deleteTask(Long id);

    boolean startTask(Long id);

    boolean updateProgress(Long id, Integer progress, BigDecimal actualValue);

    boolean completeTask(Long id, String actualResults);

    boolean cancelTask(Long id);

    List<PlanTask> getMyTasks(String username);

    Map<String, Object> getTaskStatistics(Long annualPlanId);
}
