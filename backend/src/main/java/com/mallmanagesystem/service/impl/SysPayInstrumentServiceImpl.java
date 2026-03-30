package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.SysPayInstrument;
import com.mallmanagesystem.mapper.SysPayInstrumentMapper;
import com.mallmanagesystem.service.ISysPayInstrumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 支付工具Service实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysPayInstrumentServiceImpl extends ServiceImpl<SysPayInstrumentMapper, SysPayInstrument> implements ISysPayInstrumentService {

    @Override
    public List<SysPayInstrument> getActiveList() {
        LambdaQueryWrapper<SysPayInstrument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysPayInstrument::getStatus, 1)
                .eq(SysPayInstrument::getDeleted, 0)
                .orderByAsc(SysPayInstrument::getSortOrder);
        return this.list(wrapper);
    }

    @Override
    public SysPayInstrument getInstrumentById(Long id) {
        if (id == null) {
            throw BusinessException.badRequest("ID不能为空");
        }
        SysPayInstrument instrument = super.getById(id);
        if (instrument == null || instrument.getDeleted() == 1) {
            throw BusinessException.notFound("支付工具不存在");
        }
        return instrument;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createInstrument(SysPayInstrument instrument) {
        if (checkCodeExists(instrument.getInstrumentCode(), null)) {
            throw BusinessException.badRequest("支付编码已存在");
        }
        if (instrument.getStatus() == null) {
            instrument.setStatus(1);
        }
        if (instrument.getDeleted() == null) {
            instrument.setDeleted(0);
        }
        if (instrument.getSortOrder() == null) {
            instrument.setSortOrder(0);
        }
        return this.save(instrument);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateInstrument(SysPayInstrument instrument) {
        if (instrument.getId() == null) {
            throw BusinessException.badRequest("ID不能为空");
        }
        SysPayInstrument existing = super.getById(instrument.getId());
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.notFound("支付工具不存在");
        }
        if (checkCodeExists(instrument.getInstrumentCode(), instrument.getId())) {
            throw BusinessException.badRequest("支付编码已存在");
        }
        return this.updateById(instrument);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteInstrument(Long id) {
        if (id == null) {
            throw BusinessException.badRequest("ID不能为空");
        }
        LambdaUpdateWrapper<SysPayInstrument> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SysPayInstrument::getId, id)
                .set(SysPayInstrument::getDeleted, 1);
        return this.update(wrapper);
    }

    @Override
    public boolean updateStatus(Long id, Integer status) {
        if (id == null || status == null) {
            throw BusinessException.badRequest("参数不能为空");
        }
        LambdaUpdateWrapper<SysPayInstrument> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SysPayInstrument::getId, id)
                .set(SysPayInstrument::getStatus, status);
        return this.update(wrapper);
    }

    @Override
    public boolean checkCodeExists(String instrumentCode, Long excludeId) {
        LambdaQueryWrapper<SysPayInstrument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysPayInstrument::getInstrumentCode, instrumentCode)
                .eq(SysPayInstrument::getDeleted, 0);
        if (excludeId != null) {
            wrapper.ne(SysPayInstrument::getId, excludeId);
        }
        return this.count(wrapper) > 0;
    }
}
