package com.mallmanagesystem.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品统一保存DTO（自然属性 + 多合同绑定业务属性 + SKU列表）
 */
@Data
public class ProductSaveDTO {

    // ========== 商品主键（编辑时传入） ==========

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    // ========== 自然属性 ==========

    private String productCode;
    private String productName;
    private String fullName;
    private String pinyinCode;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    private String barcode;
    private String barcodeType;
    private String specification;
    private String origin;
    private String season;
    private Integer shelfLifeDays;
    private BigDecimal weight;
    private String colorPattern;
    private String qualityGrade;
    private String textureContent;
    private String sku;
    private String unit;
    private String imageUrl;
    private String productType;
    private Integer status;
    private String remark;

    // ========== 税务信息 ==========

    private BigDecimal customsTaxRate;
    private BigDecimal consumptionTaxRate;
    private BigDecimal inputTaxRate;
    private BigDecimal outputTaxRate;
    private String taxCategory;

    // ========== 标记位 ==========

    private Integer isBulk;
    private Integer isSpecialSale;
    private Integer allowDecimalQty;
    private Integer isFresh;

    // ========== 合同绑定列表（可选） ==========

    private List<BindingItem> bindings;

    // ========== SKU列表（可选） ==========

    private List<SkuItem> skus;

    /**
     * 单条合同绑定项（业务属性）
     */
    @Data
    public static class BindingItem {

        /** 绑定记录ID（编辑已有绑定时传入） */
        @JsonSerialize(using = ToStringSerializer.class)
        private Long bindingId;

        /** 关联合同ID */
        @JsonSerialize(using = ToStringSerializer.class)
        private Long contractId;

        /** 关联商户ID（选合同时前端自动带入） */
        @JsonSerialize(using = ToStringSerializer.class)
        private Long merchantId;

        /** 扣率 */
        private BigDecimal commissionRate;

        /** 零售价 */
        private BigDecimal retailPrice;

        /** 采购价 */
        private BigDecimal purchasePrice;

        /** 批发价 */
        private BigDecimal wholesalePrice;

        /** 会员价 */
        private BigDecimal memberPrice;

        /** 结算方式 */
        private String settlementMethod;

        /** 是否默认（1=是, 0=否） */
        private Integer isDefault;
    }

    /**
     * SKU项
     */
    @Data
    public static class SkuItem {

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long productId;

        private String skuCode;
        private String skuName;
        private String skuBarcode;
        private String pluCode;
        private String dim1Name;
        private String dim1Value;
        private String dim2Name;
        private String dim2Value;
        private Integer isDefault;
        private Integer isSalesReport;
        private Integer isInventoryManage;
        private Integer sortOrder;
        private Integer status;
        private BigDecimal retailPrice;
        private BigDecimal costPrice;
        private BigDecimal wholesalePrice;
    }
}
