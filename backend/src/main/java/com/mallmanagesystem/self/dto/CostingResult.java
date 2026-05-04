package com.mallmanagesystem.self.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class CostingResult {
    private String costingMethodUsed; // "FIFO" or "WA"
    private List<CostingLine> lines = new ArrayList<>();
    private BigDecimal totalCost;

    @Data
    public static class CostingLine {
        private Long batchId;
        private String batchNo;
        private int qty;
        private BigDecimal unitCost;
        private BigDecimal lineCost;
    }
}
