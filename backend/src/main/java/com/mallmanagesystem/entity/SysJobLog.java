package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定时任务执行日志实体
 */
@Data
@TableName("sys_job_log")
public class SysJobLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 任务名称 */
    private String taskName;

    /** 任务分组 */
    private String taskGroup;

    /** Cron表达式 */
    private String cronExpr;

    /** 执行状态：0=成功 1=失败 */
    private Integer status;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 执行耗时(毫秒) */
    private Long durationMs;

    /** 执行结果摘要 */
    private String resultMsg;

    /** 失败错误信息 */
    private String errorMsg;

    /** 创建时间 */
    private LocalDateTime createTime;
}
