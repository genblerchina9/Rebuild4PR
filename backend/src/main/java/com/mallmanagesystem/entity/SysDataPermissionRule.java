package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 数据权限规则实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_data_permission_rule")
public class SysDataPermissionRule {

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 规则名称
     */
    @TableField("rule_name")
    private String ruleName;

    /**
     * 控制对象：USER/DEPT/ASSET/MERCHANT/POS/PRICE/CONTRACT
     */
    @TableField("control_object")
    private String controlObject;

    /**
     * 组织层级权限配置（JSON格式）
     */
    @TableField("org_level_control")
    private String orgLevelControl;

    /**
     * 数据权限范围类型
     */
    @TableField("data_scope_type")
    private Integer dataScopeType;

    /**
     * 权限范围表达式
     */
    @TableField("scope_expression")
    private String scopeExpression;

    /**
     * SQL条件语句
     */
    @TableField("sql_condition")
    private String sqlCondition;

    /**
     * 规则描述
     */
    @TableField("description")
    private String description;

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
     * 是否启用
     */
    public boolean isEnabled() {
        return Integer.valueOf(1).equals(this.status);
    }

    /**
     * 控制对象枚举
     */
    public enum ControlObject {
        USER("用户", "USER"),
        ORG("组织架构", "ORG"),
        ASSET("资产", "ASSET"),
        MERCHANT("商户", "MERCHANT"),
        POS("POS机", "POS"),
        PRICE("价格", "PRICE"),
        CONTRACT("合同", "CONTRACT");

        private final String name;
        private final String code;

        ControlObject(String name, String code) {
            this.name = name;
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public String getCode() {
            return code;
        }

        public static ControlObject getByCode(String code) {
            for (ControlObject object : values()) {
                if (object.getCode().equals(code)) {
                    return object;
                }
            }
            return null;
        }

        public static String getNameByCode(String code) {
            ControlObject object = getByCode(code);
            return object != null ? object.getName() : "未知";
        }
    }

    /**
     * 获取控制对象名称
     */
    public String getControlObjectName() {
        return ControlObject.getNameByCode(this.controlObject);
    }
}