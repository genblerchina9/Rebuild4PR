package com.mallmanagesystem.voucher.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.voucher.core.entity.FinanceSubject;

import java.util.List;

/**
 * 财务科目对照Service接口
 */
public interface IFinanceSubjectService extends IService<FinanceSubject> {

    /**
     * 根据费用项ID和ERP类型查询科目映射（兼容旧接口）
     */
    List<FinanceSubject> getByFeeItemId(Long feeItemId, String erpType);

    /**
     * 按对照类型查询科目映射列表
     * @param mappingType 对照类型(FEE_ITEM/SUPPLIER/SUPPLIER_CHANNEL)
     * @param erpType     ERP类型
     * @param keyword     关键字搜索
     * @param page        页码(从1开始)
     * @param size        每页条数
     */
    List<FinanceSubject> getByMappingType(String mappingType, String erpType,
                                           String keyword, int page, int size);

    /**
     * 按对照类型查询总数
     */
    Integer getCountByMappingType(String mappingType, String erpType, String keyword);
}
