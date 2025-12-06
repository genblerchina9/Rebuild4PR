package com.mallmanagesystem.aspect;

import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.util.PermissionUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据权限处理切面
 * 用于处理@DataPermission注解，实现方法级别的数据权限过滤
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Slf4j
@Aspect
@Component
public class DataPermissionAspect {

    @Around("@annotation(com.mallmanagesystem.annotation.DataPermission)")
    public Object handleDataPermission(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            // 获取注解信息
            DataPermission annotation = getDataPermissionAnnotation(joinPoint);
            if (annotation == null) {
                return joinPoint.proceed();
            }

            // 获取当前用户信息
            Long currentUserId = PermissionUtils.getCurrentUserId();
            Long currentUserDeptId = PermissionUtils.getCurrentUserDeptId();
            boolean isAdmin = PermissionUtils.isAdmin();

            // 如果是管理员，直接执行
            if (isAdmin) {
                return joinPoint.proceed();
            }

            // 处理数据权限过滤
            Object[] args = joinPoint.getArgs();
            Object[] filteredArgs = processParameters(args, annotation, currentUserId, currentUserDeptId);

            return joinPoint.proceed(filteredArgs);
        } catch (Exception e) {
            log.error("数据权限处理异常", e);
            throw e;
        }
    }

    /**
     * 获取数据权限注解
     */
    private DataPermission getDataPermissionAnnotation(ProceedingJoinPoint joinPoint) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            return method.getAnnotation(DataPermission.class);
        } catch (Exception e) {
            log.error("获取数据权限注解失败", e);
            return null;
        }
    }

    /**
     * 处理方法参数，添加数据权限过滤条件
     */
    private Object[] processParameters(Object[] args, DataPermission annotation, Long currentUserId, Long currentUserDeptId) {
        if (args == null || args.length == 0) {
            return args;
        }

        Object[] processedArgs = new Object[args.length];
        System.arraycopy(args, 0, processedArgs, 0, args.length);

        for (int i = 0; i < processedArgs.length; i++) {
            if (processedArgs[i] instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> paramMap = (Map<String, Object>) processedArgs[i];
                addDataPermissionToMap(paramMap, annotation, currentUserId, currentUserDeptId);
                processedArgs[i] = paramMap;
            }
        }

        return processedArgs;
    }

    /**
     * 向Map参数中添加数据权限过滤条件
     */
    private void addDataPermissionToMap(Map<String, Object> paramMap, DataPermission annotation,
                                      Long currentUserId, Long currentUserDeptId) {
        DataPermission.DataScope scope = annotation.scope();
        String fieldName = annotation.fieldName();
        String userFieldName = annotation.userFieldName();
        boolean includeChildren = annotation.includeChildren();

        switch (scope) {
            case ALL:
                // 全部数据权限，不需要过滤
                break;

            case CUSTOM:
                // 自定义数据权限，可以根据具体业务处理
                log.debug("应用自定义数据权限过滤");
                break;

            case DEPT:
                // 本部门数据权限
                if (currentUserDeptId != null) {
                    paramMap.put(fieldName, currentUserDeptId);
                    log.debug("应用本部门数据权限过滤，部门ID：{}", currentUserDeptId);
                }
                break;

            case DEPT_AND_CHILD:
                // 本部门及以下数据权限
                if (currentUserDeptId != null) {
                    List<Long> deptIds = getChildDeptIds(currentUserDeptId, includeChildren);
                    if (!deptIds.isEmpty()) {
                        paramMap.put(fieldName + "s", deptIds);
                        log.debug("应用本部门及子部门数据权限过滤，部门ID列表：{}", deptIds);
                    }
                }
                break;

            case SELF:
                // 仅本人数据权限
                if (currentUserId != null) {
                    paramMap.put(userFieldName, currentUserId);
                    log.debug("应用本人数据权限过滤，用户ID：{}", currentUserId);
                }
                break;
        }
    }

    /**
     * 获取子部门ID列表（模拟实现）
     * 实际项目中应该从数据库查询
     */
    private List<Long> getChildDeptIds(Long deptId, boolean includeChildren) {
        List<Long> deptIds = new ArrayList<>();
        deptIds.add(deptId);

        if (includeChildren) {
            // 这里应该递归查询子部门
            // 简化处理，实际项目中需要调用部门服务查询
            log.debug("获取子部门ID列表，父部门ID：{}", deptId);
        }

        return deptIds;
    }

    /**
     * 构建数据权限SQL条件
     * 可以在Service层调用此方法来构建SQL条件
     */
    public static String buildDataPermissionSql(DataPermission.DataScope scope, Long currentUserId, Long currentUserDeptId) {
        StringBuilder sql = new StringBuilder();

        switch (scope) {
            case ALL:
                // 无需过滤
                break;

            case DEPT:
                if (currentUserDeptId != null) {
                    sql.append(" AND dept_id = ").append(currentUserDeptId);
                }
                break;

            case DEPT_AND_CHILD:
                if (currentUserDeptId != null) {
                    sql.append(" AND dept_id IN (").append(currentUserDeptId);
                    // 这里应该添加子部门ID
                    sql.append(")");
                }
                break;

            case SELF:
                if (currentUserId != null) {
                    sql.append(" AND user_id = ").append(currentUserId);
                }
                break;
        }

        return sql.toString();
    }

    /**
     * 获取数据权限过滤条件Map
     * 可以在Service层调用此方法来获取过滤条件
     */
    public static Map<String, Object> getDataPermissionFilter(DataPermission.DataScope scope, Long currentUserId, Long currentUserDeptId) {
        Map<String, Object> filter = new HashMap<>();

        switch (scope) {
            case ALL:
                // 无需过滤
                break;

            case DEPT:
                if (currentUserDeptId != null) {
                    filter.put("deptId", currentUserDeptId);
                }
                break;

            case DEPT_AND_CHILD:
                if (currentUserDeptId != null) {
                    List<Long> deptIds = new ArrayList<>();
                    deptIds.add(currentUserDeptId);
                    // 这里应该添加子部门ID
                    filter.put("deptIds", deptIds);
                }
                break;

            case SELF:
                if (currentUserId != null) {
                    filter.put("userId", currentUserId);
                }
                break;
        }

        return filter;
    }
}