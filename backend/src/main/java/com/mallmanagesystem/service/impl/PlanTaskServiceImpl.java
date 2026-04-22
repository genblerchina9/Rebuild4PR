package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanTask;
import com.mallmanagesystem.mapper.PlanTaskMapper;
import com.mallmanagesystem.service.IPlanTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanTaskServiceImpl extends ServiceImpl<PlanTaskMapper, PlanTask> implements IPlanTaskService {

    @Override
    public PageResult<PlanTask> getTaskPage(Integer page, Integer size, String department, String taskStatus,
                                             Long quarterlyPlanId, Long annualPlanId, String assignedTo) {
        LambdaQueryWrapper<PlanTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanTask::getDeleted, 0);
        if (StringUtils.hasText(department)) {
            wrapper.eq(PlanTask::getDepartment, department);
        }
        if (StringUtils.hasText(taskStatus)) {
            wrapper.eq(PlanTask::getTaskStatus, taskStatus);
        }
        if (quarterlyPlanId != null) {
            wrapper.eq(PlanTask::getQuarterlyPlanId, quarterlyPlanId);
        }
        if (annualPlanId != null) {
            wrapper.eq(PlanTask::getAnnualPlanId, annualPlanId);
        }
        if (StringUtils.hasText(assignedTo)) {
            wrapper.eq(PlanTask::getAssignedTo, assignedTo);
        }
        wrapper.orderByDesc(PlanTask::getCreateTime);
        IPage<PlanTask> pageInfo = new Page<>(page, size);
        pageInfo = this.page(pageInfo, wrapper);
        return PageResult.of(pageInfo);
    }

    @Override
    public PlanTask getTaskById(Long id) {
        PlanTask task = this.getById(id);
        if (task == null || task.getDeleted() == 1) {
            throw BusinessException.notFound("任务不存在");
        }
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createTask(PlanTask task) {
        if (!StringUtils.hasText(task.getTaskName())) {
            throw BusinessException.badRequest("任务名称不能为空");
        }
        if (task.getTaskStatus() == null) task.setTaskStatus("PENDING");
        if (task.getProgress() == null) task.setProgress(0);
        if (task.getPriority() == null) task.setPriority("NORMAL");
        if (task.getStatus() == null) task.setStatus(1);
        return this.save(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateTask(PlanTask task) {
        getTaskById(task.getId());
        return this.updateById(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTask(Long id) {
        PlanTask task = getTaskById(id);
        task.setDeleted(1);
        task.setUpdateTime(LocalDateTime.now());
        return this.updateById(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean startTask(Long id) {
        PlanTask task = getTaskById(id);
        task.setTaskStatus("IN_PROGRESS");
        task.setUpdateTime(LocalDateTime.now());
        return this.updateById(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateProgress(Long id, Integer progress, BigDecimal actualValue) {
        PlanTask task = getTaskById(id);
        task.setProgress(progress);
        task.setActualValue(actualValue);
        if (actualValue != null && task.getTargetValue() != null && task.getTargetValue().compareTo(BigDecimal.ZERO) > 0) {
            task.setAchievementRate(actualValue.multiply(new BigDecimal("100")).divide(task.getTargetValue(), 2, RoundingMode.HALF_UP));
        }
        task.setUpdateTime(LocalDateTime.now());
        return this.updateById(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeTask(Long id, String actualResults) {
        PlanTask task = getTaskById(id);
        task.setTaskStatus("COMPLETED");
        task.setProgress(100);
        task.setCompletionDate(LocalDateTime.now());
        task.setActualResults(actualResults);
        task.setUpdateTime(LocalDateTime.now());
        return this.updateById(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelTask(Long id) {
        PlanTask task = getTaskById(id);
        task.setTaskStatus("CANCELLED");
        task.setUpdateTime(LocalDateTime.now());
        return this.updateById(task);
    }

    @Override
    public List<PlanTask> getMyTasks(String username) {
        LambdaQueryWrapper<PlanTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanTask::getDeleted, 0).eq(PlanTask::getAssignedTo, username)
                .orderByAsc(PlanTask::getDeadline);
        return this.list(wrapper);
    }

    @Override
    public Map<String, Object> getTaskStatistics(Long annualPlanId) {
        Map<String, Object> stats = new HashMap<>();
        LambdaQueryWrapper<PlanTask> base = new LambdaQueryWrapper<>();
        base.eq(PlanTask::getDeleted, 0);
        if (annualPlanId != null) {
            base.eq(PlanTask::getAnnualPlanId, annualPlanId);
        }
        List<PlanTask> tasks = this.list(base);
        stats.put("total", tasks.size());
        int pending = 0, inProgress = 0, completed = 0, cancelled = 0, overdue = 0;
        for (PlanTask t : tasks) {
            switch (t.getTaskStatus()) {
                case "PENDING": pending++; break;
                case "IN_PROGRESS": inProgress++; break;
                case "COMPLETED": completed++; break;
                case "CANCELLED": cancelled++; break;
                case "OVERDUE": overdue++; break;
            }
        }
        stats.put("PENDING", pending);
        stats.put("IN_PROGRESS", inProgress);
        stats.put("COMPLETED", completed);
        stats.put("CANCELLED", cancelled);
        stats.put("OVERDUE", overdue);
        return stats;
    }
}
