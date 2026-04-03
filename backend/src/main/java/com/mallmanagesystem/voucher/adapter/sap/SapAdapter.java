package com.mallmanagesystem.voucher.adapter.sap;

import com.mallmanagesystem.voucher.adapter.ErpAdapter;
import com.mallmanagesystem.voucher.core.model.ErpPushResult;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * SAP ERP适配器（骨架实现）
 * 后续对接SAP API时补全具体逻辑
 *
 * @author system
 * @since 2026-04-01
 */
@Slf4j
@Component("sapAdapter")
public class SapAdapter implements ErpAdapter {

    @Override
    public String getErpType() {
        return "SAP";
    }

    @Override
    public String formatVoucher(VoucherData voucherData) {
        throw new UnsupportedOperationException("SAP适配器尚未实现");
    }

    @Override
    public ErpPushResult push(String formattedData) {
        throw new UnsupportedOperationException("SAP适配器尚未实现");
    }

    @Override
    public ErpPushResult parseResponse(String rawResponse) {
        throw new UnsupportedOperationException("SAP适配器尚未实现");
    }
}
