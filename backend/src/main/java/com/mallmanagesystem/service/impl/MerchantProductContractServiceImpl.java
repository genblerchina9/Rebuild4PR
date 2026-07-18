package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.MerchantProductContract;
import com.mallmanagesystem.mapper.MerchantProductContractMapper;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.service.IMerchantProductContractService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 商品-合同绑定服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantProductContractServiceImpl
        extends ServiceImpl<MerchantProductContractMapper, MerchantProductContract>
        implements IMerchantProductContractService {

    private final MerchantProductContractMapper productContractMapper;
    private final MerchantProductMapper merchantProductMapper;

    @Override
    public boolean bindProduct(MerchantProductContract binding) {
        if (binding.getProductId() == null) {
            throw new RuntimeException("商品ID不能为空");
        }
        if (binding.getContractId() == null) {
            throw new RuntimeException("合同ID不能为空");
        }
        // 自营采购合同无商户，允许 merchantId 为空
        if (binding.getMerchantId() == null && !"SELF".equals(binding.getContractType())) {
            throw new RuntimeException("商户ID不能为空");
        }

        // 检查是否已绑定
        LambdaQueryWrapper<MerchantProductContract> wrapper = new LambdaQueryWrapper<MerchantProductContract>();
        wrapper.eq(MerchantProductContract::getProductId, binding.getProductId())
                .eq(MerchantProductContract::getContractId, binding.getContractId());
        MerchantProductContract existing = getOne(wrapper, false);
        if (existing != null) {
            throw new RuntimeException("该商品已绑定到此合同");
        }

        if (binding.getStatus() == null) {
            binding.setStatus(1);
        }
        if (binding.getSortOrder() == null) {
            binding.setSortOrder(0);
        }
        if (binding.getIsDefault() == null) {
            binding.setIsDefault(0);
        }
        if (binding.getSettlementMethod() == null) {
            binding.setSettlementMethod("RENT");
        }
        try {
            binding.setCreateBy(SecurityUtils.getCurrentUsername());
        } catch (Exception e) {
            binding.setCreateBy("system");
        }
        return save(binding);
    }

    @Override
    public boolean unbindProduct(Long id) {
        if (id == null) {
            throw new RuntimeException("绑定ID不能为空");
        }
        MerchantProductContract binding = getById(id);
        if (binding == null) {
            throw new RuntimeException("绑定记录不存在");
        }

        // 校验是否有销售上报关联（通过product_id）
        int salesCount = merchantProductMapper.countSalesReportByProductId(binding.getProductId());
        if (salesCount > 0) {
            throw new RuntimeException("该商品已有销售上报记录，不可解绑");
        }

        return removeById(id);
    }

    @Override
    public List<MerchantProductContract> listByContractId(Long contractId) {
        if (contractId == null) {
            return Collections.emptyList();
        }
        return productContractMapper.selectByContractId(contractId);
    }

    @Override
    public MerchantProductContract getDefaultByContractId(Long contractId) {
        if (contractId == null) {
            return null;
        }
        return productContractMapper.selectDefaultByContractId(contractId);
    }

    @Override
    public List<MerchantProductContract> listByProductId(Long productId) {
        if (productId == null) {
            return Collections.emptyList();
        }
        return productContractMapper.selectByProductId(productId);
    }

    @Override
    public boolean updateBinding(MerchantProductContract binding) {
        if (binding.getId() == null) {
            throw new RuntimeException("绑定ID不能为空");
        }
        // 不允许修改关联关系
        binding.setProductId(null);
        binding.setContractId(null);
        binding.setMerchantId(null);
        try {
            binding.setUpdateBy(SecurityUtils.getCurrentUsername());
        } catch (Exception e) {
            // ignore
        }
        return updateById(binding);
    }
}
