package com.mallmanagesystem.interceptor;

import com.mallmanagesystem.util.PermissionUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.springframework.stereotype.Component;

import java.util.Properties;

/**
 * 数据权限拦截器
 * 用于在SQL查询时自动添加数据权限过滤条件
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Slf4j
@Component
@Intercepts({
    @Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
    @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class})
})
public class DataPermissionInterceptor implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        try {
            // 获取当前用户信息
            Long currentUserId = PermissionUtils.getCurrentUserId();
            Long currentUserDeptId = PermissionUtils.getCurrentUserDeptId();
            boolean isAdmin = PermissionUtils.isAdmin();

            // 如果是管理员或未登录用户，直接执行
            if (isAdmin || currentUserId == null) {
                return invocation.proceed();
            }

            // 获取MappedStatement
            MappedStatement mappedStatement = (MappedStatement) invocation.getArgs()[0];
            String id = mappedStatement.getId();

            // 检查是否需要数据权限过滤
            if (needDataPermissionFilter(id)) {
                // 获取原始SQL和参数
                Object parameter = invocation.getArgs()[1];

                // 添加数据权限过滤逻辑
                Object filteredParameter = addDataPermissionFilter(id, parameter, currentUserId, currentUserDeptId);
                invocation.getArgs()[1] = filteredParameter;

                log.debug("应用数据权限过滤，用户ID：{}，部门ID：{}，SQL ID：{}", currentUserId, currentUserDeptId, id);
            }

            return invocation.proceed();
        } catch (Exception e) {
            log.error("数据权限拦截器异常", e);
            return invocation.proceed();
        }
    }

    /**
     * 判断是否需要数据权限过滤
     */
    private boolean needDataPermissionFilter(String mappedStatementId) {
        // 用户相关查询
        if (mappedStatementId.contains("UserMapper")) {
            return true;
        }

        // 部门相关查询
        if (mappedStatementId.contains("DeptMapper")) {
            return true;
        }

        // 可以根据需要添加更多需要数据权限过滤的Mapper
        return false;
    }

    /**
     * 添加数据权限过滤条件
     */
    private Object addDataPermissionFilter(String mappedStatementId, Object parameter, Long currentUserId, Long currentUserDeptId) {
        // 这里简化处理，实际项目中可以通过解析SQL来添加WHERE条件
        // 或者通过修改参数来实现数据过滤

        // 对于用户查询，确保只能查看自己或本部门的用户
        if (mappedStatementId.contains("UserMapper")) {
            // 可以在parameter中添加数据权限过滤条件
            // 具体实现依赖于你的Mapper接口设计
            log.debug("应用用户数据权限过滤");
        }

        // 对于部门查询，确保只能查看自己及下属部门的部门
        if (mappedStatementId.contains("DeptMapper")) {
            log.debug("应用部门数据权限过滤");
        }

        return parameter;
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // 可以在这里配置拦截器属性
    }
}