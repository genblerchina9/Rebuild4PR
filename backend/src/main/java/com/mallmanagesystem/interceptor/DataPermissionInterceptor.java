package com.mallmanagesystem.interceptor;

import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.util.Properties;

/**
 * 数据权限拦截器
 *
 * @deprecated 已被 {@link com.mallmanagesystem.annotation.DataPermission} 注解 +
 *             {@link com.mallmanagesystem.aspect.DataPermissionAspect} 切面替代。
 *             默认不启用，如需恢复请配置 datapermission.interceptor.enabled=true
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Deprecated
@Slf4j
// @Component  -- 已禁用，使用@DataPermission注解方式替代
@Intercepts({
    @Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
    @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class})
})
public class DataPermissionInterceptor implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        return invocation.proceed();
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
    }
}
