package com.mallmanagesystem.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限验证注解
 * 用于方法级别的细粒度权限控制
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-03
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 权限标识
     */
    String value() default "";

    /**
     * 权限标识列表（多个权限满足其一即可）
     */
    String[] permissions() default {};

    /**
     * 资源类型（如user, role, dept, menu等）
     */
    String resource() default "";

    /**
     * 操作类型（如add, edit, delete, view等）
     */
    String operation() default "";

    /**
     * 是否需要管理员权限
     */
    boolean admin() default false;

    /**
     * 是否需要系统管理权限
     */
    boolean system() default false;

    /**
     * 数据权限检查（检查用户是否只能访问自己的数据）
     */
    boolean owner() default false;

    /**
     * 部门权限检查（检查用户是否只能访问自己部门的数据）
     */
    boolean dept() default false;

    /**
     * 权限检查模式
     * ANY: 满足任意一个权限即可
     * ALL: 需要满足所有权限
     */
    Mode mode() default Mode.ANY;

    /**
     * 权限检查模式
     */
    enum Mode {
        ANY,    // 满足任意一个权限即可
        ALL     // 需要满足所有权限
    }
}