package com.mallmanagesystem.voucher.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.voucher.core.entity.VcVoucherAuth;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 凭证操作权限Mapper
 */
@Mapper
public interface VcVoucherAuthMapper extends BaseMapper<VcVoucherAuth> {

    /**
     * 查询某凭证定义的授权用户列表
     */
    List<VcVoucherAuth> selectByVoucherId(@Param("voucherId") Long voucherId);

    /**
     * 查询某用户有权限的凭证定义ID列表
     */
    List<Long> selectVoucherIdsByUserId(@Param("userId") Long userId);

    /**
     * 删除某凭证定义的所有授权
     */
    Integer deleteByVoucherId(@Param("voucherId") Long voucherId);
}
