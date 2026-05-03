package com.mallmanagesystem.util;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.annotation.DataPermission.DataScope;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysRoleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 数据权限范围解析工具
 * 封装角色dataScope解析、部门树收集、Wrapper条件注入等核心逻辑。
 * <p>
 * 使用请求级ThreadLocal缓存，同一请求内只解析一次。
 *
 * @author system
 * @version 2.0.0
 * @since 2025-11-16
 */
@Slf4j
@Component
public class DataScopeHelper {

    private final SysRoleMapper sysRoleMapper;
    private final SysDeptMapper sysDeptMapper;

    public DataScopeHelper(SysRoleMapper sysRoleMapper, SysDeptMapper sysDeptMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysDeptMapper = sysDeptMapper;
    }

    // =================== 请求级缓存 ===================

    private static final ThreadLocal<DataScopeContext> CONTEXT_THREAD_LOCAL = new ThreadLocal<>();

    /**
     * 解析当前用户的数据权限上下文（带请求级缓存）
     */
    public DataScopeContext resolveContext(Long userId, Long deptId, Long orgId, Integer orgLevel) {
        DataScopeContext ctx = CONTEXT_THREAD_LOCAL.get();
        if (ctx != null && Objects.equals(ctx.getUserId(), userId)) {
            return ctx;
        }

        ctx = new DataScopeContext();
        ctx.setUserId(userId);
        ctx.setDeptId(deptId);
        ctx.setOrgId(orgId);
        ctx.setOrgLevel(orgLevel);

        // 解析最宽松的dataScope
        DataScope scope = resolveDataScope(userId);
        ctx.setScope(scope);

        // 解析可见部门ID列表
        List<Long> deptIds = resolveDeptIds(userId, deptId, scope);
        ctx.setDeptIds(deptIds);

        CONTEXT_THREAD_LOCAL.set(ctx);
        return ctx;
    }

    /**
     * 清理请求级缓存（由拦截器在afterCompletion中调用）
     */
    public static void clearRequestCache() {
        CONTEXT_THREAD_LOCAL.remove();
    }

    // =================== 核心解析方法 ===================

    /**
     * 解析用户所有角色中最宽松的dataScope
     * 规则：取code值最小的（"1"=ALL最宽松，"5"=SELF最严格）
     */
    public DataScope resolveDataScope(Long userId) {
        if (userId == null) {
            return DataScope.SELF;
        }

        try {
            List<SysRole> roles = sysRoleMapper.selectRolesByUserId(userId);
            if (roles == null || roles.isEmpty()) {
                log.debug("用户{}无角色，默认SELF权限", userId);
                return DataScope.SELF;
            }

            String minCode = "5";
            for (SysRole role : roles) {
                String scope = role.getDataScope();
                if (scope != null && scope.compareTo(minCode) < 0) {
                    minCode = scope;
                }
            }
            return DataScope.fromCode(minCode);
        } catch (Exception e) {
            log.error("解析用户{}的dataScope失败", userId, e);
            return DataScope.SELF;
        }
    }

    /**
     * 根据dataScope解析可见的部门ID列表
     *
     * @return 部门ID列表。null表示不需要部门过滤，空列表表示无可见部门。
     */
    public List<Long> resolveDeptIds(Long userId, Long currentDeptId, DataScope scope) {
        if (scope == null) {
            return null;
        }

        switch (scope) {
            case ALL:
                return null; // 不过滤

            case CUSTOM:
                return resolveCustomDeptIds(userId);

            case DEPT:
                if (currentDeptId != null) {
                    return Collections.singletonList(currentDeptId);
                }
                return Collections.emptyList();

            case DEPT_AND_CHILD:
                return collectDeptTreeIds(currentDeptId);

            case SELF:
                return null; // SELF按userId过滤，不按dept过滤

            default:
                return null;
        }
    }

    // =================== Wrapper条件注入 ===================

