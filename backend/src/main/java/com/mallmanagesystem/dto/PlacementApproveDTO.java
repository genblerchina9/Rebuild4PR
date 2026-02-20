package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 落位审批DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Data
public class PlacementApproveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 落位ID
     */
    @NotNull(message = "落位ID不能为空")
    private Long id;

    /**
     * 审批状态（APPROVED/REJECTED）
     */
    @NotBlank(message = "审批状态不能为空")
    private String approvalStatus;

    /**
     * 审批备注
     */
    private String approvalRemark;
}
