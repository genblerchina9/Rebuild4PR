package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 合同链路VO（包含合同链+历史版本）
 */
@Data
public class ContractChainVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 合同链路节点列表（按时间正序） */
    private List<ChainNode> chain;

    /** 历史版本列表 */
    private List<HistoryNode> histories;

    @Data
    public static class ChainNode implements Serializable {
        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;
        private String contractNo;
        private String contractType;
        private String contractStatus;
        private Integer version;
        private LocalDate contractStart;
        private LocalDate contractEnd;
        private LocalDateTime createTime;
        private boolean current;
    }

    @Data
    public static class HistoryNode implements Serializable {
        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long contractId;
        private String contractNo;
        private Integer version;
        private String actionType;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long actionRefId;
        private String changeSummary;
        private String operator;
        private LocalDateTime createTime;
    }
}
