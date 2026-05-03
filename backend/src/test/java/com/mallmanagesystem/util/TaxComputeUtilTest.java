package com.mallmanagesystem.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TaxComputeUtil 含税/去税计算工具测试")
public class TaxComputeUtilTest {

    @Test
    @DisplayName("含税倒推去税 + 税额：含税 113，税率 13% -> 去税 100，税额 13")
    void grossToNetAndTax_basic() {
        BigDecimal gross = new BigDecimal("113.00");
        BigDecimal rate = new BigDecimal("0.13");

        BigDecimal net = TaxComputeUtil.netFromGross(gross, rate);
        BigDecimal tax = TaxComputeUtil.taxFromGross(gross, rate);

        assertEquals(0, net.compareTo(new BigDecimal("100.00")));
        assertEquals(0, tax.compareTo(new BigDecimal("13.00")));
    }

    @Test
    @DisplayName("去税推含税 + 税额：去税 100，税率 13% -> 含税 113，税额 13")
    void netToGrossAndTax_basic() {
        BigDecimal net = new BigDecimal("100.00");
        BigDecimal rate = new BigDecimal("0.13");

        BigDecimal gross = TaxComputeUtil.grossFromNet(net, rate);
        BigDecimal tax = TaxComputeUtil.taxFromNet(net, rate);

        assertEquals(0, gross.compareTo(new BigDecimal("113.00")));
        assertEquals(0, tax.compareTo(new BigDecimal("13.00")));
    }

    @Test
    @DisplayName("税率为 null 视为 0：含税 = 去税 = 原值，税额 = 0")
    void nullRate_treatedAsZero() {
        BigDecimal amount = new BigDecimal("100.00");

        assertEquals(0, TaxComputeUtil.netFromGross(amount, null).compareTo(amount));
        assertEquals(0, TaxComputeUtil.grossFromNet(amount, null).compareTo(amount));
        assertEquals(0, TaxComputeUtil.taxFromGross(amount, null).compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("amount 为 null 返回 null（不抛 NPE）")
    void nullAmount_returnsNull() {
        BigDecimal rate = new BigDecimal("0.13");
        assertNull(TaxComputeUtil.netFromGross(null, rate));
        assertNull(TaxComputeUtil.taxFromGross(null, rate));
    }

    @Test
    @DisplayName("税率为负数抛参数异常")
    void negativeRate_throwsIllegalArgument() {
        BigDecimal gross = new BigDecimal("113.00");
        BigDecimal rate = new BigDecimal("-0.13");

        assertThrows(IllegalArgumentException.class,
            () -> TaxComputeUtil.netFromGross(gross, rate));
    }

    @Test
    @DisplayName("结果保留 2 位小数，HALF_UP 模式")
    void roundingMode_halfUp_2digits() {
        BigDecimal gross = new BigDecimal("100.005");
        BigDecimal rate = new BigDecimal("0.13");

        BigDecimal net = TaxComputeUtil.netFromGross(gross, rate);

        assertEquals(2, net.scale());
    }
}
