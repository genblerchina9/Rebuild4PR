package com.mallmanagesystem.voucher.core.service;

import com.mallmanagesystem.voucher.core.model.VoucherData;

import java.util.Map;

/**
 * 凭证生成引擎Service接口
 * <p>
 * 核心功能：SQL参数替换、业务数据查询、分录构建、借贷平衡校验、ERP推送
 * </p>
 *
 * @author system
 * @since 2026-04-01
 */
public interface IVoucherGenerateService {

    /**
     * 预演凭证（不保存、不上传）
     *
     * @param voucherDefId 凭证定义ID
     * @param params       业务参数（pOU, pDate, pAccountingDate等）
     * @return 凭证数据（含头信息、分录列表、借贷合计）
     */
    VoucherData previewVoucher(Long voucherDefId, Map<String, Object> params);

    /**
     * 生成凭证（保存记录，可选上传ERP）
     *
     * @param voucherDefId 凭证定义ID
     * @param params       业务参数
     * @param upload       是否上传到ERP
     * @return 凭证数据
     */
    VoucherData generateVoucher(Long voucherDefId, Map<String, Object> params, boolean upload);

    /**
     * 上传已有凭证记录到ERP
     *
     * @param recordId 凭证记录ID
     */
    void uploadToErp(Long recordId);

    /**
     * 分组上传凭证（按groupField拆分后逐组上传）
     *
     * @param recordId 凭证记录ID
     */
    void batchUploadGrouped(Long recordId);
}
