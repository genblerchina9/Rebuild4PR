package com.mallmanagesystem.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 批量创建资产DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-02-11
 */
@Data
public class BatchAssetCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资产创建项列表
     */
    private List<AssetItem> items;

    /**
     * 单个资产创建项
     */
    @Data
    public static class AssetItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 资产类型（SHOP/ADVERTISING/SHARED_SPACE/WAREHOUSE/PARKING）
         */
        private String assetType;

        /**
         * 建筑物ID
         */
        private Long buildingId;

        /**
         * 楼层ID
         */
        private Long floorId;

        /**
         * 位置信息（包含x, y, width, height, shape等）
         */
        private Map<String, Object> position;

        /**
         * 资产名称（可选，不传则自动生成）
         */
        private String name;

        /**
         * 资产编码（可选，不传则自动生成）
         */
        private String code;

        /**
         * 实际面积（㎡），从SVG的data-actual_area属性获取
         */
        private java.math.BigDecimal area;

        /**
         * 管理部门ID（可选，批量导入时设置）
         */
        private Long deptId;
    }
}
