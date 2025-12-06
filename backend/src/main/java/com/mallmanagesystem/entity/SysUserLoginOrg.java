package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户登录组织权限实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_user_login_org")
public class SysUserLoginOrg {

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 可登录组织ID
     */
    @TableField("org_id")
    private Long orgId;

    /**
     * 是否默认登录组织：0否 1是
     */
    @TableField("is_default")
    private Integer isDefault;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 关联的组织信息（非数据库字段）
     */
    @TableField(exist = false)
    private SysOrganization organization;

    /**
     * 关联的用户信息（非数据库字段）
     */
    @TableField(exist = false)
    private SysUser user;

    /**
     * 是否为默认登录组织
     */
    public boolean isDefault() {
        return Integer.valueOf(1).equals(this.isDefault);
    }

    /**
     * 设置为默认登录组织
     */
    public void setDefault(boolean isDefault) {
        this.isDefault = isDefault ? 1 : 0;
    }
}