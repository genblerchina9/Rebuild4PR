package com.mallmanagesystem.voucher.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 凭证定义Mapper
 *
 * @author system
 * @since 2026-04-01
 */
@Mapper
public interface VcVoucherDefMapper extends BaseMapper<VcVoucherDef> {

    /**
     * 分页查询凭证定义列表
     */
    List<VcVoucherDef> selectPageList(@Param("name") String name,
                                      @Param("erpType") String erpType,
                                      @Param("status") Integer status);

    /**
     * 查询凭证定义总数（分页用）
     */
    long selectPageCount(@Param("name") String name,
                         @Param("erpType") String erpType,
                         @Param("status") Integer status);
}
