package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 资源权限范围规则实体类
 * 用于定义不同资源类型在不同权限范围下的SQL过滤条件
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_resource_scope_rule")
public class SysResourceScopeRule {

    /**
     * 规则ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 资源类型
     */
    @TableField("resource_type")
    private String resourceType;

    /**
     * 权限范围类型
     */
    @TableField("scope_type")
    private Integer scopeType;

    /**
     * 规则名称
     */
    @TableField("rule_name")
    private String ruleName;

    /**
     * 权限范围表达式
     */
    @TableField("scope_expression")
    private String scopeExpression;

    /**
     * SQL条件模板（支持参数替换）
     */
    @TableField("sql_condition_template")
    private String sqlConditionTemplate;

    /**
     * 条件参数配置（JSON格式）
     */
    @TableField("condition_params")
    private String conditionParams;

    /**
     * 优先级（数字越大优先级越高）
     */
    @TableField("priority")
    private Integer priority;

    /**
     * 是否系统规则：0否 1是
     */
    @TableField("is_system_rule")
    private Integer isSystemRule;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

    /**
     * 创建者
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 规则描述
     */
    @TableField("description")
    private String description;

    /**
     * 检查是否启用
     */
    public boolean isEnabled() {
        return Integer.valueOf(1).equals(this.status);
    }

    /**
     * 检查是否为系统规则
     */
    public boolean isSystemRule() {
        return Integer.valueOf(1).equals(this.isSystemRule);
    }

    /**
     * 获取规则的唯一标识
     */
    public String getUniqueKey() {
        return String.format("%s:%s", resourceType, scopeType);
    }
}