package com.mallmanagesystem.voucher.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.voucher.core.entity.VcVoucherAuth;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherAuthMapper;
import com.mallmanagesystem.voucher.core.service.IVoucherAuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 凭证操作权限Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VcVoucherAuthServiceImpl extends ServiceImpl<VcVoucherAuthMapper, VcVoucherAuth>
        implements IVoucherAuthService {

    private final VcVoucherAuthMapper vcVoucherAuthMapper;

    @Override
    public List<VcVoucherAuth> getByVoucherId(Long voucherId) {
        return vcVoucherAuthMapper.selectByVoucherId(voucherId);
    }

    @Override
    public List<Long> getVoucherIdsByUserId(Long userId) {
        List<Long> ids = vcVoucherAuthMapper.selectVoucherIdsByUserId(userId);
        return ids != null ? ids : Collections.<Long>emptyList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSaveAuth(Long voucherId, List<VcVoucherAuth> authList) {
        // 先删除旧的授权
        vcVoucherAuthMapper.deleteByVoucherId(voucherId);
        // 再批量插入新的授权
        if (authList != null && !authList.isEmpty()) {
            for (VcVoucherAuth auth : authList) {
                auth.setId(null);
                auth.setVoucherId(voucherId);
                vcVoucherAuthMapper.insert(auth);
            }
        }
        log.info("批量设置凭证授权完成, voucherId={}, count={}", voucherId,
                authList != null ? authList.size() : 0);
    }

    @Override
    public void deleteByVoucherId(Long voucherId) {
        vcVoucherAuthMapper.deleteByVoucherId(voucherId);
    }
}
