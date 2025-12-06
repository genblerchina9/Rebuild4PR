package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysOperationLog;

import java.util.List;
import java.util.Map;

/**
 * 操作日志Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
public interface IOperationLogService extends IService<SysOperationLog> {

    /**
     * 记录操作日志
     *
     * @param log 操作日志信息
     * @return 是否成功
     */
    boolean recordLog(SysOperationLog log);

    /**
     * 异步记录操作日志
     *
     * @param log 操作日志信息
     */
    void recordLogAsync(SysOperationLog log);

    /**
     * 记录成功操作日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param operationType 操作类型
     * @param description 操作描述
     * @param method 请求方法
     * @param params 请求参数
     * @param result 返回结果
     * @param operationIp 操作IP
     * @param moduleName 模块名称
     * @param functionName 功能名称
     * @param businessType 业务类型
     */
    void recordSuccessLog(Long userId, String username, String operationType, String description,
                         String method, String params, String result, String operationIp,
                         String moduleName, String functionName, Integer businessType);

    /**
     * 记录失败操作日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param operationType 操作类型
     * @param description 操作描述
     * @param method 请求方法
     * @param params 请求参数
     * @param errorMsg 错误信息
     * @param operationIp 操作IP
     * @param moduleName 模块名称
     * @param functionName 功能名称
     * @param businessType 业务类型
     */
    void recordErrorLog(Long userId, String username, String operationType, String description,
                       String method, String params, String errorMsg, String operationIp,
                       String moduleName, String functionName, Integer businessType);

    /**
     * 分页查询操作日志
     *
     * @param params 查询参数
     * @return 操作日志列表
     */
    Map<String, Object> queryLogPage(Map<String, Object> params);

    /**
     * 根据ID查询操作日志详情
     *
     * @param logId 日志ID
     * @return 操作日志详情
     */
    SysOperationLog getLogById(Long logId);

    /**
     * 清空操作日志
     *
     * @return 是否成功
     */
    boolean cleanLogs();

    /**
     * 根据条件删除操作日志
     *
     * @param params 删除条件
     * @return 删除数量
     */
    int deleteLogsByCondition(Map<String, Object> params);

    /**
     * 导出操作日志
     *
     * @param params 查询参数
     * @return 操作日志列表
     */
    List<SysOperationLog> exportLogs(Map<String, Object> params);

    /**
     * 统计操作日志
     *
     * @param params 统计条件
     * @return 统计结果
     */
    Map<String, Object> statisticsLogs(Map<String, Object> params);

    /**
     * 获取最近操作日志
     *
     * @param limit 限制数量
     * @return 操作日志列表
     */
    List<SysOperationLog> getRecentLogs(Integer limit);

    /**
     * 获取用户操作统计
     *
     * @param userId 用户ID
     * @return 统计结果
     */
    Map<String, Object> getUserOperationStats(Long userId);

    /**
     * 获取模块操作统计
     *
     * @param moduleName 模块名称
     * @return 统计结果
     */
    Map<String, Object> getModuleOperationStats(String moduleName);
}