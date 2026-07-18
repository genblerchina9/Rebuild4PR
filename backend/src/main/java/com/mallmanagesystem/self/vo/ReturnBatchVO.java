package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 退货可用批次 VO
 * <p>
 * 根据合同+SKU查询可用于退货的批次列表
 *
 * @author system
 * @since 2026-05-07
 */
@Data
public class ReturnBatchVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;              // 批次记录ID (stock_batch.id)

    private String batchNo;            // 批次号

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;                // SKU ID

    private String skuCode;            // SKU编码
    private String skuBarcode;         // SKU条码
    private String skuName;            // SKU名称
    private String specValues;         // 规格

    @JsonSerialize(using = ToStringSerializer.class)
    private Long inboundId;            // 来源入库单ID

    private String inboundNo;          // 来源入库单号
    private String inboundDate;        // 入库日期
    private Integer remainingQty;      // 剩余可退数量
    private BigDecimal unitCost;       // 单位成本
    private BigDecimal taxInclusivePrice; // 含税单价
    private BigDecimal taxRate;        // 税率
    private BigDecimal retailPrice;    // 零售价
    private BigDecimal stockQty;       // 库存数量(self_stock)
    private BigDecimal avgCost;        // 加权均价(self_stock)
    private BigDecimal stockAmount;    // 库存金额(self_stock)

    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;               // 部门ID
    private String deptName;           // 部门名称
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;          // 库位ID
    private String warehouseName;      // 库位名称
}
