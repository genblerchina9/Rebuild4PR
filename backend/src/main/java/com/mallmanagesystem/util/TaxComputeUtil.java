package com.mallmanagesystem.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 含税/去税金额换算工具。
 * 约定：
 *  - 税率为小数（13% 表示为 0.13），可空（视为 0，即不含税）。
 *  - 计算结果保留 2 位小数，HALF_UP（四舍五入）。
 *  - amount 为 null 返回 null；税率为负抛 IllegalArgumentException。
 */
public final class TaxComputeUtil {

    private static final int SCALE = 2;
    private static final RoundingMode ROUND = RoundingMode.HALF_UP;

    private TaxComputeUtil() {
        // 工具类禁实例化
    }

    /** 含税 → 去税：net = gross / (1 + rate) */
    public static BigDecimal netFromGross(BigDecimal gross, BigDecimal rate) {
        if (gross == null) {
            return null;
        }
        BigDecimal r = normalize(rate);
        return gross.divide(BigDecimal.ONE.add(r), SCALE, ROUND);
    }

    /** 含税 → 税额：tax = gross - net */
    public static BigDecimal taxFromGross(BigDecimal gross, BigDecimal rate) {
        if (gross == null) {
            return null;
        }
        BigDecimal net = netFromGross(gross, rate);
        return gross.subtract(net).setScale(SCALE, ROUND);
    }

    /** 去税 → 含税：gross = net * (1 + rate) */
    public static BigDecimal grossFromNet(BigDecimal net, BigDecimal rate) {
        if (net == null) {
            return null;
        }
        BigDecimal r = normalize(rate);
        return net.multiply(BigDecimal.ONE.add(r)).setScale(SCALE, ROUND);
    }

    /** 去税 → 税额：tax = net * rate */
    public static BigDecimal taxFromNet(BigDecimal net, BigDecimal rate) {
        if (net == null) {
            return null;
        }
        BigDecimal r = normalize(rate);
        return net.multiply(r).setScale(SCALE, ROUND);
    }

    private static BigDecimal normalize(BigDecimal rate) {
        if (rate == null) {
            return BigDecimal.ZERO;
        }
        if (rate.signum() < 0) {
            throw new IllegalArgumentException("Tax rate must be >= 0, got: " + rate);
        }
        return rate;
    }
}
