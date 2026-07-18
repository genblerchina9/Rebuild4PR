package com.mallmanagesystem.self.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class SelfPurchaseReturnDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String returnNo;
    private Long inboundId;
    @NotNull(message = "请选择合同")
    private Long contractId;
    private Long supplierId;
    private String supplierName;
    private Long warehouseId;
    private String returnDate;
    @NotBlank(message = "请输入退货原因")
    private String returnReason;
    private String remark;
    private List<SelfPurchaseReturnItemDTO> items;
}
