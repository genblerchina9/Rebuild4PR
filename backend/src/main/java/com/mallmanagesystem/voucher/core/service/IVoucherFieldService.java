package com.mallmanagesystem.voucher.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.voucher.core.entity.VcFieldDef;

import java.util.List;

/**
 * 凭证字段定义Service接口
 *
 * @author system
 * @since 2026-04-02
 */
public interface IVoucherFieldService extends IService<VcFieldDef> {

    /**
     * 根据ERP类型和字段类型查询字段定义
     *
     * @param erpType ERP类型
     * @param type    字段类型
     * @return 字段定义列表
     */
    List<VcFieldDef> getByErpTypeAndType(String erpType, Integer type);

    /**
     * 根据ERP类型查询所有字段定义
     *
     * @param erpType ERP类型
     * @return 字段定义列表
     */
    List<VcFieldDef> getByErpType(String erpType);
}
