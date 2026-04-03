package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统字段定义表实体类
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_field_def")
public class VcFieldDef implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** ERP类型(NC/KINGDEE/SAP) */
    @TableField("erp_type")
    private String erpType;

    /** 字段名称 */
    @TableField("name")
    private String name;

    /** 显示顺序 */
    @TableField("seq")
    private Integer seq;

    /** 是否显示(0:否,1:是) */
    @TableField("display")
    private Integer display;

    /** 字段类型(0:ufinterface根节点,1:凭证头,2:辅助账,3:分录其他字段) */
    @TableField("type")
    private Integer type;

    /** 字段说明 */
    @TableField("illustration")
    private String illustration;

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
}
