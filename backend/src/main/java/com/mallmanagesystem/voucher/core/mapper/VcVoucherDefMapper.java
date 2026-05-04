package com.mallmanagesystem.voucher.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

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

    /**
     * 按业务事件类型查找启用的凭证定义
     */
    @Select("SELECT * FROM vc_voucher_def WHERE biz_event_type = #{bizEventType} AND status = 1 AND deleted = 0 LIMIT 1")
    VcVoucherDef selectByBizEventType(@Param("bizEventType") String bizEventType);
}
