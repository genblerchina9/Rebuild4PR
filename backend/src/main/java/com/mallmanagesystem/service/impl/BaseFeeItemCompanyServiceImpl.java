package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.BaseFeeItemCompany;
import com.mallmanagesystem.mapper.BaseFeeItemCompanyMapper;
import com.mallmanagesystem.service.IBaseFeeItemCompanyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class BaseFeeItemCompanyServiceImpl extends ServiceImpl<BaseFeeItemCompanyMapper, BaseFeeItemCompany>
        implements IBaseFeeItemCompanyService {

    @Override
    public Map<Long, Long> getDefaultCompanyMap(Long orgId) {
        List<BaseFeeItemCompany> list = list(new LambdaQueryWrapper<BaseFeeItemCompany>()
                .eq(BaseFeeItemCompany::getOrgId, orgId));
        Map<Long, Long> map = new HashMap<>();
        for (BaseFeeItemCompany item : list) {
            map.put(item.getFeeItemId(), item.getSignCompanyId());
        }
        return map;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSave(Long orgId, List<BaseFeeItemCompany> bindings) {
        // 先删除该组织下的旧绑定
        remove(new LambdaQueryWrapper<BaseFeeItemCompany>()
                .eq(BaseFeeItemCompany::getOrgId, orgId));
        // 批量插入新绑定
        for (BaseFeeItemCompany binding : bindings) {
            binding.setId(null);
            binding.setOrgId(orgId);
        }
        saveBatch(bindings);
    }

    @Override
    public List<BaseFeeItemCompany> getByFeeItemId(Long feeItemId) {
        return list(new LambdaQueryWrapper<BaseFeeItemCompany>()
                .eq(BaseFeeItemCompany::getFeeItemId, feeItemId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveByFeeItemId(Long feeItemId, List<BaseFeeItemCompany> bindings) {
        // 先删除该费用项的旧绑定
        remove(new LambdaQueryWrapper<BaseFeeItemCompany>()
                .eq(BaseFeeItemCompany::getFeeItemId, feeItemId));
        // 批量插入新绑定
        for (BaseFeeItemCompany binding : bindings) {
            binding.setId(null);
            binding.setFeeItemId(feeItemId);
        }
        saveBatch(bindings);
    }
}
