package com.mallmanagesystem.voucher.core.model;

import lombok.Data;

/**
 * 辅助核算条目（通用）
 */
@Data
public class AuxiliaryEntry {
    /** 核算类型编码（如0001=部门, 0002=职员, 0003=客户等） */
    private String checkTypeCode;
    /** 核算类型名称 */
    private String checkTypeName;
    /** 核算值编码 */
    private String checkValueCode;
    /** 核算值名称 */
    private String checkValueName;
}
