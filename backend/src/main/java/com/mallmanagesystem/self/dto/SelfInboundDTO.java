package com.mallmanagesystem.self.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class SelfInboundDTO {
    private Long id;
    private Long orgId;
    @NotNull(message = "请选择采购部门")
    private Long deptId;
    private String inboundNo;
    private Long orderId;
    private String orderNo;
    @NotNull(message = "请选择合同")
    private Long contractId;
    @NotBlank(message = "合同号不能为空")
    private String contractNo;
    private Long supplierId;
    private String supplierName;
    private Long warehouseId;
    private String inboundDate;
    private String orderType;
    private String bizMode;
    private String originalNo;
    private Long storeId;
    private String storeName;
    private String validDateStart;
    private String validDateEnd;
    private Long buyerId;
    private String buyerName;
    private String remark;
    private List<SelfInboundItemDTO> items;
}
