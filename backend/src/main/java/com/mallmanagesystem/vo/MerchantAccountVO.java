package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.util.List;

/**
 * 商户账号聚合视图 - 商户信息 + 关联账号列表
 */
@Data
public class MerchantAccountVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    private String merchantName;

    private String merchantCode;

    private String contactPerson;

    private String contactPhone;

    /** 商户业务状态: POTENTIAL/INTENTION/SIGNED */
    private String merchantStatus;

    /** 关联的账号列表 */
    private List<AccountItemVO> accounts;
}
