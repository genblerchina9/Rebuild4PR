package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务对象操作范围（spec §5.6 Tier 3）。
 * 类目 + 品牌精度，READ / WRITE 分开。
 * 默认行为：无 scope 记录 = 全部可操作（向下兼容）。
 */
@Data
@TableName("sys_user_scope")
public class SysUserScope implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("holder_type")
    private String holderType;

    @TableField("holder_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long holderId;

    @TableField("scope_type")
    private String scopeType;

    @TableField("scope_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long scopeId;

    @TableField("permission_type")
    private String permissionType;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    public static final String HOLDER_TYPE_USER = "USER";
    public static final String HOLDER_TYPE_DEPT = "DEPT";

    public static final String SCOPE_TYPE_CATEGORY = "CATEGORY";
    public static final String SCOPE_TYPE_BRAND = "BRAND";

    public static final String PERMISSION_READ = "READ";
    public static final String PERMISSION_WRITE = "WRITE";
}
