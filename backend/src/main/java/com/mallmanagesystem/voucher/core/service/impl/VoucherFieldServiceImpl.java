package com.mallmanagesystem.voucher.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.voucher.core.entity.VcFieldDef;
import com.mallmanagesystem.voucher.core.mapper.VcFieldDefMapper;
import com.mallmanagesystem.voucher.core.service.IVoucherFieldService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 凭证字段定义Service实现
 *
 * @author system
 * @since 2026-04-02
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherFieldServiceImpl extends ServiceImpl<VcFieldDefMapper, VcFieldDef>
        implements IVoucherFieldService {

    private final VcFieldDefMapper vcFieldDefMapper;

    @Override
    public List<VcFieldDef> getByErpTypeAndType(String erpType, Integer type) {
        LambdaQueryWrapper<VcFieldDef> wrapper = new LambdaQueryWrapper<VcFieldDef>();
        if (erpType != null && !erpType.isEmpty()) {
            wrapper.eq(VcFieldDef::getErpType, erpType);
        }
        if (type != null) {
            wrapper.eq(VcFieldDef::getType, type);
        }
        wrapper.orderByAsc(VcFieldDef::getSeq);
        return list(wrapper);
    }

    @Override
    public List<VcFieldDef> getByErpType(String erpType) {
        return getByErpTypeAndType(erpType, null);
    }
}