    /**
     * 向AbstractWrapper注入数据权限过滤条件
     * 同时兼容 QueryWrapper 和 LambdaQueryWrapper（通过 apply 方法）
     */
    public void applyFilters(AbstractWrapper<?, ?, ?> wrapper, DataPermission annotation, DataScopeContext ctx) {
        if (wrapper == null || ctx == null) {
            return;
        }

        // Tier1: 组织维度过滤
        if (annotation.enableOrgFilter()) {
            applyOrgFilter(wrapper, annotation.orgFieldName(), ctx.getOrgId(), ctx.getOrgLevel());
        }

        // Tier2: 部门/个人维度过滤
        if (annotation.enableDeptFilter()) {
            DataScope scope = annotation.useRoleScope() ? ctx.getScope() : annotation.scope();
            applyScopeFilter(wrapper, annotation, scope, ctx);
        }
    }

    /**
     * 向Map参数注入过滤条件（兼容旧代码）
     */
    public void applyToMap(Map<String, Object> paramMap, DataPermission annotation, DataScopeContext ctx) {
        if (paramMap == null || ctx == null) {
            return;
        }

        // Tier1: 组织过滤
        if (annotation.enableOrgFilter()) {
            Integer orgLevel = ctx.getOrgLevel();
            Long orgId = ctx.getOrgId();
            if (orgLevel != null && orgLevel != 1 && orgId != null) {
                paramMap.put(annotation.orgFieldName(), orgId);
            }
        }

        // Tier2: 部门/个人过滤
        if (annotation.enableDeptFilter()) {
            DataScope scope = annotation.useRoleScope() ? ctx.getScope() : annotation.scope();
            switch (scope) {
                case ALL:
                    break;
                case CUSTOM:
                case DEPT:
                case DEPT_AND_CHILD:
                    List<Long> deptIds = ctx.getDeptIds();
                    if (deptIds != null && !deptIds.isEmpty()) {
                        paramMap.put(annotation.deptFieldName() + "s", deptIds);
                    } else {
                        paramMap.put("_noDeptAccess", true);
                    }
                    break;
                case SELF:
                    if (ctx.getUserId() != null) {
                        paramMap.put(annotation.userFieldName(), ctx.getUserId());
                    }
                    break;
            }
        }
    }

    // =================== 便捷公共 API（自动从 SecurityUtils 取上下文） ===================

    /**
     * 默认字段名：org_id / dept_id / create_by。覆盖适用于绝大多数表。
     */
    public static final String DEFAULT_ORG_FIELD = "org_id";
    public static final String DEFAULT_DEPT_FIELD = "dept_id";
    public static final String DEFAULT_USER_FIELD = "create_by";

    /**
     * 一键给 Wrapper 注入数据权限过滤（默认字段名）。
     * 在 Service 内部 new QueryWrapper() 后调用此方法即可，自动从 SecurityUtils 取当前用户上下文。
     * 超管 / 未登录场景自动跳过，调用方无需判断。
     */
    public void applyTo(AbstractWrapper<?, ?, ?> wrapper) {
        applyTo(wrapper, DEFAULT_ORG_FIELD, DEFAULT_DEPT_FIELD, DEFAULT_USER_FIELD);
    }

    /**
     * 一键给 Wrapper 注入数据权限过滤（自定义字段名，针对带表别名或字段名不同的场景）。
     */
    public void applyTo(AbstractWrapper<?, ?, ?> wrapper, String orgField, String deptField, String userField) {
        if (wrapper == null) return;
        if (com.mallmanagesystem.util.SecurityUtils.isSuperAdmin()) return;
        Long userId = com.mallmanagesystem.util.SecurityUtils.getCurrentUserId();
        if (userId == null) return;
        DataScopeContext ctx = resolveContext(
                userId,
                com.mallmanagesystem.util.SecurityUtils.getCurrentDeptId(),
                com.mallmanagesystem.util.SecurityUtils.getCurrentOrgId(),
                com.mallmanagesystem.util.SecurityUtils.getCurrentOrgLevel());
        applyFilters(wrapper, syntheticAnnotation(orgField, deptField, userField), ctx);
    }

