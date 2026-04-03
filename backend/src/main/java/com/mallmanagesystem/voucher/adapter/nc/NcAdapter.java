package com.mallmanagesystem.voucher.adapter.nc;

import com.mallmanagesystem.voucher.adapter.ErpAdapter;
import com.mallmanagesystem.voucher.core.model.ErpPushResult;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 用友NC ERP适配器实现
 * 将通用凭证数据格式化为NC ufinterface XML，推送到NC服务器，并解析返回结果。
 */
@Slf4j
@Component("ncAdapter")
@RequiredArgsConstructor
public class NcAdapter implements ErpAdapter {

    private final NcVoucherFormatter formatter;
    private final NcResponseParser parser;
    private final NcConnector connector;

    @Override
    public String getErpType() {
        return "NC";
    }

    @Override
    public String formatVoucher(VoucherData voucherData) {
        log.info("格式化NC凭证XML，凭证定义: {}", voucherData.getVoucherDefName());
        return formatter.format(voucherData);
    }

    @Override
    public ErpPushResult push(String formattedData) {
        log.info("推送凭证到NC服务器");
        String rawResponse = connector.send(formattedData);
        return parseResponse(rawResponse);
    }

    @Override
    public ErpPushResult parseResponse(String rawResponse) {
        return parser.parse(rawResponse);
    }
}
