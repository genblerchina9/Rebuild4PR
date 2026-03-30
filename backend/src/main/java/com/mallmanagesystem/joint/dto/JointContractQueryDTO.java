package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 联营合同查询DTO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointContractQueryDTO {
    /** 页码 */
    private Integer pageNum = 1;
    /** 每页条数 */
    private Integer pageSize = 10;
    /** 合同编号/手工合同号 */
    private String contractNo;
    /** 商户ID */
    private Long merchantId;
    /** 商户名称 */
    private String merchantName;
    /** 铺位ID */
    private Long shopId;
    /** 状态 */
    private String status;
    /** 合同类型 */
    private String contractType;
    /** 开始日期 */
    private LocalDate startDateBegin;
    /** 结束日期 */
    private LocalDate endDateEnd;
}
