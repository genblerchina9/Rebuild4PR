package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 品牌与业态结构VO
 */
@Data
public class BrandStructureVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 业态面积分布 */
    private List<BusinessTypeArea> businessTypeAreas;

    /** 品牌等级分布 */
    private List<BrandGrade> brandGrades;

    /** 品牌类型分布 */
    private List<BrandType> brandTypes;

    /** 总铺位数 */
    private Integer totalShops;

    /** 总合同数 */
    private Integer totalContracts;

    /** 总面积 */
    private BigDecimal totalArea;

    @Data
    public static class BusinessTypeArea implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 业态名称 */
        private String businessType;
        /** 业态编码 */
        private String businessTypeCode;
        /** 合同数量 */
        private Integer contractCount;
        /** 面积 */
        private BigDecimal area;
        /** 面积占比 */
        private BigDecimal areaRatio;
    }

    @Data
    public static class BrandGrade implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 品牌等级 */
        private String grade;
        /** 品牌数量 */
        private Integer brandCount;
        /** 面积 */
        private BigDecimal area;
    }

    @Data
    public static class BrandType implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 类型名称 */
        private String typeName;
        /** 类型编码 */
        private String typeCode;
        /** 合同数量 */
        private Integer contractCount;
        /** 面积 */
        private BigDecimal area;
        /** 面积占比 */
        private BigDecimal areaRatio;
    }
}
