package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 编码序列号管理实体
 */
@Data
@TableName("sys_code_sequence")
public class SysCodeSequence {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long ruleId;
    private String sequenceKey;
    private Integer currentVal;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
