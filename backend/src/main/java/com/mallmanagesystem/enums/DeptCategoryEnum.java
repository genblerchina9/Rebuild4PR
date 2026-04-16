package com.mallmanagesystem.enums;

/**
 * 部门类型枚举
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public enum DeptCategoryEnum {

    /**
     * 总部
     */
    HEADQUARTERS("HEADQUARTERS", "总部", 1),

    /**
     * 项目/商场
     */
    PROJECT("PROJECT", "项目", 2),

    /**
     * 门店
     */
    STORE("STORE", "门店", 3),

    /**
     * 普通部门
     */
    NORMAL("NORMAL", "普通部门", 4),

    /**
     * 销售部门
     */
    SALES("SALES", "销售部门", 5),

    /**
     * 采购部门
     */
    PURCHASE("PURCHASE", "采购部门", 6),

    /**
     * 仓储部门
     */
    WAREHOUSE("WAREHOUSE", "仓储部门", 7),

    /**
     * 财务部门
     */
    FINANCE("FINANCE", "财务部门", 8),

    /**
     * 运营部门
     */
    OPERATION("OPERATION", "运营部门", 9),

    /**
     * 招商部门
     */
    INVESTMENT("INVESTMENT", "招商部门", 10);

    private final String code;
    private final String description;
    private final Integer order;

    DeptCategoryEnum(String code, String description, Integer order) {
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
     * @param code 部门类型编码
     * @return 对应的枚举值，不存在则返回null
     */
    public static DeptCategoryEnum getByCode(String code) {
        for (DeptCategoryEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 验证code是否有效
     *
     * @param code 部门类型编码
     * @return true:有效 false:无效
     */
    public static boolean isValid(String code) {
        return getByCode(code) != null;
    }
}
