package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 商户退场DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class MerchantExitDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资产ID
     */
    @NotNull(message = "资产ID不能为空")
    private Long assetId;

    /**
     * 退场日期
     */
    private LocalDate exitDate;

    /**
     * 退场原因
     */
    private String exitReason;

    /**
     * 备注
     */
    private String remark;
}
