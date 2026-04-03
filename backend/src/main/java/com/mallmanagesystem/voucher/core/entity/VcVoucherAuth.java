package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 凭证操作权限表实体类
 * 控制哪些用户可以操作哪些凭证定义
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_voucher_auth")
public class VcVoucherAuth implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 凭证定义ID */
    @TableField("voucher_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long voucherId;

    /** 用户ID */
    @TableField("user_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /** 用户名称（冗余，便于展示） */
    @TableField("user_name")
    private String userName;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
