package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 编码生成规则配置实体
 */
@Data
@TableName("sys_code_rule")
public class SysCodeRule {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String ruleCode;
    private String ruleName;
    private String bizType;
    private String genMode;
    private String codePattern;

    // 通用
    private String prefix;
    @TableField("`separator`")
    private String separator;

    // DATE_SEQ / PURE_SEQ
    @TableField("`date_format`")
    private String dateFormat;
    private Integer seqLength;
    private String resetCycle;

    // HIERARCHICAL
    private String levelLengths;
    private Integer maxLevel;

    // 显示
    private String patternDesc;
    private String example;

    // 状态
    private Integer status;
    private Integer isSystem;
    private String remark;

    // 审计
    private String createBy;
    private LocalDateTime createTime;
    private String updateBy;
    private LocalDateTime updateTime;
}
