package com.mallmanagesystem.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 数据权限注解
 * 用于标记需要进行数据权限过滤的方法。
 * AOP切面会自动注入组织维度和部门/个人维度的WHERE条件到QueryWrapper参数中。
 *
 * @author system
 * @version 2.0.0
 * @since 2025-11-16
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface DataPermission {

    /**
     * 数据权限范围（当 useRoleScope=false 时生效，作为硬编码值）
     */
    DataScope scope() default DataScope.ALL;

    /**
     * 组织过滤字段名（对应业务表的org_id列）
     */
    String orgFieldName() default "org_id";

    /**
     * 部门过滤字段名（对应业务表的dept_id列）
     */
    String deptFieldName() default "dept_id";

    /**
     * 用户过滤字段名（对应业务表的create_by列）
     */
    String userFieldName() default "create_by";

    /**
     * 是否启用组织维度过滤（Tier1: orgLevel → org_id）
     */
    boolean enableOrgFilter() default true;

    /**
     * 是否启用部门/个人维度过滤（Tier2: dataScope → dept_id/user_id）
     */
    boolean enableDeptFilter() default true;

    /**
     * 是否从用户角色的dataScope动态读取范围值。
     * true（默认）: 从sys_role.data_scope实时读取，取最宽松值。
     * false: 使用注解中 scope() 的硬编码值。
     */
    boolean useRoleScope() default true;

    /**
     * 数据权限范围枚举
     * code值与 sys_role.data_scope 字段对应
     */
    enum DataScope {
        /** 全部数据权限 */
        ALL("1"),
        /** 自定义数据权限（从sys_role_dept读取） */
        CUSTOM("2"),
        /** 本部门数据权限 */
        DEPT("3"),
        /** 本部门及以下数据权限 */
        DEPT_AND_CHILD("4"),
        /** 仅本人数据权限 */
        SELF("5");

        private final String code;

        DataScope(String code) {
            this.code = code;
        }

        public String getCode() {
            return code;
        }

        /**
         * 根据code值获取DataScope枚举
         * @param code 数据范围编码（"1"-"5"）
         * @return 对应的DataScope，未匹配时返回SELF（最严格）
         */
        public static DataScope fromCode(String code) {
            if (code == null) {
                return SELF;
            }
            for (DataScope ds : values()) {
                if (ds.code.equals(code)) {
                    return ds;
                }
            }
            return SELF;
        }
    }
}
