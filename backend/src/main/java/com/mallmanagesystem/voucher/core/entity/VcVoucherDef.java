package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 凭证定义表实体类
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_voucher_def")
public class VcVoucherDef implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 凭证名称 */
    @TableField("name")
    private String name;

    /** 凭证类别(0:JHD记帐凭证,1:PHD凭证) */
    @TableField("type")
    private Integer type;

    /** ERP类型(NC/KINGDEE/SAP) */
    @TableField("erp_type")
    private String erpType;

    /** 凭证头SQL */
    @TableField("h_sql")
    private String hSql;

    /** 是否自动抛转(0:否,1:是) */
    @TableField("auto_cast")
    private Integer autoCast;

    /** 自动抛转日(每月几号) */
    @TableField("cast_day")
    private Integer castDay;

    /** 自动抛转时间(每天几点) */
    @TableField("cast_hour")
    private Integer castHour;

    /** 门店ID */
    @TableField("channel_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long channelId;

    /** 凭证说明 */
    @TableField("illustration")
    private String illustration;

    /** 状态(1:启用,0:停用) */
    @TableField("status")
    private Integer status;

    /** 分组上传字段名(为空则普通模式，填写辅助账编码如0019则按该字段拆分) */
    @TableField("group_field")
    private String groupField;

    /** 业务事件类型（对应 VoucherEventType 枚举值） */
    @TableField("biz_event_type")
    private String bizEventType;

    /** 删除标记(0:未删除,1:已删除) */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 创建人 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新人 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 备注 */
    @TableField("remark")
    private String remark;
}
