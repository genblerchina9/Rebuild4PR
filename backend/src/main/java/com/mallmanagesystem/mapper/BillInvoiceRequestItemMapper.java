package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.BillInvoiceRequestItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 开票申请明细 Mapper 接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Mapper
public interface BillInvoiceRequestItemMapper extends BaseMapper<BillInvoiceRequestItem> {
}
