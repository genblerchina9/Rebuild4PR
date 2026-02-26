package com.mallmanagesystem.enums;

/**
 * 生命周期阶段枚举
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
public enum LifecycleStageEnum {

    /**
     * 阶段1: 资产维护
     */
    ASSET_SETUP("ASSET_SETUP", "资产维护", "资产档案初始化", 1),

    /**
     * 阶段2: 业态规划
     */
    BUSINESS_PLANNING("BUSINESS_PLANNING", "业态规划", "业态定位和招商策略", 2),

    /**
     * 阶段3: 招商执行
     */
    MERCHANT_EXECUTION("MERCHANT_EXECUTION", "招商执行", "政策制定→计划→任务→洽谈→意向", 3),

    /**
     * 阶段4: 正式落位
     */
    FORMAL_PLACEMENT("FORMAL_PLACEMENT", "正式落位", "意向确认后正式落位", 4),

    /**
     * 阶段5: 签约入驻
     */
    CONTRACT_SIGNED("CONTRACT_SIGNED", "签约入驻", "正式签约和入驻准备", 5),

    /**
     * 阶段6: 账单缴费
     */
    BILLING_PAYMENT("BILLING_PAYMENT", "账单缴费", "租金账单和缴费管理", 6),

    /**
     * 阶段7: 营运管理
     */
    OPERATION_MGMT("OPERATION_MGMT", "营运管理", "进场/装修/开业/日常运营", 7),

    /**
     * 阶段8: 到期处理
     */
    CONTRACT_RENEWAL("CONTRACT_RENEWAL", "到期处理", "合约到期续约或退场", 8),

    /**
     * 未开始状态
     */
    NOT_STARTED("NOT_STARTED", "未开始", "资产尚未进入生命周期", 0);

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
