package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfSalesOrderVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String transactionNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    private String transactionTime;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private BigDecimal grossAmount;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    private BigDecimal costTotalAmount;
    private BigDecimal grossProfit;
    private Integer totalQuantity;
    private String status;
    private String statusLabel;
    private String source;
    private String remark;
    private String createBy;
    private String createTime;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long originalRecordId;
    private List<SelfSalesOrderItemVO> items;
    private List<SelfSalesPaymentVO> payments;
}
