package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 联营保底月度分解实体
 */
@Data
@TableName("joint_guarantee_monthly")
public class JointGuaranteeMonthly implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 所属区段ID */
    @TableField("period_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long periodId;

    /** 所属区段序号 */
    @TableField("period_index")
    private Integer periodIndex;

    /** 年月(YYYYMM) */
    @TableField("settle_month")
    private String yearMonth;

    /** 月份序号 */
    @TableField("month_index")
    private Integer monthIndex;

    /** 保底销售 */
    @TableField("guaranteed_sales")
    private BigDecimal guaranteedSales;

    /** 保底毛利 */
    @TableField("guaranteed_gross_profit")
    private BigDecimal guaranteedGrossProfit;

    /** 扣率(%) */
    @TableField("rate")
    private BigDecimal rate;

    /** 多档月度数据JSON */
    @TableField("tiers_json")
    private String tiersJson;

    /** 实际总销售 */
    @TableField("actual_sales")
    private BigDecimal actualSales;

    /** 现金销售 */
    @TableField("cash_sales")
    private BigDecimal cashSales;

    /** 微信销售 */
    @TableField("wechat_sales")
    private BigDecimal wechatSales;

    /** 支付宝销售 */
    @TableField("alipay_sales")
    private BigDecimal alipaySales;

    /** 银行卡销售 */
    @TableField("bank_sales")
    private BigDecimal bankSales;

    /** 其他销售 */
    @TableField("other_sales")
    private BigDecimal otherSales;

    /** 区间清算标记 */
    @TableField("period_settled")
    private Boolean periodSettled;

    /** 累计清算标记 */
    @TableField("cumulative_settled")
    private Boolean cumulativeSettled;

    /** 是否达成保底 */
    @TableField("guarantee_met")
    private Boolean guaranteeMet;

    /** 总分成金额 */
    @TableField("total_commission")
    private BigDecimal totalCommission;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
