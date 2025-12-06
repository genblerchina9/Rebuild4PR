package com.mallmanagesystem.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 权限矩阵保存请求DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-01
 */
@Data
public class PermissionMatrixSaveRequest {

    /**
     * 资源类型
     */
    private String resourceType;

    /**
     * 权限主体类型 (USER/ROLE)
     */
    private String subjectType;

    /**
     * 权限主体ID (用户ID或角色ID)
     */
    private Long subjectId;

    /**
     * 权限配置列表
     */
    private List<PermissionConfigRequest> permissions;

    /**
     * 权限配置请求
     */
    @Data
    public static class PermissionConfigRequest {

        /**
         * 操作类型
         */
        private String operationType;

        /**
         * 权限范围配置
         */
        private Map<String, Boolean> permissions;

        /**
         * 自定义配置
         */
        private CustomConfig customConfig;
    }

    /**
     * 自定义配置
     */
    @Data
    public static class CustomConfig {

        /**
         * SQL条件表达式
         */
        private String sqlCondition;

        /**
         * 配置描述
         */
        private String description;
    }
}