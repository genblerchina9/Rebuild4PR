package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户偏好实体（含税/去税切换、报表默认筛选等）。
 *
 * 已知 pref_key：
 *   REPORT_TAX_MODE        - 报表口径，值 "GROSS" / "NET"
 *   REPORT_DEFAULT_ORG     - 报表默认组织 JSON
 *   REPORT_DEFAULT_PERIOD  - 报表默认时间区间 JSON
 */
@Data
@TableName("sys_user_preference")
public class SysUserPreference implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("user_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    @TableField("pref_key")
    private String prefKey;

    @TableField("pref_value")
    private String prefValue;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
