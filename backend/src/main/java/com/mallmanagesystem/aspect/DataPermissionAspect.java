package com.mallmanagesystem.aspect;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.DataScopeHelper.DataScopeContext;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 数据权限处理切面
 * 拦截 @DataPermission 注解的方法，自动注入组织和部门维度的WHERE条件。
 * <p>
 * 过滤流程：
 * 1. Admin用户 → 跳过所有过滤
 * 2. Tier1 组织过滤：orgLevel≠1 → WHERE org_id = 当前orgId
 * 3. Tier2 数据范围过滤：role.dataScope → WHERE dept_id/create_by
 *
 * @author system
 * @version 2.0.0
 * @since 2025-11-16
 */
@Slf4j
@Aspect
@Component
public class DataPermissionAspect {

    private final DataScopeHelper dataScopeHelper;

    public DataPermissionAspect(DataScopeHelper dataScopeHelper) {
        this.dataScopeHelper = dataScopeHelper;
    }

    @Around("@annotation(dataPermission)")
    public Object handleDataPermission(ProceedingJoinPoint joinPoint, DataPermission dataPermission) throws Throwable {
        try {
            // 1. Admin跳过
            if (SecurityUtils.isSuperAdmin()) {
                log.debug("Admin用户跳过数据权限过滤");
                return joinPoint.proceed();
            }

            // 2. 获取用户上下文
            Long userId = SecurityUtils.getCurrentUserId();
            Long deptId = SecurityUtils.getCurrentDeptId();
            Long orgId = SecurityUtils.getCurrentOrgId();
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();

            // 未登录用户不过滤（交给其他安全机制处理）
            if (userId == null) {
                log.debug("未检测到用户上下文，跳过数据权限过滤");
                return joinPoint.proceed();
            }

            // 3. 解析数据权限上下文（带请求级缓存）
            DataScopeContext ctx = dataScopeHelper.resolveContext(userId, deptId, orgId, orgLevel);

            // 4. 遍历参数，注入过滤条件
            Object[] args = joinPoint.getArgs();
            if (args != null && args.length > 0) {
                for (int i = 0; i < args.length; i++) {
                    if (args[i] instanceof AbstractWrapper) {
                        dataScopeHelper.applyFilters((AbstractWrapper<?, ?, ?>) args[i], dataPermission, ctx);
                        log.debug("数据权限条件已注入 AbstractWrapper 参数[{}]", i);
                    } else if (args[i] instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> paramMap = (Map<String, Object>) args[i];
                        dataScopeHelper.applyToMap(paramMap, dataPermission, ctx);
                        log.debug("数据权限条件已注入 Map 参数[{}]", i);
                    }
                }
            }

            return joinPoint.proceed(args);
        } catch (Throwable e) {
            log.error("数据权限切面处理异常", e);
            throw e;
        }
    }
}
