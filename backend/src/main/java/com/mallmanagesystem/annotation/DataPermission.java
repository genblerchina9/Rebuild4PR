package com.mallmanagesystem.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 数据权限注解
 * 用于标记需要进行数据权限过滤的方法
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface DataPermission {

    /**
     * 数据权限范围
     */
    DataScope scope() default DataScope.ALL;

    /**
     * 权限字段名（默认为dept_id）
     */
    String fieldName() default "dept_id";

    /**
     * 用户字段名（默认为user_id）
     */
    String userFieldName() default "user_id";

    /**
     * 是否包含下级部门
     */
    boolean includeChildren() default true;

    /**
     * 数据权限范围枚举
     */
    enum DataScope {
        /**
         * 全部数据权限
         */
        ALL,

        /**
         * 自定义数据权限
         */
        CUSTOM,

        /**
         * 本部门数据权限
         */
        DEPT,

        /**
         * 本部门及以下数据权限
         */
        DEPT_AND_CHILD,

        /**
         * 仅本人数据权限
         */
        SELF
    }
}