package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.BillInvoiceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 发票记录 Mapper 接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Mapper
public interface BillInvoiceRecordMapper extends BaseMapper<BillInvoiceRecord> {

    /**
     * 查询本月开票金额
     */
    BigDecimal selectMonthlyAmount(@Param("firstDayOfMonth") LocalDateTime firstDayOfMonth);

    /**
     * 显式查询记录（包含所有字段，确保字段映射正确）
     * @param recordId 记录ID
     * @return 发票记录
     */
    BillInvoiceRecord selectRecordWithAllFields(@Param("recordId") Long recordId);

    /**
     * 查询本月指定商户的开票记录
     * @param merchantId 商户ID
     * @param monthStart 月初时间
     * @return 开票记录列表
     */
    @Select("SELECT r.* FROM bill_invoice_record r " +
            "INNER JOIN bill_invoice_request req ON r.request_id = req.id " +
            "WHERE r.deleted = 0 AND req.merchant_id = #{merchantId} " +
            "AND r.create_time >= #{monthStart}")
    List<BillInvoiceRecord> selectMonthRecordsByMerchant(@Param("merchantId") Long merchantId,
                                                          @Param("monthStart") LocalDateTime monthStart);

    /**
     * 根据原发票记录ID查询红字发票
     * @param originalRecordId 原发票记录ID
     * @return 红字发票记录
     */
    @Select("SELECT * FROM bill_invoice_record WHERE original_record_id = #{originalRecordId} AND deleted = 0 LIMIT 1")
    BillInvoiceRecord selectRedInvoiceByOriginalId(@Param("originalRecordId") Long originalRecordId);
}
