package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.PaymentRecordAuditDTO;
import com.mallmanagesystem.dto.PaymentRecordSubmitDTO;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.entity.PaymentRecordBill;

import java.util.List;

public interface IPaymentRecordService extends IService<PaymentRecord> {

    /**
     * 提交收款登记（保存为待审核状态）
     */
    PaymentRecord submit(PaymentRecordSubmitDTO dto);

    /**
     * 审核通过
     */
    PaymentRecord confirm(PaymentRecordAuditDTO dto);

    /**
     * 审核驳回
     */
    PaymentRecord reject(PaymentRecordAuditDTO dto);

    /**
     * 分页查询收款记录
     */
    Page<PaymentRecord> getPage(Page<PaymentRecord> page, String status, Long merchantId, String periodMonth, String dateStart, String dateEnd);

    /**
     * 获取收款记录详情（含关联账单）
     */
    PaymentRecord getDetail(Long id);

    /**
     * 获取收款记录关联的账单列表
     */
    List<PaymentRecordBill> getBillsByRecordId(Long recordId);

    /**
     * 更新收款记录（仅限待审核和已驳回状态）
     */
    PaymentRecord update(Long id, PaymentRecordSubmitDTO dto);

    /**
     * 删除收款记录（仅限待审核和已驳回状态）
     */
    void delete(Long id);
}
