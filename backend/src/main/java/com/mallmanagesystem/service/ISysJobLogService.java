package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysJobLog;

import java.util.List;
import java.util.Map;

/**
 * 定时任务执行日志 服务接口
 */
public interface ISysJobLogService extends IService<SysJobLog> {

    /**
     * 记录任务执行日志
     */
    void recordLog(String taskName, String taskGroup, String cronExpr,
                   int status, long durationMs, String resultMsg, String errorMsg);

    /**
     * 异步记录任务执行日志
     */
    void recordLogAsync(String taskName, String taskGroup, String cronExpr,
                        int status, long durationMs, String resultMsg, String errorMsg);

    /**
     * 分页查询日志
     */
    Map<String, Object> queryLogPage(Map<String, Object> params);

    /**
     * 获取所有已注册的任务名称
     */
    List<String> getTaskNames();

    /**
     * 清理历史日志（保留指定天数）
     */
    int cleanLogs(int retainDays);
}
