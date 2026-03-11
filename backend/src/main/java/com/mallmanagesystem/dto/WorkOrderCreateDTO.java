package com.mallmanagesystem.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 创建工单DTO
 *
 * @author system
 * @since 2026-03-03
 */
@Data
public class WorkOrderCreateDTO {

    /** 工单类型: REPAIR/INSPECTION/OTHER */
    private String orderType;

    /** 子类型 */
    private String subtype;

    /** 标题 */
    private String title;

    /** 问题描述 */
    private String description;

    /** 优先级: URGENT/HIGH/NORMAL/LOW */
    private String priority;

    /** 楼栋ID */
    private Long buildingId;

    /** 楼层ID */
    private Long floorId;

    /** 铺位ID */
    private Long shopId;

    /** 具体位置描述 */
    private String locationDesc;

    /** 商户ID */
    private Long merchantId;

    /** 截止时间 */
    private LocalDateTime deadline;

    /** 图片URL列表(前端传数组，后端转JSON存储) */
    private List<String> images;

    /** 来源: INTERNAL/MERCHANT/PUBLIC */
    private String source;

    /** 创建人手机号(匿名工单) */
    private String creatorPhone;

    // ========== 报修扩展 ==========

    /** 维修类型 */
    private String repairType;

    /** 故障位置 */
    private String faultLocation;

    /** 故障描述 */
    private String faultDescription;
}
