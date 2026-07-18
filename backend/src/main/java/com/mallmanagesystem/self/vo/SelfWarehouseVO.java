package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfWarehouseVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String warehouseCode;
    private String warehouseName;
    private String locationType;
    private String locationTypeLabel;
    private Integer allowSales;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;
    private String shopName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long managerId;
    private String managerName;
    private String address;
    private BigDecimal area;
    private Integer status;
    private String remark;
    private String createBy;
    private String createTime;
    private List<SelfWarehouseLocationVO> locations;
}
