package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 结算单查询DTO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointSettlementQueryDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    /** 页码 */
    private Integer pageNum = 1;
    /** 每页条数 */
    private Integer pageSize = 20;
    /** 结算月份（YYYY-MM） */
    private String settlementMonth;
    /** 合同编号 */
    private String contractNo;
    /** 商户ID */
    private Long merchantId;
    /** 商户名称 */
    private String merchantName;
    /** 状态 */
    private String status;
    /** 开始日期 */
    private LocalDate startDateBegin;
    /** 结束日期 */
    private LocalDate endDateEnd;
}
