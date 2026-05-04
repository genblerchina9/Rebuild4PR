package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfStocktakingVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String stocktakingNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    private String stocktakingDate;
    private Integer totalSystemQty;
    private Integer totalActualQty;
    private Integer totalDiffQty;
    private BigDecimal totalDiffAmount;
    private String status;
    private String statusLabel;
    private String remark;
    private String createBy;
    private String createTime;
    private List<SelfStocktakingItemVO> items;
}
