package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysJobLog;
import com.mallmanagesystem.mapper.SysJobLogMapper;
import com.mallmanagesystem.service.ISysJobLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时任务执行日志 服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysJobLogServiceImpl extends ServiceImpl<SysJobLogMapper, SysJobLog>
        implements ISysJobLogService {

    @Override
    public void recordLog(String taskName, String taskGroup, String cronExpr,
                          int status, long durationMs, String resultMsg, String errorMsg) {
        SysJobLog jobLog = new SysJobLog();
        jobLog.setTaskName(taskName);
        jobLog.setTaskGroup(taskGroup);
        jobLog.setCronExpr(cronExpr);
        jobLog.setStatus(status);
        jobLog.setDurationMs(durationMs);
        jobLog.setResultMsg(resultMsg);
        jobLog.setErrorMsg(errorMsg);
        jobLog.setStartTime(LocalDateTime.now().minusNanos(durationMs * 1_000_000));
        jobLog.setEndTime(LocalDateTime.now());
        jobLog.setCreateTime(LocalDateTime.now());
        save(jobLog);
    }

    @Async
    @Override
    public void recordLogAsync(String taskName, String taskGroup, String cronExpr,
                               int status, long durationMs, String resultMsg, String errorMsg) {
        try {
            recordLog(taskName, taskGroup, cronExpr, status, durationMs, resultMsg, errorMsg);
        } catch (Exception e) {
            log.error("异步记录任务日志失败, taskName={}", taskName, e);
        }
    }

    @Override
    public Map<String, Object> queryLogPage(Map<String, Object> params) {
        int pageNum = params.get("pageNum") != null ? (Integer) params.get("pageNum") : 1;
        int pageSize = params.get("pageSize") != null ? (Integer) params.get("pageSize") : 10;

        Page<SysJobLog> page = new Page<>(pageNum, pageSize);
        String taskName = params.get("taskName") != null ? params.get("taskName").toString() : null;
        Integer status = params.get("status") != null ? (Integer) params.get("status") : null;
        String beginTime = params.get("beginTime") != null ? params.get("beginTime").toString() : null;
        String endTime = params.get("endTime") != null ? params.get("endTime").toString() : null;

        IPage<SysJobLog> result = baseMapper.selectLogPage(page, taskName, status, beginTime, endTime);

        Map<String, Object> map = new HashMap<>();
        map.put("rows", result.getRecords());
        map.put("total", result.getTotal());
        map.put("pageNum", (int) result.getCurrent());
        map.put("pageSize", (int) result.getSize());
        return map;
    }

    @Override
    public List<String> getTaskNames() {
        return baseMapper.selectDistinctTaskNames();
    }

    @Override
    public int cleanLogs(int retainDays) {
        LocalDateTime threshold = LocalDateTime.now().minusDays(retainDays);
        LambdaQueryWrapper<SysJobLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(SysJobLog::getCreateTime, threshold);
        return baseMapper.delete(wrapper);
    }
}
