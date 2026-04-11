package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_split_order_item")
public class AssetSplitOrderItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_id")
    private Long orderId;

    @TableField("new_code")
    private String newCode;

    @TableField("new_name")
    private String newName;

    @TableField("new_area")
    private BigDecimal newArea;

    @TableField("new_rentable_area")
    private BigDecimal newRentableArea;

    @TableField("new_position")
    private String newPosition;

    @TableField("created_asset_id")
    private Long createdAssetId;

    @TableField("sort_order")
    private Integer sortOrder;
}