    /**
     * 构造 SQL 片段（用于注入 XML Mapper 的拼接 SQL，如 ${dataScopeSql}）。
     * 返回示例：" AND c.org_id = 1001 AND c.dept_id IN (101,102)" 或空串。
     * 调用方需保证 SQL 使用 ${} 占位符接收，并确保字段已正确转义。
     */
    public String buildSqlSnippet(String orgField, String deptField, String userField) {
        if (com.mallmanagesystem.util.SecurityUtils.isSuperAdmin()) return "";
        Long userId = com.mallmanagesystem.util.SecurityUtils.getCurrentUserId();
        if (userId == null) return "";
        DataScopeContext ctx = resolveContext(
                userId,
                com.mallmanagesystem.util.SecurityUtils.getCurrentDeptId(),
                com.mallmanagesystem.util.SecurityUtils.getCurrentOrgId(),
                com.mallmanagesystem.util.SecurityUtils.getCurrentOrgLevel());

        StringBuilder sb = new StringBuilder();
        // Tier1 组织过滤
        Integer orgLevel = ctx.getOrgLevel();
        Long orgId = ctx.getOrgId();
        if (orgLevel != null && orgLevel != 1 && orgId != null) {
            sb.append(" AND ").append(orgField).append(" = ").append(orgId);
        }
        // Tier2 部门/个人过滤
        // 注意：deptField/userField 为 null 时表示该表没有对应字段，应跳过该维度过滤（仅保留 Tier1 组织过滤）
        DataScope scope = ctx.getScope();
        if (scope != null) {
            switch (scope) {
                case ALL:
                    break;
                case CUSTOM:
                case DEPT:
                case DEPT_AND_CHILD:
                    if (deptField == null) break; // 该表无 dept 字段，跳过 dept 过滤
                    List<Long> deptIds = ctx.getDeptIds();
                    if (deptIds != null && !deptIds.isEmpty()) {
                        sb.append(" AND ").append(deptField).append(" IN (");
                        for (int i = 0; i < deptIds.size(); i++) {
                            if (i > 0) sb.append(",");
                            sb.append(deptIds.get(i));
                        }
                        sb.append(")");
                    } else {
                        sb.append(" AND ").append(deptField).append(" = -1");
                    }
                    break;
                case SELF:
                    if (userField == null) break; // 该表无 user 字段，跳过 self 过滤
                    if (ctx.getUserId() != null) {
                        sb.append(" AND ").append(userField).append(" = ").append(ctx.getUserId());
                    }
                    break;
            }
        }
        return sb.toString();
    }

    /**
     * 默认字段名版本，便于在 XML Mapper 中直接 ${dataScopeSql}。
     */
    public String buildSqlSnippet() {
        return buildSqlSnippet(DEFAULT_ORG_FIELD, DEFAULT_DEPT_FIELD, DEFAULT_USER_FIELD);
    }

    /**
     * 构造 DataPermission 注解的合成实例，用于复用 applyFilters。
     */
    private DataPermission syntheticAnnotation(final String orgField, final String deptField, final String userField) {
        return new DataPermission() {
            @Override public DataScope scope() { return DataScope.ALL; }
            @Override public String orgFieldName() { return orgField; }
            @Override public String deptFieldName() { return deptField; }
            @Override public String userFieldName() { return userField; }
            @Override public boolean enableOrgFilter() { return true; }
            @Override public boolean enableDeptFilter() { return true; }
            @Override public boolean useRoleScope() { return true; }
            @Override public Class<DataPermission> annotationType() { return DataPermission.class; }
        };
    }

    // =================== 私有方法 ===================

    private void applyOrgFilter(AbstractWrapper<?, ?, ?> wrapper, String orgFieldName,
                                Long orgId, Integer orgLevel) {
        if (orgLevel == null || orgLevel == 1) {
            return; // 总部用户不看组织
        }
        if (orgId != null) {
            wrapper.apply(orgFieldName + " = {0}", orgId);
            log.debug("应用组织过滤: {} = {}", orgFieldName, orgId);
        }
    }

