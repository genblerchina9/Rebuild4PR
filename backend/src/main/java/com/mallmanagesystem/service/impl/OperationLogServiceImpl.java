package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysOperationLog;
import com.mallmanagesystem.mapper.SysOperationLogMapper;
import com.mallmanagesystem.service.IOperationLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 操作日志Service实现类（临时简化版本）
 */
@Service
public class OperationLogServiceImpl extends ServiceImpl<SysOperationLogMapper, SysOperationLog> implements IOperationLogService {

    @Override
    public List<SysOperationLog> exportLogs(Map<String, Object> params) {
        return lambdaQuery()
                .ge(params.containsKey("beginTime"), SysOperationLog::getCreateTime, params.get("beginTime"))
                .le(params.containsKey("endTime"), SysOperationLog::getCreateTime, params.get("endTime"))
                .like(params.containsKey("username"), SysOperationLog::getUsername, params.get("username"))
                .list();
    }

    @Override
    public boolean recordLog(SysOperationLog log) {
        return save(log);
    }

    @Override
    public void recordLogAsync(SysOperationLog log) {
        // TODO: 实现异步记录
        recordLog(log);
    }

    @Override
    public void recordSuccessLog(Long userId, String username, String operationType, String description,
                                String method, String params, String result, String operationIp,
                                String moduleName, String functionName, Integer businessType) {
        SysOperationLog log = new SysOperationLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setOperationType(operationType);
        log.setDescription(description);
        log.setMethod(method);
        log.setParams(params);
        log.setResult(result);
        log.setStatus(0);
        log.setOperationIp(operationIp);
        log.setModuleName(moduleName);
        log.setFunctionName(functionName);
        log.setBusinessType(businessType);
        log.setRequestTime(LocalDateTime.now());
        save(log);
    }

    @Override
    public void recordErrorLog(Long userId, String username, String operationType, String description,
                              String method, String params, String errorMsg, String operationIp,
                              String moduleName, String functionName, Integer businessType) {
        SysOperationLog log = new SysOperationLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setOperationType(operationType);
        log.setDescription(description);
        log.setMethod(method);
        log.setParams(params);
        log.setErrorMsg(errorMsg);
        log.setStatus(1);
        log.setOperationIp(operationIp);
        log.setModuleName(moduleName);
        log.setFunctionName(functionName);
        log.setBusinessType(businessType);
        log.setRequestTime(LocalDateTime.now());
        save(log);
    }

    @Override
    public Map<String, Object> queryLogPage(Map<String, Object> params) {
        // TODO: 实现分页查询
        return new HashMap<>();
    }

    @Override
    public SysOperationLog getLogById(Long logId) {
        return getById(logId);
    }

    @Override
    public boolean cleanLogs() {
        // TODO: 实现清空日志
        return true;
    }

    @Override
    public int deleteLogsByCondition(Map<String, Object> params) {
        // TODO: 实现条件删除
        return 0;
    }

    @Override
    public Map<String, Object> statisticsLogs(Map<String, Object> params) {
        // TODO: 实现日志统计
        return new HashMap<>();
    }

    @Override
    public List<SysOperationLog> getRecentLogs(Integer limit) {
        return lambdaQuery()
                .orderByDesc(SysOperationLog::getCreateTime)
                .last("LIMIT " + limit)
                .list();
    }

    @Override
    public Map<String, Object> getUserOperationStats(Long userId) {
        // TODO: 实现用户操作统计
        return new HashMap<>();
    }

    @Override
    public Map<String, Object> getModuleOperationStats(String moduleName) {
        // TODO: 实现模块操作统计
        return new HashMap<>();
    }
}