package com.mallmanagesystem.self.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class SelfPurchaseReturnItemDTO {
    private Long inboundItemId;
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private String skuBarcode;
    @NotNull(message = "退货数量不能为空")
    private Integer qty;
    private BigDecimal taxInclusivePrice;
    private BigDecimal taxExclusivePrice;
    private BigDecimal taxRate;
    @NotBlank(message = "批次号不能为空")
    private String batchNo;
    private String inboundDate;
    private String deptName;
    private String warehouseName;
}
