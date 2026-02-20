package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 组织架构实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_organization")
public class SysOrganization {

    /**
     * 组织ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 组织名称
     */
    @TableField("org_name")
    private String orgName;

    /**
     * 组织编码
     */
    @TableField("org_code")
    private String orgCode;

    /**
     * 组织层级：1总部 2门店/项目 3部门 4团队
     */
    @TableField("org_level")
    private Integer orgLevel;

    /**
     * 父组织ID
     */
    @TableField("parent_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentId;

    /**
     * 组织路径：1/1001/1001
     */
    @TableField("org_path")
    private String orgPath;

    /**
     * 显示排序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 负责人
     */
    @TableField("leader")
    private String leader;

    /**
     * 负责人电话
     */
    @TableField("leader_phone")
    private String leaderPhone;

    /**
     * 联系电话
     */
    @TableField("contact_phone")
    private String contactPhone;

    /**
     * 项目总建筑面积（m²）
     */
    @TableField(value = "total_area", updateStrategy = FieldStrategy.IGNORED)
    private BigDecimal totalArea;

    /**
     * 可租赁面积（m²），业态规划基准
     */
    @TableField(value = "rentable_area", updateStrategy = FieldStrategy.IGNORED)
    private BigDecimal rentableArea;

    /**
     * 地址
     */
    @TableField("address")
    private String address;

    /**
     * 业务范围
     */
    @TableField("business_scope")
    private String businessScope;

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
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 子组织列表（非数据库字段）
     */
    @TableField(exist = false)
    private java.util.List<SysOrganization> children;

    /**
     * 组织层级名称（非数据库字段）
     */
    @TableField(exist = false)
    private String orgLevelName;

    /**
     * 父组织名称（非数据库字段）
     */
    @TableField(exist = false)
    private String parentName;

    /**
     * 组织类型枚举
     */
    public enum OrgLevel {
        HEADQUARTERS(1, "总部"),
        STORE(2, "门店/项目"),
        DEPARTMENT(3, "部门"),
        TEAM(4, "团队");

        private final Integer code;
        private final String name;

        OrgLevel(Integer code, String name) {
            this.code = code;
            this.name = name;
        }

        public Integer getCode() {
            return code;
        }

        public String getName() {
            return name;
        }

        public static OrgLevel getByCode(Integer code) {
            for (OrgLevel level : values()) {
                if (level.getCode().equals(code)) {
                    return level;
                }
            }
            return null;
        }

        public static String getNameByCode(Integer code) {
            OrgLevel level = getByCode(code);
            return level != null ? level.getName() : "未知";
        }
    }

    /**
     * 获取组织层级名称
     */
    public String getOrgLevelName() {
        return OrgLevel.getNameByCode(this.orgLevel);
    }

    /**
     * 是否为总部
     */
    public boolean isHeadquarters() {
        return OrgLevel.HEADQUARTERS.getCode().equals(this.orgLevel);
    }

    /**
     * 是否为门店/项目
     */
    public boolean isStore() {
        return OrgLevel.STORE.getCode().equals(this.orgLevel);
    }

    /**
     * 是否为部门
     */
    public boolean isDepartment() {
        return OrgLevel.DEPARTMENT.getCode().equals(this.orgLevel);
    }

    /**
     * 是否为团队
     */
    public boolean isTeam() {
        return OrgLevel.TEAM.getCode().equals(this.orgLevel);
    }

    /**
     * 是否启用
     */
    public boolean isEnabled() {
        return Integer.valueOf(1).equals(this.status);
    }

    /**
     * 是否有子组织
     */
    public boolean hasChildren() {
        return children != null && !children.isEmpty();
    }
}