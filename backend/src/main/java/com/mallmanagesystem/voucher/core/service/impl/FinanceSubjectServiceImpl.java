package com.mallmanagesystem.voucher.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.voucher.core.entity.FinanceSubject;
import com.mallmanagesystem.voucher.core.mapper.FinanceSubjectMapper;
import com.mallmanagesystem.voucher.core.service.IFinanceSubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 财务科目对照Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinanceSubjectServiceImpl extends ServiceImpl<FinanceSubjectMapper, FinanceSubject>
        implements IFinanceSubjectService {

    private final FinanceSubjectMapper financeSubjectMapper;

    @Override
    public List<FinanceSubject> getByFeeItemId(Long feeItemId, String erpType) {
        return financeSubjectMapper.selectByFeeItemId(feeItemId, erpType);
    }

    @Override
    public List<FinanceSubject> getByMappingType(String mappingType, String erpType,
                                                  String keyword, int page, int size) {
        return financeSubjectMapper.selectByMappingType(mappingType, erpType, keyword);
    }

    @Override
    public Integer getCountByMappingType(String mappingType, String erpType, String keyword) {
        return financeSubjectMapper.selectCountByMappingType(mappingType, erpType, keyword);
    }
}
