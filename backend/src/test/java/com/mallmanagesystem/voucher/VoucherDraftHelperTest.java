package com.mallmanagesystem.voucher;

import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherDefMapper;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.IVoucherGenerateService;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class VoucherDraftHelperTest {

    private VoucherDraftHelper helper;
    private VcVoucherDefMapper voucherDefMapper;
    private IVoucherGenerateService voucherGenerateService;

    @Before
    public void setUp() {
        voucherDefMapper = mock(VcVoucherDefMapper.class);
        voucherGenerateService = mock(IVoucherGenerateService.class);
        helper = new VoucherDraftHelper(voucherDefMapper, voucherGenerateService);
    }

    @Test
    public void testPreviewDraftReturnsNullWhenNoDefFound() {
        when(voucherDefMapper.selectByBizEventType("SELF_PURCHASE_IN")).thenReturn(null);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(1L).bizNo("PO-001").amount(BigDecimal.TEN).build();

        VoucherData result = helper.previewDraft(VoucherEventType.SELF_PURCHASE_IN, params);
        assertNull("未找到定义时应返回 null", result);
        verify(voucherGenerateService, never()).previewVoucher(any(Long.class), any(Map.class));
    }

    @Test
    public void testPreviewDraftCallsGenerateServiceWhenDefFound() {
        VcVoucherDef def = new VcVoucherDef();
        def.setId(100L);
        when(voucherDefMapper.selectByBizEventType("SELF_PURCHASE_IN")).thenReturn(def);

        VoucherData mockData = new VoucherData();
        when(voucherGenerateService.previewVoucher(eq(100L), any(Map.class))).thenReturn(mockData);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(1L).bizNo("PO-001").amount(new BigDecimal("10000.00"))
                .voucherDate("2026-05-04").ouCode("ORG001").ouName("测试门店").build();

        VoucherData result = helper.previewDraft(VoucherEventType.SELF_PURCHASE_IN, params);
        assertNotNull("找到定义时应返回 VoucherData", result);

        ArgumentCaptor<Map> paramsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(voucherGenerateService).previewVoucher(eq(100L), paramsCaptor.capture());
        Map<String, Object> capturedParams = paramsCaptor.getValue();
        assertEquals("1", capturedParams.get("pBizId").toString());
        assertEquals("PO-001", capturedParams.get("pBizNo"));
        assertEquals("10000.00", capturedParams.get("pAmount"));
        assertEquals("2026-05-04", capturedParams.get("pDate"));
        assertEquals("ORG001", capturedParams.get("pOU"));
        assertEquals("测试门店", capturedParams.get("pOUName"));
    }

    @Test
    public void testPushDraftSkipsWhenNoDefFound() {
        when(voucherDefMapper.selectByBizEventType("SELF_SALES_CONFIRM")).thenReturn(null);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(2L).bizNo("SO-001").amount(BigDecimal.ONE).build();

        helper.pushDraft(VoucherEventType.SELF_SALES_CONFIRM, params);
        verify(voucherGenerateService, never()).generateVoucher(any(Long.class), any(Map.class), anyBoolean());
    }

    @Test
    public void testPushDraftCallsGenerateServiceWhenDefFound() {
        VcVoucherDef def = new VcVoucherDef();
        def.setId(200L);
        when(voucherDefMapper.selectByBizEventType("SELF_SALES_CONFIRM")).thenReturn(def);

        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(2L).bizNo("SO-001").amount(new BigDecimal("5000.00")).build();

        helper.pushDraft(VoucherEventType.SELF_SALES_CONFIRM, params);
        verify(voucherGenerateService).generateVoucher(eq(200L), any(Map.class), eq(false));
    }

    @Test
    public void testDraftParamsBuilderWithExtras() {
        VoucherDraftParams params = VoucherDraftParams.builder()
                .bizId(3L)
                .bizNo("XX-001")
                .amount(new BigDecimal("999.99"))
                .extra("pCustomField", "customValue")
                .build();

        Map<String, Object> map = params.toMap();
        assertEquals("3", map.get("pBizId").toString());
        assertEquals("XX-001", map.get("pBizNo"));
        assertEquals("999.99", map.get("pAmount"));
        assertEquals("customValue", map.get("pCustomField"));
    }

    @Test
    public void testDraftParamsBuilderOmitsNulls() {
        VoucherDraftParams params = VoucherDraftParams.builder().build();
        Map<String, Object> map = params.toMap();
        assertNull("未设置的 bizId 不应出现在 map 中", map.get("pBizId"));
        assertNull("未设置的 bizNo 不应出现在 map 中", map.get("pBizNo"));
        assertNull("未设置的 amount 不应出现在 map 中", map.get("pAmount"));
    }
}
