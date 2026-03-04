package com.mallmanagesystem.dto;

import lombok.Data;

/**
 * 派单/转单DTO
 *
 * @author system
 * @since 2026-03-03
 */
@Data
public class WorkOrderAssignDTO {

    /** 处理人ID */
    private Long assignedTo;

    /** 指派部门ID */
    private Long assignedDeptId;

    /** 派单备注 */
    private String remark;
}
