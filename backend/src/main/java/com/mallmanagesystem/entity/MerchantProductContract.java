package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 商品-合同绑定实体（业务属性）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_product_contract")
public class MerchantProductContract implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 关联商品ID */
    @TableField("product_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;

    /** 关联合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 合同类型（JOINT=联营合同 / SELF=自营采购合同） */
    @TableField("contract_type")
    private String contractType;

    /** 关联商户ID */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /** 扣率（合同维度） */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /** 零售价/吊牌价 */
    @TableField("retail_price")
    private BigDecimal retailPrice;

    /** 批发价 */
    @TableField("wholesale_price")
    private BigDecimal wholesalePrice;

    /** 会员价 */
    @TableField("member_price")
    private BigDecimal memberPrice;

    /** 采购价/进货价 */
    @TableField("purchase_price")
    private BigDecimal purchasePrice;

    /** 结算方式（RENT/COMMISSION/PURCHASE） */
    @TableField("settlement_method")
    private String settlementMethod;

    /** 是否该合同的默认商品（1=是, 0=否） */
    @TableField("is_default")
    private Integer isDefault;

    /** 绑定状态（1=生效, 0=停用） */
    @TableField("status")
    private Integer status;

    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;

    /** 备注 */
    @TableField("remark")
    private String remark;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_by")
    private String updateBy;

    @TableField("update_time")
    private LocalDateTime updateTime;

    // ========== 非数据库字段（关联展示） ==========

    /** 商品名称 */
    @TableField(exist = false)
    private String productName;

    /** 商品编码 */
    @TableField(exist = false)
    private String productCode;

    /** 合同编号 */
    @TableField(exist = false)
    private String contractNo;

    /** 商户名称 */
    @TableField(exist = false)
    private String merchantName;

    /** 合同状态（DRAFT/PENDING/ACTIVE/EXPIRED/TERMINATED） */
    @TableField(exist = false)
    private String contractStatus;

    /** 铺位名称 */
    @TableField(exist = false)
    private String assetName;

    /** 铺位ID */
    @TableField(exist = false)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;

    /** 合同到期日 */
    @TableField(exist = false)
    private LocalDate contractEnd;

    /** 销售部门名称（联营合同） */
    @TableField(exist = false)
    private String salesDeptName;

    /** 门店名称 */
    @TableField(exist = false)
    private String orgName;
}
