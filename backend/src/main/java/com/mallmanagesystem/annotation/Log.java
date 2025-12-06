package com.mallmanagesystem.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解
 * 用于标记需要进行日志记录的方法
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {

    /**
     * 模块名称
     */
    String module() default "";

    /**
     * 功能名称
     */
    String function() default "";

    /**
     * 操作描述
     */
    String description() default "";

    /**
     * 业务类型（0其他 1新增 2修改 3删除 4授权 5导出 6导入 7强退 8生成代码 9清空数据）
     */
    BusinessType businessType() default BusinessType.OTHER;

    /**
     * 是否保存请求参数
     */
    boolean saveRequestData() default true;

    /**
     * 是否保存响应数据
     */
    boolean saveResponseData() default false;

    /**
     * 操作类型
     */
    String operationType() default "";

    /**
     * 业务类型枚举
     */
    enum BusinessType {
        /**
         * 其他
         */
        OTHER,

        /**
         * 新增
         */
        INSERT,

        /**
         * 修改
         */
        UPDATE,

        /**
         * 删除
         */
        DELETE,

        /**
         * 授权
         */
        GRANT,

        /**
         * 导出
         */
        EXPORT,

        /**
         * 导入
         */
        IMPORT,

        /**
         * 强退
         */
        FORCE,

        /**
         * 生成代码
         */
        GENCODE,

        /**
         * 清空数据
         */
        CLEAN,

        /**
         * 查询
         */
        SELECT,

        /**
         * 登录
         */
        LOGIN,

        /**
         * 登出
         */
        LOGOUT,

        /**
         * 上传
         */
        UPLOAD,

        /**
         * 下载
         */
        DOWNLOAD
    }
}