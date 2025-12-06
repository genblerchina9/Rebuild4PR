package com.mallmanagesystem.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 权限矩阵响应DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-01
 */
@Data
public class PermissionMatrixResponse {

    /**
     * 资源类型
     */
    private String resourceType;

    /**
     * 权限主体ID
     */
    private Long subjectId;

    /**
     * 权限主体名称
     */
    private String subjectName;

    /**
     * 权限配置列表
     */
    private List<PermissionConfigResponse> permissions;

    /**
     * 权限配置响应
     */
    @Data
    public static class PermissionConfigResponse {

        /**
         * 操作类型
         */
        private String operationType;

        /**
         * 操作名称
         */
        private String operationName;

        /**
         * 权限范围配置
         */
        private Map<String, Boolean> permissions;

        /**
         * 自定义配置
         */
        private CustomConfigResponse customConfig;

        /**
         * 是否只读
         */
        private Boolean readOnly;
    }

    /**
     * 自定义配置响应
     */
    @Data
    public static class CustomConfigResponse {

        /**
         * SQL条件表达式
         */
        private String sqlCondition;

        /**
         * 配置描述
         */
        private String description;

        /**
         * 规则模板
         */
        private String ruleTemplate;

        /**
         * 是否有效
         */
        private Boolean valid;
    }
}