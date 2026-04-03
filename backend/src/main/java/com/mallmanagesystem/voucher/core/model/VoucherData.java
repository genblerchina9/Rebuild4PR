package com.mallmanagesystem.voucher.core.model;

import com.mallmanagesystem.voucher.core.entity.VcFieldDef;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用凭证数据传输对象（与ERP无关）
 * 由凭证生成引擎生成，传给ErpAdapter进行格式化
 */
@Data
public class VoucherData {
    /** 凭证头 */
    private VoucherHeader header = new VoucherHeader();
    /** 分录列表 */
    private List<VoucherEntry> entries = new ArrayList<VoucherEntry>();

    /** 凭证定义ID */
    private Long voucherDefId;
    /** 凭证定义名称 */
    private String voucherDefName;
    /** ERP类型 */
    private String erpType;

    /** ERP字段定义（按类型分组：0=根节点,1=凭证头,2=辅助账,3=分录） */
    private List<VcFieldDef> fieldDefs;
}
