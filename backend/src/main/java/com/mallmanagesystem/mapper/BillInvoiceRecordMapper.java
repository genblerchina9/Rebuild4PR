package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.BillInvoiceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
}
