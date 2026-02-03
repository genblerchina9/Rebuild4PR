package com.mallmanagesystem.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 工作台楼层数据VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantWorkbenchFloorVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 图层类型（BASIC/PLANNING/PROGRESS/OPERATION）
     */
    private String layerType;

    /**
     * 资产列表（包含图层颜色）
     */
    private List<AssetLayerVO> assets;

    /**
     * 统计数据（颜色 -> 数量）
     * 例如: {"#67C23A": 12, "#409EFF": 8}
     */
    private Map<String, Integer> statistics;
}
