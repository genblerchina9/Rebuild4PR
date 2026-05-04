package com.mallmanagesystem.payment;

import com.mallmanagesystem.workflow.handler.SupplierPaymentWorkflowCallback;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SupplierPaymentCallbackTest {

    @Test
    public void testGetBusinessType() {
        SupplierPaymentWorkflowCallback callback = new SupplierPaymentWorkflowCallback();
        assertEquals("SUPPLIER_PAYMENT", callback.getBusinessType());
    }

    @Test
    public void testGetBusinessTitle() {
        SupplierPaymentWorkflowCallback callback = new SupplierPaymentWorkflowCallback();
        assertEquals("供应商付款审批-PAY-123", callback.getBusinessTitle(123L));
    }

    @Test
    public void testGetBusinessUrl() {
        SupplierPaymentWorkflowCallback callback = new SupplierPaymentWorkflowCallback();
        assertEquals("/finance/payment/detail?id=123", callback.getBusinessUrl(123L));
    }
}
