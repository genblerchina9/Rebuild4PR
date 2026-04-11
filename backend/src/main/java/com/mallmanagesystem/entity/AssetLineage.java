package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_lineage")
public class AssetLineage implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("asset_type")
    private String assetType;

    @TableField("parent_asset_id")
    private Long parentAssetId;

    @TableField("child_asset_id")
    private Long childAssetId;

    @TableField("change_type")
    private String changeType;

    @TableField("order_id")
    private Long orderId;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
