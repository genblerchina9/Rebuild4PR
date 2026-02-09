package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 商户进场DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class MerchantEntryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资产ID
     */
    @NotNull(message = "资产ID不能为空")
    private Long assetId;

    /**
     * 进场日期
     */
    private LocalDate entryDate;

    /**
     * 备注
     */
    private String remark;
}
