package com.mallmanagesystem.joint.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 联营合同列表VO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointContractListVO implements Serializable {

    private static final long serialVersionUID = 1L;
    /** 合同ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    /** 合同编号 */
    private String contractNo;
    /** 手工合同号 */
    private String manualNo;
    /** 商户ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    /** 商户名称 */
    private String merchantName;
    /** 铺位编码列表（铺位ID，逗号连接） */
    private String shopCodes;
    /** 铺位名称列表（逗号连接） */
    private String shopNames;
    /** 经营业态 */
    private String businessType;
    /** 业态名称 */
    private String businessTypeName;
    /** 销售部门名称 */
    private String salesDeptName;
    /** 经营分类名称 */
    private String categoryName;
    /** 主品牌 */
    private String mainBrand;
    /** 结算模式 */
    private String settlementMode;
    /** 合同开始日期 */
    private LocalDate startDate;
    /** 合同结束日期 */
    private LocalDate endDate;
    /** 门店名称 */
    private String orgName;
    /** 状态：DRAFT/PENDING/EFFECTIVE/EXPIRED/TERMINATED */
    private String status;
    /** 合同类型：NEW/RENEW/CHANGE */
    private String contractType;
    /** 创建人 */
    private String createBy;
    /** 创建时间 */
    private String createTime;
}
