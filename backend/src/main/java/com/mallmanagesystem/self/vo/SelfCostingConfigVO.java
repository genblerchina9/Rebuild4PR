package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class SelfCostingConfigVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String configType;
    private String configTypeLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long targetId;
    private String targetName;
    private String costingMethod;
    private String effectiveDate;
    private Integer status;
    private String remark;
    private String createBy;
    private String createTime;
}
