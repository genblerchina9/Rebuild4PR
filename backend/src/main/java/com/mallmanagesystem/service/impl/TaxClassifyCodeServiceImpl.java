package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.TaxClassifyCode;
import com.mallmanagesystem.mapper.TaxClassifyCodeMapper;
import com.mallmanagesystem.service.ITaxClassifyCodeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 税收分类编码 Service 实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-18
 */
@Slf4j
@Service("taxClassifyCodeService")
public class TaxClassifyCodeServiceImpl extends ServiceImpl<TaxClassifyCodeMapper, TaxClassifyCode> implements ITaxClassifyCodeService {

    @Override
    public List<TaxClassifyCode> listLeafCodes() {
        return baseMapper.selectList(new LambdaQueryWrapper<TaxClassifyCode>()
                .eq(TaxClassifyCode::getIsLeaf, 1)
                .eq(TaxClassifyCode::getStatus, 1)
                .orderByAsc(TaxClassifyCode::getSortOrder));
    }

    @Override
    public TaxClassifyCode getByCode(String code) {
        return baseMapper.selectOne(new LambdaQueryWrapper<TaxClassifyCode>()
                .eq(TaxClassifyCode::getCode, code)
                .last("LIMIT 1"));
    }
}
