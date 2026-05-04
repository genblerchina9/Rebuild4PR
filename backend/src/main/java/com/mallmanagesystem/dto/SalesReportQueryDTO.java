package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class SalesReportQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;

    /** 开始日期 yyyy-MM-dd */
    private String startDate;
    /** 结束日期 yyyy-MM-dd */
    private String endDate;

    /** 业务模式：JOINT/SELF_OP/null(全部) */
    private String businessMode;

    /** 口径：GROSS-含税/NET-去税（null时读用户偏好，默认GROSS） */
    private String taxMode;

    private Long orgId;
    private Long storeId;
    private Long deptId;
    private Long floorId;
    private Long shopId;
    private Long partnerId;
    private Long brandId;
    private Long categoryId;

    /** R3专用：自定义维度逗号分隔（saleDate,partnerId,brandId等） */
    private String dimensions;

    /** R4专用：排序字段 */
    private String sortBy;
    /** R4专用：排序方向 ASC/DESC */
    private String sortDir;
    /** R4专用：TOP N */
    private Integer topN;
}
