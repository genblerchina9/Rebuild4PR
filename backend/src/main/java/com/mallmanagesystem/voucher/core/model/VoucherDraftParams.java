package com.mallmanagesystem.voucher.core.model;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 凭证草稿参数构建器
 * <p>
 * 业务 Service 使用示例：
 * <pre>
 *   VoucherDraftParams params = VoucherDraftParams.builder()
 *       .bizId(purchaseId)
 *       .bizNo("PO-2026-001")
 *       .amount(new BigDecimal("10000.00"))
 *       .build();
 *   voucherDraftHelper.pushDraft(VoucherEventType.SELF_PURCHASE_IN, params);
 * </pre>
 */
public class VoucherDraftParams {

    private final Map<String, Object> params;

    private VoucherDraftParams(Builder builder) {
        this.params = new HashMap<String, Object>();
        if (builder.bizId != null) {
            this.params.put("pBizId", builder.bizId);
        }
        if (builder.bizNo != null) {
            this.params.put("pBizNo", builder.bizNo);
        }
        if (builder.amount != null) {
            this.params.put("pAmount", builder.amount.toPlainString());
        }
        if (builder.voucherDate != null) {
            this.params.put("pDate", builder.voucherDate);
        }
        if (builder.ouCode != null) {
            this.params.put("pOU", builder.ouCode);
        }
        if (builder.ouName != null) {
            this.params.put("pOUName", builder.ouName);
        }
        this.params.putAll(builder.extras);
    }

    public Map<String, Object> toMap() {
        return params;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long bizId;
        private String bizNo;
        private BigDecimal amount;
        private String voucherDate;
        private String ouCode;
        private String ouName;
        private final Map<String, Object> extras = new HashMap<String, Object>();

        public Builder bizId(Long bizId) {
            this.bizId = bizId;
            return this;
        }

        public Builder bizNo(String bizNo) {
            this.bizNo = bizNo;
            return this;
        }

        public Builder amount(BigDecimal amount) {
            this.amount = amount;
            return this;
        }

        public Builder voucherDate(String voucherDate) {
            this.voucherDate = voucherDate;
            return this;
        }

        public Builder ouCode(String ouCode) {
            this.ouCode = ouCode;
            return this;
        }

        public Builder ouName(String ouName) {
            this.ouName = ouName;
            return this;
        }

        public Builder extra(String key, Object value) {
            this.extras.put(key, value);
            return this;
        }

        public VoucherDraftParams build() {
            return new VoucherDraftParams(this);
        }
    }
}