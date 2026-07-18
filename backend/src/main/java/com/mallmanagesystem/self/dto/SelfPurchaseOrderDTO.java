package com.mallmanagesystem.self.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class SelfPurchaseOrderDTO {
    private Long id;
    private Long orgId;
    @NotNull(message = "请选择采购部门")
    private Long deptId;
    private String orderNo;
    @NotNull(message = "请选择合同")
    private Long contractId;
    @NotBlank(message = "合同号不能为空")
    private String contractNo;
    private Long supplierId;
    private String supplierName;
    @NotBlank(message = "请选择订单类型")
    private String orderType;
    private String bizMode;
    private Long warehouseId;
    private String expectedArrivalDate;
    private String orderValidStart;
    private String orderValidEnd;
    private String remark;
    private List<SelfPurchaseOrderItemDTO> items;
}
