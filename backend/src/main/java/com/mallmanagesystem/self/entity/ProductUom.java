package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_uom")
public class ProductUom implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("uom_name")
    private String uomName;

    @TableField("uom_code")
    private String uomCode;

    @TableField("conversion_rate")
    private BigDecimal conversionRate;

    @TableField("is_base")
    private Integer isBase;

    @TableField("is_purchase")
    private Integer isPurchase;

    @TableField("is_retail")
    private Integer isRetail;

    @TableField("status")
    private Integer status;

    @TableField("create_time")
    private LocalDateTime createTime;
}
