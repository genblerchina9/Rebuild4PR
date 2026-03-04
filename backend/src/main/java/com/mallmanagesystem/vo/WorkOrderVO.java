package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 工单详情VO
 *
 * @author system
 * @since 2026-03-03
 */
@Data
public class WorkOrderVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String orderNo;
    private String orderType;
    private String subtype;
    private String title;
    private String description;
    private String priority;
    private String status;
    private String source;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long buildingId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long floorId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;
    private String locationDesc;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long renovationId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long creatorId;
    private String creatorName;
    private String creatorPhone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long assignedTo;
    private String assignedName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assignedDeptId;

    private LocalDateTime deadline;
    private LocalDateTime assignedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime completedAt;
    private LocalDateTime closedAt;

    private String images;
    private String approvalStatus;
    private String queryCode;
    private String remark;
    private LocalDateTime createTime;

    // 关联名称
    private String merchantName;
    private String shopName;
    private String buildingName;
    private String floorName;
    private String assignedDeptName;

    // 报修扩展
    private RepairDetailVO repairDetail;

    // 处理记录
    private List<OrderLogVO> logs;

    @Data
    public static class RepairDetailVO {
        private String repairType;
        private String faultLocation;
        private String faultDescription;
        private String repairMethod;
        private BigDecimal materialCost;
        private BigDecimal laborCost;
        private BigDecimal totalCost;
        private String repairResult;
    }

    @Data
    public static class OrderLogVO {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;
        private String action;
        private String oldStatus;
        private String newStatus;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long operatorId;
        private String operatorName;
        private String remark;
        private String images;
        private String extraData;
        private LocalDateTime createTime;
    }
}
