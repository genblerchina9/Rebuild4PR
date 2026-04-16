package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_merge_order")
public class AssetMergeOrder implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_no")
    private String orderNo;

    @TableField("source_asset_type")
    private String sourceAssetType;

    @TableField("source_count")
    private Integer sourceCount;

    @TableField("source_snapshot")
    private String sourceSnapshot;

    @TableField("is_adjacent")
    private Integer isAdjacent;

    @TableField("target_code")
    private String targetCode;

    @TableField("target_name")
    private String targetName;

    @TableField("target_area")
    private BigDecimal targetArea;

    @TableField("target_position")
    private String targetPosition;

    @TableField("created_asset_id")
    private Long createdAssetId;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField("status")
    private String status;

    @TableField("reason")
    private String reason;

    @TableField("building_id")
    private Long buildingId;

    @TableField("floor_id")
    private Long floorId;

    @TableField("approved_by")
    private String approvedBy;

    @TableField("approved_time")
    private LocalDateTime approvedTime;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField("primary_dept_id")
    private Long orgId;

    @TableField(exist = false)
    private List<AssetMergeOrderItem> items;
}
