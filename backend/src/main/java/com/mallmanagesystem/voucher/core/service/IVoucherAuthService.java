package com.mallmanagesystem.voucher.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.voucher.core.entity.VcVoucherAuth;

import java.util.List;

/**
 * 凭证操作权限Service接口
 */
public interface IVoucherAuthService extends IService<VcVoucherAuth> {

    /**
     * 查询某凭证定义的授权用户列表
     */
    List<VcVoucherAuth> getByVoucherId(Long voucherId);

    /**
     * 查询某用户有权限的凭证定义ID列表
     */
    List<Long> getVoucherIdsByUserId(Long userId);

    /**
     * 批量设置凭证定义的授权用户（先删后插）
     */
    void batchSaveAuth(Long voucherId, List<VcVoucherAuth> authList);

    /**
     * 删除某凭证定义的所有授权
     */
    void deleteByVoucherId(Long voucherId);
}
