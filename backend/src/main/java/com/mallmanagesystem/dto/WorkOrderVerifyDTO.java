package com.mallmanagesystem.dto;

import lombok.Data;

/**
 * 验收工单DTO
 *
 * @author system
 * @since 2026-03-03
 */
@Data
public class WorkOrderVerifyDTO {

    /** 验收结果: PASSED/FAILED */
    private String result;

    /** 验收备注 */
    private String remark;
}
