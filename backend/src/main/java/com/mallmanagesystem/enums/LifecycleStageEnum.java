package com.mallmanagesystem.enums;

/**
 * 招商生命周期阶段枚举（6阶段）
 *
 * @author system
 * @version 2.0.0
 * @since 2026-02-27
 */
public enum LifecycleStageEnum {

    /**
     * 阶段1: 业态规划/品牌落位
     */
    BUSINESS_PLAN("BUSINESS_PLAN", "模拟落位", "品牌模拟落位", 1),

    /**
     * 阶段2: 招商政策制定
     */
    POLICY_SETTING("POLICY_SETTING", "招商政策制定", "制定铺位招商政策", 2),

    /**
     * 阶段3: 招商洽谈
     */
    NEGOTIATION("NEGOTIATION", "招商洽谈", "商户洽谈沟通", 3),

    /**
     * 阶段4: 招商意向
     */
    INTENTION("INTENTION", "招商意向", "确认招商意向", 4),

    /**
     * 阶段5: 正式落位
     */
    FORMAL_PLACEMENT("FORMAL_PLACEMENT", "正式落位", "意向确认后正式落位", 5),

    /**
     * 阶段6: 正式签约
     */
    CONTRACT_SIGNED("CONTRACT_SIGNED", "正式签约", "正式签约完成", 6),

    /**
     * 未开始状态
     */
    NOT_STARTED("NOT_STARTED", "未开始", "尚未开始招商流程", 0);

    private final String code;
    private final String name;
    private final String description;
    private final Integer order;

    LifecycleStageEnum(String code, String name, String description, Integer order) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.order = order;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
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
     * @param code 阶段编码
     * @return 对应的枚举值
     */
    public static LifecycleStageEnum getByCode(String code) {
        for (LifecycleStageEnum stage : values()) {
            if (stage.getCode().equals(code)) {
                return stage;
            }
        }
        return null;
    }

    /**
     * 根据order获取枚举
     *
     * @param order 阶段顺序
     * @return 对应的枚举值
     */
    public static LifecycleStageEnum getByOrder(Integer order) {
        for (LifecycleStageEnum stage : values()) {
            if (stage.getOrder().equals(order)) {
                return stage;
            }
        }
        return null;
    }

    /**
     * 验证code是否有效
     *
     * @param code 阶段编码
     * @return true:有效 false:无效
     */
    public static boolean isValid(String code) {
        return getByCode(code) != null;
    }

    /**
     * 判断是否是有效阶段（排除NOT_STARTED）
     *
     * @return true:有效阶段 false:无效阶段
     */
    public boolean isValidStage() {
        return this != NOT_STARTED;
    }
}
