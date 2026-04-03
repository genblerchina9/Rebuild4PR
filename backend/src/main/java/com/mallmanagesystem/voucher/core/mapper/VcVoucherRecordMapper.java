package com.mallmanagesystem.voucher.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.voucher.core.entity.VcVoucherRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 凭证结转记录Mapper
 *
 * @author system
 * @since 2026-04-01
 */
@Mapper
public interface VcVoucherRecordMapper extends BaseMapper<VcVoucherRecord> {

    /**
     * 分页查询凭证记录列表
     */
    List<VcVoucherRecord> selectPageList(@Param("voucherId") Long voucherId,
                                         @Param("status") String status,
                                         @Param("startDate") String startDate,
                                         @Param("endDate") String endDate,
                                         @Param("erpType") String erpType);

    /**
     * 查询凭证记录总数（分页用）
     */
    long selectPageCount(@Param("voucherId") Long voucherId,
                         @Param("status") String status,
                         @Param("startDate") String startDate,
                         @Param("endDate") String endDate,
                         @Param("erpType") String erpType);
}
