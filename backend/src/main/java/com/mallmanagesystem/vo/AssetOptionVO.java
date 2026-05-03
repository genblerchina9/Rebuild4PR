package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 通用资产选项VO（合同选择资产用）
 */
@Data
public class AssetOptionVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String code;

    private String name;

    private BigDecimal area;

    private String buildingName;

    private String floorName;

    /** 资产类型 */
    private String assetType;

    /** 状态 */
    private String status;

    /** 资产子类型编码 (如 NORMAL, INDOOR, STANDARD) */
    private String subType;

    /** 子类型中文名 (如 "普通", "室内", "标准间") */
    private String subTypeLabel;

    /** 规格摘要 (如 "5m×3m", "B1-A03区", "常温", "容纳50人") */
    private String specInfo;

    /** 资产参考价 */
    private BigDecimal refPrice;

    /** 参考价单位 (如 "元/㎡/月", "元/月", "元/天") */
    private String priceUnit;
}