    private void applyScopeFilter(AbstractWrapper<?, ?, ?> wrapper, DataPermission annotation,
                                  DataScope scope, DataScopeContext ctx) {
        // 注意：deptFieldName/userFieldName 为 null 时表示该表没有对应字段，跳过对应过滤
        switch (scope) {
            case ALL:
                // 不过滤
                break;

            case CUSTOM:
            case DEPT:
            case DEPT_AND_CHILD:
                if (annotation.deptFieldName() == null) {
                    log.debug("表无 dept 字段，跳过部门过滤");
                    break;
                }
                List<Long> deptIds = ctx.getDeptIds();
                if (deptIds != null && !deptIds.isEmpty()) {
                    if (deptIds.size() == 1) {
                        wrapper.apply(annotation.deptFieldName() + " = {0}", deptIds.get(0));
                    } else {
                        StringBuilder placeholders = new StringBuilder();
                        Object[] params = new Object[deptIds.size()];
                        for (int i = 0; i < deptIds.size(); i++) {
                            if (i > 0) {
                                placeholders.append(",");
                            }
                            placeholders.append("{").append(i).append("}");
                            params[i] = deptIds.get(i);
                        }
                        wrapper.apply(annotation.deptFieldName() + " IN (" + placeholders.toString() + ")", params);
                    }
                    log.debug("应用部门过滤: {} scope={}, deptIds={}", annotation.deptFieldName(), scope, deptIds);
                } else {
                    // 无可见部门 → 返回空结果（用不存在的ID避免Druid SQL防火墙拦截）
                    wrapper.apply(annotation.deptFieldName() + " = -1");
                    log.debug("无可见部门，应用空结果过滤");
                }
                break;

            case SELF:
                if (annotation.userFieldName() == null) {
                    log.debug("表无 user 字段，跳过本人过滤");
                    break;
                }
                if (ctx.getUserId() != null) {
                    wrapper.apply(annotation.userFieldName() + " = {0}", ctx.getUserId());
                    log.debug("应用本人数据过滤: {} = {}", annotation.userFieldName(), ctx.getUserId());
                }
                break;
        }
    }

    /**
     * 收集自定义部门ID（从sys_role_dept）
     */
    private List<Long> resolveCustomDeptIds(Long userId) {
        try {
            List<SysRole> roles = sysRoleMapper.selectRolesByUserId(userId);
            Set<Long> deptIdSet = new HashSet<>();
            if (roles != null) {
                for (SysRole role : roles) {
                    List<Long> roleDeptIds = sysRoleMapper.selectRoleDeptIds(role.getId());
                    if (roleDeptIds != null) {
                        deptIdSet.addAll(roleDeptIds);
                    }
                }
            }
            return new ArrayList<>(deptIdSet);
        } catch (Exception e) {
            log.error("解析用户{}的自定义部门失败", userId, e);
            return Collections.emptyList();
        }
    }

    /**
     * 递归收集部门树ID
     */
    private List<Long> collectDeptTreeIds(Long deptId) {
        List<Long> result = new ArrayList<>();
        if (deptId == null) {
            return result;
        }
        result.add(deptId);
        collectChildDeptIds(deptId, result);
        return result;
    }

    private void collectChildDeptIds(Long parentId, List<Long> result) {
        try {
            List<SysDept> children = sysDeptMapper.selectChildrenByParentId(parentId);
            if (children != null) {
                for (SysDept child : children) {
                    result.add(child.getId());
                    collectChildDeptIds(child.getId(), result);
                }
            }
        } catch (Exception e) {
            log.error("递归收集子部门失败, parentId={}", parentId, e);
        }
    }

    // =================== 上下文对象 ===================

    /**
     * 数据权限上下文（请求级缓存）
     */
    public static class DataScopeContext {
        private Long userId;
        private Long deptId;
        private Long orgId;
        private Integer orgLevel;
        private DataScope scope;
        private List<Long> deptIds;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }

        public Long getDeptId() { return deptId; }
        public void setDeptId(Long deptId) { this.deptId = deptId; }

        public Long getOrgId() { return orgId; }
        public void setOrgId(Long orgId) { this.orgId = orgId; }

        public Integer getOrgLevel() { return orgLevel; }
        public void setOrgLevel(Integer orgLevel) { this.orgLevel = orgLevel; }

        public DataScope getScope() { return scope; }
        public void setScope(DataScope scope) { this.scope = scope; }

        public List<Long> getDeptIds() { return deptIds; }
        public void setDeptIds(List<Long> deptIds) { this.deptIds = deptIds; }
    }
}
