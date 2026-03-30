package com.mallmanagesystem.joint.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售数据录入DTO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointSalesDataInputDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    /** 合同ID */
    @NotNull(message = "合同ID不能为空")
    private Long contractId;
    /** 结算月份（YYYY-MM) */
    @NotBlank(message = "结算月份不能为空")
    private String yearMonth;
    /** 总销售额 */
    @NotNull(message = "总销售额不能为空")
    @DecimalMin(value = "0", message = "销售额不能小于0")
    private BigDecimal totalSales;
    /** 现金销售 */
    private BigDecimal cashSales;
    /** 微信销售 */
    private BigDecimal wechatSales;
    /** 支付宝销售 */
    private BigDecimal alipaySales;
    /** 银行卡销售 */
    private BigDecimal bankSales;
    /** 其他销售 */
    private BigDecimal otherSales;
    /** 备注 */
    private String remark;
}
