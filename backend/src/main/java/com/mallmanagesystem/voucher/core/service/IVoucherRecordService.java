package com.mallmanagesystem.voucher.core.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.voucher.core.entity.VcVoucherRecord;
import com.mallmanagesystem.voucher.core.entity.VcVoucherUploadDetail;

import java.util.List;
import java.util.Map;

/**
 * 凭证记录Service接口
 *
 * @author system
 * @since 2026-04-01
 */
public interface IVoucherRecordService extends IService<VcVoucherRecord> {

    /**
     * 分页查询凭证记录
     */
    IPage<VcVoucherRecord> getPage(Page<VcVoucherRecord> page, Long voucherId, String status,
                                    String startDate, String endDate, String erpType);

    /**
     * 获取凭证记录详情（解压并解析XML内容为结构化数据）
     */
    Map<String, Object> getRecordDetail(Long id);

    /**
     * 重新上传凭证到ERP
     */
    void reupload(Long id);

    /**
     * 获取分组上传明细列表
     */
    List<VcVoucherUploadDetail> getGroupDetails(Long recordId);
}
