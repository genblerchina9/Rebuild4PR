package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统配置实体类
 */
@Data
@TableName("sys_config")
public class SysConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 配置键（前缀分组，如 watermark.enabled） */
    private String configKey;

    /** 配置值 */
    private String configValue;

    /** 值类型：string / number / boolean / json */
    private String valueType;

    /** 配置分组（如 watermark / security / notification） */
    private String configGroup;

    /** 配置项显示名称 */
    private String configLabel;

    /** 配置说明 */
    private String configDesc;

    /** 输入类型：input / textarea / number / switch / select */
    private String inputType;

    /** select 类型的可选项 JSON */
    private String options;

    /** 同组内排序 */
    private Integer sortOrder;

    /** 是否只读（系统内置不可修改） */
    private Integer isReadonly;

    /** 状态 1-启用 0-停用 */
    private Integer status;

    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    private String updateBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    private String remark;
}
