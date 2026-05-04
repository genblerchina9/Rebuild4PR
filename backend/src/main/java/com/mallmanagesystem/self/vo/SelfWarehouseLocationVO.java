package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class SelfWarehouseLocationVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String locationCode;
    private String locationName;
    private Integer capacity;
    private Integer currentStockQty;
    private Integer status;
    private String remark;
    private String createBy;
    private String createTime;
}
