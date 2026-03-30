package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 联营保底区段（时间段）实体
 */
@Data
@TableName("joint_guarantee_period")
public class JointGuaranteePeriod implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 时间段序号 */
    @TableField("period_index")
    private Integer periodIndex;

    /** 开始日期 */
    @TableField("start_date")
    private LocalDate startDate;

    /** 结束日期 */
    @TableField("end_date")
    private LocalDate endDate;

    /** 月保底销售 */
    @TableField("monthly_guarantee_sales")
    private BigDecimal monthlyGuaranteeSales;

    /** 保底扣率(%) */
    @TableField("guarantee_rate")
    private BigDecimal guaranteeRate;

    /** 预设月保底毛利 */
    @TableField("preset_monthly_gross_profit")
    private BigDecimal presetMonthlyGrossProfit;

    /** 实际月保底毛利 */
    @TableField("actual_monthly_gross_profit")
    private BigDecimal actualMonthlyGrossProfit;

    /** 总保底 */
    @TableField("total_guarantee")
    private BigDecimal totalGuarantee;

    /** 总毛利 */
    @TableField("total_gross_profit")
    private BigDecimal totalGrossProfit;

    /** 保底档数 */
    @TableField("tier_count")
    private Integer tierCount;

    /** 多档数据JSON */
    @TableField("tiers_json")
    private String tiersJson;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
