package com.mallmanagesystem.voucher.adapter;

import com.mallmanagesystem.voucher.core.model.VoucherData;
import com.mallmanagesystem.voucher.core.model.ErpPushResult;

/**
 * ERP适配器接口（策略模式）
 * 每个ERP系统实现此接口，完成凭证格式化、推送、返回解析。
 */
public interface ErpAdapter {

    /**
     * 返回适配器支持的ERP类型
     */
    String getErpType();

    /**
     * 将通用凭证数据格式化为目标ERP系统的报文
     *
     * @param voucherData 通用凭证数据
     * @return 格式化后的报文（NC返回XML，金蝶可能返回JSON等）
     */
    String formatVoucher(VoucherData voucherData);

    /**
     * 推送格式化后的报文到ERP系统
     *
     * @param formattedData 已格式化的报文
     * @return 推送结果
     */
    ErpPushResult push(String formattedData);

    /**
     * 解析ERP系统的返回结果
     *
     * @param rawResponse ERP原始返回
     * @return 解析后的推送结果
     */
    ErpPushResult parseResponse(String rawResponse);
}
