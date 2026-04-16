package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 系统用户实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_user")
public class SysUser {

    /**
     * 用户ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 用户名
     */
    @TableField("username")
    private String username;

    /**
     * 用户编码（自动生成，如USR-000001）
     */
    @TableField("user_code")
    private String userCode;

    /**
     * 密码
     */
    @TableField("password")
    private String password;

    /**
     * 姓名
     */
    @TableField("realname")
    private String realname;

    /**
     * 邮箱
     */
    @TableField("email")
    private String email;

    /**
     * 手机号
     */
    @TableField("phone")
    private String phone;

    /**
     * 性别（0男 1女 2未知）
     */
    @TableField("sex")
    private String sex;

    /**
     * 头像地址
     */
    @TableField("avatar")
    private String avatar;

    /**
     * 部门ID（保留兼容性，逐步迁移到org_id）
     */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /**
     * 所属组织ID
     */
    @TableField("org_id")
    private Long orgId;

    /**
     * 用户组织路径
     */
    @TableField("org_path")
    private String orgPath;

    /**
     * 用户组织层级
     */
    @TableField("org_level")
    private Integer orgLevel;

    /**
     * 状态（0停用 1正常）
     */
    @TableField("status")
    private Integer status;

    /**
     * 账号有效期，NULL表示长期有效
     */
    @TableField("expire_time")
    private LocalDateTime expireTime;

    /**
     * 删除标志（0未删除 1已删除）
     */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /**
     * 最后登录IP
     */
    @TableField("login_ip")
    private String loginIp;

    /**
     * 最后登录时间
     */
    @TableField("login_date")
    private LocalDateTime loginDate;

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
     * 用户类型 STAFF=商管 MERCHANT=商户
     */
    @TableField("user_type")
    private String userType;

    /**
     * 关联商户ID (仅MERCHANT类型)
     */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /**
     * 微信小程序openid
     */
    @TableField("wx_openid")
    private String wxOpenid;

    /**
     * 微信昵称
     */
    @TableField("wx_nickname")
    private String wxNickname;

    /**
     * 微信头像URL
     */
    @TableField("wx_avatar")
    private String wxAvatar;

    /**
     * 关联的部门信息（非数据库字段）
     */
    @TableField(exist = false)
    private SysDept dept;

    /**
     * 关联的组织信息（非数据库字段）
     */
    @TableField(exist = false)
    private SysOrganization organization;

    /**
     * 用户可登录的组织列表（非数据库字段）
     */
    @TableField(exist = false)
    private java.util.List<SysOrganization> availableOrgs;

    /**
     * 当前登录组织信息（非数据库字段）
     */
    @TableField(exist = false)
    private SysOrganization currentOrg;

    /**
     * 角色列表（非数据库字段）
     */
    @TableField(exist = false)
    private java.util.List<SysRole> roles;

    /**
     * 角色ID列表（非数据库字段）
     */
    @TableField(exist = false)
    private java.util.List<Long> roleIds;

    /**
     * 权限列表（非数据库字段）
     */
    @TableField(exist = false)
    private java.util.Set<String> permissions;

    /**
     * 用户当前登录组织的权限列表（非数据库字段）
     */
    @TableField(exist = false)
    private java.util.Set<String> currentOrgPermissions;
}