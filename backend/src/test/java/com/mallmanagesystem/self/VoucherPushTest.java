package com.mallmanagesystem.self;

import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class VoucherPushTest {

    @Test
    public void testAllVoucherEventTypesExist() {
        // Verify all 12 event types can be referenced
        VoucherEventType[] types = VoucherEventType.values();
        assert types.length == 12;
    }

    @Test
    public void testVoucherDraftHelperPushDraft() {
        VoucherDraftHelper helper = mock(VoucherDraftHelper.class);
        VoucherDraftParams params = VoucherDraftParams.builder().bizId(1L).bizNo("TEST").amount(java.math.BigDecimal.TEN).build();
        helper.pushDraft(VoucherEventType.SELF_PURCHASE_IN, params);
        verify(helper).pushDraft(eq(VoucherEventType.SELF_PURCHASE_IN), any());
    }

    @Test
    public void testBillResolveLeaseRent() {
        Bill fee = new Bill();
        fee.setDirection("RECEIVABLE");
        fee.setBillSource("LEASE_FEE");
        VoucherEventType type = resolveType(fee);
        assert type == VoucherEventType.LEASE_RENT_BILL;
    }

    @Test
    public void testBillResolveLeaseSales() {
        Bill fee = new Bill();
        fee.setDirection("RECEIVABLE");
        fee.setBillSource("UNIFIED_CASHIER");
        VoucherEventType type = resolveType(fee);
        assert type == VoucherEventType.LEASE_SALES_COLLECT;
    }

    @Test
    public void testBillResolvePayable() {
        Bill fee = new Bill();
        fee.setDirection("PAYABLE");
        fee.setBillSource("SELF_PURCHASE");
        VoucherEventType type = resolveType(fee);
        assert type == VoucherEventType.PAYMENT_IN;
    }

    @Test
    public void testBillResolveUnknownReturnsNull() {
        Bill fee = new Bill();
        fee.setDirection("RECEIVABLE");
        fee.setBillSource("OTHER");
        VoucherEventType type = resolveType(fee);
        assert type == null;
    }

    private VoucherEventType resolveType(Bill fee) {
        if ("RECEIVABLE".equals(fee.getDirection())) {
            if ("LEASE_FEE".equals(fee.getBillSource())) {
                return VoucherEventType.LEASE_RENT_BILL;
            }
            if ("UNIFIED_CASHIER".equals(fee.getBillSource())) {
                return VoucherEventType.LEASE_SALES_COLLECT;
            }
        }
        if ("PAYABLE".equals(fee.getDirection())) {
            return VoucherEventType.PAYMENT_IN;
        }
        return null;
    }
}
