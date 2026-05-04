package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class PaymentWriteOffDTO {
    private Long paymentRecordId;
    private List<WriteOffItem> items;

    @Data
    public static class WriteOffItem {
        private Long billId;
        private BigDecimal writeOffAmount;
    }
}