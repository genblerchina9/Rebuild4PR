package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_split_order")
public class AssetSplitOrder implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_no")
    private String orderNo;

    @TableField("source_asset_type")
    private String sourceAssetType;

    @TableField("source_asset_id")
    private Long sourceAssetId;

    @TableField("source_snapshot")
    private String sourceSnapshot;

    @TableField("split_count")
    private Integer splitCount;

    @TableField("split_method")
    private String splitMethod;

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
    private List<AssetSplitOrderItem> items;
}
