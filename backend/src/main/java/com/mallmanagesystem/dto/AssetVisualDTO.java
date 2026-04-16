package com.mallmanagesystem.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 统一资产可视化DTO
 * 用于在可视化界面中统一展示不同类型的资产
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Data
public class AssetVisualDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资产ID（序列化为字符串避免JavaScript精度丢失）
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 资产类型（SHOP铺位 ADVERTISING广告位 SHARED_SPACE共享空间 WAREHOUSE仓库）
     */
    private String assetType;

    /**
     * 资产编码
     */
    private String code;

    /**
     * 资产名称
     */
    private String name;

    /**
     * 状态（AVAILABLE可用 RENTED已租 MAINTENANCE维护中 RESERVED预留）
     */
    private String status;

    /**
     * 建筑物ID
     */
    private Long buildingId;

    /**
     * 楼层ID
     */
    private Long floorId;

    /**
     * 面积
     */
    private BigDecimal area;

    /**
     * 位置信息（JSON格式：{x, y, width, height}）
     */
    private Position position;

    /**
     * 显示颜色（根据资产类型和状态确定）
     */
    private String displayColor;

    /**
     * 显示形状（rect矩形 polygon多边形）
     */
    private String shape;

    /**
     * 额外数据（不同资产类型的特有属性）
     */
    private Map<String, Object> extraData;

    /**
     * 自定义Tooltip内容（前端悬浮显示）
     * 如果为空，前端会自动生成默认Tooltip
     */
    private String tooltip;

    /**
     * 业态名称（铺位关联的业态）
     */
    private String businessTypeName;

    /**
     * 位置信息内部类
     */
    @Data
    public static class Position implements Serializable {
        private static final long serialVersionUID = 1L;

        private Double x;
        private Double y;
        private Double width;
        private Double height;

        /**
         * 形状类型（rect矩形 circle圆形 ellipse椭圆 triangle三角形 diamond菱形）
         * 默认为 rect，用于向后兼容
         */
        private String shape;

        /**
         * 形状特定参数（JSON格式）
         * 例如：圆形 {"radius": 40}, 椭圆 {"rx": 50, "ry": 30}
         */
        private Map<String, Object> shapeParams;

        /**
         * 非相邻合并时的多部件位置数组
         * 每个元素包含 {x, y, width, height, shapeParams?}
         * 前端检测到 parts 存在时，在每个位置分别渲染形状+虚线连接
         */
        private List<Map<String, Object>> parts;

        public Position() {}

        public Position(Double x, Double y, Double width, Double height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.shape = "rect"; // 默认矩形
        }

        /**
         * 获取形状类型，如果为空则返回默认值 "rect"（向后兼容）
         */
        public String getShape() {
            return shape == null || shape.isEmpty() ? "rect" : shape;
        }
    }
}
