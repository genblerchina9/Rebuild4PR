package com.mallmanagesystem.voucher;

import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class VoucherEventTypeTest {

    @Test
    public void testEnumValuesCount() {
        assertEquals("应有12个业务事件类型", 12, VoucherEventType.values().length);
    }

    @Test
    public void testEachValueHasDescription() {
        for (VoucherEventType type : VoucherEventType.values()) {
            assertNotNull(type.name() + " 应有非null描述", type.getDescription());
            assertEquals(type.name() + " 描述不应为空", true, type.getDescription().length() > 0);
        }
    }

    @Test
    public void testNameMatchesDbBizEventType() {
        assertEquals("SELF_PURCHASE_IN", VoucherEventType.SELF_PURCHASE_IN.name());
        assertEquals("JOINT_MONTHLY_SETTLE", VoucherEventType.JOINT_MONTHLY_SETTLE.name());
        assertEquals("INPUT_INVOICE_RECEIVED", VoucherEventType.INPUT_INVOICE_RECEIVED.name());
    }

    @Test
    public void testSpecificDescriptions() {
        assertEquals("自营采购入库", VoucherEventType.SELF_PURCHASE_IN.getDescription());
        assertEquals("应付方付款", VoucherEventType.PAYMENT_OUT.getDescription());
        assertEquals("应收方收款", VoucherEventType.PAYMENT_IN.getDescription());
        assertEquals("进项发票收票", VoucherEventType.INPUT_INVOICE_RECEIVED.getDescription());
    }
}