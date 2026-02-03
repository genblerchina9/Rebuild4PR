package com.mallmanagesystem.enums;

/**
 * 图层类型枚举
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
public enum LayerTypeEnum {

    /**
     * 基础信息图层
     */
    BASIC("BASIC", "基础信息", 1),

    /**
     * 招商规划图层
     */
    PLANNING("PLANNING", "招商规划", 2),

    /**
     * 招商进度图层
     */
    PROGRESS("PROGRESS", "招商进度", 3),

    /**
     * 经营状况图层（预留）
     */
    OPERATION("OPERATION", "经营状况", 4);

    private final String code;
    private final String description;
    private final Integer order;

    LayerTypeEnum(String code, String description, Integer order) {
        this.code = code;
        this.description = description;
        this.order = order;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public Integer getOrder() {
        return order;
    }

    /**
     * 根据code获取枚举
     *
     * @param code 图层类型编码
     * @return 对应的枚举值
     */
    public static LayerTypeEnum getByCode(String code) {
        for (LayerTypeEnum layerType : values()) {
            if (layerType.getCode().equals(code)) {
                return layerType;
            }
        }
        return null;
    }

    /**
     * 验证code是否有效
     *
     * @param code 图层类型编码
     * @return true:有效 false:无效
     */
    public static boolean isValid(String code) {
        return getByCode(code) != null;
    }
}
