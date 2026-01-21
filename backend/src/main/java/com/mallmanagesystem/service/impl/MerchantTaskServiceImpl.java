package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantTask;
import com.mallmanagesystem.mapper.MerchantTaskMapper;
import com.mallmanagesystem.service.IMerchantTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 招商任务Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantTaskServiceImpl extends ServiceImpl<MerchantTaskMapper, MerchantTask> implements IMerchantTaskService {

    private final MerchantTaskMapper merchantTaskMapper;

    @Override
    public PageResult<MerchantTask> getTaskPage(Integer page, Integer size, String keyword, String taskType, String taskStatus, String assignedTo) {
        try {
            LambdaQueryWrapper<MerchantTask> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantTask::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(MerchantTask::getTaskName, keyword)
                        .or()
                        .like(MerchantTask::getTaskDescription, keyword)
                );
            }

            // 任务类型过滤
            if (StringUtils.hasText(taskType)) {
                queryWrapper.eq(MerchantTask::getTaskType, taskType);
            }

            // 任务状态过滤
            if (StringUtils.hasText(taskStatus)) {
                queryWrapper.eq(MerchantTask::getTaskStatus, taskStatus);
            }

            // 指派人过滤
            if (StringUtils.hasText(assignedTo)) {
                queryWrapper.eq(MerchantTask::getAssignedTo, assignedTo);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantTask::getSortOrder)
                    .orderByDesc(MerchantTask::getCreateTime);

            // 分页查询
            IPage<MerchantTask> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询招商任务列表失败", e);
            throw BusinessException.systemError("查询招商任务列表失败");
        }
    }

    @Override
    public List<MerchantTask> getAllTasks() {
        try {
            LambdaQueryWrapper<MerchantTask> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantTask::getDeleted, 0)
                    .orderByAsc(MerchantTask::getSortOrder)
                    .orderByDesc(MerchantTask::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有招商任务列表失败", e);
            throw BusinessException.systemError("获取招商任务列表失败");
        }
    }

    @Override
    public MerchantTask getTaskById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            MerchantTask task = this.getById(id);
            if (task == null || task.getDeleted() == 1) {
                throw BusinessException.notFound("招商任务不存在");
            }

            return task;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取招商任务详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取招商任务详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createTask(MerchantTask task) {
        try {
            if (task == null) {
                throw BusinessException.badRequest("招商任务信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(task.getTaskName())) {
                throw BusinessException.badRequest("任务名称不能为空");
            }

            // 设置默认值
            if (task.getStatus() == null) {
                task.setStatus(1);
            }
            if (task.getSortOrder() == null) {
                task.setSortOrder(0);
            }
            if (task.getProgress() == null) {
                task.setProgress(0);
            }
            if (task.getTargetMerchantCount() == null) {
                task.setTargetMerchantCount(0);
            }
            if (task.getTargetIncome() == null) {
                task.setTargetIncome(java.math.BigDecimal.ZERO);
            }
            if (!StringUtils.hasText(task.getTaskType())) {
                task.setTaskType("RECRUITMENT");
            }
            if (!StringUtils.hasText(task.getTaskStatus())) {
                task.setTaskStatus("PENDING");
            }

            return this.save(task);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建招商任务失败", e);
            throw BusinessException.systemError("创建招商任务失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateTask(MerchantTask task) {
        try {
            if (task == null || task.getId() == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            // 检查任务是否存在
            MerchantTask existingTask = getTaskById(task.getId());
            if (existingTask == null) {
                throw BusinessException.notFound("招商任务不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(task.getTaskName())) {
                throw BusinessException.badRequest("任务名称不能为空");
            }

            // 保持不能修改的字段
            task.setCreateBy(existingTask.getCreateBy());
            task.setCreateTime(existingTask.getCreateTime());

            return this.updateById(task);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新招商任务失败", e);
            throw BusinessException.systemError("更新招商任务失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTask(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            // 检查任务是否存在
            MerchantTask task = getTaskById(id);
            if (task == null) {
                throw BusinessException.notFound("招商任务不存在");
            }

            // 逻辑删除
            task.setDeleted(1);
            task.setUpdateTime(LocalDateTime.now());
            return this.updateById(task);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除招商任务失败, id: {}", id, e);
            throw BusinessException.systemError("删除招商任务失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTasks(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("任务ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deleteTask(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除招商任务失败", e);
            throw BusinessException.systemError("批量删除招商任务失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateTaskStatus(Long id, String taskStatus) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }
            if (!StringUtils.hasText(taskStatus)) {
                throw BusinessException.badRequest("任务状态不能为空");
            }

            // 检查任务是否存在
            MerchantTask task = getTaskById(id);
            if (task == null) {
                throw BusinessException.notFound("招商任务不存在");
            }

            task.setTaskStatus(taskStatus);
            task.setUpdateTime(LocalDateTime.now());

            // 如果任务已完成，设置完成时间
            if ("COMPLETED".equals(taskStatus)) {
                task.setCompletionDate(LocalDateTime.now());
                task.setProgress(100);
            }

            return this.updateById(task);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新招商任务状态失败, id: {}, taskStatus: {}", id, taskStatus, e);
            throw BusinessException.systemError("更新招商任务状态失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateTaskProgress(Long id, Integer progress) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }
            if (progress == null || progress < 0 || progress > 100) {
                throw BusinessException.badRequest("进度值无效，必须在0-100之间");
            }

            // 检查任务是否存在
            MerchantTask task = getTaskById(id);
            if (task == null) {
                throw BusinessException.notFound("招商任务不存在");
            }

            task.setProgress(progress);
            task.setUpdateTime(LocalDateTime.now());

            // 如果进度达到100%，自动标记为已完成
            if (progress >= 100 && !"COMPLETED".equals(task.getTaskStatus())) {
                task.setTaskStatus("COMPLETED");
                task.setCompletionDate(LocalDateTime.now());
            }

            return this.updateById(task);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新任务进度失败, id: {}, progress: {}", id, progress, e);
            throw BusinessException.systemError("更新任务进度失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeTask(Long id, String actualResults) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            // 检查任务是否存在
            MerchantTask task = getTaskById(id);
            if (task == null) {
                throw BusinessException.notFound("招商任务不存在");
            }

            task.setTaskStatus("COMPLETED");
            task.setProgress(100);
            task.setActualResults(actualResults);
            task.setCompletionDate(LocalDateTime.now());
            task.setUpdateTime(LocalDateTime.now());

            return this.updateById(task);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("完成任务失败, id: {}", id, e);
            throw BusinessException.systemError("完成任务失败");
        }
    }

    @Override
    public List<MerchantTask> getTasksByPlanId(Long planId) {
        try {
            if (planId == null) {
                throw BusinessException.badRequest("计划ID不能为空");
            }

            return merchantTaskMapper.selectTasksByPlanId(planId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据计划ID获取任务列表失败, planId: {}", planId, e);
            throw BusinessException.systemError("获取任务列表失败");
        }
    }

    @Override
    public List<MerchantTask> getTasksByStatus(String taskStatus) {
        try {
            if (!StringUtils.hasText(taskStatus)) {
                throw BusinessException.badRequest("任务状态不能为空");
            }

            return merchantTaskMapper.selectTasksByStatus(taskStatus);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据任务状态获取任务列表失败, taskStatus: {}", taskStatus, e);
            throw BusinessException.systemError("获取任务列表失败");
        }
    }

    @Override
    public List<MerchantTask> getTasksByAssignedTo(String assignedTo) {
        try {
            if (!StringUtils.hasText(assignedTo)) {
                throw BusinessException.badRequest("指派人不能为空");
            }

            return merchantTaskMapper.selectTasksByAssignedTo(assignedTo);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据指派人获取任务列表失败, assignedTo: {}", assignedTo, e);
            throw BusinessException.systemError("获取任务列表失败");
        }
    }

    @Override
    public List<MerchantTask> getOverdueTasks() {
        try {
            return merchantTaskMapper.selectOverdueTasks();
        } catch (Exception e) {
            log.error("获取逾期任务列表失败", e);
            throw BusinessException.systemError("获取逾期任务列表失败");
        }
    }

    @Override
    public List<MerchantTask> getTasksByMerchantId(Long merchantId) {
        try {
            if (merchantId == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            return merchantTaskMapper.selectTasksByMerchantId(merchantId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据目标商户ID获取任务列表失败, merchantId: {}", merchantId, e);
            throw BusinessException.systemError("获取任务列表失败");
        }
    }

    @Override
    public List<MerchantTask> getTasksByAsset(Long assetId, String assetType) {
        try {
            if (assetId == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }

            return merchantTaskMapper.selectTasksByAsset(assetId, assetType);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据目标资产获取任务列表失败, assetId: {}, assetType: {}", assetId, assetType, e);
            throw BusinessException.systemError("获取任务列表失败");
        }
    }

    @Override
    public Map<String, Object> getTaskStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总任务数量
            long totalTasks = this.count();
            statistics.put("totalTasks", totalTasks);

            // 任务状态统计
            List<MerchantTask> tasks = this.list();
            Map<String, Long> statusStatistics = new HashMap<>();
            for (MerchantTask task : tasks) {
                if (StringUtils.hasText(task.getTaskStatus())) {
                    statusStatistics.merge(task.getTaskStatus(), 1L, Long::sum);
                }
            }
            statistics.put("statusStatistics", statusStatistics);

            // 任务类型统计
            Map<String, Long> typeStatistics = new HashMap<>();
            for (MerchantTask task : tasks) {
                if (StringUtils.hasText(task.getTaskType())) {
                    typeStatistics.merge(task.getTaskType(), 1L, Long::sum);
                }
            }
            statistics.put("typeStatistics", typeStatistics);

            // 逾期任务数量
            LocalDate now = LocalDate.now();
            long overdueCount = tasks.stream()
                    .filter(t -> t.getDeleted() == 0)
                    .filter(t -> !"COMPLETED".equals(t.getTaskStatus()) && !"CANCELLED".equals(t.getTaskStatus()))
                    .filter(t -> t.getDeadline() != null && t.getDeadline().isBefore(now))
                    .count();
            statistics.put("overdueCount", overdueCount);

            // 平均完成进度
            double avgProgress = tasks.stream()
                    .filter(t -> t.getProgress() != null)
                    .mapToInt(MerchantTask::getProgress)
                    .average()
                    .orElse(0.0);
            statistics.put("averageProgress", avgProgress);

            return statistics;
        } catch (Exception e) {
            log.error("获取招商任务统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }
}
