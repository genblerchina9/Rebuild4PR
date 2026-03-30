package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 联营合同铺位关联实体
 *
 * @author system
 * @since 2026-03-28
 */
@Data
@TableName("joint_contract_shop")
public class JointContractShop implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 铺位ID */
    @TableField("shop_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    /** 铺位编码（冗余） */
    @TableField("shop_code")
    private String shopCode;

    /** 铺位名称（冗余） */
    @TableField("shop_name")
    private String shopName;

    /** 楼层ID */
    @TableField("floor_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long floorId;

    /** 楼栋ID */
    @TableField("building_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long buildingId;

    /** 面积（冗余） */
    @TableField("area")
    private BigDecimal area;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
