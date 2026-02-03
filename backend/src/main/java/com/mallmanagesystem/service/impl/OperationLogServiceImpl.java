package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysOperationLog;
import com.mallmanagesystem.mapper.SysOperationLogMapper;
import com.mallmanagesystem.service.IOperationLogService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 操作日志Service实现类
 */
@Service
public class OperationLogServiceImpl extends ServiceImpl<SysOperationLogMapper, SysOperationLog> implements IOperationLogService {

    @Override
    public List<SysOperationLog> exportLogs(Map<String, Object> params) {
        return lambdaQuery()
                .ge(params.containsKey("beginTime") && params.get("beginTime") != null, SysOperationLog::getCreateTime, params.get("beginTime"))
                .le(params.containsKey("endTime") && params.get("endTime") != null, SysOperationLog::getCreateTime, params.get("endTime"))
                .like(params.containsKey("username") && params.get("username") != null, SysOperationLog::getUsername, params.get("username"))
                .orderByDesc(SysOperationLog::getCreateTime)
                .list();
    }

    @Override
    public boolean recordLog(SysOperationLog log) {
        return save(log);
    }

    @Async("auditLogExecutor")
    @Override
    public void recordLogAsync(SysOperationLog log) {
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
        int pageNum = params.get("pageNum") != null ? (Integer) params.get("pageNum") : 1;
        int pageSize = params.get("pageSize") != null ? (Integer) params.get("pageSize") : 10;

        Page<SysOperationLog> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();

        Object username = params.get("username");
        if (username != null && StringUtils.hasText(username.toString())) {
            wrapper.like(SysOperationLog::getUsername, username.toString());
        }

        Object operationType = params.get("operationType");
        if (operationType != null && StringUtils.hasText(operationType.toString())) {
            wrapper.eq(SysOperationLog::getOperationType, operationType.toString());
        }

        Object moduleName = params.get("moduleName");
        if (moduleName != null && StringUtils.hasText(moduleName.toString())) {
            wrapper.like(SysOperationLog::getModuleName, moduleName.toString());
        }

        Object status = params.get("status");
        if (status != null) {
            wrapper.eq(SysOperationLog::getStatus, status);
        }

        Object businessType = params.get("businessType");
        if (businessType != null) {
            wrapper.eq(SysOperationLog::getBusinessType, businessType);
        }

        Object operationIp = params.get("operationIp");
        if (operationIp != null && StringUtils.hasText(operationIp.toString())) {
            wrapper.like(SysOperationLog::getOperationIp, operationIp.toString());
        }

        Object beginTime = params.get("beginTime");
        if (beginTime != null) {
            wrapper.ge(SysOperationLog::getCreateTime, beginTime);
        }

        Object endTime = params.get("endTime");
        if (endTime != null) {
            wrapper.le(SysOperationLog::getCreateTime, endTime);
        }

        // 关键字搜索（操作人、IP、描述）
        Object keyword = params.get("keyword");
        if (keyword != null && StringUtils.hasText(keyword.toString())) {
            String kw = keyword.toString();
            wrapper.and(w -> w.like(SysOperationLog::getUsername, kw)
                    .or().like(SysOperationLog::getOperationIp, kw)
                    .or().like(SysOperationLog::getDescription, kw));
        }

        wrapper.orderByDesc(SysOperationLog::getCreateTime);

        IPage<SysOperationLog> result = page(page, wrapper);

        Map<String, Object> map = new HashMap<>();
        map.put("rows", result.getRecords());
        map.put("total", result.getTotal());
        map.put("pageNum", (int) result.getCurrent());
        map.put("pageSize", (int) result.getSize());
        return map;
    }

    @Override
    public SysOperationLog getLogById(Long logId) {
        return getById(logId);
    }

    @Override
    public boolean cleanLogs() {
        return remove(new LambdaQueryWrapper<>());
    }

    @Override
    public int deleteLogsByCondition(Map<String, Object> params) {
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        if (beginTime != null) {
            wrapper.ge(SysOperationLog::getCreateTime, beginTime);
        }
        if (endTime != null) {
            wrapper.le(SysOperationLog::getCreateTime, endTime);
        }
        return baseMapper.delete(wrapper);
    }

    @Override
    public Map<String, Object> statisticsLogs(Map<String, Object> params) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCount", count());
        stats.put("successCount", lambdaQuery().eq(SysOperationLog::getStatus, 0).count());
        stats.put("failCount", lambdaQuery().eq(SysOperationLog::getStatus, 1).count());
        return stats;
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
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCount", lambdaQuery().eq(SysOperationLog::getUserId, userId).count());
        stats.put("successCount", lambdaQuery().eq(SysOperationLog::getUserId, userId).eq(SysOperationLog::getStatus, 0).count());
        stats.put("failCount", lambdaQuery().eq(SysOperationLog::getUserId, userId).eq(SysOperationLog::getStatus, 1).count());
        return stats;
    }

    @Override
    public Map<String, Object> getModuleOperationStats(String moduleName) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCount", lambdaQuery().eq(SysOperationLog::getModuleName, moduleName).count());
        stats.put("successCount", lambdaQuery().eq(SysOperationLog::getModuleName, moduleName).eq(SysOperationLog::getStatus, 0).count());
        stats.put("failCount", lambdaQuery().eq(SysOperationLog::getModuleName, moduleName).eq(SysOperationLog::getStatus, 1).count());
        return stats;
    }
}
