package com.mallmanagesystem.voucher.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.voucher.core.entity.FinanceSubject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 财务科目对照Mapper
 */
@Mapper
public interface FinanceSubjectMapper extends BaseMapper<FinanceSubject> {

    /**
     * 根据费用项ID和ERP类型查询科目映射（兼容旧接口）
     */
    List<FinanceSubject> selectByFeeItemId(@Param("feeItemId") Long feeItemId,
                                            @Param("erpType") String erpType);

    /**
     * 按对照类型查询科目映射列表
     */
    List<FinanceSubject> selectByMappingType(@Param("mappingType") String mappingType,
                                              @Param("erpType") String erpType,
                                              @Param("keyword") String keyword);

    /**
     * 按对照类型查询总数
     */
    Integer selectCountByMappingType(@Param("mappingType") String mappingType,
                                      @Param("erpType") String erpType,
                                      @Param("keyword") String keyword);
}
