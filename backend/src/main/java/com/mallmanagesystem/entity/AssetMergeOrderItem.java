package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_merge_order_item")
public class AssetMergeOrderItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_id")
    private Long orderId;

    @TableField("source_asset_id")
    private Long sourceAssetId;

    @TableField("source_snapshot")
    private String sourceSnapshot;

    @TableField("sort_order")
    private Integer sortOrder;
}
