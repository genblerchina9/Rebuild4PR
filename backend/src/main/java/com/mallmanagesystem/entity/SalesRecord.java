package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 销售数据上报实体类
 *
 * @author system
 * @since 2026-02-27
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sales_record")
public class SalesRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充当前登录组织） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 门店ID（多门店报表聚合用） */
    @TableField("store_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long storeId;

    /** 业务部门ID（双线管理：物理线 org_id/shop_id + 业务线 dept_id） */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /** 交易号 */
    @TableField("transaction_no")
    private String transactionNo;

    /** 数据来源：MANUAL/POS_SYNC/IMPORT */
    @TableField("source")
    private String source;

    /** 终端号 */
    @TableField("terminal_no")
    private String terminalNo;

    /** 业务类型：RENTAL/JOINT/SELF_OPERATED */
    @TableField("business_type")
    private String businessType;

    /** 交易时间 */
    @TableField("transaction_time")
    private LocalDateTime transactionTime;

    /** 原价总额 */
    @TableField("original_amount")
    private BigDecimal originalAmount;

    /** 折扣总额 */
    @TableField("discount_amount")
    private BigDecimal discountAmount;

    /** 实收总额 */
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /** 总数量 */
    @TableField("total_quantity")
    private Integer totalQuantity;

    /** 商户ID */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /** 铺位ID */
    @TableField("shop_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 关联商品ID */
    @TableField("product_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;

    /** 上报月份，格式 YYYY-MM */
    @TableField("report_month")
    private String reportMonth;

    /** 周期类型：DAILY按天 / MONTHLY按月 */
    @TableField("period_type")
    private String periodType;

    /** 上报日期（按天时使用） */
    @TableField("report_date")
    private String reportDate;

    /** 附件JSON */
    @TableField("attachments")
    private String attachments;

    /** 销售金额 */
    @TableField("sales_amount")
    private BigDecimal salesAmount;

    /** 上报类型：OPERATION_PROXY(运营代报) / MERCHANT_SELF(商户自报) */
    @TableField("report_type")
    private String reportType;

    /** 上报人 */
    @TableField("reported_by")
    private String reportedBy;

    /** 上报时间 */
    @TableField("report_time")
    private LocalDateTime reportTime;

    /** 状态：PENDING(待审核) / APPROVED(已通过) / REJECTED(已驳回) */
    @TableField("status")
    private String status;

    /** 审核人 */
    @TableField("reviewer")
    private String reviewer;

    /** 审核时间 */
    @TableField("review_time")
    private LocalDateTime reviewTime;

    /** 驳回原因 */
    @TableField("reject_reason")
    private String rejectReason;

    /** 备注 */
    @TableField("remark")
    private String remark;

    /** 启用状态：0停用 1正常 */
    @TableField("status_flag")
    private Integer statusFlag;

    /** 删除标志：0未删除 1已删除 */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 创建者 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新者 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 主仓库ID(自营) */
    @TableField("warehouse_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;

    /** 总成本(自营) */
    @TableField("cost_total_amount")
    private BigDecimal costTotalAmount;

    /** 毛利(自营) */
    @TableField("gross_profit")
    private BigDecimal grossProfit;

    /** 退货关联原销售单ID */
    @TableField("original_record_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long originalRecordId;

    // ========== 非数据库字段 ==========

    /** 商户名称 */
    @TableField(exist = false)
    private String merchantName;

    /** 品牌名称 */
    @TableField(exist = false)
    private String brandName;

    /** 铺位名称 */
    @TableField(exist = false)
    private String shopName;

    /** 合同编号 */
    @TableField(exist = false)
    private String contractNo;

    /** 商品名称 */
    @TableField(exist = false)
    private String productName;

    /** 税率 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 含税金额 */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税金额 */
    @TableField("net_amount")
    private BigDecimal netAmount;

    /** 商品明细列表 */
    @TableField(exist = false)
    private List<SalesItem> items;

    /** 支付明细列表 */
    @TableField(exist = false)
    private List<SalesPayment> payments;
}
