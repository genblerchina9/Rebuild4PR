package com.mallmanagesystem.voucher.core.model;

/**
 * 凭证草稿业务事件类型枚举（spec §2.8 12 类业务事件）
 * <p>
 * 每个枚举值对应 vc_voucher_def.biz_event_type 的一条记录。
 * 业务 Service 通过此枚举调用 VoucherDraftHelper.pushDraft(eventType, ...)。
 */
public enum VoucherEventType {

    SELF_PURCHASE_IN("自营采购入库"),
    SELF_SALES_CONFIRM("自营销售确认"),
    SELF_COST_CARRY_FORWARD("自营销售出库-成本结转"),
    JOINT_MONTHLY_SETTLE("联营月结确认"),
    JOINT_SALES_COLLECT("联营销售款代收"),
    LEASE_SALES_COLLECT("租赁统一收银-代收销售款"),
    LEASE_RENT_BILL("租赁租金账单"),
    PAYMENT_OUT("应付方付款"),
    PAYMENT_IN("应收方收款"),
    STOCK_ADJUSTMENT("库存盘亏/盘盈"),
    ESTIMATED_COST_ADJUST("暂估成本调整"),
    INPUT_INVOICE_RECEIVED("进项发票收票");

    private final String description;

    VoucherEventType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}