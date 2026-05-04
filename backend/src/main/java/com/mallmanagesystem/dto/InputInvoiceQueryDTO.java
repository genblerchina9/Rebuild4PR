package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class InputInvoiceQueryDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    /** 状态筛选：DRAFT/VERIFIED/DISCREPANCY */
    private String status;

    /** 开票方ID */
    private Long partnerId;

    /** 关键词搜索（发票号码/开票方名称） */
    private String keyword;

    /** 开票日期起，格式 yyyy-MM-dd */
    private String startDate;

    /** 开票日期止，格式 yyyy-MM-dd */
    private String endDate;
}