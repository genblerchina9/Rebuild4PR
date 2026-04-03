package com.mallmanagesystem.voucher.core.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.voucher.core.entity.VcEntryDef;
import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;

import java.util.List;
import java.util.Map;

/**
 * 凭证定义Service接口
 *
 * @author system
 * @since 2026-04-01
 */
public interface IVoucherDefService extends IService<VcVoucherDef> {

    /**
     * 分页查询凭证定义
     */
    IPage<VcVoucherDef> getPage(Page<VcVoucherDef> page, String name, String erpType, Integer status);

    /**
     * 获取凭证定义详情（含分录定义、字段定义、参数）
     */
    Map<String, Object> getDetail(Long id);

    /**
     * 创建凭证定义（主子表）
     */
    void createVoucherDef(VcVoucherDef def, List<VcEntryDef> entries);

    /**
     * 更新凭证定义（主子表，先删后插）
     */
    void updateVoucherDef(VcVoucherDef def, List<VcEntryDef> entries);

    /**
     * 删除凭证定义（物理删除，含子表）
     */
    void deleteVoucherDef(Long id);
}
