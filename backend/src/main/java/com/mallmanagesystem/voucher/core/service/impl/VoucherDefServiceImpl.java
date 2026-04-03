package com.mallmanagesystem.voucher.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.voucher.core.entity.VcEntryDef;
import com.mallmanagesystem.voucher.core.entity.VcEntryFieldDef;
import com.mallmanagesystem.voucher.core.entity.VcEntryParam;
import com.mallmanagesystem.voucher.core.entity.VcFieldDef;
import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import com.mallmanagesystem.voucher.core.mapper.VcEntryDefMapper;
import com.mallmanagesystem.voucher.core.mapper.VcEntryFieldDefMapper;
import com.mallmanagesystem.voucher.core.mapper.VcEntryParamMapper;
import com.mallmanagesystem.voucher.core.mapper.VcFieldDefMapper;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherDefMapper;
import com.mallmanagesystem.voucher.core.service.IVoucherDefService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 凭证定义Service实现
 *
 * @author system
 * @since 2026-04-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherDefServiceImpl extends ServiceImpl<VcVoucherDefMapper, VcVoucherDef>
        implements IVoucherDefService {

    private final VcVoucherDefMapper voucherDefMapper;
    private final VcEntryDefMapper entryDefMapper;
    private final VcFieldDefMapper fieldDefMapper;
    private final VcEntryFieldDefMapper entryFieldDefMapper;
    private final VcEntryParamMapper entryParamMapper;

    @Override
    public IPage<VcVoucherDef> getPage(Page<VcVoucherDef> page, String name, String erpType, Integer status) {
        long current = page.getCurrent();
        long size = page.getSize();

        long total = voucherDefMapper.selectPageCount(name, erpType, status);
        long offset = (current - 1) * size;

        List<VcVoucherDef> records;
        if (offset >= total) {
            records = Collections.emptyList();
        } else {
            records = voucherDefMapper.selectPageList(name, erpType, status);
            // Manual pagination since XML query doesn't use MyBatis-Plus Page
            long fromIndex = offset;
            long toIndex = Math.min(offset + size, total);
            if (fromIndex < records.size()) {
                records = records.subList((int) fromIndex, (int) toIndex);
            } else {
                records = Collections.emptyList();
            }
        }

        page.setRecords(records);
        page.setTotal(total);
        return page;
    }

    @Override
    public Map<String, Object> getDetail(Long id) {
        VcVoucherDef def = this.getById(id);
        if (def == null) {
            throw new RuntimeException("凭证定义不存在，ID：" + id);
        }

        // 查询分录定义
        List<VcEntryDef> entryDefs = entryDefMapper.selectList(
                new LambdaQueryWrapper<VcEntryDef>()
                        .eq(VcEntryDef::getVoucherId, id)
                        .orderByAsc(VcEntryDef::getEntryInx));

        // 查询字段定义
        List<VcFieldDef> fieldDefs = fieldDefMapper.selectList(
                new LambdaQueryWrapper<VcFieldDef>()
                        .eq(VcFieldDef::getDisplay, 1)
                        .orderByAsc(VcFieldDef::getSeq));

        // 查询分录字段定义
        List<VcEntryFieldDef> entryFieldDefs = entryFieldDefMapper.selectList(
                new LambdaQueryWrapper<VcEntryFieldDef>()
                        .eq(VcEntryFieldDef::getVoucherId, id));

        // 查询分录参数
        List<VcEntryParam> entryParams = entryParamMapper.selectList(
                new LambdaQueryWrapper<VcEntryParam>()
                        .eq(VcEntryParam::getVoucherId, id));

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("voucherDef", def);
        result.put("entryDefs", entryDefs);
        result.put("fieldDefs", fieldDefs);
        result.put("entryFieldDefs", entryFieldDefs);
        result.put("entryParams", entryParams);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createVoucherDef(VcVoucherDef def, List<VcEntryDef> entries) {
        this.save(def);

        if (entries != null && !entries.isEmpty()) {
            for (VcEntryDef entry : entries) {
                entry.setVoucherId(def.getId());
                entryDefMapper.insert(entry);
            }
        }

        log.info("创建凭证定义成功，ID={}，名称={}，分录数={}", def.getId(), def.getName(),
                entries != null ? entries.size() : 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVoucherDef(VcVoucherDef def, List<VcEntryDef> entries) {
        VcVoucherDef existing = this.getById(def.getId());
        if (existing == null) {
            throw new RuntimeException("凭证定义不存在，无法更新，ID：" + def.getId());
        }

        // 先删除子表数据
        removeSubTables(def.getId());

        // 更新主表
        this.updateById(def);

        // 重新插入子表
        if (entries != null && !entries.isEmpty()) {
            for (VcEntryDef entry : entries) {
                entry.setVoucherId(def.getId());
                entry.setId(null); // 清空ID让MyBatis-Plus重新生成
                entryDefMapper.insert(entry);
            }
        }

        log.info("更新凭证定义成功，ID={}，名称={}，分录数={}", def.getId(), def.getName(),
                entries != null ? entries.size() : 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteVoucherDef(Long id) {
        VcVoucherDef existing = this.getById(id);
        if (existing == null) {
            throw new RuntimeException("凭证定义不存在，无法删除，ID：" + id);
        }

        // 删除子表
        removeSubTables(id);

        // 物理删除主表
        voucherDefMapper.deleteById(id);

        log.info("删除凭证定义成功，ID={}，名称={}", id, existing.getName());
    }

    /**
     * 删除凭证定义的所有子表数据
     */
    private void removeSubTables(Long voucherId) {
        // 删除分录参数
        entryParamMapper.delete(
                new LambdaQueryWrapper<VcEntryParam>().eq(VcEntryParam::getVoucherId, voucherId));
        // 删除分录字段定义
        entryFieldDefMapper.delete(
                new LambdaQueryWrapper<VcEntryFieldDef>().eq(VcEntryFieldDef::getVoucherId, voucherId));
        // 删除分录定义
        entryDefMapper.delete(
                new LambdaQueryWrapper<VcEntryDef>().eq(VcEntryDef::getVoucherId, voucherId));
    }
}
