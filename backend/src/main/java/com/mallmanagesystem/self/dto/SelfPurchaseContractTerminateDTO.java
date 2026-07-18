package com.mallmanagesystem.self.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class SelfPurchaseContractTerminateDTO {
    @NotBlank(message = "终止原因不能为空")
    private String terminationReason;
}
