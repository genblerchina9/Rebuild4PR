package com.mallmanagesystem.voucher.adapter;

/**
 * ERP系统类型枚举
 */
public enum ErpType {
    NC("NC", "用友NC"),
    KINGDEE("KINGDEE", "金蝶"),
    SAP("SAP", "SAP");

    private final String code;
    private final String name;

    ErpType(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public static ErpType fromCode(String code) {
        if (code == null) {
            return NC;
        }
        for (ErpType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return NC;
    }
}
