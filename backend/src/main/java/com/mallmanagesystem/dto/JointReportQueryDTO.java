package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class JointReportQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;

    /** 开始月份 YYYY-MM（R10/R11） */
    private String startMonth;
    /** 结束月份 YYYY-MM（R10/R11） */
    private String endMonth;

    /** 开始日期 YYYY-MM-DD（R9） */
    private String startDate;
    /** 结束日期 YYYY-MM-DD（R9） */
    private String endDate;

    /** 口径：GROSS-含税/NET-去税 */
    private String taxMode;

    private Long orgId;
    private Long storeId;
    private Long deptId;
    private Long floorId;
    private Long shopId;
    private Long partnerId;
    private Long brandId;
    private Long contractId;
}
